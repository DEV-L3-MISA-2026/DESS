package com.dess.assessment.domain;

/**
 * @brief The delivery state of one candidate's result notification.
 */
public enum ResultDeliveryStatus
{
    /** Recorded at publication, not sent yet. */
    PENDING,
    /** The notification reached the candidate. */
    SENT,
    /** The notification attempt failed; it can be retried. */
    FAILED
}
