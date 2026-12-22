package com.dess.platform.web;

import com.dess.platform.web.filter.LocaleFilter;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Locale;

/**
 * Stores the language chosen from the switch and returns to the current page.
 *
 * <p>The return path is limited to this application so the endpoint cannot be used
 * as an open redirect.</p>
 */
@WebServlet("/language")
public class LanguageServlet extends HttpServlet
{
    private static final int ONE_YEAR_SECONDS = 365 * 24 * 60 * 60;

    /**
     * @brief Stores the requested locale in the session and a one-year cookie when it is valid,
     *        then redirects to the safe local return path.
     * @param request current HTTP request
     * @param response HTTP response to write to
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException
    {
        Locale locale = LocaleFilter.fromCode(request.getParameter("lang"));

        if (locale != null)
        {
            request.getSession(true).setAttribute(LocaleFilter.SESSION_ATTRIBUTE, locale);

            Cookie cookie = new Cookie(LocaleFilter.COOKIE_NAME, locale.getLanguage());
            cookie.setPath("/");
            cookie.setMaxAge(ONE_YEAR_SECONDS);
            cookie.setHttpOnly(true);
            cookie.setAttribute("SameSite", "Lax");
            response.addCookie(cookie);
        }

        response.sendRedirect(safeNext(request, request.getParameter("next")));
    }

    /**
     * Keeps the return path inside this application.
     *
     * @param request current request
     * @param next requested path, may be null
     * @return a local path that starts with the context path
     */
    static String safeNext(HttpServletRequest request, String next)
    {
        String context = request.getContextPath();
        String fallback = context + "/app";

        if (next == null || next.isBlank()
                || !next.startsWith(context + "/")
                || next.startsWith(context + "//")
                || next.indexOf('\r') >= 0
                || next.indexOf('\n') >= 0
                || next.indexOf('\\') >= 0)
        {
            return fallback;
        }

        return next;
    }
}
