package com.dess.security.web.controller;

import com.dess.security.application.UserManagementService;
import com.dess.security.domain.Role;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.SessionUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitaires pour l'endpoint REST de changement de mot de passe (Issue #70).
 */
class ChangePasswordResourceTest
{
    private AtomicBoolean changeOwnPasswordCalled;
    private String capturedId;
    private String capturedOld;
    private String capturedNew;

    private UserManagementService mockService;
    private HttpServletRequest fakeRequest;
    private HttpSession fakeSession;
    private Map<String, Object> sessionAttributes;

    @BeforeEach
    void setUp()
    {
        changeOwnPasswordCalled = new AtomicBoolean(false);
        sessionAttributes = new HashMap<>();

        mockService = (UserManagementService) Proxy.newProxyInstance(
                UserManagementService.class.getClassLoader(),
                new Class<?>[]{UserManagementService.class},
                (proxy, method, args) -> {
                    if ("changeOwnPassword".equals(method.getName()))
                    {
                        changeOwnPasswordCalled.set(true);
                        capturedId = (String) args[0];
                        capturedOld = (String) args[1];
                        capturedNew = (String) args[2];

                        if ("wrong".equals(capturedOld))
                        {
                            throw new IllegalArgumentException("Current password is incorrect");
                        }
                        if (((String) args[2]).length() < 6)
                        {
                            throw new IllegalArgumentException("New password must be at least 6 characters");
                        }
                        return null;
                    }
                    return null;
                }
        );

        fakeSession = (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(),
                new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> {
                    if ("getAttribute".equals(method.getName()))
                    {
                        return sessionAttributes.get(args[0]);
                    }
                    return null;
                }
        );

        fakeRequest = (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> {
                    if ("getSession".equals(method.getName()))
                    {
                        return fakeSession;
                    }
                    return null;
                }
        );
    }

    @Test
    void changePassword_requires_authenticated_session()
    {
        // Pas d'utilisateur en session
        AuthResource resource = new AuthResource(null, mockService, fakeRequest);

        try
        {
            resource.changePassword(new AuthResource.ChangePasswordRequest("old", "new123"));
        }
        catch (RuntimeException ignored)
        {
            // Hors WildFly, Response.status(401) lève RuntimeDelegate
        }

        assertFalse(changeOwnPasswordCalled.get(), "L'appel ne doit pas atteindre le service sans session");
    }

    @Test
    void changePassword_calls_service_with_session_user_id()
    {
        UserAccount account = new UserAccount("user-42", "jean", "Jean Dupont", "hash", true,
                Set.of(new Role("PROFESSOR", "Prof", Set.of())));
        sessionAttributes.put(SessionUser.SESSION_ATTRIBUTE, SessionUser.from(account));

        AuthResource resource = new AuthResource(null, mockService, fakeRequest);

        try
        {
            resource.changePassword(new AuthResource.ChangePasswordRequest("ancienSecret", "nouveauSecret123"));
        }
        catch (RuntimeException ignored)
        {
            // En test unitaire hors WildFly, Response.ok() lève RuntimeDelegate
        }

        assertTrue(changeOwnPasswordCalled.get());
        assertEquals("user-42", capturedId);
        assertEquals("ancienSecret", capturedOld);
        assertEquals("nouveauSecret123", capturedNew);
    }
}
