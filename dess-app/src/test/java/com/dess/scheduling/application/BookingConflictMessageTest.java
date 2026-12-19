package com.dess.scheduling.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.OffsetDateTime;

import org.junit.jupiter.api.Test;

/**
 * Locks the conflict sentence shared by the teaching and exam session
 * modules.
 */
class BookingConflictMessageTest
{
    @Test
    void formatsResourceRangeAndOwner()
    {
        assertEquals("room B202 is already booked from 2026-11-23 12:00 "
                        + "to 2026-11-23 14:00 Madagascar local time by SESSION.",
                BookingConflictMessage.describe("room B202",
                        OffsetDateTime.parse("2026-11-23T09:00:00Z"),
                        OffsetDateTime.parse("2026-11-23T11:00:00Z"),
                        "SESSION"));
    }

    @Test
    void convertsTheRangeToMadagascarLocalTime()
    {
        assertEquals("teacher 7 is already booked from 2026-11-23 12:00 "
                        + "to 2026-11-23 14:00 Madagascar local time by EXAM_SESSION.",
                BookingConflictMessage.describe("teacher 7",
                        OffsetDateTime.parse("2026-11-23T11:00:00+02:00"),
                        OffsetDateTime.parse("2026-11-23T13:00:00+02:00"),
                        "EXAM_SESSION"));
    }

    @Test
    void namesTheResourceType()
    {
        assertEquals("room B202", BookingConflictMessage.roomLabel("B202"));
        assertEquals("the room", BookingConflictMessage.roomLabel(null));
        assertEquals("the room", BookingConflictMessage.roomLabel(" "));
        assertEquals("teacher 7", BookingConflictMessage.teacherLabel(7));
        assertEquals("student group G1", BookingConflictMessage.studentGroupLabel("G1"));
    }

    @Test
    void rejectsMissingParts()
    {
        OffsetDateTime start = OffsetDateTime.parse("2026-11-23T09:00:00Z");
        OffsetDateTime end = OffsetDateTime.parse("2026-11-23T11:00:00Z");

        assertThrows(NullPointerException.class,
                () -> BookingConflictMessage.describe(null, start, end, "SESSION"));
        assertThrows(NullPointerException.class,
                () -> BookingConflictMessage.describe("room B202", null, end, "SESSION"));
        assertThrows(NullPointerException.class,
                () -> BookingConflictMessage.describe("room B202", start, null, "SESSION"));
        assertThrows(NullPointerException.class,
                () -> BookingConflictMessage.describe("room B202", start, end, null));
    }
}
