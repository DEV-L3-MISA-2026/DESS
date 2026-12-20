package com.dess.assessment.exception;

import java.time.LocalDate;

/**
 * @brief An exam session was asked outside the dates of its academic period (issue #106).
 *
 * <p>The fields let a page name the period and its bounds in the reader's language.</p>
 */
public class ExamSessionOutsidePeriodException extends InvalidAssessmentException
{
    private final String periodLabel;
    private final LocalDate startsAt;
    private final LocalDate endsAt;

    /**
     * @param periodLabel label of the academic period, shown to the user
     * @param startsAt    first day of the period
     * @param endsAt      last day of the period
     */
    public ExamSessionOutsidePeriodException(String periodLabel, LocalDate startsAt, LocalDate endsAt)
    {
        super("exam session is outside the academic period " + periodLabel
                + " (" + startsAt + " to " + endsAt + ")");
        this.periodLabel = periodLabel;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
    }

    public String periodLabel()
    {
        return periodLabel;
    }

    public LocalDate startsAt()
    {
        return startsAt;
    }

    public LocalDate endsAt()
    {
        return endsAt;
    }
}
