package com.dess.security.domain;

import java.util.Objects;
import java.util.Set;

import jakarta.mail.MethodNotSupportedException;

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
 */
public record UserAccount(
    String id,
    String username,
    String displayName,
    String passwordHash,
    boolean active,
    Set<Role> roles)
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
    }

    public boolean isSuperUser()
        throws MethodNotSupportedException
    {
        // This is not a suitable choice for this case.
        // It doesn't solve the problem of static role affectation,
        // it just push back the problem to another layer.
        return roles().contains(RoleCatalog.admin());
    }
}
