package com.dess.assessment.domain;

/**
 * @brief The status of an exam session.
 *
 * <p>A cancelled session stays readable in the list, but it no longer
 * blocks its room or its invigilators and it cannot be changed.</p>
 */
public enum ExamSessionStatus
{
    /** The session is scheduled and holds its bookings. */
    ACTIVE,
    /** The session was cancelled; its bookings were released. */
    CANCELLED
}
