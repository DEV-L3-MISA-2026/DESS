package com.dess.academic.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.dess.academic.application.CreateCourseCommand;
import com.dess.academic.application.CreateCourseOfferingCommand;
import com.dess.academic.application.CreatePeriodCommand;
import com.dess.academic.application.CreateTeachingSessionCommand;
import com.dess.academic.application.CourseOfferingService;
import com.dess.academic.application.CourseService;
import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.TeachingAssignmentService;
import com.dess.academic.application.TeachingSessionService;
import com.dess.academic.application.impl.CourseOfferingServiceImpl;
import com.dess.academic.application.impl.GroupEnrollmentServiceImpl;
import com.dess.academic.application.impl.TeachingAssignmentServiceImpl;
import com.dess.academic.application.impl.TeachingSessionServiceImpl;
import com.dess.academic.application.impl.CourseServiceImpl;
import com.dess.academic.application.impl.PeriodServiceImpl;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.domain.TeachingSession;
import com.dess.academic.exception.TeachingSessionConflictException;
import com.dess.people.application.CreateStudentCommand;
import com.dess.people.application.CreateTeacherCommand;
import com.dess.people.application.PeopleService;
import com.dess.people.application.impl.PeopleServiceImpl;
import com.dess.people.domain.StudentProfile;
import com.dess.people.domain.TeacherProfile;
import com.dess.people.infrastructure.JpaPersonRepository;
import com.dess.people.infrastructure.JpaStudentRepository;
import com.dess.people.infrastructure.JpaTeacherRepository;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.application.impl.BookingServiceImpl;
import com.dess.scheduling.application.impl.RoomServiceImpl;
import com.dess.scheduling.domain.Booking;
import com.dess.scheduling.domain.BookingSlot;
import com.dess.scheduling.domain.ResourceRef;
import com.dess.scheduling.domain.Room;
import com.dess.scheduling.infrastructure.persistence.JpaBookingRepository;
import com.dess.scheduling.infrastructure.persistence.JpaBookingSlotRepository;
import com.dess.scheduling.infrastructure.persistence.JpaRoomRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

/**
 * The teaching path end to end: people, period, group, enrollment, course,
 * offering, teacher, session and the real booking service on PostgreSQL.
 */
@Testcontainers(disabledWithoutDocker = true)
class TeachingPathIntegrationTest
{
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("dess_test")
            .withUsername("dess")
            .withPassword("dess");

    private static EntityManagerFactory entityManagerFactory;

    private EntityManager entityManager;
    private PeriodService periods;
    private CourseService courses;
    private PeopleService people;
    private StudentGroupRepository studentGroups;
    private GroupEnrollmentService enrollments;
    private CourseOfferingService offerings;
    private TeachingAssignmentService assignments;
    private TeachingSessionService sessions;
    private BookingService bookings;
    private RoomService rooms;

    @BeforeAll
    static void migrateAndStartJpa()
    {
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(),
                        POSTGRES.getPassword())
                .locations("filesystem:../db-migration/src/main/resources/db/migration")
                .cleanDisabled(true)
                .load()
                .migrate();

        Map<String, Object> properties = new HashMap<>();
        properties.put("jakarta.persistence.jdbc.url", POSTGRES.getJdbcUrl());
        properties.put("jakarta.persistence.jdbc.user", POSTGRES.getUsername());
        properties.put("jakarta.persistence.jdbc.password", POSTGRES.getPassword());
        properties.put("jakarta.persistence.jdbc.driver", "org.postgresql.Driver");
        entityManagerFactory = Persistence.createEntityManagerFactory(
                "teachingPathIntegrationTestPU", properties);
    }

    @AfterAll
    static void closeJpa()
    {
        if (entityManagerFactory != null)
        {
            entityManagerFactory.close();
        }
    }

    @BeforeEach
    void open()
    {
        entityManager = entityManagerFactory.createEntityManager();
        entityManager.getTransaction().begin();

        JpaPersonRepository personRepository = new JpaPersonRepository(entityManager);
        JpaStudentRepository studentRepository = new JpaStudentRepository(entityManager);
        JpaTeacherRepository teacherRepository = new JpaTeacherRepository(entityManager);
        JpaPeriodRepository periodRepository = new JpaPeriodRepository(entityManager);
        JpaCourseRepository courseRepository = new JpaCourseRepository(entityManager);
        JpaRoomRepository roomRepository = new JpaRoomRepository(entityManager);
        JpaBookingRepository bookingRepository = new JpaBookingRepository(entityManager);
        JpaBookingSlotRepository slotRepository = new JpaBookingSlotRepository(entityManager);
        JpaCourseOfferingRepository offeringRepository =
                new JpaCourseOfferingRepository(entityManager);
        JpaTeachingAssignmentRepository assignmentRepository =
                new JpaTeachingAssignmentRepository(entityManager);

        people = new PeopleServiceImpl(personRepository, studentRepository, teacherRepository);
        periods = new PeriodServiceImpl(periodRepository);
        courses = new CourseServiceImpl(courseRepository);
        studentGroups = new StudentGroupRepository(entityManager);
        enrollments = new GroupEnrollmentServiceImpl(
                new GroupEnrollmentRepository(entityManager));
        bookings = new BookingServiceImpl(bookingRepository, slotRepository, roomRepository);
        rooms = new RoomServiceImpl(roomRepository);

        offerings = new CourseOfferingServiceImpl(
                offeringRepository, courseRepository, periodRepository, studentGroups);
        assignments = new TeachingAssignmentServiceImpl(
                assignmentRepository, offeringRepository, people);
        sessions = new TeachingSessionServiceImpl(
                new JpaTeachingSessionRepository(entityManager), offeringRepository,
                assignmentRepository, studentGroups, bookings, rooms);
    }

    @AfterEach
    void close()
    {
        if (entityManager.getTransaction().isActive())
        {
            entityManager.getTransaction().rollback();
        }
        entityManager.close();
    }

    @Test
    void schedulesTheWholeTeachingPathAndRejectsAnOverlap()
    {
        TeacherProfile teacher = people.createTeacher(new CreateTeacherCommand(
                "teacher@example.com", "Doe", "Jane", "Professor"));
        StudentProfile first = people.createStudent(new CreateStudentCommand(
                "student1@example.com", "Rakoto", "Aina", "REG-2026-001"));
        StudentProfile second = people.createStudent(new CreateStudentCommand(
                "student2@example.com", "Rabe", "Tiana", "REG-2026-002"));

        AcademicPeriod period = periods.create(new CreatePeriodCommand("2026-2027", 1));
        Course course = courses.create(new CreateCourseCommand("CS101",
                "Computer Science"));
        StudentGroup group = studentGroups.save(new StudentGroup("G1", "Group G1",
                "unit-1", period.id()));

        UUID periodResourceId = UUID.nameUUIDFromBytes(
                ("period:" + period.id()).getBytes(StandardCharsets.UTF_8));
        enrollments.enroll(studentResourceId(first.personId()), group.id(), periodResourceId);
        enrollments.enroll(studentResourceId(second.personId()), group.id(), periodResourceId);

        CourseOffering offering = offerings.create(new CreateCourseOfferingCommand(
                course.id(), period.id(), List.of(group.id())));
        assignments.assign(offering.id(), teacher.personId());
        Room room = rooms.create("B202", "Room B202", 40);

        OffsetDateTime startsAt = OffsetDateTime.parse("2026-11-23T09:00:00Z");
        OffsetDateTime endsAt = OffsetDateTime.parse("2026-11-23T10:00:00Z");
        TeachingSession session = sessions.create(new CreateTeachingSessionCommand(
                offering.id(), room.id(), startsAt, endsAt, "integration@example.com"));
        entityManager.flush();

        List<Booking> owned = bookings.findByOwner(
                BookingService.TEACHING_SESSION_OWNER, session.id());
        assertEquals(1, owned.size());
        List<BookingSlot> slots = bookings.findSlotsByBookingId(owned.get(0).id());
        assertEquals(3, slots.size());
        assertTrue(hasSlot(slots, "ROOM", room.id()));
        assertTrue(hasSlot(slots, "PERSON", ResourceRef.personId(teacher.personId()).id()));
        assertTrue(hasSlot(slots, "STUDENT_GROUP", group.id()));
        assertEquals(List.of(session.id()),
                sessions.findByDay(LocalDate.of(2026, 11, 23)).stream()
                        .map(TeachingSession::id).toList());

        TeachingSessionConflictException error = assertThrows(
                TeachingSessionConflictException.class,
                () -> sessions.create(new CreateTeachingSessionCommand(offering.id(),
                        room.id(), startsAt.plusMinutes(30), endsAt.plusMinutes(30),
                        "integration@example.com")));

        assertTrue(error.getMessage().contains("room B202 is already booked"));
        assertTrue(error.getMessage().contains("by SESSION"));
    }

    private static UUID studentResourceId(long personId)
    {
        return ResourceRef.personId(personId).id();
    }

    private static boolean hasSlot(List<BookingSlot> slots, String type, UUID resourceId)
    {
        return slots.stream().anyMatch(slot -> slot.resourceType().equals(type)
                && slot.resourceId().equals(resourceId));
    }
}
