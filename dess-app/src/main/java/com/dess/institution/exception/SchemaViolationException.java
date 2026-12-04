package com.dess.institution.exception;

import java.util.ArrayList;
import java.util.List;

/**
 * @brief The XML document is well-formed but violates {@code institution.xsd}.
 *
 * <p>The individual violations are kept so that callers can display them.</p>
 */
public class SchemaViolationException extends ConfigurationLoadException
{
    private static final long serialVersionUID = 1L;

    private final ArrayList<XmlIssue> issues;

    /**
     * Creates an exception for a list of schema problems.
     *
     * @param source name of the rejected source
     * @param issues problems with their position and rule
     */
    public SchemaViolationException(String source, List<XmlIssue> issues)
    {
        super("File " + source + " does not comply with the XSD schema: "
              + String.join("; ", issues.stream().map(SchemaViolationException::describe).toList()));
        this.issues = new ArrayList<>(issues);
    }

    /**
     * Returns the problems as human-readable text.
     *
     * @return one line per problem, for example {@code "line 4, column 9: ..."}
     */
    public List<String> getViolations()
    {
        return issues.stream().map(SchemaViolationException::describe).toList();
    }

    /**
     * Returns the problems with their position and rule.
     *
     * @return an immutable copy of the problems
     */
    public List<XmlIssue> getIssues()
    {
        return List.copyOf(issues);
    }

    private static String describe(XmlIssue issue)
    {
        return issue.position() + ": " + issue.rule() + ": " + issue.message();
    }
}
