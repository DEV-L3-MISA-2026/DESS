package com.dess.platform.web.view;

import com.dess.assessment.application.ResultSheetLine;
import com.dess.assessment.application.ResultSheetReport;
import com.dess.assessment.domain.ResultStatus;
import java.math.BigDecimal;
import java.util.Set;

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
    void showsACheckedSheetLineByLineWithTheNextStep()
    {
        ResultSheetReport report = new ResultSheetReport(List.of(
                new ResultSheetLine(2, "REG-1", "Ada Lovelace", "12", 21L, ResultStatus.SCORED,
                        new BigDecimal("12"), List.of()),
                new ResultSheetLine(3, "REG-9", "", "10", null, ResultStatus.SCORED,
                        new BigDecimal("10"), List.of("Not a candidate."))),
                List.of(), List.of("nom"), 1, false, Set.of(), Set.of());

        ResultEntryView view = view(List.of(row(21L)), 0, 0).withSheet(report, null);

        assertTrue(view.isHasSheetReport());
        assertEquals("1 ready, 1 refused.", view.getSheetSummary());
        assertEquals(List.of("Ready", "Refused"),
                view.getSheetRows().stream().map(ResultSheetRow::getStatusLabel).toList());
        assertEquals(List.of("info", "danger"),
                view.getSheetRows().stream().map(ResultSheetRow::getTone).toList());
        assertTrue(view.getSheetNotes().get(0).startsWith("No result was saved."));
        assertTrue(view.getSheetNotes().contains(
                "1 candidate of the session is not in the sheet and stays as it was."));
        assertTrue(view.getSheetNotes().contains("Columns not read: nom."));
    }

    @Test
    void showsWhatAnImportedSheetSaved()
    {
        ResultSheetReport report = new ResultSheetReport(List.of(
                new ResultSheetLine(2, "REG-1", "Ada Lovelace", "12", 21L, ResultStatus.SCORED,
                        new BigDecimal("12"), List.of()),
                new ResultSheetLine(3, "REG-2", "Alan Turing", "ABS", 22L, ResultStatus.ABSENT,
                        null, List.of())),
                List.of(), List.of(), 0, true, Set.of(21L), Set.of(22L));

        ResultEntryView view = view(List.of(row(21L)), 0, 0).withSheet(report, null);

        assertTrue(view.isSheetImported());
        assertEquals("Sheet imported: 1 saved, 1 unchanged.", view.getSheetSummary());
        assertEquals(List.of("Saved", "Unchanged"),
                view.getSheetRows().stream().map(ResultSheetRow::getStatusLabel).toList());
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
