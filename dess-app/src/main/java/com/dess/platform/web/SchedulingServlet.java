package com.dess.platform.web;

import com.dess.academic.application.CourseOfferingService;
import com.dess.academic.application.CourseService;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.TeachingSessionService;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.infrastructure.StudentGroupRepository;
import com.dess.institution.application.HierarchyService;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.institution.exception.NotInitializedException;
import com.dess.platform.web.view.BookingRow;
import com.dess.platform.web.view.RoomCalendarBlock;
import com.dess.platform.web.view.RoomCalendarDay;
import com.dess.platform.web.view.RoomRow;
import com.dess.platform.web.view.SchedulingView;
import com.dess.platform.web.view.TimetableBlock;
import com.dess.platform.web.view.TimetableDay;
import com.dess.platform.web.view.TreeHtml;
import com.dess.platform.web.view.TreeNode;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Booking;
import com.dess.scheduling.domain.BookingStatus;
import com.dess.scheduling.domain.Room;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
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
    private static final Set<String> SECTIONS = Set.of("menu", "rooms", "add", "availability", "timetable");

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
    private CourseOfferingService courseOfferingService;

    @Inject
    private CourseService courseService;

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
        render(request, response, Web.form(), Map.of(), section, group, unit, select, room);

    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");

        String action = Web.param(request, "action");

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
                Room room = roomService.update(
                        UUID.fromString(Web.param(request, "roomId")),
                        Web.param(request, "name"), newCapacity);
                Web.flash(request, "success", "Room " + room.code() + " was updated.");
            } catch (IllegalArgumentException exception) {
                Web.flash(request, "error", exception.getMessage());
            }
            Web.redirect(request, response, LIST_PATH + "?section=rooms");
            return;
        }

        if ("deactivateRoom".equals(action)) {
            try {
                Room room = roomService.deactivate(
                        UUID.fromString(Web.param(request, "roomId")));
                Web.flash(request, "success", "Room " + room.code() + " was deactivated.");
            } catch (IllegalArgumentException exception) {
                Web.flash(request, "error", exception.getMessage());
            }
            Web.redirect(request, response, LIST_PATH + "?section=rooms");
            return;
        }

        if ("cancelBooking".equals(action)) {
            try {
                bookingService.cancel(UUID.fromString(Web.param(request, "bookingId")),
                        Web.currentUser(request).getUsername());
                Web.flash(request, "success", "Booking was cancelled.");
            } catch (IllegalArgumentException exception) {
                Web.flash(request, "error", exception.getMessage());
            }
            Web.redirect(request, response, LIST_PATH + "?section=timetable");
            return;
        }

        if ("checkAvailability".equals(action)) {
            try {
                OffsetDateTime startsAt = LocalDateTime.parse(Web.param(request, "startsAt"))
                        .atOffset(ZoneOffset.UTC);
                OffsetDateTime endsAt = LocalDateTime.parse(Web.param(request, "endsAt"))
                        .atOffset(ZoneOffset.UTC);
                long available = roomService.findAll().stream()
                        .filter(Room::active)
                        .filter(room -> bookingService.isAvailable("ROOM", room.id(), startsAt, endsAt))
                        .count();
                Web.flash(request, available > 0 ? "success" : "error",
                        available + (available == 1 ? " room is" : " rooms are")
                                + " available for that range.");
                Web.redirect(request, response, LIST_PATH + "?section=availability&from="
                        + Web.param(request, "startsAt") + "&to=" + Web.param(request, "endsAt"));
            } catch (IllegalArgumentException | DateTimeParseException exception) {
                Web.flash(request, "error", "Invalid availability request: " + exception.getMessage());
                Web.redirect(request, response, LIST_PATH + "?section=availability");
            }
            return;
        }

        if (!"createRoom".equals(action)) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Unknown action.");
            return;
        }

        Map<String, String> form = Web.form(request, "code", "name", "capacity");
        Map<String, String> errors = Web.errors();

        if (form.get("code").isBlank()) {
            errors.put("roomCode", "Enter a room code.");
        }
        if (form.get("name").isBlank()) {
            errors.put("roomName", "Enter a room name.");
        }

        int capacity = 0;

        try {
            capacity = Integer.parseInt(form.get("capacity"));
            if (capacity < 1) {
                errors.put("roomCapacity", "Enter a whole number greater than zero.");
            }
        } catch (NumberFormatException exception) {
            errors.put("roomCapacity", "Enter a whole number greater than zero.");
        }

        if (!errors.isEmpty()) {
            renderError(request, response, form, errors);
            return;
        }

        try {
            Room room = roomService.create(form.get("code"), form.get("name"), capacity);
            Web.flash(request, "success", "Room " + room.code() + " was created.");
            Web.redirect(request, response, LIST_PATH + "?section=rooms");
        } catch (IllegalArgumentException exception) {
            errors.putIfAbsent("form", exception.getMessage());
            renderError(request, response, form, errors);
        }
    }

    private void render(HttpServletRequest request, HttpServletResponse response,
            Map<String, String> roomForm, Map<String, String> roomErrors,
            String section, String groupId, String unitId, String selectId, String roomId)
            throws ServletException, IOException {
        var allRooms = roomService.findAll();

        List<RoomRow> rooms = allRooms.stream()
                .map(room -> new RoomRow(room.id().toString(), room.code(), room.name(),
                        room.capacity(), room.active()))
                .toList();

        Map<UUID, String> roomCodes = allRooms.stream()
                .collect(Collectors.toMap(Room::id, Room::code));

        // The service has no bulk slot query yet. The list is small, so one
        // lookup per booking keeps the resource labels accurate for now.
        List<BookingRow> bookings = bookingService.findAll().stream()
                .map(booking -> new BookingRow(
                        booking.id().toString(),
                        BookingPresentation.ownerLabel(booking.ownerType()),
                        BookingPresentation.resources(
                                bookingService.findSlotsByBookingId(booking.id()), roomCodes),
                        Web.moment(booking.startsAt()),
                        Web.moment(booking.endsAt()),
                        booking.status() == BookingStatus.ACTIVE))
                .toList();

        List<TreeNode> tree = new ArrayList<>();
        Map<String, List<StudentGroup>> groupsByUnit = Map.of();
        if ("timetable".equals(section)) {
            try {
                groupsByUnit = groupsByUnit();
                for (OrganizationalUnit root : hierarchyService.getRoots()) {
                    if (root.active()) {
                        tree.add(buildNode(root, groupsByUnit));
                    }
                }
            } catch (NotInitializedException exception) {
                tree = new ArrayList<>();
                groupsByUnit = Map.of();
            }
        }

        String selectedGroup = "";
        List<TimetableDay> timetableDays = new ArrayList<>();
        if ("timetable".equals(section)) {
            Set<UUID> selectedGroupIds = new HashSet<>();
            try {
                if (groupId != null && !groupId.isBlank()) {
                    UUID groupUuid = UUID.fromString(groupId);
                    selectedGroupIds.add(groupUuid);
                    selectedGroup = studentGroupRepository.findById(groupUuid)
                            .map(group -> group.code() + " - " + group.name())
                            .orElse("Unknown class");
                } else if (unitId != null && !unitId.isBlank()) {
                    collectGroupIds(unitId, groupsByUnit, selectedGroupIds);
                    selectedGroup = hierarchyService.getById(unitId)
                            .map(OrganizationalUnit::name)
                            .orElse("");
                }

            } catch (IllegalArgumentException | NotInitializedException exception) {
                selectedGroup = "";
                selectedGroupIds.clear();
            }

            if (!selectedGroup.isBlank()) {
                LocalDate monday = LocalDate.now(ZoneOffset.UTC).with(DayOfWeek.MONDAY);
                DateTimeFormatter dayFormat = DateTimeFormatter.ofPattern("EEEE dd MMM", Locale.ENGLISH);
                DateTimeFormatter timeFormat = DateTimeFormatter.ofPattern("HH:mm");

                Map<LocalDate, List<TimetableBlock>> byDay = new HashMap<>();
                for (var booking : bookingService.findAll()) {
                    var slots = bookingService.findSlotsByBookingId(booking.id());
                    boolean forSelection = slots.stream()
                            .anyMatch(slot -> "STUDENT_GROUP".equals(slot.resourceType())
                                    && selectedGroupIds.contains(slot.resourceId()));
                    if (!forSelection) {
                        continue;
                    }
                    LocalDate day = booking.startsAt().toLocalDate();
                    if (day.isBefore(monday) || day.isAfter(monday.plusDays(5))) {
                        continue;
                    }
                    String label = BookingPresentation.ownerLabel(booking.ownerType())
                            + " - " + BookingPresentation.resources(slots, roomCodes);
                    byDay.computeIfAbsent(day, key -> new ArrayList<>())
                            .add(new TimetableBlock(
                                    booking.startsAt().format(timeFormat) + " - "
                                            + booking.endsAt().format(timeFormat),
                                    label, booking.status() == BookingStatus.ACTIVE));
                }

                for (int i = 0; i < 6; i++) {
                    LocalDate day = monday.plusDays(i);
                    timetableDays.add(new TimetableDay(day.format(dayFormat),
                            byDay.getOrDefault(day, List.of())));
                }
            }
        }

        String availabilityRange = "";
        boolean noRoomAvailable = false;
        String selectedRoomId = "";
        String selectedRoomLabel = "";
        List<RoomCalendarDay> roomCalendar = new ArrayList<>();
        if ("availability".equals(section)) {
            LocalDate monday = LocalDate.now(ZoneOffset.UTC).with(DayOfWeek.MONDAY);
            DateTimeFormatter dayFormat = DateTimeFormatter.ofPattern("EEEE dd MMM", Locale.ENGLISH);
            DateTimeFormatter timeFormat = DateTimeFormatter.ofPattern("HH:mm");

            OffsetDateTime rangeStart = null;
            OffsetDateTime rangeEnd = null;
            String fromParam = Web.param(request, "from");
            String toParam = Web.param(request, "to");
            if (fromParam != null && !fromParam.isBlank()
                    && toParam != null && !toParam.isBlank()) {
                try {
                    rangeStart = LocalDateTime.parse(fromParam).atOffset(ZoneOffset.UTC);
                    rangeEnd = LocalDateTime.parse(toParam).atOffset(ZoneOffset.UTC);
                    availabilityRange = rangeStart.format(dayFormat) + ", "
                            + rangeStart.format(timeFormat) + " - " + rangeEnd.format(timeFormat);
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
            Map<UUID, String> courseCache = new HashMap<>();
            var sortedBookings = bookingService.findAll().stream()
                    .filter(booking -> booking.status() == BookingStatus.ACTIVE)
                    .sorted(java.util.Comparator.comparing(booking -> booking.startsAt()))
                    .toList();
            for (var booking : sortedBookings) {
                LocalDate day = booking.startsAt().toLocalDate();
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
                                .map(group -> group.code() + " - " + group.name())
                                .orElse(null);
                    }
                }
                if (roomIdSlot == null || !visibleRooms.contains(roomIdSlot)) {
                    continue;
                }
                if (occupant == null) {
                    occupant = BookingPresentation.ownerLabel(booking.ownerType());
                }
                int startMinutes = booking.startsAt().getHour() * 60 + booking.startsAt().getMinute();
                int endMinutes = booking.endsAt().getHour() * 60 + booking.endsAt().getMinute();
                if (endMinutes <= 7 * 60 || startMinutes >= 19 * 60) {
                    continue;
                }
                startMinutes = Math.max(startMinutes, 7 * 60);
                endMinutes = Math.min(endMinutes, 19 * 60);
                String top = String.format(Locale.US, "%.1f", (startMinutes - 7 * 60) * 100.0 / 720);
                String height = String.format(Locale.US, "%.1f", (endMinutes - startMinutes) * 100.0 / 720);
                byDay.computeIfAbsent(day, key -> new ArrayList<>())
                        .add(new RoomCalendarBlock(roomCodes.get(roomIdSlot), occupant,
                                booking.startsAt().format(timeFormat) + " - "
                                        + booking.endsAt().format(timeFormat),
                                top, height, courseLabel(booking, courseCache)));
            }

            for (int i = 0; i < 6; i++) {
                LocalDate day = monday.plusDays(i);
                roomCalendar.add(new RoomCalendarDay(day.format(dayFormat),
                        byDay.getOrDefault(day, List.of())));
            }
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
                        if (child.active()) {
                            selection.add(buildNode(child, byUnit));
                        }
                    }
                    for (StudentGroup group : byUnit.getOrDefault(selectId, List.of())) {
                        selection.add(new TreeNode(group.code() + " - " + group.name(),
                                "Class", "group=" + group.id(), true, List.of()));
                    }
                }
            } catch (NotInitializedException exception) {
                selectionTitle = "";
                selection = new ArrayList<>();
            }
        }

        String treeHtml = TreeHtml.render(tree, request.getContextPath());

        SchedulingView view = new SchedulingView(rooms, bookings,
                Web.canWrite(request, authorizationService, RoleCatalog.SCHEDULING_WRITE),
                roomForm, roomErrors, section, tree, selectedGroup, timetableDays,
                treeHtml, selectionTitle, selection, roomCalendar, availabilityRange,
                noRoomAvailable, selectedRoomId, selectedRoomLabel);

        Views.render(request, response, view);

    }

    private String courseLabel(Booking booking, Map<UUID, String> cache) {
        if (!"SESSION".equals(booking.ownerType())) {
            return "";
        }
        return cache.computeIfAbsent(booking.ownerId(), sessionId ->
                teachingSessionService.findById(sessionId)
                        .flatMap(session -> courseOfferingService.findById(session.courseOfferingId()))
                        .map(offering -> courseService.get(offering.courseId()))
                        .map(course -> course.code())
                        .orElse(""));
    }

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

    private TreeNode buildNode(OrganizationalUnit unit,
            Map<String, List<StudentGroup>> groupsByUnit) {
        List<TreeNode> children = new ArrayList<>();
        List<StudentGroup> ownGroups = groupsByUnit.getOrDefault(unit.id(), List.of());
        boolean hasGroups = !ownGroups.isEmpty();
        for (OrganizationalUnit child : hierarchyService.getChildren(unit.id())) {
            if (child.active()) {
                TreeNode childNode = buildNode(child, groupsByUnit);
                children.add(childNode);
                hasGroups = hasGroups || childNode.isHasGroups();
            }
        }
        for (StudentGroup group : ownGroups) {
            children.add(new TreeNode(group.code() + " - " + group.name(), "Class",
                    "group=" + group.id(), true, List.of()));
        }
        boolean leaf = true;
        for (OrganizationalUnit child : hierarchyService.getChildren(unit.id())) {
            if (child.active()) {
                leaf = false;
            }
        }
        return new TreeNode(unit.name(), unit.code() + " · " + unit.typeCode(),
                leaf ? "unit=" + unit.id() : "select=" + unit.id(), hasGroups, children);
    }

    private void collectGroupIds(String unitId,
            Map<String, List<StudentGroup>> groupsByUnit,
            Set<UUID> collected) {
        for (StudentGroup group : groupsByUnit.getOrDefault(unitId, List.of())) {
            collected.add(group.id());
        }
        for (OrganizationalUnit child : hierarchyService.getChildren(unitId)) {
            if (child.active()) {
                collectGroupIds(child.id(), groupsByUnit, collected);
            }
        }
    }

    private void renderError(HttpServletRequest request, HttpServletResponse response,
            Map<String, String> form, Map<String, String> errors)
            throws ServletException, IOException {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        render(request, response, form, errors, "add", "", "", "", "");
    }
}