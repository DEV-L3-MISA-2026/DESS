package com.dess.assessment.application;

import java.math.BigDecimal;
import java.util.List;

/**
 * @brief A student's general average in one program version (ASM-1).
 *
 * @param studentPersonId the student
 * @param status          whether the average is known
 * @param average         average on 20 when the status is COMPLETE, otherwise null
 * @param lines           the assessments that count, one per normal assessment
 */
public record ProgramAverage(long studentPersonId, ProgramAverageStatus status, BigDecimal average,
                             List<ProgramAverageLine> lines)
{
    public ProgramAverage
    {
        lines = List.copyOf(lines);
        if ((status == ProgramAverageStatus.COMPLETE) != (average != null))
        {
            throw new IllegalArgumentException("an average is given only when it is complete");
        }
    }

    /**
     * @return how many counted assessments still have no grade
     */
    public long missingCount()
    {
        return lines.stream().filter(ProgramAverageLine::missing).count();
    }

    /**
     * @return the sum of the credits of the counted assessments
     */
    public int countedCredits()
    {
        return lines.stream().mapToInt(ProgramAverageLine::credits).sum();
    }
}
