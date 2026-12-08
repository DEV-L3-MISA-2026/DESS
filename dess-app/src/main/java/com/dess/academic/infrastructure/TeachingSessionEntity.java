package com.dess.academic.infrastructure;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import com.dess.academic.domain.TeachingSessionStatus;

/**
 * @brief JPA mapping of one teaching session.
 *
 * <p>The room id carries no foreign key, like an exam session: scheduling owns
 * the room table and the booking service validates the reservation.</p>
 */
@Entity
@Table(name = "teaching_session")
public class TeachingSessionEntity
{
    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(name = "course_offering_id", nullable = false, updatable = false)
    private UUID courseOfferingId;

    @Column(name = "room_id", nullable = false)
    private UUID roomId;

    @Column(name = "starts_at", nullable = false)
    private OffsetDateTime startsAt;

    @Column(name = "ends_at", nullable = false)
    private OffsetDateTime endsAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "created_by", nullable = false, updatable = false, length = 200)
    private String createdBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private TeachingSessionStatus status;

    @Column(name = "cancelled_by", length = 200)
    private String cancelledBy;

    @Column(name = "cancelled_at")
    private OffsetDateTime cancelledAt;

    @Column(name = "pattern_id")
    private UUID patternId;

    protected TeachingSessionEntity()
    {
    }

    public TeachingSessionEntity(UUID id, UUID courseOfferingId, UUID roomId,
                                 OffsetDateTime startsAt, OffsetDateTime endsAt,
                                 OffsetDateTime createdAt, String createdBy,
                                 TeachingSessionStatus status, String cancelledBy,
                                 OffsetDateTime cancelledAt, UUID patternId)
    {
        this.id = id;
        this.courseOfferingId = courseOfferingId;
        this.roomId = roomId;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
        this.status = status;
        this.cancelledBy = cancelledBy;
        this.cancelledAt = cancelledAt;
        this.patternId = patternId;
    }

    public void update(UUID roomId, OffsetDateTime startsAt, OffsetDateTime endsAt,
                       TeachingSessionStatus status, String cancelledBy,
                       OffsetDateTime cancelledAt, UUID patternId)
    {
        this.roomId = roomId;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.status = status;
        this.cancelledBy = cancelledBy;
        this.cancelledAt = cancelledAt;
        this.patternId = patternId;
    }

    public UUID getId() { return id; }
    public UUID getCourseOfferingId() { return courseOfferingId; }
    public UUID getRoomId() { return roomId; }
    public OffsetDateTime getStartsAt() { return startsAt; }
    public OffsetDateTime getEndsAt() { return endsAt; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public String getCreatedBy() { return createdBy; }
    public TeachingSessionStatus getStatus() { return status; }
    public String getCancelledBy() { return cancelledBy; }
    public OffsetDateTime getCancelledAt() { return cancelledAt; }
    public UUID getPatternId() { return patternId; }
}
