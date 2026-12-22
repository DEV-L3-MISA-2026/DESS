package com.dess.platform.web;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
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

import com.dess.academic.application.CourseService;
import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.StudentGroupService;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.EligibilityService;
import com.dess.assessment.application.AssessmentHierarchyService;
import com.dess.assessment.application.ExamSessionRequestService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.ExamSessionRequest;
import com.dess.assessment.domain.ExamSessionConflictException;
import com.dess.institution.application.HierarchyService;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.StudentProfile;
import com.dess.people.domain.TeacherProfile;
import com.dess.platform.web.view.InvigilatorChoice;
import com.dess.platform.web.view.PersonChoice;
import com.dess.platform.web.view.RequestedSessionDetailView;
import com.dess.platform.web.view.SessionRequestRow;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.SessionDetailView;
import com.dess.platform.web.view.Views;
import com.dess.platform.web.view.RoomAvailabilityPanel;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.application.RoomService;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.web.SessionUser;
import com.dess.shared.i18n.Messages;

/**
 * Editable session detail using existing exam session services.
 *
 * <p>The same detail route also shows a session requested by a professor
 * when {@code requestId} is present. Approval and disapproval happen
 * only in that requested session detail, reached from the assessment
 * detail sessions list. There is no separate requests page in the main
 * path.</p>
 */
@WebServlet("/app/exam-sessions/detail")
public class SessionDetailServlet extends HttpServlet
{
    @Inject private ExamSessionService examSessionService;
    @Inject private AssessmentService assessmentService;
    @Inject private RoomService roomService;
    @Inject private BookingService bookingService;
    @Inject private PeopleService peopleService;
    @Inject private EligibilityService eligibilityService;
    @Inject private CourseService courseService;
    @Inject private GroupEnrollmentService groupEnrollmentService;
    @Inject private StudentGroupService studentGroupService;
    @Inject private AuthorizationService authorizationService;
    @Inject private ExamSessionRequestService requestService;
    @Inject private AssessmentHierarchyService hierarchyService;
    @Inject private HierarchyService unitHierarchyService;
    @Inject private com.dess.assessment.application.AttendanceService attendanceService;

    /**
     * @brief Checks ASSESSMENT_READ permission, exposes flash, then renders the requested-session view when requestId is present and otherwise the session detail page.
     * @param request current request, carrying requestId or sessionId
     * @param response current response
     * @throws ServletException when forwarding to the view fails
     * @throws IOException when the response cannot be written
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
        if (!Web.param(request, "requestId").isBlank())
        {
            showRequested(request, response, null, "", false);
            return;
        }
        showPage(request, response, Map.of(), null, false, "");
    }

    /**
     * @brief Checks ASSESSMENT_WRITE permission, dispatches the submitted action (candidates, invigilators, reschedule, cancel), flashes success and redirects to the detail page, re-rendering it with errors on conflict or invalid input.
     * @param request current request, carrying action and session form fields
     * @param response current response
     * @throws ServletException when forwarding to the view fails
     * @throws IOException when the response cannot be written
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
        if (!Web.param(request, "requestId").isBlank())
        {
            handleRequestedPost(request, response, action);
            return;
        }
        UUID sessionId;
        try
        {
            sessionId = UUID.fromString(Web.param(request, "sessionId"));
        }
        catch (IllegalArgumentException exception)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("results.entry.invalidSession"));
            return;
        }
        try
        {
            String verb = action == null ? "" : action.split(":", 2)[0];
            switch (verb)
            {
                case "updateCandidates" -> {
                    ExamSession session = requireSession(sessionId);
                    List<Long> candidates = checked(request, "candidateId");
                    Set<Long> eligible = new java.util.HashSet<>(eligibleIds(session));
                    eligible.addAll(session.candidatePersonIds());
                    if (!eligible.containsAll(candidates))
                    {
                        throw new IllegalArgumentException("candidate is not eligible");
                    }
                    examSessionService.withCandidates(sessionId, candidates);
                    Web.flash(request, "success", Messages.get("examSessions.candidatesUpdated"));
                }
                case "updateInvigilators" -> {
                    List<Long> invigilators = checked(request, "invigilatorId");
                    Set<Long> teachers = peopleService.listTeachers().stream()
                            .map(TeacherProfile::personId).collect(Collectors.toSet());
                    if (!teachers.containsAll(invigilators))
                    {
                        throw new IllegalArgumentException("invigilator is not a teacher");
                    }
                    examSessionService.withInvigilators(sessionId, invigilators);
                    Web.flash(request, "success",
                            Messages.get("examSessions.invigilatorsUpdated"));
                }
                case "reschedule" -> {
                    UUID roomId = UUID.fromString(Web.param(request, "roomId"));
                    requireRoomInScope(request, requireSession(sessionId), roomId);
                    examSessionService.reschedule(sessionId, roomId,
                            Web.parseLocal(Web.param(request, "startsAt")),
                            Web.parseLocal(Web.param(request, "endsAt")));
                    Web.flash(request, "success", Messages.get("examSessions.rescheduled"));
                }
                case "checkReschedule", "proposeReschedule" -> {
                    Map<String, String> form = rescheduleForm(request);
                    Map<String, String> rangeErrors = rangeErrors(form);
                    showPage(request, response, rangeErrors, form,
                            "proposeReschedule".equals(verb), "");
                    return;
                }
                case "applyRescheduleProposal" -> {
                    Map<String, String> form = proposalForm(action, request);
                    showPage(request, response, Map.of(), form, false,
                            Messages.get("roomAvailability.applied"));
                    return;
                }
                case "cancelSession" -> {
                    examSessionService.cancel(sessionId,
                            Web.currentUser(request).getUsername());
                    Web.flash(request, "success", Messages.get("examSessions.cancelledSimple"));
                }
                default -> {
                    response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                            Messages.get("error.unknownAction"));
                    return;
                }
            }
            Web.redirect(request, response,
                    "/app/exam-sessions/detail?sessionId=" + sessionId);
        }
        catch (ExamSessionConflictException | IllegalArgumentException exception)
        {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            showPage(request, response, Map.of("form", ErrorMessages.of(exception)),
                    rescheduleForm(request), false, "");
        }
    }


    private record RequestForm(String requestId, String startsAt, String endsAt,
                               String roomId, List<Long> invigilatorIds)
    {
    }

    /**
     * @brief Dispatches a requested-session POST: approval checks render the requested view, approve and reject flash and redirect, and failures re-render the requested view with an error.
     * @param request current request, carrying requestId and approval form fields
     * @param response current response
     * @param action submitted action whose verb before the colon selects the branch
     * @throws ServletException when forwarding to the view fails
     * @throws IOException when the response cannot be written
     */
    private void handleRequestedPost(HttpServletRequest request,
                                     HttpServletResponse response,
                                     String action)
            throws ServletException, IOException
    {
        SessionUser user = Web.currentUser(request);
        String verb = action == null ? "" : action.split(":", 2)[0];
        try
        {
            switch (verb)
            {
                case "checkApproval", "proposeApproval",
                        "applyApprovalProposal" ->
                        showRequested(request, response,
                                requestForm(request, action), "",
                                "proposeApproval".equals(verb));
                case "approveRequest" -> {
                    UUID requestId = UUID.fromString(
                            Web.param(request, "requestId"));
                    UUID roomId = UUID.fromString(Web.param(request, "roomId"));
                    ExamSessionRequest pending = requestService.findById(requestId)
                            .orElseThrow(() -> new IllegalArgumentException(
                                    Messages.get("error.requestOutsideScope")));
                    requireRoomInScope(request, pending, roomId);
                    var placement = PlacementForm.parse(request,
                            pending.candidatePersonIds(), java.util.Set.of());
                    requestService.approve(requestId, roomId,
                            Web.parseLocal(Web.param(request, "startsAt")),
                            Web.parseLocal(Web.param(request, "endsAt")),
                            personIds(request, "invigilatorIds"),
                            user.getUsername(), user.getScopeUnitId(),
                            placement.mode(), placement.seats(),
                            placement.blockedSeats());
                    Web.flash(request, "success",
                            Messages.get("sessionRequests.approved"));
                    Web.redirect(request, response,
                            "/app/exam-sessions/detail?requestId=" + requestId);
                }
                case "rejectRequest" -> {
                    UUID requestId = UUID.fromString(
                            Web.param(request, "requestId"));
                    requestService.reject(requestId, Web.param(request, "reason"),
                            user.getUsername(), user.getScopeUnitId());
                    Web.flash(request, "success",
                            Messages.get("sessionRequests.rejected"));
                    Web.redirect(request, response,
                            "/app/exam-sessions/detail?requestId=" + requestId);
                }
                default -> response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                        Messages.get("error.unknownAction"));
            }
        }
        catch (RuntimeException exception)
        {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            showRequested(request, response, safeRequestForm(request, action),
                    ErrorMessages.of(exception), true);
        }
    }

    /**
     * @brief Returns the RequestForm parsed from the request, or null when parsing fails.
     * @param request current request, carrying the approval form fields
     * @param action submitted action, which may encode proposal values after a colon
     * @return parsed form, or null on parse failure
     */
    private RequestForm safeRequestForm(HttpServletRequest request, String action)
    {
        try
        {
            return requestForm(request, action);
        }
        catch (RuntimeException exception)
        {
            return null;
        }
    }

    /**
     * @brief Builds a RequestForm from request parameters, overriding room and times from an applyApprovalProposal action suffix when present.
     * @param request current request, carrying requestId, times, room and invigilators
     * @param action submitted action, possibly encoding room, start and end after a colon
     * @return form values taken from the request
     */
    private RequestForm requestForm(HttpServletRequest request, String action)
    {
        String startsAt = Web.param(request, "startsAt");
        String endsAt = Web.param(request, "endsAt");
        String roomId = Web.param(request, "roomId");
        if (action != null && action.startsWith("applyApprovalProposal:"))
        {
            String[] parts = action.substring("applyApprovalProposal:".length())
                    .split("\\|");
            if (parts.length == 3)
            {
                roomId = parts[0];
                startsAt = parts[1];
                endsAt = parts[2];
            }
        }
        return new RequestForm(Web.param(request, "requestId"), startsAt, endsAt,
                roomId, personIds(request, "invigilatorIds"));
    }

    /**
     * @brief Parses every value of the named request parameter as a long person id.
     * @param request request holding the multi-value parameter
     * @param name parameter name to parse
     * @return parsed ids in parameter order, empty when the parameter is absent
     */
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

    /**
     * @brief Requires ASSESSMENT_WRITE and an in-scope requested session, then renders the requested-session detail view with its room availability panel and placement data.
     * @param request current request, carrying requestId and the user scope
     * @param response current response
     * @param form optional submitted values overriding the stored request, may be null
     * @param error error message to show in the view, may be empty
     * @param forceProposals whether room proposals are forced visible in the panel
     * @throws ServletException when forwarding to the view fails
     * @throws IOException when the response cannot be written
     */
    private void showRequested(HttpServletRequest request,
                               HttpServletResponse response,
                               RequestForm form, String error,
                               boolean forceProposals)
            throws ServletException, IOException
    {
        boolean canWrite = Web.canWrite(request, authorizationService,
                RoleCatalog.ASSESSMENT_WRITE);
        if (!canWrite)
        {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    Messages.get("error.forbiddenAction"));
            return;
        }
        UUID requestId;
        try
        {
            requestId = UUID.fromString(Web.param(request, "requestId"));
        }
        catch (RuntimeException exception)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("error.requestOutsideScope"));
            return;
        }
        SessionUser user = Web.currentUser(request);
        String scope = user == null ? null : user.getScopeUnitId();
        ExamSessionRequest selected = requestService == null ? null
                : requestService.findById(requestId).orElse(null);
        if (selected == null || !requestService.inScope(selected, scope))
        {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    Messages.get("error.requestOutsideScope"));
            return;
        }
        SessionRequestRow row = SessionRequestPresentation.row(selected,
                peopleService, assessmentService, courseService,
                hierarchyService, roomService);
        String startsAt = form != null && form.startsAt() != null
                && !form.startsAt().isBlank()
                ? form.startsAt() : Web.localInput(selected.startsAt());
        String endsAt = form != null && form.endsAt() != null
                && !form.endsAt().isBlank()
                ? form.endsAt() : Web.localInput(selected.endsAt());
        String roomId = form != null && form.roomId() != null
                && !form.roomId().isBlank()
                ? form.roomId() : selected.roomId().toString();
        List<Long> invigilatorIds = form != null
                && !form.invigilatorIds().isEmpty()
                ? form.invigilatorIds() : selected.invigilatorPersonIds();
        List<PersonChoice> invigilators = peopleService.listTeachers().stream()
                .map(teacher -> new PersonChoice(teacher.personId(),
                        SessionRequestPresentation.personName(peopleService,
                                teacher.personId()),
                        "", invigilatorIds.contains(teacher.personId())))
                .toList();
        RoomAvailabilityPanel panel = RoomAvailabilityPanel.waiting(false, 0);
        try
        {
            OffsetDateTime starts = Web.parseLocal(startsAt);
            OffsetDateTime ends = Web.parseLocal(endsAt);
            if (starts.isBefore(ends))
            {
                RoomHierarchyFilter.Scope roomScope = roomScope(request,
                        selected.assessmentId(), selected.roomId().toString());
                panel = RoomAvailabilityPresentation.panel(bookingService,
                        roomScope.rooms(), starts, ends,
                        selected.candidatePersonIds().size(), null, roomId,
                        invigilatorIds,
                        id -> SessionRequestPresentation.personName(
                                peopleService, id),
                        forceProposals,
                        RoomHierarchyFilter.unitLabels(roomScope.rooms(),
                                unitHierarchyService), roomScope.linkedRoomIds())
                        .withScope(RoomHierarchyFilter.scopeNotice(roomScope),
                                "/app/exam-sessions/detail?requestId="
                                        + selected.id() + "&roomsScope=linked",
                                "/app/exam-sessions/detail?requestId="
                                        + selected.id(),
                                roomScope.onlyHierarchy(), !roomScope.anyLinked());
            }
        }
        catch (RuntimeException ignored)
        {
            panel = RoomAvailabilityPanel.waiting(true,
                    selected.candidatePersonIds().size());
        }
        Views.render(request, response, new RequestedSessionDetailView(row,
                selected.assessmentId().toString(), startsAt, endsAt,
                invigilators, panel, error, canWrite)
                .withPlacement(selected.candidatePersonIds().stream()
                        .map(id -> new PersonChoice(id,
                                SessionRequestPresentation.personName(
                                        peopleService, id), "", true))
                        .toList(),
                        selected.placementMode().name(),
                        selected.blockedSeats().stream()
                                .map(String::valueOf)
                                .collect(java.util.stream.Collectors.joining(", ")),
                        selected.proposedSeats()));
    }

    /**
     * @brief Loads the session and its candidate, invigilator, room and presence data, then renders the session detail page view.
     * @param request current request, carrying sessionId, section and presence filters
     * @param response current response
     * @param errors validation errors to show in the view
     * @param form optional submitted reschedule values overriding the session values
     * @param forceProposals whether room proposals are forced visible in the panel
     * @param notice notice to attach to the room availability panel, may be empty
     * @throws ServletException when forwarding to the view fails
     * @throws IOException when the response cannot be written
     */
    private void showPage(HttpServletRequest request, HttpServletResponse response,
                          Map<String, String> errors, Map<String, String> form,
                          boolean forceProposals, String notice)
            throws ServletException, IOException
    {
        UUID sessionId;
        try
        {
            sessionId = UUID.fromString(Web.param(request, "sessionId"));
        }
        catch (IllegalArgumentException exception)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("results.entry.invalidSession"));
            return;
        }
        ExamSession session = examSessionService.findById(sessionId).orElse(null);
        if (session == null)
        {
            response.sendError(HttpServletResponse.SC_NOT_FOUND,
                    Messages.get("results.entry.unknownSession"));
            return;
        }
        Assessment assessment = assessmentService.list().stream()
                .filter(a -> a.id().equals(session.assessmentId())).findFirst().orElse(null);
        String roomLabel = roomService.findById(session.roomId())
                .map(room -> room.code() + " - " + room.name() + " (" + room.capacity() + ")")
                .orElse(Messages.get("examSessions.unknownRoom"));
        java.util.Set<Long> candidateIds = new java.util.HashSet<>(eligibleIds(session));
        candidateIds.addAll(session.candidatePersonIds());
        List<Option> candidates = candidateIds.stream()
                .sorted(Comparator.comparing((Long id) -> groupLabel(id))
                        .thenComparing(this::personName))
                .map(id -> Option.of(String.valueOf(id),
                        groupLabel(id).isBlank() ? personName(id)
                                : personName(id) + " - " + groupLabel(id),
                        session.candidatePersonIds().contains(id)))
                .toList();
        List<InvigilatorChoice> invigilators = InvigilatorAvailabilityPresentation.choices(
                bookingService, roomService, examSessionService, assessmentService,
                peopleService.listTeachers().stream()
                        .map(TeacherProfile::personId).toList(),
                this::personName,
                Set.copyOf(session.invigilatorPersonIds()),
                session.roomId(), session.startsAt(), session.endsAt(), session.id());
        List<Option> rooms = roomScope(request, session.assessmentId(),
                session.roomId().toString()).rooms().stream()
                .filter(room -> room.active())
                .map(room -> Option.of(room.id().toString(),
                        room.code() + " - " + room.name() + " (" + room.capacity() + ")",
                        room.id().equals(session.roomId())))
                .toList();
        String startsInput = form != null && !form.getOrDefault("startsAt", "").isBlank()
                ? form.get("startsAt") : Web.localInput(session.startsAt());
        String endsInput = form != null && !form.getOrDefault("endsAt", "").isBlank()
                ? form.get("endsAt") : Web.localInput(session.endsAt());
        String selectedRoom = form != null && !form.getOrDefault("roomId", "").isBlank()
                ? form.get("roomId") : session.roomId().toString();
        RoomAvailabilityPanel panel = roomAvailabilityPanel(request, session, startsInput,
                endsInput, selectedRoom, forceProposals, notice);
        SessionDetailView view = new SessionDetailView(sessionId.toString(),
                session.assessmentId().toString(),
                assessment == null ? Messages.get("assessments.unknown") : assessment.title(),
                courseLabel(assessment), roomLabel, Web.moment(session.startsAt()),
                Web.moment(session.endsAt()), startsInput,
                endsInput, selectedRoom,
                session.isCancelled(),
                session.isCancelled() ? Messages.get("examSessions.cancelledBy",
                        session.cancelledBy(), Web.moment(session.cancelledAt())) : "",
                candidates, invigilators, rooms,
                Web.canWrite(request, authorizationService, RoleCatalog.ASSESSMENT_WRITE),
                errors, panel);
        String section = Web.param(request, "section");
        if (section == null || !java.util.Set.of("hub", "summary", "candidates",
                "places", "invigilators", "presences", "results",
                "reschedule").contains(section))
        {
            section = "hub";
        }
        java.util.List<String> presenceRows = java.util.List.of();
        String presenceCounters = "";
        boolean presenceFinal = session.endsAt().isBefore(
                java.time.OffsetDateTime.now(Web.INSTITUTION_ZONE));
        if (attendanceService != null)
        {
            var counters = attendanceService.counters(sessionId);
            presenceCounters = counters.expected() + " attendus, "
                    + counters.present() + " présents, " + counters.late()
                    + " retards, " + counters.absent() + " absents, "
                    + counters.notCalled() + " pas encore appelés, "
                    + counters.copies() + " copies à ramasser";
            var records = attendanceService.recordsByPerson(sessionId);
            var seats = examSessionService.seatingList(sessionId).stream()
                    .collect(java.util.stream.Collectors.toMap(
                            seat -> seat.personId(), seat -> seat.seatNumber(),
                            (first, second) -> first));
            String query = Web.param(request, "q");
            String status = Web.param(request, "status");
            presenceRows = session.candidatePersonIds().stream()
                    .map(id -> {
                        var record = records.get(id);
                        String state = record == null ? "Pas encore appelé"
                                : record.status().name();
                        String arrival = record == null ? ""
                                : Web.moment(record.markedAt());
                        return personName(id) + " - " + state
                                + (arrival.isBlank() ? "" : " - " + arrival)
                                + (seats.containsKey(id)
                                        ? " - place " + seats.get(id) : "");
                    })
                    .filter(row -> query == null || query.isBlank()
                            || row.toLowerCase().contains(query.toLowerCase()))
                    .filter(row -> status == null || status.isBlank()
                            || row.contains(status))
                    .toList();
            try
            {
                presenceFinal = presenceFinal
                        || attendanceService.state(sessionId).closedAt() != null;
            }
            catch (RuntimeException ignored)
            {
            }
        }
        view.withSection(section, presenceRows, presenceCounters, presenceFinal);
        Views.render(request, response, view);
    }

    /**
     * @brief Builds the room availability panel for the proposed times, or a waiting panel when the times are invalid or unparseable.
     * @param request current request, carrying user scope and room scope
     * @param session exam session being rescheduled
     * @param startsInput proposed start as local input text
     * @param endsInput proposed end as local input text
     * @param selectedRoom room id selected in the form
     * @param forceProposals whether room proposals are forced visible in the panel
     * @param notice notice to attach to the panel, may be empty
     * @return availability panel for the range, or a waiting panel
     */
    private RoomAvailabilityPanel roomAvailabilityPanel(HttpServletRequest request,
                                                        ExamSession session,
                                                        String startsInput,
                                                        String endsInput,
                                                        String selectedRoom,
                                                        boolean forceProposals,
                                                        String notice)
    {
        int candidateCount = session.candidatePersonIds().size();
        try
        {
            java.time.OffsetDateTime startsAt = Web.parseLocal(startsInput);
            java.time.OffsetDateTime endsAt = Web.parseLocal(endsInput);
            if (!startsAt.isBefore(endsAt))
            {
                return RoomAvailabilityPanel.waiting(true, candidateCount);
            }
            RoomHierarchyFilter.Scope scope = roomScope(request,
                    session.assessmentId(), session.roomId().toString());
            return RoomAvailabilityPresentation.panel(bookingService,
                    scope.rooms(), startsAt, endsAt, candidateCount,
                    session.id(), selectedRoom, session.invigilatorPersonIds(),
                    this::personName, forceProposals,
                    RoomHierarchyFilter.unitLabels(scope.rooms(),
                            unitHierarchyService), scope.linkedRoomIds())
                    .withScope(RoomHierarchyFilter.scopeNotice(scope),
                            "/app/exam-sessions/detail?sessionId=" + session.id()
                                    + "&roomsScope=linked",
                            "/app/exam-sessions/detail?sessionId=" + session.id(),
                            scope.onlyHierarchy(), !scope.anyLinked())
                    .withNotice(notice);
        }
        catch (RuntimeException exception)
        {
            return RoomAvailabilityPanel.waiting(true, candidateCount);
        }
    }

    /**
     * Rooms fetched for this exam: its hierarchy branch only, unless an
     * authorized account explicitly widened. The room already on the
     * session or the request stays visible.
     */
    private RoomHierarchyFilter.Scope roomScope(HttpServletRequest request,
                                                UUID assessmentId,
                                                String existingRoomId)
    {
        Assessment assessment = assessmentService.list().stream()
                .filter(item -> item.id().equals(assessmentId))
                .findFirst().orElse(null);
        List<AssessmentHierarchyService.Path> paths =
                assessment == null || hierarchyService == null ? List.of()
                        : hierarchyService.pathsForAssessment(assessment);
        SessionUser user = Web.currentUser(request);
        return RoomHierarchyFilter.visible(roomService.findAll(), paths,
                unitHierarchyService,
                user == null ? null : user.getScopeUnitId(),
                RoomHierarchyFilter.onlyHierarchyRequested(request),
                existingRoomId);
    }

    /**
     * @brief Throws when the room is outside the visible hierarchy scope for the given session.
     * @param request current request, carrying the user scope
     * @param session session whose assessment hierarchy defines the scope
     * @param roomId room to check against the scope
     * @throws IllegalArgumentException when the room is outside the visible scope
     */
    private void requireRoomInScope(HttpServletRequest request,
                                    ExamSession session, UUID roomId)
    {
        RoomHierarchyFilter.Scope scope = roomScope(request,
                session.assessmentId(), session.roomId().toString());
        if (!RoomHierarchyFilter.contains(scope, roomId.toString()))
        {
            throw new IllegalArgumentException(
                    Messages.get("roomAvailability.outsideHierarchy"));
        }
    }

    /**
     * @brief Throws when the room is outside the visible hierarchy scope for the given requested session.
     * @param request current request, carrying the user scope
     * @param pending requested session whose assessment hierarchy defines the scope
     * @param roomId room to check against the scope
     * @throws IllegalArgumentException when the room is outside the visible scope
     */
    private void requireRoomInScope(HttpServletRequest request,
                                    ExamSessionRequest pending, UUID roomId)
    {
        RoomHierarchyFilter.Scope scope = roomScope(request,
                pending.assessmentId(), pending.roomId().toString());
        if (!RoomHierarchyFilter.contains(scope, roomId.toString()))
        {
            throw new IllegalArgumentException(
                    Messages.get("roomAvailability.outsideHierarchy"));
        }
    }

    /**
     * @brief Collects the roomId, startsAt and endsAt values from the request into a form map.
     * @param request current request, carrying the reschedule fields
     * @return map with roomId, startsAt and endsAt from the request
     */
    private Map<String, String> rescheduleForm(HttpServletRequest request)
    {
        Map<String, String> form = new java.util.LinkedHashMap<>();
        form.put("roomId", Web.param(request, "roomId"));
        form.put("startsAt", Web.param(request, "startsAt"));
        form.put("endsAt", Web.param(request, "endsAt"));
        return form;
    }

    /**
     * @brief Returns a form error when the proposed start is not before the end or the times are unparseable, and an empty map when the range is valid.
     * @param form form map holding startsAt and endsAt values
     * @return map with a form error entry, or empty when the range is valid
     */
    private Map<String, String> rangeErrors(Map<String, String> form)
    {
        try
        {
            java.time.OffsetDateTime startsAt = Web.parseLocal(form.get("startsAt"));
            java.time.OffsetDateTime endsAt = Web.parseLocal(form.get("endsAt"));
            if (!startsAt.isBefore(endsAt))
            {
                return Map.of("form", Messages.get("examSessions.endAfterStart"));
            }
            return Map.of();
        }
        catch (RuntimeException exception)
        {
            return Map.of("form", Messages.get("examSessions.startRequired"));
        }
    }

    /** A proposal click fills room, date and times, it saves nothing. */
    private Map<String, String> proposalForm(String action, HttpServletRequest request)
    {
        Map<String, String> form = rescheduleForm(request);
        String[] parts = action.substring(action.indexOf(':') + 1).split("\\|", -1);
        if (parts.length == 3)
        {
            form.put("roomId", parts[0]);
            form.put("startsAt", parts[1]);
            form.put("endsAt", parts[2]);
        }
        return form;
    }

    /**
     * @brief Returns the exam session with the given id.
     * @param sessionId id of the session to load
     * @return the found session
     * @throws IllegalArgumentException when no session has this id
     */
    private ExamSession requireSession(UUID sessionId)
    {
        return examSessionService.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("unknown session"));
    }

    /**
     * @brief Computes the eligible student ids for the session assessment from all students.
     * @param session session whose assessment determines eligibility
     * @return eligible student person ids
     */
    private Set<Long> eligibleIds(ExamSession session)
    {
        List<Long> studentIds = peopleService.listStudents().stream()
                .map(StudentProfile::personId).toList();
        return Set.copyOf(eligibilityService.eligibleStudents(session.assessmentId(), studentIds));
    }

    /**
     * @brief Parses the distinct long ids from a checked multi-value request parameter.
     * @param request request holding the checked values
     * @param name parameter name to parse, such as candidateId or invigilatorId
     * @return distinct parsed ids, empty when the parameter is absent
     */
    private List<Long> checked(HttpServletRequest request, String name)
    {
        String[] values = request.getParameterValues(name);
        if (values == null)
        {
            return List.of();
        }
        return Arrays.stream(values).map(Long::parseLong).distinct().toList();
    }

    /**
     * @brief Returns the code and title label of the assessment course, or empty when the assessment or course is unavailable.
     * @param assessment assessment whose course is labelled, may be null
     * @return course label, or empty string
     */
    private String courseLabel(Assessment assessment)
    {
        if (assessment == null || courseService == null)
        {
            return "";
        }
        return courseService.list().stream()
                .filter(course -> course.id().equals(assessment.courseId()))
                .map(course -> course.code() + " - " + course.title())
                .findFirst().orElse("");
    }

    /**
     * @brief Returns the code and name label of the student first group enrollment, or empty when unavailable.
     * @param personId student person id to look up
     * @return group label, or empty string
     */
    private String groupLabel(long personId)
    {
        if (groupEnrollmentService == null || studentGroupService == null)
        {
            return "";
        }
        return groupEnrollmentService.listByStudent(personId).stream().findFirst()
                .flatMap(enrollment -> studentGroupService.findById(enrollment.groupId()))
                .map(group -> group.code() + " - " + group.name()).orElse("");
    }

    /**
     * @brief Returns the person full name, or a localized candidate placeholder when the person is missing or the name is blank.
     * @param personId person id to look up
     * @return trimmed full name, or the candidate placeholder
     */
    private String personName(long personId)
    {
        return peopleService.findById(personId)
                .map(person -> (person.firstName() + " " + person.lastName()).trim())
                .filter(name -> !name.isBlank())
                .orElse(Messages.get("seating.candidate", personId));
    }
}
