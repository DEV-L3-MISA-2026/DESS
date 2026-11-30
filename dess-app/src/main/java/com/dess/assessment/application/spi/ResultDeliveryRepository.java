package com.dess.assessment.application.spi;

import java.util.List;
import java.util.UUID;

import com.dess.assessment.domain.ResultDelivery;

/**
 * @brief Persistence port for result notification deliveries.
 */
public interface ResultDeliveryRepository
{
    /**
     * @param delivery delivery to insert or update
     * @return the stored delivery
     */
    ResultDelivery save(ResultDelivery delivery);

    /**
     * @param assessmentId assessment id
     * @return that assessment's deliveries, lowest student id first
     */
    List<ResultDelivery> findByAssessmentId(UUID assessmentId);
}
