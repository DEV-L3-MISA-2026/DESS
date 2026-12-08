package com.dess.academic.infrastructure;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * @brief JPA mapping of one weekly teaching pattern.
 *
 * <p>The table is created by Flyway. The room id carries no foreign key, like a
 * teaching session: scheduling owns the room table and the booking service
 * validates each occurrence.</p>
 */
@Entity
@Table(name = "teaching_pattern")
public class TeachingPatternEntity
{
    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(name = "course_offering_id", nullable = false, updatable = false)
    private UUID courseOfferingId;

    @Column(name = "room_id", nullable = false)
    private UUID roomId;

    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week", nullable = false, length = 9)
    private DayOfWeek dayOfWeek;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "created_by", nullable = false, updatable = false, length = 200)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    protected TeachingPatternEntity()
    {
    }

    public TeachingPatternEntity(UUID id, UUID courseOfferingId, UUID roomId,
                                 DayOfWeek dayOfWeek, LocalTime startTime,
                                 LocalTime endTime, String createdBy,
                                 OffsetDateTime createdAt)
    {
        this.id = id;
        this.courseOfferingId = courseOfferingId;
        this.roomId = roomId;
        this.dayOfWeek = dayOfWeek;
        this.startTime = startTime;
        this.endTime = endTime;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public UUID getCourseOfferingId() { return courseOfferingId; }
    public UUID getRoomId() { return roomId; }
    public DayOfWeek getDayOfWeek() { return dayOfWeek; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public String getCreatedBy() { return createdBy; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
