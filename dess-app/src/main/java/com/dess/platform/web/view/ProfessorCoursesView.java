package com.dess.platform.web.view;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

    /** One taught course offering, ready for a readable course card. */
    public static final class CourseRow
    {
        private final String offeringId;
        private final String code;
        private final String title;
        private final String course;
        private final String hierarchy;
        private final List<String> hierarchyParts;
        private final String faculty;
        private final String teachingUnit;
        private final List<String> groupLabels;
        private final String groups;
        private final String period;
        private final List<String> teacherNames;
        private final String teachers;
        private final List<AssessmentLink> assessments;

        /** hierarchyParts is Mention, Niveau, Parcours, in that order. */
        public CourseRow(String offeringId, String code, String title,
                         List<String> hierarchyParts, String faculty,
                         String teachingUnit, List<String> groupLabels,
                         String period, List<String> teacherNames,
                         List<AssessmentLink> assessments)
        {
            this.offeringId = offeringId;
            this.code = code == null ? "" : code;
            this.title = title == null ? "" : title;
            this.course = this.code.isBlank() ? this.title
                    : this.code + " - " + this.title;
            this.hierarchyParts = hierarchyParts == null
                    ? List.of() : List.copyOf(hierarchyParts);
            this.hierarchy = String.join(" / ", this.hierarchyParts);
            this.faculty = faculty == null ? "" : faculty;
            this.teachingUnit = teachingUnit == null ? "" : teachingUnit;
            this.groupLabels = groupLabels == null
                    ? List.of() : List.copyOf(groupLabels);
            this.groups = String.join(", ", this.groupLabels);
            this.period = period == null ? "" : period;
            this.teacherNames = teacherNames == null
                    ? List.of() : List.copyOf(teacherNames);
            this.teachers = String.join(", ", this.teacherNames);
            this.assessments = List.copyOf(assessments);
        }

        private String part(int index)
        {
            return index < hierarchyParts.size() ? hierarchyParts.get(index) : "";
        }

        public String getOfferingId() { return offeringId; }
        public String getCode() { return code; }
        public String getTitle() { return title; }
        public String getCourse() { return course; }
        public String getHierarchy() { return hierarchy; }
        public List<String> getHierarchyParts() { return hierarchyParts; }
        public String getFaculty() { return faculty; }
        public String getMention() { return part(0); }
        public String getLevel() { return part(1); }
        public String getParcours() { return part(2); }
        /** UE parent de cet ECUE, vide hors université. */
        public String getTeachingUnit() { return teachingUnit; }
        public List<String> getGroupLabels() { return groupLabels; }
        public String getGroups() { return groups; }
        public String getPeriod() { return period; }
        public List<String> getTeacherNames() { return teacherNames; }
        public String getTeachers() { return teachers; }
        public List<AssessmentLink> getAssessments() { return assessments; }
        public int getAssessmentCount() { return assessments.size(); }
        public String getSearchText()
        {
            return (code + " " + title + " " + hierarchy + " " + teachingUnit
                    + " " + groups + " " + teachers)
                    .toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** Courses sharing one mention, level and parcours path. */
    public static final class CourseGroup
    {
        private final List<String> hierarchyParts;
        private final List<CourseRow> courses;

        public CourseGroup(List<String> hierarchyParts, List<CourseRow> courses)
        {
            this.hierarchyParts = List.copyOf(hierarchyParts);
            this.courses = List.copyOf(courses);
        }

        public List<String> getHierarchyParts() { return hierarchyParts; }
        public String getHierarchy() { return String.join(" / ", hierarchyParts); }
        public List<CourseRow> getCourses() { return courses; }
        public int getCourseCount() { return courses.size(); }
    }

    private final PageChrome chrome;
    private final String professorName;
    private final List<CourseRow> courses;
    private final List<CourseGroup> courseGroups;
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
        List<CourseRow> sorted = new ArrayList<>(courses);
        sorted.sort(Comparator.comparing(CourseRow::getHierarchy)
                .thenComparing(CourseRow::getTeachingUnit)
                .thenComparing(CourseRow::getCode)
                .thenComparing(CourseRow::getTitle));
        this.courses = List.copyOf(sorted);
        Map<List<String>, List<CourseRow>> grouped = new LinkedHashMap<>();
        for (CourseRow course : sorted)
        {
            grouped.computeIfAbsent(course.getHierarchyParts(),
                    ignored -> new ArrayList<>()).add(course);
        }
        this.courseGroups = grouped.entrySet().stream()
                .map(entry -> new CourseGroup(entry.getKey(), entry.getValue()))
                .toList();
        this.requests = List.copyOf(requests);
    }

    private List<String> distinctValues(java.util.function.Function<CourseRow, String> value)
    {
        return courses.stream().map(value).filter(item -> !item.isBlank())
                .distinct().sorted().toList();
    }

    @Override
    public PageChrome getChrome() { return chrome; }
    public String getProfessorName() { return professorName; }
    public List<CourseRow> getCourses() { return courses; }
    public List<CourseGroup> getCourseGroups() { return courseGroups; }
    public List<SessionRequestRow> getRequests() { return requests; }
    public int getCourseCount() { return courses.size(); }
    public int getAssessmentCount()
    {
        return courses.stream().mapToInt(CourseRow::getAssessmentCount).sum();
    }
    public long getPendingRequestCount()
    {
        return requests.stream().filter(SessionRequestRow::isPending).count();
    }
    public List<String> getFaculties() { return distinctValues(CourseRow::getFaculty); }
    public List<String> getMentions() { return distinctValues(CourseRow::getMention); }
    public List<String> getParcoursList() { return distinctValues(CourseRow::getParcours); }
    public List<String> getLevels() { return distinctValues(CourseRow::getLevel); }
}
