package com.dess.platform.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.dess.platform.web.view.SecurityView;

/**
 * @brief Keeps the fixes from the December shell audit (SH-2) in place.
 */
class ShellAuditFixesTest
{
    private static final Path VIEWS = Path.of("src/main/webapp/WEB-INF/views");

    @Test
    void theErrorPageNeverShowsTheServletReason() throws IOException
    {
        String page = read(VIEWS.resolve("errors/error.jsp"));

        assertFalse(page.contains("jakarta.servlet.error.message"), "raw reason such as \"Forbidden\"");
        assertTrue(page.contains("error.forbiddenDescription"), "the translated description stays");
    }

    @Test
    void theOverviewDoesNotShowTheGeneratedInstitutionCode() throws IOException
    {
        assertFalse(read(VIEWS.resolve("dashboard/index.jsp")).contains("institution.code"));
    }

    @Test
    void eachRoleListOffersChooseARoleOnce() throws IOException
    {
        String page = read(VIEWS.resolve("security/index.jsp"));

        // The view already starts each role list with the empty choice; the account
        // manage form is the only hand-written select that may add its own.
        assertEquals(1, page.split("security.chooseRole").length - 1,
                "only the manage form select may offer the empty choice");
        SecurityView view = new SecurityView(List.of(), List.of(), Map.of(), Map.of(), Map.of(),
                Map.of(), null);
        assertEquals(1, view.getAccountRoles().stream().filter(o -> o.getValue().isEmpty()).count());
        assertEquals(1, view.getInviteRoles().stream().filter(o -> o.getValue().isEmpty()).count());
    }

    @Test
    void securityPageDoesNotRenderExplanatoryHelperCopy() throws IOException
    {
        String page = read(VIEWS.resolve("security/index.jsp"));

        for (String helperKey : List.of("security.inviteNote", "security.groupInviteNote",
                "security.permissionCustomHint", "security.scopeHint", "security.selfHint",
                "security.scopeManagerHint"))
        {
            assertFalse(page.contains(helperKey), helperKey);
        }
    }

    @Test
    void summaryCardNotesWrapInsteadOfBeingCut() throws IOException
    {
        String css = read(Path.of("src/main/webapp/assets/css/pages.css"));
        Matcher rule = Pattern.compile("\\.stat-note \\{([^}]*)}").matcher(css);

        assertTrue(rule.find());
        assertFalse(rule.group(1).contains("nowrap"), rule.group(1));
        assertFalse(rule.group(1).contains("ellipsis"), rule.group(1));
    }

    private static String read(Path path) throws IOException
    {
        return Files.readString(path, StandardCharsets.UTF_8);
    }
}
