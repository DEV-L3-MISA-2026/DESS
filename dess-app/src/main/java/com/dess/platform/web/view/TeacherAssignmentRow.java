package com.dess.platform.web.view;

import java.util.Objects;

/** One teacher assigned to a course offering, shown on the offering detail page. */
public final class TeacherAssignmentRow
{
    private final long teacherPersonId;
    private final String name;
    private final String email;
    private final String academicRank;
    private final String assignedAt;

    public TeacherAssignmentRow(long teacherPersonId, String name, String email,
                                String academicRank, String assignedAt)
    {
        this.teacherPersonId = teacherPersonId;
        this.name = Objects.requireNonNull(name, "name is required");
        this.email = Objects.requireNonNull(email, "email is required");
        this.academicRank = Objects.requireNonNull(academicRank, "academicRank is required");
        this.assignedAt = Objects.requireNonNull(assignedAt, "assignedAt is required");
    }

    public long getTeacherPersonId() { return teacherPersonId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getAcademicRank() { return academicRank; }
    public String getAssignedAt() { return assignedAt; }
}
