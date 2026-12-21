package com.dess.security.web.filter;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.dess.security.domain.Role;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.SessionUser;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * @brief QUA-1: drives the real {@link SecurityFilter} with every module role and checks
 *        which pages it may open and which writes it may send.
 *
 * <p>A reader may open its own module and nothing else, and every write there is refused with
 * 403. An editor may also write in its own module only. The security manager reaches the
 * security page only. Every role keeps the overview.</p>
 */
class ModuleRolesAccessMatrixTest
{
    private static final String CONTEXT = "/dess-app";

    /** Page paths of each module, as the filter sees them. */
    private static final Map<String, List<String>> AREAS = Map.of(
            "institution", List.of("/"),
            "people", List.of("/app/people", "/app/people/students"),
            "academic", List.of("/app/academic", "/app/academic/groups"),
            "scheduling", List.of("/app/scheduling", "/app/scheduling/timetable"),
            "assessment", List.of("/app/assessments", "/app/exam-sessions",
                    "/app/exam-sessions/seating", "/app/examinations", "/app/results"),
            "security", List.of("/app/security"));

    private SecurityFilter filter;

    @BeforeEach
    void setUp()
    {
        filter = new SecurityFilter();
    }

    @ParameterizedTest
    @ValueSource(strings = {"institution", "people", "academic", "scheduling", "assessment"})
    void readerOpensItsModuleButCannotWriteThere(String module) throws Exception
    {
        SessionUser reader = user(RoleCatalog.forModule(module, false));

        for (String path : AREAS.get(module))
        {
            assertEquals(200, status(reader, path, "GET"), module + " reader GET " + path);
            assertEquals(403, status(reader, path, "POST"), module + " reader POST " + path);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"institution", "people", "academic", "scheduling", "assessment"})
    void readerIsRefusedEveryOtherModule(String module) throws Exception
    {
        SessionUser reader = user(RoleCatalog.forModule(module, false));

        for (Map.Entry<String, List<String>> area : AREAS.entrySet())
        {
            if (area.getKey().equals(module))
            {
                continue;
            }
            for (String path : area.getValue())
            {
                assertEquals(403, status(reader, path, "GET"), module + " reader GET " + path);
                assertEquals(403, status(reader, path, "POST"), module + " reader POST " + path);
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"institution", "people", "academic", "scheduling", "assessment"})
    void editorWritesOnlyInItsModule(String module) throws Exception
    {
        SessionUser editor = user(RoleCatalog.forModule(module, true));

        for (Map.Entry<String, List<String>> area : AREAS.entrySet())
        {
            int expected = area.getKey().equals(module) ? 200 : 403;
            for (String path : area.getValue())
            {
                assertEquals(expected, status(editor, path, "GET"),
                        module + " editor GET " + path);
                assertEquals(expected, status(editor, path, "POST"),
                        module + " editor POST " + path);
            }
        }
    }

    @Test
    void securityManagerReachesOnlyTheSecurityPage() throws Exception
    {
        SessionUser manager = user(RoleCatalog.forModule("security", true));

        assertEquals(200, status(manager, "/app/security", "GET"));
        assertEquals(200, status(manager, "/app/security", "POST"));
        for (Map.Entry<String, List<String>> area : AREAS.entrySet())
        {
            if (!area.getKey().equals("security"))
            {
                for (String path : area.getValue())
                {
                    assertEquals(403, status(manager, path, "GET"), "manager GET " + path);
                }
            }
        }
    }

    @Test
    void studentWithSecurityManagerOpensEveryModuleGrantedByItsRoles() throws Exception
    {
        SessionUser studentManager = user(RoleCatalog.student(),
                RoleCatalog.forModule("security", true));

        assertEquals(200, status(studentManager, "/app/security", "GET"));
        assertEquals(200, status(studentManager, "/app/security", "POST"));
        assertEquals(200, status(studentManager, "/", "GET"));
        assertEquals(200, status(studentManager, "/app/academic", "GET"));
        assertEquals(200, status(studentManager, "/app/scheduling", "GET"));
        assertEquals(200, status(studentManager, "/app/exam-sessions", "GET"));
        assertEquals(403, status(studentManager, "/app/people", "POST"));
        assertEquals(403, status(studentManager, "/app/people", "GET"));
        assertEquals(403, status(studentManager, "/app/academic", "POST"));
    }

    @Test
    void professorWithSecurityManagerOpensTheSecurityPageOnly() throws Exception
    {
        SessionUser professorManager = user(RoleCatalog.professor(),
                RoleCatalog.forModule("security", true));

        assertEquals(200, status(professorManager, "/app/security", "GET"));
        assertEquals(200, status(professorManager, "/app/people", "GET"));
        assertEquals(403, status(professorManager, "/app/people", "POST"));
    }

    @Test
    void studentWithoutSupplementaryPermissionStaysOutOfTheSecurityPage() throws Exception
    {
        SessionUser student = user(RoleCatalog.student());
        assertEquals(403, status(student, "/app/security", "GET"));
        assertEquals(200, status(student, "/app/academic", "GET"));
        assertEquals(403, status(student, "/app/academic", "POST"));
        assertEquals(403, status(user(RoleCatalog.professor()), "/app/security", "GET"));
    }

    @Test
    void studentWithPeopleReadPermissionCanOpenPeopleReadOnly() throws Exception
    {
        SessionUser studentReader = user(RoleCatalog.student(),
                RoleCatalog.forModule("people", false));

        assertEquals(200, status(studentReader, "/app/people", "GET"));
        assertEquals(403, status(studentReader, "/app/people", "POST"));
    }

    @Test
    void studentWithAcademicEditorWritesAcademicButNotPeople() throws Exception
    {
        SessionUser academicEditor = user(RoleCatalog.student(),
                RoleCatalog.forModule("academic", true));

        assertEquals(200, status(academicEditor, "/app/academic", "POST"));
        assertEquals(403, status(academicEditor, "/app/people", "POST"));
        assertEquals(403, status(academicEditor, "/app/security", "GET"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"institution", "people", "academic", "scheduling", "assessment"})
    void everyModuleRoleKeepsTheOverviewButNotTheStudentSpace(String module) throws Exception
    {
        SessionUser reader = user(RoleCatalog.forModule(module, false));

        assertEquals(200, status(reader, "/app", "GET"));
        assertEquals(403, status(reader, "/app/student", "GET"));
    }

    @Test
    void refusedApiCallGetsAJsonError() throws Exception
    {
        SessionUser student = user(RoleCatalog.student());
        AtomicInteger status = new AtomicInteger(200);
        AtomicReference<String> contentType = new AtomicReference<>();
        StringWriter body = new StringWriter();
        AtomicBoolean chainCalled = new AtomicBoolean(false);

        filter.doFilter(request(student, CONTEXT + "/api/search/rooms", "GET"),
                response(status, contentType, body), (req, res) -> chainCalled.set(true));

        assertFalse(chainCalled.get());
        assertEquals(403, status.get());
        assertEquals("application/json", contentType.get());
        assertTrue(body.toString().contains("\"code\":\"FORBIDDEN\""), body.toString());
    }

    @Test
    void refusedPageGoesToTheErrorPage() throws Exception
    {
        SessionUser reader = user(RoleCatalog.forModule("people", false));
        AtomicInteger status = new AtomicInteger(200);
        AtomicReference<String> contentType = new AtomicReference<>();
        StringWriter body = new StringWriter();

        filter.doFilter(request(reader, CONTEXT + "/app/security", "GET"),
                response(status, contentType, body), (req, res) -> { });

        // sendError hands the request to the 403 page in web.xml; no JSON for a page.
        assertEquals(403, status.get());
        assertEquals("", body.toString());
    }

    private int status(SessionUser user, String path, String method) throws Exception
    {
        AtomicInteger status = new AtomicInteger(200);
        AtomicBoolean chainCalled = new AtomicBoolean(false);

        filter.doFilter(request(user, CONTEXT + path, method),
                response(status, new AtomicReference<>(), new StringWriter()),
                (req, res) -> chainCalled.set(true));

        return chainCalled.get() ? 200 : status.get();
    }

    private static SessionUser user(Role role, Role... extraRoles)
    {
        java.util.Set<Role> roles = new java.util.LinkedHashSet<>();
        roles.add(role);
        roles.addAll(java.util.List.of(extraRoles));
        return SessionUser.from(new UserAccount("u-multi", "multi", "Multi",
                "hash", true, roles));
    }

    private static SessionUser user(Role role)
    {
        return SessionUser.from(new UserAccount("u-" + role.code(), role.code().toLowerCase(),
                role.code(), "hash", true, Set.of(role)));
    }

    private static HttpServletRequest request(SessionUser user, String uri, String httpMethod)
    {
        HttpSession session = (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(),
                new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> "getAttribute".equals(method.getName())
                        && SessionUser.SESSION_ATTRIBUTE.equals(args[0]) ? user : null);

        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getRequestURI" -> uri;
                    case "getContextPath" -> CONTEXT;
                    case "getMethod" -> httpMethod;
                    case "getSession" -> session;
                    default -> null;
                });
    }

    private static HttpServletResponse response(AtomicInteger status,
                                                AtomicReference<String> contentType,
                                                StringWriter body)
    {
        PrintWriter writer = new PrintWriter(body, true);
        return (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "sendError", "setStatus" -> {
                        status.set((Integer) args[0]);
                        yield null;
                    }
                    case "setContentType" -> {
                        contentType.set((String) args[0]);
                        yield null;
                    }
                    case "getWriter" -> writer;
                    default -> null;
                });
    }
}
