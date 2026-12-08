package com.dess.platform.web.view;

public final class RoomCalendarBlock {

    private final String roomLabel;
    private final String occupantLabel;
    private final String timeLabel;
    private final String topPercent;
    private final String heightPercent;
    private final String courseLabel;

    public RoomCalendarBlock(String roomLabel, String occupantLabel, String timeLabel,
                             String topPercent, String heightPercent, String courseLabel) {
        this.roomLabel = roomLabel;
        this.occupantLabel = occupantLabel;
        this.timeLabel = timeLabel;
        this.topPercent = topPercent;
        this.heightPercent = heightPercent;
        this.courseLabel = courseLabel;
    }

    public String getRoomLabel() { return roomLabel; }
    public String getOccupantLabel() { return occupantLabel; }
    public String getTimeLabel() { return timeLabel; }
    public String getTopPercent() { return topPercent; }
    public String getHeightPercent() { return heightPercent; }
    public String getCourseLabel() { return courseLabel; }
}