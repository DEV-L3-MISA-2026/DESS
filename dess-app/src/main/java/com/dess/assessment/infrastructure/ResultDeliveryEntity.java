package com.dess.assessment.infrastructure;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import com.dess.assessment.domain.ResultDeliveryStatus;

/**
 * @brief JPA mapping of one candidate's result notification delivery.
 *
 * <p>The table is created by Flyway.</p>
 */
@Entity
@Table(name = "result_delivery")
public class ResultDeliveryEntity
{
    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(name = "assessment_id", nullable = false, updatable = false)
    private UUID assessmentId;

    @Column(name = "student_person_id", nullable = false, updatable = false)
    private long studentPersonId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ResultDeliveryStatus status;

    @Column(name = "attempted_at")
    private OffsetDateTime attemptedAt;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    protected ResultDeliveryEntity()
    {
    }

    public ResultDeliveryEntity(UUID id, UUID assessmentId, long studentPersonId,
                                ResultDeliveryStatus status, OffsetDateTime attemptedAt,
                                String failureReason)
    {
        this.id = id;
        this.assessmentId = assessmentId;
        this.studentPersonId = studentPersonId;
        this.status = status;
        this.attemptedAt = attemptedAt;
        this.failureReason = failureReason;
    }

    public UUID getId() { return id; }
    public UUID getAssessmentId() { return assessmentId; }
    public long getStudentPersonId() { return studentPersonId; }
    public ResultDeliveryStatus getStatus() { return status; }
    public OffsetDateTime getAttemptedAt() { return attemptedAt; }
    public String getFailureReason() { return failureReason; }

    public void setStatus(ResultDeliveryStatus status) { this.status = status; }
    public void setAttemptedAt(OffsetDateTime attemptedAt) { this.attemptedAt = attemptedAt; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
}
