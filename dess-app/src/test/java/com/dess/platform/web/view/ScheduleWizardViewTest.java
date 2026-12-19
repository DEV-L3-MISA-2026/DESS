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
        ScheduleWizardView view = new ScheduleWizardView(3, "3. Invigilators",
                List.of(), Map.of(), Map.of(), List.of(), List.of(), "", "");

        assertEquals("Step 3 of 5.", view.getCountLabel());
        assertEquals(3, view.getStep());
    }

    @Test
    void recapIsEmptyOnFirstStep()
    {
        ScheduleWizardView view = new ScheduleWizardView(1, "1. Assessment",
                List.of(), Map.of(), Map.of(), List.of(), List.of(), "", "");

        assertTrue(view.getRecap().isEmpty());
        assertTrue(view.getReview().isEmpty());
    }

    @Test
    void stepOutsideOneToFiveIsRejected()
    {
        assertThrows(IllegalArgumentException.class,
                () -> new ScheduleWizardView(0, "0. Nowhere",
                        List.of(), Map.of(), Map.of(), List.of(), List.of(), "", ""));
        assertThrows(IllegalArgumentException.class,
                () -> new ScheduleWizardView(6, "6. Nowhere",
                        List.of(), Map.of(), Map.of(), List.of(), List.of(), "", ""));
    }

    @Test
    void stepLabelsPutRoomAndTimeFourth()
    {
        ScheduleWizardView view = new ScheduleWizardView(4, "4. Room and time",
                List.of(), Map.of(), Map.of(), List.of(), List.of(), "", "");

        assertEquals(List.of("1. Exam", "2. Candidates", "3. Invigilators",
                "4. Room and time", "5. Review"), view.getStepLabels());
    }
}
