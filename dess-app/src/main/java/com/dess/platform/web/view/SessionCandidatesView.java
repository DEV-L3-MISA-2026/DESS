package com.dess.platform.web.view;

import java.util.List;
import java.util.Objects;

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
        this.chrome = PageChrome.builder("Session candidates", "Exam sessions",
                        "examinations", "/WEB-INF/views/session-candidates/index.jsp")
                .description("Eligible students of one exam session. "
                        + "Link them from the management page.")
                .breadcrumb("Overview", "/app")
                .section("Manage exam sessions", "/app/exam-sessions")
                .headerAction("Manage sessions", "/app/exam-sessions")
                .writable(false)
                .build();
        this.group = Objects.requireNonNull(group, "group is required");
        this.ineligibleCount = ineligibleCount;
        int eligible = group.getCandidates().size();
        this.countLabel = eligible + (eligible == 1 ? " eligible student." : " eligible students.")
                + (ineligibleCount > 0
                        ? " " + ineligibleCount
                                + (ineligibleCount == 1 ? " student is" : " students are")
                                + " not eligible."
                        : "");
        this.candidatesEmpty = EmptyState.of("No eligible student for this session.",
                "Enroll students in a program so the eligibility check accepts them.");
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
