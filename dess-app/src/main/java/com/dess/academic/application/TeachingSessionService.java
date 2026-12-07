package com.dess.academic.application;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.academic.domain.TeachingSession;

/**
 * @brief Dated class meetings of a course offering.
 *
 * <p>Creating a session reserves its room, its assigned teachers and its groups
 * through the scheduling booking service, so an overlapping resource is
 * rejected before anything is stored. Cancelling releases the booking and keeps
 * the session row, marked as cancelled.</p>
 */
public interface TeachingSessionService
{
    /**
     * @brief Creates a session and reserves its room, teachers and groups.
     * @param command offering, room, time range and creating account
     * @return the persisted session
     * @throws com.dess.academic.exception.CourseOfferingNotFoundException when the offering
     *         does not exist
     * @throws com.dess.academic.exception.TeachingSessionConflictException when the offering
     *         has no assigned teacher or a resource is already booked
     * @throws IllegalArgumentException when the room or a group is unknown, or the time
     *         range is invalid
     */
    TeachingSession create(CreateTeachingSessionCommand command);

    /**
     * @brief Creates a session, or returns empty when a resource is already booked.
     *
     * <p>This is the non-throwing form of {@link #create(CreateTeachingSessionCommand)}
     * used by pattern generation: an occurrence that clashes with an existing
     * reservation is skipped instead of aborting the whole term. Invalid input
     * (unknown offering or room) still raises, because it is not a conflict.</p>
     *
     * @param command offering, room, time range and creating account
     * @return the persisted session, or empty when a resource is already booked
     */
    java.util.Optional<TeachingSession> createIfAvailable(
            CreateTeachingSessionCommand command);

    /**
     * @brief Moves a session to a new room and range and rebooks its resources.
     *
     * <p>The target room, the assigned teachers and the groups are checked before
     * the current booking is released. A conflict therefore keeps the original
     * booking and the stored session unchanged.</p>
     *
     * @param command session, new room and new time range
     * @return the updated session
     * @throws com.dess.academic.exception.TeachingSessionNotFoundException when the
     *         session does not exist
     * @throws com.dess.academic.exception.TeachingSessionConflictException when the
     *         session is cancelled, its offering has no assigned teacher, or a target
     *         resource is already booked
     * @throws IllegalArgumentException when the room is unknown or the new range is
     *         invalid
     */
    TeachingSession reschedule(RescheduleTeachingSessionCommand command);

    /**
     * @brief Releases the booking and keeps the session, marked as cancelled.
     * @param sessionId session id
     * @param cancelledBy account that cancels the session
     * @throws com.dess.academic.exception.TeachingSessionNotFoundException when the
     *         session does not exist
     * @throws com.dess.academic.exception.TeachingSessionConflictException when the
     *         session is already cancelled
     */
    void cancel(UUID sessionId, String cancelledBy);

    /**
     * @param id session id
     * @return the stored session, or an empty result
     */
    Optional<TeachingSession> findById(UUID id);

    /**
     * @param courseOfferingId offering id
     * @return the sessions of the offering, earliest first
     */
    List<TeachingSession> findByOffering(UUID courseOfferingId);

    /**
     * @param day UTC calendar day of the session start
     * @return the sessions starting on that day, earliest first
     */
    List<TeachingSession> findByDay(LocalDate day);

    /**
     * @param patternId weekly pattern id
     * @return the sessions generated from that pattern, earliest first
     */
    List<TeachingSession> findByPattern(UUID patternId);
}
