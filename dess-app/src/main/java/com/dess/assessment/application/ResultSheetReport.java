package com.dess.assessment.application;

import java.util.List;
import java.util.Set;

/**
 * Line-by-line result of reading a professor's result sheet.
 *
 * @param lines            every line of the sheet, in file order
 * @param fileProblems     problems with the whole file, such as a missing column
 * @param unusedColumns    columns the import does not read, such as names; shown, not refused
 * @param missingCount     candidates of the session that the sheet does not mention
 * @param imported         true when the results of this report were saved
 * @param saved            candidates whose result was recorded or corrected
 * @param unchanged        candidates whose result was already the same
 */
public record ResultSheetReport(List<ResultSheetLine> lines, List<String> fileProblems,
                                List<String> unusedColumns, int missingCount, boolean imported,
                                Set<Long> saved, Set<Long> unchanged)
{
    public ResultSheetReport
    {
        lines = List.copyOf(lines);
        fileProblems = List.copyOf(fileProblems);
        unusedColumns = List.copyOf(unusedColumns);
        saved = Set.copyOf(saved);
        unchanged = Set.copyOf(unchanged);
    }

    /**
     * @return a report that holds only problems with the whole file
     */
    public static ResultSheetReport fileProblem(String problem)
    {
        return new ResultSheetReport(List.of(), List.of(problem), List.of(), 0, false,
                Set.of(), Set.of());
    }

    /**
     * @return true when the sheet has at least one note and no problem
     */
    public boolean valid()
    {
        return fileProblems.isEmpty()
                && lines.stream().allMatch(ResultSheetLine::accepted)
                && lines.stream().anyMatch(line -> !line.empty());
    }

    /**
     * @return the number of refused lines
     */
    public long refusedCount()
    {
        return lines.stream().filter(line -> !line.accepted()).count();
    }

    /**
     * @return the number of accepted lines with a note
     */
    public long readyCount()
    {
        return lines.stream().filter(line -> line.accepted() && !line.empty()).count();
    }

    /**
     * @param outcome what the batch saved
     * @return the same report, marked as imported
     */
    public ResultSheetReport withOutcome(ResultBatchOutcome outcome)
    {
        return new ResultSheetReport(lines, fileProblems, unusedColumns, missingCount, true,
                outcome.saved(), outcome.unchanged());
    }
}
