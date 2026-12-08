package com.dess.academic.domain;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.UUID;

/**
 * @brief One dated class meeting of a course offering.
 *
 * <p>The session owns the room and the time range. The room, the assigned
 * teachers and the groups of the offering are reserved through the scheduling
 * {@code BookingService} for the same half-open range [startsAt, endsAt).</p>
 *
 * <p>A cancelled session stays readable and keeps its audit fields, but it no
 * longer holds a booking. The status and the cancellation fields always agree:
 * a session is CANCELLED exactly when it names its canceller and instant.</p>
 */
public record TeachingSession(
        UUID id,
        UUID courseOfferingId,
        UUID roomId,
        OffsetDateTime startsAt,
        OffsetDateTime endsAt,
        OffsetDateTime createdAt,
        String createdBy,
        TeachingSessionStatus status,
        String cancelledBy,
        OffsetDateTime cancelledAt,
        UUID patternId)
{
    public TeachingSession
    {
        Objects.requireNonNull(id, "id is required");
        Objects.requireNonNull(courseOfferingId, "courseOfferingId is required");
        Objects.requireNonNull(roomId, "roomId is required");
        Objects.requireNonNull(startsAt, "startsAt is required");
        Objects.requireNonNull(endsAt, "endsAt is required");
        if (!startsAt.isBefore(endsAt))
        {
            throw new IllegalArgumentException("startsAt must be before endsAt");
        }
        Objects.requireNonNull(createdAt, "createdAt is required");
        if (createdBy == null || createdBy.isBlank())
        {
            throw new IllegalArgumentException("createdBy is required");
        }
        if (createdBy.length() > 200)
        {
            throw new IllegalArgumentException("createdBy must contain at most 200 characters");
        }
        Objects.requireNonNull(status, "status is required");
        if (cancelledBy != null)
        {
            cancelledBy = cancelledBy.trim();
            if (cancelledBy.isBlank())
            {
                throw new IllegalArgumentException("cancelledBy must not be blank");
            }
            if (cancelledBy.length() > 200)
            {
                throw new IllegalArgumentException(
                        "cancelledBy must contain at most 200 characters");
            }
        }
        if ((cancelledBy == null) != (cancelledAt == null))
        {
            throw new IllegalArgumentException("cancelledBy and cancelledAt go together");
        }
        if ((status == TeachingSessionStatus.CANCELLED) != (cancelledBy != null))
        {
            throw new IllegalArgumentException(
                    "a cancelled session names its canceller, an active one does not");
        }

        startsAt = startsAt.withOffsetSameInstant(ZoneOffset.UTC);
        endsAt = endsAt.withOffsetSameInstant(ZoneOffset.UTC);
        createdAt = createdAt.withOffsetSameInstant(ZoneOffset.UTC);
        createdBy = createdBy.trim();
        if (cancelledAt != null)
        {
            cancelledAt = cancelledAt.withOffsetSameInstant(ZoneOffset.UTC);
        }
    }

    /**
     * @param courseOfferingId offering taught by this session
     * @param roomId room that the session reserves
     * @param startsAt inclusive start of the range
     * @param endsAt exclusive end of the range
     * @param createdBy account that creates the session
     * @return a new active session stamped now in UTC
     */
    public static TeachingSession create(UUID courseOfferingId, UUID roomId,
                                         OffsetDateTime startsAt, OffsetDateTime endsAt,
                                         String createdBy)
    {
        return create(courseOfferingId, roomId, startsAt, endsAt, createdBy, null);
    }

    /**
     * @param courseOfferingId offering taught by this session
     * @param roomId room that the session reserves
     * @param startsAt inclusive start of the range
     * @param endsAt exclusive end of the range
     * @param createdBy account that creates the session
     * @param patternId weekly pattern that generated the session, or null
     * @return a new active session stamped now in UTC
     */
    public static TeachingSession create(UUID courseOfferingId, UUID roomId,
                                         OffsetDateTime startsAt, OffsetDateTime endsAt,
                                         String createdBy, UUID patternId)
    {
        return new TeachingSession(UUID.randomUUID(), courseOfferingId, roomId,
                startsAt, endsAt, OffsetDateTime.now(ZoneOffset.UTC), createdBy,
                TeachingSessionStatus.ACTIVE, null, null, patternId);
    }

    /**
     * @param cancelledBy account that cancels the session
     * @param cancelledAt cancellation instant
     * @return a copy marked CANCELLED
     */
    public TeachingSession cancelled(String cancelledBy, OffsetDateTime cancelledAt)
    {
        return new TeachingSession(id, courseOfferingId, roomId, startsAt, endsAt,
                createdAt, createdBy, TeachingSessionStatus.CANCELLED,
                cancelledBy, cancelledAt, patternId);
    }

    /**
     * @param roomId new room
     * @param startsAt inclusive start of the new range
     * @param endsAt exclusive end of the new range
     * @return a copy in the new room and range, keeping the identity and creator
     */
    public TeachingSession movedTo(UUID roomId, OffsetDateTime startsAt,
                                   OffsetDateTime endsAt)
    {
        return new TeachingSession(id, courseOfferingId, roomId, startsAt, endsAt,
                createdAt, createdBy, status, cancelledBy, cancelledAt, patternId);
    }

    /** @return true when the session was cancelled */
    public boolean isCancelled()
    {
        return status == TeachingSessionStatus.CANCELLED;
    }

    /**
     * @param other another session
     * @return true when the half-open ranges overlap
     */
    public boolean overlaps(TeachingSession other)
    {
        Objects.requireNonNull(other, "other is required");
        return startsAt.isBefore(other.endsAt) && endsAt.isAfter(other.startsAt);
    }
}
