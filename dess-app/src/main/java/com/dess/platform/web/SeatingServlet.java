package com.dess.platform.web;

import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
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

import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.StudentGroupService;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.application.SeatAutoAssigner;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.ExamSessionConflictException;
import com.dess.assessment.domain.SeatAssignment;
import com.dess.people.application.PeopleService;
import com.dess.platform.web.view.SeatingView;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Room;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.shared.i18n.Messages;

/**
 * Room seating plan. Overlapping exam sessions share one plan when the
 * room capacity allows it; a single session keeps the simple view.
 */
@WebServlet("/app/exam-sessions/seating")
public class SeatingServlet extends HttpServlet
{
    @Inject private ExamSessionService examSessionService;
    @Inject private AssessmentService assessmentService;
    @Inject private RoomService roomService;
    @Inject private PeopleService peopleService;
    @Inject private GroupEnrollmentService groupEnrollmentService;
    @Inject private StudentGroupService studentGroupService;
    @Inject private AuthorizationService authorizationService;

    /**
     * @brief Renders the seating page after checking assessment:read and exposing flash messages, with an empty seat form.
     * @param request HTTP request carrying parameters and session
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
        showPage(request, response, Web.form(), Map.of());
    }

    /**
     * @brief Dispatches seating write actions (assign, remove, swap, automatic preview/apply/clear) after checking assessment:write; unknown actions get 400.
     * @param request HTTP request carrying the action and seat form fields
     * @param response HTTP response receiving the rendered view, error or redirect
     */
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
        switch (action == null ? "" : action)
        {
            case "assignSeat" -> assignSeat(request, response);
            case "removeSeat" -> removeSeat(request, response);
            case "swapSeats" -> swapSeats(request, response);
            case "previewAuto" -> previewAuto(request, response);
            case "applyAuto" -> applyAuto(request, response);
            case "clearAuto" -> clearAuto(request, response);
            default -> response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("error.unknownAction"));
        }
    }

    /**
     * @brief Assigns a seat number to a candidate through ExamSessionService; flashes success and redirects to the plan, or re-renders the page with a form error.
     * @param request HTTP request carrying parameters and session
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    private void assignSeat(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "sessionId", "candidateKey",
                "personId", "seatNumber");
        Map<String, String> errors = Web.errors();
        UUID sessionId = Web.parseUuid(form.get("sessionId"), "session", errors, "sessionId");
        CandidateRef candidate = parseCandidate(form, sessionId, errors);
        Integer seatNumber = parseSeatNumber(form.get("seatNumber"), errors, "seatNumber");
        if (!errors.isEmpty())
        {
            renderError(request, response, form, errors);
            return;
        }
        try
        {
            examSessionService.assignSeat(candidate.sessionId(), candidate.personId(), seatNumber);
            Web.flash(request, "success", Messages.get("seating.assigned", seatNumber));
            redirectPlan(request, response, sessionId);
        }
        catch (ExamSessionConflictException | IllegalArgumentException exception)
        {
            errors.put("form", ErrorMessages.of(exception));
            renderError(request, response, form, errors);
        }
    }

    /**
     * @brief Removes a candidate's seat through ExamSessionService; flashes success and redirects to the plan, or re-renders the page with a form error.
     * @param request HTTP request carrying parameters and session
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    private void removeSeat(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "sessionId", "candidateKey", "personId");
        Map<String, String> errors = Web.errors();
        UUID sessionId = Web.parseUuid(form.get("sessionId"), "session", errors, "sessionId");
        CandidateRef candidate = parseCandidate(form, sessionId, errors);
        if (!errors.isEmpty())
        {
            renderError(request, response, form, errors);
            return;
        }
        try
        {
            examSessionService.removeSeat(candidate.sessionId(), candidate.personId());
            Web.flash(request, "success", Messages.get("seating.seatRemoved"));
            redirectPlan(request, response, sessionId);
        }
        catch (IllegalArgumentException exception)
        {
            errors.put("form", ErrorMessages.of(exception));
            renderError(request, response, form, errors);
        }
    }

    /**
     * @brief Swaps the seats of two candidates through ExamSessionService; flashes success and redirects to the plan, or re-renders the page with a form error.
     * @param request HTTP request carrying parameters and session
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    private void swapSeats(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "sessionId", "firstCandidateKey",
                "secondCandidateKey");
        Map<String, String> errors = Web.errors();
        UUID sessionId = Web.parseUuid(form.get("sessionId"), "session", errors, "sessionId");
        CandidateRef first = parseCandidateKey(form.get("firstCandidateKey"), errors);
        CandidateRef second = parseCandidateKey(form.get("secondCandidateKey"), errors);
        if (!errors.isEmpty())
        {
            renderError(request, response, form, errors);
            return;
        }
        try
        {
            examSessionService.swapSeats(first.sessionId(), first.personId(),
                    second.sessionId(), second.personId());
            Web.flash(request, "success", Messages.get("seating.seatsSwapped"));
            redirectPlan(request, response, sessionId);
        }
        catch (ExamSessionConflictException | IllegalArgumentException exception)
        {
            errors.put("form", ErrorMessages.of(exception));
            renderError(request, response, form, errors);
        }
    }

    /**
     * @brief Redirects to the seating GET page carrying the preview mode and redo flag as query parameters, without changing any seat.
     * @param request HTTP request carrying sessionId, mode and redoAutomatic
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    private void previewAuto(HttpServletRequest request, HttpServletResponse response)
            throws IOException
    {
        String sessionId = Web.param(request, "sessionId");
        String mode = Web.param(request, "mode");
        boolean redo = "true".equals(Web.param(request, "redoAutomatic"));
        Web.redirect(request, response, "/app/exam-sessions/seating?sessionId=" + sessionId
                + "&previewMode=" + (mode == null ? "" : mode)
                + "&previewRedo=" + redo);
    }

    /**
     * @brief Applies automatic seating for the session and its shared-room sessions in the chosen mode; flashes success and redirects, or re-renders with a form error.
     * @param request HTTP request carrying parameters and session
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    private void applyAuto(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "sessionId", "mode", "redoAutomatic");
        Map<String, String> errors = Web.errors();
        UUID sessionId = Web.parseUuid(form.get("sessionId"), "session", errors, "sessionId");
        SeatAutoAssigner.Mode mode = parseMode(form.get("mode"), errors);
        if (!errors.isEmpty())
        {
            renderError(request, response, form, errors);
            return;
        }
        try
        {
            List<ExamSession> shared = examSessionService.sharedRoomSessions(sessionId);
            examSessionService.applyAutoSeats(sessionId, autoCandidates(shared), mode,
                    "true".equals(form.get("redoAutomatic")));
            Web.flash(request, "success", Messages.get("seating.autoApplied"));
            redirectPlan(request, response, sessionId);
        }
        catch (ExamSessionConflictException | IllegalArgumentException exception)
        {
            errors.put("form", ErrorMessages.of(exception));
            renderError(request, response, form, errors);
        }
    }

    /**
     * @brief Clears the automatic seats of a session through ExamSessionService; flashes success and redirects to the plan, or re-renders with a form error.
     * @param request HTTP request carrying parameters and session
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    private void clearAuto(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "sessionId");
        Map<String, String> errors = Web.errors();
        UUID sessionId = Web.parseUuid(form.get("sessionId"), "session", errors, "sessionId");
        if (!errors.isEmpty())
        {
            renderError(request, response, form, errors);
            return;
        }
        try
        {
            examSessionService.clearAutomaticSeats(sessionId);
            Web.flash(request, "success", Messages.get("seating.autoCleared"));
            redirectPlan(request, response, sessionId);
        }
        catch (IllegalArgumentException exception)
        {
            errors.put("form", ErrorMessages.of(exception));
            renderError(request, response, form, errors);
        }
    }

    /**
     * @brief Loads the session and builds the shared-room seating plan, including preview proposals when requested, then renders the SeatingView; sends 404 for an unknown session.
     * @param request HTTP request carrying sessionId and optional preview parameters
     * @param response HTTP response receiving the rendered view, error or redirect
     * @param seatForm seat form values to redisplay after an error
     * @param seatErrors seat form errors to display
     */
    private void showPage(HttpServletRequest request, HttpServletResponse response,
                          Map<String, String> seatForm, Map<String, String> seatErrors)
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

        List<ExamSession> shared = examSessionService.sharedRoomSessions(sessionId);
        Map<UUID, Assessment> assessments = new HashMap<>();
        assessmentService.list().forEach(a -> assessments.put(a.id(), a));
        Map<UUID, String> assessmentLabels = AssessmentPresentation.labels(
                List.copyOf(assessments.values()));
        Room room = roomService.findById(session.roomId()).orElse(null);
        String roomLabel = room == null ? Messages.get("seating.unknownRoom")
                : room.code() + " - " + room.name();
        String sessionLabel = Messages.get("results.entry.sessionLabel",
                AssessmentPresentation.label(session.assessmentId(), assessmentLabels),
                roomLabel, Web.moment(session.startsAt()), Web.moment(session.endsAt()));

        SeatingPlanBuilder builder = planBuilder();
        String previewMode = Web.param(request, "previewMode");
        boolean previewRedo = "true".equals(Web.param(request, "previewRedo"));
        List<SeatAssignment> proposed = List.of();
        Map<String, String> errors = new LinkedHashMap<>(seatErrors);
        if (previewMode != null && !previewMode.isBlank())
        {
            try
            {
                SeatAutoAssigner.Mode mode = SeatAutoAssigner.Mode.valueOf(previewMode);
                proposed = examSessionService.previewAutoSeats(sessionId,
                        builder.autoCandidates(shared,
                                builder.candidateInfos(shared, assessments, assessmentLabels)),
                        mode, previewRedo);
            }
            catch (IllegalArgumentException exception)
            {
                errors.putIfAbsent("form", ErrorMessages.of(exception));
                previewMode = "";
            }
        }
        else
        {
            previewMode = "";
        }

        SeatingPlanBuilder.Built built = builder.build(shared, assessments, assessmentLabels,
                room, roomLabel, examSessionService.sharedSeatingList(sessionId), proposed,
                previewMode, previewRedo, seatForm.get("candidateKey"));
        SeatingView view = new SeatingView(sessionId.toString(), sessionLabel,
                built.candidates(), built.seats(),
                Web.canWrite(request, authorizationService, RoleCatalog.ASSESSMENT_WRITE),
                seatForm, errors, built.plan());
        Views.render(request, response, view);
    }

    /**
     * @brief Creates a SeatingPlanBuilder wired with the people, group enrollment and student group services.
     * @return a new plan builder instance
     */
    private SeatingPlanBuilder planBuilder()
    {
        return new SeatingPlanBuilder(peopleService, groupEnrollmentService,
                studentGroupService);
    }

    /**
     * @brief Builds the automatic-assignment candidate list for the shared sessions using assessment labels and the plan builder.
     * @param shared overlapping sessions sharing one room
     * @return candidates for automatic seat assignment
     */
    private List<SeatAutoAssigner.Candidate> autoCandidates(List<ExamSession> shared)
    {
        Map<UUID, Assessment> assessments = new HashMap<>();
        assessmentService.list().forEach(a -> assessments.put(a.id(), a));
        Map<UUID, String> labels = AssessmentPresentation.labels(List.copyOf(assessments.values()));
        SeatingPlanBuilder builder = planBuilder();
        return builder.autoCandidates(shared,
                builder.candidateInfos(shared, assessments, labels));
    }

    private record CandidateRef(UUID sessionId, long personId) { }

    /**
     * @brief Resolves the candidate reference from the composite candidateKey when present, otherwise from the separate sessionId and personId fields, recording errors on failure.
     * @param form submitted seat form fields
     * @param sessionId fallback session identifier when no key is given
     * @param errors mutable form-error map to fill
     * @return the candidate reference, or null when invalid
     */
    private CandidateRef parseCandidate(Map<String, String> form, UUID sessionId,
                                        Map<String, String> errors)
    {
        String key = form.get("candidateKey");
        if (key != null && !key.isBlank())
        {
            return parseCandidateKey(key, errors);
        }
        Long personId = parsePersonId(form.get("personId"), errors, "personId");
        return personId == null || sessionId == null ? null
                : new CandidateRef(sessionId, personId);
    }

    /**
     * @brief Parses a composite candidate key of the form session UUID colon person id, recording a form error and returning null otherwise.
     * @param value raw composite candidate key text
     * @param errors mutable form-error map to fill
     * @return the candidate reference, or null on error
     */
    private CandidateRef parseCandidateKey(String value, Map<String, String> errors)
    {
        if (value == null || value.isBlank() || !value.contains(":"))
        {
            errors.put("form", Messages.get("seating.chooseCandidateError"));
            return null;
        }
        try
        {
            int split = value.lastIndexOf(':');
            return new CandidateRef(UUID.fromString(value.substring(0, split)),
                    Long.parseLong(value.substring(split + 1)));
        }
        catch (IllegalArgumentException exception)
        {
            errors.put("form", Messages.get("seating.chooseCandidateError"));
            return null;
        }
    }

    /**
     * @brief Parses the automatic-assignment mode, recording a form error and returning null for an unknown value.
     * @param value raw mode text
     * @param errors mutable form-error map to fill
     * @return the parsed mode, or null on error
     */
    private SeatAutoAssigner.Mode parseMode(String value, Map<String, String> errors)
    {
        try
        {
            return SeatAutoAssigner.Mode.valueOf(value == null ? "" : value);
        }
        catch (IllegalArgumentException exception)
        {
            errors.put("form", Messages.get("seating.invalidAutoMode"));
            return null;
        }
    }

    /**
     * @brief Redirects to the seating GET page of the given session.
     * @param request HTTP request carrying parameters and session
     * @param response HTTP response receiving the rendered view, error or redirect
     * @param sessionId session whose plan is shown
     */
    private void redirectPlan(HttpServletRequest request, HttpServletResponse response,
                              UUID sessionId) throws IOException
    {
        Web.redirect(request, response, "/app/exam-sessions/seating?sessionId=" + sessionId);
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
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("results.entry.missingSession"));
            return null;
        }
        try
        {
            return UUID.fromString(value);
        }
        catch (IllegalArgumentException exception)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("results.entry.invalidSession"));
            return null;
        }
    }

    /**
     * @brief Parses a person identifier, putting an error on the given field and returning null for a blank or non-numeric value.
     * @param value raw person identifier text
     * @param errors mutable field-error map to fill
     * @param field error key of the form field
     * @return the parsed identifier, or null on error
     */
    private Long parsePersonId(String value, Map<String, String> errors, String field)
    {
        if (value == null || value.isBlank())
        {
            errors.put(field, Messages.get("seating.chooseCandidateError"));
            return null;
        }
        try
        {
            return Long.parseLong(value);
        }
        catch (NumberFormatException exception)
        {
            errors.put(field, Messages.get("seating.chooseCandidateError"));
            return null;
        }
    }

    /**
     * @brief Parses a positive seat number, putting an error on the given field and returning null for a blank, non-numeric or non-positive value.
     * @param value raw seat number text
     * @param errors mutable field-error map to fill
     * @param field error key of the form field
     * @return the parsed seat number, or null on error
     */
    private Integer parseSeatNumber(String value, Map<String, String> errors, String field)
    {
        if (value == null || value.isBlank())
        {
            errors.put(field, Messages.get("seating.enterSeatNumber"));
            return null;
        }
        try
        {
            int seatNumber = Integer.parseInt(value);
            if (seatNumber <= 0)
            {
                errors.put(field, Messages.get("seating.seatPositive"));
                return null;
            }
            return seatNumber;
        }
        catch (NumberFormatException exception)
        {
            errors.put(field, Messages.get("seating.enterSeatNumber"));
            return null;
        }
    }

    /**
     * @brief Sets status 400 and re-renders the seating page with the seat form preserved and its errors shown.
     * @param request HTTP request carrying parameters and session
     * @param response HTTP response receiving the rendered view, error or redirect
     * @param seatForm submitted seat values to preserve
     * @param seatErrors seat form errors to display
     */
    private void renderError(HttpServletRequest request, HttpServletResponse response,
                             Map<String, String> seatForm, Map<String, String> seatErrors)
            throws ServletException, IOException
    {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        showPage(request, response, seatForm, seatErrors);
    }
}
