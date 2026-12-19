package com.dess.platform.web.view;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.UUID;

/** One group membership row on the group members page. */
public final class GroupMemberRow
{
    /** Minutes are enough; the table header says Madagascar local time. */
    private static final DateTimeFormatter LOCAL_MINUTES =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
                    .withZone(ZoneId.of("Indian/Antananarivo"));

    private final UUID enrollmentId;
    private final long studentId;
    private final String studentLabel;
    private final Instant enrolledAt;
    private final Instant leftAt;
    private final boolean current;

    public GroupMemberRow(UUID enrollmentId, long studentId, Instant enrolledAt,
                          Instant leftAt, boolean current)
    {
        this(enrollmentId, studentId, null, enrolledAt, leftAt, current);
    }

    /**
     * @param studentLabel the student's name and registration number, shown instead of the
     *                     internal identifier (R1); null when the student is unknown
     */
    public GroupMemberRow(UUID enrollmentId, long studentId, String studentLabel,
                          Instant enrolledAt, Instant leftAt, boolean current)
    {
        this.studentLabel = studentLabel == null || studentLabel.isBlank()
                ? "#" + studentId : studentLabel;
        this.enrollmentId = Objects.requireNonNull(enrollmentId, "enrollmentId is required");
        this.studentId = studentId;
        this.enrolledAt = Objects.requireNonNull(enrolledAt, "enrolledAt is required");
        this.leftAt = leftAt;
        this.current = current;
    }

    public UUID getEnrollmentId() { return enrollmentId; }
    public long getStudentId() { return studentId; }
    public String getStudentLabel() { return studentLabel; }
    public Instant getEnrolledAt() { return enrolledAt; }
    public Instant getLeftAt() { return leftAt; }
    public boolean isCurrent() { return current; }
    public String getEnrolledAtLabel()
    {
        return LOCAL_MINUTES.format(enrolledAt);
    }

    public String getLeftAtLabel()
    {
        return leftAt == null ? "—" : LOCAL_MINUTES.format(leftAt);
    }
}
