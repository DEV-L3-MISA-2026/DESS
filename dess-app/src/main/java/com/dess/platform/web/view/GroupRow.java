package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.ArrayList;
import java.util.List;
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
    private final int depth;
    private final String parentName;
    private final int childCount;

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
        this(id, code, name, owningUnitId, owningUnitLabel, academicPeriodId, periodLabel, active,
                0, null, 0);
    }

    /**
     * @param depth      level in the group tree, 0 for a top-level group
     * @param parentName name of the parent group, or null
     * @param childCount number of direct child groups
     */
    public GroupRow(UUID id, String code, String name, String owningUnitId, String owningUnitLabel,
                    long academicPeriodId, String periodLabel, boolean active,
                    int depth, String parentName, int childCount)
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
        this.depth = Math.max(0, depth);
        this.parentName = parentName == null ? "" : parentName;
        this.childCount = Math.max(0, childCount);
    }

    public UUID getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getOwningUnitId() { return owningUnitId; }
    public String getOwningUnitLabel() { return owningUnitLabel; }
    public long getAcademicPeriodId() { return academicPeriodId; }
    public String getPeriodLabel() { return periodLabel; }
    public boolean isActive() { return active; }
    public int getDepth() { return depth; }
    public String getParentName() { return parentName; }
    public int getChildCount() { return childCount; }

    /** @return true when the group has no child group: it is a class */
    public boolean isLeaf() { return childCount == 0; }

    /** @return "Sub-group of « A » · 2 sub-groups" style note, or an empty string */
    public String getTreeNote()
    {
        List<String> parts = new ArrayList<>();
        if (!parentName.isEmpty())
        {
            parts.add(Messages.get("academic.subGroupOf", parentName));
        }
        if (childCount > 0)
        {
            parts.add(Messages.count(childCount, "academic.subGroupCount.one",
                    "academic.subGroupCount.many"));
        }
        return String.join(" · ", parts);
    }

    /** @return the indentation step for the tree, capped so deep trees stay readable */
    public int getIndent() { return Math.min(depth, 4); }
}
