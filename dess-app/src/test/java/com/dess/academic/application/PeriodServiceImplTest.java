package com.dess.academic.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.dess.academic.application.impl.PeriodServiceImpl;
import com.dess.academic.application.spi.PeriodRepository;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.exception.DuplicatePeriodException;
import com.dess.academic.exception.MissingInstitutionRootException;
import com.dess.institution.InstitutionModule;
import com.dess.institution.TestSupport;
import com.dess.institution.application.HierarchyService;

/**
 * Locks the period overlap rule and the automatic link to the first root of
 * the institution structure.
 */
class PeriodServiceImplTest
{
    private static final String ROOT_UNIT = "root-unit";

    private final FakePeriodRepository repository = new FakePeriodRepository();
    private final PeriodService service = new PeriodServiceImpl(repository,
            rootUnit(ROOT_UNIT));

    @Test
    void consecutiveTermsTouchAndAreAllowed()
    {
        AcademicPeriod first = service.create(new CreatePeriodCommand("2026-2027", 1));
        AcademicPeriod second = service.create(new CreatePeriodCommand("2026-2027", 2));

        assertEquals(1, first.term());
        assertEquals(2, second.term());
        assertEquals(2, service.listAll().size());
    }

    @Test
    void aCreatedPeriodIsLinkedToTheFirstInstitutionRoot()
    {
        AcademicPeriod created = service.create(new CreatePeriodCommand("2026-2027", 1));

        assertEquals(ROOT_UNIT, created.owningUnitId());
        assertEquals(ROOT_UNIT, repository.findAll().get(0).owningUnitId());
    }

    @Test
    void creationIsRefusedWithoutAnInstitutionRoot()
    {
        PeriodService withoutRoot = new PeriodServiceImpl(repository, Optional::empty);

        assertThrows(MissingInstitutionRootException.class,
                () -> withoutRoot.create(new CreatePeriodCommand("2026-2027", 1)));
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void linksToTheFirstRootOfTheInstitutionModule(@TempDir Path tmp)
    {
        HierarchyService hierarchy = TestSupport.openUniversity(tmp).hierarchyService();
        FakePeriodRepository fresh = new FakePeriodRepository();
        PeriodService linked = new PeriodServiceImpl(fresh, hierarchy);

        AcademicPeriod created = linked.create(new CreatePeriodCommand("2026-2027", 1));

        assertEquals("univ-x", created.owningUnitId());
    }

    @Test
    void creationIsRefusedWhenTheInstitutionIsNotConfigured(@TempDir Path tmp)
    {
        HierarchyService hierarchy = InstitutionModule
                .openQuietly(tmp.resolve("missing.xml"))
                .hierarchyService();
        PeriodService unconfigured = new PeriodServiceImpl(repository, hierarchy);

        assertThrows(MissingInstitutionRootException.class,
                () -> unconfigured.create(new CreatePeriodCommand("2026-2027", 1)));
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void theSameTermInTheSameYearIsRejected()
    {
        service.create(new CreatePeriodCommand("2026-2027", 1));

        assertThrows(DuplicatePeriodException.class,
                () -> service.create(new CreatePeriodCommand("2026-2027", 1)));
    }

    @Test
    void theSameTermInAnotherAcademicYearIsAllowed()
    {
        service.create(new CreatePeriodCommand("2026-2027", 1));

        AcademicPeriod next = service.create(new CreatePeriodCommand("2027-2028", 1));

        assertEquals("2027-2028", next.academicYear());
        assertEquals(2, service.listAll().size());
    }

    private static Supplier<Optional<String>> rootUnit(String unitId)
    {
        return () -> Optional.of(unitId);
    }

    private static final class FakePeriodRepository implements PeriodRepository
    {
        private final Set<String> keys = new HashSet<>();
        private final List<AcademicPeriod> periods = new ArrayList<>();
        private long nextId = 1;

        @Override
        public AcademicPeriod create(CreatePeriodCommand command)
        {
            String key = command.academicYear() + "#" + command.term();
            if (!keys.add(key))
            {
                throw new DuplicatePeriodException("Cette période académique existe déjà");
            }
            AcademicPeriod period = new AcademicPeriod(nextId++, command.academicYear(),
                    command.term(), command.type(), command.periodCount(), command.label(),
                    command.owningUnitId());
            periods.add(period);
            return period;
        }

        @Override
        public Optional<AcademicPeriod> findById(long id)
        {
            return periods.stream().filter(period -> period.id() == id).findFirst();
        }

        @Override
        public List<AcademicPeriod> findAll()
        {
            return List.copyOf(periods);
        }
    }
}
