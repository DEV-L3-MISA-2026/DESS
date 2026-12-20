package com.dess.assessment.infrastructure.persistence.entity;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** JPA mapping of the real seat recorded on the day. */
@Entity
@Table(name = "exam_actual_seat")
public class ActualSeatEntity
{
    @EmbeddedId
    private SeatAssignmentId id;

    @Column(name = "seat_number", nullable = false)
    private int seatNumber;

    @Column(name = "updated_by", nullable = false, length = 200)
    private String updatedBy;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected ActualSeatEntity()
    {
    }

    public ActualSeatEntity(java.util.UUID sessionId, long personId, int seatNumber,
                            String updatedBy, OffsetDateTime updatedAt)
    {
        this.id = new SeatAssignmentId(sessionId, personId);
        this.seatNumber = seatNumber;
        this.updatedBy = updatedBy;
        this.updatedAt = updatedAt;
    }

    public java.util.UUID getSessionId() { return id.getSessionId(); }
    public long getPersonId() { return id.getPersonId(); }
    public int getSeatNumber() { return seatNumber; }
    public String getUpdatedBy() { return updatedBy; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setSeatNumber(int seatNumber) { this.seatNumber = seatNumber; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
