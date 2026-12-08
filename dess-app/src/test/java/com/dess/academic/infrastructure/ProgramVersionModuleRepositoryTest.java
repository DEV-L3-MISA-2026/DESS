package com.dess.academic.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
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
import com.dess.academic.domain.Course;
import com.dess.academic.domain.ProgramVersion;
import com.dess.academic.domain.ProgramVersionModule;
import com.dess.academic.domain.ProgramVersionStatus;
import com.dess.academic.infrastructure.AcademicProgramEntity;

/** Integration tests of the program version module repository against PostgreSQL. */
@Tag("container")
@Testcontainers(disabledWithoutDocker = true)
class ProgramVersionModuleRepositoryTest
{
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(PostgresTestImage.NAME)
            .withDatabaseName("dess_test")
            .withUsername("dess")
            .withPassword("dess");

    private static EntityManagerFactory entityManagerFactory;

    private EntityManager entityManager;
    private JpaCourseRepository courses;
    private JpaProgramVersionRepository versions;
    private JpaProgramVersionModuleRepository modules;
    private long programId;

    @BeforeAll
    static void migrateAndStartJpa()
    {
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(),
                        POSTGRES.getPassword())
                .locations("filesystem:../db-migration/src/main/resources/db/migration")
                .cleanDisabled(true)
                .load()
                .migrate();

        Map<String, Object> properties = new HashMap<>();
        properties.put("jakarta.persistence.jdbc.url", POSTGRES.getJdbcUrl());
        properties.put("jakarta.persistence.jdbc.user", POSTGRES.getUsername());
        properties.put("jakarta.persistence.jdbc.password", POSTGRES.getPassword());
        properties.put("jakarta.persistence.jdbc.driver", "org.postgresql.Driver");
        entityManagerFactory = Persistence.createEntityManagerFactory("courseTestPU", properties);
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
        courses = new JpaCourseRepository(entityManager);
        versions = new JpaProgramVersionRepository(entityManager);
        modules = new JpaProgramVersionModuleRepository(entityManager);

        AcademicProgramEntity program = new AcademicProgramEntity("PROG", "Programme", "ACTIVE");
        entityManager.persist(program);
        entityManager.flush();
        programId = program.getId();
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
    void savesAndFindsAModule()
    {
        ProgramVersion version = versions.create(new com.dess.academic.application.CreateProgramVersionCommand(
                programId, "V2026", LocalDate.of(2026, 9, 1), LocalDate.of(2027, 6, 30)));
        Course course = courses.save(Course.create("MATH101", "Mathématiques"));

        modules.save(new ProgramVersionModule(version.id(), course.id(), 30));
        entityManager.flush();
        entityManager.clear();

        ProgramVersionModule found = modules.find(version.id(), course.id()).orElseThrow();

        assertEquals(version.id(), found.programVersionId());
        assertEquals(course.id(), found.courseId());
        assertEquals(30, found.credits());
    }

    @Test
    void listsEveryModuleOfAVersion()
    {
        ProgramVersion version = versions.create(new com.dess.academic.application.CreateProgramVersionCommand(
                programId, "V2026", LocalDate.of(2026, 9, 1), LocalDate.of(2027, 6, 30)));
        Course first = courses.save(Course.create("MATH101", "Mathématiques"));
        Course second = courses.save(Course.create("PHY101", "Physique"));

        modules.save(new ProgramVersionModule(version.id(), first.id(), 30));
        modules.save(new ProgramVersionModule(version.id(), second.id(), 40));
        entityManager.flush();
        entityManager.clear();

        assertEquals(2, modules.findByVersion(version.id()).size());
    }

    @Test
    void deletesAModule()
    {
        ProgramVersion version = versions.create(new com.dess.academic.application.CreateProgramVersionCommand(
                programId, "V2026", LocalDate.of(2026, 9, 1), LocalDate.of(2027, 6, 30)));
        Course course = courses.save(Course.create("MATH101", "Mathématiques"));
        ProgramVersionModule module = modules.save(new ProgramVersionModule(version.id(), course.id(), 30));
        entityManager.flush();

        modules.delete(module);
        entityManager.flush();
        entityManager.clear();

        assertTrue(modules.find(version.id(), course.id()).isEmpty());
    }

    @Test
    void databaseRejectsAnUnknownCourse()
    {
        ProgramVersion version = versions.create(new com.dess.academic.application.CreateProgramVersionCommand(
                programId, "V2026", LocalDate.of(2026, 9, 1), LocalDate.of(2027, 6, 30)));
        entityManager.flush();

        entityManager.persist(new ProgramVersionModuleEntity(version.id(), UUID.randomUUID(), 30));

        assertThrows(PersistenceException.class, () -> entityManager.flush());
    }

    @Test
    void databaseRejectsADuplicateModule()
    {
        ProgramVersion version = versions.create(new com.dess.academic.application.CreateProgramVersionCommand(
                programId, "V2026", LocalDate.of(2026, 9, 1), LocalDate.of(2027, 6, 30)));
        Course course = courses.save(Course.create("MATH101", "Mathématiques"));
        entityManager.flush();

        entityManager.persist(new ProgramVersionModuleEntity(version.id(), course.id(), 30));
        entityManager.flush();
        entityManager.clear();

        entityManager.persist(new ProgramVersionModuleEntity(version.id(), course.id(), 30));

        assertThrows(PersistenceException.class, () -> entityManager.flush());
    }

    @Test
    void databaseRejectsNonPositiveCredits()
    {
        ProgramVersion version = versions.create(new com.dess.academic.application.CreateProgramVersionCommand(
                programId, "V2026", LocalDate.of(2026, 9, 1), LocalDate.of(2027, 6, 30)));
        Course course = courses.save(Course.create("MATH101", "Mathématiques"));
        entityManager.flush();

        entityManager.persist(new ProgramVersionModuleEntity(version.id(), course.id(), 0));

        assertThrows(PersistenceException.class, () -> entityManager.flush());
    }

    @Test
    void findsNothingForAnUnknownPair()
    {
        assertTrue(modules.find(1L, UUID.randomUUID()).isEmpty());
        assertEquals(List.of(), modules.findByVersion(1L));
    }
}
