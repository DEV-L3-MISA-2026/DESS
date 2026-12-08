package com.dess.academic.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Entité JPA de la table group_enrollment. */
@Entity
@Table(name = "group_enrollment")
public class GroupEnrollmentEntity
{
    @Id
    private UUID id;

    @Column(name = "student_id", nullable = false)
    private long studentId;

    @Column(name = "group_id", nullable = false)
    private UUID groupId;

    @Column(name = "academic_period_id", nullable = false)
    private long academicPeriodId;

    @Column(name = "enrolled_at", nullable = false, updatable = false)
    private Instant enrolledAt;

    @Column(name = "left_at")
    private Instant leftAt;

    protected GroupEnrollmentEntity() {}

    public GroupEnrollmentEntity(UUID id, long studentId, UUID groupId,
                                 long academicPeriodId, Instant enrolledAt)
    {
        this(id, studentId, groupId, academicPeriodId, enrolledAt, null);
    }

    public GroupEnrollmentEntity(UUID id, long studentId, UUID groupId,
                                 long academicPeriodId, Instant enrolledAt, Instant leftAt)
    {
        this.id = id;
        this.studentId = studentId;
        this.groupId = groupId;
        this.academicPeriodId = academicPeriodId;
        this.enrolledAt = enrolledAt;
        this.leftAt = leftAt;
    }

    public UUID getId() { return id; }
    public long getStudentId() { return studentId; }
    public UUID getGroupId() { return groupId; }
    public long getAcademicPeriodId() { return academicPeriodId; }
    public Instant getEnrolledAt() { return enrolledAt; }
    public Instant getLeftAt() { return leftAt; }
    public void setLeftAt(Instant leftAt) { this.leftAt = leftAt; }
}
