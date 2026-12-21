package com.dess.platform.web.view;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

/**
 * @brief Keeps the parts of the sidebar that the compact rail needs.
 *
 * <p>A merge once dropped the rail toggle, the label wrappers and the tooltips while
 * the CSS and the script still expected them. On wide screens the sidebar could then
 * no longer be collapsed, and a rail restored from a previous visit could not be
 * expanded again.</p>
 */
class SidebarMarkupTest
{
    private static final Path SIDEBAR =
            Path.of("src/main/webapp/WEB-INF/views/components/sidebar.jsp");

    @Test
    void theSidebarHasTheRailToggleWithItsAccessibleState() throws IOException
    {
        String sidebar = Files.readString(SIDEBAR);
        Matcher toggle = Pattern.compile("<button[^>]*class=\"dess-sidebar-toggle\"[^>]*>",
                Pattern.DOTALL).matcher(sidebar);

        assertTrue(toggle.find(), "the rail toggle is missing from the sidebar");
        String tag = toggle.group();
        assertTrue(tag.contains("data-nav-toggle"), tag);
        assertTrue(tag.contains("aria-controls=\"dess-sidebar\""), tag);
        assertTrue(tag.contains("aria-expanded="), tag);
        assertTrue(tag.contains("aria-label="), tag);
    }

    @Test
    void everyNavigationLinkKeepsATooltipAndAHiddenLabel() throws IOException
    {
        String sidebar = Files.readString(SIDEBAR) + Files.readString(
            SIDEBAR.resolveSibling("permission-navigation.jspf"));
        Matcher link = Pattern.compile("<a class=\"dess-nav-link\".*?</a>", Pattern.DOTALL)
                .matcher(sidebar);
        int links = 0;

        while (link.find())
        {
            links++;
            String markup = link.group();
            assertTrue(markup.contains("data-tooltip="), "no tooltip: " + markup);
            assertTrue(markup.contains("class=\"dess-nav-label\""), "no label wrapper: " + markup);
        }

        assertTrue(links > 0, "no navigation link found");
        assertEquals(links, count(sidebar, "class=\"dess-nav-label\""));
    }

    @Test
    void theSidebarHasNoSessionRequestsEntry() throws IOException
    {
        String sidebar = Files.readString(SIDEBAR);

        assertFalse(sidebar.contains("/app/exam-sessions/requests"), sidebar);
        assertFalse(sidebar.contains("nav.sessionRequests"), sidebar);
        assertTrue(sidebar.contains("/app/professor/courses"), sidebar);
    }

    @Test
    void restrictedUsersSeeEveryModuleGrantedByPermission() throws IOException
    {
        String sidebar = Files.readString(SIDEBAR);
        String permissionNavigation = Files.readString(SIDEBAR.resolveSibling(
                "permission-navigation.jspf"));

        assertTrue(sidebar.contains("${studentOnly or professorOnly}"), sidebar);
        assertTrue(sidebar.contains("permission-navigation.jspf"), sidebar);
        for (String permission : new String[]{"institution:read", "people:read",
                "academic:read", "scheduling:read", "assessment:read", "security:manage"})
        {
            assertTrue(permissionNavigation.contains("isPermitted('" + permission + "')"),
                    permission);
        }
    }

    private static int count(String text, String part)
    {
        return text.split(Pattern.quote(part), -1).length - 1;
    }
}
