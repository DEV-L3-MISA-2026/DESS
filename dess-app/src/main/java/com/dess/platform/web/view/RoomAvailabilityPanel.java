package com.dess.platform.web.view;

import java.util.List;

/**
 * Ranked room availability shown before a room is chosen, in the wizard
 * room step and in the session reschedule form. Every state is a word,
 * never colour alone. The day timeline is a bar plus a text list, so it
 * stays readable on a phone without horizontal scrolling.
 */
public final class RoomAvailabilityPanel
{
    private final boolean checked;
    private final boolean candidateKnown;
    private final int candidateCount;
    private final String desiredLabel;
    private final String windowLabel;
    private final List<RoomChoice> rooms;
    private final List<SlotProposal> proposals;
    private final boolean proposalsShown;
    private final String notice;
    private final String scopeNotice;
    private final String onlyHierarchyHref;
    private final String allRoomsHref;
    private final boolean onlyHierarchy;
    private final boolean noLinkedRooms;
    private int totalRooms = -1;
    private RoomChoice selectedOverride;
    private int page = 1;
    private int pageCount = 1;
    private int pageSize = 6;
    private boolean anySelectableOverall;

    public RoomAvailabilityPanel(boolean checked, boolean candidateKnown,
                                 int candidateCount, String desiredLabel,
                                 String windowLabel, List<RoomChoice> rooms,
                                 List<SlotProposal> proposals, boolean proposalsShown)
    {
        this.checked = checked;
        this.candidateKnown = candidateKnown;
        this.candidateCount = candidateCount;
        this.desiredLabel = desiredLabel == null ? "" : desiredLabel;
        this.windowLabel = windowLabel == null ? "" : windowLabel;
        this.rooms = List.copyOf(rooms);
        this.proposals = List.copyOf(proposals);
        this.proposalsShown = proposalsShown;
        this.notice = "";
        this.scopeNotice = "";
        this.onlyHierarchyHref = "";
        this.allRoomsHref = "";
        this.onlyHierarchy = false;
        this.noLinkedRooms = false;
    }

    private RoomAvailabilityPanel(boolean checked, boolean candidateKnown,
                                  int candidateCount, String desiredLabel,
                                  String windowLabel, List<RoomChoice> rooms,
                                  List<SlotProposal> proposals,
                                  boolean proposalsShown, String notice,
                                  String scopeNotice, String onlyHierarchyHref,
                                  String allRoomsHref, boolean onlyHierarchy,
                                  boolean noLinkedRooms)
    {
        this.checked = checked;
        this.candidateKnown = candidateKnown;
        this.candidateCount = candidateCount;
        this.desiredLabel = desiredLabel;
        this.windowLabel = windowLabel;
        this.rooms = rooms;
        this.proposals = proposals;
        this.proposalsShown = proposalsShown;
        this.notice = notice == null ? "" : notice;
        this.scopeNotice = scopeNotice == null ? "" : scopeNotice;
        this.onlyHierarchyHref = onlyHierarchyHref == null ? "" : onlyHierarchyHref;
        this.allRoomsHref = allRoomsHref == null ? "" : allRoomsHref;
        this.onlyHierarchy = onlyHierarchy;
        this.noLinkedRooms = noLinkedRooms;
    }

    public RoomAvailabilityPanel withNotice(String notice)
    {
        return new RoomAvailabilityPanel(checked, candidateKnown, candidateCount,
                desiredLabel, windowLabel, rooms, proposals, proposalsShown, notice,
                scopeNotice, onlyHierarchyHref, allRoomsHref, onlyHierarchy, noLinkedRooms);
    }

    /**
     * Hierarchy scope of the fetched rooms. Every room is shown by
     * default, exam hierarchy first; the only-hierarchy link filters to
     * that branch and the all-rooms link removes the filter.
     */
    public RoomAvailabilityPanel withScope(String scopeNotice, String onlyHierarchyHref,
                                           String allRoomsHref, boolean onlyHierarchy,
                                           boolean noLinkedRooms)
    {
        return new RoomAvailabilityPanel(checked, candidateKnown, candidateCount,
                desiredLabel, windowLabel, rooms, proposals, proposalsShown, notice,
                scopeNotice, onlyHierarchyHref, allRoomsHref, onlyHierarchy, noLinkedRooms);
    }

    /** Panel before any date is chosen: the process asks for the date first. */
    public static RoomAvailabilityPanel waiting(boolean candidateKnown, int candidateCount)
    {
        return new RoomAvailabilityPanel(false, candidateKnown, candidateCount,
                "", "", List.of(), List.of(), false);
    }

    public boolean isChecked() { return checked; }
    public boolean isCandidateKnown() { return candidateKnown; }
    public int getCandidateCount() { return candidateCount; }
    public String getDesiredLabel() { return desiredLabel; }
    public String getWindowLabel() { return windowLabel; }
    public List<RoomChoice> getRooms() { return rooms; }
    /** Total matching rooms on the server, before page slicing. */
    public int getRoomCount() { return totalRooms >= 0 ? totalRooms : rooms.size(); }
    public int getPageRoomCount() { return rooms.size(); }

    /** One server page of rooms, total and chosen room kept. */
    public RoomAvailabilityPanel withPage(java.util.List<RoomChoice> pageRooms,
                                          int total)
    {
        RoomAvailabilityPanel copy = new RoomAvailabilityPanel(checked,
                candidateKnown, candidateCount, desiredLabel, windowLabel,
                java.util.List.copyOf(pageRooms), proposals, proposalsShown,
                notice, scopeNotice, onlyHierarchyHref, allRoomsHref,
                onlyHierarchy, noLinkedRooms);
        copy.totalRooms = total;
        copy.selectedOverride = getSelectedRoom();
        return copy;
    }
    public List<SlotProposal> getProposals() { return proposals; }
    public boolean isProposalsShown() { return proposalsShown; }
    public String getNotice() { return notice; }
    public String getScopeNotice() { return scopeNotice; }
    public String getOnlyHierarchyHref() { return onlyHierarchyHref; }
    public String getAllRoomsHref() { return allRoomsHref; }
    public boolean isOnlyHierarchy() { return onlyHierarchy; }
    public boolean isNoLinkedRooms() { return noLinkedRooms; }

    /** The chosen room, for the detail block under the tiles. */
    public RoomChoice getSelectedRoom()
    {
        return rooms.stream().filter(RoomChoice::isSelected).findFirst()
                .orElse(selectedOverride);
    }

    public boolean isAnySelectable()
    {
        return anySelectableOverall
                || rooms.stream().anyMatch(RoomChoice::isSelectable);
    }
    public RoomAvailabilityPanel withPageInfo(int page, int pageCount,
                                              int pageSize,
                                              boolean anySelectable)
    {
        this.page = page;
        this.pageCount = pageCount;
        this.pageSize = pageSize;
        this.anySelectableOverall = anySelectable;
        return this;
    }
    public int getPage() { return page; }
    public int getPageCount() { return pageCount; }
    public int getPageSize() { return pageSize; }

    /** One room card, selectable by click or keyboard when it fits. */
    public static final class RoomChoice
    {
        private final String roomId;
        private final String code;
        private final String name;
        private final int capacity;
        private final String layoutLabel;
        private final String stateLabel;
        private final String stateClass;
        private final String reason;
        private final int remainingPlaces;
        private final boolean selectable;
        private final boolean selected;
        private final List<TimelineBlock> timeline;
        private final List<String> dayList;
        private final String requestedLeft;
        private final String requestedWidth;
        private final boolean requestedInWindow;
        private final String unitLabel;
        private final String placesLabel;

        public RoomChoice(String roomId, String code, String name, int capacity,
                          String layoutLabel, String stateLabel, String stateClass,
                          String reason, int remainingPlaces, boolean selectable,
                          boolean selected, List<TimelineBlock> timeline,
                          List<String> dayList, String requestedLeft,
                          String requestedWidth, boolean requestedInWindow,
                          String unitLabel, String placesLabel)
        {
            this.roomId = roomId;
            this.code = code;
            this.name = name;
            this.capacity = capacity;
            this.layoutLabel = layoutLabel;
            this.stateLabel = stateLabel;
            this.stateClass = stateClass;
            this.reason = reason;
            this.remainingPlaces = remainingPlaces;
            this.selectable = selectable;
            this.selected = selected;
            this.timeline = List.copyOf(timeline);
            this.dayList = List.copyOf(dayList);
            this.requestedLeft = requestedLeft;
            this.requestedWidth = requestedWidth;
            this.requestedInWindow = requestedInWindow;
            this.unitLabel = unitLabel == null ? "" : unitLabel;
            this.placesLabel = placesLabel == null ? "" : placesLabel;
        }

        public String getRoomId() { return roomId; }
        public String getCode() { return code; }
        public String getName() { return name; }
        public int getCapacity() { return capacity; }
        public String getLayoutLabel() { return layoutLabel; }
        public String getStateLabel() { return stateLabel; }
        public String getStateClass() { return stateClass; }
        public String getReason() { return reason; }
        public int getRemainingPlaces() { return remainingPlaces; }
        public boolean isSelectable() { return selectable; }
        public boolean isSelected() { return selected; }
        public List<TimelineBlock> getTimeline() { return timeline; }
        public List<String> getDayList() { return dayList; }
        public String getRequestedLeft() { return requestedLeft; }
        public String getRequestedWidth() { return requestedWidth; }
        public boolean isRequestedInWindow() { return requestedInWindow; }
        public String getUnitLabel() { return unitLabel; }
        public String getPlacesLabel() { return placesLabel; }
    }

    /** One named block of the day timeline bar, positioned in percent. */
    public static final class TimelineBlock
    {
        private final String label;
        private final String kindClass;
        private final String left;
        private final String width;

        public TimelineBlock(String label, String kindClass, String left, String width)
        {
            this.label = label;
            this.kindClass = kindClass;
            this.left = left;
            this.width = width;
        }

        public String getLabel() { return label; }
        public String getKindClass() { return kindClass; }
        public String getLeft() { return left; }
        public String getWidth() { return width; }
    }

    /** One concrete alternative slot, one click fills the form. */
    public static final class SlotProposal
    {
        private final String value;
        private final String dateLabel;
        private final String timeLabel;
        private final String roomLabel;
        private final String placesLabel;
        private final String reason;
        private final String blockedLabel;

        public SlotProposal(String value, String dateLabel, String timeLabel,
                            String roomLabel, String placesLabel, String reason,
                            String blockedLabel)
        {
            this.value = value;
            this.dateLabel = dateLabel;
            this.timeLabel = timeLabel;
            this.roomLabel = roomLabel;
            this.placesLabel = placesLabel;
            this.reason = reason;
            this.blockedLabel = blockedLabel == null ? "" : blockedLabel;
        }

        /** Encoded room and local range, parsed back by the servlet. */
        public String getValue() { return value; }
        public String getDateLabel() { return dateLabel; }
        public String getTimeLabel() { return timeLabel; }
        public String getRoomLabel() { return roomLabel; }
        public String getPlacesLabel() { return placesLabel; }
        public String getReason() { return reason; }
        public String getBlockedLabel() { return blockedLabel; }
        public boolean isBlocked() { return !blockedLabel.isBlank(); }
    }
}
