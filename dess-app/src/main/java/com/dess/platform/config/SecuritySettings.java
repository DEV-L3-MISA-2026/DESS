package com.dess.platform.config;

import java.util.Map;
import java.util.Optional;
import java.util.Properties;

/**
 * Paramètres typés et validés pour le module de sécurité (Issue #69).
 *
 * @param adminPassword mot de passe du compte administrateur initial (optionnel)
 * @param professorPassword mot de passe du compte professeur initial (optionnel)
 * @param maxLoginFailures nombre maximal de tentatives avant verrouillage (défaut : 5)
 * @param lockDurationMinutes durée du verrouillage en minutes (défaut : 5)
 */
public record SecuritySettings(
        String adminPassword,
        String professorPassword,
        int maxLoginFailures,
        int lockDurationMinutes
)
{
    public static final int DEFAULT_MAX_FAILURES = 5;
    public static final int DEFAULT_LOCK_DURATION_MINUTES = 5;

    public static final String ENV_ADMIN_PASSWORD = "DESS_ADMIN_PASSWORD";
    public static final String ENV_PROFESSOR_PASSWORD = "DESS_PROFESSOR_PASSWORD";
    public static final String ENV_MAX_FAILURES = "DESS_MAX_LOGIN_FAILURES";
    public static final String ENV_LOCK_DURATION = "DESS_LOCK_DURATION_MINUTES";

    public static final String PROP_ADMIN_PASSWORD = "dess.security.admin.password";
    public static final String PROP_PROFESSOR_PASSWORD = "dess.security.professor.password";
    public static final String PROP_MAX_FAILURES = "dess.security.max.failures";
    public static final String PROP_LOCK_DURATION = "dess.security.lock.duration";

    /**
     * Constructeur compact avec validation.
     */
    public SecuritySettings
    {
        if (maxLoginFailures < 1)
        {
            throw new IllegalArgumentException("Le nombre maximal d'échecs de connexion doit être >= 1 (reçu : " + maxLoginFailures + ")");
        }

        if (lockDurationMinutes < 1)
        {
            throw new IllegalArgumentException("La durée de verrouillage doit être >= 1 minute (reçu : " + lockDurationMinutes + ")");
        }
    }

    public Optional<String> initialAdminPassword()
    {
        return (adminPassword != null && !adminPassword.isBlank())
                ? Optional.of(adminPassword)
                : Optional.empty();
    }

    public Optional<String> initialProfessorPassword()
    {
        return (professorPassword != null && !professorPassword.isBlank())
                ? Optional.of(professorPassword)
                : Optional.empty();
    }

    public static SecuritySettings fromEnvironment()
    {
        return fromEnvironment(System.getenv(), System.getProperties());
    }

    public static SecuritySettings fromEnvironment(Map<String, String> env, Properties props)
    {
        String adminPass = resolve(props, PROP_ADMIN_PASSWORD, env, ENV_ADMIN_PASSWORD, null);
        String profPass = resolve(props, PROP_PROFESSOR_PASSWORD, env, ENV_PROFESSOR_PASSWORD, null);
        String maxFailuresStr = resolve(props, PROP_MAX_FAILURES, env, ENV_MAX_FAILURES, String.valueOf(DEFAULT_MAX_FAILURES));
        String lockDurationStr = resolve(props, PROP_LOCK_DURATION, env, ENV_LOCK_DURATION, String.valueOf(DEFAULT_LOCK_DURATION_MINUTES));

        int maxFailures;
        try
        {
            maxFailures = Integer.parseInt(maxFailuresStr.trim());
        }
        catch (NumberFormatException e)
        {
            throw new IllegalArgumentException("Le nombre maximal d'échecs doit être un entier valide", e);
        }

        int lockDuration;
        try
        {
            lockDuration = Integer.parseInt(lockDurationStr.trim());
        }
        catch (NumberFormatException e)
        {
            throw new IllegalArgumentException("La durée de verrouillage doit être un entier valide", e);
        }

        return new SecuritySettings(adminPass, profPass, maxFailures, lockDuration);
    }

    private static String resolve(Properties props, String propKey, Map<String, String> env, String envKey, String defaultValue)
    {
        if (props != null)
        {
            String val = props.getProperty(propKey);
            if (val != null && !val.isBlank())
            {
                return val;
            }
        }
        if (env != null)
        {
            String val = env.get(envKey);
            if (val != null && !val.isBlank())
            {
                return val;
            }
        }
        return defaultValue;
    }
}
