package com.dess.academic.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.academic.application.spi.CourseOfferingRepository;
import com.dess.academic.domain.CourseOffering;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/** @brief JPA adapter of the course offering repository port. */
@ApplicationScoped
public class JpaCourseOfferingRepository implements CourseOfferingRepository
{
    @PersistenceContext(unitName = "dessPU")
    private EntityManager entityManager;

    public JpaCourseOfferingRepository()
    {
    }

    public JpaCourseOfferingRepository(EntityManager entityManager)
    {
        this.entityManager = entityManager;
    }

    @Override
    public CourseOffering save(CourseOffering offering)
    {
        CourseOfferingEntity entity = entityManager.find(CourseOfferingEntity.class,
                offering.id());

        if (entity == null)
        {
            entity = new CourseOfferingEntity(offering.id(), offering.courseId(),
                    offering.academicPeriodId(), offering.groupIds(),
                    offering.createdAt());
            entityManager.persist(entity);
        }
        else
        {
            entity.update(offering.groupIds());
        }

        return toDomain(entity);
    }

    @Override
    public Optional<CourseOffering> findById(UUID id)
    {
        return Optional.ofNullable(entityManager.find(CourseOfferingEntity.class, id))
                .map(this::toDomain);
    }

    @Override
    public List<CourseOffering> findByPeriod(long academicPeriodId)
    {
        return entityManager.createQuery(
                        "select o from CourseOfferingEntity o "
                                + "where o.academicPeriodId = :periodId "
                                + "order by o.createdAt asc",
                        CourseOfferingEntity.class)
                .setParameter("periodId", academicPeriodId)
                .getResultStream().map(this::toDomain).toList();
    }

    @Override
    public List<CourseOffering> findByCourse(UUID courseId)
    {
        return entityManager.createQuery(
                        "select o from CourseOfferingEntity o "
                                + "where o.courseId = :courseId "
                                + "order by o.createdAt asc",
                        CourseOfferingEntity.class)
                .setParameter("courseId", courseId)
                .getResultStream().map(this::toDomain).toList();
    }

    private CourseOffering toDomain(CourseOfferingEntity entity)
    {
        return new CourseOffering(entity.getId(), entity.getCourseId(),
                entity.getAcademicPeriodId(), entity.getGroupIds(), entity.getCreatedAt());
    }
}
