package com.dess.security.domain;

/**
 * The one password rule shared by every account-creation path.
 *
 * <p>The application is for local development and has no credential store, so
 * this is a minimum, not a complete policy. Keeping it here stops the page, the
 * invitation flow and the service from drifting apart.</p>
 */
public final class PasswordPolicy
{
    /** Minimum number of characters in a password. */
    public static final int MINIMUM_LENGTH = 6;

    private PasswordPolicy()
    {
    }

    /**
     * Checks a plain password before it is encoded.
     *
     * @param rawPassword plain password, may be {@code null}
     * @throws IllegalArgumentException when the password is missing or too short
     */
    public static void requireValid(String rawPassword)
    {
        if (rawPassword == null || rawPassword.isBlank())
        {
            throw new IllegalArgumentException("A password is required");
        }

        if (rawPassword.length() < MINIMUM_LENGTH)
        {
            throw new IllegalArgumentException(
                    "A password must be at least " + MINIMUM_LENGTH + " characters");
        }
    }
}
