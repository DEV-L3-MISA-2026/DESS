package com.dess.academic.infrastructure;

import com.dess.academic.application.CreatePeriodCommand;
import com.dess.academic.application.spi.PeriodRepository;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.exception.DuplicatePeriodException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.PersistenceException;
import java.util.List;
import java.util.Optional;

/** Implémentation JPA du port des périodes. */
@ApplicationScoped
public class JpaPeriodRepository implements PeriodRepository
{
    @PersistenceContext(unitName = "dessPU")
    private EntityManager entityManager;

    public JpaPeriodRepository()
    {
    }

    public JpaPeriodRepository(EntityManager entityManager)
    {
        this.entityManager = entityManager;
    }

    @Override
    public AcademicPeriod create(CreatePeriodCommand command)
    {
        AcademicPeriod domain = new AcademicPeriod(null, command.academicYear(), command.term(),
                command.type(), command.periodCount(), command.label(), command.owningUnitId(),
                command.startsAt(), command.endsAt());
        try
        {
            PeriodEntity entity = new PeriodEntity(domain.academicYear(), domain.term(),
                    domain.type(), domain.periodCount(), domain.label(), domain.owningUnitId());
            entity.setStartDate(domain.startsAt());
            entity.setEndDate(domain.endsAt());
            entityManager.persist(entity);
            entityManager.flush();
            return toDomain(entity);
        }
        catch (PersistenceException exception)
        {
            throw new DuplicatePeriodException("Cette période académique existe déjà", exception);
        }
    }

    @Override
    public List<AcademicPeriod> findAll()
    {
        return entityManager.createQuery(
                        "select p from PeriodEntity p order by p.academicYear desc, p.term",
                        PeriodEntity.class)
                .setHint("org.hibernate.cacheable", true)
                .getResultList()
                .stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public Optional<AcademicPeriod> findById(long id)
    {
        PeriodEntity entity = entityManager.find(PeriodEntity.class, id);
        if (entity == null)
        {
            return Optional.empty();
        }
        return Optional.of(toDomain(entity));
    }

    private AcademicPeriod toDomain(PeriodEntity entity)
    {
        return new AcademicPeriod(entity.getId(), entity.getAcademicYear(), entity.getTerm(),
                entity.getPeriodType(), entity.getPeriodCount(), entity.getLabel(),
                entity.getOwningUnitId(), entity.getStartDate(), entity.getEndDate());
    }
}
