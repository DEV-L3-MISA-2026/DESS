package com.dess.platform.web.view;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * One module of a program version, with the credits and the prerequisites of
 * its course.
 */
public final class ProgramModuleRow
{
    private final UUID courseId;
    private final String courseCode;
    private final String courseTitle;
    private final int credits;
    private final List<String> prerequisites;

    /**
     * @param courseId course id
     * @param courseCode course code
     * @param courseTitle course title
     * @param credits credits carried by the module
     * @param prerequisites readable prerequisite sentences
     */
    public ProgramModuleRow(UUID courseId, String courseCode, String courseTitle,
                            int credits, List<String> prerequisites)
    {
        this.courseId = Objects.requireNonNull(courseId, "courseId is required");
        this.courseCode = Objects.requireNonNull(courseCode, "courseCode is required");
        this.courseTitle = Objects.requireNonNull(courseTitle, "courseTitle is required");
        this.credits = credits;
        this.prerequisites = List.copyOf(prerequisites);
    }

    public UUID getCourseId()
    {
        return courseId;
    }

    public String getCourseCode()
    {
        return courseCode;
    }

    public String getCourseTitle()
    {
        return courseTitle;
    }

    public int getCredits()
    {
        return credits;
    }

    public List<String> getPrerequisites()
    {
        return prerequisites;
    }

    public boolean isHasPrerequisites()
    {
        return !prerequisites.isEmpty();
    }
}
