package com.dess.platform.web.view;

import java.util.Objects;
import java.util.UUID;

/** One student group row on the groups page. */
public final class GroupRow
{
    private final UUID id;
    private final String code;
    private final String name;
    private final String owningUnitId;
    private final String owningUnitLabel;
    private final long academicPeriodId;
    private final String periodLabel;
    private final boolean active;

    public GroupRow(UUID id, String code, String name, String owningUnitId,
                    long academicPeriodId, String periodLabel, boolean active)
    {
        this(id, code, name, owningUnitId, owningUnitId, academicPeriodId, periodLabel, active);
    }

    /**
     * @param owningUnitLabel name of the owning unit with its path, shown instead of its
     *                        identifier (R1); the identifier when the unit is unknown
     */
    public GroupRow(UUID id, String code, String name, String owningUnitId, String owningUnitLabel,
                    long academicPeriodId, String periodLabel, boolean active)
    {
        this.id = Objects.requireNonNull(id, "id is required");
        this.code = Objects.requireNonNull(code, "code is required");
        this.name = Objects.requireNonNull(name, "name is required");
        this.owningUnitId = Objects.requireNonNull(owningUnitId, "owningUnitId is required");
        this.owningUnitLabel = owningUnitLabel == null || owningUnitLabel.isBlank()
                ? owningUnitId : owningUnitLabel;
        this.academicPeriodId = academicPeriodId;
        this.periodLabel = periodLabel == null ? "" : periodLabel;
        this.active = active;
    }

    public UUID getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getOwningUnitId() { return owningUnitId; }
    public String getOwningUnitLabel() { return owningUnitLabel; }
    public long getAcademicPeriodId() { return academicPeriodId; }
    public String getPeriodLabel() { return periodLabel; }
    public boolean isActive() { return active; }
}
