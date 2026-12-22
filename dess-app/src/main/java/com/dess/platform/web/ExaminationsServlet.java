package com.dess.platform.web;

import java.io.IOException;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;

/**
 * Former exam timetable for one day, grouped by room.
 *
 * <p>The day calendar already lives in scheduling, so this route now
 * redirects to the session management page. The redirect keeps old links
 * working while the sidebar points straight at the sessions.</p>
 */
@WebServlet("/app/examinations")
public class ExaminationsServlet extends HttpServlet
{
    @Inject
    private AuthorizationService authorizationService;

    /**
     * @brief Handles GET on the former examinations route after the assessment read check, redirecting to the exam sessions page.
     * @param request current request
     * @param response current response
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.ASSESSMENT_READ))
        {
            return;
        }

        Web.redirect(request, response, "/app/exam-sessions");
    }
}
