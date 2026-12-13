package com.dess.academic.application;

import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.PeriodType;

/**
 * Données de création d'une période académique.
 *
 * @param academicYear academic year label
 * @param term period number
 * @param type period type
 * @param periodCount number of periods in the year
 * @param label optional custom label
 */
public record CreatePeriodCommand(String academicYear, int term, PeriodType type,
                                  int periodCount, String label)
{
    public CreatePeriodCommand
    {
        AcademicPeriod period = new AcademicPeriod(null, academicYear, term, type,
                periodCount, label);
        academicYear = period.academicYear();
        label = period.label();
    }

    /**
     * Creates a period with the default count of its type.
     *
     * @param academicYear academic year
     * @param term period number
     * @param type period type
     */
    public CreatePeriodCommand(String academicYear, int term, PeriodType type)
    {
        this(academicYear, term, type,
                type == null ? 0 : type.defaultPeriodCount(), null);
    }

    /**
     * Creates a three-term period for callers that predate period types.
     *
     * @param academicYear academic year
     * @param term period number
     */
    public CreatePeriodCommand(String academicYear, int term)
    {
        this(academicYear, term, PeriodType.TRIMESTER);
    }
}
