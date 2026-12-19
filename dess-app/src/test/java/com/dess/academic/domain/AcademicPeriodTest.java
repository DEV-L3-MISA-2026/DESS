package com.dess.academic.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AcademicPeriodTest
{
    @Test
    void aSemesterYearAcceptsBothSemesters()
    {
        assertEquals(1, new AcademicPeriod(1L, "2026-2027", 1, PeriodType.SEMESTER).term());
        assertEquals(2, new AcademicPeriod(2L, "2026-2027", 2, PeriodType.SEMESTER).term());
    }

    @Test
    void anAnnualYearHasOnlyOnePeriod()
    {
        assertEquals(PeriodType.ANNUAL,
                new AcademicPeriod(1L, "2026-2027", 1, PeriodType.ANNUAL).type());
        assertThrows(IllegalArgumentException.class,
                () -> new AcademicPeriod(2L, "2026-2027", 2, PeriodType.ANNUAL));
    }

    @Test
    void aTermAboveTheTypeCountIsRejected()
    {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> new AcademicPeriod(3L, "2026-2027", 3, PeriodType.SEMESTER));

        assertEquals("Le numéro de période doit être compris entre 1 et 2",
                error.getMessage());
    }

    @Test
    void aBimesterYearAcceptsFourPeriods()
    {
        assertEquals(4, new AcademicPeriod(4L, "2026-2027", 4,
                PeriodType.BIMESTER).term());
        assertThrows(IllegalArgumentException.class,
                () -> new AcademicPeriod(5L, "2026-2027", 5, PeriodType.BIMESTER));
    }

    @Test
    void anUntypedYearHasOnePeriod()
    {
        AcademicPeriod period = new AcademicPeriod(1L, "2026-2027", 1, PeriodType.NONE);

        assertEquals(PeriodType.NONE, period.type());
        assertEquals(1, period.periodCount());
        assertThrows(IllegalArgumentException.class,
                () -> new AcademicPeriod(2L, "2026-2027", 2, PeriodType.NONE));
    }

    @Test
    void aCustomYearKeepsTheChosenCount()
    {
        AcademicPeriod period = new AcademicPeriod(3L, "2026-2027", 3,
                PeriodType.CUSTOM, 5, " Bloc 3 ");

        assertEquals(5, period.periodCount());
        assertEquals("Bloc 3", period.label());
        assertEquals(PeriodType.CUSTOM, PeriodType.fromCode("custom"));
    }

    @Test
    void aPeriodKeepsItsOwningInstitutionUnit()
    {
        AcademicPeriod period = new AcademicPeriod(3L, "2026-2027", 1,
                PeriodType.SEMESTER, 2, null, " root-unit ");

        assertEquals("root-unit", period.owningUnitId());
    }

    @Test
    void aCustomCountMustStayInsideTheAllowedRange()
    {
        assertThrows(IllegalArgumentException.class,
                () -> new AcademicPeriod(1L, "2026-2027", 1, PeriodType.CUSTOM, 0, null));
        assertThrows(IllegalArgumentException.class,
                () -> new AcademicPeriod(1L, "2026-2027", 1, PeriodType.CUSTOM, 13, null));
    }

    @Test
    void aCustomTermMustStayInsideTheChosenCount()
    {
        assertThrows(IllegalArgumentException.class,
                () -> new AcademicPeriod(6L, "2026-2027", 6,
                        PeriodType.CUSTOM, 5, null));
    }

    @Test
    void aPeriodTypeIsReadCaseInsensitively()
    {
        assertEquals(PeriodType.SEMESTER, PeriodType.fromCode(" semester "));
    }

    @Test
    void anUnknownPeriodTypeIsRejected()
    {
        assertThrows(IllegalArgumentException.class,
                () -> PeriodType.fromCode("MONTH"));
        assertThrows(IllegalArgumentException.class,
                () -> PeriodType.fromCode(""));
        assertThrows(IllegalArgumentException.class,
                () -> PeriodType.fromCode(null));
    }
}
