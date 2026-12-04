package com.dess.institution.infrastructure.xml;

import com.dess.institution.TestSupport;
import com.dess.institution.domain.AllowedParentChildPair;
import com.dess.institution.domain.AttributeDefinition;
import com.dess.institution.domain.AttributeValue;
import com.dess.institution.domain.InstitutionConfig;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.institution.domain.UnitTypeDefinition;
import com.dess.institution.validation.InstitutionValidator;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @brief Import, export and import again must give the same configuration (issue #141).
 *
 * <p>The comparison works on facts, one line per field group, so it ignores formatting, element
 * order and attribute order. It covers the institution, the types and their attribute
 * definitions, the matrix, the tree and every attribute value.</p>
 */
class XmlRoundTripTest
{
    private final XmlConfigLoader loader = new XmlConfigLoader();
    private final XmlConfigWriter writer = new XmlConfigWriter();

    @ParameterizedTest
    @ValueSource(strings = {"valid/all-fields.xml", "valid/university.xml", "valid/high-school.xml",
                            "valid/custom-school.xml", "examples/university.xml",
                            "examples/high-school.xml", "examples/custom-school.xml"})
    void exportThenImportFindsNoDifference(String resource)
    {
        InstitutionConfig imported = loader.load(TestSupport.resource(resource));
        InstitutionConfig reimported = loader.parse(export(imported));

        assertEquals(List.of(), InstitutionValidator.validate(reimported), resource);
        assertEquals(List.of(), differences(imported, reimported), resource);
    }

    @Test
    void theFullFixtureReallyUsesEveryOptionalField()
    {
        InstitutionConfig config = loader.load(TestSupport.resource("valid/all-fields.xml"));
        List<String> facts = new ArrayList<>(facts(config));

        // Guards the fixture itself: if an optional field disappears from it, the round trip
        // above would no longer prove that the writer keeps that field.
        assertTrue(config.description() != null);
        assertTrue(config.unitTypes().stream().anyMatch(type -> type.description() != null));
        assertTrue(config.unitTypes().stream().anyMatch(type -> !type.active()));
        assertTrue(config.unitTypes().stream()
                         .flatMap(type -> type.attributes().stream())
                         .anyMatch(attribute -> attribute.description() != null && attribute.hasDefault()));
        assertTrue(config.units().stream().anyMatch(unit -> unit.description() != null));
        assertTrue(config.units().stream().anyMatch(unit -> !unit.active()));
        assertTrue(config.units().stream().filter(OrganizationalUnit::isRoot).count() > 1);
        assertTrue(facts.size() >= 25, facts.toString());
    }

    @Test
    void aDroppedFieldFailsTheComparison()
    {
        InstitutionConfig imported = loader.load(TestSupport.resource("valid/all-fields.xml"));
        String xml = export(imported);

        // Simulate a writer that forgets one optional attribute and one value.
        String broken = xml.replaceFirst(" description=\"Main site\"", "")
                           .replaceFirst("<value key=\"evening\">true</value>", "");

        assertNotEquals(xml, broken, "the simulated loss must change the exported text");

        List<String> differences = differences(imported, loader.parse(broken));

        assertEquals(List.of("missing: unit|s1|NORTH|North school|SCHOOL|-|Main site|true",
                             "missing: value|c1|evening|true",
                             "unexpected: unit|s1|NORTH|North school|SCHOOL|-|-|true"),
                     differences);
    }

    @Test
    void formattingAndOrderAreIgnored()
    {
        String xml = """
            <institution id="i" code="C" name="N"><unitTypes>
            <type label="B" code="B"/><type code="A" label="A"/></unitTypes>
            <allowedParentChildPairs><allow child="B" parent="A"/></allowedParentChildPairs>
            <units><unit name="Root" id="r" type="A" code="R"><children>
            <unit id="k" code="K" name="Kid" type="B"/></children></unit></units></institution>
            """;
        String reordered = """
            <?xml version="1.0" encoding="UTF-8"?>
            <institution code="C" name="N" id="i">
                <unitTypes>
                    <type code="A" label="A"/>
                    <type code="B" label="B"/>
                </unitTypes>
                <allowedParentChildPairs>
                    <allow parent="A" child="B"/>
                </allowedParentChildPairs>
                <units>
                    <unit id="r" code="R" name="Root" type="A">
                        <children>
                            <unit code="K" id="k" type="B" name="Kid"/>
                        </children>
                    </unit>
                </units>
            </institution>
            """;

        assertFalse(xml.equals(reordered));
        assertEquals(List.of(), differences(loader.parse(xml), loader.parse(reordered)));
    }

    private String export(InstitutionConfig config)
    {
        return new String(writer.toBytes(config), StandardCharsets.UTF_8);
    }

    /**
     * Lists the facts present on one side only.
     *
     * @param expected configuration before the round trip
     * @param actual   configuration after the round trip
     * @return one line per missing or unexpected fact, sorted; empty when both are equal
     */
    static List<String> differences(InstitutionConfig expected, InstitutionConfig actual)
    {
        TreeSet<String> before = facts(expected);
        TreeSet<String> after = facts(actual);
        List<String> result = new ArrayList<>();

        before.stream().filter(fact -> !after.contains(fact)).forEach(fact -> result.add("missing: " + fact));
        after.stream().filter(fact -> !before.contains(fact)).forEach(fact -> result.add("unexpected: " + fact));

        return result;
    }

    private static TreeSet<String> facts(InstitutionConfig config)
    {
        TreeSet<String> facts = new TreeSet<>();
        facts.add(line("institution", config.id(), config.code(), config.name(), config.description()));

        for (UnitTypeDefinition type : config.unitTypes())
        {
            facts.add(line("type", type.code(), type.label(), type.description(), type.active()));

            for (AttributeDefinition attribute : type.attributes())
            {
                facts.add(line("attribute", type.code(), attribute.key(), attribute.label(),
                               attribute.description(), attribute.type(), attribute.required(),
                               attribute.defaultValue()));
            }
        }

        for (AllowedParentChildPair pair : config.allowedPairs())
        {
            facts.add(line("pair", pair.parent(), pair.child()));
        }

        for (OrganizationalUnit unit : config.units())
        {
            facts.add(line("unit", unit.id(), unit.code(), unit.name(), unit.typeCode(), unit.parentId(),
                           unit.description(), unit.active()));

            for (AttributeValue value : unit.values().values())
            {
                facts.add(line("value", unit.id(), value.key(), value.value()));
            }
        }

        return facts;
    }

    private static String line(String kind, Object... fields)
    {
        StringBuilder text = new StringBuilder(kind);

        for (Object field : fields)
        {
            text.append('|').append(Objects.toString(field, "-"));
        }

        return text.toString();
    }
}
