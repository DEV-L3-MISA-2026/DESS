package com.dess.platform.web;

import com.dess.assessment.exception.ExamSessionOutsidePeriodException;
import com.dess.scheduling.application.RoomCapacityExceededException;
import com.dess.academic.exception.AcademicException;
import com.dess.academic.exception.AlreadyLeftEnrollmentException;
import com.dess.academic.exception.CourseNotFoundException;
import com.dess.academic.exception.CourseOfferingNotFoundException;
import com.dess.academic.exception.DuplicateEnrollmentException;
import com.dess.academic.exception.DuplicateProgramVersionModuleException;
import com.dess.academic.exception.DuplicateStudentGroupException;
import com.dess.academic.exception.DuplicateStudentGroupNameException;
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
import com.dess.assessment.exception.DuplicateRetakeException;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
            Map.entry(DuplicateRetakeException.class, "error.duplicateRetake"),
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
            Map.entry(DuplicateStudentGroupNameException.class, "error.duplicateGroupName"),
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
        if (failure instanceof ExamSessionOutsidePeriodException outside)
        {
            return Messages.get("error.examSessionOutsidePeriod", outside.periodLabel(),
                    outside.startsAt(), outside.endsAt());
        }
        if (failure instanceof RoomCapacityExceededException tooSmall)
        {
            if (tooSmall.alreadyUsed() > 0)
            {
                return Messages.get("error.capacityDetail", tooSmall.roomCode(),
                        tooSmall.capacity(), tooSmall.alreadyUsed(), tooSmall.required());
            }
            return Messages.get("error.roomTooSmall", tooSmall.roomCode(),
                    tooSmall.capacity(), tooSmall.required());
        }
        if (failure instanceof ExamSessionConflictException conflict
                && conflict.hasConflictDetail())
        {
            String owner = switch (conflict.conflictOwnerType() == null
                    ? "" : conflict.conflictOwnerType())
            {
                case "SESSION" -> Messages.get("error.examConflictTeaching");
                case "EXAM_SESSION" -> Messages.get("error.examConflictExam");
                default -> Messages.get("error.examConflictSession");
            };
            return Messages.get("error.examConflictDetail", conflict.resourceLabel(),
                    Web.moment(conflict.conflictStartsAt()),
                    Web.moment(conflict.conflictEndsAt()), owner);
        }
        if (failure != null && failure.getMessage() != null)
        {
            if (failure.getMessage().startsWith(
                    "assessment hierarchy link required"))
            {
                return Messages.get("error.assessmentHierarchy");
            }
            if (failure.getMessage().startsWith(
                    "exam session requires at least one eligible candidate"))
            {
                return Messages.get("error.sessionNoEligibleCandidate");
            }
            Matcher ineligible = Pattern.compile(
                    "ineligible exam session candidates: (.+)")
                    .matcher(failure.getMessage());
            if (ineligible.matches())
            {
                return Messages.get("error.sessionIneligibleCandidates",
                        ineligible.group(1));
            }
            if (failure.getMessage().startsWith(
                    "professor does not teach this course offering"))
            {
                return Messages.get("error.requestNotTaught");
            }
            if (failure.getMessage().startsWith(
                    "assessment does not belong to this course offering")
                    || failure.getMessage().startsWith(
                    "assessment group does not belong to this course offering"))
            {
                return Messages.get("error.requestWrongCourse");
            }
            if (failure.getMessage().startsWith(
                    "exam session request already decided"))
            {
                return Messages.get("error.requestAlreadyDecided");
            }
            if (failure.getMessage().startsWith(
                    "exam session request outside unit scope"))
            {
                return Messages.get("error.requestOutsideScope");
            }
            if (failure.getMessage().startsWith(
                    "exam session request rejection reason required"))
            {
                return Messages.get("error.requestRejectReason");
            }
            if (failure.getMessage().startsWith("at least one invigilator is required")
                    || failure.getMessage().startsWith(
                    "invigilator must be a professor"))
            {
                return Messages.get("error.requestInvigilator");
            }
            Matcher capacity = Pattern.compile(
                    "room capacity is insufficient: room (.+) holds (\\d+), (\\d+) places already used.*?, (\\d+) candidates requested")
                    .matcher(failure.getMessage());
            if (capacity.matches())
            {
                return Messages.get("error.capacityDetail", capacity.group(1),
                        capacity.group(2), capacity.group(3), capacity.group(4));
            }
            Matcher duplicate = Pattern.compile("seat (\\d+) is already assigned.*")
                    .matcher(failure.getMessage());
            if (duplicate.matches())
            {
                return Messages.get("error.seatDuplicate", duplicate.group(1));
            }
            Matcher blocked = Pattern.compile("seat (\\d+) is blocked")
                    .matcher(failure.getMessage());
            if (blocked.matches())
            {
                return Messages.get("error.seatBlocked", blocked.group(1));
            }
            Matcher missing = Pattern.compile("seat (\\d+) does not exist.*")
                    .matcher(failure.getMessage());
            if (missing.matches())
            {
                return Messages.get("error.seatMissing", missing.group(1));
            }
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
