package com.dess.assessment.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import jakarta.persistence.PersistenceException;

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
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.domain.Result;
import com.dess.assessment.domain.ResultDelivery;
import com.dess.assessment.domain.ResultDeliveryStatus;
import com.dess.assessment.domain.ResultPublication;
import com.dess.assessment.domain.ResultStatus;

/**
 * Integration tests of result publications and deliveries with real PostgreSQL.
 *
 * <p>The database itself keeps one delivery per candidate, so a second
 * delivery for the same candidate is rejected.</p>
 */
@Tag("container")
@Testcontainers(disabledWithoutDocker = true)
class ResultPublicationDeliveryTest
{
    private static final UUID COURSE_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(PostgresTestImage.NAME)
            .withDatabaseName("dess_test")
            .withUsername("dess")
            .withPassword("dess");

    private static EntityManagerFactory entityManagerFactory;

    private EntityManager entityManager;
    private JpaAssessmentRepository assessments;
    private JpaResultRepository results;
    private JpaResultPublicationRepository publications;
    private JpaResultDeliveryRepository deliveries;

    @BeforeAll
    static void migrateAndStartJpa() throws Exception
    {
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("filesystem:../db-migration/src/main/resources/db/migration")
                .cleanDisabled(true)
                .load()
                .migrate();

        try (Connection connection = DriverManager.getConnection(POSTGRES.getJdbcUrl(),
                POSTGRES.getUsername(), POSTGRES.getPassword());
             Statement statement = connection.createStatement())
        {
            statement.executeUpdate("INSERT INTO app_user (id, email, last_name, first_name, "
                    + "role, active) VALUES (5001, 'student5001@example.com', 'Test', "
                    + "'Student', 'STUDENT', true)");
            statement.executeUpdate("INSERT INTO student (id, registration_number) "
                    + "VALUES (5001, 'REG-5001')");
            statement.executeUpdate("INSERT INTO course (id, code, title, active, created_at) "
                    + "VALUES ('11111111-1111-1111-1111-111111111111', 'MATH101', "
                    + "'Mathematics', true, now())");
        }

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
        assessments = new JpaAssessmentRepository(entityManager);
        results = new JpaResultRepository(entityManager);
        publications = new JpaResultPublicationRepository(entityManager);
        deliveries = new JpaResultDeliveryRepository(entityManager);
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
    void savesPublicationAndDeliveries()
    {
        Assessment assessment = assessments.save(Assessment.create(COURSE_ID,
                "Final exam", AssessmentType.EXAM, new BigDecimal("20"), 90));
        results.save(Result.create(assessment.id(), null, 5001L,
                new BigDecimal("15.50"), ResultStatus.SCORED, "professor@example.com"));
        entityManager.flush();

        publications.save(ResultPublication.publish(assessment.id(), "professor@example.com"));
        deliveries.save(ResultDelivery.pending(assessment.id(), 5001L));
        entityManager.flush();

        assertTrue(publications.findByAssessmentId(assessment.id()).isPresent());
        List<ResultDelivery> list = deliveries.findByAssessmentId(assessment.id());
        assertEquals(1, list.size());
        assertEquals(ResultDeliveryStatus.PENDING, list.get(0).status());
    }

    @Test
    void databaseRejectsSecondDeliveryForOneCandidate()
    {
        Assessment assessment = assessments.save(Assessment.create(COURSE_ID,
                "Final exam", AssessmentType.EXAM, new BigDecimal("20"), 90));
        entityManager.flush();

        deliveries.save(ResultDelivery.pending(assessment.id(), 5001L));
        entityManager.flush();
        deliveries.save(ResultDelivery.pending(assessment.id(), 5001L));

        assertThrows(PersistenceException.class, () -> entityManager.flush());
    }

    @Test
    void deliveryMovesFromPendingToSent()
    {
        Assessment assessment = assessments.save(Assessment.create(COURSE_ID,
                "Final exam", AssessmentType.EXAM, new BigDecimal("20"), 90));
        entityManager.flush();

        ResultDelivery saved = deliveries.save(ResultDelivery.pending(assessment.id(), 5001L));
        entityManager.flush();
        deliveries.save(saved.delivered(OffsetDateTime.now()));
        entityManager.flush();

        List<ResultDelivery> list = deliveries.findByAssessmentId(assessment.id());
        assertEquals(1, list.size());
        assertEquals(ResultDeliveryStatus.SENT, list.get(0).status());
        assertTrue(list.get(0).attemptedAt() != null);
    }
}
