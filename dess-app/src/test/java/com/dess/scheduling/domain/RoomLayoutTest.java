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
    void roomCapacityFollowsConfiguredLayoutAndCanReturnToDefault()
    {
        Room room = new Room(java.util.UUID.randomUUID(), "A101", "Salle A", 30, true);
        Room configured = room.withLayout(RoomLayout.configured(
                List.of(6, 8, 6), Set.of(3), Set.of(1, 20)));

        assertTrue(configured.hasConfiguredLayout());
        assertEquals(18, configured.capacity());
        assertEquals(18, configured.effectiveLayout().usableSeats());
        assertFalse(configured.withoutLayout().hasConfiguredLayout());
        assertEquals(18, configured.withoutLayout().effectiveLayout().usableSeats());
    }

    @Test
    void rectangularLayoutAndParsingErrors()
    {
        RoomLayout layout = RoomLayout.rectangular(3, 5, Set.of(2), Set.of(15));

        assertEquals(3, layout.rows());
        assertEquals(5, layout.columns());
        assertEquals(14, layout.usableSeats());
        assertThrows(IllegalArgumentException.class, () -> RoomLayout.parseRowLengths("6,x"));
        assertThrows(IllegalArgumentException.class,
                () -> RoomLayout.rectangular(0, 5, Set.of(), Set.of()));
        assertFalse(layout.areNeighbours(1, 1));
        assertFalse(layout.areNeighbours(1, 99));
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
