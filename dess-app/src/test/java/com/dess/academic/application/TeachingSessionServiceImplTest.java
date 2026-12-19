package com.dess.academic.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.academic.application.impl.TeachingSessionServiceImpl;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.domain.TeachingAssignment;
import com.dess.academic.domain.TeachingSession;
import com.dess.academic.domain.TeachingSessionStatus;
import com.dess.academic.exception.CourseOfferingNotFoundException;
import com.dess.academic.exception.TeachingSessionConflictException;
import com.dess.scheduling.application.BookingConflict;
import com.dess.academic.exception.TeachingSessionNotFoundException;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.application.RoomCapacityExceededException;
import com.dess.academic.domain.GroupEnrollment;
import com.dess.scheduling.domain.Booking;
import com.dess.scheduling.domain.BookingSlot;
import com.dess.scheduling.domain.BookingStatus;
import com.dess.scheduling.domain.ResourceRef;
import com.dess.scheduling.domain.Room;

class TeachingSessionServiceImplTest
{
    private static final long TEACHER_ID = 7L;
    private static final String CREATED_BY = "professor@example.com";

    private TeachingPathFakes.InMemoryTeachingSessionRepository sessions;
    private TeachingPathFakes.InMemoryCourseOfferingRepository offerings;
    private TeachingPathFakes.InMemoryTeachingAssignmentRepository assignments;
    private TeachingPathFakes.InMemoryStudentGroupLookup groups;
    private TeachingPathFakes.InMemoryTeachingBookingService bookings;
    private TeachingPathFakes.FakeTeachingRoomService rooms;
    private TeachingPathFakes.InMemoryGroupEnrollmentRepository enrollments;
    private TeachingSessionServiceImpl service;

    private CourseOffering offering;
    private TeachingAssignment assignment;
    private StudentGroup firstGroup;
    private StudentGroup secondGroup;
    private Room room;

    @BeforeEach
    void setUp()
    {
        sessions = new TeachingPathFakes.InMemoryTeachingSessionRepository();
        offerings = new TeachingPathFakes.InMemoryCourseOfferingRepository();
        assignments = new TeachingPathFakes.InMemoryTeachingAssignmentRepository();
        groups = new TeachingPathFakes.InMemoryStudentGroupLookup();
        bookings = new TeachingPathFakes.InMemoryTeachingBookingService();
        rooms = new TeachingPathFakes.FakeTeachingRoomService();
        enrollments = new TeachingPathFakes.InMemoryGroupEnrollmentRepository();
        service = new TeachingSessionServiceImpl(sessions, offerings, assignments, groups,
                bookings, rooms, enrollments);

        firstGroup = new StudentGroup("G1", "Group G1", "unit-1", 7L);
        secondGroup = new StudentGroup("G2", "Group G2", "unit-1", 7L);
        groups.add(firstGroup);
        groups.add(secondGroup);
        offering = offerings.save(CourseOffering.create(UUID.randomUUID(), 7L,
                List.of(firstGroup, secondGroup)));
        assignment = assignments.save(TeachingAssignment.create(offering.id(), TEACHER_ID));
        room = rooms.add(new Room(UUID.randomUUID(), "B202", "Room B202", 40));
    }

    @Test
    void createsSessionAndReservesRoomTeachersAndGroups()
    {
        TeachingSession created = createAt("2026-11-23T09:00:00Z",
                "2026-11-23T10:00:00Z");

        assertEquals(created, service.findById(created.id()).orElseThrow());
        assertEquals(List.of(created), service.findByOffering(offering.id()));
        assertEquals(List.of(created), service.findByDay(LocalDate.of(2026, 11, 23)));

        List<Booking> owned = bookings.findByOwner(
                BookingService.TEACHING_SESSION_OWNER, created.id());
        assertEquals(1, owned.size());

        List<BookingSlot> slots = bookings.findSlotsByBookingId(owned.get(0).id());
        assertEquals(4, slots.size());
        assertTrue(hasSlot(slots, "ROOM", room.id()));
        assertTrue(hasSlot(slots, "PERSON", ResourceRef.personId(TEACHER_ID).id()));
        assertTrue(hasSlot(slots, "STUDENT_GROUP", firstGroup.id()));
        assertTrue(hasSlot(slots, "STUDENT_GROUP", secondGroup.id()));
        assertEquals(BookingStatus.ACTIVE, owned.get(0).status());
    }

    @Test
    void rejectsAnOverlappingRoom()
    {
        seed("EXAM_SESSION", "2026-11-23T08:00:00Z", "2026-11-23T10:00:00Z",
                ResourceRef.room(room.id()));

        TeachingSessionConflictException error = assertThrows(
                TeachingSessionConflictException.class,
                () -> createAt("2026-11-23T09:00:00Z", "2026-11-23T11:00:00Z"));

        assertTrue(error.getMessage().contains("room B202 is already booked"));
        assertTrue(error.getMessage().contains("by EXAM_SESSION"));
        BookingConflict conflict = error.conflict().orElseThrow();
        assertEquals(BookingConflict.Kind.ROOM, conflict.kind());
        assertEquals("B202", conflict.resourceName());
        assertEquals("EXAM_SESSION", conflict.ownerType());
        assertEquals(OffsetDateTime.parse("2026-11-23T08:00:00Z"), conflict.startsAt());
        assertTrue(sessions.findAll().isEmpty());
    }

    @Test
    void rejectsAnOverlappingTeacher()
    {
        seed("SESSION", "2026-11-23T08:00:00Z", "2026-11-23T10:00:00Z",
                ResourceRef.personId(TEACHER_ID));

        TeachingSessionConflictException error = assertThrows(
                TeachingSessionConflictException.class,
                () -> createAt("2026-11-23T09:00:00Z", "2026-11-23T11:00:00Z"));

        assertTrue(error.getMessage().contains("teacher 7 is already booked"));
        assertEquals(BookingConflict.Kind.TEACHER, error.conflict().orElseThrow().kind());
        assertEquals("7", error.conflict().orElseThrow().resourceId());
        assertTrue(sessions.findAll().isEmpty());
    }

    @Test
    void rejectsAnOverlappingGroup()
    {
        seed("SESSION", "2026-11-23T08:00:00Z", "2026-11-23T10:00:00Z",
                ResourceRef.studentGroup(firstGroup.id()));

        TeachingSessionConflictException error = assertThrows(
                TeachingSessionConflictException.class,
                () -> createAt("2026-11-23T09:00:00Z", "2026-11-23T11:00:00Z"));

        assertTrue(error.getMessage().contains("student group G1 is already booked"));
        assertEquals(BookingConflict.Kind.STUDENT_GROUP, error.conflict().orElseThrow().kind());
        assertEquals("Group G1", error.conflict().orElseThrow().resourceName());
        assertTrue(sessions.findAll().isEmpty());
    }

    @Test
    void allowsABookingThatStartsWhenAnotherEnds()
    {
        seed("SESSION", "2026-11-23T08:00:00Z", "2026-11-23T09:00:00Z",
                ResourceRef.room(room.id()), ResourceRef.personId(TEACHER_ID),
                ResourceRef.studentGroup(firstGroup.id()),
                ResourceRef.studentGroup(secondGroup.id()));

        TeachingSession created = createAt("2026-11-23T09:00:00Z",
                "2026-11-23T10:00:00Z");

        assertEquals(created, service.findById(created.id()).orElseThrow());
    }

    @Test
    void rejectsAnOfferingWithoutAnAssignedTeacher()
    {
        assignments.delete(assignment);

        TeachingSessionConflictException error = assertThrows(
                TeachingSessionConflictException.class,
                () -> createAt("2026-11-23T09:00:00Z", "2026-11-23T10:00:00Z"));

        assertTrue(error.getMessage().contains("has no assigned teacher"));
        assertTrue(error.conflict().isEmpty());
        assertTrue(sessions.findAll().isEmpty());
    }

    @Test
    void rejectsAnUnknownOffering()
    {
        UUID unknown = UUID.randomUUID();

        assertThrows(CourseOfferingNotFoundException.class,
                () -> service.create(new CreateTeachingSessionCommand(unknown, room.id(),
                        OffsetDateTime.parse("2026-11-23T09:00:00Z"),
                        OffsetDateTime.parse("2026-11-23T10:00:00Z"), CREATED_BY)));
    }

    @Test
    void rejectsAnUnknownRoom()
    {
        UUID unknown = UUID.randomUUID();

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.create(new CreateTeachingSessionCommand(offering.id(), unknown,
                        OffsetDateTime.parse("2026-11-23T09:00:00Z"),
                        OffsetDateTime.parse("2026-11-23T10:00:00Z"), CREATED_BY)));

        assertEquals("room not found: " + unknown, error.getMessage());
    }

    @Test
    void cancellingReleasesTheBookingAndKeepsTheSession()
    {
        TeachingSession created = createAt("2026-11-23T09:00:00Z",
                "2026-11-23T10:00:00Z");
        Booking booking = bookings.findByOwner(BookingService.TEACHING_SESSION_OWNER,
                created.id()).get(0);

        service.cancel(created.id(), "admin@example.com");

        TeachingSession cancelled = service.findById(created.id()).orElseThrow();
        assertEquals(TeachingSessionStatus.CANCELLED, cancelled.status());
        assertEquals("admin@example.com", cancelled.cancelledBy());
        assertEquals(BookingStatus.CANCELLED,
                bookings.findById(booking.id()).orElseThrow().status());
        assertTrue(bookings.findSlotsByBookingId(booking.id()).stream()
                .allMatch(slot -> slot.status() == BookingStatus.CANCELLED));
        assertEquals(1, service.findByDay(LocalDate.of(2026, 11, 23)).size());
    }

    @Test
    void rejectsCancellingTwice()
    {
        TeachingSession created = createAt("2026-11-23T09:00:00Z",
                "2026-11-23T10:00:00Z");
        service.cancel(created.id(), "admin@example.com");

        TeachingSessionConflictException error = assertThrows(
                TeachingSessionConflictException.class,
                () -> service.cancel(created.id(), "admin@example.com"));

        assertTrue(error.getMessage().contains("already cancelled"));
    }

    @Test
    void rejectsCancellingAnUnknownSession()
    {
        assertThrows(TeachingSessionNotFoundException.class,
                () -> service.cancel(UUID.randomUUID(), "admin@example.com"));
    }

    @Test
    void rejectsCancellingWithoutAnAccount()
    {
        TeachingSession created = createAt("2026-11-23T09:00:00Z",
                "2026-11-23T10:00:00Z");

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.cancel(created.id(), " "));

        assertEquals("cancelledBy is required", error.getMessage());
    }

    @Test
    void rejectsACommandWithoutAnOfferingOrRoom()
    {
        OffsetDateTime start = OffsetDateTime.parse("2026-11-23T09:00:00Z");
        OffsetDateTime end = OffsetDateTime.parse("2026-11-23T10:00:00Z");

        IllegalArgumentException noOffering = assertThrows(IllegalArgumentException.class,
                () -> service.create(new CreateTeachingSessionCommand(null, room.id(),
                        start, end, CREATED_BY)));
        assertEquals("courseOfferingId is required", noOffering.getMessage());

        IllegalArgumentException noRoom = assertThrows(IllegalArgumentException.class,
                () -> service.create(new CreateTeachingSessionCommand(offering.id(), null,
                        start, end, CREATED_BY)));
        assertEquals("roomId is required", noRoom.getMessage());
    }

    @Test
    void movesASessionAndRebooksRoomTeachersAndGroups()
    {
        TeachingSession created = createAt("2026-11-23T09:00:00Z",
                "2026-11-23T10:00:00Z");
        Booking original = bookings.findByOwner(BookingService.TEACHING_SESSION_OWNER,
                created.id()).get(0);
        Room otherRoom = rooms.add(new Room(UUID.randomUUID(), "C303", "Room C303", 30));

        TeachingSession moved = service.reschedule(
                new RescheduleTeachingSessionCommand(created.id(), otherRoom.id(),
                        OffsetDateTime.parse("2026-11-24T14:00:00Z"),
                        OffsetDateTime.parse("2026-11-24T16:00:00Z")));

        assertEquals(otherRoom.id(), moved.roomId());
        assertEquals(OffsetDateTime.parse("2026-11-24T14:00:00Z"), moved.startsAt());
        assertEquals(OffsetDateTime.parse("2026-11-24T16:00:00Z"), moved.endsAt());
        assertEquals(moved, service.findById(created.id()).orElseThrow());
        assertEquals(BookingStatus.CANCELLED,
                bookings.findById(original.id()).orElseThrow().status());
        assertTrue(bookings.findSlotsByBookingId(original.id()).stream()
                .allMatch(slot -> slot.status() == BookingStatus.CANCELLED));

        List<Booking> owned = bookings.findByOwner(BookingService.TEACHING_SESSION_OWNER,
                created.id());
        assertEquals(2, owned.size());
        Booking replacement = owned.stream()
                .filter(booking -> booking.status() == BookingStatus.ACTIVE)
                .findFirst().orElseThrow();
        assertEquals(moved.startsAt(), replacement.startsAt());
        assertEquals(moved.endsAt(), replacement.endsAt());

        List<BookingSlot> slots = bookings.findSlotsByBookingId(replacement.id());
        assertEquals(4, slots.size());
        assertTrue(hasSlot(slots, "ROOM", otherRoom.id()));
        assertTrue(hasSlot(slots, "PERSON", ResourceRef.personId(TEACHER_ID).id()));
        assertTrue(hasSlot(slots, "STUDENT_GROUP", firstGroup.id()));
        assertTrue(hasSlot(slots, "STUDENT_GROUP", secondGroup.id()));
    }

    @Test
    void aMoveWithinTheSameRoomAndRangeIgnoresItsOwnBooking()
    {
        TeachingSession created = createAt("2026-11-23T09:00:00Z",
                "2026-11-23T10:00:00Z");

        TeachingSession moved = service.reschedule(
                new RescheduleTeachingSessionCommand(created.id(), room.id(),
                        created.startsAt(), created.endsAt()));

        assertEquals(created.roomId(), moved.roomId());
        assertEquals(created.startsAt(), moved.startsAt());
        assertEquals(1, bookings.findByOwner(BookingService.TEACHING_SESSION_OWNER,
                created.id()).stream()
                .filter(booking -> booking.status() == BookingStatus.ACTIVE)
                .count());
    }

    @Test
    void aConflictingMoveKeepsTheOriginalSessionAndBooking()
    {
        TeachingSession created = createAt("2026-11-23T09:00:00Z",
                "2026-11-23T10:00:00Z");
        Booking original = bookings.findByOwner(BookingService.TEACHING_SESSION_OWNER,
                created.id()).get(0);
        Room otherRoom = rooms.add(new Room(UUID.randomUUID(), "C303", "Room C303", 30));
        seed("EXAM_SESSION", "2026-11-24T14:00:00Z", "2026-11-24T16:00:00Z",
                ResourceRef.room(otherRoom.id()));

        TeachingSessionConflictException error = assertThrows(
                TeachingSessionConflictException.class,
                () -> service.reschedule(new RescheduleTeachingSessionCommand(
                        created.id(), otherRoom.id(),
                        OffsetDateTime.parse("2026-11-24T14:30:00Z"),
                        OffsetDateTime.parse("2026-11-24T15:30:00Z"))));

        assertTrue(error.getMessage().contains("room C303 is already booked"));
        assertEquals(created, service.findById(created.id()).orElseThrow());
        assertEquals(BookingStatus.ACTIVE,
                bookings.findById(original.id()).orElseThrow().status());
        assertTrue(bookings.findSlotsByBookingId(original.id()).stream()
                .allMatch(slot -> slot.status() == BookingStatus.ACTIVE));
        assertEquals(1, bookings.findByOwner(BookingService.TEACHING_SESSION_OWNER,
                created.id()).size());
    }

    @Test
    void aMoveChecksTheTeacherBeforeReleasingTheOriginalBooking()
    {
        TeachingSession created = createAt("2026-11-23T09:00:00Z",
                "2026-11-23T10:00:00Z");
        Booking original = bookings.findByOwner(BookingService.TEACHING_SESSION_OWNER,
                created.id()).get(0);
        Room otherRoom = rooms.add(new Room(UUID.randomUUID(), "C303", "Room C303", 30));
        seed("SESSION", "2026-11-24T14:00:00Z", "2026-11-24T16:00:00Z",
                ResourceRef.personId(TEACHER_ID));

        TeachingSessionConflictException error = assertThrows(
                TeachingSessionConflictException.class,
                () -> service.reschedule(new RescheduleTeachingSessionCommand(
                        created.id(), otherRoom.id(),
                        OffsetDateTime.parse("2026-11-24T14:30:00Z"),
                        OffsetDateTime.parse("2026-11-24T15:30:00Z"))));

        assertTrue(error.getMessage().contains("teacher 7 is already booked"));
        assertEquals("7", error.conflict().orElseThrow().resourceId());
        assertEquals(BookingStatus.ACTIVE,
                bookings.findById(original.id()).orElseThrow().status());
        assertEquals(created, service.findById(created.id()).orElseThrow());
    }

    @Test
    void rejectsMovingACancelledSession()
    {
        TeachingSession created = createAt("2026-11-23T09:00:00Z",
                "2026-11-23T10:00:00Z");
        service.cancel(created.id(), "admin@example.com");

        TeachingSessionConflictException error = assertThrows(
                TeachingSessionConflictException.class,
                () -> service.reschedule(new RescheduleTeachingSessionCommand(
                        created.id(), room.id(),
                        OffsetDateTime.parse("2026-11-24T09:00:00Z"),
                        OffsetDateTime.parse("2026-11-24T10:00:00Z"))));

        assertTrue(error.getMessage().contains("is cancelled"));
    }

    @Test
    void rejectsMovingAnUnknownSession()
    {
        assertThrows(TeachingSessionNotFoundException.class,
                () -> service.reschedule(new RescheduleTeachingSessionCommand(
                        UUID.randomUUID(), room.id(),
                        OffsetDateTime.parse("2026-11-24T09:00:00Z"),
                        OffsetDateTime.parse("2026-11-24T10:00:00Z"))));
    }

    @Test
    void rejectsMovingToAnUnknownRoom()
    {
        TeachingSession created = createAt("2026-11-23T09:00:00Z",
                "2026-11-23T10:00:00Z");
        UUID unknown = UUID.randomUUID();

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.reschedule(new RescheduleTeachingSessionCommand(
                        created.id(), unknown,
                        OffsetDateTime.parse("2026-11-24T09:00:00Z"),
                        OffsetDateTime.parse("2026-11-24T10:00:00Z"))));

        assertEquals("room not found: " + unknown, error.getMessage());
        assertEquals(created, service.findById(created.id()).orElseThrow());
    }

    @Test
    void rejectsAMoveWithAnEmptyRangeAndKeepsTheBooking()
    {
        TeachingSession created = createAt("2026-11-23T09:00:00Z",
                "2026-11-23T10:00:00Z");
        Booking original = bookings.findByOwner(BookingService.TEACHING_SESSION_OWNER,
                created.id()).get(0);

        assertThrows(IllegalArgumentException.class,
                () -> service.reschedule(new RescheduleTeachingSessionCommand(
                        created.id(), room.id(),
                        OffsetDateTime.parse("2026-11-24T09:00:00Z"),
                        OffsetDateTime.parse("2026-11-24T09:00:00Z"))));

        assertEquals(BookingStatus.ACTIVE,
                bookings.findById(original.id()).orElseThrow().status());
        assertEquals(created, service.findById(created.id()).orElseThrow());
    }

    @Test
    void aCancelledSessionNoLongerBlocksItsRoom()
    {
        TeachingSession created = createAt("2026-11-23T09:00:00Z",
                "2026-11-23T10:00:00Z");
        service.cancel(created.id(), "admin@example.com");

        TeachingSession replacement = createAt("2026-11-23T09:00:00Z",
                "2026-11-23T10:00:00Z");

        assertEquals(room.id(), replacement.roomId());
        assertEquals(2, service.findByDay(LocalDate.of(2026, 11, 23)).size());
    }

    @Test
    void aRoomThatSeatsEveryStudentOfTheClassesIsAccepted()
    {
        enroll(firstGroup, 1, 30);
        enroll(secondGroup, 31, 40);
        // A student in both classes of the offering needs one seat, not two.
        enrollments.save(GroupEnrollment.create(1L, secondGroup.id(), 7L));

        TeachingSession created = createAt("2026-11-23T09:00:00Z", "2026-11-23T10:00:00Z");

        assertEquals(created, service.findById(created.id()).orElseThrow());
    }

    @Test
    void aRoomTooSmallForTheClassesIsRefusedWithItsSizes()
    {
        enroll(firstGroup, 1, 30);
        enroll(secondGroup, 31, 41);

        RoomCapacityExceededException error = assertThrows(
                RoomCapacityExceededException.class,
                () -> createAt("2026-11-23T09:00:00Z", "2026-11-23T10:00:00Z"));

        assertEquals("B202", error.roomCode());
        assertEquals(40, error.capacity());
        assertEquals(41, error.required());
        assertTrue(sessions.findAll().isEmpty());
        assertTrue(bookings.findAll().isEmpty());
    }

    @Test
    void aStudentWhoLeftTheClassNoLongerNeedsASeat()
    {
        enroll(firstGroup, 1, 40);
        GroupEnrollment leaving = enrollments.save(GroupEnrollment.create(41L, firstGroup.id(), 7L));
        enrollments.save(leaving.left(leaving.enrolledAt().plusSeconds(60)));

        TeachingSession created = createAt("2026-11-23T09:00:00Z", "2026-11-23T10:00:00Z");

        assertEquals(created, service.findById(created.id()).orElseThrow());
    }

    @Test
    void aMoveToATooSmallRoomKeepsTheSessionAndItsBooking()
    {
        enroll(firstGroup, 1, 5);
        TeachingSession created = createAt("2026-11-23T09:00:00Z", "2026-11-23T10:00:00Z");
        Booking original = bookings.findByOwner(BookingService.TEACHING_SESSION_OWNER,
                created.id()).get(0);
        Room small = rooms.add(new Room(UUID.randomUUID(), "S01", "Small room", 4));

        RoomCapacityExceededException error = assertThrows(
                RoomCapacityExceededException.class,
                () -> service.reschedule(new RescheduleTeachingSessionCommand(
                        created.id(), small.id(),
                        OffsetDateTime.parse("2026-11-24T09:00:00Z"),
                        OffsetDateTime.parse("2026-11-24T10:00:00Z"))));

        assertEquals(5, error.required());
        assertEquals(BookingStatus.ACTIVE,
                bookings.findById(original.id()).orElseThrow().status());
        assertEquals(created, service.findById(created.id()).orElseThrow());
    }

    private void enroll(StudentGroup group, long firstStudent, long lastStudent)
    {
        for (long student = firstStudent; student <= lastStudent; student++)
        {
            enrollments.save(GroupEnrollment.create(student, group.id(), 7L));
        }
    }

    private TeachingSession createAt(String start, String end)
    {
        return service.create(new CreateTeachingSessionCommand(offering.id(), room.id(),
                OffsetDateTime.parse(start), OffsetDateTime.parse(end), CREATED_BY));
    }

    private void seed(String ownerType, String start, String end, ResourceRef... resources)
    {
        bookings.create(ownerType, UUID.randomUUID(), OffsetDateTime.parse(start),
                OffsetDateTime.parse(end), Arrays.stream(resources)
                        .map(resource -> new BookingService.ResourceRequest(
                                resource.typeName(), resource.id()))
                        .toList());
    }

    private static boolean hasSlot(List<BookingSlot> slots, String type, UUID resourceId)
    {
        return slots.stream().anyMatch(slot -> slot.resourceType().equals(type)
                && slot.resourceId().equals(resourceId));
    }
}
