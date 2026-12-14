package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.List;
import java.util.Map;

/**
 * Assessment definitions: filtered list with creation and edit dialogs.
 *
 * <p>An assessment is a definition, not an exam session. The page lists what
 * exists, filtered by type and course through the URL, and creates or edits
 * a definition from a dialog opened by a button. Row actions also deactivate
 * or reactivate a definition after confirmation; an assessment is never
 * deleted. Accounts without the write permission see the list and the
 * filters only. When creation or editing fails, the dialog reopens with the
 * entered values and the field errors.</p>
 */
public final class AssessmentsView implements PageView
{
    private final PageChrome chrome;
    private final List<AssessmentRow> assessments;
    private final boolean hasCourses;
    private final String filterCourseLabel;
    private final String selectedCourseLabel;
    private final String selectedEditCourseLabel;
    private final List<Option> groupOptions;
    private final List<Option> editGroupOptions;
    private final List<Option> groupFilterOptions;
    private final List<Option> typeOptions;
    private final List<Option> typeFilterOptions;
    private final List<Option> editTypeOptions;
    private final Map<String, String> form;
    private final Map<String, String> errors;
    private final Map<String, String> editForm;
    private final Map<String, String> editErrors;
    private final String filterType;
    private final String filterCourse;
    private final String filterGroup;
    private final String countLabel;
    private final EmptyState assessmentsEmpty;
    private final EmptyState courseEmpty;
    private final boolean canWrite;
    private final boolean filtersActive;
    private final boolean createDialogOpen;
    private final boolean editDialogOpen;

    /**
     * @param assessments visible assessment definitions, after filtering
     * @param hasCourses whether the catalogue holds at least one course
     * @param filterCourseLabel display label of the filtered course, empty when none
     * @param selectedCourseLabel display label of the creation course, empty when none
     * @param selectedEditCourseLabel display label of the edited course, empty when none
     * @param groupOptions class groups offered by the creation dialog
     * @param groupFilterOptions class groups offered by the group filter
     * @param filterGroup submitted group filter, empty when not filtering
     * @param filterType submitted type filter, empty when not filtering
     * @param filterCourse submitted course filter, empty when not filtering
     * @param form submitted creation values
     * @param errors creation field errors
     * @param editForm submitted edit values, including the assessment id
     * @param editErrors edit field errors, keyed by the edit field DOM ids
     * @param canWrite whether the account may write assessments
     * @param filtersActive whether a type or course filter is in the URL
     */
    public AssessmentsView(List<AssessmentRow> assessments, boolean hasCourses,
                           String filterCourseLabel, String selectedCourseLabel,
                           String selectedEditCourseLabel,
                           List<Option> groupOptions,
                           List<Option> groupFilterOptions, String filterType,
                           String filterCourse, String filterGroup,
                           Map<String, String> form, Map<String, String> errors,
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
        this.selectedCourseLabel = selectedCourseLabel == null ? "" : selectedCourseLabel;
        this.selectedEditCourseLabel =
                selectedEditCourseLabel == null ? "" : selectedEditCourseLabel;
        this.groupOptions = List.copyOf(groupOptions);
        this.groupFilterOptions = List.copyOf(groupFilterOptions);
        this.form = Map.copyOf(form);
        this.errors = Map.copyOf(errors);
        this.editForm = Map.copyOf(editForm);
        this.editErrors = Map.copyOf(editErrors);
        this.filterType = filterType;
        this.filterCourse = filterCourse;
        this.filterGroup = filterGroup;
        this.canWrite = canWrite;
        this.filtersActive = filtersActive;
        this.createDialogOpen = !errors.isEmpty();
        this.editDialogOpen = !editErrors.isEmpty();
        String editGroupId = editForm.get("studentGroupId");
        this.editGroupOptions = groupOptions.stream()
                .map(option -> Option.of(option.getValue(), option.getLabel(),
                        option.getValue().equals(editGroupId)))
                .toList();
        String editType = editForm.get("type");
        this.editTypeOptions = List.of(
                Option.of("EXAM", Messages.get("assessment.type.exam"),
                        "EXAM".equals(editType)),
                Option.of("TEST", Messages.get("assessment.type.test"),
                        "TEST".equals(editType)),
                Option.of("PRACTICAL", Messages.get("assessment.type.practical"),
                        "PRACTICAL".equals(editType)));
        String selectedType = form.get("type");
        this.typeOptions = List.of(
                Option.of("EXAM", Messages.get("assessment.type.exam"),
                        "EXAM".equals(selectedType)),
                Option.of("TEST", Messages.get("assessment.type.test"),
                        "TEST".equals(selectedType)),
                Option.of("PRACTICAL", Messages.get("assessment.type.practical"),
                        "PRACTICAL".equals(selectedType)));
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
            this.assessmentsEmpty = EmptyState.of(Messages.get("empty.assessments.title"),
                    canWrite
                            ? Messages.get("empty.assessments.firstMessage")
                            : Messages.get("empty.assessments.message"));
        }

        this.courseEmpty = EmptyState.withAction(Messages.get("empty.coursesForAssessment.title"),
                Messages.get("empty.coursesForAssessment.message"),
                Messages.get("assessments.openCatalogue"), "/app/academic");
    }

    /** View without class groups, kept for existing callers and tests. */
    public AssessmentsView(List<AssessmentRow> assessments, boolean hasCourses,
                           String filterCourseLabel, String selectedCourseLabel,
                           String selectedEditCourseLabel,
                           String filterType,
                           String filterCourse,
                           Map<String, String> form, Map<String, String> errors,
                           Map<String, String> editForm,
                           Map<String, String> editErrors,
                           boolean canWrite, boolean filtersActive)
    {
        this(assessments, hasCourses, filterCourseLabel, selectedCourseLabel,
                selectedEditCourseLabel, List.of(), List.of(),
                filterType, filterCourse, "", form, errors, editForm, editErrors,
                canWrite, filtersActive);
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

    public String getSelectedCourseLabel()
    {
        return selectedCourseLabel;
    }

    public String getSelectedEditCourseLabel()
    {
        return selectedEditCourseLabel;
    }

    public List<Option> getGroupOptions()
    {
        return groupOptions;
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
        return !groupOptions.isEmpty();
    }

    public List<Option> getTypeOptions()
    {
        return typeOptions;
    }

    public List<Option> getTypeFilterOptions()
    {
        return typeFilterOptions;
    }

    public Map<String, String> getForm()
    {
        return form;
    }

    public Map<String, String> getErrors()
    {
        return errors;
    }

    public String getCountLabel()
    {
        return countLabel;
    }

    public EmptyState getAssessmentsEmpty()
    {
        return assessmentsEmpty;
    }

    public EmptyState getCourseEmpty()
    {
        return courseEmpty;
    }

    public boolean isCanWrite()
    {
        return canWrite;
    }

    public boolean isFiltersActive()
    {
        return filtersActive;
    }

    public boolean isCreateDialogOpen()
    {
        return createDialogOpen;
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

    public boolean isEditDialogOpen()
    {
        return editDialogOpen;
    }
}
