package com.dess.platform.web;

import com.dess.institution.InstitutionModule;
import com.dess.institution.TestSupport;
import com.dess.institution.application.InstitutionService;
import com.dess.institution.domain.AllowedParentChildPair;
import com.dess.institution.domain.AttributeType;
import com.dess.institution.domain.ConfigurationDiff;
import com.dess.institution.domain.InstitutionConfig;
import com.dess.institution.domain.UnitTypeDefinition;
import com.dess.institution.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @brief The setup pages build a valid structure, then the service applies it atomically.
 */
class SetupDraftTest
{
    @TempDir
    Path tmp;

    private static SetupDraft schoolDraft()
    {
        SetupDraft draft = SetupDraft.create();
        assertEquals(Map.of(), draft.setInfo("NORTH", "North School", ""));
        assertEquals(Map.of(), draft.addType("SCHOOL", "School"));
        assertEquals(Map.of(), draft.addType("YEAR", "Year"));
        draft.setPairs(List.of("SCHOOL>YEAR"));

        return draft;
    }

    @Test
    void firstSetupCreatesTheInstitution()
    {
        InstitutionService service = InstitutionModule.open(tmp.resolve("institution.xml")).institutionService();
        InstitutionConfig candidate = schoolDraft().toConfig();

        assertTrue(service.validate(candidate).valid(), service.validate(candidate).errors().toString());

        ConfigurationDiff applied = service.replace(candidate);

        assertEquals("institution details changed, 2 types added, 1 relation added", applied.summary());
        assertEquals("North School", service.getInfo().name());
        assertTrue(Files.exists(tmp.resolve("institution.xml")));
    }

    @Test
    void detailsAndTypesAreCheckedBeforeTheyEnterTheDraft()
    {
        SetupDraft draft = SetupDraft.create();

        assertEquals(Set.of("setup-code", "setup-name"), draft.setInfo("bad code", " ", null).keySet());
        assertFalse(draft.hasInfo());

        draft.addType("SCHOOL", "School");
        assertEquals("The code 'school' is already used.",
                     draft.addType("school", "Again").get("type-code"));
        assertEquals(Set.of("type-label"), draft.addType("YEAR", "").keySet());
        assertEquals(1, draft.getTypes().size());
    }

    @Test
    void theMatrixIgnoresSelfPairsAndUnknownTypes()
    {
        SetupDraft draft = schoolDraft();

        draft.setPairs(List.of("SCHOOL>YEAR", "YEAR>YEAR", "SCHOOL>GHOST", "broken", ">YEAR"));

        assertEquals(Set.of(new AllowedParentChildPair("SCHOOL", "YEAR")), draft.getPairs());
    }

    @Test
    void removingATypeAlsoRemovesItsRelations()
    {
        SetupDraft draft = schoolDraft();

        draft.removeType("SCHOOL");

        assertEquals(List.of("YEAR"), draft.getTypes().stream().map(UnitTypeDefinition::code).toList());
        assertTrue(draft.getPairs().isEmpty());
    }

    @Test
    void editKeepsUnitsAndTypeAttributes()
    {
        InstitutionModule module = TestSupport.openUniversity(tmp);
        InstitutionService service = module.institutionService();
        SetupDraft draft = SetupDraft.edit(service.getConfig());

        draft.addType("LAB", "Laboratory");
        List<String> pairs = draft.getPairs().stream().map(pair -> pair.parent() + ">" + pair.child())
                                  .collect(java.util.stream.Collectors.toCollection(java.util.ArrayList::new));
        pairs.add("FACULTE>LAB");
        draft.setPairs(pairs);

        ConfigurationDiff applied = service.replace(draft.toConfig());

        assertEquals("1 type added, 1 relation added", applied.summary());
        assertEquals(11, service.getConfig().units().size());
        assertEquals(4, module.unitTypeService().getByCode("MENTION").orElseThrow().attributes().size());
    }

    @Test
    void removingARelationThatUnitsUseIsRefusedAndNothingChanges() throws Exception
    {
        Path file = TestSupport.copyTo(tmp, "valid/university.xml");
        InstitutionService service = InstitutionModule.open(file).institutionService();
        byte[] before = Files.readAllBytes(file);
        SetupDraft draft = SetupDraft.edit(service.getConfig());

        draft.setPairs(List.of());

        assertFalse(service.validate(draft.toConfig()).valid());
        ValidationException e = assertThrows(ValidationException.class, () -> service.replace(draft.toConfig()));
        assertTrue(e.getMessage().contains("forbidden relation"), e.getMessage());
        assertEquals(4, service.getConfig().allowedPairs().size());
        assertTrue(java.util.Arrays.equals(before, Files.readAllBytes(file)));
    }

    @Test
    void aTemplateProvidesTypesAndRelationsWithoutUnits() throws Exception
    {
        InstitutionService service = InstitutionModule.open(tmp.resolve("institution.xml")).institutionService();
        byte[] xml = Files.readAllBytes(TestSupport.resource("examples/high-school.xml"));
        SetupDraft draft = SetupDraft.create();
        draft.setInfo("HS", "High school", null);

        draft.useTemplate("high-school", service.readXml(xml, "high-school.xml"));

        assertFalse(draft.getTypes().isEmpty());
        assertFalse(draft.getPairs().isEmpty());
        assertTrue(draft.toConfig().units().isEmpty());
        assertTrue(service.validate(draft.toConfig()).valid());
    }

    @Test
    void bothDirectionsOfOneRelationAreRefused()
    {
        SetupDraft draft = schoolDraft();

        Map<String, String> errors = draft.setPairs(List.of("SCHOOL>YEAR", "YEAR>SCHOOL"));

        assertEquals("School and Year cannot contain each other. Keep one direction only.", errors.get("form"));
        assertEquals(Set.of(new AllowedParentChildPair("SCHOOL", "YEAR")), draft.getPairs());
    }

    @Test
    void attributesAreAddedToATypeAndChecked()
    {
        SetupDraft draft = schoolDraft();

        assertEquals(Map.of(), draft.addAttribute("YEAR", "capacity", "Capacity", "NUMBER", true));
        assertEquals(Set.of("attr-key"), draft.addAttribute("YEAR", "Capacity", "Again", "TEXT", false).keySet());
        assertEquals(Set.of("attr-key", "attr-type"), draft.addAttribute("YEAR", "1bad", "Bad", "COLOR", false).keySet());

        UnitTypeDefinition year = draft.getTypes().get(1);
        assertEquals(1, year.attributes().size());
        assertEquals(AttributeType.NUMBER, year.attributes().get(0).type());
        assertTrue(year.attributes().get(0).required());

        draft.removeAttribute("YEAR", "capacity");
        assertTrue(draft.getTypes().get(1).attributes().isEmpty());
    }

    @Test
    void removingAnAttributeDropsTheValuesOfExistingUnits()
    {
        InstitutionModule module = TestSupport.openUniversity(tmp);
        InstitutionService service = module.institutionService();
        SetupDraft draft = SetupDraft.edit(service.getConfig());

        draft.removeAttribute("FACULTE", "doyen");
        service.replace(draft.toConfig());

        assertTrue(module.hierarchyService().getByType("FACULTE").stream()
                         .allMatch(unit -> unit.value("doyen").isEmpty()));
    }

    @Test
    void aChildTypeIsCreatedWithItsRelation()
    {
        SetupDraft draft = schoolDraft();

        assertEquals(Map.of(), draft.addChildType("YEAR", "CLASS", "Class"));
        assertTrue(draft.getPairs().contains(new AllowedParentChildPair("YEAR", "CLASS")));
        assertEquals(List.of("YEAR"), draft.parentsOf("CLASS"));

        assertEquals(Set.of("type-code"), draft.addChildType("YEAR", "class", "Again").keySet());
        assertEquals(Set.of("form"), draft.addChildType("GHOST", "ROOM", "Room").keySet());
        assertEquals(3, draft.getTypes().size());
    }

    @Test
    void theChildrenOfOneTypeAreReplacedWithoutTouchingOthers()
    {
        SetupDraft draft = schoolDraft();
        draft.addChildType("YEAR", "CLASS", "Class");

        assertEquals(Map.of(), draft.setChildren("SCHOOL", List.of("CLASS")));
        assertEquals(Set.of(new AllowedParentChildPair("SCHOOL", "CLASS"),
                            new AllowedParentChildPair("YEAR", "CLASS")), draft.getPairs());

        assertEquals(Set.of("form"), draft.setChildren("CLASS", List.of("YEAR")).keySet());
        assertEquals(2, draft.getPairs().size());
    }

    @Test
    void aTypeIsRenamedButNeedsAName()
    {
        SetupDraft draft = schoolDraft();

        assertEquals(Map.of(), draft.renameType("YEAR", "School year"));
        assertEquals("School year", draft.getTypes().get(1).label());
        assertEquals(Set.of("type-label"), draft.renameType("YEAR", " ").keySet());
        assertEquals(Set.of("form"), draft.renameType("GHOST", "Ghost").keySet());
    }

    @Test
    void codesAndKeysAreGeneratedFromNames()
    {
        SetupDraft draft = SetupDraft.create();

        assertEquals(Map.of(), draft.setInfo("Université du Nord", null));
        assertEquals("UNIVERSITE_DU_NORD", draft.getCode());
        assertEquals(Map.of(), draft.addChildType(null, "Faculté"));
        assertEquals(Map.of(), draft.addChildType("FACULTE", "Faculté"));
        assertEquals(List.of("FACULTE", "FACULTE_2"), draft.getTypes().stream().map(UnitTypeDefinition::code).toList());

        assertEquals(Map.of(), draft.addAttribute("FACULTE", "Nom du doyen", true));
        assertEquals("nom_du_doyen", draft.getTypes().get(0).attributes().get(0).key());
        assertEquals(AttributeType.TEXT, draft.getTypes().get(0).attributes().get(0).type());
    }

    @Test
    void namesNeedALetterAndNoSpecialCharacter()
    {
        SetupDraft draft = SetupDraft.create();

        assertEquals(Set.of("setup-name"), draft.setInfo("-2", null).keySet());
        assertEquals(Set.of("setup-name"), draft.setInfo(" ", null).keySet());
        assertEquals(Set.of("type-label"), draft.addChildType(null, "$").keySet());
        assertTrue(draft.getTypes().isEmpty());
    }

    @Test
    void theStructureCanBeClearedUntilUnitsExist()
    {
        SetupDraft draft = schoolDraft();

        assertEquals(Map.of(), draft.clearStructure());
        assertTrue(draft.getTypes().isEmpty());
        assertTrue(draft.getPairs().isEmpty());

        SetupDraft withUnits = SetupDraft.edit(TestSupport.openUniversity(tmp).institutionService().getConfig());
        assertEquals(Set.of("form"), withUnits.clearStructure().keySet());
        assertFalse(withUnits.getTypes().isEmpty());
    }
}
