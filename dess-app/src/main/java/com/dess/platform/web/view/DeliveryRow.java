package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.Objects;

/** One candidate's delivery on the results page. */
public final class DeliveryRow
{
    private final long studentPersonId;
    private final String studentName;
    private final String status;
    private final String attemptedAt;
    private final String failureReason;

    /**
     * @param studentPersonId candidate person id
     * @param status delivery state label
     * @param attemptedAt formatted UTC attempt time, empty when never attempted
     * @param failureReason why the attempt failed, empty when none
     */
    public DeliveryRow(long studentPersonId, String status, String attemptedAt,
                       String failureReason)
    {
        this(studentPersonId, Messages.get("results.entry.person", studentPersonId),
                status, attemptedAt, failureReason);
    }

    /**
     * @param studentPersonId candidate person id, kept for links and tests
     * @param studentName candidate name shown on the page
     * @param status delivery state label
     * @param attemptedAt formatted UTC attempt time, empty when never attempted
     * @param failureReason why the attempt failed, empty when none
     */
    public DeliveryRow(long studentPersonId, String studentName, String status,
                       String attemptedAt, String failureReason)
    {
        this.studentPersonId = studentPersonId;
        this.studentName = Objects.requireNonNull(studentName, "studentName is required");
        this.status = Objects.requireNonNull(status, "status is required");
        this.attemptedAt = Objects.requireNonNull(attemptedAt, "attemptedAt is required");
        this.failureReason = Objects.requireNonNull(failureReason, "failureReason is required");
    }

    public long getStudentPersonId()
    {
        return studentPersonId;
    }

    public String getStudentName()
    {
        return studentName;
    }

    public String getStatus()
    {
        return status;
    }

    public String getAttemptedAt()
    {
        return attemptedAt;
    }

    public String getFailureReason()
    {
        return failureReason;
    }
}
