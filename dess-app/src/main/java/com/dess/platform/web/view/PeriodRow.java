package com.dess.platform.web.view;

import com.dess.academic.domain.PeriodType;
import com.dess.shared.i18n.Messages;

import java.util.Locale;
import java.util.Objects;

/** One academic period row. */
public final class PeriodRow
{
    private final Long id;
    private final String academicYear;
    private final int term;
    private final PeriodType type;
    private final int periodCount;
    private final String label;
    private final String owningUnitId;
    private final String owningUnitName;

    /**
     * @param id row identifier, or null when the row has none
     * @param academicYear academic year label
     * @param term period number
     * @param type period type
     * @param periodCount number of periods in the academic year
     * @param label optional custom label
     * @param owningUnitId identifier of the linked institution unit
     * @param owningUnitName display name of the linked institution unit
     */
    public PeriodRow(Long id, String academicYear, int term, PeriodType type, int periodCount,
                     String label, String owningUnitId, String owningUnitName)
    {
        this.id = id;
        this.academicYear = Objects.requireNonNull(academicYear,
                "academicYear is required");
        this.type = Objects.requireNonNull(type, "type is required");
        this.term = term;
        this.periodCount = periodCount;
        this.label = label == null || label.isBlank() ? null : label.trim();
        this.owningUnitId = owningUnitId == null || owningUnitId.isBlank()
                ? null : owningUnitId.trim();
        this.owningUnitName = owningUnitName == null || owningUnitName.isBlank()
                ? null : owningUnitName.trim();
    }

    /**
     * Builds a row without an identifier.
     *
     * @param academicYear academic year label
     * @param term period number
     * @param type period type
     * @param periodCount number of periods in the academic year
     * @param label optional custom label
     * @param owningUnitId identifier of the linked institution unit
     * @param owningUnitName display name of the linked institution unit
     */
    public PeriodRow(String academicYear, int term, PeriodType type, int periodCount,
                     String label, String owningUnitId, String owningUnitName)
    {
        this(null, academicYear, term, type, periodCount, label, owningUnitId, owningUnitName);
    }

    /**
     * Builds a row without an institution unit.
     *
     * @param academicYear academic year label
     * @param term period number
     * @param type period type
     * @param periodCount number of periods in the academic year
     * @param label optional custom label
     */
    public PeriodRow(String academicYear, int term, PeriodType type, int periodCount,
                     String label)
    {
        this(null, academicYear, term, type, periodCount, label, null, null);
    }

    /**
     * Builds a row with the default count of the type.
     *
     * @param academicYear academic year label
     * @param term period number
     * @param type period type
     */
    public PeriodRow(String academicYear, int term, PeriodType type)
    {
        this(academicYear, term, type, type.defaultPeriodCount(), null);
    }

    /**
     * Keeps the old three-term call sites working.
     *
     * @param academicYear academic year label
     * @param term period number
     */
    public PeriodRow(String academicYear, int term)
    {
        this(academicYear, term, PeriodType.TRIMESTER);
    }

    public PeriodRow(long id, String academicYear, int term, PeriodType type,
                     int periodCount, String label)
    {
        this(id, academicYear, term, type, periodCount, label, null, null);
    }

    public String getAcademicYear()
    {
        return academicYear;
    }

    public int getTerm()
    {
        return term;
    }

    public PeriodType getType()
    {
        return type;
    }

    public int getPeriodCount()
    {
        return periodCount;
    }

    public String getLabel()
    {
        return label;
    }

    public String getOwningUnitId()
    {
        return owningUnitId;
    }

    public String getOwningUnitName()
    {
        return owningUnitName;
    }

    public boolean isCustom()
    {
        return type.hasCustomPeriodCount();
    }

    public String getTypeCode()
    {
        return type.name();
    }

    public String getTypeLabel()
    {
        return typeLabel(type, periodCount);
    }

    public String getTermLabel()
    {
        return termLabel(type, term, label);
    }

    /**
     * @param type period type
     * @return the short type name, for example "Semestre"
     */
    public static String typeLabel(PeriodType type)
    {
        return Messages.get("academic.periodType." + type.name().toLowerCase(Locale.ROOT));
    }

    /**
     * @param type period type
     * @param periodCount number of periods in the academic year
     * @return the type name, with its count for a custom subdivision
     */
    public static String typeLabel(PeriodType type, int periodCount)
    {
        String label = typeLabel(type);

        if (type.hasCustomPeriodCount())
        {
            return Messages.get("academic.periodTypeWithCount", label,
                    Messages.count(periodCount, "academic.periodTypeCount.one",
                            "academic.periodTypeCount.many"));
        }

        return label;
    }

    /**
     * @param type period type
     * @param term period number
     * @return the full period label, for example "Semestre 2"
     */
    public static String termLabel(PeriodType type, int term)
    {
        return termLabel(type, term, null);
    }

    /**
     * @param type period type
     * @param term period number
     * @param label optional custom label
     * @return the custom label when present, otherwise the type and number
     */
    public static String termLabel(PeriodType type, int term, String label)
    {
        if (label != null && !label.isBlank())
        {
            return label.trim();
        }

        return Messages.get("academic.periodLabel." + type.name().toLowerCase(Locale.ROOT),
                term);
    }

    public Long getId() { return id; }
}
