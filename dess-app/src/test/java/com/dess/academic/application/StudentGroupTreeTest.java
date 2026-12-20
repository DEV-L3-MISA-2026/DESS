package com.dess.academic.application;

import com.dess.academic.application.spi.GroupEnrollmentRepository;
import com.dess.academic.domain.GroupEnrollment;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.exception.GroupUnitNotLastEntityException;
import com.dess.academic.exception.InvalidParentGroupException;
import com.dess.academic.infrastructure.StudentGroupRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Group tree rules of decision DEC-3 (task GRP-3): a group attaches to a last entity of the
 * institution, and may sit under a parent group of the same period.
 */
class StudentGroupTreeTest
{
    private static final long PERIOD = 7L;
    private static final String LEAF_UNIT = "dev-l3";
    private static final String PARENT_UNIT = "faculte-sciences";

    private InMemoryGroups repository;
    private List<GroupEnrollment> enrollments;
    private StudentGroupService service;

    @BeforeEach
    void setUp()
    {
        repository = new InMemoryGroups();
        enrollments = new ArrayList<>();
        Set<String> units = Set.of(LEAF_UNIT, PARENT_UNIT);
        service = new StudentGroupService(repository, null, null, units::contains,
                LEAF_UNIT::equals, enrollmentRepository());
    }

    @Test
    void createsA2ThenA21UnderA2OnALastEntity()
    {
        StudentGroup a = service.create("A", "A", LEAF_UNIT, PERIOD);
        StudentGroup a2 = service.create("A2", "A2", LEAF_UNIT, PERIOD, a.id());
        StudentGroup a21 = service.create("A21", "A21", LEAF_UNIT, PERIOD, a2.id());

        assertNull(a.parentId());
        assertEquals(a.id(), a2.parentId());
        assertEquals(a2.id(), repository.findById(a21.id()).orElseThrow().parentId());
        assertFalse(service.isLeaf(a.id()));
        assertFalse(service.isLeaf(a2.id()));
        assertTrue(service.isLeaf(a21.id()));
    }

    @Test
    void refusesAUnitThatHasChildUnits()
    {
        GroupUnitNotLastEntityException failure = assertThrows(GroupUnitNotLastEntityException.class,
                () -> service.create("A", "A", PARENT_UNIT, PERIOD));

        assertEquals(PARENT_UNIT, failure.getUnitId());
        assertTrue(repository.findByPeriod(PERIOD).isEmpty());
    }

    @Test
    void refusesAnUnknownParent()
    {
        InvalidParentGroupException failure = assertThrows(InvalidParentGroupException.class,
                () -> service.create("A2", "A2", LEAF_UNIT, PERIOD, UUID.randomUUID()));

        assertEquals(InvalidParentGroupException.Reason.NOT_FOUND, failure.getReason());
        assertTrue(repository.findByPeriod(PERIOD).isEmpty());
    }

    @Test
    void refusesAParentFromAnotherPeriod()
    {
        StudentGroup a = service.create("A", "A", LEAF_UNIT, PERIOD + 1);

        InvalidParentGroupException failure = assertThrows(InvalidParentGroupException.class,
                () -> service.create("A2", "A2", LEAF_UNIT, PERIOD, a.id()));

        assertEquals(InvalidParentGroupException.Reason.OTHER_PERIOD, failure.getReason());
        assertTrue(repository.findByPeriod(PERIOD).isEmpty());
    }

    @Test
    void refusesAParentThatIsAlreadyAClass()
    {
        StudentGroup a = service.create("A", "A", LEAF_UNIT, PERIOD);
        enrollments.add(GroupEnrollment.create(42L, a.id(), PERIOD));

        InvalidParentGroupException failure = assertThrows(InvalidParentGroupException.class,
                () -> service.create("A2", "A2", LEAF_UNIT, PERIOD, a.id()));

        assertEquals(InvalidParentGroupException.Reason.HAS_MEMBERS, failure.getReason());
        assertTrue(service.isLeaf(a.id()));
    }

    @Test
    void aGroupCannotBeItsOwnParent()
    {
        UUID id = UUID.randomUUID();

        assertThrows(IllegalArgumentException.class, () -> new StudentGroup(id, "A", "A",
                LEAF_UNIT, PERIOD, true, Instant.now(), id));
    }

    @Test
    void renamingOrDeactivatingKeepsTheParent()
    {
        UUID parent = UUID.randomUUID();
        StudentGroup child = new StudentGroup("A2", "A2", LEAF_UNIT, PERIOD, parent);

        assertEquals(parent, child.renamed("A2 bis").parentId());
        assertEquals(parent, child.deactivated().parentId());
    }

    private GroupEnrollmentRepository enrollmentRepository()
    {
        return (GroupEnrollmentRepository) Proxy.newProxyInstance(
                GroupEnrollmentRepository.class.getClassLoader(),
                new Class<?>[]{GroupEnrollmentRepository.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "findByGroupAndPeriod" -> enrollments.stream()
                            .filter(item -> item.groupId().equals(args[0])
                                    && item.academicPeriodId() == (Long) args[1])
                            .toList();
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    /** Group repository kept in memory, with the parent lookup of the real one. */
    private static final class InMemoryGroups extends StudentGroupRepository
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
                    .anyMatch(group -> group.code().equals(code) && group.academicPeriodId() == periodId);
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

        @Override
        public boolean hasChildren(UUID id)
        {
            return values.values().stream().anyMatch(group -> id.equals(group.parentId()));
        }
    }
}
