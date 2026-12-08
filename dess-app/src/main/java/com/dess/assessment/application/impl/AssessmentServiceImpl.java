package com.dess.assessment.application.impl;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import com.dess.academic.application.CourseService;
import com.dess.academic.application.spi.StudentGroupLookup;
import com.dess.academic.exception.CourseNotFoundException;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.CreateAssessmentCommand;
import com.dess.assessment.application.UpdateAssessmentCommand;
import com.dess.assessment.application.spi.AssessmentRepository;
import com.dess.assessment.application.spi.ResultRepository;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.Result;
import com.dess.assessment.exception.AssessmentNotFoundException;
import com.dess.assessment.exception.InvalidAssessmentException;

/**
 * @brief Application rules of the assessment definitions.
 *
 * <p>The course of an assessment is checked through the academic
 * application interface. The module never reads the academic tables
 * directly.</p>
 */
@ApplicationScoped
@Transactional
public class AssessmentServiceImpl implements AssessmentService
{
    private final AssessmentRepository repository;
    private final ResultRepository resultRepository;
    private final CourseService courseService;
    private final StudentGroupLookup studentGroupLookup;

    @Inject
    public AssessmentServiceImpl(AssessmentRepository repository,
                                 ResultRepository resultRepository,
                                 CourseService courseService,
                                 StudentGroupLookup studentGroupLookup)
    {
        this.repository = repository;
        this.resultRepository = resultRepository;
        this.courseService = courseService;
        this.studentGroupLookup = studentGroupLookup;
    }

    /** Kept for tests that do not exercise the class group link. */
    public AssessmentServiceImpl(AssessmentRepository repository,
                                 ResultRepository resultRepository,
                                 CourseService courseService)
    {
        this(repository, resultRepository, courseService, id -> java.util.Optional.empty());
    }

    @Override
    public Assessment create(CreateAssessmentCommand command)
    {
        if (command == null)
        {
            throw new IllegalArgumentException("command is required");
        }
        requireCourse(command.courseId());
        requireStudentGroup(command.studentGroupId());
        return repository.save(Assessment.create(command.courseId(),
                command.studentGroupId(), command.title(), command.type(),
                command.maximumScore(), command.durationMinutes()));
    }

    @Override
    public Assessment get(UUID id)
    {
        if (id == null)
        {
            throw new IllegalArgumentException("id is required");
        }
        return repository.findById(id)
                .orElseThrow(() -> new AssessmentNotFoundException("assessment not found: " + id));
    }

    @Override
    public List<Assessment> list()
    {
        return repository.findAll();
    }

    @Override
    public List<Assessment> listByCourse(UUID courseId)
    {
        if (courseId == null)
        {
            throw new IllegalArgumentException("courseId is required");
        }
        return repository.findByCourseId(courseId);
    }

    @Override
    public Assessment update(UpdateAssessmentCommand command)
    {
        if (command == null)
        {
            throw new IllegalArgumentException("command is required");
        }
        Assessment existing = get(command.id());
        requireCourse(command.courseId());
        requireStudentGroup(command.studentGroupId());
        requireMaximumScoreCoversResults(existing.id(), command.maximumScore());
        return repository.save(existing.updated(command.courseId(),
                command.studentGroupId(), command.title(), command.type(),
                command.maximumScore(), command.durationMinutes()));
    }

    @Override
    public Assessment deactivate(UUID id)
    {
        Assessment assessment = get(id);
        return repository.save(assessment.deactivated());
    }

    @Override
    public Assessment reactivate(UUID id)
    {
        Assessment assessment = get(id);
        return repository.save(assessment.reactivated());
    }

    private void requireStudentGroup(UUID studentGroupId)
    {
        if (studentGroupId != null
                && studentGroupLookup.findById(studentGroupId).isEmpty())
        {
            throw new InvalidAssessmentException(
                    "student group not found: " + studentGroupId);
        }
    }

    private void requireCourse(UUID courseId)
    {
        try
        {
            courseService.get(courseId);
        }
        catch (CourseNotFoundException e)
        {
            throw new InvalidAssessmentException("course not found: " + courseId, e);
        }
    }

    /**
     * Lowering the maximum score must not leave a stored result above
     * the new maximum: such a result would break the result rule that
     * a score is at most the assessment maximum score.
     */
    private void requireMaximumScoreCoversResults(UUID assessmentId,
                                                  BigDecimal maximumScore)
    {
        BigDecimal highest = null;
        for (Result result : resultRepository.findByAssessment(assessmentId))
        {
            if (result.score() != null
                    && (highest == null || result.score().compareTo(highest) > 0))
            {
                highest = result.score();
            }
        }
        if (highest != null && maximumScore.compareTo(highest) < 0)
        {
            throw new InvalidAssessmentException(
                    "The maximum score cannot be lower than the highest existing "
                            + "result (" + highest.toPlainString()
                            + "). Keep a maximum score of at least "
                            + highest.toPlainString() + ".");
        }
    }
}
