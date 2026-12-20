package com.dess.shared;

import com.dess.PostgresTestImage;
import com.dess.scheduling.domain.Room;
import com.dess.scheduling.infrastructure.persistence.JpaRoomRepository;
import com.dess.scheduling.infrastructure.persistence.entity.RoomEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @brief Integration tests for the second-level and query cache.
 *
 * <p>Verifies on PostgreSQL what unit tests cannot: repeated reads are served from
 * the cache without SQL, and a write invalidates both the entity and the list
 * query. The cache configuration is the production one except for the region
 * factory, replaced by {@link InMemoryCacheRegionFactory}.</p>
 *
 * <p>Runs through Testcontainers in CI. When container ports are not reachable,
 * pass {@code -Ddess.it.jdbcUrl=jdbc:postgresql://host:port/db} (plus
 * {@code -Ddess.it.jdbcUser}/{@code -Ddess.it.jdbcPassword}) pointing at a
 * disposable, already migrated database: the test truncates room and booking
 * rows there.</p>
 */
@Tag("container")
class ReferenceDataCacheContainerTest
{
    private static PostgreSQLContainer<?> postgres;
    private static String jdbcUrl;
    private static String jdbcUser;
    private static String jdbcPassword;
    private static EntityManagerFactory entityManagerFactory;

    @BeforeAll
    static void startDatabase() throws Exception
    {
        String externalUrl = System.getProperty("dess.it.jdbcUrl");
        Assumptions.assumeTrue(
                externalUrl != null || DockerClientFactory.instance().isDockerAvailable(),
                "Docker is not available and dess.it.jdbcUrl is not set");

        if (externalUrl != null)
        {
            jdbcUrl = externalUrl;
            jdbcUser = System.getProperty("dess.it.jdbcUser", "dess");
            jdbcPassword = System.getProperty("dess.it.jdbcPassword", "");
        }
        else
        {
            postgres = new PostgreSQLContainer<>(PostgresTestImage.NAME);
            postgres.start();
            jdbcUrl = postgres.getJdbcUrl();
            jdbcUser = postgres.getUsername();
            jdbcPassword = postgres.getPassword();
            applySchedulingMigrations();
        }

        entityManagerFactory = Persistence.createEntityManagerFactory(
                "dessSchedulingTestPU", Map.of(
                        "jakarta.persistence.jdbc.url", jdbcUrl,
                        "jakarta.persistence.jdbc.user", jdbcUser,
                        "jakarta.persistence.jdbc.password", jdbcPassword,
                        "jakarta.persistence.jdbc.driver", "org.postgresql.Driver",
                        "hibernate.cache.use_second_level_cache", "true",
                        "hibernate.cache.use_query_cache", "true",
                        "hibernate.cache.region.factory_class",
                        InMemoryCacheRegionFactory.class.getName(),
                        "hibernate.cache.default_cache_concurrency_strategy", "read-write",
                        "hibernate.generate_statistics", "true"));
    }

    @AfterAll
    static void stopDatabase()
    {
        if (entityManagerFactory != null)
        {
            entityManagerFactory.close();
        }
        if (postgres != null)
        {
            postgres.stop();
        }
    }

    @BeforeEach
    void cleanState() throws Exception
    {
        try (Connection connection = DriverManager.getConnection(jdbcUrl, jdbcUser, jdbcPassword);
             Statement statement = connection.createStatement())
        {
            statement.execute("TRUNCATE booking_slot, booking, room");
        }

        evictEverything();
    }

    @Test
    void secondLevelCacheServesEntityReadsWithoutSql()
    {
        UUID roomId = createRoom("C101");
        evictEverything();

        long before = statistics().getPrepareStatementCount();

        Room first = inTransaction(em -> new JpaRoomRepository(em).findById(roomId).orElseThrow());
        assertEquals("C101", first.code());
        long afterFirst = statistics().getPrepareStatementCount();
        assertTrue(afterFirst > before, "the first read must hit the database");
        assertTrue(entityManagerFactory.getCache().contains(RoomEntity.class, roomId),
                "the first read must fill the second-level cache");

        Room second = inTransaction(em -> new JpaRoomRepository(em).findById(roomId).orElseThrow());
        assertEquals("C101", second.code());
        assertEquals(afterFirst, statistics().getPrepareStatementCount(),
                "the second read must not hit the database");
    }

    @Test
    void listQueryIsCachedAcrossSessions()
    {
        createRoom("D101");
        createRoom("D102");
        evictEverything();

        List<Room> first = inTransaction(em -> new JpaRoomRepository(em).findAll());
        assertEquals(2, first.size());
        long afterFirst = statistics().getPrepareStatementCount();
        assertTrue(statistics().getQueryCachePutCount() > 0,
                "the list query must fill the query cache");

        List<Room> second = inTransaction(em -> new JpaRoomRepository(em).findAll());
        assertEquals(2, second.size());
        assertEquals(afterFirst, statistics().getPrepareStatementCount(),
                "the second list must not hit the database");
        assertTrue(statistics().getQueryCacheHitCount() > 0,
                "the second list must be served by the query cache");
    }

    @Test
    void writeInvalidatesCachedEntityAndList()
    {
        UUID roomId = createRoom("E101");
        boolean activeBefore = inTransaction(
                em -> new JpaRoomRepository(em).findById(roomId).orElseThrow().active());
        assertTrue(activeBefore);
        inTransaction(em -> new JpaRoomRepository(em).findAll());

        inTransaction(em ->
        {
            JpaRoomRepository repository = new JpaRoomRepository(em);
            repository.save(repository.findById(roomId).orElseThrow().deactivate());
            return null;
        });

        Room afterWrite = inTransaction(
                em -> new JpaRoomRepository(em).findById(roomId).orElseThrow());
        assertFalse(afterWrite.active(), "the entity cache must not survive a write");

        List<Room> rooms = inTransaction(em -> new JpaRoomRepository(em).findAll());
        assertFalse(rooms.get(0).active(), "the query cache must not survive a write");
    }

    private static UUID createRoom(String code)
    {
        UUID roomId = UUID.randomUUID();
        inTransaction(em ->
        {
            new JpaRoomRepository(em).save(new Room(roomId, code, "Salle " + code, 30));
            return null;
        });
        return roomId;
    }

    private static <T> T inTransaction(Function<EntityManager, T> work)
    {
        EntityManager entityManager = entityManagerFactory.createEntityManager();
        try
        {
            entityManager.getTransaction().begin();
            T result = work.apply(entityManager);
            entityManager.getTransaction().commit();
            return result;
        }
        catch (RuntimeException exception)
        {
            if (entityManager.getTransaction().isActive())
            {
                entityManager.getTransaction().rollback();
            }
            throw exception;
        }
        finally
        {
            entityManager.close();
        }
    }

    private static void evictEverything()
    {
        entityManagerFactory.getCache().evictAll();
        sessionFactory().getCache().evictQueryRegions();
    }

    private static Statistics statistics()
    {
        return sessionFactory().getStatistics();
    }

    private static SessionFactory sessionFactory()
    {
        return entityManagerFactory.unwrap(SessionFactory.class);
    }

    private static void applySchedulingMigrations() throws Exception
    {
        applySql(findMigrationFile("V20261117_0900__scheduling_create_room_and_booking.sql"));
        applySql(findMigrationFile("V20261202_1200__scheduling_room_active.sql"));
        applySql(findMigrationFile("V20261220_1000__scheduling_room_owning_unit.sql"));
        applySqlText("ALTER TABLE room ADD COLUMN layout_row_lengths VARCHAR(500), "
                + "ADD COLUMN layout_aisle_after_columns VARCHAR(500), "
                + "ADD COLUMN layout_blocked_seats VARCHAR(2000)");
        applySqlText("ALTER TABLE booking_slot ADD COLUMN owner_type VARCHAR(30) NOT NULL DEFAULT 'SESSION', "
                + "ADD COLUMN required_capacity INTEGER NOT NULL DEFAULT 0");
    }

    private static void applySqlText(String sql) throws Exception
    {
        try (Connection connection = DriverManager.getConnection(jdbcUrl, jdbcUser, jdbcPassword);
             Statement statement = connection.createStatement())
        {
            statement.execute(sql);
        }
    }

    private static void applySql(Path migration) throws Exception
    {
        String sql = Files.readString(migration).replaceAll("(?m)^\\s*--.*$", "");
        try (Connection connection = DriverManager.getConnection(jdbcUrl, jdbcUser, jdbcPassword);
             Statement statement = connection.createStatement())
        {
            for (String part : sql.split(";"))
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
        String relative = "db-migration/src/main/resources/db/migration/" + fileName;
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
        throw new IllegalStateException(
                "scheduling migration not found from " + Path.of("").toAbsolutePath());
    }
}
