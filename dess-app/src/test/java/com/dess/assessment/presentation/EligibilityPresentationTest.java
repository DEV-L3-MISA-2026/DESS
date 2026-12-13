package com.dess.assessment.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Test;

import com.dess.assessment.application.EligibilityReason;
import com.dess.assessment.application.EligibilityService;
import com.dess.shared.i18n.Messages;

class EligibilityPresentationTest
{
    @Test
    void inactiveAssessmentHasItsOwnSentence()
    {
        assertEquals("assessment is not active",
                EligibilityPresentation.reasonMessage(
                        EligibilityReason.ASSESSMENT_INACTIVE, 7L));
    }

    @Test
    void unknownStudentSentenceNamesTheStudent()
    {
        assertEquals("student not found: 7",
                EligibilityPresentation.reasonMessage(
                        EligibilityReason.STUDENT_NOT_FOUND, 7L));
    }

    @Test
    void missingEnrollmentHasItsOwnSentence()
    {
        assertEquals("student has no active program enrollment",
                EligibilityPresentation.reasonMessage(
                        EligibilityReason.NO_ACTIVE_PROGRAM_ENROLLMENT, 7L));
    }

    @Test
    void offeringReasonHasItsOwnSentence()
    {
        assertEquals("student has no enrollment for the offering",
                EligibilityPresentation.reasonMessage(
                        EligibilityReason.NO_OFFERING_ENROLLMENT, 7L));
    }

    @Test
    void sentencesJoinInCodeOrder()
    {
        EligibilityService.Eligibility eligibility = new EligibilityService.Eligibility(false,
                List.of(EligibilityReason.ASSESSMENT_INACTIVE,
                        EligibilityReason.STUDENT_NOT_FOUND));

        assertEquals("assessment is not active; student not found: 7",
                EligibilityPresentation.reasonMessages(eligibility, 7L));
    }

    @Test
    void eligibleCheckHasNoSentences()
    {
        EligibilityService.Eligibility eligibility =
                new EligibilityService.Eligibility(true, List.of());

        assertEquals("", EligibilityPresentation.reasonMessages(eligibility, 7L));
    }

    @Test
    void sentencesFollowTheActiveLocale()
    {
        Messages.use(Locale.FRENCH);
        try
        {
            assertEquals("l'\u00e9valuation n'est pas active",
                    EligibilityPresentation.reasonMessage(
                            EligibilityReason.ASSESSMENT_INACTIVE, 7L));
            assertEquals("\u00e9tudiant introuvable : 7",
                    EligibilityPresentation.reasonMessage(
                            EligibilityReason.STUDENT_NOT_FOUND, 7L));
        }
        finally
        {
            Messages.clear();
        }
    }

    @Test
    void nullReasonIsRejected()
    {
        assertThrows(NullPointerException.class,
                () -> EligibilityPresentation.reasonMessage(null, 7L));
    }
}
