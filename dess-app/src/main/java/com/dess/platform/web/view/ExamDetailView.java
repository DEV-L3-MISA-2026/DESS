package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.List;

/**
 * Exam summary with its sessions.
 *
 * <p>Pending professor session requests for this assessment are listed
 * with its sessions, for accounts that may decide them and inside their
 * scope. The decision itself happens in the requested session detail.</p>
 */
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
    private final boolean showRequests;
    private final List<SessionRequestRow> pendingRequests;
    private final String pendingCountLabel;
    private String courseId = "";
    private String studentGroupId = "";
    private String typeValue = "";
    private String durationMinutes = "";
    private List<Option> groupOptions = List.of();
    private List<Option> typeOptions = List.of();

    public ExamDetailView(String assessmentId, String title, String courseLabel,
                          String groupLabel, String typeLabel, String durationLabel,
                          String maximumScoreLabel, boolean active,
                          List<ManagedSessionRow> sessions, boolean canWrite)
    {
        this(assessmentId, title, courseLabel, groupLabel, typeLabel,
                durationLabel, maximumScoreLabel, active, sessions, canWrite,
                false, List.of());
    }

    public ExamDetailView(String assessmentId, String title, String courseLabel,
                          String groupLabel, String typeLabel, String durationLabel,
                          String maximumScoreLabel, boolean active,
                          List<ManagedSessionRow> sessions, boolean canWrite,
                          boolean showRequests,
                          List<SessionRequestRow> pendingRequests)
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
        this.showRequests = showRequests;
        this.pendingRequests = List.copyOf(pendingRequests);
        this.pendingCountLabel = Messages.count(this.pendingRequests.size(),
                "sessionRequests.pendingCount.one",
                "sessionRequests.pendingCount.many");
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
    public boolean isShowRequests() { return showRequests; }
    public List<SessionRequestRow> getPendingRequests()
    {
        return pendingRequests;
    }
    /** Edit form values, filled by the servlet for the detail page. */
    public ExamDetailView withEdit(String courseId, String studentGroupId,
                                   String typeValue, String durationMinutes,
                                   List<Option> groupOptions,
                                   List<Option> typeOptions)
    {
        this.courseId = courseId == null ? "" : courseId;
        this.studentGroupId = studentGroupId == null ? "" : studentGroupId;
        this.typeValue = typeValue == null ? "" : typeValue;
        this.durationMinutes = durationMinutes == null ? "" : durationMinutes;
        this.groupOptions = groupOptions == null ? List.of()
                : List.copyOf(groupOptions);
        this.typeOptions = typeOptions == null ? List.of()
                : List.copyOf(typeOptions);
        return this;
    }

    public String getCourseId() { return courseId; }
    public String getStudentGroupId() { return studentGroupId; }
    public String getTypeValue() { return typeValue; }
    public String getDurationMinutes() { return durationMinutes; }
    public List<Option> getGroupOptions() { return groupOptions; }
    public List<Option> getTypeOptions() { return typeOptions; }
    public int getPendingCount() { return pendingRequests.size(); }
    public String getPendingCountLabel() { return pendingCountLabel; }
}
