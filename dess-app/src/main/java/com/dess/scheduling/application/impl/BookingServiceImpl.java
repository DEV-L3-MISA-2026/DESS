package com.dess.scheduling.application.impl;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import com.dess.scheduling.application.BookingRequest;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.application.DayAvailability;
import com.dess.scheduling.application.RoomAvailability;
import com.dess.scheduling.application.spi.BookingRepository;
import com.dess.scheduling.application.spi.BookingSlotRepository;
import com.dess.scheduling.application.spi.RoomRepository;
import com.dess.scheduling.domain.Booking;
import com.dess.scheduling.domain.BookingSlot;
import com.dess.scheduling.domain.BookingStatus;
import com.dess.scheduling.domain.OwnerType;
import com.dess.scheduling.domain.ResourceType;
import com.dess.scheduling.domain.Room;

@ApplicationScoped
@Transactional
public class BookingServiceImpl implements BookingService
{
    private final BookingRepository bookings;
    private final BookingSlotRepository slots;
    private final RoomRepository rooms;

    @Inject
    public BookingServiceImpl(BookingRepository bookings, BookingSlotRepository slots,
                              RoomRepository rooms)
    {
        this.bookings = bookings;
        this.slots = slots;
        this.rooms = rooms;
    }

    @Override
    public Booking create(String ownerType, UUID ownerId, OffsetDateTime startsAt,
                          OffsetDateTime endsAt, List<ResourceRequest> resources)
    {
        return createInternal(ownerType, ownerId, startsAt, endsAt, resources, true, false, 0);
    }

    /**
     * The frozen {@link BookingRequest} carries {@code ResourceRef} values,
     * which state no required capacity, so no capacity check can apply on
     * this path: the check only runs for callers that state a capacity
     * through {@link ResourceRequest}.
     */
    @Override
    public Booking create(BookingRequest request)
    {
        List<ResourceRequest> resources = request.resources().stream()
                .map(ref -> new ResourceRequest(ref.typeName(), ref.id()))
                .toList();
        return createInternal(request.ownerType(), request.ownerId(), request.startsAt(),
                request.endsAt(), resources, false, false, 0);
    }

    @Override
    public Booking createExamSession(BookingRequest request, int candidateCount)
    {
        if (!OwnerType.EXAM_SESSION.name().equals(request.ownerType()))
        {
            throw new IllegalArgumentException("shared room booking is for exam sessions only");
        }
        if (candidateCount < 0)
        {
            throw new IllegalArgumentException("candidate count cannot be negative");
        }
        request.resources().stream()
                .filter(ref -> ResourceType.ROOM.name().equals(ref.typeName()))
                .forEach(ref -> slots.lockRoom(ref.id()));
        List<ResourceRequest> resources = request.resources().stream()
                .map(ref -> new ResourceRequest(ref.typeName(), ref.id(),
                        ResourceType.ROOM.name().equals(ref.typeName()) ? candidateCount : 0))
                .toList();
        return createInternal(request.ownerType(), request.ownerId(), request.startsAt(),
                request.endsAt(), resources, true, true, candidateCount);
    }

    @Override
    public void updateExamRoomCapacity(UUID examSessionId, UUID roomId,
                                       OffsetDateTime startsAt, OffsetDateTime endsAt,
                                       int candidateCount)
    {
        slots.lockRoom(roomId);
        requireExamRoom(roomId, startsAt, endsAt, candidateCount, examSessionId);
        List<BookingSlot> own = bookings.findByOwner(OwnerType.EXAM_SESSION.name(), examSessionId)
                .stream()
                .filter(booking -> booking.status() == BookingStatus.ACTIVE)
                .flatMap(booking -> slots.findByBookingId(booking.id()).stream())
                .filter(slot -> slot.status() == BookingStatus.ACTIVE
                        && ResourceType.ROOM.name().equals(slot.resourceType())
                        && slot.resourceId().equals(roomId))
                .toList();
        if (own.isEmpty())
        {
            createExamSession(new BookingRequest(OwnerType.EXAM_SESSION.name(), examSessionId,
                    startsAt, endsAt, List.of(com.dess.scheduling.domain.ResourceRef.room(roomId))),
                    candidateCount);
            return;
        }
        own.forEach(slot -> slots.save(slot.withRequiredCapacity(candidateCount)));
    }

    @Override
    public boolean isExamRoomAvailable(UUID roomId, OffsetDateTime startsAt,
                                       OffsetDateTime endsAt, int candidateCount,
                                       UUID excludingExamSessionId)
    {
        try
        {
            requireExamRoom(roomId, startsAt, endsAt, candidateCount, excludingExamSessionId);
            return true;
        }
        catch (IllegalArgumentException exception)
        {
            return false;
        }
    }

    @Override
    public int examRoomUsedCapacity(UUID roomId, OffsetDateTime startsAt,
                                    OffsetDateTime endsAt, UUID excludingExamSessionId)
    {
        Room room = rooms.findById(roomId).orElse(null);
        if (room == null)
        {
            return 0;
        }
        List<BookingSlot> overlapping = overlappingRoomSlots(roomId, startsAt, endsAt,
                excludingExamSessionId);
        if (overlapping.stream().anyMatch(slot ->
                !OwnerType.EXAM_SESSION.name().equals(slot.ownerType())))
        {
            return room.capacity();
        }
        return maxConcurrentCapacity(overlapping, startsAt, endsAt, room.capacity());
    }

    private void requireExamRoom(UUID roomId, OffsetDateTime startsAt, OffsetDateTime endsAt,
                                 int candidateCount, UUID excludingExamSessionId)
    {
        if (candidateCount < 0)
        {
            throw new IllegalArgumentException("candidate count cannot be negative");
        }
        Room room = rooms.findById(roomId)
                .orElseThrow(() -> new IllegalArgumentException("room not found: " + roomId));
        if (!room.active())
        {
            throw new IllegalArgumentException("room is inactive: " + room.code());
        }
        List<BookingSlot> overlapping = overlappingRoomSlots(roomId, startsAt, endsAt,
                excludingExamSessionId);
        for (BookingSlot slot : overlapping)
        {
            if (!OwnerType.EXAM_SESSION.name().equals(slot.ownerType()))
            {
                throw new IllegalArgumentException("the room " + room.code()
                        + " is already booked for this time range");
            }
        }
        int used = maxConcurrentCapacity(overlapping, startsAt, endsAt, room.capacity());
        if (used + candidateCount > room.capacity())
        {
            throw new IllegalArgumentException("room capacity is insufficient: room "
                    + room.code() + " holds " + room.capacity() + ", " + used
                    + " places already used by overlapping exam sessions, "
                    + candidateCount + " candidates requested");
        }
    }

    private List<BookingSlot> overlappingRoomSlots(UUID roomId, OffsetDateTime startsAt,
                                                   OffsetDateTime endsAt,
                                                   UUID excludingExamSessionId)
    {
        return slots.findByResource(ResourceType.ROOM.name(), roomId, startsAt, endsAt)
                .stream()
                .filter(slot -> slot.status() == BookingStatus.ACTIVE)
                .filter(slot -> excludingExamSessionId == null
                        || bookings.findById(slot.bookingId())
                                .map(booking -> !(OwnerType.EXAM_SESSION.name()
                                        .equals(booking.ownerType())
                                        && excludingExamSessionId.equals(booking.ownerId())))
                                .orElse(true))
                .toList();
    }

    private int maxConcurrentCapacity(List<BookingSlot> overlapping, OffsetDateTime startsAt,
                                      OffsetDateTime endsAt, int roomCapacity)
    {
        if (overlapping.isEmpty())
        {
            return 0;
        }
        List<OffsetDateTime> points = new ArrayList<>();
        points.add(startsAt);
        points.add(endsAt);
        overlapping.forEach(slot ->
        {
            points.add(slot.startsAt().isBefore(startsAt) ? startsAt : slot.startsAt());
            points.add(slot.endsAt().isAfter(endsAt) ? endsAt : slot.endsAt());
        });
        points.sort(Comparator.naturalOrder());
        int maximum = 0;
        for (int index = 0; index + 1 < points.size(); index++)
        {
            OffsetDateTime from = points.get(index);
            OffsetDateTime to = points.get(index + 1);
            if (!from.isBefore(to))
            {
                continue;
            }
            int used = overlapping.stream()
                    .filter(slot -> slot.startsAt().isBefore(to) && slot.endsAt().isAfter(from))
                    .mapToInt(slot -> slot.requiredCapacity() > 0
                            ? slot.requiredCapacity() : roomCapacity)
                    .sum();
            maximum = Math.max(maximum, used);
        }
        return maximum;
    }

    @Override
    public boolean isExamInvigilatorAvailable(UUID personResourceId, UUID roomId,
                                              OffsetDateTime startsAt,
                                              OffsetDateTime endsAt,
                                              UUID excludingExamSessionId)
    {
        return !hasPersonConflict(OwnerType.EXAM_SESSION.name(), excludingExamSessionId,
                personResourceId, roomId, startsAt, endsAt);
    }

    private boolean hasPersonConflict(String ownerType, UUID ownerId, UUID personResourceId,
                                      UUID roomId, OffsetDateTime startsAt,
                                      OffsetDateTime endsAt)
    {
        for (BookingSlot slot : slots.findByResource(ResourceType.PERSON.name(),
                personResourceId, startsAt, endsAt))
        {
            if (slot.status() != BookingStatus.ACTIVE)
            {
                continue;
            }
            Booking existing = bookings.findById(slot.bookingId()).orElse(null);
            if (existing != null && OwnerType.EXAM_SESSION.name().equals(ownerType)
                    && OwnerType.EXAM_SESSION.name().equals(existing.ownerType())
                    && ownerId != null && ownerId.equals(existing.ownerId()))
            {
                continue;
            }
            boolean sameExamRoom = OwnerType.EXAM_SESSION.name().equals(ownerType)
                    && OwnerType.EXAM_SESSION.name().equals(slot.ownerType())
                    && roomId != null && roomId.equals(bookingRoomId(slot.bookingId()));
            if (!sameExamRoom)
            {
                return true;
            }
        }
        return false;
    }

    private UUID bookingRoomId(UUID bookingId)
    {
        return slots.findByBookingId(bookingId).stream()
                .filter(slot -> slot.status() == BookingStatus.ACTIVE
                        && ResourceType.ROOM.name().equals(slot.resourceType()))
                .map(BookingSlot::resourceId)
                .findFirst()
                .orElse(null);
    }

    private Booking createInternal(String ownerType, UUID ownerId, OffsetDateTime startsAt,
                                   OffsetDateTime endsAt, List<ResourceRequest> resources,
                                   boolean enforceCapacity, boolean sharedExamRoom,
                                   int candidateCount)
    {
        Booking booking = Booking.create(ownerType, ownerId, startsAt, endsAt);
        if (resources == null || resources.isEmpty())
        {
            throw new IllegalArgumentException("at least one resource is required");
        }
        // The database exclusion no longer covers exam invigilators, so
        // every person booking takes the same transaction lock before
        // its overlap check. Sorted ids keep lock order stable.
        resources.stream()
                .filter(resource -> resource != null
                        && ResourceType.PERSON.name().equals(resource.resourceType()))
                .map(ResourceRequest::resourceId)
                .distinct()
                .sorted(Comparator.comparing(UUID::toString))
                .forEach(slots::lockPerson);
        UUID bookedRoomId = resources.stream()
                .filter(resource -> resource != null
                        && ResourceType.ROOM.name().equals(resource.resourceType()))
                .map(ResourceRequest::resourceId)
                .findFirst()
                .orElse(null);

        for (ResourceRequest resource : resources)
        {
            if (resource == null)
            {
                throw new IllegalArgumentException("resource is required");
            }
            boolean sharedRoom = sharedExamRoom
                    && ResourceType.ROOM.name().equals(resource.resourceType());
            if (sharedRoom)
            {
                requireExamRoom(resource.resourceId(), startsAt, endsAt, candidateCount, ownerId);
            }
            else
            {
                if (enforceCapacity)
                {
                    checkCapacity(resource);
                }
                boolean conflict = ResourceType.PERSON.name().equals(resource.resourceType())
                        ? hasPersonConflict(ownerType, ownerId, resource.resourceId(),
                                bookedRoomId, startsAt, endsAt)
                        : slots.hasOverlap(resource.resourceType(), resource.resourceId(),
                                startsAt, endsAt);
                if (conflict)
                {
                    throw new IllegalArgumentException(describe(resource)
                            + " is already booked for this time range");
                }
            }
        }

        Booking saved = bookings.save(booking);
        resources.forEach(resource -> slots.save(BookingSlot.create(saved.id(), ownerType,
                resource.resourceType(), resource.resourceId(), startsAt, endsAt,
                resource.requiredCapacity())));
        return saved;
    }

    private String describe(ResourceRequest resource)
    {
        return switch (ResourceType.valueOf(resource.resourceType()))
        {
            case ROOM -> "the room " + resource.resourceId();
            case PERSON -> "the person " + resource.resourceId();
            case STUDENT_GROUP -> "the student group " + resource.resourceId();
        };
    }

    private void checkCapacity(ResourceRequest resource)
    {
        if (resource.requiredCapacity() < 0)
        {
            throw new IllegalArgumentException("required capacity cannot be negative");
        }
        if (!"ROOM".equals(resource.resourceType()))
        {
            return;
        }
        if (resource.requiredCapacity() == 0)
        {
            throw new IllegalArgumentException("a room booking must state the required capacity");
        }
        Room room = rooms.findById(resource.resourceId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "room not found: " + resource.resourceId()));
        if (!room.active())
        {
            throw new IllegalArgumentException("room is inactive: " + room.code());
        }
        if (resource.requiredCapacity() > room.capacity())
        {
            throw new IllegalArgumentException("room capacity is insufficient: room " + room.code()
                    + " holds " + room.capacity() + ", " + resource.requiredCapacity() + " requested");
        }
    }

    @Override
    public Booking cancel(UUID bookingId)
    {
        return cancel(bookingId, null);
    }

    @Override
    public Booking cancel(UUID bookingId, String cancelledBy)
    {
        Booking booking = bookings.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("booking not found: " + bookingId));

        Booking cancelled = booking.cancel(cancelledBy);
        slots.findByBookingId(bookingId).forEach(slot -> slots.save(slot.cancel()));
        return bookings.save(cancelled);
    }

    @Override
    public Optional<Booking> findById(UUID id)
    {
        return bookings.findById(id);
    }

    @Override
    public List<Booking> findAll()
    {
        return bookings.findAll();
    }

    @Override
    public List<Booking> findByOwner(String ownerType, UUID ownerId)
    {
        return bookings.findByOwner(ownerType, ownerId);
    }

    @Override
    public List<BookingSlot> findSlotsByBookingId(UUID bookingId)
    {
        return slots.findByBookingId(bookingId);
    }

    @Override
    public boolean isAvailable(String resourceType, UUID resourceId,
                               OffsetDateTime startsAt, OffsetDateTime endsAt)
    {
        return !slots.hasOverlap(resourceType, resourceId, startsAt, endsAt);
    }
        @Override
    public RoomAvailability findRoomAvailability(UUID roomId, LocalDate day)
    {
        OffsetDateTime from = day.atStartOfDay(ZoneOffset.UTC).toOffsetDateTime();
        DayAvailability availability = DayAvailability.of(day, slots.findByResource(
                ResourceType.ROOM.name(), roomId, from, from.plusDays(1)));
        return new RoomAvailability(
                availability.taken().stream()
                        .map(interval -> new RoomAvailability.Interval(
                                interval.startsAt(), interval.endsAt()))
                        .toList(),
                availability.free().stream()
                        .map(interval -> new RoomAvailability.Interval(
                                interval.startsAt(), interval.endsAt()))
                        .toList());
    }
}