package com.dess.platform.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dess.security.application.UserManagementService;
import com.dess.security.application.impl.UserManagementServiceImpl;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.infrastructure.password.Pbkdf2PasswordEncoder;
import com.dess.security.infrastructure.persistence.InMemoryUserAccountRepository;
import com.dess.security.web.SessionUser;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for the first-start administrator setup page.
 */
class SetupAccountServletTest {

    private SetupAccountServlet servlet;
    private InMemoryUserAccountRepository repository;

    private Map<String, Object> requestAttributes;
    private Map<String, String> requestParams;
    private Map<String, Object> sessionAttributes;
    private AtomicInteger responseStatus;
    private String forwardedPath;
    private String redirectTarget;

    private HttpServletRequest request;
    private HttpServletResponse response;

    @BeforeEach
    void setUp() throws Exception {
        repository = new InMemoryUserAccountRepository(
            new Pbkdf2PasswordEncoder(),
            null,
            null
        );
        UserManagementService accounts = new UserManagementServiceImpl(
            repository,
            new Pbkdf2PasswordEncoder()
        );

        servlet = new SetupAccountServlet();
        setField(servlet, "userManagementService", accounts);

        requestAttributes = new HashMap<>();
        requestParams = new HashMap<>();
        sessionAttributes = new HashMap<>();
        responseStatus = new AtomicInteger(200);
        forwardedPath = null;
        redirectTarget = null;

        request = request();
        response = response();
    }

    @Test
    @DisplayName("GET on an empty database shows the setup form")
    void getShowsTheFormWhenNoAccountExists() throws Exception {
        servlet.doGet(request, response);

        assertEquals(SetupAccountServlet.SETUP_VIEW, forwardedPath);

        Map<?, ?> form = (Map<?, ?>) requestAttributes.get("form");
        assertEquals("admin", form.get("username"));
    }

    @Test
    @DisplayName(
        "A valid POST creates the administrator and continues to the institution setup"
    )
    void validPostCreatesAdministratorAndRedirectsToInstitutionSetup() throws Exception {
        requestParams.put("username", "root");
        requestParams.put("displayName", "Root Administrator");
        requestParams.put("password", "secret123");
        requestParams.put("confirmPassword", "secret123");

        servlet.doPost(request, response);

        assertEquals(
            "/dess-app" + SetupAccountServlet.INSTITUTION_SETUP_PATH,
            redirectTarget
        );

        UserAccount account = repository.findByUsername("root").orElseThrow();
        assertTrue(
            account
                .roles()
                .stream()
                .anyMatch(role -> "ADMIN".equals(role.code())),
            "The first account must be an administrator"
        );

        SessionUser user = (SessionUser) sessionAttributes.get(
            SessionUser.SESSION_ATTRIBUTE
        );
        assertNotNull(user, "The administrator must be signed in after setup");
        assertEquals("root", user.getUsername());
    }

    @Test
    @DisplayName("A short password returns 400 and creates nothing")
    void shortPasswordIsRejected() throws Exception {
        requestParams.put("username", "root");
        requestParams.put("displayName", "Root Administrator");
        requestParams.put("password", "123");
        requestParams.put("confirmPassword", "123");

        servlet.doPost(request, response);

        assertEquals(HttpServletResponse.SC_BAD_REQUEST, responseStatus.get());
        assertEquals(SetupAccountServlet.SETUP_VIEW, forwardedPath);
        assertTrue(
            repository.findAll().isEmpty(),
            "No account must be created"
        );
    }

    @Test
    @DisplayName("Mismatched passwords return 400 and create nothing")
    void mismatchedPasswordsAreRejected() throws Exception {
        requestParams.put("username", "root");
        requestParams.put("displayName", "Root Administrator");
        requestParams.put("password", "secret123");
        requestParams.put("confirmPassword", "secret124");

        servlet.doPost(request, response);

        assertEquals(HttpServletResponse.SC_BAD_REQUEST, responseStatus.get());
        assertTrue(
            repository.findAll().isEmpty(),
            "No account must be created"
        );
    }

    @Test
    @DisplayName("Once an account exists the page only redirects to sign in")
    void existingAccountRedirectsToLogin() throws Exception {
        repository.save(
            new UserAccount(
                "u-1",
                "admin",
                "Administrator",
                "hash",
                true,
                Set.of(RoleCatalog.admin())
            )
        );

        servlet.doGet(request, response);
        assertEquals(
            "/dess-app" + SetupAccountServlet.LOGIN_PATH,
            redirectTarget
        );

        redirectTarget = null;
        servlet.doPost(request, response);
        assertEquals(
            "/dess-app" + SetupAccountServlet.LOGIN_PATH,
            redirectTarget
        );
        assertNull(requestAttributes.get("form"), "The form must not render");
        assertEquals(
            1,
            repository.findAll().size(),
            "No second account must be created"
        );
    }

    private HttpServletRequest request() {
        HttpSession session = session();

        return (HttpServletRequest) Proxy.newProxyInstance(
            HttpServletRequest.class.getClassLoader(),
            new Class<?>[] { HttpServletRequest.class },
            (proxy, method, args) ->
                switch (method.getName()) {
                    case "getParameter" -> requestParams.get(args[0]);
                    case "setCharacterEncoding" -> null;
                    case "getContextPath" -> "/dess-app";
                    case "getSession" -> session;
                    case "changeSessionId" -> null;
                    case "setAttribute" -> {
                        requestAttributes.put((String) args[0], args[1]);
                        yield null;
                    }
                    case "getAttribute" -> requestAttributes.get(args[0]);
                    case "getRequestDispatcher" -> dispatcher((String) args[0]);
                    default -> null;
                }
        );
    }

    private HttpSession session() {
        return (HttpSession) Proxy.newProxyInstance(
            HttpSession.class.getClassLoader(),
            new Class<?>[] { HttpSession.class },
            (proxy, method, args) ->
                switch (method.getName()) {
                    case "setAttribute" -> {
                        sessionAttributes.put((String) args[0], args[1]);
                        yield null;
                    }
                    case "getAttribute" -> sessionAttributes.get(args[0]);
                    default -> null;
                }
        );
    }

    private RequestDispatcher dispatcher(String path) {
        forwardedPath = path;

        return (RequestDispatcher) Proxy.newProxyInstance(
            RequestDispatcher.class.getClassLoader(),
            new Class<?>[] { RequestDispatcher.class },
            (proxy, method, args) -> null
        );
    }

    private HttpServletResponse response() {
        return (HttpServletResponse) Proxy.newProxyInstance(
            HttpServletResponse.class.getClassLoader(),
            new Class<?>[] { HttpServletResponse.class },
            (proxy, method, args) -> {
                switch (method.getName()) {
                    case "setStatus" -> responseStatus.set((Integer) args[0]);
                    case "sendRedirect" -> redirectTarget = (String) args[0];
                    default -> {
                    }
                }
                return null;
            }
        );
    }

    private static void setField(
        Object target,
        String name,
        Object value
    ) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
