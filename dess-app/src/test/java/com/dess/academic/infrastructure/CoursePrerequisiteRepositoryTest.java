package com.dess.academic.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Instant;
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
import com.dess.academic.domain.CoursePrerequisite;

/** Integration tests of the prerequisite repository against PostgreSQL. */
@Tag("container")
@Testcontainers(disabledWithoutDocker = true)
class CoursePrerequisiteRepositoryTest
{
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(PostgresTestImage.NAME)
            .withDatabaseName("dess_test")
            .withUsername("dess")
            .withPassword("dess");

    private static EntityManagerFactory entityManagerFactory;

    private EntityManager entityManager;
    private JpaCourseRepository courses;
    private JpaCoursePrerequisiteRepository prerequisites;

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
        prerequisites = new JpaCoursePrerequisiteRepository(entityManager);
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
    void savesAndFindsAPrerequisite()
    {
        Course course = courses.save(Course.create("INF201", "Bases de données"));
        Course required = courses.save(Course.create("INF101", "Algorithmique"));

        prerequisites.save(CoursePrerequisite.create(course.id(), required.id(),
                new BigDecimal("10.50")));
        entityManager.flush();
        entityManager.clear();

        CoursePrerequisite found = prerequisites.find(course.id(), required.id()).orElseThrow();

        assertEquals(course.id(), found.courseId());
        assertEquals(required.id(), found.requiredCourseId());
        assertEquals(0, new BigDecimal("10.50").compareTo(found.minimumGrade()));
        assertNotNull(found.createdAt());
    }

    @Test
    void listsEveryEdgeOfACourse()
    {
        Course course = courses.save(Course.create("INF201", "Bases de données"));
        Course first = courses.save(Course.create("INF101", "Algorithmique"));
        Course second = courses.save(Course.create("MATH101", "Mathématiques"));

        prerequisites.save(CoursePrerequisite.create(course.id(), first.id(), BigDecimal.TEN));
        prerequisites.save(CoursePrerequisite.create(course.id(), second.id(), BigDecimal.TEN));
        prerequisites.save(CoursePrerequisite.create(first.id(), second.id(), BigDecimal.TEN));
        entityManager.flush();
        entityManager.clear();

        assertEquals(2, prerequisites.findByCourse(course.id()).size());
        assertEquals(3, prerequisites.findAll().size());
    }

    @Test
    void deletesAPrerequisite()
    {
        Course course = courses.save(Course.create("INF201", "Bases de données"));
        Course required = courses.save(Course.create("INF101", "Algorithmique"));
        CoursePrerequisite prerequisite = prerequisites.save(CoursePrerequisite.create(
                course.id(), required.id(), BigDecimal.TEN));
        entityManager.flush();

        prerequisites.delete(prerequisite);
        entityManager.flush();
        entityManager.clear();

        assertTrue(prerequisites.find(course.id(), required.id()).isEmpty());
    }

    @Test
    void databaseRejectsASelfReference()
    {
        Course course = courses.save(Course.create("INF101", "Algorithmique"));
        entityManager.flush();

        entityManager.persist(new CoursePrerequisiteEntity(course.id(), course.id(),
                BigDecimal.TEN, Instant.now()));

        assertThrows(PersistenceException.class, () -> entityManager.flush());
    }

    @Test
    void databaseRejectsAnUnknownRequiredCourse()
    {
        Course course = courses.save(Course.create("INF101", "Algorithmique"));
        entityManager.flush();

        entityManager.persist(new CoursePrerequisiteEntity(course.id(), UUID.randomUUID(),
                BigDecimal.TEN, Instant.now()));

        assertThrows(PersistenceException.class, () -> entityManager.flush());
    }

    @Test
    void databaseRejectsANegativeGrade()
    {
        Course course = courses.save(Course.create("INF201", "Bases de données"));
        Course required = courses.save(Course.create("INF101", "Algorithmique"));
        entityManager.flush();

        entityManager.persist(new CoursePrerequisiteEntity(course.id(), required.id(),
                new BigDecimal("-1"), Instant.now()));

        assertThrows(PersistenceException.class, () -> entityManager.flush());
    }

    @Test
    void databaseRejectsADuplicatePair()
    {
        Course course = courses.save(Course.create("INF201", "Bases de données"));
        Course required = courses.save(Course.create("INF101", "Algorithmique"));
        entityManager.flush();

        entityManager.persist(new CoursePrerequisiteEntity(course.id(), required.id(),
                BigDecimal.TEN, Instant.now()));
        entityManager.flush();
        entityManager.clear();

        entityManager.persist(new CoursePrerequisiteEntity(course.id(), required.id(),
                BigDecimal.TEN, Instant.now()));

        assertThrows(PersistenceException.class, () -> entityManager.flush());
    }

    @Test
    void findsNothingForAnUnknownPair()
    {
        assertTrue(prerequisites.find(UUID.randomUUID(), UUID.randomUUID()).isEmpty());
        assertEquals(List.of(), prerequisites.findByCourse(UUID.randomUUID()));
    }
}
