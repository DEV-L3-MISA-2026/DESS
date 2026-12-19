package com.dess.assessment.application;

import java.math.BigDecimal;
import java.util.UUID;

import com.dess.assessment.domain.AssessmentType;

/**
 * @brief Request to create a retake of a normal assessment (DEC-2).
 *
 * <p>The retake takes the course and the class group of the original, so the caller does
 * not choose them again.</p>
 *
 * @param originalId the normal assessment that is retaken
 * @param title the title of the retake
 * @param type the kind of evaluation
 * @param maximumScore the highest score a result can carry
 * @param durationMinutes the duration, in minutes
 */
public record CreateRetakeCommand(UUID originalId, String title, AssessmentType type,
                                  BigDecimal maximumScore, Integer durationMinutes)
{
    public CreateRetakeCommand
    {
        if (originalId == null)
        {
            throw new IllegalArgumentException("originalId is required");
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
}
