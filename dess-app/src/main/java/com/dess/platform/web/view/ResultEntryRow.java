package com.dess.platform.web.view;

import java.util.List;
import java.util.Objects;

/** One candidate row on the bulk result-entry page. */
public final class ResultEntryRow
{
    private final long studentPersonId;
    private final String studentName;
    private String registrationNumber = "";
    private final boolean eligible;
    private final String ineligibilityReason;
    private final List<Option> statusOptions;
    private final String score;
    private final String statusError;
    private final String scoreError;
    private final String error;
    private final String note;
    private final String resultId;

    /**
     * @param studentPersonId candidate person id
     * @param studentName candidate name, or a fallback with the id
     * @param eligible whether the candidate may receive a result
     * @param ineligibilityReason why the candidate cannot be scored, or an empty string
     * @param statusOptions status choices with the current one selected
     * @param score score text, or an empty string
     * @param statusError error for the status control, or an empty string
     * @param scoreError error for the score control, or an empty string
     * @param error error for the whole row, or an empty string
     * @param note short outcome note, or an empty string
     * @param resultId stored result id for the detail page, or an empty string
     */
    public ResultEntryRow(long studentPersonId, String studentName, boolean eligible,
                          String ineligibilityReason, List<Option> statusOptions,
                          String score, String statusError, String scoreError,
                          String error, String note, String resultId)
    {
        if (studentPersonId <= 0)
        {
            throw new IllegalArgumentException("studentPersonId must be greater than zero");
        }
        this.studentPersonId = studentPersonId;
        this.studentName = Objects.requireNonNull(studentName, "studentName is required");
        this.eligible = eligible;
        this.ineligibilityReason = Objects.requireNonNull(ineligibilityReason,
                "ineligibilityReason is required");
        this.statusOptions = List.copyOf(statusOptions);
        this.score = Objects.requireNonNull(score, "score is required");
        this.statusError = Objects.requireNonNull(statusError, "statusError is required");
        this.scoreError = Objects.requireNonNull(scoreError, "scoreError is required");
        this.error = Objects.requireNonNull(error, "error is required");
        this.note = Objects.requireNonNull(note, "note is required");
        this.resultId = Objects.requireNonNull(resultId, "resultId is required");
    }

    public long getStudentPersonId()
    {
        return studentPersonId;
    }

    public String getStudentName()
    {
        return studentName;
    }

    /**
     * @brief Registration number shown under the name.
     * @return the number, or an empty string when the student has none
     */
    public String getRegistrationNumber()
    {
        return registrationNumber;
    }

    /**
     * @brief Sets the registration number shown under the name.
     * @param registrationNumber the number, or null when unknown
     * @return this row
     */
    public ResultEntryRow withRegistrationNumber(String registrationNumber)
    {
        this.registrationNumber = registrationNumber == null ? "" : registrationNumber;
        return this;
    }

    public boolean isEligible()
    {
        return eligible;
    }

    public String getIneligibilityReason()
    {
        return ineligibilityReason;
    }

    public List<Option> getStatusOptions()
    {
        return statusOptions;
    }

    public String getScore()
    {
        return score;
    }

    public String getStatusError()
    {
        return statusError;
    }

    public String getScoreError()
    {
        return scoreError;
    }

    public String getError()
    {
        return error;
    }

    public String getNote()
    {
        return note;
    }

    public String getResultId()
    {
        return resultId;
    }

    /** @return true when the row carries an error the page must show */
    public boolean isInvalid()
    {
        return !statusError.isEmpty() || !scoreError.isEmpty() || !error.isEmpty();
    }
}
