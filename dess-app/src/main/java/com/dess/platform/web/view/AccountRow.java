package com.dess.platform.web.view;

import java.util.List;
import java.util.Objects;

/**
 * One account row on the security page.
 *
 * @param id account id, used only in the management forms
 * @param username sign-in name
 * @param displayName visible name
 * @param roles translated role names, separated by commas
 * @param status active or inactive badge
 * @param active whether the account may sign in
 * @param self whether the row is the signed-in administrator's own account
 * @param mainRole the account's main role code (ADMIN, PROFESSOR or STUDENT), or empty when it has none
 * @param supplementaryRoles module role codes beyond the main role, comma-separated
 * @param scopeName unit path the account is limited to (PPL-4), or empty for the whole
 *                  institution
 * @param scopeAllowed false for an account that manages accounts
 * @param scopeChoices units offered as a scope, the current one selected
 */
public record AccountRow(String id, String username, String displayName, String roles,
                         Badge status, boolean active, boolean self, String mainRole,
                         String supplementaryRoles,
                         String scopeName, boolean scopeAllowed, List<Option> scopeChoices)
{
    /**
     * Row without management data, for a read-only list.
     *
     * @param username sign-in name
     * @param displayName visible name
     * @param roles translated role names
     * @param active whether the account is active
     */
    public AccountRow(String username, String displayName, String roles, boolean active)
    {
        this("", username, displayName, roles, Badge.active(active), active, false, "", "",
                "", false, List.of());
    }

    public AccountRow
    {
        Objects.requireNonNull(id, "id is required");
        Objects.requireNonNull(username, "username is required");
        Objects.requireNonNull(displayName, "displayName is required");
        Objects.requireNonNull(roles, "roles is required");
        Objects.requireNonNull(status, "status is required");
        mainRole = mainRole == null ? "" : mainRole;
        supplementaryRoles = supplementaryRoles == null ? "" : supplementaryRoles;
        scopeName = scopeName == null ? "" : scopeName;
        scopeChoices = List.copyOf(scopeChoices);
    }

    /**
     * @return the unit the account is limited to (task PPL-4), or an empty text for the whole
     *         institution
     */
    public String getScopeName()
    {
        return scopeName;
    }

    /**
     * @return false for an account that manages accounts: it always covers the whole
     *         institution
     */
    public boolean isScopeAllowed()
    {
        return scopeAllowed;
    }

    /**
     * @return the units offered as a scope, the current one selected
     */
    public List<Option> getScopeChoices()
    {
        return scopeChoices;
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
        return active;
    }

    public boolean isSelf()
    {
        return self;
    }

    public String getMainRole()
    {
        return mainRole;
    }

    public String getSupplementaryRoles()
    {
        return supplementaryRoles;
    }
}
