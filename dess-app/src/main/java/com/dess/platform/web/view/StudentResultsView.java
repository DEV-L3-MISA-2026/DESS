package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.List;

/** Student results: only the signed-in student's recorded results. */
public final class StudentResultsView implements PageView
{
    private final PageChrome chrome;
    private final List<StudentResultRow> results;
    private final EmptyState resultsEmpty;
    private final String countLabel;

    /**
     * @param results recorded results
     */
    public StudentResultsView(List<StudentResultRow> results)
    {
        this.chrome = PageChrome.builder(Messages.get("student.results.title"),
                        Messages.get("student.context"), "student-results",
                        "/WEB-INF/views/student/results.jsp")
                .description(Messages.get("student.results.description"))
                .breadcrumb(Messages.get("nav.studentOverview"), "/app/student")
                .build();
        this.results = List.copyOf(results);
        this.resultsEmpty = EmptyState.of(Messages.get("student.results.empty.title"),
                Messages.get("student.results.empty.message"));
        this.countLabel = Messages.count(results.size(),
                "student.count.results.one", "student.count.results.many");
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public List<StudentResultRow> getResults()
    {
        return results;
    }

    public EmptyState getResultsEmpty()
    {
        return resultsEmpty;
    }

    public String getCountLabel()
    {
        return countLabel;
    }
}
