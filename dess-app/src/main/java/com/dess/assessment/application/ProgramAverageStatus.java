package com.dess.assessment.application;

/**
 * @brief State of a student's average in one program version (ASM-1).
 */
public enum ProgramAverageStatus
{
    /** Every counted assessment has a grade: the average is known. */
    COMPLETE,
    /** At least one counted assessment has no grade yet: no average is shown. */
    INCOMPLETE,
    /** The program version has no assessment that counts for this student. */
    NO_ASSESSMENT
}
