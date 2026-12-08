package com.dess.platform.web.view;

/** One occupation block in the rooms calendar, positioned by its time. */
public final class RoomCalendarBlock {
    private final String roomLabel;
    private final String occupantLabel;
    private final String timeLabel;
    private final String topPercent;
    private final String heightPercent;

    public RoomCalendarBlock(String roomLabel, String occupantLabel, String timeLabel,
            String topPercent, String heightPercent) {
        this.roomLabel = roomLabel;
        this.occupantLabel = occupantLabel;
        this.timeLabel = timeLabel;
        this.topPercent = topPercent;
        this.heightPercent = heightPercent;
    }

    public String getRoomLabel() {
        return roomLabel;
    }

    public String getOccupantLabel() {
        return occupantLabel;
    }

    public String getTimeLabel() {
        return timeLabel;
    }

    public String getTopPercent() {
        return topPercent;
    }

    public String getHeightPercent() {
        return heightPercent;
    }
}