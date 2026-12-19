package com.dess.assessment.domain;

/**
 * @brief The status of a result.
 *
 * <p>A result records the outcome of one attempt. The program average
 * (ASM-1, DEC-2) is computed from these outcomes by
 * {@code ProgramAverageRules}: ABSENT and EXCUSED count as 0 with their
 * credits kept, and a retake counts only when it is better than the
 * normal grade. Ranking is not part of the project for now.</p>
 */
public enum ResultStatus
{
    /** A score was entered for the student. */
    SCORED,
    /** The student was absent from the exam session. No score. */
    ABSENT,
    /** The student was excused from the exam session. No score. */
    EXCUSED
}
