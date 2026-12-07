package com.dess.platform.web.view;

import java.util.List;

/** Results by assessment on the results page. */
public final class ResultsView implements PageView
{
    private final PageChrome chrome;
    private final List<ResultRow> sessions;
    private final String countLabel;
    private final EmptyState sessionsEmpty;
    private final List<PublicationRow> publications;
    private final boolean canWrite;

    /**
     * @param sessions exam sessions with result progress
     * @param publications publication state and delivery history per assessment
     * @param canWrite whether the viewer may publish results
     */
    public ResultsView(List<ResultRow> sessions, List<PublicationRow> publications,
                       boolean canWrite)
    {
        this.chrome = PageChrome.builder("Results", "Results by assessment", "results",
                        "/WEB-INF/views/results/index.jsp")
                .description("Each exam session with the number of results recorded for its "
                        + "assessment. The page never shows a mark that was not stored. "
                        + "Result entry and correction open from each active session, and "
                        + "publishing a result set and its delivery history stay on this "
                        + "page.")
                .breadcrumb("Overview", "/app")
                .headerAction("Open examinations", "/app/examinations")
                .build();
        this.sessions = List.copyOf(sessions);
        this.countLabel = Views.count(sessions.size(), "session", "sessions")
                + ". Times are in UTC. Results are counted per assessment.";
        this.sessionsEmpty = EmptyState.withAction("No exam session yet.",
                "Results are counted per assessment once an exam session exists. "
                        + "Create one from the examinations page first.",
                "Open examinations", "/app/examinations");
        this.publications = List.copyOf(publications);
        this.canWrite = canWrite;
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public List<ResultRow> getSessions()
    {
        return sessions;
    }

    public String getCountLabel()
    {
        return countLabel;
    }

    public EmptyState getSessionsEmpty()
    {
        return sessionsEmpty;
    }

    public List<PublicationRow> getPublications()
    {
        return publications;
    }

    public boolean isCanWrite()
    {
        return canWrite;
    }
}
