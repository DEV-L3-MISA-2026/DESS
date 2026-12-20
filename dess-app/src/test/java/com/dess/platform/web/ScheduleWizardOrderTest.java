package com.dess.platform.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

class ScheduleWizardOrderTest
{
    @Test
    void directAccessStopsAtFirstMissingStep()
    {
        ScheduleDraft draft = new ScheduleDraft()
                .withClock(Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"),
                        ZoneOffset.UTC));
        Map<String, String> errors = new HashMap<>();

        assertEquals(1, ScheduleWizardServlet.highestAccessibleStep(draft));
        assertTrue(draft.setAssessment("a-1", Set.of("a-1"), errors));
        assertEquals(2, ScheduleWizardServlet.highestAccessibleStep(draft));
        draft.chooseSessionKind(
                "NORMAL");
        assertEquals(3, ScheduleWizardServlet.highestAccessibleStep(draft));
        assertTrue(draft.setCandidates(List.of(), Set.of(), errors));
        assertEquals(4, ScheduleWizardServlet.highestAccessibleStep(draft));
        assertTrue(draft.setSlot("r-1", "2026-12-10T09:00", "2026-12-10T11:00",
                Set.of("r-1"), errors));
        assertEquals(5, ScheduleWizardServlet.highestAccessibleStep(draft));
        assertTrue(draft.setPlacement(new PlacementForm.Proposal(
                com.dess.assessment.domain.PlacementMode.FREE,
                Map.of(), List.of()), Set.of(), errors));
        assertEquals(6, ScheduleWizardServlet.highestAccessibleStep(draft));
        assertTrue(draft.setInvigilators(List.of(), Set.of(), errors));
        assertEquals(7, ScheduleWizardServlet.highestAccessibleStep(draft));
    }

    @Test
    void finalErrorsReturnToTheStepThatFixesThem()
    {
        assertEquals(3, ScheduleWizardServlet.createErrorStep(
                new IllegalArgumentException("candidate is not eligible")));
        assertEquals(4, ScheduleWizardServlet.createErrorStep(
                new IllegalArgumentException("room capacity is insufficient")));
        assertEquals(6, ScheduleWizardServlet.createErrorStep(
                new IllegalArgumentException("invigilator not found: 21")));
        assertEquals(4, ScheduleWizardServlet.createErrorStep(
                new IllegalArgumentException("room is inactive: AMPHI-A")));
        assertEquals(4, ScheduleWizardServlet.createErrorStep(
                new IllegalArgumentException("startsAt must be before endsAt")));
    }
}
