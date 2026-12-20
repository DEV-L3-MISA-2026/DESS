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

        assertEquals("Step 3 of 7.", view.getCountLabel());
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
    void stepOutsideOneToSevenIsRejected()
    {
        assertThrows(IllegalArgumentException.class,
                () -> new ScheduleWizardView(0, "0. Nowhere",
                        List.of(), Map.of(), Map.of(), List.of(), "", ""));
        assertThrows(IllegalArgumentException.class,
                () -> new ScheduleWizardView(8, "8. Nowhere",
                        List.of(), Map.of(), Map.of(), List.of(), "", ""));
    }

    @Test
    void stepLabelsPutTypeSecondAndPlacesFifth()
    {
        ScheduleWizardView view = new ScheduleWizardView(5, "5. Seats",
                List.of(), Map.of(), Map.of(), List.of(), "", "");

        assertEquals(List.of("1. Course and exam", "2. Session type", "3. Candidates",
                "4. Room and time", "5. Seats", "6. Invigilators",
                "7. Summary and review"), view.getStepLabels());
    }
}
