package com.dess.platform.config;

import java.util.Map;
import java.util.Properties;

/**
 * Paramètres typés et validés du module de sécurité (Issue #69).
 *
 * <p>Les comptes ne sont plus créés au démarrage : le premier administrateur est créé sur
 * la page {@code /setup}. Ce record ne porte donc plus que les réglages de verrouillage des
 * connexions.</p>
 *
 * @param maxLoginFailures nombre maximal de tentatives avant verrouillage (défaut : 5)
 * @param lockDurationMinutes durée du verrouillage en minutes (défaut : 5)
 */
public record SecuritySettings(
        int maxLoginFailures,
        int lockDurationMinutes
)
{
    public static final int DEFAULT_MAX_FAILURES = 5;
    public static final int DEFAULT_LOCK_DURATION_MINUTES = 5;

    public static final String ENV_MAX_FAILURES = "DESS_MAX_LOGIN_FAILURES";
    public static final String ENV_LOCK_DURATION = "DESS_LOCK_DURATION_MINUTES";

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

    public static SecuritySettings fromEnvironment()
    {
        return fromEnvironment(System.getenv(), System.getProperties());
    }

    public static SecuritySettings fromEnvironment(Map<String, String> env, Properties props)
    {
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

        return new SecuritySettings(maxFailures, lockDuration);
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
