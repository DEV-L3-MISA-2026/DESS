package com.dess.academic.application;

import java.util.List;
import java.util.UUID;

/** Curriculum of a program version: modules (courses) with their credits. */
public interface ProgramVersionCurriculumService {

    /**
     * @brief Defines the credit range (min / max) of a program version.
     *
     * @param command version id, min credits and optional max credits
     * @throws com.dess.academic.exception.ProgramVersionNotFoundException when the version is unknown
     * @throws com.dess.academic.exception.InvalidProgramVersionCreditsException
     *         when the current total is outside the new range
     */
    void setCreditRange(SetProgramVersionCreditRangeCommand command);

    /**
     * @brief Adds a module (course) with its credits to a program version.
     *
     * @param command version id, course id and credits
     * @return the stored module view
     * @throws com.dess.academic.exception.ProgramVersionNotFoundException when the version is unknown
     * @throws com.dess.academic.exception.CourseNotFoundException when the course is unknown
     * @throws com.dess.academic.exception.DuplicateProgramVersionModuleException
     *         when the course is already a module of the version
     * @throws com.dess.academic.exception.InvalidProgramVersionCreditsException
     *         when the new total would be outside the declared range
     */
    ProgramVersionModuleView addModule(AddProgramVersionModuleCommand command);

    /**
     * @brief Removes a module from a program version.
     *
     * @param programVersionId version that owns the module
     * @param courseId course to detach
     * @throws com.dess.academic.exception.ProgramVersionNotFoundException
     *         when the version is unknown
     * @throws com.dess.academic.exception.ProgramVersionModuleNotFoundException
     *         when the course is not a module of the version
     * @throws com.dess.academic.exception.InvalidProgramVersionCreditsException
     *         when the new total would be below the minimum
     */
    void removeModule(long programVersionId, UUID courseId);

    /**
     * @param programVersionId version whose modules are listed
     * @return the modules of the version with their credits, sorted by course code
     * @throws com.dess.academic.exception.ProgramVersionNotFoundException
     *         when the version is unknown
     */
    List<ProgramVersionModuleView> listModules(long programVersionId);

    /**
     * @param programVersionId version whose total is computed
     * @return the sum of credits of all modules of the version
     * @throws com.dess.academic.exception.ProgramVersionNotFoundException
     *         when the version is unknown
     */
    long totalCredits(long programVersionId);
}
