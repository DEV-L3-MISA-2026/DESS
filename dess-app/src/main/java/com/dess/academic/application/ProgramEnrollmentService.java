package com.dess.academic.application;

import com.dess.academic.domain.ProgramEnrollment;
import java.time.LocalDate;
import java.util.List;

/** API applicative des inscriptions aux versions de programmes. */
public interface ProgramEnrollmentService {
    ProgramEnrollment enroll(EnrollStudentCommand command);
    ProgramEnrollment complete(long enrollmentId, LocalDate endDate);
    ProgramEnrollment withdraw(long enrollmentId, LocalDate endDate);
    List<ProgramEnrollment> listByStudent(long studentId);

    /**
     * @param programVersionId version de programme
     * @return les inscriptions à cette version, triées par date de début
     */
    List<ProgramEnrollment> listByProgramVersion(long programVersionId);

    /** Recherche unique utilisée par la vue historique et le CSV. */
    default List<EnrollmentHistoryRow> listHistory(EnrollmentHistoryFilter filter) {
        throw new UnsupportedOperationException("Enrollment history is not implemented by this service");
    }

    /** Export CSV généré à partir exactement de listHistory(filter). */
    default String exportHistoryCsv(EnrollmentHistoryFilter filter) {
        throw new UnsupportedOperationException("Enrollment history CSV is not implemented by this service");
    }
}
