package com.dess.assessment.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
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
import com.dess.assessment.infrastructure.persistence.JpaExamSessionRepository;

/**
 * Integration tests of the exam session day query with real PostgreSQL.
 *
 * <p>The timetable shows one Madagascar local day at a time, so the query must return
 * only the sessions starting on that day, earliest first.</p>
 */
@Tag("container")
@Testcontainers(disabledWithoutDocker = true)
class ExamSessionDayQueryTest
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
    void findByDayReturnsOnlyThatDaysSessionsEarliestFirst()
    {
        ExamSession late = sessions.save(ExamSession.create(UUID.randomUUID(),
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-11-23T20:30:00Z"),
                OffsetDateTime.parse("2026-11-23T21:30:00Z"), "admin"));
        sessions.save(ExamSession.create(UUID.randomUUID(), UUID.randomUUID(),
                OffsetDateTime.parse("2026-11-23T09:00:00Z"),
                OffsetDateTime.parse("2026-11-23T11:00:00Z"), "admin"));
        sessions.save(ExamSession.create(UUID.randomUUID(), UUID.randomUUID(),
                OffsetDateTime.parse("2026-11-24T09:00:00Z"),
                OffsetDateTime.parse("2026-11-24T11:00:00Z"), "admin"));
        entityManager.flush();

        List<ExamSession> day = sessions.findByDay(LocalDate.parse("2026-11-23"));

        assertEquals(2, day.size());
        assertEquals(OffsetDateTime.parse("2026-11-23T09:00:00Z"), day.get(0).startsAt());
        assertEquals(late.id(), day.get(1).id());
    }
}
