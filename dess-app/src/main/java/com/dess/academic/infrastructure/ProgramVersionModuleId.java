package com.dess.academic.infrastructure;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Composite key of a program version module. */
@Embeddable
public class ProgramVersionModuleId implements Serializable
{
    @Column(name = "program_version_id", nullable = false)
    private long programVersionId;

    @Column(name = "course_id", nullable = false)
    private UUID courseId;

    protected ProgramVersionModuleId() {}

    public ProgramVersionModuleId(long programVersionId, UUID courseId)
    {
        this.programVersionId = programVersionId;
        this.courseId = courseId;
    }

    public long getProgramVersionId()
    {
        return programVersionId;
    }

    public UUID getCourseId()
    {
        return courseId;
    }

    @Override
    public boolean equals(Object other)
    {
        if (this == other)
        {
            return true;
        }
        if (!(other instanceof ProgramVersionModuleId that))
        {
            return false;
        }
        return programVersionId == that.programVersionId
                && Objects.equals(courseId, that.courseId);
    }

    @Override
    public int hashCode()
    {
        return Objects.hash(programVersionId, courseId);
    }
}
