package com.dess.security.web.filter;

import com.dess.security.application.UserManagementService;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.SessionUser;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the pure path rules of {@link SecurityFilter}.
 */
class SecurityFilterTest
{
    private SecurityFilter filter;

    @BeforeEach
    void setUp()
    {
        filter = new SecurityFilter();
    }

    @Test
    void healthAndLoginApiArePublic()
    {
        assertTrue(filter.estRoutePublique("/api/health"));
        assertTrue(filter.estRoutePublique("/api/auth/login"));
    }

    @Test
    void loginPageAndAssetsArePublic()
    {
        assertTrue(filter.estRoutePublique("/login"));
        assertTrue(filter.estRoutePublique("/join"));
        assertTrue(filter.estRoutePublique("/assets/css/tokens.css"));
        assertTrue(filter.estRoutePublique("/assets/js/shell.js"));
    }

    @Test
    void applicationPagesAndOtherApisAreProtected()
    {
        assertFalse(filter.estRoutePublique("/"));
        assertFalse(filter.estRoutePublique("/app"));
        assertFalse(filter.estRoutePublique("/app/people"));
        assertFalse(filter.estRoutePublique("/api/users"));
        assertFalse(filter.estRoutePublique("/login/extra"));
    }

    @Test
    void nullAndEmptyPathsAreProtected()
    {
        assertFalse(filter.estRoutePublique(""));
        assertFalse(filter.estRoutePublique(null));
    }

    @Test
    void applicationPagesAskTheBrowserNotToCacheThem() throws Exception
    {
        AtomicReference<String> cacheControl = new AtomicReference<>();

        filter.doFilter(request("/app/app", "/app"), response(cacheControl),
                noOpChain());

        assertEquals("no-store", cacheControl.get());
    }

    @Test
    void staticAssetsKeepTheirNormalCaching() throws Exception
    {
        AtomicReference<String> cacheControl = new AtomicReference<>();

        filter.doFilter(request("/app/assets/css/tokens.css", "/app"),
                response(cacheControl), noOpChain());

        assertNull(cacheControl.get());
    }

    private static HttpServletRequest request(String uri, String context)
    {
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getRequestURI" -> uri;
                    case "getContextPath" -> context;
                    case "getSession" -> null;
                    case "getQueryString" -> null;
                    default -> null;
                });
    }

    private static HttpServletResponse response(AtomicReference<String> cacheControl)
    {
        return (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) ->
                {
                    if ("setHeader".equals(method.getName())
                            && "Cache-Control".equals(args[0]))
                    {
                        cacheControl.set((String) args[1]);
                    }
                    return null;
                });
    }

    private static FilterChain noOpChain()
    {
        return (request, response) ->
        {
        };
    }

    @Test
    void professorWritesIncludeOwnCourseAssessmentCreationOnly()
    {
        assertTrue(filter.estCheminProfesseur(
                "/app/professor/create-exam", "POST"));
        assertTrue(filter.estCheminProfesseur(
                "/app/professor/request-session", "POST"));
        assertTrue(filter.estCheminProfesseur(
                "/api/search/rooms-available", "GET"));
        assertFalse(filter.estCheminProfesseur(
                "/api/search/rooms-available", "POST"));
        assertFalse(filter.estCheminProfesseur("/app/assessments", "POST"));
        assertFalse(filter.estCheminProfesseur(
                "/app/exam-sessions/requests", "POST"));
    }

    @Test
    void institutionWritesAreDetectedOnRootEditorAndAliases()
    {
        assertTrue(filter.estEcritureInstitution("/", "POST"));
        assertTrue(filter.estEcritureInstitution("", "POST"));
        assertTrue(filter.estEcritureInstitution("/index.jsp", "POST"));
        assertTrue(filter.estEcritureInstitution("/", "post"));
        assertTrue(filter.estEcritureInstitution("/index.jsp;foo", "POST"));
        assertTrue(filter.estEcritureInstitution("/%69ndex.jsp", "POST"));
        assertTrue(filter.estEcritureInstitution("//index.jsp", "POST"));
        assertTrue(filter.estEcritureInstitution("/;x", "POST"));
    }

    @Test
    void institutionReadsAndKnownWriteAreasAreNotInstitutionWrites()
    {
        assertFalse(filter.estEcritureInstitution("/", "GET"));
        assertFalse(filter.estEcritureInstitution("/index.jsp", "HEAD"));
        assertFalse(filter.estEcritureInstitution("/", "OPTIONS"));
        assertFalse(filter.estEcritureInstitution("/app/people", "POST"));
        assertFalse(filter.estEcritureInstitution("/api/users", "POST"));
        assertFalse(filter.estEcritureInstitution("/login", "POST"));
        assertFalse(filter.estEcritureInstitution("/logout", "POST"));
        assertFalse(filter.estEcritureInstitution("/assets/css/tokens.css", "POST"));
        assertFalse(filter.estEcritureInstitution("/favicon.ico", "POST"));
        assertFalse(filter.estEcritureInstitution(null, "POST"));
        assertFalse(filter.estEcritureInstitution("/", null));
    }

    @Test
    void setupPageAndItsWritesAreNotTreatedAsInstitutionWrites()
    {
        assertTrue(filter.estRoutePublique("/setup"));
        assertFalse(filter.estEcritureInstitution("/setup", "POST"));
    }

    @Test
    void freshDatabaseRedirectsBrowserRequestsToSetup() throws Exception
    {
        SecurityFilter scoped = filterWithAccounts(true);
        AtomicBoolean chainCalled = new AtomicBoolean(false);
        AtomicReference<String> redirect = new AtomicReference<>();

        scoped.doFilter(anonymousRequest("/dess-app/app", "/dess-app", "GET"),
                redirectResponse(redirect), (req, res) -> chainCalled.set(true));

        assertFalse(chainCalled.get(), "The request must not reach the application");
        assertEquals("/dess-app/setup", redirect.get());
    }

    @Test
    void freshDatabaseStillServesTheSetupPageAndItsAssets() throws Exception
    {
        SecurityFilter scoped = filterWithAccounts(true);

        for (String uri : List.of("/dess-app/setup", "/dess-app/assets/css/tokens.css"))
        {
            AtomicBoolean chainCalled = new AtomicBoolean(false);

            scoped.doFilter(anonymousRequest(uri, "/dess-app", "GET"),
                    redirectResponse(new AtomicReference<>()),
                    (req, res) -> chainCalled.set(true));

            assertTrue(chainCalled.get(), uri + " must pass the filter");
        }
    }

    @Test
    void withAccountsPresentAnAnonymousRequestGoesToLogin() throws Exception
    {
        SecurityFilter scoped = filterWithAccounts(false);
        AtomicBoolean chainCalled = new AtomicBoolean(false);
        AtomicReference<String> redirect = new AtomicReference<>();

        scoped.doFilter(anonymousRequest("/dess-app/app", "/dess-app", "GET"),
                redirectResponse(redirect), (req, res) -> chainCalled.set(true));

        assertFalse(chainCalled.get());
        assertTrue(redirect.get().startsWith("/dess-app/login?next="),
                "Expected the sign-in redirect, got " + redirect.get());
    }

    private static SecurityFilter filterWithAccounts(boolean empty) throws Exception
    {
        UserManagementService accounts = (UserManagementService) Proxy.newProxyInstance(
                UserManagementService.class.getClassLoader(),
                new Class<?>[]{UserManagementService.class},
                (proxy, method, args) -> "findAll".equals(method.getName())
                        ? (empty ? List.of() : List.of(new UserAccount("u-1", "admin", "Administrator",
                                "hash", true, Set.of(RoleCatalog.admin()))))
                        : null);

        SecurityFilter scoped = new SecurityFilter();
        Field field = SecurityFilter.class.getDeclaredField("userManagementService");
        field.setAccessible(true);
        field.set(scoped, accounts);

        return scoped;
    }

    private static HttpServletRequest anonymousRequest(String uri, String context, String method)
    {
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, m, args) -> switch (m.getName())
                {
                    case "getRequestURI" -> uri;
                    case "getContextPath" -> context;
                    case "getMethod" -> method;
                    case "getSession" -> null;
                    case "getQueryString" -> null;
                    default -> null;
                });
    }

    private static HttpServletResponse redirectResponse(AtomicReference<String> target)
    {
        return (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) ->
                {
                    if ("sendRedirect".equals(method.getName()))
                    {
                        target.set((String) args[0]);
                    }
                    return null;
                });
    }

    @Test
    void requiredPermissionMapsEveryModuleRoute()
    {
        assertEquals(RoleCatalog.SECURITY_MANAGE, filter.requiredPermission("/app/security", "GET"));
        assertEquals(RoleCatalog.SECURITY_MANAGE, filter.requiredPermission("/app/security", "POST"));

        assertEquals(RoleCatalog.PEOPLE_READ, filter.requiredPermission("/app/people", "GET"));
        assertEquals(RoleCatalog.PEOPLE_WRITE, filter.requiredPermission("/app/people", "POST"));

        assertEquals(RoleCatalog.ACADEMIC_READ, filter.requiredPermission("/app/academic", "GET"));
        assertEquals(RoleCatalog.ACADEMIC_WRITE, filter.requiredPermission("/app/academic", "POST"));

        assertEquals(RoleCatalog.SCHEDULING_READ, filter.requiredPermission("/app/scheduling", "GET"));
        assertEquals(RoleCatalog.SCHEDULING_WRITE, filter.requiredPermission("/app/scheduling", "POST"));

        assertEquals(RoleCatalog.ASSESSMENT_READ, filter.requiredPermission("/app/assessments", "GET"));
        assertEquals(RoleCatalog.ASSESSMENT_WRITE, filter.requiredPermission("/app/assessments", "POST"));
        assertEquals(RoleCatalog.ASSESSMENT_READ, filter.requiredPermission("/app/exam-sessions", "GET"));
        assertEquals(RoleCatalog.ASSESSMENT_WRITE, filter.requiredPermission("/app/exam-sessions/sessions", "POST"));
        assertEquals(RoleCatalog.ASSESSMENT_WRITE, filter.requiredPermission("/app/exam-sessions/seating", "POST"));
        assertEquals(RoleCatalog.ASSESSMENT_READ, filter.requiredPermission("/app/examinations", "GET"));
        assertEquals(RoleCatalog.ASSESSMENT_READ, filter.requiredPermission("/app/results/detail", "GET"));
        assertEquals(RoleCatalog.ASSESSMENT_WRITE, filter.requiredPermission("/app/results/entry", "POST"));

        assertEquals(RoleCatalog.INSTITUTION_READ, filter.requiredPermission("/", "GET"));
        assertEquals(RoleCatalog.INSTITUTION_READ, filter.requiredPermission("/index.jsp", "GET"));
        assertEquals(RoleCatalog.INSTITUTION_WRITE, filter.requiredPermission("/", "POST"));

        assertNull(filter.requiredPermission("/app", "GET"));
        assertNull(filter.requiredPermission("/logout", "POST"));
        assertNull(filter.requiredPermission("/api/auth/password", "POST"));
    }

    @Test
    void roleLimitedToOneModuleCanAccessOnlyItsModuleInFilter() throws Exception
    {
        SessionUser scheduler = SessionUser.from(new UserAccount(
                "u-sched", "scheduler", "Scheduler", "hash", true,
                Set.of(RoleCatalog.forModule("scheduling", true))));

        assertAllowed(scheduler, "/dess-app/app/scheduling", "/dess-app", "GET");
        assertAllowed(scheduler, "/dess-app/app/scheduling", "/dess-app", "POST");
        assertAllowed(scheduler, "/dess-app/app", "/dess-app", "GET");

        assertForbidden(scheduler, "/dess-app/app/people", "/dess-app", "GET");
        assertForbidden(scheduler, "/dess-app/app/academic", "/dess-app", "GET");
        assertForbidden(scheduler, "/dess-app/app/exam-sessions", "/dess-app", "GET");
        assertForbidden(scheduler, "/dess-app/app/security", "/dess-app", "GET");
        assertForbidden(scheduler, "/dess-app/", "/dess-app", "GET");
        assertForbidden(scheduler, "/dess-app/", "/dess-app", "POST");
    }

    @Test
    void adminKeepsAccessToEveryModuleInFilter() throws Exception
    {
        SessionUser admin = SessionUser.from(new UserAccount(
                "u-admin", "admin", "Administrator", "hash", true,
                Set.of(RoleCatalog.admin())));

        assertAllowed(admin, "/dess-app/app/security", "/dess-app", "POST");
        assertAllowed(admin, "/dess-app/app/people", "/dess-app", "POST");
        assertAllowed(admin, "/dess-app/app/academic", "/dess-app", "POST");
        assertAllowed(admin, "/dess-app/app/scheduling", "/dess-app", "POST");
        assertAllowed(admin, "/dess-app/app/results/entry", "/dess-app", "POST");
        assertAllowed(admin, "/dess-app/", "/dess-app", "POST");
    }

    @Test
    void studentCanUseItsPersonalSpaceAndEveryGrantedReadModule() throws Exception
    {
        SessionUser student = student();

        assertAllowed(student, "/dess-app/app", "/dess-app", "GET");
        assertAllowed(student, "/dess-app/app/student", "/dess-app", "GET");
        assertAllowed(student, "/dess-app/app/student/academic", "/dess-app", "GET");
        assertAllowed(student, "/dess-app/app/student/schedule", "/dess-app", "GET");
        assertAllowed(student, "/dess-app/app/student/exams", "/dess-app", "GET");
        assertAllowed(student, "/dess-app/app/student/results", "/dess-app", "GET");
        assertAllowed(student, "/dess-app/app/institution", "/dess-app", "GET");
        assertAllowed(student, "/dess-app/app/academic", "/dess-app", "GET");
        assertAllowed(student, "/dess-app/app/scheduling", "/dess-app", "GET");
        assertAllowed(student, "/dess-app/app/results", "/dess-app", "GET");
        assertAllowed(student, "/dess-app/logout", "/dess-app", "POST");
        assertAllowed(student, "/dess-app/api/auth/logout", "/dess-app", "POST");
        assertAllowed(student, "/dess-app/api/auth/password", "/dess-app", "POST");
        assertAllowed(student, "/dess-app/language", "/dess-app", "POST");
    }

    @Test
    void studentCanOnlyWriteModulesForWhichItHasWritePermission() throws Exception
    {
        SessionUser student = student();

        assertForbidden(student, "/dess-app/app/security", "/dess-app", "GET");
        assertForbidden(student, "/dess-app/app/security", "/dess-app", "POST");
        assertForbidden(student, "/dess-app/app/people", "/dess-app", "GET");
        assertForbidden(student, "/dess-app/app/people", "/dess-app", "POST");
        assertForbidden(student, "/dess-app/app/academic", "/dess-app", "POST");
        assertForbidden(student, "/dess-app/app/academic/groups", "/dess-app", "POST");
        assertForbidden(student, "/dess-app/app/scheduling", "/dess-app", "POST");
        assertForbidden(student, "/dess-app/app/assessments", "/dess-app", "POST");
        assertForbidden(student, "/dess-app/app/exam-sessions", "/dess-app", "POST");
        assertForbidden(student, "/dess-app/app/exam-sessions/schedule", "/dess-app", "POST");
        assertForbidden(student, "/dess-app/app/results", "/dess-app", "POST");
        assertForbidden(student, "/dess-app/api/search/students", "/dess-app", "GET");
        assertAllowed(student, "/dess-app/", "/dess-app", "GET");
        assertAllowed(student, "/dess-app/index.jsp", "/dess-app", "GET");
        assertForbidden(student, "/dess-app/app/student-extra", "/dess-app", "GET");
        assertForbidden(student, "/dess-app/app/student", "/dess-app", "POST");
        assertForbidden(student, "/dess-app/logout", "/dess-app", "GET");
    }

    @Test
    void studentPathRuleRefusesNullAndNonStudentPaths()
    {
        assertFalse(filter.estCheminEtudiant(null, "GET"));
        assertFalse(filter.estCheminEtudiant("/app/people", "GET"));
        assertFalse(filter.estCheminEtudiant("/app/student/../people", "GET"));
    }

    @Test
    void professorOnlyAccountCanUseOnlyTheProfessorExamSpace() throws Exception
    {
        SessionUser professor = professor();

        assertAllowed(professor, "/dess-app/app", "/dess-app", "GET");
        assertAllowed(professor, "/dess-app/app/professor", "/dess-app", "GET");
        assertAllowed(professor, "/dess-app/app/professor/session", "/dess-app", "GET");
        assertAllowed(professor, "/dess-app/logout", "/dess-app", "POST");
        assertAllowed(professor, "/dess-app/api/auth/password", "/dess-app", "POST");
        assertAllowed(professor, "/dess-app/app/professor/attendance", "/dess-app", "GET");
        assertAllowed(professor, "/dess-app/app/professor/attendance", "/dess-app", "POST");
        assertAllowed(professor, "/dess-app/language", "/dess-app", "POST");
    }

    @Test
    void professorCanUseModulesGrantedByItsRole() throws Exception
    {
        SessionUser professor = professor();

        assertForbidden(professor, "/dess-app/app/security", "/dess-app", "GET");
        assertAllowed(professor, "/dess-app/app/people", "/dess-app", "GET");
        assertForbidden(professor, "/dess-app/app/people", "/dess-app", "POST");
        assertAllowed(professor, "/dess-app/app/academic", "/dess-app", "GET");
        assertForbidden(professor, "/dess-app/app/academic", "/dess-app", "POST");
        assertAllowed(professor, "/dess-app/app/scheduling", "/dess-app", "GET");
        assertForbidden(professor, "/dess-app/app/scheduling", "/dess-app", "POST");
        assertAllowed(professor, "/dess-app/app/assessments", "/dess-app", "GET");
        assertAllowed(professor, "/dess-app/app/exam-sessions", "/dess-app", "GET");
        assertAllowed(professor, "/dess-app/app/exam-sessions/seating", "/dess-app", "GET");
        assertAllowed(professor, "/dess-app/app/results", "/dess-app", "GET");
        assertAllowed(professor, "/dess-app/app/results", "/dess-app", "POST");
        assertForbidden(professor, "/dess-app/app/student", "/dess-app", "GET");
        assertForbidden(professor, "/dess-app/api/search/students", "/dess-app", "GET");
        assertForbidden(professor, "/dess-app/app/professor", "/dess-app", "POST");
        assertForbidden(professor, "/dess-app/app/professor-extra", "/dess-app", "GET");
    }

    @Test
    void professorPathRuleRefusesNullAndNonProfessorPaths()
    {
        assertFalse(filter.estCheminProfesseur(null, "GET"));
        assertFalse(filter.estCheminProfesseur("/app/people", "GET"));
        assertFalse(filter.estCheminProfesseur("/app/professor/../people", "GET"));
    }

    private static SessionUser professor()
    {
        return SessionUser.from(new UserAccount("u-professor", "prof@example.com",
                "Professor", "hash", true, Set.of(RoleCatalog.professor())));
    }

    private static SessionUser student()
    {
        return SessionUser.from(new UserAccount("u-student", "student@example.com",
                "Student", "hash", true, Set.of(RoleCatalog.student())));
    }

    private void assertAllowed(SessionUser user, String uri, String context, String method)
            throws Exception
    {
        AtomicInteger status = new AtomicInteger(200);
        AtomicBoolean chainCalled = new AtomicBoolean(false);
        filter.doFilter(
                authenticatedRequest(uri, context, method, user),
                statusResponse(status),
                (req, res) -> chainCalled.set(true));

        assertTrue(chainCalled.get(), "Expected access allowed for " + method + " " + uri);
        assertEquals(200, status.get());
    }

    private void assertForbidden(SessionUser user, String uri, String context, String method)
            throws Exception
    {
        AtomicInteger status = new AtomicInteger(200);
        AtomicBoolean chainCalled = new AtomicBoolean(false);
        filter.doFilter(
                authenticatedRequest(uri, context, method, user),
                statusResponse(status),
                (req, res) -> chainCalled.set(true));

        assertFalse(chainCalled.get(), "Expected 403 for " + method + " " + uri);
        assertEquals(HttpServletResponse.SC_FORBIDDEN, status.get());
    }

    private static HttpServletRequest authenticatedRequest(String uri, String context,
                                                           String httpMethod, SessionUser user)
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
                    case "getContextPath" -> context;
                    case "getMethod" -> httpMethod;
                    case "getSession" -> session;
                    case "getQueryString" -> null;
                    default -> null;
                });
    }

    private static HttpServletResponse statusResponse(AtomicInteger status)
    {
        return (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) ->
                {
                    if ("sendError".equals(method.getName()) || "setStatus".equals(method.getName()))
                    {
                        status.set((Integer) args[0]);
                    }
                    if ("getWriter".equals(method.getName()))
                    {
                        return new java.io.PrintWriter(new java.io.StringWriter());
                    }
                    return null;
                });
    }
}
