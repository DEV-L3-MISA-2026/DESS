package com.dess.people.application.validation;

import com.dess.people.exception.StudentValidationException;
import com.dess.shared.i18n.Messages;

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

    private static final Pattern REGISTRATION_PATTERN =
            Pattern.compile("^[A-Za-z0-9_-]{3,30}$");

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

        requireName(errors, "firstName", firstName);
        requireName(errors, "lastName", lastName);

        if (email == null || email.trim().isBlank())
        {
            errors.put("email", Messages.get("validation.email.required"));
        }
        else if (email.trim().length() > MAX_EMAIL_LENGTH)
        {
            errors.put("email", Messages.get("validation.email.tooLong", MAX_EMAIL_LENGTH));
        }
        else if (!EMAIL_PATTERN.matcher(email.trim()).matches())
        {
            errors.put("email", Messages.get("validation.email.invalid"));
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
            errors.put("registrationNumber", Messages.get("validation.registration.required"));
        }
        else if (registrationNumber.trim().length() > MAX_REGISTRATION_LENGTH)
        {
            errors.put("registrationNumber",
                    Messages.get("validation.registration.tooLong", MAX_REGISTRATION_LENGTH));
        }
        else if (!REGISTRATION_PATTERN.matcher(registrationNumber.trim()).matches())
        {
            errors.put("registrationNumber",
                    Messages.get("validation.registration.format"));
        }

        if (!errors.isEmpty())
        {
            throw new StudentValidationException(errors);
        }
    }

    private static void requireName(Map<String, String> errors, String key, String value)
    {
        if (value == null || value.trim().isBlank())
        {
            errors.put(key, Messages.get("validation." + key + ".required"));
        }
        else if (value.trim().length() > MAX_NAME_LENGTH)
        {
            errors.put(key, Messages.get("validation." + key + ".tooLong", MAX_NAME_LENGTH));
        }
    }
}
