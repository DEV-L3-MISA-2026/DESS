package com.dess.assessment.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.assessment.application.spi.NotificationSender;
import com.dess.assessment.domain.Result;
import com.dess.assessment.domain.ResultCorrection;
import com.dess.assessment.domain.ResultDelivery;
import com.dess.assessment.domain.ResultPublication;

/**
 * @brief Application API of the result entry and retrieval.
 *
 * <p>One student has at most one result per assessment. A result is
 * recorded once, then corrected when a mistake is found. A correction
 * keeps who entered the result and when it was entered, and only
 * moves the update time. Every correction is also kept in the audit
 * trail, with the previous value, the new value, who corrected it
 * and when, so the original value stays readable.</p>
 */
public interface ResultService
{
    /**
     * @brief One result with its correction trail, for the detail view.
     *
     * @param result the result as stored now
     * @param corrections the correction trail, oldest first; empty
     *                    when the result was never corrected
     */
    record ResultDetail(Result result, List<ResultCorrection> corrections)
    {
    }

    Result recordResult(RecordResultCommand command);

    Result correctResult(UUID resultId, CorrectResultCommand command);

    Optional<Result> findById(UUID id);

    Optional<Result> findByAssessmentAndStudent(UUID assessmentId, long studentPersonId);

    List<Result> listByAssessment(UUID assessmentId);

    List<Result> listByStudent(long studentPersonId);

    /**
     * @brief Returns the correction trail of one result.
     *
     * @param resultId the corrected result
     * @return the entries in correction order, oldest first
     */
    List<ResultCorrection> correctionsFor(UUID resultId);

    /**
     * @brief Returns one result with its correction trail.
     *
     * @param id the result
     * @return the result and its trail
     */
    ResultDetail detail(UUID id);

    /**
     * @brief Publishes a result set explicitly.
     *
     * <p>Publishing records one pending delivery per candidate with a
     * result. Nothing is sent before publication.
     * @param assessmentId the assessment whose results are published
     * @param publishedBy who publishes the results
     * @return the new publication
     */
    ResultPublication publishResults(UUID assessmentId, String publishedBy);

    /**
     * @param assessmentId assessment id
     * @return the publication, or an empty result when not published yet
     */
    Optional<ResultPublication> publicationFor(UUID assessmentId);

    /**
     * @brief Delivery history of one assessment.
     * @param assessmentId assessment id
     * @return that assessment's deliveries, lowest student id first
     */
    List<ResultDelivery> deliveriesFor(UUID assessmentId);

    /**
     * @brief Sends the pending and failed deliveries of a published result set.
     *
     * <p>Refuses when the results are not published yet, so nothing is
     * ever sent before publication. A failed attempt stays visible in
     * the delivery history with its reason, and a later call retries it.
     * @param assessmentId the published assessment
     * @param sender the notification channel
     * @return the updated deliveries
     */
    List<ResultDelivery> notifyCandidates(UUID assessmentId, NotificationSender sender);
}
