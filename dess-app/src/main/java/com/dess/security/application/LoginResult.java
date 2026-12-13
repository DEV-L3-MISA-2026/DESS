package com.dess.security.application;

import com.dess.security.domain.UserAccount;

import java.util.Objects;

/**
 * Outcome of one login attempt.
 *
 * <p>The service returns a status instead of a bare account so every caller
 * applies the same throttle and tells a blocked attempt from a wrong password.
 * Only a successful result carries an account.</p>
 *
 * @param status what happened
 * @param account authenticated account, or {@code null} unless the status is
 *                {@link Status#SUCCESS}
 */
public record LoginResult(Status status, UserAccount account)
{
    /** Why a login attempt stopped. */
    public enum Status
    {
        /** The credentials are valid. */
        SUCCESS,
        /** The username or the password is missing. */
        MISSING,
        /** The credentials are wrong, or the account is inactive. */
        INVALID,
        /** Too many failures: the caller must wait before trying again. */
        BLOCKED
    }

    public LoginResult
    {
        Objects.requireNonNull(status, "status is required");

        if (status == Status.SUCCESS && account == null)
        {
            throw new IllegalArgumentException("A successful login needs an account");
        }
        if (status != Status.SUCCESS && account != null)
        {
            throw new IllegalArgumentException("Only a successful login carries an account");
        }
    }

    /**
     * @param account authenticated account
     * @return a successful result
     */
    public static LoginResult success(UserAccount account)
    {
        return new LoginResult(Status.SUCCESS, Objects.requireNonNull(account, "account"));
    }

    /**
     * @return a result for a missing username or password
     */
    public static LoginResult missing()
    {
        return new LoginResult(Status.MISSING, null);
    }

    /**
     * @return a result for invalid credentials
     */
    public static LoginResult invalid()
    {
        return new LoginResult(Status.INVALID, null);
    }

    /**
     * @return a result for a throttle lock
     */
    public static LoginResult blocked()
    {
        return new LoginResult(Status.BLOCKED, null);
    }

    /**
     * @return true when the credentials are valid
     */
    public boolean isSuccess()
    {
        return status == Status.SUCCESS;
    }
}
