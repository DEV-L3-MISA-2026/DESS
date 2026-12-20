package com.dess.assessment.application.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import com.dess.academic.application.CoursePrerequisiteService;
import com.dess.academic.application.CoursePrerequisiteView;
import com.dess.academic.application.GroupEnrollmentService;
import com.dess.assessment.application.EligibilityReason;
import com.dess.assessment.application.EligibilityService;
import com.dess.assessment.application.spi.AssessmentRepository;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.exception.AssessmentNotFoundException;
import com.dess.people.application.PeopleService;

/**
 * @brief Application rules of the candidate eligibility check.
 *
 * <p>A student may sit an assessment when the assessment exists and
 * is active, the student exists as a student, and the student is a
 * current member of the class group assigned to the assessment.
 * Being in the assigned group is enough: no separate active program
 * enrollment and no course offering enrollment are required. An
 * assessment without an assigned group has no candidate until a
 * group is assigned.</p>
 */
@ApplicationScoped
@Transactional
public class EligibilityServiceImpl implements EligibilityService
{
    private final AssessmentRepository assessments;
    private final PeopleService peopleService;
    private final GroupEnrollmentService groupEnrollments;
    private final CoursePrerequisiteService prerequisites;

    @Inject
    public EligibilityServiceImpl(AssessmentRepository assessments, PeopleService peopleService,
                                  GroupEnrollmentService groupEnrollments,
                                  CoursePrerequisiteService prerequisites)
    {
        this.assessments = assessments;
        this.peopleService = peopleService;
        this.groupEnrollments = groupEnrollments;
        this.prerequisites = prerequisites;
    }

    @Override
    public Eligibility check(UUID assessmentId, long studentPersonId)
    {
        if (assessmentId == null)
        {
            throw new IllegalArgumentException("assessmentId is required");
        }
        Assessment assessment = assessments.findById(assessmentId)
                .orElseThrow(() -> new AssessmentNotFoundException(
                        "assessment not found: " + assessmentId));
        List<EligibilityReason> reasons = new ArrayList<>();
        if (!assessment.active())
        {
            reasons.add(EligibilityReason.ASSESSMENT_INACTIVE);
        }
        if (!peopleService.studentExists(studentPersonId))
        {
            reasons.add(EligibilityReason.STUDENT_NOT_FOUND);
        }
        else
        {
            if (assessment.studentGroupId() == null)
            {
                reasons.add(EligibilityReason.NO_GROUP_ASSIGNED);
            }
            else if (groupEnrollments.listByStudent(studentPersonId).stream()
                    .noneMatch(enrollment -> assessment.studentGroupId()
                            .equals(enrollment.groupId())))
            {
                reasons.add(EligibilityReason.NOT_IN_ASSIGNED_GROUP);
            }
        }
        return new Eligibility(reasons.isEmpty(), List.copyOf(reasons));
    }

    @Override
    public List<Long> eligibleStudents(UUID assessmentId, List<Long> studentPersonIds)
    {
        if (studentPersonIds == null)
        {
            throw new IllegalArgumentException("studentPersonIds are required");
        }
        return studentPersonIds.stream()
                .filter(studentPersonId -> check(assessmentId, studentPersonId).eligible())
                .toList();
    }

    @Override
    public List<CoursePrerequisiteView> prerequisitesOf(UUID assessmentId)
    {
        if (assessmentId == null)
        {
            throw new IllegalArgumentException("assessmentId is required");
        }
        Assessment assessment = assessments.findById(assessmentId)
                .orElseThrow(() -> new AssessmentNotFoundException(
                        "assessment not found: " + assessmentId));
        return prerequisites.listForCourse(assessment.courseId());
    }
}
