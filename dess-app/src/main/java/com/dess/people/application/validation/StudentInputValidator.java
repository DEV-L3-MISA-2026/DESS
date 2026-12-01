package com.dess.people.application.validation;

import com.dess.people.exception.StudentValidationException;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Validates the values shared by student creation and update.
 *
 * <p>The limits match the database columns, so an overlong value is reported
 * next to its field instead of reaching PostgreSQL and failing there.</p>
 */
public final class StudentInputValidator
{
    public static final int MAX_NAME_LENGTH = 100;
    public static final int MAX_EMAIL_LENGTH = 320;
    public static final int MAX_REGISTRATION_LENGTH = 30;

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)*$");

    private StudentInputValidator()
    {
    }

    /**
     * @param email     email address
     * @param lastName  last name
     * @param firstName first name
     * @throws StudentValidationException when a value is missing, malformed or too long
     */
    public static void validate(String email, String lastName, String firstName)
    {
        Map<String, String> errors = new LinkedHashMap<>();

        requireName(errors, "firstName", firstName, "first name");
        requireName(errors, "lastName", lastName, "last name");

        if (email == null || email.trim().isBlank())
        {
            errors.put("email", "Enter the email address.");
        }
        else if (email.trim().length() > MAX_EMAIL_LENGTH)
        {
            errors.put("email", "The email address must be 320 characters or fewer.");
        }
        else if (!EMAIL_PATTERN.matcher(email.trim()).matches())
        {
            errors.put("email", "Enter a valid email address.");
        }

        if (!errors.isEmpty())
        {
            throw new StudentValidationException(errors);
        }
    }

    /**
     * @param registrationNumber registration number
     * @throws StudentValidationException when the value is missing or too long
     */
    public static void validateRegistrationNumber(String registrationNumber)
    {
        Map<String, String> errors = new LinkedHashMap<>();

        if (registrationNumber == null || registrationNumber.trim().isBlank())
        {
            errors.put("registrationNumber", "Enter the registration number.");
        }
        else if (registrationNumber.trim().length() > MAX_REGISTRATION_LENGTH)
        {
            errors.put("registrationNumber",
                    "The registration number must be 30 characters or fewer.");
        }

        if (!errors.isEmpty())
        {
            throw new StudentValidationException(errors);
        }
    }

    private static void requireName(Map<String, String> errors, String key, String value,
                                    String label)
    {
        if (value == null || value.trim().isBlank())
        {
            errors.put(key, "Enter the " + label + ".");
        }
        else if (value.trim().length() > MAX_NAME_LENGTH)
        {
            errors.put(key, "The " + label + " must be 100 characters or fewer.");
        }
    }
}
