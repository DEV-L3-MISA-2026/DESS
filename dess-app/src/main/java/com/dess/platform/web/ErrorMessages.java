package com.dess.platform.web;

import com.dess.scheduling.application.RoomCapacityExceededException;
import com.dess.academic.exception.AcademicException;
import com.dess.academic.exception.AlreadyLeftEnrollmentException;
import com.dess.academic.exception.CourseNotFoundException;
import com.dess.academic.exception.CourseOfferingNotFoundException;
import com.dess.academic.exception.DuplicateEnrollmentException;
import com.dess.academic.exception.DuplicateProgramVersionModuleException;
import com.dess.academic.exception.DuplicateStudentGroupException;
import com.dess.academic.exception.GroupNotLeafException;
import com.dess.academic.exception.GroupUnitNotLastEntityException;
import com.dess.academic.exception.InvalidParentGroupException;
import com.dess.academic.exception.OfferingAlreadyHasTeacherException;
import com.dess.academic.exception.DuplicateCourseOfferingException;
import com.dess.academic.exception.DuplicateTeachingAssignmentException;
import com.dess.academic.exception.EnrollmentConflictException;
import com.dess.academic.exception.InvalidEnrollmentException;
import com.dess.academic.exception.InvalidProgramVersionCreditsException;
import com.dess.academic.exception.ProgramVersionModuleNotFoundException;
import com.dess.academic.exception.ProgramVersionNotFoundException;
import com.dess.academic.exception.TeachingAssignmentNotFoundException;
import com.dess.academic.exception.TeachingSessionConflictException;
import com.dess.academic.exception.TeachingSessionNotFoundException;
import com.dess.assessment.domain.ExamSessionConflictException;
import com.dess.assessment.exception.AssessmentNotFoundException;
import com.dess.assessment.exception.DuplicateResultException;
import com.dess.assessment.exception.IneligibleCandidateException;
import com.dess.assessment.exception.InvalidAssessmentException;
import com.dess.assessment.exception.InvalidResultException;
import com.dess.assessment.exception.ResultNotFoundException;
import com.dess.assessment.exception.RetakeOfRetakeException;
import com.dess.assessment.exception.RetakeWithoutNormalSessionException;
import com.dess.institution.exception.InstitutionException;
import com.dess.institution.exception.NotInitializedException;
import com.dess.institution.exception.NotFoundException;
import com.dess.institution.exception.ValidationException;
import com.dess.people.exception.DuplicateEmailException;
import com.dess.people.exception.DuplicateRegistrationNumberException;
import com.dess.people.exception.PeopleException;
import com.dess.people.exception.PersonNotFoundException;
import com.dess.shared.i18n.Messages;

import java.util.List;
import java.util.Map;

/**
 * Turns a failure into one localized sentence for the page.
 *
 * <p>Domain exceptions carry a message for logs, not for the interface: several
 * of them are written in French or contain database identifiers. Pages call
 * this class instead of {@code getMessage()} so the same failure reads the
 * same way in French and in English, and an unexpected detail never reaches
 * the user. The original exception stays available to the caller for logging.</p>
 */
public final class ErrorMessages
{
    /**
     * Most specific type first: the first match wins.
     */
    private static final List<Map.Entry<Class<? extends Throwable>, String>> KEYS = List.of(
            Map.entry(DuplicateEmailException.class, "error.duplicateEmail"),
            Map.entry(DuplicateRegistrationNumberException.class, "error.duplicateRegistration"),
            Map.entry(PersonNotFoundException.class, "error.personNotFound"),
            Map.entry(PeopleException.class, "error.people"),
            Map.entry(AssessmentNotFoundException.class, "error.assessmentNotFound"),
            Map.entry(RetakeWithoutNormalSessionException.class, "error.retakeWithoutSession"),
            Map.entry(RetakeOfRetakeException.class, "error.retakeOfRetake"),
            Map.entry(InvalidAssessmentException.class, "error.invalidAssessment"),
            Map.entry(ExamSessionConflictException.class, "error.examSessionConflict"),
            Map.entry(InvalidResultException.class, "error.invalidResult"),
            Map.entry(DuplicateResultException.class, "error.duplicateResult"),
            Map.entry(ResultNotFoundException.class, "error.resultNotFound"),
            Map.entry(IneligibleCandidateException.class, "error.ineligible"),
            Map.entry(TeachingSessionConflictException.class, "error.teachingSessionConflict"),
            Map.entry(TeachingSessionNotFoundException.class, "error.teachingSessionNotFound"),
            Map.entry(CourseOfferingNotFoundException.class, "error.offeringNotFound"),
            Map.entry(DuplicateStudentGroupException.class, "error.duplicateGroup"),
            Map.entry(GroupUnitNotLastEntityException.class, "error.groupUnitNotLastEntity"),
            Map.entry(InvalidParentGroupException.class, "error.parentGroup"),
            Map.entry(OfferingAlreadyHasTeacherException.class,
                    "error.offeringAlreadyHasTeacher"),
            Map.entry(DuplicateCourseOfferingException.class,
                    "error.duplicateCourseOffering"),
            Map.entry(DuplicateTeachingAssignmentException.class,
                    "error.duplicateTeachingAssignment"),
            Map.entry(TeachingAssignmentNotFoundException.class,
                    "error.teachingAssignmentNotFound"),
            Map.entry(GroupNotLeafException.class, "error.groupNotLeaf"),
            Map.entry(InvalidEnrollmentException.class, "error.invalidEnrollment"),
            Map.entry(DuplicateEnrollmentException.class, "error.duplicateEnrollment"),
            Map.entry(EnrollmentConflictException.class, "error.enrollmentConflict"),
            Map.entry(AlreadyLeftEnrollmentException.class, "error.alreadyLeft"),
            Map.entry(CourseNotFoundException.class, "error.courseNotFound"),
            Map.entry(ProgramVersionNotFoundException.class, "error.programVersionNotFound"),
            Map.entry(InvalidProgramVersionCreditsException.class, "error.programVersionCredits"),
            Map.entry(DuplicateProgramVersionModuleException.class, "error.duplicateModule"),
            Map.entry(ProgramVersionModuleNotFoundException.class, "error.moduleNotFound"),
            Map.entry(AcademicException.class, "error.academic"),
            Map.entry(NotInitializedException.class, "error.notInitialized"),
            Map.entry(ValidationException.class, "error.institutionInvalid"),
            Map.entry(NotFoundException.class, "error.institutionNotFound"),
            Map.entry(InstitutionException.class, "error.institution"),
            Map.entry(IllegalArgumentException.class, "error.invalidInput"));

    private ErrorMessages()
    {
    }

    /**
     * @param failure failure caught by a page, may be {@code null}
     * @return a localized sentence that is safe to show
     */
    public static String of(Throwable failure)
    {
        if (failure instanceof RoomCapacityExceededException tooSmall)
        {
            return Messages.get("error.roomTooSmall", tooSmall.roomCode(),
                    tooSmall.capacity(), tooSmall.required());
        }
        if (failure != null)
        {
            for (Map.Entry<Class<? extends Throwable>, String> entry : KEYS)
            {
                if (entry.getKey().isInstance(failure))
                {
                    return Messages.get(entry.getValue());
                }
            }
        }

        return Messages.get("error.generic");
    }
}
