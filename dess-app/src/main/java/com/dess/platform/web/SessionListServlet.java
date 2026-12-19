package com.dess.platform.web;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.platform.web.view.ManagedSessionRow;
import com.dess.platform.web.view.SessionListView;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.RoomService;
import com.dess.people.application.PeopleService;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.shared.i18n.Messages;

/**
 * @brief Read-only list of exam sessions with cancellation.
 *
 * <p>The hub at {@code /app/exam-sessions} links here through its Sessions
 * card; creation lives in the step-by-step wizard. A session is shown only
 * after the server stored it and the booking service confirmed its
 * resources.</p>
 */
@WebServlet("/app/exam-sessions/sessions")
public class SessionListServlet extends HttpServlet
{
    private static final String LIST_PATH = "/app/exam-sessions/sessions";
    @Inject
    private ExamSessionService examSessionService;

    @Inject
    private AssessmentService assessmentService;

    @Inject
    private RoomService roomService;

    @Inject
    private PeopleService peopleService;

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
        showPage(request, response, Map.of());
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        request.setCharacterEncoding("UTF-8");

        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.ASSESSMENT_WRITE))
        {
            return;
        }

        if ("cancelSession".equals(Web.param(request, "action")))
        {
            cancelSession(request, response);
            return;
        }

        response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                Messages.get("error.unknownAction"));
    }

    private void cancelSession(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "sessionId");
        Map<String, String> errors = Web.errors();

        UUID sessionId = Web.parseUuid(form.get("sessionId"), "session", errors, "sessionId");

        if (!errors.isEmpty())
        {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            showPage(request, response, errors);
            return;
        }

        try
        {
            examSessionService.cancel(sessionId, Web.currentUser(request).getUsername());
            // Name the session as the list shows it; its id is never displayed.
            String label = examSessionService.findById(sessionId)
                    .map(session -> Messages.get("examSessions.cancelledMessage",
                            AssessmentPresentation.label(session.assessmentId(),
                                    AssessmentPresentation.labels(assessmentService.list())),
                            Web.moment(session.startsAt())))
                    .orElse(Messages.get("examSessions.cancelledShort"));
            Web.flash(request, "success", label);
        }
        catch (IllegalArgumentException exception)
        {
            Web.flash(request, "error", ErrorMessages.of(exception));
        }

        Web.redirect(request, response, LIST_PATH);
    }

    private void showPage(HttpServletRequest request, HttpServletResponse response,
                          Map<String, String> cancelErrors)
            throws ServletException, IOException
    {
        var allRooms = roomService.findAll();
        Map<UUID, String> roomLabels = allRooms.stream()
                .collect(Collectors.toMap(room -> room.id(),
                        room -> room.code() + " - " + room.name()));

        Map<UUID, String> assessmentLabels =
                AssessmentPresentation.labels(assessmentService.list());

        List<ManagedSessionRow> allSessions = examSessionService.findAll().stream()
                .map(session -> new ManagedSessionRow(
                        session.id().toString(),
                        AssessmentPresentation.label(session.assessmentId(),
                                assessmentLabels),
                        Web.moment(session.startsAt()),
                        Web.moment(session.endsAt()),
                        roomLabels.getOrDefault(session.roomId(),
                                Messages.get("examSessions.unknownRoom")),
                        session.candidatePersonIds().size(),
                        session.invigilatorPersonIds().stream()
                                .map(this::personName)
                                .collect(Collectors.joining(", ")),
                        session.createdBy() + " · "
                                + Web.moment(session.createdAt()),
                        session.isCancelled()
                                ? Messages.get("examSessions.cancelledBy",
                                        session.cancelledBy(),
                                        Web.moment(session.cancelledAt()))
                                : "",
                        session.isCancelled()))
                .toList();

        String query = Web.param(request, "q");
        List<ManagedSessionRow> sessions = allSessions.stream()
                .filter(session -> matches(session, query))
                .toList();

        SessionListView view = new SessionListView(sessions, query,
                Web.canWrite(request, authorizationService, RoleCatalog.ASSESSMENT_WRITE),
                cancelErrors, allSessions.size());

        Views.render(request, response, view);
    }

    /**
     * @brief Matches what a person reads on the row: exam, room, start time or invigilator.
     *        The session id is not shown, so it is not searched either.
     */
    static boolean matches(ManagedSessionRow session, String query)
    {
        if (query == null || query.isBlank())
        {
            return true;
        }
        String wanted = query.trim().toLowerCase(Locale.ROOT);
        return Stream.of(session.getAssessment(), session.getRoom(),
                        session.getStartsAt(), session.getInvigilators())
                .anyMatch(text -> text != null
                        && text.toLowerCase(Locale.ROOT).contains(wanted));
    }

    private String personName(long personId)
    {
        return peopleService.findById(personId)
                .map(person -> person.firstName() + " " + person.lastName()
                        + " (" + personId + ")")
                .orElse("Person " + personId);
    }
}
