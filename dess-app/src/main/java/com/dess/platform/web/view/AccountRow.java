package com.dess.platform.web.view;

import java.util.Objects;

/** One account row on the security page. */
public record AccountRow(String username, String displayName, String roles, Badge status)
{
    /**
     * @param username sign-in name
     * @param displayName visible name
     * @param roles comma-separated role codes
     * @param active whether the account is active
     */
    public AccountRow(String username, String displayName, String roles, boolean active)
    {
        this(username, displayName, roles, Badge.active(active));
    }

    public AccountRow
    {
        Objects.requireNonNull(username, "username is required");
        Objects.requireNonNull(displayName, "displayName is required");
        Objects.requireNonNull(roles, "roles is required");
        Objects.requireNonNull(status, "status is required");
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
}
