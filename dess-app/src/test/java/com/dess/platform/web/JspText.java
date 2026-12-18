package com.dess.platform.web;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Test helper: finds words a JSP shows as they are, instead of through a message key. */
final class JspText
{
    private JspText()
    {
    }

    /**
     * @param name page name, used in the report
     * @param page JSP source
     * @return "name: text" for each piece of text written between two HTML tags
     */
    static List<String> hardCoded(String name, String page)
    {
        // JSTL tags may sit inside an HTML attribute, so remove them first; what is left
        // between two HTML tags is text the browser shows.
        String markup = page.replaceAll("(?s)<script.*?</script>", "")
                .replaceAll("(?s)<%.*?%>", "")
                .replaceAll("(?s)</?(c|fmt|fn):[^>]*>", "");
        List<String> found = new ArrayList<>();
        Matcher text = Pattern.compile(">([^<>]*[A-Za-z]{2,}[^<>]*)<").matcher(markup);
        while (text.find())
        {
            String value = text.group(1).trim();
            if (!value.isEmpty() && !value.startsWith("${") && !value.startsWith("&")
                    && !value.equals("UTC") && !value.equals("(UTC)."))
            {
                found.add(name + ": " + value);
            }
        }
        return found;
    }
}
