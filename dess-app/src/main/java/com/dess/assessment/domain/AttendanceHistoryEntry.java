package com.dess.assessment.domain;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.UUID;

/**
 * One kept trace of the roll call: a mark, a correction with its
 * reason, a seat change with proposed and real seats, or the
 * closure. Who and when are always recorded.
 */
public record AttendanceHistoryEntry(UUID id, UUID sessionId, Long personId,
                                     String action, AttendanceStatus oldStatus,
                                     AttendanceStatus newStatus, Integer proposedSeat,
                                     Integer oldActualSeat, Integer newActualSeat,
                                     String reason, String actor,
                                     OffsetDateTime createdAt)
{
    public AttendanceHistoryEntry
    {
        Objects.requireNonNull(id, "id is required");
        Objects.requireNonNull(sessionId, "sessionId is required");
        Objects.requireNonNull(action, "action is required");
        Objects.requireNonNull(createdAt, "createdAt is required");
        if (actor == null || actor.isBlank())
        {
            throw new IllegalArgumentException("actor is required");
        }
        createdAt = createdAt.withOffsetSameInstant(ZoneOffset.UTC);
        actor = actor.trim();
        reason = reason == null ? "" : reason.trim();
    }

    public static AttendanceHistoryEntry of(UUID sessionId, Long personId, String action,
                                            AttendanceStatus oldStatus,
                                            AttendanceStatus newStatus,
                                            Integer proposedSeat, Integer oldActualSeat,
                                            Integer newActualSeat, String reason,
                                            String actor, OffsetDateTime at)
    {
        return new AttendanceHistoryEntry(UUID.randomUUID(), sessionId, personId, action,
                oldStatus, newStatus, proposedSeat, oldActualSeat, newActualSeat,
                reason, actor, at);
    }
}
