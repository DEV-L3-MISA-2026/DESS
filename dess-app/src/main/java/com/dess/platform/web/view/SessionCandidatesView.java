package com.dess.platform.web.view;

import java.util.List;
import java.util.Objects;

import com.dess.shared.i18n.Messages;

/** Eligible students of one exam session, read-only. */
public final class SessionCandidatesView implements PageView
{
    private final PageChrome chrome;
    private final CandidateLinkGroup group;
    private final int ineligibleCount;
    private final String countLabel;
    private final EmptyState candidatesEmpty;

    /**
     * @param group the session with its eligible students
     * @param ineligibleCount students rejected for this session, with a reason
     */
    public SessionCandidatesView(CandidateLinkGroup group, int ineligibleCount)
    {
        this.chrome = PageChrome.builder(Messages.get("examSessions.candidatesTitle"),
                        Messages.get("examSessions.context"),
                        "examinations", "/WEB-INF/views/session-candidates/index.jsp")
                .description(Messages.get("examSessions.candidatesDescription"))
                .breadcrumb(Messages.get("nav.overview"), "/app")
                .section(Messages.get("examSessions.title"), "/app/exam-sessions")
                .headerAction(Messages.get("examSessions.backToSessions"),
                        "/app/exam-sessions/sessions")
                .writable(false)
                .build();
        this.group = Objects.requireNonNull(group, "group is required");
        this.ineligibleCount = ineligibleCount;
        int eligible = group.getCandidates().size();
        this.countLabel = Messages.get("examSessions.eligibleCandidates") + " : " + eligible
                + (ineligibleCount > 0 ? " · " + ineligibleCount : "");
        this.candidatesEmpty = EmptyState.of(Messages.get("examSessions.noEligibleCandidates"),
                Messages.get("examSessions.candidatesDescription"));
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public CandidateLinkGroup getGroup()
    {
        return group;
    }

    public String getCountLabel()
    {
        return countLabel;
    }

    public EmptyState getCandidatesEmpty()
    {
        return candidatesEmpty;
    }
}
