package com.dess.academic.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.academic.application.spi.TeachingAssignmentRepository;
import com.dess.academic.domain.TeachingAssignment;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/** @brief JPA adapter of the teaching assignment repository port. */
@ApplicationScoped
public class JpaTeachingAssignmentRepository implements TeachingAssignmentRepository
{
    @PersistenceContext(unitName = "dessPU")
    private EntityManager entityManager;

    public JpaTeachingAssignmentRepository()
    {
    }

    public JpaTeachingAssignmentRepository(EntityManager entityManager)
    {
        this.entityManager = entityManager;
    }

    @Override
    public TeachingAssignment save(TeachingAssignment assignment)
    {
        TeachingAssignmentEntity entity = entityManager.find(TeachingAssignmentEntity.class,
                assignment.id());

        if (entity == null)
        {
            entity = new TeachingAssignmentEntity(assignment.id(),
                    assignment.courseOfferingId(), assignment.teacherPersonId(),
                    assignment.assignedAt());
            entityManager.persist(entity);
        }

        return toDomain(entity);
    }

    @Override
    public Optional<TeachingAssignment> findByOfferingAndTeacher(UUID courseOfferingId,
                                                                 long teacherPersonId)
    {
        return entityManager.createQuery(
                        "select a from TeachingAssignmentEntity a "
                                + "where a.courseOfferingId = :offeringId "
                                + "and a.teacherPersonId = :teacherId",
                        TeachingAssignmentEntity.class)
                .setParameter("offeringId", courseOfferingId)
                .setParameter("teacherId", teacherPersonId)
                .getResultStream().findFirst().map(this::toDomain);
    }

    @Override
    public List<TeachingAssignment> findByOffering(UUID courseOfferingId)
    {
        return entityManager.createQuery(
                        "select a from TeachingAssignmentEntity a "
                                + "where a.courseOfferingId = :offeringId "
                                + "order by a.assignedAt asc, a.id asc",
                        TeachingAssignmentEntity.class)
                .setParameter("offeringId", courseOfferingId)
                .getResultStream().map(this::toDomain).toList();
    }

    @Override
    public List<TeachingAssignment> findByTeacher(long teacherPersonId)
    {
        return entityManager.createQuery(
                        "select a from TeachingAssignmentEntity a "
                                + "where a.teacherPersonId = :teacherId "
                                + "order by a.assignedAt asc, a.id asc",
                        TeachingAssignmentEntity.class)
                .setParameter("teacherId", teacherPersonId)
                .getResultStream().map(this::toDomain).toList();
    }

    @Override
    public void delete(TeachingAssignment assignment)
    {
        TeachingAssignmentEntity entity = entityManager.find(TeachingAssignmentEntity.class,
                assignment.id());
        if (entity != null)
        {
            entityManager.remove(entity);
        }
    }

    private TeachingAssignment toDomain(TeachingAssignmentEntity entity)
    {
        return new TeachingAssignment(entity.getId(), entity.getCourseOfferingId(),
                entity.getTeacherPersonId(), entity.getAssignedAt());
    }
}
