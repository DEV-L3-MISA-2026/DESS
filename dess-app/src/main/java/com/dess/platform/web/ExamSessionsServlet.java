package com.dess.platform.web;

import java.io.IOException;
import java.util.List;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.dess.assessment.application.ExamSessionRequestService;
import com.dess.assessment.domain.ExamSessionRequest;
import com.dess.assessment.domain.ExamSessionRequestStatus;
import com.dess.platform.web.view.ExamSessionsView;
import com.dess.platform.web.view.Views;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.web.SessionUser;

/**
 * @brief Entry hub of the exam section.
 *
 * <p>Navigation only: big cards to assessments, session scheduling, the
 * sessions list, pending professor requests and results. Each card opens
 * its dedicated page. The pending card carries a red count badge for
 * accounts that may decide requests, filtered by hierarchy scope. No
 * list, table or form is stacked under the hub cards.</p>
 */
@WebServlet("/app/exam-sessions")
public class ExamSessionsServlet extends HttpServlet
{
    @Inject
    private AuthorizationService authorizationService;

    @Inject
    private ExamSessionRequestService requestService;

    /**
     * @brief Renders the exam hub with the write flag and, for writers, the count of pending
     *        professor requests visible in the account hierarchy scope.
     * @param request current HTTP request
     * @param response HTTP response to write to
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

        Web.exposeFlash(request);
        boolean canWrite = Web.canWrite(request, authorizationService,
                RoleCatalog.ASSESSMENT_WRITE);
        SessionUser user = Web.currentUser(request);
        String scope = user == null ? null : user.getScopeUnitId();
        List<ExamSessionRequest> pending = requestService == null ? List.of()
                : requestService.findAll().stream()
                        .filter(item -> item.status()
                                == ExamSessionRequestStatus.PENDING)
                        .filter(item -> requestService.inScope(item, scope))
                        .toList();
        int pendingCount = !canWrite ? 0 : pending.size();
        Views.render(request, response,
                new ExamSessionsView(canWrite, canWrite, pendingCount));
    }
}
