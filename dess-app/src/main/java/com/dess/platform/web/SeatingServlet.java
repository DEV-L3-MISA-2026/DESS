package com.dess.platform.web;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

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
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.SeatingLegendItem;
import com.dess.platform.web.view.SeatingRow;
import com.dess.platform.web.view.SeatingSeatCell;
import com.dess.platform.web.view.SeatingView;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Room;
import com.dess.scheduling.domain.RoomLayout;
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

    private record CandidateInfo(UUID sessionId, long personId, String name,
                                 String groupKey, String groupLabel, String sessionLabel)
    {
        String key() { return sessionId + ":" + personId; }
    }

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

        List<CandidateInfo> candidates = new ArrayList<>();
        Map<String, CandidateInfo> candidateByKey = new LinkedHashMap<>();
        for (ExamSession sharedSession : shared)
        {
            String label = AssessmentPresentation.label(sharedSession.assessmentId(),
                    assessmentLabels);
            for (Long personId : sharedSession.candidatePersonIds())
            {
                CandidateInfo info = candidateInfo(sharedSession, personId, label, assessments);
                candidates.add(info);
                candidateByKey.put(info.key(), info);
            }
        }
        candidates.sort(Comparator.comparing(CandidateInfo::groupLabel)
                .thenComparing(CandidateInfo::name));

        Map<Integer, SeatAssignment> seatByNumber = new LinkedHashMap<>();
        Map<String, SeatAssignment> seatByCandidate = new HashMap<>();
        for (SeatAssignment seat : examSessionService.sharedSeatingList(sessionId))
        {
            seatByNumber.put(seat.seatNumber(), seat);
            seatByCandidate.put(seat.sessionId() + ":" + seat.personId(), seat);
        }

        String previewMode = Web.param(request, "previewMode");
        boolean previewRedo = "true".equals(Web.param(request, "previewRedo"));
        Map<Integer, SeatAssignment> proposedByNumber = new LinkedHashMap<>();
        Map<String, String> errors = new LinkedHashMap<>(seatErrors);
        if (previewMode != null && !previewMode.isBlank())
        {
            try
            {
                SeatAutoAssigner.Mode mode = SeatAutoAssigner.Mode.valueOf(previewMode);
                for (SeatAssignment seat : examSessionService.previewAutoSeats(sessionId,
                        autoCandidates(shared, candidates), mode, previewRedo))
                {
                    proposedByNumber.put(seat.seatNumber(), seat);
                }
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

        RoomLayout layout = room == null
                ? RoomLayout.defaultForCapacity(Math.max(1, candidates.size()))
                : room.effectiveLayout();
        boolean multiSession = shared.size() > 1;
        Map<String, Integer> colorByLegend = new LinkedHashMap<>();
        Map<String, int[]> legendCounts = new LinkedHashMap<>();
        Map<String, String[]> legendText = new LinkedHashMap<>();
        for (CandidateInfo info : candidates)
        {
            String key = legendKey(info, multiSession);
            colorByLegend.putIfAbsent(key, colorByLegend.size() % 6);
            int[] counts = legendCounts.computeIfAbsent(key, ignored -> new int[2]);
            counts[0]++;
            if (seatByCandidate.containsKey(info.key())
                    || proposedByNumber.values().stream().anyMatch(s ->
                    (s.sessionId() + ":" + s.personId()).equals(info.key())))
            {
                counts[1]++;
            }
            legendText.putIfAbsent(key, new String[] {
                    info.groupLabel().isBlank() ? info.sessionLabel() : info.groupLabel(),
                    info.sessionLabel()});
        }
        boolean multiGroup = colorByLegend.size() > 1;
        List<SeatingLegendItem> legend = new ArrayList<>();
        if (multiSession || multiGroup)
        {
            legendCounts.forEach((key, counts) -> legend.add(new SeatingLegendItem(
                    legendText.get(key)[0], legendText.get(key)[1], counts[0], counts[1],
                    colorByLegend.get(key))));
        }

        List<List<SeatingSeatCell>> rows = new ArrayList<>();
        int occupied = 0;
        int free = 0;
        int blocked = 0;
        for (RoomLayout.SeatPosition position : layout.positions())
        {
            while (rows.size() < position.row())
            {
                rows.add(new ArrayList<>());
            }
            int seatNumber = position.seatNumber();
            SeatAssignment proposed = proposedByNumber.get(seatNumber);
            SeatAssignment seat = proposed == null ? seatByNumber.get(seatNumber) : proposed;
            boolean isBlocked = layout.isBlocked(seatNumber);
            String state;
            CandidateInfo info = null;
            if (isBlocked)
            {
                state = "blocked";
                blocked++;
            }
            else if (seat != null)
            {
                state = proposed == null ? "occupied" : "proposed";
                occupied++;
                info = candidateByKey.get(seat.sessionId() + ":" + seat.personId());
            }
            else
            {
                state = "free";
                free++;
            }
            String name = info == null ? "" : info.name();
            String group = info == null ? "" : info.groupLabel();
            String aria = switch (state)
            {
                case "blocked" -> Messages.get("seating.seatAriaBlocked", seatNumber, position.row());
                case "free" -> Messages.get("seating.seatAriaFree", seatNumber, position.row());
                default -> Messages.get("seating.seatAriaOccupied", seatNumber, position.row(),
                        name, group.isBlank() ? (info == null ? "" : info.sessionLabel()) : group);
            };
            int gridColumn = position.column();
            for (Integer aisle : layout.aisleAfterColumns())
            {
                if (position.column() > aisle)
                {
                    gridColumn++;
                }
            }
            rows.get(position.row() - 1).add(new SeatingSeatCell(seatNumber, position.row(),
                    position.column(), gridColumn, state, name, initials(name), group,
                    info == null ? "" : info.sessionLabel(),
                    seat == null ? "" : seat.sessionId().toString(),
                    seat == null ? 0 : seat.personId(),
                    seat == null ? "" : seat.source().name(),
                    info == null ? 0 : colorByLegend.getOrDefault(
                            legendKey(info, multiSession), 0),
                    aria, (name + " " + group + " " + (info == null ? "" : info.sessionLabel()))
                            .toLowerCase(Locale.ROOT)));
        }
        int gridColumns = layout.columns() + layout.aisleAfterColumns().size();

        List<Option> candidateOptions = candidates.stream()
                .map(info -> Option.of(info.key(), candidateOptionLabel(info, seatByCandidate),
                        info.key().equals(seatForm.get("candidateKey"))))
                .toList();
        List<Option> unseated = candidates.stream()
                .filter(info -> !seatByCandidate.containsKey(info.key()))
                .map(info -> Option.of(info.key(), candidateOptionLabel(info, seatByCandidate)))
                .toList();
        List<SeatingRow> seatRows = examSessionService.sharedSeatingList(sessionId).stream()
                .map(seat -> {
                    CandidateInfo info = candidateByKey.get(
                            seat.sessionId() + ":" + seat.personId());
                    return new SeatingRow(seat.seatNumber(), seat.personId(),
                            info == null ? personName(seat.personId()) : info.name(),
                            info == null ? "" : info.groupLabel(),
                            info == null ? "" : info.sessionLabel(), seat.source().name());
                })
                .toList();
        int seatedCandidates = (int) candidates.stream()
                .filter(info -> seatByCandidate.containsKey(info.key())).count();

        SeatingView.Plan plan = new SeatingView.Plan(rows, legend, unseated, gridColumns,
                layout.usableSeats(), occupied, free, blocked, candidates.size(),
                seatedCandidates, multiSession, shared.size(), multiGroup,
                room != null && room.hasConfiguredLayout(), roomLabel, previewMode,
                previewRedo, proposedByNumber.size());
        SeatingView view = new SeatingView(sessionId.toString(), sessionLabel, candidateOptions,
                seatRows, Web.canWrite(request, authorizationService, RoleCatalog.ASSESSMENT_WRITE),
                seatForm, errors, plan);
        Views.render(request, response, view);
    }

    private CandidateInfo candidateInfo(ExamSession session, long personId, String sessionLabel,
                                        Map<UUID, Assessment> assessments)
    {
        String groupKey = "";
        String groupLabel = "";
        Assessment assessment = assessments.get(session.assessmentId());
        UUID preferredGroup = assessment == null ? null : assessment.studentGroupId();
        if (groupEnrollmentService != null && studentGroupService != null)
        {
            List<UUID> groupIds = groupEnrollmentService.listByStudent(personId).stream()
                    .map(enrollment -> enrollment.groupId()).toList();
            UUID chosen = preferredGroup != null && groupIds.contains(preferredGroup)
                    ? preferredGroup : (groupIds.isEmpty() ? null : groupIds.get(0));
            if (chosen != null)
            {
                var group = studentGroupService.findById(chosen).orElse(null);
                if (group != null)
                {
                    groupKey = group.id().toString();
                    groupLabel = group.code() == null || group.code().isBlank()
                            ? group.name() : group.code() + " - " + group.name();
                }
            }
        }
        if (groupLabel.isBlank() && preferredGroup != null && studentGroupService != null)
        {
            var group = studentGroupService.findById(preferredGroup).orElse(null);
            if (group != null)
            {
                groupKey = group.id().toString();
                groupLabel = group.code() == null || group.code().isBlank()
                        ? group.name() : group.code() + " - " + group.name();
            }
        }
        return new CandidateInfo(session.id(), personId, personName(personId), groupKey,
                groupLabel, sessionLabel);
    }

    private List<SeatAutoAssigner.Candidate> autoCandidates(List<ExamSession> shared)
    {
        Map<UUID, Assessment> assessments = new HashMap<>();
        assessmentService.list().forEach(a -> assessments.put(a.id(), a));
        Map<UUID, String> labels = AssessmentPresentation.labels(List.copyOf(assessments.values()));
        List<CandidateInfo> infos = new ArrayList<>();
        for (ExamSession session : shared)
        {
            for (Long personId : session.candidatePersonIds())
            {
                infos.add(candidateInfo(session, personId,
                        AssessmentPresentation.label(session.assessmentId(), labels), assessments));
            }
        }
        return autoCandidates(shared, infos);
    }

    private List<SeatAutoAssigner.Candidate> autoCandidates(List<ExamSession> shared,
                                                            List<CandidateInfo> infos)
    {
        boolean multiSession = shared.size() > 1;
        return infos.stream()
                .map(info -> new SeatAutoAssigner.Candidate(info.sessionId(), info.personId(),
                        !info.groupKey().isBlank() ? info.groupKey()
                                : (multiSession ? "session:" + info.sessionId() : ""),
                        info.name()))
                .toList();
    }

    private String legendKey(CandidateInfo info, boolean multiSession)
    {
        if (!info.groupKey().isBlank())
        {
            return "group:" + info.groupKey() + "|" + info.sessionId();
        }
        return multiSession ? "session:" + info.sessionId() : "single";
    }

    private String candidateOptionLabel(CandidateInfo info,
                                        Map<String, SeatAssignment> seatByCandidate)
    {
        StringBuilder label = new StringBuilder(info.name());
        if (!info.groupLabel().isBlank())
        {
            label.append(" - ").append(info.groupLabel());
        }
        SeatAssignment seat = seatByCandidate.get(info.key());
        if (seat != null)
        {
            label.append(" - ").append(Messages.get("seating.seat")).append(" ")
                    .append(seat.seatNumber());
        }
        return label.toString();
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

    private String personName(long personId)
    {
        if (peopleService == null)
        {
            return Messages.get("seating.candidate", personId);
        }
        return peopleService.findById(personId)
                .map(person -> (person.firstName() + " " + person.lastName()).trim())
                .filter(name -> !name.isBlank())
                .orElse(Messages.get("seating.candidate", personId));
    }

    private String initials(String name)
    {
        if (name == null || name.isBlank())
        {
            return "";
        }
        StringBuilder result = new StringBuilder();
        for (String part : name.trim().split("\\s+"))
        {
            if (!part.isEmpty() && result.length() < 2)
            {
                result.append(Character.toUpperCase(part.charAt(0)));
            }
        }
        return result.toString();
    }

    private void renderError(HttpServletRequest request, HttpServletResponse response,
                             Map<String, String> seatForm, Map<String, String> seatErrors)
            throws ServletException, IOException
    {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        showPage(request, response, seatForm, seatErrors);
    }
}
