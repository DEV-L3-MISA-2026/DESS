package com.dess.assessment.application.spi;

import com.dess.assessment.domain.Result;

/**
 * @brief Port for sending one candidate's result notification.
 *
 * <p>The channel (email, SMS or in-app) is decided by the post-MVP
 * communication work (M12). This port is the seam: the result service
 * records every attempt through it, and the channel plugs in here
 * without touching the publication or delivery rules.</p>
 */
public interface NotificationSender
{
    /**
     * @brief Outcome of one send attempt.
     * @param delivered whether the notification reached the candidate
     * @param failureReason why the attempt failed, or null when delivered
     */
    record DeliveryOutcome(boolean delivered, String failureReason)
    {
        public DeliveryOutcome
        {
            if (!delivered && (failureReason == null || failureReason.isBlank()))
            {
                throw new IllegalArgumentException(
                        "a failed delivery needs a failure reason");
            }
        }
    }

    /**
     * @brief Sends one candidate's result notification.
     * @param result the candidate's result to notify
     * @return the outcome of the attempt
     */
    DeliveryOutcome send(Result result);
}
