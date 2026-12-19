package com.dess.academic.application.impl;

import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.domain.GroupEnrollment;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.exception.OutsideUnitScopeException;
import com.dess.institution.application.HierarchyService;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.people.application.CreateStudentCommand;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.StudentProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Task PPL-4: an account limited to a unit sees and creates only the students of the classes
 * of that unit and of the units below it.
 *
 * <p>Institution: university > faculty of sciences > computer science department, and
 * university > faculty of letters.</p>
 */
class UnitScopeServiceImplTest
{
    private static final long PERIOD = 3L;
    private static final Map<String, String> PARENTS = Map.of(
            "fac-sci", "univ", "dept-info", "fac-sci", "fac-let", "univ");

    private final StudentGroup infoL1 = new StudentGroup("L1", "Info L1", "dept-info", PERIOD);
    private final StudentGroup sciTrunk = new StudentGroup("S", "Sciences", "fac-sci", PERIOD);
    private final StudentGroup sciA = new StudentGroup("SA", "Sciences A", "fac-sci", PERIOD,
            sciTrunk.id());
    private final StudentGroup letters = new StudentGroup("LET", "Lettres", "fac-let", PERIOD);

    private List<GroupEnrollment> enrollments;
    private List<String> createdRegistrations;
    private UnitScopeServiceImpl service;

    @BeforeEach
    void setUp()
    {
        enrollments = new ArrayList<>();
        createdRegistrations = new ArrayList<>();
        List<StudentGroup> groups = List.of(infoL1, sciTrunk, sciA, letters);
        enrollments.add(GroupEnrollment.create(10L, infoL1.id(), PERIOD));
        enrollments.add(GroupEnrollment.create(20L, letters.id(), PERIOD));

        StudentGroupService groupService = new StudentGroupService()
        {
            @Override
            public Optional<StudentGroup> findById(UUID id)
            {
                return groups.stream().filter(group -> group.id().equals(id)).findFirst();
            }

            @Override
            public List<StudentGroup> listAll()
            {
                return groups;
            }
        };
        service = new UnitScopeServiceImpl(groupService, enrollmentService(groups), people(),
                hierarchy());
    }

    @Test
    void aUnitCoversItselfAndTheUnitsBelowIt()
    {
        assertTrue(service.unitInScope("fac-sci", "fac-sci"));
        assertTrue(service.unitInScope("dept-info", "fac-sci"));
        assertFalse(service.unitInScope("fac-let", "fac-sci"));
        assertFalse(service.unitInScope("univ", "fac-sci"), "a parent unit is outside");
        assertFalse(service.unitInScope("removed-unit", "fac-sci"));
        assertFalse(service.unitInScope("dept-info", "removed-unit"));
        assertTrue(service.unitInScope("fac-let", null), "no limit means everything");
    }

    @Test
    void onlyTheStudentsAndClassesOfTheUnitAreInScope()
    {
        assertEquals(Set.of(10L), service.studentsInScope("fac-sci"));
        assertTrue(service.studentInScope(10L, "fac-sci"));
        assertFalse(service.studentInScope(20L, "fac-sci"));
        assertTrue(service.studentInScope(20L, null));
        assertEquals(List.of(infoL1, sciA), service.classesInScope("fac-sci"),
                "the parent group Sciences is not a class");
        assertFalse(service.groupInScope(letters.id(), "fac-sci"));
    }

    @Test
    void aStudentIsCreatedStraightIntoAClassOfTheUnit()
    {
        long id = service.createStudentInGroup(command("SCI-0001"), sciA.id(), "fac-sci");

        assertEquals(List.of("SCI-0001"), createdRegistrations);
        assertTrue(service.studentInScope(id, "fac-sci"), "the new student is in the unit");
    }

    @Test
    void creatingInAClassOutsideTheUnitIsRefusedBeforeAnythingIsCreated()
    {
        assertThrows(OutsideUnitScopeException.class,
                () -> service.createStudentInGroup(command("LET-0001"), letters.id(), "fac-sci"));
        assertThrows(OutsideUnitScopeException.class,
                () -> service.createStudentInGroup(command("X-0001"), UUID.randomUUID(), "fac-sci"));

        assertTrue(createdRegistrations.isEmpty());
    }

    private static CreateStudentCommand command(String registration)
    {
        return new CreateStudentCommand(registration.toLowerCase() + "@example.org", "Rakoto",
                "Hery", registration);
    }

    private GroupEnrollmentService enrollmentService(List<StudentGroup> groups)
    {
        return (GroupEnrollmentService) Proxy.newProxyInstance(
                GroupEnrollmentService.class.getClassLoader(),
                new Class<?>[]{GroupEnrollmentService.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "listByGroupAndPeriod" -> enrollments.stream()
                            .filter(enrollment -> enrollment.groupId().equals(args[0]))
                            .toList();
                    case "listByStudent" -> enrollments.stream()
                            .filter(enrollment -> enrollment.studentId() == (long) args[0])
                            .toList();
                    case "enroll" ->
                    {
                        GroupEnrollment created = GroupEnrollment.create((long) args[0],
                                (UUID) args[1], (long) args[2]);
                        enrollments.add(created);
                        yield created;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private PeopleService people()
    {
        return (PeopleService) Proxy.newProxyInstance(PeopleService.class.getClassLoader(),
                new Class<?>[]{PeopleService.class},
                (proxy, method, args) ->
                {
                    if ("createStudent".equals(method.getName()))
                    {
                        CreateStudentCommand command = (CreateStudentCommand) args[0];
                        createdRegistrations.add(command.registrationNumber());
                        return new StudentProfile(100L + createdRegistrations.size(),
                                command.registrationNumber());
                    }
                    throw new UnsupportedOperationException(method.getName());
                });
    }

    private static HierarchyService hierarchy()
    {
        Set<String> units = Set.of("univ", "fac-sci", "dept-info", "fac-let");
        return (HierarchyService) Proxy.newProxyInstance(HierarchyService.class.getClassLoader(),
                new Class<?>[]{HierarchyService.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getById" -> units.contains((String) args[0])
                            ? Optional.of(new OrganizationalUnit((String) args[0],
                            ((String) args[0]).toUpperCase(), (String) args[0], null, "unit",
                            PARENTS.get(args[0]), Map.of()))
                            : Optional.empty();
                    case "isDescendantOf" ->
                    {
                        String parent = PARENTS.get(args[0]);
                        while (parent != null && !parent.equals(args[1]))
                        {
                            parent = PARENTS.get(parent);
                        }
                        yield parent != null;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }
}
