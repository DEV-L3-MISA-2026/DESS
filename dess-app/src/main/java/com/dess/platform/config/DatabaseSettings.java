package com.dess.platform.config;

import java.util.Map;
import java.util.Objects;
import java.util.Properties;

/**
 * Paramètres typés et validés pour la base de données PostgreSQL (Issue #69).
 *
 * @param host hôte PostgreSQL (défaut : "localhost")
 * @param port port d'écoute (défaut : 5432, valide entre 1 et 65535)
 * @param databaseName nom de la base de données (non vide, défaut : "dess")
 * @param username utilisateur de connexion (non vide, défaut : "dess")
 * @param password mot de passe (peut être vide pour les tests locaux)
 */
public record DatabaseSettings(
        String host,
        int port,
        String databaseName,
        String username,
        String password
)
{
    public static final String DEFAULT_HOST = "localhost";
    public static final int DEFAULT_PORT = 5432;
    public static final String DEFAULT_DB_NAME = "dess";
    public static final String DEFAULT_USER = "dess";

    public static final String ENV_HOST = "DESS_DB_HOST";
    public static final String ENV_PORT = "DESS_DB_PORT";
    public static final String ENV_NAME = "DESS_DB_NAME";
    public static final String ENV_USER = "DESS_DB_USER";
    public static final String ENV_PASSWORD = "DESS_DB_PASSWORD";

    public static final String PROP_HOST = "dess.db.host";
    public static final String PROP_PORT = "dess.db.port";
    public static final String PROP_NAME = "dess.db.name";
    public static final String PROP_USER = "dess.db.user";
    public static final String PROP_PASSWORD = "dess.db.password";

    /**
     * Constructeur compact avec validation stricte des paramètres.
     */
    public DatabaseSettings
    {
        Objects.requireNonNull(host, "L'hôte de la base de données ne peut pas être null");
        Objects.requireNonNull(databaseName, "Le nom de la base de données ne peut pas être null");
        Objects.requireNonNull(username, "Le nom d'utilisateur ne peut pas être null");

        if (host.isBlank())
        {
            throw new IllegalArgumentException("L'hôte de la base de données ne peut pas être vide");
        }

        if (port < 1 || port > 65535)
        {
            throw new IllegalArgumentException("Le port de la base de données doit être compris entre 1 et 65535 (reçu : " + port + ")");
        }

        if (databaseName.isBlank())
        {
            throw new IllegalArgumentException("Le nom de la base de données ne peut pas être vide");
        }

        if (username.isBlank())
        {
            throw new IllegalArgumentException("Le nom d'utilisateur ne peut pas être vide");
        }

        password = (password == null) ? "" : password;
    }

    /**
     * Construit l'URL JDBC PostgreSQL correspondante.
     */
    public String jdbcUrl()
    {
        return String.format("jdbc:postgresql://%s:%d/%s", host, port, databaseName);
    }

    /**
     * Résout la configuration depuis les variables d'environnement et propriétés système.
     */
    public static DatabaseSettings fromEnvironment()
    {
        return fromEnvironment(System.getenv(), System.getProperties());
    }

    /**
     * Résout la configuration à partir de maps fournies (permet de tester facilement sans polluer le système).
     */
    public static DatabaseSettings fromEnvironment(Map<String, String> env, Properties props)
    {
        String host = resolve(props, PROP_HOST, env, ENV_HOST, DEFAULT_HOST);
        String portStr = resolve(props, PROP_PORT, env, ENV_PORT, String.valueOf(DEFAULT_PORT));
        String name = resolve(props, PROP_NAME, env, ENV_NAME, DEFAULT_DB_NAME);
        String user = resolve(props, PROP_USER, env, ENV_USER, DEFAULT_USER);
        String password = resolve(props, PROP_PASSWORD, env, ENV_PASSWORD, "");

        int port;
        try
        {
            port = Integer.parseInt(portStr.trim());
        }
        catch (NumberFormatException e)
        {
            throw new IllegalArgumentException("Le port de la base de données doit être un entier valide (reçu : '" + portStr + "')", e);
        }

        return new DatabaseSettings(host.trim(), port, name.trim(), user.trim(), password);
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
