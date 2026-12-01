package com.dess.security.domain;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Email address rules shared by invitations and account administration.
 *
 * <p>The address is stored in lower case and trimmed. The shape check is
 * deliberately simple: one local part, one domain and at least one dot in the
 * domain. The application does not send mail, so it cannot verify the address
 * further.</p>
 */
public final class EmailAddress
{
    private static final Pattern PATTERN =
            Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private EmailAddress()
    {
    }

    /**
     * @param value raw address
     * @return true when the trimmed value has the expected shape
     */
    public static boolean isValid(String value)
    {
        return value != null && PATTERN.matcher(value.trim()).matches();
    }

    /**
     * @param value raw address
     * @return the trimmed lower-case address
     * @throws IllegalArgumentException when the address is missing or malformed
     */
    public static String normalize(String value)
    {
        if (value == null || value.trim().isBlank())
        {
            throw new IllegalArgumentException("An email address is required");
        }

        String normalized = value.trim().toLowerCase(Locale.ROOT);

        if (!isValid(normalized))
        {
            throw new IllegalArgumentException("Enter a valid email address");
        }

        return normalized;
    }
}
