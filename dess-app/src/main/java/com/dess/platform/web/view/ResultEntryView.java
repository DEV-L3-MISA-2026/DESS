package com.dess.platform.web.view;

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
        this.chrome = PageChrome.builder("Enter results", "Results by assessment", "results",
                        "/WEB-INF/views/results/entry.jsp")
                .description("Enter or correct one result per candidate, then save all rows "
                        + "in one request. A rejected row does not discard the rows that "
                        + "were saved.")
                .breadcrumb("Overview", "/app")
                .section("Results", "/app/results")
                .headerAction("Back to results", "/app/results")
                .build();
        this.sessionId = Objects.requireNonNull(sessionId, "sessionId is required");
        this.sessionLabel = Objects.requireNonNull(sessionLabel, "sessionLabel is required");
        this.maximumScore = Objects.requireNonNull(maximumScore, "maximumScore is required");
        this.rows = List.copyOf(rows);
        this.countLabel = Views.count(rows.size(), "candidate", "candidates")
                + ". Maximum score " + maximumScore + ".";
        this.rowsEmpty = EmptyState.withAction("No candidate is linked to this session yet.",
                "Link candidates to the exam session before entering results.",
                "Manage exam sessions", "/app/exam-sessions");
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
     * @return the form-level sentence shown when some rows were rejected
     */
    public String getErrorSummary()
    {
        if (errorCount == 0)
        {
            return "";
        }

        String saved = savedCount == 0
                ? "No result was saved. "
                : Views.count(savedCount, "result was", "results were") + " saved. ";
        String attention = errorCount == 1
                ? "1 row needs attention."
                : errorCount + " rows need attention.";

        return saved + attention;
    }
}
