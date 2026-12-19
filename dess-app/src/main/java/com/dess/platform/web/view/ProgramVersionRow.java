package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;
import java.util.Objects;

/**
 * One program version row on the program detail page.
 *
 * <p>The tone and the label of the status badge are decided here, so the JSP
 * never maps a status itself.</p>
 */
public final class ProgramVersionRow
{
    private final long id;
    private final String code;
    private final String status;
    private final int minCredits;
    private final Integer maxCredits;
    private final boolean selected;
    private final String periodLabel;
    private final java.time.LocalDate compatibilityEffectiveTo;

    /**
     * @param id version id
     * @param code version code
     * @param status stored status name
     * @param minCredits minimum credit total
     * @param maxCredits maximum credit total, may be {@code null}
     * @param selected whether this version is open on the page
     */
    public ProgramVersionRow(long id, String code, String status,
                              int minCredits, Integer maxCredits, boolean selected)
    {
        this(id, code, status, minCredits, maxCredits, selected, null);
    }

    public ProgramVersionRow(long id, String code, String status,
                              int minCredits, Integer maxCredits, boolean selected,
                              String periodLabel)
    {
        this.periodLabel = periodLabel;
        this.id = id;
        this.code = Objects.requireNonNull(code, "code is required");
        this.status = Objects.requireNonNull(status, "status is required");
        this.minCredits = minCredits;
        this.maxCredits = maxCredits;
        this.selected = selected;
        this.compatibilityEffectiveTo = null;
    }

    /**
     * @param periodLabel academic period of the version, e.g. "2026-2027 · S1"; {@code null}
     *                    for a version created before versions were tied to a period
     */
    public ProgramVersionRow(long id, String code, java.time.LocalDate effectiveFrom,
                              java.time.LocalDate effectiveTo, String status,
                              int minCredits, Integer maxCredits, boolean selected,
                              String periodLabel)
    {
        this.periodLabel = periodLabel;
        this.id = id;
        this.code = Objects.requireNonNull(code, "code is required");
        this.status = Objects.requireNonNull(status, "status is required");
        this.minCredits = minCredits;
        this.maxCredits = maxCredits;
        this.selected = selected;
        this.compatibilityEffectiveTo = effectiveTo;
    }

    /**
     * @deprecated Use {@link #ProgramVersionRow(long, String, String, int, Integer, boolean)}
     */
    @Deprecated(since = "dess-platform-web 23.10.0")
    public ProgramVersionRow(long id, String code,
                             java.time.LocalDate effectiveFrom,
                             java.time.LocalDate effectiveTo,
                             String status, int minCredits,
                             Integer maxCredits, boolean selected)
    {
        this.id = id;
        this.code = Objects.requireNonNull(code, "code is required");
        this.status = Objects.requireNonNull(status, "status is required");
        this.minCredits = minCredits;
        this.maxCredits = maxCredits;
        this.selected = selected;
        this.compatibilityEffectiveTo = effectiveTo;
        this.periodLabel = null;
    }

    public long getId()
    {
        return id;
    }

    /** @return the period label, or "—" when the version has no period */
    public String getPeriodLabel()
    {
        return periodLabel == null || periodLabel.isBlank() ? "—" : periodLabel;
    }

    public String getCode()
    {
        return code;
    }

    public String getCreditsLabel()
    {
        return Messages.get("academic.creditRange", minCredits,
                maxCredits == null ? Messages.get("academic.noMaximum") : maxCredits);
    }

    public int getMinCredits()
    {
        return minCredits;
    }

    public Integer getMaxCredits()
    {
        return maxCredits;
    }

    public String getStatus()
    {
        return status;
    }

    public boolean isSelected()
    {
        return selected;
    }

    public boolean isActivatable()
    {
        return "DRAFT".equals(status);
    }

    public boolean isArchivable()
    {
        return !"ARCHIVED".equals(status);
    }

    public boolean isArchived()
    {
        return "ARCHIVED".equals(status);
    }

    public boolean isActive()
    {
        return "ACTIVE".equals(status);
    }

    public boolean isDeactivatable()
    {
        return "ACTIVE".equals(status);
    }

    public boolean isUnarchivable()
    {
        return "ARCHIVED".equals(status);
    }

    public Badge getStatusBadge()
    {
        return switch (status)
        {
            case "ACTIVE" -> Badge.of("ok", Messages.get("badge.active"));
            case "ARCHIVED" -> Badge.of("off", Messages.get("badge.archived"));
            default -> Badge.of("info", Messages.get("badge.draft"));
        };
    }

    public String getEffectiveToLabel()
    {
        return compatibilityEffectiveTo == null ? "—" : compatibilityEffectiveTo.toString();
    }
}
