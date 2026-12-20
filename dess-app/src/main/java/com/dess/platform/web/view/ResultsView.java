package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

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
    private final boolean canEnterGrades;

    /**
     * @param sessions exam sessions with result progress
     * @param publications publication state and delivery history per assessment
     * @param canWrite whether the viewer may publish results
     */
    public ResultsView(List<ResultRow> sessions, List<PublicationRow> publications,
                       boolean canWrite, boolean canEnterGrades)
    {
        this.chrome = PageChrome.builder(Messages.get("results.title"),
                        Messages.get("results.context"), "results",
                        "/WEB-INF/views/results/index.jsp")
                .description(Messages.get("results.description"))
                .breadcrumb(Messages.get("nav.overview"), "/app")
                .headerAction(Messages.get("results.openExaminations"), "/app/examinations")
                .build();
        this.sessions = List.copyOf(sessions);
        this.countLabel = Messages.get("results.count",
                Messages.count(sessions.size(), "results.sessionCount.one",
                        "results.sessionCount.many"));
        this.sessionsEmpty = EmptyState.withAction(
                Messages.get("empty.results.title"),
                Messages.get("empty.results.message"),
                Messages.get("results.openExaminations"), "/app/examinations");
        this.publications = List.copyOf(publications);
        this.canWrite = canWrite;
        this.canEnterGrades = canEnterGrades;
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

    public boolean isCanEnterGrades()
    {
        return canEnterGrades;
    }
}
