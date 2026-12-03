package com.dess.platform.web.view;

import java.util.Objects;

/** One line of the correction trail on the result detail page. */
public final class ResultCorrectionRow
{
    private final String correctedAt;
    private final String correctedBy;
    private final String previousLabel;
    private final String newLabel;

    /**
     * @param correctedAt correction time, formatted for display
     * @param correctedBy who corrected the result
     * @param previousLabel the result before the correction
     * @param newLabel the result after the correction
     */
    public ResultCorrectionRow(String correctedAt, String correctedBy,
                               String previousLabel, String newLabel)
    {
        this.correctedAt = Objects.requireNonNull(correctedAt, "correctedAt is required");
        this.correctedBy = Objects.requireNonNull(correctedBy, "correctedBy is required");
        this.previousLabel = Objects.requireNonNull(previousLabel, "previousLabel is required");
        this.newLabel = Objects.requireNonNull(newLabel, "newLabel is required");
    }

    public String getCorrectedAt()
    {
        return correctedAt;
    }

    public String getCorrectedBy()
    {
        return correctedBy;
    }

    public String getPreviousLabel()
    {
        return previousLabel;
    }

    public String getNewLabel()
    {
        return newLabel;
    }
}
