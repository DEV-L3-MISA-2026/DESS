package com.dess.assessment.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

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
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.domain.ExamSessionConflictException;
import com.dess.assessment.infrastructure.persistence.JpaExamSessionRepository;
import com.dess.assessment.infrastructure.persistence.JpaSeatAssignmentRepository;
import com.dess.people.application.impl.PeopleServiceImpl;
import com.dess.people.infrastructure.persistence.JpaPersonRepository;
import com.dess.people.infrastructure.persistence.JpaStudentRepository;
import com.dess.people.infrastructure.persistence.JpaTeacherRepository;
import com.dess.scheduling.application.RoomCapacityExceededException;
import com.dess.scheduling.application.impl.BookingServiceImpl;
import com.dess.scheduling.application.impl.RoomServiceImpl;
import com.dess.scheduling.domain.Room;
import com.dess.scheduling.infrastructure.persistence.JpaBookingRepository;
import com.dess.scheduling.infrastructure.persistence.JpaBookingSlotRepository;
import com.dess.scheduling.infrastructure.persistence.JpaRoomRepository;

/**
 * Integration tests of exam session creation against a real PostgreSQL.
 *
 * <p>Two exams racing for shared-room capacity must leave exactly one session row and
 * one booking: the loser is refused either by the service conflict check
 * or by the database exclusion constraint on booking slots (ADR-003).
 * The race is repeated several rounds so a flaky interleaving cannot
 * hide behind a single lucky run.</p>
 */
@Tag("container")
@Testcontainers(disabledWithoutDocker = true)
class ExamSessionConcurrencyTest
{
    private static final OffsetDateTime START = OffsetDateTime.parse("2026-11-25T09:00:00+03:00");
    private static final OffsetDateTime END = OffsetDateTime.parse("2026-11-25T11:00:00+03:00");
    private static final int ROUNDS = 5;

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
    void twoExamsCannotExceedSharedRoomCapacityAtTheSameTime() throws Exception
    {
        for (int round = 0; round < ROUNDS; round++)
        {
            UUID roomId = createRoom(30);
            OffsetDateTime start = START.plusDays(round);
            OffsetDateTime end = END.plusDays(round);
            int attempts = 2;
            ExecutorService pool = Executors.newFixedThreadPool(attempts);
            CountDownLatch ready = new CountDownLatch(attempts);
            CountDownLatch go = new CountDownLatch(1);
            AtomicInteger successes = new AtomicInteger();

            try
            {
                Future<?>[] futures = new Future<?>[attempts];
                for (int i = 0; i < attempts; i++)
                {
                    futures[i] = pool.submit(() ->
                    {
                        ready.countDown();
                        go.await(10, TimeUnit.SECONDS);
                        try
                        {
                            inTransaction(service ->
                            {
                                java.util.List<Long> candidates = new java.util.ArrayList<>();
                                for (int candidate = 0; candidate < 20; candidate++)
                                {
                                    candidates.add(100000L + candidate + (long) (Math.random() * 1000000));
                                }
                                service.createWithCandidates(UUID.randomUUID(), roomId, start, end,
                                        candidates, java.util.List.of(), "admin", null);
                                return null;
                            });
                            successes.incrementAndGet();
                        }
                        catch (Exception refused)
                        {
                            // The loser is refused, either by the service
                            // check or by the database constraint. Both are
                            // acceptable.
                        }
                        return null;
                    });
                }
                assertTrue(ready.await(30, TimeUnit.SECONDS));
                go.countDown();
                for (Future<?> future : futures)
                {
                    future.get(60, TimeUnit.SECONDS);
                }
            }
            finally
            {
                pool.shutdownNow();
            }

            assertEquals(1, successes.get(), "round " + round + ": exactly one exam wins");
            assertEquals(1, countRows("exam_session"),
                    "round " + round + ": one session row survives");
            assertEquals(1, countRows("booking"),
                    "round " + round + ": one booking survives");
            assertEquals(1, countRows("booking_slot"),
                    "round " + round + ": one slot survives");

            try (Connection connection = jdbc(); Statement statement = connection.createStatement())
            {
                statement.execute("TRUNCATE exam_session, exam_session_candidate, "
                        + "exam_session_invigilator, booking_slot, booking, room CASCADE");
            }
        }
    }

    /**
     * QUA-4: a normal session and its retake, booked at the same moment for one room at
     * overlapping times, cannot both succeed when together they exceed the room
     * capacity. Exam sessions may share a room while the combined candidate count
     * fits; here the room holds one candidate and each session brings one. The
     * retake goes through the same booking contract as a normal session (SCH-2),
     * so the same guards must stop it.
     */
    @Test
    void normalSessionAndOverlappingRetakeCannotBothBookOneRoom() throws Exception
    {
        for (int round = 0; round < ROUNDS; round++)
        {
            Assessment normal = normalAssessment();
            Assessment retake = retakeOf(normal);
            UUID roomId = createRoom(1);
            OffsetDateTime start = START.plusDays(round);
            OffsetDateTime end = END.plusDays(round);

            List<Throwable> refusals = race(
                    () -> createSessionWithCandidate(normal.id(), roomId, start, end, 910001L),
                    () -> createSessionWithCandidate(retake.id(), roomId, start.plusHours(1),
                            end.plusHours(1), 910002L));

            long accepted = refusals.stream().filter(refusal -> refusal == null).count();
            assertEquals(1, accepted, "round " + round + ": exactly one session wins");
            Throwable refusal = refusals.stream().filter(r -> r != null).findFirst().orElseThrow();
            assertTrue(isCleanRefusal(refusal),
                    "round " + round + ": the loser is refused by the conflict check or the "
                            + "overlap constraint, not by another error: " + refusal);
            assertEquals(1, countRows("exam_session"),
                    "round " + round + ": one session row survives");
            assertEquals(1, countRows("booking"), "round " + round + ": one booking survives");
            assertEquals(1, countRows("booking_slot"), "round " + round + ": one slot survives");

            truncate();
        }
    }

    /** QUA-4, success case: a retake at another time in the same room is booked as well. */
    @Test
    void normalSessionAndRetakeAtSeparateTimesAreBothBooked() throws Exception
    {
        Assessment normal = normalAssessment();
        Assessment retake = retakeOf(normal);
        UUID roomId = createRoom(30);

        List<Throwable> refusals = race(
                () -> createSession(normal.id(), roomId, START, END),
                () -> createSession(retake.id(), roomId, START.plusDays(14), END.plusDays(14)));

        assertEquals(Arrays.asList(null, null), refusals, "both sessions are accepted");
        assertEquals(2, countRows("exam_session"));
        assertEquals(2, countRows("booking"));
        assertEquals(2, countRows("booking_slot"));
    }

    private static Assessment normalAssessment()
    {
        return Assessment.create(UUID.randomUUID(), "Algorithmique", AssessmentType.EXAM,
                new BigDecimal("20"), 120);
    }

    /**
     * The exam_session table holds the assessment id without a foreign key, so the retake is
     * built in memory. EXM-1 tests the rule that a retake needs a normal session first.
     */
    private static Assessment retakeOf(Assessment normal)
    {
        return Assessment.createRetake(normal, "Rattrapage - Algorithmique", AssessmentType.EXAM,
                new BigDecimal("20"), 120);
    }

    private Void createSession(UUID assessmentId, UUID roomId, OffsetDateTime start,
                               OffsetDateTime end) throws Exception
    {
        return inTransaction(service ->
        {
            service.create(assessmentId, roomId, start, end, "admin");
            return null;
        });
    }

    private Void createSessionWithCandidate(UUID assessmentId, UUID roomId,
                                            OffsetDateTime start, OffsetDateTime end,
                                            long candidateId) throws Exception
    {
        return inTransaction(service ->
        {
            service.createWithCandidates(assessmentId, roomId, start, end,
                    List.of(candidateId), List.of(), "admin", null);
            return null;
        });
    }

    /**
     * @brief Starts every attempt at the same moment, each in its own thread and transaction.
     * @param attempts the competing calls
     * @return one entry per attempt, in order: null when it succeeded, otherwise its failure
     */
    private static List<Throwable> race(Callable<?>... attempts) throws Exception
    {
        ExecutorService pool = Executors.newFixedThreadPool(attempts.length);
        CountDownLatch ready = new CountDownLatch(attempts.length);
        CountDownLatch go = new CountDownLatch(1);
        try
        {
            List<Future<Throwable>> futures = new ArrayList<>();
            for (Callable<?> attempt : attempts)
            {
                futures.add(pool.submit(() ->
                {
                    ready.countDown();
                    go.await(10, TimeUnit.SECONDS);
                    try
                    {
                        attempt.call();
                        return null;
                    }
                    catch (Exception refused)
                    {
                        return refused;
                    }
                }));
            }
            assertTrue(ready.await(30, TimeUnit.SECONDS));
            go.countDown();
            List<Throwable> outcomes = new ArrayList<>();
            for (Future<Throwable> future : futures)
            {
                outcomes.add(future.get(60, TimeUnit.SECONDS));
            }
            return outcomes;
        }
        finally
        {
            pool.shutdownNow();
        }
    }

    /**
     * A clean refusal is the service conflict check, or PostgreSQL's overlap exclusion
     * constraint (SQLSTATE 23P01) when both transactions passed the check at the same time.
     */
    private static boolean isCleanRefusal(Throwable refusal)
    {
        for (Throwable cause = refusal; cause != null; cause = cause.getCause())
        {
            if (cause instanceof ExamSessionConflictException
                    || cause instanceof RoomCapacityExceededException)
            {
                return true;
            }
            if (cause instanceof SQLException sql && "23P01".equals(sql.getSQLState()))
            {
                return true;
            }
        }
        return false;
    }

    private static void truncate() throws Exception
    {
        try (Connection connection = jdbc(); Statement statement = connection.createStatement())
        {
            statement.execute("TRUNCATE exam_session, exam_session_candidate, "
                    + "exam_session_invigilator, booking_slot, booking, room CASCADE");
        }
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
            ExamSessionServiceImpl service = new ExamSessionServiceImpl(
                    new JpaExamSessionRepository(em),
                    new BookingServiceImpl(
                            new JpaBookingRepository(em),
                            new JpaBookingSlotRepository(em),
                            new JpaRoomRepository(em)),
                    new RoomServiceImpl(new JpaRoomRepository(em)),
                    new PeopleServiceImpl(
                            new JpaPersonRepository(em),
                            new JpaStudentRepository(em),
                            new JpaTeacherRepository(em)),
                    new JpaSeatAssignmentRepository(em));
            T result = call.run(service);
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

    private interface ServiceCall<T>
    {
        T run(ExamSessionServiceImpl service) throws Exception;
    }
}
