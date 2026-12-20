package com.dess.assessment.application;

import com.dess.assessment.domain.SeatAssignment;
import com.dess.scheduling.domain.RoomLayout;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeatAutoAssignerTest
{
    private static final UUID SESSION = UUID.randomUUID();
    private static final UUID OTHER = UUID.randomUUID();

    @Test
    void simpleSingleSessionAlphabetical()
    {
        RoomLayout layout = RoomLayout.defaultForCapacity(6);
        List<SeatAssignment> result = SeatAutoAssigner.assign(layout, List.of(
                candidate(SESSION, 2, "", "Bema"), candidate(SESSION, 1, "", "Aina")),
                List.of(), SeatAutoAssigner.Mode.ALPHABETICAL, false);

        assertEquals(List.of(1L, 2L), result.stream().map(SeatAssignment::personId).toList());
        assertEquals(List.of(1, 2), result.stream().map(SeatAssignment::seatNumber).toList());
    }

    @Test
    void rowByRowKeepsGivenOrderAndSkipsBlocked()
    {
        RoomLayout layout = RoomLayout.configured(List.of(3, 3), Set.of(), Set.of(2));
        List<SeatAssignment> result = SeatAutoAssigner.assign(layout, List.of(
                candidate(SESSION, 3, "", "C"), candidate(SESSION, 1, "", "A")),
                List.of(), SeatAutoAssigner.Mode.ROW_BY_ROW, false);

        assertEquals(List.of(3L, 1L), result.stream().map(SeatAssignment::personId).toList());
        assertEquals(List.of(1, 3), result.stream().map(SeatAssignment::seatNumber).toList());
    }

    @Test
    void spacedModeSeparatesCandidates()
    {
        RoomLayout layout = RoomLayout.configured(List.of(6), Set.of(), Set.of());
        List<SeatAssignment> result = SeatAutoAssigner.assign(layout, List.of(
                candidate(SESSION, 1, "", "A"), candidate(SESSION, 2, "", "B"),
                candidate(SESSION, 3, "", "C")),
                List.of(), SeatAutoAssigner.Mode.SPACED, false);

        assertEquals(3, result.size());
        assertTrue(result.get(2).seatNumber() - result.get(0).seatNumber() >= 4);
    }

    @Test
    void alternateLevelsAvoidsDirectSameLevelNeighbours()
    {
        RoomLayout layout = RoomLayout.configured(List.of(4, 4), Set.of(2), Set.of());
        List<SeatAssignment> result = SeatAutoAssigner.assign(layout, List.of(
                candidate(SESSION, 1, "L1", "A1"), candidate(SESSION, 2, "L1", "A2"),
                candidate(OTHER, 3, "L2", "B1"), candidate(OTHER, 4, "L2", "B2")),
                List.of(), SeatAutoAssigner.Mode.ALTERNATE_LEVELS, false);

        for (int i = 0; i < result.size(); i++)
        {
            for (int j = i + 1; j < result.size(); j++)
            {
                if (result.get(i).sessionId().equals(result.get(j).sessionId()))
                {
                    assertTrue(!layout.areNeighbours(result.get(i).seatNumber(),
                            result.get(j).seatNumber()));
                }
            }
        }
    }

    @Test
    void candidatesWithoutGroupStillFillSimply()
    {
        RoomLayout layout = RoomLayout.defaultForCapacity(4);
        List<SeatAssignment> result = SeatAutoAssigner.assign(layout, List.of(
                candidate(SESSION, 1, "", "A"), candidate(SESSION, 2, null, "B")),
                List.of(), SeatAutoAssigner.Mode.ALTERNATE_LEVELS, false);

        assertEquals(2, result.size());
    }

    @Test
    void manualSeatsStayAndAutomaticOnlyRedoWhenAsked()
    {
        RoomLayout layout = RoomLayout.defaultForCapacity(6);
        SeatAssignment manual = new SeatAssignment(SESSION, 1, 2, SeatAssignment.Source.MANUAL);
        SeatAssignment automatic = new SeatAssignment(SESSION, 2, 3, SeatAssignment.Source.AUTOMATIC);
        List<SeatAutoAssigner.Candidate> candidates = List.of(
                candidate(SESSION, 1, "", "A"), candidate(SESSION, 2, "", "B"),
                candidate(SESSION, 3, "", "C"));

        List<SeatAssignment> kept = SeatAutoAssigner.assign(layout, candidates,
                List.of(manual, automatic), SeatAutoAssigner.Mode.ALPHABETICAL, false);
        assertEquals(List.of(3L), kept.stream().map(SeatAssignment::personId).toList());
        assertEquals(1, kept.get(0).seatNumber());

        List<SeatAssignment> redone = SeatAutoAssigner.assign(layout, candidates,
                List.of(manual, automatic), SeatAutoAssigner.Mode.ALPHABETICAL, true);
        assertEquals(List.of(2L, 3L), redone.stream().map(SeatAssignment::personId).toList());
        assertTrue(redone.stream().noneMatch(seat -> seat.seatNumber() == 2));
    }

    @Test
    void rejectsWhenUsableSeatsAreInsufficient()
    {
        RoomLayout layout = RoomLayout.configured(List.of(2), Set.of(), Set.of(1));
        assertThrows(IllegalArgumentException.class, () -> SeatAutoAssigner.assign(layout,
                List.of(candidate(SESSION, 1, "", "A"), candidate(SESSION, 2, "", "B")),
                List.of(), SeatAutoAssigner.Mode.ROW_BY_ROW, false));
    }

    private static SeatAutoAssigner.Candidate candidate(UUID session, long person,
                                                         String group, String name)
    {
        return new SeatAutoAssigner.Candidate(session, person, group, name);
    }
}
