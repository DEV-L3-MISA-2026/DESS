package com.dess.institution.application;

import com.dess.institution.InstitutionModule;
import com.dess.institution.TestSupport;
import com.dess.institution.domain.ConfigurationDiff;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.institution.domain.UnitTypeDefinition;
import com.dess.institution.exception.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @brief Configuration versioning, preview and rollback (issue #148).
 */
class VersionHistoryTest
{
    @TempDir
    Path tmp;

    Path file;
    InstitutionModule module;
    InstitutionService service;

    @BeforeEach
    void setUp()
    {
        file = TestSupport.copyTo(tmp, "valid/university.xml");
        module = InstitutionModule.open(file);
        service = module.institutionService();
    }

    private OrganizationalUnit createArts()
    {
        return module.hierarchyService().createUnit(CreateUnitCommand.of(
            "ARTS", "Faculty of Arts", "FACULTE", "univ-x", Map.of("doyen", "Rabe")));
    }

    @Test
    void noHistoryBeforeTheFirstChange()
    {
        assertEquals(List.of(), service.versions());
    }

    @Test
    void theFirstChangeKeepsThePreviousFileAndTheNewOne()
    {
        createArts();

        List<ConfigVersion> versions = service.versions();

        assertEquals(2, versions.size());
        assertTrue(versions.get(0).savedAt().compareTo(versions.get(1).savedAt()) >= 0, "newest first");
        assertTrue(service.previewVersion(versions.get(0).id()).isEmpty(), "the newest version is the current one");
    }

    @Test
    void eachAppliedConfigurationAddsOneEntry()
    {
        createArts();
        module.unitTypeService().create(UnitTypeDefinition.of("LAB", "Laboratory"));
        service.updateInfo("UNIVERSITE_X", "University X", "Edited");

        assertEquals(4, service.versions().size());
    }

    @Test
    void thePreviewListsEveryAddedAndRemovedUnit()
    {
        String initial = initialVersionAfter(this::createArts);

        ConfigurationDiff preview = service.previewVersion(initial);

        assertEquals(List.of("ARTS"), preview.removedUnits().stream().map(OrganizationalUnit::code).toList());
        assertTrue(preview.addedUnits().isEmpty());
        assertTrue(module.hierarchyService().getByCode("ARTS").isPresent(), "a preview changes nothing");
    }

    @Test
    void aRollbackRestoresThePreviousTree()
    {
        String initial = initialVersionAfter(() ->
        {
            createArts();
            module.hierarchyService().moveUnit("mention-droit", "faculte-sciences");
        });

        ConfigurationDiff restored = service.restoreVersion(initial);

        assertEquals("1 unit removed, 1 unit changed", restored.summary());
        assertTrue(module.hierarchyService().getByCode("ARTS").isEmpty());
        assertEquals("faculte-droit", module.hierarchyService().getParent("mention-droit").orElseThrow().id());

        // Saved to disk, and the rollback is itself a new version.
        assertTrue(InstitutionModule.open(file).hierarchyService().getByCode("ARTS").isEmpty());
        assertTrue(service.previewVersion(service.versions().get(0).id()).isEmpty());
        assertEquals(4, service.versions().size());
    }

    @Test
    void historySurvivesARestart()
    {
        createArts();

        assertEquals(2, InstitutionModule.open(file).institutionService().versions().size());
    }

    @Test
    void unknownOrForgedVersionIdsAreRejected() throws Exception
    {
        createArts();
        Files.writeString(tmp.resolve("secret.xml"), "<x/>");

        for (String id : List.of("20991231T000000000Z-001", "../secret", "../../institution", "", "x.xml"))
        {
            assertThrows(NotFoundException.class, () -> service.previewVersion(id), id);
            assertThrows(NotFoundException.class, () -> service.restoreVersion(id), id);
        }
    }

    @Test
    void onlyTheMostRecentVersionsAreKept()
    {
        for (int index = 0; index < 30; index++)
        {
            module.unitTypeService().create(UnitTypeDefinition.of("T" + index, "Type " + index));
            module.unitTypeService().delete("T" + index);
        }

        List<ConfigVersion> versions = service.versions();

        assertEquals(50, versions.size());
        assertTrue(service.previewVersion(versions.get(0).id()).isEmpty());
    }

    private String initialVersionAfter(Runnable changes)
    {
        changes.run();
        List<ConfigVersion> versions = service.versions();

        return versions.get(versions.size() - 1).id();
    }
}
