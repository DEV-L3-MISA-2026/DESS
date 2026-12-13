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
        return new AssessmentsView(rows, courses, courses, "", "", form, Map.of(),
                Map.of(), Map.of(), canWrite, false);
    }

    @Test
    void aFilteredEmptyListOffersToClearTheFilters()
    {
        AssessmentsView view = new AssessmentsView(List.of(),
                List.of(Option.of("c-1", "CS101")),
                List.of(Option.of("c-1", "CS101", true)), "TEST", "",
                Map.of(), Map.of(), Map.of(), Map.of(), true, true);

        assertTrue(view.isFiltersActive());
        assertEquals("No assessment matches these filters.",
                view.getAssessmentsEmpty().getTitle());
        assertEquals("Clear filters", view.getAssessmentsEmpty().getActionLabel());
        assertEquals("/app/assessments", view.getAssessmentsEmpty().getActionHref());
        assertEquals("0 assessments matching the filters. Times are in UTC.",
                view.getCountLabel());
        assertEquals("TEST", view.getTypeFilterOptions().stream()
                .filter(option -> "selected".equals(option.getSelectedAttribute()))
                .findFirst().orElseThrow().getValue());
    }

    @Test
    void creationErrorsReopenTheDialog()
    {
        AssessmentsView view = new AssessmentsView(List.of(),
                List.of(Option.of("c-1", "CS101")),
                List.of(Option.of("c-1", "CS101")), "", "",
                Map.of("title", "Final exam"),
                Map.of("maximumScore", "Enter a number such as 20 or 20.5."),
                Map.of(), Map.of(),
                true, false);

        assertTrue(view.isCreateDialogOpen());
        assertEquals("Final exam", view.getForm().get("title"));
    }

    @Test
    void noErrorsKeepsTheDialogClosed()
    {
        AssessmentsView view = view(List.of(), List.of(Option.of("c-1", "CS101")),
                Map.of(), true);

        assertFalse(view.isCreateDialogOpen());
        assertFalse(view.isFiltersActive());
    }

    private static AssessmentRow row(boolean active)
    {
        return new AssessmentRow("a-1", "Final exam", "c-1", "CS101 - Algorithms",
                "EXAM", "Exam", "20.00", "90", "90 min", active, "2026-11-21 09:00",
                "/app/eligibility?assessment=a-1");
    }

    @Test
    void noManageExamSessionsHeaderAction()
    {
        AssessmentsView view = view(List.of(row(true)),
                List.of(Option.of("c-1", "CS101")), Map.of(), true);

        assertEquals("", view.getChrome().headerActionLabel());
        assertEquals("", view.getChrome().headerActionHref());
    }

    @Test
    void editErrorsReopenTheEditDialogWithSelectedOptions()
    {
        AssessmentsView view = new AssessmentsView(List.of(row(true)),
                List.of(Option.of("c-1", "CS101")),
                List.of(Option.of("c-1", "CS101")), "EXAM", "c-1",
                Map.of(), Map.of(),
                Map.of("assessmentId", "a-1", "courseId", "c-1", "type", "TEST",
                        "title", "Quiz"),
                Map.of("editMaximumScore", "Enter a number such as 20 or 20.5."),
                true, true);

        assertTrue(view.isEditDialogOpen());
        assertFalse(view.isCreateDialogOpen());
        assertEquals("Quiz", view.getEditForm().get("title"));
        assertEquals("EXAM", view.getFilterType());
        assertEquals("c-1", view.getFilterCourse());
        assertTrue(view.getEditCourseOptions().get(0).isSelected());
        assertEquals("TEST", view.getEditTypeOptions().stream()
                .filter(option -> option.isSelected())
                .findFirst().orElseThrow().getValue());
    }

    @Test
    void rowCarriesTheEditPrefillValues()
    {
        AssessmentRow row = row(false);

        assertEquals("a-1", row.getId());
        assertEquals("c-1", row.getCourseId());
        assertEquals("EXAM", row.getTypeValue());
        assertEquals("90", row.getDurationMinutes());
        assertFalse(row.isActive());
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
