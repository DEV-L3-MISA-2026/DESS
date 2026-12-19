package com.dess.assessment.application;

import java.util.List;
import java.util.UUID;

import com.dess.assessment.domain.Assessment;

/**
 * @brief Application API of the assessment definitions.
 *
 * <p>An assessment is a definition: what is evaluated, for which
 * course, with which maximum score. The exam sessions that hold the
 * assessment are owned by Christian, and the results are recorded
 * through {@link ResultService}.</p>
 */
public interface AssessmentService
{
    Assessment create(CreateAssessmentCommand command);

    /**
     * @brief Creates a retake of a normal assessment (DEC-2).
     *
     * <p>Refused when the original has no exam session that was kept (not cancelled), or
     * when the original is itself a retake.</p>
     *
     * @param command the original and the fields of the retake
     * @return the new retake, with the course and class group of the original
     */
    Assessment createRetake(CreateRetakeCommand command);

    Assessment get(UUID id);

    List<Assessment> list();

    List<Assessment> listByCourse(UUID courseId);

    Assessment update(UpdateAssessmentCommand command);

    Assessment deactivate(UUID id);

    Assessment reactivate(UUID id);
}
