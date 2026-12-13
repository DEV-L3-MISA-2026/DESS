package com.dess.platform.web;

import com.dess.academic.application.CreateProgramCommand;
import com.dess.academic.application.CreateProgramVersionCommand;
import com.dess.academic.application.EnrollStudentCommand;
import com.dess.academic.application.ProgramEnrollmentService;
import com.dess.academic.application.ProgramService;
import com.dess.academic.domain.AcademicProgram;
import com.dess.academic.domain.AcademicProgramStatus;
import com.dess.academic.domain.ProgramEnrollment;
import com.dess.academic.domain.ProgramVersion;
import com.dess.academic.domain.ProgramVersionStatus;
import com.dess.people.application.CreateStudentCommand;
import com.dess.people.application.CreateTeacherCommand;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.people.domain.TeacherProfile;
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
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class ProgramServletTest
{
    private ProgramServlet servlet;
    private FakeProgramService programService;

    @BeforeEach
    void setUp() throws Exception
    {
        servlet = new ProgramServlet();
        programService = new FakeProgramService();
        setField(servlet, "programService", programService);
        setField(servlet, "enrollmentService", new FakeEnrollmentService());
        setField(servlet, "peopleService", new FakePeopleService());
        setField(servlet, "authorizationService", new AuthorizationServiceImpl());
    }

    @Test
    void anAdministratorCreatesAVersionAndIsRedirectedToIt() throws Exception
    {
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), Map.of(
                "programId", "10",
                "action", "createVersion",
                "code", "2026",
                "effectiveFrom", "2026-09-01",
                "effectiveTo", "")), response.proxy());

        assertEquals(1, programService.createVersionCalls);
        assertEquals("/dess/app/academic/programs?programId=10&versionId=7",
                response.redirect);
    }

    @Test
    void anInvalidDateReturns400AndKeepsTheEnteredValue() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), Map.of(
                "programId", "10",
                "action", "createVersion",
                "code", "2026",
                "effectiveFrom", "not-a-date"), attributes, response), response.proxy());

        assertEquals(400, response.status);
        ProgramDetailView view = (ProgramDetailView) attributes.get("page");
        assertNotNull(view);
        assertEquals("not-a-date", view.getVersionForm().get("effectiveFrom"));
        assertNotNull(view.getVersionErrors().get("effectiveFrom"));
        assertEquals(0, programService.createVersionCalls);
    }

    @Test
    void aProfessorCannotCreateAVersion() throws Exception
    {
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(professor(), Map.of(
                "programId", "10",
                "action", "createVersion",
                "code", "2026",
                "effectiveFrom", "2026-09-01")), response.proxy());

        assertEquals(403, response.status);
        assertEquals(0, programService.createVersionCalls);
        assertNull(response.redirect);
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

        @Override
        public List<AcademicProgram> listAll()
        {
            return List.of(new AcademicProgram(10L, "LICENCE", "Licence 3",
                    AcademicProgramStatus.ACTIVE));
        }

        @Override
        public List<ProgramVersion> listVersions(long programId)
        {
            return List.of();
        }

        @Override
        public ProgramVersion createVersion(CreateProgramVersionCommand command)
        {
            createVersionCalls++;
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
        public ProgramVersion activateVersion(long programVersionId)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public ProgramVersion archiveVersion(long programVersionId)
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
}
