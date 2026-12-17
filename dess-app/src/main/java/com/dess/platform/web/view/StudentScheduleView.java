package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.List;

/** Student timetable: teaching sessions of the student's class groups. */
public final class StudentScheduleView implements PageView
{
    private final PageChrome chrome;
    private final List<StudentSessionRow> sessions;
    private final EmptyState sessionsEmpty;
    private final String countLabel;

    /**
     * @param sessions teaching sessions, earliest first
     */
    public StudentScheduleView(List<StudentSessionRow> sessions)
    {
        this.chrome = PageChrome.builder(Messages.get("student.schedule.title"),
                        Messages.get("student.context"), "student-schedule",
                        "/WEB-INF/views/student/schedule.jsp")
                .description(Messages.get("student.schedule.description"))
                .breadcrumb(Messages.get("nav.studentOverview"), "/app/student")
                .build();
        this.sessions = List.copyOf(sessions);
        this.sessionsEmpty = EmptyState.of(Messages.get("student.sessions.empty.title"),
                Messages.get("student.sessions.empty.message"));
        this.countLabel = Messages.count(sessions.size(),
                "student.count.sessions.one", "student.count.sessions.many");
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public List<StudentSessionRow> getSessions()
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
