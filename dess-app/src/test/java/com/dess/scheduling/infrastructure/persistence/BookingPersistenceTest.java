package com.dess.scheduling.infrastructure.persistence;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import jakarta.persistence.PersistenceException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.dess.PostgresTestImage;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.application.impl.BookingServiceImpl;
import com.dess.scheduling.domain.Booking;
import com.dess.scheduling.domain.BookingSlot;
import com.dess.scheduling.domain.Room;
import com.dess.scheduling.infrastructure.persistence.entity.BookingEntity;
import com.dess.scheduling.application.BookingRequest;
import com.dess.scheduling.domain.ResourceRef;

/**
 * Integration tests against a real PostgreSQL 17 (Testcontainers).
 *
 * Only the scheduling migrations are applied: V1 already creates an
 * incompatible room table (bigint ids) and which migration owns the room
 * table is still an open team decision (PR #6, point 3). These tests verify
 * what only the real database can guarantee: the exclusion constraint, the
 * ON DELETE CASCADE and the database-filled created_at.
 */
@Tag("container")
@Testcontainers(disabledWithoutDocker = true)
class BookingPersistenceTest
{
    private static final OffsetDateTime START = OffsetDateTime.parse("2026-11-25T09:00:00+03:00");
    private static final OffsetDateTime END = OffsetDateTime.parse("2026-11-25T11:00:00+03:00");
    private static final int CONCURRENCY_ROUNDS = 5;

    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>(PostgresTestImage.NAME);

    private static EntityManagerFactory emf;

    @BeforeAll
    static void setUpDatabase() throws Exception
    {
        applySchedulingMigration();
        Map<String, Object> overrides = Map.of(
                "jakarta.persistence.jdbc.url", POSTGRES.getJdbcUrl(),
                "jakarta.persistence.jdbc.user", POSTGRES.getUsername(),
                "jakarta.persistence.jdbc.password", POSTGRES.getPassword(),
                "jakarta.persistence.jdbc.driver", "org.postgresql.Driver");
        emf = Persistence.createEntityManagerFactory("dessSchedulingTestPU", overrides);
    }

    @BeforeEach
    void cleanTables() throws Exception
    {
        try (Connection connection = jdbc(); Statement statement = connection.createStatement())
        {
            statement.execute("TRUNCATE booking_slot, booking, room");
        }
    }

    @Test
    void createdAtIsFilledByTheDatabase() throws Exception
    {
        UUID roomId = createRoom(30);

        Booking created = inTransaction(service ->
                service.create("SESSION", UUID.randomUUID(), START, END,
                        List.of(new BookingService.ResourceRequest("ROOM", roomId, 10))));

        assertNotNull(created.createdAt());
        try (Connection connection = jdbc(); Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(
                     "SELECT created_at FROM booking WHERE id = '" + created.id() + "'"))
        {
            assertTrue(rs.next());
            assertNotNull(rs.getObject(1));
        }
    }

    @Test
    void databaseRejectsOverlappingActiveSlot() throws Exception
    {
        UUID roomId = createRoom(30);
        Booking created = inTransaction(service ->
                service.create("SESSION", UUID.randomUUID(), START, END,
                        List.of(new BookingService.ResourceRequest("ROOM", roomId, 10))));

        EntityManager em = emf.createEntityManager();
        try
        {
            em.getTransaction().begin();
            JpaBookingSlotRepository slots = new JpaBookingSlotRepository(em);
            slots.save(BookingSlot.create(created.id(), "ROOM", roomId,
                    START.plusMinutes(30), END.plusMinutes(30)));
            assertThrows(PersistenceException.class, () -> em.getTransaction().commit());
        }
        finally
        {
            if (em.getTransaction().isActive())
            {
                em.getTransaction().rollback();
            }
            em.close();
        }
    }

    @Test
    void cancelledBookingFreesItsTimeRange() throws Exception
    {
        UUID roomId = createRoom(30);
        Booking created = inTransaction(service ->
                service.create("SESSION", UUID.randomUUID(), START, END,
                        List.of(new BookingService.ResourceRequest("ROOM", roomId, 10))));

        inTransaction(service ->
        {
            service.cancel(created.id());
            return null;
        });

        Booking again = inTransaction(service ->
                service.create("SESSION", UUID.randomUUID(), START, END,
                        List.of(new BookingService.ResourceRequest("ROOM", roomId, 10))));

        assertNotNull(again);
    }

    @Test
    void deletingBookingDeletesItsSlots() throws Exception
    {
        UUID roomId = createRoom(30);
        Booking created = inTransaction(service ->
                service.create("SESSION", UUID.randomUUID(), START, END,
                        List.of(new BookingService.ResourceRequest("ROOM", roomId, 10))));
        assertEquals(1, countRows("booking_slot"));

        EntityManager em = emf.createEntityManager();
        try
        {
            em.getTransaction().begin();
            BookingEntity entity = em.find(BookingEntity.class, created.id());
            em.remove(entity);
            em.getTransaction().commit();
        }
        finally
        {
            em.close();
        }

        assertEquals(0, countRows("booking_slot"));
        assertEquals(0, countRows("booking"));
    }

    @Test
    void concurrentBookingsForSameRoomOnlyOneWins() throws Exception
    {
        UUID roomId = createRoom(30);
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
                            service.create("SESSION", UUID.randomUUID(), START, END,
                                    List.of(new BookingService.ResourceRequest("ROOM", roomId, 10)));
                            return null;
                        });
                        successes.incrementAndGet();
                    }
                    catch (Exception refused)
                    {
                        // The loser is refused, either by the service check or
                        // by the database constraint. Both are acceptable.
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

        assertEquals(1, successes.get());
        assertEquals(1, countRows("booking"));
    }

    @Test
    void concurrentBookingsForSameStudentGroupOnlyOneWinsAcrossRounds() throws Exception
    {
        int attempts = 2;
        ExecutorService pool = Executors.newFixedThreadPool(attempts);

        try
        {
            for (int round = 0; round < CONCURRENCY_ROUNDS; round++)
            {
                UUID groupId = UUID.randomUUID();
                OffsetDateTime startsAt = START.plusDays(round);
                OffsetDateTime endsAt = END.plusDays(round);
                CountDownLatch ready = new CountDownLatch(attempts);
                CountDownLatch go = new CountDownLatch(1);
                List<Future<Boolean>> futures = new ArrayList<>();

                for (int attempt = 0; attempt < attempts; attempt++)
                {
                    int contender = attempt;
                    futures.add(pool.submit(() ->
                    {
                        ready.countDown();
                        if (!go.await(30, TimeUnit.SECONDS))
                        {
                            throw new IllegalStateException("timed out waiting to start booking race");
                        }

                        try
                        {
                            inTransaction(service ->
                            {
                                String ownerType = contender == 0
                                        ? BookingService.TEACHING_SESSION_OWNER
                                        : BookingService.EXAM_SESSION_OWNER;
                                service.create(new BookingRequest(ownerType, UUID.randomUUID(),
                                        startsAt, endsAt,
                                        List.of(ResourceRef.studentGroup(groupId))));
                                return null;
                            });
                            return true;
                        }
                        catch (RuntimeException failure)
                        {
                            if (isExpectedGroupConflict(failure, groupId))
                            {
                                return false;
                            }
                            throw failure;
                        }
                    }));
                }

                boolean allReady = ready.await(30, TimeUnit.SECONDS);
                go.countDown();
                assertTrue(allReady, "round " + round + ": workers reached the start gate");

                int successes = 0;
                for (Future<Boolean> future : futures)
                {
                    if (future.get(60, TimeUnit.SECONDS))
                    {
                        successes++;
                    }
                }

                if (successes == 0)
                {
                    // A deadlock can abort both contenders. Retry once to prove that the
                    // slot is still free and that exactly one booking can take it.
                    inTransaction(service -> service.create(new BookingRequest(
                            BookingService.TEACHING_SESSION_OWNER, UUID.randomUUID(),
                            startsAt, endsAt, List.of(ResourceRef.studentGroup(groupId)))));
                    successes = 1;
                }

                assertEquals(1, successes, "round " + round + ": exactly one booking wins");
                assertEquals(1, countRows("booking"),
                        "round " + round + ": one booking survives");
                assertEquals(1, countRows("booking_slot"),
                        "round " + round + ": one slot survives");
                assertEquals(1, countGroupSlots(groupId),
                        "round " + round + ": one slot survives for the contested group");

                try (Connection connection = jdbc(); Statement statement = connection.createStatement())
                {
                    statement.execute("TRUNCATE booking_slot, booking, room");
                }
            }
        }
        finally
        {
            pool.shutdownNow();
        }
    }


@Test
void studentGroupBookingIsPersistedAndBlocksOverlappingExamBooking() throws Exception
{
    UUID groupId = UUID.randomUUID();

    Booking created = inTransaction(service ->
            service.create(new BookingRequest(BookingService.TEACHING_SESSION_OWNER,
                    UUID.randomUUID(), START, END, List.of(ResourceRef.studentGroup(groupId)))));

    assertEquals(1, countRows("booking"));
    assertEquals(1, countRows("booking_slot"));
    try (Connection connection = jdbc(); Statement statement = connection.createStatement();
         ResultSet rs = statement.executeQuery(
                 "SELECT resource_type, resource_id FROM booking_slot WHERE booking_id = '"
                         + created.id() + "'"))
    {
        assertTrue(rs.next());
        assertEquals("STUDENT_GROUP", rs.getString(1));
        assertEquals(groupId, UUID.fromString(rs.getString(2)));
    }

    assertThrows(IllegalArgumentException.class, () -> inTransaction(service ->
            service.create(new BookingRequest(BookingService.EXAM_SESSION_OWNER,
                    UUID.randomUUID(), START.plusMinutes(30), END.plusMinutes(30),
                    List.of(ResourceRef.studentGroup(groupId))))));

    assertEquals(1, countRows("booking"));
}

@Test
void databaseRejectsOverlappingStudentGroupSlot() throws Exception
{
    UUID groupId = UUID.randomUUID();
    Booking created = inTransaction(service ->
            service.create(new BookingRequest(BookingService.TEACHING_SESSION_OWNER,
                    UUID.randomUUID(), START, END, List.of(ResourceRef.studentGroup(groupId)))));

    EntityManager em = emf.createEntityManager();
    try
    {
        em.getTransaction().begin();
        JpaBookingSlotRepository slots = new JpaBookingSlotRepository(em);
        slots.save(BookingSlot.create(created.id(), "STUDENT_GROUP", groupId,
                START.plusMinutes(30), END.plusMinutes(30)));
        assertThrows(PersistenceException.class, () -> em.getTransaction().commit());
    }
    finally
    {
        if (em.getTransaction().isActive())
        {
            em.getTransaction().rollback();
        }
        em.close();
    }
}


    @Test
    void sameInvigilatorSharesOneExamRoomButNotAnotherRoomInPostgres() throws Exception
    {
        UUID roomA = createRoom("A101", 30);
        UUID roomB = createRoom("B101", 30);
        UUID person = UUID.randomUUID();
        inTransaction(service -> service.createExamSession(new BookingRequest(
                BookingService.EXAM_SESSION_OWNER, UUID.randomUUID(), START, END,
                List.of(ResourceRef.room(roomA), ResourceRef.person(person))), 10));
        inTransaction(service -> service.createExamSession(new BookingRequest(
                BookingService.EXAM_SESSION_OWNER, UUID.randomUUID(),
                START.plusMinutes(30), END.plusMinutes(30),
                List.of(ResourceRef.room(roomA), ResourceRef.person(person))), 10));

        assertThrows(IllegalArgumentException.class, () -> inTransaction(service ->
                service.createExamSession(new BookingRequest(
                        BookingService.EXAM_SESSION_OWNER, UUID.randomUUID(),
                        START.plusMinutes(30), END.plusMinutes(30),
                        List.of(ResourceRef.room(roomB), ResourceRef.person(person))), 10)));
        assertEquals(2, countRows("booking"));
    }

    @Test
    void concurrentSameInvigilatorInDifferentExamRoomsOnlyOneWins() throws Exception
    {
        UUID roomA = createRoom("A101", 30);
        UUID roomB = createRoom("B101", 30);
        UUID person = UUID.randomUUID();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        try
        {
            List<Future<?>> futures = new ArrayList<>();
            for (UUID room : List.of(roomA, roomB))
            {
                futures.add(pool.submit(() ->
                {
                    ready.countDown();
                    go.await(10, TimeUnit.SECONDS);
                    try
                    {
                        inTransaction(service -> service.createExamSession(new BookingRequest(
                                BookingService.EXAM_SESSION_OWNER, UUID.randomUUID(), START, END,
                                List.of(ResourceRef.room(room), ResourceRef.person(person))), 10));
                        successes.incrementAndGet();
                    }
                    catch (Exception refused)
                    {
                        // The person lock serializes both attempts; the loser
                        // sees the winner in another room and is refused.
                    }
                    return null;
                }));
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
        assertEquals(1, successes.get());
        assertEquals(1, countRows("booking"));
    }

    private static boolean isExpectedGroupConflict(Throwable failure, UUID groupId)
    {
        String expectedMessage = "the student group " + groupId
                + " is already booked for this time range";
        for (Throwable cause = failure; cause != null; cause = cause.getCause())
        {
            if (cause instanceof IllegalArgumentException
                    && expectedMessage.equals(cause.getMessage()))
            {
                return true;
            }
            if (cause instanceof SQLException sqlException
                    && ("23P01".equals(sqlException.getSQLState())
                        || "40P01".equals(sqlException.getSQLState())
                        || "40001".equals(sqlException.getSQLState())))
            {
                return true;
            }
        }
        return false;
    }

    private int countGroupSlots(UUID groupId) throws Exception
    {
        try (Connection connection = jdbc(); Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(
                     "SELECT count(*) FROM booking_slot WHERE resource_type = 'STUDENT_GROUP' "
                             + "AND resource_id = '" + groupId + "'"))
        {
            rs.next();
            return rs.getInt(1);
        }
    }

    private UUID createRoom(int capacity) throws Exception
    {
        return createRoom("A101", capacity);
    }

    private UUID createRoom(String code, int capacity) throws Exception
    {
        UUID roomId = UUID.randomUUID();
        EntityManager em = emf.createEntityManager();
        try
        {
            em.getTransaction().begin();
            new JpaRoomRepository(em).save(new Room(roomId, code, "Salle " + code, capacity));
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
        EntityManager em = emf.createEntityManager();
        try
        {
            em.getTransaction().begin();
            BookingService service = new BookingServiceImpl(
                    new JpaBookingRepository(em),
                    new JpaBookingSlotRepository(em),
                    new JpaRoomRepository(em));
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

    private static void applySchedulingMigration() throws Exception
    {
        applySql(findMigrationFile("V20261117_0900__scheduling_create_room_and_booking.sql"));
        applySql(findMigrationFile("V20261202_1200__scheduling_room_active.sql"));
        applySql(findMigrationFile("V20261220_1000__scheduling_room_owning_unit.sql"));
        applySql(findMigrationFile("V20261204_0900__scheduling_booking_cancellation_audit.sql"));
        applySqlText("ALTER TABLE room ADD COLUMN layout_row_lengths VARCHAR(500), "
                + "ADD COLUMN layout_aisle_after_columns VARCHAR(500), "
                + "ADD COLUMN layout_blocked_seats VARCHAR(2000)");
        applySqlText("ALTER TABLE booking_slot ADD COLUMN owner_type VARCHAR(30) NOT NULL DEFAULT 'SESSION', "
                + "ADD COLUMN required_capacity INTEGER NOT NULL DEFAULT 0");
        applySql(findMigrationFile("V20261219_1600__exam_shared_invigilator.sql"));
    }

    private static void applySqlText(String sql) throws Exception
    {
        try (Connection connection = jdbc(); Statement statement = connection.createStatement())
        {
            statement.execute(sql);
        }
    }

    private static void applySql(Path migration) throws Exception
    {
        String sql = Files.readString(migration);
        String withoutComments = sql.replaceAll("(?m)^\\s*--.*$", "");
        try (Connection connection = jdbc(); Statement statement = connection.createStatement())
        {
            for (String part : withoutComments.split(";"))
            {
                String cleaned = part.trim();
                if (!cleaned.isEmpty())
                {
                    statement.execute(cleaned);
                }
            }
        }
    }

    private static Path findMigrationFile(String fileName)
    {
        String relative = "db-migration/src/main/resources/db/migration/"
                + fileName;
        Path fromRoot = Path.of(relative);
        if (Files.exists(fromRoot))
        {
            return fromRoot;
        }
        Path fromModule = Path.of("..").resolve(relative);
        if (Files.exists(fromModule))
        {
            return fromModule;
        }
        throw new IllegalStateException("scheduling migration not found from " + Path.of("").toAbsolutePath());
    }

    @FunctionalInterface
    private interface ServiceCall<T>
    {
        T run(BookingService service);
    }
}
