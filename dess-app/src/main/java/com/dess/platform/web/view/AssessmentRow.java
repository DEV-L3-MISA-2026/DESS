package com.dess.platform.web.view;

import java.util.Objects;

/** One assessment definition row on the assessments page. */
public final class AssessmentRow
{
    private final String id;
    private final String title;
    private final String courseId;
    private final String course;
    private final String studentGroupId;
    private final String studentGroup;
    private final String typeValue;
    private final String type;
    private final String maximumScore;
    private final String durationMinutes;
    private final String duration;
    private final boolean active;
    private final Badge status;
    private final String createdAt;
    private final String eligibilityHref;
    private final String retakeOfTitle;
    private final String courseCode;
    private final String hierarchyLabel;
    private final String teachingUnit;

    /**
     * @param id assessment id, used by the row actions
     * @param title assessment title
     * @param courseId course id, used to prefill the edit dialog
     * @param course course label, or an explicit unknown label
     * @param studentGroupId class group id, empty when none, used to prefill
     *                       the edit dialog
     * @param studentGroup class group label, or an explicit no-group label
     * @param typeValue assessment type code, used to prefill the edit dialog
     * @param type assessment type label
     * @param maximumScore highest score, as plain text
     * @param durationMinutes duration in whole minutes, as plain text
     * @param duration duration label, for example {@code 90 min}
     * @param active whether the assessment still accepts new results
     * @param createdAt creation time, formatted for display
     * @param eligibilityHref application-relative eligibility page link,
     *                        keeping the list filters
     */
    public AssessmentRow(String id, String title, String courseId, String course,
                         String studentGroupId, String studentGroup,
                         String typeValue, String type, String maximumScore,
                         String durationMinutes, String duration, boolean active,
                         String createdAt, String eligibilityHref)
    {
        this(id, title, courseId, course, studentGroupId, studentGroup, typeValue, type,
                maximumScore, durationMinutes, duration, active, createdAt, eligibilityHref,
                "");
    }

    /**
     * Row that may be a retake.
     *
     * @param retakeOfTitle title of the retaken assessment, or empty for a normal one
     */
    public AssessmentRow(String id, String title, String courseId, String course,
                         String studentGroupId, String studentGroup,
                         String typeValue, String type, String maximumScore,
                         String durationMinutes, String duration, boolean active,
                         String createdAt, String eligibilityHref, String retakeOfTitle)
    {
        this.retakeOfTitle = Objects.requireNonNull(retakeOfTitle, "retakeOfTitle is required");
        this.id = Objects.requireNonNull(id, "id is required");
        this.title = Objects.requireNonNull(title, "title is required");
        this.courseId = Objects.requireNonNull(courseId, "courseId is required");
        this.course = Objects.requireNonNull(course, "course is required");
        this.studentGroupId = Objects.requireNonNull(studentGroupId,
                "studentGroupId is required");
        this.studentGroup = Objects.requireNonNull(studentGroup,
                "studentGroup is required");
        this.typeValue = Objects.requireNonNull(typeValue, "typeValue is required");
        this.type = Objects.requireNonNull(type, "type is required");
        this.maximumScore = Objects.requireNonNull(maximumScore,
                "maximumScore is required");
        this.durationMinutes = Objects.requireNonNull(durationMinutes,
                "durationMinutes is required");
        this.duration = Objects.requireNonNull(duration, "duration is required");
        this.active = active;
        this.status = Badge.assessment(active);
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
        this.eligibilityHref = Objects.requireNonNull(eligibilityHref,
                "eligibilityHref is required");
        this.courseCode = "";
        this.hierarchyLabel = "";
        this.teachingUnit = "";
    }

    /** Row with the course code apart and its hierarchy group label. */
    public AssessmentRow(String id, String title, String courseId, String course,
                         String studentGroupId, String studentGroup,
                         String typeValue, String type, String maximumScore,
                         String durationMinutes, String duration, boolean active,
                         String createdAt, String eligibilityHref,
                         String retakeOfTitle, String courseCode,
                         String hierarchyLabel)
    {
        this(id, title, courseId, course, studentGroupId, studentGroup,
                typeValue, type, maximumScore, durationMinutes, duration,
                active, createdAt, eligibilityHref, retakeOfTitle, courseCode,
                hierarchyLabel, "");
    }

    /** Row with ECUE code, hierarchy and UE parent short label. */
    public AssessmentRow(String id, String title, String courseId, String course,
                         String studentGroupId, String studentGroup,
                         String typeValue, String type, String maximumScore,
                         String durationMinutes, String duration, boolean active,
                         String createdAt, String eligibilityHref,
                         String retakeOfTitle, String courseCode,
                         String hierarchyLabel, String teachingUnit)
    {
        this.retakeOfTitle = Objects.requireNonNull(retakeOfTitle, "retakeOfTitle is required");
        this.id = Objects.requireNonNull(id, "id is required");
        this.title = Objects.requireNonNull(title, "title is required");
        this.courseId = Objects.requireNonNull(courseId, "courseId is required");
        this.course = Objects.requireNonNull(course, "course is required");
        this.studentGroupId = Objects.requireNonNull(studentGroupId,
                "studentGroupId is required");
        this.studentGroup = Objects.requireNonNull(studentGroup,
                "studentGroup is required");
        this.typeValue = Objects.requireNonNull(typeValue, "typeValue is required");
        this.type = Objects.requireNonNull(type, "type is required");
        this.maximumScore = Objects.requireNonNull(maximumScore,
                "maximumScore is required");
        this.durationMinutes = Objects.requireNonNull(durationMinutes,
                "durationMinutes is required");
        this.duration = Objects.requireNonNull(duration, "duration is required");
        this.active = active;
        this.status = Badge.assessment(active);
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
        this.eligibilityHref = Objects.requireNonNull(eligibilityHref,
                "eligibilityHref is required");
        this.courseCode = courseCode == null ? "" : courseCode;
        this.hierarchyLabel = hierarchyLabel == null ? "" : hierarchyLabel;
        this.teachingUnit = teachingUnit == null ? "" : teachingUnit;
    }

    /** UE parent short label of the ECUE, empty outside university. */
    public String getTeachingUnit()
    {
        return teachingUnit;
    }

    /** Row without a class group. */
    public AssessmentRow(String id, String title, String courseId, String course,
                         String typeValue, String type, String maximumScore,
                         String durationMinutes, String duration, boolean active,
                         String createdAt, String eligibilityHref)
    {
        this(id, title, courseId, course, "", "No group", typeValue, type,
                maximumScore, durationMinutes, duration, active, createdAt,
                eligibilityHref);
    }

    public String getId()
    {
        return id;
    }

    /** @return the retaken assessment's title, or empty for a normal assessment */
    public String getRetakeOfTitle()
    {
        return retakeOfTitle;
    }

    public boolean isRetake()
    {
        return !retakeOfTitle.isEmpty();
    }

    public String getTitle()
    {
        return title;
    }

    public String getCourseId()
    {
        return courseId;
    }

    public String getCourse()
    {
        return course;
    }

    public String getStudentGroupId()
    {
        return studentGroupId;
    }

    public String getStudentGroup()
    {
        return studentGroup;
    }

    public String getTypeValue()
    {
        return typeValue;
    }

    public String getType()
    {
        return type;
    }

    public String getMaximumScore()
    {
        return maximumScore;
    }

    public String getDurationMinutes()
    {
        return durationMinutes;
    }

    public String getDuration()
    {
        return duration;
    }

    public boolean isActive()
    {
        return active;
    }

    public Badge getStatus()
    {
        return status;
    }

    public String getCreatedAt()
    {
        return createdAt;
    }

    public String getEligibilityHref()
    {
        return eligibilityHref;
    }

    public String getCourseCode()
    {
        return courseCode;
    }

    /** Hierarchy path shown once as the group heading of the card list. */
    public String getHierarchyLabel()
    {
        return hierarchyLabel;
    }
}
