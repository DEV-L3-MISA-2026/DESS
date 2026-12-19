package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.List;

/** Read-only exam summary with its sessions. Definitions stay untouched. */
public final class ExamDetailView implements PageView
{
    private final PageChrome chrome;
    private final String assessmentId;
    private final String title;
    private final String courseLabel;
    private final String groupLabel;
    private final String typeLabel;
    private final String durationLabel;
    private final String maximumScoreLabel;
    private final boolean active;
    private final List<ManagedSessionRow> sessions;

    public ExamDetailView(String assessmentId, String title, String courseLabel,
                          String groupLabel, String typeLabel, String durationLabel,
                          String maximumScoreLabel, boolean active,
                          List<ManagedSessionRow> sessions, boolean canWrite)
    {
        this.chrome = PageChrome.builder(Messages.get("examSessions.examDetail"),
                        Messages.get("examSessions.context"), "examinations",
                        "/WEB-INF/views/exam-sessions/exam-detail.jsp")
                .description(title)
                .breadcrumb(Messages.get("nav.overview"), "/app")
                .section(Messages.get("examSessions.title"), "/app/exam-sessions")
                .writable(canWrite)
                .build();
        this.assessmentId = assessmentId;
        this.title = title;
        this.courseLabel = courseLabel == null ? "" : courseLabel;
        this.groupLabel = groupLabel == null ? "" : groupLabel;
        this.typeLabel = typeLabel == null ? "" : typeLabel;
        this.durationLabel = durationLabel == null ? "" : durationLabel;
        this.maximumScoreLabel = maximumScoreLabel == null ? "" : maximumScoreLabel;
        this.active = active;
        this.sessions = List.copyOf(sessions);
    }

    @Override public PageChrome getChrome() { return chrome; }
    public String getAssessmentId() { return assessmentId; }
    public String getTitle() { return title; }
    public String getCourseLabel() { return courseLabel; }
    public String getGroupLabel() { return groupLabel; }
    public String getTypeLabel() { return typeLabel; }
    public String getDurationLabel() { return durationLabel; }
    public String getMaximumScoreLabel() { return maximumScoreLabel; }
    public boolean isActive() { return active; }
    public List<ManagedSessionRow> getSessions() { return sessions; }
}
