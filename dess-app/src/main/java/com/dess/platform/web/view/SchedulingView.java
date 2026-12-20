package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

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
    private final AvailabilityNavigation availabilityNavigation;
    private final List<TeacherRow> teachers;
    private final String selectedTeacher;
    private final String selectedTimetableRoom;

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
            String selectedRoomId, String selectedRoomLabel, List<OfferingRow> offerings,
            AvailabilityNavigation availabilityNavigation,
            List<TeacherRow> teachers, String selectedTeacher,
            String selectedTimetableRoom) {
        this.chrome = PageChrome.builder(Messages.get("scheduling.title"),
                        Messages.get("scheduling.context"), "scheduling",
                        "/WEB-INF/views/scheduling/index.jsp")
                .description(Messages.get("scheduling.description"))
                .breadcrumb(Messages.get("nav.overview"), "/app")
                .writable(canWrite)
                .build();
        this.rooms = List.copyOf(rooms);
        this.bookings = List.copyOf(bookings);
        this.roomForm = Map.copyOf(roomForm);
        this.roomErrors = Map.copyOf(roomErrors);
        this.roomCountLabel = Messages.count(rooms.size(),
                "scheduling.roomCount.one", "scheduling.roomCount.many");
        this.roomsEmpty = EmptyState.of(Messages.get("empty.rooms.title"),
                Messages.get("empty.rooms.message"));
        this.bookingsEmpty = EmptyState.of(Messages.get("empty.schedulingBookings.title"),
                Messages.get("empty.schedulingBookings.message"));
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
        this.availabilityNavigation = availabilityNavigation;
        this.teachers = List.copyOf(teachers);
        this.selectedTeacher = selectedTeacher;
        this.selectedTimetableRoom = selectedTimetableRoom;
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

    private RoomRow detailRoom;
    private String roomQuery = "";
    private String roomStatus = "";
    private String roomMinCapacity = "";
    private String roomUnitId = "";
    private String roomUnitLabel = "";
    private int roomPage = 1;
    private int roomTotalPages = 1;
    private int roomTotal;
    public RoomRow getDetailRoom() { return detailRoom; }
    public String getRoomQuery() { return roomQuery; }
    public String getRoomStatus() { return roomStatus; }
    public String getRoomMinCapacity() { return roomMinCapacity; }
    public String getRoomUnitId() { return roomUnitId; }
    public String getRoomUnitLabel() { return roomUnitLabel; }
    public int getRoomPage() { return roomPage; }
    public int getRoomTotalPages() { return roomTotalPages; }
    public int getRoomTotal() { return roomTotal; }
    public SchedulingView withRoomList(RoomRow detail, String query, String status,
            String minCapacity, String unitId, String unitLabel, int page,
            int totalPages, int total)
    {
        this.detailRoom = detail;
        this.roomQuery = query == null ? "" : query;
        this.roomStatus = status == null ? "" : status;
        this.roomMinCapacity = minCapacity == null ? "" : minCapacity;
        this.roomUnitId = unitId == null ? "" : unitId;
        this.roomUnitLabel = unitLabel == null ? "" : unitLabel;
        this.roomPage = page;
        this.roomTotalPages = totalPages;
        this.roomTotal = total;
        return this;
    }
    private Map<String, String> planForm = Map.of();
    private String planOfferingLabel = "";
    private String planRoomLabel = "";

    /**
     * @brief Values entered in the plan form, shown again after a refused plan.
     * @param form offering, room, date, startsAt and endsAt as they were posted
     * @param offeringLabel label of the chosen offering, or an empty string
     * @param roomLabel label of the chosen room, or an empty string
     * @return this view
     */
    public SchedulingView withPlanForm(Map<String, String> form, String offeringLabel,
                                       String roomLabel) {
        this.planForm = Map.copyOf(form);
        this.planOfferingLabel = offeringLabel == null ? "" : offeringLabel;
        this.planRoomLabel = roomLabel == null ? "" : roomLabel;
        return this;
    }

    public Map<String, String> getPlanForm() {
        return planForm;
    }

    public String getPlanOfferingLabel() {
        return planOfferingLabel;
    }

    public String getPlanRoomLabel() {
        return planRoomLabel;
    }

    public AvailabilityNavigation getAvailabilityNavigation() {
        return availabilityNavigation;
    }

    public List<TeacherRow> getTeachers() {
        return teachers;
    }

    public String getSelectedTeacher() {
        return selectedTeacher;
    }

    public String getSelectedTimetableRoom() {
        return selectedTimetableRoom;
    }

    private String timetableInitials = "";
    private int timetableCourseCount;
    private String timetableHours = "";

    public SchedulingView withTimetableHeader(String initials, int courseCount,
            String hours) {
        this.timetableInitials = initials == null ? "" : initials;
        this.timetableCourseCount = courseCount;
        this.timetableHours = hours == null ? "" : hours;
        return this;
    }

    public String getTimetableInitials() {
        return timetableInitials;
    }

    public int getTimetableCourseCount() {
        return timetableCourseCount;
    }

    public String getTimetableHours() {
        return timetableHours;
    }
}