package com.dess.assessment.application.impl;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import com.dess.assessment.application.AttendanceService;
import com.dess.assessment.application.AttendanceTokenService;
import com.dess.assessment.application.spi.AttendanceRepository;
import com.dess.assessment.application.spi.ExamSessionRepository;
import com.dess.assessment.application.spi.SeatAssignmentRepository;
import com.dess.assessment.domain.ActualSeat;
import com.dess.assessment.domain.AttendanceHistoryEntry;
import com.dess.assessment.domain.AttendanceRecord;
import com.dess.assessment.domain.AttendanceSessionState;
import com.dess.assessment.domain.AttendanceStatus;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.PlacementMode;
import com.dess.assessment.domain.SeatAssignment;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.RoomLayout;

/**
 * Attendance taken by the invigilating professor.
 *
 * <p>Presence and real seat are separate: a seat change never
 * touches the roll call, a scan never assigns a seat in free
 * placement. Late is automatic after the session start and stays
 * correctable. After closure every correction needs a reason and
 * is kept in history.</p>
 */
@ApplicationScoped
@Transactional
public class AttendanceServiceImpl implements AttendanceService
{
    private final ExamSessionRepository sessions;
    private final SeatAssignmentRepository proposedSeats;
    private final AttendanceRepository attendance;
    private final AttendanceTokenService tokens;
    private final RoomService roomService;

    @Inject
    public AttendanceServiceImpl(ExamSessionRepository sessions,
                                 SeatAssignmentRepository proposedSeats,
                                 AttendanceRepository attendance,
                                 AttendanceTokenService tokens,
                                 RoomService roomService)
    {
        this.sessions = sessions;
        this.proposedSeats = proposedSeats;
        this.attendance = attendance;
        this.tokens = tokens;
        this.roomService = roomService;
    }

    @Override
    public AttendanceSessionState state(UUID sessionId)
    {
        find(sessionId);
        return attendance.findState(sessionId)
                .orElseGet(() -> AttendanceSessionState.defaults(sessionId));
    }

    @Override
    public void setPlacementMode(UUID sessionId, PlacementMode mode, String actor)
    {
        requireActive(find(sessionId));
        AttendanceSessionState current = state(sessionId);
        if (current.placementMode() == mode)
        {
            return;
        }
        attendance.saveState(current.withPlacementMode(mode));
        attendance.appendHistory(AttendanceHistoryEntry.of(sessionId, null,
                "PLACEMENT_MODE", null, null, null, null, null,
                mode.name(), actor, OffsetDateTime.now(java.time.ZoneOffset.UTC)));
    }

    @Override
    public List<AttendanceRecord> records(UUID sessionId)
    {
        find(sessionId);
        return attendance.findRecords(sessionId);
    }

    @Override
    public Map<Long, AttendanceRecord> recordsByPerson(UUID sessionId)
    {
        Map<Long, AttendanceRecord> byPerson = new LinkedHashMap<>();
        records(sessionId).forEach(record -> byPerson.put(record.personId(), record));
        return byPerson;
    }

    @Override
    public Optional<AttendanceRecord> record(UUID sessionId, long personId)
    {
        return attendance.findRecord(sessionId, personId);
    }

    @Override
    public Counters counters(UUID sessionId)
    {
        ExamSession session = find(sessionId);
        int present = 0;
        int late = 0;
        int absent = 0;
        for (AttendanceRecord record : attendance.findRecords(sessionId))
        {
            switch (record.status())
            {
                case PRESENT -> present++;
                case LATE -> late++;
                case ABSENT -> absent++;
            }
        }
        int expected = session.candidatePersonIds().size();
        int notCalled = Math.max(0, expected - present - late - absent);
        return new Counters(expected, present, late, absent, notCalled);
    }

    @Override
    public MarkOutcome scan(UUID sessionId, String token, String actor,
                            OffsetDateTime now)
    {
        ExamSession session = requireActive(find(sessionId));
        if (tokens.isExpired(token, now))
        {
            return MarkOutcome.of(MarkOutcome.Kind.EXPIRED, null);
        }
        Optional<AttendanceTokenService.Claims> claims = tokens.verify(token, now);
        if (claims.isEmpty())
        {
            return MarkOutcome.of(MarkOutcome.Kind.INVALID, null);
        }
        UUID tokenSessionId = claims.get().sessionId();
        ExamSession target = sharedRoomSessions(session).stream()
                .filter(other -> other.id().equals(tokenSessionId))
                .findFirst().orElse(null);
        if (target == null)
        {
            return MarkOutcome.of(MarkOutcome.Kind.OTHER_SESSION, null, tokenSessionId);
        }
        return accept(target, claims.get().personId(), AttendanceRecord.Method.QR,
                actor, now);
    }

    @Override
    public MarkOutcome markByCode(UUID sessionId, String code, String actor,
                                  OffsetDateTime now)
    {
        ExamSession session = requireActive(find(sessionId));
        for (ExamSession target : sharedRoomSessions(session))
        {
            for (long personId : target.candidatePersonIds())
            {
                if (tokens.codeMatches(target.id(), personId, code))
                {
                    return accept(target, personId, AttendanceRecord.Method.CODE,
                            actor, now);
                }
            }
        }
        return MarkOutcome.of(MarkOutcome.Kind.INVALID, null);
    }

    private static void requireStarted(ExamSession session, OffsetDateTime now)
    {
        if (now == null || now.isBefore(session.startsAt()))
        {
            throw new IllegalArgumentException(
                    "attendance not started: session starts at "
                            + session.startsAt());
        }
    }

    private MarkOutcome accept(ExamSession target, long personId,
                               AttendanceRecord.Method method, String actor,
                               OffsetDateTime now)
    {
        requireStarted(target, now);
        if (!target.candidatePersonIds().contains(personId))
        {
            return MarkOutcome.of(MarkOutcome.Kind.INVALID, null, target.id());
        }
        Optional<AttendanceRecord> existing =
                attendance.findRecord(target.id(), personId);
        if (existing.isPresent() && existing.get().isPresentOrLate())
        {
            return MarkOutcome.of(MarkOutcome.Kind.ALREADY_PRESENT, existing.get());
        }
        if (state(target.id()).isClosed())
        {
            return MarkOutcome.of(MarkOutcome.Kind.CLOSED, existing.orElse(null),
                    target.id());
        }
        AttendanceStatus status = now.isAfter(target.startsAt())
                ? AttendanceStatus.LATE : AttendanceStatus.PRESENT;
        AttendanceRecord record = attendance.saveRecord(new AttendanceRecord(
                target.id(), personId, status, now, actor, method));
        attendance.appendHistory(AttendanceHistoryEntry.of(target.id(), personId,
                existing.isPresent() ? "CORRECTION" : "MARK",
                existing.map(AttendanceRecord::status).orElse(null), status,
                proposedSeat(target.id(), personId), null, null,
                method.name(), actor, now));
        return MarkOutcome.of(MarkOutcome.Kind.ACCEPTED, record);
    }

    @Override
    public AttendanceRecord markManual(UUID sessionId, long personId,
                                       AttendanceStatus status, String actor,
                                       OffsetDateTime now, String reason)
    {
        ExamSession session = requireActive(find(sessionId));
        requireStarted(session, now);
        requireCandidate(session, personId);
        boolean closed = state(sessionId).isClosed();
        if (closed && (reason == null || reason.isBlank()))
        {
            throw new IllegalArgumentException(
                    "a reason is required to correct attendance after closure");
        }
        Optional<AttendanceRecord> existing = attendance.findRecord(sessionId, personId);
        AttendanceRecord record = attendance.saveRecord(new AttendanceRecord(
                sessionId, personId, status, now, actor, AttendanceRecord.Method.MANUAL));
        attendance.appendHistory(AttendanceHistoryEntry.of(sessionId, personId,
                closed || existing.isPresent() ? "CORRECTION" : "MARK",
                existing.map(AttendanceRecord::status).orElse(null), status,
                proposedSeat(sessionId, personId), null, null,
                reason == null ? "" : reason, actor, now));
        return record;
    }

    @Override
    public void close(UUID sessionId, String actor, OffsetDateTime now)
    {
        ExamSession session = requireActive(find(sessionId));
        requireStarted(session, now);
        AttendanceSessionState current = state(sessionId);
        if (current.isClosed())
        {
            return;
        }
        attendance.saveState(current.closed(actor, now));
        attendance.appendHistory(AttendanceHistoryEntry.of(sessionId, null, "CLOSE",
                null, null, null, null, null, "", actor, now));
    }

    @Override
    public List<ActualSeat> actualSeats(UUID sessionId)
    {
        find(sessionId);
        return attendance.findActualSeats(sessionId);
    }

    @Override
    public Map<Long, ActualSeat> actualSeatsByPerson(UUID sessionId)
    {
        Map<Long, ActualSeat> byPerson = new LinkedHashMap<>();
        actualSeats(sessionId).forEach(seat -> byPerson.put(seat.personId(), seat));
        return byPerson;
    }

    @Override
    public ActualSeat changeActualSeat(UUID sessionId, long personId, int seatNumber,
                                       String actor, Long actorPersonId,
                                       OffsetDateTime now)
    {
        ExamSession session = requireActive(find(sessionId));
        requireCandidate(session, personId);
        requireSeatExists(session, seatNumber);

        List<ExamSession> shared = sharedRoomSessions(session);
        Map<String, Integer> effective = effectiveSeats(shared);
        Integer moverOld = effective.get(key(sessionId, personId));
        if (moverOld != null && moverOld == seatNumber)
        {
            return attendance.findActualSeat(sessionId, personId)
                    .orElseGet(() -> attendance.saveActualSeat(new ActualSeat(
                            sessionId, personId, seatNumber, actor, now)));
        }

        String occupantKey = null;
        for (Map.Entry<String, Integer> entry : effective.entrySet())
        {
            if (entry.getValue() == seatNumber
                    && !entry.getKey().equals(key(sessionId, personId)))
            {
                occupantKey = entry.getKey();
                break;
            }
        }

        UUID occupantSessionId = null;
        Long occupantPersonId = null;
        if (occupantKey != null)
        {
            String[] parts = occupantKey.split(":", 2);
            occupantSessionId = UUID.fromString(parts[0]);
            occupantPersonId = Long.parseLong(parts[1]);
            if (actorPersonId != null && !occupantSessionId.equals(sessionId))
            {
                ExamSession occupantSession = find(occupantSessionId);
                if (!occupantSession.invigilatorPersonIds().contains(actorPersonId))
                {
                    throw new IllegalArgumentException(
                            "seat belongs to another session in the shared room");
                }
            }
            attendance.deleteActualSeat(occupantSessionId, occupantPersonId);
        }
        ActualSeat saved = attendance.saveActualSeat(new ActualSeat(
                sessionId, personId, seatNumber, actor, now));
        attendance.appendHistory(AttendanceHistoryEntry.of(sessionId, personId,
                "SEAT_CHANGE", null, null, proposedSeat(sessionId, personId),
                moverOld, seatNumber, "", actor, now));

        if (occupantKey != null)
        {
            if (moverOld != null)
            {
                attendance.saveActualSeat(new ActualSeat(occupantSessionId,
                        occupantPersonId, moverOld, actor, now));
            }
            attendance.appendHistory(AttendanceHistoryEntry.of(occupantSessionId,
                    occupantPersonId, "SEAT_CHANGE", null, null,
                    proposedSeat(occupantSessionId, occupantPersonId),
                    seatNumber, moverOld, "swap", actor, now));
        }
        return saved;
    }

    @Override
    public void clearActualSeat(UUID sessionId, long personId, String actor,
                                OffsetDateTime now)
    {
        ExamSession session = requireActive(find(sessionId));
        requireCandidate(session, personId);
        Optional<ActualSeat> existing = attendance.findActualSeat(sessionId, personId);
        if (existing.isEmpty())
        {
            return;
        }
        attendance.deleteActualSeat(sessionId, personId);
        attendance.appendHistory(AttendanceHistoryEntry.of(sessionId, personId,
                "SEAT_CHANGE", null, null, proposedSeat(sessionId, personId),
                existing.get().seatNumber(), null, "", actor, now));
    }

    @Override
    public List<AttendanceHistoryEntry> history(UUID sessionId)
    {
        find(sessionId);
        return attendance.findHistory(sessionId);
    }

    @Override
    public List<Long> absentPersonIds(UUID sessionId)
    {
        return records(sessionId).stream()
                .filter(record -> record.status() == AttendanceStatus.ABSENT)
                .map(AttendanceRecord::personId)
                .toList();
    }

    /** Effective seat per candidate of the shared room: real, else proposed when assigned. */
    private Map<String, Integer> effectiveSeats(List<ExamSession> shared)
    {
        Map<String, Integer> effective = new LinkedHashMap<>();
        for (ExamSession other : shared)
        {
            boolean assigned = state(other.id()).placementMode() == PlacementMode.ASSIGNED;
            if (assigned)
            {
                for (SeatAssignment seat : proposedSeats.findBySessionId(other.id()))
                {
                    effective.put(key(other.id(), seat.personId()), seat.seatNumber());
                }
            }
            for (ActualSeat seat : attendance.findActualSeats(other.id()))
            {
                effective.put(key(other.id(), seat.personId()), seat.seatNumber());
            }
        }
        return effective;
    }

    private Integer proposedSeat(UUID sessionId, long personId)
    {
        return proposedSeats.findBySessionId(sessionId).stream()
                .filter(seat -> seat.personId() == personId)
                .map(SeatAssignment::seatNumber)
                .findFirst().orElse(null);
    }

    private void requireSeatExists(ExamSession session, int seatNumber)
    {
        if (seatNumber <= 0)
        {
            throw new IllegalArgumentException("seat number must be positive");
        }
        if (roomService != null)
        {
            roomService.findById(session.roomId()).ifPresent(room ->
            {
                RoomLayout layout = room.effectiveLayout();
                if (!layout.containsSeat(seatNumber))
                {
                    throw new IllegalArgumentException(
                            "seat " + seatNumber + " does not exist in this room");
                }
                if (layout.isBlocked(seatNumber))
                {
                    throw new IllegalArgumentException(
                            "seat " + seatNumber + " is blocked");
                }
            });
        }
    }

    private List<ExamSession> sharedRoomSessions(ExamSession session)
    {
        if (session.isCancelled())
        {
            return List.of(session);
        }
        List<ExamSession> shared = new ArrayList<>(sessions.findAll().stream()
                .filter(other -> !other.isCancelled())
                .filter(other -> other.roomId().equals(session.roomId()))
                .filter(other -> other.overlaps(session))
                .sorted(Comparator.comparing(ExamSession::startsAt)
                        .thenComparing(other -> other.id().toString()))
                .toList());
        if (shared.stream().noneMatch(other -> other.id().equals(session.id())))
        {
            shared.add(session);
        }
        return shared;
    }

    private ExamSession find(UUID sessionId)
    {
        return sessions.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "unknown exam session: " + sessionId));
    }

    private static ExamSession requireActive(ExamSession session)
    {
        if (session.isCancelled())
        {
            throw new IllegalArgumentException("exam session is cancelled");
        }
        return session;
    }

    private static void requireCandidate(ExamSession session, long personId)
    {
        if (!session.candidatePersonIds().contains(personId))
        {
            throw new IllegalArgumentException(
                    "person " + personId + " is not a candidate of this session");
        }
    }

    private static String key(UUID sessionId, long personId)
    {
        return sessionId + ":" + personId;
    }
}
