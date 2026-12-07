package com.dess.academic.application.spi;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.academic.domain.TeachingSession;

/**
 * @brief Persistence port for teaching sessions.
 *
 * <p>The day and offering queries are the timetable data: a stored session is
 * visible through them and through {@link #findAll()}.</p>
 */
public interface TeachingSessionRepository
{
    /**
     * @param session session to insert or update
     * @return the stored session
     */
    TeachingSession save(TeachingSession session);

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
     * @param patternId pattern id
     * @return the sessions generated from that pattern, earliest first
     */
    List<TeachingSession> findByPattern(UUID patternId);

    /**
     * @return all stored sessions, cancelled ones included, newest first
     */
    List<TeachingSession> findAll();
}
