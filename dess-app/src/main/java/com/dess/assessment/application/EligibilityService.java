package com.dess.assessment.application;

import java.util.List;
import java.util.UUID;

import com.dess.academic.application.CoursePrerequisiteView;

/**
 * @brief Application API of the candidate eligibility check.
 *
 * <p>Eligibility answers one question: may this student sit this
 * assessment? The rules come from the plan and the architecture
 * summary: eligible students are found from the enrollment rules.
 * On this branch the enrollment rule that exists is the program
 * enrollment, because the academic module has no course offering
 * yet. When a course offering lands, the check should also require
 * an enrollment for the offering of the assessment.</p>
 *
 * <p>The service also exposes the prerequisite courses declared for
 * the assessment's course. It does not reject a student on a
 * prerequisite yet: the project has no normalized grading model, so
 * comparing a result with the declared minimum grade belongs to a
 * later change. Exposing the read now lets the assessment pages and
 * the eligibility rules use the same source.</p>
 */
public interface EligibilityService
{
    /**
     * @brief The outcome of one eligibility check.
     *
     * @param eligible true when the student may sit the assessment
     * @param reasons why the student is not eligible, as stable
     *                codes; empty when eligible. The user-facing
     *                sentence for a code lives in
     *                {@code EligibilityPresentation}.
     */
    record Eligibility(boolean eligible, List<EligibilityReason> reasons)
    {
    }

    Eligibility check(UUID assessmentId, long studentPersonId);

    List<Long> eligibleStudents(UUID assessmentId, List<Long> studentPersonIds);

    /**
     * @brief Returns the prerequisites declared for the assessment's course.
     *
     * @param assessmentId assessment whose course is inspected
     * @return the prerequisites, sorted by required course code
     * @throws com.dess.assessment.exception.AssessmentNotFoundException
     *         when the assessment does not exist
     */
    List<CoursePrerequisiteView> prerequisitesOf(UUID assessmentId);
}
