package com.dess.assessment.infrastructure;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * @brief JPA mapping of one assessment's published result set.
 *
 * <p>The table is created by Flyway.</p>
 */
@Entity
@Table(name = "result_publication")
public class ResultPublicationEntity
{
    @Id
    @Column(name = "assessment_id", nullable = false, updatable = false)
    private UUID assessmentId;

    @Column(name = "published_by", nullable = false, length = 200)
    private String publishedBy;

    @Column(name = "published_at", nullable = false)
    private OffsetDateTime publishedAt;

    protected ResultPublicationEntity()
    {
    }

    public ResultPublicationEntity(UUID assessmentId, String publishedBy,
                                   OffsetDateTime publishedAt)
    {
        this.assessmentId = assessmentId;
        this.publishedBy = publishedBy;
        this.publishedAt = publishedAt;
    }

    public UUID getAssessmentId() { return assessmentId; }
    public String getPublishedBy() { return publishedBy; }
    public OffsetDateTime getPublishedAt() { return publishedAt; }
}
