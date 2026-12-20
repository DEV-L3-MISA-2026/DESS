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

    private SeatingPlanBuilder planBuilder()
    {
        return new SeatingPlanBuilder(peopleService, groupEnrollmentService,
                studentGroupService);
    }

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

    private void redirectPlan(HttpServletRequest request, HttpServletResponse response,
                              UUID sessionId) throws IOException
    {
        Web.redirect(request, response, "/app/exam-sessions/seating?sessionId=" + sessionId);
    }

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

    private void renderError(HttpServletRequest request, HttpServletResponse response,
                             Map<String, String> seatForm, Map<String, String> seatErrors)
            throws ServletException, IOException
    {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        showPage(request, response, seatForm, seatErrors);
    }
}
