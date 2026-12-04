package com.dess.institution.domain;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @brief Tests for {@link ConfigurationDiff}.
 */
class ConfigurationDiffTest
{
    private static final AttributeDefinition HEAD = AttributeDefinition.of("head", "Head", AttributeType.TEXT, true);
    private static final AttributeDefinition MAIL = AttributeDefinition.of("mail", "Mail", AttributeType.EMAIL, false);

    private static InstitutionConfig base()
    {
        return new InstitutionConfig("i", "C", "Name", null,
            List.of(UnitTypeDefinition.of("ROOT", "Root"), UnitTypeDefinition.of("DEPT", "Dept", List.of(HEAD, MAIL))),
            List.of(new AllowedParentChildPair("ROOT", "DEPT")),
            List.of(unit("r", "R", "ROOT", null, Map.of()),
                    unit("d1", "D1", "DEPT", "r", Map.of("head", "Ana", "mail", "a@x.org"))));
    }

    private static OrganizationalUnit unit(String id, String code, String type, String parent, Map<String, String> raw)
    {
        Map<String, AttributeValue> values = new java.util.LinkedHashMap<>();
        raw.forEach((key, value) -> values.put(key, new AttributeValue(key, value)));

        return new OrganizationalUnit(id, code, "Unit " + code, null, type, parent, true, values);
    }

    @Test
    void sameDataGivesAnEmptyDiff()
    {
        ConfigurationDiff diff = ConfigurationDiff.between(base(), base());

        assertTrue(diff.isEmpty());
        assertEquals("no change", diff.summary());
    }

    @Test
    void orderOfUnitsTypesAttributesAndValuesIsIgnored()
    {
        InstitutionConfig before = base();
        List<OrganizationalUnit> units = new ArrayList<>(before.units());
        java.util.Collections.reverse(units);
        InstitutionConfig after = new InstitutionConfig("i", "C", "Name", null,
            List.of(UnitTypeDefinition.of("DEPT", "Dept", List.of(MAIL, HEAD)), UnitTypeDefinition.of("ROOT", "Root")),
            before.allowedPairs(),
            List.of(unit("d1", "D1", "DEPT", "r", Map.of("mail", "a@x.org", "head", "Ana")),
                    unit("r", "R", "ROOT", null, Map.of())));

        assertTrue(ConfigurationDiff.between(before, after).isEmpty());
    }

    @Test
    void listsAddedRemovedAndChangedUnits()
    {
        InstitutionConfig before = base();
        InstitutionConfig after = before.withUnits(List.of(
            unit("r", "R", "ROOT", null, Map.of()),
            unit("d2", "D2", "DEPT", "r", Map.of("head", "Bo"))));
        InstitutionConfig changed = before.withUnits(List.of(
            unit("r", "R", "ROOT", null, Map.of()),
            unit("d1", "D1", "DEPT", "r", Map.of("head", "Cy", "mail", "a@x.org"))));

        ConfigurationDiff diff = ConfigurationDiff.between(before, after);

        assertEquals(List.of("d2"), diff.addedUnits().stream().map(OrganizationalUnit::id).toList());
        assertEquals(List.of("d1"), diff.removedUnits().stream().map(OrganizationalUnit::id).toList());
        assertEquals("1 unit added, 1 unit removed", diff.summary());

        ConfigurationDiff valueChange = ConfigurationDiff.between(before, changed);

        assertEquals(List.of("d1"), valueChange.changedUnits().stream().map(OrganizationalUnit::id).toList());
        assertTrue(valueChange.addedUnits().isEmpty() && valueChange.removedUnits().isEmpty());
    }

    @Test
    void aMoveIsAChangeNotARemoval()
    {
        InstitutionConfig before = base().withUnits(List.of(
            unit("r", "R", "ROOT", null, Map.of()), unit("r2", "R2", "ROOT", null, Map.of()),
            unit("d1", "D1", "DEPT", "r", Map.of("head", "Ana"))));
        InstitutionConfig after = before.withUnits(List.of(
            unit("r", "R", "ROOT", null, Map.of()), unit("r2", "R2", "ROOT", null, Map.of()),
            unit("d1", "D1", "DEPT", "r2", Map.of("head", "Ana"))));

        ConfigurationDiff diff = ConfigurationDiff.between(before, after);

        assertEquals("1 unit changed", diff.summary());
    }

    @Test
    void listsTypePairAndInfoChanges()
    {
        InstitutionConfig before = base();
        InstitutionConfig after = new InstitutionConfig("i", "C2", "Name", null,
            List.of(UnitTypeDefinition.of("ROOT", "Top"), UnitTypeDefinition.of("DEPT", "Dept", List.of(HEAD, MAIL)),
                    UnitTypeDefinition.of("LAB", "Lab")),
            List.of(new AllowedParentChildPair("ROOT", "LAB")),
            before.units());

        ConfigurationDiff diff = ConfigurationDiff.between(before, after);

        assertTrue(diff.infoChanged());
        assertEquals(List.of("LAB"), diff.addedTypes().stream().map(UnitTypeDefinition::code).toList());
        assertEquals(List.of("ROOT"), diff.changedTypes().stream().map(UnitTypeDefinition::code).toList());
        assertEquals(List.of(new AllowedParentChildPair("ROOT", "LAB")), diff.addedPairs());
        assertEquals(List.of(new AllowedParentChildPair("ROOT", "DEPT")), diff.removedPairs());
        assertFalse(diff.isEmpty());
        assertEquals("institution details changed, 1 type added, 1 type changed, 1 relation added, "
                     + "1 relation removed", diff.summary());
    }
}
