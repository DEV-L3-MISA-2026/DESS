package com.dess.academic.application;

import com.dess.academic.application.impl.ProgramEnrollmentServiceImpl;
import com.dess.academic.domain.*;
import com.dess.academic.exception.EnrollmentConflictException;
import com.dess.academic.exception.InvalidEnrollmentException;
import com.dess.people.application.PeopleService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Tests unitaires des règles d'inscription aux programmes académiques. */
class ProgramEnrollmentServiceImplTest {
    private InMemoryEnrollmentRepository enrollmentRepository;
    private InMemoryProgramService programService;
    private PeopleService peopleService;
    private ProgramEnrollmentServiceImpl service;

    @BeforeEach
    void setUp() {
        enrollmentRepository = new InMemoryEnrollmentRepository();
        programService = new InMemoryProgramService();
        peopleService = new InMemoryPeopleService(true);
        service = new ProgramEnrollmentServiceImpl(enrollmentRepository, programService, peopleService);
    }

    @Test
    void enrollsStudentInActiveVersion() {
        ProgramEnrollment enrollment = service.enroll(new EnrollStudentCommand(1L, 20L,
                LocalDate.of(2026, 9, 1), null));
        assertEquals(1L, enrollment.studentId());
        assertEquals(EnrollmentStatus.ACTIVE, enrollment.status());
    }

    @Test
    void rejectsUnknownStudent() {
        assertThrows(InvalidEnrollmentException.class, () -> service.enroll(new EnrollStudentCommand(999L, 20L,
                LocalDate.of(2026, 9, 1), null)));
    }

    @Test
    void rejectsDraftVersion() {
        programService.setVersion(new ProgramVersion(20L, 10L, "2026",
                LocalDate.of(2026, 9, 1), null, ProgramVersionStatus.DRAFT));

        InvalidEnrollmentException error = assertThrows(InvalidEnrollmentException.class,
                () -> service.enroll(new EnrollStudentCommand(1L, 20L,
                        LocalDate.of(2026, 9, 1), null)));
        assertTrue(error.getMessage().contains("DRAFT -> ACTIVE"));
    }

    @Test
    void rejectsArchivedVersion() {
        programService.setVersion(new ProgramVersion(20L, 10L, "2026",
                LocalDate.of(2026, 9, 1), null, ProgramVersionStatus.ARCHIVED));

        InvalidEnrollmentException error = assertThrows(InvalidEnrollmentException.class,
                () -> service.enroll(new EnrollStudentCommand(1L, 20L,
                        LocalDate.of(2026, 9, 1), null)));
        assertTrue(error.getMessage().contains("ARCHIVED -> ACTIVE"));
    }

    @Test
    void rejectsInactiveProgram() {
        programService.setProgram(new AcademicProgram(10L, "LICENCE", "Licence", AcademicProgramStatus.INACTIVE));

        InvalidEnrollmentException error = assertThrows(InvalidEnrollmentException.class,
                () -> service.enroll(new EnrollStudentCommand(1L, 20L,
                        LocalDate.of(2026, 9, 1), null)));
        assertTrue(error.getMessage().contains("INACTIVE -> ACTIVE"));
    }

    @Test
    void rejectsInconsistentAndOutOfEffectDates() {
        assertThrows(InvalidEnrollmentException.class, () -> service.enroll(new EnrollStudentCommand(1L, 20L,
                LocalDate.of(2026, 10, 1), LocalDate.of(2026, 9, 1))));
        assertThrows(InvalidEnrollmentException.class, () -> service.enroll(new EnrollStudentCommand(1L, 20L,
                LocalDate.of(2026, 8, 1), null)));
        assertThrows(InvalidEnrollmentException.class, () -> service.enroll(new EnrollStudentCommand(1L, 20L,
                LocalDate.of(2026, 9, 1), LocalDate.of(2027, 7, 1))));
    }

    @Test
    void rejectsSecondActiveEnrollmentForSameStudentAndVersion() {
        service.enroll(new EnrollStudentCommand(1L, 20L, LocalDate.of(2026, 9, 1), null));
        assertThrows(EnrollmentConflictException.class, () -> service.enroll(new EnrollStudentCommand(1L, 20L,
                LocalDate.of(2026, 9, 2), null)));
    }

    @Test
    void completesActiveEnrollment() {
        ProgramEnrollment enrollment = service.enroll(new EnrollStudentCommand(1L, 20L,
                LocalDate.of(2026, 9, 1), null));

        ProgramEnrollment completed = service.complete(enrollment.id(), LocalDate.of(2027, 6, 30));
        assertEquals(EnrollmentStatus.COMPLETED, completed.status());

        assertThrows(InvalidEnrollmentException.class,
                () -> service.withdraw(completed.id(), LocalDate.of(2027, 6, 30)));
        assertThrows(InvalidEnrollmentException.class,
                () -> service.complete(completed.id(), LocalDate.of(2027, 6, 30)));
    }

    @Test
    void withdrawsActiveEnrollment() {
        ProgramEnrollment enrollment = service.enroll(new EnrollStudentCommand(1L, 20L,
                LocalDate.of(2026, 9, 1), null));

        ProgramEnrollment withdrawn = service.withdraw(enrollment.id(), LocalDate.of(2026, 12, 1));
        assertEquals(EnrollmentStatus.WITHDRAWN, withdrawn.status());
        assertThrows(InvalidEnrollmentException.class,
                () -> service.complete(withdrawn.id(), LocalDate.of(2026, 12, 1)));
    }

    @Test
    void rejectsEndDateBeforeStartDateWhenCompleting() {
        ProgramEnrollment enrollment = service.enroll(new EnrollStudentCommand(1L, 20L,
                LocalDate.of(2026, 9, 1), null));

        assertThrows(InvalidEnrollmentException.class,
                () -> service.complete(enrollment.id(), LocalDate.of(2026, 8, 1)));
    }

    @Test
    void listsEnrollmentsForOneProgramVersion() {
        ProgramEnrollment enrollment = service.enroll(new EnrollStudentCommand(1L, 20L,
                LocalDate.of(2026, 9, 1), null));

        assertEquals(List.of(enrollment), service.listByProgramVersion(20L));
        assertTrue(service.listByProgramVersion(21L).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> service.listByProgramVersion(0));
    }

    @Test
    void includesWithdrawnEnrollmentsInCsv() {
        service.enroll(new EnrollStudentCommand(1L, 20L, LocalDate.of(2026, 9, 1), null));
        service.withdraw(1L, LocalDate.of(2026, 12, 1));

        String csv = service.exportHistoryCsv(new EnrollmentHistoryFilter(null, null, true));

        assertTrue(csv.contains("WITHDRAWN"));
    }

    @Test
    void deterministicCsvGeneration() {
        service.enroll(new EnrollStudentCommand(1L, 20L, LocalDate.of(2026, 9, 1), null));
        service.withdraw(1L, LocalDate.of(2026, 12, 1));
        EnrollmentHistoryFilter filter = new EnrollmentHistoryFilter(null, null, true);

        String csv1 = service.exportHistoryCsv(filter);
        String csv2 = service.exportHistoryCsv(filter);

        assertEquals(csv1, csv2);
    }

    @Test
    void historyExcludesWithdrawnByDefaultAndIncludesItWhenRequested() {
        ProgramEnrollment active = service.enroll(new EnrollStudentCommand(1L, 20L,
                LocalDate.of(2026, 9, 1), null));
        ProgramEnrollment withdrawn = service.withdraw(active.id(), LocalDate.of(2026, 12, 1));

        List<EnrollmentHistoryRow> defaultRows = service.listHistory(
                new EnrollmentHistoryFilter(null, null, false));
        assertTrue(defaultRows.stream().noneMatch(row -> row.status() == EnrollmentStatus.WITHDRAWN));

        List<EnrollmentHistoryRow> allRows = service.listHistory(
                new EnrollmentHistoryFilter(null, null, true));
        assertTrue(allRows.stream().anyMatch(row -> row.status() == EnrollmentStatus.WITHDRAWN));
        assertEquals(withdrawn.status(), EnrollmentStatus.WITHDRAWN);
    }

    @Test
    void csvExportUsesTheSameFilteredRowsAndIsDeterministic() {
        service.enroll(new EnrollStudentCommand(1L, 20L,
                LocalDate.of(2026, 9, 1), null));
        EnrollmentHistoryFilter filter = new EnrollmentHistoryFilter(null, null, false);

        List<EnrollmentHistoryRow> rows = service.listHistory(filter);
        String first = service.exportHistoryCsv(filter);
        String second = service.exportHistoryCsv(filter);

        assertEquals(first, second);
        int csvLines = first.endsWith("\r\n")
                ? first.split("\\r\\n", -1).length - 2
                : first.split("\\r\\n", -1).length - 1;
        assertEquals(rows.size(), csvLines);
    }
}
