package com.dess.academic.domain;

/**
 * How a retake grade counts in the program average of a student (ASM-1, DEC-2).
 *
 * <p>The professor chooses one rule per program, among the three shown on the
 * program averages page. The rule is stored on the program, so every student
 * of that program is averaged the same way.</p>
 */
public enum RetakeRule
{
    /** The better of the normal grade and the retake grades counts. */
    BEST,
    /** The retake grade replaces the normal grade, whatever the comparison. */
    REPLACE,
    /** The normal grade and the retake grades all count, averaged together. */
    AVERAGE
}
