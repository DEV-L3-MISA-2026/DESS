package com.dess.security.application;

/**
 * @brief Thrown when a change would leave the installation without an active administrator.
 *
 * <p>Only an administrator can invite people or give roles, so the last active one cannot lose
 * the role or be deactivated. It extends {@link IllegalArgumentException} like the other
 * refusals of the account service.</p>
 */
public class LastAdministratorException extends IllegalArgumentException
{
    public LastAdministratorException()
    {
        super("At least one active administrator must remain");
    }
}
