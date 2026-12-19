package com.dess.scheduling.application;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.scheduling.application.impl.BookingServiceImpl;
import com.dess.scheduling.application.spi.BookingRepository;
import com.dess.scheduling.application.spi.BookingSlotRepository;
import com.dess.scheduling.application.spi.RoomRepository;
import com.dess.scheduling.domain.Booking;
import com.dess.scheduling.domain.BookingSlot;
import com.dess.scheduling.domain.BookingStatus;
import com.dess.scheduling.domain.ResourceRef;
import com.dess.scheduling.domain.Room;

class BookingServiceTest
{
    private InMemoryBookingRepository bookings;
    private InMemoryBookingSlotRepository slots;
    private InMemoryRoomRepository rooms;
    private BookingServiceImpl service;

    @BeforeEach
    void setUp()
    {
        bookings = new InMemoryBookingRepository();
        slots = new InMemoryBookingSlotRepository();
        rooms = new InMemoryRoomRepository();
        service = new BookingServiceImpl(bookings, slots, rooms);
    }

    @Test
    void createsBookingWithOneResource()
    {
        OffsetDateTime start = date("2026-11-20T09:00:00+03:00");
        OffsetDateTime end = date("2026-11-20T11:00:00+03:00");
        UUID ownerId = UUID.randomUUID();
        UUID roomId = UUID.randomUUID();
        rooms.save(new Room(roomId, "A101", "Salle A101", 30));

        Booking created = service.create("SESSION", ownerId, start, end,
                List.of(new BookingService.ResourceRequest("ROOM", roomId, 10)));

        assertEquals("SESSION", created.ownerType());
        assertEquals(ownerId, created.ownerId());
        assertEquals(1, service.findSlotsByBookingId(created.id()).size());
        assertEquals(created, service.findById(created.id()).orElseThrow());
    }

    @Test
    void createsBookingWithMultipleResources()
    {
        OffsetDateTime start = date("2026-11-20T09:00:00+03:00");
        OffsetDateTime end = date("2026-11-20T11:00:00+03:00");
        UUID roomId = UUID.randomUUID();
        rooms.save(new Room(roomId, "A101", "Salle A101", 30));

        Booking created = service.create("SESSION", UUID.randomUUID(), start, end,
                List.of(
                        new BookingService.ResourceRequest("ROOM", roomId, 10),
                        new BookingService.ResourceRequest("EQUIPMENT", UUID.randomUUID(), 0)
                ));

        assertEquals(2, service.findSlotsByBookingId(created.id()).size());
    }

    @Test
    void rejectsBookingWithoutResource()
    {
        OffsetDateTime start = date("2026-11-20T09:00:00+03:00");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.create("SESSION", UUID.randomUUID(), start, start.plusHours(1), List.of()));

        assertEquals("at least one resource is required", exception.getMessage());
    }

    @Test
    void rejectsOverlappingResource()
    {
        OffsetDateTime start = date("2026-11-20T09:00:00+03:00");
        OffsetDateTime end = date("2026-11-20T11:00:00+03:00");
        UUID roomId = UUID.randomUUID();
        rooms.save(new Room(roomId, "A101", "Salle A101", 30));

        service.create("SESSION", UUID.randomUUID(), start, end,
                List.of(new BookingService.ResourceRequest("ROOM", roomId, 10)));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.create("SESSION", UUID.randomUUID(), start.plusMinutes(30),
                        end.plusMinutes(30),
                        List.of(new BookingService.ResourceRequest("ROOM", roomId, 10))));

        assertEquals("the room " + roomId + " is already booked for this time range",
                exception.getMessage());
    }

    @Test
    void considersAdjacentSlotAvailable()
    {
        OffsetDateTime start = date("2026-11-20T09:00:00+03:00");
        OffsetDateTime end = date("2026-11-20T11:00:00+03:00");
        UUID roomId = UUID.randomUUID();
        rooms.save(new Room(roomId, "A101", "Salle A101", 30));

        service.create("SESSION", UUID.randomUUID(), start, end,
                List.of(new BookingService.ResourceRequest("ROOM", roomId, 10)));

        assertTrue(service.isAvailable("ROOM", roomId, end, end.plusHours(1)));
        assertFalse(service.isAvailable("ROOM", roomId, start.plusMinutes(30), end.plusMinutes(30)));
    }

    @Test
    void cancelsBookingAndItsSlots()
    {
        OffsetDateTime start = date("2026-11-20T09:00:00+03:00");
        OffsetDateTime end = date("2026-11-20T11:00:00+03:00");
        UUID roomId = UUID.randomUUID();
        rooms.save(new Room(roomId, "A101", "Salle A101", 30));

        Booking created = service.create("SESSION", UUID.randomUUID(), start, end,
                List.of(new BookingService.ResourceRequest("ROOM", roomId, 10)));

        Booking cancelled = service.cancel(created.id());

        assertEquals(BookingStatus.CANCELLED, cancelled.status());
        assertTrue(service.findSlotsByBookingId(created.id()).stream()
                .allMatch(slot -> slot.status() == BookingStatus.CANCELLED));
    }

    @Test
    void cancelWithAuditTrailRecordsWhoAndWhen()
    {
        OffsetDateTime start = date("2026-11-20T09:00:00+03:00");
        OffsetDateTime end = date("2026-11-20T11:00:00+03:00");
        UUID roomId = UUID.randomUUID();
        rooms.save(new Room(roomId, "A101", "Salle A101", 30));

        Booking created = service.create("SESSION", UUID.randomUUID(), start, end,
                List.of(new BookingService.ResourceRequest("ROOM", roomId, 10)));

        assertNull(created.cancelledBy());
        assertNull(created.cancelledAt());

        Booking cancelled = service.cancel(created.id(), "secretary-1");

        assertEquals(BookingStatus.CANCELLED, cancelled.status());
        assertEquals("secretary-1", cancelled.cancelledBy());
        assertNotNull(cancelled.cancelledAt());

        Booking stored = service.findById(created.id()).orElseThrow();
        assertEquals(BookingStatus.CANCELLED, stored.status());
        assertEquals("secretary-1", stored.cancelledBy());
        assertEquals(cancelled.cancelledAt(), stored.cancelledAt());
    }

    @Test
    void auditedCancellationFreesTheRoomForANewBooking()
    {
        OffsetDateTime start = date("2026-11-20T09:00:00+03:00");
        OffsetDateTime end = date("2026-11-20T11:00:00+03:00");
        UUID roomId = UUID.randomUUID();
        rooms.save(new Room(roomId, "A101", "Salle A101", 30));

        Booking created = service.create("SESSION", UUID.randomUUID(), start, end,
                List.of(new BookingService.ResourceRequest("ROOM", roomId, 10)));

        service.cancel(created.id(), "secretary-1");

        Booking again = service.create("SESSION", UUID.randomUUID(), start, end,
                List.of(new BookingService.ResourceRequest("ROOM", roomId, 10)));

        assertEquals(BookingStatus.ACTIVE, again.status());
    }

    @Test
    void rejectsCancelledByLongerThan100Characters()
    {
        OffsetDateTime start = date("2026-11-20T09:00:00+03:00");
        OffsetDateTime end = date("2026-11-20T11:00:00+03:00");
        UUID roomId = UUID.randomUUID();
        rooms.save(new Room(roomId, "A101", "Salle A101", 30));

        Booking created = service.create("SESSION", UUID.randomUUID(), start, end,
                List.of(new BookingService.ResourceRequest("ROOM", roomId, 10)));

        assertThrows(IllegalArgumentException.class,
                () -> service.cancel(created.id(), "x".repeat(101)));
    }

    @Test
    void rejectsUnknownBookingCancellation()
    {
        UUID unknownId = UUID.randomUUID();

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.cancel(unknownId));

        assertEquals("booking not found: " + unknownId, exception.getMessage());
    }

    @Test
    void findsBookingsByOwner()
    {
        OffsetDateTime start = date("2026-11-20T09:00:00+03:00");
        UUID ownerId = UUID.randomUUID();
        UUID roomId = UUID.randomUUID();
        rooms.save(new Room(roomId, "A101", "Salle A101", 30));

        Booking created = service.create("SESSION", ownerId, start, start.plusHours(1),
                List.of(new BookingService.ResourceRequest("ROOM", roomId, 10)));

        assertEquals(List.of(created), service.findByOwner("SESSION", ownerId));
    }

    @Test
    void createsBookingFromTypedRequest()
    {
        OffsetDateTime start = date("2026-11-23T09:00:00+03:00");
        OffsetDateTime end = date("2026-11-23T11:00:00+03:00");
        UUID ownerId = UUID.randomUUID();
        UUID roomId = UUID.randomUUID();

        Booking created = service.create(new BookingRequest(BookingService.EXAM_SESSION_OWNER,
                ownerId, start, end,
                List.of(ResourceRef.room(roomId),
                        ResourceRef.personId(42L),
                        ResourceRef.studentGroup(UUID.randomUUID()))));

        assertEquals(BookingService.EXAM_SESSION_OWNER, created.ownerType());
        assertEquals(ownerId, created.ownerId());
        assertEquals(3, service.findSlotsByBookingId(created.id()).size());
        assertEquals(created, service.findById(created.id()).orElseThrow());
    }

    @Test
    void checksAvailabilityWithTypedRef()
    {
        OffsetDateTime start = date("2026-11-23T09:00:00+03:00");
        OffsetDateTime end = date("2026-11-23T11:00:00+03:00");
        UUID roomId = UUID.randomUUID();

        service.create(new BookingRequest(BookingService.TEACHING_SESSION_OWNER,
                UUID.randomUUID(), start, end, List.of(ResourceRef.room(roomId))));

        assertFalse(service.isAvailable(ResourceRef.room(roomId),
                start.plusMinutes(30), end.plusMinutes(30)));
        assertTrue(service.isAvailable(ResourceRef.room(roomId), end, end.plusHours(1)));
        assertTrue(service.isAvailable(ResourceRef.room(UUID.randomUUID()), start, end));
    }

    @Test
    void typedPersonRefMapsToSameResource()
    {
        OffsetDateTime start = date("2026-11-23T09:00:00+03:00");
        OffsetDateTime end = date("2026-11-23T11:00:00+03:00");

        service.create(new BookingRequest(BookingService.EXAM_SESSION_OWNER,
                UUID.randomUUID(), start, end, List.of(ResourceRef.personId(42L))));

        assertFalse(service.isAvailable(ResourceRef.personId(42L), start, end));
        assertTrue(service.isAvailable(ResourceRef.personId(43L), start, end));
    }

    @Test
    void teachingSessionBookingOfStudentGroupBlocksOverlappingExamSession()
    {
        OffsetDateTime start = date("2026-11-25T09:00:00+03:00");
        OffsetDateTime end = date("2026-11-25T11:00:00+03:00");
        UUID groupId = UUID.randomUUID();

        Booking created = service.create(new BookingRequest(BookingService.TEACHING_SESSION_OWNER,
                UUID.randomUUID(), start, end, List.of(ResourceRef.studentGroup(groupId))));

        assertEquals(1, service.findSlotsByBookingId(created.id()).size());
        assertFalse(service.isAvailable(ResourceRef.studentGroup(groupId),
                start.plusMinutes(30), end.plusMinutes(30)));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.create(new BookingRequest(BookingService.EXAM_SESSION_OWNER,
                        UUID.randomUUID(), start.plusMinutes(30), end.plusMinutes(30),
                        List.of(ResourceRef.studentGroup(groupId)))));

        assertEquals("the student group " + groupId + " is already booked for this time range",
                exception.getMessage());
    }

    @Test
    void examSessionBookingOfStudentGroupBlocksOverlappingTeachingSession()
    {
        OffsetDateTime start = date("2026-11-25T09:00:00+03:00");
        OffsetDateTime end = date("2026-11-25T11:00:00+03:00");
        UUID groupId = UUID.randomUUID();

        service.create(new BookingRequest(BookingService.EXAM_SESSION_OWNER,
                UUID.randomUUID(), start, end, List.of(ResourceRef.studentGroup(groupId))));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.create(new BookingRequest(BookingService.TEACHING_SESSION_OWNER,
                        UUID.randomUUID(), start.plusMinutes(30), end.plusMinutes(30),
                        List.of(ResourceRef.studentGroup(groupId)))));

        assertEquals("the student group " + groupId + " is already booked for this time range",
                exception.getMessage());

        Booking adjacent = service.create(new BookingRequest(BookingService.TEACHING_SESSION_OWNER,
                UUID.randomUUID(), end, end.plusHours(1), List.of(ResourceRef.studentGroup(groupId))));

        assertEquals(1, service.findSlotsByBookingId(adjacent.id()).size());
    }

    @Test
    void studentGroupAvailabilityFollowsItsBookings()
    {
        OffsetDateTime start = date("2026-11-25T09:00:00+03:00");
        OffsetDateTime end = date("2026-11-25T11:00:00+03:00");
        UUID groupId = UUID.randomUUID();

        assertTrue(service.isAvailable(ResourceRef.studentGroup(groupId), start, end));

        Booking created = service.create(new BookingRequest(BookingService.TEACHING_SESSION_OWNER,
                UUID.randomUUID(), start, end, List.of(ResourceRef.studentGroup(groupId))));

        assertFalse(service.isAvailable(ResourceRef.studentGroup(groupId), start, end));
        assertTrue(service.isAvailable(ResourceRef.studentGroup(UUID.randomUUID()), start, end));
        assertTrue(service.isAvailable(ResourceRef.studentGroup(groupId), end, end.plusHours(1)));

        service.cancel(created.id());

        assertTrue(service.isAvailable(ResourceRef.studentGroup(groupId), start, end));
    }

    @Test
    void studentGroupBookingIsVisibleAsASlot()
    {
        OffsetDateTime start = date("2026-11-25T09:00:00+03:00");
        OffsetDateTime end = date("2026-11-25T11:00:00+03:00");
        UUID groupId = UUID.randomUUID();

        Booking created = service.create(new BookingRequest(BookingService.TEACHING_SESSION_OWNER,
                UUID.randomUUID(), start, end,
                List.of(ResourceRef.studentGroup(groupId))));

        List<BookingSlot> slots = service.findSlotsByBookingId(created.id());
        assertEquals(1, slots.size());
        assertEquals("STUDENT_GROUP", slots.get(0).resourceType());
        assertEquals(groupId, slots.get(0).resourceId());
        assertEquals(BookingStatus.ACTIVE, slots.get(0).status());
    }

    @Test
    void acceptsBookingWhenRequiredCapacityEqualsRoomCapacity()
    {
        OffsetDateTime start = date("2026-11-20T09:00:00+03:00");
        OffsetDateTime end = date("2026-11-20T11:00:00+03:00");
        UUID roomId = UUID.randomUUID();
        rooms.save(new Room(roomId, "A101", "Salle A101", 30));

        Booking created = service.create("SESSION", UUID.randomUUID(), start, end,
                List.of(new BookingService.ResourceRequest("ROOM", roomId, 30)));

        assertEquals(1, service.findSlotsByBookingId(created.id()).size());
    }

    @Test
    void rejectsBookingWhenRequiredCapacityExceedsRoomCapacity()
    {
        OffsetDateTime start = date("2026-11-20T09:00:00+03:00");
        OffsetDateTime end = date("2026-11-20T11:00:00+03:00");
        UUID roomId = UUID.randomUUID();
        rooms.save(new Room(roomId, "A101", "Salle A101", 30));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.create("SESSION", UUID.randomUUID(), start, end,
                        List.of(new BookingService.ResourceRequest("ROOM", roomId, 40))));

        assertEquals("room capacity is insufficient: room A101 holds 30, 40 requested",
                exception.getMessage());
    }

    @Test
    void rejectsBookingForInactiveRoom()
    {
        OffsetDateTime start = date("2026-11-27T09:00:00Z");
        UUID roomId = UUID.randomUUID();
        rooms.save(new Room(roomId, "A101", "Salle A101", 30).deactivate());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.create("SESSION", UUID.randomUUID(), start, start.plusHours(1),
                        List.of(new BookingService.ResourceRequest("ROOM", roomId, 10))));

        assertEquals("room is inactive: A101", exception.getMessage());
    }

    @Test
    void rejectsRoomBookingWithoutRequiredCapacity()
    {
        OffsetDateTime start = date("2026-11-20T09:00:00+03:00");
        UUID roomId = UUID.randomUUID();
        rooms.save(new Room(roomId, "A101", "Salle A101", 30));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.create("SESSION", UUID.randomUUID(), start, start.plusHours(1),
                        List.of(new BookingService.ResourceRequest("ROOM", roomId, 0))));

        assertEquals("a room booking must state the required capacity", exception.getMessage());
    }

    @Test
    void rejectsBookingForUnknownRoomWhenCapacityIsRequired()
    {
        OffsetDateTime start = date("2026-11-20T09:00:00+03:00");
        UUID roomId = UUID.randomUUID();

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.create("SESSION", UUID.randomUUID(), start, start.plusHours(1),
                        List.of(new BookingService.ResourceRequest("ROOM", roomId, 10))));

        assertEquals("room not found: " + roomId, exception.getMessage());
    }

    @Test
    void rejectsUnknownOwnerType()
    {
        OffsetDateTime start = date("2026-11-20T09:00:00+03:00");
        UUID roomId = UUID.randomUUID();
        rooms.save(new Room(roomId, "A101", "Salle A101", 30));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.create("WORKSHOP", UUID.randomUUID(), start, start.plusHours(1),
                        List.of(new BookingService.ResourceRequest("ROOM", roomId, 10))));

        assertEquals("unknown owner type: WORKSHOP", exception.getMessage());
    }

@Test
void roomAvailabilityFreesTheSlotAtTheExactEndTime()
{
    UUID roomId = UUID.randomUUID();
    rooms.save(new Room(roomId, "A101", "Salle A101", 30));
    service.create(BookingService.EXAM_SESSION_OWNER, UUID.randomUUID(),
            date("2026-11-27T08:00:00Z"), date("2026-11-27T10:00:00Z"),
            List.of(new BookingService.ResourceRequest("ROOM", roomId, 20)));

    RoomAvailability availability =
            service.findRoomAvailability(roomId, LocalDate.of(2026, 11, 27));

    // The booking ending at 10:00 frees the room from 10:00, not 10:01.
    assertEquals(
            List.of(new RoomAvailability.Interval(
                    date("2026-11-27T08:00:00Z"), date("2026-11-27T10:00:00Z"))),
            availability.taken());
    assertEquals(
            List.of(
                    new RoomAvailability.Interval(
                            date("2026-11-27T00:00:00Z"), date("2026-11-27T08:00:00Z")),
                    new RoomAvailability.Interval(
                            date("2026-11-27T10:00:00Z"), date("2026-11-28T00:00:00Z"))),
            availability.free());
}

@Test
void roomAvailabilityOnAnEmptyDayIsFullyFree()
{
    UUID roomId = UUID.randomUUID();
    rooms.save(new Room(roomId, "A102", "Salle A102", 30));

    RoomAvailability availability =
            service.findRoomAvailability(roomId, LocalDate.of(2026, 11, 27));

    assertTrue(availability.taken().isEmpty());
    assertEquals(
            List.of(new RoomAvailability.Interval(
                    date("2026-11-27T00:00:00Z"), date("2026-11-28T00:00:00Z"))),
            availability.free());
}

    
    @Test
    void rejectsNegativeRequiredCapacity()
    {
        OffsetDateTime start = date("2026-11-20T09:00:00+03:00");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.create("SESSION", UUID.randomUUID(), start, start.plusHours(1),
                        List.of(new BookingService.ResourceRequest("ROOM", UUID.randomUUID(), -1))));

        assertEquals("required capacity cannot be negative", exception.getMessage());
    }


    @Test
    void invigilatorMayCoverOverlappingExamsInSameRoomOnly()
    {
        OffsetDateTime start = date("2026-12-21T09:00:00+03:00");
        OffsetDateTime end = date("2026-12-21T11:00:00+03:00");
        UUID roomA = UUID.randomUUID();
        UUID roomB = UUID.randomUUID();
        rooms.save(new Room(roomA, "A", "Salle A", 30));
        rooms.save(new Room(roomB, "B", "Salle B", 30));
        UUID person = ResourceRef.personId(42L).id();

        service.createExamSession(new BookingRequest(BookingService.EXAM_SESSION_OWNER,
                UUID.randomUUID(), start, end,
                List.of(ResourceRef.room(roomA), ResourceRef.personId(42L))), 10);
        Booking second = service.createExamSession(new BookingRequest(
                BookingService.EXAM_SESSION_OWNER, UUID.randomUUID(),
                start.plusMinutes(30), end.plusMinutes(30),
                List.of(ResourceRef.room(roomA), ResourceRef.personId(42L))), 10);

        assertEquals(BookingStatus.ACTIVE, second.status());
        assertTrue(service.isExamInvigilatorAvailable(person, roomA, start, end, null));
        assertFalse(service.isExamInvigilatorAvailable(person, roomB, start, end, null));
        assertThrows(IllegalArgumentException.class, () -> service.createExamSession(
                new BookingRequest(BookingService.EXAM_SESSION_OWNER, UUID.randomUUID(),
                        start, end,
                        List.of(ResourceRef.room(roomB), ResourceRef.personId(42L))), 10));
    }

    @Test
    void teachingBookingBlocksExamInvigilatorAndExamBlocksTeaching()
    {
        OffsetDateTime start = date("2026-12-21T09:00:00+03:00");
        OffsetDateTime end = date("2026-12-21T11:00:00+03:00");
        UUID roomA = UUID.randomUUID();
        rooms.save(new Room(roomA, "A", "Salle A", 30));
        service.create(new BookingRequest(BookingService.TEACHING_SESSION_OWNER,
                UUID.randomUUID(), start, end,
                List.of(ResourceRef.room(roomA), ResourceRef.personId(42L))));

        assertFalse(service.isExamInvigilatorAvailable(ResourceRef.personId(42L).id(),
                roomA, start, end, null));
        assertThrows(IllegalArgumentException.class, () -> service.createExamSession(
                new BookingRequest(BookingService.EXAM_SESSION_OWNER, UUID.randomUUID(),
                        start, end,
                        List.of(ResourceRef.room(roomA), ResourceRef.personId(42L))), 10));

        service.createExamSession(new BookingRequest(BookingService.EXAM_SESSION_OWNER,
                UUID.randomUUID(), start.plusDays(1), end.plusDays(1),
                List.of(ResourceRef.room(roomA), ResourceRef.personId(43L))), 10);
        assertThrows(IllegalArgumentException.class, () -> service.create(
                new BookingRequest(BookingService.TEACHING_SESSION_OWNER,
                        UUID.randomUUID(), start.plusDays(1), end.plusDays(1),
                        List.of(ResourceRef.personId(43L)))));
    }

    @Test
    void cancellingOneSharedExamKeepsInvigilatorBookedByTheOther()
    {
        OffsetDateTime start = date("2026-12-21T09:00:00+03:00");
        OffsetDateTime end = date("2026-12-21T11:00:00+03:00");
        UUID roomA = UUID.randomUUID();
        UUID roomB = UUID.randomUUID();
        rooms.save(new Room(roomA, "A", "Salle A", 30));
        rooms.save(new Room(roomB, "B", "Salle B", 30));
        Booking first = service.createExamSession(new BookingRequest(
                BookingService.EXAM_SESSION_OWNER, UUID.randomUUID(), start, end,
                List.of(ResourceRef.room(roomA), ResourceRef.personId(42L))), 10);
        service.createExamSession(new BookingRequest(BookingService.EXAM_SESSION_OWNER,
                UUID.randomUUID(), start, end,
                List.of(ResourceRef.room(roomA), ResourceRef.personId(42L))), 10);

        service.cancel(first.id());

        assertFalse(service.isExamInvigilatorAvailable(ResourceRef.personId(42L).id(),
                roomB, start, end, null));
        assertTrue(service.isExamInvigilatorAvailable(ResourceRef.personId(42L).id(),
                roomA, start, end, null));
    }

    private static OffsetDateTime date(String value)
    {
        return OffsetDateTime.parse(value);
    }

    private static final class InMemoryBookingRepository implements BookingRepository
    {
        private final List<Booking> values = new ArrayList<>();

        @Override
        public Booking save(Booking booking)
        {
            values.removeIf(existing -> existing.id().equals(booking.id()));
            values.add(booking);
            return booking;
        }

        @Override
        public Optional<Booking> findById(UUID id)
        {
            return values.stream().filter(booking -> booking.id().equals(id)).findFirst();
        }

        @Override
        public List<Booking> findAll()
        {
            return List.copyOf(values);
        }

        @Override
        public List<Booking> findByOwner(String ownerType, UUID ownerId)
        {
            return values.stream()
                    .filter(booking -> booking.ownerType().equals(ownerType))
                    .filter(booking -> booking.ownerId().equals(ownerId))
                    .toList();
        }
    }

    private static final class InMemoryBookingSlotRepository implements BookingSlotRepository
    {
        private final List<BookingSlot> values = new ArrayList<>();

        @Override
        public List<BookingSlot> findByResource(String resourceType, UUID resourceId,
                                                OffsetDateTime from, OffsetDateTime to)
        {
return values.stream()
            .filter(slot -> slot.resourceType().equals(resourceType)
                            && slot.resourceId().equals(resourceId)
                            && slot.status() == BookingStatus.ACTIVE
                            && slot.startsAt().isBefore(to)
                            && slot.endsAt().isAfter(from))
                    .sorted(Comparator.comparing(BookingSlot::startsAt))
                    .toList();
        }

        @Override
        public BookingSlot save(BookingSlot slot)
        {
            values.removeIf(existing -> existing.id().equals(slot.id()));
            values.add(slot);
            return slot;
        }

        @Override
        public Optional<BookingSlot> findById(UUID id)
        {
            return values.stream().filter(slot -> slot.id().equals(id)).findFirst();
        }

        @Override
        public List<BookingSlot> findByBookingId(UUID bookingId)
        {
            return values.stream()
                    .filter(slot -> slot.bookingId().equals(bookingId))
                    .toList();
        }

        @Override
        public boolean hasOverlap(String resourceType, UUID resourceId,
                                  OffsetDateTime startsAt, OffsetDateTime endsAt)
        {
            return values.stream()
                    .filter(slot -> slot.status() == BookingStatus.ACTIVE)
                    .filter(slot -> slot.resourceType().equals(resourceType))
                    .filter(slot -> slot.resourceId().equals(resourceId))
                    .anyMatch(slot -> slot.startsAt().isBefore(endsAt)
                            && slot.endsAt().isAfter(startsAt));
        }
    }

    private static final class InMemoryRoomRepository implements RoomRepository
    {
        private final List<Room> values = new ArrayList<>();

        @Override
        public Room save(Room room)
        {
            values.removeIf(existing -> existing.id().equals(room.id()));
            values.add(room);
            return room;
        }

        @Override
        public Optional<Room> findById(UUID id)
        {
            return values.stream().filter(room -> room.id().equals(id)).findFirst();
        }

        @Override
        public Optional<Room> findByCode(String code)
        {
            return values.stream().filter(room -> room.code().equals(code)).findFirst();
        }

        @Override
        public List<Room> findAll()
        {
            return List.copyOf(values);
        }
    }
}