package com.dess.assessment.domain;

import java.util.Objects;
import java.util.UUID;

/**
 * One candidate's seat in one exam session.
 *
 * <p>A seat number is unique within a session: no seat is assigned twice.
 * A candidate holds at most one seat in a session; assigning again moves
 * them to the free seat.</p>
 */
public record SeatAssignment(UUID sessionId, long personId, int seatNumber)
{
    public SeatAssignment
    {
        Objects.requireNonNull(sessionId, "sessionId is required");
        if (seatNumber <= 0)
        {
            throw new IllegalArgumentException("seat number must be positive");
        }
    }
}
