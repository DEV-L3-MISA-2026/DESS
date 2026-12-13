package com.dess.scheduling.application;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import com.dess.scheduling.domain.BookingSlot;
import com.dess.scheduling.domain.BookingStatus;

/**
 * Read-only occupancy of one resource for one day in UTC.
 *
 * <p>Intervals are half open: a booking ending at 10:00 frees the resource
 * from 10:00. Taken intervals that touch or overlap are merged, so the free
 * intervals are the exact complement inside the day.</p>
 */
public record DayAvailability(LocalDate day, List<Interval> taken, List<Interval> free)
{
    public DayAvailability
    {
        Objects.requireNonNull(day, "day is required");
        Objects.requireNonNull(taken, "taken is required");
        Objects.requireNonNull(free, "free is required");
        taken = List.copyOf(taken);
        free = List.copyOf(free);
    }

    /**
     * Builds the day model from the active slots of one resource. Slots
     * that start before the day or end after it are clipped.
     */
    public static DayAvailability of(LocalDate day, List<BookingSlot> slots)
    {
        Objects.requireNonNull(day, "day is required");
        Objects.requireNonNull(slots, "slots is required");

        OffsetDateTime dayStart = day.atStartOfDay(ZoneOffset.UTC).toOffsetDateTime();
        OffsetDateTime dayEnd = dayStart.plusDays(1);

        List<Interval> taken = takenBetween(dayStart, dayEnd, slots);

        List<Interval> free = new ArrayList<>();
        OffsetDateTime cursor = dayStart;
        for (Interval interval : taken)
        {
            if (cursor.isBefore(interval.startsAt()))
            {
                free.add(new Interval(cursor, interval.startsAt()));
            }
            cursor = interval.endsAt();
        }
        if (cursor.isBefore(dayEnd))
        {
            free.add(new Interval(cursor, dayEnd));
        }
        return new DayAvailability(day, taken, free);
    }

    /**
     * Merges the active slots of one resource inside a half-open range.
     *
     * <p>Slots that start before {@code from} or end after {@code to} are
     * clipped. Touching and overlapping slots become one interval, so the
     * result is ordered and disjoint. Cancelled slots are ignored.</p>
     *
     * @param from inclusive start of the range
     * @param to exclusive end of the range
     * @param slots slots of the resource that intersect the range
     * @return the taken intervals, ordered and disjoint
     */
    public static List<Interval> takenBetween(OffsetDateTime from, OffsetDateTime to,
                                              List<BookingSlot> slots)
    {
        Objects.requireNonNull(from, "from is required");
        Objects.requireNonNull(to, "to is required");
        Objects.requireNonNull(slots, "slots is required");
        if (!from.isBefore(to))
        {
            throw new IllegalArgumentException("from must be before to");
        }

        List<BookingSlot> ordered = slots.stream()
                .filter(slot -> slot.status() == BookingStatus.ACTIVE)
                .sorted(Comparator.comparing(BookingSlot::startsAt))
                .toList();

        List<Interval> taken = new ArrayList<>();
        for (BookingSlot slot : ordered)
        {
            OffsetDateTime start = slot.startsAt().isBefore(from) ? from : slot.startsAt();
            OffsetDateTime end = slot.endsAt().isAfter(to) ? to : slot.endsAt();
            if (!start.isBefore(end))
            {
                continue;
            }
            if (!taken.isEmpty() && !start.isAfter(taken.get(taken.size() - 1).endsAt()))
            {
                Interval last = taken.remove(taken.size() - 1);
                taken.add(new Interval(last.startsAt(),
                        end.isAfter(last.endsAt()) ? end : last.endsAt()));
            }
            else
            {
                taken.add(new Interval(start, end));
            }
        }
        return taken;
    }

    /** @brief A half-open time range: [startsAt, endsAt). */
    public record Interval(OffsetDateTime startsAt, OffsetDateTime endsAt)
    {
        public Interval
        {
            Objects.requireNonNull(startsAt, "startsAt is required");
            Objects.requireNonNull(endsAt, "endsAt is required");
            if (!startsAt.isBefore(endsAt))
            {
                throw new IllegalArgumentException("startsAt must be before endsAt");
            }
        }
    }
}
