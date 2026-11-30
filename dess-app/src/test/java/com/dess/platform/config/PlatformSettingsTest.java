package com.dess.platform.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitaires pour les paramètres de configuration typés et validés (Issue #69).
 */
class PlatformSettingsTest
{
    @Test
    @DisplayName("DatabaseSettings utilise les valeurs par défaut en l'absence de variables")
    void databaseSettings_valeurs_par_defaut()
    {
        DatabaseSettings settings = DatabaseSettings.fromEnvironment(Map.of(), new Properties());

        assertEquals("localhost", settings.host());
        assertEquals(5432, settings.port());
        assertEquals("dess", settings.databaseName());
        assertEquals("dess", settings.username());
        assertEquals("", settings.password());
        assertEquals("jdbc:postgresql://localhost:5432/dess", settings.jdbcUrl());
    }

    @Test
    @DisplayName("DatabaseSettings lit correctement les variables d'environnement")
    void databaseSettings_depuis_variables_environnement()
    {
        Map<String, String> env = Map.of(
                DatabaseSettings.ENV_HOST, "postgres.example.com",
                DatabaseSettings.ENV_PORT, "5433",
                DatabaseSettings.ENV_NAME, "dess_prod",
                DatabaseSettings.ENV_USER, "dess_admin",
                DatabaseSettings.ENV_PASSWORD, "secret123"
        );

        DatabaseSettings settings = DatabaseSettings.fromEnvironment(env, new Properties());

        assertEquals("postgres.example.com", settings.host());
        assertEquals(5433, settings.port());
        assertEquals("dess_prod", settings.databaseName());
        assertEquals("dess_admin", settings.username());
        assertEquals("secret123", settings.password());
        assertEquals("jdbc:postgresql://postgres.example.com:5433/dess_prod", settings.jdbcUrl());
    }

    @Test
    @DisplayName("Les propriétés Java ont priorité sur les variables d'environnement")
    void proprietes_systeme_ont_priorite_sur_environnement()
    {
        Map<String, String> env = Map.of(DatabaseSettings.ENV_HOST, "env-host");
        Properties props = new Properties();
        props.setProperty(DatabaseSettings.PROP_HOST, "props-host");

        DatabaseSettings settings = DatabaseSettings.fromEnvironment(env, props);

        assertEquals("props-host", settings.host());
    }

    @Test
    @DisplayName("DatabaseSettings rejette un port invalide")
    void databaseSettings_rejette_port_invalide()
    {
        // Port < 1
        assertThrows(IllegalArgumentException.class, () ->
                new DatabaseSettings("localhost", 0, "dess", "dess", "pass"));

        // Port > 65535
        assertThrows(IllegalArgumentException.class, () ->
                new DatabaseSettings("localhost", 70000, "dess", "dess", "pass"));

        // Port non numérique
        assertThrows(IllegalArgumentException.class, () ->
                DatabaseSettings.fromEnvironment(Map.of(DatabaseSettings.ENV_PORT, "abc"), new Properties()));
    }

    @Test
    @DisplayName("DatabaseSettings rejette les champs obligatoires vides ou nulls")
    void databaseSettings_rejette_champs_vides()
    {
        assertThrows(IllegalArgumentException.class, () ->
                new DatabaseSettings("  ", 5432, "dess", "dess", "pass"));
        assertThrows(IllegalArgumentException.class, () ->
                new DatabaseSettings("localhost", 5432, "  ", "dess", "pass"));
        assertThrows(IllegalArgumentException.class, () ->
                new DatabaseSettings("localhost", 5432, "dess", "  ", "pass"));
    }

    @Test
    @DisplayName("SecuritySettings valide les seuils de verrouillage")
    void securitySettings_validation_seuils()
    {
        SecuritySettings valid = new SecuritySettings("adminPass", "profPass", 5, 10);
        assertEquals(5, valid.maxLoginFailures());
        assertEquals(10, valid.lockDurationMinutes());
        assertTrue(valid.initialAdminPassword().isPresent());
        assertTrue(valid.initialProfessorPassword().isPresent());

        // Échecs max < 1 interdit
        assertThrows(IllegalArgumentException.class, () ->
                new SecuritySettings("pass", "pass", 0, 5));

        // Durée de verrouillage < 1 minute interdite
        assertThrows(IllegalArgumentException.class, () ->
                new SecuritySettings("pass", "pass", 5, 0));
    }

    @Test
    @DisplayName("PlatformSettings assemble et valide l'ensemble de la configuration")
    void platformSettings_assemble_configuration()
    {
        Map<String, String> env = Map.of(
                DatabaseSettings.ENV_HOST, "db.dess.local",
                SecuritySettings.ENV_ADMIN_PASSWORD, "Admin@2026!"
        );

        PlatformSettings settings = PlatformSettings.fromEnvironment(env, new Properties());

        assertNotNull(settings.database());
        assertNotNull(settings.security());
        assertNotNull(settings.institution());
        assertEquals("db.dess.local", settings.database().host());
        assertEquals("Admin@2026!", settings.security().initialAdminPassword().orElseThrow());
    }
}
