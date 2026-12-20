package com.dess.academic.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.academic.application.spi.TeachingPatternRepository;
import com.dess.academic.domain.TeachingPattern;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/** @brief JPA adapter of the teaching pattern repository port. */
@ApplicationScoped
public class JpaTeachingPatternRepository implements TeachingPatternRepository
{
    @PersistenceContext(unitName = "dessPU")
    private EntityManager entityManager;

    public JpaTeachingPatternRepository()
    {
    }

    public JpaTeachingPatternRepository(EntityManager entityManager)
    {
        this.entityManager = entityManager;
    }

    @Override
    public TeachingPattern save(TeachingPattern pattern)
    {
        TeachingPatternEntity entity = entityManager.find(TeachingPatternEntity.class,
                pattern.id());

        if (entity == null)
        {
            entity = new TeachingPatternEntity(pattern.id(), pattern.courseOfferingId(),
                    pattern.roomId(), pattern.dayOfWeek(), pattern.startTime(),
                    pattern.endTime(), pattern.createdBy(), pattern.createdAt());
            entityManager.persist(entity);
        }

        return toDomain(entity);
    }

    @Override
    public Optional<TeachingPattern> findById(UUID id)
    {
        return Optional.ofNullable(entityManager.find(TeachingPatternEntity.class, id))
                .map(this::toDomain);
    }

    @Override
    public List<TeachingPattern> findByOffering(UUID courseOfferingId)
    {
        return entityManager.createQuery(
                        "select p from TeachingPatternEntity p "
                                + "where p.courseOfferingId = :offeringId "
                                + "order by p.createdAt asc",
                        TeachingPatternEntity.class)
                .setParameter("offeringId", courseOfferingId)
                .getResultStream().map(this::toDomain).toList();
    }

    @Override
    public List<TeachingPattern> findAll()
    {
        return entityManager.createQuery(
                        "select p from TeachingPatternEntity p order by p.createdAt asc",
                        TeachingPatternEntity.class)
                .getResultStream().map(this::toDomain).toList();
    }

    @Override
    public void delete(UUID id)
    {
        TeachingPatternEntity entity = entityManager.find(TeachingPatternEntity.class, id);
        if (entity != null)
        {
            entityManager.remove(entity);
        }
    }

    private TeachingPattern toDomain(TeachingPatternEntity entity)
    {
        return new TeachingPattern(entity.getId(), entity.getCourseOfferingId(),
                entity.getRoomId(), entity.getDayOfWeek(), entity.getStartTime(),
                entity.getEndTime(), entity.getCreatedBy(), entity.getCreatedAt());
    }
}
