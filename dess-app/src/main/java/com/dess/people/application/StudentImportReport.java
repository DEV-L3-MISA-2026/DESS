package com.dess.people.application;

import java.util.List;

/**
 * Result of reading a student file, line by line.
 *
 * <p>The import is all or nothing: students are created only when the file has no problem
 * at all. A half-imported file would leave the user guessing which students exist.</p>
 *
 * @param lines        every student line of the file, in file order
 * @param fileProblems problems that concern the whole file, such as a missing column
 * @param imported     true when the students of this report were created
 */
public record StudentImportReport(List<StudentImportLine> lines, List<String> fileProblems,
                                  boolean imported)
{
    public StudentImportReport
    {
        lines = List.copyOf(lines);
        fileProblems = List.copyOf(fileProblems);
    }

    /**
     * @brief Tells whether the file can be imported as a whole.
     * @return true when the file has at least one line and no problem
     */
    public boolean valid()
    {
        return fileProblems.isEmpty() && !lines.isEmpty()
                && lines.stream().allMatch(StudentImportLine::accepted);
    }

    /**
     * @return the number of lines without a problem
     */
    public long acceptedCount()
    {
        return lines.stream().filter(StudentImportLine::accepted).count();
    }

    /**
     * @return the number of refused lines
     */
    public long refusedCount()
    {
        return lines.size() - acceptedCount();
    }

    /**
     * @param imported the new imported flag
     * @return the same report with another imported flag
     */
    public StudentImportReport withImported(boolean imported)
    {
        return new StudentImportReport(lines, fileProblems, imported);
    }
}
