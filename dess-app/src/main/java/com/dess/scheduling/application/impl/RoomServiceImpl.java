package com.dess.scheduling.application.impl;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.application.spi.RoomRepository;
import com.dess.scheduling.domain.Room;
import com.dess.scheduling.domain.RoomLayout;

@ApplicationScoped
@Transactional
public class RoomServiceImpl implements RoomService {
    private final RoomRepository rooms;

    @Inject
    public RoomServiceImpl(RoomRepository rooms) {
        this.rooms = rooms;
    }

    @Override
    public Room create(String code, String name, int capacity) {
        Room room = Room.create(code, name, capacity);
        if (rooms.findByCode(code).isPresent()) {
            throw new IllegalArgumentException("room code already exists: " + code);
        }
        return rooms.save(room);
    }

    @Override
    public Room create(String code, String name, RoomLayout layout) {
        if (rooms.findByCode(code).isPresent()) {
            throw new IllegalArgumentException("room code already exists: " + code);
        }
        return rooms.save(Room.create(code, name, layout));
    }

    @Override
    public Room create(String code, String name, int capacity, String owningUnitId) {
        Room room = Room.create(code, name, capacity).withOwningUnit(owningUnitId);
        if (rooms.findByCode(code).isPresent()) {
            throw new IllegalArgumentException("room code already exists: " + code);
        }
        return rooms.save(room);
    }

    @Override
    public Room create(String code, String name, RoomLayout layout, String owningUnitId) {
        if (rooms.findByCode(code).isPresent()) {
            throw new IllegalArgumentException("room code already exists: " + code);
        }
        return rooms.save(Room.create(code, name, layout).withOwningUnit(owningUnitId));
    }

    @Override
    public Room update(UUID id, String name, int capacity) {
        Room room = rooms.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("room not found: " + id));
        return update(id, name, capacity, room.owningUnitId());
    }

    @Override
    public Room update(UUID id, String name, int capacity, String owningUnitId) {
        Room room = rooms.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("room not found: " + id));
        if (room.hasConfiguredLayout() && capacity != room.capacity()) {
            throw new IllegalArgumentException(
                    "capacity follows the room layout; change the layout instead");
        }
        return rooms.save(new Room(room.id(), room.code(), name, capacity, room.active(),
                room.layout(), owningUnitId));
    }

    @Override
    public Room update(UUID id, String name, RoomLayout layout, String owningUnitId) {
        Room room = rooms.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("room not found: " + id));
        return rooms.save(new Room(room.id(), room.code(), name, layout.usableSeats(),
                room.active(), layout, owningUnitId));
    }

    @Override
    public Room updateLayout(UUID id, RoomLayout layout) {
        Room room = rooms.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("room not found: " + id));
        return rooms.save(room.withLayout(layout));
    }

    @Override
    public Room clearLayout(UUID id) {
        Room room = rooms.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("room not found: " + id));
        return rooms.save(room.withoutLayout());
    }

    @Override
    public Room deactivate(UUID id) {
        Room room = rooms.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("room not found: " + id));
        return rooms.save(room.deactivate());
    }

    @Override
    public Room activate(UUID id) {
        Room room = rooms.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("room not found: " + id));
        return rooms.save(room.activate());
    }

    @Override
    public Optional<Room> findById(UUID id) {
        return rooms.findById(id);
    }

    @Override
    public Optional<Room> findByCode(String code) {
        return rooms.findByCode(code);
    }

    @Override
    public List<Room> findAll() {
        return rooms.findAll();
    }
}
