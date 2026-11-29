package com.dess.platform.config;

import com.dess.institution.InstitutionSettings;

import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;

/**
 * Configuration globale de la plateforme DESS avec typage fort et validation (Issue #69).
 *
 * <p>Centralise les paramètres de la base de données, de la sécurité et du fichier
 * institutionnel, et garantit leur cohérence au démarrage.</p>
 */
public record PlatformSettings(
        DatabaseSettings database,
        SecuritySettings security,
        InstitutionSettings institution
)
{
    public PlatformSettings
    {
        Objects.requireNonNull(database, "database settings cannot be null");
        Objects.requireNonNull(security, "security settings cannot be null");
        Objects.requireNonNull(institution, "institution settings cannot be null");
    }

    /**
     * Charge et valide l'ensemble de la configuration depuis l'environnement système.
     */
    public static PlatformSettings fromEnvironment()
    {
        return fromEnvironment(System.getenv(), System.getProperties());
    }

    /**
     * Charge et valide la configuration à partir de sources explicites (pour les tests).
     */
    public static PlatformSettings fromEnvironment(Map<String, String> env, Properties props)
    {
        DatabaseSettings db = DatabaseSettings.fromEnvironment(env, props);
        SecuritySettings sec = SecuritySettings.fromEnvironment(env, props);

        String instConfig = (props != null && props.getProperty(InstitutionSettings.PROPERTY) != null)
                ? props.getProperty(InstitutionSettings.PROPERTY)
                : (env != null && env.get(InstitutionSettings.ENV) != null)
                ? env.get(InstitutionSettings.ENV)
                : InstitutionSettings.DEFAULT_RELATIVE_PATH;

        InstitutionSettings inst = new InstitutionSettings(Path.of(instConfig));

        return new PlatformSettings(db, sec, inst);
    }
}
