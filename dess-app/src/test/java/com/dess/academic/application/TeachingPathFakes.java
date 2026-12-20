package com.dess.academic.application;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.dess.academic.application.spi.CourseOfferingRepository;
import com.dess.academic.application.spi.GroupEnrollmentRepository;
import com.dess.academic.application.spi.PeriodRepository;
import com.dess.academic.application.spi.StudentGroupLookup;
import com.dess.academic.application.spi.TeachingAssignmentRepository;
import com.dess.academic.application.spi.TeachingPatternRepository;
import com.dess.academic.application.spi.TeachingSessionRepository;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.GroupEnrollment;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.domain.TeachingAssignment;
import com.dess.academic.domain.TeachingPattern;
import com.dess.academic.domain.TeachingSession;
import com.dess.academic.infrastructure.CourseRepository;
import com.dess.people.application.PeopleService;
import com.dess.people.application.CreateStudentCommand;
import com.dess.people.application.CreateTeacherCommand;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.people.domain.TeacherProfile;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.application.RoomAvailability;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Booking;
import com.dess.scheduling.domain.BookingSlot;
import com.dess.scheduling.domain.BookingStatus;
import com.dess.scheduling.domain.Room;

/** In-memory collaborators shared by the teaching path service tests. */
final class TeachingPathFakes
{
    private TeachingPathFakes()
    {
    }

    static final class InMemoryCourseRepository implements CourseRepository
    {
        private final Map<UUID, Course> values = new LinkedHashMap<>();

        @Override
        public Course save(Course course)
        {
            values.put(course.id(), course);
            return course;
        }

        @Override
        public Optional<Course> findById(UUID id)
        {
            return Optional.ofNullable(values.get(id));
        }

        @Override
        public Optional<Course> findByCode(String code)
        {
            return values.values().stream()
                    .filter(course -> course.code().equals(code))
                    .findFirst();
        }

        @Override
        public boolean existsByCode(String code)
        {
            return findByCode(code).isPresent();
        }

        @Override
        public List<Course> findAll()
        {
            return List.copyOf(values.values());
        }
    }

    static final class InMemoryPeriodRepository implements PeriodRepository
    {
        private final Map<Long, AcademicPeriod> values = new LinkedHashMap<>();

        void add(AcademicPeriod period)
        {
            values.put(period.id(), period);
        }

        @Override
        public AcademicPeriod create(CreatePeriodCommand command)
        {
            throw new UnsupportedOperationException("not used by the teaching path tests");
        }

        @Override
        public Optional<AcademicPeriod> findById(long id)
        {
            return Optional.ofNullable(values.get(id));
        }

        @Override
        public List<AcademicPeriod> findAll()
        {
            return List.copyOf(values.values());
        }
    }

    static final class InMemoryStudentGroupLookup implements StudentGroupLookup
    {
        private final Map<UUID, StudentGroup> values = new LinkedHashMap<>();

        void add(StudentGroup group)
        {
            values.put(group.id(), group);
        }

        @Override
        public Optional<StudentGroup> findById(UUID id)
        {
            return Optional.ofNullable(values.get(id));
        }

        @Override
        public boolean hasChildren(UUID id)
        {
            return values.values().stream().anyMatch(group -> id.equals(group.parentId()));
        }
    }

    static final class InMemoryCourseOfferingRepository implements CourseOfferingRepository
    {
        private final Map<UUID, CourseOffering> values = new LinkedHashMap<>();

        @Override
        public CourseOffering save(CourseOffering offering)
        {
            values.put(offering.id(), offering);
            return offering;
        }

        @Override
        public Optional<CourseOffering> findById(UUID id)
        {
            return Optional.ofNullable(values.get(id));
        }

        @Override
        public List<CourseOffering> findByPeriod(long academicPeriodId)
        {
            return values.values().stream()
                    .filter(offering -> offering.academicPeriodId() == academicPeriodId)
                    .sorted(Comparator.comparing(CourseOffering::createdAt))
                    .toList();
        }

        @Override
        public List<CourseOffering> findByCourse(UUID courseId)
        {
            return values.values().stream()
                    .filter(offering -> offering.courseId().equals(courseId))
                    .sorted(Comparator.comparing(CourseOffering::createdAt))
                    .toList();
        }
    }

    static final class InMemoryTeachingPatternRepository
            implements TeachingPatternRepository
    {
        private final Map<UUID, TeachingPattern> values = new LinkedHashMap<>();

        @Override
        public TeachingPattern save(TeachingPattern pattern)
        {
            values.put(pattern.id(), pattern);
            return pattern;
        }

        @Override
        public Optional<TeachingPattern> findById(UUID id)
        {
            return Optional.ofNullable(values.get(id));
        }

        @Override
        public List<TeachingPattern> findByOffering(UUID courseOfferingId)
        {
            return values.values().stream()
                    .filter(pattern -> pattern.courseOfferingId().equals(courseOfferingId))
                    .sorted(Comparator.comparing(TeachingPattern::createdAt)
                            .thenComparing(TeachingPattern::id))
                    .toList();
        }

        @Override
        public List<TeachingPattern> findAll()
        {
            return values.values().stream()
                    .sorted(Comparator.comparing(TeachingPattern::createdAt)
                            .thenComparing(TeachingPattern::id))
                    .toList();
        }

        @Override
        public void delete(UUID id)
        {
            values.remove(id);
        }
    }

    static final class InMemoryTeachingAssignmentRepository
            implements TeachingAssignmentRepository
    {
        private final Map<UUID, TeachingAssignment> values = new LinkedHashMap<>();

        @Override
        public TeachingAssignment save(TeachingAssignment assignment)
        {
            values.put(assignment.id(), assignment);
            return assignment;
        }

        @Override
        public Optional<TeachingAssignment> findByOfferingAndTeacher(UUID courseOfferingId,
                                                                     long teacherPersonId)
        {
            return values.values().stream()
                    .filter(assignment -> assignment.courseOfferingId()
                            .equals(courseOfferingId))
                    .filter(assignment -> assignment.teacherPersonId() == teacherPersonId)
                    .findFirst();
        }

        @Override
        public List<TeachingAssignment> findByOffering(UUID courseOfferingId)
        {
            return values.values().stream()
                    .filter(assignment -> assignment.courseOfferingId().equals(courseOfferingId))
                    .sorted(Comparator.comparing(TeachingAssignment::assignedAt)
                            .thenComparing(TeachingAssignment::id))
                    .toList();
        }

        @Override
        public void delete(TeachingAssignment assignment)
        {
            values.remove(assignment.id());
        }
    }

    static final class InMemoryTeachingSessionRepository implements TeachingSessionRepository
    {
        private final Map<UUID, TeachingSession> values = new LinkedHashMap<>();

        @Override
        public TeachingSession save(TeachingSession session)
        {
            values.put(session.id(), session);
            return session;
        }

        @Override
        public Optional<TeachingSession> findById(UUID id)
        {
            return Optional.ofNullable(values.get(id));
        }

        @Override
        public List<TeachingSession> findByOffering(UUID courseOfferingId)
        {
            return values.values().stream()
                    .filter(session -> session.courseOfferingId().equals(courseOfferingId))
                    .sorted(Comparator.comparing(TeachingSession::startsAt))
                    .toList();
        }

        @Override
        public List<TeachingSession> findByDay(LocalDate day)
        {
            return values.values().stream()
                    .filter(session -> session.startsAt().toLocalDate().equals(day))
                    .sorted(Comparator.comparing(TeachingSession::startsAt))
                    .toList();
        }

        @Override
        public List<TeachingSession> findByPattern(UUID patternId)
        {
            return values.values().stream()
                    .filter(session -> patternId.equals(session.patternId()))
                    .sorted(Comparator.comparing(TeachingSession::startsAt))
                    .toList();
        }

        @Override
        public List<TeachingSession> findAll()
        {
            return values.values().stream()
                    .sorted(Comparator.comparing(TeachingSession::startsAt).reversed())
                    .toList();
        }
    }

    static final class InMemoryGroupEnrollmentRepository
            implements GroupEnrollmentRepository
    {
        private final Map<UUID, GroupEnrollment> values = new LinkedHashMap<>();
        private RuntimeException saveFailure;

        void failSaveWith(RuntimeException failure)
        {
            this.saveFailure = failure;
        }

        @Override
        public GroupEnrollment save(GroupEnrollment enrollment)
        {
            if (saveFailure != null)
            {
                throw saveFailure;
            }
            values.put(enrollment.id(), enrollment);
            return enrollment;
        }

        @Override
        public Optional<GroupEnrollment> findById(UUID id)
        {
            return Optional.ofNullable(values.get(id));
        }

        @Override
        public boolean exists(long studentId, UUID groupId, long periodId)
        {
            return values.values().stream()
                    .anyMatch(enrollment -> enrollment.studentId() == studentId
                            && enrollment.groupId().equals(groupId)
                            && enrollment.academicPeriodId() == periodId);
        }

        @Override
        public void delete(UUID enrollmentId)
        {
            values.remove(enrollmentId);
        }

        @Override
        public List<GroupEnrollment> findByGroupAndPeriod(UUID groupId, long periodId)
        {
            return values.values().stream()
                    .filter(enrollment -> enrollment.groupId().equals(groupId))
                    .filter(enrollment -> enrollment.academicPeriodId() == periodId)
                    .filter(GroupEnrollment::isCurrent)
                    .sorted(Comparator.comparing(GroupEnrollment::enrolledAt))
                    .toList();
        }

        @Override
        public List<GroupEnrollment> findAllByGroupAndPeriod(UUID groupId, long periodId)
        {
            return values.values().stream()
                    .filter(enrollment -> enrollment.groupId().equals(groupId))
                    .filter(enrollment -> enrollment.academicPeriodId() == periodId)
                    .sorted(Comparator.comparing(GroupEnrollment::enrolledAt))
                    .toList();
        }

        @Override
        public List<GroupEnrollment> findCurrentByStudent(long studentId)
        {
            return values.values().stream()
                    .filter(enrollment -> enrollment.studentId() == studentId)
                    .filter(GroupEnrollment::isCurrent)
                    .sorted(Comparator.comparing(GroupEnrollment::enrolledAt))
                    .toList();
        }

        @Override
        public boolean isDuplicateConstraintViolation(RuntimeException exception)
        {
            return exception.getMessage() != null
                    && exception.getMessage().contains("uq_group_enrollment");
        }
    }

    static final class FakeTeachingPeopleService implements PeopleService
    {
        private final Set<Long> people;
        private final Set<Long> teachers;
        private final Set<Long> students;

        FakeTeachingPeopleService(Set<Long> people, Set<Long> teachers)
        {
            this(people, teachers, Set.of());
        }

        FakeTeachingPeopleService(Set<Long> people, Set<Long> teachers, Set<Long> students)
        {
            this.people = Set.copyOf(people);
            this.teachers = Set.copyOf(teachers);
            this.students = Set.copyOf(students);
        }

        @Override
        public Optional<Person> findById(long id)
        {
            if (!people.contains(id))
            {
                return Optional.empty();
            }
            return Optional.of(new Person(id, "person" + id + "@example.com",
                    "Last" + id, "First" + id, true));
        }

        @Override
        public boolean teacherExists(long id)
        {
            return teachers.contains(id);
        }

        @Override
        public StudentProfile createStudent(CreateStudentCommand command)
        {
            throw new UnsupportedOperationException();
        }

        @Override
        public TeacherProfile createTeacher(CreateTeacherCommand command)
        {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<Person> findByEmail(String email)
        {
            return Optional.empty();
        }

        @Override
        public List<StudentProfile> listStudents()
        {
            return List.of();
        }

        @Override
        public boolean studentExists(long id)
        {
            return students.contains(id);
        }
    }

    static final class FakeTeachingRoomService implements RoomService
    {
        private final Map<UUID, Room> rooms = new LinkedHashMap<>();

        Room add(Room room)
        {
            rooms.put(room.id(), room);
            return room;
        }

        @Override
        public Room create(String code, String name, int capacity)
        {
            return add(Room.create(code, name, capacity));
        }

        @Override
        public Room update(UUID id, String name, int capacity)
        {
            Room current = rooms.get(id);
            Room updated = new Room(id, current.code(), name, capacity);
            rooms.put(id, updated);
            return updated;
        }

        @Override
        public Room deactivate(UUID id)
        {
            Room current = rooms.get(id);
            Room deactivated = current.deactivate();
            rooms.put(id, deactivated);
            return deactivated;
        }

        @Override
        public Room activate(UUID id)
        {
            Room current = rooms.get(id);
            Room activated = current.activate();
            rooms.put(id, activated);
            return activated;
        }

        @Override
        public Optional<Room> findById(UUID id)
        {
            return Optional.ofNullable(rooms.get(id));
        }

        @Override
        public Optional<Room> findByCode(String code)
        {
            return rooms.values().stream()
                    .filter(room -> room.code().equals(code))
                    .findFirst();
        }

        @Override
        public List<Room> findAll()
        {
            return List.copyOf(rooms.values());
        }
    }

    static final class InMemoryTeachingBookingService implements BookingService
    {
        private final Map<UUID, Booking> bookings = new LinkedHashMap<>();
        private final Map<UUID, List<BookingSlot>> slots = new LinkedHashMap<>();

        @Override
        public Booking create(String ownerType, UUID ownerId, OffsetDateTime startsAt,
                              OffsetDateTime endsAt, List<ResourceRequest> resources)
        {
            Booking booking = Booking.create(ownerType, ownerId, startsAt, endsAt);
            List<BookingSlot> created = new ArrayList<>();

            for (ResourceRequest resource : resources)
            {
                if (!isAvailable(resource.resourceType(), resource.resourceId(),
                        startsAt, endsAt))
                {
                    throw new IllegalArgumentException(resource.resourceType()
                            + " is already booked for this time range");
                }
                created.add(BookingSlot.create(booking.id(), resource.resourceType(),
                        resource.resourceId(), startsAt, endsAt));
            }

            bookings.put(booking.id(), booking);
            slots.put(booking.id(), created);
            return booking;
        }

        @Override
        public Booking cancel(UUID bookingId)
        {
            return cancel(bookingId, null);
        }

        @Override
        public Booking cancel(UUID bookingId, String cancelledBy)
        {
            Booking booking = bookings.get(bookingId);
            if (booking == null)
            {
                throw new IllegalArgumentException("booking not found: " + bookingId);
            }
            Booking cancelled = booking.cancel(cancelledBy);
            bookings.put(bookingId, cancelled);
            slots.put(bookingId, slots.getOrDefault(bookingId, List.of()).stream()
                    .map(BookingSlot::cancel).toList());
            return cancelled;
        }

        @Override
        public Optional<Booking> findById(UUID id)
        {
            return Optional.ofNullable(bookings.get(id));
        }

        @Override
        public List<Booking> findAll()
        {
            return List.copyOf(bookings.values());
        }

        @Override
        public List<Booking> findByOwner(String ownerType, UUID ownerId)
        {
            return bookings.values().stream()
                    .filter(booking -> booking.ownerType().equals(ownerType))
                    .filter(booking -> booking.ownerId().equals(ownerId))
                    .toList();
        }

        @Override
        public List<BookingSlot> findSlotsByBookingId(UUID bookingId)
        {
            return slots.getOrDefault(bookingId, List.of());
        }

        @Override
        public boolean isAvailable(String resourceType, UUID resourceId,
                                   OffsetDateTime startsAt, OffsetDateTime endsAt)
        {
            return slots.values().stream().flatMap(List::stream)
                    .filter(slot -> slot.status() == BookingStatus.ACTIVE)
                    .filter(slot -> slot.resourceType().equals(resourceType))
                    .filter(slot -> slot.resourceId().equals(resourceId))
                    .noneMatch(slot -> slot.startsAt().isBefore(endsAt)
                            && slot.endsAt().isAfter(startsAt));
        }

        @Override
        public RoomAvailability findRoomAvailability(UUID roomId, LocalDate day)
        {
            return new RoomAvailability(List.of(), List.of());
        }
    }
}