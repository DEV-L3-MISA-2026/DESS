package com.dess.academic.application;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

/** Sérialiseur CSV RFC 4180 pour l'historique des inscriptions. */
public final class EnrollmentHistoryCsv {
    public static final String HEADER = "enrollmentId,studentId,registrationNumber,studentName,programCode,programName,programVersionCode,startDate,endDate,status";

    private EnrollmentHistoryCsv() {}

    public static String serialize(List<EnrollmentHistoryRow> rows) {
        StringBuilder csv = new StringBuilder(HEADER).append("\r\n");
        for (EnrollmentHistoryRow row : rows) {
            csv.append(field(Long.toString(row.enrollmentId()))).append(',')
                    .append(field(Long.toString(row.studentId()))).append(',')
                    .append(field(row.registrationNumber())).append(',')
                    .append(field(row.studentName())).append(',')
                    .append(field(row.programCode())).append(',')
                    .append(field(row.programName())).append(',')
                    .append(field(row.programVersionCode())).append(',')
                    .append(field(row.startDate() == null ? "" : row.startDate().toString())).append(',')
                    .append(field(row.endDate() == null ? "" : row.endDate().toString())).append(',')
                    .append(field(row.status().name())).append("\r\n");
        }
        return csv.toString();
    }

    public static String field(String value) {
        String safe = neutralizeFormula(value == null ? "" : value);
        boolean mustQuote = safe.indexOf(',') >= 0 || safe.indexOf('"') >= 0
                || safe.indexOf('\r') >= 0 || safe.indexOf('\n') >= 0;
        if (!mustQuote) return safe;
        return '"' + safe.replace("\"", "\"\"") + '"';
    }

    private static String neutralizeFormula(String value) {
        if (value.isEmpty()) return value;
        char first = value.charAt(0);
        if (first == '=' || first == '+' || first == '-' || first == '@'
                || first == '\t' || first == '\r' || first == '\n') {
            return "'" + value;
        }
        return value;
    }
}
