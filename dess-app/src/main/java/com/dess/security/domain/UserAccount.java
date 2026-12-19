package com.dess.security.domain;

import java.util.Objects;
import java.util.Set;

/**
 * A user account.
 *
 * <p>It stores the login name, display name, password hash, active flag and roles. The
 * password hash is never copied to the HTTP session.</p>
 *
 * @param id stable identifier
 * @param username login name, unique in the application
 * @param displayName name shown in the interface
 * @param passwordHash hashed password; never the plain password
 * @param active true when the account may log in
 * @param roles roles granted to the account
 * @param scopeUnitId unit the account is limited to, with the units below it (task PPL-4);
 *                    null for the whole institution
 */
public record UserAccount(
    String id,
    String username,
    String displayName,
    String passwordHash,
    boolean active,
    Set<Role> roles,
    String scopeUnitId)
{
    /** Matches {@code security_account.username}. */
    public static final int MAX_USERNAME_LENGTH = 100;
    /** Matches {@code security_account.display_name}. */
    public static final int MAX_DISPLAY_NAME_LENGTH = 255;

    public UserAccount
    {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(displayName, "displayName");
        if (id.isBlank() || username.isBlank() || displayName.isBlank())
        {
            throw new IllegalArgumentException("id, username and displayName are required");
        }
        if (username.length() > MAX_USERNAME_LENGTH)
        {
            throw new IllegalArgumentException("A username must be 100 characters or fewer");
        }
        if (displayName.length() > MAX_DISPLAY_NAME_LENGTH)
        {
            throw new IllegalArgumentException("A display name must be 255 characters or fewer");
        }
        roles = roles == null ? Set.of() : Set.copyOf(roles);
        scopeUnitId = scopeUnitId == null || scopeUnitId.isBlank() ? null : scopeUnitId.trim();
    }

    /**
     * @brief Account for the whole institution, the usual case.
     */
    public UserAccount(String id, String username, String displayName, String passwordHash,
                       boolean active, Set<Role> roles)
    {
        this(id, username, displayName, passwordHash, active, roles, null);
    }

    /**
     * @return true when the account is limited to one unit of the institution tree
     */
    public boolean scoped()
    {
        return scopeUnitId != null;
    }

    /**
     * @brief An account that manages accounts cannot be limited to a unit: it could lift its
     *        own limit. This covers ADMIN and SECURITY_MANAGER.
     * @param roles roles to check
     * @return true when one of them grants every permission or the management of accounts
     */
    public static boolean grantsAccountManagement(Set<Role> roles)
    {
        return roles.stream().flatMap(role -> role.permissions().stream())
                .map(Permission::code)
                .anyMatch(code -> RoleCatalog.PERMISSION_ALL.equals(code)
                        || RoleCatalog.SECURITY_MANAGE.equals(code));
    }

    /**
     * @param newScopeUnitId unit to limit the account to, or null for the whole institution
     * @return a copy of this account with the new scope
     */
    public UserAccount withScope(String newScopeUnitId)
    {
        return new UserAccount(id, username, displayName, passwordHash, active, roles,
                newScopeUnitId);
    }
}
