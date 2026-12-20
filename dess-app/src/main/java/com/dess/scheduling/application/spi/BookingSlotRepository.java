package com.dess.scheduling.application.spi;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.scheduling.domain.BookingSlot;

public interface BookingSlotRepository
{
    BookingSlot save(BookingSlot slot);

    Optional<BookingSlot> findById(UUID id);

    List<BookingSlot> findByBookingId(UUID bookingId);

    boolean hasOverlap(String resourceType, UUID resourceId,
                       OffsetDateTime startsAt, OffsetDateTime endsAt);
    List<BookingSlot> findByResource(String resourceType, UUID resourceId,
                                     OffsetDateTime from, OffsetDateTime to);

    /** Serializes shared-room capacity checks for one room in the current transaction. */
    default void lockRoom(UUID roomId)
    {
    }

    /** Serializes person overlap checks in the current transaction. */
    default void lockPerson(UUID personResourceId)
    {
    }
}
