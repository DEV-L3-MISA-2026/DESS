package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

/**
 * Entry hub of the exam section.
 *
 * <p>Navigation only. Each card opens its dedicated page: assessments,
 * session scheduling, sessions, pending requests and results. The hub
 * carries only the pending count for the red badge, never the request
 * list itself.</p>
 */
public final class ExamSessionsView implements PageView
{
    private final PageChrome chrome;
    private final boolean showRequests;
    private final int pendingCount;
    private final String pendingCountLabel;

    public ExamSessionsView(boolean canWrite, boolean showRequests,
                            int pendingCount)
    {
        this.chrome = PageChrome.builder(Messages.get("examSessions.title"),
                        Messages.get("examSessions.context"), "examinations",
                        "/WEB-INF/views/exam-sessions/index.jsp")
                .description(Messages.get("examSessions.description"))
                .breadcrumb(Messages.get("nav.overview"), "/app")
                .section(Messages.get("nav.examinations"), "/app/exam-sessions")
                .writable(canWrite)
                .build();
        this.showRequests = showRequests;
        this.pendingCount = Math.max(0, pendingCount);
        this.pendingCountLabel = Messages.count(this.pendingCount,
                "sessionRequests.pendingCount.one",
                "sessionRequests.pendingCount.many");
    }

    /** Hub without the requests card, kept for existing callers. */
    public ExamSessionsView(boolean canWrite)
    {
        this(canWrite, false, 0);
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public boolean isShowRequests()
    {
        return showRequests;
    }

    public int getPendingCount()
    {
        return pendingCount;
    }

    public String getPendingCountLabel()
    {
        return pendingCountLabel;
    }
}
