package com.dess.assessment.application.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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
import com.dess.assessment.domain.ExamSessionStatus;
import com.dess.assessment.domain.PlacementMode;
import com.dess.assessment.domain.SeatAssignment;

class AttendanceServiceImplTest
{
    private static final OffsetDateTime START =
            OffsetDateTime.of(2026, 12, 21, 8, 0, 0, 0, ZoneOffset.UTC);

    private FakeSessions sessions;
    private FakeSeats proposed;
    private FakeAttendance attendance;
    private AttendanceTokenService tokens;
    private AttendanceService service;
    private ExamSession session;
    private ExamSession otherSession;

    @BeforeEach
    void setUp()
    {
        sessions = new FakeSessions();
        proposed = new FakeSeats();
        attendance = new FakeAttendance();
        tokens = new AttendanceTokenService("test-secret-for-attendance");
        service = new AttendanceServiceImpl(sessions, proposed, attendance, tokens, null);
        UUID roomId = UUID.randomUUID();
        session = session(roomId, List.of(9201L, 9202L, 9203L));
        otherSession = session(UUID.randomUUID(), List.of(9301L));
        sessions.save(session);
        sessions.save(otherSession);
        proposed.save(new SeatAssignment(session.id(), 9201L, 5));
        proposed.save(new SeatAssignment(session.id(), 9202L, 6));
    }

    private static ExamSession session(UUID roomId, List<Long> candidates)
    {
        return new ExamSession(UUID.randomUUID(), UUID.randomUUID(), roomId,
                START, START.plusHours(2), candidates, List.of(9101L),
                START.minusDays(1), "admin", ExamSessionStatus.ACTIVE, null, null, null);
    }

    private String token(ExamSession target, long personId)
    {
        return tokens.issue(target.id(), personId, START.plusHours(4));
    }

    @Test
    void scanBeforeStartIsRefusedAndScanAtStartMarksPresent()
    {
        IllegalArgumentException refused = assertThrows(
                IllegalArgumentException.class, () -> service.scan(session.id(),
                        token(session, 9201L), "prof", START.minusMinutes(10)));
        assertTrue(refused.getMessage().contains("attendance not started"));
        assertTrue(refused.getMessage().contains(START.toString()));
        assertThrows(IllegalArgumentException.class, () ->
                service.markManual(session.id(), 9201L, AttendanceStatus.PRESENT,
                        "prof", START.minusMinutes(1), ""));
        assertThrows(IllegalArgumentException.class, () ->
                service.close(session.id(), "prof", START.minusMinutes(1)));

        var outcome = service.scan(session.id(), token(session, 9201L), "prof",
                START);

        assertEquals(AttendanceService.MarkOutcome.Kind.ACCEPTED, outcome.kind());
        assertEquals(AttendanceStatus.PRESENT, outcome.record().status());
        assertEquals(START, outcome.record().markedAt());
        assertEquals(new AttendanceService.Counters(3, 1, 0, 0, 2),
                service.counters(session.id()));
        assertEquals(1, service.counters(session.id()).copies());
    }

    @Test
    void scanAfterStartMarksLateAutomatically()
    {
        var outcome = service.scan(session.id(), token(session, 9201L), "prof",
                START.plusMinutes(12));

        assertEquals(AttendanceStatus.LATE, outcome.record().status());
        assertEquals(1, service.counters(session.id()).late());
    }

    @Test
    void duplicateScanSaysAlreadyPresentWithFirstHour()
    {
        service.scan(session.id(), token(session, 9201L), "prof", START);
        var outcome = service.scan(session.id(), token(session, 9201L), "prof",
                START.plusMinutes(20));

        assertEquals(AttendanceService.MarkOutcome.Kind.ALREADY_PRESENT, outcome.kind());
        assertEquals(START, outcome.record().markedAt());
        assertEquals(AttendanceStatus.PRESENT, outcome.record().status());
        assertEquals(1, service.counters(session.id()).present());
    }

    @Test
    void tokenOfAnotherSessionIsRefusedWithReason()
    {
        var outcome = service.scan(session.id(), token(otherSession, 9301L), "prof",
                START.minusMinutes(5));

        assertEquals(AttendanceService.MarkOutcome.Kind.OTHER_SESSION, outcome.kind());
        assertEquals(otherSession.id(), outcome.tokenSessionId());
        assertTrue(service.records(session.id()).isEmpty());
        assertTrue(service.records(otherSession.id()).isEmpty());
    }

    @Test
    void expiredAndForgedTokensAreRefused()
    {
        String expired = tokens.issue(session.id(), 9201L, START.minusMinutes(1));
        assertEquals(AttendanceService.MarkOutcome.Kind.EXPIRED,
                service.scan(session.id(), expired, "prof", START).kind());
        assertEquals(AttendanceService.MarkOutcome.Kind.INVALID,
                service.scan(session.id(), "v1.forged.token", "prof", START).kind());
    }

    @Test
    void manualCodeAndManualRollCallWorkWithoutCamera()
    {
        String code = tokens.manualCode(session.id(), 9202L);
        var byCode = service.markByCode(session.id(), code, "prof",
                START);
        assertEquals(AttendanceService.MarkOutcome.Kind.ACCEPTED, byCode.kind());
        assertEquals(AttendanceRecord.Method.CODE, byCode.record().method());

        service.markManual(session.id(), 9203L, AttendanceStatus.ABSENT, "prof",
                START.plusMinutes(15), "");
        assertEquals(List.of(9203L), service.absentPersonIds(session.id()));
        assertEquals(new AttendanceService.Counters(3, 1, 0, 1, 1),
                service.counters(session.id()));
    }

    @Test
    void freePlacementScanProvesPresenceWithoutSeat()
    {
        service.setPlacementMode(session.id(), PlacementMode.FREE, "prof");
        var outcome = service.scan(session.id(), token(session, 9201L), "prof",
                START);

        assertEquals(AttendanceService.MarkOutcome.Kind.ACCEPTED, outcome.kind());
        assertTrue(service.actualSeats(session.id()).isEmpty());
        // Real seat can still be recorded after the scan, presence untouched.
        service.changeActualSeat(session.id(), 9201L, 12, "prof", 9101L, START);
        assertEquals(12, service.actualSeatsByPerson(session.id()).get(9201L).seatNumber());
        assertEquals(AttendanceStatus.PRESENT,
                service.record(session.id(), 9201L).orElseThrow().status());
    }

    @Test
    void professorMovesToFreeSeatAndSwapsTwoStudents()
    {
        service.changeActualSeat(session.id(), 9201L, 9, "prof", 9101L, START);
        assertEquals(9, service.actualSeatsByPerson(session.id()).get(9201L).seatNumber());

        // Seat 6 is proposed to 9202: touching it swaps the two students.
        service.changeActualSeat(session.id(), 9201L, 6, "prof", 9101L, START.plusMinutes(1));
        assertEquals(6, service.actualSeatsByPerson(session.id()).get(9201L).seatNumber());
        assertEquals(9, service.actualSeatsByPerson(session.id()).get(9202L).seatNumber());

        var seatHistory = service.history(session.id()).stream()
                .filter(entry -> "SEAT_CHANGE".equals(entry.action())).toList();
        assertEquals(3, seatHistory.size());
        assertTrue(seatHistory.stream().anyMatch(entry ->
                entry.personId() == 9201L && entry.proposedSeat() == 5
                        && entry.newActualSeat() == 6 && "prof".equals(entry.actor())));
    }

    @Test
    void closureThenCorrectionNeedsReasonAndKeepsHistory()
    {
        service.markManual(session.id(), 9201L, AttendanceStatus.ABSENT, "prof",
                START.plusMinutes(10), "");
        service.close(session.id(), "prof", START.plusMinutes(20));
        assertTrue(service.state(session.id()).isClosed());

        assertThrows(IllegalArgumentException.class, () ->
                service.markManual(session.id(), 9201L, AttendanceStatus.LATE, "prof",
                        START.plusMinutes(25), ""));
        service.markManual(session.id(), 9201L, AttendanceStatus.LATE, "prof",
                START.plusMinutes(25), "arrived with the second bus");
        assertEquals(AttendanceStatus.LATE,
                service.record(session.id(), 9201L).orElseThrow().status());
        assertTrue(service.history(session.id()).stream().anyMatch(entry ->
                "CORRECTION".equals(entry.action())
                        && entry.reason().contains("second bus")));
        assertTrue(service.history(session.id()).stream()
                .anyMatch(entry -> "CLOSE".equals(entry.action())));
    }

    @Test
    void scanAfterClosureIsRefusedButDuplicateStaysInformative()
    {
        service.scan(session.id(), token(session, 9201L), "prof", START);
        service.close(session.id(), "prof", START.plusMinutes(20));

        assertEquals(AttendanceService.MarkOutcome.Kind.ALREADY_PRESENT,
                service.scan(session.id(), token(session, 9201L), "prof",
                        START.plusMinutes(21)).kind());
        assertEquals(AttendanceService.MarkOutcome.Kind.CLOSED,
                service.scan(session.id(), token(session, 9202L), "prof",
                        START.plusMinutes(21)).kind());
    }

    private static final class FakeSessions implements ExamSessionRepository
    {
        private final Map<UUID, ExamSession> byId = new LinkedHashMap<>();

        public ExamSession save(ExamSession session)
        {
            byId.put(session.id(), session);
            return session;
        }

        public Optional<ExamSession> findById(UUID id)
        {
            return Optional.ofNullable(byId.get(id));
        }

        public List<ExamSession> findAll()
        {
            return List.copyOf(byId.values());
        }

        public List<ExamSession> findByDay(LocalDate day)
        {
            return List.of();
        }
    }

    private static final class FakeSeats implements SeatAssignmentRepository
    {
        private final Map<String, SeatAssignment> byKey = new LinkedHashMap<>();

        public SeatAssignment save(SeatAssignment assignment)
        {
            byKey.put(assignment.sessionId() + ":" + assignment.personId(), assignment);
            return assignment;
        }

        public List<SeatAssignment> findBySessionId(UUID sessionId)
        {
            return byKey.values().stream()
                    .filter(seat -> seat.sessionId().equals(sessionId)).toList();
        }

        public void delete(UUID sessionId, long personId)
        {
            byKey.remove(sessionId + ":" + personId);
        }
    }

    private static final class FakeAttendance implements AttendanceRepository
    {
        private final Map<UUID, AttendanceSessionState> states = new LinkedHashMap<>();
        private final Map<String, AttendanceRecord> records = new LinkedHashMap<>();
        private final Map<String, ActualSeat> seats = new LinkedHashMap<>();
        private final List<AttendanceHistoryEntry> history = new ArrayList<>();

        public Optional<AttendanceSessionState> findState(UUID sessionId)
        {
            return Optional.ofNullable(states.get(sessionId));
        }

        public AttendanceSessionState saveState(AttendanceSessionState state)
        {
            states.put(state.sessionId(), state);
            return state;
        }

        public List<AttendanceRecord> findRecords(UUID sessionId)
        {
            return records.values().stream()
                    .filter(record -> record.sessionId().equals(sessionId)).toList();
        }

        public Optional<AttendanceRecord> findRecord(UUID sessionId, long personId)
        {
            return Optional.ofNullable(records.get(sessionId + ":" + personId));
        }

        public AttendanceRecord saveRecord(AttendanceRecord record)
        {
            records.put(record.sessionId() + ":" + record.personId(), record);
            return record;
        }

        public List<ActualSeat> findActualSeats(UUID sessionId)
        {
            return seats.values().stream()
                    .filter(seat -> seat.sessionId().equals(sessionId)).toList();
        }

        public Optional<ActualSeat> findActualSeat(UUID sessionId, long personId)
        {
            return Optional.ofNullable(seats.get(sessionId + ":" + personId));
        }

        public ActualSeat saveActualSeat(ActualSeat seat)
        {
            seats.put(seat.sessionId() + ":" + seat.personId(), seat);
            return seat;
        }

        public void deleteActualSeat(UUID sessionId, long personId)
        {
            seats.remove(sessionId + ":" + personId);
        }

        public void appendHistory(AttendanceHistoryEntry entry)
        {
            history.add(0, entry);
        }

        public List<AttendanceHistoryEntry> findHistory(UUID sessionId)
        {
            return history.stream()
                    .filter(entry -> entry.sessionId().equals(sessionId)).toList();
        }
    }
}
