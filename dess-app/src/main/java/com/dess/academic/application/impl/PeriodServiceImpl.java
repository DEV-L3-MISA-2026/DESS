package com.dess.academic.application.impl;

import com.dess.academic.application.CreatePeriodCommand;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.spi.PeriodRepository;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.exception.MissingInstitutionRootException;
import com.dess.institution.application.HierarchyService;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.institution.exception.NotInitializedException;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** Implémentation applicative des périodes académiques. */
@ApplicationScoped
@Transactional
public class PeriodServiceImpl implements PeriodService {
    private final PeriodRepository repository;
    private final Supplier<Optional<String>> rootUnitId;

    @Inject
    public PeriodServiceImpl(PeriodRepository repository, HierarchyService hierarchyService) {
        this(repository, () -> hierarchyService.getRoots().stream()
                .findFirst()
                .map(OrganizationalUnit::id));
    }

    public PeriodServiceImpl(PeriodRepository repository, Supplier<Optional<String>> rootUnitId) {
        this.repository = repository;
        this.rootUnitId = rootUnitId;
    }

    @Override
    public AcademicPeriod create(CreatePeriodCommand command) {
        if (command == null) throw new IllegalArgumentException("La commande est obligatoire");
        String owningUnitId = resolveRootUnitId();
        return repository.create(command.withOwningUnitId(owningUnitId));
    }

    @Override
    public List<AcademicPeriod> listAll() {
        return repository.findAll();
    }

    private String resolveRootUnitId() {
        try {
            return rootUnitId.get()
                    .orElseThrow(MissingInstitutionRootException::new);
        } catch (NotInitializedException exception) {
            throw new MissingInstitutionRootException(exception);
        }
    }
}
