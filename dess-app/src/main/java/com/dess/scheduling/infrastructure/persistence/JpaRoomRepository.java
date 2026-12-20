package com.dess.scheduling.infrastructure.persistence;

import com.dess.scheduling.application.spi.RoomRepository;
import com.dess.scheduling.domain.Room;
import com.dess.scheduling.domain.RoomLayout;
import com.dess.scheduling.infrastructure.persistence.entity.RoomEntity;
import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class JpaRoomRepository implements RoomRepository
{
    private final EntityManager entityManager;

    public JpaRoomRepository(EntityManager entityManager)
    {
        this.entityManager = entityManager;
    }

    @Override
    public Room save(Room room)
    {
        RoomEntity entity = entityManager.find(RoomEntity.class, room.id());
        if (entity == null)
        {
            entity = new RoomEntity(room.id(), room.code(), room.name(), room.capacity(), room.active());
            entity.setLayout(layoutText(room), aisleText(room), blockedText(room));
            entity.update(room.name(), room.capacity(), room.active(), layoutText(room),
                    aisleText(room), blockedText(room), room.owningUnitId());
            entityManager.persist(entity);
        }
        else
        {
            entity.update(room.name(), room.capacity(), room.active(), layoutText(room), aisleText(room), blockedText(room), room.owningUnitId());
        }
        return toDomain(entity);
    }

    @Override
    public Optional<Room> findById(UUID id)
    {
        return Optional.ofNullable(entityManager.find(RoomEntity.class, id)).map(this::toDomain);
    }

    @Override
    public Optional<Room> findByCode(String code)
    {
        List<RoomEntity> result = entityManager.createQuery(
                        "select r from RoomEntity r where r.code = :code", RoomEntity.class)
                .setParameter("code", code)
                .setMaxResults(1)
                .getResultList();
        return result.stream().findFirst().map(this::toDomain);
    }

    @Override
    public List<Room> findAll()
    {
        return entityManager.createQuery("select r from RoomEntity r", RoomEntity.class)
                .setHint("org.hibernate.cacheable", true)
                .getResultList().stream().map(this::toDomain).toList();
    }

    private Room toDomain(RoomEntity entity)
    {
        RoomLayout layout = null;
        if (entity.getLayoutRowLengths() != null && !entity.getLayoutRowLengths().isBlank())
        {
            layout = RoomLayout.configured(
                    RoomLayout.parseRowLengths(entity.getLayoutRowLengths()),
                    RoomLayout.parseNumberSet(entity.getLayoutAisleAfterColumns()),
                    RoomLayout.parseNumberSet(entity.getLayoutBlockedSeats()));
        }
        return new Room(entity.getId(), entity.getCode(), entity.getName(), entity.getCapacity(),
                entity.isActive(), layout, entity.getOwningUnitId());
    }

    private static String layoutText(Room room)
    {
        return room.hasConfiguredLayout() ? room.layout().rowLengthsText() : null;
    }

    private static String aisleText(Room room)
    {
        return room.hasConfiguredLayout() ? room.layout().aisleAfterColumnsText() : null;
    }

    private static String blockedText(Room room)
    {
        return room.hasConfiguredLayout() ? room.layout().blockedSeatsText() : null;
    }
}
