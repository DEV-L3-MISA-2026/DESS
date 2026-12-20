package com.dess.assessment.infrastructure.persistence;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.assessment.application.spi.ExamSessionRepository;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.infrastructure.persistence.entity.ExamSessionEntity;
import jakarta.persistence.EntityManager;

/**
 * @brief JPA adapter of the exam session repository port.
 */
public class JpaExamSessionRepository implements ExamSessionRepository
{
    private final EntityManager entityManager;

    public JpaExamSessionRepository(EntityManager entityManager)
    {
        this.entityManager = entityManager;
    }

    @Override
    public ExamSession save(ExamSession session)
    {
        ExamSessionEntity entity = entityManager.find(ExamSessionEntity.class, session.id());

        if (entity == null)
        {
            entity = new ExamSessionEntity(session.id(), session.assessmentId(), session.roomId(),
                    session.startsAt(), session.endsAt(), session.candidatePersonIds(),
                    session.invigilatorPersonIds(), session.createdAt(), session.createdBy(),
                    session.status(), session.cancelledBy(), session.cancelledAt());
            entity.setClientRequestId(session.clientRequestId());
            entity.setKind(session.kind());
            entityManager.persist(entity);
        }
        else
        {
            entity.update(session.roomId(), session.startsAt(), session.endsAt(),
                    session.candidatePersonIds(), session.invigilatorPersonIds(),
                    session.status(), session.cancelledBy(), session.cancelledAt());
            entity.setKind(session.kind());
        }

        return toDomain(entity);
    }

    @Override
    public Optional<ExamSession> findById(UUID id)
    {
        return Optional.ofNullable(entityManager.find(ExamSessionEntity.class, id))
                .map(this::toDomain);
    }

    @Override
    public Optional<ExamSession> findByClientRequestId(UUID clientRequestId)
    {
        if (clientRequestId == null)
        {
            return Optional.empty();
        }
        return entityManager.createQuery(
                        "select s from ExamSessionEntity s where s.clientRequestId = :requestId",
                        ExamSessionEntity.class)
                .setParameter("requestId", clientRequestId)
                .getResultStream().findFirst().map(this::toDomain);
    }

    @Override
    public List<ExamSession> findAll()
    {
        return entityManager.createQuery(
                        "select s from ExamSessionEntity s order by s.startsAt desc",
                        ExamSessionEntity.class)
                .getResultStream().map(this::toDomain).toList();
    }

    @Override
    public List<ExamSession> findByDay(LocalDate day)
    {
        ZoneId zone = ZoneId.of("Indian/Antananarivo");
        OffsetDateTime from = day.atStartOfDay(zone).toOffsetDateTime()
                .withOffsetSameInstant(ZoneOffset.UTC);
        OffsetDateTime to = day.plusDays(1).atStartOfDay(zone).toOffsetDateTime()
                .withOffsetSameInstant(ZoneOffset.UTC);
        return entityManager.createQuery(
                        "select s from ExamSessionEntity s "
                                + "where s.startsAt >= :from and s.startsAt < :to "
                                + "order by s.startsAt asc",
                        ExamSessionEntity.class)
                .setParameter("from", from)
                .setParameter("to", to)
                .getResultStream().map(this::toDomain).toList();
    }

    private ExamSession toDomain(ExamSessionEntity entity)
    {
        return new ExamSession(entity.getId(), entity.getAssessmentId(), entity.getRoomId(),
                entity.getStartsAt(), entity.getEndsAt(), entity.getCandidatePersonIds(),
                entity.getInvigilatorPersonIds(), entity.getCreatedAt(), entity.getCreatedBy(),
                entity.getStatus(), entity.getCancelledBy(), entity.getCancelledAt(),
                entity.getClientRequestId(), entity.getKind());
    }
}
