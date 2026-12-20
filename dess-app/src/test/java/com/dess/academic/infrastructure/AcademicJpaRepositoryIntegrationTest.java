package com.dess.academic.infrastructure;

import com.dess.PostgresTestImage;
import com.dess.academic.application.CreatePeriodCommand;
import com.dess.academic.application.CreateProgramCommand;
import com.dess.academic.application.CreateProgramVersionCommand;
import com.dess.academic.application.ProgramService;
import com.dess.academic.application.impl.ProgramServiceImpl;
import com.dess.academic.application.spi.PeriodRepository;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.PeriodType;
import com.dess.academic.domain.AcademicProgram;
import com.dess.academic.domain.AcademicProgramStatus;
import com.dess.academic.domain.ProgramVersion;
import com.dess.academic.domain.ProgramVersionStatus;
import com.dess.academic.exception.AcademicException;
import com.dess.academic.exception.DuplicatePeriodException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests d'intégration des repositories JPA period/programme/version. */
@Tag("container")
@Testcontainers(disabledWithoutDocker = true)
class AcademicJpaRepositoryIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(PostgresTestImage.NAME)
            .withDatabaseName("dess_test")
            .withUsername("dess")
            .withPassword("dess");

    private static EntityManagerFactory entityManagerFactory;

    @BeforeAll
    static void migrateAndStartJpa() {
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
        entityManagerFactory = Persistence.createEntityManagerFactory("academicTestPU", properties);
    }

    @AfterAll
    static void closeJpa() {
        if (entityManagerFactory != null) entityManagerFactory.close();
    }

    @Test
    void createsPeriodAndRejectsDuplicate() {
        EntityManager entityManager = entityManagerFactory.createEntityManager();
        entityManager.getTransaction().begin();
        try {
            PeriodRepository periods = new JpaPeriodRepository(entityManager);
            AcademicPeriod period = periods.create(new CreatePeriodCommand("2026-2027", 1,
                    PeriodType.TRIMESTER, 3, null, "root-unit"));

            assertEquals("2026-2027", period.academicYear());
            assertEquals("root-unit", period.owningUnitId());
            assertTrue(periods.findAll().stream().anyMatch(p -> p.id().equals(period.id())));
            assertThrows(DuplicatePeriodException.class,
                    () -> periods.create(new CreatePeriodCommand("2026-2027", 1)));

            entityManager.getTransaction().rollback();
        } catch (RuntimeException exception) {
            if (entityManager.getTransaction().isActive()) entityManager.getTransaction().rollback();
            throw exception;
        } finally {
            entityManager.close();
        }
    }

    @Test
    void createsProgramAndVersionThenActivatesIt() {
        EntityManager entityManager = entityManagerFactory.createEntityManager();
        entityManager.getTransaction().begin();
        try {
            JpaProgramRepository programs = new JpaProgramRepository(entityManager);
            JpaProgramVersionRepository versions = new JpaProgramVersionRepository(entityManager);
            JpaPeriodRepository periods = new JpaPeriodRepository(entityManager);
            AcademicPeriod period = periods.create(new CreatePeriodCommand("2026-2027", 1));

            AcademicProgram program = programs.create(new CreateProgramCommand(
                    "L3-INF", "Licence Informatique", List.of(period.id())));
            assertEquals(AcademicProgramStatus.ACTIVE, program.status());

            ProgramVersion draft = versions.create(new CreateProgramVersionCommand(
                    program.id(), "2026-L3", LocalDate.of(2026, 9, 1), null));
            assertEquals(ProgramVersionStatus.DRAFT, draft.status());

            ProgramVersion active = versions.updateStatus(draft.id(), ProgramVersionStatus.ACTIVE);
            assertEquals(ProgramVersionStatus.ACTIVE, active.status());

            assertThrows(AcademicException.class,
                    () -> programs.create(new CreateProgramCommand("L3-INF", "Doublon",
                            List.of(period.id()))));
            assertThrows(AcademicException.class,
                    () -> versions.create(new CreateProgramVersionCommand(
                            program.id(), "2026-L3", LocalDate.of(2026, 9, 1), null)));

            entityManager.getTransaction().rollback();
        } catch (RuntimeException exception) {
            if (entityManager.getTransaction().isActive()) entityManager.getTransaction().rollback();
            throw exception;
        } finally {
            entityManager.close();
        }
    }

    @Test
    void storesTheVersionPeriodAndRefusesAnUnknownOne() {
        EntityManager entityManager = entityManagerFactory.createEntityManager();
        entityManager.getTransaction().begin();
        try {
            PeriodRepository periods = new JpaPeriodRepository(entityManager);
            JpaProgramRepository programs = new JpaProgramRepository(entityManager);
            JpaProgramVersionRepository versions = new JpaProgramVersionRepository(entityManager);
            AcademicPeriod period = periods.create(new CreatePeriodCommand("2031-2032", 1));
            AcademicProgram program = programs.create(new CreateProgramCommand("M1-PER",
                    "Master periode", List.of(period.id())));

            ProgramVersion draft = versions.create(new CreateProgramVersionCommand(
                    program.id(), "2031-M1", LocalDate.of(2031, 9, 1), null, period.id()));
            entityManager.flush();
            entityManager.clear();

            assertEquals(period.id(), versions.findById(draft.id()).orElseThrow().academicPeriodId());
            assertThrows(RuntimeException.class, () -> {
                versions.create(new CreateProgramVersionCommand(
                        program.id(), "2031-M1-B", LocalDate.of(2031, 9, 1), null, 987654L));
                entityManager.flush();
            });

            entityManager.getTransaction().rollback();
        } catch (RuntimeException exception) {
            if (entityManager.getTransaction().isActive()) entityManager.getTransaction().rollback();
            throw exception;
        } finally {
            entityManager.close();
        }
    }

    @Test
    void programVersionLifecycle() {
        EntityManager entityManager = entityManagerFactory.createEntityManager();
        entityManager.getTransaction().begin();
        try {
            JpaProgramRepository programs = new JpaProgramRepository(entityManager);
            JpaProgramVersionRepository versions = new JpaProgramVersionRepository(entityManager);
            ProgramService service = new ProgramServiceImpl(programs, versions);
            JpaPeriodRepository periods = new JpaPeriodRepository(entityManager);
            AcademicPeriod period = periods.create(new CreatePeriodCommand("2026-2027", 1));

            AcademicProgram program = service.create(new CreateProgramCommand(
                    "L3-LIFECYCLE-54", "Licence cycle 54", List.of(period.id())));
            ProgramVersion draft = service.createVersion(new CreateProgramVersionCommand(
                    program.id(), "2026-L3-LIFECYCLE-54",
                    LocalDate.of(2026, 9, 1), null));
            assertEquals(ProgramVersionStatus.DRAFT, draft.status());

            ProgramVersion active = service.activateVersion(draft.id());
            assertEquals(ProgramVersionStatus.ACTIVE, active.status());
            assertEquals(ProgramVersionStatus.ACTIVE,
                    service.findVersion(draft.id()).orElseThrow().status());

            ProgramVersion archived = service.archiveVersion(active.id());
            assertEquals(ProgramVersionStatus.ARCHIVED, archived.status());
            assertEquals(ProgramVersionStatus.ARCHIVED,
                    service.findVersion(active.id()).orElseThrow().status());

            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> service.activateVersion(archived.id()));
            assertTrue(error.getMessage().contains("ARCHIVED -> ACTIVE"));
            assertEquals(ProgramVersionStatus.ARCHIVED,
                    service.findVersion(archived.id()).orElseThrow().status());

            entityManager.getTransaction().rollback();
        } catch (RuntimeException exception) {
            if (entityManager.getTransaction().isActive()) entityManager.getTransaction().rollback();
            throw exception;
        } finally {
            entityManager.close();
        }
    }
}
