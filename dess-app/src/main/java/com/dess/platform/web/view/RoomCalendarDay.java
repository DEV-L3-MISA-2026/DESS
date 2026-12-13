package com.dess.platform.web.view;

import java.util.List;

public final class RoomCalendarDay {

    private final String label;
    private final List<RoomCalendarBlock> blocks;
    private final String isoDate;
    private final boolean selected;

    public RoomCalendarDay(String label, List<RoomCalendarBlock> blocks, String isoDate) {
        this(label, blocks, isoDate, false);
    }

    public RoomCalendarDay(String label, List<RoomCalendarBlock> blocks, String isoDate,
                           boolean selected) {
        this.label = label;
        this.blocks = blocks;
        this.isoDate = isoDate;
        this.selected = selected;
    }

    public String getLabel() {
        return label;
    }

    public List<RoomCalendarBlock> getBlocks() {
        return blocks;
    }

    public String getIsoDate() {
        return isoDate;
    }

    public boolean isSelected() {
        return selected;
    }
}
