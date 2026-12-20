package com.dess.scheduling.infrastructure.persistence.entity;

import jakarta.persistence.Cacheable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Cacheable
@Entity
@Table(name = "room")
public class RoomEntity
{
    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false)
    private int capacity;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "layout_row_lengths", length = 1000)
    private String layoutRowLengths;

    @Column(name = "layout_aisle_after_columns", length = 500)
    private String layoutAisleAfterColumns;

    @Column(name = "layout_blocked_seats", length = 2000)
    private String layoutBlockedSeats;

    @Column(name = "owning_unit_id", length = 100)
    private String owningUnitId;

    protected RoomEntity()
    {
    }

    public RoomEntity(UUID id, String code, String name, int capacity)
    {
        this(id, code, name, capacity, true);
    }

    public RoomEntity(UUID id, String code, String name, int capacity, boolean active)
    {
        this.id = id;
        this.code = code;
        this.name = name;
        this.capacity = capacity;
        this.active = active;
    }

    public UUID getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public int getCapacity() { return capacity; }
    public boolean isActive() { return active; }
    public String getLayoutRowLengths() { return layoutRowLengths; }
    public String getLayoutAisleAfterColumns() { return layoutAisleAfterColumns; }
    public String getLayoutBlockedSeats() { return layoutBlockedSeats; }
    public String getOwningUnitId() { return owningUnitId; }
    public void setLayout(String rowLengths, String aisleAfterColumns, String blockedSeats)
    {
        this.layoutRowLengths = rowLengths;
        this.layoutAisleAfterColumns = aisleAfterColumns;
        this.layoutBlockedSeats = blockedSeats;
    }

    public void update(String name, int capacity, boolean active)
    {
        update(name, capacity, active, layoutRowLengths, layoutAisleAfterColumns,
                layoutBlockedSeats, owningUnitId);
    }

    public void update(String name, int capacity, boolean active,
                       String layoutRowLengths, String layoutAisleAfterColumns,
                       String layoutBlockedSeats)
    {
        update(name, capacity, active, layoutRowLengths, layoutAisleAfterColumns,
                layoutBlockedSeats, owningUnitId);
    }

    public void update(String name, int capacity, boolean active,
                       String layoutRowLengths, String layoutAisleAfterColumns,
                       String layoutBlockedSeats, String owningUnitId)
    {
        this.name = name;
        this.capacity = capacity;
        this.active = active;
        this.layoutRowLengths = layoutRowLengths;
        this.layoutAisleAfterColumns = layoutAisleAfterColumns;
        this.layoutBlockedSeats = layoutBlockedSeats;
        this.owningUnitId = owningUnitId;
    }
}
