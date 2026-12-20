package com.dess.journey;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
import org.junit.jupiter.api.io.TempDir;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.dess.PostgresTestImage;
import com.dess.academic.application.AddCoursePrerequisiteCommand;
import com.dess.academic.application.CreateCourseCommand;
import com.dess.academic.application.CreateCourseOfferingCommand;
import com.dess.academic.application.CreatePeriodCommand;
import com.dess.academic.application.CreateProgramCommand;
import com.dess.academic.application.CreateProgramVersionCommand;
import com.dess.academic.application.CreateTeachingSessionCommand;
import com.dess.academic.application.CourseOfferingService;
import com.dess.academic.application.CoursePrerequisiteService;
import com.dess.academic.application.CoursePrerequisiteView;
import com.dess.academic.application.CourseService;
import com.dess.academic.application.EnrollStudentCommand;
import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.ProgramEnrollmentService;
import com.dess.academic.application.ProgramService;
import com.dess.academic.application.TeachingAssignmentService;
import com.dess.academic.application.TeachingSessionService;
import com.dess.academic.application.impl.CourseOfferingServiceImpl;
import com.dess.academic.application.impl.CoursePrerequisiteServiceImpl;
import com.dess.academic.application.impl.CourseServiceImpl;
import com.dess.academic.application.impl.GroupEnrollmentServiceImpl;
import com.dess.academic.application.impl.PeriodServiceImpl;
import com.dess.academic.application.impl.ProgramEnrollmentServiceImpl;
import com.dess.academic.application.impl.ProgramServiceImpl;
import com.dess.academic.application.impl.TeachingAssignmentServiceImpl;
import com.dess.academic.application.impl.TeachingSessionServiceImpl;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.AcademicProgram;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.EnrollmentStatus;
import com.dess.academic.domain.ProgramEnrollment;
import com.dess.academic.domain.ProgramVersion;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.domain.TeachingSession;
import com.dess.academic.exception.CoursePrerequisiteCycleException;
import com.dess.academic.infrastructure.JpaCourseOfferingRepository;
import com.dess.academic.infrastructure.JpaCoursePrerequisiteRepository;
import com.dess.academic.infrastructure.JpaCourseRepository;
import com.dess.academic.infrastructure.JpaGroupEnrollmentRepository;
import com.dess.academic.infrastructure.JpaPeriodRepository;
import com.dess.academic.infrastructure.JpaProgramEnrollmentRepository;
import com.dess.academic.infrastructure.JpaProgramRepository;
import com.dess.academic.infrastructure.JpaProgramVersionRepository;
import com.dess.academic.infrastructure.JpaTeachingAssignmentRepository;
import com.dess.academic.infrastructure.JpaTeachingSessionRepository;
import com.dess.academic.infrastructure.StudentGroupRepository;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.CreateAssessmentCommand;
import com.dess.assessment.application.EligibilityService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.application.RecordResultCommand;
import com.dess.assessment.application.ResultService;
import com.dess.assessment.application.impl.AssessmentServiceImpl;
import com.dess.assessment.application.impl.EligibilityServiceImpl;
import com.dess.assessment.application.impl.ExamSessionServiceImpl;
import com.dess.assessment.application.impl.ResultServiceImpl;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.Result;
import com.dess.assessment.domain.ResultStatus;
import com.dess.assessment.infrastructure.JpaAssessmentRepository;
import com.dess.assessment.infrastructure.JpaResultCorrectionRepository;
import com.dess.assessment.infrastructure.JpaResultDeliveryRepository;
import com.dess.assessment.infrastructure.JpaResultPublicationRepository;
import com.dess.assessment.infrastructure.JpaResultRepository;
import com.dess.assessment.infrastructure.persistence.JpaExamSessionRepository;
import com.dess.assessment.infrastructure.persistence.JpaSeatAssignmentRepository;
import com.dess.institution.InstitutionModule;
import com.dess.institution.TestSupport;
import com.dess.people.application.PeopleService;
import com.dess.people.application.CreateStudentCommand;
import com.dess.people.application.CreateTeacherCommand;
import com.dess.people.application.impl.PeopleServiceImpl;
import com.dess.people.infrastructure.persistence.JpaPersonRepository;
import com.dess.people.infrastructure.persistence.JpaStudentRepository;
import com.dess.people.infrastructure.persistence.JpaTeacherRepository;
import com.dess.people.domain.StudentProfile;
import com.dess.people.domain.TeacherProfile;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.application.impl.BookingServiceImpl;
import com.dess.scheduling.application.impl.RoomServiceImpl;
import com.dess.scheduling.domain.Room;
import com.dess.scheduling.infrastructure.persistence.JpaBookingRepository;
import com.dess.scheduling.infrastructure.persistence.JpaBookingSlotRepository;
import com.dess.scheduling.infrastructure.persistence.JpaRoomRepository;

/**
 * @brief One regression test for the whole MVP journey.
 *
 * <p>It walks institution, people, program enrollment, period, group,
 * offering, teaching session, assessment, exam session and result on a real
 * PostgreSQL. A failure names the step that broke, so the report says where
 * to look instead of only which assertion failed.</p>
 *
 * <p>Run it alone with:
 * {@code mvn -B -ntp -Pcontainer-tests -Dtest=MvpJourneyIntegrationTest test}</p>
 */
@Tag("container")
@Testcontainers(disabledWithoutDocker = true)
class MvpJourneyIntegrationTest
{
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(PostgresTestImage.NAME)
            .withDatabaseName("dess_test")
            .withUsername("dess")
            .withPassword("dess");

    private static EntityManagerFactory entityManagerFactory;

    @TempDir
    Path institutionDirectory;

    private EntityManager entityManager;
    private Journey journey;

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
                "mvpJourneyTestPU", properties);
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
        journey = new Journey(entityManager);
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
    void walksTheMvpJourneyAndNamesTheFailingStep()
    {
        step("institution configuration", journey::institution);
        step("people", journey::people);
        step("program enrollment", journey::programEnrollment);
        step("period, course and group", journey::periodAndGroup);
        step("course offering and teaching session", journey::offeringAndTeachingSession);
        step("course prerequisite", journey::coursePrerequisite);
        step("assessment definition", journey::assessment);
        step("exam session", journey::examSession);
        step("result", journey::result);
    }

    private static void step(String name, Step action)
    {
        try
        {
            action.run();
        }
        catch (Throwable failure)
        {
            throw new AssertionError("MVP journey failed at step \"" + name + "\"", failure);
        }
    }

    @FunctionalInterface
    private interface Step
    {
        void run() throws Exception;
    }

    /**
     * Holds the objects created by one step for the next steps.
     */
    private final class Journey
    {
        private final EntityManager entityManager;
        private final PeopleService people;
        private final PeriodService periods;
        private final CourseService courses;
        private final StudentGroupRepository studentGroups;
        private final GroupEnrollmentService groupEnrollments;
        private final ProgramService programs;
        private final ProgramEnrollmentService programEnrollments;
        private final CourseOfferingService offerings;
        private final CoursePrerequisiteService coursePrerequisites;
        private final TeachingAssignmentService assignments;
        private final TeachingSessionService sessions;
        private final RoomService rooms;
        private final BookingService bookings;
        private final AssessmentService assessments;
        private final EligibilityService eligibility;
        private final ExamSessionService examSessions;
        private final ResultService results;

        private TeacherProfile teacher;
        private StudentProfile student;
        private AcademicPeriod period;
        private Course course;
        private Course prerequisiteCourse;
        private StudentGroup group;
        private CourseOffering offering;
        private TeachingSession teachingSession;
        private Assessment assessment;
        private ExamSession examSession;

        Journey(EntityManager entityManager)
        {
            this.entityManager = entityManager;

            JpaPersonRepository personRepository = new JpaPersonRepository(entityManager);
            JpaStudentRepository studentRepository = new JpaStudentRepository(entityManager);
            JpaTeacherRepository teacherRepository = new JpaTeacherRepository(entityManager);
            JpaPeriodRepository periodRepository = new JpaPeriodRepository(entityManager);
            JpaCourseRepository courseRepository = new JpaCourseRepository(entityManager);
            JpaRoomRepository roomRepository = new JpaRoomRepository(entityManager);
            JpaCourseOfferingRepository offeringRepository =
                    new JpaCourseOfferingRepository(entityManager);
            JpaTeachingAssignmentRepository assignmentRepository =
                    new JpaTeachingAssignmentRepository(entityManager);
            JpaAssessmentRepository assessmentRepository =
                    new JpaAssessmentRepository(entityManager);

            people = new PeopleServiceImpl(personRepository, studentRepository, teacherRepository);
            periods = new PeriodServiceImpl(periodRepository,
                    () -> Optional.of("unit-1"));
            courses = new CourseServiceImpl(courseRepository);
            studentGroups = new StudentGroupRepository(entityManager);
            groupEnrollments = new GroupEnrollmentServiceImpl(
                    new JpaGroupEnrollmentRepository(entityManager), people, studentGroups);
            programs = new ProgramServiceImpl(new JpaProgramRepository(entityManager),
                    new JpaProgramVersionRepository(entityManager));
            programEnrollments = new ProgramEnrollmentServiceImpl(
                    new JpaProgramEnrollmentRepository(entityManager), programs, people);
            rooms = new RoomServiceImpl(roomRepository);
            bookings = new BookingServiceImpl(new JpaBookingRepository(entityManager),
                    new JpaBookingSlotRepository(entityManager), roomRepository);
            coursePrerequisites = new CoursePrerequisiteServiceImpl(
                    new JpaCoursePrerequisiteRepository(entityManager), courseRepository);
            assignments = new TeachingAssignmentServiceImpl(assignmentRepository,
                    offeringRepository, people);
            offerings = new CourseOfferingServiceImpl(offeringRepository, courseRepository,
                    periodRepository, studentGroups, assignments, groupEnrollments);
            sessions = new TeachingSessionServiceImpl(
                    new JpaTeachingSessionRepository(entityManager), offeringRepository,
                    assignmentRepository, studentGroups, bookings, rooms,
                    new JpaGroupEnrollmentRepository(entityManager));

            assessments = new AssessmentServiceImpl(assessmentRepository,
                    new JpaResultRepository(entityManager), courses);
            eligibility = new EligibilityServiceImpl(
                    assessmentRepository, people, groupEnrollments,
                    new JpaResultRepository(entityManager), coursePrerequisites);
            results = new ResultServiceImpl(new JpaResultRepository(entityManager),
                    assessmentRepository, eligibility,
                    new JpaResultCorrectionRepository(entityManager),
                    new JpaResultPublicationRepository(entityManager),
                    new JpaResultDeliveryRepository(entityManager));
            examSessions = new ExamSessionServiceImpl(
                    new JpaExamSessionRepository(entityManager), bookings, rooms, people,
                    new JpaSeatAssignmentRepository(entityManager));
        }

        void institution()
        {
            InstitutionModule institution = TestSupport.openUniversity(institutionDirectory);

            assertTrue(institution.institutionService().check().valid());
            assertTrue(institution.hierarchyService().getByCode("DEV_L3").isPresent());
        }

        void people()
        {
            teacher = people.createTeacher(new CreateTeacherCommand(
                    "journey.teacher@example.com", "Doe", "Jane", "Professor"));
            student = people.createStudent(new CreateStudentCommand(
                    "journey.student@example.com", "Rakoto", "Aina", "REG-JOURNEY-001"));

            assertTrue(people.teacherExists(teacher.personId()));
            assertTrue(people.studentExists(student.personId()));
            entityManager.flush();
        }

        void programEnrollment()
        {
            period = periods.create(new CreatePeriodCommand("2026-2027", 1));
            AcademicProgram program = programs.create(new CreateProgramCommand(
                    "LIC-INFO", "Licence informatique", List.of(period.id())));
            programs.activate(program.id());
            ProgramVersion version = programs.createVersion(new CreateProgramVersionCommand(
                    program.id(), "2026", LocalDate.of(2026, 9, 1),
                    LocalDate.of(2027, 6, 30)));
            programs.activateVersion(version.id());
            ProgramEnrollment enrollment = programEnrollments.enroll(new EnrollStudentCommand(
                    student.personId(), version.id(), LocalDate.of(2026, 9, 1), null));

            assertEquals(EnrollmentStatus.ACTIVE, enrollment.status());
            entityManager.flush();
        }

        void periodAndGroup()
        {
            course = courses.create(new CreateCourseCommand("CS101", "Computer Science"));
            group = studentGroups.save(new StudentGroup("G1", "Group G1", "unit-1",
                    period.id()));
            groupEnrollments.enroll(student.personId(), group.id(), period.id());

            assertEquals(1, groupEnrollments.listByGroupAndPeriod(group.id(), period.id())
                    .size());
            entityManager.flush();
        }

        void offeringAndTeachingSession()
        {
            offering = offerings.create(new CreateCourseOfferingCommand(course.id(),
                    period.id(), List.of(group.id())));
            assignments.assign(offering.id(), teacher.personId());
            Room room = rooms.create("B202", "Room B202", 40);
            teachingSession = sessions.create(new CreateTeachingSessionCommand(
                    offering.id(), room.id(),
                    OffsetDateTime.parse("2026-11-23T09:00:00Z"),
                    OffsetDateTime.parse("2026-11-23T10:00:00Z"),
                    "journey@example.com"));

            assertEquals(1, bookings.findByOwner(BookingService.TEACHING_SESSION_OWNER,
                    teachingSession.id()).size());
            entityManager.flush();
        }

        void coursePrerequisite()
        {
            prerequisiteCourse = courses.create(new CreateCourseCommand("MATH101",
                    "Mathematics"));
            CoursePrerequisiteView view = coursePrerequisites.add(
                    new AddCoursePrerequisiteCommand(course.id(), prerequisiteCourse.id(),
                            new BigDecimal("10.00")));

            assertEquals("MATH101", view.requiredCourseCode());
            assertEquals(1, coursePrerequisites.listForCourse(course.id()).size());
            assertThrows(CoursePrerequisiteCycleException.class,
                    () -> coursePrerequisites.add(new AddCoursePrerequisiteCommand(
                            prerequisiteCourse.id(), course.id(), BigDecimal.TEN)));
            entityManager.flush();
        }

        void assessment()
        {
            assessment = assessments.create(new CreateAssessmentCommand(course.id(),
                    "Final exam", AssessmentType.EXAM, new BigDecimal("20"), 90));

            assertEquals("Final exam", assessments.get(assessment.id()).title());
            assertEquals(List.of("MATH101"), eligibility.prerequisitesOf(assessment.id())
                    .stream().map(CoursePrerequisiteView::requiredCourseCode).toList());
            entityManager.flush();
        }

        void examSession()
        {
            Room room = rooms.create("C303", "Room C303", 30);
            examSession = examSessions.create(assessment.id(), room.id(),
                    OffsetDateTime.parse("2026-11-25T09:00:00Z"),
                    OffsetDateTime.parse("2026-11-25T11:00:00Z"),
                    List.of(teacher.personId()), "journey@example.com");
            examSession = examSessions.withCandidates(examSession.id(),
                    List.of(student.personId()));

            assertTrue(examSessions.findById(examSession.id()).orElseThrow()
                    .candidatePersonIds().contains(student.personId()));
            entityManager.flush();
        }

        void result()
        {
            Result saved = results.recordResult(new RecordResultCommand(assessment.id(),
                    examSession.id(), student.personId(), new BigDecimal("15.50"),
                    ResultStatus.SCORED, "journey@example.com"));
            Result stored = results.findByAssessmentAndStudent(assessment.id(),
                    student.personId()).orElseThrow();

            assertEquals(saved.id(), stored.id());
            assertEquals(new BigDecimal("15.50"), stored.score());
            assertEquals(1, results.listByAssessment(assessment.id()).size());
            entityManager.flush();
        }
    }
}
