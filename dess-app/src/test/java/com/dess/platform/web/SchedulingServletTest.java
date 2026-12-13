package com.dess.platform.web;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class SchedulingServletTest
{
    @Test
    void dayNavigationWithoutASelectedRoom()
    {
        assertEquals("?section=availability&day=2026-11-23",
                SchedulingServlet.availabilityUrl("", LocalDate.of(2026, 11, 23)));
    }

    @Test
    void dayNavigationKeepsTheSelectedRoom()
    {
        UUID roomId = UUID.fromString("11111111-2222-3333-4444-555555555555");

        assertEquals("?section=availability&day=2026-11-24&room=" + roomId,
                SchedulingServlet.availabilityUrl(roomId.toString(),
                        LocalDate.of(2026, 11, 24)));
    }
}
