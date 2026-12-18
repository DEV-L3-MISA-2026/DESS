package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.List;

/** Student exams: exam sessions where the student is a candidate. */
public final class StudentExamsView implements PageView
{
    private final PageChrome chrome;
    private final List<StudentExamRow> exams;
    private final EmptyState examsEmpty;
    private final String countLabel;

    /**
     * @param exams exam sessions, earliest first
     */
    public StudentExamsView(List<StudentExamRow> exams)
    {
        this.chrome = PageChrome.builder(Messages.get("student.exams.title"),
                        Messages.get("student.context"), "student-exams",
                        "/WEB-INF/views/student/exams.jsp")
                .description(Messages.get("student.exams.description"))
                .breadcrumb(Messages.get("nav.studentOverview"), "/app/student")
                .build();
        this.exams = List.copyOf(exams);
        this.examsEmpty = EmptyState.of(Messages.get("student.exams.empty.title"),
                Messages.get("student.exams.empty.message"));
        this.countLabel = Messages.count(exams.size(),
                "student.count.exams.one", "student.count.exams.many");
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public List<StudentExamRow> getExams()
    {
        return exams;
    }

    public EmptyState getExamsEmpty()
    {
        return examsEmpty;
    }

    public String getCountLabel()
    {
        return countLabel;
    }
}
