package com.dess.security.web;

import com.dess.security.application.AuthenticationService;
import com.dess.security.application.LoginResult;
import com.dess.security.domain.Role;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.controller.AuthResource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitaires pour l'Issue #65 :
 * - Vérifie que l'ID de session change lors d'un login (session fixation defense)
 * - Vérifie que la session est invalidée au logout
 */
class SessionSecurityTest {

    private boolean sessionIdChanged;
    private boolean sessionInvalidated;
    private Map<String, Object> sessionAttributes;

    private HttpServletRequest fakeRequest;
    private HttpSession fakeSession;

    @BeforeEach
    void setUp() {
        sessionIdChanged = false;
        sessionInvalidated = false;
        sessionAttributes = new HashMap<>();

        // 1. Simuler HttpSession très simplement via Proxy Java
        fakeSession = (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(),
                new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("invalidate".equals(name)) {
                        sessionInvalidated = true;
                        return null;
                    }
                    if ("setAttribute".equals(name)) {
                        sessionAttributes.put((String) args[0], args[1]);
                        return null;
                    }
                    if ("getAttribute".equals(name)) {
                        return sessionAttributes.get(args[0]);
                    }
                    return null;
                }
        );

        // 2. Simuler HttpServletRequest très simplement via Proxy Java
        fakeRequest = (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("changeSessionId".equals(name)) {
                        sessionIdChanged = true;
                        return "new-session-id";
                    }
                    if ("getSession".equals(name)) {
                        return fakeSession;
                    }
                    return null;
                }
        );
    }

    @Test
    void login_rotates_session_id_against_fixation() {
        // Service d'authentification fictif qui accepte "admin" / "admin123"
        UserAccount user = new UserAccount("u-1", "admin", "Admin", "hash", true, Set.of(new Role("ADMIN", "Admin", Set.of())));
        AuthenticationService authService = new AuthenticationService()
        {
            @Override
            public Optional<UserAccount> authenticate(String username, String password)
            {
                return Optional.of(user);
            }

            @Override
            public LoginResult login(String username, String password, String clientAddress)
            {
                return LoginResult.success(user);
            }
        };

        AuthResource resource = new AuthResource(authService, fakeRequest);
        try {
            resource.login(new AuthResource.LoginRequest("admin", "admin123"));
        } catch (RuntimeException ignored) {
            // En test unitaire hors de WildFly, Response.ok(...) lève RuntimeDelegate introuvable.
            // On s'intéresse uniquement aux effets sur la session avant la construction de la Response.
        }

        // Vérifications
        assertTrue(sessionIdChanged, "changeSessionId() doit être appelé pour éviter la fixation de session");
        assertNotNull(sessionAttributes.get(SessionUser.SESSION_ATTRIBUTE), "L'utilisateur doit être stocké en session");
    }

    @Test
    void logout_invalidates_session() {
        AuthenticationService authService = new AuthenticationService()
        {
            @Override
            public Optional<UserAccount> authenticate(String username, String password)
            {
                return Optional.empty();
            }

            @Override
            public LoginResult login(String username, String password, String clientAddress)
            {
                return LoginResult.invalid();
            }
        };

        AuthResource resource = new AuthResource(authService, fakeRequest);
        try {
            resource.logout();
        } catch (RuntimeException ignored) {
            // En test unitaire hors de WildFly, Response.ok(...) lève RuntimeDelegate introuvable.
        }

        // Vérification
        assertTrue(sessionInvalidated, "session.invalidate() doit être appelé lors de la déconnexion");
    }
}