package com.dess.scheduling.domain;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoomLayoutTest
{
    @Test
    void defaultLayoutKeepsUnknownRoomSimple()
    {
        RoomLayout layout = RoomLayout.defaultForCapacity(10);

        assertFalse(layout.configured());
        assertEquals(List.of(4, 4, 2), layout.rowLengths());
        assertEquals(10, layout.usableSeats());
        assertEquals(new RoomLayout.SeatPosition(10, 3, 2), layout.positionOf(10));
    }

    @Test
    void irregularRowsAislesAndBlockedSeats()
    {
        RoomLayout layout = RoomLayout.configured(List.of(6, 8, 8, 6),
                Set.of(3), Set.of(1, 28));

        assertTrue(layout.configured());
        assertEquals(28, layout.totalSeats());
        assertEquals(26, layout.usableSeats());
        assertTrue(layout.isBlocked(1));
        assertFalse(layout.isUsable(28));
        assertFalse(layout.areNeighbours(3, 4));
        assertTrue(layout.areNeighbours(4, 5));
        assertTrue(layout.areNeighbours(4, 10));
    }

    @Test
    void parsesConfiguredLayoutText()
    {
        RoomLayout layout = RoomLayout.configured(RoomLayout.parseRowLengths("6,8,6"),
                RoomLayout.parseNumberSet("3"), RoomLayout.parseNumberSet("2, 19"));

        assertEquals("6,8,6", layout.rowLengthsText());
        assertEquals("3", layout.aisleAfterColumnsText());
        assertEquals("2,19", layout.blockedSeatsText());
    }

    @Test
    void rejectsImpossibleLayout()
    {
        assertThrows(IllegalArgumentException.class,
                () -> RoomLayout.configured(List.of(4, 0), Set.of(), Set.of()));
        assertThrows(IllegalArgumentException.class,
                () -> RoomLayout.configured(List.of(4), Set.of(4), Set.of()));
        assertThrows(IllegalArgumentException.class,
                () -> RoomLayout.configured(List.of(4), Set.of(), Set.of(5)));
    }
}
