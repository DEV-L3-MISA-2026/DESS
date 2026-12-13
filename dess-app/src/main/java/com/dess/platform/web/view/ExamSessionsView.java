package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

/** Entry hub of the exam section: choices as big cards, nothing else. */
public final class ExamSessionsView implements PageView
{
    private final PageChrome chrome;

    /**
     * @param canWrite whether the account may schedule a session
     */
    public ExamSessionsView(boolean canWrite)
    {
        this.chrome = PageChrome.builder(Messages.get("examSessions.title"),
                        Messages.get("examSessions.context"), "examinations",
                        "/WEB-INF/views/exam-sessions/index.jsp")
                .description(Messages.get("examSessions.description"))
                .breadcrumb(Messages.get("nav.overview"), "/app")
                .section(Messages.get("nav.examinations"), "/app/exam-sessions")
                .writable(canWrite)
                .build();
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }
}
