package com.dess.platform.web.view;

import java.util.Objects;

/** One teacher assigned to an offering on the group academic page. */
public final class GroupOfferTeacherRow
{
    private final long teacherId;
    private final String name;
    private final String academicRank;

    public GroupOfferTeacherRow(long teacherId, String name, String academicRank)
    {
        this.teacherId = teacherId;
        this.name = Objects.requireNonNull(name, "name is required");
        this.academicRank = academicRank == null ? "" : academicRank;
    }

    public long getTeacherId()
    {
        return teacherId;
    }

    public String getName()
    {
        return name;
    }

    public String getAcademicRank()
    {
        return academicRank;
    }

    public String getLabel()
    {
        return academicRank.isBlank() ? name : name + " — " + academicRank;
    }
}
