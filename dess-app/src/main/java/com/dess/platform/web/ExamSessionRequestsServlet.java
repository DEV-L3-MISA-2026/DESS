package com.dess.platform.web;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.dess.academic.application.CourseService;
import com.dess.assessment.application.AssessmentHierarchyService;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.ExamSessionRequestService;
import com.dess.assessment.domain.ExamSessionRequest;
import com.dess.people.application.PeopleService;
import com.dess.platform.web.view.AdminSessionRequestsView;
import com.dess.platform.web.view.PersonChoice;
import com.dess.platform.web.view.RoomAvailabilityPanel;
import com.dess.platform.web.view.SessionRequestRow;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.application.RoomService;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.web.SessionUser;
import com.dess.shared.i18n.Messages;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Administrator decision on professor session requests. Approval adjusts
 * room, time and invigilators, then creates the real session with every
 * conflict check. A scoped administrator only sees requests whose hierarchy
 * path is inside the assigned unit.
 */
@WebServlet(urlPatterns = "/app/exam-sessions/requests")
public class ExamSessionRequestsServlet extends HttpServlet
{
    @Inject private ExamSessionRequestService requestService;
    @Inject private PeopleService peopleService;
    @Inject private AssessmentService assessmentService;
    @Inject private CourseService courseService;
    @Inject private AssessmentHierarchyService hierarchyService;
    @Inject private RoomService roomService;
    @Inject private BookingService bookingService;
    @Inject private AuthorizationService authorizationService;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Web.exposeFlash(request);
        show(request, response, null, "", false);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        SessionUser user = Web.currentUser(request);
        if (user == null
                || !Web.canWrite(request, authorizationService, RoleCatalog.ASSESSMENT_WRITE))
        {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    Messages.get("error.forbiddenAction"));
            return;
        }
        String action = Web.param(request, "action");
        String verb = action == null ? "" : action.split(":", 2)[0];
        try
        {
            switch (verb)
            {
                case "checkApproval", "proposeApproval", "applyApprovalProposal" ->
                        show(request, response, formFrom(request, action), "",
                                "proposeApproval".equals(verb));
                case "approveRequest" -> {
                    UUID requestId = UUID.fromString(Web.param(request, "requestId"));
                    UUID roomId = UUID.fromString(Web.param(request, "roomId"));
                    requestService.approve(requestId, roomId,
                            Web.parseLocal(Web.param(request, "startsAt")),
                            Web.parseLocal(Web.param(request, "endsAt")),
                            personIds(request, "invigilatorIds"), user.getUsername(),
                            user.getScopeUnitId());
                    Web.flash(request, "success", Messages.get("sessionRequests.approved"));
                    Web.redirect(request, response,
                            "/app/exam-sessions/requests?requestId=" + requestId);
                }
                case "rejectRequest" -> {
                    UUID requestId = UUID.fromString(Web.param(request, "requestId"));
                    requestService.reject(requestId, Web.param(request, "reason"),
                            user.getUsername(), user.getScopeUnitId());
                    Web.flash(request, "success", Messages.get("sessionRequests.rejected"));
                    Web.redirect(request, response,
                            "/app/exam-sessions/requests?requestId=" + requestId);
                }
                default -> response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                        Messages.get("error.unknownAction"));
            }
        }
        catch (RuntimeException exception)
        {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            show(request, response, safeForm(request), ErrorMessages.of(exception), true);
        }
    }

    private record Form(String requestId, String startsAt, String endsAt, String roomId,
                        List<Long> invigilatorIds)
    {
    }

    private Form safeForm(HttpServletRequest request)
    {
        try
        {
            return formFrom(request, Web.param(request, "action"));
        }
        catch (RuntimeException exception)
        {
            return null;
        }
    }

    private Form formFrom(HttpServletRequest request, String action)
    {
        String startsAt = Web.param(request, "startsAt");
        String endsAt = Web.param(request, "endsAt");
        String roomId = Web.param(request, "roomId");
        if (action != null && action.startsWith("applyApprovalProposal:"))
        {
            String[] parts = action.substring("applyApprovalProposal:".length()).split("\\|");
            if (parts.length == 3)
            {
                roomId = parts[0];
                startsAt = parts[1];
                endsAt = parts[2];
            }
        }
        return new Form(Web.param(request, "requestId"), startsAt, endsAt, roomId,
                personIds(request, "invigilatorIds"));
    }

    private static List<Long> personIds(HttpServletRequest request, String name)
    {
        String[] values = request.getParameterValues(name);
        List<Long> ids = new ArrayList<>();
        if (values != null)
        {
            for (String value : values)
            {
                ids.add(Long.parseLong(value));
            }
        }
        return ids;
    }

    private void show(HttpServletRequest request, HttpServletResponse response, Form form,
                      String error, boolean forceProposals)
            throws ServletException, IOException
    {
        SessionUser user = Web.currentUser(request);
        String scope = user == null ? null : user.getScopeUnitId();
        List<ExamSessionRequest> visible = requestService.findAll().stream()
                .filter(item -> requestService.inScope(item, scope))
                .toList();
        List<SessionRequestRow> rows = visible.stream()
                .map(item -> SessionRequestPresentation.row(item, peopleService,
                        assessmentService, courseService, hierarchyService, roomService))
                .toList();
        String selectedId = form != null && form.requestId() != null
                ? form.requestId() : Web.param(request, "requestId");
        ExamSessionRequest selected = visible.stream()
                .filter(item -> item.id().toString().equals(selectedId))
                .findFirst().orElse(null);
        if (selectedId != null && !selectedId.isBlank() && selected == null)
        {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    Messages.get("error.requestOutsideScope"));
            return;
        }
        SessionRequestRow selectedRow = selected == null ? null
                : SessionRequestPresentation.row(selected, peopleService, assessmentService,
                        courseService, hierarchyService, roomService);
        String startsAt = form != null && form.startsAt() != null ? form.startsAt()
                : selected == null ? "" : Web.localInput(selected.startsAt());
        String endsAt = form != null && form.endsAt() != null ? form.endsAt()
                : selected == null ? "" : Web.localInput(selected.endsAt());
        String roomId = form != null && form.roomId() != null ? form.roomId()
                : selected == null ? "" : selected.roomId().toString();
        List<Long> invigilatorIds = form != null && !form.invigilatorIds().isEmpty()
                ? form.invigilatorIds()
                : selected == null ? List.of() : selected.invigilatorPersonIds();
        List<PersonChoice> invigilators = peopleService.listTeachers().stream()
                .map(teacher -> new PersonChoice(teacher.personId(),
                        SessionRequestPresentation.personName(peopleService,
                                teacher.personId()),
                        "", invigilatorIds.contains(teacher.personId())))
                .toList();
        RoomAvailabilityPanel panel = RoomAvailabilityPanel.waiting(false, 0);
        if (selected != null)
        {
            try
            {
                OffsetDateTime starts = Web.parseLocal(startsAt);
                OffsetDateTime ends = Web.parseLocal(endsAt);
                if (starts.isBefore(ends))
                {
                    panel = RoomAvailabilityPresentation.panel(bookingService,
                            roomService.findAll(), starts, ends,
                            selected.candidatePersonIds().size(), null, roomId,
                            invigilatorIds,
                            id -> SessionRequestPresentation.personName(peopleService, id),
                            forceProposals);
                }
            }
            catch (RuntimeException ignored)
            {
                panel = RoomAvailabilityPanel.waiting(true,
                        selected.candidatePersonIds().size());
            }
        }
        Views.render(request, response, new AdminSessionRequestsView(rows, selectedRow,
                startsAt, endsAt, invigilators, panel, error,
                Web.canWrite(request, authorizationService, RoleCatalog.ASSESSMENT_WRITE)));
    }
}
