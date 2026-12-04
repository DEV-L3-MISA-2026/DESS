package com.dess.institution.infrastructure.xml;

import com.dess.institution.application.ConfigVersion;
import com.dess.institution.application.spi.ConfigPersistence;
import com.dess.institution.domain.InstitutionConfig;
import com.dess.institution.exception.ConfigurationLoadException;
import com.dess.institution.exception.ConfigurationSaveException;
import com.dess.institution.exception.InstitutionException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * @brief XML file persistence for the institution configuration.
 *
 * <p>The XML file is the source of truth of the module. Writes are safe: the new version is written
 * to a temporary file in the same directory, read back and validated against the XSD, then the
 * previous file is copied to {@code <file>.bak} before being replaced by an atomic move. If any step
 * fails, the previous file remains intact.</p>
 *
 * <p>Infrastructure classes must never be used by other modules directly; they are wired by
 * {@link com.dess.institution.InstitutionModule}.</p>
 */
public final class InstitutionConfigRepository implements ConfigPersistence
{
    /**
     * Test extension point executed immediately before the file replacement.
     */
    @FunctionalInterface
    interface BeforeReplaceHook
    {
        /**
         * Runs before the temporary file replaces the current configuration file.
         *
         * @param temporaryFile validated temporary file
         * @throws IOException if the hook fails
         */
        void run(Path temporaryFile) throws IOException;
    }

    /**
     * Number of versions kept in the history; older ones are deleted.
     */
    static final int MAX_VERSIONS = 50;

    private static final DateTimeFormatter VERSION_TIME =
        DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmssSSS'Z'").withZone(ZoneOffset.UTC);

    private static final Pattern VERSION_ID = Pattern.compile("\\d{8}T\\d{9}Z-\\d{3,}");

    private final Path file;
    private final XmlConfigLoader loader;
    private final XmlConfigWriter writer;
    private final BeforeReplaceHook beforeReplace;

    /**
     * Creates a repository for the supplied XML file.
     *
     * @param file configuration file path
     * @throws NullPointerException if {@code file} is {@code null}
     */
    public InstitutionConfigRepository(Path file)
    {
        this(file, temporaryFile ->
        {
        });
    }

    /**
     * Creates a repository with a test hook.
     *
     * @param file          configuration file path
     * @param beforeReplace hook executed before the file replacement
     * @throws NullPointerException if {@code file} or {@code beforeReplace} is {@code null}
     */
    InstitutionConfigRepository(Path file, BeforeReplaceHook beforeReplace)
    {
        this.file = Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
        this.loader = new XmlConfigLoader();
        this.writer = new XmlConfigWriter();
        this.beforeReplace = Objects.requireNonNull(beforeReplace, "beforeReplace");
    }

    @Override
    public Optional<InstitutionConfig> load()
    {
        if (!Files.exists(file))
        {
            return Optional.empty();
        }

        return Optional.of(loader.load(file));
    }

    @Override
    public synchronized void save(InstitutionConfig config)
    {
        byte[] bytes = writer.toBytes(config);
        Path temporaryFile = null;

        try
        {
            Path directory = file.getParent();
            Files.createDirectories(directory);

            temporaryFile = Files.createTempFile(directory, file.getFileName().toString(), ".tmp");
            Files.write(temporaryFile, bytes);

            // Read the produced XML back: a valid file is never replaced by one that cannot be reloaded.
            try
            {
                loader.load(temporaryFile);
            }
            catch (InstitutionException e)
            {
                throw new ConfigurationSaveException("The produced XML is invalid; save cancelled: "
                                                     + e.getMessage(), e);
            }

            beforeReplace.run(temporaryFile);

            // The first save also keeps the file that was there before, so it can be restored.
            if (Files.exists(file) && versions().isEmpty())
            {
                record(file, Files.getLastModifiedTime(file).toInstant());
            }

            if (Files.exists(file))
            {
                Files.copy(file, backupFile(), StandardCopyOption.REPLACE_EXISTING);
            }

            try
            {
                Files.move(
                    temporaryFile,
                    file,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING
                );
            }
            catch (AtomicMoveNotSupportedException e)
            {
                Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING);
            }

            temporaryFile = null;
            record(file, Instant.now());
        }
        catch (IOException e)
        {
            throw new ConfigurationSaveException(
                "Unable to write file " + file + ": " + e.getMessage(),
                e
            );
        }
        finally
        {
            if (temporaryFile != null)
            {
                try
                {
                    Files.deleteIfExists(temporaryFile);
                }
                catch (IOException ignored)
                {
                    // Best-effort cleanup; the original exception, if any, remains the relevant one.
                }
            }
        }
    }

    /**
     * Returns the backup file path.
     *
     * @return sibling path suffixed with {@code .bak}
     */
    @Override
    public byte[] serialize(InstitutionConfig config)
    {
        return writer.toBytes(config);
    }

    @Override
    public InstitutionConfig parse(byte[] data, String sourceName)
    {
        return loader.load(new ByteArrayInputStream(data), sourceName);
    }

    @Override
    public List<ConfigVersion> versions()
    {
        Path directory = historyDirectory();

        if (!Files.isDirectory(directory))
        {
            return List.of();
        }

        try (Stream<Path> files = Files.list(directory))
        {
            return files.map(path -> path.getFileName().toString())
                        .filter(name -> name.endsWith(".xml"))
                        .map(name -> name.substring(0, name.length() - 4))
                        .filter(id -> VERSION_ID.matcher(id).matches())
                        .sorted(Comparator.reverseOrder())
                        .map(id -> new ConfigVersion(id, savedAt(id)))
                        .toList();
        }
        catch (IOException e)
        {
            throw new ConfigurationLoadException("Unable to list the configuration history: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<InstitutionConfig> loadVersion(String id)
    {
        // The identifier comes from a request: only the exact stored format can name a file.
        if (id == null || !VERSION_ID.matcher(id).matches())
        {
            return Optional.empty();
        }

        Path stored = historyDirectory().resolve(id + ".xml");

        return Files.isRegularFile(stored) ? Optional.of(loader.load(stored)) : Optional.empty();
    }

    /**
     * Copies a saved file into the history and drops the oldest copies beyond the limit.
     *
     * @param source  file to copy
     * @param savedAt moment of the save
     * @throws IOException if the history cannot be written
     */
    private void record(Path source, Instant savedAt) throws IOException
    {
        Path directory = historyDirectory();
        Files.createDirectories(directory);

        String stamp = VERSION_TIME.format(savedAt);
        int sequence = 1;
        Path target = directory.resolve(stamp + "-" + String.format("%03d", sequence) + ".xml");

        while (Files.exists(target))
        {
            sequence++;
            target = directory.resolve(stamp + "-" + String.format("%03d", sequence) + ".xml");
        }

        Files.copy(source, target);

        List<ConfigVersion> all = versions();

        for (ConfigVersion old : all.subList(Math.min(all.size(), MAX_VERSIONS), all.size()))
        {
            Files.deleteIfExists(directory.resolve(old.id() + ".xml"));
        }
    }

    private static Instant savedAt(String id)
    {
        return VERSION_TIME.parse(id.substring(0, id.lastIndexOf('-')), Instant::from);
    }

    private Path historyDirectory()
    {
        return file.resolveSibling(file.getFileName() + ".history");
    }

    private Path backupFile()
    {
        return file.resolveSibling(file.getFileName() + ".bak");
    }
}
