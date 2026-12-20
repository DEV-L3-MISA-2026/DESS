package com.dess.assessment.domain;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.UUID;

/**
 * The real seat a candidate sits on, recorded by the professor on
 * the day. Separate from the proposed seat and from presence:
 * changing it never changes the roll call.
 */
public record ActualSeat(UUID sessionId, long personId, int seatNumber,
                         String updatedBy, OffsetDateTime updatedAt)
{
    public ActualSeat
    {
        Objects.requireNonNull(sessionId, "sessionId is required");
        Objects.requireNonNull(updatedAt, "updatedAt is required");
        if (seatNumber <= 0)
        {
            throw new IllegalArgumentException("seat number must be positive");
        }
        if (updatedBy == null || updatedBy.isBlank())
        {
            throw new IllegalArgumentException("updatedBy is required");
        }
        updatedAt = updatedAt.withOffsetSameInstant(ZoneOffset.UTC);
        updatedBy = updatedBy.trim();
    }
}
