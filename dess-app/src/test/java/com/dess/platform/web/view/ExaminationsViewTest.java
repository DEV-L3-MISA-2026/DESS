package com.dess.platform.web.view;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExaminationsViewTest
{
    @Test
    void dayIsExplicitAndGroupsAreKept()
    {
        ExaminationsView view = new ExaminationsView(LocalDate.parse("2026-11-25"),
                List.of(new TimetableRoomGroup("B202 - Lab B202",
                                List.of(row("09:00", "11:00", "B202 - Lab B202"))),
                        new TimetableRoomGroup("A101 - Hall",
                                List.of(row("13:00", "15:00", "A101 - Hall")))));

        assertEquals("Wednesday, 25 November 2026", view.getDayLabel());
        assertEquals("2026-11-25", view.getDayValue());
        assertEquals("2026-11-24", view.getPreviousDayValue());
        assertEquals("2026-11-26", view.getNextDayValue());
        assertEquals(2, view.getGroups().size());
        assertEquals("B202 - Lab B202", view.getGroups().get(0).getRoom());
        assertEquals("2 sessions in 2 rooms on Wednesday, 25 November 2026. Times are in Madagascar local time.",
                view.getCountLabel());
    }

    @Test
    void emptyDayNamesTheDay()
    {
        ExaminationsView view = new ExaminationsView(LocalDate.parse("2026-11-26"), List.of());

        assertEquals("No exam session on Thursday, 26 November 2026.",
                view.getSessionsEmpty().getTitle());
        assertEquals("0 sessions in 0 rooms on Thursday, 26 November 2026. Times are in Madagascar local time.",
                view.getCountLabel());
    }

    private static SessionRow row(String startsAt, String endsAt, String room)
    {
        return new SessionRow(startsAt, endsAt, room, 3, 2);
    }
}
