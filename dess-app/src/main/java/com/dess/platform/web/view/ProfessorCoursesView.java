package com.dess.platform.web.view;

import java.util.List;

import com.dess.shared.i18n.Messages;

/** Professor courses: only offerings where this professor is a teacher. */
public final class ProfessorCoursesView implements PageView
{
    /** One existing assessment of a taught course. */
    public static final class AssessmentLink
    {
        private final String id;
        private final String title;
        private final int durationMinutes;
        private final boolean retake;

        public AssessmentLink(String id, String title, int durationMinutes,
                              boolean retake)
        {
            this.id = id;
            this.title = title;
            this.durationMinutes = durationMinutes;
            this.retake = retake;
        }

        public String getId() { return id; }
        public String getTitle() { return title; }
        public int getDurationMinutes() { return durationMinutes; }
        public boolean isRetake() { return retake; }
    }

    /** One taught course offering with its hierarchy path. */
    public static final class CourseRow
    {
        private final String offeringId;
        private final String course;
        private final String hierarchy;
        private final String groups;
        private final String period;
        private final String teachers;
        private final List<AssessmentLink> assessments;

        public CourseRow(String offeringId, String course, String hierarchy, String groups,
                         String period, String teachers, List<AssessmentLink> assessments)
        {
            this.offeringId = offeringId;
            this.course = course;
            this.hierarchy = hierarchy;
            this.groups = groups;
            this.period = period;
            this.teachers = teachers;
            this.assessments = List.copyOf(assessments);
        }

        public String getOfferingId() { return offeringId; }
        public String getCourse() { return course; }
        public String getHierarchy() { return hierarchy; }
        public String getGroups() { return groups; }
        public String getPeriod() { return period; }
        public String getTeachers() { return teachers; }
        public List<AssessmentLink> getAssessments() { return assessments; }
    }

    private final PageChrome chrome;
    private final String professorName;
    private final List<CourseRow> courses;
    private final List<SessionRequestRow> requests;

    public ProfessorCoursesView(String professorName, List<CourseRow> courses,
                                List<SessionRequestRow> requests)
    {
        this.chrome = PageChrome.builder(Messages.get("professor.courses.title"),
                        Messages.get("professor.context"), "professor-courses",
                        "/WEB-INF/views/professor/courses.jsp")
                .description(Messages.get("professor.courses.description"))
                .build();
        this.professorName = professorName;
        this.courses = List.copyOf(courses);
        this.requests = List.copyOf(requests);
    }

    @Override
    public PageChrome getChrome() { return chrome; }
    public String getProfessorName() { return professorName; }
    public List<CourseRow> getCourses() { return courses; }
    public List<SessionRequestRow> getRequests() { return requests; }
}
