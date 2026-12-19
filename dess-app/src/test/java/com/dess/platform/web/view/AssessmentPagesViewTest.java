package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Texts of the eligibility and result views follow the language of the page (R5). */
class AssessmentPagesViewTest
{
    @AfterEach
    void resetLocale()
    {
        Messages.clear();
    }

    @Test
    void theEligibilityPageSpeaksFrench()
    {
        Messages.use(Locale.FRENCH);

        EligibilityView view = new EligibilityView("Partiel", "Algorithmique", "Examen", "20",
                "90 min", true, "/app/assessments", List.of(), List.of(), List.of());
        EligibilityRow eligible = new EligibilityRow(1L, "Ada Lovelace", "ETU-1", true, "", "");
        EligibilityRow ineligible = new EligibilityRow(2L, "Alan Turing", "ETU-2", false, "motif", "");

        assertEquals("Éligibilité", view.getChrome().title());
        assertEquals("Aucun groupe", view.getStudentGroup());
        assertEquals("Aucun étudiant pour l'instant.", view.getStudentsEmpty().getTitle());
        assertEquals("Éligible", eligible.getStatus().getLabel());
        assertEquals("Non éligible", ineligible.getStatus().getLabel());
    }

    @Test
    void theEligibilityPageSpeaksEnglish()
    {
        Messages.use(Locale.ENGLISH);

        EligibilityView view = new EligibilityView("Exam", "Algorithms", "Exam", "20",
                "90 min", true, "/app/assessments", List.of(), List.of(), List.of());

        assertEquals("Eligibility", view.getChrome().title());
        assertEquals("No student yet.", view.getStudentsEmpty().getTitle());
    }

    @Test
    void aDeliveryShowsTheStudentNameAndFallsBackWithoutIt()
    {
        Messages.use(Locale.ENGLISH);

        assertEquals("Ada Lovelace",
                new DeliveryRow(4L, "Ada Lovelace", "Sent", "", "").getStudentName());
        assertEquals("Person 4", new DeliveryRow(4L, "Sent", "", "").getStudentName());
    }

    @Test
    void aResultRowShowsTheRegistrationNumberOrNothing()
    {
        ResultEntryRow row = new ResultEntryRow(4L, "Ada Lovelace", true, "", List.of(),
                "", "", "", "", "", "");

        assertEquals("", row.getRegistrationNumber());
        assertEquals("ETU-4", row.withRegistrationNumber("ETU-4").getRegistrationNumber());
        assertEquals("", row.withRegistrationNumber(null).getRegistrationNumber());
    }

    @Test
    void aResultSessionRowNamesItsAssessment()
    {
        ResultRow row = new ResultRow("Partiel", "2026-12-18 08:00", "2026-12-18 10:00", "A101",
                3, Badge.of("off", "0/3"), "id", true);

        assertEquals("Partiel", row.getAssessment());
        assertEquals("", new ResultRow("a", "b", "c", 0, Badge.of("off", "x"), "id", true)
                .getAssessment());
    }
}
