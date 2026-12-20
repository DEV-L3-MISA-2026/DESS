package com.dess.platform.web.view;

import java.util.Objects;

/** One candidate of a professor's own invigilation session, with their seat. */
public final class ProfessorCandidateRow
{
    private final String name;
    private final String groupLabel;
    private final String seat;

    public ProfessorCandidateRow(String name, String groupLabel, String seat)
    {
        this.name = Objects.requireNonNull(name, "name is required");
        this.groupLabel = groupLabel == null ? "" : groupLabel;
        this.seat = Objects.requireNonNull(seat, "seat is required");
    }

    public String getName()
    {
        return name;
    }

    public String getGroupLabel()
    {
        return groupLabel;
    }

    public String getSeat()
    {
        return seat;
    }
}
