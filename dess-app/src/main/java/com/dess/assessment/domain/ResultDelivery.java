package com.dess.assessment.domain;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.UUID;

/**
 * @brief One candidate's result notification delivery.
 *
 * <p>One delivery is recorded per candidate when the result set is
 * published. It starts pending, moves to sent when the notification
 * reaches the candidate, and to failed when the attempt fails, with
 * the reason kept so the failure stays visible and the delivery can
 * be retried.</p>
 */
public record ResultDelivery(UUID id, UUID assessmentId, long studentPersonId,
                             ResultDeliveryStatus status, OffsetDateTime attemptedAt,
                             String failureReason)
{
    public ResultDelivery
    {
        Objects.requireNonNull(id, "id is required");
        Objects.requireNonNull(assessmentId, "assessmentId is required");
        if (studentPersonId <= 0)
        {
            throw new IllegalArgumentException("studentPersonId must be greater than zero");
        }
        Objects.requireNonNull(status, "status is required");
        if (attemptedAt != null)
        {
            attemptedAt = attemptedAt.withOffsetSameInstant(ZoneOffset.UTC);
        }
        if (failureReason != null)
        {
            failureReason = failureReason.trim();
            if (failureReason.length() > 500)
            {
                throw new IllegalArgumentException(
                        "failureReason must contain at most 500 characters");
            }
        }
        if (status == ResultDeliveryStatus.PENDING && attemptedAt != null)
        {
            throw new IllegalArgumentException("a pending delivery has no attempt yet");
        }
        if (status == ResultDeliveryStatus.SENT && failureReason != null)
        {
            throw new IllegalArgumentException("a sent delivery has no failure reason");
        }
        if (status == ResultDeliveryStatus.FAILED
                && (failureReason == null || failureReason.isBlank()))
        {
            throw new IllegalArgumentException("a failed delivery needs a failure reason");
        }
    }

    /**
     * @brief Records a pending delivery for one candidate.
     * @param assessmentId the published assessment
     * @param studentPersonId the candidate's numeric person id
     * @return the new pending delivery
     */
    public static ResultDelivery pending(UUID assessmentId, long studentPersonId)
    {
        return new ResultDelivery(UUID.randomUUID(), assessmentId, studentPersonId,
                ResultDeliveryStatus.PENDING, null, null);
    }

    /** Returns a copy of this delivery marked as sent at the given time. */
    public ResultDelivery delivered(OffsetDateTime at)
    {
        return new ResultDelivery(id, assessmentId, studentPersonId,
                ResultDeliveryStatus.SENT, at, null);
    }

    /** Returns a copy of this delivery marked as failed with the given reason. */
    public ResultDelivery failed(String reason, OffsetDateTime at)
    {
        return new ResultDelivery(id, assessmentId, studentPersonId,
                ResultDeliveryStatus.FAILED, at, reason);
    }
}
