package com.dess.platform.web;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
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

import com.dess.assessment.application.AssessmentHierarchyService;
import com.dess.assessment.application.AssessmentService;
import com.dess.institution.application.HierarchyService;
import com.dess.assessment.application.EligibilityService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.ExamSessionConflictException;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.StudentProfile;
import com.dess.people.domain.TeacherProfile;
import com.dess.platform.web.view.InvigilatorChoice;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.RoomAvailabilityPanel;
import com.dess.platform.web.view.ScheduleWizardView;
import com.dess.platform.web.view.Views;
import com.dess.academic.application.CourseService;
import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.StudentGroupService;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.application.BookingConflictMessage;
import com.dess.scheduling.application.RoomCapacityExceededException;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Booking;
import com.dess.scheduling.domain.BookingStatus;
import com.dess.scheduling.domain.ResourceRef;
import com.dess.scheduling.domain.Room;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.web.SessionUser;
import com.dess.shared.i18n.Messages;

/**
 * @brief Step-by-step exam session scheduling wizard.
 *
 * <p>Seven steps, no id to paste: exam, session type, candidates, room
 * and time once the exact candidate count is known, seats, invigilators
 * ranked for that room and time, then summary and review. The draft lives in the HTTP session and is
 * cleared on creation or cancellation. No summary block repeats on each
 * step; the full recap appears only at review.</p>
 */
@WebServlet("/app/exam-sessions/schedule")
public class ScheduleWizardServlet extends HttpServlet
{
    static final String DRAFT_ATTRIBUTE = "dess.scheduleDraft";

    @Inject
    private AssessmentService assessmentService;

    @Inject
    private CourseService courseService;

    @Inject
    private RoomService roomService;

    @Inject
    private PeopleService peopleService;

    @Inject
    private ExamSessionService examSessionService;

    @jakarta.inject.Inject
    private com.dess.assessment.application.AttendanceService attendanceService;

    @Inject
    private BookingService bookingService;

    @Inject
    private EligibilityService eligibilityService;

    @Inject
    private GroupEnrollmentService groupEnrollmentService;

    @Inject
    private StudentGroupService studentGroupService;

    @Inject
    private AuthorizationService authorizationService;

    @Inject
    private AssessmentHierarchyService hierarchyService;

    @Inject
    private HierarchyService unitHierarchyService;

    @Inject
    private com.dess.assessment.application.impl.RetakeSessionValidator
            retakeValidator;

    /**
     * @brief Renders the wizard step for the current draft, applying any course or assessment
     *        preselection from the request parameters and re-rendering step 1 with errors when
     *        the preselection is refused.
     * @param request current HTTP request
     * @param response HTTP response to write to
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.ASSESSMENT_WRITE))
        {
            return;
        }

        ScheduleDraft draft = draft(request);
        String assessmentId = Web.param(request, "assessmentId");
        String courseId = Web.param(request, "courseId");
        if (!Web.param(request, "sessionKind").isBlank()) { draft.setSessionKind(Web.param(request, "sessionKind")); }
        if (!assessmentId.isBlank())
        {
            Map<String, String> errors = Web.errors();
            Assessment assessment = activeAssessments().stream()
                    .filter(item -> item.id().toString().equals(assessmentId))
                    .findFirst().orElse(null);
            String derivedCourse = assessment == null ? ""
                    : assessment.courseId().toString();
            boolean accepted = assessment != null
                    && (courseId.isBlank() || courseId.equals(derivedCourse))
                    && draft.setCourseAssessment(derivedCourse, assessmentId,
                            courseIds(), assessmentCourseIds(), errors);
            if (accepted)
            {
                render(request, response, 2, Web.form(), Map.of());
            }
            else
            {
                if (errors.isEmpty())
                {
                    errors.put("assessmentId",
                            "Choisissez un examen rattaché au cours sélectionné.");
                }
                render(request, response, 1,
                        Map.of("courseId", courseId,
                                "assessmentId", assessmentId), errors);
            }
            return;
        }
        if (!courseId.isBlank())
        {
            render(request, response, 1, Map.of("courseId", courseId),
                    Map.of());
            return;
        }
        render(request, response, step(request, draft), Web.form(), Map.of());
    }

    /**
     * @brief Dispatches the posted wizard action, saves the current step into the session
     *        draft, and renders the target step, the redirect after creation or cancellation,
     *        or a bad request for an unknown action.
     * @param request current HTTP request
     * @param response HTTP response to write to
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

        ScheduleDraft draft = draft(request);
        String action = Web.param(request, "action");
        Map<String, String> form = Web.form(request, "courseId", "assessmentId", "sessionKind", "roomId",
                "startsAt", "endsAt", "endManual");
        Map<String, String> errors = Web.errors();
        if (!Web.param(request, "sessionKind").isBlank()) { draft.setSessionKind(Web.param(request, "sessionKind")); }

        String verb = action == null ? "" : action.split(":", 2)[0];
        switch (verb)
        {
            case "next1" ->
            {
                if (draft.setCourseAssessment(form.get("courseId"),
                        form.get("assessmentId"), courseIds(),
                        assessmentCourseIds(), errors))
                {
                    render(request, response, 2, Web.form(), Map.of());
                }
                else
                {
                    render(request, response, 1, form, errors);
                }
            }
            case "next2" ->
            {
                // Type step: the exam is known first, then the retake
                // gate checks the finished normal session and its grades.
                if (!draft.hasAssessment())
                {
                    render(request, response, 1, Web.form(), Map.of());
                }
                else if (validateSessionKind(draft, form, errors))
                {
                    render(request, response, 3, Web.form(), Map.of());
                }
                else
                {
                    render(request, response, 2, form, errors);
                }
            }
            case "next3" ->
            {
                int missing = firstMissingStep(draft);
                if (missing < 3)
                {
                    render(request, response, missing, Web.form(), Map.of());
                }
                else if (draft.setCandidates(checked(request, "candidateId"),
                        eligibleIds(draft), errors))
                {
                    render(request, response, 4, Web.form(), Map.of());
                }
                else
                {
                    render(request, response, 3, form, errors);
                }
            }
            case "next4" ->
            {
                int missing = firstMissingStep(draft);
                if (missing < 4)
                {
                    render(request, response, missing, Web.form(), Map.of());
                }
                else if (draft.setSlot(form.get("roomId"), form.get("startsAt"),
                        form.get("endsAt"), roomIds(request, draft), errors,
                        endManual(draft, form))
                        && roomFreeForSlot(draft, errors)
                        && capacityFits(draft, errors))
                {
                    render(request, response, 5, Web.form(), Map.of());
                }
                else
                {
                    draft.rememberSlotCriteria(form.get("roomId"),
                            form.get("startsAt"), form.get("endsAt"),
                            endManual(draft, form));
                    draft.markSlotUnconfirmed();
                    render(request, response, 4, form, errors);
                }
            }
            case "next5" ->
            {
                int missing = firstMissingStep(draft);
                if (missing < 5)
                {
                    render(request, response, missing, Web.form(), Map.of());
                }
                else if (draft.setPlacement(PlacementForm.parse(request,
                        draft.getCandidateIds(), occupiedSeatNumbers(draft)),
                        occupiedSeatNumbers(draft), errors))
                {
                    render(request, response, 6, Web.form(), Map.of());
                }
                else
                {
                    render(request, response, 5, form, errors);
                }
            }
            case "next6" ->
            {
                int missing = firstMissingStep(draft);
                if (missing < 6)
                {
                    render(request, response, missing, Web.form(), Map.of());
                }
                else if (draft.setInvigilators(checked(request, "invigilatorId"),
                        teacherIds(), errors)
                        && invigilatorsFree(draft, errors))
                {
                    render(request, response, 7, Web.form(), Map.of());
                }
                else
                {
                    render(request, response, 6, form, errors);
                }
            }
            case "checkRooms", "proposeSlots" ->
            {
                int missing = firstMissingStep(draft);
                if (missing < 4)
                {
                    render(request, response, missing, Web.form(), Map.of());
                }
                else
                {
                    draft.rememberSlotCriteria(form.get("roomId"),
                            form.get("startsAt"), form.get("endsAt"),
                            endManual(draft, form));
                    validateRange(form, errors);
                    render(request, response, 4, form, errors,
                            "proposeSlots".equals(verb), "");
                }
            }
            case "applyProposal" ->
            {
                int missing = firstMissingStep(draft);
                if (missing < 4)
                {
                    render(request, response, missing, Web.form(), Map.of());
                }
                else
                {
                    Map<String, String> filled = proposalForm(request, draft, action, form);
                    // An applied proposal is a chosen slot: its start
                    // and end are kept exactly, duration included.
                    draft.rememberSlotCriteria(filled.get("roomId"),
                            filled.get("startsAt"), filled.get("endsAt"),
                            true);
                    filled.put("endManual", "1");
                    render(request, response, 4, filled, Map.of(), false,
                            Messages.get("roomAvailability.applied"));
                }
            }
            case "back2", "back3", "back4", "back5", "back6", "back7" ->
            {
                int current = Integer.parseInt(verb.substring(4));
                if (saveCurrentStep(request, draft, current, form, errors))
                {
                    render(request, response, current - 1, Web.form(), Map.of());
                }
                else
                {
                    render(request, response, current, form, errors);
                }
            }
            case "goto" ->
            {
                int current = currentStep(request);
                int target = gotoTarget(action);
                if (saveCurrentStep(request, draft, current, form, errors))
                {
                    int reachable = Math.min(target,
                            highestAccessibleStep(draft));
                    render(request, response, Math.max(1, reachable),
                            Web.form(), Map.of());
                }
                else
                {
                    render(request, response, current, form, errors);
                }
            }
            case "back" -> render(request, response,
                    Math.max(1, step(request, draft) - 1), Web.form(), Map.of());
            case "create" -> create(request, response, draft);
            case "cancel" ->
            {
                request.getSession().removeAttribute(DRAFT_ATTRIBUTE);
                Web.redirect(request, response, "/app/exam-sessions");
            }
            default -> response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    "Unknown action.");
        }
    }

    /**
     * Saves the visible step choices into the draft before any backward or
     * step navigation, so nothing typed is lost by moving around.
     */
    private boolean saveCurrentStep(HttpServletRequest request, ScheduleDraft draft,
                                    int current, Map<String, String> form,
                                    Map<String, String> errors)
    {
        return switch (current)
        {
            case 1 -> (blank(form.get("courseId"))
                    && blank(form.get("assessmentId")) && draft.hasAssessment())
                    || draft.setCourseAssessment(form.get("courseId"),
                            form.get("assessmentId"), courseIds(),
                            assessmentCourseIds(), errors);
            case 2 -> !draft.hasAssessment()
                    || validateSessionKind(draft, form, errors);
            case 3 -> !draft.hasSessionKindChoice()
                    || draft.setCandidates(checked(request, "candidateId"),
                            eligibleIds(draft), errors);
            case 4 ->
            {
                draft.rememberSlotCriteria(form.get("roomId"),
                        form.get("startsAt"), form.get("endsAt"),
                        endManual(draft, form));
                yield true;
            }
            case 5 -> !draft.hasSlot() || draft.setPlacement(
                    PlacementForm.parse(request, draft.getCandidateIds(),
                            occupiedSeatNumbers(draft)),
                    occupiedSeatNumbers(draft), errors);
            case 6 -> !draft.hasPlacementChoice()
                    || draft.setInvigilators(checked(request, "invigilatorId"),
                            teacherIds(), errors);
            default -> true;
        };
    }

    /**
     * Type step gate. Normal always passes. Retake passes only when the
     * normal session of the same exam is finished and every grade is in.
     */
    private boolean validateSessionKind(ScheduleDraft draft,
                                        Map<String, String> form,
                                        Map<String, String> errors)
    {
        String kind = form.get("sessionKind");
        if ("RETAKE".equals(kind) && retakeValidator != null)
        {
            try
            {
                retakeValidator.validateGate(
                        UUID.fromString(draft.getAssessmentId()),
                        OffsetDateTime.now(java.time.ZoneOffset.UTC));
            }
            catch (IllegalArgumentException exception)
            {
                errors.put("form", exception.getMessage());
                draft.setSessionKind(kind);
                return false;
            }
        }
        draft.chooseSessionKind(kind);
        return true;
    }

    /**
     * @brief Reads and clamps the currentStep request parameter to the wizard range 1 to 7,
     *        defaulting to step 1 when it is not a number.
     * @param request current HTTP request
     * @return the clamped current step, between 1 and 7
     */
    private static int currentStep(HttpServletRequest request)
    {
        try
        {
            int step = Integer.parseInt(Web.param(request, "currentStep"));
            return Math.min(7, Math.max(1, step));
        }
        catch (NumberFormatException exception)
        {
            return 1;
        }
    }

    /**
     * @brief Parses the target step encoded after the colon in a goto action and clamps it to 1
     *        to 7, defaulting to step 1 on failure.
     * @param action submitted action string containing the goto target
     * @return the clamped target step, between 1 and 7
     */
    private static int gotoTarget(String action)
    {
        try
        {
            int step = Integer.parseInt(action.substring(action.indexOf(':') + 1));
            return Math.min(7, Math.max(1, step));
        }
        catch (RuntimeException exception)
        {
            return 1;
        }
    }

    /**
     * @brief Creates the exam session from the completed draft and redirects with a success
     *        flash to the sessions list, or re-renders the step where the failure must be fixed
     *        when creation is refused.
     * @param request current HTTP request
     * @param response HTTP response to write to
     * @param draft completed wizard draft held in the session
     */
    private void create(HttpServletRequest request, HttpServletResponse response,
                        ScheduleDraft draft)
            throws ServletException, IOException
    {
        int missing = firstMissingStep(draft);
        if (missing < 6)
        {
            render(request, response, missing, Web.form(), Map.of());
            return;
        }

        try
        {
            var placement = new PlacementForm.Proposal(
                    com.dess.assessment.domain.PlacementMode.valueOf(
                            draft.getPlacementMode()),
                    draft.getPlacementSeats(), draft.getBlockedSeats());
            var created = examSessionService.createWithCandidates(
                    UUID.fromString(draft.getAssessmentId()),
                    UUID.fromString(draft.getRoomId()),
                    Web.parseLocal(draft.getStartsAt()),
                    Web.parseLocal(draft.getEndsAt()),
                    draft.getCandidateIds(),
                    draft.getInvigilatorIds(),
                    Web.currentUser(request).getUsername(),
                    draft.getClientRequestId(),
                    com.dess.assessment.domain.ExamSessionKind.valueOf(
                            draft.getSessionKind()));
            if (attendanceService != null)
            {
                attendanceService.setPlacementMode(created.id(),
                        placement.mode(),
                        Web.currentUser(request).getUsername());
            }
            if (placement.mode()
                    == com.dess.assessment.domain.PlacementMode.ASSIGNED)
            {
                placement.seats().forEach((personId, seat) ->
                        examSessionService.assignSeat(created.id(), personId,
                                seat));
            }

            String scheduled = Messages.get("scheduleWizard.created",
                    assessmentLabel(draft), slot(draft.getStartsAt()));
            request.getSession().removeAttribute(DRAFT_ATTRIBUTE);
            Web.flash(request, "success", scheduled);
            Web.redirect(request, response, "/app/exam-sessions/sessions");
        }
        catch (ExamSessionConflictException exception)
        {
            // No temporary hold exists. A room conflict returns to step 3
            // with every criterion kept and alternative slots; an
            // invigilator who became blocked returns to step 4.
            Map<String, String> check = Web.errors();
            if (!invigilatorsFree(draft, check))
            {
                render(request, response, 6, Web.form(),
                        Map.of("form", ErrorMessages.of(exception)), false,
                        Messages.get("scheduleWizard.finalInvigilatorConflictKept"));
            }
            else
            {
                draft.markSlotUnconfirmed();
                render(request, response, 4, Web.form(),
                        Map.of("form", ErrorMessages.of(exception)), true,
                        Messages.get("scheduleWizard.finalConflictKept"));
            }
        }
        catch (RoomCapacityExceededException exception)
        {
            draft.markSlotUnconfirmed();
            render(request, response, 4, Web.form(),
                    Map.of("form", ErrorMessages.of(exception)), true,
                    Messages.get("scheduleWizard.finalConflictKept"));
        }
        catch (IllegalArgumentException exception)
        {
            int errorStep = createErrorStep(exception);
            if (errorStep == 4)
            {
                draft.markSlotUnconfirmed();
            }
            render(request, response, errorStep, Web.form(),
                    Map.of("form", ErrorMessages.of(exception)),
                    errorStep == 4, errorStep == 4
                            ? Messages.get("scheduleWizard.finalConflictKept")
                            : errorStep == 6
                                    ? Messages.get(
                                            "scheduleWizard.finalInvigilatorConflictKept")
                                    : "");
        }
    }

    /**
     * @brief Renders a wizard step without forced room proposals or a notice by delegating to
     *        the full render method.
     * @param request current HTTP request
     * @param response HTTP response to write to
     * @param step wizard step to render
     * @param form form values to show again
     * @param errors validation errors to show
     */
    private void render(HttpServletRequest request, HttpServletResponse response, int step,
                        Map<String, String> form, Map<String, String> errors)
            throws ServletException, IOException
    {
        render(request, response, step, form, errors, false, "");
    }

    /**
     * @brief Builds the wizard view for the step, filling effective form values from the draft,
     *        and renders it through Views.
     * @param request current HTTP request
     * @param response HTTP response to write to
     * @param step wizard step to render
     * @param form form values to show again
     * @param errors validation errors to show
     * @param forceProposals whether alternative room proposals must be shown
     * @param notice notice text to show on the room panel
     */
    private void render(HttpServletRequest request, HttpServletResponse response, int step,
                        Map<String, String> form, Map<String, String> errors,
                        boolean forceProposals, String notice)
            throws ServletException, IOException
    {
        ScheduleDraft draft = draft(request);
        if (step == 4)
        {
            // Initial setting only: while the user has not changed the
            // end, it equals start plus the official exam duration.
            // This also repairs an older remembered draft, for example
            // 09:00 to 11:00 kept for a 60 minute exam.
            draft.applyInitialDuration(durationMinutes(draft));
        }
        Map<String, String> effectiveForm = new LinkedHashMap<>(form);
        effectiveForm.putIfAbsent("sessionKind", draft.getSessionKind());
        if (step == 1)
        {
            effectiveForm.putIfAbsent("courseId",
                    draft.getCourseId() == null ? "" : draft.getCourseId());
            effectiveForm.putIfAbsent("assessmentId",
                    draft.getAssessmentId() == null
                            ? "" : draft.getAssessmentId());
        }
        if (step == 4 && !blank(effectiveForm.get("endsAt"))
                && draft.getEndsAt() != null
                && !draft.isEndManuallyChanged())
        {
            effectiveForm.put("endsAt", draft.getEndsAt());
        }
        if (step == 4)
        {
            effectiveForm.put("endManual",
                    draft.isEndManuallyChanged() ? "1" : "0");
        }
        if (step == 4 && blank(effectiveForm.get("startsAt"))
                && draft.getStartsAt() != null)
        {
            if (draft.getRoomId() != null)
            {
                effectiveForm.put("roomId", draft.getRoomId());
            }
            effectiveForm.put("startsAt", draft.getStartsAt());
            if (draft.getEndsAt() != null)
            {
                effectiveForm.put("endsAt", draft.getEndsAt());
            }
        }
        if (step == 4 && blank(effectiveForm.get("roomId"))
                && draft.getRoomId() != null)
        {
            effectiveForm.put("roomId", draft.getRoomId());
        }
        form = effectiveForm;
        String effectiveRoomId = step == 4 && !blank(form.get("roomId"))
                ? form.get("roomId") : draft.getRoomId();
        String effectiveStarts = step == 4 && !blank(form.get("startsAt"))
                ? form.get("startsAt") : draft.getStartsAt();
        String effectiveEnds = step == 4 && !blank(form.get("endsAt"))
                ? form.get("endsAt") : draft.getEndsAt();
        Room room = null;
        int used = 0;
        try
        {
            room = effectiveRoomId == null ? null
                    : roomService.findById(UUID.fromString(effectiveRoomId)).orElse(null);
            used = room == null || bookingService == null
                    || blank(effectiveStarts) || blank(effectiveEnds) ? 0
                    : bookingService.examRoomUsedCapacity(room.id(),
                            Web.parseLocal(effectiveStarts),
                            Web.parseLocal(effectiveEnds), null);
        }
        catch (RuntimeException exception)
        {
            room = null;
            used = 0;
        }
        ScheduleWizardView view = new ScheduleWizardView(step, title(step),
                options(request, draft, step), form, errors,
                review(request, draft, step, room, used),
                selectedAssessmentLabel(draft),
                room == null ? "" : room.code() + " - " + room.name()
                        + " (" + room.capacity() + ")",
                room == null ? 0 : room.capacity(), used,
                durationMinutes(draft), durationWarning(draft, step, form),
                roomAvailabilityPanel(request, draft, step, form, forceProposals, notice),
                invigilatorChoices(draft, step),
                contextLine(draft, step, room));
        if (step == 5)
        {
            view.withPlacementCandidates(draft.getCandidateIds().stream()
                    .map(id -> new com.dess.platform.web.view.PersonChoice(id,
                            personName(id), "", true))
                    .toList());
            int capacity = room == null ? 0 : room.capacity();
            int occupied = occupiedSeatNumbers(draft).size();
            view.withPlacement(occupiedSeatLabels(draft),
                    draft.getPlacementMode(),
                    draft.getBlockedSeats().stream().map(String::valueOf)
                            .collect(java.util.stream.Collectors.joining(", ")),
                    draft.getPlacementSeats(),
                    Math.max(0, capacity - occupied
                            - draft.getCandidateIds().size()));
        }

        if (step == 1)
        {
            view.withCourseExamSelection(courseOptions(form.get("courseId")),
                    examOptions(), selectedCourseLabel(form.get("courseId")),
                    selectedExamOptionLabel(form.get("assessmentId")));
        }
        Views.render(request, response, view);
    }

    /**
     * @brief Builds the room availability panel for step 4 from the scoped rooms and the exact
     *        candidate count, or a waiting panel when the step or the time range is not usable.
     * @param request current HTTP request
     * @param draft wizard draft held in the session
     * @param step current wizard step
     * @param form submitted room and time values
     * @param forceProposals whether alternative room proposals must be shown
     * @param notice extra notice text for the panel
     * @return the availability panel to display, or a waiting panel
     */
    private RoomAvailabilityPanel roomAvailabilityPanel(HttpServletRequest request,
                                                        ScheduleDraft draft, int step,
                                                        Map<String, String> form,
                                                        boolean forceProposals,
                                                        String notice)
    {
        // Candidates are step 2, so by the room step the exact count is
        // always known, zero included.
        Integer candidateCount = draft.getCandidateIds().size();
        if (step != 4)
        {
            return RoomAvailabilityPanel.waiting(draft.hasCandidatesChoice(),
                    candidateCount);
        }
        try
        {
            OffsetDateTime startsAt = Web.parseLocal(form.getOrDefault("startsAt", ""));
            OffsetDateTime endsAt = Web.parseLocal(form.getOrDefault("endsAt", ""));
            if (!startsAt.isBefore(endsAt))
            {
                return RoomAvailabilityPanel.waiting(true, candidateCount);
            }
            String selectedRoom = blank(form.get("roomId"))
                    ? draft.getRoomId() : form.get("roomId");
            RoomHierarchyFilter.Scope scope = roomScope(request, draft);
            RoomAvailabilityPanel panel = RoomAvailabilityPresentation.panel(
                    bookingService, scope.rooms(), startsAt, endsAt,
                    candidateCount, null, selectedRoom,
                    draft.getInvigilatorIds(), this::personName, forceProposals,
                    RoomHierarchyFilter.unitLabels(scope.rooms(),
                            unitHierarchyService), scope.linkedRoomIds())
                    .withScope(RoomHierarchyFilter.scopeNotice(scope),
                            "/app/exam-sessions/schedule?step=4&roomsScope=linked",
                            "/app/exam-sessions/schedule?step=4",
                            scope.onlyHierarchy(), !scope.anyLinked());
            String fullNotice = notice == null ? "" : notice;
            if (panel.isProposalsShown())
            {
                String note = Messages.get("scheduleWizard.proposalsRoomCapacityNote");
                fullNotice = fullNotice.isBlank() ? note : fullNotice + " " + note;
            }
            if (!blank(selectedRoom))
            {
                for (RoomAvailabilityPanel.RoomChoice choice : panel.getRooms())
                {
                    if (choice.getRoomId().equals(selectedRoom)
                            && !choice.isSelectable())
                    {
                        String invalid = Messages.get(
                                "roomAvailability.roomNoLongerFits",
                                choice.getCode() + " - " + choice.getName(),
                                choice.getReason());
                        fullNotice = fullNotice.isBlank() ? invalid
                                : fullNotice + " " + invalid;
                    }
                }
            }
            return panel.withNotice(fullNotice);
        }
        catch (RuntimeException exception)
        {
            return RoomAvailabilityPanel.waiting(true, candidateCount);
        }
    }

    /**
     * @brief Adds a start-required or end-after-start error to the map when the submitted time
     *        range is missing, unparseable, or inverted.
     * @param form submitted form values containing startsAt and endsAt
     * @param errors error map to fill
     */
    private void validateRange(Map<String, String> form, Map<String, String> errors)
    {
        try
        {
            OffsetDateTime startsAt = Web.parseLocal(form.getOrDefault("startsAt", ""));
            OffsetDateTime endsAt = Web.parseLocal(form.getOrDefault("endsAt", ""));
            if (!startsAt.isBefore(endsAt))
            {
                errors.put("endsAt", Messages.get("examSessions.endAfterStart"));
            }
        }
        catch (RuntimeException exception)
        {
            errors.put("startsAt", Messages.get("examSessions.startRequired"));
        }
    }

    /** A proposal click fills room, date and times, it saves nothing. */
    private Map<String, String> proposalForm(HttpServletRequest request,
                                             ScheduleDraft draft, String action,
                                             Map<String, String> form)
    {
        Map<String, String> filled = new LinkedHashMap<>(form);
        String[] parts = action.substring(action.indexOf(':') + 1).split("\\|", -1);
        if (parts.length == 3 && roomIds(request, draft).contains(parts[0]))
        {
            filled.put("roomId", parts[0]);
            filled.put("startsAt", parts[1]);
            filled.put("endsAt", parts[2]);
        }
        return filled;
    }

    /**
     * @brief Returns whether the value is null or blank.
     * @param value value to test
     * @return true when the value is null or blank
     */
    private static boolean blank(String value)
    {
        return value == null || value.isBlank();
    }

    /**
     * @brief Returns the candidate options for step 3 and no options for every other step.
     * @param request current HTTP request
     * @param draft wizard draft held in the session
     * @param step current wizard step
     * @return the options for the step
     */
    private List<Option> options(HttpServletRequest request, ScheduleDraft draft, int step)
    {
        return switch (step)
        {
            case 3 -> candidateOptions(draft);
            default -> List.of();
        };
    }

    /**
     * @brief Returns the label of the draft assessment, or an empty string when no assessment
     *        is chosen yet.
     * @param draft wizard draft held in the session
     * @return the assessment label, or an empty string
     */
    private String selectedAssessmentLabel(ScheduleDraft draft)
    {
        return draft.hasAssessment() ? assessmentLabel(draft) : "";
    }

    /**
     * @brief Returns the label of the draft room, or an empty string when no room is chosen
     *        yet.
     * @param draft wizard draft held in the session
     * @return the room label, or an empty string
     */
    private String selectedRoomLabel(ScheduleDraft draft)
    {
        return draft.getRoomId() == null ? "" : roomLabel(draft);
    }

    /**
     * @brief Builds the candidate options for the eligible students, sorted by group and name
     *        and marked selected when already in the draft.
     * @param draft wizard draft held in the session
     * @return the selectable candidate options
     */
    private List<Option> candidateOptions(ScheduleDraft draft)
    {
        List<Long> studentIds = peopleService.listStudents().stream()
                .map(StudentProfile::personId)
                .toList();
        List<Long> eligible = draft.hasAssessment()
                ? List.copyOf(eligibleIds(draft))
                : List.of();

        return eligible.stream()
                .sorted(java.util.Comparator
                        .comparing((Long personId) -> groupLabel(personId))
                        .thenComparing(this::personName))
                .map(personId -> Option.of(String.valueOf(personId),
                        groupLabel(personId).isBlank() ? personName(personId)
                                : personName(personId) + " - " + groupLabel(personId),
                        draft.getCandidateIds().contains(personId)))
                .toList();
    }

    /**
     * @brief Returns the ranked invigilator choices for the draft room and slot at step 6, or
     *        an empty list outside that step or without a slot.
     * @param draft wizard draft held in the session
     * @param step current wizard step
     * @return the ranked invigilator choices, or an empty list
     */
    private List<InvigilatorChoice> invigilatorChoices(ScheduleDraft draft, int step)
    {
        if (step != 6 || !draft.hasSlot())
        {
            return List.of();
        }
        return InvigilatorAvailabilityPresentation.choices(bookingService, roomService,
                examSessionService, assessmentService,
                peopleService.listTeachers().stream()
                        .map(TeacherProfile::personId).toList(),
                this::personName,
                Set.copyOf(draft.getInvigilatorIds()),
                UUID.fromString(draft.getRoomId()),
                Web.parseLocal(draft.getStartsAt()),
                Web.parseLocal(draft.getEndsAt()),
                null);
    }

    /** One short line at step 6, not a repeated summary block. */
    private String contextLine(ScheduleDraft draft, int step, Room room)
    {
        if (step != 6 || room == null || draft.getStartsAt() == null
                || draft.getEndsAt() == null)
        {
            return "";
        }
        return Messages.get("scheduleWizard.contextLine",
                room.code() + " - " + room.name(),
                Web.readableLocal(draft.getStartsAt()),
                Web.readableLocal(draft.getEndsAt()),
                draft.getCandidateIds().size());
    }

    /** Full summary, shown only at step 7 review. */
    private List<String> review(HttpServletRequest request, ScheduleDraft draft,
                                int step, Room room, int used)
    {
        if (step != 7)
        {
            return List.of();
        }
        List<String> lines = new ArrayList<>();
        lines.add(Messages.get("scheduleWizard.assessmentLine", assessmentLabel(draft)));
        lines.add(Messages.get("scheduleWizard.kindLine",
                "RETAKE".equals(draft.getSessionKind())
                        ? Messages.get("scheduleWizard.kindRetake")
                        : Messages.get("scheduleWizard.kindNormal")));
        lines.add(Messages.get("scheduleWizard.candidatesCountLine",
                draft.getCandidateIds().size(), names(draft.getCandidateIds())));
        lines.add(Messages.get("scheduleWizard.invigilatorsLine",
                names(draft.getInvigilatorIds())));
        if (room != null && used > 0)
        {
            lines.add(Messages.get("scheduleWizard.roomSharedLine",
                    room.code() + " - " + room.name(),
                    Math.max(0, room.capacity() - used)));
        }
        else
        {
            lines.add(Messages.get("scheduleWizard.roomLine", roomLabel(draft)));
        }
        lines.add(Messages.get("scheduleWizard.startsLine",
                Web.readableLocal(draft.getStartsAt())));
        lines.add(Messages.get("scheduleWizard.endsLine",
                Web.readableLocal(draft.getEndsAt())));
        try
        {
            long minutes = Duration.between(LocalDateTime.parse(draft.getStartsAt()),
                    LocalDateTime.parse(draft.getEndsAt())).toMinutes();
            if (minutes > 0)
            {
                lines.add(Messages.get("scheduleWizard.sessionDurationLine", minutes));
            }
        }
        catch (RuntimeException exception)
        {
            // Review is only reached with a validated slot.
        }
        lines.add(Messages.get("scheduleWizard.placesLine",
                "FREE".equals(draft.getPlacementMode())
                        ? Messages.get("placement.free")
                        : draft.getPlacementSeats().size() + " / "
                                + draft.getCandidateIds().size()));
        Map<String, String> conflicts = Web.errors();
        boolean roomOk = roomFreeForSlot(draft, conflicts) && capacityFits(draft, conflicts);
        boolean invigilatorsOk = invigilatorsFree(draft, conflicts);
        lines.add(roomOk && invigilatorsOk
                ? Messages.get("scheduleWizard.noConflictLine")
                : Messages.get("scheduleWizard.conflictLine",
                        conflicts.getOrDefault("form", "")));
        int official = durationMinutes(draft);
        if (official > 0)
        {
            lines.add(Messages.get("scheduleWizard.officialDurationLine", official));
        }
        return lines;
    }

    /**
     * @brief Shows a draft time the way the other exam pages do, without the "T" of the
     *        ISO form the browser sends.
     */
    static String slot(String value)
    {
        try
        {
            return Web.readableLocal(value);
        }
        catch (RuntimeException exception)
        {
            return value == null ? "" : value;
        }
    }

    /**
     * @brief Returns the display label of the draft assessment, or a dash when no assessment is
     *        chosen.
     * @param draft wizard draft held in the session
     * @return the assessment label, or a dash
     */
    private String assessmentLabel(ScheduleDraft draft)
    {
        if (!draft.hasAssessment())
        {
            return "-";
        }

        UUID id = UUID.fromString(draft.getAssessmentId());
        return AssessmentPresentation.label(id,
                AssessmentPresentation.labels(assessmentService.list()));
    }

    /**
     * @brief Returns the display label of the draft room with its capacity, or a placeholder
     *        when no room is chosen or found.
     * @param draft wizard draft held in the session
     * @return the room label, or a placeholder
     */
    private String roomLabel(ScheduleDraft draft)
    {
        if (draft.getRoomId() == null)
        {
            return "-";
        }

        return roomService.findById(UUID.fromString(draft.getRoomId()))
                .map(room -> room.code() + " - " + room.name() + " (" + room.capacity() + ")")
                .orElse(Messages.get("examSessions.unknownRoom"));
    }

    /**
     * @brief Joins the names of the given people for display, or returns the localized none
     *        text for an empty list.
     * @param personIds person ids to name
     * @return the joined names, or the none text
     */
    private String names(List<Long> personIds)
    {
        if (personIds.isEmpty())
        {
            return Messages.get("scheduleWizard.none");
        }

        return personIds.stream()
                .map(this::personName)
                .collect(Collectors.joining(", "));
    }

    /**
     * @brief Returns the full name of a person, or a localized fallback carrying the person id
     *        when no name is stored.
     * @param personId person to name
     * @return the full name, or the fallback text
     */
    private String personName(long personId)
    {
        return peopleService.findById(personId)
                .map(person -> (person.firstName() + " " + person.lastName()).trim())
                .filter(name -> !name.isBlank())
                .orElse(Messages.get("seating.candidate", personId));
    }

    /**
     * @brief Returns the active non-retake assessments offered in the wizard.
     * @return the active non-retake assessments
     */
    private List<Assessment> activeAssessments()
    {
        return assessmentService.list().stream()
                .filter(Assessment::active)
                .filter(assessment -> !assessment.isRetake())
                .toList();
    }

    /**
     * @brief Returns the ids of the active non-retake assessments as strings.
     * @return the assessment ids as strings
     */
    private Set<String> assessmentIds()
    {
        return activeAssessments().stream()
                .map(assessment -> assessment.id().toString())
                .collect(Collectors.toSet());
    }

    /**
     * @brief Returns the distinct course ids that have at least one active non-retake
     *        assessment.
     * @return the course ids linked to an active non-retake assessment
     */
    private Set<String> courseIds()
    {
        return activeAssessments().stream()
                .map(assessment -> assessment.courseId().toString())
                .collect(Collectors.toSet());
    }

    /**
     * @brief Returns a map from each active non-retake assessment id to its course id.
     * @return the assessment to course mapping
     */
    private Map<String, String> assessmentCourseIds()
    {
        return activeAssessments().stream().collect(Collectors.toMap(
                assessment -> assessment.id().toString(),
                assessment -> assessment.courseId().toString(),
                (first, second) -> first));
    }

    /**
     * @brief Builds sorted course options limited to courses that have an active non-retake
     *        assessment, marking the selected course.
     * @param selectedCourseId course id to mark selected
     * @return the selectable course options
     */
    private List<Option> courseOptions(String selectedCourseId)
    {
        Set<String> withExams = courseIds();
        return courseService.list().stream()
                .filter(course -> withExams.contains(course.id().toString()))
                .sorted(java.util.Comparator.comparing(
                        course -> CatalogLabels.course(course),
                        String.CASE_INSENSITIVE_ORDER))
                .map(course -> Option.of(course.id().toString(),
                        CatalogLabels.course(course),
                        course.id().toString().equals(selectedCourseId)))
                .toList();
    }

    /**
     * @brief Builds title-sorted exam options for the active non-retake assessments, encoding
     *        course and assessment ids in each value.
     * @return the selectable exam options
     */
    private List<Option> examOptions()
    {
        return activeAssessments().stream()
                .sorted(java.util.Comparator.comparing(Assessment::title,
                        String.CASE_INSENSITIVE_ORDER))
                .map(assessment -> Option.of(
                        assessment.courseId() + "|" + assessment.id(),
                        assessment.title() + " ("
                                + assessment.durationMinutes() + " min)",
                        false))
                .toList();
    }

    /**
     * @brief Returns the label of the selected course option, or an empty string when none is
     *        selected.
     * @param courseId course id to look up
     * @return the selected course label, or an empty string
     */
    private String selectedCourseLabel(String courseId)
    {
        return courseOptions(courseId).stream()
                .filter(Option::isSelected).map(Option::getLabel)
                .findFirst().orElse("");
    }

    /**
     * @brief Returns the label of the given assessment with its duration, or an empty string
     *        when it is not an active non-retake assessment.
     * @param assessmentId assessment id to look up
     * @return the assessment label, or an empty string
     */
    private String selectedExamOptionLabel(String assessmentId)
    {
        return activeAssessments().stream()
                .filter(item -> item.id().toString().equals(assessmentId))
                .map(item -> item.title() + " (" + item.durationMinutes()
                        + " min)")
                .findFirst().orElse("");
    }

    /**
     * Rooms fetched for this exam: its hierarchy branch only, unless the
     * account explicitly widened. The wizard already requires write
     * permission, so widening is allowed here; a scoped account stays
     * inside its branch.
     */
    private RoomHierarchyFilter.Scope roomScope(HttpServletRequest request,
                                                ScheduleDraft draft)
    {
        Assessment assessment = draft.hasAssessment()
                ? assessmentService.list().stream()
                        .filter(item -> item.id().toString()
                                .equals(draft.getAssessmentId()))
                        .findFirst().orElse(null)
                : null;
        List<AssessmentHierarchyService.Path> paths =
                assessment == null || hierarchyService == null ? List.of()
                        : hierarchyService.pathsForAssessment(assessment);
        SessionUser user = Web.currentUser(request);
        return RoomHierarchyFilter.visible(roomService.findAll(), paths,
                unitHierarchyService,
                user == null ? null : user.getScopeUnitId(),
                RoomHierarchyFilter.onlyHierarchyRequested(request),
                draft.getRoomId());
    }

    /**
     * @brief Returns the ids of the rooms visible for this exam under the hierarchy scope.
     * @param request current HTTP request
     * @param draft wizard draft held in the session
     * @return the visible room ids as strings
     */
    private Set<String> roomIds(HttpServletRequest request, ScheduleDraft draft)
    {
        return roomScope(request, draft).rooms().stream()
                .map(room -> room.id().toString())
                .collect(Collectors.toSet());
    }

    /**
     * @brief Returns the eligible candidate ids for the draft assessment, using the retake
     *        candidate list for a retake session.
     * @param draft wizard draft held in the session
     * @return the eligible candidate person ids
     */
    private Set<Long> eligibleIds(ScheduleDraft draft)
    {
        if ("RETAKE".equals(draft.getSessionKind()) && retakeValidator != null
                && draft.hasAssessment())
        {
            return Set.copyOf(retakeValidator.eligibleRetakeCandidates(
                    UUID.fromString(draft.getAssessmentId())));
        }
        List<Long> studentIds = peopleService.listStudents().stream()
                .map(StudentProfile::personId)
                .toList();

        return Set.copyOf(eligibilityService.eligibleStudents(
                UUID.fromString(draft.getAssessmentId()), studentIds));
    }

    /**
     * @brief Returns the person ids of all teachers.
     * @return the teacher person ids
     */
    private Set<Long> teacherIds()
    {
        return peopleService.listTeachers().stream()
                .map(TeacherProfile::personId)
                .collect(Collectors.toSet());
    }

    /**
     * @brief Returns the submitted values for a multi-value parameter, or an empty list when
     *        none was submitted.
     * @param request current HTTP request
     * @param name request parameter name
     * @return the submitted values, or an empty list
     */
    private static List<String> checked(HttpServletRequest request, String name)
    {
        String[] values = request.getParameterValues(name);
        return values == null ? List.of() : Arrays.asList(values);
    }

    /**
     * Checks the chosen room and time against existing bookings before
     * leaving step 3, so an overlap is reported where the room is picked
     * instead of only at the final review. The final creation still
     * validates the room and the invigilators together.
     *
     * @return true when the room is free for the draft slot
     */
    /**
     * @brief Stops at the candidates step when the chosen room cannot seat them all.
     *
     * <p>The service checks the capacity again when the session is saved; checking here
     * lets the user pick fewer candidates or go back to another room before anything is
     * booked.</p>
     */
    private boolean roomHoldsCandidates(ScheduleDraft draft, Map<String, String> errors)
    {
        if (draft.getRoomId() == null)
        {
            return true;
        }
        int required = draft.getCandidateIds().size();
        Room room = roomService.findById(UUID.fromString(draft.getRoomId())).orElse(null);
        if (room == null || required <= room.capacity())
        {
            return true;
        }
        errors.put("candidates", ErrorMessages.of(
                new RoomCapacityExceededException(room.code(), room.capacity(), required)));
        return false;
    }

    /**
     * @brief Checks whether the draft room is free for the draft slot and candidate count,
     *        recording a conflict message in the errors map when it is not.
     * @param draft wizard draft held in the session
     * @param errors error map to fill
     * @return true when the room is free or the check does not apply
     */
    private boolean roomFreeForSlot(ScheduleDraft draft, Map<String, String> errors)
    {
        if (bookingService == null)
        {
            return true;
        }
        try
        {
            UUID roomId = UUID.fromString(draft.getRoomId());
            OffsetDateTime startsAt = Web.parseLocal(draft.getStartsAt());
            OffsetDateTime endsAt = Web.parseLocal(draft.getEndsAt());
            boolean free = bookingService.isExamRoomAvailable(roomId, startsAt, endsAt,
                    draft.getCandidateIds().size(), null);
            if (!free)
            {
                errors.put("form", describeRoomConflict(roomId, startsAt, endsAt));
            }
            return free;
        }
        catch (IllegalArgumentException | java.time.format.DateTimeParseException exception)
        {
            return true;
        }
    }

    /**
     * @brief Describes the active booking that overlaps the given room slot in reader language,
     *        or a generic conflict message when none is found.
     * @param roomId conflicting room
     * @param startsAt start of the checked slot
     * @param endsAt end of the checked slot
     * @return the localized conflict description
     */
    private String describeRoomConflict(UUID roomId, OffsetDateTime startsAt,
                                        OffsetDateTime endsAt)
    {
        String roomCode = roomService.findById(roomId).map(Room::code)
                .orElse(Messages.get("examSessions.unknownRoom"));
        Booking conflict = bookingService.findAll().stream()
                .filter(booking -> booking.status() == BookingStatus.ACTIVE)
                .filter(booking -> bookingService.findSlotsByBookingId(booking.id()).stream()
                        .anyMatch(slot -> slot.status() == BookingStatus.ACTIVE
                                && slot.resourceType().equals(
                                        ResourceRef.room(roomId).typeName())
                                && slot.resourceId().equals(roomId)
                                && slot.startsAt().isBefore(endsAt)
                                && slot.endsAt().isAfter(startsAt)))
                .findFirst()
                .orElse(null);
        if (conflict == null)
        {
            return Messages.get("error.examSessionConflict");
        }
        return roomBusy(roomCode, conflict.startsAt(), conflict.endsAt(),
                conflict.ownerType());
    }

    /**
     * @brief Checks whether the already used seats plus the draft candidates fit the room
     *        capacity, recording an error when they do not.
     * @param draft wizard draft held in the session
     * @param errors error map to fill
     * @return true when the candidates fit or the check does not apply
     */
    private boolean capacityFits(ScheduleDraft draft, Map<String, String> errors)
    {
        if (draft.getRoomId() == null || bookingService == null)
        {
            return true;
        }
        Room room = roomService.findById(UUID.fromString(draft.getRoomId())).orElse(null);
        if (room == null)
        {
            return true;
        }
        int used = bookingService.examRoomUsedCapacity(room.id(),
                Web.parseLocal(draft.getStartsAt()), Web.parseLocal(draft.getEndsAt()), null);
        if (used + draft.getCandidateIds().size() <= room.capacity())
        {
            return true;
        }
        errors.put("form", Messages.get("examSessions.capacityExceeded", room.capacity(),
                used, draft.getCandidateIds().size()));
        return false;
    }

    /**
     * @brief Checks every draft invigilator for a booking conflict in the draft room and slot,
     *        recording the first conflict in the errors map.
     * @param draft wizard draft held in the session
     * @param errors error map to fill
     * @return true when every invigilator is free or the check does not apply
     */
    private boolean invigilatorsFree(ScheduleDraft draft, Map<String, String> errors)
    {
        if (bookingService == null || draft.getRoomId() == null)
        {
            return true;
        }
        OffsetDateTime startsAt = Web.parseLocal(draft.getStartsAt());
        OffsetDateTime endsAt = Web.parseLocal(draft.getEndsAt());
        UUID roomId = UUID.fromString(draft.getRoomId());
        for (Long personId : draft.getInvigilatorIds())
        {
            UUID resourceId = ResourceRef.personId(personId).id();
            if (!bookingService.isExamInvigilatorAvailable(resourceId, roomId,
                    startsAt, endsAt, null))
            {
                Booking conflict = findPersonConflict(personId, startsAt, endsAt, roomId);
                errors.put("form", Messages.get("examSessions.invigilatorConflict",
                        personName(personId),
                        conflict == null ? Web.moment(startsAt) : Web.moment(conflict.startsAt()),
                        conflict == null ? Web.moment(endsAt) : Web.moment(conflict.endsAt())));
                return false;
            }
        }
        return true;
    }

    /**
     * @brief Finds the first active booking with an overlapping person slot for the given
     *        person, excluding the exam session booking for the same room.
     * @param personId person to check
     * @param startsAt start of the checked slot
     * @param endsAt end of the checked slot
     * @param roomId draft room, or null
     * @return the conflicting booking, or null when none is found
     */
    private Booking findPersonConflict(long personId, OffsetDateTime startsAt,
                                       OffsetDateTime endsAt, UUID roomId)
    {
        UUID resourceId = ResourceRef.personId(personId).id();
        return bookingService.findAll().stream()
                .filter(booking -> booking.status() == BookingStatus.ACTIVE)
                .filter(booking -> bookingService.findSlotsByBookingId(booking.id()).stream()
                        .anyMatch(slot -> slot.status() == BookingStatus.ACTIVE
                                && "PERSON".equals(slot.resourceType())
                                && slot.resourceId().equals(resourceId)
                                && slot.startsAt().isBefore(endsAt)
                                && slot.endsAt().isAfter(startsAt)))
                .filter(booking -> !(BookingService.EXAM_SESSION_OWNER.equals(
                                booking.ownerType())
                        && roomId != null && roomId.equals(bookingService
                                .findSlotsByBookingId(booking.id()).stream()
                                .filter(slot -> slot.status() == BookingStatus.ACTIVE
                                        && "ROOM".equals(slot.resourceType()))
                                .map(com.dess.scheduling.domain.BookingSlot::resourceId)
                                .findFirst().orElse(null))))
                .findFirst().orElse(null);
    }

    /**
     * Whether the submitted end counts as chosen by the user: the page
     * flag says the end selects were changed, or the end itself moved
     * away from the remembered draft end into a range that differs
     * from the official duration (the no-script path, where the flag
     * cannot move). A remembered range submitted unchanged, for
     * example 09:00 to 11:00 kept from before this rule for a 60
     * minute exam, is not a manual choice: the initial end is
     * recalculated instead. A manual end is never blocked, only
     * warned about, and is kept after going back.
     */
    private boolean endManual(ScheduleDraft draft, Map<String, String> form)
    {
        if ("1".equals(form.get("endManual")))
        {
            return true;
        }
        int official = durationMinutes(draft);
        if (official <= 0 || blank(form.get("startsAt"))
                || blank(form.get("endsAt"))
                || form.get("endsAt").equals(draft.getEndsAt()))
        {
            return false;
        }
        try
        {
            long actual = Duration.between(
                    LocalDateTime.parse(form.get("startsAt")),
                    LocalDateTime.parse(form.get("endsAt"))).toMinutes();
            return actual != official;
        }
        catch (RuntimeException exception)
        {
            return false;
        }
    }

    /**
     * @brief Returns the official duration in minutes of the draft assessment, or zero when no
     *        assessment is chosen or found.
     * @param draft wizard draft held in the session
     * @return the official duration in minutes, or zero
     */
    private int durationMinutes(ScheduleDraft draft)
    {
        if (!draft.hasAssessment())
        {
            return 0;
        }
        return assessmentService.list().stream()
                .filter(a -> a.id().toString().equals(draft.getAssessmentId()))
                .mapToInt(Assessment::durationMinutes).findFirst().orElse(0);
    }

    /**
     * @brief Returns a warning when the chosen range differs from the official exam duration,
     *        or an empty string when it matches or cannot be computed.
     * @param draft wizard draft held in the session
     * @param step current wizard step
     * @param form submitted form values
     * @return the warning text, or an empty string
     */
    private String durationWarning(ScheduleDraft draft, int step,
                                   Map<String, String> form)
    {
        int expected = durationMinutes(draft);
        String startsAt = step == 4 && !blank(form.get("startsAt"))
                ? form.get("startsAt") : draft.getStartsAt();
        String endsAt = step == 4 && !blank(form.get("endsAt"))
                ? form.get("endsAt") : draft.getEndsAt();
        if (expected <= 0 || startsAt == null || endsAt == null)
        {
            return "";
        }
        try
        {
            long actual = Duration.between(LocalDateTime.parse(startsAt),
                    LocalDateTime.parse(endsAt)).toMinutes();
            return actual == expected ? "" : Messages.get("examSessions.durationWarning",
                    actual, expected);
        }
        catch (RuntimeException exception)
        {
            return "";
        }
    }

    /**
     * @brief Returns the code and name of the first group the person is enrolled in, or an
     *        empty string when there is none.
     * @param personId person to look up
     * @return the group label, or an empty string
     */
    private String groupLabel(long personId)
    {
        if (groupEnrollmentService == null || studentGroupService == null)
        {
            return "";
        }
        return groupEnrollmentService.listByStudent(personId).stream()
                .findFirst()
                .flatMap(enrollment -> studentGroupService.findById(enrollment.groupId()))
                .map(group -> group.code() == null || group.code().isBlank()
                        ? group.name() : group.code() + " - " + group.name())
                .orElse("");
    }

    /**
     * @brief Says in the reader's language which booking holds the room, without the
     *        technical owner code.
     */
    static String roomBusy(String roomCode, OffsetDateTime startsAt, OffsetDateTime endsAt,
                           String ownerType)
    {
        String owner = switch (ownerType == null ? "" : ownerType)
        {
            case "EXAM_SESSION" -> Messages.get("scheduleWizard.owner.exam");
            case "SESSION" -> Messages.get("scheduleWizard.owner.teaching");
            default -> Messages.get("scheduleWizard.owner.other");
        };
        return Messages.get("scheduleWizard.roomBusy", roomCode, Web.moment(startsAt),
                Web.moment(endsAt), owner);
    }

    /**
     * @brief Returns the wizard draft stored in the session, creating and storing a new draft
     *        when none exists yet.
     * @param request current HTTP request
     * @return the session draft
     */
    private ScheduleDraft draft(HttpServletRequest request)
    {
        var session = request.getSession();
        Object existing = session.getAttribute(DRAFT_ATTRIBUTE);

        if (existing instanceof ScheduleDraft draft)
        {
            return draft;
        }

        ScheduleDraft created = new ScheduleDraft();
        session.setAttribute(DRAFT_ATTRIBUTE, created);
        return created;
    }

    /**
     * @brief Returns the requested wizard step clamped to the highest step accessible with the
     *        current draft, defaulting to step 1 when the parameter is not a number.
     * @param request current HTTP request
     * @param draft wizard draft held in the session
     * @return the accessible step number, between 1 and 7
     */
    private int step(HttpServletRequest request, ScheduleDraft draft)
    {
        int wanted;

        try
        {
            wanted = Integer.parseInt(Web.param(request, "step"));
        }
        catch (NumberFormatException exception)
        {
            return 1;
        }

        return Math.min(Math.max(1, wanted), highestAccessibleStep(draft));
    }

    /**
     * First step still missing its required choice, or 7 when complete.
     * Step order: exam, session type, candidates, room and time, seats,
     * invigilators, summary and review.
     */
    static int firstMissingStep(ScheduleDraft draft)
    {
        if (!draft.hasAssessment())
        {
            return 1;
        }
        if (!draft.hasSessionKindChoice())
        {
            return 2;
        }
        if (!draft.hasCandidatesChoice())
        {
            return 3;
        }
        if (!draft.hasSlot())
        {
            return 4;
        }
        if (!draft.hasPlacementChoice())
        {
            return 5;
        }
        if (!draft.hasInvigilatorsChoice())
        {
            return 6;
        }
        return 7;
    }

    /** Deepest step direct navigation may reach with the current draft. */
    static int highestAccessibleStep(ScheduleDraft draft)
    {
        return firstMissingStep(draft);
    }

    /**
     * Step where a final creation error is fixed: candidate problems to
     * candidates, room, capacity and time problems to room and time,
     * invigilator problems to invigilators.
     */
    static int createErrorStep(IllegalArgumentException exception)
    {
        String message = exception.getMessage() == null ? ""
                : exception.getMessage().toLowerCase(java.util.Locale.ROOT);
        if (message.contains("rattrapage") || message.contains("retake"))
        {
            return 2;
        }
        if (message.contains("candidate") || message.contains("eligible")
                || message.contains("student"))
        {
            return 3;
        }
        if (message.contains("seat") || message.contains("placement"))
        {
            return 5;
        }
        if (message.contains("invigilator") || message.contains("not a teacher")
                || message.contains("not a professor")
                || message.contains("the person"))
        {
            return 6;
        }
        if (message.contains("assessment"))
        {
            return 1;
        }
        return 4;
    }

    /** Seats already taken in the same room at an overlapping time. */
    private java.util.Set<Integer> occupiedSeatNumbers(ScheduleDraft draft)
    {
        return occupiedSeats(draft).stream()
                .map(seat -> seat.seatNumber())
                .collect(java.util.stream.Collectors.toSet());
    }

    /**
     * @brief Returns the seats already assigned in the draft room at the draft time, or an
     *        empty list when the draft slot is incomplete or the lookup fails.
     * @param draft wizard draft held in the session
     * @return the occupied seat assignments, or an empty list
     */
    private List<com.dess.assessment.domain.SeatAssignment> occupiedSeats(
            ScheduleDraft draft)
    {
        if (draft.getRoomId() == null || draft.getStartsAt() == null
                || draft.getEndsAt() == null)
        {
            return List.of();
        }
        try
        {
            return examSessionService.occupiedSeats(
                    UUID.fromString(draft.getRoomId()),
                    Web.parseLocal(draft.getStartsAt()),
                    Web.parseLocal(draft.getEndsAt()));
        }
        catch (RuntimeException exception)
        {
            return List.of();
        }
    }

    /**
     * @brief Formats each occupied seat in the draft room and slot as a localized label with
     *        the seated person name.
     * @param draft wizard draft held in the session
     * @return the occupied seat labels
     */
    private List<String> occupiedSeatLabels(ScheduleDraft draft)
    {
        return occupiedSeats(draft).stream()
                .map(seat -> Messages.get("placement.alreadySeated") + " : "
                        + seat.seatNumber() + " - " + personName(seat.personId()))
                .toList();
    }

    /**
     * @brief Returns the localized title of a wizard step, defaulting to the review step title
     *        for unknown steps.
     * @param step wizard step number
     * @return the localized step title
     */
    private static String title(int step)
    {
        return switch (step)
        {
            case 1 -> Messages.get("examSessions.step1");
            case 2 -> Messages.get("examSessions.step2");
            case 3 -> Messages.get("examSessions.step3");
            case 4 -> Messages.get("examSessions.step4");
            case 5 -> Messages.get("examSessions.step5");
            case 6 -> Messages.get("examSessions.step6");
            default -> Messages.get("examSessions.step7");
        };
    }
}
