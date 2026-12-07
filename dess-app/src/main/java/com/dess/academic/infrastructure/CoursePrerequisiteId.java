package com.dess.academic.infrastructure;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * @brief Composite key of a prerequisite link.
 *
 * <p>A course declares at most one requirement on another course, so the pair
 * (course, required course) is the key.</p>
 */
@Embeddable
public class CoursePrerequisiteId implements Serializable
{
    @Column(name = "course_id", nullable = false)
    private UUID courseId;

    @Column(name = "required_course_id", nullable = false)
    private UUID requiredCourseId;

    protected CoursePrerequisiteId()
    {
    }

    public CoursePrerequisiteId(UUID courseId, UUID requiredCourseId)
    {
        this.courseId = courseId;
        this.requiredCourseId = requiredCourseId;
    }

    public UUID getCourseId()
    {
        return courseId;
    }

    public UUID getRequiredCourseId()
    {
        return requiredCourseId;
    }

    @Override
    public boolean equals(Object other)
    {
        if (this == other)
        {
            return true;
        }
        if (!(other instanceof CoursePrerequisiteId that))
        {
            return false;
        }
        return Objects.equals(courseId, that.courseId)
                && Objects.equals(requiredCourseId, that.requiredCourseId);
    }

    @Override
    public int hashCode()
    {
        return Objects.hash(courseId, requiredCourseId);
    }
}
