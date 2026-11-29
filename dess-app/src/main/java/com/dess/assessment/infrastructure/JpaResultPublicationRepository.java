package com.dess.assessment.infrastructure;

import java.util.Optional;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import com.dess.assessment.application.spi.ResultPublicationRepository;
import com.dess.assessment.domain.ResultPublication;

/** @brief CDI and JPA implementation of the result publication port. */
@ApplicationScoped
public class JpaResultPublicationRepository implements ResultPublicationRepository
{
    @PersistenceContext(unitName = "dessPU")
    private EntityManager entityManager;

    public JpaResultPublicationRepository()
    {
    }

    public JpaResultPublicationRepository(EntityManager entityManager)
    {
        this.entityManager = entityManager;
    }

    @Override
    public ResultPublication save(ResultPublication publication)
    {
        ResultPublicationEntity entity =
                entityManager.find(ResultPublicationEntity.class, publication.assessmentId());

        if (entity == null)
        {
            entity = new ResultPublicationEntity(publication.assessmentId(),
                    publication.publishedBy(), publication.publishedAt());
            entityManager.persist(entity);
        }

        return toDomain(entity);
    }

    @Override
    public Optional<ResultPublication> findByAssessmentId(UUID assessmentId)
    {
        return Optional.ofNullable(entityManager.find(ResultPublicationEntity.class, assessmentId))
                .map(this::toDomain);
    }

    private ResultPublication toDomain(ResultPublicationEntity entity)
    {
        return new ResultPublication(entity.getAssessmentId(), entity.getPublishedBy(),
                entity.getPublishedAt());
    }
}
