package com.dess.assessment.application;

import com.dess.assessment.domain.ResultStatus;

import java.math.BigDecimal;
import java.util.List;

/**
 * One line of an imported result sheet and what the check found on it.
 *
 * @param lineNumber         line in the file, counted from 1 with the header line
 * @param registrationNumber registration number as written in the file
 * @param studentName        name of the matching candidate, or an empty string
 * @param note               note as written in the file: a score, ABS or EXC
 * @param studentPersonId    matching candidate, or null when none matches
 * @param status             status read from the note, or null for an empty note
 * @param score              score for a scored line, or null
 * @param problems           readable reasons why the line is refused; empty when accepted
 */
public record ResultSheetLine(int lineNumber, String registrationNumber, String studentName,
                              String note, Long studentPersonId, ResultStatus status,
                              BigDecimal score, List<String> problems)
{
    public ResultSheetLine
    {
        registrationNumber = registrationNumber == null ? "" : registrationNumber;
        studentName = studentName == null ? "" : studentName;
        note = note == null ? "" : note;
        problems = List.copyOf(problems);
    }

    /**
     * @return true when no problem was found
     */
    public boolean accepted()
    {
        return problems.isEmpty();
    }

    /**
     * @return true for an accepted line without a note: the candidate stays "not entered"
     */
    public boolean empty()
    {
        return accepted() && status == null;
    }
}
