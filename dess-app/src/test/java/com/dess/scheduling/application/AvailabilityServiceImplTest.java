package com.dess.scheduling.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.scheduling.application.impl.AvailabilityServiceImpl;
import com.dess.scheduling.application.spi.BookingSlotRepository;
import com.dess.scheduling.domain.BookingSlot;
import com.dess.scheduling.domain.ResourceRef;

class AvailabilityServiceImplTest
{
    private static final LocalDate DAY = LocalDate.of(2026, 11, 23);
    private static final OffsetDateTime DAY_START =
            OffsetDateTime.parse("2026-11-23T00:00:00Z");
    private static final OffsetDateTime DAY_END =
            OffsetDateTime.parse("2026-11-24T00:00:00Z");

    private FakeSlotRepository slots;
    private AvailabilityService service;

    @BeforeEach
    void setUp()
    {
        slots = new FakeSlotRepository();
        service = new AvailabilityServiceImpl(slots);
    }

    @Test
    void mergesTouchingAndOverlappingRoomSlotsIntoOneTakenInterval()
    {
        UUID roomId = UUID.randomUUID();
        slots.add(BookingSlot.create(UUID.randomUUID(), "ROOM", roomId,
                at("08:00"), at("10:00")));
        slots.add(BookingSlot.create(UUID.randomUUID(), "ROOM", roomId,
                at("09:00"), at("11:00")));
        slots.add(BookingSlot.create(UUID.randomUUID(), "ROOM", roomId,
                at("11:00"), at("12:00")));

        DayAvailability availability = service.findRoom(roomId, DAY);

        assertEquals(List.of(new DayAvailability.Interval(at("08:00"), at("12:00"))),
                availability.taken());
        assertEquals(List.of(
                        new DayAvailability.Interval(at("00:00"), at("08:00")),
                        new DayAvailability.Interval(at("12:00"), at("24:00"))),
                availability.free());
        assertEquals(1, slots.calls, "one query serves the day");
        assertEquals("ROOM", slots.lastType);
        assertEquals(roomId, slots.lastResourceId);
        assertEquals(DAY_START, slots.lastFrom);
        assertEquals(DAY_END, slots.lastTo);
    }

    @Test
    void filtersByTeacher()
    {
        long personId = 7L;

        service.findTeacher(personId, DAY);

        assertEquals("PERSON", slots.lastType);
        assertEquals(ResourceRef.personId(personId).id(), slots.lastResourceId);
        assertEquals(DAY_START, slots.lastFrom);
        assertEquals(DAY_END, slots.lastTo);
    }

    @Test
    void filtersByStudentGroup()
    {
        UUID groupId = UUID.randomUUID();

        service.findStudentGroup(groupId, DAY);

        assertEquals("STUDENT_GROUP", slots.lastType);
        assertEquals(groupId, slots.lastResourceId);
    }

    @Test
    void clipsSlotsThatSpanTheDay()
    {
        UUID roomId = UUID.randomUUID();
        slots.add(BookingSlot.create(UUID.randomUUID(), "ROOM", roomId,
                at("2026-11-22T22:00:00Z"), at("2026-11-23T02:00:00Z")));
        slots.add(BookingSlot.create(UUID.randomUUID(), "ROOM", roomId,
                at("2026-11-23T23:00:00Z"), at("2026-11-24T01:00:00Z")));

        DayAvailability availability = service.findRoom(roomId, DAY);

        assertEquals(List.of(
                        new DayAvailability.Interval(at("00:00"), at("02:00")),
                        new DayAvailability.Interval(at("23:00"), at("24:00"))),
                availability.taken());
        assertEquals(List.of(new DayAvailability.Interval(at("02:00"), at("23:00"))),
                availability.free());
    }

    @Test
    void anEmptyDayIsFullyFree()
    {
        DayAvailability availability = service.findRoom(UUID.randomUUID(), DAY);

        assertTrue(availability.taken().isEmpty());
        assertEquals(List.of(new DayAvailability.Interval(at("00:00"), at("24:00"))),
                availability.free());
    }

    @Test
    void ignoresCancelledSlots()
    {
        UUID roomId = UUID.randomUUID();
        BookingSlot cancelled = BookingSlot.create(UUID.randomUUID(), "ROOM", roomId,
                at("08:00"), at("10:00")).cancel();
        slots.add(cancelled);

        DayAvailability availability = service.findRoom(roomId, DAY);

        assertTrue(availability.taken().isEmpty());
    }

    @Test
    void mergesTakenIntervalsAcrossDaysForAnExportRange()
    {
        UUID roomId = UUID.randomUUID();
        slots.add(BookingSlot.create(UUID.randomUUID(), "ROOM", roomId,
                OffsetDateTime.parse("2026-11-23T22:00:00Z"),
                OffsetDateTime.parse("2026-11-24T02:00:00Z")));
        slots.add(BookingSlot.create(UUID.randomUUID(), "ROOM", roomId,
                OffsetDateTime.parse("2026-11-24T01:00:00Z"),
                OffsetDateTime.parse("2026-11-24T03:00:00Z")));
        slots.add(BookingSlot.create(UUID.randomUUID(), "ROOM", roomId,
                OffsetDateTime.parse("2026-11-22T10:00:00Z"),
                OffsetDateTime.parse("2026-11-22T11:00:00Z")));

        OffsetDateTime from = OffsetDateTime.parse("2026-11-23T00:00:00Z");
        OffsetDateTime to = OffsetDateTime.parse("2026-11-25T00:00:00Z");

        List<DayAvailability.Interval> taken = service.findTaken(
                ResourceRef.room(roomId), from, to);

        assertEquals(List.of(new DayAvailability.Interval(
                        OffsetDateTime.parse("2026-11-23T22:00:00Z"),
                        OffsetDateTime.parse("2026-11-24T03:00:00Z"))),
                taken);
        assertEquals(from, slots.lastFrom);
        assertEquals(to, slots.lastTo);
    }

    @Test
    void rejectsMissingArguments()
    {
        assertThrows(NullPointerException.class, () -> service.find(null, DAY));
        assertThrows(NullPointerException.class,
                () -> service.find(ResourceRef.room(UUID.randomUUID()), null));
    }

    @Test
    void rejectsAnEmptyOrReversedExportRange()
    {
        ResourceRef room = ResourceRef.room(UUID.randomUUID());
        OffsetDateTime start = OffsetDateTime.parse("2026-11-23T00:00:00Z");

        assertThrows(NullPointerException.class,
                () -> service.findTaken(null, start, start.plusDays(1)));
        assertThrows(NullPointerException.class,
                () -> service.findTaken(room, null, start.plusDays(1)));
        assertThrows(NullPointerException.class,
                () -> service.findTaken(room, start, null));
        assertThrows(IllegalArgumentException.class,
                () -> service.findTaken(room, start, start));
        assertThrows(IllegalArgumentException.class,
                () -> service.findTaken(room, start, start.minusDays(1)));
    }

    private static OffsetDateTime at(String time)
    {
        if ("24:00".equals(time))
        {
            return DAY_END;
        }
        return time.length() == 5
                ? OffsetDateTime.parse("2026-11-23T" + time + ":00Z")
                : OffsetDateTime.parse(time);
    }

    private static final class FakeSlotRepository implements BookingSlotRepository
    {
        private final Map<UUID, BookingSlot> saved = new LinkedHashMap<>();
        private List<BookingSlot> daySlots = new ArrayList<>();
        private int calls;
        private String lastType;
        private UUID lastResourceId;
        private OffsetDateTime lastFrom;
        private OffsetDateTime lastTo;

        void add(BookingSlot slot)
        {
            daySlots.add(slot);
        }

        @Override
        public BookingSlot save(BookingSlot slot)
        {
            saved.put(slot.id(), slot);
            return slot;
        }

        @Override
        public Optional<BookingSlot> findById(UUID id)
        {
            return Optional.ofNullable(saved.get(id));
        }

        @Override
        public List<BookingSlot> findByBookingId(UUID bookingId)
        {
            return saved.values().stream()
                    .filter(slot -> slot.bookingId().equals(bookingId))
                    .toList();
        }

        @Override
        public boolean hasOverlap(String resourceType, UUID resourceId,
                                  OffsetDateTime startsAt, OffsetDateTime endsAt)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public List<BookingSlot> findByResource(String resourceType, UUID resourceId,
                                                OffsetDateTime from, OffsetDateTime to)
        {
            calls++;
            lastType = resourceType;
            lastResourceId = resourceId;
            lastFrom = from;
            lastTo = to;
            return List.copyOf(daySlots);
        }
    }
}
