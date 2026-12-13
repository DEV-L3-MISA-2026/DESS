package com.dess.platform.web;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @brief Guards the contract behind the one-year browser cache.
 *
 * <p>{@code BrowserCacheFilter} tells the browser to keep {@code /assets/...} and
 * {@code /favicon.ico} for a year. That is only safe while every page links them with
 * the {@code assetVersion} token; an unversioned URL would never refresh after a deploy.</p>
 */
class AssetVersioningTest
{
    private static final String VERSION_TOKEN = "?v=${applicationScope.assetVersion}";

    private static final Path WEBAPP = Path.of("src", "main", "webapp");

    @Test
    void everyJspAssetLinkCarriesTheVersionToken() throws IOException
    {
        List<String> failures = new ArrayList<>();

        try (var files = Files.walk(WEBAPP))
        {
            for (Path file : files.filter(AssetVersioningTest::isJsp).toList())
            {
                List<String> lines = Files.readAllLines(file);

                for (int index = 0; index < lines.size(); index++)
                {
                    String line = lines.get(index);

                    if (referencesStaticAsset(line) && !line.contains(VERSION_TOKEN))
                    {
                        failures.add(file + ":" + (index + 1) + " " + line.strip());
                    }
                }
            }
        }

        assertTrue(failures.isEmpty(),
                "Static asset links need " + VERSION_TOKEN + ":\n" + String.join("\n", failures));
    }

    private static boolean isJsp(Path path)
    {
        String name = path.getFileName().toString();
        return name.endsWith(".jsp") || name.endsWith(".jspf");
    }

    private static boolean referencesStaticAsset(String line)
    {
        return line.contains("/assets/") || line.contains("/favicon.ico");
    }
}
