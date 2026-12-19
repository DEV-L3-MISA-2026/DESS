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

import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.EligibilityService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.ExamSessionConflictException;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.StudentProfile;
import com.dess.people.domain.TeacherProfile;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.RoomAvailabilityPanel;
import com.dess.platform.web.view.ScheduleWizardView;
import com.dess.platform.web.view.Views;
import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.StudentGroupService;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Booking;
import com.dess.scheduling.domain.BookingStatus;
import com.dess.scheduling.domain.ResourceRef;
import com.dess.scheduling.domain.Room;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.shared.i18n.Messages;

/**
 * @brief Step-by-step exam session scheduling wizard.
 *
 * <p>Five steps, no id to paste: the assessment and the room are picked from
 * searchable lists, candidates and invigilators from named checkboxes, then a
 * review screen creates the session. The draft lives in the HTTP session and
 * is cleared on creation or cancellation.</p>
 */
@WebServlet("/app/exam-sessions/schedule")
public class ScheduleWizardServlet extends HttpServlet
{
    static final String DRAFT_ATTRIBUTE = "dess.scheduleDraft";

    @Inject
    private AssessmentService assessmentService;

    @Inject
    private RoomService roomService;

    @Inject
    private PeopleService peopleService;

    @Inject
    private ExamSessionService examSessionService;

    @Inject
    private com.dess.scheduling.application.BookingService bookingService;

    @Inject
    private EligibilityService eligibilityService;

    @Inject
    private GroupEnrollmentService groupEnrollmentService;

    @Inject
    private StudentGroupService studentGroupService;

    @Inject
    private AuthorizationService authorizationService;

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
        if (!assessmentId.isBlank())
        {
            Map<String, String> errors = Web.errors();
            if (draft.setAssessment(assessmentId, assessmentIds(), errors))
            {
                render(request, response, 2, Web.form(), Map.of());
            }
            else
            {
                render(request, response, 1,
                        Map.of("assessmentId", assessmentId), errors);
            }
            return;
        }
        render(request, response, step(request, draft), Web.form(), Map.of());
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

        ScheduleDraft draft = draft(request);
        String action = Web.param(request, "action");
        Map<String, String> form = Web.form(request, "assessmentId", "roomId",
                "startsAt", "endsAt");
        Map<String, String> errors = Web.errors();

        String verb = action == null ? "" : action.split(":", 2)[0];
        switch (verb)
        {
            case "next1" ->
            {
                if (draft.setAssessment(form.get("assessmentId"), assessmentIds(), errors))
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
                if (!draft.hasAssessment())
                {
                    render(request, response, 1, Web.form(), Map.of());
                }
                else if (draft.setSlot(form.get("roomId"), form.get("startsAt"),
                        form.get("endsAt"), roomIds(), errors)
                        && roomFreeForSlot(draft, errors))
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
                if (!draft.hasAssessment())
                {
                    render(request, response, 1, Web.form(), Map.of());
                }
                else if (draft.setCandidates(checked(request, "candidateId"),
                        eligibleIds(draft), errors)
                        && capacityFits(draft, errors))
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
                if (!draft.hasSlot())
                {
                    render(request, response, 2, Web.form(), Map.of());
                }
                else if (draft.setInvigilators(checked(request, "invigilatorId"),
                        teacherIds(), errors)
                        && invigilatorsFree(draft, errors))
                {
                    render(request, response, 5, Web.form(), Map.of());
                }
                else
                {
                    render(request, response, 4, form, errors);
                }
            }
            case "checkRooms", "proposeSlots" ->
            {
                if (!draft.hasAssessment())
                {
                    render(request, response, 1, Web.form(), Map.of());
                }
                else
                {
                    validateRange(form, errors);
                    render(request, response, 2, form, errors,
                            "proposeSlots".equals(verb), "");
                }
            }
            case "applyProposal" ->
            {
                Map<String, String> filled = proposalForm(action, form);
                render(request, response, 2, filled, Map.of(), false,
                        Messages.get("roomAvailability.applied"));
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

    private void create(HttpServletRequest request, HttpServletResponse response,
                        ScheduleDraft draft)
            throws ServletException, IOException
    {
        if (!draft.hasAssessment() || !draft.hasSlot())
        {
            render(request, response, 1, Web.form(), Map.of());
            return;
        }

        try
        {
            examSessionService.createWithCandidates(
                    UUID.fromString(draft.getAssessmentId()),
                    UUID.fromString(draft.getRoomId()),
                    Web.parseLocal(draft.getStartsAt()),
                    Web.parseLocal(draft.getEndsAt()),
                    draft.getCandidateIds(),
                    draft.getInvigilatorIds(),
                    Web.currentUser(request).getUsername(),
                    draft.getClientRequestId());

            request.getSession().removeAttribute(DRAFT_ATTRIBUTE);
            Web.flash(request, "success", Messages.get("examSessions.scheduledSimple"));
            Web.redirect(request, response, "/app/exam-sessions/sessions");
        }
        catch (ExamSessionConflictException exception)
        {
            int step = exception.resourceLabel() != null
                    && draft.getInvigilatorIds().stream()
                            .anyMatch(id -> exception.resourceLabel()
                                    .contains(personName(id))) ? 4 : 2;
            render(request, response, step, Web.form(),
                    Map.of("form", ErrorMessages.of(exception)));
        }
        catch (IllegalArgumentException exception)
        {
            render(request, response, 3, Web.form(),
                    Map.of("form", ErrorMessages.of(exception)));
        }
    }

    private void render(HttpServletRequest request, HttpServletResponse response, int step,
                        Map<String, String> form, Map<String, String> errors)
            throws ServletException, IOException
    {
        render(request, response, step, form, errors, false, "");
    }

    private void render(HttpServletRequest request, HttpServletResponse response, int step,
                        Map<String, String> form, Map<String, String> errors,
                        boolean forceProposals, String notice)
            throws ServletException, IOException
    {
        ScheduleDraft draft = draft(request);
        Map<String, String> effectiveForm = new LinkedHashMap<>(form);
        if (step == 2 && draft.hasSlot()
                && blank(effectiveForm.get("startsAt")))
        {
            effectiveForm.put("roomId", draft.getRoomId());
            effectiveForm.put("startsAt", draft.getStartsAt());
            effectiveForm.put("endsAt", draft.getEndsAt());
        }
        form = effectiveForm;
        Room room = draft.getRoomId() == null ? null
                : roomService.findById(UUID.fromString(draft.getRoomId())).orElse(null);
        int used = room == null || !draft.hasSlot() || bookingService == null ? 0
                : bookingService.examRoomUsedCapacity(room.id(),
                        Web.parseLocal(draft.getStartsAt()), Web.parseLocal(draft.getEndsAt()),
                        null);
        ScheduleWizardView view = new ScheduleWizardView(step, title(step),
                options(request, draft, step), form, errors,
                recap(request, draft, step), review(request, draft, step),
                selectedAssessmentLabel(draft), selectedRoomLabel(draft),
                room == null ? 0 : room.capacity(), used,
                durationMinutes(draft), durationWarning(draft),
                roomAvailabilityPanel(draft, step, form, forceProposals, notice));

        Views.render(request, response, view);
    }

    private RoomAvailabilityPanel roomAvailabilityPanel(ScheduleDraft draft, int step,
                                                        Map<String, String> form,
                                                        boolean forceProposals,
                                                        String notice)
    {
        Integer candidateCount = draft.getCandidateIds().isEmpty()
                ? null : draft.getCandidateIds().size();
        if (step != 2)
        {
            return RoomAvailabilityPanel.waiting(candidateCount != null,
                    candidateCount == null ? 0 : candidateCount);
        }
        try
        {
            OffsetDateTime startsAt = Web.parseLocal(form.getOrDefault("startsAt", ""));
            OffsetDateTime endsAt = Web.parseLocal(form.getOrDefault("endsAt", ""));
            if (!startsAt.isBefore(endsAt))
            {
                return RoomAvailabilityPanel.waiting(candidateCount != null,
                        candidateCount == null ? 0 : candidateCount);
            }
            String selectedRoom = blank(form.get("roomId"))
                    ? draft.getRoomId() : form.get("roomId");
            return RoomAvailabilityPresentation.panel(bookingService,
                    roomService.findAll(), startsAt, endsAt, candidateCount, null,
                    selectedRoom, draft.getInvigilatorIds(), this::personName,
                    forceProposals).withNotice(notice);
        }
        catch (RuntimeException exception)
        {
            return RoomAvailabilityPanel.waiting(candidateCount != null,
                    candidateCount == null ? 0 : candidateCount);
        }
    }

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
    private Map<String, String> proposalForm(String action, Map<String, String> form)
    {
        Map<String, String> filled = new LinkedHashMap<>(form);
        String[] parts = action.substring(action.indexOf(':') + 1).split("\\|", -1);
        if (parts.length == 3 && roomIds().contains(parts[0]))
        {
            filled.put("roomId", parts[0]);
            filled.put("startsAt", parts[1]);
            filled.put("endsAt", parts[2]);
        }
        return filled;
    }

    private static boolean blank(String value)
    {
        return value == null || value.isBlank();
    }

    private List<Option> options(HttpServletRequest request, ScheduleDraft draft, int step)
    {
        return switch (step)
        {
            case 1, 2 -> List.of();
            case 3 -> candidateOptions(draft);
            case 4 -> invigilatorOptions(draft);
            default -> List.of();
        };
    }

    private String selectedAssessmentLabel(ScheduleDraft draft)
    {
        return draft.hasAssessment() ? assessmentLabel(draft) : "";
    }

    private String selectedRoomLabel(ScheduleDraft draft)
    {
        return draft.getRoomId() == null ? "" : roomLabel(draft);
    }

    private List<Option> candidateOptions(ScheduleDraft draft)
    {
        List<Long> studentIds = peopleService.listStudents().stream()
                .map(StudentProfile::personId)
                .toList();
        List<Long> eligible = draft.hasAssessment()
                ? eligibilityService.eligibleStudents(UUID.fromString(draft.getAssessmentId()),
                        studentIds)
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

    private List<Option> invigilatorOptions(ScheduleDraft draft)
    {
        return teacherIds().stream()
                .sorted(java.util.Comparator.comparing(this::personName))
                .map(personId -> Option.of(String.valueOf(personId),
                        personName(personId) + " - " + Messages.get("role.professor"),
                        draft.getInvigilatorIds().contains(personId)))
                .toList();
    }

    private List<String> recap(HttpServletRequest request, ScheduleDraft draft, int step)
    {
        if (step < 2)
        {
            return List.of();
        }

        List<String> lines = new ArrayList<>();
        lines.add(Messages.get("scheduleWizard.assessmentLine", assessmentLabel(draft)));

        if (step >= 3)
        {
            lines.add(Messages.get("scheduleWizard.roomSlotLine", roomLabel(draft),
                    Web.readableLocal(draft.getStartsAt()),
                    Web.readableLocal(draft.getEndsAt())));
        }

        if (step >= 4)
        {
            lines.add(Messages.get("scheduleWizard.candidatesLine",
                    names(draft.getCandidateIds())));
        }

        return lines;
    }

    private List<String> review(HttpServletRequest request, ScheduleDraft draft, int step)
    {
        if (step != 5)
        {
            return List.of();
        }

        return List.of(
                Messages.get("scheduleWizard.assessmentLine", assessmentLabel(draft)),
                Messages.get("scheduleWizard.roomLine", roomLabel(draft)),
                Messages.get("scheduleWizard.startsLine", Web.readableLocal(draft.getStartsAt())),
                Messages.get("scheduleWizard.endsLine", Web.readableLocal(draft.getEndsAt())),
                Messages.get("scheduleWizard.candidatesLine",
                        names(draft.getCandidateIds())),
                Messages.get("scheduleWizard.invigilatorsLine",
                        names(draft.getInvigilatorIds())));
    }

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

    private String personName(long personId)
    {
        return peopleService.findById(personId)
                .map(person -> (person.firstName() + " " + person.lastName()).trim())
                .filter(name -> !name.isBlank())
                .orElse(Messages.get("seating.candidate", personId));
    }

    private Set<String> assessmentIds()
    {
        return assessmentService.list().stream()
                .filter(Assessment::active)
                .map(assessment -> assessment.id().toString())
                .collect(Collectors.toSet());
    }

    private Set<String> roomIds()
    {
        return roomService.findAll().stream()
                .map(room -> room.id().toString())
                .collect(Collectors.toSet());
    }

    private Set<Long> eligibleIds(ScheduleDraft draft)
    {
        List<Long> studentIds = peopleService.listStudents().stream()
                .map(StudentProfile::personId)
                .toList();

        return Set.copyOf(eligibilityService.eligibleStudents(
                UUID.fromString(draft.getAssessmentId()), studentIds));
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

    /**
     * Checks the chosen room and time against existing bookings before
     * leaving step 2, so an overlap is reported where the room is picked
     * instead of only at the final review. The final creation still
     * validates the room and the invigilators together.
     *
     * @return true when the room is free for the draft slot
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

    private String describeRoomConflict(UUID roomId, OffsetDateTime startsAt,
                                        OffsetDateTime endsAt)
    {
        String roomLabel = roomService.findById(roomId).map(Room::code).orElse("-");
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
        return Messages.get("examSessions.roomTeachingConflict", roomLabel,
                Web.moment(conflict.startsAt()), Web.moment(conflict.endsAt()));
    }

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

    private boolean invigilatorsFree(ScheduleDraft draft, Map<String, String> errors)
    {
        if (bookingService == null)
        {
            return true;
        }
        OffsetDateTime startsAt = Web.parseLocal(draft.getStartsAt());
        OffsetDateTime endsAt = Web.parseLocal(draft.getEndsAt());
        for (Long personId : draft.getInvigilatorIds())
        {
            if (!bookingService.isAvailable(ResourceRef.personId(personId), startsAt, endsAt))
            {
                Booking conflict = findPersonConflict(personId, startsAt, endsAt);
                errors.put("form", Messages.get("examSessions.invigilatorConflict",
                        personName(personId),
                        conflict == null ? Web.moment(startsAt) : Web.moment(conflict.startsAt()),
                        conflict == null ? Web.moment(endsAt) : Web.moment(conflict.endsAt())));
                return false;
            }
        }
        return true;
    }

    private Booking findPersonConflict(long personId, OffsetDateTime startsAt,
                                       OffsetDateTime endsAt)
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
                .findFirst().orElse(null);
    }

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

    private String durationWarning(ScheduleDraft draft)
    {
        int expected = durationMinutes(draft);
        if (expected <= 0 || draft.getStartsAt() == null || draft.getEndsAt() == null)
        {
            return "";
        }
        try
        {
            long actual = Duration.between(LocalDateTime.parse(draft.getStartsAt()),
                    LocalDateTime.parse(draft.getEndsAt())).toMinutes();
            return actual == expected ? "" : Messages.get("examSessions.durationWarning",
                    actual, expected);
        }
        catch (RuntimeException exception)
        {
            return "";
        }
    }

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

        int highest = draft.hasAssessment() ? draft.hasSlot() ? 5 : 2 : 1;
        return Math.min(Math.max(1, wanted), highest);
    }

    private static String title(int step)
    {
        return switch (step)
        {
            case 1 -> Messages.get("examSessions.step1");
            case 2 -> Messages.get("examSessions.step2");
            case 3 -> Messages.get("examSessions.step3");
            case 4 -> Messages.get("examSessions.step4");
            default -> Messages.get("examSessions.step5");
        };
    }
}
