package com.dess.platform.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.academic.application.CourseOfferingService;
import com.dess.academic.application.CourseService;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.application.CreateCourseCommand;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.infrastructure.StudentGroupRepository;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.CreateAssessmentCommand;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.platform.api.SearchResource.SearchOutcome;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Room;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.SessionUser;

class SearchResourceTest
{
    private FakeCourseService courses;
    private FakeAssessmentService assessments;
    private FakeRoomService rooms;
    private SearchResource resource;

    @BeforeEach
    void setUp()
    {
        courses = new FakeCourseService();
        assessments = new FakeAssessmentService();
        rooms = new FakeRoomService();
        resource = new SearchResource(courses, assessments, rooms, people(), null);
    }

    @Test
    void emptyQueryReturnsNoRow()
    {
        SearchOutcome outcome = resource.searchCourses("   ", 20, professor());

        assertEquals(200, outcome.status());
        assertTrue(outcome.suggestions().isEmpty());
    }

    @Test
    void matchesCodeAndTitleCaseInsensitively()
    {
        SearchOutcome outcome = resource.searchCourses("algo", 20, professor());

        assertEquals(200, outcome.status());
        assertEquals(2, outcome.suggestions().size());
        assertEquals("Algorithms", outcome.suggestions().get(0).label());
    }

    @Test
    void limitIsCapped()
    {
        SearchOutcome outcome = resource.searchCourses("course", 500, professor());

        assertEquals(200, outcome.status());
        assertTrue(outcome.suggestions().size() <= SearchResource.MAX_LIMIT);
    }

    @Test
    void limitBelowOneReturnsOneRow()
    {
        SearchOutcome outcome = resource.searchCourses("algo", 0, professor());

        assertEquals(200, outcome.status());
        assertEquals(1, outcome.suggestions().size());
    }

    @Test
    void academicReaderIsAcceptedForCourses()
    {
        SessionUser reader = SessionUser.from(new UserAccount("u-2", "reader",
                "Reader", "hash", true,
                Set.of(RoleCatalog.forModule("academic", false))));

        assertEquals(200, resource.searchCourses("algo", 20, reader).status());
    }

    @Test
    void accountWithoutReadPermissionIsRefused()
    {
        SessionUser guard = SessionUser.from(new UserAccount("u-3", "guard",
                "Guard", "hash", true,
                Set.of(RoleCatalog.forModule("security", false))));

        SearchOutcome outcome = resource.searchCourses("algo", 20, guard);

        assertEquals(403, outcome.status());
        assertEquals("FORBIDDEN", outcome.error().code());
    }

    @Test
    void missingSessionIsUnauthorized()
    {
        SearchOutcome outcome = resource.searchCourses("algo", 20, null);

        assertEquals(401, outcome.status());
        assertEquals("UNAUTHORIZED", outcome.error().code());
    }

    @Test
    void assessmentsMatchTitleAndSkipInactive()
    {
        SearchOutcome outcome = resource.searchAssessments("algo", 20, professor());

        assertEquals(200, outcome.status());
        assertEquals(1, outcome.suggestions().size());
        assertEquals("Examen Algorithmique (120 min)", outcome.suggestions().get(0).label());
    }

    @Test
    void assessmentsNeedAssessmentRead()
    {
        SessionUser academicOnly = SessionUser.from(new UserAccount("u-4", "acad",
                "Acad", "hash", true,
                Set.of(RoleCatalog.forModule("academic", false))));

        assertEquals(403, resource.searchAssessments("algo", 20, academicOnly).status());
    }

    @Test
    void roomsMatchCodeAndName()
    {
        SearchOutcome outcome = resource.searchRooms("exam", 20, professor());

        assertEquals(200, outcome.status());
        assertEquals(2, outcome.suggestions().size());
        assertEquals("UA-EXAM-01 - Salle examen 01 (30)",
                outcome.suggestions().get(0).label());
    }

    @Test
    void roomsAcceptSchedulingRead()
    {
        SessionUser scheduler = SessionUser.from(new UserAccount("u-5", "sched",
                "Sched", "hash", true,
                Set.of(RoleCatalog.forModule("scheduling", false))));

        assertEquals(200, resource.searchRooms("exam", 20, scheduler).status());
    }

    @Test
    void studentsMatchEveryTypedWordInAnyOrder()
    {
        SearchOutcome outcome = resource.searchStudents("ada lovel", 20, professor());
        SearchOutcome reversed = resource.searchStudents("Lovelace Ada", 20, professor());

        assertEquals(200, outcome.status());
        assertEquals(List.of(new SearchResource.Suggestion("101", "Lovelace Ada — REG-101")),
                outcome.suggestions());
        assertEquals(outcome.suggestions(), reversed.suggestions());
    }

    @Test
    void studentsMatchTheRegistrationNumber()
    {
        SearchOutcome outcome = resource.searchStudents("reg-10", 20, professor());

        assertEquals(List.of("Hopper Grace — REG-102", "Lovelace Ada — REG-101"),
                outcome.suggestions().stream().map(SearchResource.Suggestion::label).toList());
    }

    @Test
    void inactiveStudentsAreNotSuggested()
    {
        assertTrue(resource.searchStudents("turing", 20, professor()).suggestions().isEmpty());
    }

    @Test
    void emptyStudentQueryReturnsNoRow()
    {
        assertTrue(resource.searchStudents("  ", 20, professor()).suggestions().isEmpty());
    }

    @Test
    void studentAccountCannotListOtherStudents()
    {
        SessionUser student = SessionUser.from(new UserAccount("u-6", "stud", "Stud",
                "hash", true, Set.of(RoleCatalog.student())));

        SearchOutcome outcome = resource.searchStudents("ada", 20, student);

        assertEquals(403, outcome.status());
        assertTrue(outcome.suggestions().isEmpty());
    }

    @Test
    void academicWriterMaySearchStudentsToEnrollThem()
    {
        SessionUser academicWriter = SessionUser.from(new UserAccount("u-7", "acadw",
                "AcadW", "hash", true, Set.of(RoleCatalog.forModule("academic", true))));

        assertEquals(200, resource.searchStudents("ada", 20, academicWriter).status());
    }

    private static PeopleService people()
    {
        Map<Long, Person> persons = Map.of(
                101L, new Person(101L, "ada@example.org", "Lovelace", "Ada", true),
                102L, new Person(102L, "grace@example.org", "Hopper", "Grace", true),
                103L, new Person(103L, "alan@example.org", "Turing", "Alan", false));
        List<StudentProfile> profiles = List.of(new StudentProfile(101L, "REG-101"),
                new StudentProfile(102L, "REG-102"), new StudentProfile(103L, "REG-103"));

        return (PeopleService) Proxy.newProxyInstance(PeopleService.class.getClassLoader(),
                new Class<?>[]{PeopleService.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "listStudents" -> profiles;
                    case "findById" -> Optional.ofNullable(persons.get((Long) args[0]));
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    @Test
    void anInactiveRoomIsNeverSuggested()
    {
        SearchOutcome outcome = resource.searchRooms("fermée", 20, professor());

        assertEquals(200, outcome.status());
        assertEquals(List.of(), outcome.suggestions());
    }

    @Test
    void offeringsMatchEveryTypedWordAndShowNamesNotCodes()
    {
        SearchResource search = offeringSearch();

        SearchOutcome outcome = search.searchOfferings("algorithms groupe", 20, professor());

        assertEquals(200, outcome.status());
        assertEquals(1, outcome.suggestions().size());
        assertTrue(outcome.suggestions().get(0).label().startsWith("Algorithms \u00b7 Groupe A \u00b7 2026-2027"),
                outcome.suggestions().get(0).label());
        assertEquals(List.of(), search.searchOfferings("algorithms zzz", 20, professor()).suggestions());
        assertEquals(List.of(), search.searchOfferings("CS101", 20, professor()).suggestions());
    }

    @Test
    void offeringsNeedSchedulingOrAcademicRead()
    {
        SessionUser guard = SessionUser.from(new UserAccount("u-3", "guard",
                "Guard", "hash", true,
                Set.of(RoleCatalog.forModule("security", false))));
        SessionUser scheduler = SessionUser.from(new UserAccount("u-5", "sched",
                "Sched", "hash", true,
                Set.of(RoleCatalog.forModule("scheduling", false))));

        assertEquals(403, offeringSearch().searchOfferings("algo", 20, guard).status());
        assertEquals(200, offeringSearch().searchOfferings("algo", 20, scheduler).status());
    }

    private SearchResource offeringSearch()
    {
        StudentGroup group = new StudentGroup("L3-A", "Groupe A", "unit-1", 1L);
        Course algorithms = courses.list().get(0);
        CourseOffering offering = new CourseOffering(UUID.randomUUID(), algorithms.id(), 1L,
                List.of(group.id()), Instant.now());
        CourseOfferingService offerings = (CourseOfferingService) Proxy.newProxyInstance(
                CourseOfferingService.class.getClassLoader(), new Class<?>[]{CourseOfferingService.class},
                (proxy, method, args) -> "findByPeriod".equals(method.getName())
                        ? List.of(offering) : null);
        PeriodService periods = (PeriodService) Proxy.newProxyInstance(
                PeriodService.class.getClassLoader(), new Class<?>[]{PeriodService.class},
                (proxy, method, args) -> "listAll".equals(method.getName())
                        ? List.of(new AcademicPeriod(1L, "2026-2027", 1)) : null);
        StudentGroupService groups = new StudentGroupService(new StudentGroupRepository()
        {
            @Override
            public Optional<StudentGroup> findById(UUID id)
            {
                return group.id().equals(id) ? Optional.of(group) : Optional.empty();
            }
        });
        return new SearchResource(courses, offerings, periods, groups, null);
    }

    private static SessionUser professor()
    {
        return SessionUser.from(new UserAccount("u-1", "prof", "Prof",
                "hash", true, Set.of(RoleCatalog.professor())));
    }

    private static final class FakeCourseService implements CourseService
    {
        private final List<Course> courses = new ArrayList<>(List.of(
                new Course(UUID.randomUUID(), "CS101", "Algorithms", true,
                        Instant.parse("2026-01-01T00:00:00Z")),
                new Course(UUID.randomUUID(), "CS102", "Algorithmics Lab", true,
                        Instant.parse("2026-01-01T00:00:00Z")),
                new Course(UUID.randomUUID(), "MA201", "Linear Algebra", true,
                        Instant.parse("2026-01-01T00:00:00Z"))));

        FakeCourseService()
        {
            for (int index = 0; index < 60; index++)
            {
                courses.add(new Course(UUID.randomUUID(), "C" + index,
                        "Extra course " + index, true,
                        Instant.parse("2026-01-01T00:00:00Z")));
            }
        }

        @Override
        public Course create(CreateCourseCommand command)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public Course get(UUID id)
        {
            return courses.stream().filter(course -> course.id().equals(id))
                    .findFirst().orElseThrow();
        }

        @Override
        public List<Course> list()
        {
            return courses;
        }
    }

    private static final class FakeAssessmentService implements AssessmentService
    {
        private final List<Assessment> assessments = List.of(
                Assessment.create(UUID.randomUUID(), "Examen Algorithmique",
                        AssessmentType.EXAM, new BigDecimal("20"),
                        120),
                Assessment.create(UUID.randomUUID(), "Ancien partiel",
                        AssessmentType.TEST, new BigDecimal("20"),
                        90).deactivated());

        @Override
        public Assessment create(CreateAssessmentCommand command)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public Assessment createRetake(com.dess.assessment.application.CreateRetakeCommand command)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public Assessment get(UUID id)
        {
            return assessments.stream().filter(a -> a.id().equals(id))
                    .findFirst().orElseThrow();
        }

        @Override
        public List<Assessment> list()
        {
            return assessments;
        }

        @Override
        public List<Assessment> listByCourse(UUID courseId)
        {
            return assessments.stream()
                    .filter(a -> a.courseId().equals(courseId)).toList();
        }

        @Override
        public Assessment update(com.dess.assessment.application.UpdateAssessmentCommand command)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public Assessment deactivate(UUID id)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public Assessment reactivate(UUID id)
        {
            throw new UnsupportedOperationException("not used by this test");
        }
    }

    private static final class FakeRoomService implements RoomService
    {
        private final List<Room> rooms = List.of(
                new Room(UUID.randomUUID(), "UA-EXAM-01", "Salle examen 01", 30),
                new Room(UUID.randomUUID(), "UA-EXAM-02", "Salle examen 02", 30),
                new Room(UUID.randomUUID(), "UA-SC101", "Salle Sciences 101", 120),
                new Room(UUID.randomUUID(), "UA-EXAM-03", "Salle examen fermée", 30, false));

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
            return rooms.stream().filter(room -> room.id().equals(id)).findFirst();
        }

        @Override
        public Optional<Room> findByCode(String code)
        {
            return rooms.stream().filter(room -> room.code().equals(code)).findFirst();
        }

        @Override
        public List<Room> findAll()
        {
            return rooms;
        }
    }
}
