package com.dess.platform.web.view;

public final class RoomCalendarBlock {

    private final String roomLabel;
    private final String occupantLabel;
    private final String timeLabel;
    private final String topPercent;
    private final String heightPercent;
    private final String courseLabel;
    private final String ownerType;
    private final String ownerId;
    private final String bookingId;
    private final String roomId;
    private final String dayIso;

    public RoomCalendarBlock(
            String roomLabel, String occupantLabel, String timeLabel,
            String topPercent, String heightPercent, String courseLabel,
            String ownerType, String ownerId, String bookingId,
            String roomId, String dayIso) {
        this.roomLabel = roomLabel;
        this.occupantLabel = occupantLabel;
        this.timeLabel = timeLabel;
        this.topPercent = topPercent;
        this.heightPercent = heightPercent;
        this.courseLabel = courseLabel;
        this.ownerType = ownerType;
        this.ownerId = ownerId;
        this.bookingId = bookingId;
        this.roomId = roomId;
        this.dayIso = dayIso;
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

    public String getCourseLabel() {
        return courseLabel;
    }

    public String getOwnerType() {
        return ownerType;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public String getBookingId() {
        return bookingId;
    }

    public String getRoomId() {
        return roomId;
    }

    public String getDayIso() {
        return dayIso;
    }
}