package com.dess.platform.web.view;

import java.util.Objects;

/** One account row on the security page. */
public record AccountRow(String id, String username, String displayName, String roles, Badge status)
{
    /**
     * Compatibility constructor for account rows without an identifier.
     */
    public AccountRow(String username, String displayName, String roles, boolean active)
    {
        this("", username, displayName, roles, Badge.active(active));
    }

    public AccountRow(String id, String username, String displayName,
                      String roles, boolean active)
    {
        this(id, username, displayName, roles, Badge.active(active));
    }

    public AccountRow
    {
        Objects.requireNonNull(id, "id is required");
        Objects.requireNonNull(username, "username is required");
        Objects.requireNonNull(displayName, "displayName is required");
        Objects.requireNonNull(roles, "roles is required");
        Objects.requireNonNull(status, "status is required");
    }

    public String getId()
    {
        return id;
    }

    public String getUsername()
    {
        return username;
    }

    public String getDisplayName()
    {
        return displayName;
    }

    public String getRoles()
    {
        return roles;
    }

    public Badge getStatus()
    {
        return status;
    }

    public boolean isActive()
    {
        return "ok".equals(status.getTone());
    }
}
