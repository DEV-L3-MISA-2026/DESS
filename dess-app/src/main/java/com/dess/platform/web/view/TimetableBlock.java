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
    private final String topPercent;
    private final String heightPercent;
    private final String colorClass;
    private final String detailLabel;

    public TimetableBlock(String timeLabel, String label, boolean active)
    {
        this.timeLabel = timeLabel;
        this.courseLabel = label;
        this.roomLabel = "";
        this.statusLabel = active ? "ACTIVE" : "CANCELLED";
        this.date = null;
        this.topPercent = "0";
        this.heightPercent = "100";
        this.colorClass = "course-color-0";
        this.detailLabel = "";
    }

    public TimetableBlock(LocalDate date, String timeLabel, String courseLabel,
            String roomLabel, boolean active)
    {
        this.date = date;
        this.timeLabel = timeLabel;
        this.courseLabel = courseLabel;
        this.roomLabel = roomLabel;
        this.statusLabel = active ? "ACTIVE" : "CANCELLED";
        this.topPercent = "0";
        this.heightPercent = "100";
        this.colorClass = "course-color-0";
        this.detailLabel = "";
    }

    public TimetableBlock(String timeLabel, String courseLabel, String roomLabel,
            String detailLabel, String topPercent, String heightPercent,
            String colorClass)
    {
        this.date = null;
        this.timeLabel = timeLabel;
        this.courseLabel = courseLabel;
        this.roomLabel = roomLabel;
        this.statusLabel = "ACTIVE";
        this.detailLabel = detailLabel == null ? "" : detailLabel;
        this.topPercent = topPercent;
        this.heightPercent = heightPercent;
        this.colorClass = colorClass;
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

    public String getTopPercent()
    {
        return topPercent;
    }

    public String getHeightPercent()
    {
        return heightPercent;
    }

    public String getColorClass()
    {
        return colorClass;
    }

    public String getDetailLabel()
    {
        return detailLabel;
    }
}