package com.dess.academic.application;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/**
 * @brief Read model of one course prerequisite, safe for other modules.
 *
 * <p>The assessment module may read this type: it carries the course ids, the
 * code and title of the required course, and the declared minimum grade. The
 * academic domain type stays inside the academic module.</p>
 *
 * @param courseId course that carries the requirement
 * @param requiredCourseId course that must be taken first
 * @param requiredCourseCode code of the required course
 * @param requiredCourseTitle title of the required course
 * @param minimumGrade lowest grade that satisfies the requirement
 */
public record CoursePrerequisiteView(
        UUID courseId,
        UUID requiredCourseId,
        String requiredCourseCode,
        String requiredCourseTitle,
        BigDecimal minimumGrade)
{
    public CoursePrerequisiteView
    {
        Objects.requireNonNull(courseId, "courseId is required");
        Objects.requireNonNull(requiredCourseId, "requiredCourseId is required");
        Objects.requireNonNull(requiredCourseCode, "requiredCourseCode is required");
        Objects.requireNonNull(requiredCourseTitle, "requiredCourseTitle is required");
        Objects.requireNonNull(minimumGrade, "minimumGrade is required");
    }
}
