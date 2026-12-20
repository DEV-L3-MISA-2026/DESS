package com.dess.platform.web;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.PeriodType;
import com.dess.academic.domain.TeachingUnit;
import com.dess.assessment.application.AssessmentHierarchyService;
import com.dess.assessment.domain.Assessment;
import com.dess.shared.i18n.Messages;

/**
 * Compact list filters shared by exams, sessions, requests and results:
 * hierarchy unit, level, semester or trimester, UE and ECUE.
 *
 * <p>The period word follows the institution periods: semester at
 * university, trimester at lycee and college, generic period when both
 * kinds coexist. Nothing forces semester outside university.</p>
 */
final class ExamListFilters
{
    private ExamListFilters()
    {
    }

    static String periodLabel(List<AcademicPeriod> periods)
    {
        boolean semester = periods != null && periods.stream()
                .anyMatch(period -> period.type() == PeriodType.SEMESTER);
        boolean trimester = periods != null && periods.stream()
                .anyMatch(period -> period.type() == PeriodType.TRIMESTER);
        if (trimester && !semester)
        {
            return Messages.get("filters.periodTrimester");
        }
        if (semester && !trimester)
        {
            return Messages.get("filters.period");
        }
        return Messages.get("filters.periodGeneric");
    }

    static boolean matches(Assessment assessment, Course course,
                           Map<UUID, TeachingUnit> teachingUnits,
                           List<AssessmentHierarchyService.Path> paths,
                           String level, String semester, String teachingUnitId,
                           String unitId)
    {
        if (level != null && !level.isBlank())
        {
            boolean found = paths != null && paths.stream()
                    .flatMap(path -> path.units().stream())
                    .anyMatch(unit -> "NIVEAU".equals(unit.typeCode())
                            && (level.equalsIgnoreCase(unit.name())
                                    || unit.code().endsWith("_" + level)));
            if (!found)
            {
                return false;
            }
        }
        if (unitId != null && !unitId.isBlank())
        {
            boolean found = paths != null && paths.stream()
                    .flatMap(path -> path.units().stream())
                    .anyMatch(unit -> unit.id().equals(unitId));
            if (!found)
            {
                return false;
            }
        }
        TeachingUnit unit = course == null || course.teachingUnitId() == null
                || teachingUnits == null ? null
                        : teachingUnits.get(course.teachingUnitId());
        if (teachingUnitId != null && !teachingUnitId.isBlank())
        {
            if (unit == null
                    || !unit.id().toString().equals(teachingUnitId))
            {
                return false;
            }
        }
        if (semester != null && !semester.isBlank())
        {
            if (unit == null || unit.semester() == null
                    || !semester.equals(String.valueOf(unit.semester())))
            {
                return false;
            }
        }
        return true;
    }
}
