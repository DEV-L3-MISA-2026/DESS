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
        assertEquals("Choose an exam from the list.", errors.get("assessmentId"));
        assertFalse(draft.hasAssessment());
    }

    @Test
    void examOfAnotherCourseIsRefusedCourseFirst()
    {
        ScheduleDraft draft = new ScheduleDraft();
        Map<String, String> errors = new HashMap<>();
        Map<String, String> examCourses = Map.of(
                "exam-info-l1", "INFO-L1-11",
                "exam-info-l2", "INFO-L2-11");
        assertFalse(draft.setCourseAssessment("INFO-L1-11", "exam-info-l2",
                Set.of("INFO-L1-11", "INFO-L2-11"), examCourses, errors));
        assertTrue(errors.get("assessmentId").contains("rattaché au cours"));
        assertFalse(draft.hasAssessment());
        assertTrue(draft.setCourseAssessment("INFO-L1-11", "exam-info-l1",
                Set.of("INFO-L1-11", "INFO-L2-11"), examCourses,
                new HashMap<>()));
        assertEquals("INFO-L1-11", draft.getCourseId());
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

    @Test
    void emptyCandidateAndInvigilatorChoicesStillCountAsChosen()
    {
        ScheduleDraft draft = new ScheduleDraft();

        assertFalse(draft.hasCandidatesChoice());
        assertFalse(draft.hasInvigilatorsChoice());
        assertTrue(draft.setCandidates(List.of(), Set.of(), new HashMap<>()));
        assertTrue(draft.setInvigilators(List.of(), Set.of(), new HashMap<>()));
        assertTrue(draft.hasCandidatesChoice());
        assertTrue(draft.hasInvigilatorsChoice());
        assertTrue(draft.getCandidateIds().isEmpty());
    }

    @Test
    void goingBackAndChangingCandidatesKeepsInvigilatorsAndSlotCriteria()
    {
        ScheduleDraft draft = new ScheduleDraft()
                .withClock(Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"),
                        ZoneOffset.UTC));
        Map<String, String> errors = new HashMap<>();
        assertTrue(draft.setAssessment("a-1", Set.of("a-1"), errors));
        assertTrue(draft.setCandidates(List.of("11"), Set.of(11L, 12L), errors));
        assertTrue(draft.setInvigilators(List.of("21"), Set.of(21L), errors));
        assertTrue(draft.setSlot("r-1", "2026-12-10T09:00", "2026-12-10T11:00",
                Set.of("r-1"), errors));

        assertTrue(draft.setCandidates(List.of("11", "12"), Set.of(11L, 12L), errors));

        assertEquals(List.of(11L, 12L), draft.getCandidateIds());
        assertEquals(List.of(21L), draft.getInvigilatorIds());
        assertFalse(draft.hasInvigilatorsChoice());
        assertFalse(draft.hasSlot());
        assertTrue(draft.hasSlotCriteria());
        assertEquals("r-1", draft.getRoomId());
    }

    @Test
    void changingAssessmentClearsPeopleChoices()
    {
        ScheduleDraft draft = new ScheduleDraft();
        Map<String, String> errors = new HashMap<>();
        assertTrue(draft.setAssessment("a-1", Set.of("a-1", "a-2"), errors));
        assertTrue(draft.setCandidates(List.of(), Set.of(), errors));
        assertTrue(draft.setInvigilators(List.of(), Set.of(), errors));

        assertTrue(draft.setAssessment("a-2", Set.of("a-1", "a-2"), errors));

        assertFalse(draft.hasCandidatesChoice());
        assertFalse(draft.hasInvigilatorsChoice());
    }

    @Test
    void criteriaAreKeptExactlyAfterBackAndReRanking()
    {
        ScheduleDraft draft = new ScheduleDraft();
        draft.rememberSlotCriteria("r-1", "2026-12-21T08:30", "2026-12-21T10:15");

        assertTrue(draft.hasSlotCriteria());
        assertFalse(draft.hasSlot());
        assertEquals("r-1", draft.getRoomId());
        assertEquals("2026-12-21T08:30", draft.getStartsAt());
        assertEquals("2026-12-21T10:15", draft.getEndsAt());
    }

    @Test
    void blockedRoomIsKeptWhenBrowserDoesNotSubmitIt()
    {
        ScheduleDraft draft = new ScheduleDraft();
        draft.rememberSlotCriteria("r-1", "2026-12-21T08:00", "2026-12-21T10:00");

        // Hours changed, the kept room became blocked and disabled, so the
        // browser submits no roomId: room and new hours both stay visible.
        draft.rememberSlotCriteria("", "2026-12-21T09:00", "2026-12-21T11:00");

        assertEquals("r-1", draft.getRoomId());
        assertEquals("2026-12-21T09:00", draft.getStartsAt());
        assertEquals("2026-12-21T11:00", draft.getEndsAt());
        assertFalse(draft.hasSlot());
    }

    @Test
    void changingCandidatesUnconfirmsSlotButKeepsCriteria()
    {
        ScheduleDraft draft = new ScheduleDraft()
                .withClock(Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"),
                        ZoneOffset.UTC));
        Map<String, String> errors = new HashMap<>();
        assertTrue(draft.setCandidates(List.of("11"), Set.of(11L, 12L), errors));
        assertTrue(draft.setSlot("r-1", "2026-12-10T09:00", "2026-12-10T11:00",
                Set.of("r-1"), errors));
        assertTrue(draft.hasSlot());

        assertTrue(draft.setCandidates(List.of("11", "12"), Set.of(11L, 12L), errors));

        assertFalse(draft.hasSlot());
        assertTrue(draft.hasSlotCriteria());
        assertEquals("2026-12-10T09:00", draft.getStartsAt());
    }

    @Test
    void changingSlotKeepsInvigilatorsButRequiresRecheck()
    {
        ScheduleDraft draft = new ScheduleDraft()
                .withClock(Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"),
                        ZoneOffset.UTC));
        Map<String, String> errors = new HashMap<>();
        assertTrue(draft.setSlot("r-1", "2026-12-10T09:00", "2026-12-10T11:00",
                Set.of("r-1", "r-2"), errors));
        assertTrue(draft.setInvigilators(List.of("21"), Set.of(21L), errors));
        assertTrue(draft.hasSlot());
        assertTrue(draft.hasInvigilatorsChoice());

        draft.rememberSlotCriteria("r-2", "2026-12-10T09:00", "2026-12-10T11:00");

        assertEquals(List.of(21L), draft.getInvigilatorIds());
        assertFalse(draft.hasInvigilatorsChoice());
        assertFalse(draft.hasSlot());
        assertEquals("r-2", draft.getRoomId());
    }

    @Test
    void initialEndEqualsStartPlusOfficialDuration60Minutes()
    {
        ScheduleDraft draft = new ScheduleDraft();
        draft.rememberSlotCriteria("r-1", "2027-01-12T09:00",
                "2027-01-12T11:00", false);

        assertTrue(draft.applyInitialDuration(60));
        assertEquals("2027-01-12T09:00", draft.getStartsAt());
        assertEquals("2027-01-12T10:00", draft.getEndsAt());
        assertFalse(draft.isEndManuallyChanged());
    }

    @Test
    void initialEndEqualsStartPlusOfficialDuration120Minutes()
    {
        ScheduleDraft draft = new ScheduleDraft();
        draft.rememberSlotCriteria("r-1", "2027-01-12T09:30",
                "2027-01-12T10:30", false);

        assertTrue(draft.applyInitialDuration(120));
        assertEquals("2027-01-12T11:30", draft.getEndsAt());
    }

    @Test
    void rememberedRangeFromBeforeTheRuleIsRepairedFor60MinuteExam()
    {
        // Exact case seen on screen: Tuesday 12 January 2027, 09:00 to
        // 11:00 remembered for a 60 minute exam, with a 120 minute
        // warning, although the end was never changed by hand.
        ScheduleDraft draft = new ScheduleDraft();
        Map<String, String> errors = new HashMap<>();
        assertTrue(draft.setAssessment("a-60", Set.of("a-60"), errors));
        draft.rememberSlotCriteria("r-1", "2027-01-12T09:00",
                "2027-01-12T11:00", false);

        assertTrue(draft.applyInitialDuration(60));
        assertEquals("2027-01-12T10:00", draft.getEndsAt());
    }

    @Test
    void changingExamRecalculatesInitialEndFromNewDuration()
    {
        ScheduleDraft draft = new ScheduleDraft();
        Map<String, String> errors = new HashMap<>();
        assertTrue(draft.setAssessment("a-120", Set.of("a-120", "a-60"),
                errors));
        draft.rememberSlotCriteria("r-1", "2027-01-12T09:00",
                "2027-01-12T11:00", true);

        assertTrue(draft.setAssessment("a-60", Set.of("a-120", "a-60"),
                errors));
        assertFalse(draft.isEndManuallyChanged());
        assertEquals(null, draft.getStartsAt());
        assertEquals(null, draft.getEndsAt());

        draft.rememberSlotCriteria("r-1", "2027-01-12T09:00",
                "2027-01-12T11:00", false);
        assertTrue(draft.applyInitialDuration(60));
        assertEquals("2027-01-12T10:00", draft.getEndsAt());
    }

    @Test
    void endFollowsStartWhileEndWasNeverChangedByHand()
    {
        ScheduleDraft draft = new ScheduleDraft();
        draft.rememberSlotCriteria("r-1", "2027-01-12T09:00",
                "2027-01-12T10:00", false);
        assertFalse(draft.applyInitialDuration(60));

        // Start moved to 09:30 before any manual end change.
        draft.rememberSlotCriteria("r-1", "2027-01-12T09:30",
                "2027-01-12T10:00", false);
        assertTrue(draft.applyInitialDuration(60));
        assertEquals("2027-01-12T10:30", draft.getEndsAt());
    }

    @Test
    void manualEndIsAcceptedAndKeptExactly()
    {
        // Exam 60 minutes, start 09:00, end changed by hand to 11:00
        // for setup or extra time: accepted, kept, warning only.
        ScheduleDraft draft = new ScheduleDraft()
                .withClock(Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"),
                        ZoneOffset.UTC));
        Map<String, String> errors = new HashMap<>();
        assertTrue(draft.setSlot("r-1", "2027-01-12T09:00",
                "2027-01-12T11:00", Set.of("r-1"), errors, true));
        assertTrue(errors.isEmpty());
        assertTrue(draft.hasSlot());
        assertTrue(draft.isEndManuallyChanged());

        assertFalse(draft.applyInitialDuration(60));
        assertEquals("2027-01-12T11:00", draft.getEndsAt());

        // Going back and re-ranking keep the manual end.
        draft.rememberSlotCriteria("r-1", "2027-01-12T09:00",
                "2027-01-12T11:00", true);
        assertFalse(draft.applyInitialDuration(60));
        assertEquals("2027-01-12T11:00", draft.getEndsAt());
    }

    @Test
    void appliedProposalSlotIsKeptExactly()
    {
        ScheduleDraft draft = new ScheduleDraft();
        draft.rememberSlotCriteria("r-2", "2027-01-12T08:30",
                "2027-01-12T10:15", true);

        assertFalse(draft.applyInitialDuration(60));
        assertEquals("2027-01-12T08:30", draft.getStartsAt());
        assertEquals("2027-01-12T10:15", draft.getEndsAt());
    }

    @Test
    void nonQuarterHourDurationKeepsExactMinute()
    {
        ScheduleDraft draft = new ScheduleDraft();
        draft.rememberSlotCriteria("r-1", "2027-01-12T09:00",
                "2027-01-12T11:00", false);

        assertTrue(draft.applyInitialDuration(50));
        assertEquals("2027-01-12T09:50", draft.getEndsAt());
    }

    @Test
    void changingInvigilatorsKeepsConfirmedSlot()
    {
        ScheduleDraft draft = new ScheduleDraft()
                .withClock(Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"),
                        ZoneOffset.UTC));
        Map<String, String> errors = new HashMap<>();
        assertTrue(draft.setSlot("r-1", "2026-12-10T09:00", "2026-12-10T11:00",
                Set.of("r-1"), errors));

        assertTrue(draft.setInvigilators(List.of("21"), Set.of(21L), errors));

        assertTrue(draft.hasSlot());
        assertTrue(draft.hasInvigilatorsChoice());
    }
}
