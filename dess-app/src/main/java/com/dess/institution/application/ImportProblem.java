package com.dess.institution.application;

/**
 * @brief One reason why an XML file cannot be imported.
 *
 * @param kind    stage that found the problem
 * @param line    line in the file, starting at 1; 0 when unknown
 * @param column  column in the file, starting at 1; 0 when unknown
 * @param rule    short name of the broken rule, for example {@code xml-syntax},
 *                {@code cvc-pattern-valid} or {@code unit-allowed-relation}
 * @param subject element concerned, for example {@code unit:faculte-droit}; empty for format problems
 * @param message human-readable explanation
 */
public record ImportProblem(Kind kind, int line, int column, String rule, String subject, String message)
{
    /**
     * @brief Stage of the import that found a problem.
     */
    public enum Kind
    {
        /** The file is not well-formed XML. */
        XML,
        /** The file breaks {@code institution.xsd}. */
        SCHEMA,
        /** The file is valid XML but breaks a business rule. */
        RULE
    }

    /**
     * Formats the position for display.
     *
     * @return for example {@code "line 12, column 5"}, or an empty string when unknown
     */
    public String position()
    {
        if (line <= 0)
        {
            return "";
        }

        return column > 0 ? "line " + line + ", column " + column : "line " + line;
    }
}
