package com.dess.platform.web;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.junit.jupiter.api.Test;

import com.dess.platform.web.filter.LocaleFilter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LanguageServletTest
{
    @Test
    void englishChoiceIsStoredInTheSessionAndTheCookie() throws Exception
    {
        Map<String, Object> sessionAttributes = new HashMap<>();
        AtomicReference<Cookie> cookie = new AtomicReference<>();
        AtomicReference<String> redirect = new AtomicReference<>();

        new LanguageServlet().doGet(
                request("en", "/dess/app/people", sessionAttributes),
                response(cookie, redirect));

        assertEquals(Locale.ENGLISH, sessionAttributes.get(LocaleFilter.SESSION_ATTRIBUTE));
        assertEquals(LocaleFilter.COOKIE_NAME, cookie.get().getName());
        assertEquals("en", cookie.get().getValue());
        assertEquals("/", cookie.get().getPath());
        assertTrue(cookie.get().getMaxAge() > 0);
        assertTrue(cookie.get().isHttpOnly());
        assertEquals("/dess/app/people", redirect.get());
    }

    @Test
    void unsupportedLanguageLeavesTheChoiceUnchanged() throws Exception
    {
        Map<String, Object> sessionAttributes = new HashMap<>();
        AtomicReference<Cookie> cookie = new AtomicReference<>();
        AtomicReference<String> redirect = new AtomicReference<>();

        new LanguageServlet().doGet(
                request("de", "/dess/app", sessionAttributes),
                response(cookie, redirect));

        assertNull(sessionAttributes.get(LocaleFilter.SESSION_ATTRIBUTE));
        assertNull(cookie.get());
        assertEquals("/dess/app", redirect.get());
    }

    @Test
    void localReturnPathIsKept()
    {
        assertEquals("/dess/app/people?q=ada",
                LanguageServlet.safeNext(request("/dess"), "/dess/app/people?q=ada"));
    }

    @Test
    void externalReturnPathFallsBackToTheDashboard()
    {
        assertEquals("/dess/app", LanguageServlet.safeNext(request("/dess"), "https://example.com"));
        assertEquals("/dess/app", LanguageServlet.safeNext(request("/dess"), "/other/app"));
    }

    @Test
    void protocolRelativeReturnPathIsRejected()
    {
        assertEquals("/dess/app", LanguageServlet.safeNext(request("/dess"), "//example.com"));
        assertEquals("/app", LanguageServlet.safeNext(request(""), "//example.com"));
    }

    @Test
    void lineBreaksAndBackslashesAreRejected()
    {
        assertEquals("/dess/app", LanguageServlet.safeNext(request("/dess"), "/dess/app\r\nSet-Cookie: x"));
        assertEquals("/dess/app", LanguageServlet.safeNext(request("/dess"), "/dess\\app"));
        assertEquals("/dess/app", LanguageServlet.safeNext(request("/dess"), ""));
        assertEquals("/dess/app", LanguageServlet.safeNext(request("/dess"), null));
    }

    private static HttpServletRequest request(String language, String next,
                                              Map<String, Object> sessionAttributes)
    {
        HttpSession session = (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(),
                new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getAttribute" -> sessionAttributes.get(args[0]);
                    case "setAttribute" -> {
                        sessionAttributes.put((String) args[0], args[1]);
                        yield null;
                    }
                    default -> null;
                });

        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getParameter" -> "lang".equals(args[0]) ? language : next;
                    case "getSession" -> session;
                    case "getContextPath" -> "/dess";
                    default -> null;
                });
    }

    private static HttpServletRequest request(String contextPath)
    {
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> "getContextPath".equals(method.getName()) ? contextPath : null);
    }

    private static HttpServletResponse response(AtomicReference<Cookie> cookie,
                                                AtomicReference<String> redirect)
    {
        return (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "addCookie" -> {
                        cookie.set((Cookie) args[0]);
                        yield null;
                    }
                    case "sendRedirect" -> {
                        redirect.set((String) args[0]);
                        yield null;
                    }
                    default -> null;
                });
    }
}
