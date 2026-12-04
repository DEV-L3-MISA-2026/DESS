package com.dess.institution.application;

import java.time.Instant;

/**
 * @brief One stored copy of a configuration that was applied.
 *
 * @param id      stable identifier, made of the UTC save time and a sequence number
 * @param savedAt moment the configuration was saved
 */
public record ConfigVersion(String id, Instant savedAt)
{
}
