package com.dess.platform.web.view;

import java.util.Objects;
import java.util.UUID;

/** One course row on the academic page. */
public final class CourseRow
{
    private final UUID id;
    private final String code;
    private final String title;
    private final Badge status;

    public CourseRow(UUID id, String code, String title, boolean active)
    {
        this.id = id;
        this.code = Objects.requireNonNull(code, "code is required");
        this.title = Objects.requireNonNull(title, "title is required");
        this.status = Badge.active(active);
    }

    public CourseRow(String code, String title, boolean active)
    {
        this(null, code, title, active);
    }

    public UUID getId()
    {
        return id;
    }

    public String getCode()
    {
        return code;
    }

    public String getTitle()
    {
        return title;
    }

    public Badge getStatus()
    {
        return status;
    }
}
