package com.dess.platform.web.view;

import com.dess.institution.domain.AttributeDefinition;
import com.dess.institution.domain.AttributeType;
import com.dess.institution.domain.UnitTypeDefinition;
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
 * @brief INST-3 and R1: generated codes and attribute keys are never shown on screen.
 */
class TechnicalCodesHiddenTest
{
    private static final Path VIEWS = Path.of("src/main/webapp/WEB-INF/views");

    @Test
    void theStructureGraphShowsNamesWithoutCodesOrKeys()
    {
        UnitTypeDefinition school = UnitTypeDefinition.of("ETABLISSEMENT", "School", List.of(
                new AttributeDefinition("siteWeb", "Website", null, AttributeType.TEXT, false, null),
                new AttributeDefinition("proviseur", "Principal", null, AttributeType.TEXT, true, null)));
        SetupView view = new SetupView("/dess-app", 2, false, "", "HS", "", List.of(school), List.of(), null,
                null, null, List.of(), Map.of(), Map.of(), List.of());

        Graph.Node node = view.getGraph().getNodes().get(0);

        assertEquals("School", node.label());
        assertEquals("", node.sub());
        assertEquals(List.of("Website", "Principal *"), node.lines());
        String shown = node.label() + node.sub() + node.fullName() + String.join("", node.lines());
        assertFalse(shown.contains("ETABLISSEMENT") || shown.contains("siteWeb") || shown.contains("proviseur"),
                shown);
    }

    @Test
    void theSetupPanelNoLongerPrintsTheTypeCodeNorTheAttributeKey() throws IOException
    {
        String setup = Files.readString(VIEWS.resolve("institution/setup.jsp"));

        assertFalse(setup.contains("setup.code\""), "the type code line is back");
        assertFalse(setup.contains("${attribute.key()}\"/></span>"), "the attribute key is shown again");
    }

    @Test
    void theUnitPanelShowsTheTypeAndPathWithoutTheUnitCode() throws IOException
    {
        String page = Files.readString(VIEWS.resolve("institution/institution.jsp"));

        assertTrue(page.contains("${unit.path()}"));
        assertFalse(page.contains("${unit.code()}"), "the unit code is shown again");
        String fields = Files.readString(VIEWS.resolve("institution/attribute-fields.jspf"));
        assertFalse(fields.contains("${field.key()}\"/></span>"), "the attribute key is shown again");
    }

    @Test
    void theOverviewBannerShowsTheNameButNeverTheInstitutionCode() throws IOException
    {
        String dashboard = Files.readString(VIEWS.resolve("dashboard/index.jsp"));

        assertTrue(dashboard.contains("page.institution.name"));
        assertFalse(dashboard.contains("institution.code"), "the institution code is shown again");
    }
}
