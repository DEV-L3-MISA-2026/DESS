package com.dess.security.infrastructure.persistence;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.dess.PostgresTestImage;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

/**
 * Tests d'intégration du repository JPA de sécurité avec PostgreSQL réel via Testcontainers.
 *
 * <p>Ces tests s'exécutent uniquement quand Docker est disponible (disabledWithoutDocker = true).</p>
 */
@Tag("container")
@Testcontainers(disabledWithoutDocker = true)
class SecurityJpaRepositoryIntegrationTest
{
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(PostgresTestImage.NAME)
            .withDatabaseName("dess_test")
            .withUsername("dess")
            .withPassword("dess");

    private static EntityManagerFactory entityManagerFactory;

    private EntityManager entityManager;
    private JpaUserAccountRepository repository;

    @BeforeAll
    static void migrateAndStartJpa()
    {
        // Exécute toutes les migrations Flyway dont notre V20261129_1200__security_create_account.sql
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
        entityManagerFactory = Persistence.createEntityManagerFactory("securityTestPU", properties);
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
        repository = new JpaUserAccountRepository(entityManager);
    }

    @AfterEach
    void close()
    {
        if (entityManager != null)
        {
            if (entityManager.getTransaction().isActive())
            {
                entityManager.getTransaction().rollback();
            }
            entityManager.close();
        }
    }

    @Test
    void savesAndFindsUserAccount()
    {
        UserAccount account = new UserAccount(
                "usr-it-1", "it-admin", "IT Admin", "hash-secret", true, Set.of(RoleCatalog.admin()));

        repository.save(account);
        entityManager.flush();

        Optional<UserAccount> found = repository.findByUsername("it-admin");
        assertTrue(found.isPresent());
        assertEquals("usr-it-1", found.get().id());
        assertEquals("it-admin", found.get().username());
        assertEquals("IT Admin", found.get().displayName());
        assertTrue(found.get().active());
        assertTrue(found.get().roles().stream().anyMatch(r -> "ADMIN".equals(r.code())));
    }

    @Test
    void updatesExistingUserAccount()
    {
        UserAccount account = new UserAccount(
                "usr-it-2", "it-prof", "IT Prof", "hash-1", true, Set.of(RoleCatalog.professor()));
        repository.save(account);
        entityManager.flush();

        UserAccount updated = new UserAccount(
                "usr-it-2", "it-prof", "IT Prof Renamed", "hash-2", false, Set.of(RoleCatalog.admin()));
        repository.save(updated);
        entityManager.flush();

        Optional<UserAccount> found = repository.findByUsername("it-prof");
        assertTrue(found.isPresent());
        assertEquals("IT Prof Renamed", found.get().displayName());
        assertEquals("hash-2", found.get().passwordHash());
        assertFalse(found.get().active());
    }

    @Test
    void deletesUserAccount()
    {
        UserAccount account = new UserAccount(
                "usr-it-3", "it-delete", "To Delete", "hash", true, Set.of());
        repository.save(account);
        entityManager.flush();

        repository.delete("usr-it-3");
        entityManager.flush();

        assertTrue(repository.findByUsername("it-delete").isEmpty());
    }
}
