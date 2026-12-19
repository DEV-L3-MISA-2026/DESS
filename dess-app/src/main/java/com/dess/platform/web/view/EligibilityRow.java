package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.Objects;

/**
 * One student row on the eligibility page.
 *
 * <p>The eligible flag and the reason text come from the eligibility
 * service output, through {@code EligibilityPresentation}. The row never
 * decides eligibility itself.</p>
 */
public final class EligibilityRow
{
    private final long studentPersonId;
    private final String studentName;
    private final String registrationNumber;
    private final boolean eligible;
    private final Badge status;
    private final String reason;
    private final String classGroup;

    /**
     * @param studentPersonId student person id
     * @param studentName student name, or a fallback with the id
     * @param registrationNumber student registration number
     * @param eligible whether the service declared the student eligible
     * @param reason reason sentence for an ineligible student, empty when
     *               eligible
     * @param classGroup membership label for the assessment class group
     */
    public EligibilityRow(long studentPersonId, String studentName,
                          String registrationNumber, boolean eligible, String reason,
                          String classGroup)
    {
        this.studentPersonId = studentPersonId;
        this.studentName = Objects.requireNonNull(studentName,
                "studentName is required");
        this.registrationNumber = Objects.requireNonNull(registrationNumber,
                "registrationNumber is required");
        this.eligible = eligible;
        this.status = Badge.of(eligible ? "ok" : "warn",
                Messages.get(eligible ? "eligibility.eligible" : "eligibility.notEligible"));
        this.reason = Objects.requireNonNull(reason, "reason is required");
        this.classGroup = Objects.requireNonNull(classGroup,
                "classGroup is required");
    }

    public long getStudentPersonId()
    {
        return studentPersonId;
    }

    public String getStudentName()
    {
        return studentName;
    }

    public String getRegistrationNumber()
    {
        return registrationNumber;
    }

    public boolean isEligible()
    {
        return eligible;
    }

    public Badge getStatus()
    {
        return status;
    }

    public String getReason()
    {
        return reason;
    }

    public String getClassGroup()
    {
        return classGroup;
    }

    /** Row without class group information. */
    public EligibilityRow(long studentPersonId, String studentName,
                          String registrationNumber, boolean eligible, String reason)
    {
        this(studentPersonId, studentName, registrationNumber, eligible, reason,
                "—");
    }
}
