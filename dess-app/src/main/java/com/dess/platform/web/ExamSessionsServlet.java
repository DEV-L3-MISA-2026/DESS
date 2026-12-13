package com.dess.platform.web;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
import com.dess.people.domain.StudentProfile;
import com.dess.people.domain.TeacherProfile;
import com.dess.platform.web.view.ExamSessionsView;
import com.dess.platform.web.view.ManagedSessionRow;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.RoomService;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.shared.i18n.Messages;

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
            default -> response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("error.unknownAction"));
        }
    }

    private void assignInvigilators(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "sessionId");
        Map<String, String> errors = Web.errors();

        try
        {
            UUID sessionId = Web.parseUuid(form.get("sessionId"), "session", errors, "sessionId");
            List<Long> invigilators = parsePeople(checked(request, "invigilatorId"),
                    teacherIds(), "invigilators", "is not a teacher", errors);
            form.put("invigilators", String.join(",", checked(request, "invigilatorId")));

            if (!errors.isEmpty())
            {
                renderError(request, response, form, errors,
                        Map.of(), Web.form(), Map.of());
                return;
            }

            examSessionService.withInvigilators(sessionId, invigilators);
            Web.flash(request, "success", Messages.get("examSessions.invigilatorsUpdated"));
            Web.redirect(request, response, LIST_PATH);
        }
        catch (ExamSessionConflictException exception)
        {
            errors.put("form", ErrorMessages.of(exception));
            renderError(request, response, form, errors,
                    Map.of(), Web.form(), Map.of());
        }
        catch (IllegalArgumentException exception)
        {
            errors.putIfAbsent("form", ErrorMessages.of(exception));
            renderError(request, response, form, errors,
                    Map.of(), Web.form(), Map.of());
        }
    }

    private void linkCandidates(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "sessionId");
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

        List<Long> candidates = parsePeople(checked(request, "candidateId"), null,
                "candidates", "is not eligible", errors);
        form.put("candidates", String.join(",", checked(request, "candidateId")));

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
            errors.put("form", ErrorMessages.of(exception));
            renderError(request, response, Web.form(), Map.of(),
                    Map.of(), form, errors);
        }
        catch (IllegalArgumentException exception)
        {
            errors.putIfAbsent("form", ErrorMessages.of(exception));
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
            Web.flash(request, "success",
                    Messages.get("examSessions.cancelledMessage", sessionId));
        }
        catch (IllegalArgumentException exception)
        {
            Web.flash(request, "error", ErrorMessages.of(exception));
        }

        Web.redirect(request, response, LIST_PATH);
    }

    private List<Long> parsePeople(List<String> rawIds, Set<Long> allowedIds,
                               String field, String notAllowedMessage,
                               Map<String, String> errors)
    {
        List<Long> ids = new ArrayList<>();

        if (rawIds == null)
        {
            return ids;
        }

        for (String raw : rawIds)
        {
            if (raw == null || raw.isBlank())
            {
                continue;
            }

            long personId;

            try
            {
                personId = Long.parseLong(raw.trim());

                if (personId <= 0)
                {
                    throw new NumberFormatException("person id must be positive");
                }
            }
            catch (NumberFormatException exception)
            {
                errors.put(field, Messages.get("examSessions.personIds"));
                return null;
            }

            if (ids.contains(personId))
            {
                errors.put(field, Messages.get("examSessions.personTwice"));
                return null;
            }

            if (allowedIds != null && !allowedIds.contains(personId))
            {
                errors.put(field, "Person " + personId + " " + notAllowedMessage + ".");
                return null;
            }

            ids.add(personId);
        }

        return ids;
    }

    private Set<Long> teacherIds()
    {
        return peopleService.listTeachers().stream()
                .map(TeacherProfile::personId)
                .collect(Collectors.toSet());
    }

    private static List<String> checked(HttpServletRequest request, String name)
    {
        String[] values = request.getParameterValues(name);
        return values == null ? List.of() : Arrays.asList(values);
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
                        roomLabels.getOrDefault(session.roomId(),
                                Messages.get("examSessions.unknownRoom")),
                        session.candidatePersonIds().size(),
                        String.join(", ", session.invigilatorPersonIds()
                                .stream().map(String::valueOf).toList()),
                        session.createdBy(),
                        session.isCancelled()
                                ? Messages.get("examSessions.cancelledBy",
                                        session.cancelledBy(),
                                        Web.moment(session.cancelledAt()))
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

        Set<String> checkedInvigilators = csvSet(invigilatorForm.get("invigilators"));
        Set<String> checkedCandidates = csvSet(candidatesForm.get("candidates"));

        ExamSession eligibleFor = filterSession(request);
        Map<String, String> effectiveCandidatesForm = eligibleFor == null
                ? candidatesForm
                : mergeSession(candidatesForm, eligibleFor.id().toString());

        List<Long> allStudentIds = peopleService.listStudents().stream()
                .map(StudentProfile::personId)
                .toList();
        Set<Long> eligibleIds = eligibleFor == null
                ? Set.copyOf(allStudentIds)
                : Set.copyOf(eligibilityService.eligibleStudents(
                        eligibleFor.assessmentId(), allStudentIds));

        List<Option> studentOptions = allStudentIds.stream()
                .filter(eligibleIds::contains)
                .map(personId -> Option.of(String.valueOf(personId),
                        personName(personId),
                        checkedCandidates.contains(String.valueOf(personId))))
                .toList();

        List<Option> teacherOptions = teacherIds().stream()
                .sorted()
                .map(personId -> Option.of(String.valueOf(personId),
                        personName(personId) + " - teacher",
                        checkedInvigilators.contains(String.valueOf(personId))))
                .toList();

        ExamSessionsView view = new ExamSessionsView(sessions, selectableSessions,
                query,
                Web.canWrite(request, authorizationService, RoleCatalog.ASSESSMENT_WRITE),
                invigilatorForm, invigilatorErrors, cancelErrors,
                effectiveCandidatesForm, candidatesErrors,
                teacherOptions, studentOptions);

        Views.render(request, response, view);
    }

    private String personName(long personId)
    {
        return peopleService.findById(personId)
                .map(person -> person.firstName() + " " + person.lastName()
                        + " (" + personId + ")")
                .orElse("Person " + personId);
    }

    private ExamSession filterSession(HttpServletRequest request)
    {
        String raw = Web.param(request, "candidateSession");

        if (raw == null || raw.isBlank())
        {
            return null;
        }

        UUID sessionId;

        try
        {
            sessionId = UUID.fromString(raw.trim());
        }
        catch (IllegalArgumentException exception)
        {
            return null;
        }

        ExamSession session = examSessionService.findById(sessionId).orElse(null);
        return session != null && !session.isCancelled() ? session : null;
    }

    private static Map<String, String> mergeSession(Map<String, String> form, String sessionId)
    {
        Map<String, String> merged = new java.util.LinkedHashMap<>(form);
        merged.put("sessionId", sessionId);
        return merged;
    }

    private static Set<String> csvSet(String value)
    {
        if (value == null || value.isBlank())
        {
            return Set.of();
        }

        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(text -> !text.isEmpty())
                .collect(Collectors.toSet());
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
