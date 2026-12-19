package com.dess.platform.web.view;

import java.util.Objects;

/** One program row on the academic page. */
public final class ProgramRow
{
    private final long id;
    private final String code;
    private final String name;
    private final Badge status;
    private final boolean active;

    /**
     * @param code program code
     * @param name program name
     * @param active whether the program is active
     */
    public ProgramRow(String code, String name, boolean active)
    {
        this(0, code, name, active);
    }

    /**
     * @param id program id
     * @param code program code
     * @param name program name
     * @param active whether the program is active
     */
    public ProgramRow(long id, String code, String name, boolean active)
    {
        this.id = id;
        this.code = Objects.requireNonNull(code, "code is required");
        this.name = Objects.requireNonNull(name, "name is required");
        this.active = active;
        this.status = Badge.active(active);
    }

    public long getId()
    {
        return id;
    }

    public String getCode()
    {
        return code;
    }

    public String getName()
    {
        return name;
    }

    public Badge getStatus()
    {
        return status;
    }

    public boolean isActive()
    {
        return active;
    }

    public boolean isInactive()
    {
        return !active;
    }
}
