package com.dess.platform.web.view;

import java.util.List;

public final class RoomCalendarDay {

    private final String label;
    private final List<RoomCalendarBlock> blocks;
    private final String isoDate;

    public RoomCalendarDay(String label, List<RoomCalendarBlock> blocks, String isoDate) {
        this.label = label;
        this.blocks = blocks;
        this.isoDate = isoDate;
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
}