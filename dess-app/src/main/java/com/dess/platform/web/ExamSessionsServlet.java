package com.dess.platform.web;

import java.io.IOException;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.dess.platform.web.view.ExamSessionsView;
import com.dess.platform.web.view.Views;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;

/**
 * @brief Entry hub of the exam section.
 *
 * <p>The hub only offers choices as big cards: create an exam, schedule one,
 * open its sessions or manage its results. The sessions list lives on its own
 * page and creation in the step-by-step wizard.</p>
 */
@WebServlet("/app/exam-sessions")
public class ExamSessionsServlet extends HttpServlet
{
    @Inject
    private AuthorizationService authorizationService;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.ASSESSMENT_READ))
        {
            return;
        }

        Web.exposeFlash(request);
        Views.render(request, response, new ExamSessionsView(
                Web.canWrite(request, authorizationService, RoleCatalog.ASSESSMENT_WRITE)));
    }
}
