package com.dess.assessment.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import com.dess.assessment.domain.ExamSessionStatus;
import com.dess.assessment.infrastructure.persistence.JpaExamSessionRepository;

/**
 * Integration tests of the exam session JPA repository with real PostgreSQL.
 *
 * <p>The migration adds the status column, so these tests prove that a
 * cancelled session keeps its row instead of being deleted.</p>
 */
@Tag("container")
@Testcontainers(disabledWithoutDocker = true)
class ExamSessionPersistenceTest
{
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(PostgresTestImage.NAME)
            .withDatabaseName("dess_test")
            .withUsername("dess")
            .withPassword("dess");

    private static EntityManagerFactory entityManagerFactory;

    private EntityManager entityManager;
    private JpaExamSessionRepository sessions;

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
        sessions = new JpaExamSessionRepository(entityManager);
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
    void savesAndReadsSessionAsActive()
    {
        ExamSession saved = sessions.save(ExamSession.create(UUID.randomUUID(),
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-11-23T09:00:00Z"),
                OffsetDateTime.parse("2026-11-23T11:00:00Z"), "admin"));
        entityManager.flush();

        ExamSession found = sessions.findById(saved.id()).orElseThrow();

        assertEquals(ExamSessionStatus.ACTIVE, found.status());
        assertEquals(saved.id(), found.id());
        assertEquals(saved.roomId(), found.roomId());
    }

    @Test
    void cancelledSessionStaysReadable()
    {
        ExamSession saved = sessions.save(ExamSession.create(UUID.randomUUID(),
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-11-23T09:00:00Z"),
                OffsetDateTime.parse("2026-11-23T11:00:00Z"), "admin"));
        entityManager.flush();

        sessions.save(saved.cancelled("admin", java.time.OffsetDateTime.now()));
        entityManager.flush();

        ExamSession found = sessions.findById(saved.id()).orElseThrow();

        assertEquals(ExamSessionStatus.CANCELLED, found.status());
        assertEquals(1, sessions.findAll().size());
        assertTrue(sessions.findAll().stream()
                .anyMatch(session -> session.status() == ExamSessionStatus.CANCELLED));
    }
}
