package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Management page for exam sessions. */
public final class ExamSessionsView implements PageView
{
    private final PageChrome chrome;
    private final List<ManagedSessionRow> sessions;
    private final List<Option> selectableSessions;
    private final String query;
    private final Map<String, String> invigilatorForm;
    private final Map<String, String> invigilatorErrors;
    private final Map<String, String> cancelErrors;
    private final Map<String, String> candidatesForm;
    private final Map<String, String> candidatesErrors;
    private final List<Option> teacherOptions;
    private final List<Option> studentOptions;
    private final String countLabel;
    private final EmptyState sessionsEmpty;
    private final EmptyState selectableSessionsEmpty;

    /**
     * @param sessions visible session rows
     * @param selectableSessions every session, as select options
     * @param query current search text
     * @param canWrite whether the account may schedule, update or cancel
     * @param invigilatorForm submitted invigilator values
     * @param invigilatorErrors invigilator field errors
     * @param cancelErrors cancellation errors
     * @param candidatesForm submitted candidate values
     * @param candidatesErrors candidate field errors
     * @param teacherOptions teachers as checkboxes
     * @param studentOptions students as checkboxes
     */
    public ExamSessionsView(List<ManagedSessionRow> sessions,
                            List<Option> selectableSessions,
                            String query,
                            boolean canWrite,
                            Map<String, String> invigilatorForm,
                            Map<String, String> invigilatorErrors,
                            Map<String, String> cancelErrors,
                            Map<String, String> candidatesForm,
                            Map<String, String> candidatesErrors,
                            List<Option> teacherOptions,
                            List<Option> studentOptions)
    {
        this.chrome = PageChrome.builder(Messages.get("examSessions.title"),
                        Messages.get("examSessions.context"), "examinations",
                        "/WEB-INF/views/exam-sessions/index.jsp")
                .description(Messages.get("examSessions.description"))
                .breadcrumb(Messages.get("nav.overview"), "/app")
                .section(Messages.get("nav.examinations"), "/app/examinations")
                .headerAction(Messages.get("examSessions.viewExaminations"),
                        "/app/examinations")
                .writable(canWrite)
                .build();
        this.sessions = List.copyOf(sessions);
        this.selectableSessions = List.copyOf(selectableSessions);
        this.query = Objects.requireNonNull(query, "query is required");
        this.invigilatorForm = Map.copyOf(invigilatorForm);
        this.invigilatorErrors = Map.copyOf(invigilatorErrors);
        this.cancelErrors = Map.copyOf(cancelErrors);
        this.candidatesForm = Map.copyOf(candidatesForm);
        this.candidatesErrors = Map.copyOf(candidatesErrors);
        this.teacherOptions = List.copyOf(teacherOptions);
        this.studentOptions = List.copyOf(studentOptions);
        this.countLabel = Messages.get("examSessions.count", sessions.size(),
                Messages.count(selectableSessions.size(), "examSessions.sessionCount.one",
                        "examSessions.sessionCount.many"));

        if (!query.isBlank())
        {
            this.sessionsEmpty = EmptyState.withAction(
                    Messages.get("empty.examSessions.searchTitle"),
                    Messages.get("empty.examSessions.searchMessage"),
                    Messages.get("examSessions.clearSearch"), "/app/exam-sessions");
        }
        else
        {
            this.sessionsEmpty = EmptyState.of(
                    Messages.get("empty.examSessions.title"),
                    Messages.get("empty.examSessions.message"));
        }

        this.selectableSessionsEmpty = EmptyState.of(
                Messages.get("empty.examSessions.noUpdateTitle"),
                Messages.get("empty.examSessions.noUpdateMessage"));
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

    public List<Option> getSelectableSessions()
    {
        return selectableSessions;
    }

    public String getQuery()
    {
        return query;
    }

    public Map<String, String> getInvigilatorForm()
    {
        return invigilatorForm;
    }

    public Map<String, String> getInvigilatorErrors()
    {
        return invigilatorErrors;
    }

    public Map<String, String> getCancelErrors()
    {
        return cancelErrors;
    }

    public Map<String, String> getCandidatesForm()
    {
        return candidatesForm;
    }

    public Map<String, String> getCandidatesErrors()
    {
        return candidatesErrors;
    }

    public List<Option> getTeacherOptions()
    {
        return teacherOptions;
    }

    public List<Option> getStudentOptions()
    {
        return studentOptions;
    }

    public String getCountLabel()
    {
        return countLabel;
    }

    public EmptyState getSessionsEmpty()
    {
        return sessionsEmpty;
    }

    public EmptyState getSelectableSessionsEmpty()
    {
        return selectableSessionsEmpty;
    }
}
