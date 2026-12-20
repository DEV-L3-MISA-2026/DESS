package com.dess.journey;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.dess.PostgresTestImage;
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
import com.dess.academic.application.impl.TeachingAssignmentServiceImpl;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.AcademicProgram;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.ProgramVersion;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.infrastructure.JpaCourseOfferingRepository;
import com.dess.academic.infrastructure.JpaCoursePrerequisiteRepository;
import com.dess.academic.infrastructure.JpaCourseRepository;
import com.dess.academic.infrastructure.JpaGroupEnrollmentRepository;
import com.dess.academic.infrastructure.JpaPeriodRepository;
import com.dess.academic.infrastructure.JpaProgramEnrollmentRepository;
import com.dess.academic.infrastructure.JpaProgramRepository;
import com.dess.academic.infrastructure.JpaProgramVersionRepository;
import com.dess.academic.infrastructure.JpaTeachingAssignmentRepository;
import com.dess.academic.infrastructure.StudentGroupRepository;
import com.dess.assessment.application.CreateAssessmentCommand;
import com.dess.assessment.application.ResultSheetImportService;
import com.dess.assessment.application.ResultSheetLine;
import com.dess.assessment.application.ResultSheetReport;
import com.dess.assessment.application.impl.AssessmentServiceImpl;
import com.dess.assessment.application.impl.EligibilityServiceImpl;
import com.dess.assessment.application.impl.ExamSessionServiceImpl;
import com.dess.assessment.application.impl.ResultBatchServiceImpl;
import com.dess.assessment.application.impl.ResultServiceImpl;
import com.dess.assessment.application.impl.ResultSheetImportServiceImpl;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.infrastructure.JpaAssessmentRepository;
import com.dess.assessment.infrastructure.JpaResultCorrectionRepository;
import com.dess.assessment.infrastructure.JpaResultDeliveryRepository;
import com.dess.assessment.infrastructure.JpaResultPublicationRepository;
import com.dess.assessment.infrastructure.JpaResultRepository;
import com.dess.assessment.infrastructure.persistence.JpaExamSessionRepository;
import com.dess.assessment.infrastructure.persistence.JpaSeatAssignmentRepository;
import com.dess.people.application.CreateStudentCommand;
import com.dess.people.application.PeopleService;
import com.dess.people.application.StudentImportLine;
import com.dess.people.application.StudentImportReport;
import com.dess.people.application.StudentImportService;
import com.dess.people.application.impl.PeopleServiceImpl;
import com.dess.people.application.impl.StudentImportServiceImpl;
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
 * @brief QUA-5: both file imports, end to end on a real PostgreSQL.
 *
 * <p>The student import (PPL-1) and the result sheet import (ASM-2) run through their real
 * services and JPA repositories, from a fixture file in {@code src/test/resources/imports} to
 * the rows in the database. For each import: a valid file creates exactly its lines, an invalid
 * file is refused line by line with a reason and writes nothing, and importing again never
 * makes a silent duplicate. Valid files are tried in every format the import accepts: CSV,
 * XLSX (saved by a real spreadsheet library) and, for students, XML. The unit tests of each
 * service cover the rules in detail.</p>
 */
@Tag("container")
@Testcontainers(disabledWithoutDocker = true)
class ImportIntegrationTest
{
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(PostgresTestImage.NAME)
            .withDatabaseName("dess_test")
            .withUsername("dess")
            .withPassword("dess");

    private static EntityManagerFactory entityManagerFactory;

    private EntityManager entityManager;
    private PeopleService people;
    private StudentImportService studentImport;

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

    /** Each test runs in one transaction that is rolled back, so tests never see each other. */
    @BeforeEach
    void open()
    {
        Messages.use(Locale.ENGLISH);
        entityManager = entityManagerFactory.createEntityManager();
        entityManager.getTransaction().begin();
        people = new PeopleServiceImpl(new JpaPersonRepository(entityManager),
                new JpaStudentRepository(entityManager), new JpaTeacherRepository(entityManager));
        studentImport = new StudentImportServiceImpl(people);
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

    // ---------------------------------------------------------------- students (PPL-1)

    @ParameterizedTest
    @ValueSource(strings = {"students-valid.csv", "students-valid.xlsx", "students-valid.xml"})
    void validStudentFileCreatesEveryLineOnce(String file) throws IOException
    {
        long before = count("student");

        StudentImportReport report = studentImport.importStudents(fixture(file));
        entityManager.flush();

        assertTrue(report.imported());
        assertEquals(3, report.acceptedCount());
        assertEquals(before + 3, count("student"));
        assertEquals("Éloïse", entityManager.createNativeQuery("SELECT u.first_name "
                        + "FROM app_user u JOIN student s ON s.id = u.id "
                        + "WHERE s.registration_number = 'E2E-0001'").getSingleResult(),
                "accents survive the import");
    }

    @Test
    void invalidStudentFileIsRefusedLineByLineAndCreatesNobody() throws IOException
    {
        people.createStudent(new CreateStudentCommand("taken.e2e@example.org", "Taken",
                "Already", "E2E-TAKEN"));
        entityManager.flush();
        long before = count("student");

        StudentImportReport report = studentImport.importStudents(fixture("students-invalid.csv"));
        entityManager.flush();

        assertFalse(report.imported());
        assertEquals(List.of(3, 4, 5), refusedStudentLines(report),
                "missing name and bad email, duplicate of line 2, number already used");
        report.lines().stream().filter(line -> !line.accepted())
                .forEach(line -> assertFalse(line.problems().get(0).isBlank(),
                        "line " + line.lineNumber() + " explains why it is refused"));
        assertEquals(before, count("student"), "no partial import: line 2 is not created");
    }

    @Test
    void importingTheSameStudentFileTwiceMakesNoDuplicate() throws IOException
    {
        studentImport.importStudents(fixture("students-valid.csv"));
        entityManager.flush();
        long afterFirst = count("student");

        StudentImportReport again = studentImport.importStudents(fixture("students-valid.csv"));
        entityManager.flush();

        assertFalse(again.imported());
        assertEquals(3, again.refusedCount(), "every line is already a student");
        assertEquals(afterFirst, count("student"));
    }

    @Test
    void emailsThatDifferOnlyByCaseAreOneStudent() throws IOException
    {
        long before = count("student");

        StudentImportReport report = studentImport.importStudents(
                fixture("students-email-case.csv"));
        entityManager.flush();

        assertFalse(report.imported(), "the second line repeats the first address");
        assertEquals(List.of(3), refusedStudentLines(report));
        assertEquals(before, count("student"));
    }

    // ---------------------------------------------------------------- results (ASM-2)

    @ParameterizedTest
    @ValueSource(strings = {"grades-valid.csv", "grades-valid.xlsx"})
    void validResultSheetSavesOneResultPerCandidate(String file) throws IOException
    {
        Sheet sheet = examWithThreeCandidates();

        ResultSheetReport report = sheet.service.importSheet(sheet.sessionId,
                fixture(file), "e2e@example.org");
        entityManager.flush();

        assertTrue(report.imported());
        assertEquals(3, report.saved().size());
        assertEquals(3, countResults(sheet.assessmentId));
        assertEquals(new BigDecimal("15.50"), scoreOf(sheet.assessmentId, "E2E-G-001"));
        assertEquals("ABSENT", statusOf(sheet.assessmentId, "E2E-G-002"));
        assertEquals(new BigDecimal("12.00"), scoreOf(sheet.assessmentId, "E2E-G-003"));
    }

    @Test
    void invalidResultSheetIsRefusedLineByLineAndSavesNothing() throws IOException
    {
        Sheet sheet = examWithThreeCandidates();

        ResultSheetReport report = sheet.service.importSheet(sheet.sessionId,
                fixture("grades-invalid.csv"), "e2e@example.org");
        entityManager.flush();

        assertFalse(report.imported());
        List<Integer> refused = report.lines().stream().filter(line -> !line.accepted())
                .map(ResultSheetLine::lineNumber).toList();
        assertTrue(refused.containsAll(List.of(3, 4, 5, 6)),
                "score over 20, unknown word, not a candidate, repeated number: " + refused);
        report.lines().stream().filter(line -> !line.accepted())
                .forEach(line -> assertFalse(line.problems().get(0).isBlank(),
                        "line " + line.lineNumber() + " explains why it is refused"));
        assertEquals(0, countResults(sheet.assessmentId),
                "no partial import: the valid line 2 is not saved either");
    }

    @Test
    void importingTheSameResultSheetTwiceChangesNothing() throws IOException
    {
        Sheet sheet = examWithThreeCandidates();
        sheet.service.importSheet(sheet.sessionId, fixture("grades-valid.csv"), "e2e@example.org");
        entityManager.flush();

        ResultSheetReport again = sheet.service.importSheet(sheet.sessionId,
                fixture("grades-valid.csv"), "e2e@example.org");
        entityManager.flush();

        assertTrue(again.imported());
        assertEquals(0, again.saved().size());
        assertEquals(3, again.unchanged().size());
        assertEquals(3, countResults(sheet.assessmentId), "still one result per candidate");
    }

    // ---------------------------------------------------------------- set-up helpers

    private record Sheet(ResultSheetImportService service, UUID sessionId, UUID assessmentId)
    {
    }

    /**
     * Builds the academic chain eligibility needs, through the real services: three students
     * with an active program enrollment, in the group of the offering of the course, and one
     * exam session that lists them as candidates.
     */
    private Sheet examWithThreeCandidates()
    {
        JpaCourseRepository courseRepository = new JpaCourseRepository(entityManager);
        JpaPeriodRepository periodRepository = new JpaPeriodRepository(entityManager);
        JpaCourseOfferingRepository offeringRepository =
                new JpaCourseOfferingRepository(entityManager);
        JpaRoomRepository roomRepository = new JpaRoomRepository(entityManager);
        JpaAssessmentRepository assessmentRepository = new JpaAssessmentRepository(entityManager);
        StudentGroupRepository groups = new StudentGroupRepository(entityManager);

        var periods = new PeriodServiceImpl(periodRepository, () -> java.util.Optional.of("unit-1"));
        var courses = new CourseServiceImpl(courseRepository);
        var groupEnrollments = new GroupEnrollmentServiceImpl(
                new JpaGroupEnrollmentRepository(entityManager), people, groups);
        var programs = new ProgramServiceImpl(new JpaProgramRepository(entityManager),
                new JpaProgramVersionRepository(entityManager));
        var programEnrollments = new ProgramEnrollmentServiceImpl(
                new JpaProgramEnrollmentRepository(entityManager), programs, people);
        var assignments = new TeachingAssignmentServiceImpl(
                new JpaTeachingAssignmentRepository(entityManager), offeringRepository, people);
        var offerings = new CourseOfferingServiceImpl(offeringRepository, courseRepository,
                periodRepository, groups, assignments, groupEnrollments);
        var rooms = new RoomServiceImpl(roomRepository);
        var bookings = new BookingServiceImpl(new JpaBookingRepository(entityManager),
                new JpaBookingSlotRepository(entityManager), roomRepository);
        var assessments = new AssessmentServiceImpl(assessmentRepository,
                new JpaResultRepository(entityManager), courses);
        var eligibility = new EligibilityServiceImpl(assessmentRepository, people,
                groupEnrollments, new JpaResultRepository(entityManager),
                new CoursePrerequisiteServiceImpl(
                        new JpaCoursePrerequisiteRepository(entityManager), courseRepository));
        var results = new ResultServiceImpl(new JpaResultRepository(entityManager),
                assessmentRepository, eligibility, new JpaResultCorrectionRepository(entityManager),
                new JpaResultPublicationRepository(entityManager),
                new JpaResultDeliveryRepository(entityManager));
        var examSessions = new ExamSessionServiceImpl(new JpaExamSessionRepository(entityManager),
                bookings, rooms, people, new JpaSeatAssignmentRepository(entityManager));

        AcademicPeriod period = periods.create(new CreatePeriodCommand("2026-2027", 1));
        AcademicProgram program = programs.create(new CreateProgramCommand("E2E-PRG",
                "Programme E2E", List.of(period.id())));
        programs.activate(program.id());
        ProgramVersion version = programs.createVersion(new CreateProgramVersionCommand(
                program.id(), "2026", LocalDate.of(2026, 9, 1), LocalDate.of(2027, 6, 30),
                period.id()));
        programs.activateVersion(version.id());
        Course course = courses.create(new CreateCourseCommand("E2E101", "Import course"));
        StudentGroup group = groups.save(new StudentGroup("E2E-G", "Group E2E", "unit-1",
                period.id()));

        List<Long> candidates = new java.util.ArrayList<>();
        for (String number : List.of("001", "002", "003"))
        {
            StudentProfile student = people.createStudent(new CreateStudentCommand(
                    "grade" + number + ".e2e@example.org", "Student", "E2E " + number,
                    "E2E-G-" + number));
            programEnrollments.enroll(new EnrollStudentCommand(student.personId(), version.id(),
                    LocalDate.of(2026, 9, 1), null));
            groupEnrollments.enroll(student.personId(), group.id(), period.id());
            candidates.add(student.personId());
        }
        // Exists and is eligible, but is not a candidate of the session.
        people.createStudent(new CreateStudentCommand("out.e2e@example.org", "Student",
                "Outside", "E2E-G-OUT"));
        offerings.create(new CreateCourseOfferingCommand(course.id(), period.id(),
                List.of(group.id())));
        Assessment assessment = assessments.create(new CreateAssessmentCommand(course.id(),
                "Import exam", AssessmentType.EXAM, new BigDecimal("20"), 120));
        Room room = rooms.create("E2E-R", "Room E2E", 40);
        ExamSession session = examSessions.create(assessment.id(), room.id(),
                OffsetDateTime.parse("2027-01-20T09:00:00Z"),
                OffsetDateTime.parse("2027-01-20T11:00:00Z"), List.of(), "e2e@example.org");
        examSessions.withCandidates(session.id(), candidates);
        entityManager.flush();

        ResultSheetImportService service = new ResultSheetImportServiceImpl(examSessions,
                assessments, eligibility, people, new ResultBatchServiceImpl(results));
        return new Sheet(service, session.id(), assessment.id());
    }

    private static List<Integer> refusedStudentLines(StudentImportReport report)
    {
        return report.lines().stream().filter(line -> !line.accepted())
                .map(StudentImportLine::lineNumber).toList();
    }

    private static byte[] fixture(String name) throws IOException
    {
        try (InputStream in = ImportIntegrationTest.class.getResourceAsStream("/imports/" + name))
        {
            if (in == null)
            {
                throw new IOException("missing test fixture /imports/" + name);
            }
            return in.readAllBytes();
        }
    }

    private long count(String table)
    {
        return ((Number) entityManager.createNativeQuery("SELECT count(*) FROM " + table)
                .getSingleResult()).longValue();
    }

    private long countResults(UUID assessmentId)
    {
        return ((Number) entityManager.createNativeQuery(
                        "SELECT count(*) FROM assessment_result WHERE assessment_id = ?1")
                .setParameter(1, assessmentId).getSingleResult()).longValue();
    }

    private Object resultColumn(UUID assessmentId, String registration, String column)
    {
        return entityManager.createNativeQuery("SELECT r." + column + " FROM assessment_result r "
                        + "JOIN student s ON s.id = r.student_person_id "
                        + "WHERE r.assessment_id = ?1 AND s.registration_number = ?2")
                .setParameter(1, assessmentId).setParameter(2, registration).getSingleResult();
    }

    private BigDecimal scoreOf(UUID assessmentId, String registration)
    {
        return (BigDecimal) resultColumn(assessmentId, registration, "score");
    }

    private String statusOf(UUID assessmentId, String registration)
    {
        return (String) resultColumn(assessmentId, registration, "status");
    }
}
