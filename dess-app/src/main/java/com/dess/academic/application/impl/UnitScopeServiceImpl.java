package com.dess.academic.application.impl;

import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.application.UnitScopeService;
import com.dess.academic.domain.GroupEnrollment;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.exception.OutsideUnitScopeException;
import com.dess.institution.application.HierarchyService;
import com.dess.people.application.CreateStudentCommand;
import com.dess.people.application.PeopleService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Unit scope checks (task PPL-4) on top of the group tree (GRP-3) and the institution tree.
 */
@ApplicationScoped
@Transactional
public class UnitScopeServiceImpl implements UnitScopeService
{
    private StudentGroupService groups;
    private GroupEnrollmentService enrollments;
    private PeopleService people;
    private HierarchyService hierarchy;

    /** Required by CDI for the proxy. */
    protected UnitScopeServiceImpl()
    {
    }

    /**
     * @param groups      student groups
     * @param enrollments group enrollments
     * @param people      creates the student
     * @param hierarchy   institution tree
     */
    @Inject
    public UnitScopeServiceImpl(StudentGroupService groups, GroupEnrollmentService enrollments,
                                PeopleService people, HierarchyService hierarchy)
    {
        this.groups = groups;
        this.enrollments = enrollments;
        this.people = people;
        this.hierarchy = hierarchy;
    }

    @Override
    public boolean unitInScope(String unitId, String scopeUnitId)
    {
        if (scopeUnitId == null)
        {
            return true;
        }
        if (unitId == null)
        {
            return false;
        }
        try
        {
            // A unit removed from the configuration is outside every scope: refuse, never allow.
            if (hierarchy.getById(unitId).isEmpty() || hierarchy.getById(scopeUnitId).isEmpty())
            {
                return false;
            }
            return unitId.equals(scopeUnitId) || hierarchy.isDescendantOf(unitId, scopeUnitId);
        }
        catch (RuntimeException exception)
        {
            return false;
        }
    }

    @Override
    public boolean groupInScope(UUID groupId, String scopeUnitId)
    {
        return groups.findById(groupId)
                .map(group -> unitInScope(group.owningUnitId(), scopeUnitId))
                .orElse(false);
    }

    @Override
    public List<StudentGroup> classesInScope(String scopeUnitId)
    {
        List<StudentGroup> all = groups.listAll();
        Set<UUID> parents = all.stream().map(StudentGroup::parentId).filter(Objects::nonNull)
                .collect(Collectors.toSet());
        return all.stream()
                .filter(StudentGroup::active)
                .filter(group -> !parents.contains(group.id()))
                .filter(group -> unitInScope(group.owningUnitId(), scopeUnitId))
                .toList();
    }

    @Override
    public Set<Long> studentsInScope(String scopeUnitId)
    {
        Objects.requireNonNull(scopeUnitId, "scopeUnitId");
        Set<Long> students = new HashSet<>();
        for (StudentGroup group : groups.listAll())
        {
            if (unitInScope(group.owningUnitId(), scopeUnitId))
            {
                enrollments.listByGroupAndPeriod(group.id(), group.academicPeriodId())
                        .forEach(enrollment -> students.add(enrollment.studentId()));
            }
        }
        return students;
    }

    @Override
    public boolean studentInScope(long studentId, String scopeUnitId)
    {
        if (scopeUnitId == null)
        {
            return true;
        }
        return enrollments.listByStudent(studentId).stream()
                .map(GroupEnrollment::groupId)
                .anyMatch(groupId -> groupInScope(groupId, scopeUnitId));
    }

    @Override
    public long createStudentInGroup(CreateStudentCommand command, UUID groupId,
                                     String scopeUnitId)
    {
        StudentGroup group = groupId == null ? null : groups.findById(groupId).orElse(null);
        if (group == null || !unitInScope(group.owningUnitId(), scopeUnitId))
        {
            throw new OutsideUnitScopeException("groupe " + groupId);
        }
        // Both calls join this transaction: a refused enrollment removes the new student too.
        long studentId = people.createStudent(command).personId();
        enrollments.enroll(studentId, group.id(), group.academicPeriodId());
        return studentId;
    }
}
