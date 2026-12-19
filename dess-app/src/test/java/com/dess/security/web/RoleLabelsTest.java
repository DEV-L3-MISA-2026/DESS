package com.dess.security.web;

import com.dess.shared.i18n.Messages;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RoleLabelsTest
{
    @AfterEach
    void resetLocale()
    {
        Messages.clear();
    }

    @Test
    void namesModuleRolesInFrench()
    {
        Messages.use(Locale.FRENCH);

        assertEquals("Académique (modification)", RoleLabels.of("ACADEMIC_EDITOR"));
        assertEquals("Planification (lecture seule)", RoleLabels.of("scheduling_reader"));
        assertEquals("Gestionnaire de la sécurité", RoleLabels.of("SECURITY_MANAGER"));
        assertEquals("Professeur", RoleLabels.of("PROFESSOR"));
    }

    @Test
    void namesModuleRolesInEnglish()
    {
        Messages.use(Locale.ENGLISH);

        assertEquals("Assessments and results (edit)", RoleLabels.of("ASSESSMENT_EDITOR"));
    }

    @Test
    void anUnknownCodeIsShownAsItIs()
    {
        assertEquals("FINANCE_EDITOR", RoleLabels.of("FINANCE_EDITOR"));
        assertEquals("", RoleLabels.of(null));
    }
}
