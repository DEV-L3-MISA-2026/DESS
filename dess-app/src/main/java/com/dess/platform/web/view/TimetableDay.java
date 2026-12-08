package com.dess.platform.web.view;

import java.util.List;

/** One day column of the timetable: a label and its session blocks. */
public class TimetableDay
{
    private final String label;
    private final List<TimetableBlock> blocks;

    public TimetableDay(String label, List<TimetableBlock> blocks)
    {
        this.label = label;
        this.blocks = List.copyOf(blocks);
    }

    public String getLabel()
    {
        return label;
    }

    public List<TimetableBlock> getBlocks()
    {
        return blocks;
    }
}