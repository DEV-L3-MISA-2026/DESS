package com.dess.academic.infrastructure;

import com.dess.academic.application.spi.GroupEnrollmentRepository;
import com.dess.academic.domain.GroupEnrollment;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Port d'accès JPA aux inscriptions de groupes. */
@ApplicationScoped
public class JpaGroupEnrollmentRepository implements GroupEnrollmentRepository
{
    @PersistenceContext(unitName = "dessPU")
    private EntityManager entityManager;

    public JpaGroupEnrollmentRepository() {}

    public JpaGroupEnrollmentRepository(EntityManager entityManager)
    {
        this.entityManager = entityManager;
    }

    @Override
    public GroupEnrollment save(GroupEnrollment enrollment)
    {
        return toDomain(entityManager.merge(toEntity(enrollment)));
    }

    @Override
    public Optional<GroupEnrollment> findById(UUID id)
    {
        return Optional.ofNullable(entityManager.find(GroupEnrollmentEntity.class, id))
                .map(this::toDomain);
    }

    @Override
    public boolean exists(long studentId, UUID groupId, long periodId)
    {
        return entityManager.createQuery(
                        "select count(e) from GroupEnrollmentEntity e "
                                + "where e.studentId = :studentId and e.groupId = :groupId "
                                + "and e.academicPeriodId = :periodId",
                        Long.class)
                .setParameter("studentId", studentId)
                .setParameter("groupId", groupId)
                .setParameter("periodId", periodId)
                .getSingleResult() > 0;
    }

    @Override
    public void delete(UUID enrollmentId)
    {
        GroupEnrollmentEntity entity = entityManager.find(GroupEnrollmentEntity.class, enrollmentId);
        if (entity != null) entityManager.remove(entity);
    }

    @Override
    public List<GroupEnrollment> findByGroupAndPeriod(UUID groupId, long periodId)
    {
        var query = entityManager.createQuery(
                "select e from GroupEnrollmentEntity e "
                        + "where e.groupId = :groupId and e.academicPeriodId = :periodId "
                        + "and e.leftAt is null "
                        + "order by e.enrolledAt",
                GroupEnrollmentEntity.class);
        query.setParameter("groupId", groupId);
        query.setParameter("periodId", periodId);
        return query.getResultStream().map(this::toDomain).toList();
    }

    @Override
    public List<GroupEnrollment> findAllByGroupAndPeriod(UUID groupId, long periodId)
    {
        var query = entityManager.createQuery(
                "select e from GroupEnrollmentEntity e "
                        + "where e.groupId = :groupId and e.academicPeriodId = :periodId "
                        + "order by e.enrolledAt",
                GroupEnrollmentEntity.class);
        query.setParameter("groupId", groupId);
        query.setParameter("periodId", periodId);
        return query.getResultStream().map(this::toDomain).toList();
    }

    @Override
    public List<GroupEnrollment> findCurrentByStudent(long studentId)
    {
        return entityManager.createQuery(
                        "select e from GroupEnrollmentEntity e "
                                + "where e.studentId = :studentId and e.leftAt is null "
                                + "order by e.enrolledAt",
                        GroupEnrollmentEntity.class)
                .setParameter("studentId", studentId)
                .getResultStream().map(this::toDomain).toList();
    }

    @Override
    public boolean isDuplicateConstraintViolation(RuntimeException exception)
    {
        Throwable cause = exception;
        while (cause != null)
        {
            String message = cause.getMessage();
            if (message != null && (message.contains("uq_group_enrollment")
                    || message.contains("group_enrollment_student_id_group_id_academic_period_id_key")))
            {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }

    private GroupEnrollmentEntity toEntity(GroupEnrollment enrollment)
    {
        return new GroupEnrollmentEntity(enrollment.id(), enrollment.studentId(),
                enrollment.groupId(), enrollment.academicPeriodId(),
                enrollment.enrolledAt(), enrollment.leftAt());
    }

    private GroupEnrollment toDomain(GroupEnrollmentEntity entity)
    {
        return new GroupEnrollment(entity.getId(), entity.getStudentId(), entity.getGroupId(),
                entity.getAcademicPeriodId(), entity.getEnrolledAt(), entity.getLeftAt());
    }
}
