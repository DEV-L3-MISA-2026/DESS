package com.dess.institution.application.impl;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @brief Finds where an element is declared in an XML text, to give business errors a line.
 *
 * <p>The schema check has already accepted the file, so a simple search on the start tags is
 * enough. When nothing matches, the position is unknown (line 0).</p>
 */
final class XmlPositions
{
    private final String text;

    /**
     * Creates a locator for one document.
     *
     * @param text XML document
     */
    XmlPositions(String text)
    {
        this.text = text;
    }

    /**
     * Returns the position of the element named by a rule subject.
     *
     * @param subject {@code institution}, {@code type:CODE}, {@code pair:PARENT>CHILD} or {@code unit:ID}
     * @return {line, column}, or {0, 0} when the element is not found
     */
    int[] of(String subject)
    {
        if (subject == null)
        {
            return new int[]{0, 0};
        }

        if (subject.equals("institution"))
        {
            return find("<institution\\b");
        }

        if (subject.startsWith("unit:"))
        {
            return find("<unit\\b[^>]*?\\bid\\s*=\\s*[\"']" + Pattern.quote(subject.substring(5)) + "[\"']");
        }

        if (subject.startsWith("type:"))
        {
            return find("<type\\b[^>]*?\\bcode\\s*=\\s*[\"']" + Pattern.quote(subject.substring(5)) + "[\"']");
        }

        if (subject.startsWith("pair:") && subject.contains(">"))
        {
            String parent = Pattern.quote(subject.substring(5, subject.indexOf('>')));
            String child = Pattern.quote(subject.substring(subject.indexOf('>') + 1));

            // Attribute order is free in XML, so both orders are accepted.
            return find("<allow\\b(?=[^>]*\\bparent\\s*=\\s*[\"']" + parent + "[\"'])"
                        + "(?=[^>]*\\bchild\\s*=\\s*[\"']" + child + "[\"'])");
        }

        return new int[]{0, 0};
    }

    private int[] find(String regex)
    {
        Matcher matcher = Pattern.compile(regex).matcher(text);

        if (!matcher.find())
        {
            return new int[]{0, 0};
        }

        int offset = matcher.start();
        int line = 1;
        int lineStart = 0;

        for (int index = 0; index < offset; index++)
        {
            if (text.charAt(index) == '\n')
            {
                line++;
                lineStart = index + 1;
            }
        }

        return new int[]{line, offset - lineStart + 1};
    }
}
