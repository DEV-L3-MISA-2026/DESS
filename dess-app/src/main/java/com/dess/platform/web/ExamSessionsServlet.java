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
import com.dess.people.application.PeopleService;
import com.dess.platform.web.view.ExamSessionsView;
import com.dess.platform.web.view.SessionRequestRow;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.RoomService;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.web.SessionUser;

/**
 * @brief Entry hub of the exam section.
 *
 * <p>The hub offers choices as big cards: assessments in reading and
 * correction mode, session scheduling, the sessions list and results.
 * Assessment creation is not here, it belongs to the assigned professor
 * in My courses. Professor session requests waiting for a decision are
 * integrated directly in this page for accounts that may decide them,
 * filtered by their hierarchy scope, with a link to the existing detail
 * page for approval or rejection.</p>
 */
@WebServlet("/app/exam-sessions")
public class ExamSessionsServlet extends HttpServlet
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
        List<SessionRequestRow> pending = !canWrite || requestService == null
                ? List.of()
                : requestService.findAll().stream()
                        .filter(item -> item.status()
                                == ExamSessionRequestStatus.PENDING)
                        .filter(item -> requestService.inScope(item, scope))
                        .map(item -> SessionRequestPresentation.row(item,
                                peopleService, assessmentService, courseService,
                                hierarchyService, roomService))
                        .toList();
        Views.render(request, response,
                new ExamSessionsView(canWrite, canWrite, pending));
    }
}
