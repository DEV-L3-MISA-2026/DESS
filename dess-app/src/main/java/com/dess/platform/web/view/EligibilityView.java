package com.dess.platform.web.view;

import java.util.List;
import java.util.Objects;

/**
 * Candidate eligibility for one assessment definition.
 *
 * <p>Every student is checked through the eligibility service. Eligible
 * and ineligible students are shown in separate tables, each with its
 * count, so the page matches the service output and never presents a
 * student as eligible unless the service declared it. The page is
 * read-only.</p>
 */
public final class EligibilityView implements PageView
{
    private final PageChrome chrome;
    private final String assessmentTitle;
    private final String course;
    private final String studentGroup;
    private final String type;
    private final String maximumScore;
    private final String duration;
    private final boolean active;
    private final Badge status;
    private final List<EligibilityRow> eligibleStudents;
    private final List<EligibilityRow> ineligibleStudents;
    private final List<String> prerequisites;
    private final String countLabel;
    private final String eligibleCountLabel;
    private final String ineligibleCountLabel;
    private final EmptyState studentsEmpty;

    /**
     * @param assessmentTitle assessment title
     * @param course course label, or an explicit unknown label
     * @param studentGroup class group label, or an explicit no-group label
     * @param type assessment type label
     * @param maximumScore highest score, as plain text
     * @param duration duration label, for example {@code 90 min}
     * @param active whether the assessment still accepts new results
     * @param backHref application-relative link back to the list, keeping
     *                 the list filters when they were present
     * @param eligibleStudents students the service declared eligible
     * @param ineligibleStudents students the service declared ineligible,
     *                           each with its reason sentence
     * @param prerequisites prerequisite labels, information only
     */
    public EligibilityView(String assessmentTitle, String course, String studentGroup,
                           String type,
                           String maximumScore, String duration, boolean active,
                           String backHref,
                           List<EligibilityRow> eligibleStudents,
                           List<EligibilityRow> ineligibleStudents,
                           List<String> prerequisites)
    {
        this.chrome = PageChrome.builder("Eligibility", "Assessment eligibility",
                        "assessments", "/WEB-INF/views/eligibility/index.jsp")
                .description("Who may sit this assessment, and why the other "
                        + "students may not. Every student is checked through "
                        + "the eligibility service.")
                .breadcrumb("Overview", "/app")
                .section("Assessments", "/app/assessments")
                .headerAction("Back to assessments",
                        Objects.requireNonNull(backHref, "backHref is required"))
                .build();
        this.assessmentTitle = Objects.requireNonNull(assessmentTitle,
                "assessmentTitle is required");
        this.course = Objects.requireNonNull(course, "course is required");
        this.studentGroup = Objects.requireNonNull(studentGroup,
                "studentGroup is required");
        this.type = Objects.requireNonNull(type, "type is required");
        this.maximumScore = Objects.requireNonNull(maximumScore,
                "maximumScore is required");
        this.duration = Objects.requireNonNull(duration, "duration is required");
        this.active = active;
        this.status = Badge.active(active);
        this.eligibleStudents = List.copyOf(eligibleStudents);
        this.ineligibleStudents = List.copyOf(ineligibleStudents);
        this.prerequisites = List.copyOf(prerequisites);
        int total = eligibleStudents.size() + ineligibleStudents.size();
        this.countLabel = Views.count(total, "student", "students")
                + " checked: " + eligibleStudents.size() + " eligible, "
                + ineligibleStudents.size() + " not eligible.";
        this.eligibleCountLabel = Views.count(eligibleStudents.size(),
                "eligible student", "eligible students") + ".";
        this.ineligibleCountLabel = Views.count(ineligibleStudents.size(),
                "student who is not eligible",
                "students who are not eligible") + ".";
        this.studentsEmpty = EmptyState.withAction("No student yet.",
                "Eligibility is checked for every student. Add students "
                        + "before checking who may sit this assessment.",
                "Open people", "/app/people");
    }

    /** View without a class group, kept for existing callers and tests. */
    public EligibilityView(String assessmentTitle, String course, String type,
                           String maximumScore, String duration, boolean active,
                           String backHref,
                           List<EligibilityRow> eligibleStudents,
                           List<EligibilityRow> ineligibleStudents,
                           List<String> prerequisites)
    {
        this(assessmentTitle, course, "No group", type, maximumScore, duration,
                active, backHref, eligibleStudents, ineligibleStudents,
                prerequisites);
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public String getAssessmentTitle()
    {
        return assessmentTitle;
    }

    public String getCourse()
    {
        return course;
    }

    public String getStudentGroup()
    {
        return studentGroup;
    }

    public String getType()
    {
        return type;
    }

    public String getMaximumScore()
    {
        return maximumScore;
    }

    public String getDuration()
    {
        return duration;
    }

    public boolean isActive()
    {
        return active;
    }

    public Badge getStatus()
    {
        return status;
    }

    public List<EligibilityRow> getEligibleStudents()
    {
        return eligibleStudents;
    }

    public List<EligibilityRow> getIneligibleStudents()
    {
        return ineligibleStudents;
    }

    public List<String> getPrerequisites()
    {
        return prerequisites;
    }

    public String getCountLabel()
    {
        return countLabel;
    }

    public String getEligibleCountLabel()
    {
        return eligibleCountLabel;
    }

    public String getIneligibleCountLabel()
    {
        return ineligibleCountLabel;
    }

    public EmptyState getStudentsEmpty()
    {
        return studentsEmpty;
    }

    public boolean isHasStudents()
    {
        return !eligibleStudents.isEmpty() || !ineligibleStudents.isEmpty();
    }
}
