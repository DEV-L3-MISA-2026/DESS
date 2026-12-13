package com.dess.assessment.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.academic.application.AddCoursePrerequisiteCommand;
import com.dess.academic.application.CourseOfferingService;
import com.dess.academic.application.CoursePrerequisiteService;
import com.dess.academic.application.CoursePrerequisiteView;
import com.dess.academic.application.CreateCourseOfferingCommand;
import com.dess.academic.application.EnrollStudentCommand;
import com.dess.academic.application.ProgramEnrollmentService;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.EnrollmentStatus;
import com.dess.academic.domain.ProgramEnrollment;
import com.dess.assessment.application.impl.EligibilityServiceImpl;
import com.dess.assessment.application.impl.ResultServiceImpl;
import com.dess.assessment.application.spi.AssessmentRepository;
import com.dess.assessment.application.spi.NotificationSender;
import com.dess.assessment.application.spi.ResultCorrectionRepository;
import com.dess.assessment.application.spi.ResultDeliveryRepository;
import com.dess.assessment.application.spi.ResultPublicationRepository;
import com.dess.assessment.application.spi.ResultRepository;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.domain.Result;
import com.dess.assessment.domain.ResultCorrection;
import com.dess.assessment.domain.ResultDelivery;
import com.dess.assessment.domain.ResultDeliveryStatus;
import com.dess.assessment.domain.ResultPublication;
import com.dess.assessment.domain.ResultStatus;
import com.dess.assessment.exception.AssessmentNotFoundException;
import com.dess.assessment.exception.DuplicateResultException;
import com.dess.assessment.exception.IneligibleCandidateException;
import com.dess.assessment.exception.InvalidResultException;
import com.dess.assessment.exception.ResultNotFoundException;
import com.dess.people.application.PeopleService;
import com.dess.people.application.CreateStudentCommand;
import com.dess.people.application.CreateTeacherCommand;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.people.domain.TeacherProfile;

class ResultServiceImplTest
{
    private static final long STUDENT = 1L;
    private static final long UNKNOWN_STUDENT = 2L;
    private static final long SECOND_STUDENT = 3L;

    private ResultServiceImpl service;
    private Assessment assessment;

    @BeforeEach
    void setUp()
    {
        InMemoryAssessmentRepository assessments = new InMemoryAssessmentRepository();
        assessment = Assessment.create(UUID.randomUUID(), "Final exam",
                AssessmentType.EXAM, new BigDecimal("20"), 90);
        assessments.save(assessment);
        InMemoryResultRepository results = new InMemoryResultRepository();
        EligibilityService eligibilityService = new EligibilityServiceImpl(assessments,
                new StubPeopleService(), new StubEnrollmentService(),
                new StubCourseOfferingService(),
                new StubCoursePrerequisiteService());
        service = new ResultServiceImpl(results, assessments, eligibilityService,
                new InMemoryResultCorrectionRepository(),
                new InMemoryResultPublicationRepository(),
                new InMemoryResultDeliveryRepository());
    }

    private void recordResult(long studentPersonId)
    {
        service.recordResult(new RecordResultCommand(assessment.id(), UUID.randomUUID(),
                studentPersonId, new BigDecimal("15.50"), ResultStatus.SCORED,
                "professor@example.com"));
    }

    @Test
    void recordsAScoredResult()
    {
        Result recorded = service.recordResult(new RecordResultCommand(assessment.id(),
                UUID.randomUUID(), STUDENT, new BigDecimal("15.50"), ResultStatus.SCORED,
                "professor@example.com"));

        assertEquals(new BigDecimal("15.50"), recorded.score());
        assertEquals(ResultStatus.SCORED, recorded.status());
        assertEquals(recorded, service.findById(recorded.id()).orElseThrow());
        assertEquals(recorded, service.findByAssessmentAndStudent(assessment.id(), STUDENT)
                .orElseThrow());
        assertEquals(1, service.listByAssessment(assessment.id()).size());
        assertEquals(1, service.listByStudent(STUDENT).size());
    }

    @Test
    void recordsAnAbsentResultWithoutAScore()
    {
        Result recorded = service.recordResult(new RecordResultCommand(assessment.id(), null,
                STUDENT, null, ResultStatus.ABSENT, "professor@example.com"));

        assertNull(recorded.score());
        assertEquals(ResultStatus.ABSENT, recorded.status());
    }

    @Test
    void rejectsAScoreAboveTheMaximum()
    {
        assertThrows(InvalidResultException.class, () -> service.recordResult(
                new RecordResultCommand(assessment.id(), null, STUDENT,
                        new BigDecimal("20.01"), ResultStatus.SCORED, "professor@example.com")));
    }

    @Test
    void acceptsAScoreEqualToTheMaximum()
    {
        Result recorded = service.recordResult(new RecordResultCommand(assessment.id(), null,
                STUDENT, new BigDecimal("20"), ResultStatus.SCORED, "professor@example.com"));

        assertEquals(new BigDecimal("20"), recorded.score());
    }

    @Test
    void rejectsAResultForAnUnknownAssessment()
    {
        assertThrows(AssessmentNotFoundException.class, () -> service.recordResult(
                new RecordResultCommand(UUID.randomUUID(), null, STUDENT,
                        new BigDecimal("10"), ResultStatus.SCORED, "professor@example.com")));
    }

    @Test
    void rejectsAResultForAnIneligibleStudent()
    {
        assertThrows(IneligibleCandidateException.class, () -> service.recordResult(
                new RecordResultCommand(assessment.id(), null, UNKNOWN_STUDENT,
                        new BigDecimal("10"), ResultStatus.SCORED, "professor@example.com")));
    }

    @Test
    void rejectsASecondResultForTheSameAssessmentAndStudent()
    {
        service.recordResult(new RecordResultCommand(assessment.id(), null, STUDENT,
                new BigDecimal("10"), ResultStatus.SCORED, "professor@example.com"));

        assertThrows(DuplicateResultException.class, () -> service.recordResult(
                new RecordResultCommand(assessment.id(), UUID.randomUUID(), STUDENT,
                        new BigDecimal("12"), ResultStatus.SCORED, "professor@example.com")));
    }

    @Test
    void correctsAResultAndKeepsTheEntryAuditFields()
    {
        Result recorded = service.recordResult(new RecordResultCommand(assessment.id(), null,
                STUDENT, new BigDecimal("10"), ResultStatus.SCORED, "professor@example.com"));

        Result corrected = service.correctResult(recorded.id(),
                new CorrectResultCommand(new BigDecimal("12"), ResultStatus.SCORED, "professor@example.com"));

        assertEquals(new BigDecimal("12"), corrected.score());
        assertEquals("professor@example.com", corrected.enteredBy());
        assertEquals(recorded.enteredAt(), corrected.enteredAt());
        assertTrue(!corrected.updatedAt().isBefore(recorded.enteredAt()));
        assertEquals(corrected, service.findById(recorded.id()).orElseThrow());
    }

    @Test
    void rejectsACorrectionAboveTheMaximum()
    {
        Result recorded = service.recordResult(new RecordResultCommand(assessment.id(), null,
                STUDENT, new BigDecimal("10"), ResultStatus.SCORED, "professor@example.com"));

        assertThrows(InvalidResultException.class, () -> service.correctResult(recorded.id(),
                new CorrectResultCommand(new BigDecimal("21"), ResultStatus.SCORED, "professor@example.com")));
    }

    @Test
    void rejectsCorrectionToAbsentWithAScore()
    {
        Result recorded = service.recordResult(new RecordResultCommand(assessment.id(), null,
                STUDENT, new BigDecimal("10"), ResultStatus.SCORED, "professor@example.com"));

        assertThrows(IllegalArgumentException.class, () -> service.correctResult(recorded.id(),
                new CorrectResultCommand(new BigDecimal("10"), ResultStatus.ABSENT,
                        "professor@example.com")));
    }

    @Test
    void rejectsCorrectionToExcusedWithAScore()
    {
        Result recorded = service.recordResult(new RecordResultCommand(assessment.id(), null,
                STUDENT, new BigDecimal("10"), ResultStatus.SCORED, "professor@example.com"));

        assertThrows(IllegalArgumentException.class, () -> service.correctResult(recorded.id(),
                new CorrectResultCommand(new BigDecimal("10"), ResultStatus.EXCUSED,
                        "professor@example.com")));
    }

    @Test
    void rejectsCorrectionToScoredWithoutAScore()
    {
        Result recorded = service.recordResult(new RecordResultCommand(assessment.id(), null,
                STUDENT, new BigDecimal("10"), ResultStatus.SCORED, "professor@example.com"));

        assertThrows(IllegalArgumentException.class, () -> service.correctResult(recorded.id(),
                new CorrectResultCommand(null, ResultStatus.SCORED, "professor@example.com")));
    }

    @Test
    void rejectsACorrectionWithoutACorrector()
    {
        Result recorded = service.recordResult(new RecordResultCommand(assessment.id(), null,
                STUDENT, new BigDecimal("10"), ResultStatus.SCORED, "professor@example.com"));

        assertThrows(IllegalArgumentException.class, () -> service.correctResult(recorded.id(),
                new CorrectResultCommand(new BigDecimal("12"), ResultStatus.SCORED, "  ")));
    }

    @Test
    void twoCorrectionsLeaveAnOrderedAuditTrail()
    {
        Result recorded = service.recordResult(new RecordResultCommand(assessment.id(), null,
                STUDENT, new BigDecimal("10"), ResultStatus.SCORED, "professor@example.com"));

        service.correctResult(recorded.id(),
                new CorrectResultCommand(new BigDecimal("12"), ResultStatus.SCORED,
                        "corrector@example.com"));
        service.correctResult(recorded.id(),
                new CorrectResultCommand(null, ResultStatus.ABSENT, "corrector@example.com"));

        List<ResultCorrection> trail = service.correctionsFor(recorded.id());

        assertEquals(2, trail.size());
        assertEquals(new BigDecimal("10"), trail.get(0).previousScore());
        assertEquals(ResultStatus.SCORED, trail.get(0).previousStatus());
        assertEquals(new BigDecimal("12"), trail.get(0).newScore());
        assertEquals(ResultStatus.SCORED, trail.get(0).newStatus());
        assertEquals("corrector@example.com", trail.get(0).correctedBy());
        assertEquals(new BigDecimal("12"), trail.get(1).previousScore());
        assertEquals(ResultStatus.SCORED, trail.get(1).previousStatus());
        assertNull(trail.get(1).newScore());
        assertEquals(ResultStatus.ABSENT, trail.get(1).newStatus());
        assertEquals("corrector@example.com", trail.get(1).correctedBy());
        assertTrue(!trail.get(1).correctedAt().isBefore(trail.get(0).correctedAt()));

        ResultService.ResultDetail detail = service.detail(recorded.id());
        assertEquals(recorded.id(), detail.result().id());
        assertNull(detail.result().score());
        assertEquals(ResultStatus.ABSENT, detail.result().status());
        assertEquals(2, detail.corrections().size());
        assertEquals(new BigDecimal("10"), detail.corrections().get(0).previousScore());

        Result found = service.findById(recorded.id()).orElseThrow();
        assertEquals("professor@example.com", found.enteredBy());
        assertEquals(recorded.enteredAt(), found.enteredAt());
    }

    @Test
    void rejectsCorrectionOfAnUnknownResult()
    {
        assertThrows(ResultNotFoundException.class, () -> service.correctResult(
                UUID.randomUUID(),
                new CorrectResultCommand(new BigDecimal("12"), ResultStatus.SCORED, "professor@example.com")));
    }

    @Test
    void publishCreatesOnePendingDeliveryPerCandidate()
    {
        recordResult(STUDENT);
        recordResult(SECOND_STUDENT);

        ResultPublication publication =
                service.publishResults(assessment.id(), "professor@example.com");

        assertEquals(assessment.id(), publication.assessmentId());
        assertEquals("professor@example.com", publication.publishedBy());
        assertTrue(service.publicationFor(assessment.id()).isPresent());
        List<ResultDelivery> deliveries = service.deliveriesFor(assessment.id());
        assertEquals(2, deliveries.size());
        assertTrue(deliveries.stream()
                .allMatch(delivery -> delivery.status() == ResultDeliveryStatus.PENDING));
        assertEquals(List.of(STUDENT, SECOND_STUDENT),
                deliveries.stream().map(ResultDelivery::studentPersonId).toList());
    }

    @Test
    void secondPublishIsRejected()
    {
        recordResult(STUDENT);
        service.publishResults(assessment.id(), "professor@example.com");

        assertThrows(IllegalArgumentException.class,
                () -> service.publishResults(assessment.id(), "professor@example.com"));
    }

    @Test
    void publishForUnknownAssessmentIsRejected()
    {
        assertThrows(AssessmentNotFoundException.class,
                () -> service.publishResults(UUID.randomUUID(), "professor@example.com"));
    }

    @Test
    void notifyBeforePublishIsRefusedAndSendsNothing()
    {
        recordResult(STUDENT);
        FakeNotificationSender sender = new FakeNotificationSender();

        assertThrows(IllegalStateException.class,
                () -> service.notifyCandidates(assessment.id(), sender));
        assertEquals(0, sender.sentCount());
        assertTrue(service.deliveriesFor(assessment.id()).isEmpty());
    }

    @Test
    void notifySendsPendingDeliveries()
    {
        recordResult(STUDENT);
        recordResult(SECOND_STUDENT);
        service.publishResults(assessment.id(), "professor@example.com");

        List<ResultDelivery> updated =
                service.notifyCandidates(assessment.id(), new FakeNotificationSender());

        assertEquals(2, updated.size());
        assertTrue(updated.stream()
                .allMatch(delivery -> delivery.status() == ResultDeliveryStatus.SENT));
        assertTrue(updated.stream().allMatch(delivery -> delivery.attemptedAt() != null));
    }

    @Test
    void failedDeliveryStaysVisibleAndIsRetryable()
    {
        recordResult(STUDENT);
        service.publishResults(assessment.id(), "professor@example.com");
        FakeNotificationSender failing = new FakeNotificationSender();
        failing.failFor(STUDENT, "no email on file");

        List<ResultDelivery> afterFailure = service.notifyCandidates(assessment.id(), failing);

        assertEquals(ResultDeliveryStatus.FAILED, afterFailure.get(0).status());
        assertEquals("no email on file", afterFailure.get(0).failureReason());
        assertTrue(afterFailure.get(0).attemptedAt() != null);
        assertEquals(List.of("no email on file"), service.deliveriesFor(assessment.id())
                .stream().map(ResultDelivery::failureReason).toList());

        List<ResultDelivery> afterRetry =
                service.notifyCandidates(assessment.id(), new FakeNotificationSender());

        assertEquals(ResultDeliveryStatus.SENT, afterRetry.get(0).status());
        assertNull(afterRetry.get(0).failureReason());
    }

    private static class InMemoryAssessmentRepository implements AssessmentRepository
    {
        private final Map<UUID, Assessment> assessments = new HashMap<>();

        @Override
        public Assessment save(Assessment assessment)
        {
            assessments.put(assessment.id(), assessment);
            return assessment;
        }

        @Override
        public Optional<Assessment> findById(UUID id)
        {
            return Optional.ofNullable(assessments.get(id));
        }

        @Override
        public List<Assessment> findAll()
        {
            return new ArrayList<>(assessments.values());
        }

        @Override
        public List<Assessment> findByCourseId(UUID courseId)
        {
            return assessments.values().stream()
                    .filter(assessment -> assessment.courseId().equals(courseId))
                    .toList();
        }
    }

    private static class InMemoryResultRepository implements ResultRepository
    {
        private final Map<UUID, Result> results = new HashMap<>();

        @Override
        public Result save(Result result)
        {
            results.put(result.id(), result);
            return result;
        }

        @Override
        public Optional<Result> findById(UUID id)
        {
            return Optional.ofNullable(results.get(id));
        }

        @Override
        public Optional<Result> findByAssessmentAndStudent(UUID assessmentId, long studentPersonId)
        {
            return results.values().stream()
                    .filter(result -> result.assessmentId().equals(assessmentId)
                            && result.studentPersonId() == studentPersonId)
                    .findFirst();
        }

        @Override
        public List<Result> findByAssessment(UUID assessmentId)
        {
            return results.values().stream()
                    .filter(result -> result.assessmentId().equals(assessmentId))
                    .toList();
        }

        @Override
        public List<Result> findByStudent(long studentPersonId)
        {
            return results.values().stream()
                    .filter(result -> result.studentPersonId() == studentPersonId)
                    .toList();
        }

        @Override
        public boolean existsByAssessmentAndStudent(UUID assessmentId, long studentPersonId)
        {
            return findByAssessmentAndStudent(assessmentId, studentPersonId).isPresent();
        }
    }

    private static class InMemoryResultCorrectionRepository implements ResultCorrectionRepository
    {
        private final List<ResultCorrection> corrections = new ArrayList<>();

        @Override
        public ResultCorrection save(ResultCorrection correction)
        {
            corrections.add(correction);
            return correction;
        }

        @Override
        public List<ResultCorrection> findByResultId(UUID resultId)
        {
            return corrections.stream()
                    .filter(correction -> correction.resultId().equals(resultId))
                    .sorted((left, right) ->
                    {
                        int byTime = left.correctedAt().compareTo(right.correctedAt());
                        return byTime != 0 ? byTime : left.id().compareTo(right.id());
                    })
                    .toList();
        }
    }

    private static class InMemoryResultPublicationRepository implements ResultPublicationRepository
    {
        private final Map<UUID, ResultPublication> publications = new HashMap<>();

        @Override
        public ResultPublication save(ResultPublication publication)
        {
            publications.put(publication.assessmentId(), publication);
            return publication;
        }

        @Override
        public Optional<ResultPublication> findByAssessmentId(UUID assessmentId)
        {
            return Optional.ofNullable(publications.get(assessmentId));
        }
    }

    private static class InMemoryResultDeliveryRepository implements ResultDeliveryRepository
    {
        private final Map<UUID, ResultDelivery> deliveries = new HashMap<>();

        @Override
        public ResultDelivery save(ResultDelivery delivery)
        {
            deliveries.put(delivery.id(), delivery);
            return delivery;
        }

        @Override
        public List<ResultDelivery> findByAssessmentId(UUID assessmentId)
        {
            return deliveries.values().stream()
                    .filter(delivery -> delivery.assessmentId().equals(assessmentId))
                    .sorted((left, right) ->
                            Long.compare(left.studentPersonId(), right.studentPersonId()))
                    .toList();
        }
    }

    private static class FakeNotificationSender implements NotificationSender
    {
        private final Map<Long, String> failures = new HashMap<>();
        private int sentCount;

        void failFor(long studentPersonId, String reason)
        {
            failures.put(studentPersonId, reason);
        }

        int sentCount()
        {
            return sentCount;
        }

        @Override
        public DeliveryOutcome send(Result result)
        {
            String reason = failures.get(result.studentPersonId());
            if (reason != null)
            {
                return new DeliveryOutcome(false, reason);
            }
            sentCount++;
            return new DeliveryOutcome(true, null);
        }
    }

    private static class StubCourseOfferingService implements CourseOfferingService
    {
        @Override
        public CourseOffering create(CreateCourseOfferingCommand command)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public CourseOffering createWithTeacher(CreateCourseOfferingCommand command,
                                                long teacherPersonId)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public Optional<CourseOffering> findById(UUID id)
        {
            return Optional.empty();
        }

        @Override
        public List<CourseOffering> findByPeriod(long academicPeriodId)
        {
            return List.of();
        }

        @Override
        public List<CourseOffering> findByCourse(UUID courseId)
        {
            return List.of(new CourseOffering(UUID.randomUUID(), courseId, 10L,
                    List.of(UUID.fromString("00000000-0000-0000-0000-000000000010")),
                    Instant.now()));
        }

        @Override
        public boolean isEnrolled(UUID courseId, UUID studentGroupId, long studentPersonId)
        {
            return studentPersonId == STUDENT || studentPersonId == SECOND_STUDENT;
        }
    }

    private static class StubPeopleService implements PeopleService
    {
        @Override
        public StudentProfile createStudent(CreateStudentCommand command)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public TeacherProfile createTeacher(CreateTeacherCommand command)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public Optional<Person> findById(long id)
        {
            return Optional.empty();
        }

        @Override
        public Optional<Person> findByEmail(String email)
        {
            return Optional.empty();
        }

        @Override
        public List<StudentProfile> listStudents()
        {
            return List.of();
        }

        @Override
        public boolean studentExists(long id)
        {
            return id == STUDENT || id == SECOND_STUDENT;
        }

        @Override
        public boolean teacherExists(long id)
        {
            return false;
        }
    }

    private static class StubCoursePrerequisiteService implements CoursePrerequisiteService
    {
        @Override
        public CoursePrerequisiteView add(AddCoursePrerequisiteCommand command)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public void remove(UUID courseId, UUID requiredCourseId)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public List<CoursePrerequisiteView> listForCourse(UUID courseId)
        {
            return List.of();
        }
    }

    private static class StubEnrollmentService implements ProgramEnrollmentService
    {
        @Override
        public ProgramEnrollment enroll(EnrollStudentCommand command)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public ProgramEnrollment complete(long enrollmentId, LocalDate endDate)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public ProgramEnrollment withdraw(long enrollmentId, LocalDate endDate)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public List<ProgramEnrollment> listByStudent(long studentId)
        {
            if (studentId == STUDENT || studentId == SECOND_STUDENT)
            {
                return List.of(new ProgramEnrollment(1L, studentId, 10L,
                        LocalDate.of(2026, 9, 1), null, EnrollmentStatus.ACTIVE));
            }
            return List.of();
        }

        @Override
        public List<ProgramEnrollment> listByProgramVersion(long programVersionId)
        {
            throw new UnsupportedOperationException("not used by this test");
        }
    }
}
