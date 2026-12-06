package com.dess.platform.web.view;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Student and teacher lists and creation forms on the people page. */
public final class PeopleView implements PageView
{
    private final PageChrome chrome;
    private final List<PersonRow> students;
    private final List<TeacherRow> teachers;
    private final String query;
    private final String section;
    private final boolean includeInactive;
    private final Map<String, String> form;
    private final Map<String, String> errors;
    private final String countLabel;
    private final EmptyState studentsEmpty;
    private final EmptyState teachersEmpty;

    public PeopleView(List<PersonRow> students, String query, boolean canWrite,
                      Map<String, String> form, Map<String, String> errors)
    {
        this(students, List.of(), query, "students", false, canWrite, form, errors);
    }

    /**
     * @param students visible student rows
     * @param teachers visible teacher rows
     * @param query current search text
     * @param section active people section
     * @param includeInactive whether inactive records are displayed
     * @param canWrite whether the account may create or modify people
     * @param form submitted values, empty on a first visit
     * @param errors field errors, empty when the request succeeded
     */
    public PeopleView(List<PersonRow> students, List<TeacherRow> teachers, String query,
                      String section, boolean includeInactive, boolean canWrite,
                      Map<String, String> form, Map<String, String> errors)
    {
        PageChrome.Builder chrome = PageChrome.builder("People", "Directory", "people",
                        "/WEB-INF/views/people/index.jsp")
                .description("Students and teachers. A person record is not a sign-in account.")
                .breadcrumb("Overview", "/app")
                .writable(canWrite);

        if (canWrite)
        {
            chrome.headerAction("teachers".equals(section) ? "Add teacher" : "Add student",
                    "teachers".equals(section) ? "#create-teacher" : "#create-student");
        }

        this.chrome = chrome.build();
        this.students = List.copyOf(students);
        this.teachers = List.copyOf(teachers);
        this.query = Objects.requireNonNull(query, "query is required");
        this.section = "teachers".equals(section) ? "teachers" : "students";
        this.includeInactive = includeInactive;
        this.form = Map.copyOf(form);
        this.errors = Map.copyOf(errors);
        this.countLabel = Views.count("teachers".equals(section) ? teachers.size() : students.size(),
                "record", "records") + " shown.";

        if (!query.isBlank())
        {
            this.studentsEmpty = EmptyState.of("No student matches this view.",
                    "Try a shorter search or clear the filter.");
            this.teachersEmpty = EmptyState.of("No teacher matches this view.",
                    "Try a shorter search or clear the filter.");
        }
        else if (canWrite)
        {
            this.studentsEmpty = EmptyState.withAction("No student matches this view.",
                    "Create the first student to start the directory.",
                    "Add student", "/app/people#create-student");
            this.teachersEmpty = EmptyState.withAction("No teacher matches this view.",
                    "Create the first teacher to start the directory.",
                    "Add teacher", "/app/people?section=teachers#create-teacher");
        }
        else
        {
            this.studentsEmpty = EmptyState.of("No student matches this view.",
                    "Create the first student to start the directory.");
            this.teachersEmpty = EmptyState.of("No teacher matches this view.",
                    "Create the first teacher to start the directory.");
        }
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public List<PersonRow> getStudents()
    {
        return students;
    }

    public List<TeacherRow> getTeachers()
    {
        return teachers;
    }

    public String getQuery()
    {
        return query;
    }

    public String getSection()
    {
        return section;
    }

    public boolean isIncludeInactive()
    {
        return includeInactive;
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

    public EmptyState getStudentsEmpty()
    {
        return studentsEmpty;
    }

    public EmptyState getTeachersEmpty()
    {
        return teachersEmpty;
    }
}
