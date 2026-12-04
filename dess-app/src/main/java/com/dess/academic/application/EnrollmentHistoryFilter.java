package com.dess.academic.application;

/** Critères du rapport historique des inscriptions. */
public record EnrollmentHistoryFilter(Long periodId, Long programId, boolean includeWithdrawn) {
}
