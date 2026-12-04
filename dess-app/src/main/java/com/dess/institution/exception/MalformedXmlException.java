package com.dess.institution.exception;

/**
 * @brief The configuration file is not well-formed XML.
 *
 * <p>Typical causes are mismatched tags and forbidden DOCTYPE declarations.</p>
 */
public class MalformedXmlException extends ConfigurationLoadException
{
    private static final long serialVersionUID = 1L;

    private final XmlIssue issue;

    /**
     * Creates an exception without a known position.
     *
     * @param message human-readable message
     * @param cause   parser exception
     */
    public MalformedXmlException(String message, Throwable cause)
    {
        this(message, cause, new XmlIssue(0, 0, "xml-syntax", message));
    }

    /**
     * Creates an exception with the position reported by the parser.
     *
     * @param message human-readable message
     * @param cause   parser exception
     * @param issue   position and parser message
     */
    public MalformedXmlException(String message, Throwable cause, XmlIssue issue)
    {
        super(message, cause);
        this.issue = issue;
    }

    /**
     * Returns the position and parser message of the problem.
     *
     * @return the problem; its line is 0 when the parser gave none
     */
    public XmlIssue getIssue()
    {
        return issue;
    }
}
