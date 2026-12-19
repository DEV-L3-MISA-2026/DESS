package com.dess.academic.application.impl;

import com.dess.academic.application.EnrollStudentCommand;
import com.dess.academic.application.EnrollmentHistoryCsv;
import com.dess.academic.application.EnrollmentHistoryFilter;
import com.dess.academic.application.EnrollmentHistoryRow;
import com.dess.academic.application.ProgramEnrollmentService;
import com.dess.academic.application.ProgramService;
import com.dess.academic.application.spi.ProgramEnrollmentRepository;
import com.dess.academic.domain.AcademicProgram;
import com.dess.academic.domain.AcademicProgramStatus;
import com.dess.academic.domain.EnrollmentStatus;
import com.dess.academic.domain.ProgramEnrollment;
import com.dess.academic.domain.ProgramVersion;
import com.dess.academic.domain.ProgramVersionStatus;
import com.dess.academic.exception.EnrollmentConflictException;
import com.dess.academic.exception.InvalidEnrollmentException;
import com.dess.academic.exception.ProgramNotFoundException;
import com.dess.academic.exception.ProgramVersionNotFoundException;
import com.dess.people.application.PeopleService;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.LocalDate;
import java.util.List;

/** Implémentation des règles d'inscription aux versions de programmes. */
@ApplicationScoped
@Transactional
public class ProgramEnrollmentServiceImpl implements ProgramEnrollmentService {
    private final ProgramEnrollmentRepository repository;
    private final ProgramService programService;
    private final PeopleService peopleService;

    @Inject
    public ProgramEnrollmentServiceImpl(ProgramEnrollmentRepository repository,
                                       ProgramService programService,
                                       PeopleService peopleService) {
        this.repository = repository;
        this.programService = programService;
        this.peopleService = peopleService;
    }

    @Override
    public ProgramEnrollment enroll(EnrollStudentCommand command) {
        if (command == null) throw new IllegalArgumentException("La commande est obligatoire");
        if (!peopleService.studentExists(command.studentId())) {
            throw new InvalidEnrollmentException("Étudiant introuvable : " + command.studentId());
        }

        ProgramVersion version = programService.findVersion(command.programVersionId())
                .orElseThrow(() -> new ProgramVersionNotFoundException(
                        "Version introuvable : " + command.programVersionId()));
        AcademicProgram program = findProgram(version.programId());

        if (program.status() != AcademicProgramStatus.ACTIVE) {
            throw new InvalidEnrollmentException(
                    "Inscription refusée : INACTIVE -> ACTIVE (programme INACTIVE)");
        }
        if (version.status() != ProgramVersionStatus.ACTIVE) {
            throw new InvalidEnrollmentException("Inscription refusée : "
                    + version.status() + " -> ACTIVE (version non ACTIVE)");
        }

        validateEffectDates(command.startDate(), command.endDate(), version);
        if (repository.hasActiveEnrollment(command.studentId(), command.programVersionId())) {
            throw new EnrollmentConflictException(
                    "Une inscription ACTIVE existe déjà pour cet étudiant et cette version");
        }

        ProgramEnrollment enrollment = new ProgramEnrollment(null, command.studentId(),
                command.programVersionId(), command.startDate(), command.endDate(), EnrollmentStatus.ACTIVE);
        return repository.create(enrollment);
    }

    @Override
    public ProgramEnrollment complete(long enrollmentId, LocalDate endDate) {
        return updateStatus(enrollmentId, endDate, EnrollmentStatus.COMPLETED);
    }

    @Override
    public ProgramEnrollment withdraw(long enrollmentId, LocalDate endDate) {
        return updateStatus(enrollmentId, endDate, EnrollmentStatus.WITHDRAWN);
    }

    private ProgramEnrollment updateStatus(long enrollmentId, LocalDate endDate,
                                           EnrollmentStatus targetStatus) {
        ProgramEnrollment enrollment = repository.findById(enrollmentId)
                .orElseThrow(() -> new InvalidEnrollmentException("Inscription introuvable : " + enrollmentId));
        if (enrollment.status() != EnrollmentStatus.ACTIVE) {
            throw new InvalidEnrollmentException("Seule une inscription ACTIVE peut être terminée ou retirée");
        }
        if (endDate != null && endDate.isBefore(enrollment.startDate())) {
            throw new InvalidEnrollmentException("La fin d'inscription ne peut précéder son début");
        }

        ProgramEnrollment updated = new ProgramEnrollment(enrollment.id(), enrollment.studentId(),
                enrollment.programVersionId(), enrollment.startDate(), endDate, targetStatus);
        return repository.update(updated);
    }

    @Override
    public List<ProgramEnrollment> listByStudent(long studentId) {
        if (studentId <= 0) throw new IllegalArgumentException("L'identifiant étudiant doit être positif");
        return repository.findByStudentId(studentId);
    }

    @Override
    public List<ProgramEnrollment> listByProgramVersion(long programVersionId) {
        if (programVersionId <= 0) {
            throw new IllegalArgumentException("L'identifiant de version doit être positif");
        }
        return repository.findByProgramVersionId(programVersionId);
    }

    @Override
    public List<EnrollmentHistoryRow> listHistory(EnrollmentHistoryFilter filter) {
        if (filter == null) throw new IllegalArgumentException("Le filtre historique est obligatoire");
        if (filter.periodId() != null && filter.periodId() <= 0) {
            throw new IllegalArgumentException("L'identifiant de période doit être positif");
        }
        if (filter.programId() != null && filter.programId() <= 0) {
            throw new IllegalArgumentException("L'identifiant de programme doit être positif");
        }

        return repository.findHistory(filter).stream()
                .map(entry -> {
                    var person = peopleService.findById(entry.studentId());
                    String registrationNumber = peopleService.listStudentsIncludingInactive().stream()
                            .filter(profile -> profile.personId() == entry.studentId())
                            .findFirst()
                            .map(profile -> profile.registrationNumber())
                            .orElse("-");
                    String studentName = person.map(value ->
                            (value.firstName() + " " + value.lastName()).trim()).orElse("-");
                    return new EnrollmentHistoryRow(entry.enrollmentId(), entry.studentId(),
                            registrationNumber, studentName, entry.programCode(), entry.programName(),
                            entry.programVersionCode(), entry.startDate(), entry.endDate(), entry.status());
                })
                .toList();
    }

    @Override
    public String exportHistoryCsv(EnrollmentHistoryFilter filter) {
        return EnrollmentHistoryCsv.serialize(listHistory(filter));
    }

    private AcademicProgram findProgram(long programId) {
        return programService.listAll().stream()
                .filter(program -> program.id() != null && program.id() == programId)
                .findFirst()
                .orElseThrow(() -> new ProgramNotFoundException("Programme introuvable : " + programId));
    }

    private void validateEffectDates(LocalDate startDate, LocalDate endDate, ProgramVersion version) {
        if (startDate == null) throw new InvalidEnrollmentException("La date de début est obligatoire");
        if (endDate != null && endDate.isBefore(startDate)) {
            throw new InvalidEnrollmentException("La fin d'inscription ne peut précéder son début");
        }
        LocalDate effectiveFrom = version.effectiveFrom();
        LocalDate effectiveTo = version.effectiveTo();
        if (effectiveFrom != null && (startDate.isBefore(effectiveFrom)
                || (effectiveTo != null && startDate.isAfter(effectiveTo)))) {
            throw new InvalidEnrollmentException("La date de début est hors de la période d'effet de la version");
        }
        if (endDate != null && ((effectiveFrom != null && endDate.isBefore(effectiveFrom))
                || (effectiveTo != null && endDate.isAfter(effectiveTo)))) {
            throw new InvalidEnrollmentException("La date de fin est hors de la période d'effet de la version");
        }
    }
}
