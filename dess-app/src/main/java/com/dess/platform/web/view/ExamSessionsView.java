package com.dess.platform.web.view;

import java.util.List;

import com.dess.shared.i18n.Messages;

/**
 * Entry hub of the exam section.
 *
 * <p>Cards open the assessment list in reading and correction mode, the
 * session scheduling, the sessions list and the results. Professor session
 * requests waiting for a decision are shown directly in this page, in the
 * scope of the signed in account, with no separate sidebar entry.</p>
 */
public final class ExamSessionsView implements PageView
{
    private final PageChrome chrome;
    private final boolean showRequests;
    private final List<SessionRequestRow> pendingRequests;
    private final String pendingCountLabel;

    public ExamSessionsView(boolean canWrite, boolean showRequests,
                            List<SessionRequestRow> pendingRequests)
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
        this.pendingRequests = List.copyOf(pendingRequests);
        this.pendingCountLabel = Messages.count(this.pendingRequests.size(),
                "sessionRequests.pendingCount.one",
                "sessionRequests.pendingCount.many");
    }

    /** Hub without the requests section, kept for existing callers. */
    public ExamSessionsView(boolean canWrite)
    {
        this(canWrite, false, List.of());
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

    public List<SessionRequestRow> getPendingRequests()
    {
        return pendingRequests;
    }

    public int getPendingCount()
    {
        return pendingRequests.size();
    }

    public String getPendingCountLabel()
    {
        return pendingCountLabel;
    }
}
