package com.dess.platform.web.filter;

import com.dess.shared.i18n.Messages;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.jsp.jstl.core.Config;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Resolves the interface language for every request.
 *
 * <p>French is the default. A signed-in session or the {@code dess.lang} cookie can
 * choose English. The filter exposes the locale to JSP pages through the JSTL locale
 * attribute and to Java view models through {@link Messages}.</p>
 */
public class LocaleFilter implements Filter
{
    /** Cookie that remembers the language between sessions. */
    public static final String COOKIE_NAME = "dess.lang";

    /** Session attribute that holds the chosen {@link Locale}. */
    public static final String SESSION_ATTRIBUTE = "dess.locale";

    /** Request attribute used by JSP pages, for example {@code ${uiLocale.language}}. */
    public static final String REQUEST_ATTRIBUTE = "uiLocale";

    /** Request attribute with the current path and query, used by the language switch. */
    public static final String CURRENT_URL_ATTRIBUTE = "currentUrl";

    private static final Locale DEFAULT = Locale.FRENCH;
    private static final List<Locale> SUPPORTED = List.of(Locale.FRENCH, Locale.ENGLISH);

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException
    {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        // Keep accented form values readable even though this filter runs before
        // the CSRF filter that used to set the encoding.
        request.setCharacterEncoding("UTF-8");

        Locale locale = resolve(request);

        request.setAttribute(REQUEST_ATTRIBUTE, locale);
        // JSTL keeps its configuration in scoped keys ("<name>.request"); setting the
        // bare name is ignored by fmt:message.
        request.setAttribute(Config.FMT_LOCALE + ".request", locale);

        // A forward to a JSP under /WEB-INF changes getRequestURI(). Keep the public
        // URL from the first dispatch so the language switch returns to it.
        if (request.getAttribute(CURRENT_URL_ATTRIBUTE) == null)
        {
            request.setAttribute(CURRENT_URL_ATTRIBUTE, currentUrl(request));
        }
        response.setHeader("Content-Language", locale.toLanguageTag());
        Messages.use(locale);

        try
        {
            chain.doFilter(req, res);
        }
        finally
        {
            Messages.clear();
        }
    }

    /**
     * Resolves the locale from the session, then the cookie, then the default.
     *
     * @param request current request
     * @return a supported locale
     */
    static Locale resolve(HttpServletRequest request)
    {
        HttpSession session = request.getSession(false);

        if (session != null)
        {
            Object value = session.getAttribute(SESSION_ATTRIBUTE);

            if (value instanceof Locale locale && SUPPORTED.contains(locale))
            {
                return locale;
            }
        }

        Cookie[] cookies = request.getCookies();

        if (cookies != null)
        {
            for (Cookie cookie : cookies)
            {
                if (COOKIE_NAME.equals(cookie.getName()))
                {
                    Locale locale = fromCode(cookie.getValue());

                    if (locale != null)
                    {
                        return locale;
                    }
                }
            }
        }

        return DEFAULT;
    }

    /**
     * @param code language code such as {@code fr} or {@code en}
     * @return the matching supported locale, or {@code null}
     */
    public static Locale fromCode(String code)
    {
        if (code == null)
        {
            return null;
        }

        return SUPPORTED.stream()
                .filter(locale -> locale.getLanguage().equalsIgnoreCase(code.trim()))
                .findFirst()
                .orElse(null);
    }

    /**
     * @return the supported locales, French first
     */
    public static List<Locale> supported()
    {
        return SUPPORTED;
    }

    /**
     * @return the locale used when no choice is stored
     */
    public static Locale defaultLocale()
    {
        return DEFAULT;
    }

    private static String currentUrl(HttpServletRequest request)
    {
        String uri = request.getRequestURI();
        String query = request.getQueryString();

        if (query == null || query.isBlank())
        {
            return uri;
        }

        String cleaned = Arrays.stream(query.split("&"))
                .filter(part -> !part.equals("lang") && !part.startsWith("lang="))
                .collect(Collectors.joining("&"));

        return cleaned.isEmpty() ? uri : uri + "?" + cleaned;
    }
}
