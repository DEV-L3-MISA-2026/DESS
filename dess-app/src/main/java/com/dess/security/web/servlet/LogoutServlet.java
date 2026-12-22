package com.dess.security.web.servlet;

import com.dess.shared.i18n.Messages;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Signs the current user out.
 *
 * <p>Only POST is accepted so a link or an image cannot end the session. The CSRF
 * filter validates the token before this servlet runs.</p>
 */
@WebServlet("/logout")
public class LogoutServlet extends HttpServlet
{
    /**
     * @brief Invalidates the current HTTP session when present, then redirects to the login page with the logout flag.
     * @param request current request, carrying the session to invalidate
     * @param response current response
     * @throws IOException when the response cannot be written
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException
    {
        HttpSession session = request.getSession(false);

        if (session != null)
        {
            session.invalidate();
        }

        response.sendRedirect(request.getContextPath() + "/login?logout=1");
    }

    /**
     * @brief Rejects GET logout with a 405 post-only error so a link or image cannot end the session.
     * @param request current request
     * @param response current response
     * @throws IOException when the response cannot be written
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException
    {
        response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED,
                Messages.get("logout.postOnly"));
    }
}
