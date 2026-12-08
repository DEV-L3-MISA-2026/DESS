package com.dess.platform.web.view;

/**
 * One line of the class tree shown by the timetable: an organisational unit,
 * or a student group (the leaf). A leaf carries the group id and is clickable;
 * a unit row has an empty group id.
 */
public class ClassRow
{
    private final int depth;
    private final String label;
    private final String groupId;

    public ClassRow(int depth, String label, String groupId)
    {
        this.depth = depth;
        this.label = label;
        this.groupId = groupId;
    }

    public int getDepth()
    {
        return depth;
    }

    public String getLabel()
    {
        return label;
    }

    public String getGroupId()
    {
        return groupId;
    }
}