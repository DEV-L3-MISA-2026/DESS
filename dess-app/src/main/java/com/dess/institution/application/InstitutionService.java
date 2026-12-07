package com.dess.institution.application;

import com.dess.institution.domain.ConfigurationDiff;
import com.dess.institution.domain.InstitutionConfig;

import java.util.List;

/**
 * @brief Provides the institution information and the lifecycle of its configuration.
 *
 * <p>This interface is the public entry point of the module. Other modules and the web layer
 * (servlets or CDI beans) use these interfaces only; they never depend on the XML format or on the
 * infrastructure classes.</p>
 *
 * @see HierarchyService
 * @see UnitTypeService
 * @see AttributeService
 */
public interface InstitutionService
{
    /**
     * Returns the current configuration lifecycle state.
     *
     * @return {@link ConfigurationStatus#READY} when a configuration is loaded
     */
    ConfigurationStatus getStatus();

    /**
     * Explicitly creates the institution, without unit types or organizational units, when no
     * configuration exists yet.
     *
     * @param code        business code
     * @param name        display name
     * @param description optional description
     * @return the created institution information
     * @throws com.dess.institution.exception.ValidationException if the institution is already initialized or
     *                                                           the supplied values are invalid
     */
    InstitutionInfo initialize(String code, String name, String description);

    /**
     * Returns the complete configuration.
     *
     * @return an immutable snapshot of the configuration
     * @throws com.dess.institution.exception.NotInitializedException if no configuration is loaded
     */
    InstitutionConfig getConfig();

    /**
     * Returns the general institution information.
     *
     * @return the institution information
     * @throws com.dess.institution.exception.NotInitializedException if no configuration is loaded
     */
    InstitutionInfo getInfo();

    /**
     * Updates the code, name and description of the institution. The identifier never changes.
     *
     * @param code        new business code
     * @param name        new display name
     * @param description new optional description
     * @return the updated institution information
     * @throws com.dess.institution.exception.NotInitializedException if no configuration is loaded
     * @throws com.dess.institution.exception.ValidationException if the resulting configuration is invalid
     */
    InstitutionInfo updateInfo(String code, String name, String description);

    /**
     * Revalidates the complete in-memory configuration without modifying it.
     *
     * @return the validation report
     * @throws com.dess.institution.exception.NotInitializedException if no configuration is loaded
     */
    ValidationReport check();

    /**
     * Reloads the configuration from the XML file, for example after a manual edit.
     *
     * @throws com.dess.institution.exception.ConfigurationLoadException if the file cannot be read or parsed
     * @throws com.dess.institution.exception.ValidationException if the loaded configuration is invalid
     */
    void reload();

    /**
     * Writes the current in-memory configuration as XML, ready to download.
     *
     * <p>The output is checked before it is returned: the configuration must pass the business
     * rules, the XML must pass the schema, and reading it back must give the same configuration.
     * An invalid or lossy file is therefore never offered.</p>
     *
     * @return the XML document encoded in UTF-8
     * @throws com.dess.institution.exception.NotInitializedException if no configuration is loaded
     * @throws com.dess.institution.exception.ValidationException if the configuration or the produced
     *                                                           file fails a check
     */
    byte[] exportXml();

    /**
     * Checks an XML file without changing anything.
     *
     * <p>The report separates XML syntax errors, schema errors and business rule errors. Each
     * problem has a line and a rule name when they are known. A valid file also comes with the list
     * of changes that applying it would make.</p>
     *
     * @param xml        file content
     * @param sourceName file name, used in messages
     * @return the report
     */
    ImportPreview previewImport(byte[] xml, String sourceName);

    /**
     * Replaces the configuration with an XML file after checking it again.
     *
     * <p>The file is applied only when {@link #previewImport(byte[], String)} finds no problem. It
     * also works before the institution is initialized.</p>
     *
     * @param xml        file content
     * @param sourceName file name, used in messages
     * @return the report of the applied file, with the changes it made
     * @throws com.dess.institution.exception.ValidationException if the file has a problem
     * @throws com.dess.institution.exception.ConfigurationSaveException if the file cannot be saved
     */
    ImportPreview applyImport(byte[] xml, String sourceName);

    /**
     * Lists the stored versions of the configuration, newest first.
     *
     * <p>One version is kept per applied configuration, up to a limit. The newest version is the
     * configuration in use.</p>
     *
     * @return the versions, newest first; empty when there is no history yet
     */
    List<ConfigVersion> versions();

    /**
     * Shows what restoring a version would change, without changing anything.
     *
     * @param versionId version identifier
     * @return the changes from the current configuration to the version
     * @throws com.dess.institution.exception.NotFoundException if the version does not exist
     */
    ConfigurationDiff previewVersion(String versionId);

    /**
     * Restores a stored version. The restored configuration becomes a new version.
     *
     * @param versionId version identifier
     * @return the changes that were made
     * @throws com.dess.institution.exception.NotFoundException if the version does not exist
     * @throws com.dess.institution.exception.ValidationException if the version breaks the current rules
     */
    ConfigurationDiff restoreVersion(String versionId);

    /**
     * Reads an XML configuration without applying it, for example a bundled template.
     *
     * @param xml        file content
     * @param sourceName file name, used in messages
     * @return the parsed configuration; business rules are not checked
     * @throws com.dess.institution.exception.ConfigurationLoadException if the file is not well formed or
     *                                                                   breaks the schema
     */
    InstitutionConfig readXml(byte[] xml, String sourceName);

    /**
     * Checks a candidate configuration against the business rules without applying it.
     *
     * @param candidate configuration to check
     * @return the report; valid when no rule is broken
     */
    ValidationReport validate(InstitutionConfig candidate);

    /**
     * Replaces the whole configuration atomically, for example from the setup assistant.
     *
     * <p>It also works before the institution is initialized. The candidate is validated, saved and
     * then published; on failure nothing changes.</p>
     *
     * @param candidate new configuration
     * @return the changes that were made; before initialization everything counts as added
     * @throws com.dess.institution.exception.ValidationException if the candidate breaks a rule
     */
    ConfigurationDiff replace(InstitutionConfig candidate);
}
