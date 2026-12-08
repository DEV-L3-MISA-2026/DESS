package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * View model for the course offering detail page: offering info and its
 * teaching sessions.
 */
public final class CourseOfferingDetailView implements PageView
{
    private final PageChrome chrome;
    private final UUID offeringId;
    private final String courseCode;
    private final String courseTitle;
    private final long academicPeriodId;
    private final List<String> groupIds;
    private final List<TeachingSessionRow> sessions;
    private final boolean canWrite;
    private final Map<String, String> sessionForm;
    private final Map<String, String> sessionErrors;
    private final String sessionCountLabel;
    private final EmptyState sessionsEmpty;

    public CourseOfferingDetailView(UUID offeringId, String courseCode, String courseTitle,
                                    long academicPeriodId, List<String> groupIds,
                                    List<TeachingSessionRow> sessions, boolean canWrite,
                                    Map<String, String> sessionForm,
                                    Map<String, String> sessionErrors)
    {
        this.chrome = PageChrome.builder("Offering detail", "Academic", "academic",
                        "/WEB-INF/views/academic/offerings/detail.jsp")
                .description("One course offering and its teaching sessions.")
                .breadcrumb("Offerings", "/app/academic/offerings")
                .section("Detail", "/app/academic/offerings?action=detail")
                .writable(canWrite)
                .build();
        this.offeringId = offeringId;
        this.courseCode = courseCode;
        this.courseTitle = courseTitle;
        this.academicPeriodId = academicPeriodId;
        this.groupIds = List.copyOf(groupIds);
        this.sessions = List.copyOf(sessions);
        this.canWrite = canWrite;
        this.sessionForm = Map.copyOf(sessionForm);
        this.sessionErrors = Map.copyOf(sessionErrors);
        this.sessionCountLabel = Messages.count(sessions.size(),
                "academic.sessionCount.one", "academic.sessionCount.many");
        this.sessionsEmpty = EmptyState.of("No session yet.",
                "Schedule the first teaching session for this offering.");
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public UUID getOfferingId()
    {
        return offeringId;
    }

    public String getCourseCode()
    {
        return courseCode;
    }

    public String getCourseTitle()
    {
        return courseTitle;
    }

    public long getAcademicPeriodId()
    {
        return academicPeriodId;
    }

    public List<String> getGroupIds()
    {
        return groupIds;
    }

    public List<TeachingSessionRow> getSessions()
    {
        return sessions;
    }

    public boolean isCanWrite()
    {
        return canWrite;
    }

    public Map<String, String> getSessionForm()
    {
        return sessionForm;
    }

    public Map<String, String> getSessionErrors()
    {
        return sessionErrors;
    }

    public String getSessionCountLabel()
    {
        return sessionCountLabel;
    }

    public EmptyState getSessionsEmpty()
    {
        return sessionsEmpty;
    }
}
