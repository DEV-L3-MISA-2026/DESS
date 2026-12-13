package com.dess.assessment.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.academic.application.CourseService;
import com.dess.academic.application.CreateCourseCommand;
import com.dess.academic.domain.Course;
import com.dess.academic.exception.CourseNotFoundException;
import com.dess.assessment.application.impl.AssessmentServiceImpl;
import com.dess.assessment.application.spi.AssessmentRepository;
import com.dess.assessment.application.spi.ResultRepository;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.domain.Result;
import com.dess.assessment.domain.ResultStatus;
import com.dess.assessment.exception.AssessmentNotFoundException;
import com.dess.assessment.exception.InvalidAssessmentException;

class AssessmentServiceImplTest
{
    private InMemoryAssessmentRepository repository;
    private InMemoryResultRepository resultRepository;
    private AssessmentServiceImpl service;
    private UUID courseId;
    private UUID studentGroupId;

    @BeforeEach
    void setUp()
    {
        repository = new InMemoryAssessmentRepository();
        resultRepository = new InMemoryResultRepository();
        Course course = Course.create("MATH101", "Mathematics");
        courseId = course.id();
        studentGroupId = UUID.randomUUID();
        service = new AssessmentServiceImpl(repository, resultRepository,
                new StubCourseService(course),
                id -> id.equals(studentGroupId)
                        ? Optional.of(new com.dess.academic.domain.StudentGroup(
                                studentGroupId, "L3-A", "Licence 3 A", "unit-1", 1L,
                                true, java.time.Instant.now()))
                        : Optional.empty());
    }

    @Test
    void createsAnAssessmentForAnExistingCourse()
    {
        Assessment created = service.create(new CreateAssessmentCommand(courseId, "Final exam",
                AssessmentType.EXAM, new BigDecimal("20"), 90));

        assertEquals(courseId, created.courseId());
        assertEquals("Final exam", created.title());
        assertEquals(90, created.durationMinutes());
        assertTrue(created.active());
        assertEquals(created, service.get(created.id()));
        assertEquals(1, service.listByCourse(courseId).size());
        assertEquals(1, service.list().size());
    }

    @Test
    void createsAndUpdatesAnAssessmentWithAClassGroup()
    {
        Assessment created = service.create(new CreateAssessmentCommand(courseId,
                studentGroupId, "Final exam", AssessmentType.EXAM,
                new BigDecimal("20"), 90));
        assertEquals(studentGroupId, created.studentGroupId());
        assertEquals(studentGroupId, service.get(created.id()).studentGroupId());

        Assessment updated = service.update(new UpdateAssessmentCommand(created.id(),
                courseId, null, "Final exam", AssessmentType.EXAM,
                new BigDecimal("20"), 90));
        assertEquals(null, updated.studentGroupId());

        Assessment regrouped = service.update(new UpdateAssessmentCommand(created.id(),
                courseId, studentGroupId, "Final exam", AssessmentType.EXAM,
                new BigDecimal("20"), 90));
        assertEquals(studentGroupId,
                service.deactivate(regrouped.id()).studentGroupId());
        assertEquals(studentGroupId,
                service.reactivate(regrouped.id()).studentGroupId());
    }

    @Test
    void rejectsAnAssessmentForAnUnknownClassGroup()
    {
        assertThrows(InvalidAssessmentException.class, () -> service.create(
                new CreateAssessmentCommand(courseId, UUID.randomUUID(), "Final exam",
                        AssessmentType.EXAM, new BigDecimal("20"), 90)));
        Assessment created = service.create(new CreateAssessmentCommand(courseId,
                "Final exam", AssessmentType.EXAM, new BigDecimal("20"), 90));
        assertEquals(null, created.studentGroupId());
        assertThrows(InvalidAssessmentException.class, () -> service.update(
                new UpdateAssessmentCommand(created.id(), courseId,
                        UUID.randomUUID(), "Final exam", AssessmentType.EXAM,
                        new BigDecimal("20"), 90)));
    }

    @Test
    void rejectsAnAssessmentForAnUnknownCourse()
    {
        UUID unknownCourseId = UUID.randomUUID();

        assertThrows(InvalidAssessmentException.class, () -> service.create(
                new CreateAssessmentCommand(unknownCourseId, "Final exam",
                        AssessmentType.EXAM, new BigDecimal("20"), 90)));
    }

    @Test
    void rejectsAMissingDuration()
    {
        assertThrows(IllegalArgumentException.class, () -> service.create(
                new CreateAssessmentCommand(courseId, "Final exam",
                        AssessmentType.EXAM, new BigDecimal("20"), null)));
    }

    @Test
    void rejectsAZeroDuration()
    {
        assertThrows(IllegalArgumentException.class, () -> service.create(
                new CreateAssessmentCommand(courseId, "Final exam",
                        AssessmentType.EXAM, new BigDecimal("20"), 0)));
    }

    @Test
    void rejectsANegativeDuration()
    {
        assertThrows(IllegalArgumentException.class, () -> service.create(
                new CreateAssessmentCommand(courseId, "Final exam",
                        AssessmentType.EXAM, new BigDecimal("20"), -30)));
    }

    @Test
    void rejectsAnUnknownAssessmentLookup()
    {
        assertThrows(AssessmentNotFoundException.class, () -> service.get(UUID.randomUUID()));
    }

    @Test
    void deactivatesAnAssessment()
    {
        Assessment created = service.create(new CreateAssessmentCommand(courseId, "Final exam",
                AssessmentType.EXAM, new BigDecimal("20"), 90));

        Assessment deactivated = service.deactivate(created.id());

        assertFalse(deactivated.active());
        assertEquals(created.id(), deactivated.id());
        assertFalse(service.get(created.id()).active());
    }

    @Test
    void updatesAnAssessmentKeepingIdActiveFlagAndCreationTime()
    {
        Assessment created = service.create(new CreateAssessmentCommand(courseId, "Final exam",
                AssessmentType.EXAM, new BigDecimal("20"), 90));
        service.deactivate(created.id());

        Assessment updated = service.update(new UpdateAssessmentCommand(created.id(),
                courseId, "Final exam, corrected", AssessmentType.TEST,
                new BigDecimal("25.50"), 120));

        assertEquals(created.id(), updated.id());
        assertEquals("Final exam, corrected", updated.title());
        assertEquals(AssessmentType.TEST, updated.type());
        assertEquals(new BigDecimal("25.50"), updated.maximumScore());
        assertEquals(120, updated.durationMinutes());
        assertFalse(updated.active());
        assertEquals(created.createdAt(), updated.createdAt());
        assertEquals(updated, service.get(created.id()));
    }

    @Test
    void rejectsAnUpdateForAnUnknownAssessment()
    {
        assertThrows(AssessmentNotFoundException.class, () -> service.update(
                new UpdateAssessmentCommand(UUID.randomUUID(), courseId, "Final exam",
                        AssessmentType.EXAM, new BigDecimal("20"), 90)));
    }

    @Test
    void rejectsAnUpdateForAnUnknownCourse()
    {
        Assessment created = service.create(new CreateAssessmentCommand(courseId, "Final exam",
                AssessmentType.EXAM, new BigDecimal("20"), 90));

        assertThrows(InvalidAssessmentException.class, () -> service.update(
                new UpdateAssessmentCommand(created.id(), UUID.randomUUID(), "Final exam",
                        AssessmentType.EXAM, new BigDecimal("20"), 90)));
    }

    @Test
    void rejectsAnUpdateWithInvalidValues()
    {
        Assessment created = service.create(new CreateAssessmentCommand(courseId, "Final exam",
                AssessmentType.EXAM, new BigDecimal("20"), 90));

        assertThrows(IllegalArgumentException.class, () -> service.update(
                new UpdateAssessmentCommand(created.id(), courseId, " ",
                        AssessmentType.EXAM, new BigDecimal("20"), 90)));
        assertThrows(IllegalArgumentException.class, () -> service.update(
                new UpdateAssessmentCommand(created.id(), courseId, "Final exam",
                        AssessmentType.EXAM, new BigDecimal("0"), 90)));
        assertThrows(IllegalArgumentException.class, () -> service.update(
                new UpdateAssessmentCommand(created.id(), courseId, "Final exam",
                        AssessmentType.EXAM, new BigDecimal("20"), 0)));
    }

    @Test
    void rejectsLoweringTheMaximumScoreBelowAnExistingResult()
    {
        Assessment created = service.create(new CreateAssessmentCommand(courseId, "Final exam",
                AssessmentType.EXAM, new BigDecimal("20"), 90));
        resultRepository.save(Result.create(created.id(), null, 1L,
                new BigDecimal("18.50"), ResultStatus.SCORED, "admin"));
        resultRepository.save(Result.create(created.id(), null, 2L,
                null, ResultStatus.ABSENT, "admin"));

        InvalidAssessmentException exception = assertThrows(
                InvalidAssessmentException.class, () -> service.update(
                        new UpdateAssessmentCommand(created.id(), courseId, "Final exam",
                                AssessmentType.EXAM, new BigDecimal("18"), 90)));
        assertTrue(exception.getMessage().contains("18.50"));
        assertEquals(new BigDecimal("20"), service.get(created.id()).maximumScore());

        Assessment updated = service.update(new UpdateAssessmentCommand(created.id(),
                courseId, "Final exam", AssessmentType.EXAM,
                new BigDecimal("18.50"), 90));
        assertEquals(new BigDecimal("18.50"), updated.maximumScore());
    }

    @Test
    void reactivatesAnAssessment()
    {
        Assessment created = service.create(new CreateAssessmentCommand(courseId, "Final exam",
                AssessmentType.EXAM, new BigDecimal("20"), 90));
        service.deactivate(created.id());

        Assessment reactivated = service.reactivate(created.id());

        assertTrue(reactivated.active());
        assertEquals(created.id(), reactivated.id());
        assertTrue(service.get(created.id()).active());
    }

    @Test
    void rejectsReactivationOfAnUnknownAssessment()
    {
        assertThrows(AssessmentNotFoundException.class,
                () -> service.reactivate(UUID.randomUUID()));
    }

    @Test
    void rejectsDeactivationOfAnUnknownAssessment()
    {
        assertThrows(AssessmentNotFoundException.class,
                () -> service.deactivate(UUID.randomUUID()));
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
        private final List<Result> results = new ArrayList<>();

        @Override
        public Result save(Result result)
        {
            results.add(result);
            return result;
        }

        @Override
        public Optional<Result> findById(UUID id)
        {
            return results.stream().filter(result -> result.id().equals(id)).findFirst();
        }

        @Override
        public Optional<Result> findByAssessmentAndStudent(UUID assessmentId,
                                                           long studentPersonId)
        {
            return results.stream()
                    .filter(result -> result.assessmentId().equals(assessmentId)
                            && result.studentPersonId() == studentPersonId)
                    .findFirst();
        }

        @Override
        public List<Result> findByAssessment(UUID assessmentId)
        {
            return results.stream()
                    .filter(result -> result.assessmentId().equals(assessmentId))
                    .toList();
        }

        @Override
        public List<Result> findByStudent(long studentPersonId)
        {
            return results.stream()
                    .filter(result -> result.studentPersonId() == studentPersonId)
                    .toList();
        }

        @Override
        public boolean existsByAssessmentAndStudent(UUID assessmentId,
                                                    long studentPersonId)
        {
            return findByAssessmentAndStudent(assessmentId, studentPersonId).isPresent();
        }
    }

    private static class StubCourseService implements CourseService
    {
        private final Course course;

        StubCourseService(Course course)
        {
            this.course = course;
        }

        @Override
        public Course create(CreateCourseCommand command)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public Course get(UUID id)
        {
            if (!course.id().equals(id))
            {
                throw new CourseNotFoundException("course not found: " + id);
            }
            return course;
        }

        @Override
        public List<Course> list()
        {
            return List.of(course);
        }
    }
}
