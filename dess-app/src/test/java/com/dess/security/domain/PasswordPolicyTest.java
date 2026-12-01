package com.dess.security.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PasswordPolicyTest
{
    @Test
    void acceptsAPasswordAtTheMinimumLength()
    {
        assertDoesNotThrow(() -> PasswordPolicy.requireValid("123456"));
    }

    @Test
    void rejectsMissingBlankAndShortPasswords()
    {
        assertEquals("A password is required", messageFor(null));
        assertEquals("A password is required", messageFor("   "));
        assertEquals("A password must be at least 6 characters", messageFor("12345"));
    }

    private static String messageFor(String password)
    {
        return assertThrows(IllegalArgumentException.class,
                () -> PasswordPolicy.requireValid(password)).getMessage();
    }
}
