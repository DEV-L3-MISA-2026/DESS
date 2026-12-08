package com.dess.platform.web.view;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EligibilityViewTest
{
    @Test
    void countsAndBadgesMatchTheRows()
    {
        EligibilityView view = new EligibilityView("Final exam",
                "CS101 - Algorithms", "Exam", "20.00", "90 min", true,
                "/app/assessments",
                List.of(new EligibilityRow(1L, "Aina Rabe", "REG-1", true, "")),
                List.of(new EligibilityRow(2L, "Miora Rasoa", "REG-2", false,
                        "student has no active program enrollment")),
                List.of());

        assertTrue(view.isHasStudents());
        assertEquals("2 students checked: 1 eligible, 1 not eligible.",
                view.getCountLabel());
        assertEquals("Eligible", view.getEligibleStudents().get(0)
                .getStatus().getLabel());
        assertEquals("Not eligible", view.getIneligibleStudents().get(0)
                .getStatus().getLabel());
        assertEquals("Back to assessments", view.getChrome().headerActionLabel());
        assertFalse(view.getChrome().writable());
    }

    @Test
    void noStudentsOffersThePeoplePage()
    {
        EligibilityView view = new EligibilityView("Final exam",
                "CS101 - Algorithms", "Exam", "20.00", "90 min", false,
                "/app/assessments", List.of(), List.of(), List.of());

        assertFalse(view.isHasStudents());
        assertFalse(view.isActive());
        assertEquals("/app/people", view.getStudentsEmpty().getActionHref());
    }
}
