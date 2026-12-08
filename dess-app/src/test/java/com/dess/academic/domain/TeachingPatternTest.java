package com.dess.academic.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class TeachingPatternTest
{
    private static final UUID OFFERING_ID = UUID.randomUUID();
    private static final UUID ROOM_ID = UUID.randomUUID();
    private static final LocalTime START = LocalTime.of(9, 0);
    private static final LocalTime END = LocalTime.of(10, 0);

    @Test
    void createsAWeeklyPatternInUtc()
    {
        TeachingPattern pattern = pattern(DayOfWeek.MONDAY, START, END);

        assertEquals(OFFERING_ID, pattern.courseOfferingId());
        assertEquals(ROOM_ID, pattern.roomId());
        assertEquals(DayOfWeek.MONDAY, pattern.dayOfWeek());
        assertEquals(START, pattern.startTime());
        assertEquals(END, pattern.endTime());
        assertEquals("professor@example.com", pattern.createdBy());
        assertEquals(ZoneOffset.UTC, pattern.createdAt().getOffset());
    }

    @Test
    void rejectsAnEndBeforeTheStart()
    {
        assertThrows(IllegalArgumentException.class,
                () -> pattern(DayOfWeek.MONDAY, END, START));
    }

    @Test
    void rejectsAnEmptyRange()
    {
        assertThrows(IllegalArgumentException.class,
                () -> pattern(DayOfWeek.MONDAY, START, START));
    }

    @Test
    void rejectsABlankCreator()
    {
        assertThrows(IllegalArgumentException.class,
                () -> TeachingPattern.create(OFFERING_ID, ROOM_ID, DayOfWeek.MONDAY,
                        START, END, " "));
    }

    @Test
    void occursOnlyOnItsWeekday()
    {
        TeachingPattern pattern = pattern(DayOfWeek.MONDAY, START, END);

        assertTrue(pattern.occursOn(LocalDate.of(2026, 11, 2)));
        assertFalse(pattern.occursOn(LocalDate.of(2026, 11, 3)));
    }

    @Test
    void unfoldsAnOccurrenceAtThePatternTime()
    {
        TeachingPattern pattern = pattern(DayOfWeek.MONDAY, START, END);
        LocalDate monday = LocalDate.of(2026, 11, 2);

        assertEquals(OffsetDateTime.parse("2026-11-02T09:00:00Z"),
                pattern.startsAtOn(monday));
        assertEquals(OffsetDateTime.parse("2026-11-02T10:00:00Z"),
                pattern.endsAtOn(monday));
    }

    @Test
    void rejectsAnOccurrenceOnAnotherWeekday()
    {
        TeachingPattern pattern = pattern(DayOfWeek.MONDAY, START, END);
        LocalDate tuesday = LocalDate.of(2026, 11, 3);

        assertThrows(IllegalArgumentException.class,
                () -> pattern.startsAtOn(tuesday));
        assertThrows(IllegalArgumentException.class,
                () -> pattern.endsAtOn(tuesday));
    }

    private static TeachingPattern pattern(DayOfWeek day, LocalTime start, LocalTime end)
    {
        return TeachingPattern.create(OFFERING_ID, ROOM_ID, day, start, end,
                "professor@example.com");
    }
}
