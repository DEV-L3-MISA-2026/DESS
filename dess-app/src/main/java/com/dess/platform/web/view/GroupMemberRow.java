package com.dess.platform.web.view;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** One group membership row on the group members page. */
public final class GroupMemberRow
{
    private final UUID enrollmentId;
    private final long studentId;
    private final Instant enrolledAt;
    private final Instant leftAt;
    private final boolean current;

    public GroupMemberRow(UUID enrollmentId, long studentId, Instant enrolledAt,
                          Instant leftAt, boolean current)
    {
        this.enrollmentId = Objects.requireNonNull(enrollmentId, "enrollmentId is required");
        this.studentId = studentId;
        this.enrolledAt = Objects.requireNonNull(enrolledAt, "enrolledAt is required");
        this.leftAt = leftAt;
        this.current = current;
    }

    public UUID getEnrollmentId() { return enrollmentId; }
    public long getStudentId() { return studentId; }
    public Instant getEnrolledAt() { return enrolledAt; }
    public Instant getLeftAt() { return leftAt; }
    public boolean isCurrent() { return current; }
    public String getLeftAtLabel()
    {
        return leftAt == null ? "—" : leftAt.toString();
    }
}
