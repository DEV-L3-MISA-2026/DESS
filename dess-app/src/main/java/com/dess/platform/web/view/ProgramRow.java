package com.dess.platform.web.view;

import java.util.List;
import java.util.Objects;

/** One program row on the academic page. */
public final class ProgramRow
{
    private final long id;
    private final String code;
    private final String name;
    private final Badge status;
    private final List<ProgramVersionRow> versions;

    /**
     * @param id program ID
     * @param code program code
     * @param name program name
     * @param active whether the program is active
     */
    public ProgramRow(long id, String code, String name, boolean active,
                      List<ProgramVersionRow> versions)
    {
        this.id = id;
        this.code = Objects.requireNonNull(code, "code is required");
        this.name = Objects.requireNonNull(name, "name is required");
        this.status = Badge.active(active);
        this.versions = List.copyOf(versions);
    }

    public ProgramRow(String code, String name, boolean active)
    {
        this(0L, code, name, active, List.of());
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

    public List<ProgramVersionRow> getVersions()
    {
        return versions;
    }
}
