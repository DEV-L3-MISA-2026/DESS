package com.dess.platform.web.view;

import com.dess.academic.domain.PeriodType;
import com.dess.shared.i18n.Messages;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Periods, programs and courses with their creation forms.
 */
public final class AcademicView implements PageView
{
    private final PageChrome chrome;
    private final List<PeriodRow> periods;
    private final List<ProgramRow> programs;
    private final List<CourseRow> courses;
    private final Map<String, String> periodForm;
    private final Map<String, String> periodErrors;
    private final Map<String, String> programForm;
    private final Map<String, String> programErrors;
    private final Map<String, String> courseForm;
    private final Map<String, String> courseErrors;
    private final List<Option> periodTypeOptions;
    private final List<Option> termOptions;
    private final String periodTypeHelp;
    private final String periodCountLabel;
    private final String programCountLabel;
    private final String courseCountLabel;
    private final EmptyState periodsEmpty;
    private final EmptyState programsEmpty;
    private final EmptyState coursesEmpty;

    /**
     * @param periods academic periods
     * @param programs programs
     * @param courses courses
     * @param canWrite whether the account may create catalogue entries
     * @param periodForm submitted period values
     * @param periodErrors period field errors
     * @param programForm submitted program values
     * @param programErrors program field errors
     * @param courseForm submitted course values
     * @param courseErrors course field errors
     */
    public AcademicView(List<PeriodRow> periods, List<ProgramRow> programs,
                        List<CourseRow> courses, boolean canWrite,
                        Map<String, String> periodForm, Map<String, String> periodErrors,
                        Map<String, String> programForm, Map<String, String> programErrors,
                        Map<String, String> courseForm, Map<String, String> courseErrors)
    {
        this.chrome = PageChrome.builder(Messages.get("academic.title"),
                        Messages.get("academic.context"), "academic",
                        "/WEB-INF/views/academic/index.jsp")
                .description(Messages.get("academic.description"))
                .breadcrumb(Messages.get("nav.overview"), "/app")
                .writable(canWrite)
                .build();
        this.periods = List.copyOf(periods);
        this.programs = List.copyOf(programs);
        this.courses = List.copyOf(courses);
        this.periodForm = Map.copyOf(periodForm);
        this.periodErrors = Map.copyOf(periodErrors);
        this.programForm = Map.copyOf(programForm);
        this.programErrors = Map.copyOf(programErrors);
        this.courseForm = Map.copyOf(courseForm);
        this.courseErrors = Map.copyOf(courseErrors);
        PeriodType selectedType = periodType(periodForm.get("type"));
        this.periodTypeOptions = periodTypeOptions(selectedType);
        this.termOptions = termOptions(selectedType,
                periodCount(selectedType, periodForm), periodForm.get("term"));
        this.periodTypeHelp = Messages.get("academic.periodTypeHelp");
        this.periodCountLabel = Messages.count(periods.size(),
                "academic.periodCount.one", "academic.periodCount.many");
        this.programCountLabel = Messages.count(programs.size(),
                "academic.programCount.one", "academic.programCount.many");
        this.courseCountLabel = Messages.count(courses.size(),
                "academic.courseCount.one", "academic.courseCount.many");
        this.periodsEmpty = EmptyState.of(Messages.get("empty.periods.title"),
                Messages.get("empty.periods.message"));
        this.programsEmpty = EmptyState.of(Messages.get("empty.programs.title"),
                Messages.get("empty.programs.message"));
        this.coursesEmpty = EmptyState.of(Messages.get("empty.courses.title"),
                Messages.get("empty.courses.message"));
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public List<PeriodRow> getPeriods()
    {
        return periods;
    }

    public List<ProgramRow> getPrograms()
    {
        return programs;
    }

    public List<CourseRow> getCourses()
    {
        return courses;
    }

    public Map<String, String> getPeriodForm()
    {
        return periodForm;
    }

    public Map<String, String> getPeriodErrors()
    {
        return periodErrors;
    }

    public Map<String, String> getProgramForm()
    {
        return programForm;
    }

    public Map<String, String> getProgramErrors()
    {
        return programErrors;
    }

    public Map<String, String> getCourseForm()
    {
        return courseForm;
    }

    public Map<String, String> getCourseErrors()
    {
        return courseErrors;
    }

    public List<Option> getPeriodTypeOptions()
    {
        return periodTypeOptions;
    }

    public List<Option> getTermOptions()
    {
        return termOptions;
    }

    public String getPeriodTypeHelp()
    {
        return periodTypeHelp;
    }

    /**
     * @return period counts keyed by type code, for the browser-side term filter
     */
    public String getPeriodTypeCounts()
    {
        StringBuilder counts = new StringBuilder();

        for (PeriodType type : PeriodType.values())
        {
            if (counts.length() > 0)
            {
                counts.append(';');
            }
            counts.append(type.name()).append(':').append(type.defaultPeriodCount());
        }

        return counts.toString();
    }

    /**
     * @return {@code true} when the selected type lets the user choose the count
     */
    public boolean isCustomPeriodCount()
    {
        return periodType(periodForm.get("type")).hasCustomPeriodCount();
    }

    /**
     * @return {@code true} when a period of the selected type may carry a name
     */
    public boolean isNamedPeriodType()
    {
        PeriodType type = periodType(periodForm.get("type"));
        return type == PeriodType.NONE || type.hasCustomPeriodCount();
    }

    /**
     * @return label patterns keyed by type code, for the browser-side term list
     */
    public String getPeriodLabelPatterns()
    {
        StringBuilder patterns = new StringBuilder();

        for (PeriodType type : PeriodType.values())
        {
            if (patterns.length() > 0)
            {
                patterns.append(';');
            }
            patterns.append(type.name()).append('=')
                    .append(Messages.get("academic.periodLabel."
                            + type.name().toLowerCase(Locale.ROOT)));
        }

        return patterns.toString();
    }

    /**
     * @return the submitted custom count, or the default count of the type
     */
    public int getSelectedPeriodCount()
    {
        return periodCount(periodType(periodForm.get("type")), periodForm);
    }

    /**
     * @return the highest accepted custom period count
     */
    public int getMaxPeriodCount()
    {
        return PeriodType.MAX_PERIOD_COUNT;
    }

    public String getPeriodCountLabel()
    {
        return periodCountLabel;
    }

    public String getProgramCountLabel()
    {
        return programCountLabel;
    }

    public String getCourseCountLabel()
    {
        return courseCountLabel;
    }

    public EmptyState getPeriodsEmpty()
    {
        return periodsEmpty;
    }

    public EmptyState getProgramsEmpty()
    {
        return programsEmpty;
    }

    public EmptyState getCoursesEmpty()
    {
        return coursesEmpty;
    }

    private static PeriodType periodType(String value)
    {
        if (value == null || value.isBlank())
        {
            return PeriodType.TRIMESTER;
        }

        try
        {
            return PeriodType.fromCode(value);
        }
        catch (IllegalArgumentException exception)
        {
            return PeriodType.TRIMESTER;
        }
    }

    private static List<Option> periodTypeOptions(PeriodType selected)
    {
        List<Option> options = new ArrayList<>();

        for (PeriodType type : PeriodType.values())
        {
            String countLabel = type.hasCustomPeriodCount()
                    ? Messages.get("academic.periodTypeCount.custom")
                    : Messages.count(type.defaultPeriodCount(),
                            "academic.periodTypeCount.one", "academic.periodTypeCount.many");
            String label = Messages.get("academic.periodType." + type.name().toLowerCase(Locale.ROOT))
                    + " · " + countLabel;
            options.add(Option.of(type.name(), label, type == selected));
        }

        return List.copyOf(options);
    }

    private static List<Option> termOptions(PeriodType type, int count, String selectedTerm)
    {
        List<Option> options = new ArrayList<>();

        for (int term = 1; term <= count; term++)
        {
            String value = String.valueOf(term);
            options.add(Option.of(value, PeriodRow.termLabel(type, term),
                    value.equals(selectedTerm)));
        }

        return List.copyOf(options);
    }

    private static int periodCount(PeriodType type, Map<String, String> form)
    {
        if (!type.hasCustomPeriodCount())
        {
            return type.periodCount();
        }

        String value = form.get("periodCount");

        if (value != null && !value.isBlank())
        {
            try
            {
                int count = Integer.parseInt(value);
                if (count >= 1 && count <= PeriodType.MAX_PERIOD_COUNT)
                {
                    return count;
                }
            }
            catch (NumberFormatException exception)
            {
                // Fall through to the default count.
            }
        }

        return type.defaultPeriodCount();
    }
}
