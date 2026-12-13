package com.dess.academic.application.spi;

import com.dess.academic.application.EnrollmentHistoryFilter;
import com.dess.academic.domain.EnrollmentHistoryEntry;
import com.dess.academic.domain.ProgramEnrollment;
import java.util.List;
import java.util.Optional;

/** Port de persistance pour les inscriptions aux versions de programmes. */
public interface ProgramEnrollmentRepository {
    ProgramEnrollment create(ProgramEnrollment enrollment);
    Optional<ProgramEnrollment> findById(long id);
    ProgramEnrollment update(ProgramEnrollment enrollment);
    List<ProgramEnrollment> findByStudentId(long studentId);
    List<ProgramEnrollment> findByProgramVersionId(long programVersionId);
    boolean hasActiveEnrollment(long studentId, long programVersionId);

    /** Recherche filtrée en base utilisée par le rapport historique. */
    List<EnrollmentHistoryEntry> findHistory(EnrollmentHistoryFilter filter);
}
