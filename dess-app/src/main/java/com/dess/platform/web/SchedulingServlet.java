package com.dess.platform.web;

import com.dess.academic.application.PeriodService;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.infrastructure.StudentGroupRepository;
import com.dess.institution.application.HierarchyService;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.institution.exception.NotInitializedException;
import com.dess.platform.web.view.BookingRow;
import com.dess.platform.web.view.ClassRow;
import com.dess.platform.web.view.RoomRow;
import com.dess.platform.web.view.SchedulingView;
import com.dess.platform.web.view.TimetableBlock;
import com.dess.platform.web.view.TimetableDay;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.application.RoomService;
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
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Rooms and bookings list.
 *
 * <p>Bookings are read-only here. Creating a session booking needs the course,
 * group and teacher context that the scheduling flow will provide; this page does not
 * pretend that a booking is confirmed before the service validates it.</p>
 */
@WebServlet("/app/scheduling")
public class SchedulingServlet extends HttpServlet
{
    private static final String LIST_PATH = "/app/scheduling";
    private static final Set<String> SECTIONS =
            Set.of("menu", "rooms", "add", "availability", "timetable");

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

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.SCHEDULING_READ))
        {
            return;
        }

        Web.exposeFlash(request);
        String section = Web.param(request, "section");
        if (!SECTIONS.contains(section))
        {
            section = "menu";
        }
        String group = Web.param(request, "group");
        render(request, response, Web.form(), Map.of(), section, group);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        request.setCharacterEncoding("UTF-8");

        String action = Web.param(request, "action");

        if ("checkAvailability".equals(action))
        {
            if (!Web.requirePermission(request, response, authorizationService,
                    RoleCatalog.SCHEDULING_READ))
            {
                return;
            }
        }
        else if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.SCHEDULING_WRITE))
        {
            return;
        }

        if ("updateRoom".equals(action))
        {
            try
            {
                int newCapacity = Integer.parseInt(Web.param(request, "capacity"));
                Room room = roomService.update(
                        UUID.fromString(Web.param(request, "roomId")),
                        Web.param(request, "name"), newCapacity);
                Web.flash(request, "success", "Room " + room.code() + " was updated.");
            }
            catch (IllegalArgumentException exception)
            {
                Web.flash(request, "error", exception.getMessage());
            }
            Web.redirect(request, response, LIST_PATH + "?section=rooms");
            return;
        }

        if ("deactivateRoom".equals(action))
        {
            try
            {
                Room room = roomService.deactivate(
                        UUID.fromString(Web.param(request, "roomId")));
                Web.flash(request, "success", "Room " + room.code() + " was deactivated.");
            }
            catch (IllegalArgumentException exception)
            {
                Web.flash(request, "error", exception.getMessage());
            }
            Web.redirect(request, response, LIST_PATH + "?section=rooms");
            return;
        }

        if ("cancelBooking".equals(action))
        {
            try
            {
                bookingService.cancel(UUID.fromString(Web.param(request, "bookingId")),
                        Web.currentUser(request).getUsername());
                Web.flash(request, "success", "Booking was cancelled.");
            }
            catch (IllegalArgumentException exception)
            {
                Web.flash(request, "error", exception.getMessage());
            }
            Web.redirect(request, response, LIST_PATH + "?section=timetable");
            return;
        }

        if ("checkAvailability".equals(action))
        {
            try
            {
                UUID roomId = UUID.fromString(Web.param(request, "roomId"));
                OffsetDateTime startsAt = LocalDateTime.parse(Web.param(request, "startsAt"))
                        .atOffset(ZoneOffset.UTC);
                OffsetDateTime endsAt = LocalDateTime.parse(Web.param(request, "endsAt"))
                        .atOffset(ZoneOffset.UTC);
                boolean available = bookingService.isAvailable("ROOM", roomId, startsAt, endsAt);
                Room room = roomService.findById(roomId).orElseThrow(
                        () -> new IllegalArgumentException("room not found: " + roomId));
                Web.flash(request, available ? "success" : "error",
                        available
                                ? "Room " + room.code() + " is available for that range."
                                : "Room " + room.code() + " is NOT available for that range.");
            }
            catch (IllegalArgumentException | DateTimeParseException exception)
            {
                Web.flash(request, "error", "Invalid availability request: " + exception.getMessage());
            }
            Web.redirect(request, response, LIST_PATH + "?section=availability");
            return;
        }

        if (!"createRoom".equals(action))
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Unknown action.");
            return;
        }

        Map<String, String> form = Web.form(request, "code", "name", "capacity");
        Map<String, String> errors = Web.errors();

        if (form.get("code").isBlank())
        {
            errors.put("roomCode", "Enter a room code.");
        }
        if (form.get("name").isBlank())
        {
            errors.put("roomName", "Enter a room name.");
        }

        int capacity = 0;

        try
        {
            capacity = Integer.parseInt(form.get("capacity"));
            if (capacity < 1)
            {
                errors.put("roomCapacity", "Enter a whole number greater than zero.");
            }
        }
        catch (NumberFormatException exception)
        {
            errors.put("roomCapacity", "Enter a whole number greater than zero.");
        }

        if (!errors.isEmpty())
        {
            renderError(request, response, form, errors);
            return;
        }

        try
        {
            Room room = roomService.create(form.get("code"), form.get("name"), capacity);
            Web.flash(request, "success", "Room " + room.code() + " was created.");
            Web.redirect(request, response, LIST_PATH + "?section=rooms");
        }
        catch (IllegalArgumentException exception)
        {
            errors.putIfAbsent("form", exception.getMessage());
            renderError(request, response, form, errors);
        }
    }

    private void render(HttpServletRequest request, HttpServletResponse response,
                        Map<String, String> roomForm, Map<String, String> roomErrors,
                        String section, String groupId)
            throws ServletException, IOException
    {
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

        List<ClassRow> classes = new ArrayList<>();
        if ("timetable".equals(section))
        {
            try
            {
                Map<String, List<StudentGroup>> groupsByUnit = new HashMap<>();
                for (var period : periodService.listAll())
                {
                    for (StudentGroup group : studentGroupRepository.findByPeriod(period.id()))
                    {
                        if (group.active())
                        {
                            groupsByUnit.computeIfAbsent(group.owningUnitId(),
                                    key -> new ArrayList<>()).add(group);
                        }
                    }
                }

                for (OrganizationalUnit root : hierarchyService.getRoots())
                {
                    appendUnit(classes, root, 0, groupsByUnit);
                }
            }
            catch (NotInitializedException exception)
            {
                classes = new ArrayList<>();
            }
        }

        String selectedGroup = "";
        List<TimetableDay> timetableDays = new ArrayList<>();
        if ("timetable".equals(section) && groupId != null && !groupId.isBlank())
        {
            try
            {
                UUID groupUuid = UUID.fromString(groupId);
                selectedGroup = studentGroupRepository.findById(groupUuid)
                        .map(group -> group.code() + " - " + group.name())
                        .orElse("Unknown class");

                LocalDate monday = LocalDate.now(ZoneOffset.UTC).with(DayOfWeek.MONDAY);
                DateTimeFormatter dayFormat =
                        DateTimeFormatter.ofPattern("EEEE dd MMM", Locale.ENGLISH);
                DateTimeFormatter timeFormat = DateTimeFormatter.ofPattern("HH:mm");

                Map<LocalDate, List<TimetableBlock>> byDay = new HashMap<>();
                for (var booking : bookingService.findAll())
                {
                    var slots = bookingService.findSlotsByBookingId(booking.id());
                    boolean forGroup = slots.stream()
                            .anyMatch(slot -> "STUDENT_GROUP".equals(slot.resourceType())
                                    && groupUuid.equals(slot.resourceId()));
                    if (!forGroup)
                    {
                        continue;
                    }
                    LocalDate day = booking.startsAt().toLocalDate();
                    if (day.isBefore(monday) || day.isAfter(monday.plusDays(5)))
                    {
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

                for (int i = 0; i < 6; i++)
                {
                    LocalDate day = monday.plusDays(i);
                    timetableDays.add(new TimetableDay(day.format(dayFormat),
                            byDay.getOrDefault(day, List.of())));
                }
            }
            catch (IllegalArgumentException exception)
            {
                selectedGroup = "";
                timetableDays = new ArrayList<>();
            }
        }

        SchedulingView view = new SchedulingView(rooms, bookings,
                Web.canWrite(request, authorizationService, RoleCatalog.SCHEDULING_WRITE),
                roomForm, roomErrors, section, classes, selectedGroup, timetableDays);

        Views.render(request, response, view);
    }

    private void appendUnit(List<ClassRow> rows, OrganizationalUnit unit, int depth,
                            Map<String, List<StudentGroup>> groupsByUnit)
    {
        rows.add(new ClassRow(depth, unit.name(), ""));

        for (OrganizationalUnit child : hierarchyService.getChildren(unit.id()))
        {
            if (child.active())
            {
                appendUnit(rows, child, depth + 1, groupsByUnit);
            }
        }

        for (StudentGroup group : groupsByUnit.getOrDefault(unit.id(), List.of()))
        {
            rows.add(new ClassRow(depth + 1,
                    group.code() + " - " + group.name(), group.id().toString()));
        }
    }

    private void renderError(HttpServletRequest request, HttpServletResponse response,
                             Map<String, String> form, Map<String, String> errors)
            throws ServletException, IOException
    {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        render(request, response, form, errors, "add", "");
    }
}