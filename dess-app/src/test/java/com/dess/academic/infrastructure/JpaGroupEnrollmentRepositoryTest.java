package com.dess.academic.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dess.PostgresTestImage;
import com.dess.academic.domain.GroupEnrollment;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import jakarta.persistence.PersistenceException;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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

/** Tests d'intégration PostgreSQL du stockage des inscriptions de groupes. */
@Tag("container")
@Testcontainers(disabledWithoutDocker = true)
class JpaGroupEnrollmentRepositoryTest
{
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(PostgresTestImage.NAME)
            .withDatabaseName("dess_test")
            .withUsername("dess")
            .withPassword("dess");

    private static EntityManagerFactory entityManagerFactory;
    private EntityManager entityManager;
    private JpaGroupEnrollmentRepository repository;
    private long periodId;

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
        entityManagerFactory = Persistence.createEntityManagerFactory("groupEnrollmentTestPU", properties);
    }

    @AfterAll
    static void closeJpa()
    {
        if (entityManagerFactory != null) entityManagerFactory.close();
    }

    @BeforeEach
    void open()
    {
        entityManager = entityManagerFactory.createEntityManager();
        entityManager.getTransaction().begin();
        repository = new JpaGroupEnrollmentRepository(entityManager);

        // The schema has foreign keys from group_enrollment to the student and
        // the group, so each test creates the real rows it references.
        periodId = ((Number) entityManager.createNativeQuery(
                "insert into period (academic_year, term, period_type, period_count) "
                        + "values ('9999-9999', 1, 'TRIMESTER', 3) returning id")
                .getSingleResult()).longValue();
    }

    @AfterEach
    void close()
    {
        if (entityManager.getTransaction().isActive()) entityManager.getTransaction().rollback();
        entityManager.close();
    }

    @Test
    void savesAndReadsBackEnrollment()
    {
        long studentId = student();
        UUID groupId = studentGroup();

        GroupEnrollment created = repository.save(
                GroupEnrollment.create(studentId, groupId, periodId));
        entityManager.flush();

        GroupEnrollment found = repository.findById(created.id()).orElseThrow();
        assertEquals(studentId, found.studentId());
        assertEquals(groupId, found.groupId());
        assertEquals(periodId, found.academicPeriodId());
        assertTrue(repository.exists(studentId, groupId, periodId));
    }

    @Test
    void findsByGroupAndPeriodOldestFirst()
    {
        long firstStudent = student();
        long secondStudent = student();
        UUID groupId = studentGroup();
        UUID otherGroup = studentGroup();

        GroupEnrollment later = repository.save(new GroupEnrollment(UUID.randomUUID(),
                secondStudent, groupId, periodId, Instant.parse("2026-12-04T10:00:00Z"), null));
        GroupEnrollment earlier = repository.save(new GroupEnrollment(UUID.randomUUID(),
                firstStudent, groupId, periodId, Instant.parse("2026-12-04T09:00:00Z"), null));
        repository.save(new GroupEnrollment(UUID.randomUUID(),
                firstStudent, otherGroup, periodId, Instant.parse("2026-12-04T08:00:00Z"), null));
        entityManager.flush();

        List<GroupEnrollment> found = repository.findByGroupAndPeriod(groupId, periodId);

        assertEquals(List.of(earlier.id(), later.id()),
                found.stream().map(GroupEnrollment::id).toList());
    }

    @Test
    void deleteRemovesEnrollment()
    {
        GroupEnrollment created = repository.save(
                GroupEnrollment.create(student(), studentGroup(), periodId));

        repository.delete(created.id());

        assertTrue(repository.findById(created.id()).isEmpty());
    }

    @Test
    void databaseRejectsDirectDuplicateInsert()
    {
        long studentId = student();
        UUID groupId = studentGroup();

        repository.save(GroupEnrollment.create(studentId, groupId, periodId));
        entityManager.flush();

        repository.save(GroupEnrollment.create(studentId, groupId, periodId));
        assertThrows(PersistenceException.class, () -> entityManager.flush());
    }

    @Test
    void databaseRejectsUnknownGroup()
    {
        repository.save(GroupEnrollment.create(student(), UUID.randomUUID(), periodId));

        assertThrows(PersistenceException.class, () -> entityManager.flush());
    }

    @Test
    void databaseRejectsUnknownStudent()
    {
        repository.save(GroupEnrollment.create(999_999_999L, studentGroup(), periodId));

        assertThrows(PersistenceException.class, () -> entityManager.flush());
    }

    @Test
    void listByGroupAndPeriodExcludesLeftEnrollments()
    {
        UUID groupId = studentGroup();
        long currentStudent = student();
        long leftStudent = student();

        repository.save(GroupEnrollment.create(currentStudent, groupId, periodId));
        repository.save(new GroupEnrollment(UUID.randomUUID(), leftStudent, groupId,
                periodId, Instant.parse("2026-12-04T09:00:00Z"),
                Instant.parse("2026-12-05T10:00:00Z")));
        entityManager.flush();

        assertEquals(1, repository.findByGroupAndPeriod(groupId, periodId).size());
        assertEquals(currentStudent,
                repository.findByGroupAndPeriod(groupId, periodId).get(0).studentId());
    }

    @Test
    void listAllByGroupAndPeriodIncludesLeftEnrollments()
    {
        UUID groupId = studentGroup();
        long currentStudent = student();
        long leftStudent = student();

        repository.save(GroupEnrollment.create(currentStudent, groupId, periodId));
        repository.save(new GroupEnrollment(UUID.randomUUID(), leftStudent, groupId,
                periodId, Instant.parse("2026-12-04T09:00:00Z"),
                Instant.parse("2026-12-05T10:00:00Z")));
        entityManager.flush();

        assertEquals(2, repository.findAllByGroupAndPeriod(groupId, periodId).size());
    }

    @Test
    void leftEnrollmentRemainsReadable()
    {
        UUID groupId = studentGroup();
        Instant entered = Instant.parse("2026-12-04T09:00:00Z");
        GroupEnrollment created = repository.save(new GroupEnrollment(UUID.randomUUID(),
                student(), groupId, periodId, entered, null));
        entityManager.flush();
        entityManager.clear();

        repository.save(new GroupEnrollment(created.id(), created.studentId(), created.groupId(),
                created.academicPeriodId(), created.enrolledAt(),
                entered.plusSeconds(3600)));
        entityManager.flush();
        entityManager.clear();

        GroupEnrollment found = repository.findById(created.id()).orElseThrow();
        assertNotNull(found.leftAt());
        assertFalse(found.isCurrent());
    }

    private long student()
    {
        Number personId = (Number) entityManager.createNativeQuery("""
                        insert into app_user (email, last_name, first_name, role)
                        values ('student-' || nextval('app_user_id_seq') || '@test.local',
                                'Test', 'Student', 'STUDENT')
                        returning id
                        """)
                .getSingleResult();
        long id = personId.longValue();
        entityManager.createNativeQuery(
                        "insert into student (id, registration_number) values (?, ?)")
                .setParameter(1, id)
                .setParameter(2, "REG-" + id)
                .executeUpdate();
        return id;
    }

    private UUID studentGroup()
    {
        UUID id = UUID.randomUUID();
        entityManager.createNativeQuery("""
                        insert into student_group
                            (id, code, name, owning_unit_id, academic_period_id)
                        values (?, ?, ?, ?, ?)
                        """)
                .setParameter(1, id)
                .setParameter(2, "G-" + id.toString().substring(0, 8))
                .setParameter(3, "Test group " + id.toString().substring(0, 8))
                .setParameter(4, "test-unit")
                .setParameter(5, periodId)
                .executeUpdate();
        return id;
    }
}
