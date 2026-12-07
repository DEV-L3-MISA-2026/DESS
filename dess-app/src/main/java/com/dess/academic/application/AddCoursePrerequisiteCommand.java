package com.dess.academic.application;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * @brief Input of {@link CoursePrerequisiteService#add(AddCoursePrerequisiteCommand)}.
 *
 * @param courseId course that carries the requirement
 * @param requiredCourseId course that must be taken first
 * @param minimumGrade lowest grade that satisfies the requirement
 */
public record AddCoursePrerequisiteCommand(
        UUID courseId,
        UUID requiredCourseId,
        BigDecimal minimumGrade)
{
}
