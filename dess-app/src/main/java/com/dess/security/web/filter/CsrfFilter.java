package com.dess.security.web.filter;

import com.dess.security.web.CsrfTokens;
import com.dess.security.web.RequestPaths;
import com.dess.shared.i18n.Messages;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Rejects state-changing requests without a valid CSRF token.
 *
 * <p>Safe methods pass through; the token is created on the first GET so every form can
 * render it. Login, join and first-start setup are the public forms: their first GET
 * creates the session, and the matching POST still needs the token that GET produced.</p>
 */
public class CsrfFilter implements Filter
{
    private static final String LOGIN_PATH = "/login";
    private static final String LOGIN_API_PATH = "/api/auth/login";
    private static final String JOIN_PATH = "/join";
    private static final String SETUP_PATH = "/setup";

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException
    {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        // The container decodes a form body the first time a parameter is read.
        // This filter reads the CSRF token before the servlet runs, so the
        // encoding has to be in place here or accented text is decoded as
        // ISO-8859-1.
        request.setCharacterEncoding("UTF-8");

        String path = RequestPaths.path(request);

        if (isSafe(request.getMethod()))
        {
            HttpSession session = request.getSession(false);

            if (session == null && (LOGIN_PATH.equals(path) || JOIN_PATH.equals(path)
                    || SETUP_PATH.equals(path)))
            {
                session = request.getSession(true);
            }

            if (session != null)
            {
                request.setAttribute(CsrfTokens.REQUEST_ATTRIBUTE,
                        CsrfTokens.ensure(session));
            }

            chain.doFilter(req, res);
            return;
        }

        if (LOGIN_API_PATH.equals(path))
        {
            chain.doFilter(req, res);
            return;
        }

        HttpSession session = request.getSession(false);

        // Without a session there is nothing to protect; SecurityFilter answers the
        // request. The public forms are the exception: they must carry a token.
        if (session == null && !LOGIN_PATH.equals(path) && !JOIN_PATH.equals(path)
                && !SETUP_PATH.equals(path))
        {
            chain.doFilter(req, res);
            return;
        }

        String supplied = request.getParameter(CsrfTokens.PARAMETER);

        if (supplied == null || supplied.isBlank())
        {
            supplied = request.getHeader(CsrfTokens.HEADER);
        }

        if (!CsrfTokens.matches(session, supplied))
        {
            reject(request, response);
            return;
        }

        // A validation error re-renders the form from this POST, so the page
        // needs the token again. Safe requests expose it in the branch above.
        request.setAttribute(CsrfTokens.REQUEST_ATTRIBUTE, CsrfTokens.ensure(session));
        chain.doFilter(req, res);
    }

    private static boolean isSafe(String method)
    {
        return "GET".equalsIgnoreCase(method)
                || "HEAD".equalsIgnoreCase(method)
                || "OPTIONS".equalsIgnoreCase(method);
    }

    private static void reject(HttpServletRequest request, HttpServletResponse response)
            throws IOException
    {
        if (RequestPaths.isApi(request))
        {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write(
                    "{\"code\":\"FORBIDDEN\",\"message\":\"Invalid or missing CSRF token\"}");
        }
        else
        {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    Messages.get("csrf.expired"));
        }
    }
}
