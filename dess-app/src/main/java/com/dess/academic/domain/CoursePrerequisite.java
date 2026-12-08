package com.dess.academic.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * @brief One course that another course requires, with a minimum grade.
 *
 * <p>The link is directed: {@code courseId} depends on
 * {@code requiredCourseId}. A course never requires itself, and the minimum
 * grade is a non-negative decimal with at most two decimal places. The
 * academic module stores the threshold as declared; comparing it with a
 * student's result belongs to the assessment module.</p>
 *
 * <p>The graph must stay acyclic. The application service checks that rule
 * before it saves an edge, because the database can only enforce the local
 * rules on one row.</p>
 */
public record CoursePrerequisite(
        UUID courseId,
        UUID requiredCourseId,
        BigDecimal minimumGrade,
        Instant createdAt)
{
    public CoursePrerequisite
    {
        Objects.requireNonNull(courseId, "courseId is required");
        Objects.requireNonNull(requiredCourseId, "requiredCourseId is required");
        if (courseId.equals(requiredCourseId))
        {
            throw new IllegalArgumentException("a course cannot be its own prerequisite");
        }
        Objects.requireNonNull(minimumGrade, "minimumGrade is required");
        if (minimumGrade.compareTo(BigDecimal.ZERO) < 0)
        {
            throw new IllegalArgumentException("minimumGrade must be at least zero");
        }
        if (minimumGrade.scale() > 2)
        {
            throw new IllegalArgumentException("minimumGrade must have at most two decimal places");
        }
        Objects.requireNonNull(createdAt, "createdAt is required");
    }

    /**
     * @param courseId course that carries the requirement
     * @param requiredCourseId course that must be taken first
     * @param minimumGrade lowest grade that satisfies the requirement
     * @return a new edge stamped now
     */
    public static CoursePrerequisite create(UUID courseId, UUID requiredCourseId,
                                            BigDecimal minimumGrade)
    {
        return new CoursePrerequisite(courseId, requiredCourseId, minimumGrade, Instant.now());
    }
}
