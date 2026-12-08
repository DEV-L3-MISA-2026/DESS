package com.dess.academic.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import com.dess.academic.application.spi.CoursePrerequisiteRepository;
import com.dess.academic.domain.CoursePrerequisite;

/**
 * @brief CDI/JPA adapter of the prerequisite repository.
 */
@ApplicationScoped
public class JpaCoursePrerequisiteRepository implements CoursePrerequisiteRepository
{
    @PersistenceContext(unitName = "dessPU")
    private EntityManager entityManager;

    public JpaCoursePrerequisiteRepository()
    {
    }

    public JpaCoursePrerequisiteRepository(EntityManager entityManager)
    {
        this.entityManager = entityManager;
    }

    @Override
    public CoursePrerequisite save(CoursePrerequisite prerequisite)
    {
        return toDomain(entityManager.merge(toEntity(prerequisite)));
    }

    @Override
    public Optional<CoursePrerequisite> find(UUID courseId, UUID requiredCourseId)
    {
        return Optional.ofNullable(entityManager.find(CoursePrerequisiteEntity.class,
                        new CoursePrerequisiteId(courseId, requiredCourseId)))
                .map(JpaCoursePrerequisiteRepository::toDomain);
    }

    @Override
    public List<CoursePrerequisite> findByCourse(UUID courseId)
    {
        return entityManager.createQuery("""
                        select p from CoursePrerequisiteEntity p
                        where p.id.courseId = :courseId
                        order by p.id.requiredCourseId""", CoursePrerequisiteEntity.class)
                .setParameter("courseId", courseId)
                .getResultList()
                .stream()
                .map(JpaCoursePrerequisiteRepository::toDomain)
                .toList();
    }

    @Override
    public List<CoursePrerequisite> findAll()
    {
        return entityManager.createQuery("""
                        select p from CoursePrerequisiteEntity p
                        order by p.id.courseId, p.id.requiredCourseId""",
                        CoursePrerequisiteEntity.class)
                .getResultList()
                .stream()
                .map(JpaCoursePrerequisiteRepository::toDomain)
                .toList();
    }

    @Override
    public void delete(CoursePrerequisite prerequisite)
    {
        CoursePrerequisiteEntity entity = entityManager.find(CoursePrerequisiteEntity.class,
                new CoursePrerequisiteId(prerequisite.courseId(),
                        prerequisite.requiredCourseId()));
        if (entity != null)
        {
            entityManager.remove(entity);
        }
    }

    private static CoursePrerequisiteEntity toEntity(CoursePrerequisite prerequisite)
    {
        return new CoursePrerequisiteEntity(prerequisite.courseId(),
                prerequisite.requiredCourseId(), prerequisite.minimumGrade(),
                prerequisite.createdAt());
    }

    private static CoursePrerequisite toDomain(CoursePrerequisiteEntity entity)
    {
        return new CoursePrerequisite(entity.getCourseId(), entity.getRequiredCourseId(),
                entity.getMinimumGrade(), entity.getCreatedAt());
    }
}
