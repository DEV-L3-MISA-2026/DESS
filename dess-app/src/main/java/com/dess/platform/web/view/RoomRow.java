package com.dess.platform.web.view;

import java.util.List;
import java.util.Objects;

/** One room row on the scheduling page. */
public final class RoomRow {
    private final String id;
    private final String code;
    private final String name;
    private final int capacity;
    private final boolean active;
    private final List<UpcomingBooking> upcoming;
    private final boolean layoutConfigured;
    private final String rowLengths;
    private final String aisleAfterColumns;
    private final String blockedSeats;
    private String owningUnitId = "";
    private String unitLabel = "";

    /**
     * @param code     room code
     * @param name     room name
     * @param capacity number of seats
     */
    public RoomRow(String id, String code, String name, int capacity, boolean active) {
        this(id, code, name, capacity, active, List.of());
    }

    /**
     * @param upcoming next active bookings of the room, soonest first
     */
    public RoomRow(String id, String code, String name, int capacity, boolean active,
                   List<UpcomingBooking> upcoming) {
        this(id, code, name, capacity, active, upcoming, false, "", "", "");
    }

    public RoomRow(String id, String code, String name, int capacity, boolean active,
                   List<UpcomingBooking> upcoming, boolean layoutConfigured,
                   String rowLengths, String aisleAfterColumns, String blockedSeats) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.code = Objects.requireNonNull(code, "code is required");
        this.name = Objects.requireNonNull(name, "name is required");
        this.capacity = capacity;
        this.active = active;
        this.upcoming = List.copyOf(Objects.requireNonNull(upcoming, "upcoming is required"));
        this.layoutConfigured = layoutConfigured;
        this.rowLengths = rowLengths == null ? "" : rowLengths;
        this.aisleAfterColumns = aisleAfterColumns == null ? "" : aisleAfterColumns;
        this.blockedSeats = blockedSeats == null ? "" : blockedSeats;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public int getCapacity() {
        return capacity;
    }
    public boolean isActive()
    {
        return active;
    }
    public String getId() {
        return id;
    }
    public List<UpcomingBooking> getUpcoming() {
        return upcoming;
    }
    public boolean isLayoutConfigured() { return layoutConfigured; }
    public String getRowLengths() { return rowLengths; }
    public String getAisleAfterColumns() { return aisleAfterColumns; }
    public String getBlockedSeats() { return blockedSeats; }
    public String getOwningUnitId() { return owningUnitId; }
    public String getUnitLabel() { return unitLabel; }

    public RoomRow withUnit(String owningUnitId, String unitLabel) {
        this.owningUnitId = owningUnitId == null ? "" : owningUnitId;
        this.unitLabel = unitLabel == null ? "" : unitLabel;
        return this;
    }
}
