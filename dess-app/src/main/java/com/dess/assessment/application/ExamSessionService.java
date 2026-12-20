package com.dess.assessment.application;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.ExamSessionKind;
import com.dess.assessment.domain.SeatAssignment;

/**
 * @brief Exam sessions of the assessment module.
 *
 * <p>Creating a session also reserves its room and invigilators through the scheduling
 * booking service. A conflict leaves no session and no booking behind. Sessions are
 * persisted through the assessment repository port; nothing is kept only in memory.</p>
 */
public interface ExamSessionService
{
    /**
     * @brief Creates a session without invigilators.
     * @param assessmentId assessment definition id
     * @param roomId room id
     * @param startsAt start instant, converted to UTC
     * @param endsAt end instant, converted to UTC
     * @param createdBy the account creating the session
     * @return the persisted session
     */
    ExamSession create(UUID assessmentId, UUID roomId,
                       OffsetDateTime startsAt, OffsetDateTime endsAt, String createdBy);

    /**
     * @brief Creates a session and reserves its room and invigilators.
     * @param assessmentId assessment definition id
     * @param roomId room id
     * @param startsAt start instant, converted to UTC
     * @param endsAt end instant, converted to UTC
     * @param invigilatorPersonIds person ids of the invigilators; every id must
     *        belong to a professor, otherwise the call fails and nothing is stored
     * @param createdBy the account creating the session
     * @return the persisted session
     */
    ExamSession create(UUID assessmentId, UUID roomId,
                       OffsetDateTime startsAt, OffsetDateTime endsAt,
                       List<Long> invigilatorPersonIds, String createdBy);

    /**
     * @brief Replaces the invigilators and their reservations.
     * @param sessionId session id
     * @param invigilatorPersonIds new person ids; every id must belong to a professor
     * @return the updated session
     */
    ExamSession withInvigilators(UUID sessionId, List<Long> invigilatorPersonIds);

    /**
     * Creates a session with candidates and invigilators in one atomic
     * operation. A repeated client request id returns the first session.
     */
    default ExamSession createWithCandidates(UUID assessmentId, UUID roomId,
                                             OffsetDateTime startsAt, OffsetDateTime endsAt,
                                             List<Long> candidatePersonIds,
                                             List<Long> invigilatorPersonIds,
                                             String createdBy, UUID clientRequestId)
    {
        throw new UnsupportedOperationException("atomic exam creation is not supported");
    }

    default ExamSession createWithCandidates(UUID assessmentId, UUID roomId,
                                             OffsetDateTime startsAt, OffsetDateTime endsAt,
                                             List<Long> candidatePersonIds,
                                             List<Long> invigilatorPersonIds,
                                             String createdBy, UUID clientRequestId,
                                             ExamSessionKind kind)
    {
        if (kind == ExamSessionKind.RETAKE)
        {
            throw new UnsupportedOperationException("retake session unsupported");
        }
        return createWithCandidates(assessmentId, roomId, startsAt, endsAt,
                candidatePersonIds, invigilatorPersonIds, createdBy, clientRequestId);
    }

    /** Active sessions sharing the same room and overlapping time, this one included. */
    default List<ExamSession> sharedRoomSessions(UUID sessionId)
    {
        return findById(sessionId).map(List::of).orElse(List.of());
    }

    /** Candidate places already used in the room by other overlapping exam sessions. */
    default int sharedRoomUsedCapacity(UUID roomId, OffsetDateTime startsAt,
                                       OffsetDateTime endsAt, UUID excludingSessionId)
    {
        return 0;
    }

    default boolean isRoomAvailableForExam(UUID roomId, OffsetDateTime startsAt,
                                           OffsetDateTime endsAt, int candidateCount,
                                           UUID excludingSessionId)
    {
        return true;
    }

    /**
     * @brief Links candidates once eligibility is known.
     * @param sessionId session id
     * @param candidatePersonIds new person ids; the room capacity is rechecked
     *        against the new candidate count
     * @return the updated session
     */
    ExamSession withCandidates(UUID sessionId, List<Long> candidatePersonIds);

    /**
     * @brief Moves a session to another room and time range.
     * @param sessionId session id
     * @param roomId new room id
     * @param startsAt new start instant, converted to UTC
     * @param endsAt new end instant, converted to UTC
     * @return the updated session; on conflict the session stays at its old time
     */
    ExamSession reschedule(UUID sessionId, UUID roomId,
                           OffsetDateTime startsAt, OffsetDateTime endsAt);

    /**
     * @brief Releases the booking and keeps the session, marked as cancelled.
     *
     * <p>The cancelled session stays readable and names who cancelled it
     * and when, so the audit trail is never lost. Cancelling an already
     * cancelled session is rejected.
     * @param sessionId session id
     * @param cancelledBy the account cancelling the session
     */
    void cancel(UUID sessionId, String cancelledBy);

    /**
     * @brief Assigns a seat to a candidate of the session.
     * @param sessionId session id
     * @param personId candidate person id
     * @param seatNumber seat number, unique within the session
     * @return the stored assignment; assigning again moves the candidate
     */
    SeatAssignment assignSeat(UUID sessionId, long personId, int seatNumber);

    /**
     * @brief Seating list of one session.
     * @param sessionId session id
     * @return the session's assignments, lowest seat number first
     */
    List<SeatAssignment> seatingList(UUID sessionId);

    /** All assignments of the shared room plan. */
    default List<SeatAssignment> sharedSeatingList(UUID sessionId)
    {
        return seatingList(sessionId);
    }

    /** Seats already taken in one room at an overlapping time, locked. */
    default List<SeatAssignment> occupiedSeats(UUID roomId,
            java.time.OffsetDateTime startsAt, java.time.OffsetDateTime endsAt)
    {
        return List.of();
    }

    default void removeSeat(UUID sessionId, long personId)
    {
        throw new UnsupportedOperationException("seat removal is not supported");
    }

    default void swapSeats(UUID firstSessionId, long firstPersonId,
                           UUID secondSessionId, long secondPersonId)
    {
        throw new UnsupportedOperationException("seat swap is not supported");
    }

    /** Preview only: computes automatic assignments without saving them. */
    default List<SeatAssignment> previewAutoSeats(UUID sessionId,
                                                  List<SeatAutoAssigner.Candidate> candidates,
                                                  SeatAutoAssigner.Mode mode,
                                                  boolean redoAutomatic)
    {
        throw new UnsupportedOperationException("automatic seating is not supported");
    }

    /** Applies automatic assignments for the whole shared room plan. */
    default List<SeatAssignment> applyAutoSeats(UUID sessionId,
                                                List<SeatAutoAssigner.Candidate> candidates,
                                                SeatAutoAssigner.Mode mode,
                                                boolean redoAutomatic)
    {
        throw new UnsupportedOperationException("automatic seating is not supported");
    }

    /** Clears automatic seats of the shared plan; manual seats stay. */
    default int clearAutomaticSeats(UUID sessionId)
    {
        throw new UnsupportedOperationException("automatic seating is not supported");
    }

    /**
     * @param id session id
     * @return the stored session, or an empty result
     */
    Optional<ExamSession> findById(UUID id);

    /**
     * @return all stored sessions, cancelled ones included, newest first
     */
    List<ExamSession> findAll();

    /**
     * @param day UTC calendar day of the session start
     * @return the sessions starting on that day, earliest first
     */
    List<ExamSession> findByDay(LocalDate day);
}
