package com.dess.academic.application.impl;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.Optional;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import com.dess.academic.application.CreateTeachingSessionCommand;
import com.dess.academic.application.RescheduleTeachingSessionCommand;
import com.dess.academic.application.TeachingSessionService;
import com.dess.academic.application.spi.CourseOfferingRepository;
import com.dess.academic.application.spi.StudentGroupLookup;
import com.dess.academic.application.spi.GroupEnrollmentRepository;
import com.dess.academic.application.spi.TeachingAssignmentRepository;
import com.dess.academic.application.spi.TeachingSessionRepository;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.domain.TeachingAssignment;
import com.dess.academic.domain.TeachingSession;
import com.dess.academic.exception.CourseOfferingNotFoundException;
import com.dess.academic.exception.TeachingSessionConflictException;
import com.dess.academic.exception.TeachingSessionNotFoundException;
import com.dess.scheduling.application.BookingConflict;
import com.dess.scheduling.application.BookingConflictMessage;
import com.dess.scheduling.application.BookingRequest;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.application.RoomCapacityExceededException;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Booking;
import com.dess.scheduling.domain.BookingSlot;
import com.dess.scheduling.domain.BookingStatus;
import com.dess.scheduling.domain.ResourceRef;
import com.dess.scheduling.domain.Room;

/**
 * @brief Application service for teaching sessions.
 *
 * <p>The class is {@code @Transactional}: a rejected booking rolls back both the
 * booking write and the session write, so a conflict never leaves a stored
 * session behind. Every resource is checked before the booking is attempted, so
 * the message names the room, the teacher or the group that clashes.</p>
 *
 * <p>A move checks the target resources before it releases the current booking,
 * so a conflicting move keeps the original booking. The transaction covers the
 * release and the new reservation if the database rejects the new range.</p>
 */
@ApplicationScoped
@Transactional
public class TeachingSessionServiceImpl implements TeachingSessionService
{
    private final TeachingSessionRepository repository;
    private final CourseOfferingRepository offerings;
    private final TeachingAssignmentRepository assignments;
    private final StudentGroupLookup groupLookup;
    private final BookingService bookingService;
    private final RoomService roomService;
    private final GroupEnrollmentRepository enrollments;

    @Inject
    public TeachingSessionServiceImpl(TeachingSessionRepository repository,
                                      CourseOfferingRepository offerings,
                                      TeachingAssignmentRepository assignments,
                                      StudentGroupLookup groupLookup,
                                      BookingService bookingService,
                                      RoomService roomService,
                                      GroupEnrollmentRepository enrollments)
    {
        this.repository = repository;
        this.offerings = offerings;
        this.assignments = assignments;
        this.groupLookup = groupLookup;
        this.bookingService = bookingService;
        this.roomService = roomService;
        this.enrollments = enrollments;
    }

    @Override
    public TeachingSession create(CreateTeachingSessionCommand command)
    {
        if (command == null)
        {
            throw new IllegalArgumentException("command is required");
        }
        if (command.courseOfferingId() == null)
        {
            throw new IllegalArgumentException("courseOfferingId is required");
        }
        if (command.roomId() == null)
        {
            throw new IllegalArgumentException("roomId is required");
        }

        CourseOffering offering = offerings.findById(command.courseOfferingId())
                .orElseThrow(() -> new CourseOfferingNotFoundException(
                        command.courseOfferingId()));
        List<TeachingAssignment> teachers = assignedTeachers(offering);
        List<StudentGroup> groups = offeredGroups(offering);

        Room room = roomService.findById(command.roomId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "room not found: " + command.roomId()));

        requireRoomFits(room, groups);

        TeachingSession session = TeachingSession.create(offering.id(), room.id(),
                command.startsAt(), command.endsAt(), command.createdBy(),
                command.patternId());

        requireAvailable(BookingConflictMessage.roomLabel(room.code()),
                BookingConflict.Kind.ROOM, room.id().toString(), room.code(),
                ResourceRef.room(room.id()), session.startsAt(), session.endsAt());
        teachers.forEach(teacher -> requireAvailable(
                BookingConflictMessage.teacherLabel(teacher.teacherPersonId()),
                BookingConflict.Kind.TEACHER,
                String.valueOf(teacher.teacherPersonId()), "",
                ResourceRef.personId(teacher.teacherPersonId()),
                session.startsAt(), session.endsAt()));
        groups.forEach(group -> requireAvailable(
                BookingConflictMessage.studentGroupLabel(group.code()),
                BookingConflict.Kind.STUDENT_GROUP, group.id().toString(), group.name(),
                ResourceRef.studentGroup(group.id()), session.startsAt(), session.endsAt()));

        bookingService.create(new BookingRequest(BookingService.TEACHING_SESSION_OWNER,
                session.id(), session.startsAt(), session.endsAt(),
                resources(room, teachers, groups)));

        return repository.save(session);
    }

    @Override
    public Optional<TeachingSession> createIfAvailable(CreateTeachingSessionCommand command)
    {
        try
        {
            return Optional.of(create(command));
        }
        catch (TeachingSessionConflictException conflict)
        {
            // The conflict is raised before any write, so skipping the
            // occurrence leaves the surrounding transaction healthy.
            return Optional.empty();
        }
    }

    @Override
    public TeachingSession reschedule(RescheduleTeachingSessionCommand command)
    {
        if (command == null)
        {
            throw new IllegalArgumentException("command is required");
        }
        if (command.sessionId() == null)
        {
            throw new IllegalArgumentException("sessionId is required");
        }
        if (command.roomId() == null)
        {
            throw new IllegalArgumentException("roomId is required");
        }

        TeachingSession session = repository.findById(command.sessionId())
                .orElseThrow(() -> new TeachingSessionNotFoundException(
                        command.sessionId()));
        if (session.isCancelled())
        {
            throw new TeachingSessionConflictException(
                    "teaching session is cancelled: " + session.id());
        }

        CourseOffering offering = offerings.findById(session.courseOfferingId())
                .orElseThrow(() -> new CourseOfferingNotFoundException(
                        session.courseOfferingId()));
        List<TeachingAssignment> teachers = assignedTeachers(offering);
        List<StudentGroup> groups = offeredGroups(offering);

        Room room = roomService.findById(command.roomId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "room not found: " + command.roomId()));

        requireRoomFits(room, groups);

        TeachingSession moved = session.movedTo(room.id(), command.startsAt(),
                command.endsAt());

        // Ignore the session's current booking: it is released only after every
        // target resource is known to be free, so a conflict keeps it active.
        requireAvailable(BookingConflictMessage.roomLabel(room.code()),
                BookingConflict.Kind.ROOM, room.id().toString(), room.code(),
                ResourceRef.room(room.id()), moved.startsAt(), moved.endsAt(), session.id());
        teachers.forEach(teacher -> requireAvailable(
                BookingConflictMessage.teacherLabel(teacher.teacherPersonId()),
                BookingConflict.Kind.TEACHER,
                String.valueOf(teacher.teacherPersonId()), "",
                ResourceRef.personId(teacher.teacherPersonId()),
                moved.startsAt(), moved.endsAt(), session.id()));
        groups.forEach(group -> requireAvailable(
                BookingConflictMessage.studentGroupLabel(group.code()),
                BookingConflict.Kind.STUDENT_GROUP, group.id().toString(), group.name(),
                ResourceRef.studentGroup(group.id()), moved.startsAt(), moved.endsAt(),
                session.id()));

        bookingService.findByOwner(BookingService.TEACHING_SESSION_OWNER, session.id()).stream()
                .filter(booking -> booking.status() == BookingStatus.ACTIVE)
                .forEach(booking -> bookingService.cancel(booking.id()));

        bookingService.create(new BookingRequest(BookingService.TEACHING_SESSION_OWNER,
                session.id(), moved.startsAt(), moved.endsAt(),
                resources(room, teachers, groups)));

        return repository.save(moved);
    }

    @Override
    public void cancel(UUID sessionId, String cancelledBy)
    {
        if (cancelledBy == null || cancelledBy.isBlank())
        {
            throw new IllegalArgumentException("cancelledBy is required");
        }
        TeachingSession session = repository.findById(sessionId)
                .orElseThrow(() -> new TeachingSessionNotFoundException(sessionId));
        if (session.isCancelled())
        {
            throw new TeachingSessionConflictException(
                    "teaching session is already cancelled: " + sessionId);
        }

        bookingService.findByOwner(BookingService.TEACHING_SESSION_OWNER, sessionId).stream()
                .filter(booking -> booking.status() == BookingStatus.ACTIVE)
                .forEach(booking -> bookingService.cancel(booking.id()));

        repository.save(session.cancelled(cancelledBy,
                OffsetDateTime.now(ZoneOffset.UTC)));
    }

    @Override
    public Optional<TeachingSession> findById(UUID id)
    {
        return repository.findById(id);
    }

    @Override
    public List<TeachingSession> findByOffering(UUID courseOfferingId)
    {
        return repository.findByOffering(courseOfferingId);
    }

    @Override
    public List<TeachingSession> findByDay(LocalDate day)
    {
        return repository.findByDay(day);
    }

    @Override
    public List<TeachingSession> findByPattern(UUID patternId)
    {
        return repository.findByPattern(patternId);
    }

    private List<TeachingAssignment> assignedTeachers(CourseOffering offering)
    {
        List<TeachingAssignment> teachers = assignments.findByOffering(offering.id());
        if (teachers.isEmpty())
        {
            throw new TeachingSessionConflictException("course offering " + offering.id()
                    + " has no assigned teacher, so it cannot be scheduled");
        }
        return teachers;
    }

    private List<StudentGroup> offeredGroups(CourseOffering offering)
    {
        return offering.groupIds().stream()
                .map(groupId -> groupLookup.findById(groupId)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "student group not found: " + groupId)))
                .toList();
    }

    private List<ResourceRef> resources(Room room, List<TeachingAssignment> teachers,
                                        List<StudentGroup> groups)
    {
        List<ResourceRef> resources = new ArrayList<>();
        resources.add(ResourceRef.room(room.id()));
        teachers.forEach(teacher -> resources.add(
                ResourceRef.personId(teacher.teacherPersonId())));
        groups.forEach(group -> resources.add(ResourceRef.studentGroup(group.id())));
        return resources;
    }

    /**
     * Rejects a resource that an active booking already holds for an
     * overlapping half-open range. The shared {@link BookingConflictMessage}
     * names the resource, so the caller learns which room, teacher or group
     * is busy with the same wording the exam sessions use.
     */
    /**
     * @brief Refuses a room that cannot seat every student of the offered classes.
     *
     * <p>The booking service checks capacity only when the caller states it, and the
     * booking request carries none, so the session checks it here. A student in two
     * classes of the same offering counts once. A class with nobody enrolled fits any
     * room.</p>
     */
    private void requireRoomFits(Room room, List<StudentGroup> groups)
    {
        Set<Long> students = new HashSet<>();
        for (StudentGroup group : groups)
        {
            enrollments.findByGroupAndPeriod(group.id(), group.academicPeriodId())
                    .forEach(enrollment -> students.add(enrollment.studentId()));
        }
        if (students.size() > room.capacity())
        {
            throw new RoomCapacityExceededException(room.code(), room.capacity(),
                    students.size());
        }
    }

    private void requireAvailable(String label, BookingConflict.Kind kind,
                                  String resourceId, String name,
                                  ResourceRef resource,
                                  OffsetDateTime startsAt, OffsetDateTime endsAt)
    {
        requireAvailable(label, kind, resourceId, name, resource, startsAt, endsAt, null);
    }

    /**
     * @param ignoredSessionId session whose own booking is being moved, or null
     *                         when no booking should be ignored
     */
    private void requireAvailable(String label, BookingConflict.Kind kind,
                                  String resourceId, String name,
                                  ResourceRef resource,
                                  OffsetDateTime startsAt, OffsetDateTime endsAt,
                                  UUID ignoredSessionId)
    {
        Booking conflict = findConflict(resource, startsAt, endsAt, ignoredSessionId);
        if (conflict != null)
        {
            throw new TeachingSessionConflictException(BookingConflictMessage.describe(
                    label, conflict.startsAt(), conflict.endsAt(), conflict.ownerType()),
                    new BookingConflict(kind, resourceId, name,
                            conflict.startsAt(), conflict.endsAt(), conflict.ownerType()));
        }
    }

    private Booking findConflict(ResourceRef resource, OffsetDateTime startsAt,
                                 OffsetDateTime endsAt, UUID ignoredSessionId)
    {
        return bookingService.findAll().stream()
                .filter(booking -> booking.status() == BookingStatus.ACTIVE)
                .filter(booking -> ignoredSessionId == null
                        || !BookingService.TEACHING_SESSION_OWNER.equals(booking.ownerType())
                        || !ignoredSessionId.equals(booking.ownerId()))
                .filter(booking -> bookingService.findSlotsByBookingId(booking.id()).stream()
                        .anyMatch(slot -> slot.status() == BookingStatus.ACTIVE
                                && slot.resourceType().equals(resource.typeName())
                                && slot.resourceId().equals(resource.id())
                                && slot.startsAt().isBefore(endsAt)
                                && slot.endsAt().isAfter(startsAt)))
                .findFirst()
                .orElse(null);
    }
}
