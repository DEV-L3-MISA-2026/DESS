package com.dess.institution.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @brief A name reads as a name: at least one letter, no special character.
 */
class TextsTest
{
    @Test
    void realNamesAreAccepted()
    {
        assertTrue(Texts.isName("Faculté des sciences"));
        assertTrue(Texts.isName("Year 1 (L1)"));
        assertTrue(Texts.isName("Law & Politics / Economics"));
        assertTrue(Texts.isName("2nd year"));
    }

    @Test
    void valuesWithoutLetterOrWithSymbolsAreRefused()
    {
        assertFalse(Texts.isName(null));
        assertFalse(Texts.isName(" "));
        assertFalse(Texts.isName("-2"));
        assertFalse(Texts.isName("$"));
        assertFalse(Texts.isName("Faculty $"));
        assertFalse(Texts.isName("<script>"));
    }
}
