package com.dess.platform.web;

import java.io.IOException;
import java.util.List;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.dess.academic.application.CourseService;
import com.dess.assessment.application.AssessmentHierarchyService;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.ExamSessionRequestService;
import com.dess.assessment.domain.ExamSessionRequestStatus;
import com.dess.institution.application.HierarchyService;
import com.dess.people.application.PeopleService;
import com.dess.platform.web.view.PendingSessionRequestsView;
import com.dess.platform.web.view.SessionRequestRow;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.RoomService;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.web.SessionUser;
import com.dess.shared.i18n.Messages;

/**
 * Dedicated pending requests page, opened from the exam hub card.
 *
 * <p>One job only: list pending professor session requests in the signed
 * in account scope as cards. Approval and disapproval stay in the
 * requested session detail, posting here is refused. A link carrying a
 * request identifier redirects to that detail. No sidebar entry.</p>
 */
@WebServlet(urlPatterns = "/app/exam-sessions/requests")
public class ExamSessionRequestsServlet extends HttpServlet
{
    @Inject
    private AuthorizationService authorizationService;

    @Inject
    private ExamSessionRequestService requestService;

    @Inject
    private PeopleService peopleService;

    @Inject
    private AssessmentService assessmentService;

    @Inject
    private CourseService courseService;

    @Inject
    private AssessmentHierarchyService hierarchyService;

    @Inject
    private RoomService roomService;

    @Inject
    private HierarchyService unitHierarchyService;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        String requestId = Web.param(request, "requestId");
        if (!requestId.isBlank())
        {
            Web.redirect(request, response,
                    "/app/exam-sessions/detail?requestId="
                            + Web.urlEncode(requestId));
            return;
        }
        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.ASSESSMENT_WRITE))
        {
            return;
        }
        Web.exposeFlash(request);
        SessionUser user = Web.currentUser(request);
        String scope = user == null ? null : user.getScopeUnitId();
        String context = ExamContext.resolve(request, unitHierarchyService);
        List<SessionRequestRow> pending = requestService == null ? List.of()
                : requestService.findAll().stream()
                        .filter(item -> item.status()
                                == ExamSessionRequestStatus.PENDING)
                        .filter(item -> requestService.inScope(item, scope))
                        .filter(item -> context == null
                                || requestService.inScope(item, context))
                        .map(item -> SessionRequestPresentation.row(item,
                                peopleService, assessmentService, courseService,
                                hierarchyService, roomService))
                        .toList();
        Views.render(request, response, new PendingSessionRequestsView(pending));
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        response.sendError(HttpServletResponse.SC_FORBIDDEN,
                Messages.get("sessionRequests.useSessionDetail"));
    }
}
