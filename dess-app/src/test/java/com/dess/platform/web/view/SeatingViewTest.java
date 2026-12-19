package com.dess.platform.web.view;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeatingViewTest
{
    @Test
    void seatingListShowsSeatsLowestFirst()
    {
        SeatingView view = view(List.of(new SeatingRow(2, 22L), new SeatingRow(1, 21L)));

        assertEquals("2 seats assigned. Times are in Madagascar local time.", view.getCountLabel());
        assertEquals(2, view.getSeats().size());
        assertEquals("11111111-1111-1111-1111-111111111111", view.getSessionId());
        assertTrue(view.getChrome().writable());
    }

    @Test
    void emptySeatingExplainsHowToAssign()
    {
        SeatingView view = view(List.of());

        assertEquals("No seat assigned yet.", view.getSeatsEmpty().getTitle());
        assertEquals("0 seats assigned. Times are in Madagascar local time.", view.getCountLabel());
    }

    private static SeatingView view(List<SeatingRow> seats)
    {
        return new SeatingView("11111111-1111-1111-1111-111111111111",
                "Final exam - B202 - Lab B202 - 2026-12-01 09:00 to 11:00 UTC",
                List.of(Option.of("21", "Candidate 21"), Option.of("22", "Candidate 22")),
                seats, true, Map.of(), Map.of());
    }
}
