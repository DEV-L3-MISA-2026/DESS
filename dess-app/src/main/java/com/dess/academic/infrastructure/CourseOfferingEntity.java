package com.dess.academic.infrastructure;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

/**
 * @brief JPA mapping of one course offering.
 *
 * <p>The tables are created by Flyway. The element collection keeps the group
 * ids in the order chosen when the offering was created, and the table's
 * primary key stops the same group from appearing twice.</p>
 */
@Entity
@Table(name = "course_offering")
public class CourseOfferingEntity
{
    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(name = "course_id", nullable = false, updatable = false)
    private UUID courseId;

    @Column(name = "academic_period_id", nullable = false, updatable = false)
    private long academicPeriodId;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "course_offering_group",
            joinColumns = @JoinColumn(name = "course_offering_id"))
    @OrderColumn(name = "position")
    @Column(name = "group_id", nullable = false)
    private List<UUID> groupIds = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected CourseOfferingEntity()
    {
    }

    public CourseOfferingEntity(UUID id, UUID courseId, long academicPeriodId,
                                List<UUID> groupIds, Instant createdAt)
    {
        this.id = id;
        this.courseId = courseId;
        this.academicPeriodId = academicPeriodId;
        this.groupIds = new ArrayList<>(groupIds);
        this.createdAt = createdAt;
    }

    public void update(List<UUID> groupIds)
    {
        this.groupIds.clear();
        this.groupIds.addAll(groupIds);
    }

    public UUID getId() { return id; }
    public UUID getCourseId() { return courseId; }
    public long getAcademicPeriodId() { return academicPeriodId; }
    public List<UUID> getGroupIds() { return groupIds; }
    public Instant getCreatedAt() { return createdAt; }
}
