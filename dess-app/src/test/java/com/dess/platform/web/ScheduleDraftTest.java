package com.dess.platform.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

class ScheduleDraftTest
{
    @Test
    void assessmentFromTheListIsStored()
    {
        ScheduleDraft draft = new ScheduleDraft();
        Map<String, String> errors = new HashMap<>();

        assertTrue(draft.setAssessment("a-1", Set.of("a-1", "a-2"), errors));
        assertTrue(errors.isEmpty());
        assertTrue(draft.hasAssessment());
    }

    @Test
    void unknownAssessmentIsRejected()
    {
        ScheduleDraft draft = new ScheduleDraft();
        Map<String, String> errors = new HashMap<>();

        assertFalse(draft.setAssessment("pasted-id", Set.of("a-1"), errors));
        assertEquals("Choose an assessment from the list.", errors.get("assessmentId"));
        assertFalse(draft.hasAssessment());
    }

    @Test
    void validSlotIsStored()
    {
        ScheduleDraft draft = new ScheduleDraft()
                .withClock(Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"),
                        ZoneOffset.UTC));
        Map<String, String> errors = new HashMap<>();

        assertTrue(draft.setSlot("r-1", "2026-12-10T09:00", "2026-12-10T11:00",
                Set.of("r-1"), errors));
        assertTrue(errors.isEmpty());
        assertTrue(draft.hasSlot());
    }

    @Test
    void unknownRoomIsRejected()
    {
        ScheduleDraft draft = new ScheduleDraft()
                .withClock(Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"),
                        ZoneOffset.UTC));
        Map<String, String> errors = new HashMap<>();

        assertFalse(draft.setSlot("pasted-id", "2026-12-10T09:00", "2026-12-10T11:00",
                Set.of("r-1"), errors));
        assertEquals("Choose a room from the list.", errors.get("roomId"));
    }

    @Test
    void endBeforeStartIsRejected()
    {
        ScheduleDraft draft = new ScheduleDraft()
                .withClock(Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"),
                        ZoneOffset.UTC));
        Map<String, String> errors = new HashMap<>();

        assertFalse(draft.setSlot("r-1", "2026-12-10T11:00", "2026-12-10T09:00",
                Set.of("r-1"), errors));
        assertEquals("The end must be after the start.", errors.get("endsAt"));
    }

    @Test
    void pastDateIsRejected()
    {
        ScheduleDraft draft = new ScheduleDraft()
                .withClock(Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"),
                        ZoneOffset.UTC));
        Map<String, String> errors = new HashMap<>();

        assertFalse(draft.setSlot("r-1", "2026-11-30T09:00", "2026-11-30T11:00",
                Set.of("r-1"), errors));
        assertEquals("The date must be today or later.", errors.get("startsAt"));
    }

    @Test
    void weekendDateIsRejected()
    {
        ScheduleDraft draft = new ScheduleDraft()
                .withClock(Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"),
                        ZoneOffset.UTC));
        Map<String, String> errors = new HashMap<>();

        assertFalse(draft.setSlot("r-1", "2026-12-12T09:00", "2026-12-12T11:00",
                Set.of("r-1"), errors));
        assertEquals("Sessions cannot be scheduled on weekends. Choose a weekday.",
                errors.get("startsAt"));
    }

    @Test
    void onlyEligibleCandidatesAreStored()
    {
        ScheduleDraft draft = new ScheduleDraft();
        Map<String, String> errors = new HashMap<>();

        assertTrue(draft.setCandidates(List.of("9200002"), Set.of(9200002L), errors));
        assertEquals(List.of(9200002L), draft.getCandidateIds());
    }

    @Test
    void ineligibleCandidateIsRejectedWithTheId()
    {
        ScheduleDraft draft = new ScheduleDraft();
        Map<String, String> errors = new HashMap<>();

        assertFalse(draft.setCandidates(List.of("9200001"), Set.of(9200002L), errors));
        assertTrue(errors.get("candidates").contains("9200001"));
        assertTrue(draft.getCandidateIds().isEmpty());
    }

    @Test
    void duplicateCandidateIsRejected()
    {
        ScheduleDraft draft = new ScheduleDraft();
        Map<String, String> errors = new HashMap<>();

        assertFalse(draft.setCandidates(List.of("9200002", "9200002"), Set.of(9200002L),
                errors));
        assertEquals("A person cannot appear twice.", errors.get("candidates"));
    }

    @Test
    void onlyTeachersInvigilate()
    {
        ScheduleDraft draft = new ScheduleDraft();
        Map<String, String> errors = new HashMap<>();

        assertTrue(draft.setInvigilators(List.of("9200001"), Set.of(9200001L), errors));
        assertEquals(List.of(9200001L), draft.getInvigilatorIds());
    }

    @Test
    void nonTeacherInvigilatorIsRejectedWithTheId()
    {
        ScheduleDraft draft = new ScheduleDraft();
        Map<String, String> errors = new HashMap<>();

        assertFalse(draft.setInvigilators(List.of("9200002"), Set.of(9200001L), errors));
        assertTrue(errors.get("invigilators").contains("9200002"));
    }

    @Test
    void emptyChoicesAreStoredAsNone()
    {
        ScheduleDraft draft = new ScheduleDraft();

        assertTrue(draft.setCandidates(List.of(), Set.of(9200002L), new HashMap<>()));
        assertTrue(draft.setInvigilators(null, Set.of(9200001L), new HashMap<>()));
        assertTrue(draft.getCandidateIds().isEmpty());
        assertTrue(draft.getInvigilatorIds().isEmpty());
    }
}
