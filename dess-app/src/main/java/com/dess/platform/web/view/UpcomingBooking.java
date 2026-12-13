package com.dess.platform.web.view;

import java.util.Objects;

/** One of the next bookings of a room on the scheduling page. */
public final class UpcomingBooking {
    private final String timeLabel;
    private final String detailLabel;
    private final boolean inProgress;

    public UpcomingBooking(String timeLabel, String detailLabel, boolean inProgress) {
        this.timeLabel = Objects.requireNonNull(timeLabel, "timeLabel is required");
        this.detailLabel = Objects.requireNonNull(detailLabel, "detailLabel is required");
        this.inProgress = inProgress;
    }

    public String getTimeLabel() {
        return timeLabel;
    }

    public String getDetailLabel() {
        return detailLabel;
    }

    public boolean isInProgress() {
        return inProgress;
    }
}
