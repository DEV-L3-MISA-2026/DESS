package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.List;
import java.util.Objects;

/**
 * Professor exam space home: only the sessions this professor invigilates,
 * next ones first. Read only, no course, group or teaching session here.
 */
public final class ProfessorExamsView implements PageView
{
    private final PageChrome chrome;
    private final String professorName;
    private final List<ProfessorExamRow> sessions;
    private final EmptyState sessionsEmpty;
    private final String countLabel;

    public ProfessorExamsView(String professorName, List<ProfessorExamRow> sessions)
    {
        this.chrome = PageChrome.builder(Messages.get("professor.title"),
                        Messages.get("professor.context"), "professor-exams",
                        "/WEB-INF/views/professor/index.jsp")
                .description(Messages.get("professor.description"))
                .build();
        this.professorName = Objects.requireNonNull(professorName, "professorName is required");
        this.sessions = List.copyOf(sessions);
        this.sessionsEmpty = EmptyState.of(Messages.get("professor.empty.title"),
                Messages.get("professor.empty.message"));
        this.countLabel = Messages.count(sessions.size(),
                "professor.count.one", "professor.count.many");
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public String getProfessorName()
    {
        return professorName;
    }

    public List<ProfessorExamRow> getSessions()
    {
        return sessions;
    }

    public EmptyState getSessionsEmpty()
    {
        return sessionsEmpty;
    }

    public String getCountLabel()
    {
        return countLabel;
    }
}
