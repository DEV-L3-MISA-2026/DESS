package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.time.LocalDate;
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
    private final LocalDate effectiveFrom;
    private final LocalDate effectiveTo;
    private final String status;
    private final int minCredits;
    private final Integer maxCredits;
    private final boolean selected;

    /**
     * @param id version id
     * @param code version code
     * @param effectiveFrom first day the version applies
     * @param effectiveTo last day the version applies, may be {@code null}
     * @param status stored status name
     * @param minCredits minimum credit total
     * @param maxCredits maximum credit total, may be {@code null}
     * @param selected whether this version is open on the page
     */
    public ProgramVersionRow(long id, String code, LocalDate effectiveFrom,
                              LocalDate effectiveTo, String status,
                              int minCredits, Integer maxCredits, boolean selected)
    {
        this.id = id;
        this.code = Objects.requireNonNull(code, "code is required");
        this.effectiveFrom = Objects.requireNonNull(effectiveFrom,
                "effectiveFrom is required");
        this.effectiveTo = effectiveTo;
        this.status = Objects.requireNonNull(status, "status is required");
        this.minCredits = minCredits;
        this.maxCredits = maxCredits;
        this.selected = selected;
    }

    public long getId()
    {
        return id;
    }

    public String getCode()
    {
        return code;
    }

    public String getEffectiveFromLabel()
    {
        return effectiveFrom.toString();
    }

    public String getEffectiveToLabel()
    {
        return effectiveTo == null ? "—" : effectiveTo.toString();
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

    public Badge getStatusBadge()
    {
        return switch (status)
        {
            case "ACTIVE" -> Badge.of("ok", Messages.get("badge.active"));
            case "ARCHIVED" -> Badge.of("off", Messages.get("badge.archived"));
            default -> Badge.of("info", Messages.get("badge.draft"));
        };
    }
}
