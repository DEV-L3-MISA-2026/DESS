package com.dess.institution.application.spi;

import com.dess.institution.domain.InstitutionConfig;

import com.dess.institution.application.ConfigVersion;

import java.util.List;
import java.util.Optional;

/**
 * @brief Persistence port for the institution configuration.
 *
 * <p>The module ships an XML-backed implementation,
 * {@link com.dess.institution.infrastructure.xml.InstitutionConfigRepository}; services depend only
 * on this interface.</p>
 *
 * <p>Contract for {@link #save(InstitutionConfig)}: either the new configuration is fully persisted,
 * or the previous state remains intact and an exception is thrown.</p>
 */
public interface ConfigPersistence
{
    /**
     * Loads the persisted configuration.
     *
     * @return the stored configuration, or an empty optional when none exists yet
     * @throws com.dess.institution.exception.ConfigurationLoadException if the stored data cannot be read
     */
    Optional<InstitutionConfig> load();

    /**
     * Persists a configuration atomically.
     *
     * @param config configuration to store
     * @throws com.dess.institution.exception.ConfigurationSaveException if the configuration cannot be persisted
     */
    void save(InstitutionConfig config);

    /**
     * Converts a configuration to the stored format without writing it.
     *
     * @param config configuration to convert
     * @return the encoded configuration, for example UTF-8 XML
     * @throws com.dess.institution.exception.ConfigurationSaveException if the configuration cannot be encoded
     */
    byte[] serialize(InstitutionConfig config);

    /**
     * Reads a configuration in the stored format, for example an uploaded XML file.
     *
     * <p>The format is checked (well-formedness and schema). Business rules are not: callers run
     * {@link com.dess.institution.validation.InstitutionValidator} on the result.</p>
     *
     * @param data       encoded configuration
     * @param sourceName name used in error messages, for example the file name
     * @return the parsed configuration
     * @throws com.dess.institution.exception.MalformedXmlException if the data is not well formed
     * @throws com.dess.institution.exception.SchemaViolationException if the data breaks the schema
     */
    InstitutionConfig parse(byte[] data, String sourceName);

    /**
     * Lists the stored versions, newest first. The newest one is the configuration in use.
     *
     * <p>An implementation without history returns an empty list.</p>
     *
     * @return the versions, newest first
     */
    default List<ConfigVersion> versions()
    {
        return List.of();
    }

    /**
     * Reads one stored version.
     *
     * @param id version identifier from {@link #versions()}
     * @return the stored configuration, or an empty optional when the version does not exist
     * @throws com.dess.institution.exception.ConfigurationLoadException if the stored file cannot be read
     */
    default Optional<InstitutionConfig> loadVersion(String id)
    {
        return Optional.empty();
    }
}
