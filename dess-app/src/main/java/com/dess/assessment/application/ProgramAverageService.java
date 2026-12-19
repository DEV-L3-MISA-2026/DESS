package com.dess.assessment.application;

import java.util.List;

/**
 * @brief General average of students in a program version (ASM-1).
 *
 * <p>The rules are in {@link ProgramAverageRules}. An assessment counts for a student when its
 * course is a module of the program version, it is active and not a retake, and it either names
 * no student group or names a group the student belongs to. Retakes are folded into the line of
 * the assessment they retake.</p>
 */
public interface ProgramAverageService
{
    /**
     * @brief Averages of every student enrolled in the version and not withdrawn.
     * @param programVersionId program version
     * @return one average per student, in enrollment order
     */
    List<ProgramAverage> forProgramVersion(long programVersionId);

    /**
     * @brief Average of one student in one program version.
     * @param programVersionId program version
     * @param studentPersonId  student
     * @return the average, or INCOMPLETE / NO_ASSESSMENT without an average
     */
    ProgramAverage forStudent(long programVersionId, long studentPersonId);
}
