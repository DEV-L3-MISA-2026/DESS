package com.dess.assessment.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.EntityManager;

import com.dess.assessment.application.spi.AttendanceRepository;
import com.dess.assessment.domain.ActualSeat;
import com.dess.assessment.domain.AttendanceHistoryEntry;
import com.dess.assessment.domain.AttendanceRecord;
import com.dess.assessment.domain.AttendanceSessionState;
import com.dess.assessment.domain.AttendanceStatus;
import com.dess.assessment.domain.PlacementMode;
import com.dess.assessment.infrastructure.persistence.entity.ActualSeatEntity;
import com.dess.assessment.infrastructure.persistence.entity.AttendanceHistoryEntity;
import com.dess.assessment.infrastructure.persistence.entity.AttendanceRecordEntity;
import com.dess.assessment.infrastructure.persistence.entity.AttendanceSessionEntity;
import com.dess.assessment.infrastructure.persistence.entity.SeatAssignmentId;

/** JPA adapter of the attendance repository port. */
public class JpaAttendanceRepository implements AttendanceRepository
{
    private final EntityManager entityManager;

    public JpaAttendanceRepository(EntityManager entityManager)
    {
        this.entityManager = entityManager;
    }

    @Override
    public Optional<AttendanceSessionState> findState(UUID sessionId)
    {
        AttendanceSessionEntity entity =
                entityManager.find(AttendanceSessionEntity.class, sessionId);
        return Optional.ofNullable(entity).map(this::toDomain);
    }

    @Override
    public AttendanceSessionState saveState(AttendanceSessionState state)
    {
        AttendanceSessionEntity entity =
                entityManager.find(AttendanceSessionEntity.class, state.sessionId());
        if (entity == null)
        {
            entity = new AttendanceSessionEntity(state.sessionId(),
                    state.placementMode().name(), state.closedAt(), state.closedBy());
            entityManager.persist(entity);
        }
        else
        {
            entity.setPlacementMode(state.placementMode().name());
            entity.setClosedAt(state.closedAt());
            entity.setClosedBy(state.closedBy());
        }
        return toDomain(entity);
    }

    @Override
    public List<AttendanceRecord> findRecords(UUID sessionId)
    {
        return entityManager.createQuery(
                        "select a from AttendanceRecordEntity a "
                                + "where a.id.sessionId = :sessionId "
                                + "order by a.markedAt asc",
                        AttendanceRecordEntity.class)
                .setParameter("sessionId", sessionId)
                .getResultStream().map(this::toDomain).toList();
    }

    @Override
    public Optional<AttendanceRecord> findRecord(UUID sessionId, long personId)
    {
        AttendanceRecordEntity entity = entityManager.find(
                AttendanceRecordEntity.class, new SeatAssignmentId(sessionId, personId));
        return Optional.ofNullable(entity).map(this::toDomain);
    }

    @Override
    public AttendanceRecord saveRecord(AttendanceRecord record)
    {
        AttendanceRecordEntity entity = entityManager.find(
                AttendanceRecordEntity.class,
                new SeatAssignmentId(record.sessionId(), record.personId()));
        if (entity == null)
        {
            entity = new AttendanceRecordEntity(record.sessionId(), record.personId(),
                    record.status().name(), record.markedAt(), record.markedBy(),
                    record.method().name());
            entityManager.persist(entity);
        }
        else
        {
            entity.setStatus(record.status().name());
            entity.setMarkedAt(record.markedAt());
            entity.setMarkedBy(record.markedBy());
            entity.setMethod(record.method().name());
        }
        return toDomain(entity);
    }

    @Override
    public List<ActualSeat> findActualSeats(UUID sessionId)
    {
        return entityManager.createQuery(
                        "select a from ActualSeatEntity a "
                                + "where a.id.sessionId = :sessionId "
                                + "order by a.seatNumber asc",
                        ActualSeatEntity.class)
                .setParameter("sessionId", sessionId)
                .getResultStream().map(this::toDomain).toList();
    }

    @Override
    public Optional<ActualSeat> findActualSeat(UUID sessionId, long personId)
    {
        ActualSeatEntity entity = entityManager.find(ActualSeatEntity.class,
                new SeatAssignmentId(sessionId, personId));
        return Optional.ofNullable(entity).map(this::toDomain);
    }

    @Override
    public ActualSeat saveActualSeat(ActualSeat seat)
    {
        ActualSeatEntity entity = entityManager.find(ActualSeatEntity.class,
                new SeatAssignmentId(seat.sessionId(), seat.personId()));
        if (entity == null)
        {
            entity = new ActualSeatEntity(seat.sessionId(), seat.personId(),
                    seat.seatNumber(), seat.updatedBy(), seat.updatedAt());
            entityManager.persist(entity);
        }
        else
        {
            entity.setSeatNumber(seat.seatNumber());
            entity.setUpdatedBy(seat.updatedBy());
            entity.setUpdatedAt(seat.updatedAt());
        }
        entityManager.flush();
        return toDomain(entity);
    }

    @Override
    public void deleteActualSeat(UUID sessionId, long personId)
    {
        ActualSeatEntity entity = entityManager.find(ActualSeatEntity.class,
                new SeatAssignmentId(sessionId, personId));
        if (entity != null)
        {
            entityManager.remove(entity);
            entityManager.flush();
        }
    }

    @Override
    public void appendHistory(AttendanceHistoryEntry entry)
    {
        entityManager.persist(new AttendanceHistoryEntity(entry.id(), entry.sessionId(),
                entry.personId(), entry.action(),
                entry.oldStatus() == null ? null : entry.oldStatus().name(),
                entry.newStatus() == null ? null : entry.newStatus().name(),
                entry.proposedSeat(), entry.oldActualSeat(), entry.newActualSeat(),
                entry.reason(), entry.actor(), entry.createdAt()));
    }

    @Override
    public List<AttendanceHistoryEntry> findHistory(UUID sessionId)
    {
        return entityManager.createQuery(
                        "select h from AttendanceHistoryEntity h "
                                + "where h.sessionId = :sessionId "
                                + "order by h.createdAt desc",
                        AttendanceHistoryEntity.class)
                .setParameter("sessionId", sessionId)
                .getResultStream().map(this::toDomain).toList();
    }

    private AttendanceSessionState toDomain(AttendanceSessionEntity entity)
    {
        return new AttendanceSessionState(entity.getSessionId(),
                PlacementMode.valueOf(entity.getPlacementMode()),
                entity.getClosedAt(), entity.getClosedBy());
    }

    private AttendanceRecord toDomain(AttendanceRecordEntity entity)
    {
        return new AttendanceRecord(entity.getSessionId(), entity.getPersonId(),
                AttendanceStatus.valueOf(entity.getStatus()), entity.getMarkedAt(),
                entity.getMarkedBy(),
                AttendanceRecord.Method.valueOf(entity.getMethod()));
    }

    private ActualSeat toDomain(ActualSeatEntity entity)
    {
        return new ActualSeat(entity.getSessionId(), entity.getPersonId(),
                entity.getSeatNumber(), entity.getUpdatedBy(), entity.getUpdatedAt());
    }

    private AttendanceHistoryEntry toDomain(AttendanceHistoryEntity entity)
    {
        return new AttendanceHistoryEntry(entity.getId(), entity.getSessionId(),
                entity.getPersonId(), entity.getAction(),
                entity.getOldStatus() == null ? null
                        : AttendanceStatus.valueOf(entity.getOldStatus()),
                entity.getNewStatus() == null ? null
                        : AttendanceStatus.valueOf(entity.getNewStatus()),
                entity.getProposedSeat(), entity.getOldActualSeat(),
                entity.getNewActualSeat(), entity.getReason(), entity.getActor(),
                entity.getCreatedAt());
    }
}
