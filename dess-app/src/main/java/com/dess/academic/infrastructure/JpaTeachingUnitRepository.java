package com.dess.academic.infrastructure;

import com.dess.academic.domain.TeachingUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Implémentation CDI/JPA du port des UE. */
@ApplicationScoped
public class JpaTeachingUnitRepository implements TeachingUnitRepository {
    @PersistenceContext(unitName = "dessPU")
    private EntityManager entityManager;

    public JpaTeachingUnitRepository() {
    }

    public JpaTeachingUnitRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public TeachingUnit save(TeachingUnit unit) {
        return toUnit(entityManager.merge(new TeachingUnitEntity(unit.id(),
                unit.code(), unit.title(), unit.semester(), unit.credits(),
                unit.active(), unit.createdAt())));
    }

    @Override
    public Optional<TeachingUnit> findById(UUID id) {
        return Optional.ofNullable(entityManager.find(TeachingUnitEntity.class, id))
                .map(this::toUnit);
    }

    @Override
    public List<TeachingUnit> findAll() {
        return entityManager.createQuery(
                        "select u from TeachingUnitEntity u order by u.code",
                        TeachingUnitEntity.class)
                .setHint("org.hibernate.cacheable", true)
                .getResultList().stream().map(this::toUnit).toList();
    }

    private TeachingUnit toUnit(TeachingUnitEntity entity) {
        return new TeachingUnit(entity.getId(), entity.getCode(), entity.getTitle(),
                entity.getSemester(), entity.getCredits(), entity.isActive(),
                entity.getCreatedAt());
    }
}
