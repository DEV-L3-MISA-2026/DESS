package com.dess.platform.web.view;

import java.util.Objects;

/** One program enrollment of the signed-in student. */
public final class StudentProgramRow
{
    private final String program;
    private final String version;
    private final String startDate;
    private final String endDate;
    private final Badge status;

    /**
     * @param program program code and name
     * @param version program version code
     * @param startDate enrollment start date
     * @param endDate enrollment end date, or an empty string
     * @param status enrollment status badge
     */
    public StudentProgramRow(String program, String version, String startDate, String endDate,
                             Badge status)
    {
        this.program = Objects.requireNonNull(program, "program is required");
        this.version = Objects.requireNonNull(version, "version is required");
        this.startDate = Objects.requireNonNull(startDate, "startDate is required");
        this.endDate = Objects.requireNonNull(endDate, "endDate is required");
        this.status = Objects.requireNonNull(status, "status is required");
    }

    public String getProgram()
    {
        return program;
    }

    public String getVersion()
    {
        return version;
    }

    public String getStartDate()
    {
        return startDate;
    }

    public String getEndDate()
    {
        return endDate;
    }

    public Badge getStatus()
    {
        return status;
    }
}
