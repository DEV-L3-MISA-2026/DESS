package com.dess.academic.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dess.academic.domain.StudentGroup;
import com.dess.academic.exception.DuplicateStudentGroupException;
import com.dess.academic.exception.DuplicateStudentGroupNameException;
import com.dess.academic.infrastructure.StudentGroupRepository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Unit tests for the student group rules that do not need a database. */
class StudentGroupServiceTest
{
    private static final long PERIOD = 7L;

    private InMemoryStudentGroupRepository repository;
    private Set<String> units;
    private StudentGroupService service;

    @BeforeEach
    void setUp()
    {
        repository = new InMemoryStudentGroupRepository();
        units = Set.of("UNIT-SCI");
        service = new StudentGroupService(repository, null, null, units::contains);
    }

    @Test
    void createsGroupWithOwningUnit()
    {
        StudentGroup created = service.create(" ta ", " Terminale A ", "UNIT-SCI", PERIOD);

        assertEquals("TA", created.code());
        assertEquals("Terminale A", created.name());
        assertEquals("UNIT-SCI", created.owningUnitId());
        assertEquals(PERIOD, created.academicPeriodId());
        assertTrue(created.active());
        assertTrue(repository.findById(created.id()).isPresent());
    }

    @Test
    void rejectsUnknownOwningUnit()
    {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> service.create("TA", "Terminale A", "UNIT-UNKNOWN", PERIOD));

        assertTrue(failure.getMessage().contains("UNIT-UNKNOWN"));
        assertTrue(repository.findByPeriod(PERIOD).isEmpty());
    }

    @Test
    void rejectsDuplicateCodeInSamePeriod()
    {
        service.create("TA", "Terminale A", "UNIT-SCI", PERIOD);

        assertThrows(DuplicateStudentGroupException.class,
                () -> service.create(" ta ", "Autre groupe", "UNIT-SCI", PERIOD));
        assertEquals(1, repository.findByPeriod(PERIOD).size());
    }

    @Test
    void acceptsSameCodeInAnotherPeriod()
    {
        service.create("TA", "Terminale A", "UNIT-SCI", PERIOD);

        StudentGroup other = service.create("TA", "Terminale A 2027", "UNIT-SCI", PERIOD + 1);

        assertEquals(PERIOD + 1, other.academicPeriodId());
        assertEquals(1, repository.findByPeriod(PERIOD).size());
        assertEquals(1, repository.findByPeriod(PERIOD + 1).size());
    }

    @Test
    void rejectsDuplicateNameInSamePeriod()
    {
        service.create("TA", "Terminale A", "UNIT-SCI", PERIOD);

        assertThrows(DuplicateStudentGroupNameException.class,
                () -> service.create("TA-2", "Terminale A", "UNIT-SCI", PERIOD));
        assertEquals(1, repository.findByPeriod(PERIOD).size());
    }

    @Test
    void rejectsDuplicateNameIgnoringCaseAndSurroundingSpaces()
    {
        service.create("TA", "Terminale A", "UNIT-SCI", PERIOD);

        assertThrows(DuplicateStudentGroupNameException.class,
                () -> service.create("TA-2", "  terminale a  ", "UNIT-SCI", PERIOD));
        assertEquals(1, repository.findByPeriod(PERIOD).size());
    }

    @Test
    void acceptsSameNameInAnotherPeriod()
    {
        service.create("TA", "Terminale A", "UNIT-SCI", PERIOD);

        StudentGroup other = service.create("TA-2", "Terminale A", "UNIT-SCI", PERIOD + 1);

        assertEquals(PERIOD + 1, other.academicPeriodId());
        assertEquals(1, repository.findByPeriod(PERIOD).size());
        assertEquals(1, repository.findByPeriod(PERIOD + 1).size());
    }

    @Test
    void rejectsBlankCodeAndName()
    {
        assertThrows(IllegalArgumentException.class,
                () -> service.create("  ", "Terminale A", "UNIT-SCI", PERIOD));
        assertThrows(IllegalArgumentException.class,
                () -> service.create("TA", "  ", "UNIT-SCI", PERIOD));
        assertTrue(repository.findByPeriod(PERIOD).isEmpty());
    }

    private static final class InMemoryStudentGroupRepository extends StudentGroupRepository
    {
        private final Map<UUID, StudentGroup> values = new LinkedHashMap<>();

        @Override
        public StudentGroup save(StudentGroup group)
        {
            values.put(group.id(), group);
            return group;
        }

        @Override
        public Optional<StudentGroup> findById(UUID id)
        {
            return Optional.ofNullable(values.get(id));
        }

        @Override
        public boolean existsByCodeAndPeriod(String code, long periodId)
        {
            return values.values().stream()
                    .anyMatch(group -> group.code().equals(code)
                            && group.academicPeriodId() == periodId);
        }

        @Override
        public boolean existsByNameAndPeriod(String name, long periodId)
        {
            return values.values().stream()
                    .anyMatch(group -> group.name().trim().equalsIgnoreCase(name.trim())
                            && group.academicPeriodId() == periodId);
        }

        @Override
        public List<StudentGroup> findByPeriod(long periodId)
        {
            return values.values().stream()
                    .filter(group -> group.academicPeriodId() == periodId)
                    .toList();
        }
    }
}
