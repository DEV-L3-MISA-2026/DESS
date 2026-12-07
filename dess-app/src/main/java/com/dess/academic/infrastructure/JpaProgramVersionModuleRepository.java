package com.dess.academic.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import com.dess.academic.application.spi.ProgramVersionModuleRepository;
import com.dess.academic.domain.ProgramVersionModule;

/** CDI/JPA adapter of the program version module repository. */
@ApplicationScoped
public class JpaProgramVersionModuleRepository implements ProgramVersionModuleRepository
{
    @PersistenceContext(unitName = "dessPU")
    private EntityManager entityManager;

    public JpaProgramVersionModuleRepository() {}

    public JpaProgramVersionModuleRepository(EntityManager entityManager)
    {
        this.entityManager = entityManager;
    }

    @Override
    public ProgramVersionModule save(ProgramVersionModule module)
    {
        return toDomain(entityManager.merge(toEntity(module)));
    }

    @Override
    public Optional<ProgramVersionModule> find(long programVersionId, UUID courseId)
    {
        return Optional.ofNullable(entityManager.find(ProgramVersionModuleEntity.class,
                        new ProgramVersionModuleId(programVersionId, courseId)))
                .map(JpaProgramVersionModuleRepository::toDomain);
    }

    @Override
    public List<ProgramVersionModule> findByVersion(long programVersionId)
    {
        return entityManager.createQuery("""
                    select m from ProgramVersionModuleEntity m
                    where m.id.programVersionId = :programVersionId
                    order by m.id.courseId""", ProgramVersionModuleEntity.class)
                .setParameter("programVersionId", programVersionId)
                .getResultList()
                .stream()
                .map(JpaProgramVersionModuleRepository::toDomain)
                .toList();
    }

    @Override
    public void delete(ProgramVersionModule module)
    {
        ProgramVersionModuleEntity entity = entityManager.find(ProgramVersionModuleEntity.class,
                new ProgramVersionModuleId(module.programVersionId(), module.courseId()));
        if (entity != null)
        {
            entityManager.remove(entity);
        }
    }

    private static ProgramVersionModuleEntity toEntity(ProgramVersionModule module)
    {
        return new ProgramVersionModuleEntity(module.programVersionId(), module.courseId(),
                module.credits());
    }

    private static ProgramVersionModule toDomain(ProgramVersionModuleEntity entity)
    {
        return new ProgramVersionModule(entity.getProgramVersionId(), entity.getCourseId(),
                entity.getCredits());
    }
}
