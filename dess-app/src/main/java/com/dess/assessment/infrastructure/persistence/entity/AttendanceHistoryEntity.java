package com.dess.assessment.infrastructure.persistence.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** JPA mapping of one attendance history trace. */
@Entity
@Table(name = "exam_attendance_history")
public class AttendanceHistoryEntity
{
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "session_id", nullable = false)
    private UUID sessionId;

    @Column(name = "person_id")
    private Long personId;

    @Column(name = "action", nullable = false, length = 40)
    private String action;

    @Column(name = "old_status", length = 20)
    private String oldStatus;

    @Column(name = "new_status", length = 20)
    private String newStatus;

    @Column(name = "proposed_seat")
    private Integer proposedSeat;

    @Column(name = "old_actual_seat")
    private Integer oldActualSeat;

    @Column(name = "new_actual_seat")
    private Integer newActualSeat;

    @Column(name = "reason", length = 500)
    private String reason;

    @Column(name = "actor", nullable = false, length = 200)
    private String actor;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected AttendanceHistoryEntity()
    {
    }

    public AttendanceHistoryEntity(UUID id, UUID sessionId, Long personId, String action,
                                   String oldStatus, String newStatus,
                                   Integer proposedSeat, Integer oldActualSeat,
                                   Integer newActualSeat, String reason, String actor,
                                   OffsetDateTime createdAt)
    {
        this.id = id;
        this.sessionId = sessionId;
        this.personId = personId;
        this.action = action;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        this.proposedSeat = proposedSeat;
        this.oldActualSeat = oldActualSeat;
        this.newActualSeat = newActualSeat;
        this.reason = reason;
        this.actor = actor;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public UUID getSessionId() { return sessionId; }
    public Long getPersonId() { return personId; }
    public String getAction() { return action; }
    public String getOldStatus() { return oldStatus; }
    public String getNewStatus() { return newStatus; }
    public Integer getProposedSeat() { return proposedSeat; }
    public Integer getOldActualSeat() { return oldActualSeat; }
    public Integer getNewActualSeat() { return newActualSeat; }
    public String getReason() { return reason; }
    public String getActor() { return actor; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
