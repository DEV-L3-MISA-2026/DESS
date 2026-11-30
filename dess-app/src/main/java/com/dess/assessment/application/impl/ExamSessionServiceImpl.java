package com.dess.assessment.application.impl;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.application.spi.ExamSessionRepository;
import com.dess.assessment.application.spi.SeatAssignmentRepository;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.ExamSessionConflictException;
import com.dess.assessment.domain.ExamSessionStatus;
import com.dess.assessment.domain.SeatAssignment;
import com.dess.people.application.PeopleService;
import com.dess.scheduling.application.BookingRequest;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Booking;
import com.dess.scheduling.domain.BookingSlot;
import com.dess.scheduling.domain.BookingStatus;
import com.dess.scheduling.domain.ResourceRef;
import com.dess.scheduling.domain.ResourceType;

/**
 * @brief Application service of the assessment module.
 *
 * <p>The class is {@code @Transactional}: a rejected booking rolls back both the
 * booking write and the session write, so a conflict never leaves a confirmed session.</p>
 */
@ApplicationScoped
@Transactional
public class ExamSessionServiceImpl implements ExamSessionService
{
    private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ExamSessionRepository repository;
    private final BookingService bookingService;
    private final RoomService roomService;
    private final PeopleService peopleService;
    private final SeatAssignmentRepository seats;

    @Inject
    public ExamSessionServiceImpl(ExamSessionRepository repository,
                                  BookingService bookingService,
                                  RoomService roomService,
                                  PeopleService peopleService,
                                  SeatAssignmentRepository seats)
    {
        this.repository = repository;
        this.bookingService = bookingService;
        this.roomService = roomService;
        this.peopleService = peopleService;
        this.seats = seats;
    }

    @Override
    public ExamSession create(UUID assessmentId, UUID roomId,
                              OffsetDateTime startsAt, OffsetDateTime endsAt, String createdBy)
    {
        return create(assessmentId, roomId, startsAt, endsAt, List.of(), createdBy);
    }

    @Override
    public ExamSession create(UUID assessmentId, UUID roomId,
                              OffsetDateTime startsAt, OffsetDateTime endsAt,
                              List<Long> invigilatorPersonIds, String createdBy)
    {
        ExamSession session = ExamSession.create(assessmentId, roomId, startsAt, endsAt,
                        createdBy)
                .withInvigilators(invigilatorPersonIds);
        requireProfessors(invigilatorPersonIds);
        requireRoomCapacity(session.roomId(), session.candidatePersonIds().size());
        reserve(session, invigilatorPersonIds);
        return repository.save(session);
    }

    @Override
    public ExamSession withInvigilators(UUID sessionId, List<Long> invigilatorPersonIds)
    {
        ExamSession updated = requireActive(find(sessionId))
                .withInvigilators(invigilatorPersonIds);
        rebook(updated);
        return repository.save(updated);
    }

    @Override
    public ExamSession withCandidates(UUID sessionId, List<Long> candidatePersonIds)
    {
        ExamSession updated = requireActive(find(sessionId)).withCandidates(candidatePersonIds);
        requireRoomCapacity(updated.roomId(), updated.candidatePersonIds().size());
        return repository.save(updated);
    }

    @Override
    public ExamSession reschedule(UUID sessionId, UUID roomId,
                                  OffsetDateTime startsAt, OffsetDateTime endsAt)
    {
        ExamSession updated = requireActive(find(sessionId))
                .withSchedule(roomId, startsAt, endsAt);
        requireRoomCapacity(updated.roomId(), updated.candidatePersonIds().size());
        rebook(updated);
        return repository.save(updated);
    }

    @Override
    public void cancel(UUID sessionId, String cancelledBy)
    {
        ExamSession session = find(sessionId);
        if (session.isCancelled())
        {
            throw new ExamSessionConflictException(
                    "exam session is already cancelled: " + sessionId);
        }
        cancelActiveBooking(sessionId);
        repository.save(session.cancelled(cancelledBy, OffsetDateTime.now(ZoneOffset.UTC)));
    }

    @Override
    public SeatAssignment assignSeat(UUID sessionId, long personId, int seatNumber)
    {
        ExamSession session = requireActive(find(sessionId));
        if (!session.candidatePersonIds().contains(personId))
        {
            throw new IllegalArgumentException(
                    "person " + personId + " is not a candidate of this session");
        }
        for (SeatAssignment taken : seats.findBySessionId(sessionId))
        {
            if (taken.seatNumber() == seatNumber && taken.personId() != personId)
            {
                throw new ExamSessionConflictException(
                        "seat " + seatNumber + " is already assigned in this session");
            }
        }
        return seats.save(new SeatAssignment(sessionId, personId, seatNumber));
    }

    @Override
    public List<SeatAssignment> seatingList(UUID sessionId)
    {
        find(sessionId);
        return seats.findBySessionId(sessionId);
    }

    @Override
    public Optional<ExamSession> findById(UUID id)
    {
        return repository.findById(id);
    }

    @Override
    public List<ExamSession> findAll()
    {
        return repository.findAll();
    }

    @Override
    public List<ExamSession> findByDay(LocalDate day)
    {
        return repository.findByDay(day);
    }

    private ExamSession find(UUID sessionId)
    {
        return repository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("exam session not found: " + sessionId));
    }

    /**
     * A cancelled session keeps its row, but it can no longer be
     * changed and it no longer holds any booking.
     */
    private ExamSession requireActive(ExamSession session)
    {
        if (session.isCancelled())
        {
            throw new ExamSessionConflictException(
                    "exam session " + session.id() + " is cancelled");
        }
        return session;
    }

    /**
     * The room must hold every candidate of the session. A room the
     * scheduling module does not know cannot be compared, so the check
     * is skipped for it; the booking service still reserves it.
     */
    private void requireRoomCapacity(UUID roomId, int candidateCount)
    {
        roomService.findById(roomId).ifPresent(room ->
        {
            if (candidateCount > room.capacity())
            {
                throw new IllegalArgumentException("room capacity is insufficient: room "
                        + room.code() + " holds " + room.capacity() + ", "
                        + candidateCount + " candidates");
            }
        });
    }

    /**
     * Every invigilator must be an existing person with a teacher
     * profile. A student id or an unknown id is rejected, and the
     * message names the offending id.
     */
    private void requireProfessors(List<Long> invigilatorPersonIds)
    {
        for (Long personId : invigilatorPersonIds)
        {
            if (peopleService.findById(personId).isEmpty())
            {
                throw new IllegalArgumentException("invigilator not found: " + personId);
            }
            if (!peopleService.teacherExists(personId))
            {
                throw new IllegalArgumentException(
                        "invigilator " + personId + " is not a professor");
            }
        }
    }

    private void reserve(ExamSession session, List<Long> invigilatorPersonIds)
    {
        List<ResourceRef> resources = new ArrayList<>();
        resources.add(ResourceRef.room(session.roomId()));
        for (Long personId : invigilatorPersonIds)
        {
            resources.add(ResourceRef.personId(personId));
        }

        for (ResourceRef resource : resources)
        {
            Booking conflict = findConflict(resource, session.startsAt(), session.endsAt());

            if (conflict != null)
            {
                throw new ExamSessionConflictException(
                        describe(resource) + " is already booked from "
                        + MOMENT.format(conflict.startsAt().withOffsetSameInstant(ZoneOffset.UTC))
                        + " to " + MOMENT.format(conflict.endsAt().withOffsetSameInstant(ZoneOffset.UTC))
                        + " UTC by " + conflict.ownerType() + ".");
            }
        }

        BookingRequest request = new BookingRequest(BookingService.EXAM_SESSION_OWNER,
                session.id(), session.startsAt(), session.endsAt(), resources);
        bookingService.create(request);
    }

    private void cancelActiveBooking(UUID sessionId)
    {
        for (Booking booking : bookingService.findByOwner(BookingService.EXAM_SESSION_OWNER, sessionId))
        {
            if (booking.status() == BookingStatus.ACTIVE)
            {
                bookingService.cancel(booking.id());
            }
        }
    }

    /**
     * Releases the current bookings of the session, attempts the new
     * reservations for the updated session, and restores the released
     * bookings when the new ones conflict, so a failed move leaves the
     * session exactly where it was.
     *
     * <p>The invigilators are validated before anything is released, so
     * an invalid list never touches the existing bookings.</p>
     */
    private void rebook(ExamSession updated)
    {
        requireProfessors(updated.invigilatorPersonIds());
        List<Booking> released = activeBookings(updated.id());
        cancelActiveBooking(updated.id());
        try
        {
            reserve(updated, updated.invigilatorPersonIds());
        }
        catch (RuntimeException failure)
        {
            restoreBookings(released, failure);
            throw failure;
        }
    }

    private List<Booking> activeBookings(UUID sessionId)
    {
        return bookingService.findByOwner(BookingService.EXAM_SESSION_OWNER, sessionId).stream()
                .filter(booking -> booking.status() == BookingStatus.ACTIVE)
                .toList();
    }

    /**
     * Re-creates the released bookings after a failed re-booking, so the
     * session keeps its previous room, time and invigilators. The restored
     * bookings are new rows; the cancelled ones stay cancelled. A restore
     * failure is attached to the original failure instead of hiding it.
     */
    private void restoreBookings(List<Booking> released, RuntimeException failure)
    {
        for (Booking booking : released)
        {
            try
            {
                List<ResourceRef> resources = bookingService.findSlotsByBookingId(booking.id())
                        .stream().map(this::toRef).toList();
                bookingService.create(new BookingRequest(booking.ownerType(), booking.ownerId(),
                        booking.startsAt(), booking.endsAt(), resources));
            }
            catch (RuntimeException restoreFailure)
            {
                failure.addSuppressed(restoreFailure);
            }
        }
    }

    private ResourceRef toRef(BookingSlot slot)
    {
        return switch (ResourceType.valueOf(slot.resourceType()))
        {
            case ROOM -> ResourceRef.room(slot.resourceId());
            case PERSON -> ResourceRef.person(slot.resourceId());
            case STUDENT_GROUP -> ResourceRef.studentGroup(slot.resourceId());
        };
    }

    private Booking findConflict(ResourceRef resource, OffsetDateTime startsAt,
                                 OffsetDateTime endsAt)
    {
        for (Booking booking : bookingService.findAll())
        {
            if (booking.status() != BookingStatus.ACTIVE)
            {
                continue;
            }
            for (BookingSlot slot : bookingService.findSlotsByBookingId(booking.id()))
            {
                if (slot.status() == BookingStatus.ACTIVE
                        && slot.resourceType().equals(resource.typeName())
                        && slot.resourceId().equals(resource.id())
                        && slot.startsAt().isBefore(endsAt)
                        && slot.endsAt().isAfter(startsAt))
                {
                    return booking;
                }
            }
        }
        return null;
    }

    private String describe(ResourceRef resource)
    {
        return switch (resource.type())
        {
            case ROOM -> "the room";
            case PERSON -> "an invigilator";
            case STUDENT_GROUP -> "the student group";
        };
    }
}
