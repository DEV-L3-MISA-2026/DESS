package com.dess.platform.web.filter;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.jsp.jstl.core.Config;

import org.junit.jupiter.api.Test;

import com.dess.shared.i18n.Messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LocaleFilterTest
{
    @Test
    void frenchIsTheDefaultWithoutASessionOrCookie()
    {
        assertEquals(Locale.FRENCH, LocaleFilter.resolve(request(null, new Cookie[0])));
    }

    @Test
    void requestExposesTheLocaleToJstlAndViewModels() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        AtomicReference<String> contentLanguage = new AtomicReference<>();

        FilterChain chain = (req, res) ->
        {
            assertEquals(Locale.FRENCH, attributes.get(LocaleFilter.REQUEST_ATTRIBUTE));
            assertEquals(Locale.FRENCH, attributes.get(Config.FMT_LOCALE + ".request"));
            assertEquals(Locale.FRENCH, Messages.current());
        };

        new LocaleFilter().doFilter(request(attributes), response(contentLanguage), chain);

        assertEquals("fr", contentLanguage.get());
        assertEquals(Locale.ENGLISH, Messages.current());
    }

    @Test
    void forwardToAViewKeepsThePublicUrlInTheLanguageSwitch() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        AtomicReference<String> uri = new AtomicReference<>("/dess-app/app/people");
        AtomicReference<String> query = new AtomicReference<>("q=ada");
        HttpServletRequest request = forwardableRequest(attributes, uri, query);
        HttpServletResponse response = response(new AtomicReference<>());
        FilterChain chain = (req, res) ->
        {
        };

        new LocaleFilter().doFilter(request, response, chain);

        uri.set("/dess-app/WEB-INF/views/people/index.jsp");
        query.set(null);
        new LocaleFilter().doFilter(request, response, chain);

        assertEquals("/dess-app/app/people?q=ada",
                attributes.get(LocaleFilter.CURRENT_URL_ATTRIBUTE));
    }

    @Test
    void sessionChoiceWins()
    {
        assertEquals(Locale.ENGLISH,
                LocaleFilter.resolve(request(Locale.ENGLISH, new Cookie[]{cookie("fr")})));
    }

    @Test
    void cookieIsUsedWhenTheSessionHasNoChoice()
    {
        assertEquals(Locale.ENGLISH,
                LocaleFilter.resolve(request(null, new Cookie[]{cookie("en")})));
    }

    @Test
    void unsupportedSessionValueFallsBackToTheCookie()
    {
        assertEquals(Locale.ENGLISH,
                LocaleFilter.resolve(request(Locale.JAPANESE, new Cookie[]{cookie("en")})));
    }

    @Test
    void unsupportedCookieFallsBackToFrench()
    {
        assertEquals(Locale.FRENCH,
                LocaleFilter.resolve(request(null, new Cookie[]{cookie("de")})));
    }

    @Test
    void aCodeMapsToASupportedLocale()
    {
        assertEquals(Locale.FRENCH, LocaleFilter.fromCode("fr"));
        assertEquals(Locale.ENGLISH, LocaleFilter.fromCode("EN"));
        assertNull(LocaleFilter.fromCode("de"));
        assertNull(LocaleFilter.fromCode(null));
    }

    @Test
    void frenchIsListedFirstAsTheDefault()
    {
        assertEquals(Locale.FRENCH, LocaleFilter.defaultLocale());
        assertEquals(Locale.FRENCH, LocaleFilter.supported().get(0));
    }

    private static Cookie cookie(String language)
    {
        return new Cookie(LocaleFilter.COOKIE_NAME, language);
    }

    private static HttpServletRequest request(Locale sessionLocale, Cookie[] cookies)
    {
        HttpSession session = sessionLocale == null ? null : session(sessionLocale);

        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getSession" -> session;
                    case "getCookies" -> cookies.length == 0 ? null : cookies;
                    default -> null;
                });
    }

    private static HttpServletRequest request(Map<String, Object> attributes)
    {
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getSession" -> null;
                    case "getCookies" -> null;
                    case "setAttribute" -> {
                        attributes.put((String) args[0], args[1]);
                        yield null;
                    }
                    case "getRequestURI" -> "/dess-app/app";
                    default -> null;
                });
    }

    private static HttpServletRequest forwardableRequest(Map<String, Object> attributes,
                                                         AtomicReference<String> uri,
                                                         AtomicReference<String> query)
    {
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getSession" -> null;
                    case "getCookies" -> null;
                    case "getAttribute" -> attributes.get(args[0]);
                    case "setAttribute" -> {
                        attributes.put((String) args[0], args[1]);
                        yield null;
                    }
                    case "getRequestURI" -> uri.get();
                    case "getQueryString" -> query.get();
                    default -> null;
                });
    }

    private static HttpServletResponse response(AtomicReference<String> contentLanguage)
    {
        return (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) -> {
                    if ("setHeader".equals(method.getName())
                            && "Content-Language".equals(args[0]))
                    {
                        contentLanguage.set((String) args[1]);
                    }
                    return null;
                });
    }

    private static HttpSession session(Locale locale)
    {
        return (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(),
                new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> "getAttribute".equals(method.getName())
                        && LocaleFilter.SESSION_ATTRIBUTE.equals(args[0]) ? locale : null);
    }
}
