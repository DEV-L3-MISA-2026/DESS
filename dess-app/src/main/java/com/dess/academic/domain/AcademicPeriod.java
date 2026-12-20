package com.dess.academic.domain;

import java.time.LocalDate;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * @brief Period of an academic year.
 *
 * <p>The type decides how many periods the year has. The term is the position
 * of this period inside that year, starting at 1. A custom type also stores
 * the chosen count; the other types always use the count of their type.</p>
 *
 * @param id period identifier, or {@code null} before persistence
 * @param academicYear academic year label, for example {@code 2026-2027}
 * @param term period number, starting at 1
 * @param type period type
 * @param periodCount number of periods in the year
 * @param label optional custom label, used by custom and untyped periods
 * @param owningUnitId identifier of the institution unit the period belongs to,
 *                     or {@code null} for a legacy period
 * @param startsAt       first day of the period, or {@code null} when the period has no dates yet
 * @param endsAt         last day of the period, or {@code null} together with startsAt
 */
public record AcademicPeriod(Long id, String academicYear, int term, PeriodType type,
                             int periodCount, String label, String owningUnitId,
                             LocalDate startsAt, LocalDate endsAt)
{
    private static final Pattern YEAR_PATTERN = Pattern.compile("[0-9]{4}-[0-9]{4}");
    private static final int MAX_LABEL_LENGTH = 100;

    public AcademicPeriod
    {
        Objects.requireNonNull(academicYear, "academicYear");
        if (!YEAR_PATTERN.matcher(academicYear).matches())
        {
            throw new IllegalArgumentException("L'année universitaire doit être au format 2026-2027");
        }
        String[] years = academicYear.split("-");
        if (Integer.parseInt(years[1]) != Integer.parseInt(years[0]) + 1)
        {
            throw new IllegalArgumentException("L'année universitaire doit couvrir deux années consécutives");
        }
        Objects.requireNonNull(type, "type");

        if (type.hasCustomPeriodCount())
        {
            if (periodCount < 1 || periodCount > PeriodType.MAX_PERIOD_COUNT)
            {
                throw new IllegalArgumentException("Le nombre de périodes doit être compris entre 1 et "
                        + PeriodType.MAX_PERIOD_COUNT);
            }
        }
        else if (periodCount != type.periodCount())
        {
            throw new IllegalArgumentException("Le type " + type.name()
                    + " impose " + type.periodCount() + " période(s)");
        }

        if (term < 1 || term > periodCount)
        {
            throw new IllegalArgumentException("Le numéro de période doit être compris entre 1 et "
                    + periodCount);
        }

        label = label == null ? null : label.trim();
        if (label != null && label.isEmpty())
        {
            label = null;
        }
        if (label != null && label.length() > MAX_LABEL_LENGTH)
        {
            throw new IllegalArgumentException("Le nom de la période ne doit pas dépasser "
                    + MAX_LABEL_LENGTH + " caractères");
        }

        owningUnitId = owningUnitId == null ? null : owningUnitId.trim();
        if (owningUnitId != null && owningUnitId.isEmpty())
        {
            owningUnitId = null;
        }

        if ((startsAt == null) != (endsAt == null))
        {
            throw new IllegalArgumentException(
                    "Les dates de début et de fin de période doivent être données ensemble");
        }
        if (startsAt != null && endsAt.isBefore(startsAt))
        {
            throw new IllegalArgumentException("La fin de période ne peut précéder son début");
        }
    }

    /**
     * Builds a period without an owning institution unit, for legacy rows.
     *
     * @param id period identifier, or {@code null}
     * @param academicYear academic year label
     * @param term period number
     * @param type period type
     * @param periodCount number of periods in the year
     * @param label optional custom label
     */
    public AcademicPeriod(Long id, String academicYear, int term, PeriodType type,
                          int periodCount, String label)
    {
        this(id, academicYear, term, type, periodCount, label, null, null, null);
    }

    /**
     * Builds a period without dates, for legacy rows.
     *
     * @param id period identifier, or {@code null}
     * @param academicYear academic year label
     * @param term period number
     * @param type period type
     * @param periodCount number of periods in the year
     * @param label optional custom label
     * @param owningUnitId identifier of the institution unit the period belongs to
     */
    public AcademicPeriod(Long id, String academicYear, int term, PeriodType type,
                          int periodCount, String label, String owningUnitId)
    {
        this(id, academicYear, term, type, periodCount, label, owningUnitId, null, null);
    }

    /**
     * Builds a period with the default count of its type.
     *
     * @param id period identifier, or {@code null}
     * @param academicYear academic year label
     * @param term period number
     * @param type period type
     */
    public AcademicPeriod(Long id, String academicYear, int term, PeriodType type)
    {
        this(id, academicYear, term, type, type.defaultPeriodCount(), null);
    }

    /**
     * Keeps the historical three-term behaviour for callers that do not know
     * the type yet, such as old tests and the legacy repository.
     *
     * @param id period id
     * @param academicYear academic year
     * @param term period number
     */
    public AcademicPeriod(Long id, String academicYear, int term)
    {
        this(id, academicYear, term, PeriodType.TRIMESTER);
    }
}
