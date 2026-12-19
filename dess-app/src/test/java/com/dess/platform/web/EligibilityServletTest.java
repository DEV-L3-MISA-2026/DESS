package com.dess.platform.web;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.academic.application.CoursePrerequisiteView;
import com.dess.academic.application.CourseService;
import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.domain.GroupEnrollment;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.infrastructure.StudentGroupRepository;
import com.dess.academic.application.CreateCourseCommand;
import com.dess.academic.domain.Course;
import com.dess.academic.exception.CourseNotFoundException;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.CreateAssessmentCommand;
import com.dess.assessment.application.EligibilityReason;
import com.dess.assessment.application.EligibilityService;
import com.dess.assessment.application.UpdateAssessmentCommand;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.exception.AssessmentNotFoundException;
import com.dess.people.application.CreateStudentCommand;
import com.dess.people.application.CreateTeacherCommand;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.people.domain.TeacherProfile;
import com.dess.platform.web.view.EligibilityView;
import com.dess.security.application.impl.AuthorizationServiceImpl;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.SessionUser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EligibilityServletTest
{
    private EligibilityServlet servlet;
    private FakeAssessmentService assessmentService;
    private FakeEligibilityService eligibilityService;
    private FakePeopleService peopleService;
    private Course course;
    private Assessment assessment;

    @BeforeEach
    void setUp() throws Exception
    {
        servlet = new EligibilityServlet();
        course = Course.create("CS101", "Algorithms");
        assessment = Assessment.create(course.id(), "Final exam", AssessmentType.EXAM,
                new BigDecimal("20.00"), 90);
        assessmentService = new FakeAssessmentService(assessment);
        eligibilityService = new FakeEligibilityService();
        peopleService = new FakePeopleService();

        setField(servlet, "assessmentService", assessmentService);
        setField(servlet, "eligibilityService", eligibilityService);
        setField(servlet, "courseService", new FakeCourseService(List.of(course)));
        setField(servlet, "peopleService", peopleService);
        setField(servlet, "authorizationService", new AuthorizationServiceImpl());
    }

    @Test
    void eligibleAndIneligibleRowsMatchTheServiceOutput() throws Exception
    {
        peopleService.addStudent(1L, "Aina", "Rabe", "REG-1");
        peopleService.addStudent(2L, "Miora", "Rasoa", "REG-2");
        eligibilityService.outcomes.put(1L,
                new EligibilityService.Eligibility(true, List.of()));
        eligibilityService.outcomes.put(2L, new EligibilityService.Eligibility(false,
                List.of(EligibilityReason.NO_ACTIVE_PROGRAM_ENROLLMENT)));
        eligibilityService.prerequisites = List.of(new CoursePrerequisiteView(
                course.id(), UUID.randomUUID(), "CS100", "Introduction",
                new BigDecimal("10.00")));

        EligibilityView view = getView(teacher(), Map.of(
                "assessment", assessment.id().toString(),
                "returnType", "EXAM",
                "returnCourse", course.id().toString()));

        assertEquals("Final exam", view.getAssessmentTitle());
        assertEquals("CS101 - Algorithms", view.getCourse());
        assertEquals("Exam", view.getType());
        assertEquals("20.00", view.getMaximumScore());
        assertEquals("90 min", view.getDuration());
        assertTrue(view.isActive());
        assertEquals(1, view.getEligibleStudents().size());
        assertEquals("Aina Rabe", view.getEligibleStudents().get(0).getStudentName());
        assertEquals("REG-1",
                view.getEligibleStudents().get(0).getRegistrationNumber());
        assertEquals("Eligible",
                view.getEligibleStudents().get(0).getStatus().getLabel());
        assertEquals("", view.getEligibleStudents().get(0).getReason());
        assertEquals(1, view.getIneligibleStudents().size());
        assertEquals("Miora Rasoa",
                view.getIneligibleStudents().get(0).getStudentName());
        assertEquals("Not eligible",
                view.getIneligibleStudents().get(0).getStatus().getLabel());
        assertEquals("student has no active program enrollment",
                view.getIneligibleStudents().get(0).getReason());
        assertEquals(List.of("CS100 - Introduction (minimum grade 10.00)"),
                view.getPrerequisites());
        assertEquals("/app/assessments?type=EXAM&course=" + course.id(),
                view.getChrome().headerActionHref());
        assertFalse(view.getChrome().writable());
    }

    @Test
    void classGroupContextAndMembershipAreShown() throws Exception
    {
        StudentGroup group = new StudentGroup("L3-A", "Licence 3 A", "unit-1", 1L);
        assessment = Assessment.create(course.id(), group.id(), "Final exam",
                AssessmentType.EXAM, new BigDecimal("20.00"), 90);
        assessmentService.assessment = assessment;
        setField(servlet, "studentGroupService", new StudentGroupService(
                new StudentGroupRepository()
                {
                    @Override
                    public Optional<StudentGroup> findById(UUID id)
                    {
                        return group.id().equals(id)
                                ? Optional.of(group) : Optional.empty();
                    }
                }));
        setField(servlet, "groupEnrollmentService",
                new FakeGroupEnrollmentService(List.of(
                        GroupEnrollment.create(1L, group.id(), 1L))));
        peopleService.addStudent(1L, "Aina", "Rabe", "REG-1");
        peopleService.addStudent(2L, "Miora", "Rasoa", "REG-2");
        eligibilityService.outcomes.put(1L,
                new EligibilityService.Eligibility(true, List.of()));
        eligibilityService.outcomes.put(2L, new EligibilityService.Eligibility(true,
                List.of()));

        EligibilityView view = getView(teacher(),
                Map.of("assessment", assessment.id().toString()));

        assertEquals("L3-A - Licence 3 A", view.getStudentGroup());
        assertEquals("In class group",
                view.getEligibleStudents().get(0).getClassGroup());
        assertEquals("Not in class group",
                view.getEligibleStudents().get(1).getClassGroup());
    }

    @Test
    void inactiveAssessmentShowsEveryStudentIneligibleWithTheReason()
            throws Exception
    {
        assessment = assessment.deactivated();
        assessmentService.assessment = assessment;
        peopleService.addStudent(1L, "Aina", "Rabe", "REG-1");
        eligibilityService.outcomes.put(1L, new EligibilityService.Eligibility(false,
                List.of(EligibilityReason.ASSESSMENT_INACTIVE,
                        EligibilityReason.NO_ACTIVE_PROGRAM_ENROLLMENT)));

        EligibilityView view = getView(admin(),
                Map.of("assessment", assessment.id().toString()));

        assertFalse(view.isActive());
        assertEquals("Inactive", view.getStatus().getLabel());
        assertEquals(0, view.getEligibleStudents().size());
        assertEquals(1, view.getIneligibleStudents().size());
        assertEquals("assessment is not active; "
                        + "student has no active program enrollment",
                view.getIneligibleStudents().get(0).getReason());
    }

    @Test
    void noStudentsShowsThePeopleEmptyState() throws Exception
    {
        EligibilityView view = getView(admin(),
                Map.of("assessment", assessment.id().toString()));

        assertFalse(view.isHasStudents());
        assertEquals("No student yet.", view.getStudentsEmpty().getTitle());
        assertEquals("/app/people", view.getStudentsEmpty().getActionHref());
    }

    @Test
    void missingOrMalformedAssessmentIdReturns400() throws Exception
    {
        assertEquals(400, getStatus(admin(), Map.of()));
        assertEquals(400, getStatus(admin(), Map.of("assessment", "not-a-uuid")));
    }

    @Test
    void unknownAssessmentIdReturns404() throws Exception
    {
        assertEquals(404, getStatus(admin(),
                Map.of("assessment", UUID.randomUUID().toString())));
    }

    @Test
    void accountWithoutAssessmentReadIsRefused() throws Exception
    {
        SessionUser outsider = SessionUser.from(new UserAccount("u-out", "out",
                "Outsider", "hash", true,
                Set.of(RoleCatalog.forModule("people", false))));

        assertEquals(403, getStatus(outsider,
                Map.of("assessment", assessment.id().toString())));
    }

    private EligibilityView getView(SessionUser user, Map<String, String> params)
            throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        AtomicReference<String> forward = new AtomicReference<>();
        FakeResponse response = new FakeResponse();

        servlet.doGet(request(user, params, attributes, forward), response.proxy());

        assertEquals(200, response.status);
        assertEquals("/WEB-INF/views/eligibility/index.jsp", forward.get());
        EligibilityView view = (EligibilityView) attributes.get("page");
        assertNotNull(view);
        return view;
    }

    private int getStatus(SessionUser user, Map<String, String> params)
            throws Exception
    {
        FakeResponse response = new FakeResponse();
        servlet.doGet(request(user, params, new HashMap<>(), new AtomicReference<>()),
                response.proxy());
        return response.status;
    }

    private HttpServletRequest request(SessionUser user, Map<String, String> params,
                                       Map<String, Object> attributes,
                                       AtomicReference<String> forward)
    {
        HttpSession session = (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(),
                new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getAttribute" -> SessionUser.SESSION_ATTRIBUTE.equals(args[0])
                            ? user : null;
                    default -> null;
                });
        RequestDispatcher dispatcher = (RequestDispatcher) Proxy.newProxyInstance(
                RequestDispatcher.class.getClassLoader(),
                new Class<?>[]{RequestDispatcher.class},
                (proxy, method, args) -> null);

        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getParameter" -> params.get(args[0]);
                    case "getSession" -> session;
                    case "getContextPath" -> "/dess";
                    case "setAttribute" -> {
                        attributes.put((String) args[0], args[1]);
                        yield null;
                    }
                    case "getAttribute" -> attributes.get(args[0]);
                    case "getRequestDispatcher" -> {
                        forward.set((String) args[0]);
                        yield dispatcher;
                    }
                    default -> null;
                });
    }

    private static SessionUser admin()
    {
        return SessionUser.from(new UserAccount("u-admin", "admin", "Administrator",
                "hash", true, Set.of(RoleCatalog.admin())));
    }

    private static SessionUser teacher()
    {
        return SessionUser.from(new UserAccount("u-teacher", "teacher", "Teacher",
                "hash", true, Set.of(RoleCatalog.professor())));
    }

    private static void setField(Object target, String name, Object value)
            throws Exception
    {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static final class FakeResponse
    {
        private int status = 200;

        private HttpServletResponse proxy()
        {
            return (HttpServletResponse) Proxy.newProxyInstance(
                    HttpServletResponse.class.getClassLoader(),
                    new Class<?>[]{HttpServletResponse.class},
                    (proxy, method, args) -> switch (method.getName())
                    {
                        case "setStatus", "sendError" -> {
                            status = (int) args[0];
                            yield null;
                        }
                        default -> null;
                    });
        }
    }

    private static final class FakeGroupEnrollmentService
            implements GroupEnrollmentService
    {
        private final List<GroupEnrollment> members;

        private FakeGroupEnrollmentService(List<GroupEnrollment> members)
        {
            this.members = members;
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
        public List<GroupEnrollment> listByGroupAndPeriod(UUID groupId,
                                                          long periodId)
        {
            return members;
        }

        @Override
        public List<GroupEnrollment> listAllByGroupAndPeriod(UUID groupId,
                                                             long periodId)
        {
            return members;
        }

        @Override
        public List<GroupEnrollment> listByStudent(long studentId)
        {
            return members.stream()
                    .filter(member -> member.studentId() == studentId)
                    .toList();
        }
    }

    private static final class FakeAssessmentService implements AssessmentService
    {
        private Assessment assessment;

        private FakeAssessmentService(Assessment assessment)
        {
            this.assessment = assessment;
        }

        @Override
        public Assessment get(UUID id)
        {
            if (!assessment.id().equals(id))
            {
                throw new AssessmentNotFoundException("assessment not found: " + id);
            }
            return assessment;
        }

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
        public List<Assessment> list()
        {
            return List.of(assessment);
        }

        @Override
        public List<Assessment> listByCourse(UUID courseId)
        {
            return List.of();
        }

        @Override
        public Assessment update(UpdateAssessmentCommand command)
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

    private static final class FakeEligibilityService implements EligibilityService
    {
        private final Map<Long, Eligibility> outcomes = new HashMap<>();
        private List<CoursePrerequisiteView> prerequisites = List.of();

        @Override
        public Eligibility check(UUID assessmentId, long studentPersonId)
        {
            return outcomes.getOrDefault(studentPersonId,
                    new Eligibility(false,
                            List.of(EligibilityReason.STUDENT_NOT_FOUND)));
        }

        @Override
        public List<Long> eligibleStudents(UUID assessmentId,
                                           List<Long> studentPersonIds)
        {
            return studentPersonIds.stream()
                    .filter(id -> check(assessmentId, id).eligible())
                    .toList();
        }

        @Override
        public List<CoursePrerequisiteView> prerequisitesOf(UUID assessmentId)
        {
            return prerequisites;
        }
    }

    private static final class FakeCourseService implements CourseService
    {
        private final List<Course> courses;

        private FakeCourseService(List<Course> courses)
        {
            this.courses = List.copyOf(courses);
        }

        @Override
        public Course create(CreateCourseCommand command)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public Course get(UUID id)
        {
            return courses.stream()
                    .filter(course -> course.id().equals(id))
                    .findFirst()
                    .orElseThrow(() -> new CourseNotFoundException(
                            "course not found: " + id));
        }

        @Override
        public List<Course> list()
        {
            return courses;
        }
    }

    private static final class FakePeopleService implements PeopleService
    {
        private final Map<Long, Person> people = new LinkedHashMap<>();
        private final List<StudentProfile> students = new java.util.ArrayList<>();

        private void addStudent(long id, String firstName, String lastName,
                                String registrationNumber)
        {
            people.put(id, new Person(id, "student" + id + "@example.test",
                    lastName, firstName, true));
            students.add(new StudentProfile(id, registrationNumber));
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
            return Optional.empty();
        }

        @Override
        public List<StudentProfile> listStudents()
        {
            return List.copyOf(students);
        }

        @Override
        public boolean teacherExists(long id)
        {
            return false;
        }

        @Override
        public boolean studentExists(long id)
        {
            return students.stream().anyMatch(student -> student.personId() == id);
        }
    }
}
