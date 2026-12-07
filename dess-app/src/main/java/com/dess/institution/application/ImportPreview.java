package com.dess.institution.application;

import com.dess.institution.domain.ConfigurationDiff;

import java.util.List;

/**
 * @brief Result of checking an XML file before it replaces the configuration.
 *
 * @param sourceName name of the checked file
 * @param problems   every problem found; empty when the file can be applied
 * @param incoming   institution described by the file, or {@code null} when the file could not be read
 * @param diff       changes the import would make, or {@code null} when the file could not be read
 */
public record ImportPreview(String sourceName, List<ImportProblem> problems, InstitutionInfo incoming,
                            ConfigurationDiff diff)
{
    /**
     * Copies the problem list.
     */
    public ImportPreview
    {
        problems = List.copyOf(problems);
    }

    /**
     * Indicates whether the file can be applied.
     *
     * @return {@code true} when no problem was found
     */
    public boolean valid()
    {
        return problems.isEmpty();
    }

    /**
     * Returns the problems found at one stage.
     *
     * @param kind stage
     * @return the matching problems, in file order
     */
    public List<ImportProblem> problems(ImportProblem.Kind kind)
    {
        return problems.stream().filter(problem -> problem.kind() == kind).toList();
    }
}
