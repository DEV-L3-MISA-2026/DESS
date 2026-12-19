package com.dess.platform.web.view;

import com.dess.people.application.StudentImportLine;

import java.util.List;

/**
 * One line of the student import report, with getters for the JSP.
 */
public final class ImportLineRow
{
    private final StudentImportLine line;

    /**
     * @param line checked line from the import service
     */
    public ImportLineRow(StudentImportLine line)
    {
        this.line = line;
    }

    public int getLineNumber()
    {
        return line.lineNumber();
    }

    public String getDisplayName()
    {
        return line.displayName();
    }

    public String getEmail()
    {
        return line.email();
    }

    public String getRegistrationNumber()
    {
        return line.registrationNumber();
    }

    public boolean isAccepted()
    {
        return line.accepted();
    }

    public List<String> getProblems()
    {
        return line.problems();
    }
}
