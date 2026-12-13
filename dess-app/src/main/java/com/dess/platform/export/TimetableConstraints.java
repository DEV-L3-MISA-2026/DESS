package com.dess.platform.export;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * @brief Machine-readable constraints for a future timetable solver.
 *
 * <p>The document lists the active rooms, teachers and student groups and the
 * intervals in which each one is already booked. It is a read-only snapshot:
 * it neither generates nor changes a timetable.</p>
 *
 * <p>All instants are UTC and all intervals are half open,
 * {@code [startsAt, endsAt)}. A resource is available outside its busy
 * intervals. The class is independent of the web layer so the serializer and
 * the exporter can be tested without a container.</p>
 */
public record TimetableConstraints(
        String format,
        OffsetDateTime generatedAt,
        LocalDate from,
        LocalDate to,
        List<RoomConstraint> rooms,
        List<TeacherConstraint> teachers,
        List<GroupConstraint> groups)
{
    /** Versioned format identifier understood by a solver. */
    public static final String FORMAT = "dess.timetable-constraints/v1";

    public TimetableConstraints
    {
        Objects.requireNonNull(format, "format is required");
        Objects.requireNonNull(generatedAt, "generatedAt is required");
        Objects.requireNonNull(from, "from is required");
        Objects.requireNonNull(to, "to is required");
        if (to.isBefore(from))
        {
            throw new IllegalArgumentException("to must not be before from");
        }
        rooms = List.copyOf(rooms);
        teachers = List.copyOf(teachers);
        groups = List.copyOf(groups);
    }

    /** One room and the intervals in which it is already booked. */
    public record RoomConstraint(UUID id, String code, String name, int capacity,
                                 List<Interval> busy)
    {
        public RoomConstraint
        {
            Objects.requireNonNull(id, "id is required");
            Objects.requireNonNull(code, "code is required");
            Objects.requireNonNull(name, "name is required");
            if (capacity <= 0)
            {
                throw new IllegalArgumentException("capacity must be positive");
            }
            busy = List.copyOf(busy);
        }
    }

    /**
     * One teacher and the intervals in which they are already booked.
     *
     * <p>{@code resourceId} is the identifier used by the booking tables, so a
     * solver can match a booking slot to this teacher.</p>
     */
    public record TeacherConstraint(long personId, UUID resourceId, String firstName,
                                    String lastName, String email, String academicRank,
                                    List<Interval> busy)
    {
        public TeacherConstraint
        {
            if (personId <= 0)
            {
                throw new IllegalArgumentException("personId must be positive");
            }
            Objects.requireNonNull(resourceId, "resourceId is required");
            Objects.requireNonNull(firstName, "firstName is required");
            Objects.requireNonNull(lastName, "lastName is required");
            Objects.requireNonNull(email, "email is required");
            Objects.requireNonNull(academicRank, "academicRank is required");
            busy = List.copyOf(busy);
        }
    }

    /** One student group, its current size and its busy intervals. */
    public record GroupConstraint(UUID id, String code, String name, long academicPeriodId,
                                  int size, List<Interval> busy)
    {
        public GroupConstraint
        {
            Objects.requireNonNull(id, "id is required");
            Objects.requireNonNull(code, "code is required");
            Objects.requireNonNull(name, "name is required");
            if (academicPeriodId <= 0)
            {
                throw new IllegalArgumentException("academicPeriodId must be positive");
            }
            if (size < 0)
            {
                throw new IllegalArgumentException("size must not be negative");
            }
            busy = List.copyOf(busy);
        }
    }

    /** @brief A half-open UTC range: [startsAt, endsAt). */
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
