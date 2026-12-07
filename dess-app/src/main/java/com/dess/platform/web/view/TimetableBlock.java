package com.dess.platform.web.view;

/** One session block inside a day column of the timetable. */
public class TimetableBlock
{
    private final String timeLabel;
    private final String label;
    private final boolean active;

    public TimetableBlock(String timeLabel, String label, boolean active)
    {
        this.timeLabel = timeLabel;
        this.label = label;
        this.active = active;
    }

    public String getTimeLabel()
    {
        return timeLabel;
    }

    public String getLabel()
    {
        return label;
    }

    public boolean isActive()
    {
        return active;
    }
}