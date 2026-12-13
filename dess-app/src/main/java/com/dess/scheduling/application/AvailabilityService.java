package com.dess.scheduling.application;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import com.dess.scheduling.domain.ResourceRef;

/**
 * Read-only availability of a scheduling resource for one UTC day.
 *
 * <p>The timetable view asks for one resource at a time: a room, a teacher
 * or a student group. Each call is served by one query over the booking
 * slots; the scheduling module never reads another module's tables.</p>
 */
public interface AvailabilityService
{
    /** @return the taken and free intervals of the resource on the day */
    DayAvailability find(ResourceRef resource, LocalDate day);

    /**
     * Returns the taken intervals of one resource inside a half-open range.
     * The export needs a whole date range without querying each day.
     *
     * @param resource room, teacher or student group
     * @param from inclusive start in UTC
     * @param to exclusive end in UTC
     * @return active bookings clipped to the range, merged when they touch
     */
    List<DayAvailability.Interval> findTaken(ResourceRef resource,
                                             OffsetDateTime from, OffsetDateTime to);

    default DayAvailability findRoom(UUID roomId, LocalDate day)
    {
        return find(ResourceRef.room(roomId), day);
    }

    default DayAvailability findTeacher(long personId, LocalDate day)
    {
        return find(ResourceRef.personId(personId), day);
    }

    default DayAvailability findStudentGroup(UUID groupId, LocalDate day)
    {
        return find(ResourceRef.studentGroup(groupId), day);
    }
}
