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
            entity.setSource(assignment.source().name());
            entityManager.persist(entity);
        }
        else
        {
            entity.setSeatNumber(assignment.seatNumber());
            entity.setSource(assignment.source().name());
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
                .getResultStream().map(this::toDomain).toList();
    }

    @Override
    public void delete(UUID sessionId, long personId)
    {
        SeatAssignmentEntity entity = entityManager.find(SeatAssignmentEntity.class,
                new SeatAssignmentId(sessionId, personId));
        if (entity != null)
        {
            entityManager.remove(entity);
        }
    }

    private SeatAssignment toDomain(SeatAssignmentEntity entity)
    {
        return new SeatAssignment(entity.getSessionId(), entity.getPersonId(),
                entity.getSeatNumber(),
                SeatAssignment.Source.valueOf(entity.getSource()));
    }
}
