package com.dess.scheduling.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.scheduling.domain.Room;
import com.dess.scheduling.domain.RoomLayout;

public interface RoomService
{
    Room create(String code, String name, int capacity);

    Room update(UUID id, String name, int capacity);

    /**
     * Creates a room attached to one institution unit (faculty, mention,
     * school level, any branch). A null unit keeps the room unattached:
     * exam room pickers never fetch it by default.
     */
    default Room create(String code, String name, int capacity, String owningUnitId)
    {
        throw new UnsupportedOperationException("room unit attachment is not supported");
    }

    /** Same as {@link #create(String, String, int, String)} with a layout. */
    default Room create(String code, String name, RoomLayout layout, String owningUnitId)
    {
        throw new UnsupportedOperationException("room unit attachment is not supported");
    }

    /** Updates name, capacity and the owning unit; null detaches the room. */
    default Room update(UUID id, String name, int capacity, String owningUnitId)
    {
        throw new UnsupportedOperationException("room unit attachment is not supported");
    }

    /** Creates a room with a known seat architecture; capacity follows the layout. */
    default Room create(String code, String name, RoomLayout layout)
    {
        throw new UnsupportedOperationException("room layout is not supported");
    }

    /** Updates name, unit and architecture together; capacity follows usable seats. */
    default Room update(UUID id, String name, RoomLayout layout, String owningUnitId)
    {
        throw new UnsupportedOperationException("room layout update is not supported");
    }

    /** Sets or replaces the seat architecture; capacity follows usable seats. */
    default Room updateLayout(UUID id, RoomLayout layout)
    {
        throw new UnsupportedOperationException("room layout is not supported");
    }

    /** Removes the configured architecture; the simple default grid applies again. */
    default Room clearLayout(UUID id)
    {
        throw new UnsupportedOperationException("room layout is not supported");
    }

    /**
     * Deactivates a room: it can no longer be booked, but it is kept
     * (history is preserved). Unknown room -> "room not found: <id>".
     */
    Room deactivate(UUID id);
    Room activate(UUID id);


    Optional<Room> findById(UUID id);

    Optional<Room> findByCode(String code);

    List<Room> findAll();
}
