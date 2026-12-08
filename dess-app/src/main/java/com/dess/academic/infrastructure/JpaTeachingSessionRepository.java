package com.dess.academic.infrastructure;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.academic.application.spi.TeachingSessionRepository;
import com.dess.academic.domain.TeachingSession;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/** @brief JPA adapter of the teaching session repository port. */
@ApplicationScoped
public class JpaTeachingSessionRepository implements TeachingSessionRepository
{
    @PersistenceContext(unitName = "dessPU")
    private EntityManager entityManager;

    public JpaTeachingSessionRepository()
    {
    }

    public JpaTeachingSessionRepository(EntityManager entityManager)
    {
        this.entityManager = entityManager;
    }

    @Override
    public TeachingSession save(TeachingSession session)
    {
        TeachingSessionEntity entity = entityManager.find(TeachingSessionEntity.class,
                session.id());

        if (entity == null)
        {
            entity = new TeachingSessionEntity(session.id(), session.courseOfferingId(),
                    session.roomId(), session.startsAt(), session.endsAt(),
                    session.createdAt(), session.createdBy(), session.status(),
                    session.cancelledBy(), session.cancelledAt(), session.patternId());
            entityManager.persist(entity);
        }
        else
        {
            entity.update(session.roomId(), session.startsAt(), session.endsAt(),
                    session.status(), session.cancelledBy(), session.cancelledAt(),
                    session.patternId());
        }

        return toDomain(entity);
    }

    @Override
    public Optional<TeachingSession> findById(UUID id)
    {
        return Optional.ofNullable(entityManager.find(TeachingSessionEntity.class, id))
                .map(this::toDomain);
    }

    @Override
    public List<TeachingSession> findByOffering(UUID courseOfferingId)
    {
        return entityManager.createQuery(
                        "select s from TeachingSessionEntity s "
                                + "where s.courseOfferingId = :offeringId "
                                + "order by s.startsAt asc",
                        TeachingSessionEntity.class)
                .setParameter("offeringId", courseOfferingId)
                .getResultStream().map(this::toDomain).toList();
    }

    @Override
    public List<TeachingSession> findByDay(LocalDate day)
    {
        OffsetDateTime from = day.atStartOfDay().atOffset(ZoneOffset.UTC);
        OffsetDateTime to = day.plusDays(1).atStartOfDay().atOffset(ZoneOffset.UTC);
        return entityManager.createQuery(
                        "select s from TeachingSessionEntity s "
                                + "where s.startsAt >= :from and s.startsAt < :to "
                                + "order by s.startsAt asc",
                        TeachingSessionEntity.class)
                .setParameter("from", from)
                .setParameter("to", to)
                .getResultStream().map(this::toDomain).toList();
    }

    @Override
    public List<TeachingSession> findByPattern(UUID patternId)
    {
        return entityManager.createQuery(
                        "select s from TeachingSessionEntity s "
                                + "where s.patternId = :patternId "
                                + "order by s.startsAt asc",
                        TeachingSessionEntity.class)
                .setParameter("patternId", patternId)
                .getResultStream().map(this::toDomain).toList();
    }

    @Override
    public List<TeachingSession> findAll()
    {
        return entityManager.createQuery(
                        "select s from TeachingSessionEntity s order by s.startsAt desc",
                        TeachingSessionEntity.class)
                .getResultStream().map(this::toDomain).toList();
    }

    private TeachingSession toDomain(TeachingSessionEntity entity)
    {
        return new TeachingSession(entity.getId(), entity.getCourseOfferingId(),
                entity.getRoomId(), entity.getStartsAt(), entity.getEndsAt(),
                entity.getCreatedAt(), entity.getCreatedBy(), entity.getStatus(),
                entity.getCancelledBy(), entity.getCancelledAt(), entity.getPatternId());
    }
}
