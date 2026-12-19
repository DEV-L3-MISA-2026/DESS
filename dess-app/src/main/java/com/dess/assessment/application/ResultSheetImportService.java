package com.dess.assessment.application;

import java.util.UUID;

/**
 * Imports the result sheet a professor sends for one exam session (task ASM-2, point 2).
 *
 * <p>The sheet is a CSV or XLSX file with a registration number column and a note column. A
 * note is a score, {@code ABS} for absent or {@code EXC} for excused. Every line goes through
 * the same checks as the manual entry form; nothing is saved unless the whole sheet is
 * valid.</p>
 */
public interface ResultSheetImportService
{
    /**
     * @brief Reads and checks a sheet without saving anything.
     * @param examSessionId session whose candidates the sheet lists
     * @param content       raw file content
     * @return the line-by-line report
     */
    ResultSheetReport check(UUID examSessionId, byte[] content);

    /**
     * @brief Checks a sheet and saves all its results when every line is accepted.
     * @param examSessionId session whose candidates the sheet lists
     * @param content       raw file content
     * @param enteredBy     signed-in account
     * @return the report; {@code imported} is true when the results were saved
     * @throws com.dess.assessment.exception.ResultBatchFailedException when a result is
     *         refused while saving; no result of the sheet is kept
     */
    ResultSheetReport importSheet(UUID examSessionId, byte[] content, String enteredBy);
}
