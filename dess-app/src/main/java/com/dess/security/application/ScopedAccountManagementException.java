package com.dess.security.application;

/**
 * @brief Thrown when an account limited to a unit would manage accounts (task PPL-4).
 *
 * <p>An account with ADMIN or SECURITY_MANAGER can change any account, its own included, so
 * a unit limit on it would mean nothing. Such roles and a unit cannot go together. It extends
 * {@link IllegalArgumentException} like the other refusals of the account service.</p>
 */
public class ScopedAccountManagementException extends IllegalArgumentException
{
    public ScopedAccountManagementException()
    {
        super("An account limited to a unit cannot manage accounts");
    }
}
