package com.dess.academic.infrastructure;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * @brief JPA mapping of the course_prerequisite table.
 *
 * <p>Flyway creates the table. The entity carries no relation to CourseEntity:
 * the ids are plain UUIDs, so loading a prerequisite never pulls a course
 * graph by accident.</p>
 */
@Entity
@Table(name = "course_prerequisite")
public class CoursePrerequisiteEntity
{
    @EmbeddedId
    private CoursePrerequisiteId id;

    @Column(name = "minimum_grade", nullable = false, precision = 9, scale = 2)
    private BigDecimal minimumGrade;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected CoursePrerequisiteEntity()
    {
    }

    public CoursePrerequisiteEntity(UUID courseId, UUID requiredCourseId,
                                    BigDecimal minimumGrade, Instant createdAt)
    {
        this.id = new CoursePrerequisiteId(courseId, requiredCourseId);
        this.minimumGrade = minimumGrade;
        this.createdAt = createdAt;
    }

    public UUID getCourseId()
    {
        return id.getCourseId();
    }

    public UUID getRequiredCourseId()
    {
        return id.getRequiredCourseId();
    }

    public BigDecimal getMinimumGrade()
    {
        return minimumGrade;
    }

    public Instant getCreatedAt()
    {
        return createdAt;
    }
}
