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

    private String candidateLabel(long personId, String registrationNumber)
    {
        String suffix = registrationNumber == null ? "" : " (" + registrationNumber + ")";
        return peopleService.findById(personId)
                .map(person -> person.firstName() + " " + person.lastName() + suffix)
                .orElse(Messages.get("seating.candidate", registrationNumber == null
                        ? "" : registrationNumber).trim());
    }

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
