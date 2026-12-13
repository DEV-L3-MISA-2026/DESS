package com.dess.platform.export;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.domain.StudentGroup;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.people.domain.TeacherProfile;
import com.dess.platform.export.TimetableConstraints.GroupConstraint;
import com.dess.platform.export.TimetableConstraints.Interval;
import com.dess.platform.export.TimetableConstraints.RoomConstraint;
import com.dess.platform.export.TimetableConstraints.TeacherConstraint;
import com.dess.scheduling.application.AvailabilityService;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.ResourceRef;
import com.dess.scheduling.domain.Room;

/**
 * @brief Builds the timetable constraints document from application services.
 *
 * <p>The exporter is deliberately outside the teaching pattern and timetable
 * code: it only reads the current rooms, teachers and groups, then asks
 * {@link AvailabilityService} for their busy intervals. Generating a timetable
 * is a separate, later feature.</p>
 *
 * <p>Only active resources are exported. Inactive rooms, teachers and groups
 * cannot be scheduled, so they would add noise for a solver.</p>
 */
@ApplicationScoped
@Transactional
public class TimetableConstraintsExporter
{
    /** Default export window used by the download endpoint. */
    public static final int DEFAULT_DAYS = 7;

    /** Upper bound that keeps one export small and predictable. */
    public static final int MAX_RANGE_DAYS = 366;

    private final RoomService rooms;
    private final PeopleService people;
    private final StudentGroupService groups;
    private final GroupEnrollmentService enrollments;
    private final AvailabilityService availability;
    private final Clock clock;

    /** No-arg constructor required by CDI for client proxies. */
    protected TimetableConstraintsExporter()
    {
        this(null, null, null, null, null, null);
    }

    @Inject
    public TimetableConstraintsExporter(RoomService rooms, PeopleService people,
                                        StudentGroupService groups,
                                        GroupEnrollmentService enrollments,
                                        AvailabilityService availability)
    {
        this(rooms, people, groups, enrollments, availability, Clock.systemUTC());
    }

    TimetableConstraintsExporter(RoomService rooms, PeopleService people,
                                 StudentGroupService groups,
                                 GroupEnrollmentService enrollments,
                                 AvailabilityService availability, Clock clock)
    {
        this.rooms = rooms;
        this.people = people;
        this.groups = groups;
        this.enrollments = enrollments;
        this.availability = availability;
        this.clock = clock;
    }

    /**
     * @param from first day of the export, inclusive
     * @param to last day of the export, inclusive
     * @return the constraints snapshot for that date range
     * @throws IllegalArgumentException when a date is missing, the range is
     *         reversed, or it is longer than {@link #MAX_RANGE_DAYS}
     */
    public TimetableConstraints export(LocalDate from, LocalDate to)
    {
        if (from == null)
        {
            throw new IllegalArgumentException("from is required");
        }
        if (to == null)
        {
            throw new IllegalArgumentException("to is required");
        }
        if (to.isBefore(from))
        {
            throw new IllegalArgumentException("to must not be before from");
        }
        long days = ChronoUnit.DAYS.between(from, to) + 1;
        if (days > MAX_RANGE_DAYS)
        {
            throw new IllegalArgumentException(
                    "the export range must contain at most " + MAX_RANGE_DAYS + " days");
        }

        OffsetDateTime rangeStart = from.atStartOfDay(ZoneOffset.UTC).toOffsetDateTime();
        OffsetDateTime rangeEnd = to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toOffsetDateTime();

        List<RoomConstraint> roomConstraints = new ArrayList<>();
        for (Room room : rooms.findAll())
        {
            if (room.active())
            {
                roomConstraints.add(new RoomConstraint(room.id(), room.code(), room.name(),
                        room.capacity(), busy(ResourceRef.room(room.id()),
                                rangeStart, rangeEnd)));
            }
        }
        roomConstraints.sort(Comparator.comparing(RoomConstraint::code));

        List<TeacherData> teachers = new ArrayList<>();
        for (TeacherProfile profile : people.listTeachers())
        {
            people.findById(profile.personId())
                    .ifPresent(person -> teachers.add(new TeacherData(profile, person)));
        }
        teachers.sort(Comparator.comparing((TeacherData data) -> data.person().lastName(),
                        String.CASE_INSENSITIVE_ORDER)
                .thenComparing(data -> data.person().firstName(), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(data -> data.person().id()));
        List<TeacherConstraint> teacherConstraints = new ArrayList<>();
        for (TeacherData data : teachers)
        {
            Person person = data.person();
            teacherConstraints.add(new TeacherConstraint(person.id(),
                    ResourceRef.personId(person.id()).id(), person.firstName(),
                    person.lastName(), person.email(), data.profile().academicRank(),
                    busy(ResourceRef.personId(person.id()), rangeStart, rangeEnd)));
        }

        List<GroupConstraint> groupConstraints = new ArrayList<>();
        for (StudentGroup group : groups.listAll())
        {
            if (group.active())
            {
                int size = enrollments.listByGroupAndPeriod(group.id(),
                        group.academicPeriodId()).size();
                groupConstraints.add(new GroupConstraint(group.id(), group.code(),
                        group.name(), group.academicPeriodId(), size,
                        busy(ResourceRef.studentGroup(group.id()), rangeStart, rangeEnd)));
            }
        }
        groupConstraints.sort(Comparator.comparing(GroupConstraint::code));

        return new TimetableConstraints(TimetableConstraints.FORMAT,
                OffsetDateTime.now(clock).withOffsetSameInstant(ZoneOffset.UTC),
                from, to, roomConstraints, teacherConstraints, groupConstraints);
    }

    private List<Interval> busy(ResourceRef resource, OffsetDateTime from,
                                OffsetDateTime to)
    {
        return availability.findTaken(resource, from, to).stream()
                .map(interval -> new Interval(interval.startsAt(), interval.endsAt()))
                .toList();
    }

    private record TeacherData(TeacherProfile profile, Person person)
    {
    }
}
