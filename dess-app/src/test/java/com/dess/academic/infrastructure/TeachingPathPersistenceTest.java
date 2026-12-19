package com.dess.academic.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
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

import com.dess.PostgresTestImage;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.domain.TeachingAssignment;
import com.dess.academic.domain.TeachingPattern;
import com.dess.academic.domain.TeachingSession;
import com.dess.academic.domain.TeachingSessionStatus;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import jakarta.persistence.PersistenceException;

/** PostgreSQL persistence of the teaching path: offering, teachers and sessions. */
@Tag("container")
@Testcontainers(disabledWithoutDocker = true)
class TeachingPathPersistenceTest
{
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(PostgresTestImage.NAME)
            .withDatabaseName("dess_test")
            .withUsername("dess")
            .withPassword("dess");

    private static EntityManagerFactory entityManagerFactory;

    private EntityManager entityManager;
    private JpaCourseOfferingRepository offerings;
    private JpaTeachingAssignmentRepository assignments;
    private JpaTeachingPatternRepository patterns;
    private JpaTeachingSessionRepository sessions;
    private long periodId;
    private UUID courseId;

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
        entityManagerFactory = Persistence.createEntityManagerFactory(
                "teachingPathTestPU", properties);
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
        offerings = new JpaCourseOfferingRepository(entityManager);
        assignments = new JpaTeachingAssignmentRepository(entityManager);
        patterns = new JpaTeachingPatternRepository(entityManager);
        sessions = new JpaTeachingSessionRepository(entityManager);

        periodId = ((Number) entityManager.createNativeQuery(
                "insert into period (academic_year, term, period_type, period_count) "
                        + "values ('9999-9999', 1, 'TRIMESTER', 3) returning id")
                .getSingleResult()).longValue();

        courseId = UUID.randomUUID();
        entityManager.createNativeQuery(
                        "insert into course (id, code, title, active) values (?, ?, ?, true)")
                .setParameter(1, courseId)
                .setParameter(2, "C-" + courseId.toString().substring(0, 8))
                .setParameter(3, "Test course")
                .executeUpdate();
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
    void storesAnOfferingWithItsGroupsInOrder()
    {
        StudentGroup first = insertGroup("G1");
        StudentGroup second = insertGroup("G2");
        CourseOffering offering = CourseOffering.create(courseId, periodId,
                List.of(first, second));

        offerings.save(offering);
        entityManager.flush();
        entityManager.clear();

        CourseOffering found = offerings.findById(offering.id()).orElseThrow();
        assertEquals(courseId, found.courseId());
        assertEquals(periodId, found.academicPeriodId());
        assertEquals(List.of(first.id(), second.id()), found.groupIds());
        List<CourseOffering> byPeriod = offerings.findByPeriod(periodId);
        assertEquals(1, byPeriod.size());
        assertEquals(offering.id(), byPeriod.get(0).id());
        assertEquals(offering.groupIds(), byPeriod.get(0).groupIds());
    }

    @Test
    void databaseRejectsTheSameGroupTwiceInAnOffering()
    {
        StudentGroup group = insertGroup("G1");
        CourseOffering offering = CourseOffering.create(courseId, periodId, List.of(group));
        offerings.save(offering);
        entityManager.flush();

        assertThrows(PersistenceException.class, () -> entityManager.createNativeQuery(
                        "insert into course_offering_group "
                                + "(course_offering_id, group_id, position) values (?, ?, ?)")
                .setParameter(1, offering.id())
                .setParameter(2, group.id())
                .setParameter(3, 1)
                .executeUpdate());
    }

    @Test
    void storesAnAssignmentAndRejectsADuplicate()
    {
        CourseOffering offering = insertOffering();
        TeachingAssignment assignment = assignments.save(
                TeachingAssignment.create(offering.id(), 7L));
        entityManager.flush();
        entityManager.clear();

        List<TeachingAssignment> stored = assignments.findByOffering(offering.id());
        assertEquals(1, stored.size());
        assertEquals(assignment.id(), stored.get(0).id());
        assertEquals(7L, stored.get(0).teacherPersonId());

        assignments.save(TeachingAssignment.create(offering.id(), 7L));
        assertThrows(PersistenceException.class, entityManager::flush);
    }

    @Test
    void storesASessionAndFindsItByDay()
    {
        CourseOffering offering = insertOffering();
        TeachingSession session = TeachingSession.create(offering.id(), UUID.randomUUID(),
                OffsetDateTime.parse("2026-11-23T09:00:00Z"),
                OffsetDateTime.parse("2026-11-23T10:00:00Z"),
                "admin@example.com");

        sessions.save(session);
        entityManager.flush();
        entityManager.clear();

        TeachingSession found = sessions.findById(session.id()).orElseThrow();
        assertEquals(session.startsAt(), found.startsAt());
        assertEquals(session.endsAt(), found.endsAt());
        assertEquals(TeachingSessionStatus.ACTIVE, found.status());
        assertEquals("admin@example.com", found.createdBy());
        List<TeachingSession> byOffering = sessions.findByOffering(offering.id());
        assertEquals(1, byOffering.size());
        assertEquals(session.id(), byOffering.get(0).id());
        List<TeachingSession> byDay = sessions.findByDay(LocalDate.of(2026, 11, 23));
        assertEquals(1, byDay.size());
        assertEquals(session.id(), byDay.get(0).id());
    }

    @Test
    void storesAPatternAndLinksItsGeneratedSessions()
    {
        CourseOffering offering = insertOffering();
        TeachingPattern pattern = TeachingPattern.create(offering.id(), UUID.randomUUID(),
                DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0),
                "admin@example.com");

        patterns.save(pattern);
        entityManager.flush();
        entityManager.clear();

        TeachingPattern found = patterns.findById(pattern.id()).orElseThrow();
        assertEquals(offering.id(), found.courseOfferingId());
        assertEquals(DayOfWeek.MONDAY, found.dayOfWeek());
        assertEquals(LocalTime.of(9, 0), found.startTime());
        assertEquals(LocalTime.of(10, 0), found.endTime());
        assertEquals(pattern.createdBy(), found.createdBy());
        // The creation instant is a system clock value rounded by PostgreSQL to
        // the microsecond; the other fields carry the persisted meaning.
        assertTrue(found.createdAt() != null);
        assertEquals(List.of(pattern.id()),
                patterns.findByOffering(offering.id()).stream()
                        .map(TeachingPattern::id).toList());

        TeachingSession session = TeachingSession.create(offering.id(), pattern.roomId(),
                OffsetDateTime.parse("2026-11-02T09:00:00Z"),
                OffsetDateTime.parse("2026-11-02T10:00:00Z"),
                "admin@example.com", pattern.id());
        sessions.save(session);
        entityManager.flush();
        entityManager.clear();

        assertEquals(pattern.id(),
                sessions.findById(session.id()).orElseThrow().patternId());
        List<TeachingSession> byPattern = sessions.findByPattern(pattern.id());
        assertEquals(1, byPattern.size());
        assertEquals(session.id(), byPattern.get(0).id());
    }

    @Test
    void storesTheCancellationAuditTrail()
    {
        CourseOffering offering = insertOffering();
        TeachingSession session = TeachingSession.create(offering.id(), UUID.randomUUID(),
                OffsetDateTime.parse("2026-11-23T09:00:00Z"),
                OffsetDateTime.parse("2026-11-23T10:00:00Z"),
                "admin@example.com");
        sessions.save(session);
        entityManager.flush();

        TeachingSession cancelled = session.cancelled("manager@example.com",
                OffsetDateTime.parse("2026-11-20T12:00:00Z"));
        sessions.save(cancelled);
        entityManager.flush();
        entityManager.clear();

        TeachingSession found = sessions.findById(session.id()).orElseThrow();
        assertEquals(TeachingSessionStatus.CANCELLED, found.status());
        assertEquals("manager@example.com", found.cancelledBy());
        assertEquals(OffsetDateTime.parse("2026-11-20T12:00:00Z"), found.cancelledAt());
    }

    @Test
    void storesAMovedSessionInItsNewRoomAndRange()
    {
        CourseOffering offering = insertOffering();
        UUID originalRoom = UUID.randomUUID();
        UUID newRoom = UUID.randomUUID();
        TeachingSession session = TeachingSession.create(offering.id(), originalRoom,
                OffsetDateTime.parse("2026-11-23T09:00:00Z"),
                OffsetDateTime.parse("2026-11-23T10:00:00Z"),
                "admin@example.com");
        sessions.save(session);
        entityManager.flush();

        TeachingSession moved = session.movedTo(newRoom,
                OffsetDateTime.parse("2026-11-24T14:00:00Z"),
                OffsetDateTime.parse("2026-11-24T16:00:00Z"));
        sessions.save(moved);
        entityManager.flush();
        entityManager.clear();

        TeachingSession found = sessions.findById(session.id()).orElseThrow();
        assertEquals(newRoom, found.roomId());
        assertEquals(moved.startsAt(), found.startsAt());
        assertEquals(moved.endsAt(), found.endsAt());
        assertEquals(session.createdBy(), found.createdBy());
        assertTrue(sessions.findByDay(LocalDate.of(2026, 11, 23)).isEmpty());
        assertEquals(1, sessions.findByDay(LocalDate.of(2026, 11, 24)).size());
    }

    @Test
    void databaseRejectsASessionWithAnEmptyRange()
    {
        CourseOffering offering = insertOffering();
        OffsetDateTime start = OffsetDateTime.parse("2026-11-23T09:00:00Z");

        assertThrows(PersistenceException.class, () -> entityManager.createNativeQuery(
                        "insert into teaching_session "
                                + "(id, course_offering_id, room_id, starts_at, ends_at, "
                                + "status, created_by) values (?, ?, ?, ?, ?, 'ACTIVE', ?)")
                .setParameter(1, UUID.randomUUID())
                .setParameter(2, offering.id())
                .setParameter(3, UUID.randomUUID())
                .setParameter(4, Timestamp.from(start.toInstant()))
                .setParameter(5, Timestamp.from(start.toInstant()))
                .setParameter(6, "admin@example.com")
                .executeUpdate());
    }

    private CourseOffering insertOffering()
    {
        CourseOffering offering = CourseOffering.create(courseId, periodId,
                List.of(insertGroup("G1")));
        offerings.save(offering);
        entityManager.flush();
        return offering;
    }

    private StudentGroup insertGroup(String code)
    {
        StudentGroup group = new StudentGroup(code, "Group " + code, "unit-1", periodId);
        entityManager.createNativeQuery(
                        "insert into student_group "
                                + "(id, code, name, owning_unit_id, academic_period_id) "
                                + "values (?, ?, ?, ?, ?)")
                .setParameter(1, group.id())
                .setParameter(2, group.code())
                .setParameter(3, group.name())
                .setParameter(4, group.owningUnitId())
                .setParameter(5, periodId)
                .executeUpdate();
        return group;
    }
}
