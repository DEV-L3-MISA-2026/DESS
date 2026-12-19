package com.dess.scheduling.domain;

import java.util.Objects;
import java.util.UUID;

/** @brief A schedulable room. */
public record Room(UUID id, String code, String name, int capacity, boolean active,
                   RoomLayout layout) {
    /** A room created through the historical 4-argument form is active. */
    public Room(UUID id, String code, String name, int capacity) {
        this(id, code, name, capacity, true, null);
    }

    public Room(UUID id, String code, String name, int capacity, boolean active) {
        this(id, code, name, capacity, active, null);
    }

    /** The same room, deactivated: it can no longer be booked, but it is kept. */
    public Room deactivate() {
        return new Room(id(), code(), name(), capacity(), false, layout());
    }

    public Room activate() {
        return new Room(id(), code(), name(), capacity(), true, layout());
    }

    public Room {
        Objects.requireNonNull(id, "id is required");
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("code is required");
        }
        if (code.length() > 50) {
            throw new IllegalArgumentException("code must contain at most 50 characters");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name is required");
        }
        if (name.length() > 200) {
            throw new IllegalArgumentException("name must contain at most 200 characters");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be greater than zero");
        }
        if (layout != null && layout.configured() && layout.usableSeats() != capacity) {
            throw new IllegalArgumentException(
                    "room capacity must match the usable seats of its layout");
        }
    }

    public static Room create(String code, String name, int capacity) {
        return new Room(UUID.randomUUID(), code, name, capacity);
    }

    public static Room create(String code, String name, RoomLayout layout) {
        Objects.requireNonNull(layout, "layout is required");
        return new Room(UUID.randomUUID(), code, name, layout.usableSeats(), true, layout);
    }

    /** The configured layout, or a simple default grid when none is known yet. */
    public RoomLayout effectiveLayout() {
        return layout == null ? RoomLayout.defaultForCapacity(capacity) : layout;
    }

    public boolean hasConfiguredLayout() {
        return layout != null && layout.configured();
    }

    public Room withLayout(RoomLayout newLayout) {
        Objects.requireNonNull(newLayout, "layout is required");
        return new Room(id(), code(), name(), newLayout.usableSeats(), active(), newLayout);
    }

    public Room withoutLayout() {
        return new Room(id(), code(), name(), capacity(), active(), null);
    }
}
