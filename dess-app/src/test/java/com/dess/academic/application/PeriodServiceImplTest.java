package com.dess.academic.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.dess.academic.application.impl.PeriodServiceImpl;
import com.dess.academic.application.spi.PeriodRepository;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.exception.DuplicatePeriodException;

/**
 * Locks the period overlap rule: a period is one term slot, so the same
 * academic year and term cannot be created twice, while consecutive terms
 * touch and are allowed.
 */
class PeriodServiceImplTest
{
    private final FakePeriodRepository repository = new FakePeriodRepository();
    private final PeriodService service = new PeriodServiceImpl(repository);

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
                    command.term());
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
