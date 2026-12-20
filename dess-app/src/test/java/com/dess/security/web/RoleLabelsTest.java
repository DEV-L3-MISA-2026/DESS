package com.dess.security.web;

import java.util.Locale;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

import com.dess.shared.i18n.Messages;

class RoleLabelsTest
{
    @AfterEach
    void resetLocale()
    {
        Messages.clear();
    }

    @Test
    void namesSupportedRolesInFrench()
    {
        Messages.use(Locale.FRENCH);

        assertEquals("Administrateur", RoleLabels.of("ADMIN"));
        assertEquals("Professeur", RoleLabels.of("PROFESSOR"));
        assertEquals("Étudiant", RoleLabels.of("STUDENT"));
    }

    @Test
    void namesSupportedRolesInEnglish()
    {
        Messages.use(Locale.ENGLISH);

        assertEquals("Administrator", RoleLabels.of("ADMIN"));
        assertEquals("Professor", RoleLabels.of("PROFESSOR"));
        assertEquals("Student", RoleLabels.of("STUDENT"));
    }

    @Test
    void anUnknownCodeIsShownAsItIs()
    {
        assertEquals("FINANCE_EDITOR", RoleLabels.of("FINANCE_EDITOR"));
        assertEquals("", RoleLabels.of(null));
    }
}
