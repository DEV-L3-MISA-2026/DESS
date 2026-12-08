package com.dess.platform.web.view;

import java.util.List;
import java.util.Map;

public final class SchedulingView implements PageView {
    private final PageChrome chrome;
    private final List<RoomRow> rooms;
    private final List<BookingRow> bookings;
    private final Map<String, String> roomForm;
    private final Map<String, String> roomErrors;
    private final String roomCountLabel;
    private final EmptyState roomsEmpty;
    private final EmptyState bookingsEmpty;
    private final String section;
    private final java.util.List<TreeNode> classes;
    private final String selectedGroup;
    private final List<TimetableDay> timetableDays;
    private final String treeHtml;
    private final String selectionTitle;
    private final List<TreeNode> selection;
    private final List<RoomCalendarDay> roomCalendar;
    private final String availabilityRange;
    private final boolean noRoomAvailable;
    private final String selectedRoomId;
    private final String selectedRoomLabel;
    private final List<OfferingRow> offerings;

    /**
     * @param rooms      rooms
     * @param bookings   bookings, newest first
     * @param canWrite   whether the account may create a room
     * @param roomForm   submitted room values
     * @param roomErrors room field errors
     */
    public SchedulingView(List<RoomRow> rooms, List<BookingRow> bookings, boolean canWrite,
            Map<String, String> roomForm, Map<String, String> roomErrors,
            String section, List<TreeNode> classes, String selectedGroup, List<TimetableDay> timetableDays,
            String treeHtml, String selectionTitle, List<TreeNode> selection,
            List<RoomCalendarDay> roomCalendar, String availabilityRange, boolean noRoomAvailable,
            String selectedRoomId, String selectedRoomLabel, List<OfferingRow> offerings) {
        this.chrome = PageChrome.builder("Scheduling", "Rooms and bookings", "scheduling",
                "/WEB-INF/views/scheduling/index.jsp")
                .description("Rooms and the bookings that reserve them. A booking appears "
                        + "as active only after the scheduling service has stored it. The "
                        + "weekly timetable shows each class with its rooms, day by day.")
                .breadcrumb("Overview", "/app")
                .writable(canWrite)
                .build();
        this.rooms = List.copyOf(rooms);
        this.bookings = List.copyOf(bookings);
        this.roomForm = Map.copyOf(roomForm);
        this.roomErrors = Map.copyOf(roomErrors);
        this.roomCountLabel = Views.count(rooms.size(), "room", "rooms") + ".";
        this.roomsEmpty = EmptyState.of("No room yet.",
                "Add a room before a teaching session or an examination can use it.");
        this.bookingsEmpty = EmptyState.of("No booking yet.",
                "Teaching sessions and examinations will appear here once they are scheduled.");
        this.section = section;
        this.classes = classes;
        this.selectedGroup = selectedGroup;
        this.timetableDays = List.copyOf(timetableDays);
        this.treeHtml = treeHtml;
        this.selectionTitle = selectionTitle;
        this.selection = List.copyOf(selection);
        this.roomCalendar = List.copyOf(roomCalendar);
        this.availabilityRange = availabilityRange;
        this.noRoomAvailable = noRoomAvailable;
        this.selectedRoomId = selectedRoomId;
        this.selectedRoomLabel = selectedRoomLabel;
        this.offerings = List.copyOf(offerings);
    }

    @Override
    public PageChrome getChrome() {
        return chrome;
    }

    public List<RoomRow> getRooms() {
        return rooms;
    }

    public List<BookingRow> getBookings() {
        return bookings;
    }

    public Map<String, String> getRoomForm() {
        return roomForm;
    }

    public Map<String, String> getRoomErrors() {
        return roomErrors;
    }

    public String getRoomCountLabel() {
        return roomCountLabel;
    }

    public EmptyState getRoomsEmpty() {
        return roomsEmpty;
    }

    public EmptyState getBookingsEmpty() {
        return bookingsEmpty;
    }

    public String getSection() {
        return section;
    }

    public java.util.List<TreeNode> getClasses() {
        return classes;
    }

    public java.util.List<TreeNode> getTree() {
        return classes;
    }

    public String getSelectedGroup() {
        return selectedGroup;
    }

    public List<TimetableDay> getTimetableDays() {
        return timetableDays;
    }

    public String getTreeHtml() {
        return treeHtml;
    }

    public String getSelectionTitle() {
        return selectionTitle;
    }

    public List<TreeNode> getSelection() {
        return selection;
    }

    public List<RoomCalendarDay> getRoomCalendar() {
        return roomCalendar;
    }

    public String getAvailabilityRange() {
        return availabilityRange;
    }

    public boolean isNoRoomAvailable() {
        return noRoomAvailable;
    }

    public String getSelectedRoomId() {
        return selectedRoomId;
    }

    public String getSelectedRoomLabel() {
        return selectedRoomLabel;
    }

    public List<OfferingRow> getOfferings() {
        return offerings;
    }
}