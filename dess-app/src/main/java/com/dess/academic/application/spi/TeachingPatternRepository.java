package com.dess.academic.application.spi;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.academic.domain.TeachingPattern;

/**
 * @brief Persistence port for weekly teaching patterns.
 *
 * <p>The application layer uses this interface; the JPA adapter lives in the
 * infrastructure package. No other module reads the pattern table.</p>
 */
public interface TeachingPatternRepository
{
    /**
     * @param pattern pattern to insert or update
     * @return the stored pattern
     */
    TeachingPattern save(TeachingPattern pattern);

    /**
     * @param id pattern id
     * @return the stored pattern, or an empty result
     */
    Optional<TeachingPattern> findById(UUID id);

    /**
     * @param courseOfferingId offering id
     * @return the patterns of the offering, oldest first
     */
    List<TeachingPattern> findByOffering(UUID courseOfferingId);

    /**
     * @return every weekly pattern, oldest first
     */
    List<TeachingPattern> findAll();

    /**
     * @param id pattern id to remove
     */
    void delete(UUID id);
}
