package com.dess.scheduling.application;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.dess.scheduling.application.ExamRoomAvailabilityPlanner.Occupancy;
import com.dess.scheduling.application.ExamRoomAvailabilityPlanner.PersonOccupancy;
import com.dess.scheduling.application.ExamRoomAvailabilityPlanner.Proposal;
import com.dess.scheduling.application.ExamRoomAvailabilityPlanner.RoomOption;
import com.dess.scheduling.application.ExamRoomAvailabilityPlanner.State;
import com.dess.scheduling.domain.ResourceRef;
import com.dess.scheduling.domain.Room;

class ExamRoomAvailabilityPlannerTest
{
    private static final ZoneId ZONE = ZoneId.of("Indian/Antananarivo");
    // Monday 2026-12-21, Madagascar local time.
    private static final OffsetDateTime START = OffsetDateTime.parse("2026-12-21T09:00:00+03:00");
    private static final OffsetDateTime END = OffsetDateTime.parse("2026-12-21T11:00:00+03:00");
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-12-19T12:00:00+03:00");

    private final Room small = new Room(UUID.randomUUID(), "A1", "Petite", 20);
    private final Room medium = new Room(UUID.randomUUID(), "B2", "Moyenne", 40);
    private final Room large = new Room(UUID.randomUUID(), "C3", "Grande", 80);

    private Occupancy exam(Room room, int candidates)
    {
        return new Occupancy(room.id(), "EXAM_SESSION", UUID.randomUUID(),
                START, END, candidates);
    }

    private Occupancy course(Room room)
    {
        return new Occupancy(room.id(), "SESSION", UUID.randomUUID(),
                START.plusHours(1), END.plusHours(1), 30);
    }

    private List<RoomOption> evaluate(List<Room> rooms, List<Occupancy> occupancies,
                                      Integer candidates, UUID excluding)
    {
        return ExamRoomAvailabilityPlanner.evaluate(rooms, occupancies, START, END,
                candidates, excluding, ZONE);
    }

    @Test
    void freeRoomsFirstTightestCapacityFirst()
    {
        List<RoomOption> options = evaluate(List.of(large, small, medium),
                List.of(), 15, null);
        assertEquals(List.of("A1", "B2", "C3"),
                options.stream().map(option -> option.room().code()).toList());
        assertTrue(options.stream().allMatch(option -> option.state() == State.FREE));
        assertTrue(options.stream().allMatch(RoomOption::selectable));
    }

    @Test
    void sharedRoomShowsExactRemainingPlacesAfterFreeRooms()
    {
        List<RoomOption> options = evaluate(List.of(medium, large),
                List.of(exam(medium, 25)), 10, null);
        assertEquals(State.FREE, options.get(0).state());
        assertEquals(State.SHARED, options.get(1).state());
        assertEquals(25, options.get(1).usedPlaces());
        assertEquals(15, options.get(1).remainingPlaces());
        assertTrue(options.get(1).selectable());
    }

    @Test
    void courseAlwaysBlocksEvenWithPlacesLeft()
    {
        List<RoomOption> options = evaluate(List.of(large),
                List.of(course(large)), 5, null);
        assertEquals(State.COURSE, options.get(0).state());
        assertFalse(options.get(0).selectable());
        assertEquals(1, options.get(0).conflicts().size());
    }

    @Test
    void fullWhenRemainingPlacesBelowCandidates()
    {
        List<RoomOption> options = evaluate(List.of(medium),
                List.of(exam(medium, 35)), 10, null);
        assertEquals(State.FULL, options.get(0).state());
        assertEquals(5, options.get(0).remainingPlaces());
        assertFalse(options.get(0).selectable());
    }

    @Test
    void tooSmallForKnownCandidatesButNotWhenUnknown()
    {
        assertEquals(State.TOO_SMALL,
                evaluate(List.of(small), List.of(), 21, null).get(0).state());
        assertEquals(State.FREE,
                evaluate(List.of(small), List.of(), null, null).get(0).state());
    }

    @Test
    void oldBookingWithoutCandidateCountIsPrudentlyFull()
    {
        List<RoomOption> options = evaluate(List.of(large),
                List.of(exam(large, 0)), 1, null);
        assertEquals(State.FULL, options.get(0).state());
        assertEquals(0, options.get(0).remainingPlaces());
    }

    @Test
    void rescheduledSessionExcludesItself()
    {
        UUID self = UUID.randomUUID();
        Occupancy own = new Occupancy(medium.id(), "EXAM_SESSION", self, START, END, 40);
        assertEquals(State.FULL,
                evaluate(List.of(medium), List.of(own), 10, null).get(0).state());
        RoomOption excluded = evaluate(List.of(medium), List.of(own), 10, self).get(0);
        assertEquals(State.FREE, excluded.state());
        assertTrue(excluded.dayOccupancies().isEmpty());
    }

    @Test
    void blockedRoomsRankedLast()
    {
        List<RoomOption> options = evaluate(List.of(small, medium, large),
                List.of(course(large), exam(medium, 10)), 25, null);
        assertEquals(List.of(State.SHARED, State.COURSE, State.TOO_SMALL),
                options.stream().map(RoomOption::state).toList());
    }

    @Test
    void proposalsKeepDurationWeekdayDaytimeAndHorizon()
    {
        List<Proposal> proposals = ExamRoomAvailabilityPlanner.proposals(
                List.of(medium), List.of(course(medium)), List.of(), START,
                Duration.ofHours(2), 10, null, Map.of(), NOW, ZONE);
        assertFalse(proposals.isEmpty());
        assertTrue(proposals.size() <= 5);
        for (Proposal proposal : proposals)
        {
            assertEquals(Duration.ofHours(2),
                    Duration.between(proposal.startsAt(), proposal.endsAt()));
            var local = proposal.startsAt().atZoneSameInstant(ZONE);
            assertTrue(local.getDayOfWeek().getValue() <= 5);
            assertFalse(local.toLocalTime().isBefore(
                    ExamRoomAvailabilityPlanner.DAY_START));
            assertFalse(proposal.endsAt().atZoneSameInstant(ZONE).toLocalTime()
                    .isAfter(ExamRoomAvailabilityPlanner.DAY_END));
            assertTrue(proposal.startsAt().isAfter(NOW));
            assertFalse(local.toLocalDate().isAfter(
                    START.atZoneSameInstant(ZONE).toLocalDate().plusDays(14)));
        }
    }

    @Test
    void proposalsNeverInThePast()
    {
        OffsetDateTime lateNow = OffsetDateTime.parse("2026-12-21T16:30:00+03:00");
        List<Proposal> proposals = ExamRoomAvailabilityPlanner.proposals(
                List.of(medium), List.of(), List.of(), START, Duration.ofHours(2),
                10, null, Map.of(), lateNow, ZONE);
        assertTrue(proposals.stream().allMatch(
                proposal -> proposal.startsAt().isAfter(lateNow)));
        assertTrue(proposals.stream().noneMatch(proposal ->
                proposal.startsAt().atZoneSameInstant(ZONE).toLocalDate()
                        .equals(START.atZoneSameInstant(ZONE).toLocalDate())));
    }

    @Test
    void proposalsFlagBlockedInvigilatorAndExcludeSelf()
    {
        UUID self = UUID.randomUUID();
        UUID personResource = ResourceRef.personId(7).id();
        PersonOccupancy busy = new PersonOccupancy(personResource,
                UUID.randomUUID(), START, END);
        PersonOccupancy own = new PersonOccupancy(personResource, self,
                START.plusDays(1), END.plusDays(1));
        List<Proposal> proposals = ExamRoomAvailabilityPlanner.proposals(
                List.of(medium), List.of(), List.of(busy, own), START,
                Duration.ofHours(2), 10, self, Map.of(personResource, 7L),
                NOW, ZONE);
        assertFalse(proposals.isEmpty());
        // Clean slots rank before blocked ones, and the own booking on the
        // next day never flags a proposal.
        assertTrue(proposals.get(0).blockedInvigilatorIds().isEmpty());
        assertTrue(proposals.stream()
                .filter(proposal -> proposal.startsAt().equals(START))
                .allMatch(proposal -> proposal.blockedInvigilatorIds()
                        .equals(List.of(7L))));
    }

    @Test
    void proposalsRespectKnownCandidates()
    {
        List<Proposal> proposals = ExamRoomAvailabilityPlanner.proposals(
                List.of(small, medium), List.of(), List.of(), START,
                Duration.ofHours(2), 30, null, Map.of(), NOW, ZONE);
        assertTrue(proposals.stream()
                .allMatch(proposal -> proposal.room().code().equals("B2")));
    }

    @Test
    void noProposalWhenDurationExceedsDaytimeWindow()
    {
        assertTrue(ExamRoomAvailabilityPlanner.proposals(List.of(large), List.of(),
                List.of(), START, Duration.ofHours(12), 10, null, Map.of(),
                NOW, ZONE).isEmpty());
    }

    @Test
    void proposalsDoNotBlockInvigilatorAlreadyInSameRoom()
    {
        UUID personResource = ResourceRef.personId(7).id();
        PersonOccupancy sameRoom = new PersonOccupancy(personResource,
                UUID.randomUUID(), START, END, "EXAM_SESSION", medium.id());
        PersonOccupancy otherRoom = new PersonOccupancy(personResource,
                UUID.randomUUID(), START.plusDays(1), END.plusDays(1),
                "EXAM_SESSION", large.id());
        List<Proposal> proposals = ExamRoomAvailabilityPlanner.proposals(
                List.of(medium), List.of(), List.of(sameRoom, otherRoom), START,
                Duration.ofHours(2), 10, null, Map.of(personResource, 7L),
                NOW, ZONE);
        assertTrue(proposals.stream()
                .filter(proposal -> proposal.startsAt().equals(START))
                .allMatch(proposal -> proposal.blockedInvigilatorIds().isEmpty()));
        assertTrue(proposals.stream()
                .filter(proposal -> proposal.startsAt().equals(START.plusDays(1)))
                .allMatch(proposal -> proposal.blockedInvigilatorIds()
                        .equals(List.of(7L))));
    }
}
