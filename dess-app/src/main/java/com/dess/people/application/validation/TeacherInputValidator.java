package com.dess.people.application.validation;

import com.dess.people.exception.TeacherValidationException;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Valide les données communes à la création et à la modification d’un enseignant. */
public final class TeacherInputValidator
{
    public static final int MAX_NAME_LENGTH = 100;
    public static final int MAX_EMAIL_LENGTH = 320;
    public static final int MAX_ACADEMIC_RANK_LENGTH = 50;

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)*$");

    private TeacherInputValidator()
    {
    }

    public static void validate(String email, String lastName, String firstName,
                                String academicRank)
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

        if (academicRank == null || academicRank.trim().isBlank())
        {
            errors.put("academicRank", "Enter the academic rank.");
        }
        else if (academicRank.trim().length() > MAX_ACADEMIC_RANK_LENGTH)
        {
            errors.put("academicRank", "The academic rank must be 50 characters or fewer.");
        }

        if (!errors.isEmpty())
        {
            throw new TeacherValidationException(errors);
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
