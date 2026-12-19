package com.dess.people.application;

/**
 * Creates students from a CSV (comma-separated values), XLSX (Excel workbook) or XML file.
 *
 * <p>Each line goes through the same checks as the student form. Nothing is created unless
 * every line is accepted.</p>
 */
public interface StudentImportService
{
    /**
     * @brief Reads and checks a file without creating anything.
     * @param content raw file content: CSV in UTF-8 or Windows-1252, XLSX or XML
     * @return the line-by-line report
     */
    StudentImportReport check(byte[] content);

    /**
     * @brief Checks a file and creates all its students when every line is accepted.
     * @param content raw file content: CSV in UTF-8 or Windows-1252, XLSX or XML
     * @return the line-by-line report; {@code imported} is true when the students were created
     * @throws com.dess.people.exception.StudentImportFailedException when a student cannot be
     *         saved after the check; no student of the file is kept
     */
    StudentImportReport importStudents(byte[] content);
}
