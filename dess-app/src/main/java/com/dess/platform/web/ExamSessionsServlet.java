package com.dess.platform.web;

import java.io.IOException;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.dess.assessment.application.AssessmentHierarchyService;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.ExamSessionRequestService;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.ExamSessionRequest;
import com.dess.assessment.domain.ExamSessionRequestStatus;
import com.dess.institution.application.HierarchyService;
import com.dess.institution.application.UnitTypeService;
import com.dess.shared.i18n.Messages;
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

    @Inject
    private HierarchyService unitHierarchyService;

    @Inject
    private UnitTypeService unitTypeService;

    @Inject
    private AssessmentService assessmentService;

    @Inject
    private AssessmentHierarchyService assessmentHierarchyService;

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
        String context = ExamContext.resolve(request, unitHierarchyService,
                this::typeLabel, counts(scope, pending));
        int pendingCount = !canWrite ? 0
                : (int) pending.stream()
                        .filter(item -> context == null
                                || requestService.inScope(item, context))
                        .count();
        Views.render(request, response,
                new ExamSessionsView(canWrite, canWrite, pendingCount));
    }

    private String typeLabel(String typeCode)
    {
        if (unitTypeService == null || typeCode == null)
        {
            return "";
        }
        return unitTypeService.getByCode(typeCode)
                .map(type -> type.label()).orElse("");
    }

    /** Exam and pending request counts per unit, for the selector. */
    private Map<String, String> counts(String scope,
                                       List<ExamSessionRequest> pending)
    {
        Map<String, String> counts = new HashMap<>();
        if (unitHierarchyService == null || assessmentService == null
                || assessmentHierarchyService == null)
        {
            return counts;
        }
        List<Assessment> assessments = assessmentService.list().stream()
                .filter(assessment -> ExamContext.assessmentVisible(
                        assessment, null, scope, assessmentHierarchyService))
                .toList();
        List<String> unitIds = new java.util.ArrayList<>();
        var roots = scope == null || scope.isBlank()
                ? unitHierarchyService.getRoots()
                : unitHierarchyService.getById(scope).map(List::of)
                        .orElse(List.of());
        for (var root : roots)
        {
            unitIds.add(root.id());
            unitHierarchyService.getDescendants(root.id())
                    .forEach(unit -> unitIds.add(unit.id()));
        }
        for (String unitId : unitIds)
        {
            long exams = assessments.stream()
                    .filter(assessment -> ExamContext.assessmentVisible(
                            assessment, unitId, scope,
                            assessmentHierarchyService))
                    .count();
            long requests = requestService == null ? 0 : pending.stream()
                    .filter(item -> requestService.inScope(item, unitId))
                    .count();
            counts.put(unitId, Messages.get("examContext.counts",
                    exams, requests));
        }
        return counts;
    }
}
