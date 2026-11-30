package com.dess.assessment.domain;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class ExamSessionTest
{
    private static final String CREATED_BY = "professor@example.com";

    @Test
    void createsSessionWithoutCandidatesOrInvigilators()
    {
        OffsetDateTime start = OffsetDateTime.parse("2026-11-23T09:00:00+03:00");
        OffsetDateTime end = OffsetDateTime.parse("2026-11-23T11:00:00+03:00");
        UUID assessmentId = UUID.randomUUID();
        UUID roomId = UUID.randomUUID();

        ExamSession session = ExamSession.create(assessmentId, roomId, start, end, CREATED_BY);

        assertEquals(assessmentId, session.assessmentId());
        assertEquals(roomId, session.roomId());
        assertEquals(ZoneOffset.UTC, session.startsAt().getOffset());
        assertEquals(start.withOffsetSameInstant(ZoneOffset.UTC), session.startsAt());
        assertEquals(List.of(), session.candidatePersonIds());
        assertEquals(List.of(), session.invigilatorPersonIds());
        assertEquals(CREATED_BY, session.createdBy());
        assertFalse(session.isCancelled());
    }

    @Test
    void linksCandidatesAndInvigilators()
    {
        ExamSession session = session().withCandidates(List.of(11L, 12L)).withInvigilators(List.of(21L));

        assertEquals(List.of(11L, 12L), session.candidatePersonIds());
        assertEquals(List.of(21L), session.invigilatorPersonIds());
    }

    @Test
    void newSessionIsActiveAndCancellationKeepsItsFields()
    {
        ExamSession session = session();

        assertEquals(ExamSessionStatus.ACTIVE, session.status());

        ExamSession cancelled = session.cancelled("admin", java.time.OffsetDateTime.now());

        assertEquals(ExamSessionStatus.CANCELLED, cancelled.status());
        assertEquals(session.id(), cancelled.id());
        assertEquals(session.assessmentId(), cancelled.assessmentId());
        assertEquals(session.roomId(), cancelled.roomId());
        assertEquals(session.startsAt(), cancelled.startsAt());
        assertEquals(session.endsAt(), cancelled.endsAt());
        assertEquals(session.candidatePersonIds(), cancelled.candidatePersonIds());
        assertEquals(session.invigilatorPersonIds(), cancelled.invigilatorPersonIds());
    }

    @Test
    void movesToAnotherRoomAndTime()
    {
        ExamSession session = session();
        UUID newRoomId = UUID.randomUUID();
        ExamSession moved = session.withSchedule(newRoomId,
                OffsetDateTime.parse("2026-11-24T13:00:00Z"),
                OffsetDateTime.parse("2026-11-24T15:00:00Z"));

        assertEquals(newRoomId, moved.roomId());
        assertEquals(OffsetDateTime.parse("2026-11-24T13:00:00Z"), moved.startsAt());
        assertEquals(OffsetDateTime.parse("2026-11-24T15:00:00Z"), moved.endsAt());
        assertEquals(session.assessmentId(), moved.assessmentId());
        assertEquals(session.candidatePersonIds(), moved.candidatePersonIds());
        assertEquals(ExamSessionStatus.ACTIVE, moved.status());
    }

    @Test
    void keepsItsOwnCopyOfPersonLists()
    {
        ExamSession session = session().withCandidates(List.of(11L, 12L));

        assertThrows(UnsupportedOperationException.class,
                () -> session.candidatePersonIds().add(13L));
    }

    @Test
    void detectsOverlappingSessions()
    {
        ExamSession first = session();
        ExamSession overlapping = ExamSession.create(UUID.randomUUID(), UUID.randomUUID(),
                OffsetDateTime.parse("2026-11-23T10:00:00Z"),
                OffsetDateTime.parse("2026-11-23T12:00:00Z"), CREATED_BY);
        ExamSession adjacent = ExamSession.create(UUID.randomUUID(), UUID.randomUUID(),
                OffsetDateTime.parse("2026-11-23T11:00:00Z"),
                OffsetDateTime.parse("2026-11-23T12:00:00Z"), CREATED_BY);

        assertTrue(first.overlaps(overlapping));
        assertFalse(first.overlaps(adjacent));
    }

    @Test
    void rejectsZeroLengthRange()
    {
        OffsetDateTime start = OffsetDateTime.parse("2026-11-23T09:00:00Z");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> ExamSession.create(UUID.randomUUID(), UUID.randomUUID(), start, start,
                        CREATED_BY));

        assertEquals("startsAt must be before endsAt", exception.getMessage());
    }

    @Test
    void rejectsReversedRange()
    {
        assertThrows(IllegalArgumentException.class,
                () -> ExamSession.create(UUID.randomUUID(), UUID.randomUUID(),
                        OffsetDateTime.parse("2026-11-23T11:00:00Z"),
                        OffsetDateTime.parse("2026-11-23T09:00:00Z"), CREATED_BY));
    }

    @Test
    void rejectsMissingAssessmentOrRoom()
    {
        OffsetDateTime start = OffsetDateTime.parse("2026-11-23T09:00:00Z");
        OffsetDateTime end = OffsetDateTime.parse("2026-11-23T11:00:00Z");

        assertThrows(NullPointerException.class,
                () -> ExamSession.create(null, UUID.randomUUID(), start, end, CREATED_BY));
        assertThrows(NullPointerException.class,
                () -> ExamSession.create(UUID.randomUUID(), null, start, end, CREATED_BY));
    }

    @Test
    void rejectsDuplicateCandidate()
    {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> session().withCandidates(List.of(11L, 11L)));

        assertEquals("a candidate must appear only once", exception.getMessage());
    }

    @Test
    void rejectsDuplicateInvigilator()
    {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> session().withInvigilators(List.of(21L, 21L)));

        assertEquals("an invigilator must appear only once", exception.getMessage());
    }

    @Test
    void rejectsPersonAsBothCandidateAndInvigilator()
    {
        ExamSession session = session().withCandidates(List.of(11L, 12L));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> session.withInvigilators(List.of(12L)));

        assertEquals("a person cannot be both a candidate and an invigilator",
                exception.getMessage());
    }

    @Test
    void rejectsNullPersonId()
    {
        List<Long> candidates = new java.util.ArrayList<>();
        candidates.add(null);

        assertThrows(IllegalArgumentException.class, () -> session().withCandidates(candidates));
    }

    @Test
    void rejectsMissingOrBlankCreator()
    {
        OffsetDateTime start = OffsetDateTime.parse("2026-11-23T09:00:00Z");
        OffsetDateTime end = OffsetDateTime.parse("2026-11-23T11:00:00Z");

        assertThrows(IllegalArgumentException.class,
                () -> ExamSession.create(UUID.randomUUID(), UUID.randomUUID(), start, end, null));
        assertThrows(IllegalArgumentException.class,
                () -> ExamSession.create(UUID.randomUUID(), UUID.randomUUID(), start, end, "  "));
    }

    @Test
    void rejectsCreatorOverTwoHundredCharacters()
    {
        OffsetDateTime start = OffsetDateTime.parse("2026-11-23T09:00:00Z");
        OffsetDateTime end = OffsetDateTime.parse("2026-11-23T11:00:00Z");

        assertThrows(IllegalArgumentException.class,
                () -> ExamSession.create(UUID.randomUUID(), UUID.randomUUID(), start, end,
                        "a".repeat(201)));
    }

    @Test
    void cancelledCopyNamesActorAndTime()
    {
        OffsetDateTime at = OffsetDateTime.parse("2026-11-29T20:00:00Z");

        ExamSession cancelled = session().cancelled("admin", at);

        assertTrue(cancelled.isCancelled());
        assertEquals("admin", cancelled.cancelledBy());
        assertEquals(at, cancelled.cancelledAt());
        assertEquals(CREATED_BY, cancelled.createdBy());
        assertFalse(session().isCancelled());
    }

    @Test
    void rejectsCancelledWithoutActorOrTime()
    {
        OffsetDateTime at = OffsetDateTime.parse("2026-11-29T20:00:00Z");

        assertThrows(IllegalArgumentException.class, () -> session().cancelled(null, at));
        assertThrows(IllegalArgumentException.class, () -> session().cancelled("admin", null));
        assertThrows(IllegalArgumentException.class, () -> session().cancelled("  ", at));
    }

    @Test
    void copiesKeepAuditFields()
    {
        OffsetDateTime at = OffsetDateTime.parse("2026-11-29T20:00:00Z");
        ExamSession cancelled = session().cancelled("admin", at);

        ExamSession updated = cancelled.withCandidates(List.of(11L));

        assertEquals(CREATED_BY, updated.createdBy());
        assertEquals("admin", updated.cancelledBy());
        assertEquals(at, updated.cancelledAt());
        assertTrue(updated.isCancelled());
    }

    private static ExamSession session()
    {
        return ExamSession.create(UUID.randomUUID(), UUID.randomUUID(),
                OffsetDateTime.parse("2026-11-23T09:00:00Z"),
                OffsetDateTime.parse("2026-11-23T11:00:00Z"), CREATED_BY);
    }
}
