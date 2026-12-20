package com.dess.platform.web.view;

import java.util.List;

/**
 * Chosen hierarchy context for the exam section: one institution unit, or
 * the whole perimeter of the signed in account when no unit is chosen.
 * The hub shows the selector, every exam page shows the context bar.
 */
public final class HierarchyContextView
{
    private final String unitId;
    private final String label;
    private final List<Option> options;

    public HierarchyContextView(String unitId, String label, List<Option> options)
    {
        this.unitId = unitId == null ? "" : unitId;
        this.label = label == null ? "" : label;
        this.options = options == null ? List.of() : List.copyOf(options);
    }

    public static HierarchyContextView none()
    {
        return new HierarchyContextView("", "", List.of());
    }

    public String getUnitId()
    {
        return unitId;
    }

    public String getLabel()
    {
        return label;
    }

    public List<Option> getOptions()
    {
        return options;
    }

    public boolean isActive()
    {
        return !unitId.isBlank();
    }

    public boolean isHasOptions()
    {
        return !options.isEmpty();
    }
}
