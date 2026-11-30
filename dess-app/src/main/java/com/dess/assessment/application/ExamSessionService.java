package com.dess.assessment.application;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.assessment.domain.ExamSession;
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
     * @return the persisted session
     */
    ExamSession create(UUID assessmentId, UUID roomId,
                       OffsetDateTime startsAt, OffsetDateTime endsAt);

    /**
     * @brief Creates a session and reserves its room and invigilators.
     * @param assessmentId assessment definition id
     * @param roomId room id
     * @param startsAt start instant, converted to UTC
     * @param endsAt end instant, converted to UTC
     * @param invigilatorPersonIds person ids of the invigilators; every id must
     *        belong to a professor, otherwise the call fails and nothing is stored
     * @return the persisted session
     */
    ExamSession create(UUID assessmentId, UUID roomId,
                       OffsetDateTime startsAt, OffsetDateTime endsAt,
                       List<Long> invigilatorPersonIds);

    /**
     * @brief Replaces the invigilators and their reservations.
     * @param sessionId session id
     * @param invigilatorPersonIds new person ids; every id must belong to a professor
     * @return the updated session
     */
    ExamSession withInvigilators(UUID sessionId, List<Long> invigilatorPersonIds);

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
     * @brief Releases the bookings and marks the session as cancelled.
     * The session row stays readable in the list.
     * @param sessionId session id
     */
    void cancel(UUID sessionId);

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
