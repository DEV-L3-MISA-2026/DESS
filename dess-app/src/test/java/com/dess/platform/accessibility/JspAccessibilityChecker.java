package com.dess.platform.accessibility;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * @brief Static accessibility audit of the JSP pages.
 *
 * <p>The audit expands the static JSP includes and checks the rules that can
 * be decided from the source: language, title, main heading, control names,
 * image alternatives, positive tabindex and the skip link. It is not a
 * replacement for a browser audit: contrast, computed focus order and the
 * name a browser derives from ARIA still need a manual check.</p>
 */
final class JspAccessibilityChecker
{
    private static final Pattern INCLUDE =
            Pattern.compile("<%@\\s*include\\s+file=\"([^\"]+)\"\\s*%>");
    private static final Pattern JSP_COMMENT = Pattern.compile("<%--.*?--%>", Pattern.DOTALL);
    private static final Pattern HTML_LANG =
            Pattern.compile("<html\\b[^>]*\\blang=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE);
    private static final Pattern TITLE = Pattern.compile("<title\\b[^>]*>(.*?)</title>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern ELEMENT_ID = Pattern.compile("\\sid=\"([^\"]+)\"");
    private static final Pattern LABELLED_BY = Pattern.compile("aria-labelledby=\"([^\"]*)\"");
    private static final Pattern H1 = Pattern.compile("<h1\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern TABINDEX =
            Pattern.compile("\\btabindex=\"(-?\\d+)\"", Pattern.CASE_INSENSITIVE);
    private static final Pattern JSP_OUTPUT =
            Pattern.compile("<fmt:message\\b[^>]*/>|<fmt:message\\b[^>]*>.*?</fmt:message>"
                    + "|<c:out\\b[^>]*/>|<%=.*?%>|\\$\\{[^}]*\\}", Pattern.DOTALL);

    private final Path webappRoot;

    JspAccessibilityChecker(Path webappRoot)
    {
        this.webappRoot = webappRoot.toAbsolutePath().normalize();
    }

    /**
     * @brief Audits every full JSP page under {@code WEB-INF/views}.
     *
     * <p>{@code WEB-INF/views/components} holds fragments, not pages. The two
     * legacy root pages are excluded: {@code index.jsp} only redirects to the
     * institution page and {@code export.jsp} returns XML.</p>
     *
     * @return every violation, empty when the pages pass
     * @throws IOException when a page cannot be read
     */
    List<Violation> checkAll() throws IOException
    {
        List<Violation> violations = new ArrayList<>();
        Path views = webappRoot.resolve("WEB-INF/views");
        Path components = views.resolve("components");

        try (Stream<Path> files = Files.walk(views))
        {
            List<Path> pages = files
                    .filter(path -> path.toString().endsWith(".jsp"))
                    .filter(path -> !path.startsWith(components))
                    .sorted()
                    .toList();
            for (Path page : pages)
            {
                String html = strip(expand(page, new TreeSet<>()));
                violations.addAll(checkPage(relative(page), html));
            }
        }

        violations.addAll(checkShell(views.resolve("components/head.jspf")));
        return violations;
    }

    /**
     * @brief Checks one expanded page.
     *
     * @param file page name used in the report
     * @param html expanded page source
     * @return every violation found in the page
     */
    List<Violation> checkPage(String file, String html)
    {
        List<Violation> violations = new ArrayList<>();
        String lower = html.toLowerCase(Locale.ROOT);

        Matcher lang = HTML_LANG.matcher(html);
        if (!lang.find() || lang.group(1).isBlank())
        {
            violations.add(new Violation(file, "html-lang",
                    "the <html> element needs a non-empty lang attribute"));
        }

        Matcher title = TITLE.matcher(html);
        if (!title.find() || textOf(title.group(1)).isBlank())
        {
            violations.add(new Violation(file, "title",
                    "the page needs a non-empty <title>"));
        }

        if (!H1.matcher(html).find())
        {
            violations.add(new Violation(file, "main-heading",
                    "the page needs an <h1>"));
        }

        Matcher tabindex = TABINDEX.matcher(html);
        while (tabindex.find())
        {
            if (Integer.parseInt(tabindex.group(1)) > 0)
            {
                violations.add(new Violation(file, "tabindex",
                        "positive tabindex " + tabindex.group(1)
                                + " breaks the document focus order"));
            }
        }

        for (Tag image : tags(html, "img"))
        {
            if (!hasAttribute(image.attributes(), "alt"))
            {
                violations.add(new Violation(file, "image-alt",
                        "an <img> needs an alt attribute"));
            }
        }

        // A name that points at a missing id is silently dropped by browsers.
        Set<String> ids = new TreeSet<>();
        Matcher idMatch = ELEMENT_ID.matcher(html);
        while (idMatch.find())
        {
            ids.add(idMatch.group(1));
        }
        Matcher labelledBy = LABELLED_BY.matcher(html);
        while (labelledBy.find())
        {
            for (String reference : labelledBy.group(1).trim().split("\\s+"))
            {
                if (!reference.isEmpty() && !reference.contains("$") && !ids.contains(reference))
                {
                    violations.add(new Violation(file, "labelledby-target",
                            "aria-labelledby points at the missing id \"" + reference + "\""));
                }
            }
        }

        Set<String> labelIds = labelIds(html);
        for (String controlName : List.of("input", "select", "textarea"))
        {
            for (Tag control : tags(html, controlName))
            {
                if ("input".equals(controlName) && isButtonLike(control.attributes()))
                {
                    continue;
                }
                if (hasAriaName(control.attributes()))
                {
                    continue;
                }
                String id = attribute(control.attributes(), "id");
                if (!id.isBlank() && labelIds.contains(id))
                {
                    continue;
                }
                if (isInsideLabel(lower, control.start()))
                {
                    continue;
                }
                violations.add(new Violation(file, "control-name",
                        "<" + controlName + "> without a label, aria-label or "
                                + "aria-labelledby"));
            }
        }

        for (Tag button : tags(html, "button"))
        {
            if (isHidden(button.attributes()))
            {
                continue;
            }
            if (!hasAccessibleText(button.attributes(), body(html, button, "button")))
            {
                violations.add(new Violation(file, "button-name",
                        "<button> without text, aria-label or aria-labelledby"));
            }
        }

        for (Tag anchor : tags(html, "a"))
        {
            if (!hasAccessibleText(anchor.attributes(), body(html, anchor, "a")))
            {
                violations.add(new Violation(file, "link-name",
                        "<a> without text, aria-label or aria-labelledby"));
            }
        }

        if (lower.contains("dess-skip-link"))
        {
            if (!lower.contains("href=\"#main-content\""))
            {
                violations.add(new Violation(file, "skip-link",
                        "the skip link must target #main-content"));
            }
            if (!lower.contains("id=\"main-content\""))
            {
                violations.add(new Violation(file, "skip-link",
                        "the page has no main element with id=\"main-content\""));
            }
        }

        return violations;
    }

    private List<Violation> checkShell(Path head) throws IOException
    {
        List<Violation> violations = new ArrayList<>();
        if (!Files.exists(head))
        {
            violations.add(new Violation(relative(head), "shell",
                    "the shared head fragment is missing"));
            return violations;
        }

        String html = strip(expand(head, new TreeSet<>()));
        String lower = html.toLowerCase(Locale.ROOT);
        int skipLink = lower.indexOf("dess-skip-link");
        int shell = lower.indexOf("dess-shell");
        if (skipLink < 0)
        {
            violations.add(new Violation(relative(head), "skip-link",
                    "the shared head needs a skip link"));
        }
        else if (shell >= 0 && skipLink > shell)
        {
            violations.add(new Violation(relative(head), "skip-link",
                    "the skip link must come before the navigation shell"));
        }
        if (!lower.contains("id=\"main-content\""))
        {
            violations.add(new Violation(relative(head), "skip-link",
                    "the shared head needs a main element with id=\"main-content\""));
        }
        return violations;
    }

    private String expand(Path file, Set<Path> stack) throws IOException
    {
        Path normalized = file.toAbsolutePath().normalize();
        if (!stack.add(normalized))
        {
            return "";
        }

        String source = Files.readString(normalized);
        Matcher matcher = INCLUDE.matcher(source);
        StringBuilder expanded = new StringBuilder();
        int last = 0;
        while (matcher.find())
        {
            expanded.append(source, last, matcher.start());
            String target = matcher.group(1);
            Path included = target.startsWith("/")
                    ? webappRoot.resolve(target.substring(1))
                    : normalized.getParent().resolve(target);
            if (Files.exists(included))
            {
                expanded.append(expand(included, stack));
            }
            else
            {
                expanded.append("<!-- missing include: ").append(target).append(" -->");
            }
            last = matcher.end();
        }
        expanded.append(source.substring(last));
        stack.remove(normalized);
        return expanded.toString();
    }

    private static String strip(String html)
    {
        return JSP_COMMENT.matcher(html).replaceAll("");
    }

    private static Set<String> labelIds(String html)
    {
        Set<String> ids = new TreeSet<>();
        for (Tag label : tags(html, "label"))
        {
            String target = attribute(label.attributes(), "for");
            if (!target.isBlank())
            {
                ids.add(target);
            }
        }
        return ids;
    }

    private static boolean isButtonLike(String attributes)
    {
        String type = attribute(attributes, "type").toLowerCase(Locale.ROOT);
        return Set.of("hidden", "submit", "button", "reset", "image").contains(type);
    }

    private static boolean hasAriaName(String attributes)
    {
        return !attribute(attributes, "aria-label").isBlank()
                || !attribute(attributes, "aria-labelledby").isBlank();
    }

    private static boolean hasAccessibleText(String attributes, String body)
    {
        if (hasAriaName(attributes))
        {
            return true;
        }
        if (!textOf(body).isBlank())
        {
            return true;
        }
        for (Tag image : tags(body, "img"))
        {
            if (!attribute(image.attributes(), "alt").isBlank())
            {
                return true;
            }
        }
        return false;
    }

    private static boolean isHidden(String attributes)
    {
        return "true".equalsIgnoreCase(attribute(attributes, "aria-hidden"))
                || Pattern.compile("(?<![\\w-])hidden(?![\\w-])", Pattern.CASE_INSENSITIVE)
                        .matcher(attributes).find();
    }

    private static boolean isInsideLabel(String lowerHtml, int position)
    {
        return lowerHtml.lastIndexOf("<label", position)
                > lowerHtml.lastIndexOf("</label>", position);
    }

    private static String textOf(String body)
    {
        String withoutOutput = JSP_OUTPUT.matcher(body).replaceAll("X");
        return withoutOutput.replaceAll("<[^>]*>", " ").replaceAll("\\s+", " ").trim();
    }

    private static String body(String html, Tag opening, String name)
    {
        String lower = html.toLowerCase(Locale.ROOT);
        int end = lower.indexOf("</" + name + ">", opening.end());
        return end < 0 ? "" : html.substring(opening.end() + 1, end);
    }

    private static List<Tag> tags(String html, String name)
    {
        List<Tag> tags = new ArrayList<>();
        String lower = html.toLowerCase(Locale.ROOT);
        String needle = "<" + name.toLowerCase(Locale.ROOT);
        int from = 0;
        while (true)
        {
            int start = lower.indexOf(needle, from);
            if (start < 0)
            {
                break;
            }
            int after = start + needle.length();
            if (after < html.length() && isNameCharacter(html.charAt(after)))
            {
                from = after;
                continue;
            }
            int end = tagEnd(html, after);
            if (end < 0)
            {
                break;
            }
            tags.add(new Tag(start, end, html.substring(after, end)));
            from = end + 1;
        }
        return tags;
    }

    private static int tagEnd(String html, int from)
    {
        char quote = 0;
        for (int index = from; index < html.length(); index++)
        {
            char character = html.charAt(index);
            if (quote != 0)
            {
                if (character == quote)
                {
                    quote = 0;
                }
            }
            else if (character == '"' || character == '\'')
            {
                quote = character;
            }
            else if (character == '>')
            {
                return index;
            }
        }
        return -1;
    }

    private static boolean isNameCharacter(char character)
    {
        return Character.isLetterOrDigit(character) || character == '-' || character == ':';
    }

    private static String attribute(String attributes, String name)
    {
        Matcher matcher = Pattern.compile("(?<![\\w-])" + Pattern.quote(name)
                        + "\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')", Pattern.CASE_INSENSITIVE)
                .matcher(attributes);
        if (!matcher.find())
        {
            return "";
        }
        return matcher.group(1) != null ? matcher.group(1) : matcher.group(2);
    }

    private static boolean hasAttribute(String attributes, String name)
    {
        return Pattern.compile("(?<![\\w-])" + Pattern.quote(name) + "\\s*=",
                        Pattern.CASE_INSENSITIVE)
                .matcher(attributes).find();
    }

    private String relative(Path path)
    {
        return webappRoot.relativize(path.toAbsolutePath().normalize()).toString();
    }

    record Violation(String file, String rule, String detail)
    {
        @Override
        public String toString()
        {
            return file + ": " + rule + " - " + detail;
        }
    }

    private record Tag(int start, int end, String attributes)
    {
    }
}
