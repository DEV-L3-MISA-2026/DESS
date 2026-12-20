package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.List;
import java.util.Map;

/**
 * Assessment definitions: filtered list and essential corrections.
 *
 * <p>An assessment is created by the professor assigned to the course, in
 * My courses. This page lists what exists, links to detail, sessions and
 * eligibility, and keeps only the correction dialog: edit, deactivate or
 * reactivate. Accounts without the write permission see the list and the
 * filters only. When a correction fails, the dialog reopens with the
 * entered values and the field errors.</p>
 */
public final class AssessmentsView implements PageView
{
    private final PageChrome chrome;
    private final List<AssessmentRow> assessments;
    private final boolean hasCourses;
    private final String filterCourseLabel;
    private final String selectedEditCourseLabel;
    private final List<Option> editGroupOptions;
    private final List<Option> groupFilterOptions;
    private final List<Option> typeFilterOptions;
    private final List<Option> editTypeOptions;
    private final Map<String, String> editForm;
    private final Map<String, String> editErrors;
    private final String filterType;
    private final String filterCourse;
    private final String filterGroup;
    private String countLabel;
    private String filterGroupLabel = "";
    private String filterLevel = "";
    private String filterSemester = "";
    private String filterTeachingUnit = "";
    private String filterTeachingUnitLabel = "";
    private String filterUnit = "";
    private String filterUnitLabel = "";
    private String periodLabel = "";
    private int pageNumber = 1;
    private int pageCount = 1;
    private int totalCount;
    private final EmptyState assessmentsEmpty;
    private final boolean canWrite;
    private final boolean filtersActive;
    private final boolean editDialogOpen;

    public AssessmentsView(List<AssessmentRow> assessments, boolean hasCourses,
                           String filterCourseLabel,
                           String selectedEditCourseLabel,
                           List<Option> editGroupOptions,
                           List<Option> groupFilterOptions, String filterType,
                           String filterCourse, String filterGroup,
                           Map<String, String> editForm,
                           Map<String, String> editErrors,
                           boolean canWrite, boolean filtersActive)
    {
        this.chrome = PageChrome.builder(Messages.get("assessments.title"),
                        Messages.get("assessments.context"), "assessments",
                        "/WEB-INF/views/assessments/index.jsp")
                .description(Messages.get("assessments.description"))
                .breadcrumb(Messages.get("nav.overview"), "/app")
                .section(Messages.get("nav.examinations"), "/app/examinations")
                .writable(canWrite)
                .build();
        this.assessments = List.copyOf(assessments);
        this.hasCourses = hasCourses;
        this.filterCourseLabel = filterCourseLabel == null ? "" : filterCourseLabel;
        this.selectedEditCourseLabel =
                selectedEditCourseLabel == null ? "" : selectedEditCourseLabel;
        this.editGroupOptions = List.copyOf(editGroupOptions);
        this.groupFilterOptions = List.copyOf(groupFilterOptions);
        this.editForm = Map.copyOf(editForm);
        this.editErrors = Map.copyOf(editErrors);
        this.filterType = filterType;
        this.filterCourse = filterCourse;
        this.filterGroup = filterGroup;
        this.canWrite = canWrite;
        this.filtersActive = filtersActive;
        this.editDialogOpen = !editErrors.isEmpty();
        String editType = editForm.get("type");
        this.editTypeOptions = List.of(
                Option.of("EXAM", Messages.get("assessment.type.exam"),
                        "EXAM".equals(editType)),
                Option.of("TEST", Messages.get("assessment.type.test"),
                        "TEST".equals(editType)),
                Option.of("PRACTICAL", Messages.get("assessment.type.practical"),
                        "PRACTICAL".equals(editType)));
        this.typeFilterOptions = List.of(
                Option.of("EXAM", Messages.get("assessment.type.exam"),
                        "EXAM".equals(filterType)),
                Option.of("TEST", Messages.get("assessment.type.test"),
                        "TEST".equals(filterType)),
                Option.of("PRACTICAL", Messages.get("assessment.type.practical"),
                        "PRACTICAL".equals(filterType)));
        this.countLabel = filtersActive
                ? Messages.count(assessments.size(),
                        "assessments.countFilters.one", "assessments.countFilters.many")
                : Messages.count(assessments.size(),
                        "assessments.count.one", "assessments.count.many");

        if (filtersActive)
        {
            this.assessmentsEmpty = EmptyState.withAction(
                    Messages.get("empty.assessments.filteredTitle"),
                    Messages.get("empty.assessments.filteredMessage"),
                    Messages.get("assessments.clearFilters"), "/app/assessments");
        }
        else if (!hasCourses)
        {
            this.assessmentsEmpty = EmptyState.withAction(
                    Messages.get("empty.assessments.title"),
                    Messages.get("empty.assessments.noCourseMessage"),
                    Messages.get("assessments.openCatalogue"), "/app/academic");
        }
        else
        {
            this.assessmentsEmpty = EmptyState.of(
                    Messages.get("empty.assessments.title"),
                    Messages.get(canWrite
                            ? "empty.assessments.firstMessage"
                            : "empty.assessments.message"));
        }
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public List<AssessmentRow> getAssessments()
    {
        return assessments;
    }

    public boolean isHasCourses()
    {
        return hasCourses;
    }

    public String getFilterCourseLabel()
    {
        return filterCourseLabel;
    }

    public String getSelectedEditCourseLabel()
    {
        return selectedEditCourseLabel;
    }

    public List<Option> getEditGroupOptions()
    {
        return editGroupOptions;
    }

    public List<Option> getGroupFilterOptions()
    {
        return groupFilterOptions;
    }

    public boolean isHasGroups()
    {
        return !editGroupOptions.isEmpty();
    }

    public List<Option> getTypeFilterOptions()
    {
        return typeFilterOptions;
    }

    public String getCountLabel()
    {
        return countLabel;
    }

    public EmptyState getAssessmentsEmpty()
    {
        return assessmentsEmpty;
    }

    public boolean isCanWrite()
    {
        return canWrite;
    }

    public boolean isFiltersActive()
    {
        return filtersActive;
    }

    public List<Option> getEditTypeOptions()
    {
        return editTypeOptions;
    }

    public Map<String, String> getEditForm()
    {
        return editForm;
    }

    public Map<String, String> getEditErrors()
    {
        return editErrors;
    }

    public String getFilterType()
    {
        return filterType;
    }

    public String getFilterCourse()
    {
        return filterCourse;
    }

    public String getFilterGroup()
    {
        return filterGroup;
    }

    public String getFilterLevel() { return filterLevel; }
    public String getFilterSemester() { return filterSemester; }
    public String getFilterTeachingUnit() { return filterTeachingUnit; }
    public String getFilterTeachingUnitLabel() { return filterTeachingUnitLabel; }
    public String getFilterUnit() { return filterUnit; }
    public String getFilterUnitLabel() { return filterUnitLabel; }
    public String getPeriodLabel() { return periodLabel; }
    public AssessmentsView withExtraFilters(String level, String semester,
            String teachingUnit, String teachingUnitLabel, String unit,
            String unitLabel, String period)
    {
        this.filterLevel = level == null ? "" : level;
        this.filterSemester = semester == null ? "" : semester;
        this.filterTeachingUnit = teachingUnit == null ? "" : teachingUnit;
        this.filterTeachingUnitLabel = teachingUnitLabel == null ? ""
                : teachingUnitLabel;
        this.filterUnit = unit == null ? "" : unit;
        this.filterUnitLabel = unitLabel == null ? "" : unitLabel;
        this.periodLabel = period == null ? "" : period;
        return this;
    }
    public String getFilterGroupLabel()
    {
        return filterGroupLabel;
    }

    /** Selected group label for the search chip, the id stays posted. */
    public AssessmentsView withFilterGroupLabel(String label)
    {
        this.filterGroupLabel = label == null ? "" : label;
        return this;
    }

    public boolean isEditDialogOpen()
    {
        return editDialogOpen;
    }

    /** Server pagination of the card list, twelve exams per page. */
    public AssessmentsView withPagination(int pageNumber, int pageCount,
                                          int totalCount)
    {
        this.pageNumber = Math.max(1, pageNumber);
        this.pageCount = Math.max(1, pageCount);
        this.totalCount = Math.max(0, totalCount);
        this.countLabel = filtersActive
                ? Messages.count(this.totalCount,
                        "assessments.countFilters.one",
                        "assessments.countFilters.many")
                : Messages.count(this.totalCount,
                        "assessments.count.one", "assessments.count.many");
        return this;
    }

    public int getPageNumber() { return pageNumber; }
    public int getPageCount() { return pageCount; }
    public int getTotalCount() { return totalCount; }
    public boolean isHasPreviousPage() { return pageNumber > 1; }
    public boolean isHasNextPage() { return pageNumber < pageCount; }
}
