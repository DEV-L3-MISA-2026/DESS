package com.dess.institution.exception;

/**
 * @brief One problem found while reading an XML file, with its position.
 *
 * @param line    line number, starting at 1; 0 when the parser gave none
 * @param column  column number, starting at 1; 0 when the parser gave none
 * @param rule    name of the broken rule, for example {@code cvc-pattern-valid} for a schema rule or
 *                {@code xml-syntax} for a file that is not well formed
 * @param message parser message without the rule prefix
 */
public record XmlIssue(int line, int column, String rule, String message)
{
    private static final java.util.regex.Pattern PREFIX =
        java.util.regex.Pattern.compile("^([a-zA-Z][\\w.-]*(?:\\.[\\w-]+)*): (.*)$", java.util.regex.Pattern.DOTALL);

    /**
     * Builds an issue from a parser message, splitting off a rule prefix such as
     * {@code cvc-complex-type.2.4.a:}.
     *
     * @param line         line number from the parser
     * @param column       column number from the parser
     * @param defaultRule  rule used when the message has no prefix
     * @param rawMessage   message from the parser
     * @return the issue
     */
    public static XmlIssue fromParser(int line, int column, String defaultRule, String rawMessage)
    {
        String text = rawMessage == null ? "" : rawMessage.strip();
        var matcher = PREFIX.matcher(text);

        if (matcher.matches() && matcher.group(1).startsWith("cvc-"))
        {
            return new XmlIssue(Math.max(0, line), Math.max(0, column), matcher.group(1), matcher.group(2));
        }

        return new XmlIssue(Math.max(0, line), Math.max(0, column), defaultRule, text);
    }

    /**
     * Formats the position for messages.
     *
     * @return for example {@code "line 12, column 5"}, or an empty string without a position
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
