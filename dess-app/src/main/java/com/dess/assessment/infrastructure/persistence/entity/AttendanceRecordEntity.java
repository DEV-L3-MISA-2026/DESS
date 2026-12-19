package com.dess.assessment.infrastructure.persistence.entity;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** JPA mapping of one marked attendance. */
@Entity
@Table(name = "exam_attendance")
public class AttendanceRecordEntity
{
    @EmbeddedId
    private SeatAssignmentId id;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "marked_at", nullable = false)
    private OffsetDateTime markedAt;

    @Column(name = "marked_by", nullable = false, length = 200)
    private String markedBy;

    @Column(name = "method", nullable = false, length = 20)
    private String method;

    protected AttendanceRecordEntity()
    {
    }

    public AttendanceRecordEntity(java.util.UUID sessionId, long personId, String status,
                                  OffsetDateTime markedAt, String markedBy, String method)
    {
        this.id = new SeatAssignmentId(sessionId, personId);
        this.status = status;
        this.markedAt = markedAt;
        this.markedBy = markedBy;
        this.method = method;
    }

    public java.util.UUID getSessionId() { return id.getSessionId(); }
    public long getPersonId() { return id.getPersonId(); }
    public String getStatus() { return status; }
    public OffsetDateTime getMarkedAt() { return markedAt; }
    public String getMarkedBy() { return markedBy; }
    public String getMethod() { return method; }
    public void setStatus(String status) { this.status = status; }
    public void setMarkedAt(OffsetDateTime markedAt) { this.markedAt = markedAt; }
    public void setMarkedBy(String markedBy) { this.markedBy = markedBy; }
    public void setMethod(String method) { this.method = method; }
}
