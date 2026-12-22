package com.dess.platform.web;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.EligibilityService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.domain.ExamSession;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.StudentProfile;
import com.dess.platform.web.view.CandidateLinkGroup;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.SessionCandidatesView;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.RoomService;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.shared.i18n.Messages;

/**
 * @brief Eligible students of one exam session.
 *
 * <p>Read-only here: linking happens from the session detail page. Reading is open to
 * every signed-in user with the assessment read permission.</p>
 */
@WebServlet("/app/exam-sessions/candidates")
public class SessionCandidatesServlet extends HttpServlet
{
    @Inject
    private ExamSessionService examSessionService;

    @Inject
    private AssessmentService assessmentService;

    @Inject
    private RoomService roomService;

    @Inject
    private PeopleService peopleService;

    @Inject
    private EligibilityService eligibilityService;

    @Inject
    private AuthorizationService authorizationService;

    /**
     * @brief Shows the eligible candidates of one exam session after checking assessment:read and exposing flash messages.
     * @param request HTTP request carrying sessionId
     * @param response HTTP response receiving the rendered view, error or redirect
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
        showPage(request, response);
    }

    /**
     * @brief Loads the session, builds the eligible candidate options with registration-number labels and renders the read-only SessionCandidatesView; sends 400 for a missing or malformed session id and 404 for an unknown session.
     * @param request HTTP request carrying parameters and session
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    private void showPage(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        UUID sessionId = parseSessionId(request, response);

        if (sessionId == null)
        {
            return;
        }

        ExamSession session = examSessionService.findById(sessionId).orElse(null);

        if (session == null)
        {
            response.sendError(HttpServletResponse.SC_NOT_FOUND,
                    Messages.get("results.entry.unknownSession"));
            return;
        }

        Map<UUID, String> assessmentLabels =
                AssessmentPresentation.labels(assessmentService.list());
        String roomLabel = roomService.findById(session.roomId())
                .map(room -> room.code() + " - " + room.name())
                .orElse(Messages.get("seating.unknownRoom"));
        String sessionLabel = Messages.get("results.entry.sessionLabel",
                AssessmentPresentation.label(session.assessmentId(), assessmentLabels),
                roomLabel, Web.moment(session.startsAt()), Web.moment(session.endsAt()));

        // The registration number tells two students with the same name apart; the internal
        // person number is never shown.
        Map<Long, String> registrations = peopleService.listStudents().stream()
                .collect(Collectors.toMap(StudentProfile::personId,
                        StudentProfile::registrationNumber, (first, second) -> first));
        List<Long> studentIds = List.copyOf(registrations.keySet());
        List<Long> eligible =
                eligibilityService.eligibleStudents(session.assessmentId(), studentIds);
        List<Option> candidates = eligible.stream()
                .map(personId -> Option.of(String.valueOf(personId),
                        candidateLabel(personId, registrations.get(personId)),
                        session.candidatePersonIds().contains(personId)))
                .toList();

        CandidateLinkGroup group =
                new CandidateLinkGroup(sessionId.toString(), sessionLabel, candidates);
        SessionCandidatesView view =
                new SessionCandidatesView(group, studentIds.size() - eligible.size());

        Views.render(request, response, view);
    }

    /**
     * @brief Builds the candidate label from the person's name plus registration number in parentheses, falling back to localized candidate text when the person is missing.
     * @param personId person identifier
     * @param registrationNumber registration number text, may be null
     * @return the candidate label
     */
    private String candidateLabel(long personId, String registrationNumber)
    {
        String suffix = registrationNumber == null ? "" : " (" + registrationNumber + ")";
        return peopleService.findById(personId)
                .map(person -> person.firstName() + " " + person.lastName() + suffix)
                .orElse(Messages.get("seating.candidate", registrationNumber == null
                        ? "" : registrationNumber).trim());
    }

    /**
     * @brief Parses the sessionId request parameter, sending 400 and returning null when it is missing or malformed.
     * @param request HTTP request carrying parameters and session
     * @param response HTTP response receiving the rendered view, error or redirect
     * @return the parsed session UUID, or null on error
     */
    private UUID parseSessionId(HttpServletRequest request, HttpServletResponse response)
            throws IOException
    {
        String value = Web.param(request, "sessionId");

        if (value == null || value.isBlank())
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, com.dess.shared.i18n.Messages.get("results.entry.missingSession"));
            return null;
        }

        try
        {
            return UUID.fromString(value);
        }
        catch (IllegalArgumentException exception)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, com.dess.shared.i18n.Messages.get("results.entry.invalidSession"));
            return null;
        }
    }
}
