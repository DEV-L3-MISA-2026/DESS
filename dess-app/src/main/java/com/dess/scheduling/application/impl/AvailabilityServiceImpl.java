package com.dess.scheduling.application.impl;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import com.dess.scheduling.application.AvailabilityService;
import com.dess.scheduling.application.DayAvailability;
import com.dess.scheduling.application.spi.BookingSlotRepository;
import com.dess.scheduling.domain.ResourceRef;

/**
 * @brief Read-only day availability for rooms, teachers and groups.
 *
 * <p>One {@link BookingSlotRepository#findByResource} call serves one day
 * of one resource. The returned {@link DayAvailability} is immutable.</p>
 */
@ApplicationScoped
@Transactional
public class AvailabilityServiceImpl implements AvailabilityService
{
    private final BookingSlotRepository slots;

    @Inject
    public AvailabilityServiceImpl(BookingSlotRepository slots)
    {
        this.slots = slots;
    }

    @Override
    public DayAvailability find(ResourceRef resource, LocalDate day)
    {
        Objects.requireNonNull(resource, "resource is required");
        Objects.requireNonNull(day, "day is required");
        OffsetDateTime from = day.atStartOfDay(ZoneOffset.UTC).toOffsetDateTime();
        OffsetDateTime to = from.plusDays(1);
        return DayAvailability.of(day, slots.findByResource(resource.typeName(),
                resource.id(), from, to));
    }

    @Override
    public List<DayAvailability.Interval> findTaken(ResourceRef resource,
                                                    OffsetDateTime from, OffsetDateTime to)
    {
        Objects.requireNonNull(resource, "resource is required");
        Objects.requireNonNull(from, "from is required");
        Objects.requireNonNull(to, "to is required");
        if (!from.isBefore(to))
        {
            throw new IllegalArgumentException("from must be before to");
        }
        return DayAvailability.takenBetween(from, to, slots.findByResource(
                resource.typeName(), resource.id(), from, to));
    }
}
