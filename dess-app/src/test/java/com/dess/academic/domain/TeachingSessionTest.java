package com.dess.academic.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class TeachingSessionTest
{
    private static final UUID OFFERING_ID = UUID.randomUUID();
    private static final UUID ROOM_ID = UUID.randomUUID();

    @Test
    void createsAnActiveSessionInUtc()
    {
        TeachingSession session = session("2026-11-23T09:00:00+03:00",
                "2026-11-23T11:00:00+03:00");

        assertEquals(ZoneOffset.UTC, session.startsAt().getOffset());
        assertEquals(OffsetDateTime.parse("2026-11-23T06:00:00Z"), session.startsAt());
        assertEquals(OffsetDateTime.parse("2026-11-23T08:00:00Z"), session.endsAt());
        assertEquals(TeachingSessionStatus.ACTIVE, session.status());
        assertFalse(session.isCancelled());
        assertNull(session.cancelledBy());
        assertEquals("professor@example.com", session.createdBy());
    }

    @Test
    void rejectsAnEndBeforeTheStart()
    {
        assertThrows(IllegalArgumentException.class,
                () -> session("2026-11-23T11:00:00Z", "2026-11-23T09:00:00Z"));
    }

    @Test
    void rejectsAnEmptyRange()
    {
        assertThrows(IllegalArgumentException.class,
                () -> session("2026-11-23T09:00:00Z", "2026-11-23T09:00:00Z"));
    }

    @Test
    void rejectsABlankCreator()
    {
        assertThrows(IllegalArgumentException.class,
                () -> TeachingSession.create(OFFERING_ID, ROOM_ID,
                        OffsetDateTime.parse("2026-11-23T09:00:00Z"),
                        OffsetDateTime.parse("2026-11-23T10:00:00Z"), " "));
    }

    @Test
    void cancellingKeepsTheAuditTrail()
    {
        TeachingSession session = session("2026-11-23T09:00:00Z",
                "2026-11-23T10:00:00Z");

        TeachingSession cancelled = session.cancelled("admin@example.com",
                OffsetDateTime.parse("2026-11-20T12:00:00+02:00"));

        assertEquals(session.id(), cancelled.id());
        assertEquals(session.createdBy(), cancelled.createdBy());
        assertEquals(session.createdAt(), cancelled.createdAt());
        assertTrue(cancelled.isCancelled());
        assertEquals(TeachingSessionStatus.CANCELLED, cancelled.status());
        assertEquals("admin@example.com", cancelled.cancelledBy());
        assertEquals(OffsetDateTime.parse("2026-11-20T10:00:00Z"), cancelled.cancelledAt());
    }

    @Test
    void movingKeepsIdentityAndAuditAndNormalizesUtc()
    {
        TeachingSession session = session("2026-11-23T09:00:00Z",
                "2026-11-23T10:00:00Z");
        UUID newRoom = UUID.randomUUID();

        TeachingSession moved = session.movedTo(newRoom,
                OffsetDateTime.parse("2026-11-24T09:00:00+03:00"),
                OffsetDateTime.parse("2026-11-24T11:00:00+03:00"));

        assertEquals(session.id(), moved.id());
        assertEquals(OFFERING_ID, moved.courseOfferingId());
        assertEquals(session.createdAt(), moved.createdAt());
        assertEquals(session.createdBy(), moved.createdBy());
        assertEquals(TeachingSessionStatus.ACTIVE, moved.status());
        assertEquals(newRoom, moved.roomId());
        assertEquals(OffsetDateTime.parse("2026-11-24T06:00:00Z"), moved.startsAt());
        assertEquals(OffsetDateTime.parse("2026-11-24T08:00:00Z"), moved.endsAt());
        assertEquals(ZoneOffset.UTC, moved.startsAt().getOffset());
    }

    @Test
    void movingRejectsAnEmptyRange()
    {
        TeachingSession session = session("2026-11-23T09:00:00Z",
                "2026-11-23T10:00:00Z");
        OffsetDateTime start = OffsetDateTime.parse("2026-11-24T09:00:00Z");

        assertThrows(IllegalArgumentException.class,
                () -> session.movedTo(UUID.randomUUID(), start, start));
    }

    @Test
    void aCancelledSessionMustNameItsCanceller()
    {
        TeachingSession session = session("2026-11-23T09:00:00Z",
                "2026-11-23T10:00:00Z");

        assertThrows(IllegalArgumentException.class,
                () -> new TeachingSession(session.id(), OFFERING_ID, ROOM_ID,
                        session.startsAt(), session.endsAt(), session.createdAt(),
                        session.createdBy(), TeachingSessionStatus.CANCELLED,
                        null, session.createdAt(), null));
    }

    @Test
    void anActiveSessionMustNotCarryCancellationFields()
    {
        TeachingSession session = session("2026-11-23T09:00:00Z",
                "2026-11-23T10:00:00Z");

        assertThrows(IllegalArgumentException.class,
                () -> new TeachingSession(session.id(), OFFERING_ID, ROOM_ID,
                        session.startsAt(), session.endsAt(), session.createdAt(),
                        session.createdBy(), TeachingSessionStatus.ACTIVE,
                        "admin@example.com", session.createdAt(), null));
    }

    @Test
    void overlapUsesHalfOpenRanges()
    {
        TeachingSession first = session("2026-11-23T09:00:00Z",
                "2026-11-23T10:00:00Z");
        TeachingSession adjacent = session("2026-11-23T10:00:00Z",
                "2026-11-23T11:00:00Z");
        TeachingSession overlapping = session("2026-11-23T09:30:00Z",
                "2026-11-23T10:30:00Z");

        assertFalse(first.overlaps(adjacent));
        assertTrue(first.overlaps(overlapping));
        assertTrue(overlapping.overlaps(first));
    }

    private static TeachingSession session(String startsAt, String endsAt)
    {
        return TeachingSession.create(OFFERING_ID, ROOM_ID,
                OffsetDateTime.parse(startsAt), OffsetDateTime.parse(endsAt),
                "professor@example.com");
    }
}
