package com.dess.assessment.domain;

import java.util.Objects;
import java.util.UUID;

/**
 * One candidate's seat in one exam session.
 *
 * <p>A seat number is unique within the shared room plan. A candidate
 * holds at most one seat in a session; assigning again moves them.
 * Manual assignments are priority: automatic filling never moves them
 * and clearing automatic seats leaves them in place.</p>
 */
public record SeatAssignment(UUID sessionId, long personId, int seatNumber, Source source)
{
    public enum Source
    {
        MANUAL,
        AUTOMATIC
    }

    public SeatAssignment(UUID sessionId, long personId, int seatNumber)
    {
        this(sessionId, personId, seatNumber, Source.MANUAL);
    }

    public SeatAssignment
    {
        Objects.requireNonNull(sessionId, "sessionId is required");
        Objects.requireNonNull(source, "source is required");
        if (seatNumber <= 0)
        {
            throw new IllegalArgumentException("seat number must be positive");
        }
    }

    public boolean isManual()
    {
        return source == Source.MANUAL;
    }
}
