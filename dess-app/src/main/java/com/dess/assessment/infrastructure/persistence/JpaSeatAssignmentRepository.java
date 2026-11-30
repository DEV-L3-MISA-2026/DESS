package com.dess.assessment.infrastructure.persistence;

import java.util.List;
import java.util.UUID;

import com.dess.assessment.application.spi.SeatAssignmentRepository;
import com.dess.assessment.domain.SeatAssignment;
import com.dess.assessment.infrastructure.persistence.entity.SeatAssignmentEntity;
import com.dess.assessment.infrastructure.persistence.entity.SeatAssignmentId;
import jakarta.persistence.EntityManager;

/**
 * @brief JPA adapter of the seat assignment repository port.
 */
public class JpaSeatAssignmentRepository implements SeatAssignmentRepository
{
    private final EntityManager entityManager;

    public JpaSeatAssignmentRepository(EntityManager entityManager)
    {
        this.entityManager = entityManager;
    }

    @Override
    public SeatAssignment save(SeatAssignment assignment)
    {
        SeatAssignmentEntity entity = entityManager.find(SeatAssignmentEntity.class,
                new SeatAssignmentId(assignment.sessionId(), assignment.personId()));

        if (entity == null)
        {
            entity = new SeatAssignmentEntity(assignment.sessionId(), assignment.personId(),
                    assignment.seatNumber());
            entityManager.persist(entity);
        }
        else
        {
            entity.setSeatNumber(assignment.seatNumber());
        }

        return toDomain(entity);
    }

    @Override
    public List<SeatAssignment> findBySessionId(UUID sessionId)
    {
        return entityManager.createQuery(
                        "select s from SeatAssignmentEntity s "
                                + "where s.id.sessionId = :sessionId "
                                + "order by s.seatNumber asc",
                        SeatAssignmentEntity.class)
                .setParameter("sessionId", sessionId)
                .getResultList().stream().map(this::toDomain).toList();
    }

    private SeatAssignment toDomain(SeatAssignmentEntity entity)
    {
        return new SeatAssignment(entity.getSessionId(), entity.getPersonId(),
                entity.getSeatNumber());
    }
}
