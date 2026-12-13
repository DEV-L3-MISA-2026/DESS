package com.dess.security.web.servlet;

import com.dess.security.application.AuthenticationService;
import com.dess.security.application.impl.AuthenticationServiceImpl;
import com.dess.security.application.impl.LoginThrottle;
import com.dess.security.infrastructure.password.Pbkdf2PasswordEncoder;
import com.dess.security.infrastructure.persistence.InMemoryUserAccountRepository;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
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

        requestAttributes = new HashMap<>();
        requestParams = new HashMap<>();
        responseStatus = new AtomicInteger(200);
        forwardedPath = null;

        RequestDispatcher fakeDispatcher = (RequestDispatcher) Proxy.newProxyInstance(
                RequestDispatcher.class.getClassLoader(),
                new Class<?>[]{RequestDispatcher.class},
                (proxy, m, args) -> null
        );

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

        Pbkdf2PasswordEncoder encoder = new Pbkdf2PasswordEncoder();
        AuthenticationService authService = new AuthenticationServiceImpl(
                new InMemoryUserAccountRepository(encoder, "secret", null),
                encoder,
                throttle);

        setField(servlet, "authenticationService", authService);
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

        for (int i = 0; i < 5; i++)
        {
            throttle.recordFailure(key);
        }
        assertTrue(throttle.isBlocked(key));

        requestParams.put("username", "admin");
        requestParams.put("password", "secret");

        servlet.doPost(fakeRequest, fakeResponse);

        assertEquals(429, responseStatus.get(), "Le statut doit être 429 Too Many Requests");
        assertEquals("Too many failed attempts. Wait five minutes and try again.",
                requestAttributes.get("error"),
                "Le message de lockout doit correspondre exactement aux spécifications");
        assertEquals("/WEB-INF/views/auth/login.jsp", forwardedPath);
    }

    @Test
    void identifiants_incorrects_retournent_401_et_message_d_erreur() throws Exception
    {
        requestParams.put("username", "admin");
        requestParams.put("password", "mauvais_mot_de_passe");

        servlet.doPost(fakeRequest, fakeResponse);

        assertEquals(401, responseStatus.get());
        assertEquals("The username or password is incorrect.", requestAttributes.get("error"));
    }

    @Test
    void champs_vides_retournent_400_et_message_d_erreur() throws Exception
    {
        requestParams.put("username", "");
        requestParams.put("password", "");

        servlet.doPost(fakeRequest, fakeResponse);

        assertEquals(400, responseStatus.get());
        assertEquals("Enter your username and password.", requestAttributes.get("error"));
    }
}
