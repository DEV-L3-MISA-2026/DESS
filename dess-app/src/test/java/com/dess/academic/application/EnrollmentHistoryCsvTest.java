package com.dess.academic.application;

import com.dess.academic.domain.EnrollmentStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests unitaires du sérialiseur CSV du rapport historique. */
class EnrollmentHistoryCsvTest {
    @Test
    void serializesHeaderDatesAndRfc4180Escaping() {
        EnrollmentHistoryRow row = new EnrollmentHistoryRow(12, 34, "ETU-2026-00001",
                "Rakoto, \"Jean\"\nPaul", "LICENCE", "Licence", "2026-L3",
                LocalDate.of(2026, 9, 1), LocalDate.of(2027, 6, 30), EnrollmentStatus.COMPLETED);

        String csv = EnrollmentHistoryCsv.serialize(List.of(row));

        assertTrue(csv.startsWith(EnrollmentHistoryCsv.HEADER + "\r\n"));
        assertTrue(csv.contains("2026-09-01"));
        assertTrue(csv.contains("2027-06-30"));
        assertTrue(csv.contains("\"Rakoto, " + "\"" + "\"Jean\"" + "\"\nPaul\""));
        assertTrue(csv.endsWith("COMPLETED\r\n"));
    }

    @Test
    void emptyReportContainsHeaderOnly() {
        assertEquals(EnrollmentHistoryCsv.HEADER + "\r\n", EnrollmentHistoryCsv.serialize(List.of()));
    }

    @Test
    void neutralizesFormulaInjectionValues() {
        assertEquals("'=SUM(A1:A2)", EnrollmentHistoryCsv.field("=SUM(A1:A2)"));
        assertEquals("'+cmd", EnrollmentHistoryCsv.field("+cmd"));
        assertEquals("'-1", EnrollmentHistoryCsv.field("-1"));
        assertEquals("'@SUM", EnrollmentHistoryCsv.field("@SUM"));
    }
}
