package com.dess.academic.infrastructure;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** JPA mapping of the program_version_module table. */
@Entity
@Table(name = "program_version_module")
public class ProgramVersionModuleEntity
{
    @EmbeddedId
    private ProgramVersionModuleId id;

    @Column(name = "credits", nullable = false)
    private int credits;

    protected ProgramVersionModuleEntity() {}

    public ProgramVersionModuleEntity(long programVersionId, UUID courseId, int credits)
    {
        this.id = new ProgramVersionModuleId(programVersionId, courseId);
        this.credits = credits;
    }

    public long getProgramVersionId()
    {
        return id.getProgramVersionId();
    }

    public UUID getCourseId()
    {
        return id.getCourseId();
    }

    public int getCredits()
    {
        return credits;
    }
}
