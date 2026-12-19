package com.dess.academic.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.academic.application.impl.TeachingPatternServiceImpl;
import com.dess.academic.application.impl.TeachingSessionServiceImpl;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.domain.TeachingAssignment;
import com.dess.academic.domain.TeachingPattern;
import com.dess.academic.domain.TeachingSession;
import com.dess.academic.domain.TeachingSessionStatus;
import com.dess.academic.exception.CourseOfferingNotFoundException;
import com.dess.academic.exception.TeachingPatternNotFoundException;
import com.dess.academic.exception.TeachingSessionNotFoundException;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.domain.ResourceRef;
import com.dess.scheduling.domain.Room;

class TeachingPatternServiceImplTest
{
    private static final long TEACHER_ID = 7L;
    private static final String CREATED_BY = "professor@example.com";
    private static final LocalTime START = LocalTime.of(9, 0);
    private static final LocalTime END = LocalTime.of(10, 0);

    private TeachingPathFakes.InMemoryTeachingPatternRepository patterns;
    private TeachingPathFakes.InMemoryTeachingSessionRepository sessions;
    private TeachingPathFakes.InMemoryCourseOfferingRepository offerings;
    private TeachingPathFakes.InMemoryTeachingAssignmentRepository assignments;
    private TeachingPathFakes.InMemoryStudentGroupLookup groups;
    private TeachingPathFakes.InMemoryTeachingBookingService bookings;
    private TeachingPathFakes.FakeTeachingRoomService rooms;
    private TeachingPatternServiceImpl service;

    private CourseOffering offering;
    private Room room;

    @BeforeEach
    void setUp()
    {
        patterns = new TeachingPathFakes.InMemoryTeachingPatternRepository();
        sessions = new TeachingPathFakes.InMemoryTeachingSessionRepository();
        offerings = new TeachingPathFakes.InMemoryCourseOfferingRepository();
        assignments = new TeachingPathFakes.InMemoryTeachingAssignmentRepository();
        groups = new TeachingPathFakes.InMemoryStudentGroupLookup();
        bookings = new TeachingPathFakes.InMemoryTeachingBookingService();
        rooms = new TeachingPathFakes.FakeTeachingRoomService();

        TeachingSessionServiceImpl sessionService = new TeachingSessionServiceImpl(sessions,
                offerings, assignments, groups, bookings, rooms,
                new TeachingPathFakes.InMemoryGroupEnrollmentRepository());
        service = new TeachingPatternServiceImpl(patterns, offerings, rooms, sessionService);

        StudentGroup group = new StudentGroup("G1", "Group G1", "unit-1", 7L);
        groups.add(group);
        offering = offerings.save(CourseOffering.create(UUID.randomUUID(), 7L,
                List.of(group)));
        assignments.save(TeachingAssignment.create(offering.id(), TEACHER_ID));
        room = rooms.add(new Room(UUID.randomUUID(), "B202", "Room B202", 40));
    }

    @Test
    void createsAPatternForAnExistingOfferingAndRoom()
    {
        TeachingPattern pattern = createPattern(DayOfWeek.MONDAY);

        assertEquals(pattern, service.findById(pattern.id()).orElseThrow());
        assertEquals(List.of(pattern), service.findByOffering(offering.id()));
    }

    @Test
    void rejectsAnUnknownOffering()
    {
        assertThrows(CourseOfferingNotFoundException.class,
                () -> service.create(new CreateTeachingPatternCommand(UUID.randomUUID(),
                        room.id(), DayOfWeek.MONDAY, START, END, CREATED_BY)));
    }

    @Test
    void rejectsAnUnknownRoom()
    {
        UUID unknown = UUID.randomUUID();

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.create(new CreateTeachingPatternCommand(offering.id(),
                        unknown, DayOfWeek.MONDAY, START, END, CREATED_BY)));

        assertEquals("room not found: " + unknown, error.getMessage());
    }

    @Test
    void generatesOneSessionForEveryMatchingWeekday()
    {
        TeachingPattern pattern = createPattern(DayOfWeek.MONDAY);

        TeachingPatternGenerationResult result = service.generate(
                new GenerateTeachingPatternCommand(pattern.id(),
                        LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 16),
                        CREATED_BY));

        assertEquals(List.of(
                        OffsetDateTime.parse("2026-11-02T09:00:00Z"),
                        OffsetDateTime.parse("2026-11-09T09:00:00Z"),
                        OffsetDateTime.parse("2026-11-16T09:00:00Z")),
                result.created().stream().map(TeachingSession::startsAt).toList());
        assertEquals(List.of(), result.conflicts());
        assertTrue(result.created().stream()
                .allMatch(session -> pattern.id().equals(session.patternId())));
        assertEquals(3, sessions.findByPattern(pattern.id()).size());
    }

    @Test
    void skipsAnOccurrenceThatConflictsWithAnExistingBooking()
    {
        TeachingPattern pattern = createPattern(DayOfWeek.MONDAY);
        bookings.create("EXAM_SESSION", UUID.randomUUID(),
                OffsetDateTime.parse("2026-11-09T09:30:00Z"),
                OffsetDateTime.parse("2026-11-09T10:30:00Z"),
                List.of(new BookingService.ResourceRequest("ROOM", room.id())));

        TeachingPatternGenerationResult result = service.generate(
                new GenerateTeachingPatternCommand(pattern.id(),
                        LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 16),
                        CREATED_BY));

        assertEquals(2, result.created().size());
        assertEquals(List.of(LocalDate.of(2026, 11, 9)), result.conflicts());
        assertEquals(2, sessions.findByPattern(pattern.id()).size());
    }

    @Test
    void generatesNothingTwice()
    {
        TeachingPattern pattern = createPattern(DayOfWeek.MONDAY);
        GenerateTeachingPatternCommand command = new GenerateTeachingPatternCommand(
                pattern.id(), LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 16),
                CREATED_BY);

        service.generate(command);
        TeachingPatternGenerationResult second = service.generate(command);

        assertEquals(List.of(), second.created());
        assertEquals(List.of(), second.conflicts());
        assertEquals(3, sessions.findByPattern(pattern.id()).size());
    }

    @Test
    void cancellingAnOccurrenceKeepsThePattern()
    {
        TeachingPattern pattern = createPattern(DayOfWeek.MONDAY);
        service.generate(new GenerateTeachingPatternCommand(pattern.id(),
                LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 16), CREATED_BY));

        service.cancelOccurrence(pattern.id(), LocalDate.of(2026, 11, 9),
                "admin@example.com");

        assertEquals(pattern, service.findById(pattern.id()).orElseThrow());
        TeachingSession cancelled = sessions.findByPattern(pattern.id()).stream()
                .filter(session -> session.startsAt().toLocalDate()
                        .equals(LocalDate.of(2026, 11, 9)))
                .findFirst().orElseThrow();
        assertEquals(TeachingSessionStatus.CANCELLED, cancelled.status());
        assertEquals("admin@example.com", cancelled.cancelledBy());
        assertEquals(3, sessions.findByPattern(pattern.id()).size());
    }

    @Test
    void cancellingTheSameOccurrenceTwiceFails()
    {
        TeachingPattern pattern = createPattern(DayOfWeek.MONDAY);
        service.generate(new GenerateTeachingPatternCommand(pattern.id(),
                LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 9), CREATED_BY));
        service.cancelOccurrence(pattern.id(), LocalDate.of(2026, 11, 9),
                "admin@example.com");

        assertThrows(TeachingSessionNotFoundException.class,
                () -> service.cancelOccurrence(pattern.id(), LocalDate.of(2026, 11, 9),
                        "admin@example.com"));
    }

    @Test
    void rejectsCancellingADateWithoutAnOccurrence()
    {
        TeachingPattern pattern = createPattern(DayOfWeek.MONDAY);

        assertThrows(TeachingSessionNotFoundException.class,
                () -> service.cancelOccurrence(pattern.id(),
                        LocalDate.of(2026, 11, 10), "admin@example.com"));
    }

    @Test
    void rejectsGeneratingAnUnknownPattern()
    {
        assertThrows(TeachingPatternNotFoundException.class,
                () -> service.generate(new GenerateTeachingPatternCommand(
                        UUID.randomUUID(), LocalDate.of(2026, 11, 2),
                        LocalDate.of(2026, 11, 16), CREATED_BY)));
    }

    @Test
    void rejectsAnInvertedGenerationRange()
    {
        TeachingPattern pattern = createPattern(DayOfWeek.MONDAY);

        assertThrows(IllegalArgumentException.class,
                () -> service.generate(new GenerateTeachingPatternCommand(pattern.id(),
                        LocalDate.of(2026, 11, 16), LocalDate.of(2026, 11, 2),
                        CREATED_BY)));
    }

    @Test
    void rejectsAGenerationWithoutAnAccount()
    {
        TeachingPattern pattern = createPattern(DayOfWeek.MONDAY);

        assertThrows(IllegalArgumentException.class,
                () -> service.generate(new GenerateTeachingPatternCommand(pattern.id(),
                        LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 16), " ")));
    }

    private TeachingPattern createPattern(DayOfWeek day)
    {
        return service.create(new CreateTeachingPatternCommand(offering.id(), room.id(),
                day, START, END, CREATED_BY));
    }
}
