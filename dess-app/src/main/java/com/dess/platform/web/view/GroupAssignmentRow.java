package com.dess.platform.web.view;

import java.util.Objects;
import java.util.UUID;

/** One student group assigned to a course offering, shown on the offering detail page. */
public final class GroupAssignmentRow
{
    private final UUID groupId;
    private final String code;
    private final String name;
    private final String owningUnitId;

    public GroupAssignmentRow(UUID groupId, String code, String name,
                              String owningUnitId)
    {
        this.groupId = Objects.requireNonNull(groupId, "groupId is required");
        this.code = Objects.requireNonNull(code, "code is required");
        this.name = Objects.requireNonNull(name, "name is required");
        this.owningUnitId = Objects.requireNonNull(owningUnitId, "owningUnitId is required");
    }

    public UUID getGroupId() { return groupId; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getOwningUnitId() { return owningUnitId; }
}
