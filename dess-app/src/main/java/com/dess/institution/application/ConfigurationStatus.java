package com.dess.institution.application;

/**
 * @brief Lifecycle state of the institution configuration.
 */
public enum ConfigurationStatus
{
    /**
     * No configuration is loaded. An initial XML file or an explicit initialization is required.
     */
    NOT_INITIALIZED,

    /**
     * A configuration file exists but could not be read or parsed. The application keeps
     * running without institution data until an administrator fixes the file.
     */
    LOAD_FAILED,

    /**
     * A valid configuration is loaded and ready to use.
     */
    READY
}
