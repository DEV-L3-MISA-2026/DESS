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
        this.id = Objects.requireNonNull(id, "id is required");
        this.code = Objects.requireNonNull(code, "code is required");
        this.name = Objects.requireNonNull(name, "name is required");
        this.capacity = capacity;
        this.active = active;
        this.upcoming = List.copyOf(Objects.requireNonNull(upcoming, "upcoming is required"));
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
}
