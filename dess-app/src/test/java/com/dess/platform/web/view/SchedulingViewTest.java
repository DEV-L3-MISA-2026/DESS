package com.dess.platform.web.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class SchedulingViewTest
{
    @Test
    void exposesTheNextBookingsOfARoom()
    {
        RoomRow room = new RoomRow("room-1", "A101", "Room A101", 30, true,
                List.of(new UpcomingBooking("Mon 23 Nov 09:00-11:00",
                        "DEMO-CS101 — G1", true)));

        assertEquals("Mon 23 Nov 09:00-11:00",
                room.getUpcoming().get(0).getTimeLabel());
        assertEquals("DEMO-CS101 — G1",
                room.getUpcoming().get(0).getDetailLabel());
        assertTrue(room.getUpcoming().get(0).isInProgress());
    }

    @Test
    void aRoomWithoutUpcomingBookingsHasAnEmptyList()
    {
        RoomRow room = new RoomRow("room-1", "A101", "Room A101", 30, true);

        assertTrue(room.getUpcoming().isEmpty());
    }

    @Test
    void exposesTheSelectedDayAndItsNavigation()
    {
        AvailabilityNavigation navigation = new AvailabilityNavigation(
                "2026-11-23", "Monday 23 Nov", "Monday 23 Nov - Saturday 28 Nov",
                "?section=availability&day=2026-11-22",
                "?section=availability&day=2026-11-24");
        SchedulingView view = new SchedulingView(List.of(), List.of(), false,
                Map.of(), Map.of(), "availability", List.of(), "", List.of(),
                "", "", List.of(), List.of(), "", false, "", "", List.of(),
                navigation, List.of(), "", "");

        assertEquals("Monday 23 Nov",
                view.getAvailabilityNavigation().getSelectedDayLabel());
        assertEquals("?section=availability&day=2026-11-24",
                view.getAvailabilityNavigation().getNextDayUrl());
    }

    @Test
    void exposesTheSelectedTimetableRoom()
    {
        AvailabilityNavigation navigation = new AvailabilityNavigation(
                "", "", "", "", "");
        SchedulingView view = new SchedulingView(List.of(), List.of(), false,
                Map.of(), Map.of(), "roomTimetable", List.of(), "", List.of(),
                "", "", List.of(), List.of(), "", false, "", "", List.of(),
                navigation, List.of(), "", "A101 - Room A101");

        assertEquals("A101 - Room A101", view.getSelectedTimetableRoom());
    }

    @Test
    void marksTheSelectedCalendarDay()
    {
        RoomCalendarDay day = new RoomCalendarDay("Monday 23 Nov", List.of(),
                "2026-11-23", true);

        assertTrue(day.isSelected());
        assertFalse(new RoomCalendarDay("Tuesday 24 Nov", List.of(),
                "2026-11-24").isSelected());
    }
}
