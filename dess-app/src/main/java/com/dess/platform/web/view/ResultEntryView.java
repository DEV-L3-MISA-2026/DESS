package com.dess.platform.web.view;

import com.dess.assessment.application.ResultSheetReport;
import com.dess.shared.i18n.Messages;

import java.util.List;
import java.util.Objects;

/** Bulk result entry for the candidates of one exam session. */
public final class ResultEntryView implements PageView
{
    private final PageChrome chrome;
    private final String sessionId;
    private final String sessionLabel;
    private final String maximumScore;
    private final List<ResultEntryRow> rows;
    private final String countLabel;
    private final EmptyState rowsEmpty;
    private final int savedCount;
    private final int errorCount;
    private ResultSheetReport sheetReport;
    private String sheetError = "";

    /**
     * @param sessionId session id
     * @param sessionLabel assessment, room and time of the session
     * @param maximumScore assessment maximum score, formatted for display
     * @param rows candidate rows
     * @param savedCount rows saved by the submit being rendered, or zero
     * @param errorCount rows rejected by the submit being rendered, or zero
     */
    public ResultEntryView(String sessionId, String sessionLabel, String maximumScore,
                           List<ResultEntryRow> rows, int savedCount, int errorCount)
    {
        this.chrome = PageChrome.builder(Messages.get("results.entry.title"),
                        Messages.get("results.context"), "results",
                        "/WEB-INF/views/results/entry.jsp")
                .description(Messages.get("results.entry.description"))
                .breadcrumb(Messages.get("nav.overview"), "/app")
                .section(Messages.get("nav.results"), "/app/results")
                .headerAction(Messages.get("results.entry.back"), "/app/results")
                .build();
        this.sessionId = Objects.requireNonNull(sessionId, "sessionId is required");
        this.sessionLabel = Objects.requireNonNull(sessionLabel, "sessionLabel is required");
        this.maximumScore = Objects.requireNonNull(maximumScore, "maximumScore is required");
        this.rows = List.copyOf(rows);
        this.countLabel = Messages.get("results.entry.count",
                Messages.count(rows.size(), "results.entry.candidate.one",
                        "results.entry.candidate.many"),
                maximumScore);
        this.rowsEmpty = EmptyState.withAction(
                Messages.get("empty.resultEntry.title"),
                Messages.get("empty.resultEntry.message"),
                Messages.get("examSessions.title"), "/app/exam-sessions");
        this.savedCount = savedCount;
        this.errorCount = errorCount;
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public String getSessionId()
    {
        return sessionId;
    }

    public String getSessionLabel()
    {
        return sessionLabel;
    }

    public String getMaximumScore()
    {
        return maximumScore;
    }

    public List<ResultEntryRow> getRows()
    {
        return rows;
    }

    public String getCountLabel()
    {
        return countLabel;
    }

    public EmptyState getRowsEmpty()
    {
        return rowsEmpty;
    }

    public int getSavedCount()
    {
        return savedCount;
    }

    public int getErrorCount()
    {
        return errorCount;
    }

    /**
     * @brief Adds the report of an imported sheet, or an error about the upload itself.
     * @param report sheet report, or null
     * @param error  upload error, or null
     * @return this view
     */
    public ResultEntryView withSheet(ResultSheetReport report, String error)
    {
        this.sheetReport = report;
        this.sheetError = error == null ? "" : error;
        return this;
    }

    public boolean isHasSheetReport()
    {
        return sheetReport != null;
    }

    public String getSheetError()
    {
        return sheetError;
    }

    public List<ResultSheetRow> getSheetRows()
    {
        if (sheetReport == null)
        {
            return List.of();
        }
        return sheetReport.lines().stream()
                .map(line -> new ResultSheetRow(line, sheetReport.imported(),
                        line.studentPersonId() != null
                                && sheetReport.saved().contains(line.studentPersonId())))
                .toList();
    }

    public List<String> getSheetFileProblems()
    {
        return sheetReport == null ? List.of() : sheetReport.fileProblems();
    }

    public boolean isSheetValid()
    {
        return sheetReport != null && sheetReport.valid();
    }

    public boolean isSheetImported()
    {
        return sheetReport != null && sheetReport.imported();
    }

    /**
     * @return counts of the sheet, or what the import saved
     */
    public String getSheetSummary()
    {
        if (sheetReport == null || sheetReport.lines().isEmpty())
        {
            return "";
        }
        if (sheetReport.imported())
        {
            return Messages.get("resultSheet.saved", sheetReport.saved().size(),
                    sheetReport.unchanged().size());
        }
        return Messages.get("resultSheet.summary", sheetReport.readyCount(),
                sheetReport.refusedCount());
    }

    /**
     * @return what to do next, candidates left out of the sheet and unread columns
     */
    public List<String> getSheetNotes()
    {
        if (sheetReport == null)
        {
            return List.of();
        }
        List<String> notes = new java.util.ArrayList<>();
        if (!sheetReport.imported() && !sheetReport.lines().isEmpty()
                && sheetReport.fileProblems().isEmpty())
        {
            notes.add(Messages.get(sheetReport.valid() ? "resultSheet.summaryReady"
                    : "resultSheet.summaryRefused"));
        }
        if (sheetReport.missingCount() > 0)
        {
            notes.add(Messages.count(sheetReport.missingCount(), "resultSheet.missing.one",
                    "resultSheet.missing.many"));
        }
        if (!sheetReport.unusedColumns().isEmpty())
        {
            notes.add(Messages.get("resultSheet.unused",
                    String.join(", ", sheetReport.unusedColumns())));
        }
        return notes;
    }

    /**
     * @return the form-level sentence shown when some rows were rejected
     */
    public String getErrorSummary()
    {
        if (errorCount == 0)
        {
            return "";
        }

        String saved = savedCount == 0
                ? Messages.get("results.entry.noneSaved")
                : Messages.count(savedCount, "results.entry.saved.one",
                        "results.entry.saved.many");
        String attention = Messages.count(errorCount, "results.entry.attention.one",
                "results.entry.attention.many");

        return saved + " " + attention;
    }
}
