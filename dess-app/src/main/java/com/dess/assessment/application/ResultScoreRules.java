package com.dess.assessment.application;

import com.dess.assessment.domain.ResultStatus;
import com.dess.shared.i18n.Messages;

import java.math.BigDecimal;

/**
 * The score checks shared by the manual entry form and the imported sheet (task ASM-2), so
 * both explain a wrong value with the same sentence.
 */
public final class ResultScoreRules
{
    private ResultScoreRules()
    {
    }

    /**
     * @brief Reads a score typed by a person: "12.5", "12,5" or " 12 ".
     * @param raw score text, not blank
     * @return the score
     * @throws NumberFormatException when the text is not a number
     */
    public static BigDecimal parse(String raw)
    {
        return new BigDecimal(raw.trim().replace(',', '.'));
    }

    /**
     * @brief Checks a score against its status and the assessment maximum.
     * @param status  chosen status
     * @param score   score, or null when none was given
     * @param maximum assessment maximum score
     * @return a readable problem, or null when the pair is valid
     */
    public static String problem(ResultStatus status, BigDecimal score, BigDecimal maximum)
    {
        if (score != null)
        {
            if (score.compareTo(BigDecimal.ZERO) < 0)
            {
                return Messages.get("results.entry.scoreNegative");
            }
            if (score.stripTrailingZeros().scale() > 2)
            {
                return Messages.get("results.entry.scoreDecimals");
            }
        }
        if (status == ResultStatus.SCORED)
        {
            if (score == null)
            {
                return Messages.get("results.entry.scoreRequired");
            }
            if (score.compareTo(maximum) > 0)
            {
                return Messages.get("results.entry.scoreTooHigh",
                        maximum.stripTrailingZeros().toPlainString());
            }
        }
        else if (score != null)
        {
            return Messages.get("results.entry.scoreClear");
        }
        return null;
    }
}
