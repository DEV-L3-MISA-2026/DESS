package com.dess.platform.web;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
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

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.academic.application.CourseOfferingService;
import com.dess.academic.application.CourseService;
import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.ProgramEnrollmentService;
import com.dess.academic.application.ProgramService;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.application.TeachingSessionService;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.AcademicProgram;
import com.dess.academic.domain.AcademicProgramStatus;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.EnrollmentStatus;
import com.dess.academic.domain.GroupEnrollment;
import com.dess.academic.domain.PeriodType;
import com.dess.academic.domain.ProgramEnrollment;
import com.dess.academic.domain.ProgramVersion;
import com.dess.academic.domain.ProgramVersionStatus;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.domain.TeachingSession;
import com.dess.academic.infrastructure.StudentGroupRepository;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.application.ResultService;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.Result;
import com.dess.assessment.domain.ResultPublication;
import com.dess.assessment.domain.ResultStatus;
import com.dess.assessment.domain.SeatAssignment;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.platform.web.view.StudentAcademicView;
import com.dess.platform.web.view.StudentDashboardView;
import com.dess.platform.web.view.StudentExamsView;
import com.dess.platform.web.view.StudentMessageView;
import com.dess.platform.web.view.StudentResultsView;
import com.dess.platform.web.view.StudentScheduleView;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Room;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.SessionUser;
import com.dess.shared.i18n.Messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StudentDashboardServletTest
{
    private static final long OWN_ID = 1L;
    private static final long OTHER_ID = 2L;
    private static final String OWN_EMAIL = "student@example.com";
    private static final String OTHER_EMAIL = "other@example.com";
    private static final long PERIOD_ID = 10L;

    private StudentDashboardServlet servlet;
    private Person ownPerson;
    private Person otherPerson;
    private Person teacherPerson;
    private StudentGroup ownGroup;
    private StudentGroup otherGroup;
    private AcademicPeriod period;
    private Course ownCourse;
    private Course otherCourse;
    private CourseOffering ownOffering;
    private CourseOffering otherOffering;
    private TeachingSession ownSession;
    private TeachingSession otherSession;
    private Assessment ownAssessment;
    private Assessment otherAssessment;
    private ExamSession ownExam;
    private ExamSession otherExam;
    private Result ownResult;
    private Result otherResult;
    private Assessment unpublishedAssessment;
    private Result unpublishedResult;
    private boolean seatAssigned = true;
    private Room room;
    private ProgramVersion programVersion;
    private AcademicProgram program;
    private ProgramEnrollment ownProgramEnrollment;
    private ProgramEnrollment otherProgramEnrollment;
    private GroupEnrollment ownGroupEnrollment;
    private GroupEnrollment otherGroupEnrollment;
    private final List<Long> requestedStudentIds = new ArrayList<>();

    @AfterEach
    void clearLocale()
    {
        Messages.clear();
    }

    @BeforeEach
    void setUp() throws Exception
    {
        Messages.use(java.util.Locale.ENGLISH);

        servlet = new StudentDashboardServlet();
        ownPerson = new Person(OWN_ID, OWN_EMAIL, "Rabe", "Aina", true);
        otherPerson = new Person(OTHER_ID, OTHER_EMAIL, "Rasoa", "Miora", true);
        teacherPerson = new Person(3L, "teacher@example.com", "Teacher", "Jean", true);

        ownGroup = new StudentGroup("G-OWN", "Own group", "unit-1", PERIOD_ID);
        otherGroup = new StudentGroup("G-OTHER", "Other group", "unit-1", PERIOD_ID);
        period = new AcademicPeriod(PERIOD_ID, "2026-2027", 1, PeriodType.SEMESTER);
        room = Room.create("R101", "Room 101", 30);

        ownCourse = Course.create("CS101", "Algorithms");
        otherCourse = Course.create("CS102", "Databases");
        ownOffering = new CourseOffering(UUID.randomUUID(), ownCourse.id(), PERIOD_ID,
                List.of(ownGroup.id()), Instant.now());
        otherOffering = new CourseOffering(UUID.randomUUID(), otherCourse.id(), PERIOD_ID,
                List.of(otherGroup.id()), Instant.now());

        OffsetDateTime start = OffsetDateTime.now(ZoneOffset.UTC).plusDays(1);
        ownSession = TeachingSession.create(ownOffering.id(), room.id(),
                start, start.plusHours(1), "admin");
        otherSession = TeachingSession.create(otherOffering.id(), room.id(),
                start.plusDays(1), start.plusDays(1).plusHours(1), "admin");

        ownAssessment = Assessment.create(ownCourse.id(), "Own exam",
                AssessmentType.EXAM, new BigDecimal("20.00"), 60);
        otherAssessment = Assessment.create(otherCourse.id(), "Other exam",
                AssessmentType.EXAM, new BigDecimal("20.00"), 60);
        ownExam = ExamSession.create(ownAssessment.id(), room.id(),
                start, start.plusHours(2), "admin").withCandidates(List.of(OWN_ID));
        otherExam = ExamSession.create(otherAssessment.id(), room.id(),
                start.plusDays(1), start.plusDays(1).plusHours(2), "admin")
                .withCandidates(List.of(OTHER_ID));

        ownResult = Result.create(ownAssessment.id(), ownExam.id(), OWN_ID,
                new BigDecimal("15.00"), ResultStatus.SCORED, "admin");
        unpublishedAssessment = Assessment.create(ownCourse.id(), "Unpublished exam",
                AssessmentType.EXAM, new BigDecimal("20.00"), 60);
        unpublishedResult = Result.create(unpublishedAssessment.id(), ownExam.id(), OWN_ID,
                new BigDecimal("18.00"), ResultStatus.SCORED, "admin");
        otherResult = Result.create(otherAssessment.id(), otherExam.id(), OTHER_ID,
                new BigDecimal("10.00"), ResultStatus.SCORED, "admin");

        program = new AcademicProgram(5L, "CS", "Computer Science",
                AcademicProgramStatus.ACTIVE);
        programVersion = new ProgramVersion(7L, 5L, "2026", LocalDate.of(2026, 9, 1),
                null, ProgramVersionStatus.ACTIVE, 0, null);
        ownProgramEnrollment = new ProgramEnrollment(9L, OWN_ID, 7L,
                LocalDate.of(2026, 9, 1), null, EnrollmentStatus.ACTIVE);
        otherProgramEnrollment = new ProgramEnrollment(10L, OTHER_ID, 7L,
                LocalDate.of(2026, 9, 1), null, EnrollmentStatus.ACTIVE);

        ownGroupEnrollment = GroupEnrollment.create(OWN_ID, ownGroup.id(), PERIOD_ID);
        otherGroupEnrollment = GroupEnrollment.create(OTHER_ID, otherGroup.id(), PERIOD_ID);

        installServices();
    }

    @Test
    void dashboardSummarisesOnlyOwnData() throws Exception
    {
        PageResult response = get(student(), null, Map.of("student", "2"));

        assertEquals(200, response.status);
        assertEquals("/WEB-INF/views/student/index.jsp", response.forward);
        StudentDashboardView view = (StudentDashboardView) response.page;
        assertNotNull(view);
        assertEquals("Aina Rabe", view.getStudentName());
        assertEquals("REG-OWN", view.getRegistrationNumber());
        assertEquals(OWN_EMAIL, view.getEmail());
        assertEquals(1, view.getStats().get(0).getValue());
        assertEquals(1, view.getStats().get(1).getValue());
        assertEquals(1, view.getStats().get(2).getValue());
        assertEquals(1, view.getStats().get(3).getValue());
        assertEquals(1, view.getUpcomingSessions().size());
        assertEquals("CS101 - Algorithms", view.getUpcomingSessions().get(0).getCourse());
        assertEquals(1, view.getUpcomingExams().size());
        assertEquals("Own exam", view.getUpcomingExams().get(0).getAssessment());
        assertEquals("Seat 7", view.getUpcomingExams().get(0).getSeat());
        assertTrue(requestedStudentIds.stream().allMatch(id -> id == OWN_ID));
    }

    @Test
    void academicPageShowsOnlyOwnProgramsGroupsAndCourses() throws Exception
    {
        PageResult response = get(student(), "/academic", Map.of("student", "2"));

        assertEquals(200, response.status);
        assertEquals("/WEB-INF/views/student/academic.jsp", response.forward);
        StudentAcademicView view = (StudentAcademicView) response.page;
        assertEquals(1, view.getPrograms().size());
        assertEquals("CS - Computer Science", view.getPrograms().get(0).getProgram());
        assertEquals("2026", view.getPrograms().get(0).getVersion());
        assertEquals(1, view.getGroups().size());
        assertEquals("G-OWN", view.getGroups().get(0).getCode());
        assertEquals(1, view.getCourses().size());
        assertEquals("CS101", view.getCourses().get(0).getCode());
        assertEquals("Algorithms", view.getCourses().get(0).getTitle());
        assertTrue(requestedStudentIds.stream().allMatch(id -> id == OWN_ID));
    }

    @Test
    void timetableAndExamsIgnoreAnotherStudentOrGroupInTheRequest() throws Exception
    {
        PageResult schedule = get(student(), "/schedule",
                Map.of("group", otherGroup.id().toString(), "student", "2"));

        assertEquals(200, schedule.status);
        assertEquals("/WEB-INF/views/student/schedule.jsp", schedule.forward);
        StudentScheduleView scheduleView = (StudentScheduleView) schedule.page;
        assertEquals(1, scheduleView.getSessions().size());
        assertEquals("CS101 - Algorithms", scheduleView.getSessions().get(0).getCourse());
        assertEquals("R101 - Room 101", scheduleView.getSessions().get(0).getRoom());
        assertEquals("1 teaching session", scheduleView.getCountLabel());

        PageResult exams = get(student(), "/exams", Map.of("student", "2"));

        assertEquals(200, exams.status);
        assertEquals("/WEB-INF/views/student/exams.jsp", exams.forward);
        StudentExamsView examsView = (StudentExamsView) exams.page;
        assertEquals(1, examsView.getExams().size());
        assertEquals("Own exam", examsView.getExams().get(0).getAssessment());
        assertEquals("Exam", examsView.getExams().get(0).getType());
        assertEquals("CS101 - Algorithms", examsView.getExams().get(0).getCourse());
        assertEquals("1 exam session", examsView.getCountLabel());
        assertEquals("Seat 7", examsView.getExams().get(0).getSeat());
    }

    @Test
    void resultsPageShowsOnlyOwnResults() throws Exception
    {
        PageResult response = get(student(), "/results", Map.of("student", "2"));

        assertEquals(200, response.status);
        assertEquals("/WEB-INF/views/student/results.jsp", response.forward);
        StudentResultsView view = (StudentResultsView) response.page;
        assertEquals(1, view.getResults().size());
        assertEquals("Own exam", view.getResults().get(0).getAssessment());
        assertEquals("CS101 - Algorithms", view.getResults().get(0).getCourse());
        assertEquals("15 / 20", view.getResults().get(0).getScore());
        assertEquals("Scored", view.getResults().get(0).getStatus().getLabel());
        assertTrue(requestedStudentIds.stream().allMatch(id -> id == OWN_ID));
    }

    @Test
    void unpublishedResultShowsNoScoreAndNoStatus() throws Exception
    {
        PageResult response = get(student(), "/results", Map.of());

        StudentResultsView view = (StudentResultsView) response.page;
        assertEquals(1, view.getResults().size());
        assertEquals("Own exam", view.getResults().get(0).getAssessment());
        assertTrue(view.getResults().stream()
                .noneMatch(row -> row.getAssessment().contains("Unpublished")));
        assertTrue(view.getResults().stream()
                .noneMatch(row -> row.getScore().contains("18")));

        PageResult dashboard = get(student(), null, Map.of());
        StudentDashboardView dashboardView = (StudentDashboardView) dashboard.page;
        assertEquals(1, dashboardView.getStats().get(3).getValue());
    }

    @Test
    void seatNotAssignedYetIsSaidClearly() throws Exception
    {
        seatAssigned = false;

        PageResult response = get(student(), "/exams", Map.of());

        StudentExamsView view = (StudentExamsView) response.page;
        assertEquals("Seat not assigned yet", view.getExams().get(0).getSeat());
    }

    @Test
    void cancelledFutureExamStaysVisibleWithItsStatus() throws Exception
    {
        ownExam = ownExam.cancelled("admin", OffsetDateTime.now(ZoneOffset.UTC));

        PageResult dashboard = get(student(), null, Map.of());
        StudentDashboardView view = (StudentDashboardView) dashboard.page;
        assertEquals(1, view.getUpcomingExams().size());
        assertEquals("Cancelled", view.getUpcomingExams().get(0).getStatus().getLabel());

        PageResult exams = get(student(), "/exams", Map.of());
        StudentExamsView examsView = (StudentExamsView) exams.page;
        assertEquals("Cancelled", examsView.getExams().get(0).getStatus().getLabel());
    }

    @Test
    void studentWithoutLinkedProfileSeesAClearMessage() throws Exception
    {
        PageResult response = get(user("unknown@example.com", RoleCatalog.student()),
                null, Map.of());

        assertEquals(200, response.status);
        assertEquals("/WEB-INF/views/student/message.jsp", response.forward);
        StudentMessageView view = (StudentMessageView) response.page;
        assertEquals("Student profile unavailable", view.getState().getTitle());
        assertTrue(view.getState().getMessage().contains("No student profile"));
    }

    @Test
    void nonStudentIsForbiddenAndAnonymousIsUnauthorized() throws Exception
    {
        PageResult admin = get(admin(), null, Map.of());
        assertEquals(403, admin.status);
        assertNull(admin.forward);

        PageResult anonymous = get(null, null, Map.of());
        assertEquals(401, anonymous.status);
        assertNull(anonymous.forward);
    }

    @Test
    void unknownSectionReturnsNotFound() throws Exception
    {
        PageResult response = get(student(), "/unknown", Map.of());

        assertEquals(404, response.status);
        assertNull(response.forward);
    }

    @Test
    void serviceFailureShowsAnErrorState() throws Exception
    {
        setField(servlet, "resultService", proxy(ResultService.class, (proxy, method, args) ->
        {
            if ("listByStudent".equals(method.getName()))
            {
                throw new IllegalStateException("database down");
            }
            return null;
        }));

        PageResult response = get(student(), "/results", Map.of());

        assertEquals(500, response.status);
        assertEquals("/WEB-INF/views/student/message.jsp", response.forward);
        StudentMessageView view = (StudentMessageView) response.page;
        assertEquals("Student data unavailable", view.getState().getTitle());
    }

    private void installServices() throws Exception
    {
        setField(servlet, "peopleService", peopleService());
        setField(servlet, "groupEnrollmentService", groupEnrollmentService());
        setField(servlet, "programEnrollmentService", programEnrollmentService());
        setField(servlet, "studentGroupService", studentGroupService());
        setField(servlet, "periodService", proxy(PeriodService.class, (proxy, method, args) ->
                "listAll".equals(method.getName()) ? List.of(period) : null));
        setField(servlet, "courseOfferingService", proxy(CourseOfferingService.class,
                (proxy, method, args) -> "findByPeriod".equals(method.getName())
                        ? List.of(ownOffering, otherOffering) : null));
        setField(servlet, "courseService", proxy(CourseService.class,
                (proxy, method, args) -> "list".equals(method.getName())
                        ? List.of(ownCourse, otherCourse) : null));
        setField(servlet, "teachingSessionService", proxy(TeachingSessionService.class,
                (proxy, method, args) ->
                {
                    if (!"findByOffering".equals(method.getName()))
                    {
                        return null;
                    }
                    UUID offeringId = (UUID) args[0];
                    if (ownOffering.id().equals(offeringId))
                    {
                        return List.of(ownSession);
                    }
                    if (otherOffering.id().equals(offeringId))
                    {
                        return List.of(otherSession);
                    }
                    return List.of();
                }));
        setField(servlet, "examSessionService", proxy(ExamSessionService.class,
                (proxy, method, args) -> switch (method.getName())
                {
                    case "findAll" -> List.of(ownExam, otherExam);
                    // The shared room list also holds another candidate. The
                    // student page must keep only the own seat number.
                    case "seatingList" -> seatAssigned
                            ? List.of(new SeatAssignment(ownExam.id(), OWN_ID, 7),
                                    new SeatAssignment(ownExam.id(), OTHER_ID, 8))
                            : List.of();
                    default -> null;
                }));
        setField(servlet, "assessmentService", proxy(AssessmentService.class,
                (proxy, method, args) -> "list".equals(method.getName())
                        ? List.of(ownAssessment, otherAssessment, unpublishedAssessment)
                        : null));
        setField(servlet, "resultService", proxy(ResultService.class,
                (proxy, method, args) ->
                {
                    if ("publicationFor".equals(method.getName()))
                    {
                        return ownAssessment.id().equals(args[0])
                                ? Optional.of(ResultPublication.publish(
                                        ownAssessment.id(), "admin"))
                                : Optional.empty();
                    }
                    if (!"listByStudent".equals(method.getName()))
                    {
                        return null;
                    }
                    long studentId = (Long) args[0];
                    requestedStudentIds.add(studentId);
                    return List.of(ownResult, otherResult, unpublishedResult).stream()
                            .filter(result -> result.studentPersonId() == studentId)
                            .toList();
                }));
        setField(servlet, "roomService", proxy(RoomService.class,
                (proxy, method, args) -> "findAll".equals(method.getName())
                        ? List.of(room) : null));
        setField(servlet, "programService", proxy(ProgramService.class,
                (proxy, method, args) -> switch (method.getName())
                {
                    case "listAll" -> List.of(program);
                    case "findVersion" -> programVersion.id().equals(args[0])
                            ? Optional.of(programVersion) : Optional.empty();
                    default -> null;
                }));
    }

    private PeopleService peopleService()
    {
        return proxy(PeopleService.class, (proxy, method, args) -> switch (method.getName())
        {
            case "findByEmail" -> findByEmail((String) args[0]);
            case "studentExists" -> (Long) args[0] == OWN_ID || (Long) args[0] == OTHER_ID;
            case "listStudents" -> List.of(new StudentProfile(OWN_ID, "REG-OWN"),
                    new StudentProfile(OTHER_ID, "REG-OTHER"));
            case "findById" -> findById((Long) args[0]);
            default -> null;
        });
    }

    private Optional<Person> findByEmail(String email)
    {
        if (OWN_EMAIL.equalsIgnoreCase(email))
        {
            return Optional.of(ownPerson);
        }
        if (OTHER_EMAIL.equalsIgnoreCase(email))
        {
            return Optional.of(otherPerson);
        }
        if (teacherPerson.email().equalsIgnoreCase(email))
        {
            return Optional.of(teacherPerson);
        }
        return Optional.empty();
    }

    private Optional<Person> findById(long id)
    {
        if (id == OWN_ID)
        {
            return Optional.of(ownPerson);
        }
        if (id == OTHER_ID)
        {
            return Optional.of(otherPerson);
        }
        return Optional.empty();
    }

    private GroupEnrollmentService groupEnrollmentService()
    {
        return proxy(GroupEnrollmentService.class, (proxy, method, args) ->
        {
            if (!"listByStudent".equals(method.getName()))
            {
                return null;
            }
            long studentId = (Long) args[0];
            requestedStudentIds.add(studentId);
            return List.of(ownGroupEnrollment, otherGroupEnrollment).stream()
                    .filter(enrollment -> enrollment.studentId() == studentId)
                    .toList();
        });
    }

    private ProgramEnrollmentService programEnrollmentService()
    {
        return proxy(ProgramEnrollmentService.class, (proxy, method, args) ->
        {
            if (!"listByStudent".equals(method.getName()))
            {
                return null;
            }
            long studentId = (Long) args[0];
            requestedStudentIds.add(studentId);
            return List.of(ownProgramEnrollment, otherProgramEnrollment).stream()
                    .filter(enrollment -> enrollment.studentId() == studentId)
                    .toList();
        });
    }

    private StudentGroupService studentGroupService()
    {
        return new StudentGroupService(new StudentGroupRepository()
        {
            @Override
            public Optional<StudentGroup> findById(UUID id)
            {
                if (ownGroup.id().equals(id))
                {
                    return Optional.of(ownGroup);
                }
                if (otherGroup.id().equals(id))
                {
                    return Optional.of(otherGroup);
                }
                return Optional.empty();
            }
        });
    }

    private PageResult get(SessionUser user, String pathInfo, Map<String, String> params)
            throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        AtomicReference<String> forward = new AtomicReference<>();
        FakeResponse response = new FakeResponse();
        servlet.doGet(request(user, pathInfo, params, attributes, forward), response.proxy());
        PageResult result = new PageResult();
        result.status = response.status;
        result.forward = forward.get();
        result.page = attributes.get("page");
        return result;
    }

    private HttpServletRequest request(SessionUser user, String pathInfo,
                                       Map<String, String> params,
                                       Map<String, Object> attributes,
                                       AtomicReference<String> forward)
    {
        HttpSession session = user == null ? null : (HttpSession) Proxy.newProxyInstance(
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
                    case "getSession" -> session;
                    case "getPathInfo" -> pathInfo;
                    case "getContextPath" -> "/dess-app";
                    case "getParameter" -> params.get(args[0]);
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

    private static SessionUser student()
    {
        return user(OWN_EMAIL, RoleCatalog.student());
    }

    private static SessionUser admin()
    {
        return SessionUser.from(new UserAccount("u-admin", "admin", "Administrator",
                "hash", true, Set.of(RoleCatalog.admin())));
    }

    private static SessionUser user(String username,
                                    com.dess.security.domain.Role role)
    {
        return SessionUser.from(new UserAccount("u-" + username, username,
                "Signed in", "hash", true, Set.of(role)));
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, java.lang.reflect.InvocationHandler handler)
    {
        return (T) Proxy.newProxyInstance(type.getClassLoader(),
                new Class<?>[]{type}, handler);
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

    private static final class PageResult
    {
        private int status;
        private String forward;
        private Object page;
    }
}
