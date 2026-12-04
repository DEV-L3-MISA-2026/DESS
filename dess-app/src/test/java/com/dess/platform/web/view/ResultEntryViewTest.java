package com.dess.platform.web.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class ResultEntryViewTest
{
    @Test
    void countsTheCandidatesAndShowsTheMaximumScore()
    {
        ResultEntryView view = view(List.of(row(21L), row(22L)), 0, 0);

        assertEquals("2 candidates. Maximum score 20.", view.getCountLabel());
        assertEquals("20", view.getMaximumScore());
        assertEquals(2, view.getRows().size());
        assertEquals("Enter results", view.getChrome().title());
        assertEquals("/app/results", view.getChrome().headerActionHref());
    }

    @Test
    void summarisesAPartialSave()
    {
        ResultEntryView view = view(List.of(row(21L), row(22L)), 1, 1);

        assertEquals("1 result was saved. 1 row needs attention.", view.getErrorSummary());
    }

    @Test
    void saysWhenNoRowWasSaved()
    {
        ResultEntryView view = view(List.of(row(21L)), 0, 1);

        assertEquals("No result was saved. 1 row needs attention.", view.getErrorSummary());
    }

    @Test
    void emptyStateSendsTheUserToTheSessionPage()
    {
        ResultEntryView view = view(List.of(), 0, 0);

        assertEquals("No candidate is linked to this session yet.",
                view.getRowsEmpty().getTitle());
        assertEquals("/app/exam-sessions", view.getRowsEmpty().getActionHref());
        assertEquals("", view.getErrorSummary());
    }

    @Test
    void aRowIsInvalidWhenItCarriesAnError()
    {
        ResultEntryRow invalid = new ResultEntryRow(21L, "Ada Lovelace", true, "",
                List.of(Option.of("", "Not entered", true)), "", "", "Enter a score.", "", "",
                "");

        assertTrue(invalid.isInvalid());
    }

    private static ResultEntryView view(List<ResultEntryRow> rows, int savedCount,
                                        int errorCount)
    {
        return new ResultEntryView("11111111-1111-1111-1111-111111111111",
                "Final exam - B202 - 2026-12-01 09:00 to 11:00 UTC",
                "20", rows, savedCount, errorCount);
    }

    private static ResultEntryRow row(long studentPersonId)
    {
        return new ResultEntryRow(studentPersonId, "Student " + studentPersonId, true, "",
                List.of(Option.of("", "Not entered", true)), "", "", "", "", "", "");
    }
}
