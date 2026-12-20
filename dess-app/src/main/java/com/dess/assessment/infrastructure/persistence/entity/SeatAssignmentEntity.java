package com.dess.assessment.infrastructure.persistence.entity;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * @brief JPA mapping of one candidate's seat in one exam session.
 *
 * <p>The table is created by Flyway. The primary key is the session and
 * the candidate; a unique constraint keeps a seat number from being
 * assigned twice in one session.</p>
 */
@Entity
@Table(name = "exam_session_seat")
public class SeatAssignmentEntity
{
    @EmbeddedId
    private SeatAssignmentId id;

    @Column(name = "seat_number", nullable = false)
    private int seatNumber;

    @Column(name = "source", nullable = false, length = 20)
    private String source = "MANUAL";

    protected SeatAssignmentEntity()
    {
    }

    public SeatAssignmentEntity(UUID sessionId, long personId, int seatNumber)
    {
        this.id = new SeatAssignmentId(sessionId, personId);
        this.seatNumber = seatNumber;
    }

    public UUID getSessionId() { return id.getSessionId(); }
    public long getPersonId() { return id.getPersonId(); }
    public int getSeatNumber() { return seatNumber; }
    public void setSeatNumber(int seatNumber) { this.seatNumber = seatNumber; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
}
