package com.dess.platform.web;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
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
import com.dess.assessment.domain.ExamSessionConflictException;
import com.dess.assessment.presentation.EligibilityPresentation;
import com.dess.people.application.PeopleService;
import com.dess.platform.web.view.ExamSessionsView;
import com.dess.platform.web.view.ManagedSessionRow;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.RoomService;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;

/**
 * @brief Management page for exam sessions.
 *
 * <p>Creation, search by session id, invigilator assignment and cancellation live here so
 * the read-only examinations page stays small. A session is shown only after the server
 * stored it and the booking service confirmed its resources.</p>
 */
@WebServlet("/app/exam-sessions")
public class ExamSessionsServlet extends HttpServlet
{
    private static final String LIST_PATH = "/app/exam-sessions";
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
        showPage(request, response, Web.form(), Map.of(), Map.of(),
                Web.form(), Map.of());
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

        String action = Web.param(request, "action");

        switch (action)
        {
            case "assignInvigilators" -> assignInvigilators(request, response);
            case "linkCandidates" -> linkCandidates(request, response);
            case "cancelSession" -> cancelSession(request, response);
            default -> response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Unknown action.");
        }
    }

    private void assignInvigilators(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "sessionId", "invigilators");
        Map<String, String> errors = Web.errors();

        try
        {
            UUID sessionId = Web.parseUuid(form.get("sessionId"), "session", errors, "sessionId");
            List<Long> invigilators = parseInvigilators(form.get("invigilators"), errors,
                    "invigilators");

            if (!errors.isEmpty())
            {
                renderError(request, response, form, errors,
                        Map.of(), Web.form(), Map.of());
                return;
            }

            examSessionService.withInvigilators(sessionId, invigilators);
            Web.flash(request, "success", "Invigilators were updated.");
            Web.redirect(request, response, LIST_PATH);
        }
        catch (ExamSessionConflictException exception)
        {
            errors.put("form", exception.getMessage());
            renderError(request, response, form, errors,
                    Map.of(), Web.form(), Map.of());
        }
        catch (IllegalArgumentException exception)
        {
            errors.putIfAbsent("form", exception.getMessage());
            renderError(request, response, form, errors,
                    Map.of(), Web.form(), Map.of());
        }
    }

    private void linkCandidates(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "sessionId", "candidates");
        Map<String, String> errors = Web.errors();

        UUID sessionId = Web.parseUuid(form.get("sessionId"), "session", errors, "sessionId");
        ExamSession session = null;

        if (sessionId != null)
        {
            session = examSessionService.findById(sessionId).orElse(null);

            if (session == null)
            {
                errors.put("sessionId", "Unknown session.");
            }
            else if (session.isCancelled())
            {
                errors.put("sessionId", "The session is cancelled.");
            }
        }

        List<Long> candidates = parseCandidateIds(form.get("candidates"), errors);

        if (session != null && errors.isEmpty())
        {
            for (long personId : candidates)
            {
                EligibilityService.Eligibility eligibility =
                        eligibilityService.check(session.assessmentId(), personId);

                if (!eligibility.eligible())
                {
                    errors.put("candidates", "Person " + personId + " is not eligible: "
                            + EligibilityPresentation.reasonMessages(eligibility, personId)
                            + ".");
                }
            }
        }

        if (!errors.isEmpty())
        {
            renderError(request, response, Web.form(), Map.of(),
                    Map.of(), form, errors);
            return;
        }

        try
        {
            examSessionService.withCandidates(sessionId, candidates);
            Web.flash(request, "success",
                    "Candidates were linked to exam session " + sessionId + ".");
            Web.redirect(request, response, LIST_PATH);
        }
        catch (ExamSessionConflictException exception)
        {
            errors.put("form", exception.getMessage());
            renderError(request, response, Web.form(), Map.of(),
                    Map.of(), form, errors);
        }
        catch (IllegalArgumentException exception)
        {
            errors.putIfAbsent("form", exception.getMessage());
            renderError(request, response, Web.form(), Map.of(),
                    Map.of(), form, errors);
        }
    }

    private void cancelSession(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "sessionId");
        Map<String, String> errors = Web.errors();

        UUID sessionId = Web.parseUuid(form.get("sessionId"), "session", errors, "sessionId");

        if (!errors.isEmpty())
        {
            renderError(request, response, Web.form(), Map.of(),
                    errors, Web.form(), Map.of());
            return;
        }

        try
        {
            examSessionService.cancel(sessionId, Web.currentUser(request).getUsername());
            Web.flash(request, "success", "Exam session " + sessionId + " was cancelled.");
        }
        catch (IllegalArgumentException exception)
        {
            Web.flash(request, "error", exception.getMessage());
        }

        Web.redirect(request, response, LIST_PATH);
    }

    private List<Long> parseInvigilators(String value, Map<String, String> errors, String field)
    {
        List<Long> ids = new ArrayList<>();

        if (value == null || value.isBlank())
        {
            return ids;
        }

        for (String part : value.split(","))
        {
            String text = part.trim();
            if (text.isEmpty())
            {
                continue;
            }
            try
            {
                long personId = Long.parseLong(text);
                if (personId <= 0)
                {
                    throw new NumberFormatException("person id must be positive");
                }
                if (peopleService.findById(personId).isEmpty())
                {
                    errors.put(field, "No person exists with id " + personId + ".");
                    continue;
                }
                if (ids.contains(personId))
                {
                    errors.put(field, "A person cannot be twice in the same session.");
                    continue;
                }
                ids.add(personId);
            }
            catch (NumberFormatException exception)
            {
                errors.put(field, "Enter person ids as whole numbers separated by commas.");
            }
        }

        return ids;
    }

    private List<Long> parseCandidateIds(String value, Map<String, String> errors)
    {
        List<Long> ids = new ArrayList<>();

        if (value == null || value.isBlank())
        {
            return ids;
        }

        for (String part : value.split(","))
        {
            String text = part.trim();

            if (text.isEmpty())
            {
                continue;
            }

            try
            {
                long personId = Long.parseLong(text);

                if (personId <= 0)
                {
                    throw new NumberFormatException("person id must be positive");
                }

                if (ids.contains(personId))
                {
                    errors.put("candidates", "A candidate cannot appear twice.");
                    continue;
                }

                ids.add(personId);
            }
            catch (NumberFormatException exception)
            {
                errors.put("candidates",
                        "Enter candidate ids as whole numbers separated by commas.");
            }
        }

        return ids;
    }

    private void showPage(HttpServletRequest request, HttpServletResponse response,
                          Map<String, String> invigilatorForm,
                          Map<String, String> invigilatorErrors,
                          Map<String, String> cancelErrors,
                          Map<String, String> candidatesForm,
                          Map<String, String> candidatesErrors)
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
                        roomLabels.getOrDefault(session.roomId(), "Unknown room"),
                        session.candidatePersonIds().size(),
                        String.join(", ", session.invigilatorPersonIds()
                                .stream().map(String::valueOf).toList()),
                        session.createdBy(),
                        session.isCancelled()
                                ? "Cancelled by " + session.cancelledBy() + " on "
                                        + Web.moment(session.cancelledAt()) + " UTC"
                                : "",
                        session.isCancelled()))
                .toList();

        String query = Web.param(request, "q");
        List<ManagedSessionRow> sessions = allSessions.stream()
                .filter(session -> query.isBlank()
                        || session.getId().toLowerCase().contains(query.toLowerCase()))
                .toList();

        List<Option> selectableSessions = allSessions.stream()
                .filter(session -> !session.isCancelled())
                .map(session -> Option.of(session.getId(),
                        session.getStartsAt() + " - " + session.getRoom(),
                        session.getId().equals(invigilatorForm.get("sessionId"))))
                .toList();

        ExamSessionsView view = new ExamSessionsView(sessions, selectableSessions,
                query,
                Web.canWrite(request, authorizationService, RoleCatalog.ASSESSMENT_WRITE),
                invigilatorForm, invigilatorErrors, cancelErrors,
                candidatesForm, candidatesErrors);

        Views.render(request, response, view);
    }

    private void renderError(HttpServletRequest request, HttpServletResponse response,
                             Map<String, String> invigilatorForm,
                             Map<String, String> invigilatorErrors,
                             Map<String, String> cancelErrors,
                             Map<String, String> candidatesForm,
                             Map<String, String> candidatesErrors)
            throws ServletException, IOException
    {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        showPage(request, response,
                invigilatorForm, invigilatorErrors, cancelErrors,
                candidatesForm, candidatesErrors);
    }
}
