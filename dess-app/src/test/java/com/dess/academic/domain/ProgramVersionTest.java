package com.dess.academic.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class ProgramVersionTest
{
    private static final long PROGRAM_ID = 1L;
    private static final LocalDate FROM = LocalDate.of(2026, 9, 1);
    private static final LocalDate TO = LocalDate.of(2027, 6, 30);

    @Test
    void createsAVersionWithoutCreditRange()
    {
        ProgramVersion version = new ProgramVersion(1L, PROGRAM_ID, "V2026", FROM, TO,
                ProgramVersionStatus.DRAFT);

        assertNotNull(version.id());
        assertEquals(0, version.minCredits());
        assertNull(version.maxCredits());
    }

    @Test
    void createsAVersionWithCreditRange()
    {
        ProgramVersion version = new ProgramVersion(1L, PROGRAM_ID, "V2026", FROM, TO,
                ProgramVersionStatus.DRAFT, 60, 120);

        assertEquals(60, version.minCredits());
        assertEquals(Integer.valueOf(120), version.maxCredits());
    }

    @Test
    void rejectsANegativeMinimum()
    {
        assertThrows(IllegalArgumentException.class,
                () -> new ProgramVersion(1L, PROGRAM_ID, "V2026", FROM, TO,
                        ProgramVersionStatus.DRAFT, -1, null));
    }

    @Test
    void rejectsAMaximumBelowTheMinimum()
    {
        assertThrows(IllegalArgumentException.class,
                () -> new ProgramVersion(1L, PROGRAM_ID, "V2026", FROM, TO,
                        ProgramVersionStatus.DRAFT, 120, 60));
    }

    @Test
    void acceptsAMaximumEqualToTheMinimum()
    {
        ProgramVersion version = new ProgramVersion(1L, PROGRAM_ID, "V2026", FROM, TO,
                ProgramVersionStatus.DRAFT, 60, 60);

        assertEquals(60, version.minCredits());
        assertEquals(Integer.valueOf(60), version.maxCredits());
    }

    @Test
    void rejectsBlankCode()
    {
        assertThrows(IllegalArgumentException.class,
                () -> new ProgramVersion(1L, PROGRAM_ID, "   ", FROM, TO,
                        ProgramVersionStatus.DRAFT));
    }

    @Test
    void rejectsEffectiveToBeforeEffectiveFrom()
    {
        assertThrows(IllegalArgumentException.class,
                () -> new ProgramVersion(1L, PROGRAM_ID, "V2026", TO, FROM,
                        ProgramVersionStatus.DRAFT));
    }

    @Test
    void usesTheSixArgumentConstructorWithDefaultCredits()
    {
        ProgramVersion version = new ProgramVersion(1L, PROGRAM_ID, "V2026", FROM, TO,
                ProgramVersionStatus.DRAFT);

        assertEquals(0, version.minCredits());
        assertNull(version.maxCredits());
    }
}
