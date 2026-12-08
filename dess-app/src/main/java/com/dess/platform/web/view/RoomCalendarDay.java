package com.dess.platform.web.view;

import java.util.List;

/** One day column of the rooms calendar. */
public final class RoomCalendarDay {
    private final String label;
    private final List<RoomCalendarBlock> blocks;

    public RoomCalendarDay(String label, List<RoomCalendarBlock> blocks) {
        this.label = label;
        this.blocks = List.copyOf(blocks);
    }

    public String getLabel() {
        return label;
    }

    public List<RoomCalendarBlock> getBlocks() {
        return blocks;
    }
}