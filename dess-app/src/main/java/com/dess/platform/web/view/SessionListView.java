package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Read-only list of exam sessions with search, per-row actions and
 * cancellation. Creation lives in the step-by-step wizard; this page only
 * shows what the booking service confirmed.
 */
public final class SessionListView implements PageView
{
    private final PageChrome chrome;
    private final List<ManagedSessionRow> sessions;
    private final String query;
    private final Map<String, String> cancelErrors;
    private final String countLabel;
    private final EmptyState sessionsEmpty;
    private final String status;
    private final String period;
    private final String roomId;
    private final String assessmentId;
    private final List<Option> roomOptions;
    private final List<Option> assessmentOptions;
    private final int pageNumber;
    private final int pageCount;
    private final int filteredTotal;
    private String roomLabel = "";
    private String assessmentLabel = "";
    private String filterLevel = "";
    private String filterSemester = "";
    private String filterTeachingUnit = "";
    private String filterTeachingUnitLabel = "";
    private String filterUnit = "";
    private String filterUnitLabel = "";
    private String periodLabel = "";
    private String filterCourse = "";
    private String filterCourseLabel = "";

    /**
     * @param sessions visible session rows
     * @param query current search text
     * @param canWrite whether the account may cancel a session
     * @param cancelErrors cancellation errors, empty on a first visit
     * @param totalSessions sessions before the search filter
     */
    public SessionListView(List<ManagedSessionRow> sessions,
                           String query,
                           boolean canWrite,
                           Map<String, String> cancelErrors,
                           int totalSessions)
    {
        this(sessions, query, canWrite, cancelErrors, totalSessions, "active", "all",
                "", "", List.of(), List.of(), 1, 1, sessions.size());
    }

    public SessionListView(List<ManagedSessionRow> sessions, String query, boolean canWrite,
                           Map<String, String> cancelErrors, int totalSessions,
                           String status, String period, String roomId, String assessmentId,
                           List<Option> roomOptions, List<Option> assessmentOptions,
                           int pageNumber, int pageCount, int filteredTotal)
    {
        this.chrome = PageChrome.builder(Messages.get("examSessions.listTitle"),
                        Messages.get("examSessions.context"), "examinations",
                        "/WEB-INF/views/exam-sessions/sessions.jsp")
                .description(Messages.get("examSessions.description"))
                .breadcrumb(Messages.get("nav.overview"), "/app")
                .section(Messages.get("nav.examinations"), "/app/exam-sessions")
                .writable(canWrite)
                .build();
        this.sessions = List.copyOf(sessions);
        this.query = Objects.requireNonNull(query, "query is required");
        this.cancelErrors = Map.copyOf(cancelErrors);
        this.countLabel = Messages.get("examSessions.count", sessions.size(),
                Messages.count(totalSessions, "examSessions.sessionCount.one",
                        "examSessions.sessionCount.many"));

        this.status = status == null ? "active" : status;
        this.period = period == null ? "all" : period;
        this.roomId = roomId == null ? "" : roomId;
        this.assessmentId = assessmentId == null ? "" : assessmentId;
        this.roomOptions = List.copyOf(roomOptions);
        this.assessmentOptions = List.copyOf(assessmentOptions);
        this.pageNumber = Math.max(1, pageNumber);
        this.pageCount = Math.max(1, pageCount);
        this.filteredTotal = filteredTotal;
        if (!query.isBlank() || !"active".equals(this.status) || !"all".equals(this.period)
                || !this.roomId.isBlank() || !this.assessmentId.isBlank())
        {
            this.sessionsEmpty = EmptyState.withAction(
                    Messages.get("empty.examSessions.searchTitle"),
                    Messages.get("empty.examSessions.searchMessage"),
                    Messages.get("examSessions.clearSearch"), "/app/exam-sessions/sessions");
        }
        else
        {
            this.sessionsEmpty = EmptyState.withAction(
                    Messages.get("empty.examSessions.title"),
                    Messages.get("empty.examSessions.message"),
                    Messages.get("examSessions.planSession"),
                    "/app/exam-sessions/schedule");
        }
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

    public String getQuery()
    {
        return query;
    }

    public Map<String, String> getCancelErrors()
    {
        return cancelErrors;
    }

    public String getCountLabel()
    {
        return countLabel;
    }

    public EmptyState getSessionsEmpty()
    {
        return sessionsEmpty;
    }

    public String getStatus() { return status; }
    public String getPeriod() { return period; }
    public String getRoomId() { return roomId; }
    public String getAssessmentId() { return assessmentId; }
    public List<Option> getRoomOptions() { return roomOptions; }
    public List<Option> getAssessmentOptions() { return assessmentOptions; }
    public int getPageNumber() { return pageNumber; }
    public int getPageCount() { return pageCount; }
    public int getFilteredTotal() { return filteredTotal; }
    public String getRoomLabel() { return roomLabel; }
    public String getAssessmentLabel() { return assessmentLabel; }

    /** Selected filter labels for the search chips, ids stay posted. */
    public SessionListView withFilterLabels(String roomLabel,
                                            String assessmentLabel)
    {
        this.roomLabel = roomLabel == null ? "" : roomLabel;
        this.assessmentLabel = assessmentLabel == null ? "" : assessmentLabel;
        return this;
    }
    public String getFilterLevel() { return filterLevel; }
    public String getFilterSemester() { return filterSemester; }
    public String getFilterTeachingUnit() { return filterTeachingUnit; }
    public String getFilterTeachingUnitLabel() { return filterTeachingUnitLabel; }
    public String getFilterUnit() { return filterUnit; }
    public String getFilterUnitLabel() { return filterUnitLabel; }
    public String getPeriodLabel() { return periodLabel; }
    public String getFilterCourse() { return filterCourse; }
    public String getFilterCourseLabel() { return filterCourseLabel; }
    public SessionListView withExtraFilters(String level, String semester,
            String teachingUnit, String teachingUnitLabel, String unit,
            String unitLabel, String period, String course, String courseLabel)
    {
        this.filterLevel = level == null ? "" : level;
        this.filterSemester = semester == null ? "" : semester;
        this.filterTeachingUnit = teachingUnit == null ? "" : teachingUnit;
        this.filterTeachingUnitLabel = teachingUnitLabel == null ? ""
                : teachingUnitLabel;
        this.filterUnit = unit == null ? "" : unit;
        this.filterUnitLabel = unitLabel == null ? "" : unitLabel;
        this.periodLabel = period == null ? "" : period;
        this.filterCourse = course == null ? "" : course;
        this.filterCourseLabel = courseLabel == null ? "" : courseLabel;
        return this;
    }
    public boolean isHasPreviousPage() { return pageNumber > 1; }
    public boolean isHasNextPage() { return pageNumber < pageCount; }
}
