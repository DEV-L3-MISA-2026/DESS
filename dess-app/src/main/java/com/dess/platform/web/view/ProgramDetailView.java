package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.List;
import java.util.Map;

/**
 * Program detail page: versions, curriculum, enrollments and the forms that
 * change them.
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
    private final List<ProgramModuleRow> modules;
    private final long totalCredits;
    private final List<ProgramEnrollmentRow> enrollments;
    private final List<Option> studentOptions;
    private final List<Option> courseOptions;
    private final List<Option> periodOptions;
    private final boolean canWrite;
    private final Map<String, String> versionForm;
    private final Map<String, String> versionErrors;
    private final Map<String, String> creditForm;
    private final Map<String, String> creditErrors;
    private final Map<String, String> moduleForm;
    private final Map<String, String> moduleErrors;
    private final Map<String, String> enrollForm;
    private final Map<String, String> enrollErrors;
    private final String versionCountLabel;
    private final String moduleCountLabel;
    private final String enrollmentCountLabel;
    private final EmptyState versionsEmpty;
    private final EmptyState modulesEmpty;
    private final EmptyState enrollmentsEmpty;

    /**
     * @param programId program id
     * @param programCode program code
     * @param programName program name
     * @param programActive whether the program accepts new versions
     * @param versions versions of the program
     * @param selectedVersion version open on the page, may be {@code null}
     * @param modules modules of the selected version
     * @param totalCredits sum of the module credits
     * @param enrollments enrollments of the selected version
     * @param studentOptions students that may be enrolled
     * @param courseOptions courses that may be added as modules
     * @param canWrite whether the account may change versions and enrollments
     * @param versionForm submitted version values
     * @param versionErrors version field errors
     * @param creditForm submitted credit-range values
     * @param creditErrors credit-range field errors
     * @param moduleForm submitted module values
     * @param moduleErrors module field errors
     * @param enrollForm submitted enrollment values
     * @param enrollErrors enrollment field errors
     */
    public ProgramDetailView(long programId, String programCode, String programName,
                             boolean programActive, List<ProgramVersionRow> versions,
                             ProgramVersionRow selectedVersion,
                             List<ProgramModuleRow> modules, long totalCredits,
                             List<ProgramEnrollmentRow> enrollments,
                             List<Option> studentOptions, List<Option> courseOptions,
                             boolean canWrite,
                             Map<String, String> versionForm, Map<String, String> versionErrors,
                             Map<String, String> creditForm, Map<String, String> creditErrors,
                             Map<String, String> moduleForm, Map<String, String> moduleErrors,
                             Map<String, String> enrollForm, Map<String, String> enrollErrors)
    {
        this(programId, programCode, programName, programActive, versions, selectedVersion,
                modules, totalCredits, enrollments, studentOptions, courseOptions, List.of(),
                canWrite, versionForm, versionErrors, creditForm, creditErrors, moduleForm,
                moduleErrors, enrollForm, enrollErrors);
    }

    /**
     * @param periodOptions existing academic periods a new version can be created for
     */
    public ProgramDetailView(long programId, String programCode, String programName,
                             boolean programActive, List<ProgramVersionRow> versions,
                             ProgramVersionRow selectedVersion,
                             List<ProgramModuleRow> modules, long totalCredits,
                             List<ProgramEnrollmentRow> enrollments,
                             List<Option> studentOptions, List<Option> courseOptions,
                             List<Option> periodOptions,
                             boolean canWrite,
                             Map<String, String> versionForm, Map<String, String> versionErrors,
                             Map<String, String> creditForm, Map<String, String> creditErrors,
                             Map<String, String> moduleForm, Map<String, String> moduleErrors,
                             Map<String, String> enrollForm, Map<String, String> enrollErrors)
    {
        this.periodOptions = List.copyOf(periodOptions);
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
        this.modules = List.copyOf(modules);
        this.totalCredits = totalCredits;
        this.enrollments = List.copyOf(enrollments);
        this.studentOptions = List.copyOf(studentOptions);
        this.courseOptions = List.copyOf(courseOptions);
        this.canWrite = canWrite;
        this.versionForm = Map.copyOf(versionForm);
        this.versionErrors = Map.copyOf(versionErrors);
        this.creditForm = Map.copyOf(creditForm);
        this.creditErrors = Map.copyOf(creditErrors);
        this.moduleForm = Map.copyOf(moduleForm);
        this.moduleErrors = Map.copyOf(moduleErrors);
        this.enrollForm = Map.copyOf(enrollForm);
        this.enrollErrors = Map.copyOf(enrollErrors);
        this.versionCountLabel = Messages.count(versions.size(),
                "academic.versionCount.one", "academic.versionCount.many");
        this.moduleCountLabel = Messages.count(modules.size(),
                "academic.moduleCount.one", "academic.moduleCount.many");
        this.enrollmentCountLabel = Messages.count(enrollments.size(),
                "academic.programEnrollmentCount.one",
                "academic.programEnrollmentCount.many");
        this.versionsEmpty = EmptyState.of(Messages.get("empty.versions.title"),
                Messages.get("empty.versions.message"));
        this.modulesEmpty = EmptyState.of(Messages.get("empty.modules.title"),
                Messages.get("empty.modules.message"));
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

    public List<ProgramModuleRow> getModules()
    {
        return modules;
    }

    public String getTotalCreditsLabel()
    {
        return Messages.get("academic.totalCredits", totalCredits);
    }

    public long getTotalCredits()
    {
        return totalCredits;
    }

    public String getCurriculumTitle()
    {
        return selectedVersion == null ? Messages.get("academic.curriculumLabel")
                : Messages.get("academic.curriculum", selectedVersion.getCode());
    }

    public String getDeclaredRangeLabel()
    {
        return selectedVersion == null ? ""
                : Messages.get("academic.declaredRange", selectedVersion.getCreditsLabel());
    }

    public String getEnrollmentsTitle()
    {
        return selectedVersion == null ? Messages.get("academic.programEnrollmentsLabel")
                : Messages.get("academic.programEnrollments", selectedVersion.getCode());
    }

    public String getModuleCountLabel()
    {
        return moduleCountLabel;
    }

    public List<ProgramEnrollmentRow> getEnrollments()
    {
        return enrollments;
    }

    public List<Option> getStudentOptions()
    {
        return studentOptions;
    }

    public List<Option> getPeriodOptions()
    {
        return periodOptions;
    }

    public List<Option> getCourseOptions()
    {
        return courseOptions;
    }

    public boolean isCanWrite()
    {
        return canWrite;
    }

    public boolean isCanEnroll()
    {
        return canWrite && selectedVersion != null && selectedVersion.isActive();
    }

    public boolean isCanManageCurriculum()
    {
        return canWrite && selectedVersion != null && !selectedVersion.isArchived();
    }

    public Map<String, String> getVersionForm()
    {
        return versionForm;
    }

    public Map<String, String> getVersionErrors()
    {
        return versionErrors;
    }

    public Map<String, String> getCreditForm()
    {
        return creditForm;
    }

    public Map<String, String> getCreditErrors()
    {
        return creditErrors;
    }

    /**
     * @return the minimum credits to show, preferring a submitted value
     */
    public String getCreditMinValue()
    {
        if (creditForm.containsKey("minCredits"))
        {
            return creditForm.get("minCredits");
        }
        return selectedVersion == null ? "0" : String.valueOf(selectedVersion.getMinCredits());
    }

    /**
     * @return the maximum credits to show, preferring a submitted value
     */
    public String getCreditMaxValue()
    {
        if (creditForm.containsKey("maxCredits"))
        {
            return creditForm.get("maxCredits");
        }
        if (selectedVersion == null || selectedVersion.getMaxCredits() == null)
        {
            return "";
        }
        return String.valueOf(selectedVersion.getMaxCredits());
    }

    public Map<String, String> getModuleForm()
    {
        return moduleForm;
    }

    public Map<String, String> getModuleErrors()
    {
        return moduleErrors;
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

    public EmptyState getModulesEmpty()
    {
        return modulesEmpty;
    }

    public EmptyState getEnrollmentsEmpty()
    {
        return enrollmentsEmpty;
    }
}
