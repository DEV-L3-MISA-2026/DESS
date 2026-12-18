package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.List;

/** Student academic information: program enrollments, class groups and courses. */
public final class StudentAcademicView implements PageView
{
    private final PageChrome chrome;
    private final List<StudentProgramRow> programs;
    private final List<StudentGroupRow> groups;
    private final List<StudentCourseRow> courses;
    private final EmptyState programsEmpty;
    private final EmptyState groupsEmpty;
    private final EmptyState coursesEmpty;

    /**
     * @param programs program enrollments
     * @param groups current class groups
     * @param courses courses delivered to those groups
     */
    public StudentAcademicView(List<StudentProgramRow> programs,
                               List<StudentGroupRow> groups,
                               List<StudentCourseRow> courses)
    {
        this.chrome = PageChrome.builder(Messages.get("student.academic.title"),
                        Messages.get("student.context"), "student-academic",
                        "/WEB-INF/views/student/academic.jsp")
                .description(Messages.get("student.academic.description"))
                .breadcrumb(Messages.get("nav.studentOverview"), "/app/student")
                .build();
        this.programs = List.copyOf(programs);
        this.groups = List.copyOf(groups);
        this.courses = List.copyOf(courses);
        this.programsEmpty = EmptyState.of(Messages.get("student.programs.empty.title"),
                Messages.get("student.programs.empty.message"));
        this.groupsEmpty = EmptyState.of(Messages.get("student.groups.empty.title"),
                Messages.get("student.groups.empty.message"));
        this.coursesEmpty = EmptyState.of(Messages.get("student.courses.empty.title"),
                Messages.get("student.courses.empty.message"));
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public List<StudentProgramRow> getPrograms()
    {
        return programs;
    }

    public List<StudentGroupRow> getGroups()
    {
        return groups;
    }

    public List<StudentCourseRow> getCourses()
    {
        return courses;
    }

    public EmptyState getProgramsEmpty()
    {
        return programsEmpty;
    }

    public EmptyState getGroupsEmpty()
    {
        return groupsEmpty;
    }

    public EmptyState getCoursesEmpty()
    {
        return coursesEmpty;
    }
}
