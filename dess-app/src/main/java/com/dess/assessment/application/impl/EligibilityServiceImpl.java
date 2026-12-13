package com.dess.assessment.application.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import com.dess.academic.application.CourseOfferingService;
import com.dess.academic.application.CoursePrerequisiteService;
import com.dess.academic.application.CoursePrerequisiteView;
import com.dess.academic.application.ProgramEnrollmentService;
import com.dess.academic.domain.EnrollmentStatus;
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
 * is active, the student exists as a student, the student has at
 * least one ACTIVE program enrollment, and the student is enrolled
 * in the course offering that delivers the assessment's course. The
 * offering rule is checked through the groups of the offering, so it
 * uses the same enrollment rows as the academic pages.</p>
 *
 * <p>When the assessment names a student group, only offerings that
 * include that group count. When it names no group, any offering of
 * the course counts.</p>
 */
@ApplicationScoped
@Transactional
public class EligibilityServiceImpl implements EligibilityService
{
    private final AssessmentRepository assessments;
    private final PeopleService peopleService;
    private final ProgramEnrollmentService enrollmentService;
    private final CourseOfferingService offerings;
    private final CoursePrerequisiteService prerequisites;

    @Inject
    public EligibilityServiceImpl(AssessmentRepository assessments, PeopleService peopleService,
                                  ProgramEnrollmentService enrollmentService,
                                  CourseOfferingService offerings,
                                  CoursePrerequisiteService prerequisites)
    {
        this.assessments = assessments;
        this.peopleService = peopleService;
        this.enrollmentService = enrollmentService;
        this.offerings = offerings;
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
            if (enrollmentService.listByStudent(studentPersonId).stream()
                    .noneMatch(enrollment -> enrollment.status() == EnrollmentStatus.ACTIVE))
            {
                reasons.add(EligibilityReason.NO_ACTIVE_PROGRAM_ENROLLMENT);
            }
            if (!offerings.isEnrolled(assessment.courseId(), assessment.studentGroupId(),
                    studentPersonId))
            {
                reasons.add(EligibilityReason.NO_OFFERING_ENROLLMENT);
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
