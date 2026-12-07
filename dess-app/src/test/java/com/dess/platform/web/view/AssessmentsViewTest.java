package com.dess.platform.web.view;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssessmentsViewTest
{
    @Test
    void countLabelUsesTheRightNoun()
    {
        AssessmentsView view = view(List.of(row(true)), List.of(Option.of("c-1", "CS101")),
                Map.of(), true);

        assertEquals("1 assessment. Times are in UTC.", view.getCountLabel());
    }

    @Test
    void anEmptyFirstVisitExplainsHowToCreateOne()
    {
        AssessmentsView view = view(List.of(), List.of(Option.of("c-1", "CS101")),
                Map.of(), true);

        assertEquals("No assessment yet.", view.getAssessmentsEmpty().getTitle());
        assertEquals("", view.getAssessmentsEmpty().getActionLabel());
    }

    @Test
    void anEmptyCataloguePointsToTheAcademicPage()
    {
        AssessmentsView view = view(List.of(), List.of(), Map.of(), true);

        assertEquals("Open academic catalogue",
                view.getAssessmentsEmpty().getActionLabel());
        assertEquals("/app/academic", view.getAssessmentsEmpty().getActionHref());
        assertEquals("No course to assess.", view.getCourseEmpty().getTitle());
    }

    @Test
    void theSubmittedTypeIsSelected()
    {
        AssessmentsView view = view(List.of(), List.of(Option.of("c-1", "CS101")),
                Map.of("type", "TEST"), true);

        assertEquals("TEST", selectedType(view));
    }

    @Test
    void noTypeIsSelectedOnAFirstVisit()
    {
        AssessmentsView view = view(List.of(), List.of(Option.of("c-1", "CS101")),
                Map.of(), true);

        assertEquals("", selectedType(view));
    }

    @Test
    void theStatusFollowsTheActiveFlag()
    {
        assertEquals("Active", row(true).getStatus().getLabel());
        assertEquals("Inactive", row(false).getStatus().getLabel());
    }

    @Test
    void readOnlyViewIsNotWritable()
    {
        AssessmentsView view = view(List.of(), List.of(Option.of("c-1", "CS101")),
                Map.of(), false);

        assertFalse(view.getChrome().writable());
        assertFalse(view.isCanWrite());
        assertTrue(view.getChrome().description().contains("exam session"));
    }

    private static AssessmentsView view(List<AssessmentRow> rows, List<Option> courses,
                                        Map<String, String> form, boolean canWrite)
    {
        return new AssessmentsView(rows, courses, form, Map.of(), canWrite);
    }

    private static AssessmentRow row(boolean active)
    {
        return new AssessmentRow("Final exam", "CS101 - Algorithms", "Exam", "20.00",
                "90 min", active, "2026-11-21 09:00");
    }

    private static String selectedType(AssessmentsView view)
    {
        for (Option option : view.getTypeOptions())
        {
            if ("selected".equals(option.getSelectedAttribute()))
            {
                return option.getValue();
            }
        }

        return "";
    }
}
