package com.dess.platform.web.view;

/** One checkbox person in a session request form. */
public final class PersonChoice
{
    private final long id;
    private final String name;
    private final String detail;
    private final boolean checked;

    public PersonChoice(long id, String name, String detail, boolean checked)
    {
        this.id = id;
        this.name = name == null ? "" : name;
        this.detail = detail == null ? "" : detail;
        this.checked = checked;
    }

    public long getId() { return id; }
    public String getName() { return name; }
    public String getDetail() { return detail; }
    public boolean isChecked() { return checked; }
    public String getCheckedAttribute() { return checked ? "checked" : ""; }
}
