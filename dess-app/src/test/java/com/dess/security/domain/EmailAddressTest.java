package com.dess.security.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmailAddressTest
{
    @Test
    void acceptsAnAddressWithALocalPartAndADomain()
    {
        assertTrue(EmailAddress.isValid("alice@example.org"));
        assertTrue(EmailAddress.isValid("  Alice@Example.ORG  "));
    }

    @Test
    void rejectsAnAddressWithoutADomainDot()
    {
        assertFalse(EmailAddress.isValid("a@b"));
        assertFalse(EmailAddress.isValid("alice"));
        assertFalse(EmailAddress.isValid("alice@"));
        assertFalse(EmailAddress.isValid(""));
        assertFalse(EmailAddress.isValid(null));
    }

    @Test
    void normalizeTrimsAndLowerCasesTheAddress()
    {
        assertEquals("alice@example.org", EmailAddress.normalize("  Alice@Example.ORG "));
    }

    @Test
    void normalizeExplainsMissingAndMalformedAddresses()
    {
        assertEquals("An email address is required",
                assertThrows(IllegalArgumentException.class,
                        () -> EmailAddress.normalize("   ")).getMessage());
        assertEquals("Enter a valid email address",
                assertThrows(IllegalArgumentException.class,
                        () -> EmailAddress.normalize("a@b")).getMessage());
    }
}
