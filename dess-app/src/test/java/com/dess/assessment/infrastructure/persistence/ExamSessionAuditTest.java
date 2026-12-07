package com.dess.assessment.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.dess.PostgresTestImage;
import com.dess.assessment.domain.ExamSession;

/**
 * Integration tests of the exam session audit fields with real PostgreSQL.
 *
 * <p>The creating account is stored on creation, and a cancelled session
 * keeps who cancelled it and when.</p>
 */
@Tag("container")
@Testcontainers(disabledWithoutDocker = true)
class ExamSessionAuditTest
{
    private static final String CREATED_BY = "professor@example.com";

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(PostgresTestImage.NAME)
            .withDatabaseName("dess_test")
            .withUsername("dess")
            .withPassword("dess");

    private static EntityManagerFactory entityManagerFactory;

    private EntityManager entityManager;
    private JpaExamSessionRepository repository;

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
    void open()
    {
        entityManager = entityManagerFactory.createEntityManager();
        entityManager.getTransaction().begin();
        repository = new JpaExamSessionRepository(entityManager);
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
    void savesCreatorAndReadsItBack()
    {
        ExamSession saved = repository.save(ExamSession.create(UUID.randomUUID(),
                UUID.randomUUID(), OffsetDateTime.parse("2026-11-23T09:00:00Z"),
                OffsetDateTime.parse("2026-11-23T11:00:00Z"), CREATED_BY));
        entityManager.flush();

        ExamSession stored = repository.findById(saved.id()).orElseThrow();

        assertEquals(CREATED_BY, stored.createdBy());
        assertFalse(stored.isCancelled());
    }

    @Test
    void cancelledSessionKeepsActorAfterUpdate()
    {
        ExamSession saved = repository.save(ExamSession.create(UUID.randomUUID(),
                UUID.randomUUID(), OffsetDateTime.parse("2026-11-23T09:00:00Z"),
                OffsetDateTime.parse("2026-11-23T11:00:00Z"), CREATED_BY));
        entityManager.flush();

        OffsetDateTime at = OffsetDateTime.parse("2026-11-29T20:00:00Z");
        repository.save(saved.cancelled("admin", at));
        entityManager.flush();

        ExamSession stored = repository.findById(saved.id()).orElseThrow();

        assertTrue(stored.isCancelled());
        assertEquals("admin", stored.cancelledBy());
        assertEquals(at, stored.cancelledAt());
        assertEquals(CREATED_BY, stored.createdBy());
    }
}
