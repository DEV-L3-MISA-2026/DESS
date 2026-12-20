package com.dess.assessment.application;

import java.util.List;
import java.util.UUID;

import com.dess.assessment.domain.Assessment;
import com.dess.institution.domain.OrganizationalUnit;

/**
 * @brief Hierarchy attachment of an assessment.
 *
 * <p>An assessment is never a free-floating definition. Its course must be
 * delivered by at least one course offering, the offering must name a class
 * group, and that group must belong to a real last unit of the institution
 * tree. When the assessment names a group, only an offering containing that
 * exact group counts.</p>
 */
public interface AssessmentHierarchyService
{
    /** One valid attachment path, from the institution root to the class group. */
    record Path(UUID offeringId, UUID groupId, String groupCode, String groupName,
                List<OrganizationalUnit> units)
    {
        public Path
        {
            units = units == null ? List.of() : List.copyOf(units);
        }

        /** Display path, for example University / Faculty / Mention / Programme. */
        public String label()
        {
            StringBuilder label = new StringBuilder();
            for (OrganizationalUnit unit : units)
            {
                if (!label.isEmpty())
                {
                    label.append(" / ");
                }
                label.append(unit.name());
            }
            if (groupCode != null && !groupCode.isBlank())
            {
                if (!label.isEmpty())
                {
                    label.append(" / ");
                }
                label.append(groupCode);
                if (groupName != null && !groupName.isBlank())
                {
                    label.append(" - ").append(groupName);
                }
            }
            return label.toString();
        }

        /** Last institution unit of this path, or null when incomplete. */
        public String leafUnitId()
        {
            return units.isEmpty() ? null : units.get(units.size() - 1).id();
        }
    }

    /** Valid paths for a course, restricted to one group when groupId is not null. */
    List<Path> pathsForCourse(UUID courseId, UUID studentGroupId);

    /** Valid paths for an existing assessment. */
    default List<Path> pathsForAssessment(Assessment assessment)
    {
        return assessment == null ? List.of()
                : pathsForCourse(assessment.courseId(), assessment.studentGroupId());
    }

    /** True when the course has at least one valid hierarchy path. */
    default boolean isCourseLinked(UUID courseId, UUID studentGroupId)
    {
        return !pathsForCourse(courseId, studentGroupId).isEmpty();
    }

    /**
     * @return valid paths, never empty
     * @throws com.dess.assessment.exception.InvalidAssessmentException when no
     *         offering, group or institution unit attaches the course
     */
    List<Path> requireLinked(UUID courseId, UUID studentGroupId);
}
