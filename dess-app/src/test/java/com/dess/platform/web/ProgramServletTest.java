package com.dess.platform.web;

import com.dess.academic.application.AddCoursePrerequisiteCommand;
import com.dess.academic.application.AddProgramVersionModuleCommand;
import com.dess.academic.application.CoursePrerequisiteService;
import com.dess.academic.application.CoursePrerequisiteView;
import com.dess.academic.application.CourseService;
import com.dess.academic.application.CreateCourseCommand;
import com.dess.academic.application.CreateProgramCommand;
import com.dess.academic.application.CreateProgramVersionCommand;
import com.dess.academic.application.EnrollStudentCommand;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.ProgramEnrollmentService;
import com.dess.academic.application.ProgramService;
import com.dess.academic.application.ProgramVersionCurriculumService;
import com.dess.academic.application.ProgramVersionModuleView;
import com.dess.academic.application.SetProgramVersionCreditRangeCommand;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.AcademicProgram;
import com.dess.academic.domain.AcademicProgramStatus;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.PeriodType;
import com.dess.academic.domain.ProgramEnrollment;
import com.dess.academic.domain.ProgramVersion;
import com.dess.academic.domain.ProgramVersionStatus;
import com.dess.academic.exception.InvalidProgramVersionCreditsException;
import com.dess.academic.exception.PeriodNotFoundException;
import com.dess.people.application.CreateStudentCommand;
import com.dess.people.application.CreateTeacherCommand;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.people.domain.TeacherProfile;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.ProgramDetailView;
import com.dess.security.application.impl.AuthorizationServiceImpl;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.SessionUser;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProgramServletTest
{
    private ProgramServlet servlet;
    private FakeProgramService programService;
    private FakeCurriculumService curriculumService;
    private FakeCourseService courseService;
    private FakePrerequisiteService prerequisiteService;

    @BeforeEach
    void setUp() throws Exception
    {
        servlet = new ProgramServlet();
        programService = new FakeProgramService();
        curriculumService = new FakeCurriculumService();
        setField(servlet, "programService", programService);
        setField(servlet, "enrollmentService", new FakeEnrollmentService());
        setField(servlet, "curriculumService", curriculumService);
        courseService = new FakeCourseService();
        prerequisiteService = new FakePrerequisiteService();
        setField(servlet, "courseService", courseService);
        setField(servlet, "prerequisiteService", prerequisiteService);
        setField(servlet, "peopleService", new FakePeopleService());
        setField(servlet, "authorizationService", new AuthorizationServiceImpl());
        setField(servlet, "periodService", (PeriodService) Proxy.newProxyInstance(
                PeriodService.class.getClassLoader(), new Class<?>[]{PeriodService.class},
                (proxy, method, args) -> "listAll".equals(method.getName())
                        ? List.of(new AcademicPeriod(3L, "2026-2027", 1, PeriodType.SEMESTER, 2, "S1"))
                        : null));
    }

    @Test
    void anAdministratorCreatesAVersionAndIsRedirectedToIt() throws Exception
    {
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), Map.of(
                "programId", "10",
                "action", "createVersion",
                "code", "2026",
                "periodId", "3")), response.proxy());

        assertEquals(1, programService.createVersionCalls);
        assertEquals(3L, programService.lastCommand.academicPeriodId());
        assertEquals(LocalDate.now(), programService.lastCommand.effectiveFrom());
        assertNull(programService.lastCommand.effectiveTo());
        assertEquals("/dess/app/academic/programs?programId=10&versionId=7",
                response.redirect);
    }

    @Test
    void aVersionWithoutAPeriodReturns400AndKeepsTheCode() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), Map.of(
                "programId", "10",
                "action", "createVersion",
                "code", "2026",
                "periodId", ""), attributes, response), response.proxy());

        assertEquals(400, response.status);
        ProgramDetailView view = (ProgramDetailView) attributes.get("page");
        assertNotNull(view);
        assertEquals("2026", view.getVersionForm().get("code"));
        assertNotNull(view.getVersionErrors().get("versionPeriod"));
        assertEquals(0, programService.createVersionCalls);
    }

    @Test
    void aVersionForAnUnknownPeriodIsRefusedOnThePeriodField() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), Map.of(
                "programId", "10",
                "action", "createVersion",
                "code", "2026",
                "periodId", "99"), attributes, response), response.proxy());

        assertEquals(400, response.status);
        ProgramDetailView view = (ProgramDetailView) attributes.get("page");
        assertNotNull(view.getVersionErrors().get("versionPeriod"));
        assertEquals("99", view.getVersionForm().get("periodId"));
    }

    @Test
    void theVersionFormOffersExistingPeriodsAndVersionsShowTheirPeriod() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), Map.of(
                "programId", "10",
                "action", "createVersion",
                "code", "",
                "periodId", "3"), attributes, response), response.proxy());

        ProgramDetailView view = (ProgramDetailView) attributes.get("page");
        assertEquals(List.of("", "3"), view.getPeriodOptions().stream()
                .map(Option::getValue).toList());
        assertTrue(view.getPeriodOptions().get(1).getLabel().startsWith("2026-2027 · "));
        assertTrue(view.getPeriodOptions().get(1).isSelected());
        assertEquals(view.getPeriodOptions().get(1).getLabel(),
                view.getVersions().get(0).getPeriodLabel());
    }

    @Test
    void aProfessorCannotCreateAVersion() throws Exception
    {
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(professor(), Map.of(
                "programId", "10",
                "action", "createVersion",
                "code", "2026",
                "periodId", "3")), response.proxy());

        assertEquals(403, response.status);
        assertEquals(0, programService.createVersionCalls);
        assertNull(response.redirect);
    }

    @Test
    void anAdministratorAddsAModuleAndIsRedirectedToTheVersion() throws Exception
    {
        FakeResponse response = new FakeResponse();
        String courseId = UUID.randomUUID().toString();

        servlet.doPost(request(admin(), Map.of(
                "programId", "10",
                "versionId", "7",
                "action", "addModule",
                "courseId", courseId,
                "credits", "6")), response.proxy());

        assertEquals(1, curriculumService.addModuleCalls);
        assertEquals("/dess/app/academic/programs?programId=10&versionId=7",
                response.redirect);
    }

    @Test
    void aCreditRangeBelowTheMinimumIsRejectedWith400() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), Map.of(
                "programId", "10",
                "versionId", "7",
                "action", "setCreditRange",
                "minCredits", "60",
                "maxCredits", "30"), attributes, response), response.proxy());

        assertEquals(400, response.status);
        ProgramDetailView view = (ProgramDetailView) attributes.get("page");
        assertNotNull(view);
        assertEquals("60", view.getCreditMinValue());
        assertEquals("30", view.getCreditMaxValue());
        assertNotNull(view.getCreditErrors().get("maxCredits"));
        assertEquals(0, curriculumService.setCreditRangeCalls);
    }

    @Test
    void aRejectedModuleKeepsTheFormAndShowsTheReason() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        FakeResponse response = new FakeResponse();
        curriculumService.addModuleFailure = new InvalidProgramVersionCreditsException(7L, 200L, 0, 120);

        servlet.doPost(request(admin(), Map.of(
                "programId", "10",
                "versionId", "7",
                "action", "addModule",
                "courseId", UUID.randomUUID().toString(),
                "credits", "6"), attributes, response), response.proxy());

        assertEquals(400, response.status);
        ProgramDetailView view = (ProgramDetailView) attributes.get("page");
        assertNotNull(view);
        assertEquals("6", view.getModuleForm().get("credits"));
        assertNotNull(view.getModuleErrors().get("form"));
    }

    @Test
    void coursesAreNamedByTitleWithoutTheirGeneratedCode() throws Exception
    {
        UUID algorithms = UUID.randomUUID();
        UUID databases = UUID.randomUUID();
        Instant created = Instant.parse("2026-01-01T00:00:00Z");
        courseService.courses = List.of(
                new Course(algorithms, "CRS-ALGORITHMS", "Algorithms", true, created),
                new Course(databases, "CRS-DATABASES", "Databases", true, created));
        curriculumService.modules = List.of(
                new ProgramVersionModuleView(7L, databases, "CRS-DATABASES", "Databases", 6));
        prerequisiteService.prerequisites = List.of(new CoursePrerequisiteView(databases,
                algorithms, "CRS-ALGORITHMS", "Algorithms", new BigDecimal("10.00")));
        curriculumService.addModuleFailure = new InvalidProgramVersionCreditsException(7L, 200L, 0, 120);
        Map<String, Object> attributes = new HashMap<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), Map.of(
                "programId", "10",
                "versionId", "7",
                "action", "addModule",
                "courseId", algorithms.toString(),
                "credits", "6"), attributes, response), response.proxy());

        ProgramDetailView view = (ProgramDetailView) attributes.get("page");
        assertEquals(List.of("Algorithms"), view.getCourseOptions().stream()
                .filter(option -> !option.getValue().isEmpty())
                .map(Option::getLabel).toList());
        assertEquals(List.of("Algorithms (minimum 10)"),
                view.getModules().get(0).getPrerequisites());
    }

    private HttpServletRequest request(SessionUser user, Map<String, String> params)
    {
        return request(user, params, new HashMap<>(), new FakeResponse());
    }

    private HttpServletRequest request(SessionUser user, Map<String, String> params,
                                       Map<String, Object> attributes,
                                       FakeResponse response)
    {
        Map<String, String> values = new HashMap<>(params);
        HttpSession session = session(user);
        RequestDispatcher dispatcher = (RequestDispatcher) Proxy.newProxyInstance(
                RequestDispatcher.class.getClassLoader(),
                new Class<?>[]{RequestDispatcher.class},
                (proxy, method, args) -> null);

        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getParameter" -> values.get(args[0]);
                    case "getSession" -> session;
                    case "getContextPath" -> "/dess";
                    case "setAttribute" -> {
                        attributes.put((String) args[0], args[1]);
                        yield null;
                    }
                    case "getAttribute" -> attributes.get(args[0]);
                    case "getRequestDispatcher" -> dispatcher;
                    case "setCharacterEncoding" -> null;
                    default -> null;
                });
    }

    private static HttpSession session(SessionUser user)
    {
        return (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(),
                new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getAttribute" -> SessionUser.SESSION_ATTRIBUTE.equals(args[0])
                            ? user : null;
                    case "setAttribute", "removeAttribute" -> null;
                    default -> null;
                });
    }

    private static SessionUser admin()
    {
        return SessionUser.from(new UserAccount("u-admin", "admin", "Administrator", "hash",
                true, Set.of(RoleCatalog.admin())));
    }

    private static SessionUser professor()
    {
        return SessionUser.from(new UserAccount("u-prof", "prof", "Professor", "hash",
                true, Set.of(RoleCatalog.professor())));
    }

    private static void setField(Object target, String name, Object value) throws Exception
    {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static final class FakeResponse
    {
        private int status = 200;
        private String redirect;

        private HttpServletResponse proxy()
        {
            return (HttpServletResponse) Proxy.newProxyInstance(
                    HttpServletResponse.class.getClassLoader(),
                    new Class<?>[]{HttpServletResponse.class},
                    (proxy, method, args) -> switch (method.getName())
                    {
                        case "setStatus" -> {
                            status = (int) args[0];
                            yield null;
                        }
                        case "sendRedirect" -> {
                            redirect = (String) args[0];
                            yield null;
                        }
                        case "sendError" -> {
                            status = (int) args[0];
                            yield null;
                        }
                        default -> null;
                    });
        }
    }

    private static final class FakeProgramService implements ProgramService
    {
        private int createVersionCalls;
        private CreateProgramVersionCommand lastCommand;

        @Override
        public List<AcademicProgram> listAll()
        {
            return List.of(new AcademicProgram(10L, "LICENCE", "Licence 3",
                    AcademicProgramStatus.ACTIVE));
        }

        @Override
        public List<ProgramVersion> listVersions(long programId)
        {
            return List.of(new ProgramVersion(7L, programId, "2026",
                    LocalDate.of(2026, 9, 1), null, ProgramVersionStatus.DRAFT, 0, null, 3L));
        }

        @Override
        public ProgramVersion createVersion(CreateProgramVersionCommand command)
        {
            createVersionCalls++;
            lastCommand = command;
            if (Long.valueOf(99L).equals(command.academicPeriodId()))
            {
                throw new PeriodNotFoundException(99L);
            }
            return new ProgramVersion(7L, command.programId(), command.code(),
                    command.effectiveFrom(), command.effectiveTo(),
                    ProgramVersionStatus.DRAFT);
        }

        @Override
        public AcademicProgram create(CreateProgramCommand command)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public AcademicProgram activate(long programId)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public AcademicProgram deactivate(long programId)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public AcademicProgram updateRetakeRule(long programId,
                com.dess.academic.domain.RetakeRule rule)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public ProgramVersion activateVersion(long programVersionId)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public ProgramVersion deactivateVersion(long programVersionId)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public ProgramVersion archiveVersion(long programVersionId)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public ProgramVersion unarchiveVersion(long programVersionId)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public Optional<ProgramVersion> findVersion(long programVersionId)
        {
            return Optional.empty();
        }
    }

    private static final class FakeEnrollmentService implements ProgramEnrollmentService
    {
        @Override
        public ProgramEnrollment enroll(EnrollStudentCommand command)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public ProgramEnrollment complete(long enrollmentId, LocalDate endDate)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public ProgramEnrollment withdraw(long enrollmentId, LocalDate endDate)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public List<ProgramEnrollment> listByStudent(long studentId)
        {
            return List.of();
        }

        @Override
        public List<ProgramEnrollment> listByProgramVersion(long programVersionId)
        {
            return List.of();
        }
    }

    private static final class FakePeopleService implements PeopleService
    {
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
            return Optional.empty();
        }

        @Override
        public Optional<Person> findByEmail(String email)
        {
            return Optional.empty();
        }

        @Override
        public List<StudentProfile> listStudents()
        {
            return List.of();
        }

        @Override
        public boolean teacherExists(long id)
        {
            return false;
        }

        @Override
        public boolean studentExists(long id)
        {
            return false;
        }
    }

    private static final class FakeCurriculumService implements ProgramVersionCurriculumService
    {
        private int addModuleCalls;
        private int setCreditRangeCalls;
        private RuntimeException addModuleFailure;

        @Override
        public void setCreditRange(SetProgramVersionCreditRangeCommand command)
        {
            setCreditRangeCalls++;
        }

        @Override
        public ProgramVersionModuleView addModule(AddProgramVersionModuleCommand command)
        {
            addModuleCalls++;
            if (addModuleFailure != null)
            {
                throw addModuleFailure;
            }
            return new ProgramVersionModuleView(command.programVersionId(), command.courseId(),
                    "CS101", "Algorithms", command.credits());
        }

        @Override
        public void removeModule(long programVersionId, UUID courseId)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        private List<ProgramVersionModuleView> modules = List.of();

        @Override
        public List<ProgramVersionModuleView> listModules(long programVersionId)
        {
            return modules;
        }

        @Override
        public long totalCredits(long programVersionId)
        {
            return 0;
        }
    }

    private static final class FakeCourseService implements CourseService
    {
        @Override
        public Course create(CreateCourseCommand command)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public Course get(UUID id)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        private List<Course> courses = List.of();

        @Override
        public List<Course> list()
        {
            return courses;
        }
    }

    private static final class FakePrerequisiteService implements CoursePrerequisiteService
    {
        @Override
        public CoursePrerequisiteView add(AddCoursePrerequisiteCommand command)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public void remove(UUID courseId, UUID requiredCourseId)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        private List<CoursePrerequisiteView> prerequisites = List.of();

        @Override
        public List<CoursePrerequisiteView> listForCourse(UUID courseId)
        {
            return prerequisites;
        }
    }
}
