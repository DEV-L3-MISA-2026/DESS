package com.dess.platform.web.view;

import java.util.Objects;

/** One current class group of the signed-in student. */
public final class StudentGroupRow
{
    private final String code;
    private final String name;
    private final String period;
    private final String enrolledAt;

    /**
     * @param code group code
     * @param name group name
     * @param period academic year and period label
     * @param enrolledAt formatted UTC enrollment time
     */
    public StudentGroupRow(String code, String name, String period, String enrolledAt)
    {
        this.code = Objects.requireNonNull(code, "code is required");
        this.name = Objects.requireNonNull(name, "name is required");
        this.period = Objects.requireNonNull(period, "period is required");
        this.enrolledAt = Objects.requireNonNull(enrolledAt, "enrolledAt is required");
    }

    public String getCode()
    {
        return code;
    }

    public String getName()
    {
        return name;
    }

    public String getPeriod()
    {
        return period;
    }

    public String getEnrolledAt()
    {
        return enrolledAt;
    }
}
