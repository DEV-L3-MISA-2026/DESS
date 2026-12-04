package com.dess.platform;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

/**
 * @brief Guards the Flyway migration directory before Flyway runs.
 *
 * <p>Two migrations with the same version used to break the build late, in the
 * middle of a database test, with a message that did not name the files. This
 * guard fails first and names both files.</p>
 */
class MigrationVersionGuardTest
{
    private static final Pattern MIGRATION =
            Pattern.compile("^V([0-9][0-9_.]*)__[A-Za-z0-9_-]+\\.sql$");

    @Test
    void everyMigrationVersionIsUsedOnce()
    {
        assertDoesNotThrow(() -> check(migrationDirectory()));
    }

    @Test
    void aDuplicateVersionNamesBothFiles()
    {
        Path directory = assertDoesNotThrow(
                () -> Files.createTempDirectory("dess-migrations-"));
        assertDoesNotThrow(() ->
        {
            Files.writeString(directory.resolve("V2__second.sql"), "");
            Files.writeString(directory.resolve("V2__other.sql"), "");
        });

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> check(directory));

        assertTrue(error.getMessage().contains("V2__second.sql"), error.getMessage());
        assertTrue(error.getMessage().contains("V2__other.sql"), error.getMessage());
        assertTrue(error.getMessage().contains("version 2"), error.getMessage());
    }

    /**
     * @param directory directory that holds the {@code V<version>__<name>.sql} files
     * @throws IOException when the directory cannot be read
     * @throws IllegalStateException when a file name or a version is invalid
     */
    private static void check(Path directory) throws IOException
    {
        Map<String, Path> byVersion = new LinkedHashMap<>();
        StringBuilder duplicates = new StringBuilder();

        try (var files = Files.list(directory))
        {
            List<Path> sorted = files.filter(Files::isRegularFile)
                    .sorted()
                    .toList();

            for (Path file : sorted)
            {
                Matcher matcher = MIGRATION.matcher(file.getFileName().toString());
                if (!matcher.matches())
                {
                    throw new IllegalStateException("Migration file "
                            + file.getFileName() + " does not follow "
                            + "V<version>__<description>.sql.");
                }

                String version = matcher.group(1).replace('_', '.');
                Path previous = byVersion.putIfAbsent(version, file);
                if (previous != null)
                {
                    duplicates.append(duplicates.isEmpty() ? "" : "; ")
                            .append(previous.getFileName())
                            .append(" and ")
                            .append(file.getFileName())
                            .append(" both use version ")
                            .append(version);
                }
            }
        }

        if (!duplicates.isEmpty())
        {
            throw new IllegalStateException("Duplicate migration versions: "
                    + duplicates + ". Rename the newer file to a version that sorts "
                    + "after every migration already applied, and never edit a file "
                    + "that a database has applied.");
        }
    }

    private static Path migrationDirectory()
    {
        for (Path candidate : List.of(
                Path.of("..", "db-migration", "src", "main", "resources", "db", "migration"),
                Path.of("db-migration", "src", "main", "resources", "db", "migration")))
        {
            if (Files.isDirectory(candidate))
            {
                return candidate;
            }
        }

        throw new IllegalStateException("Migration directory not found from "
                + Path.of("").toAbsolutePath());
    }
}
