package com.dess.platform.accessibility;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.dess.platform.accessibility.JspAccessibilityChecker.Violation;

/**
 * @brief Accessibility audit of the JSP pages.
 *
 * <p>The first test audits every real page. The other tests prove that the
 * checker rejects a broken page, so a green audit means something.</p>
 */
class JspAccessibilityTest
{
    private static final String VALID_PAGE = """
            <!DOCTYPE html>
            <html lang="en">
            <head><title>Page</title></head>
            <body>
            <a class="dess-skip-link" href="#main-content">Skip to main content</a>
            <main id="main-content" tabindex="-1">
            <h1>Page title</h1>
            <form>
            <label for="name">Name</label>
            <input id="name" name="name">
            <label>Email <input name="email" type="email"></label>
            <input name="token" type="hidden">
            <input name="search" type="search" aria-label="Search">
            <select name="kind" aria-labelledby="kind-label">
                <option>One</option>
            </select>
            <span id="kind-label">Kind</span>
            <textarea name="notes" aria-label="Notes"></textarea>
            <img src="x.png" alt="">
            <button type="submit">Save</button>
            <a href="/home">Home</a>
            </form>
            </main>
            </body>
            </html>
            """;

    @Test
    void everyApplicationPagePassesTheAudit() throws IOException
    {
        JspAccessibilityChecker checker = new JspAccessibilityChecker(Path.of("src/main/webapp"));

        List<Violation> violations = checker.checkAll();

        assertTrue(violations.isEmpty(), () -> "Accessibility violations:\n"
                + String.join("\n", violations.stream().map(Violation::toString).toList()));
    }

    @Test
    void acceptsExplicitImplicitAndAriaLabels()
    {
        assertTrue(violations(VALID_PAGE).isEmpty(), () -> violations(VALID_PAGE).toString());
    }

    @Test
    void rejectsAControlWithoutAName()
    {
        assertRule(VALID_PAGE.replace("<input id=\"name\" name=\"name\">",
                "<input name=\"name\">"), "control-name");
    }

    @Test
    void rejectsAnImageWithoutAlt()
    {
        assertRule(VALID_PAGE.replace("alt=\"\"", ""), "image-alt");
    }

    @Test
    void rejectsAPositiveTabindex()
    {
        assertRule(VALID_PAGE.replace("tabindex=\"-1\"", "tabindex=\"3\""), "tabindex");
    }

    @Test
    void rejectsAMissingMainHeading()
    {
        assertRule(VALID_PAGE.replace("<h1>Page title</h1>", "<h2>Page title</h2>"),
                "main-heading");
    }

    @Test
    void rejectsAMissingLanguage()
    {
        assertRule(VALID_PAGE.replace("lang=\"en\"", ""), "html-lang");
    }

    @Test
    void rejectsAnEmptyTitle()
    {
        assertRule(VALID_PAGE.replace("<title>Page</title>", "<title></title>"), "title");
    }

    @Test
    void rejectsAButtonWithoutAName()
    {
        assertRule(VALID_PAGE.replace("<button type=\"submit\">Save</button>",
                "<button type=\"submit\"></button>"), "button-name");
    }

    @Test
    void rejectsALinkWithoutAName()
    {
        assertRule(VALID_PAGE.replace("<a href=\"/home\">Home</a>",
                "<a href=\"/home\"></a>"), "link-name");
    }

    @Test
    void rejectsASkipLinkWithoutItsTarget()
    {
        assertRule(VALID_PAGE.replace("href=\"#main-content\"", "href=\"#content\""),
                "skip-link");
    }

    @Test
    void ignoresAHiddenScrimButton()
    {
        String html = VALID_PAGE.replace("</form>",
                "<button type=\"button\" aria-hidden=\"true\" hidden></button></form>");

        assertTrue(violations(html).isEmpty(), () -> violations(html).toString());
    }

    @Test
    void rejectsALabelledByThatPointsAtAMissingId()
    {
        assertRule(VALID_PAGE.replace("<main", "<section aria-labelledby=\"gone\"></section><main"),
                "labelledby-target");
    }

    @Test
    void acceptsALabelledByThatPointsAtAnExistingId()
    {
        List<Violation> found = violations(VALID_PAGE.replace("<main",
                "<h2 id=\"here\">Here</h2><section aria-labelledby=\"here\"></section><main"));

        assertTrue(found.stream().noneMatch(v -> v.rule().equals("labelledby-target")),
                found.toString());
    }

    private static void assertRule(String html, String rule)
    {
        List<Violation> violations = violations(html);
        assertTrue(violations.stream().anyMatch(violation -> violation.rule().equals(rule)),
                () -> "expected rule " + rule + " in " + violations);
    }

    private static List<Violation> violations(String html)
    {
        return new JspAccessibilityChecker(Path.of("src/main/webapp"))
                .checkPage("test.jsp", html);
    }
}
