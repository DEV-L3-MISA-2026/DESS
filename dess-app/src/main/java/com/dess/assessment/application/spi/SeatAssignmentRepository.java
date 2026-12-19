package com.dess.assessment.application.spi;

import java.util.List;
import java.util.UUID;

import com.dess.assessment.domain.SeatAssignment;

/**
 * @brief Persistence port for seat assignments.
 *
 * <p>The application layer uses this interface; the JPA adapter lives in the
 * infrastructure package.</p>
 */
public interface SeatAssignmentRepository
{
    /**
     * @param assignment assignment to insert or update
     * @return the stored assignment
     */
    SeatAssignment save(SeatAssignment assignment);

    /**
     * @param sessionId session id
     * @return that session's assignments, lowest seat number first
     */
    List<SeatAssignment> findBySessionId(UUID sessionId);

    /** Removes one candidate's seat; no-op when the candidate has none. */
    default void delete(UUID sessionId, long personId)
    {
        throw new UnsupportedOperationException("seat deletion is not supported");
    }
}
