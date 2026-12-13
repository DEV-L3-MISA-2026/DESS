package com.dess.academic.domain;

/**
 * @brief How one academic year is divided into periods.
 *
 * <p>The standard types fix how many periods an academic year contains. A
 * period number must stay inside that count, so a semester year cannot have a
 * third period and an annual year has only period 1. {@link #CUSTOM} lets the
 * caller choose the count; {@link #NONE} keeps a single period without a
 * standard type.</p>
 */
public enum PeriodType
{
    /** One period without a standard type. */
    NONE(1),

    /** The whole academic year is one period. */
    ANNUAL(1),

    /** Two semesters of about four months. */
    SEMESTER(2),

    /** Three trimesters. */
    TRIMESTER(3),

    /** Four bimesters of about two months. */
    BIMESTER(4),

    /** Two quadrimesters of about four months. */
    QUADRIMESTER(2),

    /**
     * A user-defined subdivision. The count is stored on the period and must
     * stay between 1 and {@link #MAX_PERIOD_COUNT}.
     */
    CUSTOM(12);

    /** Highest number of periods a custom year may have. */
    public static final int MAX_PERIOD_COUNT = 12;

    private final int periodCount;

    PeriodType(int periodCount)
    {
        this.periodCount = periodCount;
    }

    /**
     * @return the number of periods in one academic year, or the maximum for a
     *         custom subdivision
     */
    public int periodCount()
    {
        return periodCount;
    }

    /**
     * @return the count used when a caller does not supply one
     */
    public int defaultPeriodCount()
    {
        return this == CUSTOM ? 2 : periodCount;
    }

    /**
     * @return {@code true} when the caller supplies the number of periods
     */
    public boolean hasCustomPeriodCount()
    {
        return this == CUSTOM;
    }

    /**
     * Reads a stored period type.
     *
     * @param value stored code, case insensitive
     * @return the matching type
     * @throws IllegalArgumentException when the value is missing or unknown
     */
    public static PeriodType fromCode(String value)
    {
        if (value == null || value.isBlank())
        {
            throw new IllegalArgumentException("Le type de période est obligatoire");
        }

        try
        {
            return valueOf(value.trim().toUpperCase(java.util.Locale.ROOT));
        }
        catch (IllegalArgumentException exception)
        {
            throw new IllegalArgumentException("Type de période inconnu : " + value);
        }
    }
}
