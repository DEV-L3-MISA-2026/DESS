package com.dess.platform.web.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class ScheduleWizardViewTest
{
    @Test
    void countLabelNamesTheStep()
    {
        ScheduleWizardView view = new ScheduleWizardView(3, "3. Room and time",
                List.of(), Map.of(), Map.of(), List.of(), "", "");

        assertEquals("Step 3 of 6.", view.getCountLabel());
        assertEquals(3, view.getStep());
    }

    @Test
    void noSummaryBeforeReviewStep()
    {
        ScheduleWizardView view = new ScheduleWizardView(1, "1. Assessment",
                List.of(), Map.of(), Map.of(), List.of(), "", "");

        assertTrue(view.getReview().isEmpty());
        assertTrue(view.getInvigilatorChoices().isEmpty());
        assertTrue(view.getContextLine().isEmpty());
    }

    @Test
    void stepOutsideOneToSixIsRejected()
    {
        assertThrows(IllegalArgumentException.class,
                () -> new ScheduleWizardView(0, "0. Nowhere",
                        List.of(), Map.of(), Map.of(), List.of(), "", ""));
        assertThrows(IllegalArgumentException.class,
                () -> new ScheduleWizardView(7, "6. Nowhere",
                        List.of(), Map.of(), Map.of(), List.of(), "", ""));
    }

    @Test
    void stepLabelsPutPlacesFourth()
    {
        ScheduleWizardView view = new ScheduleWizardView(4, "4. Seats",
                List.of(), Map.of(), Map.of(), List.of(), "", "");

        assertEquals(List.of("1. Exam", "2. Candidates", "3. Room and time",
                "4. Seats", "5. Invigilators", "6. Review"), view.getStepLabels());
    }
}
