package com.dess.institution.application;

import com.dess.institution.InstitutionModule;
import com.dess.institution.TestSupport;
import com.dess.institution.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @brief XML import: errors name the line and the rule, and only a valid file is applied (issue #139).
 */
class ImportXmlTest
{
    @TempDir
    Path tmp;

    private static byte[] resource(String path) throws IOException
    {
        return Files.readAllBytes(TestSupport.resource(path));
    }

    @Test
    void malformedFileReportsTheLineAndColumn() throws IOException
    {
        InstitutionService service = TestSupport.openUniversity(tmp).institutionService();

        ImportPreview preview = service.previewImport(resource("invalid/malformed.xml"), "malformed.xml");

        assertFalse(preview.valid());
        ImportProblem problem = preview.problems().get(0);
        assertEquals(ImportProblem.Kind.XML, problem.kind());
        assertEquals(5, problem.line());
        assertTrue(problem.column() > 0);
        assertEquals("xml-syntax", problem.rule());
        assertNull(preview.diff());
    }

    @Test
    void schemaErrorsReportEveryLineAndTheSchemaRule() throws IOException
    {
        InstitutionService service = TestSupport.openUniversity(tmp).institutionService();

        ImportPreview preview = service.previewImport(resource("invalid/schema-violation.xml"), "schema.xml");

        List<ImportProblem> problems = preview.problems(ImportProblem.Kind.SCHEMA);
        assertEquals(problems, preview.problems());
        assertTrue(problems.stream().anyMatch(p -> p.line() == 3 && p.rule().startsWith("cvc-complex-type")),
                   problems.toString());
        assertTrue(problems.stream().anyMatch(p -> p.line() == 7 && p.rule().startsWith("cvc-")
                                                   && p.message().contains("BANANA")), problems.toString());
        assertTrue(problems.stream().noneMatch(p -> p.message().startsWith("cvc-")),
                   "the rule prefix must be split off the message");
    }

    @Test
    void semanticErrorNamesTheUnitTheRuleAndItsLine() throws IOException
    {
        InstitutionService service = TestSupport.openUniversity(tmp).institutionService();

        ImportPreview preview = service.previewImport(resource("invalid/forbidden-parent-child.xml"), "f.xml");

        assertEquals(1, preview.problems().size(), preview.problems().toString());
        ImportProblem problem = preview.problems().get(0);
        assertEquals(ImportProblem.Kind.RULE, problem.kind());
        assertEquals("unit-allowed-relation", problem.rule());
        assertEquals("unit:u2", problem.subject());
        assertEquals(14, problem.line());
        assertEquals(17, problem.column());
        assertTrue(problem.message().startsWith("Unit 'Unit 2' (U2): forbidden relation"), problem.message());
    }

    @Test
    void everySemanticErrorIsReportedNotOnlyTheFirst()
    {
        String xml = """
            <institution id="i" code="C" name="N">
              <unitTypes>
                <type code="A" label="A"/>
                <type code="a" label="Again"/>
              </unitTypes>
              <allowedParentChildPairs>
                <allow child="A" parent="A"/>
              </allowedParentChildPairs>
              <units>
                <unit id="r" code="R" name="Root" type="GHOST"/>
              </units>
            </institution>
            """;
        InstitutionService service = TestSupport.openUniversity(tmp).institutionService();

        ImportPreview preview = service.previewImport(xml.getBytes(StandardCharsets.UTF_8), "many.xml");

        assertEquals(List.of("type-unique-key", "pair-self-parent", "unit-type"),
                     preview.problems().stream().map(ImportProblem::rule).toList());
        assertEquals(List.of(4, 7, 10), preview.problems().stream().map(ImportProblem::line).toList());
    }

    @Test
    void validFileListsTheChangesWithoutApplyingThem() throws IOException
    {
        Path file = TestSupport.copyTo(tmp, "valid/university.xml");
        byte[] before = Files.readAllBytes(file);
        InstitutionService service = InstitutionModule.open(file).institutionService();

        ImportPreview preview = service.previewImport(resource("valid/high-school.xml"), "high-school.xml");

        assertTrue(preview.valid(), preview.problems().toString());
        assertFalse(preview.diff().isEmpty());
        assertFalse(preview.diff().addedUnits().isEmpty());
        assertFalse(preview.diff().removedUnits().isEmpty());
        assertArrayEquals(before, Files.readAllBytes(file));
        assertEquals("University X", service.getInfo().name());
    }

    @Test
    void applyingAValidFileReplacesAndSavesTheConfiguration() throws IOException
    {
        Path file = TestSupport.copyTo(tmp, "valid/university.xml");
        InstitutionService service = InstitutionModule.open(file).institutionService();

        ImportPreview applied = service.applyImport(resource("valid/high-school.xml"), "high-school.xml");

        assertTrue(applied.valid());
        assertEquals(applied.incoming().name(), service.getInfo().name());
        assertEquals(applied.incoming().name(),
                     InstitutionModule.open(file).institutionService().getInfo().name(), "saved to disk");
        assertTrue(Files.exists(file.resolveSibling(file.getFileName() + ".bak")), "previous file kept");
    }

    @Test
    void anInvalidFileIsNeverApplied() throws IOException
    {
        Path file = TestSupport.copyTo(tmp, "valid/university.xml");
        byte[] before = Files.readAllBytes(file);
        InstitutionService service = InstitutionModule.open(file).institutionService();

        ValidationException e = assertThrows(ValidationException.class, () -> service.applyImport(
            resource("invalid/forbidden-parent-child.xml"), "f.xml"));

        assertTrue(e.getViolations().get(0).startsWith("line 14, column 17: Unit 'Unit 2'"), e.getViolations().toString());
        assertArrayEquals(before, Files.readAllBytes(file));
        assertEquals("University X", service.getInfo().name());
    }

    @Test
    void importCanInitializeTheInstitution() throws IOException
    {
        Path file = tmp.resolve("institution.xml");
        InstitutionService service = InstitutionModule.open(file).institutionService();

        ImportPreview preview = service.previewImport(resource("valid/university.xml"), "u.xml");

        assertTrue(preview.diff().infoChanged());
        assertEquals(11, preview.diff().addedUnits().size());

        service.applyImport(resource("valid/university.xml"), "u.xml");

        assertEquals(ConfigurationStatus.READY, service.getStatus());
        assertTrue(Files.exists(file));
    }

    @Test
    void emptyAndOversizedFilesAreRefused()
    {
        InstitutionService service = TestSupport.openUniversity(tmp).institutionService();

        assertEquals("empty-file", service.previewImport(new byte[0], "e.xml").problems().get(0).rule());
        assertEquals("file-size", service.previewImport(new byte[3 * 1024 * 1024], "big.xml")
                                         .problems().get(0).rule());
    }
}
