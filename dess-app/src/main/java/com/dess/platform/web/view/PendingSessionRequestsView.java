package com.dess.platform.web.view;

import java.util.List;

import com.dess.shared.i18n.Messages;

/**
 * Dedicated pending requests page.
 *
 * <p>One job only: list pending professor session requests as airy cards
 * and open the requested session detail, where approval or disapproval
 * happens. No sidebar entry points here, the exam hub card does.</p>
 */
public final class PendingSessionRequestsView implements PageView
{
    private final PageChrome chrome;
    private final List<SessionRequestRow> pendingRequests;
    private final String pendingCountLabel;

    public PendingSessionRequestsView(List<SessionRequestRow> pendingRequests)
    {
        this.chrome = PageChrome.builder(
                        Messages.get("sessionRequests.pendingTitle"),
                        Messages.get("examSessions.context"), "examinations",
                        "/WEB-INF/views/exam-sessions/requests.jsp")
                .description(Messages.get("sessionRequests.pendingHint"))
                .breadcrumb(Messages.get("nav.overview"), "/app")
                .section(Messages.get("nav.examinations"), "/app/exam-sessions")
                .writable(true)
                .build();
        this.pendingRequests = List.copyOf(pendingRequests);
        this.pendingCountLabel = Messages.count(this.pendingRequests.size(),
                "sessionRequests.pendingCount.one",
                "sessionRequests.pendingCount.many");
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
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
