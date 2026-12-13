package com.dess.platform.web.view;

import java.time.LocalDate;

/** One session block inside a day column of the timetable. */
public class TimetableBlock
{
    private final String timeLabel;
    private final String courseLabel;
    private final String roomLabel;
    private final String statusLabel;
    private final LocalDate date;

    public TimetableBlock(String timeLabel, String label, boolean active)
    {
        this.timeLabel = timeLabel;
        this.courseLabel = label;
        this.roomLabel = "";
        this.statusLabel = active ? "ACTIVE" : "CANCELLED";
        this.date = null;
    }

    public TimetableBlock(LocalDate date, String timeLabel, String courseLabel,
            String roomLabel, boolean active)
    {
        this.date = date;
        this.timeLabel = timeLabel;
        this.courseLabel = courseLabel;
        this.roomLabel = roomLabel;
        this.statusLabel = active ? "ACTIVE" : "CANCELLED";
    }

    public String getTimeLabel()
    {
        return timeLabel;
    }

    public String getLabel()
    {
        return courseLabel;
    }

    public boolean isActive()
    {
        return "ACTIVE".equals(statusLabel);
    }

    public String getCourseLabel()
    {
        return courseLabel;
    }

    public String getRoomLabel()
    {
        return roomLabel;
    }

    public String getStatusLabel()
    {
        return statusLabel;
    }

    public LocalDate getDate()
    {
        return date;
    }
}