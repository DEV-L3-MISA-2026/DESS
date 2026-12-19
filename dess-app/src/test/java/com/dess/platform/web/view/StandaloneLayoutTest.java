package com.dess.platform.web.view;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @brief SH-3: the first institution setup is shown without the sidebar.
 */
class StandaloneLayoutTest
{
    private static final Path COMPONENTS = Path.of("src/main/webapp/WEB-INF/views/components");

    @Test
    void aPageKeepsTheShellByDefault()
    {
        PageChrome chrome = PageChrome.builder("Title", "Context", "overview", "/x.jsp").build();

        assertFalse(chrome.standalone());
    }

    @Test
    void theFirstSetupIsStandaloneWithoutABreadcrumb()
    {
        PageChrome chrome = setup(false).getChrome();

        assertTrue(chrome.standalone());
        assertEquals("", chrome.breadcrumbParentHref());
    }

    @Test
    void editingAnExistingInstitutionKeepsTheShellAndTheBreadcrumb()
    {
        PageChrome chrome = setup(true).getChrome();

        assertFalse(chrome.standalone());
        assertEquals("/app/institution", chrome.breadcrumbParentHref());
    }

    @Test
    void theShellSkipsTheSidebarAndTheDrawerControlOnStandalonePages() throws IOException
    {
        String head = Files.readString(COMPONENTS.resolve("head.jspf"));
        String topbar = Files.readString(COMPONENTS.resolve("topbar.jsp"));

        int guard = head.indexOf("<c:if test=\"${not standaloneLayout}\">");
        int sidebar = head.indexOf("components/sidebar.jsp");
        assertTrue(guard >= 0 && guard < sidebar, "the sidebar include is not guarded");

        int toggleGuard = topbar.indexOf("<c:if test=\"${not standaloneLayout}\">");
        int toggle = topbar.indexOf("dess-nav-toggle");
        assertTrue(toggleGuard >= 0 && toggleGuard < toggle, "the drawer control is not guarded");
    }

    @Test
    void theFirstSetupOffersNoCancelThatWouldLeaveTheStandalonePages() throws IOException
    {
        String setup = Files.readString(Path.of("src/main/webapp/WEB-INF/views/institution/setup.jsp"));

        int guard = setup.indexOf("<c:if test=\"${page.editing}\">");
        int cancel = setup.indexOf("class=\"setup-cancel\"");
        assertTrue(guard >= 0 && guard < cancel, "the cancel form is shown during the first setup");
    }

    private static SetupView setup(boolean editing)
    {
        return new SetupView("/dess-app", 1, editing, "", "", "", List.of(), List.of(), null,
                null, null, List.of(), Map.of(), Map.of(), List.of());
    }
}
