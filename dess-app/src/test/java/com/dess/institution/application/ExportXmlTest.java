package com.dess.institution.application;

import com.dess.institution.InstitutionModule;
import com.dess.institution.TestSupport;
import com.dess.institution.application.spi.ConfigPersistence;
import com.dess.institution.domain.ConfigurationDiff;
import com.dess.institution.domain.InstitutionConfig;
import com.dess.institution.exception.NotInitializedException;
import com.dess.institution.exception.ValidationException;
import com.dess.institution.infrastructure.xml.InstitutionConfigRepository;
import com.dess.institution.validation.InstitutionValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @brief XML export of the current configuration (issue #147).
 */
class ExportXmlTest
{
    @TempDir
    Path tmp;

    @Test
    void exportedFileReimportsCleanly() throws Exception
    {
        InstitutionModule module = TestSupport.openUniversity(tmp);
        module.hierarchyService().createUnit(CreateUnitCommand.of("ARTS", "Faculty of Arts", "FACULTE", "univ-x",
                                                                  java.util.Map.of("doyen", "Rabe")));

        byte[] xml = module.institutionService().exportXml();
        Path exported = Files.writeString(tmp.resolve("exported.xml"), new String(xml, StandardCharsets.UTF_8));
        InstitutionConfig reimported = InstitutionModule.open(exported).institutionService().getConfig();

        assertEquals(List.of(), InstitutionValidator.validate(reimported));
        assertTrue(ConfigurationDiff.between(module.institutionService().getConfig(), reimported).isEmpty());
        assertTrue(new String(xml, StandardCharsets.UTF_8).contains("Faculty of Arts"));
    }

    @Test
    void exportUsesMemoryNotAHandEditedFile() throws Exception
    {
        Path file = TestSupport.copyTo(tmp, "valid/university.xml");
        InstitutionModule module = InstitutionModule.open(file);

        // A manual edit that breaks the file after loading must not reach the download.
        Files.writeString(file, "<institution broken");

        String xml = new String(module.institutionService().exportXml(), StandardCharsets.UTF_8);

        assertTrue(xml.contains("University X"));
    }

    @Test
    void nothingIsExportedBeforeInitialization()
    {
        InstitutionModule module = InstitutionModule.open(tmp.resolve("missing.xml"));

        assertThrows(NotInitializedException.class, () -> module.institutionService().exportXml());
    }

    @Test
    void aLossyFileIsNeverOffered()
    {
        // A writer that drops the last unit produces valid XML that loses data.
        InstitutionModule module = open(config -> config.withUnits(
            config.units().subList(0, config.units().size() - 1)));

        ValidationException e = assertThrows(ValidationException.class,
                                             () -> module.institutionService().exportXml());

        assertTrue(e.getMessage().startsWith("Export cancelled: the produced XML would lose data (1 unit removed)"),
                   e.getMessage());
    }

    @Test
    void aFileThatCannotBeReadBackIsNeverOffered()
    {
        InstitutionModule module = openWithBytes(bytes -> "<institution".getBytes(StandardCharsets.UTF_8));

        ValidationException e = assertThrows(ValidationException.class,
                                             () -> module.institutionService().exportXml());

        assertTrue(e.getMessage().startsWith("Export cancelled: the produced XML cannot be read back"),
                   e.getMessage());
    }

    @Test
    void exportDoesNotChangeTheStoredFile() throws Exception
    {
        Path file = TestSupport.copyTo(tmp, "valid/university.xml");
        byte[] before = Files.readAllBytes(file);

        InstitutionModule.open(file).institutionService().exportXml();

        assertArrayEquals(before, Files.readAllBytes(file));
    }

    private InstitutionModule open(UnaryOperator<InstitutionConfig> beforeWrite)
    {
        Path file = TestSupport.copyTo(tmp, "valid/university.xml");
        InstitutionConfigRepository real = new InstitutionConfigRepository(file);

        return InstitutionModule.open(new Delegate(real)
        {
            @Override
            public byte[] serialize(InstitutionConfig config)
            {
                return real.serialize(beforeWrite.apply(config));
            }
        });
    }

    private InstitutionModule openWithBytes(UnaryOperator<byte[]> tamper)
    {
        Path file = TestSupport.copyTo(tmp, "valid/university.xml");
        InstitutionConfigRepository real = new InstitutionConfigRepository(file);

        return InstitutionModule.open(new Delegate(real)
        {
            @Override
            public byte[] serialize(InstitutionConfig config)
            {
                return tamper.apply(real.serialize(config));
            }
        });
    }

    /**
     * @brief Forwards every call to the real repository; tests override one method.
     */
    private static class Delegate implements ConfigPersistence
    {
        private final ConfigPersistence target;

        Delegate(ConfigPersistence target)
        {
            this.target = target;
        }

        @Override
        public Optional<InstitutionConfig> load()
        {
            return target.load();
        }

        @Override
        public void save(InstitutionConfig config)
        {
            target.save(config);
        }

        @Override
        public byte[] serialize(InstitutionConfig config)
        {
            return target.serialize(config);
        }

        @Override
        public InstitutionConfig parse(byte[] data, String sourceName)
        {
            return target.parse(data, sourceName);
        }

        @Override
        public void delete()
        {
            target.delete();
        }
    }
}
