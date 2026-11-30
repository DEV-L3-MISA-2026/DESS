package com.dess.assessment.application.spi;

import java.util.Optional;
import java.util.UUID;

import com.dess.assessment.domain.ResultPublication;

/**
 * @brief Persistence port for result publications.
 */
public interface ResultPublicationRepository
{
    /**
     * @param publication publication to insert or update
     * @return the stored publication
     */
    ResultPublication save(ResultPublication publication);

    /**
     * @param assessmentId assessment id
     * @return the publication, or an empty result when not published yet
     */
    Optional<ResultPublication> findByAssessmentId(UUID assessmentId);
}
