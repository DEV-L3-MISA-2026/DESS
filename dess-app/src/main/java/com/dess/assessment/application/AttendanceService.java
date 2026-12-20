package com.dess.assessment.application;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.dess.assessment.domain.ActualSeat;
import com.dess.assessment.domain.AttendanceHistoryEntry;
import com.dess.assessment.domain.AttendanceRecord;
import com.dess.assessment.domain.AttendanceSessionState;
import com.dess.assessment.domain.AttendanceStatus;
import com.dess.assessment.domain.PlacementMode;

/**
 * Exam attendance taken by the invigilating professor: QR scan,
 * manual code or manual roll call, counters, closure, corrections
 * with a reason, and real seats kept separate from presence.
 */
public interface AttendanceService
{
    /** Outcome of one scan or manual mark, told plainly to the professor. */
    record MarkOutcome(Kind kind, AttendanceRecord record, UUID tokenSessionId)
    {
        public enum Kind
        {
            ACCEPTED,
            ALREADY_PRESENT,
            OTHER_SESSION,
            EXPIRED,
            INVALID,
            CLOSED
        }

        public static MarkOutcome of(Kind kind, AttendanceRecord record)
        {
            return new MarkOutcome(kind, record,
                    record == null ? null : record.sessionId());
        }

        public static MarkOutcome of(Kind kind, AttendanceRecord record,
                                     UUID tokenSessionId)
        {
            return new MarkOutcome(kind, record, tokenSessionId);
        }
    }

    record Counters(int expected, int present, int late, int absent, int notCalled)
    {
        public int copies()
        {
            return present + late;
        }
    }

    AttendanceSessionState state(UUID sessionId);

    void setPlacementMode(UUID sessionId, PlacementMode mode, String actor);

    List<AttendanceRecord> records(UUID sessionId);

    Map<Long, AttendanceRecord> recordsByPerson(UUID sessionId);

    Counters counters(UUID sessionId);

    /**
     * Scans a token while taking attendance for {@code sessionId}.
     * A token of a session sharing the same room is accepted for its
     * own session and the outcome record names that session, so the
     * screen can say which exam and level the student belongs to.
     * A token of any other session is refused with its reason.
     */
    MarkOutcome scan(UUID sessionId, String token, String actor, OffsetDateTime now);

    /** Manual short code entry, same rules as a scan. */
    MarkOutcome markByCode(UUID sessionId, String code, String actor, OffsetDateTime now);

    /**
     * Manual roll call mark. Present and late are both accepted;
     * after closure a reason is required and the correction is kept
     * in history.
     */
    AttendanceRecord markManual(UUID sessionId, long personId, AttendanceStatus status,
                                String actor, OffsetDateTime now, String reason);

    /** Closes the roll call. Not called candidates stay not called. */
    void close(UUID sessionId, String actor, OffsetDateTime now);

    List<ActualSeat> actualSeats(UUID sessionId);

    Map<Long, ActualSeat> actualSeatsByPerson(UUID sessionId);

    /**
     * Records the real seat, moving to a free seat or swapping with
     * the candidate effectively seated there. Presence is untouched.
     *
     * @return the recorded real seat
     */
    ActualSeat changeActualSeat(UUID sessionId, long personId, int seatNumber,
                                String actor, Long actorPersonId, OffsetDateTime now);

    /** Removes the recorded real seat, back to proposed or free. */
    void clearActualSeat(UUID sessionId, long personId, String actor, OffsetDateTime now);

    List<AttendanceHistoryEntry> history(UUID sessionId);

    /** Absent candidates of the session, for result entry prefill. */
    List<Long> absentPersonIds(UUID sessionId);

    Optional<AttendanceRecord> record(UUID sessionId, long personId);
}
