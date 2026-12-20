package com.dess.assessment.presentation;

import java.util.Objects;
import java.util.stream.Collectors;

import com.dess.assessment.application.EligibilityReason;
import com.dess.assessment.application.EligibilityService;
import com.dess.shared.i18n.Messages;

/**
 * @brief The user-facing wording of each eligibility reason.
 *
 * <p>The eligibility service returns stable reason codes, never
 * sentences. This presenter is the single place that turns a code
 * into the sentence a user reads. The page (issue #33) and the API
 * error path (the message of {@code IneligibleCandidateException},
 * built by the result service) both use it, so they can never drift
 * apart. The sentence comes from the active message bundle, so the
 * page and the API use the same interface language (issue #112).</p>
 *
 * <p>The presenter lives in the assessment module, not in the web
 * layer, on purpose: the result service needs the same wording for
 * its exception message, and the application layer must not depend
 * on the web layer. Pages still use this presenter; they must not
 * keep their own copy of a sentence.</p>
 */
public final class EligibilityPresentation
{
    private EligibilityPresentation()
    {
    }

    /**
     * @brief Returns the sentence for one reason code in the active locale.
     *
     * @param reason the stable code
     * @param studentPersonId the student the check ran for; only
     *                        used in the sentence for
     *                        {@code STUDENT_NOT_FOUND}
     * @return the sentence shown to the user
     */
    public static String reasonMessage(EligibilityReason reason, long studentPersonId)
    {
        Objects.requireNonNull(reason, "reason is required");
        return switch (reason)
        {
            case ASSESSMENT_INACTIVE -> Messages.get("eligibility.reason.assessmentInactive");
            case STUDENT_NOT_FOUND ->
                    Messages.get("eligibility.reason.studentNotFound", studentPersonId);
            case NO_ACTIVE_PROGRAM_ENROLLMENT ->
                    Messages.get("eligibility.reason.noActiveProgramEnrollment");
            case NO_OFFERING_ENROLLMENT ->
                    Messages.get("eligibility.reason.noOfferingEnrollment");
            case NO_GROUP_ASSIGNED ->
                    Messages.get("eligibility.reason.noGroupAssigned");
            case NOT_IN_ASSIGNED_GROUP ->
                    Messages.get("eligibility.reason.notInAssignedGroup");
            case NOT_RETAKE_CANDIDATE ->
                    Messages.get("eligibility.reason.notRetakeCandidate");
        };
    }

    /**
     * @brief Returns the sentences for all reasons of one check.
     *
     * @param eligibility the outcome of the check
     * @param studentPersonId the student the check ran for
     * @return the sentences joined with "; ", or an empty string
     *         when the student is eligible
     */
    public static String reasonMessages(EligibilityService.Eligibility eligibility,
                                        long studentPersonId)
    {
        Objects.requireNonNull(eligibility, "eligibility is required");
        return eligibility.reasons().stream()
                .map(reason -> reasonMessage(reason, studentPersonId))
                .collect(Collectors.joining("; "));
    }
}
