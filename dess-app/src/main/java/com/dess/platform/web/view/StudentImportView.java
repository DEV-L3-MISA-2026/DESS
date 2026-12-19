package com.dess.platform.web.view;

import com.dess.people.application.StudentImportReport;
import com.dess.shared.i18n.Messages;

import java.util.List;

/**
 * View model for the student import page: the upload form and, after an upload, the
 * line-by-line report.
 */
public final class StudentImportView implements PageView
{
    private final PageChrome chrome;
    private final StudentImportReport report;
    private final String error;

    /**
     * @param report report of the last upload, or null before the first upload
     * @param error  message about the upload itself, or null
     */
    public StudentImportView(StudentImportReport report, String error)
    {
        this.chrome = PageChrome.builder(Messages.get("studentImport.title"),
                        Messages.get("studentImport.context"), "people",
                        "/WEB-INF/views/people/import.jsp")
                .description(Messages.get("studentImport.description"))
                .breadcrumb(Messages.get("people.title"), "/app/people?section=students")
                .writable(true)
                .build();
        this.report = report;
        this.error = error;
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public boolean isHasReport()
    {
        return report != null;
    }

    public List<ImportLineRow> getLines()
    {
        return report == null ? List.of()
                : report.lines().stream().map(ImportLineRow::new).toList();
    }

    public List<String> getFileProblems()
    {
        return report == null ? List.of() : report.fileProblems();
    }

    public boolean isImported()
    {
        return report != null && report.imported();
    }

    public boolean isValid()
    {
        return report != null && report.valid();
    }

    public String getError()
    {
        return error;
    }

    /**
     * @return the counts of accepted and refused lines, or the number of created students
     */
    public String getSummary()
    {
        if (report == null)
        {
            return "";
        }
        if (report.imported())
        {
            return Messages.count(report.lines().size(), "studentImport.created.one",
                    "studentImport.created.many");
        }
        return Messages.get("studentImport.summary", report.acceptedCount(), report.refusedCount());
    }

    /**
     * @return what the user should do next after a check without import
     */
    public String getNextStep()
    {
        if (report == null || report.imported() || report.lines().isEmpty())
        {
            return "";
        }
        return Messages.get(report.valid() ? "studentImport.summaryReady"
                : "studentImport.summaryRefused");
    }
}
