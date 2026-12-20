package com.dess.assessment.infrastructure.persistence.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** JPA mapping of attendance settings of one exam session. */
@Entity
@Table(name = "exam_attendance_session")
public class AttendanceSessionEntity
{
    @Id
    @Column(name = "session_id", nullable = false)
    private UUID sessionId;

    @Column(name = "placement_mode", nullable = false, length = 20)
    private String placementMode;

    @Column(name = "closed_at")
    private OffsetDateTime closedAt;

    @Column(name = "closed_by", length = 200)
    private String closedBy;

    protected AttendanceSessionEntity()
    {
    }

    public AttendanceSessionEntity(UUID sessionId, String placementMode,
                                   OffsetDateTime closedAt, String closedBy)
    {
        this.sessionId = sessionId;
        this.placementMode = placementMode;
        this.closedAt = closedAt;
        this.closedBy = closedBy;
    }

    public UUID getSessionId() { return sessionId; }
    public String getPlacementMode() { return placementMode; }
    public OffsetDateTime getClosedAt() { return closedAt; }
    public String getClosedBy() { return closedBy; }
    public void setPlacementMode(String placementMode) { this.placementMode = placementMode; }
    public void setClosedAt(OffsetDateTime closedAt) { this.closedAt = closedAt; }
    public void setClosedBy(String closedBy) { this.closedBy = closedBy; }
}
