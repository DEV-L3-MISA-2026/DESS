package com.dess.platform.web;

import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WebLocalTimeTest
{
    @Test
    void eightLocalIsStoredFiveUtcAndDisplayedEight()
    {
        OffsetDateTime stored = Web.parseLocal("2026-12-20T08:00");

        assertEquals(OffsetDateTime.of(2026, 12, 20, 5, 0, 0, 0, ZoneOffset.UTC), stored);
        assertEquals("2026-12-20 08:00", Web.moment(stored));
        assertEquals("2026-12-20T08:00", Web.localInput(stored));
    }

    @Test
    void readableLocalKeepsWallClock()
    {
        assertEquals("2026-12-20 08:30", Web.readableLocal("2026-12-20T08:30"));
    }
}
