package com.dess.assessment.application;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/**
 * @brief One assessment that counts in a program average, with the grade it brings.
 *
 * @param assessmentId the normal assessment; its retakes are folded into this line
 * @param title        title of the normal assessment
 * @param courseId     course of the assessment
 * @param credits      credits of the course in the program version
 * @param gradeOn20    grade brought to a scale of 20, or null when no grade is entered yet
 * @param fromRetake   true when the counted grade comes from a retake
 */
public record ProgramAverageLine(UUID assessmentId, String title, UUID courseId, int credits,
                                 BigDecimal gradeOn20, boolean fromRetake)
{
    public ProgramAverageLine
    {
        Objects.requireNonNull(assessmentId, "assessmentId");
        Objects.requireNonNull(courseId, "courseId");
        title = title == null ? "" : title;
        if (credits <= 0)
        {
            throw new IllegalArgumentException("credits must be positive");
        }
    }

    /**
     * @return true while no grade is entered for the assessment or any of its retakes
     */
    public boolean missing()
    {
        return gradeOn20 == null;
    }
}
