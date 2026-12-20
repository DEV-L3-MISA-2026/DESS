package com.dess.journey;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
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
import com.dess.academic.application.AddProgramVersionModuleCommand;
import com.dess.academic.application.CreateCourseCommand;
import com.dess.academic.application.CreateCourseOfferingCommand;
import com.dess.academic.application.CreatePeriodCommand;
import com.dess.academic.application.CreateProgramCommand;
import com.dess.academic.application.CreateProgramVersionCommand;
import com.dess.academic.application.EnrollStudentCommand;
import com.dess.academic.application.impl.CourseOfferingServiceImpl;
import com.dess.academic.application.impl.CoursePrerequisiteServiceImpl;
import com.dess.academic.application.impl.CourseServiceImpl;
import com.dess.academic.application.impl.GroupEnrollmentServiceImpl;
import com.dess.academic.application.impl.PeriodServiceImpl;
import com.dess.academic.application.impl.ProgramEnrollmentServiceImpl;
import com.dess.academic.application.impl.ProgramServiceImpl;
import com.dess.academic.application.impl.ProgramVersionCurriculumServiceImpl;
import com.dess.academic.application.impl.TeachingAssignmentServiceImpl;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.AcademicProgram;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.ProgramEnrollment;
import com.dess.academic.domain.ProgramVersion;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.infrastructure.JpaCourseOfferingRepository;
import com.dess.academic.infrastructure.JpaCoursePrerequisiteRepository;
import com.dess.academic.infrastructure.JpaCourseRepository;
import com.dess.academic.infrastructure.JpaGroupEnrollmentRepository;
import com.dess.academic.infrastructure.JpaPeriodRepository;
import com.dess.academic.infrastructure.JpaProgramEnrollmentRepository;
import com.dess.academic.infrastructure.JpaProgramRepository;
import com.dess.academic.infrastructure.JpaProgramVersionModuleRepository;
import com.dess.academic.infrastructure.JpaProgramVersionRepository;
import com.dess.academic.infrastructure.JpaTeachingAssignmentRepository;
import com.dess.academic.infrastructure.StudentGroupRepository;
import com.dess.assessment.application.CreateAssessmentCommand;
import com.dess.assessment.application.CreateRetakeCommand;
import com.dess.assessment.application.ProgramAverage;
import com.dess.assessment.application.ProgramAverageLine;
import com.dess.assessment.application.ProgramAverageService;
import com.dess.assessment.application.ProgramAverageStatus;
import com.dess.assessment.application.RecordResultCommand;
import com.dess.assessment.application.impl.AssessmentServiceImpl;
import com.dess.assessment.application.impl.EligibilityServiceImpl;
import com.dess.assessment.application.impl.ExamSessionServiceImpl;
import com.dess.assessment.application.impl.ProgramAverageServiceImpl;
import com.dess.assessment.application.impl.ResultServiceImpl;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.ResultStatus;
import com.dess.assessment.infrastructure.JpaAssessmentRepository;
import com.dess.assessment.infrastructure.JpaResultCorrectionRepository;
import com.dess.assessment.infrastructure.JpaResultDeliveryRepository;
import com.dess.assessment.infrastructure.JpaResultPublicationRepository;
import com.dess.assessment.infrastructure.JpaResultRepository;
import com.dess.assessment.infrastructure.persistence.JpaExamSessionRepository;
import com.dess.assessment.infrastructure.persistence.JpaSeatAssignmentRepository;
import com.dess.people.application.CreateStudentCommand;
import com.dess.people.application.impl.PeopleServiceImpl;
import com.dess.people.domain.StudentProfile;
import com.dess.people.infrastructure.persistence.JpaPersonRepository;
import com.dess.people.infrastructure.persistence.JpaStudentRepository;
import com.dess.people.infrastructure.persistence.JpaTeacherRepository;
import com.dess.scheduling.application.impl.BookingServiceImpl;
import com.dess.scheduling.application.impl.RoomServiceImpl;
import com.dess.scheduling.domain.Room;
import com.dess.scheduling.infrastructure.persistence.JpaBookingRepository;
import com.dess.scheduling.infrastructure.persistence.JpaBookingSlotRepository;
import com.dess.scheduling.infrastructure.persistence.JpaRoomRepository;
import com.dess.shared.i18n.Messages;

/**
 * @brief ASM-1: the program average service reads real data on PostgreSQL.
 *
 * <p>Course A (4 credits) has a normal exam and a retake, course B (2 credits) an exam marked
 * on 10, and course B also has an exam limited to another group. The rules themselves are
 * tested with known values in {@code ProgramAverageRulesTest}; this test proves the data are
 * gathered right: credits from the curriculum, retakes folded into their exam, the group
 * filter, and withdrawn students left out.</p>
 */
@Tag("container")
@Testcontainers(disabledWithoutDocker = true)
class ProgramAverageIntegrationTest
{
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(PostgresTestImage.NAME)
            .withDatabaseName("dess_test")
            .withUsername("dess")
            .withPassword("dess");

    private static EntityManagerFactory entityManagerFactory;

    private EntityManager entityManager;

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
        entityManagerFactory = Persistence.createEntityManagerFactory("mvpJourneyTestPU",
                properties);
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
        Messages.use(Locale.ENGLISH);
        entityManager = entityManagerFactory.createEntityManager();
        entityManager.getTransaction().begin();
    }

    @AfterEach
    void close()
    {
        if (entityManager.getTransaction().isActive())
        {
            entityManager.getTransaction().rollback();
        }
        entityManager.close();
        Messages.clear();
    }

    @Test
    void averagesFoldRetakesWeighCreditsAndSkipOtherGroupsAndWithdrawnStudents()
    {
        JpaCourseRepository courseRepository = new JpaCourseRepository(entityManager);
        JpaPeriodRepository periodRepository = new JpaPeriodRepository(entityManager);
        JpaCourseOfferingRepository offeringRepository =
                new JpaCourseOfferingRepository(entityManager);
        JpaRoomRepository roomRepository = new JpaRoomRepository(entityManager);
        JpaAssessmentRepository assessmentRepository = new JpaAssessmentRepository(entityManager);
        JpaProgramVersionRepository versionRepository =
                new JpaProgramVersionRepository(entityManager);
        StudentGroupRepository groups = new StudentGroupRepository(entityManager);

        var people = new PeopleServiceImpl(new JpaPersonRepository(entityManager),
                new JpaStudentRepository(entityManager), new JpaTeacherRepository(entityManager));
        var periods = new PeriodServiceImpl(periodRepository, () -> java.util.Optional.of("unit-1"));
        var courses = new CourseServiceImpl(courseRepository);
        var groupEnrollments = new GroupEnrollmentServiceImpl(
                new JpaGroupEnrollmentRepository(entityManager), people, groups);
        var programs = new ProgramServiceImpl(new JpaProgramRepository(entityManager),
                versionRepository);
        var curriculum = new ProgramVersionCurriculumServiceImpl(versionRepository,
                new JpaProgramVersionModuleRepository(entityManager), courseRepository);
        var programEnrollments = new ProgramEnrollmentServiceImpl(
                new JpaProgramEnrollmentRepository(entityManager), programs, people);
        var assignments = new TeachingAssignmentServiceImpl(
                new JpaTeachingAssignmentRepository(entityManager), offeringRepository, people);
        var offerings = new CourseOfferingServiceImpl(offeringRepository, courseRepository,
                periodRepository, groups, assignments, groupEnrollments);
        var rooms = new RoomServiceImpl(roomRepository);
        var bookings = new BookingServiceImpl(new JpaBookingRepository(entityManager),
                new JpaBookingSlotRepository(entityManager), roomRepository);
        var examSessionRepository = new JpaExamSessionRepository(entityManager);
        var assessments = new AssessmentServiceImpl(assessmentRepository,
                new JpaResultRepository(entityManager), courses, id -> java.util.Optional.empty(),
                examSessionRepository);
        var eligibility = new EligibilityServiceImpl(assessmentRepository, people,
                groupEnrollments, new JpaResultRepository(entityManager),
                new CoursePrerequisiteServiceImpl(
                        new JpaCoursePrerequisiteRepository(entityManager), courseRepository));
        var results = new ResultServiceImpl(new JpaResultRepository(entityManager),
                assessmentRepository, eligibility, new JpaResultCorrectionRepository(entityManager),
                new JpaResultPublicationRepository(entityManager),
                new JpaResultDeliveryRepository(entityManager));
        var examSessions = new ExamSessionServiceImpl(examSessionRepository, bookings, rooms,
                people, new JpaSeatAssignmentRepository(entityManager));
        ProgramAverageService averages = new ProgramAverageServiceImpl(curriculum,
                programEnrollments, groupEnrollments, assessments, results, programs);

        // Program version with two modules: A = 4 credits, B = 2 credits.
        Course courseA = courses.create(new CreateCourseCommand("AVG-A", "Course A"));
        Course courseB = courses.create(new CreateCourseCommand("AVG-B", "Course B"));
        AcademicPeriod period = periods.create(new CreatePeriodCommand("2026-2027", 1));
        AcademicProgram program = programs.create(new CreateProgramCommand("AVG", "Average",
                List.of(period.id())));
        programs.activate(program.id());
        ProgramVersion version = programs.createVersion(new CreateProgramVersionCommand(
                program.id(), "2026", LocalDate.of(2026, 9, 1), LocalDate.of(2027, 6, 30),
                period.id()));
        curriculum.addModule(new AddProgramVersionModuleCommand(version.id(), courseA.id(), 4));
        curriculum.addModule(new AddProgramVersionModuleCommand(version.id(), courseB.id(), 2));
        programs.activateVersion(version.id());

        StudentGroup group = groups.save(new StudentGroup("AVG-G", "Group G", "unit-1",
                period.id()));
        StudentGroup otherGroup = groups.save(new StudentGroup("AVG-H", "Group H", "unit-1",
                period.id()));
        offerings.create(new CreateCourseOfferingCommand(courseA.id(), period.id(),
                List.of(group.id())));
        offerings.create(new CreateCourseOfferingCommand(courseB.id(), period.id(),
                List.of(group.id())));

        long first = student(people, programEnrollments, groupEnrollments, version, group,
                period, "001");
        long second = student(people, programEnrollments, groupEnrollments, version, group,
                period, "002");
        long withdrawn = student(people, programEnrollments, groupEnrollments, version, group,
                period, "003");
        ProgramEnrollment toWithdraw = programEnrollments.listByStudent(withdrawn).get(0);
        programEnrollments.withdraw(toWithdraw.id(), LocalDate.of(2026, 12, 1));

        Assessment examA = assessments.create(new CreateAssessmentCommand(courseA.id(),
                "Exam A", AssessmentType.EXAM, new BigDecimal("20"), 120));
        Assessment examB = assessments.create(new CreateAssessmentCommand(courseB.id(),
                "Exam B", AssessmentType.EXAM, new BigDecimal("10"), 60));
        assessmentRepository.save(Assessment.create(courseB.id(), otherGroup.id(),
                "Exam B, group H only", AssessmentType.EXAM, new BigDecimal("20"), 60));
        Room room = rooms.create("AVG-R", "Room AVG", 40);
        ExamSession sessionA = examSessions.create(examA.id(), room.id(),
                OffsetDateTime.parse("2027-01-10T09:00:00Z"),
                OffsetDateTime.parse("2027-01-10T11:00:00Z"), List.of(), "avg@example.org");
        Assessment retakeA = assessments.createRetake(new CreateRetakeCommand(examA.id(),
                "Retake A", AssessmentType.EXAM, new BigDecimal("20"), 120));
        entityManager.flush();

        // First student: A = 6, retake A = 14, B = 5/10 -> lines 14 (retake) and 10.
        record(results, examA, sessionA, first, "6", ResultStatus.SCORED);
        record(results, retakeA, null, first, "14", ResultStatus.SCORED);
        record(results, examB, null, first, "5", ResultStatus.SCORED);
        // Second student: A absent, B not entered yet.
        record(results, examA, sessionA, second, null, ResultStatus.ABSENT);
        entityManager.flush();

        List<ProgramAverage> all = averages.forProgramVersion(version.id());

        assertEquals(List.of(first, second),
                all.stream().map(ProgramAverage::studentPersonId).toList(),
                "the withdrawn student is left out");

        ProgramAverage complete = all.get(0);
        assertEquals(ProgramAverageStatus.COMPLETE, complete.status());
        // (14 x 4 + 10 x 2) / 6 = 76 / 6
        assertEquals(new BigDecimal("12.6666666667"), complete.average());
        assertEquals(List.of("Exam A", "Exam B"),
                complete.lines().stream().map(ProgramAverageLine::title).toList(),
                "the retake is folded into exam A and the group H exam does not count");
        assertTrue(complete.lines().get(0).fromRetake());
        assertEquals(6, complete.countedCredits());

        ProgramAverage incomplete = averages.forStudent(version.id(), second);
        assertEquals(ProgramAverageStatus.INCOMPLETE, incomplete.status());
        assertNull(incomplete.average());
        assertEquals(1, incomplete.missingCount());
        assertEquals(0, BigDecimal.ZERO.compareTo(incomplete.lines().get(0).gradeOn20()),
                "an absent counts as 0");
    }

    private static long student(PeopleServiceImpl people,
                                ProgramEnrollmentServiceImpl programEnrollments,
                                GroupEnrollmentServiceImpl groupEnrollments,
                                ProgramVersion version, StudentGroup group,
                                AcademicPeriod period, String number)
    {
        StudentProfile student = people.createStudent(new CreateStudentCommand(
                "avg" + number + "@example.org", "Student", "Avg " + number, "AVG-" + number));
        programEnrollments.enroll(new EnrollStudentCommand(student.personId(), version.id(),
                LocalDate.of(2026, 9, 1), null));
        groupEnrollments.enroll(student.personId(), group.id(), period.id());
        return student.personId();
    }

    private static void record(ResultServiceImpl results, Assessment assessment,
                               ExamSession session, long student, String score,
                               ResultStatus status)
    {
        UUID sessionId = session == null ? null : session.id();
        results.recordResult(new RecordResultCommand(assessment.id(), sessionId, student,
                score == null ? null : new BigDecimal(score), status, "avg@example.org"));
    }
}
