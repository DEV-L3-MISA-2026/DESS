package com.dess.platform.web.view;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * View model for the course offering detail page: offering info, its groups,
 * its teachers and its teaching sessions.
 */
public final class CourseOfferingDetailView implements PageView
{
    private final PageChrome chrome;
    private final UUID offeringId;
    private final String courseCode;
    private final String courseTitle;
    private final long academicPeriodId;
    private final List<GroupAssignmentRow> groups;
    private final List<TeacherAssignmentRow> teachers;
    private final List<TeachingSessionRow> sessions;
    private final boolean canWrite;
    private final Map<String, String> sessionForm;
    private final Map<String, String> sessionErrors;
    private final Map<String, String> teacherForm;
    private final Map<String, String> teacherErrors;
    private final Map<String, String> groupForm;
    private final Map<String, String> groupErrors;
    private final String sessionCountLabel;
    private final EmptyState sessionsEmpty;
    private final String teacherCountLabel;
    private final EmptyState teachersEmpty;
    private final String groupCountLabel;
    private final EmptyState groupsEmpty;

    public CourseOfferingDetailView(UUID offeringId, String courseCode, String courseTitle,
                                    long academicPeriodId,
                                    List<GroupAssignmentRow> groups,
                                    List<TeacherAssignmentRow> teachers,
                                    List<TeachingSessionRow> sessions, boolean canWrite,
                                    Map<String, String> sessionForm,
                                    Map<String, String> sessionErrors,
                                    Map<String, String> teacherForm,
                                    Map<String, String> teacherErrors,
                                    Map<String, String> groupForm,
                                    Map<String, String> groupErrors)
    {
        this.chrome = PageChrome.builder("Offering detail", "Academic", "academic",
                        "/WEB-INF/views/academic/offerings/detail.jsp")
                .description("One course offering, its groups, its teachers and "
                        + "its teaching sessions.")
                .breadcrumb("Offerings", "/app/academic/offerings")
                .section("Detail", "/app/academic/offerings?action=detail")
                .writable(canWrite)
                .build();
        this.offeringId = offeringId;
        this.courseCode = courseCode;
        this.courseTitle = courseTitle;
        this.academicPeriodId = academicPeriodId;
        this.groups = List.copyOf(groups);
        this.teachers = List.copyOf(teachers);
        this.sessions = List.copyOf(sessions);
        this.canWrite = canWrite;
        this.sessionForm = Map.copyOf(sessionForm);
        this.sessionErrors = Map.copyOf(sessionErrors);
        this.teacherForm = Map.copyOf(teacherForm);
        this.teacherErrors = Map.copyOf(teacherErrors);
        this.groupForm = Map.copyOf(groupForm);
        this.groupErrors = Map.copyOf(groupErrors);
        this.sessionCountLabel = Views.count(sessions.size(), "session", "sessions") + ".";
        this.sessionsEmpty = EmptyState.of("No session yet.",
                "Schedule the first teaching session for this offering.");
        this.teacherCountLabel = Views.count(teachers.size(), "teacher", "teachers") + ".";
        this.teachersEmpty = EmptyState.of("No teacher assigned yet.",
                "Assign a professor to teach this offering.");
        this.groupCountLabel = Views.count(groups.size(), "group", "groups") + ".";
        this.groupsEmpty = EmptyState.of("No group assigned yet.",
                "Assign a student group to this offering.");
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

    public List<GroupAssignmentRow> getGroups()
    {
        return groups;
    }

    public List<TeacherAssignmentRow> getTeachers()
    {
        return teachers;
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

    public Map<String, String> getTeacherForm()
    {
        return teacherForm;
    }

    public Map<String, String> getTeacherErrors()
    {
        return teacherErrors;
    }

    public String getTeacherCountLabel()
    {
        return teacherCountLabel;
    }

    public EmptyState getTeachersEmpty()
    {
        return teachersEmpty;
    }

    public Map<String, String> getGroupForm()
    {
        return groupForm;
    }

    public Map<String, String> getGroupErrors()
    {
        return groupErrors;
    }

    public String getGroupCountLabel()
    {
        return groupCountLabel;
    }

    public EmptyState getGroupsEmpty()
    {
        return groupsEmpty;
    }
}
