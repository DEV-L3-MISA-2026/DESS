package com.dess.people.application.validation;

import com.dess.people.exception.StudentValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StudentInputValidatorTest
{
    @Test
    void acceptsValuesAtTheColumnLimits()
    {
        assertDoesNotThrow(() -> StudentInputValidator.validate(
                "a".repeat(308) + "@example.org", "N".repeat(100), "N".repeat(100)));
        assertDoesNotThrow(() -> StudentInputValidator
                .validateRegistrationNumber("R".repeat(30)));
    }

    @Test
    void rejectsNamesLongerThanTheColumn()
    {
        StudentValidationException first = assertThrows(StudentValidationException.class,
                () -> StudentInputValidator.validate("a@example.org", "Martin",
                        "N".repeat(101)));
        assertEquals("The first name must be 100 characters or fewer.",
                first.getFieldErrors().get("firstName"));

        StudentValidationException last = assertThrows(StudentValidationException.class,
                () -> StudentInputValidator.validate("a@example.org", "N".repeat(101),
                        "Alice"));
        assertEquals("The last name must be 100 characters or fewer.",
                last.getFieldErrors().get("lastName"));
    }

    @Test
    void rejectsAnEmailAddressLongerThanTheColumn()
    {
        StudentValidationException exception = assertThrows(StudentValidationException.class,
                () -> StudentInputValidator.validate("a".repeat(310) + "@example.org",
                        "Martin", "Alice"));

        assertEquals("The email address must be 320 characters or fewer.",
                exception.getFieldErrors().get("email"));
    }

    @Test
    void rejectsMissingAndMalformedValues()
    {
        StudentValidationException empty = assertThrows(StudentValidationException.class,
                () -> StudentInputValidator.validate("  ", "  ", "  "));
        assertEquals("Enter the email address.", empty.getFieldErrors().get("email"));
        assertEquals("Enter the first name.", empty.getFieldErrors().get("firstName"));
        assertEquals("Enter the last name.", empty.getFieldErrors().get("lastName"));

        StudentValidationException malformed = assertThrows(StudentValidationException.class,
                () -> StudentInputValidator.validate("not-an-email", "Martin", "Alice"));
        assertEquals("Enter a valid email address.",
                malformed.getFieldErrors().get("email"));
    }

    @Test
    void rejectsARegistrationNumberLongerThanTheColumn()
    {
        StudentValidationException tooLong = assertThrows(StudentValidationException.class,
                () -> StudentInputValidator.validateRegistrationNumber("R".repeat(31)));
        assertEquals("The registration number must be 30 characters or fewer.",
                tooLong.getFieldErrors().get("registrationNumber"));

        StudentValidationException empty = assertThrows(StudentValidationException.class,
                () -> StudentInputValidator.validateRegistrationNumber("  "));
        assertEquals("Enter the registration number.",
                empty.getFieldErrors().get("registrationNumber"));
    }

    @Test
    void acceptsExistingRegistrationNumberShapes()
    {
        assertDoesNotThrow(() -> StudentInputValidator.validateRegistrationNumber("REG-101"));
        assertDoesNotThrow(() -> StudentInputValidator.validateRegistrationNumber("9200001"));
        assertDoesNotThrow(() -> StudentInputValidator.validateRegistrationNumber("STD_2026_001"));
    }

    @Test
    void rejectsAMalformedRegistrationNumberWithAnExample()
    {
        for (String bad : new String[]{"AB", "REG 101", "REG@101", "REG.101"}) {
            StudentValidationException exception = assertThrows(StudentValidationException.class,
                    () -> StudentInputValidator.validateRegistrationNumber(bad));
            assertEquals("Use 3 to 30 characters: letters, digits, '-' or '_', for example REG-101.",
                    exception.getFieldErrors().get("registrationNumber"), bad);
        }
    }
}
