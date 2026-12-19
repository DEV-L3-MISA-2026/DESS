package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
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
    private final Map<Long, String> studentGroups;
    private final List<Option> groupOptions;
    private final int pageNumber;
    private final int pageSize;
    private final long totalItems;
    private final EmptyState pageEmpty;
    private String scopeNote;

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
        this(students, teachers, query, section, includeInactive, canWrite, form, errors,
                Map.of(), List.of());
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
     * @param studentGroups class group codes of each student, by person id
     * @param groupOptions class groups an administrator may enroll a student in
     */
    public PeopleView(List<PersonRow> students, List<TeacherRow> teachers, String query,
                      String section, boolean includeInactive, boolean canWrite,
                      Map<String, String> form, Map<String, String> errors,
                      Map<Long, String> studentGroups, List<Option> groupOptions)
    {
        this(students, teachers, query, section, includeInactive, canWrite, form, errors,
                studentGroups, groupOptions, 1,
                Math.max(1, "teachers".equals(section) ? teachers.size() : students.size()),
                "teachers".equals(section) ? teachers.size() : students.size());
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
     * @param studentGroups class group codes of each student, by person id
     * @param groupOptions class groups an administrator may enroll a student in
     * @param pageNumber one-based page requested
     * @param pageSize maximum number of rows on a page
     * @param totalItems number of records matching the filter
     */
    public PeopleView(List<PersonRow> students, List<TeacherRow> teachers, String query,
                      String section, boolean includeInactive, boolean canWrite,
                      Map<String, String> form, Map<String, String> errors,
                      Map<Long, String> studentGroups, List<Option> groupOptions,
                      int pageNumber, int pageSize, long totalItems)
    {
        PageChrome.Builder chrome = PageChrome.builder(Messages.get("people.title"),
                        Messages.get("people.context"), "people",
                        "/WEB-INF/views/people/index.jsp")
                .description(Messages.get("people.description"))
                .breadcrumb(Messages.get("nav.overview"), "/app")
                .writable(canWrite);

        if (canWrite)
        {
            chrome.headerAction(
                    "teachers".equals(section)
                            ? Messages.get("people.addTeacher")
                            : Messages.get("people.addStudent"),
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
        this.studentGroups = Map.copyOf(studentGroups);
        this.groupOptions = List.copyOf(groupOptions);
        this.pageNumber = Math.max(1, pageNumber);
        this.pageSize = Math.max(1, pageSize);
        this.totalItems = Math.max(0, totalItems);
        this.countLabel = Messages.count((int) Math.min(Integer.MAX_VALUE, totalItems),
                "people.count.one", "people.count.many");
        this.pageEmpty = EmptyState.withAction(Messages.get("empty.people.page.title"),
                Messages.get("empty.people.page.message"),
                Messages.get("people.firstPage"), pageUrl(1));

        if (!query.isBlank())
        {
            this.studentsEmpty = EmptyState.of(Messages.get("empty.people.title"),
                    Messages.get("empty.people.searchMessage"));
            this.teachersEmpty = EmptyState.of(Messages.get("empty.teachers.title"),
                    Messages.get("empty.people.searchMessage"));
        }
        else if (canWrite)
        {
            this.studentsEmpty = EmptyState.withAction(Messages.get("empty.people.title"),
                    Messages.get("empty.people.firstMessage"),
                    Messages.get("people.addStudent"), "/app/people#create-student");
            this.teachersEmpty = EmptyState.withAction(Messages.get("empty.teachers.title"),
                    Messages.get("empty.teachers.firstMessage"),
                    Messages.get("people.addTeacher"),
                    "/app/people?section=teachers#create-teacher");
        }
        else
        {
            this.studentsEmpty = EmptyState.of(Messages.get("empty.people.title"),
                    Messages.get("empty.people.firstMessage"));
            this.teachersEmpty = EmptyState.of(Messages.get("empty.teachers.title"),
                    Messages.get("empty.teachers.firstMessage"));
        }
    }

    /**
     * @brief Marks the page as seen by an account limited to one unit (task PPL-4).
     * @param unitName name of the unit, shown to the user
     * @return this view
     */
    public PeopleView limitedTo(String unitName)
    {
        String note = Messages.get("people.scopeNote", unitName);
        this.scopeNote = "teachers".equals(section)
                ? note + " " + Messages.get("people.scopeTeachers")
                : note;
        return this;
    }

    /**
     * @return the sentence that explains the unit limit, or null when the account has none
     */
    public String getScopeNote()
    {
        return scopeNote;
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

    public Map<Long, String> getStudentGroups()
    {
        return studentGroups;
    }

    public List<Option> getGroupOptions()
    {
        return groupOptions;
    }

    public int getPageNumber()
    {
        return pageNumber;
    }

    public int getPageSize()
    {
        return pageSize;
    }

    public long getTotalItems()
    {
        return totalItems;
    }

    /**
     * @return the last page number, at least one
     */
    public int getTotalPages()
    {
        return (int) Math.max(1, (totalItems + pageSize - 1) / pageSize);
    }

    /**
     * @return a label such as {@code Page 2 of 5}
     */
    public String getPageLabel()
    {
        return Messages.get("common.pagination.page", pageNumber, getTotalPages());
    }

    public boolean isHasPrevious()
    {
        return pageNumber > 1;
    }

    public boolean isHasNext()
    {
        return pageNumber < getTotalPages();
    }

    public boolean isShowPagination()
    {
        return totalItems > 0 && (getTotalPages() > 1 || pageNumber > getTotalPages());
    }

    /**
     * @return true when the requested page is after the last page
     */
    public boolean isBeyondEnd()
    {
        return pageNumber > getTotalPages();
    }

    public String getPreviousUrl()
    {
        return pageUrl(Math.max(1, pageNumber - 1));
    }

    public String getNextUrl()
    {
        return pageUrl(pageNumber + 1);
    }

    public EmptyState getPageEmpty()
    {
        return pageEmpty;
    }

    private String pageUrl(int target)
    {
        StringBuilder url = new StringBuilder("/app/people?section=").append(section);
        if (!query.isBlank())
        {
            url.append("&q=").append(URLEncoder.encode(query, StandardCharsets.UTF_8));
        }
        if (includeInactive)
        {
            url.append("&includeInactive=true");
        }
        url.append("&p=").append(target);
        return url.toString();
    }
}
