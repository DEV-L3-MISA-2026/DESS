package com.dess.academic.infrastructure;

import com.dess.academic.application.EnrollmentHistoryFilter;
import com.dess.academic.application.spi.ProgramEnrollmentRepository;
import com.dess.academic.domain.EnrollmentHistoryEntry;
import com.dess.academic.domain.EnrollmentStatus;
import com.dess.academic.domain.ProgramEnrollment;
import com.dess.academic.exception.AcademicException;
import com.dess.academic.exception.EnrollmentConflictException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.PersistenceException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Implémentation JPA du port des inscriptions aux programmes. */
@ApplicationScoped
public class JpaProgramEnrollmentRepository implements ProgramEnrollmentRepository {
    @PersistenceContext(unitName = "dessPU")
    private EntityManager entityManager;

    public JpaProgramEnrollmentRepository() {}

    public JpaProgramEnrollmentRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public ProgramEnrollment create(ProgramEnrollment enrollment) {
        ProgramEnrollment domain = new ProgramEnrollment(enrollment.id(), enrollment.studentId(),
                enrollment.programVersionId(), enrollment.startDate(), enrollment.endDate(), enrollment.status());
        try {
            ProgramEnrollmentEntity entity = new ProgramEnrollmentEntity(domain.studentId(),
                    domain.programVersionId(), domain.startDate(), domain.endDate(), domain.status().name());
            entityManager.persist(entity);
            entityManager.flush();
            return toDomain(entity);
        } catch (PersistenceException exception) {
            throw translateConflict(exception);
        }
    }

    @Override
    public Optional<ProgramEnrollment> findById(long id) {
        return Optional.ofNullable(entityManager.find(ProgramEnrollmentEntity.class, id)).map(this::toDomain);
    }

    @Override
    public ProgramEnrollment update(ProgramEnrollment enrollment) {
        ProgramEnrollment domain = new ProgramEnrollment(enrollment.id(), enrollment.studentId(),
                enrollment.programVersionId(), enrollment.startDate(), enrollment.endDate(), enrollment.status());
        ProgramEnrollmentEntity entity = entityManager.find(ProgramEnrollmentEntity.class, domain.id());
        if (entity == null) throw new AcademicException("Inscription introuvable : " + domain.id());
        entity.setEndDate(domain.endDate());
        entity.setStatus(domain.status().name());
        try {
            entityManager.flush();
            return toDomain(entity);
        } catch (PersistenceException exception) {
            throw new AcademicException("Impossible de mettre à jour l'inscription", exception);
        }
    }

    @Override
    public List<ProgramEnrollment> findByStudentId(long studentId) {
        return entityManager.createQuery(
                        "select e from ProgramEnrollmentEntity e where e.studentId = :studentId",
                        ProgramEnrollmentEntity.class)
                .setParameter("studentId", studentId)
                .getResultStream().map(this::toDomain).toList();
    }

    @Override
    public List<ProgramEnrollment> findByProgramVersionId(long programVersionId) {
        return entityManager.createQuery(
                        "select e from ProgramEnrollmentEntity e "
                                + "where e.programVersionId = :programVersionId "
                                + "order by e.startDate, e.id",
                        ProgramEnrollmentEntity.class)
                .setParameter("programVersionId", programVersionId)
                .getResultStream().map(this::toDomain).toList();
    }

    @Override
    public boolean hasActiveEnrollment(long studentId, long programVersionId) {
        Long count = entityManager.createQuery(
                        "select count(e) from ProgramEnrollmentEntity e "
                                + "where e.studentId = :studentId and e.programVersionId = :programVersionId "
                                + "and e.status = 'ACTIVE'", Long.class)
                .setParameter("studentId", studentId)
                .setParameter("programVersionId", programVersionId)
                .getSingleResult();
        return count != null && count > 0;
    }

    @Override
    public List<EnrollmentHistoryEntry> findHistory(EnrollmentHistoryFilter filter) {
        LocalDate periodStart = null;
        LocalDate periodEnd = null;
        if (filter.periodId() != null) {
            PeriodEntity period = entityManager.find(PeriodEntity.class, filter.periodId());
            if (period == null) throw new AcademicException("Période introuvable : " + filter.periodId());
            String[] years = period.getAcademicYear().split("-");
            int firstYear = Integer.parseInt(years[0]);
            int secondYear = Integer.parseInt(years[1]);
            if (period.getTerm() == 1) {
                periodStart = LocalDate.of(firstYear, 9, 1);
                periodEnd = LocalDate.of(firstYear, 12, 31);
            } else if (period.getTerm() == 2) {
                periodStart = LocalDate.of(secondYear, 1, 1);
                periodEnd = LocalDate.of(secondYear, 3, 31);
            } else {
                periodStart = LocalDate.of(secondYear, 4, 1);
                periodEnd = LocalDate.of(secondYear, 8, 31);
            }
        }

        StringBuilder sql = new StringBuilder("SELECT pe.id, pe.student_id, ap.id, ap.code, ap.name, "
                + "pv.id, pv.code, pe.start_date, pe.end_date, pe.status "
                + "FROM program_enrollment pe "
                + "JOIN program_version pv ON pv.id = pe.program_version_id "
                + "JOIN academic_program ap ON ap.id = pv.program_id "
                + "WHERE 1 = 1 ");
        if (!filter.includeWithdrawn()) sql.append("AND pe.status <> 'WITHDRAWN' ");
        if (filter.programId() != null) sql.append("AND ap.id = :programId ");
        if (periodStart != null) sql.append("AND pe.start_date <= :periodEnd "
                + "AND COALESCE(pe.end_date, CURRENT_DATE) >= :periodStart ");
        sql.append("ORDER BY pe.start_date, ap.code, pv.code, pe.id");

        jakarta.persistence.Query query = entityManager.createNativeQuery(sql.toString());
        if (filter.programId() != null) query.setParameter("programId", filter.programId());
        if (periodStart != null) {
            query.setParameter("periodEnd", periodEnd);
            query.setParameter("periodStart", periodStart);
        }

        List<EnrollmentHistoryEntry> result = new ArrayList<>();
        for (Object raw : query.getResultList()) {
            Object[] row = (Object[]) raw;
            java.sql.Date end = (java.sql.Date) row[8];
            result.add(new EnrollmentHistoryEntry(
                    ((Number) row[0]).longValue(), ((Number) row[1]).longValue(),
                    ((Number) row[2]).longValue(), (String) row[3], (String) row[4],
                    ((Number) row[5]).longValue(), (String) row[6],
                    ((java.sql.Date) row[7]).toLocalDate(), end == null ? null : end.toLocalDate(),
                    EnrollmentStatus.valueOf((String) row[9])));
        }
        return result;
    }

    private EnrollmentConflictException translateConflict(PersistenceException exception) {
        Throwable cause = exception;
        while (cause.getCause() != null) cause = cause.getCause();
        String detail = cause.getMessage() == null ? "" : cause.getMessage().toLowerCase();
        if (detail.contains("uq_program_enrollment_active_student_version") || detail.contains("23505")) {
            return new EnrollmentConflictException("Une inscription ACTIVE existe déjà pour cet étudiant et cette version", exception);
        }
        throw new AcademicException("Impossible de créer l'inscription : contrainte de base de données violée", exception);
    }

    private ProgramEnrollment toDomain(ProgramEnrollmentEntity entity) {
        return new ProgramEnrollment(entity.getId(), entity.getStudentId(), entity.getProgramVersionId(),
                entity.getStartDate(), entity.getEndDate(), EnrollmentStatus.valueOf(entity.getStatus()));
    }
}
