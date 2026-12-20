package com.dess.scheduling.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.time.OffsetDateTime;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import com.dess.scheduling.application.impl.BookingServiceImpl;
import com.dess.scheduling.application.spi.BookingRepository;
import com.dess.scheduling.application.spi.BookingSlotRepository;
import com.dess.scheduling.infrastructure.persistence.JpaBookingRepository;
import com.dess.scheduling.infrastructure.persistence.JpaBookingSlotRepository;
import com.dess.scheduling.domain.Room;
import com.dess.scheduling.infrastructure.persistence.JpaRoomRepository;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import com.dess.PostgresTestImage;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Tag("container")
@Testcontainers(disabledWithoutDocker = true)
class BookingConcurrencyTest {

    static final int THREADS = 20;
    static final OffsetDateTime START = OffsetDateTime.parse("2026-11-25T09:00:00+03:00");
    static final OffsetDateTime END = OffsetDateTime.parse("2026-11-25T11:00:00+03:00");
    static final int ROUNDS = 3;

    @Container static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(PostgresTestImage.NAME);

    static EntityManagerFactory entityManagerFactory;

    @BeforeAll
    static void migrateAndStartJpa() {
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("filesystem:../db-migration/src/main/resources/db/migration")
                .cleanDisabled(true)
                .load()
                .migrate();
        java.util.Map<String, Object> properties = new java.util.HashMap<>();
            properties.put("jakarta.persistence.jdbc.url", POSTGRES.getJdbcUrl());
            properties.put("jakarta.persistence.jdbc.user", POSTGRES.getUsername());
            properties.put("jakarta.persistence.jdbc.password", POSTGRES.getPassword());
            properties.put("jakarta.persistence.jdbc.driver", "org.postgresql.Driver");
            entityManagerFactory = Persistence.createEntityManagerFactory("dessSchedulingTestPU", properties);
    }

    @AfterAll
    static void closeJpa() {
        if (entityManagerFactory != null) entityManagerFactory.close();
    }

    @BeforeEach
    void cleanTables() throws Exception {
        try (Connection connection = jdbc();
             Statement statement = connection.createStatement()) {
            statement.execute("TRUNCATE booking_slot, booking, room CASCADE");
        }
    }

    @Test
    void twentyConcurrentBookingsOneRoomOneSlotOneSuccess() throws Exception {
        for (int round = 0; round < ROUNDS; round++) {
            UUID roomId = createRoom(30);
            ExecutorService pool = Executors.newFixedThreadPool(THREADS);
            CountDownLatch ready = new CountDownLatch(THREADS);
            CountDownLatch go = new CountDownLatch(1);
            AtomicInteger successes = new AtomicInteger();
            List<Throwable> refusals = new ArrayList<>();
            List<Future<Throwable>> futures = new ArrayList<>();
            for (int i = 0; i < THREADS; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    try { go.await(10, java.util.concurrent.TimeUnit.SECONDS); } catch (Exception e) {}
                    try {
                        ServiceCall<Throwable> call = service -> {
                            try {
                                service.create("SESSION", roomId, START, END,
                                        List.of(new BookingService.ResourceRequest("ROOM", roomId, 30)));
                                return null;
                            } catch (Exception refused) {
                                return refused;
                            }
                        };
                        Throwable result = inTransaction(call);
                        if (result == null) successes.incrementAndGet();
                        return result;
                    } catch (Exception e) {
                        return e;
                    }
                }));
            }
            ready.await(30, java.util.concurrent.TimeUnit.SECONDS);
            go.countDown();
            for (Future<Throwable> future : futures) {
                try {
                    Throwable exc = future.get(60, java.util.concurrent.TimeUnit.SECONDS);
                    if (exc != null) refusals.add(exc);
                } catch (Exception e) {
                    refusals.add(new Exception("Future error: " + e.getMessage(), e));
                }
            }
            pool.shutdownNow();
            assertEquals(1, successes.get(), "round " + round + ": exactly one booking should succeed");
            assertEquals(THREADS - 1, refusals.size(),
                    "round " + round + ": exactly " + (THREADS - 1) + " bookings should be refused");
            for (Throwable refusal : refusals) {
                String msg = refusal.getMessage();
                assertTrue(msg != null && !msg.isEmpty(), "refusal message should not be empty");
                assertTrue(!msg.toLowerCase().contains("500"),
                        "refusal message should not contain '500': " + msg);
            }
            try (Connection connection = jdbc(); Statement statement = connection.createStatement()) {
                ResultSet rs = statement.executeQuery(
                        "SELECT indexname, indexdef FROM pg_indexes WHERE tablename = 'booking_slot' AND indexname = 'booking_slot_no_overlap'");
                boolean constraintFound = false;
                while (rs.next()) {
                    String constraintName = rs.getString("indexname");
                    String constraintDef = rs.getString("indexdef");
                    if (constraintName != null && constraintName.contains("no_overlap")
                            || constraintDef != null && constraintDef.contains("tstzrange")) {
                        constraintFound = true;
                        break;
                    }
                }
                assertTrue(constraintFound,
                        "round " + round + ": EXCLUDE constraint booking_slot_no_overlap should exist on booking_slot");
            }
            try (Connection connection = jdbc(); Statement statement = connection.createStatement()) {
                ResultSet rs = statement.executeQuery("SELECT count(*) FROM booking WHERE status = 'ACTIVE'");
                rs.next();
                int activeBookings = rs.getInt(1);
                assertEquals(1, activeBookings,
                        "round " + round + ": exactly one active booking should exist, got " + activeBookings);
                statement.execute("TRUNCATE booking_slot, booking, room CASCADE");
            }
        }
    }

    @FunctionalInterface interface ServiceCall<T> {
        T run(BookingServiceImpl service) throws Exception;
    }

    private static <T> T inTransaction(ServiceCall<T> call) throws Exception {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            em.getTransaction().begin();
            BookingServiceImpl service = new BookingServiceImpl(
                    new JpaBookingRepository(em),
                    new JpaBookingSlotRepository(em),
                    new JpaRoomRepository(em));
            T result = call.run(service);
            em.getTransaction().commit();
            return result;
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    private UUID createRoom(int capacity) {
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            em.getTransaction().begin();
            UUID id = UUID.randomUUID();
            new JpaRoomRepository(em).save(new Room(id, "A" + capacity, "Salle " + capacity, capacity));
            em.getTransaction().commit();
            return id;
        } finally {
            em.close();
        }
    }

    private Connection jdbc() throws Exception {
        return java.sql.DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    }
}
