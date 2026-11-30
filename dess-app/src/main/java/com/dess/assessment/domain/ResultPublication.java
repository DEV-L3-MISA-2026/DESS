package com.dess.assessment.domain;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.UUID;

/**
 * @brief One assessment's published result set.
 *
 * <p>Publication is explicit: nothing is sent to candidates before the
 * result set is published, and a result set is published once.</p>
 */
public record ResultPublication(UUID assessmentId, String publishedBy,
                                OffsetDateTime publishedAt)
{
    public ResultPublication
    {
        Objects.requireNonNull(assessmentId, "assessmentId is required");
        if (publishedBy == null || publishedBy.isBlank())
        {
            throw new IllegalArgumentException("publishedBy is required");
        }
        if (publishedBy.length() > 200)
        {
            throw new IllegalArgumentException("publishedBy must contain at most 200 characters");
        }
        Objects.requireNonNull(publishedAt, "publishedAt is required");
        publishedBy = publishedBy.trim();
        publishedAt = publishedAt.withOffsetSameInstant(ZoneOffset.UTC);
    }

    /**
     * @brief Publishes a result set now.
     * @param assessmentId the assessment whose results are published
     * @param publishedBy who publishes the results
     * @return the new publication
     */
    public static ResultPublication publish(UUID assessmentId, String publishedBy)
    {
        return new ResultPublication(assessmentId, publishedBy,
                OffsetDateTime.now(ZoneOffset.UTC));
    }
}
