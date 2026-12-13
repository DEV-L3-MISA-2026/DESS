package com.dess.platform.web;

import java.math.BigDecimal;
import java.util.Objects;

import com.dess.assessment.domain.Result;
import com.dess.assessment.domain.ResultStatus;
import com.dess.platform.web.view.Badge;
import com.dess.shared.i18n.Messages;

/**
 * @brief The wording and badge tone of a stored result.
 *
 * <p>The entry page and the result detail page must show the same words for a
 * status and the same score format. Keeping them here stops the two pages from
 * drifting apart.</p>
 */
public final class ResultPresentation
{
    private ResultPresentation()
    {
    }

    /**
     * @param status a result status
     * @return the visible status word
     */
    public static String statusLabel(ResultStatus status)
    {
        Objects.requireNonNull(status, "status is required");

        return switch (status)
        {
            case SCORED -> Messages.get("results.status.scored");
            case ABSENT -> Messages.get("results.status.absent");
            case EXCUSED -> Messages.get("results.status.excused");
        };
    }

    /**
     * @param status a result status
     * @return the badge for that status
     */
    public static Badge statusBadge(ResultStatus status)
    {
        Objects.requireNonNull(status, "status is required");

        return switch (status)
        {
            case SCORED -> Badge.of("ok", statusLabel(status));
            case ABSENT -> Badge.of("warn", statusLabel(status));
            case EXCUSED -> Badge.of("info", statusLabel(status));
        };
    }

    /**
     * @param score a score, or null for an absent or excused result
     * @param status the status that owns the score
     * @return {@code Scored 12.5}, {@code Absent} or {@code Excused}
     */
    public static String valueLabel(BigDecimal score, ResultStatus status)
    {
        Objects.requireNonNull(status, "status is required");

        return status == ResultStatus.SCORED
                ? Messages.get("results.value.scored", statusLabel(status), plain(score))
                : statusLabel(status);
    }

    /**
     * @param result the stored result
     * @param maximumScore the assessment maximum score
     * @return {@code 12.5 / 20} for a scored result, or {@code No score}
     */
    public static String scoreLabel(Result result, BigDecimal maximumScore)
    {
        Objects.requireNonNull(result, "result is required");
        Objects.requireNonNull(maximumScore, "maximumScore is required");

        if (result.status() != ResultStatus.SCORED)
        {
            return Messages.get("results.noScore");
        }

        return Messages.get("results.scoreValue", plain(result.score()),
                plain(maximumScore));
    }

    /**
     * @param value a decimal value
     * @return the value without trailing zeros
     */
    public static String plain(BigDecimal value)
    {
        Objects.requireNonNull(value, "value is required");

        return value.stripTrailingZeros().toPlainString();
    }
}
