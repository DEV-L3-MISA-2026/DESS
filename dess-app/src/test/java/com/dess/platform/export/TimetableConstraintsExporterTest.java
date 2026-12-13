package com.dess.platform.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.domain.GroupEnrollment;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.infrastructure.StudentGroupRepository;
import com.dess.people.application.CreateStudentCommand;
import com.dess.people.application.CreateTeacherCommand;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.people.domain.TeacherProfile;
import com.dess.platform.export.TimetableConstraints.Interval;
import com.dess.scheduling.application.AvailabilityService;
import com.dess.scheduling.application.DayAvailability;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.ResourceRef;
import com.dess.scheduling.domain.Room;

class TimetableConstraintsExporterTest
{
    private static final LocalDate FROM = LocalDate.of(2026, 12, 14);
    private static final LocalDate TO = LocalDate.of(2026, 12, 20);
    private static final OffsetDateTime GENERATED_AT =
            OffsetDateTime.parse("2026-12-13T15:00:00Z");

    private final FakeRoomService rooms = new FakeRoomService();
    private final FakePeopleService people = new FakePeopleService();
    private final FakeAvailabilityService availability = new FakeAvailabilityService();
    private final FakeGroupEnrollments enrollments = new FakeGroupEnrollments();
    private final List<StudentGroup> groups = new ArrayList<>();

    private TimetableConstraintsExporter exporter()
    {
        StudentGroupRepository repository = new StudentGroupRepository()
        {
            @Override
            public List<StudentGroup> findAll()
            {
                return List.copyOf(groups);
            }
        };
        StudentGroupService groupService = new StudentGroupService(repository);
        return new TimetableConstraintsExporter(rooms, people, groupService,
                enrollments, availability,
                Clock.fixed(Instant.parse("2026-12-13T15:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void exportsActiveResourcesSortedWithTheirBusyIntervals()
    {
        Room activeRoom = rooms.add(new Room(UUID.randomUUID(), "B202", "Salle B", 40));
        rooms.add(new Room(UUID.randomUUID(), "A101", "Salle A", 120));
        rooms.add(new Room(UUID.randomUUID(), "OLD", "Ancienne salle", 20).deactivate());

        people.add(new Person(2L, "zoe@example.org", "Zola", "Zoé", true),
                new TeacherProfile(2L, "Professor"));
        people.add(new Person(1L, "alice@example.org", "Ada", "Alice", true),
                new TeacherProfile(1L, "Assistant"));
        people.add(new Person(3L, "left@example.org", "Gone", "Guy", false),
                new TeacherProfile(3L, "Professor"));

        UUID groupB = UUID.randomUUID();
        UUID groupA = UUID.randomUUID();
        groups.add(new StudentGroup(UUID.randomUUID(), "OLD", "Ancienne classe", "unit",
                1L, false, Instant.parse("2026-09-01T00:00:00Z")));
        groups.add(new StudentGroup(groupB, "L3-B", "Licence B", "unit", 1L, true,
                Instant.parse("2026-09-01T00:00:00Z")));
        groups.add(new StudentGroup(groupA, "L3-A", "Licence A", "unit", 1L, true,
                Instant.parse("2026-09-01T00:00:00Z")));

        availability.add(ResourceRef.room(activeRoom.id()), interval("2026-12-15T08:00:00Z",
                "2026-12-15T10:00:00Z"));
        availability.add(ResourceRef.personId(1L), interval("2026-12-16T13:00:00Z",
                "2026-12-16T15:00:00Z"));
        availability.add(ResourceRef.studentGroup(groupA), interval("2026-12-17T09:00:00Z",
                "2026-12-17T11:00:00Z"));

        enrollments.add(groupA, 12, 1L);

        TimetableConstraints constraints = exporter().export(FROM, TO);

        assertEquals(TimetableConstraints.FORMAT, constraints.format());
        assertEquals(GENERATED_AT, constraints.generatedAt());
        assertEquals(FROM, constraints.from());
        assertEquals(TO, constraints.to());

        assertEquals(List.of("A101", "B202"),
                constraints.rooms().stream().map(TimetableConstraints.RoomConstraint::code)
                        .toList());
        assertEquals(120, constraints.rooms().get(0).capacity());
        assertTrue(constraints.rooms().get(0).busy().isEmpty());
        assertEquals(List.of(new Interval(
                        OffsetDateTime.parse("2026-12-15T08:00:00Z"),
                        OffsetDateTime.parse("2026-12-15T10:00:00Z"))),
                constraints.rooms().get(1).busy());

        assertEquals(List.of(1L, 2L),
                constraints.teachers().stream()
                        .map(TimetableConstraints.TeacherConstraint::personId).toList());
        assertEquals("Ada", constraints.teachers().get(0).lastName());
        assertEquals(ResourceRef.personId(1L).id(),
                constraints.teachers().get(0).resourceId());
        assertEquals("Assistant", constraints.teachers().get(0).academicRank());
        assertEquals(1, constraints.teachers().get(0).busy().size());

        assertEquals(List.of("L3-A", "L3-B"),
                constraints.groups().stream().map(TimetableConstraints.GroupConstraint::code)
                        .toList());
        assertEquals(12, constraints.groups().get(0).size());
        assertEquals(0, constraints.groups().get(1).size());
        assertEquals(1, constraints.groups().get(0).busy().size());
    }

    @Test
    void dropsTeachersWhosePersonCannotBeRead()
    {
        people.addTeacherWithoutPerson(new TeacherProfile(9L, "Professor"));

        TimetableConstraints constraints = exporter().export(FROM, TO);

        assertTrue(constraints.teachers().isEmpty());
    }

    @Test
    void rejectsMissingReversedAndTooLongRanges()
    {
        TimetableConstraintsExporter exporter = exporter();

        assertThrows(IllegalArgumentException.class, () -> exporter.export(null, TO));
        assertThrows(IllegalArgumentException.class, () -> exporter.export(FROM, null));
        assertThrows(IllegalArgumentException.class,
                () -> exporter.export(TO, FROM));
        assertThrows(IllegalArgumentException.class,
                () -> exporter.export(FROM, FROM.plusDays(366)));
        assertEquals(366, TimetableConstraintsExporter.MAX_RANGE_DAYS);
    }

    private static Interval interval(String startsAt, String endsAt)
    {
        return new Interval(OffsetDateTime.parse(startsAt), OffsetDateTime.parse(endsAt));
    }

    private static final class FakeRoomService implements RoomService
    {
        private final List<Room> all = new ArrayList<>();

        Room add(Room room)
        {
            all.add(room);
            return room;
        }

        @Override
        public Room create(String code, String name, int capacity)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public Room update(UUID id, String name, int capacity)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public Room deactivate(UUID id)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public Room activate(UUID id)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public Optional<Room> findById(UUID id)
        {
            return all.stream().filter(room -> room.id().equals(id)).findFirst();
        }

        @Override
        public Optional<Room> findByCode(String code)
        {
            return all.stream().filter(room -> room.code().equals(code)).findFirst();
        }

        @Override
        public List<Room> findAll()
        {
            return List.copyOf(all);
        }
    }

    private static final class FakePeopleService implements PeopleService
    {
        private final Map<Long, Person> people = new LinkedHashMap<>();
        private final Map<Long, TeacherProfile> teachers = new LinkedHashMap<>();

        void add(Person person, TeacherProfile teacher)
        {
            people.put(person.id(), person);
            teachers.put(teacher.personId(), teacher);
        }

        void addTeacherWithoutPerson(TeacherProfile teacher)
        {
            teachers.put(teacher.personId(), teacher);
        }

        @Override
        public StudentProfile createStudent(CreateStudentCommand command)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public TeacherProfile createTeacher(CreateTeacherCommand command)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public Optional<Person> findById(long id)
        {
            return Optional.ofNullable(people.get(id));
        }

        @Override
        public Optional<Person> findByEmail(String email)
        {
            return people.values().stream()
                    .filter(person -> person.email().equalsIgnoreCase(email)).findFirst();
        }

        @Override
        public List<StudentProfile> listStudents()
        {
            return List.of();
        }

        @Override
        public List<TeacherProfile> listTeachers()
        {
            return teachers.values().stream()
                    .filter(teacher -> people.containsKey(teacher.personId())
                            && people.get(teacher.personId()).active())
                    .toList();
        }

        @Override
        public boolean teacherExists(long id)
        {
            return teachers.containsKey(id);
        }

        @Override
        public boolean studentExists(long id)
        {
            return false;
        }
    }

    private static final class FakeAvailabilityService implements AvailabilityService
    {
        private final Map<ResourceRef, List<DayAvailability.Interval>> taken =
                new LinkedHashMap<>();

        void add(ResourceRef resource, Interval interval)
        {
            taken.computeIfAbsent(resource, key -> new ArrayList<>())
                    .add(new DayAvailability.Interval(interval.startsAt(), interval.endsAt()));
        }

        @Override
        public DayAvailability find(ResourceRef resource, LocalDate day)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public List<DayAvailability.Interval> findTaken(ResourceRef resource,
                                                        OffsetDateTime from,
                                                        OffsetDateTime to)
        {
            return List.copyOf(taken.getOrDefault(resource, List.of()));
        }
    }

    private static final class FakeGroupEnrollments implements GroupEnrollmentService
    {
        private final Map<UUID, Integer> sizes = new LinkedHashMap<>();

        void add(UUID groupId, int size, long periodId)
        {
            sizes.put(groupId, size);
        }

        @Override
        public GroupEnrollment enroll(long studentId, UUID groupId, long periodId)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public void leave(UUID enrollmentId)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public GroupEnrollment get(UUID enrollmentId)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public List<GroupEnrollment> listByGroupAndPeriod(UUID groupId, long periodId)
        {
            int size = sizes.getOrDefault(groupId, 0);
            List<GroupEnrollment> members = new ArrayList<>();
            for (int index = 1; index <= size; index++)
            {
                members.add(GroupEnrollment.create(index, groupId, periodId));
            }
            return members;
        }

        @Override
        public List<GroupEnrollment> listAllByGroupAndPeriod(UUID groupId, long periodId)
        {
            return listByGroupAndPeriod(groupId, periodId);
        }

        @Override
        public List<GroupEnrollment> listByStudent(long studentId)
        {
            return List.of();
        }
    }
}
