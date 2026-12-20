package com.dess.platform.web.view;

import java.util.Objects;

/** One ranked invigilator choice for a room and time range. */
public final class InvigilatorChoice
{
    private final String value;
    private final String name;
    private final String state;
    private final String stateLabel;
    private final String detail;
    private final String loadLabel;
    private final boolean selected;
    private final boolean selectable;

    public InvigilatorChoice(String value, String name, String state,
                             String stateLabel, String detail, String loadLabel,
                             boolean selected, boolean selectable)
    {
        this.value = Objects.requireNonNull(value, "value is required");
        this.name = Objects.requireNonNull(name, "name is required");
        this.state = Objects.requireNonNull(state, "state is required");
        this.stateLabel = Objects.requireNonNull(stateLabel, "stateLabel is required");
        this.detail = detail == null ? "" : detail;
        this.loadLabel = loadLabel == null ? "" : loadLabel;
        this.selected = selected;
        this.selectable = selectable;
    }

    public String getValue() { return value; }
    public String getName() { return name; }
    public String getState() { return state; }
    public String getStateLabel() { return stateLabel; }
    public String getDetail() { return detail; }
    public String getLoadLabel() { return loadLabel; }
    public boolean isSelected() { return selected; }
    public boolean isSelectable() { return selectable; }

    /**
     * A blocked teacher cannot be newly chosen. One kept from an earlier
     * slot stays enabled while checked, so the user can remove that kept
     * choice explicitly instead of losing it silently on submit.
     */
    public boolean isCheckboxDisabled()
    {
        return !selectable && !selected;
    }
}
