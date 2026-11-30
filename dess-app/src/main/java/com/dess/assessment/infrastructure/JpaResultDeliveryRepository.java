package com.dess.assessment.infrastructure;

import java.util.List;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import com.dess.assessment.application.spi.ResultDeliveryRepository;
import com.dess.assessment.domain.ResultDelivery;

/** @brief CDI and JPA implementation of the result delivery port. */
@ApplicationScoped
public class JpaResultDeliveryRepository implements ResultDeliveryRepository
{
    @PersistenceContext(unitName = "dessPU")
    private EntityManager entityManager;

    public JpaResultDeliveryRepository()
    {
    }

    public JpaResultDeliveryRepository(EntityManager entityManager)
    {
        this.entityManager = entityManager;
    }

    @Override
    public ResultDelivery save(ResultDelivery delivery)
    {
        ResultDeliveryEntity entity =
                entityManager.find(ResultDeliveryEntity.class, delivery.id());

        if (entity == null)
        {
            entity = new ResultDeliveryEntity(delivery.id(), delivery.assessmentId(),
                    delivery.studentPersonId(), delivery.status(), delivery.attemptedAt(),
                    delivery.failureReason());
            entityManager.persist(entity);
        }
        else
        {
            entity.setStatus(delivery.status());
            entity.setAttemptedAt(delivery.attemptedAt());
            entity.setFailureReason(delivery.failureReason());
        }

        return toDomain(entity);
    }

    @Override
    public List<ResultDelivery> findByAssessmentId(UUID assessmentId)
    {
        return entityManager.createQuery(
                        "select d from ResultDeliveryEntity d "
                                + "where d.assessmentId = :assessmentId "
                                + "order by d.studentPersonId asc",
                        ResultDeliveryEntity.class)
                .setParameter("assessmentId", assessmentId)
                .getResultList().stream().map(this::toDomain).toList();
    }

    private ResultDelivery toDomain(ResultDeliveryEntity entity)
    {
        return new ResultDelivery(entity.getId(), entity.getAssessmentId(),
                entity.getStudentPersonId(), entity.getStatus(), entity.getAttemptedAt(),
                entity.getFailureReason());
    }
}
