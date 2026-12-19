package com.dess.assessment.application;

import com.dess.assessment.domain.ResultStatus;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * One checked result to save in a batch.
 *
 * @param studentPersonId candidate person id
 * @param status          result status
 * @param score           score for a scored result, null otherwise
 */
public record ResultEntry(long studentPersonId, ResultStatus status, BigDecimal score)
{
    public ResultEntry
    {
        Objects.requireNonNull(status, "status is required");
    }
}
