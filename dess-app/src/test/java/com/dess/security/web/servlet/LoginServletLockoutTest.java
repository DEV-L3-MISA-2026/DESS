package com.dess.security.web.servlet;

import com.dess.security.application.AuthenticationService;
import com.dess.security.application.UserManagementService;
import com.dess.security.application.impl.LoginThrottle;
import com.dess.security.domain.Role;
import com.dess.security.domain.UserAccount;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitaires pour l'Issue #71 :
 * - Vérifie le comportement de verrouillage (lockout) et les messages d'erreur de LoginServlet
 * - Vérifie que le code 429 et le message exact sont retournés quand le compte est bloqué
 */
class LoginServletLockoutTest
{
    private LoginServlet servlet;
    private LoginThrottle throttle;
    private AtomicBoolean authCalled;

    private Map<String, Object> requestAttributes;
    private Map<String, String> requestParams;
    private AtomicInteger responseStatus;
    private String forwardedPath;

    private HttpServletRequest fakeRequest;
    private HttpServletResponse fakeResponse;

    @BeforeEach
    void setUp() throws Exception
    {
        servlet = new LoginServlet();
        throttle = new LoginThrottle();
        authCalled = new AtomicBoolean(false);

        requestAttributes = new HashMap<>();
        requestParams = new HashMap<>();
        responseStatus = new AtomicInteger(200);
        forwardedPath = null;

        // Faux RequestDispatcher pour intercepter le forward vers la JSP
        RequestDispatcher fakeDispatcher = (RequestDispatcher) Proxy.newProxyInstance(
                RequestDispatcher.class.getClassLoader(),
                new Class<?>[]{RequestDispatcher.class},
                (proxy, m, args) -> {
                    if ("forward".equals(m.getName()))
                    {
                        // Enregistre que le forward a eu lieu
                        return null;
                    }
                    return null;
                }
        );

        // Fausse HttpServletResponse
        fakeResponse = (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                (proxy, m, args) -> {
                    if ("setStatus".equals(m.getName()))
                    {
                        responseStatus.set((int) args[0]);
                    }
                    return null;
                }
        );

        // Fausse HttpServletRequest
        fakeRequest = (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, m, args) -> {
                    return switch (m.getName())
                    {
                        case "getParameter" -> requestParams.get(args[0]);
                        case "setAttribute" -> {
                            requestAttributes.put((String) args[0], args[1]);
                            yield null;
                        }
                        case "getAttribute" -> requestAttributes.get(args[0]);
                        case "getRemoteAddr" -> "127.0.0.1";
                        case "getContextPath" -> "/dess";
                        case "getRequestDispatcher" -> {
                            forwardedPath = (String) args[0];
                            yield fakeDispatcher;
                        }
                        case "setCharacterEncoding" -> null;
                        default -> null;
                    };
                }
        );

        // Service d'authentification fictif
        AuthenticationService authService = (username, password) -> {
            authCalled.set(true);
            if ("admin".equals(username) && "secret".equals(password))
            {
                return Optional.of(new UserAccount("u1", "admin", "Admin", "hash", true,
                        Set.of(new Role("ADMIN", "Admin", Set.of()))));
            }
            return Optional.empty();
        };

        // Injection des dépendances dans la servlet via réflexion
        setField(servlet, "authenticationService", authService);
        setField(servlet, "loginThrottle", throttle);
    }

    private static void setField(Object target, String fieldName, Object value) throws Exception
    {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    @Test
    void quand_le_seuil_est_depasse_retourne_statut_429_et_message_de_verrouillage() throws Exception
    {
        String key = "admin|127.0.0.1";

        // Simuler 5 échecs préalables pour verrouiller
        for (int i = 0; i < 5; i++)
        {
            throttle.recordFailure(key);
        }
        assertTrue(throttle.isBlocked(key));

        // Maintenant on tente une connexion
        requestParams.put("username", "admin");
        requestParams.put("password", "secret"); // même avec le bon mot de passe !

        servlet.doPost(fakeRequest, fakeResponse);

        // Vérifications Issue #71 :
        assertEquals(429, responseStatus.get(), "Le statut doit être 429 Too Many Requests");
        assertEquals("Too many failed attempts. Wait five minutes and try again.",
                requestAttributes.get("error"),
                "Le message de lockout doit correspondre exactement aux spécifications");
        assertEquals("/WEB-INF/views/auth/login.jsp", forwardedPath);
        assertFalse(authCalled.get(), "L'authentification ne doit même pas être tentée quand le compte est verrouillé");
    }

    @Test
    void identifiants_incorrects_retournent_401_et_message_d_erreur() throws Exception
    {
        requestParams.put("username", "admin");
        requestParams.put("password", "mauvais_mot_de_passe");

        servlet.doPost(fakeRequest, fakeResponse);

        assertEquals(401, responseStatus.get());
        assertEquals("The username or password is incorrect.", requestAttributes.get("error"));
        assertTrue(authCalled.get());
    }

    @Test
    void champs_vides_retournent_400_et_message_d_erreur() throws Exception
    {
        requestParams.put("username", "");
        requestParams.put("password", "");

        servlet.doPost(fakeRequest, fakeResponse);

        assertEquals(400, responseStatus.get());
        assertEquals("Enter your username and password.", requestAttributes.get("error"));
        assertFalse(authCalled.get());
    }
}
