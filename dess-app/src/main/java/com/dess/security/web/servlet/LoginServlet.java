package com.dess.security.web.servlet;

import com.dess.security.application.AuthenticationService;
import com.dess.security.application.LoginResult;
import com.dess.security.application.UserManagementService;
import com.dess.security.web.SessionUser;
import com.dess.shared.i18n.Messages;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Sign-in page and form handler.
 *
 * <p>The page is public; the filter maps an unauthenticated browser request here. A
 * successful login rotates the session id before the user is stored.</p>
 */
@WebServlet("/login")
public class LoginServlet extends HttpServlet
{
    private static final String LOGIN_VIEW = "/WEB-INF/views/auth/login.jsp";
    private static final String DEFAULT_TARGET = "/app";

    @Inject
    private AuthenticationService authenticationService;

    @Inject
    private UserManagementService userManagementService;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        if (currentUser(request) != null)
        {
            response.sendRedirect(request.getContextPath() + DEFAULT_TARGET);
            return;
        }

        request.setAttribute("next", safeNext(request, request.getParameter("next")));
        request.setAttribute("username", trim(request.getParameter("username")));
        request.setAttribute("joined", "1".equals(request.getParameter("joined")));
        request.setAttribute("logout", request.getParameter("logout") != null);
        request.setAttribute("noAccounts", userManagementService.findAll().isEmpty());
        request.getRequestDispatcher(LOGIN_VIEW).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        request.setCharacterEncoding("UTF-8");

        String username = trim(request.getParameter("username"));
        String password = request.getParameter("password");
        String next = safeNext(request, request.getParameter("next"));

        request.setAttribute("username", username);
        request.setAttribute("next", next);

        LoginResult result = authenticationService.login(username, password,
                request.getRemoteAddr());

        switch (result.status())
        {
            case BLOCKED -> showError(request, response, 429,
                    Messages.get("login.tooMany"));
            case MISSING -> showError(request, response,
                    HttpServletResponse.SC_BAD_REQUEST, Messages.get("login.required"));
            case INVALID -> showError(request, response,
                    HttpServletResponse.SC_UNAUTHORIZED, Messages.get("login.invalid"));
            case SUCCESS ->
            {
                SessionUser.establish(request, result.account());
                response.sendRedirect(next);
            }
        }
    }

    private void showError(HttpServletRequest request, HttpServletResponse response,
                           int status, String message) throws ServletException, IOException
    {
        response.setStatus(status);
        request.setAttribute("error", message);
        request.getRequestDispatcher(LOGIN_VIEW).forward(request, response);
    }

    private static SessionUser currentUser(HttpServletRequest request)
    {
        HttpSession session = request.getSession(false);

        return session == null
                ? null
                : (SessionUser) session.getAttribute(SessionUser.SESSION_ATTRIBUTE);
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
        String fallback = context + DEFAULT_TARGET;

        if (next == null || next.isBlank())
        {
            return fallback;
        }

        if (!next.startsWith(context + "/") || next.startsWith(context + "//"))
        {
            return fallback;
        }

        return next;
    }

    private static String trim(String value)
    {
        return value == null ? null : value.trim();
    }
}
