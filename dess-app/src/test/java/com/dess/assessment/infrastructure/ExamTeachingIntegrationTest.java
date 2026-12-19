package com.dess.assessment.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.dess.PostgresTestImage;
import com.dess.assessment.application.impl.ExamSessionServiceImpl;
import com.dess.assessment.domain.ExamSessionConflictException;
import com.dess.assessment.infrastructure.persistence.JpaExamSessionRepository;
import com.dess.assessment.infrastructure.persistence.JpaSeatAssignmentRepository;
import com.dess.people.application.impl.PeopleServiceImpl;
import com.dess.people.infrastructure.persistence.JpaPersonRepository;
import com.dess.people.infrastructure.persistence.JpaStudentRepository;
import com.dess.people.infrastructure.persistence.JpaTeacherRepository;
import com.dess.scheduling.application.BookingRequest;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.application.impl.BookingServiceImpl;
import com.dess.scheduling.application.impl.RoomServiceImpl;
import com.dess.scheduling.domain.ResourceRef;
import com.dess.scheduling.domain.Room;
import com.dess.scheduling.infrastructure.persistence.JpaBookingRepository;
import com.dess.scheduling.infrastructure.persistence.JpaBookingSlotRepository;
import com.dess.scheduling.infrastructure.persistence.JpaRoomRepository;

/**
 * Integration tests of the exam and teaching workflows against a real
 * PostgreSQL.
 *
 * <p>Both workflows share the booking service and must see each other:
 * a teaching booking blocks an overlapping exam in the same room, and
 * an exam booking blocks an overlapping teaching session. Each failure
 * names the clashing resource.</p>
 */
@Tag("container")
@Testcontainers(disabledWithoutDocker = true)
class ExamTeachingIntegrationTest
{
    private static final OffsetDateTime START = OffsetDateTime.parse("2026-11-25T09:00:00+03:00");
    private static final OffsetDateTime END = OffsetDateTime.parse("2026-11-25T11:00:00+03:00");

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(PostgresTestImage.NAME)
            .withDatabaseName("dess_test")
            .withUsername("dess")
            .withPassword("dess");

    private static EntityManagerFactory entityManagerFactory;

    @BeforeAll
    static void migrateAndStartJpa()
    {
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("filesystem:../db-migration/src/main/resources/db/migration")
                .cleanDisabled(true)
                .load()
                .migrate();

        Map<String, Object> properties = new HashMap<>();
        properties.put("jakarta.persistence.jdbc.url", POSTGRES.getJdbcUrl());
        properties.put("jakarta.persistence.jdbc.user", POSTGRES.getUsername());
        properties.put("jakarta.persistence.jdbc.password", POSTGRES.getPassword());
        properties.put("jakarta.persistence.jdbc.driver", "org.postgresql.Driver");
        entityManagerFactory = Persistence.createEntityManagerFactory("examSessionTestPU", properties);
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
    void cleanTables() throws Exception
    {
        try (Connection connection = jdbc(); Statement statement = connection.createStatement())
        {
            statement.execute("TRUNCATE exam_session, exam_session_candidate, "
                    + "exam_session_invigilator, booking_slot, booking, room CASCADE");
        }
    }

    @Test
    void teachingBookingBlocksOverlappingExam() throws Exception
    {
        UUID roomId = createRoom(30);
        UUID groupId = UUID.randomUUID();

        inTransaction(services ->
        {
            services.booking().create(new BookingRequest(BookingService.TEACHING_SESSION_OWNER,
                    UUID.randomUUID(), START, END,
                    List.of(ResourceRef.room(roomId), ResourceRef.studentGroup(groupId))));
            return null;
        });

        ExamSessionConflictException exception = assertThrows(ExamSessionConflictException.class,
                () -> inTransaction(services ->
                {
                    services.exam().create(UUID.randomUUID(), roomId,
                            START.plusMinutes(30), END.plusMinutes(30), "ci-test");
                    return null;
                }));

        assertTrue(exception.getMessage().contains("room A101 is already booked"),
                "the failure names the room: " + exception.getMessage());
        assertEquals(0, countRows("exam_session"));
        assertEquals(1, countRows("booking"));
    }

    @Test
    void teachingGroupBookingBlocksOverlappingExamBooking() throws Exception
    {
        UUID groupId = UUID.randomUUID();
        UUID examId = UUID.randomUUID();

        inTransaction(services -> services.booking().create(new BookingRequest(
            BookingService.TEACHING_SESSION_OWNER, UUID.randomUUID(), START, END,
            List.of(ResourceRef.studentGroup(groupId)))));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
            () -> inTransaction(services -> services.booking().create(new BookingRequest(
                BookingService.EXAM_SESSION_OWNER, examId,
                START.plusMinutes(30), END.plusMinutes(30),
                List.of(ResourceRef.studentGroup(groupId))))));

        assertEquals("the student group " + groupId + " is already booked for this time range",
                exception.getMessage());
        int rejectedExamBookings = inTransaction(services -> services.booking()
                .findByOwner(BookingService.EXAM_SESSION_OWNER, examId).size());
        assertEquals(0, rejectedExamBookings);

        UUID adjacentExamId = UUID.randomUUID();
        inTransaction(services -> services.booking().create(new BookingRequest(
                BookingService.EXAM_SESSION_OWNER, adjacentExamId, END, END.plusHours(1),
                List.of(ResourceRef.studentGroup(groupId)))));
        int adjacentExamBookings = inTransaction(services -> services.booking()
                .findByOwner(BookingService.EXAM_SESSION_OWNER, adjacentExamId).size());
        assertEquals(1, adjacentExamBookings);
    }

    @Test
    void examGroupBookingBlocksOverlappingTeachingBooking() throws Exception
    {
        UUID groupId = UUID.randomUUID();
        UUID teachingSessionId = UUID.randomUUID();

        inTransaction(services -> services.booking().create(new BookingRequest(
            BookingService.EXAM_SESSION_OWNER, UUID.randomUUID(), START, END,
            List.of(ResourceRef.studentGroup(groupId)))));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
            () -> inTransaction(services -> services.booking().create(new BookingRequest(
                BookingService.TEACHING_SESSION_OWNER, teachingSessionId,
                START.plusMinutes(30), END.plusMinutes(30),
                List.of(ResourceRef.studentGroup(groupId))))));

        assertEquals("the student group " + groupId + " is already booked for this time range",
                exception.getMessage());
        int rejectedTeachingBookings = inTransaction(services -> services.booking()
                .findByOwner(BookingService.TEACHING_SESSION_OWNER, teachingSessionId).size());
        assertEquals(0, rejectedTeachingBookings);
    }

    @Test
    void examBookingBlocksOverlappingTeaching() throws Exception
    {
        UUID roomId = createRoom(30);
        UUID groupId = UUID.randomUUID();

        inTransaction(services ->
        {
            services.exam().create(UUID.randomUUID(), roomId, START, END, "ci-test");
            return null;
        });

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> inTransaction(services ->
                {
                    services.booking().create(new BookingRequest(
                            BookingService.TEACHING_SESSION_OWNER,
                            UUID.randomUUID(), START.plusMinutes(30), END.plusMinutes(30),
                            List.of(ResourceRef.room(roomId),
                                    ResourceRef.studentGroup(groupId))));
                    return null;
                }));

        assertTrue(exception.getMessage().contains("the room " + roomId),
                "the failure names the room: " + exception.getMessage());
        assertEquals(1, countRows("exam_session"));
        assertEquals(1, countRows("booking"));
    }

    private UUID createRoom(int capacity)
    {
        UUID roomId = UUID.randomUUID();
        EntityManager em = entityManagerFactory.createEntityManager();
        try
        {
            em.getTransaction().begin();
            new JpaRoomRepository(em).save(new Room(roomId, "A101", "Salle A101", capacity));
            em.getTransaction().commit();
        }
        finally
        {
            em.close();
        }
        return roomId;
    }

    private <T> T inTransaction(ServiceCall<T> call) throws Exception
    {
        EntityManager em = entityManagerFactory.createEntityManager();
        try
        {
            em.getTransaction().begin();
            BookingService booking = new BookingServiceImpl(
                    new JpaBookingRepository(em),
                    new JpaBookingSlotRepository(em),
                    new JpaRoomRepository(em));
            ExamSessionServiceImpl exam = new ExamSessionServiceImpl(
                    new JpaExamSessionRepository(em), booking,
                    new RoomServiceImpl(new JpaRoomRepository(em)),
                    new PeopleServiceImpl(new JpaPersonRepository(em),
                            new JpaStudentRepository(em), new JpaTeacherRepository(em)),
                        new JpaSeatAssignmentRepository(em));
            T result = call.run(new Services(booking, exam));
            em.getTransaction().commit();
            return result;
        }
        catch (RuntimeException e)
        {
            if (em.getTransaction().isActive())
            {
                em.getTransaction().rollback();
            }
            throw e;
        }
        finally
        {
            em.close();
        }
    }

    private int countRows(String table) throws Exception
    {
        try (Connection connection = jdbc(); Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT count(*) FROM " + table))
        {
            rs.next();
            return rs.getInt(1);
        }
    }

    private static Connection jdbc() throws Exception
    {
        return DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    private record Services(BookingService booking, ExamSessionServiceImpl exam)
    {
    }

    private interface ServiceCall<T>
    {
        T run(Services services) throws Exception;
    }
}
