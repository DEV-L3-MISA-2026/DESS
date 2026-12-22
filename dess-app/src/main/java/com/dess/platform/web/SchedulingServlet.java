package com.dess.platform.web;

import com.dess.academic.application.CourseOfferingService;
import com.dess.academic.application.CourseService;
import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.CreateTeachingPatternCommand;
import com.dess.academic.application.CreateTeachingSessionCommand;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.TeachingAssignmentService;
import com.dess.academic.exception.DuplicateTeachingAssignmentException;
import com.dess.academic.exception.OfferingAlreadyHasTeacherException;
import com.dess.academic.application.RescheduleTeachingSessionCommand;
import com.dess.academic.application.TeachingPatternService;
import com.dess.academic.application.TeachingSessionService;
import com.dess.academic.application.UnitScopeService;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.TeachingPattern;
import com.dess.academic.domain.TeachingSession;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.infrastructure.StudentGroupRepository;
import com.dess.assessment.application.ExamSessionService;
import com.dess.institution.application.HierarchyService;
import com.dess.institution.application.UnitTypeService;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.institution.exception.NotInitializedException;
import com.dess.academic.exception.TeachingSessionConflictException;
import com.dess.people.application.PeopleService;
import com.dess.platform.web.view.AvailabilityNavigation;
import com.dess.platform.web.view.BookingRow;
import com.dess.platform.web.view.OfferingRow;
import com.dess.platform.web.view.RoomCalendarBlock;
import com.dess.platform.web.view.RoomCalendarDay;
import com.dess.platform.web.view.RoomRow;
import com.dess.platform.web.view.SchedulingView;
import com.dess.platform.web.view.TeacherRow;
import com.dess.platform.web.view.TimetableBlock;
import com.dess.platform.web.view.TimetableDay;
import com.dess.platform.web.view.TreeHtml;
import com.dess.platform.web.view.TreeNode;
import com.dess.platform.web.view.UpcomingBooking;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.BookingConflict;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Booking;
import com.dess.scheduling.domain.BookingStatus;
import com.dess.scheduling.domain.Room;
import com.dess.scheduling.domain.RoomLayout;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.shared.i18n.Messages;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Rooms and bookings list.
 *
 * <p>
 * Bookings are read-only here. Creating a session booking needs the course,
 * group and teacher context that the scheduling flow will provide; this page
 * does not
 * pretend that a booking is confirmed before the service validates it.
 * </p>
 */
@WebServlet("/app/scheduling")
public class SchedulingServlet extends HttpServlet {
    private static final String LIST_PATH = "/app/scheduling";
    private static final Set<String> SECTIONS = Set.of("menu", "rooms", "room", "add", "availability", "timetable", "teachers", "roomTimetable", "plan");

    @Inject
    private RoomService roomService;

    @Inject
    private BookingService bookingService;

    @Inject
    private AuthorizationService authorizationService;

    @Inject
    private HierarchyService hierarchyService;

    @Inject
    private StudentGroupRepository studentGroupRepository;

    @Inject
    private PeriodService periodService;

    @Inject
    private TeachingSessionService teachingSessionService;

    @Inject
    private TeachingPatternService teachingPatternService;

    @Inject
    private CourseOfferingService courseOfferingService;

    @Inject
    private UnitScopeService unitScopeService;

    @Inject
    private CourseService courseService;

    @Inject
    private ExamSessionService examSessionService;

    /** Fields of the plan form, sent back after a refused plan. */
    private static final List<String> PLAN_FIELDS =
            List.of("offeringId", "roomId", "date", "startsAt", "endsAt", "mode", "dayOfWeek", "teacherId");

    @Inject
    private UnitTypeService unitTypeService;

    @Inject
    private PeopleService peopleService;
    @Inject
    private TeachingAssignmentService teachingAssignmentService;

    @Inject
    private GroupEnrollmentService groupEnrollmentService;

    /**
     * @brief Handles GET on the scheduling page after the scheduling read check, rendering the requested section.
     * @param request current request
     * @param response current response
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.SCHEDULING_READ)) {
            return;
        }

        Web.exposeFlash(request);
        String section = Web.param(request, "section");
        if (!SECTIONS.contains(section)) {
            section = "menu";
        }
        String group = Web.param(request, "group");
        String unit = Web.param(request, "unit");
        String select = Web.param(request, "select");
        String room = Web.param(request, "room");
        String teacher = Web.param(request, "teacher");
        render(request, response, Web.form(), Map.of(), section, group, unit, select, room,
                teacher);

    }

    /**
     * @brief Handles POST on the scheduling page, dispatching room, booking and planning actions after the required permission check.
     * @param request current request
     * @param response current response
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");

        String action = Web.param(request, "action");

        if ("deleteWeekly".equals(action)) {
            try {
                teachingPatternService.delete(UUID.fromString(Web.param(request, "patternId")));
                Web.flash(request, "success", Messages.get("scheduling.weeklyDeleted"));
            } catch (RuntimeException exception) {
                Web.flash(request, "error", ErrorMessages.of(exception));
            }
            String back = Web.param(request, "back");
            Web.redirect(request, response, LIST_PATH + "?section="
                    + ("plan".equals(back) ? "plan" : "timetable"));
            return;
        }

        if ("checkAvailability".equals(action)) {
            if (!Web.requirePermission(request, response, authorizationService,
                    RoleCatalog.SCHEDULING_READ)) {
                return;
            }
        } else if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.SCHEDULING_WRITE)) {
            return;
        }

        if ("updateRoom".equals(action)) {
            try {
                int newCapacity = Integer.parseInt(Web.param(request, "capacity"));
                Room room;
                if (Web.param(request, "rowLengths") != null
                        && !Web.param(request, "rowLengths").isBlank()) {
                    RoomLayout layout = parseLayout(request);
                    if (layout.usableSeats() != newCapacity) {
                        throw new IllegalArgumentException(
                                "capacity " + newCapacity + " does not match layout usable seats "
                                        + layout.usableSeats() + "; adjust the plan");
                    }
                    room = roomService.update(
                            UUID.fromString(Web.param(request, "roomId")),
                            Web.param(request, "name"), layout,
                            validUnitId(Web.param(request, "owningUnitId")));
                } else {
                    room = roomService.update(
                            UUID.fromString(Web.param(request, "roomId")),
                            Web.param(request, "name"), newCapacity,
                            validUnitId(Web.param(request, "owningUnitId")));
                }
                Web.flash(request, "success",
                        Messages.get("scheduling.roomUpdated", room.code()));
            } catch (IllegalArgumentException exception) {
                Web.flash(request, "error", ErrorMessages.of(exception));
            }
            Web.redirect(request, response, LIST_PATH + "?section=room&roomId=" + Web.param(request, "roomId"));
            return;
        }

        if ("updateRoomLayout".equals(action)) {
            try {
                RoomLayout layout = parseLayout(request);
                Room room = roomService.updateLayout(
                        UUID.fromString(Web.param(request, "roomId")), layout);
                Web.flash(request, "success",
                        Messages.get("scheduling.layoutSaved", room.code()));
            } catch (IllegalArgumentException exception) {
                Web.flash(request, "error", ErrorMessages.of(exception));
            }
            Web.redirect(request, response, LIST_PATH + "?section=room&roomId=" + Web.param(request, "roomId"));
            return;
        }

        if ("clearRoomLayout".equals(action)) {
            try {
                Room room = roomService.clearLayout(
                        UUID.fromString(Web.param(request, "roomId")));
                Web.flash(request, "success",
                        Messages.get("scheduling.layoutCleared", room.code()));
            } catch (IllegalArgumentException exception) {
                Web.flash(request, "error", ErrorMessages.of(exception));
            }
            Web.redirect(request, response, LIST_PATH + "?section=room&roomId=" + Web.param(request, "roomId"));
            return;
        }

        if ("deactivateRoom".equals(action)) {
            try {
                Room room = roomService.deactivate(
                        UUID.fromString(Web.param(request, "roomId")));
                Web.flash(request, "success",
                        Messages.get("scheduling.roomDeactivated", room.code()));
            } catch (IllegalArgumentException exception) {
                Web.flash(request, "error", ErrorMessages.of(exception));
            }
            Web.redirect(request, response, LIST_PATH + "?section=room&roomId=" + Web.param(request, "roomId"));
            return;
        }
        if ("reactivateRoom".equals(action)) {
            try {
                Room room = roomService.activate(
                        UUID.fromString(Web.param(request, "roomId")));
                Web.flash(request, "success",
                        Messages.get("scheduling.roomReactivated", room.code()));
            } catch (IllegalArgumentException exception) {
                Web.flash(request, "error", ErrorMessages.of(exception));
            }
            Web.redirect(request, response, LIST_PATH + "?section=room&roomId=" + Web.param(request, "roomId"));
            return;
        }

        if ("cancelBooking".equals(action)) {
            try {
                bookingService.cancel(UUID.fromString(Web.param(request, "bookingId")),
                        Web.currentUser(request).getUsername());
                Web.flash(request, "success", Messages.get("scheduling.bookingCancelled"));
            } catch (IllegalArgumentException exception) {
                Web.flash(request, "error", ErrorMessages.of(exception));
            }
            Web.redirect(request, response, LIST_PATH + "?section=timetable");
            return;
        }

        if ("checkAvailability".equals(action)) {
            try {
                OffsetDateTime startsAt = Web.parseLocal(Web.param(request, "startsAt"));
                OffsetDateTime endsAt = Web.parseLocal(Web.param(request, "endsAt"));
                long available = visibleRooms(request).stream()
                        .filter(Room::active)
                        .filter(room -> bookingService.isAvailable("ROOM", room.id(), startsAt, endsAt))
                        .filter(room -> !weeklyOccupiesRoom(room.id(), startsAt, endsAt))
                        .count();
                Web.flash(request, available > 0 ? "success" : "error",
                        Messages.count((int) available, "scheduling.available.one",
                                "scheduling.available.many"));
                Web.redirect(request, response, LIST_PATH + "?section=availability&from="
                        + Web.param(request, "startsAt") + "&to=" + Web.param(request, "endsAt"));
            } catch (IllegalArgumentException | DateTimeParseException exception) {
                Web.flash(request, "error",
                        Messages.get("scheduling.invalidAvailability"));
                Web.redirect(request, response, LIST_PATH + "?section=availability");
            }
            return;
        }

        if ("planSession".equals(action)) {
            if ("weekly".equals(Web.param(request, "mode"))) {
                planWeekly(request, response);
                return;
            }
            try {
                UUID offeringId = UUID.fromString(Web.param(request, "offeringId"));
                UUID roomId = UUID.fromString(Web.param(request, "roomId"));
                LocalDate day = LocalDate.parse(Web.param(request, "date"));
                java.time.LocalTime startTime = java.time.LocalTime.parse(Web.param(request, "startsAt"));
                java.time.LocalTime endTime = java.time.LocalTime.parse(Web.param(request, "endsAt"));
                checkReasonableHours(startTime, endTime);
                checkRoomCapacity(offeringId, roomId);
                OffsetDateTime startsAt = Web.parseLocal(day.atTime(startTime).toString());
                OffsetDateTime endsAt = Web.parseLocal(day.atTime(endTime).toString());
                long teacherId = parseTeacherId(Web.param(request, "teacherId"));
                if (teacherId > 0 && !peopleService.teacherExists(teacherId)) {
                    throw new IllegalArgumentException("unknown teacher: " + teacherId);
                }
                if (teacherId > 0) {
                    for (var assignment : teachingAssignmentService.findByOffering(offeringId)) {
                        if (assignment.teacherPersonId() != teacherId) {
                            throw new OfferingAlreadyHasTeacherException(offeringId,
                                    assignment.teacherPersonId(), teacherId);
                        }
                    }
                }
                long effectiveTeacherId = teacherId;
                if (effectiveTeacherId == 0 && teachingAssignmentService != null) {
                    var existing = teachingAssignmentService.findByOffering(offeringId);
                    if (!existing.isEmpty()) {
                        effectiveTeacherId = existing.get(0).teacherPersonId();
                    }
                }
                String weeklyClash = weeklyConflict(offeringId, roomId,
                        effectiveTeacherId, day.getDayOfWeek(), startTime, endTime);
                if (weeklyClash != null) {
                    throw new IllegalArgumentException(weeklyClash);
                }
                teachingSessionService.create(new CreateTeachingSessionCommand(
                        offeringId, roomId, startsAt, endsAt,
                        Web.currentUser(request).getUsername()));
                Web.flash(request, "success", Messages.get("scheduling.sessionPlanned"));
                if (teacherId > 0) {
                    try {
                        teachingAssignmentService.assign(offeringId, teacherId);
                    } catch (DuplicateTeachingAssignmentException alreadyAssigned) {
                        // The teacher already teaches this offering: nothing to do.
                    }
                }
                Web.redirect(request, response, LIST_PATH + "?section=availability");
            } catch (RuntimeException exception) {
                String reason = refusalReason(exception);
                Web.flash(request, "error", reason.startsWith("Impossible") || reason.startsWith("Salle trop petite") || reason.startsWith("Room too small")
                        ? reason
                        : Messages.get("scheduling.cannotPlan", reason));
                // Send the entered values back so the form shows them again.
                StringBuilder back = new StringBuilder(LIST_PATH + "?section=plan");
                for (String field : PLAN_FIELDS) {
                    String value = Web.param(request, field);
                    if (value != null && !value.isBlank()) {
                        back.append('&').append(field).append('=').append(
                                URLEncoder.encode(value, StandardCharsets.UTF_8));
                    }
                }
                Web.redirect(request, response, back.toString());
            }
            return;
        }

        if ("moveOccupation".equals(action)) {
            try {
                UUID bookingId = UUID.fromString(Web.param(request, "bookingId"));
                String ownerType = Web.param(request, "ownerType");
                UUID ownerId = UUID.fromString(Web.param(request, "ownerId"));
                UUID newRoomId = UUID.fromString(Web.param(request, "roomId"));
                LocalDate newDay = LocalDate.parse(Web.param(request, "date"));
                Booking booking = bookingService.findById(bookingId)
                        .orElseThrow(() -> new IllegalArgumentException("Booking not found."));
                java.time.Duration duration = java.time.Duration.between(
                        booking.startsAt(), booking.endsAt());
                String startParam = Web.param(request, "startTime");
                java.time.LocalTime startTime = startParam == null || startParam.isBlank()
                        ? booking.startsAt().atZoneSameInstant(Web.INSTITUTION_ZONE).toLocalTime()
                        : java.time.LocalTime.parse(startParam);
                OffsetDateTime newStart = Web.parseLocal(newDay.atTime(startTime).toString());
                OffsetDateTime newEnd = newStart.plus(duration);
                if ("SESSION".equals(ownerType)) {
                    teachingSessionService.reschedule(new RescheduleTeachingSessionCommand(
                            ownerId, newRoomId, newStart, newEnd));
                } else if ("EXAM_SESSION".equals(ownerType)) {
                    examSessionService.reschedule(ownerId, newRoomId, newStart, newEnd);
                } else {
                    throw new IllegalArgumentException("This occupation cannot be moved.");
                }
                Web.flash(request, "success", Messages.get("scheduling.occupationMoved"));
            } catch (RuntimeException exception) {
                Web.flash(request, "error", Messages.get("scheduling.cannotMove",
                        refusalReason(exception)));
            }
            String returnRoom = Web.param(request, "returnRoom");
            Web.redirect(request, response, LIST_PATH + "?section=availability"
                    + (returnRoom != null && !returnRoom.isBlank()
                            ? "&room=" + returnRoom
                            : ""));
            return;
        }

        if (!"createRoom".equals(action)) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("error.unknownAction"));
            return;
        }

        Map<String, String> form = Web.form(request, "code", "name", "capacity", "rowLengths", "aisleAfterColumns", "blockedSeats", "owningUnitId");
        Map<String, String> errors = Web.errors();

        if (form.get("code").isBlank()) {
            errors.put("roomCode", Messages.get("scheduling.enterCode"));
        }
        if (form.get("name").isBlank()) {
            errors.put("roomName", Messages.get("scheduling.enterName"));
        }

        int capacity = 0;
        RoomLayout layout = null;
        if (!form.get("rowLengths").isBlank()) {
            try {
                layout = RoomLayout.configured(
                        RoomLayout.parseRowLengths(form.get("rowLengths")),
                        RoomLayout.parseNumberSet(form.get("aisleAfterColumns")),
                        RoomLayout.parseNumberSet(form.get("blockedSeats")));
            } catch (IllegalArgumentException exception) {
                errors.put("form", ErrorMessages.of(exception));
            }
        } else {
            try {
                capacity = Integer.parseInt(form.get("capacity"));
                if (capacity < 1) {
                    errors.put("roomCapacity", Messages.get("scheduling.enterCapacity"));
                }
            } catch (NumberFormatException exception) {
                errors.put("roomCapacity", Messages.get("scheduling.enterCapacity"));
            }
        }

        if (!errors.isEmpty()) {
            renderError(request, response, form, errors);
            return;
        }

        try {
            String owningUnitId = validUnitId(form.get("owningUnitId"));
            Room room = layout == null
                    ? roomService.create(form.get("code"), form.get("name"), capacity,
                            owningUnitId)
                    : roomService.create(form.get("code"), form.get("name"), layout,
                            owningUnitId);
            Web.flash(request, "success", Messages.get("scheduling.roomCreated", room.code()));
            Web.redirect(request, response, LIST_PATH + "?section=room&roomId=" + Web.param(request, "roomId"));
        } catch (IllegalArgumentException exception) {
            errors.putIfAbsent("form", ErrorMessages.of(exception));
            renderError(request, response, form, errors);
        }
    }

    /** Owning unit of a room, null when unattached, checked in the tree. */
    private String validUnitId(String unitId) {
        if (unitId == null || unitId.isBlank()) {
            return null;
        }
        String trimmed = unitId.trim();
        boolean known = false;
        try {
            known = hierarchyService != null
                    && hierarchyService.getById(trimmed).isPresent();
        } catch (RuntimeException exception) {
            known = false;
        }
        if (!known) {
            throw new IllegalArgumentException(
                    Messages.get("scheduling.roomUnitUnknown"));
        }
        return trimmed;
    }

    /**
     * @brief Returns the display label of an institution unit, prefixed by its parent name when known.
     * @param unitId id of the unit, possibly null
     * @return parent and unit names, or empty when unknown
     */
    private String unitLabel(String unitId) {
        if (unitId == null || hierarchyService == null) {
            return "";
        }
        try {
            return hierarchyService.getById(unitId)
                    .map(unit -> unit.parentId() == null ? unit.name()
                            : hierarchyService.getById(unit.parentId())
                                    .map(parent -> parent.name() + " / "
                                            + unit.name())
                                    .orElse(unit.name()))
                    .orElse("");
        } catch (RuntimeException exception) {
            return "";
        }
    }

    /**
     * @brief Parses the room layout fields of the request.
     * @param request current request
     * @return the configured room layout
     */
    private RoomLayout parseLayout(HttpServletRequest request) {
        return RoomLayout.configured(
                RoomLayout.parseRowLengths(Web.param(request, "rowLengths")),
                RoomLayout.parseNumberSet(Web.param(request, "aisleAfterColumns")),
                RoomLayout.parseNumberSet(Web.param(request, "blockedSeats")));
    }

    /** Adds one course to the timetable that repeats every week. */
    /** A course runs in the day, at least one hour: 07:00 to 19:00. */
    private void checkReasonableHours(java.time.LocalTime startTime,
            java.time.LocalTime endTime) {
        if (!endTime.isAfter(startTime)
                || startTime.isBefore(java.time.LocalTime.of(7, 0))
                || endTime.isAfter(java.time.LocalTime.of(19, 0))
                || java.time.Duration.between(startTime, endTime).toMinutes() < 60) {
            throw new IllegalArgumentException(
                    Messages.get("scheduling.unreasonableHours"));
        }
    }

    /** The room must hold every student of the class. */
    private void checkRoomCapacity(UUID offeringId, UUID roomId) {
        if (groupEnrollmentService == null || courseOfferingService == null
                || roomService == null) {
            return;
        }
        var offering = courseOfferingService.findById(offeringId).orElse(null);
        var room = roomService.findById(roomId).orElse(null);
        if (offering == null || room == null) {
            return;
        }
        long students = offering.groupIds().stream()
                .flatMap(groupId -> groupEnrollmentService
                        .listByGroupAndPeriod(groupId, offering.academicPeriodId()).stream())
                .mapToLong(enrollment -> enrollment.studentId())
                .distinct()
                .count();
        if (students > room.capacity()) {
            throw new IllegalArgumentException(Messages.get("scheduling.roomTooSmall",
                    room.code(), room.capacity(), students));
        }
    }

    /**
     * @brief Creates a weekly teaching pattern after hour, capacity and conflict checks, flashing the outcome and redirecting.
     * @param request current request
     * @param response current response
     * @throws IOException when the redirect cannot be written
     */
    private void planWeekly(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        try {
            UUID offeringId = UUID.fromString(Web.param(request, "offeringId"));
            UUID roomId = UUID.fromString(Web.param(request, "roomId"));
            DayOfWeek dayOfWeek = DayOfWeek.valueOf(Web.param(request, "dayOfWeek"));
            java.time.LocalTime startTime = java.time.LocalTime.parse(Web.param(request, "startsAt"));
            java.time.LocalTime endTime = java.time.LocalTime.parse(Web.param(request, "endsAt"));
            checkReasonableHours(startTime, endTime);
            checkRoomCapacity(offeringId, roomId);
            var assignments = teachingAssignmentService.findByOffering(offeringId);
            if (assignments.isEmpty()) {
                Web.flash(request, "error", Messages.get("scheduling.weeklyNoTeacher"));
                redirectBackToPlan(request, response);
                return;
            }
            long teacherId = assignments.get(0).teacherPersonId();
            String conflict = weeklyConflict(offeringId, roomId, teacherId, dayOfWeek,
                    startTime, endTime);
            if (conflict != null) {
                Web.flash(request, "error", conflict);
                redirectBackToPlan(request, response);
                return;
            }
            teachingPatternService.create(new CreateTeachingPatternCommand(
                    offeringId, roomId, dayOfWeek, startTime, endTime,
                    Web.currentUser(request).getUsername()));
            Web.flash(request, "success", Messages.get("scheduling.weeklyPlanned"));
            Web.redirect(request, response, LIST_PATH + "?section=plan");
        } catch (RuntimeException exception) {
            String reason = refusalReason(exception);
            Web.flash(request, "error", reason.startsWith("Impossible") || reason.startsWith("Salle trop petite") || reason.startsWith("Room too small")
                    ? reason
                    : Messages.get("scheduling.cannotPlan", reason));
            redirectBackToPlan(request, response);
        }
    }

    /**
     * @brief Redirects back to the plan section keeping the entered plan values in the query string.
     * @param request current request
     * @param response current response
     * @throws IOException when the redirect cannot be written
     */
    private void redirectBackToPlan(HttpServletRequest request,
            HttpServletResponse response) throws IOException {
        StringBuilder back = new StringBuilder(LIST_PATH + "?section=plan");
        for (String field : PLAN_FIELDS) {
            String value = Web.param(request, field);
            if (value != null && !value.isBlank()) {
                back.append('&').append(field).append('=').append(
                        URLEncoder.encode(value, StandardCharsets.UTF_8));
            }
        }
        Web.redirect(request, response, back.toString());
    }

    /** Simple refusal sentence when the weekly slot is already taken, else null. */
    private String weeklyConflict(UUID offeringId, UUID roomId, long teacherId,
            DayOfWeek dayOfWeek, java.time.LocalTime startTime,
            java.time.LocalTime endTime) {
        if (teachingPatternService == null || periodService == null
                || courseOfferingService == null) {
            return null;
        }
        boolean anyOverlap = teachingPatternService.findAll().stream()
                .anyMatch(pattern -> pattern.dayOfWeek() == dayOfWeek
                        && pattern.startTime().isBefore(endTime)
                        && startTime.isBefore(pattern.endTime()));
        if (!anyOverlap) {
            return null;
        }
        Map<UUID, CourseOffering> offerings = new HashMap<>();
        for (var period : periodService.listAll()) {
            for (var offering : courseOfferingService.findByPeriod(period.id())) {
                offerings.put(offering.id(), offering);
            }
        }
        CourseOffering wanted = offerings.get(offeringId);
        for (TeachingPattern pattern : teachingPatternService.findAll()) {
            if (pattern.dayOfWeek() != dayOfWeek
                    || !pattern.startTime().isBefore(endTime)
                    || !startTime.isBefore(pattern.endTime())) {
                continue;
            }
            CourseOffering other = offerings.get(pattern.courseOfferingId());
            if (other == null) {
                continue;
            }
            String otherCourse = courseService.get(other.courseId()).title();
            if (pattern.roomId().equals(roomId)) {
                return Messages.get("scheduling.weeklyRoomConflict", otherCourse);
            }
            if (wanted != null && other.groupIds().stream()
                    .anyMatch(wanted.groupIds()::contains)) {
                return Messages.get("scheduling.weeklyClassConflict", otherCourse);
            }
            boolean sameTeacher = teachingAssignmentService != null
                    && teachingAssignmentService
                    .findByOffering(other.id()).stream()
                    .anyMatch(a -> a.teacherPersonId() == teacherId);
            if (sameTeacher) {
                return Messages.get("scheduling.weeklyTeacherConflict", otherCourse);
            }
        }
        return null;
    }

    /** Rooms visible to this account: a scoped account only sees its unit subtree (issue #314). */
    private List<Room> visibleRooms(HttpServletRequest request)
    {
        String scope = Web.currentUser(request) == null ? null
                : Web.currentUser(request).getScopeUnitId();
        return scopedRooms(roomService.findAll(), scope, unitScopeService);
    }

    /**
     * @brief Filters rooms to those visible within a unit scope.
     * @param rooms rooms to filter
     * @param scopeUnitId id of the scope unit, null for no scope
     * @param scopes service deciding whether a unit is in scope
     * @return the visible rooms, or all rooms when no scope applies
     */
    static List<Room> scopedRooms(List<Room> rooms, String scopeUnitId, UnitScopeService scopes)
    {
        if (scopeUnitId == null || scopes == null)
        {
            return rooms;
        }
        return rooms.stream()
                .filter(room -> room.owningUnitId() == null
                        || scopes.unitInScope(room.owningUnitId(), scopeUnitId))
                .toList();
    }

    /**
     * @brief Renders the scheduling view of the requested section with rooms, bookings, timetable, availability and plan data.
     * @param request current request
     * @param response current response
     * @param roomForm submitted room form values
     * @param roomErrors room form validation errors
     * @param section section to render
     * @param groupId selected group id, if any
     * @param unitId selected unit id, if any
     * @param selectId selected tree node id, if any
     * @param roomId selected room id, if any
     * @param teacherId selected teacher id, if any
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
     */
    private void render(HttpServletRequest request, HttpServletResponse response,
            Map<String, String> roomForm, Map<String, String> roomErrors,
            String section, String groupId, String unitId, String selectId, String roomId,
            String teacherId)
            throws ServletException, IOException {
        var allRooms = visibleRooms(request);

        Map<UUID, String> roomCodes = allRooms.stream()
                .collect(Collectors.toMap(Room::id, Room::code));

        // The service has no bulk slot query yet. The list is small, so one
        // lookup per booking keeps the resource labels accurate for now.
        var allBookings = bookingService.findAll();
        List<BookingRow> bookings = allBookings.stream()
                .map(booking -> new BookingRow(
                        booking.id().toString(),
                        BookingPresentation.ownerLabel(booking.ownerType()),
                        BookingPresentation.resources(
                                bookingService.findSlotsByBookingId(booking.id()), roomCodes),
                        Web.moment(booking.startsAt()),
                        Web.moment(booking.endsAt()),
                        booking.status() == BookingStatus.ACTIVE))
                .toList();

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        DateTimeFormatter upcomingDayFormat =
                DateTimeFormatter.ofPattern("EEE dd MMM", Messages.current());
        DateTimeFormatter upcomingTimeFormat = DateTimeFormatter.ofPattern("HH:mm");
        Map<UUID, String> courseCache = new HashMap<>();
        Map<UUID, List<UpcomingBooking>> upcomingByRoom = new HashMap<>();
        allBookings.stream()
                .filter(booking -> booking.status() == BookingStatus.ACTIVE)
                .filter(booking -> booking.endsAt().isAfter(now))
                .sorted(java.util.Comparator.comparing(Booking::startsAt))
                .forEach(booking ->
                {
                    var slots = bookingService.findSlotsByBookingId(booking.id());
                    UUID roomSlot = null;
                    String groupLabel = null;
                    for (var slot : slots)
                    {
                        if ("ROOM".equals(slot.resourceType()))
                        {
                            roomSlot = slot.resourceId();
                        }
                        if ("STUDENT_GROUP".equals(slot.resourceType()))
                        {
                            groupLabel = studentGroupRepository.findById(slot.resourceId())
                                    .map(StudentGroup::name)
                                    .orElse(null);
                        }
                    }
                    if (roomSlot == null)
                    {
                        return;
                    }
                    List<UpcomingBooking> roomUpcoming = upcomingByRoom.computeIfAbsent(
                            roomSlot, key -> new ArrayList<>());
                    if (roomUpcoming.size() >= 3)
                    {
                        return;
                    }
                    var start = booking.startsAt().atZoneSameInstant(Web.INSTITUTION_ZONE);
                    var end = booking.endsAt().atZoneSameInstant(Web.INSTITUTION_ZONE);
                    String detail = groupLabel != null
                            ? groupLabel
                            : BookingPresentation.ownerLabel(booking.ownerType());
                    String course = courseLabel(booking, courseCache);
                    if (!course.isBlank())
                    {
                        detail = course + " — " + detail;
                    }
                    roomUpcoming.add(new UpcomingBooking(
                            start.format(upcomingDayFormat) + " "
                                    + start.format(upcomingTimeFormat) + "-"
                                    + end.format(upcomingTimeFormat),
                            detail,
                            !start.toOffsetDateTime().isAfter(now)));
                });

        List<RoomRow> rooms = allRooms.stream()
                .map(room -> new RoomRow(room.id().toString(), room.code(), room.name(),
                        room.capacity(), room.active(),
                        upcomingByRoom.getOrDefault(room.id(), List.of()),
                        room.hasConfiguredLayout(),
                        room.hasConfiguredLayout() ? room.layout().rowLengthsText() : "",
                        room.hasConfiguredLayout() ? room.layout().aisleAfterColumnsText() : "",
                        room.hasConfiguredLayout() ? room.layout().blockedSeatsText() : "")
                        .withUnit(room.owningUnitId(), unitLabel(room.owningUnitId())))
                .toList();

        RoomRow detailRoom = null;
        String roomQuery = Web.param(request, "q");
        String roomStatus = Web.param(request, "status");
        String roomMinCapacity = Web.param(request, "minCapacity");
        String roomUnitId = Web.param(request, "owningUnitId");
        int roomPage = 1;
        int roomTotalPages = 1;
        int roomTotal = rooms.size();
        if ("room".equals(section))
        {
            String wanted = Web.param(request, "roomId");
            detailRoom = rooms.stream().filter(room -> room.getId().equals(wanted))
                    .findFirst().orElse(null);
            if (detailRoom == null)
            {
                section = "rooms";
            }
        }
        if ("rooms".equals(section))
        {
            String query = roomQuery == null ? "" : roomQuery.trim().toLowerCase();
            int minCapacity = 0;
            try { minCapacity = Integer.parseInt(roomMinCapacity); }
            catch (RuntimeException ignored) { }
            int minimum = minCapacity;
            List<RoomRow> filtered = rooms.stream()
                    .filter(room -> query.isBlank()
                            || (room.getCode() + " " + room.getName()).toLowerCase().contains(query))
                    .filter(room -> roomStatus == null || roomStatus.isBlank()
                            || ("active".equals(roomStatus) && room.isActive())
                            || ("inactive".equals(roomStatus) && !room.isActive()))
                    .filter(room -> room.getCapacity() >= minimum)
                    .filter(room -> roomUnitId == null || roomUnitId.isBlank()
                            || roomUnitId.equals(room.getOwningUnitId()))
                    .toList();
            roomTotal = filtered.size();
            roomTotalPages = Math.max(1, (roomTotal + 11) / 12);
            try { roomPage = Integer.parseInt(Web.param(request, "page")); }
            catch (RuntimeException ignored) { }
            roomPage = Math.min(roomTotalPages, Math.max(1, roomPage));
            int from = (roomPage - 1) * 12;
            rooms = filtered.subList(from, Math.min(filtered.size(), from + 12));
        }

        List<TreeNode> tree = new ArrayList<>();
        Map<String, List<StudentGroup>> groupsByUnit = Map.of();
        if ("timetable".equals(section)) {
            try {
                groupsByUnit = groupsByUnit();
                for (OrganizationalUnit root : hierarchyService.getRoots()) {
                    tree.add(buildNode(root, groupsByUnit));
                }
            } catch (NotInitializedException exception) {
                tree = new ArrayList<>();
                groupsByUnit = Map.of();
            }
        }

        String selectedGroup = "";
        String selectedTeacher = "";
        long selectedTeacherId = 0;
        String selectedTimetableRoom = "";
        UUID selectedTimetableRoomUuid = null;
        List<TeacherRow> teachers = List.of();
        List<TimetableDay> timetableDays = new ArrayList<>();
        if ("timetable".equals(section) || "teachers".equals(section)
                || "roomTimetable".equals(section)) {
            teachers = teacherRows();
            Set<UUID> selectedGroupIds = new HashSet<>();
            try {
                if ("timetable".equals(section) && groupId != null && !groupId.isBlank()) {
                    UUID groupUuid = UUID.fromString(groupId);
                    selectedGroupIds.add(groupUuid);
                    selectedGroup = studentGroupRepository.findById(groupUuid)
                            .map(StudentGroup::name)
                            .orElse(Messages.get("scheduling.unknownClass"));
                } else if ("timetable".equals(section) && unitId != null && !unitId.isBlank()) {
                    collectGroupIds(unitId, groupsByUnit, selectedGroupIds);
                    selectedGroup = hierarchyService.getById(unitId)
                            .map(OrganizationalUnit::name)
                            .orElse("");
                }

            } catch (IllegalArgumentException | NotInitializedException exception) {
                selectedGroup = "";
                selectedGroupIds.clear();
            }

            selectedTeacherId = "teachers".equals(section) ? parseTeacherId(teacherId) : 0;
            if (selectedTeacherId > 0) {
                long wantedTeacherId = selectedTeacherId;
                selectedTeacher = teachers.stream()
                        .filter(teacher -> teacher.getId() == wantedTeacherId)
                        .map(TeacherRow::getName)
                        .findFirst()
                        .orElse("");
                if (selectedTeacher.isBlank()) {
                    selectedTeacherId = 0;
                } else {
                    selectedGroup = "";
                }
            }

            if ("roomTimetable".equals(section) && roomId != null && !roomId.isBlank()) {
                try {
                    UUID wantedRoomId = UUID.fromString(roomId);
                    var selectedRoom = allRooms.stream()
                            .filter(room -> room.id().equals(wantedRoomId))
                            .findFirst();
                    if (selectedRoom.isPresent()) {
                        selectedTimetableRoomUuid = wantedRoomId;
                        selectedTimetableRoom = selectedRoom.get().code()
                                + " - " + selectedRoom.get().name();
                        selectedGroup = "";
                        selectedTeacher = "";
                    }
                } catch (IllegalArgumentException exception) {
                    selectedTimetableRoomUuid = null;
                    selectedTimetableRoom = "";
                }
            }

            if (!selectedGroup.isBlank() || !selectedTeacher.isBlank()
                    || !selectedTimetableRoom.isBlank()) {
                LocalDate monday = Web.today().with(DayOfWeek.MONDAY);
                DateTimeFormatter dayFormat = DateTimeFormatter.ofPattern("EEEE d MMMM", Messages.current());

                Map<LocalDate, List<TimetableBlock>> byDay = new HashMap<>();
                Map<UUID, CourseOffering> offerings = new HashMap<>();
                for (var period : periodService.listAll()) {
                    for (var offering : courseOfferingService.findByPeriod(period.id())) {
                        offerings.put(offering.id(), offering);
                    }
                }
                Map<UUID, Course> courses = courseService.list().stream()
                        .collect(Collectors.toMap(Course::id, course -> course));
                Map<UUID, Room> roomsById = allRooms.stream()
                    .collect(Collectors.toMap(Room::id, room -> room));

                Map<UUID, Set<Long>> teacherIdsByOffering = new HashMap<>();
                if (!selectedTeacher.isBlank()) {
                    for (UUID offeringId : offerings.keySet()) {
                        teacherIdsByOffering.put(offeringId,
                                teachingAssignmentService.findByOffering(offeringId).stream()
                                        .map(assignment -> assignment.teacherPersonId())
                                        .collect(Collectors.toSet()));
                    }
                }

                for (int i = 0; i < 6; i++) {
                    LocalDate day = monday.plusDays(i);
                    List<TeachingSession> sessions = teachingSessionService.findByDay(day);
                    List<TimetableBlock> blocks = !selectedTeacher.isBlank()
                            ? TimetablePresentation.sessionsForTeacher(sessions,
                                    selectedTeacherId, teacherIdsByOffering,
                                    offerings, courses, roomsById)
                            : !selectedTimetableRoom.isBlank()
                                    ? TimetablePresentation.sessionsForRoom(sessions,
                                            selectedTimetableRoomUuid, offerings, courses, roomsById)
                                    : TimetablePresentation.sessionsForGroups(
                                            sessions, selectedGroupIds, offerings, courses, roomsById);
                    byDay.put(day, blocks);
                }

                List<TimetableDay> weeklyDays = weeklyTimetableDays(selectedGroupIds,
                        selectedTeacherId, selectedTimetableRoomUuid, allRooms);
                for (int i = 0; i < 6; i++) {
                    LocalDate day = monday.plusDays(i);
                    List<TimetableBlock> blocks = new ArrayList<>(
                            byDay.getOrDefault(day, List.of()));
                    if (i < weeklyDays.size()) {
                        for (TimetableBlock weekly : weeklyDays.get(i).getBlocks()) {
                            boolean duplicate = blocks.stream().anyMatch(block ->
                                    block.getCourseLabel().equals(weekly.getCourseLabel())
                                    && block.getTimeLabel().equals(weekly.getTimeLabel())
                                    && block.getRoomLabel().equals(weekly.getRoomLabel()));
                            if (!duplicate) {
                                blocks.add(weekly);
                            }
                        }
                    }
                    timetableDays.add(new TimetableDay(day.format(dayFormat), blocks));
                }
            }
        }

        String availabilityRange = "";
        boolean noRoomAvailable = false;
        String selectedRoomId = "";
        String selectedRoomLabel = "";
        List<RoomCalendarDay> roomCalendar = new ArrayList<>();
        AvailabilityNavigation availabilityNavigation =
                new AvailabilityNavigation("", "", "", "", "");
        if ("availability".equals(section)) {
            LocalDate selectedDay = Web.today();
            String dayParam = Web.param(request, "day");
            if (dayParam != null && !dayParam.isBlank()) {
                try {
                    selectedDay = LocalDate.parse(dayParam);
                } catch (DateTimeParseException ignored) {
                    selectedDay = Web.today();
                }
            }
            LocalDate monday = selectedDay.with(DayOfWeek.MONDAY);
            DateTimeFormatter dayFormat = DateTimeFormatter.ofPattern("EEEE d MMMM", Messages.current());
            DateTimeFormatter timeFormat = DateTimeFormatter.ofPattern("HH:mm");

            OffsetDateTime rangeStart = null;
            OffsetDateTime rangeEnd = null;
            String fromParam = Web.param(request, "from");
            String toParam = Web.param(request, "to");
            if (fromParam != null && !fromParam.isBlank()
                    && toParam != null && !toParam.isBlank()) {
                try {
                    rangeStart = Web.parseLocal(fromParam);
                    rangeEnd = Web.parseLocal(toParam);
                    availabilityRange = rangeStart.atZoneSameInstant(Web.INSTITUTION_ZONE).format(dayFormat) + ", "
                            + rangeStart.atZoneSameInstant(Web.INSTITUTION_ZONE).format(timeFormat) + " - " + rangeEnd.atZoneSameInstant(Web.INSTITUTION_ZONE).format(timeFormat);
                } catch (DateTimeParseException exception) {
                    rangeStart = null;
                    rangeEnd = null;
                    availabilityRange = "";
                }
            }

            UUID selectedRoomUuid = null;
            if (roomId != null && !roomId.isBlank()) {
                try {
                    selectedRoomUuid = UUID.fromString(roomId);
                } catch (IllegalArgumentException exception) {
                    selectedRoomUuid = null;
                }
            }
            if (selectedRoomUuid != null) {
                UUID wanted = selectedRoomUuid;
                selectedRoomLabel = allRooms.stream()
                        .filter(room -> room.id().equals(wanted))
                        .map(room -> room.code() + " - " + room.name())
                        .findFirst()
                        .orElse("");
                if (selectedRoomLabel.isEmpty()) {
                    selectedRoomUuid = null;
                } else {
                    selectedRoomId = wanted.toString();
                }
            }

            Set<UUID> visibleRooms = new HashSet<>();
            for (Room room : allRooms) {
                if (room.active()) {
                    if (selectedRoomUuid != null && !room.id().equals(selectedRoomUuid)) {
                        continue;
                    }
                    if (rangeStart != null
                            && !bookingService.isAvailable("ROOM", room.id(), rangeStart, rangeEnd)) {
                        continue;
                    }
                    visibleRooms.add(room.id());
                }
            }
            noRoomAvailable = rangeStart != null && visibleRooms.isEmpty();

            Map<LocalDate, List<RoomCalendarBlock>> byDay = new HashMap<>();
            var sortedBookings = bookingService.findAll().stream()
                    .filter(booking -> booking.status() == BookingStatus.ACTIVE)
                    .sorted(java.util.Comparator.comparing(booking -> booking.startsAt()))
                    .toList();
            for (var booking : sortedBookings) {
                LocalDate day = booking.startsAt().atZoneSameInstant(Web.INSTITUTION_ZONE).toLocalDate();
                if (day.isBefore(monday) || day.isAfter(monday.plusDays(5))) {
                    continue;
                }
                var slots = bookingService.findSlotsByBookingId(booking.id());
                UUID roomIdSlot = null;
                String occupant = null;
                for (var slot : slots) {
                    if ("ROOM".equals(slot.resourceType())) {
                        roomIdSlot = slot.resourceId();
                    }
                    if ("STUDENT_GROUP".equals(slot.resourceType())) {
                        occupant = studentGroupRepository.findById(slot.resourceId())
                                .map(StudentGroup::name)
                                .orElse(null);
                    }
                }
                if (roomIdSlot == null || !visibleRooms.contains(roomIdSlot)) {
                    continue;
                }
                if (occupant == null) {
                    occupant = BookingPresentation.ownerLabel(booking.ownerType());
                }
                var localStart = booking.startsAt().atZoneSameInstant(Web.INSTITUTION_ZONE);
                var localEnd = booking.endsAt().atZoneSameInstant(Web.INSTITUTION_ZONE);
                int startMinutes = localStart.getHour() * 60 + localStart.getMinute();
                int endMinutes = localEnd.getHour() * 60 + localEnd.getMinute();
                if (endMinutes <= 7 * 60 || startMinutes >= 19 * 60) {
                    continue;
                }
                startMinutes = Math.max(startMinutes, 7 * 60);
                endMinutes = Math.min(endMinutes, 19 * 60);
                String top = String.format(Locale.US, "%.1f", (startMinutes - 7 * 60) * 100.0 / 720);
                String height = String.format(Locale.US, "%.1f", (endMinutes - startMinutes) * 100.0 / 720);
                byDay.computeIfAbsent(day, key -> new ArrayList<>())
                        .add(new RoomCalendarBlock(roomCodes.get(roomIdSlot), occupant,
                                localStart.format(timeFormat) + " - "
                                        + localEnd.format(timeFormat),
                                top, height, courseLabel(booking, courseCache),
                                booking.ownerType(), booking.ownerId().toString(),
                                booking.id().toString(), roomIdSlot.toString(),
                                day.toString()));
            }

            weeklyBlocksInAvailability(byDay, monday, visibleRooms, roomCodes);

            for (int i = 0; i < 6; i++) {
                LocalDate day = monday.plusDays(i);
                roomCalendar.add(new RoomCalendarDay(day.format(dayFormat),
                        byDay.getOrDefault(day, List.of()), day.toString(),
                        day.equals(selectedDay)));
            }
            availabilityNavigation = new AvailabilityNavigation(
                    selectedDay.toString(),
                    selectedDay.format(dayFormat),
                    monday.format(dayFormat) + " - " + monday.plusDays(5).format(dayFormat),
                    availabilityUrl(selectedRoomId, selectedDay.minusDays(1)),
                    availabilityUrl(selectedRoomId, selectedDay.plusDays(1)));
        }

        String selectionTitle = "";
        List<TreeNode> selection = new ArrayList<>();
        if ("timetable".equals(section) && selectId != null && !selectId.isBlank()) {
            try {
                var parent = hierarchyService.getById(selectId);
                if (parent.isPresent()) {
                    selectionTitle = parent.get().name();
                    Map<String, List<StudentGroup>> byUnit = groupsByUnit();
                    for (OrganizationalUnit child : hierarchyService.getChildren(selectId)) {
                        selection.add(buildNode(child, byUnit));
                    }
                    for (StudentGroup group : byUnit.getOrDefault(selectId, List.of())) {
                        selection.add(classNode(group));
                    }
                }
            } catch (NotInitializedException exception) {
                selectionTitle = "";
                selection = new ArrayList<>();
            }
        }

        String treeHtml = TreeHtml.render(tree, request.getContextPath());

        List<OfferingRow> offerings = new ArrayList<>();
        if ("plan".equals(section)) {
            Map<Long, String> periodLabels = CatalogLabels.periodLabels(periodService.listAll());
            teachers = teacherRows();
            for (var period : periodService.listAll()) {
                for (var offering : courseOfferingService.findByPeriod(period.id())) {
                    String teacherName = teachingAssignmentService == null ? ""
                            : teachingAssignmentService
                            .findByOffering(offering.id()).stream().findFirst()
                            .flatMap(a -> peopleService.findById(a.teacherPersonId()))
                            .map(person -> person.firstName() + " " + person.lastName())
                            .orElse("");
                    offerings.add(new OfferingRow(offering.id().toString(),
                            offeringLabel(offering, periodLabels), teacherName));
                }
            }
            String previewOfferingId = Web.param(request, "offeringId");
            Set<UUID> previewGroups = null;
            if (previewOfferingId != null && !previewOfferingId.isBlank()) {
                try {
                    previewGroups = courseOfferingService
                            .findById(UUID.fromString(previewOfferingId))
                            .map(offering -> Set.copyOf(offering.groupIds()))
                            .orElse(Set.of());
                } catch (IllegalArgumentException exception) {
                    previewGroups = Set.of();
                }
            }
            timetableDays = weeklyTimetableDays(previewGroups, 0, null, allRooms);
        }

        SchedulingView view = new SchedulingView(rooms, bookings,
                Web.canWrite(request, authorizationService, RoleCatalog.SCHEDULING_WRITE),
                roomForm, roomErrors, section, tree, selectedGroup, timetableDays,
                treeHtml, selectionTitle, selection, roomCalendar, availabilityRange,
                noRoomAvailable, selectedRoomId, selectedRoomLabel, offerings,
                availabilityNavigation, teachers, selectedTeacher, selectedTimetableRoom)
                .withRoomList(detailRoom, roomQuery, roomStatus, roomMinCapacity,
                        roomUnitId, unitLabel(roomUnitId), roomPage, roomTotalPages,
                        roomTotal);

        if ("plan".equals(section)) {
            Map<String, String> planForm = new HashMap<>();
            for (String field : PLAN_FIELDS) {
                String value = Web.param(request, field);
                if (value != null && !value.isBlank()) {
                    planForm.put(field, value);
                }
            }
            String offeringLabel = offerings.stream()
                    .filter(row -> row.getId().equals(planForm.get("offeringId")))
                    .map(OfferingRow::getLabel)
                    .findFirst().orElse("");
            String roomLabel = roomService.findAll().stream()
                    .filter(room -> room.id().toString().equals(planForm.get("roomId")))
                    .map(room -> room.code() + " - " + room.name())
                    .findFirst().orElse("");
            view.withPlanForm(planForm, offeringLabel, roomLabel);
        }

        String headerName = !selectedTeacher.isBlank() ? selectedTeacher
                : !selectedTimetableRoom.isBlank() ? selectedTimetableRoom
                : selectedGroup;
        String initials = java.util.Arrays.stream(headerName.split("\\s+"))
                .filter(word -> !word.isBlank())
                .limit(2)
                .map(word -> word.substring(0, 1).toUpperCase(Locale.ROOT))
                .collect(Collectors.joining());
        int courseCount = timetableDays.stream()
                .mapToInt(day -> day.getBlocks().size()).sum();
        int totalMinutes = timetableDays.stream()
                .flatMap(day -> day.getBlocks().stream())
                .mapToInt(block -> {
                    String[] parts = block.getTimeLabel().split(" - ");
                    if (parts.length != 2) {
                        return 0;
                    }
                    return (int) java.time.Duration.between(
                            java.time.LocalTime.parse(parts[0]),
                            java.time.LocalTime.parse(parts[1])).toMinutes();
                }).sum();
        String hoursLabel = totalMinutes % 60 == 0
                ? (totalMinutes / 60) + " h"
                : (totalMinutes / 60) + " h " + (totalMinutes % 60);
        view.withTimetableHeader(initials, courseCount, hoursLabel);

        Views.render(request, response, view);

    }

    /** Six columns, Monday to Saturday, the same timetable every week. */
    private List<TimetableDay> weeklyTimetableDays(Set<UUID> groupIds,
            long teacherId, UUID roomId, List<Room> allRooms) {
        Map<UUID, CourseOffering> offerings = new HashMap<>();
        for (var period : periodService.listAll()) {
            for (var offering : courseOfferingService.findByPeriod(period.id())) {
                offerings.put(offering.id(), offering);
            }
        }
        Map<UUID, Course> courses = courseService.list().stream()
                .collect(Collectors.toMap(Course::id, course -> course));
        Map<UUID, Room> roomsById = allRooms.stream()
                .collect(Collectors.toMap(Room::id, room -> room));
        Map<UUID, Set<Long>> teacherIdsByOffering = new HashMap<>();
        if (teacherId > 0) {
            for (UUID offeringId : offerings.keySet()) {
                teacherIdsByOffering.put(offeringId,
                        teachingAssignmentService.findByOffering(offeringId).stream()
                                .map(assignment -> assignment.teacherPersonId())
                                .collect(Collectors.toSet()));
            }
        }
        List<TeachingPattern> patterns = teachingPatternService == null
                ? List.of() : teachingPatternService.findAll();
        Map<UUID, String> detailByOffering = new HashMap<>();
        for (CourseOffering offering : offerings.values()) {
            List<String> groups = new ArrayList<>();
            for (UUID gid : offering.groupIds()) {
                studentGroupRepository.findById(gid)
                        .ifPresent(group -> groups.add(group.name()));
            }
            String teacherName = teachingAssignmentService == null ? ""
                    : teachingAssignmentService.findByOffering(offering.id()).stream()
                            .findFirst()
                            .flatMap(a -> peopleService.findById(a.teacherPersonId()))
                            .map(person -> person.firstName() + " " + person.lastName())
                            .orElse("");
            String detail = teacherId > 0 ? String.join(", ", groups)
                    : roomId != null
                            ? (teacherName + " · " + String.join(", ", groups)).trim()
                            : teacherName;
            detailByOffering.put(offering.id(), detail);
        }
        DateTimeFormatter dayFormat =
                DateTimeFormatter.ofPattern("EEEE", Messages.current());
        List<TimetableDay> days = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            DayOfWeek dayOfWeek = DayOfWeek.MONDAY.plus(i);
            List<TeachingPattern> dayPatterns = patterns.stream()
                    .filter(pattern -> pattern.dayOfWeek() == dayOfWeek)
                    .toList();
            List<TimetableBlock> blocks = teacherId > 0
                    ? TimetablePresentation.patternsForTeacher(dayPatterns, teacherId,
                            teacherIdsByOffering, offerings, courses, roomsById, detailByOffering)
                    : roomId != null
                            ? TimetablePresentation.patternsForRoom(dayPatterns, roomId,
                                    offerings, courses, roomsById, detailByOffering)
                            : groupIds == null
                                    ? TimetablePresentation.patternsAll(dayPatterns,
                                            offerings, courses, roomsById, detailByOffering)
                                    : TimetablePresentation.patternsForGroups(dayPatterns,
                                            groupIds, offerings, courses, roomsById, detailByOffering);
            String label = dayFormat.format(dayOfWeek);
            days.add(new TimetableDay(
                    Character.toUpperCase(label.charAt(0)) + label.substring(1), blocks,
                    dayOfWeek == LocalDate.now(ZoneOffset.UTC).getDayOfWeek()));
        }
        return days;
    }

    /** Weekly courses occupy their room every week, so availability shows them. */
    private void weeklyBlocksInAvailability(
            Map<LocalDate, List<RoomCalendarBlock>> byDay, LocalDate monday,
            Set<UUID> visibleRooms, Map<UUID, String> roomCodes) {
        if (teachingPatternService == null) {
            return;
        }
        Map<UUID, CourseOffering> offerings = new HashMap<>();
        for (var period : periodService.listAll()) {
            for (var offering : courseOfferingService.findByPeriod(period.id())) {
                offerings.put(offering.id(), offering);
            }
        }
        for (TeachingPattern pattern : teachingPatternService.findAll()) {
            if (!visibleRooms.contains(pattern.roomId())) {
                continue;
            }
            CourseOffering offering = offerings.get(pattern.courseOfferingId());
            if (offering == null) {
                continue;
            }
            int startMinutes = pattern.startTime().getHour() * 60
                    + pattern.startTime().getMinute();
            int endMinutes = pattern.endTime().getHour() * 60
                    + pattern.endTime().getMinute();
            if (endMinutes <= 7 * 60 || startMinutes >= 19 * 60) {
                continue;
            }
            startMinutes = Math.max(startMinutes, 7 * 60);
            endMinutes = Math.min(endMinutes, 19 * 60);
            String top = String.format(Locale.US, "%.1f",
                    (startMinutes - 7 * 60) * 100.0 / 720);
            String height = String.format(Locale.US, "%.1f",
                    (endMinutes - startMinutes) * 100.0 / 720);
            List<String> groupNames = new ArrayList<>();
            for (UUID gid : offering.groupIds()) {
                studentGroupRepository.findById(gid)
                        .ifPresent(group -> groupNames.add(group.name()));
            }
            LocalDate day = monday.plusDays(pattern.dayOfWeek().getValue() - 1L);
            byDay.computeIfAbsent(day, key -> new ArrayList<>())
                    .add(new RoomCalendarBlock(roomCodes.get(pattern.roomId()),
                            String.join(", ", groupNames),
                            pattern.startTime() + " - " + pattern.endTime(),
                            top, height,
                            courseService.get(offering.courseId()).title(),
                            "WEEKLY", pattern.id().toString(),
                            pattern.id().toString(), pattern.roomId().toString(),
                            day.toString()));
        }
    }

    /** True when a weekly course already occupies this room at that moment. */
    private boolean weeklyOccupiesRoom(UUID roomId, OffsetDateTime startsAt,
            OffsetDateTime endsAt) {
        if (teachingPatternService == null) {
            return false;
        }
        return teachingPatternService.findAll().stream()
                .anyMatch(pattern -> pattern.roomId().equals(roomId)
                        && pattern.dayOfWeek() == startsAt.getDayOfWeek()
                        && pattern.startTime().isBefore(endsAt.toLocalTime())
                        && startsAt.toLocalTime().isBefore(pattern.endTime()));
    }

    /**
     * @brief Builds the availability section URL for a day and optional room.
     * @param roomId selected room id, possibly blank
     * @param day day to show
     * @return the availability URL
     */
    static String availabilityUrl(String roomId, LocalDate day) {
        String url = "?section=availability&day=" + day;
        if (roomId != null && !roomId.isBlank()) {
            url += "&room=" + URLEncoder.encode(roomId, StandardCharsets.UTF_8);
        }
        return url;
    }

    /** "Course title · class names · period", the way people recognise an offering. */
    private String offeringLabel(CourseOffering offering, Map<Long, String> periodLabels) {
        String course = courseService.get(offering.courseId()).title();
        List<String> groupNames = new ArrayList<>();
        for (UUID gid : offering.groupIds()) {
            studentGroupRepository.findById(gid).ifPresent(group -> groupNames.add(group.name()));
        }
        return CatalogLabels.offering(course, groupNames, periodLabels.get(offering.academicPeriodId()));
}
    /**
     * @brief Loads a row for every teacher.
     * @return teacher rows with name, email, rank and active flag
     */
    private List<TeacherRow> teacherRows() {
        return peopleService.listTeachers().stream()
                .flatMap(profile -> peopleService.findById(profile.personId()).stream()
                        .map(person -> new TeacherRow(person.id(), person.firstName(),
                                person.lastName(), person.email(),
                                profile.academicRank(), person.active())))
                .toList();
    }

    /**
     * @brief Parses a teacher id parameter.
     * @param value raw parameter value, possibly blank
     * @return the positive id, or 0 when blank, invalid or non-positive
     */
    static long parseTeacherId(String value) {
        if (value == null || value.isBlank()) {
            return 0;
        }
        try {
            long id = Long.parseLong(value.trim());
            return id > 0 ? id : 0;
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    /**
     * @brief Returns the course title of a session booking, caching by session id.
     * @param booking booking to label
     * @param cache course titles by teaching session id
     * @return the course title, or empty for non-session bookings or unknown courses
     */
    private String courseLabel(Booking booking, Map<UUID, String> cache) {
        if (!"SESSION".equals(booking.ownerType())) {
            return "";
        }
        return cache.computeIfAbsent(booking.ownerId(), sessionId -> teachingSessionService.findById(sessionId)
                .flatMap(session -> courseOfferingService.findById(session.courseOfferingId()))
                .map(offering -> courseService.get(offering.courseId()))
                .map(Course::title)
                .orElse(""));
    }

    /**
     * @brief Groups the active student groups by owning unit across all periods.
     * @return active groups by owning unit id
     */
    private Map<String, List<StudentGroup>> groupsByUnit() {
        Map<String, List<StudentGroup>> groupsByUnit = new HashMap<>();
        for (var period : periodService.listAll()) {
            for (StudentGroup group : studentGroupRepository.findByPeriod(period.id())) {
                if (group.active()) {
                    groupsByUnit.computeIfAbsent(group.owningUnitId(),
                            key -> new ArrayList<>()).add(group);
                }
            }
        }
        return groupsByUnit;
    }

    /** A class in the timetable tree, named by its name; its code is internal (R1). */
    private static TreeNode classNode(StudentGroup group) {
        return new TreeNode(group.name(), Messages.get("scheduling.classNode"),
                "group=" + group.id(), true, List.of());
    }

    /** The name people gave to a unit type, such as "Faculty"; never its code. */
    private String unitTypeLabel(String typeCode) {
        if (unitTypeService == null || typeCode == null) {
            return "";
        }
        try {
            return unitTypeService.getByCode(typeCode)
                    .map(type -> type.label())
                    .orElse("");
        } catch (RuntimeException exception) {
            return "";
        }
    }

    /**
     * @brief Builds a timetable tree node for a unit with its children and classes, recursively.
     * @param unit unit of the node
     * @param groupsByUnit active groups by owning unit id
     * @return the tree node of the unit subtree
     */
    private TreeNode buildNode(OrganizationalUnit unit,
            Map<String, List<StudentGroup>> groupsByUnit) {
        List<TreeNode> children = new ArrayList<>();
        List<StudentGroup> ownGroups = groupsByUnit.getOrDefault(unit.id(), List.of());
        boolean hasGroups = !ownGroups.isEmpty();
        for (OrganizationalUnit child : hierarchyService.getChildren(unit.id())) {
            TreeNode childNode = buildNode(child, groupsByUnit);
            children.add(childNode);
            hasGroups = hasGroups || childNode.isHasGroups();
        }
        for (StudentGroup group : ownGroups) {
            children.add(classNode(group));
        }
        boolean leaf = hierarchyService.getChildren(unit.id()).isEmpty();
        return new TreeNode(unit.name(), unitTypeLabel(unit.typeCode()),
                leaf ? "unit=" + unit.id() : "select=" + unit.id(), hasGroups, children);
    }

    /**
     * @brief Collects the group ids of a unit and, recursively, of its child units.
     * @param unitId id of the unit to collect from
     * @param groupsByUnit active groups by owning unit id
     * @param collected group ids collected so far, completed in place
     */
    private void collectGroupIds(String unitId,
            Map<String, List<StudentGroup>> groupsByUnit,
            Set<UUID> collected) {
        for (StudentGroup group : groupsByUnit.getOrDefault(unitId, List.of())) {
            collected.add(group.id());
        }
        for (OrganizationalUnit child : hierarchyService.getChildren(unitId)) {
            collectGroupIds(child.id(), groupsByUnit, collected);
        }
    }

    /**
     * @brief Re-renders the add-room section with status 400, keeping the submitted room form.
     * @param request current request
     * @param response current response
     * @param form submitted room form values
     * @param errors validation errors
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
     */
    private void renderError(HttpServletRequest request, HttpServletResponse response,
            Map<String, String> form, Map<String, String> errors)
            throws ServletException, IOException {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        render(request, response, form, errors, "add", "", "", "", "", "");
    }

    /**
     * @brief Explains why a plan or a move was refused, in the reader's language.
     * @param exception the refusal
     * @return a sentence that names the room, teacher or class already taken, when known
     */
    private String refusalReason(RuntimeException exception) {
        if (exception instanceof TeachingSessionConflictException conflictException
                && conflictException.conflict().isPresent()) {
            return conflictSentence(conflictException.conflict().get());
        }
        if (Messages.get("scheduling.unreasonableHours").equals(exception.getMessage())) {
            return exception.getMessage();
        }
        return ErrorMessages.of(exception);
    }

    /**
     * @brief Formats a booking conflict as a sentence for the reader.
     * @param conflict the detected booking conflict
     * @return a sentence naming the resource, its time range and the occupying course
     */
    private String conflictSentence(BookingConflict conflict) {
        DateTimeFormatter day = DateTimeFormatter.ISO_LOCAL_DATE;
        DateTimeFormatter time = DateTimeFormatter.ofPattern("HH:mm");
        OffsetDateTime startsAt = conflict.startsAt()
                .atZoneSameInstant(Web.INSTITUTION_ZONE).toOffsetDateTime();
        OffsetDateTime endsAt = conflict.endsAt()
                .atZoneSameInstant(Web.INSTITUTION_ZONE).toOffsetDateTime();
        String key = switch (conflict.kind()) {
            case ROOM -> "scheduling.conflict.room";
            case TEACHER -> "scheduling.conflict.teacher";
            case STUDENT_GROUP -> "scheduling.conflict.group";
        };
        return Messages.get(key, conflictName(conflict), startsAt.format(day),
                startsAt.format(time), endsAt.format(time),
                BookingPresentation.ownerLabel(conflict.ownerType()));
    }

    /**
     * @brief Returns the display name of the resource involved in a conflict.
     * @param conflict the detected booking conflict
     * @return the teacher's name for teacher conflicts, otherwise the resource name
     */
    private String conflictName(BookingConflict conflict) {
        if (conflict.kind() == BookingConflict.Kind.TEACHER) {
            try {
                return peopleService.findById(Long.parseLong(conflict.resourceId()))
                        .map(person -> (person.firstName() + " " + person.lastName()).trim())
                        .filter(name -> !name.isEmpty())
                        .orElse(Messages.get("scheduling.conflict.unknownTeacher"));
            } catch (NumberFormatException exception) {
                return Messages.get("scheduling.conflict.unknownTeacher");
            }
        }
        return conflict.resourceName();
    }
}
