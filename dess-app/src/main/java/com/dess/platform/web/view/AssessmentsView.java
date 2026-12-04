package com.dess.platform.web.view;

import java.util.List;
import java.util.Map;

/**
 * Assessment definitions with their creation form.
 *
 * <p>An assessment is a definition, not an exam session. The page lists what
 * exists, shows its type and status, and creates a new definition. Accounts
 * without the write permission see the list only.</p>
 */
public final class AssessmentsView implements PageView
{
    private final PageChrome chrome;
    private final List<AssessmentRow> assessments;
    private final List<Option> courseOptions;
    private final List<Option> typeOptions;
    private final Map<String, String> form;
    private final Map<String, String> errors;
    private final String countLabel;
    private final EmptyState assessmentsEmpty;
    private final EmptyState courseEmpty;
    private final boolean canWrite;

    /**
     * @param assessments visible assessment definitions
     * @param courseOptions courses that may receive an assessment
     * @param form submitted creation values
     * @param errors creation field errors
     * @param canWrite whether the account may create an assessment
     */
    public AssessmentsView(List<AssessmentRow> assessments, List<Option> courseOptions,
                           Map<String, String> form, Map<String, String> errors,
                           boolean canWrite)
    {
        this.chrome = PageChrome.builder("Assessments", "Assessment definitions",
                        "assessments", "/WEB-INF/views/assessments/index.jsp")
                .description("Definitions of what is evaluated: the course, the type, "
                        + "the maximum score and the duration. An assessment is not an "
                        + "exam session; sessions are scheduled separately.")
                .breadcrumb("Overview", "/app")
                .section("Examinations", "/app/examinations")
                .headerAction("Manage exam sessions", "/app/exam-sessions")
                .writable(canWrite)
                .build();
        this.assessments = List.copyOf(assessments);
        this.courseOptions = List.copyOf(courseOptions);
        this.form = Map.copyOf(form);
        this.errors = Map.copyOf(errors);
        this.canWrite = canWrite;
        String selectedType = form.get("type");
        this.typeOptions = List.of(
                Option.of("EXAM", "Exam", "EXAM".equals(selectedType)),
                Option.of("TEST", "Test", "TEST".equals(selectedType)),
                Option.of("PRACTICAL", "Practical", "PRACTICAL".equals(selectedType)));
        this.countLabel = Views.count(assessments.size(), "assessment", "assessments")
                + ". Times are in UTC.";

        if (courseOptions.isEmpty())
        {
            this.assessmentsEmpty = EmptyState.withAction("No assessment yet.",
                    "An assessment belongs to a course. Add a course before creating one.",
                    "Open academic catalogue", "/app/academic");
        }
        else
        {
            this.assessmentsEmpty = EmptyState.of("No assessment yet.",
                    "Create the first assessment below.");
        }

        this.courseEmpty = EmptyState.withAction("No course to assess.",
                "An assessment belongs to a course. Add a course in the academic "
                        + "catalogue first.",
                "Open academic catalogue", "/app/academic");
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

    public List<Option> getCourseOptions()
    {
        return courseOptions;
    }

    public List<Option> getTypeOptions()
    {
        return typeOptions;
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
}
