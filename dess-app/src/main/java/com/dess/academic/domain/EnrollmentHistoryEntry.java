package com.dess.academic.domain;

import java.time.LocalDate;

/** Données académiques nécessaires au rapport historique. */
public record EnrollmentHistoryEntry(
        long enrollmentId,
        long studentId,
        long programId,
        String programCode,
        String programName,
        long programVersionId,
        String programVersionCode,
        LocalDate startDate,
        LocalDate endDate,
        EnrollmentStatus status) {
}
