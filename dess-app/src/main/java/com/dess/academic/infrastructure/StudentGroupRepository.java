package com.dess.academic.infrastructure;

import com.dess.academic.application.spi.StudentGroupLookup;
import com.dess.academic.domain.StudentGroup;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/** Port d'accès JPA aux cohortes étudiantes. */
@ApplicationScoped
@Transactional
public class StudentGroupRepository implements StudentGroupLookup
{
    @PersistenceContext(unitName = "dessPU")
    private EntityManager entityManager;

    public StudentGroupRepository() {}

    public StudentGroupRepository(EntityManager entityManager)
    {
        this.entityManager = entityManager;
    }

    public StudentGroup save(StudentGroup group)
    {
        return toGroup(entityManager.merge(toEntity(group)));
    }

    public Optional<StudentGroup> findById(UUID id)
    {
        return Optional.ofNullable(entityManager.find(StudentGroupEntity.class, id)).map(this::toGroup);
    }

    public List<StudentGroup> findAll()
    {
        return entityManager.createQuery(
                        "select g from StudentGroupEntity g order by g.code, g.name",
                        StudentGroupEntity.class)
                .setHint("org.hibernate.cacheable", true)
                .getResultList().stream().map(this::toGroup).toList();
    }

    public boolean existsByCodeAndPeriod(String code, long periodId)
    {
        return entityManager.createQuery(
                        "select count(g) from StudentGroupEntity g where g.code = :code and g.academicPeriodId = :periodId",
                        Long.class)
                .setParameter("code", code)
                .setParameter("periodId", periodId)
                .getSingleResult() > 0;
    }

    /**
     * @brief Checks whether a group already has this name in the period.
     *
     * <p>The comparison ignores surrounding spaces and letter case.</p>
     * @param name group name
     * @param periodId academic period id
     * @return true when another group of the period has the same name
     */
    public boolean existsByNameAndPeriod(String name, long periodId)
    {
        return entityManager.createQuery(
                        "select count(g) from StudentGroupEntity g where lower(trim(g.name)) = :name and g.academicPeriodId = :periodId",
                        Long.class)
                .setParameter("name", name.trim().toLowerCase(Locale.ROOT))
                .setParameter("periodId", periodId)
                .getSingleResult() > 0;
    }

    public List<StudentGroup> findByPeriod(long periodId)
    {
        TypedQuery<StudentGroupEntity> query = entityManager.createQuery(
                "select g from StudentGroupEntity g where g.academicPeriodId = :periodId order by g.code",
                StudentGroupEntity.class);
        query.setHint("org.hibernate.cacheable", true);
        query.setParameter("periodId", periodId);
        return query.getResultList().stream().map(this::toGroup).toList();
    }

    /**
     * @brief Tells whether other groups name this one as their parent.
     * @param id group id
     * @return true when the group has at least one child group
     */
    @Override
    public boolean hasChildren(UUID id)
    {
        return id != null && entityManager.createQuery(
                        "select count(g) from StudentGroupEntity g where g.parentId = :id",
                        Long.class)
                .setParameter("id", id)
                .getSingleResult() > 0;
    }

    private StudentGroupEntity toEntity(StudentGroup group)
    {
        return new StudentGroupEntity(group.id(), group.code(), group.name(),
                group.owningUnitId(), group.academicPeriodId(),
                group.active(), group.createdAt(), group.parentId());
    }

    private StudentGroup toGroup(StudentGroupEntity entity)
    {
        return new StudentGroup(entity.getId(), entity.getCode(), entity.getName(),
                entity.getOwningUnitId(), entity.getAcademicPeriodId(),
                entity.isActive(), entity.getCreatedAt(), entity.getParentId());
    }
}
