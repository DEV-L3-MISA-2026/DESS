package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.time.LocalDate;
import java.util.Objects;

/** One student enrollment in a program version. */
public final class ProgramEnrollmentRow
{
    private final long id;
    private final String studentName;
    private final String registrationNumber;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final String status;

    /**
     * @param id enrollment id
     * @param studentName display name
     * @param registrationNumber institutional identifier
     * @param startDate enrollment start
     * @param endDate enrollment end, may be {@code null}
     * @param status stored status name
     */
    public ProgramEnrollmentRow(long id, String studentName, String registrationNumber,
                                LocalDate startDate, LocalDate endDate, String status)
    {
        this.id = id;
        this.studentName = Objects.requireNonNull(studentName, "studentName is required");
        this.registrationNumber = Objects.requireNonNull(registrationNumber,
                "registrationNumber is required");
        this.startDate = Objects.requireNonNull(startDate, "startDate is required");
        this.endDate = endDate;
        this.status = Objects.requireNonNull(status, "status is required");
    }

    public long getId()
    {
        return id;
    }

    public String getStudentName()
    {
        return studentName;
    }

    public String getRegistrationNumber()
    {
        return registrationNumber;
    }

    public String getStartDateLabel()
    {
        return startDate.toString();
    }

    public String getEndDateLabel()
    {
        return endDate == null ? "—" : endDate.toString();
    }

    public String getStatus()
    {
        return status;
    }

    public Badge getStatusBadge()
    {
        return switch (status)
        {
            case "ACTIVE" -> Badge.of("ok", Messages.get("badge.active"));
            case "COMPLETED" -> Badge.of("info", Messages.get("badge.completed"));
            default -> Badge.of("off", Messages.get("badge.withdrawn"));
        };
    }
}
