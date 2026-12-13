package com.dess.assessment.application;

import java.math.BigDecimal;
import java.util.UUID;

import com.dess.assessment.domain.AssessmentType;

/**
 * @brief Data needed to update an assessment definition.
 *
 * <p>The id identifies the definition to edit; the other fields carry
 * the same meaning and validation as on creation. A missing duration
 * (null) is rejected here with a readable message, while a zero or
 * negative duration is rejected by the assessment domain record.</p>
 */
public record UpdateAssessmentCommand(UUID id, UUID courseId, UUID studentGroupId,
                                      String title, AssessmentType type,
                                      BigDecimal maximumScore,
                                      Integer durationMinutes)
{
    public UpdateAssessmentCommand
    {
        if (id == null)
        {
            throw new IllegalArgumentException("id is required");
        }
        if (courseId == null)
        {
            throw new IllegalArgumentException("courseId is required");
        }
        if (title == null || title.isBlank())
        {
            throw new IllegalArgumentException("title is required");
        }
        if (type == null)
        {
            throw new IllegalArgumentException("type is required");
        }
        if (maximumScore == null)
        {
            throw new IllegalArgumentException("maximumScore is required");
        }
        if (durationMinutes == null)
        {
            throw new IllegalArgumentException("durationMinutes is required");
        }
    }

    /** Update without a class group: the link is cleared. */
    public UpdateAssessmentCommand(UUID id, UUID courseId, String title,
                                   AssessmentType type, BigDecimal maximumScore,
                                   Integer durationMinutes)
    {
        this(id, courseId, null, title, type, maximumScore, durationMinutes);
    }
}
