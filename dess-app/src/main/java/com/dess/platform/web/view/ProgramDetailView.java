package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.List;
import java.util.Map;

/**
 * Program detail page: versions, their status and the enrollments of the
 * selected version.
 */
public final class ProgramDetailView implements PageView
{
    private final PageChrome chrome;
    private final long programId;
    private final String programCode;
    private final String programName;
    private final Badge programStatus;
    private final List<ProgramVersionRow> versions;
    private final ProgramVersionRow selectedVersion;
    private final List<ProgramEnrollmentRow> enrollments;
    private final List<Option> studentOptions;
    private final boolean canWrite;
    private final Map<String, String> versionForm;
    private final Map<String, String> versionErrors;
    private final Map<String, String> enrollForm;
    private final Map<String, String> enrollErrors;
    private final String versionCountLabel;
    private final String enrollmentCountLabel;
    private final EmptyState versionsEmpty;
    private final EmptyState enrollmentsEmpty;

    /**
     * @param programId program id
     * @param programCode program code
     * @param programName program name
     * @param programActive whether the program accepts new versions
     * @param versions versions of the program
     * @param selectedVersion version open on the page, may be {@code null}
     * @param enrollments enrollments of the selected version
     * @param studentOptions students that may be enrolled
     * @param canWrite whether the account may change versions and enrollments
     * @param versionForm submitted version values
     * @param versionErrors version field errors
     * @param enrollForm submitted enrollment values
     * @param enrollErrors enrollment field errors
     */
    public ProgramDetailView(long programId, String programCode, String programName,
                             boolean programActive, List<ProgramVersionRow> versions,
                             ProgramVersionRow selectedVersion,
                             List<ProgramEnrollmentRow> enrollments,
                             List<Option> studentOptions, boolean canWrite,
                             Map<String, String> versionForm, Map<String, String> versionErrors,
                             Map<String, String> enrollForm, Map<String, String> enrollErrors)
    {
        this.chrome = PageChrome.builder(programCode + " " + programName,
                        Messages.get("academic.context"), "academic",
                        "/WEB-INF/views/academic/programs/detail.jsp")
                .description(Messages.get("academic.programDescription"))
                .breadcrumb(Messages.get("nav.overview"), "/app")
                .section(Messages.get("academic.title"), "/app/academic")
                .writable(canWrite)
                .build();
        this.programId = programId;
        this.programCode = programCode;
        this.programName = programName;
        this.programStatus = Badge.active(programActive);
        this.versions = List.copyOf(versions);
        this.selectedVersion = selectedVersion;
        this.enrollments = List.copyOf(enrollments);
        this.studentOptions = List.copyOf(studentOptions);
        this.canWrite = canWrite;
        this.versionForm = Map.copyOf(versionForm);
        this.versionErrors = Map.copyOf(versionErrors);
        this.enrollForm = Map.copyOf(enrollForm);
        this.enrollErrors = Map.copyOf(enrollErrors);
        this.versionCountLabel = Messages.count(versions.size(),
                "academic.versionCount.one", "academic.versionCount.many");
        this.enrollmentCountLabel = Messages.count(enrollments.size(),
                "academic.programEnrollmentCount.one",
                "academic.programEnrollmentCount.many");
        this.versionsEmpty = EmptyState.of(Messages.get("empty.versions.title"),
                Messages.get("empty.versions.message"));
        this.enrollmentsEmpty = EmptyState.of(
                Messages.get("empty.programEnrollments.title"),
                Messages.get("empty.programEnrollments.message"));
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public long getProgramId()
    {
        return programId;
    }

    public String getProgramCode()
    {
        return programCode;
    }

    public String getProgramName()
    {
        return programName;
    }

    public Badge getProgramStatus()
    {
        return programStatus;
    }

    public List<ProgramVersionRow> getVersions()
    {
        return versions;
    }

    public ProgramVersionRow getSelectedVersion()
    {
        return selectedVersion;
    }

    public List<ProgramEnrollmentRow> getEnrollments()
    {
        return enrollments;
    }

    public List<Option> getStudentOptions()
    {
        return studentOptions;
    }

    public boolean isCanWrite()
    {
        return canWrite;
    }

    public boolean isCanEnroll()
    {
        return canWrite && selectedVersion != null && selectedVersion.isActive();
    }

    public Map<String, String> getVersionForm()
    {
        return versionForm;
    }

    public Map<String, String> getVersionErrors()
    {
        return versionErrors;
    }

    public Map<String, String> getEnrollForm()
    {
        return enrollForm;
    }

    public Map<String, String> getEnrollErrors()
    {
        return enrollErrors;
    }

    public String getVersionCountLabel()
    {
        return versionCountLabel;
    }

    public String getEnrollmentCountLabel()
    {
        return enrollmentCountLabel;
    }

    public EmptyState getVersionsEmpty()
    {
        return versionsEmpty;
    }

    public EmptyState getEnrollmentsEmpty()
    {
        return enrollmentsEmpty;
    }
}
