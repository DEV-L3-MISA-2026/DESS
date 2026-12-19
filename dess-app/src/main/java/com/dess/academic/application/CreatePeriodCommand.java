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
 * @param owningUnitId identifier of the institution unit the period belongs to
 */
public record CreatePeriodCommand(String academicYear, int term, PeriodType type,
                                  int periodCount, String label, String owningUnitId)
{
    public CreatePeriodCommand
    {
        AcademicPeriod period = new AcademicPeriod(null, academicYear, term, type,
                periodCount, label, owningUnitId);
        academicYear = period.academicYear();
        label = period.label();
        owningUnitId = period.owningUnitId();
    }

    /**
     * Creates a period command without an owning unit. The period service fills
     * the first institution root automatically.
     *
     * @param academicYear academic year label
     * @param term period number
     * @param type period type
     * @param periodCount number of periods in the year
     * @param label optional custom label
     */
    public CreatePeriodCommand(String academicYear, int term, PeriodType type,
                               int periodCount, String label)
    {
        this(academicYear, term, type, periodCount, label, null);
    }

    /**
     * Returns a copy linked to an institution unit.
     *
     * @param unitId identifier of the owning institution unit
     * @return a command with the supplied owning unit
     */
    public CreatePeriodCommand withOwningUnitId(String unitId)
    {
        return new CreatePeriodCommand(academicYear, term, type, periodCount, label, unitId);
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
