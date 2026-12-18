package com.dess.platform.web.view;

import java.util.Objects;

/** One course delivered to the signed-in student's class groups. */
public final class StudentCourseRow
{
    private final String code;
    private final String title;
    private final String period;
    private final String groups;

    /**
     * @param code course code
     * @param title course title
     * @param period academic year and period label
     * @param groups class group codes
     */
    public StudentCourseRow(String code, String title, String period, String groups)
    {
        this.code = Objects.requireNonNull(code, "code is required");
        this.title = Objects.requireNonNull(title, "title is required");
        this.period = Objects.requireNonNull(period, "period is required");
        this.groups = Objects.requireNonNull(groups, "groups is required");
    }

    public String getCode()
    {
        return code;
    }

    public String getTitle()
    {
        return title;
    }

    public String getPeriod()
    {
        return period;
    }

    public String getGroups()
    {
        return groups;
    }
}
