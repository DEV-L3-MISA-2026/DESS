package com.dess.academic.application;

import com.dess.academic.domain.EnrollmentStatus;
import java.time.LocalDate;

/** Ligne métier du rapport historique des inscriptions. */
public record EnrollmentHistoryRow(
        long enrollmentId,
        long studentId,
        String registrationNumber,
        String studentName,
        String programCode,
        String programName,
        String programVersionCode,
        LocalDate startDate,
        LocalDate endDate,
        EnrollmentStatus status) {
}
