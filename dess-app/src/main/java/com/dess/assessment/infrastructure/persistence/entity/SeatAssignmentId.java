package com.dess.assessment.infrastructure.persistence.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Composite key of a seat assignment: one seat per candidate per session. */
@Embeddable
public class SeatAssignmentId implements Serializable
{
    @Column(name = "session_id", nullable = false)
    private UUID sessionId;

    @Column(name = "person_id", nullable = false)
    private long personId;

    protected SeatAssignmentId()
    {
    }

    public SeatAssignmentId(UUID sessionId, long personId)
    {
        this.sessionId = sessionId;
        this.personId = personId;
    }

    public UUID getSessionId() { return sessionId; }
    public long getPersonId() { return personId; }

    @Override
    public boolean equals(Object other)
    {
        if (this == other)
        {
            return true;
        }
        if (!(other instanceof SeatAssignmentId that))
        {
            return false;
        }
        return personId == that.personId && Objects.equals(sessionId, that.sessionId);
    }

    @Override
    public int hashCode()
    {
        return Objects.hash(sessionId, personId);
    }
}
