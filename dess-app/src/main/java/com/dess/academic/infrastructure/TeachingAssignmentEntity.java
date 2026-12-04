package com.dess.academic.infrastructure;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** @brief JPA mapping of one teacher assignment to a course offering. */
@Entity
@Table(name = "course_offering_teacher")
public class TeachingAssignmentEntity
{
    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(name = "course_offering_id", nullable = false, updatable = false)
    private UUID courseOfferingId;

    @Column(name = "teacher_person_id", nullable = false, updatable = false)
    private long teacherPersonId;

    @Column(name = "assigned_at", nullable = false, updatable = false)
    private Instant assignedAt;

    protected TeachingAssignmentEntity()
    {
    }

    public TeachingAssignmentEntity(UUID id, UUID courseOfferingId, long teacherPersonId,
                                    Instant assignedAt)
    {
        this.id = id;
        this.courseOfferingId = courseOfferingId;
        this.teacherPersonId = teacherPersonId;
        this.assignedAt = assignedAt;
    }

    public UUID getId() { return id; }
    public UUID getCourseOfferingId() { return courseOfferingId; }
    public long getTeacherPersonId() { return teacherPersonId; }
    public Instant getAssignedAt() { return assignedAt; }
}
