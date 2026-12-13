package com.dess.platform.web.view;

import java.util.Objects;

/** Selected day and week navigation for the room availability calendar. */
public final class AvailabilityNavigation {
    private final String selectedDayIso;
    private final String selectedDayLabel;
    private final String weekLabel;
    private final String previousDayUrl;
    private final String nextDayUrl;

    public AvailabilityNavigation(String selectedDayIso, String selectedDayLabel,
                                  String weekLabel, String previousDayUrl, String nextDayUrl) {
        this.selectedDayIso = Objects.requireNonNull(selectedDayIso, "selectedDayIso is required");
        this.selectedDayLabel = Objects.requireNonNull(selectedDayLabel,
                "selectedDayLabel is required");
        this.weekLabel = Objects.requireNonNull(weekLabel, "weekLabel is required");
        this.previousDayUrl = Objects.requireNonNull(previousDayUrl, "previousDayUrl is required");
        this.nextDayUrl = Objects.requireNonNull(nextDayUrl, "nextDayUrl is required");
    }

    public String getSelectedDayIso() {
        return selectedDayIso;
    }

    public String getSelectedDayLabel() {
        return selectedDayLabel;
    }

    public String getWeekLabel() {
        return weekLabel;
    }

    public String getPreviousDayUrl() {
        return previousDayUrl;
    }

    public String getNextDayUrl() {
        return nextDayUrl;
    }
}
