package com.dess.scheduling.domain;

import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

/** @brief A time range reserved for one concrete resource. */
public record BookingSlot(
        UUID id,
        UUID bookingId,
        String ownerType,
        String resourceType,
        UUID resourceId,
        OffsetDateTime startsAt,
        OffsetDateTime endsAt,
        BookingStatus status,
        int requiredCapacity)
{
    public BookingSlot(UUID id, UUID bookingId, String resourceType, UUID resourceId,
                       OffsetDateTime startsAt, OffsetDateTime endsAt, BookingStatus status)
    {
        this(id, bookingId, OwnerType.SESSION.name(), resourceType, resourceId,
                startsAt, endsAt, status, 0);
    }

    public BookingSlot
    {
        Objects.requireNonNull(id, "id is required");
        Objects.requireNonNull(bookingId, "bookingId is required");
        if (ownerType == null || ownerType.isBlank())
        {
            throw new IllegalArgumentException("ownerType is required");
        }
        OwnerType.parse(ownerType);
        if (resourceType == null || resourceType.isBlank())
        {
            throw new IllegalArgumentException("resourceType is required");
        }
        if (resourceType.length() > 30)
        {
            throw new IllegalArgumentException("resourceType must contain at most 30 characters");
        }
        Objects.requireNonNull(resourceId, "resourceId is required");
        Objects.requireNonNull(startsAt, "startsAt is required");
        Objects.requireNonNull(endsAt, "endsAt is required");
        if (!startsAt.isBefore(endsAt))
        {
            throw new IllegalArgumentException("startsAt must be before endsAt");
        }
        Objects.requireNonNull(status, "status is required");
        if (requiredCapacity < 0)
        {
            throw new IllegalArgumentException("requiredCapacity cannot be negative");
        }
    }

    public static BookingSlot create(UUID bookingId, String resourceType, UUID resourceId,
                                     OffsetDateTime startsAt, OffsetDateTime endsAt)
    {
        return create(bookingId, OwnerType.SESSION.name(), resourceType, resourceId,
                startsAt, endsAt, 0);
    }

    public static BookingSlot create(UUID bookingId, String ownerType, String resourceType,
                                     UUID resourceId, OffsetDateTime startsAt,
                                     OffsetDateTime endsAt, int requiredCapacity)
    {
        return new BookingSlot(UUID.randomUUID(), bookingId, ownerType, resourceType, resourceId,
                startsAt, endsAt, BookingStatus.ACTIVE, requiredCapacity);
    }

    public BookingSlot withRequiredCapacity(int newRequiredCapacity)
    {
        return new BookingSlot(id, bookingId, ownerType, resourceType, resourceId,
                startsAt, endsAt, status, newRequiredCapacity);
    }

    public BookingSlot cancel()
    {
        return new BookingSlot(id, bookingId, ownerType, resourceType, resourceId,
                startsAt, endsAt, BookingStatus.CANCELLED, requiredCapacity);
    }
}
