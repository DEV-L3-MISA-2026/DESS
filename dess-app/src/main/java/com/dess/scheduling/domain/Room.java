package com.dess.scheduling.domain;

import java.util.Objects;
import java.util.UUID;

/** @brief A schedulable room. */
public record Room(UUID id, String code, String name, int capacity, boolean active,
                   RoomLayout layout, String owningUnitId) {
    /** A room created through the historical 4-argument form is active. */
    public Room(UUID id, String code, String name, int capacity) {
        this(id, code, name, capacity, true, null, null);
    }

    public Room(UUID id, String code, String name, int capacity, boolean active) {
        this(id, code, name, capacity, active, null, null);
    }

    public Room(UUID id, String code, String name, int capacity, boolean active,
                RoomLayout layout) {
        this(id, code, name, capacity, active, layout, null);
    }

    /** The same room, deactivated: it can no longer be booked, but it is kept. */
    public Room deactivate() {
        return new Room(id(), code(), name(), capacity(), false, layout(), owningUnitId());
    }

    public Room activate() {
        return new Room(id(), code(), name(), capacity(), true, layout(), owningUnitId());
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
        owningUnitId = owningUnitId == null || owningUnitId.isBlank()
                ? null : owningUnitId.trim();
        if (owningUnitId != null && owningUnitId.length() > 100) {
            throw new IllegalArgumentException(
                    "owning unit id must contain at most 100 characters");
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

    /**
     * The same room attached to one institution unit, or detached when
     * {@code unitId} is null. A room attached to a faculty, a mention, a
     * school level or any other unit belongs to that branch of the tree:
     * exams of that branch, and only those, fetch it by default.
     */
    public Room withOwningUnit(String unitId) {
        return new Room(id(), code(), name(), capacity(), active(), layout(), unitId);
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
        return new Room(id(), code(), name(), newLayout.usableSeats(), active(), newLayout,
                owningUnitId());
    }

    public Room withoutLayout() {
        return new Room(id(), code(), name(), capacity(), active(), null, owningUnitId());
    }
}
