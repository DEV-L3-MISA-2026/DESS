package com.dess.platform.web;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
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
import com.dess.platform.web.view.ScheduleWizardView;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.BookingConflictMessage;
import com.dess.scheduling.application.RoomCapacityExceededException;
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

        render(request, response, step(request, draft(request)), Web.form(), Map.of());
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

        switch (action == null ? "" : action)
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
                        && roomHoldsCandidates(draft, errors))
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
                        teacherIds(), errors))
                {
                    render(request, response, 5, Web.form(), Map.of());
                }
                else
                {
                    render(request, response, 4, form, errors);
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
            var session = examSessionService.create(
                    UUID.fromString(draft.getAssessmentId()),
                    UUID.fromString(draft.getRoomId()),
                    LocalDateTime.parse(draft.getStartsAt()).atOffset(ZoneOffset.UTC),
                    LocalDateTime.parse(draft.getEndsAt()).atOffset(ZoneOffset.UTC),
                    draft.getInvigilatorIds(),
                    Web.currentUser(request).getUsername());

            if (!draft.getCandidateIds().isEmpty())
            {
                try
                {
                    examSessionService.withCandidates(session.id(), draft.getCandidateIds());
                }
                catch (RuntimeException failure)
                {
                    // The session and its room are already saved. Without its candidates
                    // it would stay empty, and a second try would book the room twice.
                    examSessionService.cancel(session.id(),
                            Web.currentUser(request).getUsername());
                    throw failure;
                }
            }

            String scheduled = Messages.get("scheduleWizard.created",
                    assessmentLabel(draft), slot(draft.getStartsAt()));
            request.getSession().removeAttribute(DRAFT_ATTRIBUTE);
            Web.flash(request, "success", scheduled);
            Web.redirect(request, response, "/app/exam-sessions/sessions");
        }
        catch (ExamSessionConflictException exception)
        {
            render(request, response, 2, Web.form(),
                    Map.of("form", ErrorMessages.of(exception)));
        }
        catch (RoomCapacityExceededException exception)
        {
            render(request, response, 3, Web.form(),
                    Map.of("candidates", ErrorMessages.of(exception)));
        }
        catch (IllegalArgumentException exception)
        {
            render(request, response, 5, Web.form(),
                    Map.of("form", ErrorMessages.of(exception)));
        }
    }

    private void render(HttpServletRequest request, HttpServletResponse response, int step,
                        Map<String, String> form, Map<String, String> errors)
            throws ServletException, IOException
    {
        ScheduleDraft draft = draft(request);
        ScheduleWizardView view = new ScheduleWizardView(step, title(step),
                options(request, draft, step), form, errors,
                recap(request, draft, step), review(request, draft, step),
                selectedAssessmentLabel(draft), selectedRoomLabel(draft));

        Views.render(request, response, view);
    }

    private List<Option> options(HttpServletRequest request, ScheduleDraft draft, int step)
    {
        return switch (step)
        {
            case 1, 2 -> List.of();
            case 3 -> candidateOptions(draft);
            case 4 -> invigilatorOptions();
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
                .map(personId -> Option.of(String.valueOf(personId),
                        personName(personId),
                        draft.getCandidateIds().contains(personId)))
                .toList();
    }

    private List<Option> invigilatorOptions()
    {
        return teacherIds().stream()
                .map(personId -> Option.of(String.valueOf(personId),
                        personName(personId) + " - " + Messages.get("role.professor"), false))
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
                    slot(draft.getStartsAt()), slot(draft.getEndsAt())));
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
                Messages.get("scheduleWizard.startsLine", slot(draft.getStartsAt())),
                Messages.get("scheduleWizard.endsLine", slot(draft.getEndsAt())),
                Messages.get("scheduleWizard.candidatesLine",
                        names(draft.getCandidateIds())),
                Messages.get("scheduleWizard.invigilatorsLine",
                        names(draft.getInvigilatorIds())));
    }

    /**
     * @brief Shows a draft time the way the other exam pages do, without the "T" of the
     *        ISO form the browser sends.
     */
    static String slot(String value)
    {
        try
        {
            return Web.moment(LocalDateTime.parse(value).atOffset(ZoneOffset.UTC));
        }
        catch (RuntimeException exception)
        {
            return value == null ? "" : value;
        }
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
                .map(room -> room.code() + " - " + room.name())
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
                .map(person -> person.firstName() + " " + person.lastName()
                        + " (" + personId + ")")
                .orElse("Person " + personId);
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

    private boolean roomFreeForSlot(ScheduleDraft draft, Map<String, String> errors)
    {
        if (bookingService == null)
        {
            return true;
        }
        try
        {
            UUID roomId = UUID.fromString(draft.getRoomId());
            OffsetDateTime startsAt = LocalDateTime.parse(draft.getStartsAt())
                    .atOffset(ZoneOffset.UTC);
            OffsetDateTime endsAt = LocalDateTime.parse(draft.getEndsAt())
                    .atOffset(ZoneOffset.UTC);
            boolean free = bookingService.isAvailable(
                    ResourceRef.room(roomId), startsAt, endsAt);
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
