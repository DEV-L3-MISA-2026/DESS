package com.dess.assessment.application.impl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import com.dess.academic.application.CourseOfferingService;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.application.CourseOfferingView;
import com.dess.academic.application.StudentGroupView;
import com.dess.assessment.application.AssessmentHierarchyService;
import com.dess.assessment.exception.InvalidAssessmentException;
import com.dess.institution.application.HierarchyService;
import com.dess.institution.domain.OrganizationalUnit;

/** @brief Reads course offerings, class groups and the institution tree. */
@ApplicationScoped
@Transactional
public class AssessmentHierarchyServiceImpl implements AssessmentHierarchyService
{
    private final CourseOfferingService offerings;
    private final StudentGroupService groups;
    private final HierarchyService hierarchy;

    @Inject
    public AssessmentHierarchyServiceImpl(CourseOfferingService offerings,
                                          StudentGroupService groups,
                                          HierarchyService hierarchy)
    {
        this.offerings = offerings;
        this.groups = groups;
        this.hierarchy = hierarchy;
    }

    @Override
    public List<Path> pathsForCourse(UUID courseId, UUID studentGroupId)
    {
        if (courseId == null || offerings == null || groups == null || hierarchy == null)
        {
            return List.of();
        }
        Map<String, Path> found = new LinkedHashMap<>();
        List<CourseOfferingView> courseOfferings;
        try
        {
            courseOfferings = offerings.findViewsByCourse(courseId);
        }
        catch (RuntimeException failure)
        {
            return List.of();
        }
        for (CourseOfferingView offering : courseOfferings)
        {
            if (offering == null || offering.groupIds() == null
                    || offering.groupIds().isEmpty())
            {
                continue;
            }
            for (UUID groupId : offering.groupIds())
            {
                if (studentGroupId != null && !studentGroupId.equals(groupId))
                {
                    continue;
                }
                StudentGroupView group = groups.findViewById(groupId).orElse(null);
                if (group == null || !group.active()
                        || group.owningUnitId() == null
                        || group.owningUnitId().isBlank())
                {
                    continue;
                }
                List<OrganizationalUnit> units = validUnitPath(group.owningUnitId());
                if (units.isEmpty())
                {
                    continue;
                }
                Path path = new Path(offering.id(), group.id(), group.code(),
                        group.name(), units);
                found.putIfAbsent(path.offeringId() + "|" + path.groupId() + "|" + path.label(), path);
            }
        }
        return List.copyOf(found.values());
    }

    @Override
    public List<Path> requireLinked(UUID courseId, UUID studentGroupId)
    {
        List<Path> paths = pathsForCourse(courseId, studentGroupId);
        if (paths.isEmpty())
        {
            throw new InvalidAssessmentException(
                    "assessment hierarchy link required: course " + courseId
                            + (studentGroupId == null ? ""
                                    : " group " + studentGroupId)
                            + " has no course offering attached to a real "
                            + "institution unit");
        }
        return paths;
    }

    private List<OrganizationalUnit> validUnitPath(String unitId)
    {
        try
        {
            if (hierarchy.getById(unitId).isEmpty()
                    || !hierarchy.isLastEntity(unitId))
            {
                return List.of();
            }
            List<OrganizationalUnit> path = hierarchy.getPath(unitId);
            if (path == null || path.isEmpty()
                    || path.stream().anyMatch(unit -> unit == null
                            || unit.name() == null || unit.name().isBlank()))
            {
                return List.of();
            }
            return List.copyOf(path);
        }
        catch (RuntimeException failure)
        {
            return List.of();
        }
    }
}
