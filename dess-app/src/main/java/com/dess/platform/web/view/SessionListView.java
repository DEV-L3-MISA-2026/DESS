package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Read-only list of exam sessions with search, per-row actions and
 * cancellation. Creation lives in the step-by-step wizard; this page only
 * shows what the booking service confirmed.
 */
public final class SessionListView implements PageView
{
    private final PageChrome chrome;
    private final List<ManagedSessionRow> sessions;
    private final String query;
    private final Map<String, String> cancelErrors;
    private final String countLabel;
    private final EmptyState sessionsEmpty;

    /**
     * @param sessions visible session rows
     * @param query current search text
     * @param canWrite whether the account may cancel a session
     * @param cancelErrors cancellation errors, empty on a first visit
     * @param totalSessions sessions before the search filter
     */
    public SessionListView(List<ManagedSessionRow> sessions,
                           String query,
                           boolean canWrite,
                           Map<String, String> cancelErrors,
                           int totalSessions)
    {
        this.chrome = PageChrome.builder(Messages.get("examSessions.listTitle"),
                        Messages.get("examSessions.context"), "examinations",
                        "/WEB-INF/views/exam-sessions/sessions.jsp")
                .description(Messages.get("examSessions.description"))
                .breadcrumb(Messages.get("nav.overview"), "/app")
                .section(Messages.get("nav.examinations"), "/app/exam-sessions")
                .writable(canWrite)
                .build();
        this.sessions = List.copyOf(sessions);
        this.query = Objects.requireNonNull(query, "query is required");
        this.cancelErrors = Map.copyOf(cancelErrors);
        this.countLabel = Messages.get("examSessions.count", sessions.size(),
                Messages.count(totalSessions, "examSessions.sessionCount.one",
                        "examSessions.sessionCount.many"));

        if (!query.isBlank())
        {
            this.sessionsEmpty = EmptyState.withAction(
                    Messages.get("empty.examSessions.searchTitle"),
                    Messages.get("empty.examSessions.searchMessage"),
                    Messages.get("examSessions.clearSearch"), "/app/exam-sessions/sessions");
        }
        else
        {
            this.sessionsEmpty = EmptyState.of(
                    Messages.get("empty.examSessions.title"),
                    Messages.get("empty.examSessions.message"));
        }
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public List<ManagedSessionRow> getSessions()
    {
        return sessions;
    }

    public String getQuery()
    {
        return query;
    }

    public Map<String, String> getCancelErrors()
    {
        return cancelErrors;
    }

    public String getCountLabel()
    {
        return countLabel;
    }

    public EmptyState getSessionsEmpty()
    {
        return sessionsEmpty;
    }
}
