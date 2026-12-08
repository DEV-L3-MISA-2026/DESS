package com.dess.platform.web;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.dess.assessment.application.CorrectResultCommand;
import com.dess.assessment.application.RecordResultCommand;
import com.dess.assessment.application.ResultService;
import com.dess.assessment.domain.Result;
import com.dess.assessment.domain.ResultStatus;
import com.dess.assessment.exception.AssessmentNotFoundException;
import com.dess.assessment.exception.DuplicateResultException;
import com.dess.assessment.exception.IneligibleCandidateException;
import com.dess.assessment.exception.ResultNotFoundException;
import com.dess.shared.i18n.Messages;

/**
 * Saves the rows of the bulk result-entry form.
 *
 * <p>Every row is saved through its own call to {@link ResultService}, so one
 * rejected row never rolls back the rows that were already saved. A row is
 * skipped when the user leaves it as "not entered", and an unchanged result is
 * not sent to the service. The errors come back per student, ready for the page
 * to show beside the row that failed.</p>
 */
final class ResultEntryBatch
{
    private ResultEntryBatch()
    {
    }

    /**
     * One row as the form submitted it.
     *
     * @param studentPersonId the candidate person id
     * @param status the selected status code, or an empty string
     * @param score the score text, or an empty string
     */
    record SubmittedRow(long studentPersonId, String status, String score)
    {
    }

    /**
     * One row that could not be saved.
     *
     * @param statusMessage error for the status control, or an empty string
     * @param scoreMessage error for the score control, or an empty string
     * @param message error for the whole row, or an empty string
     */
    record RowError(String statusMessage, String scoreMessage, String message)
    {
        RowError
        {
            Objects.requireNonNull(statusMessage, "statusMessage is required");
            Objects.requireNonNull(scoreMessage, "scoreMessage is required");
            Objects.requireNonNull(message, "message is required");
        }

        static RowError status(String message)
        {
            return new RowError(message, "", "");
        }

        static RowError score(String message)
        {
            return new RowError("", message, "");
        }

        static RowError general(String message)
        {
            return new RowError("", "", message);
        }
    }

    /**
     * The outcome of one submit.
     *
     * @param skipped rows left without a status and without a score
     * @param saved candidates whose result was recorded or corrected
     * @param unchanged candidates whose submitted result matches the stored one
     * @param errors one error per candidate that could not be saved
     */
    record Outcome(int skipped, Set<Long> saved, Set<Long> unchanged,
                   Map<Long, RowError> errors)
    {
        Outcome
        {
            saved = Set.copyOf(saved);
            unchanged = Set.copyOf(unchanged);
            errors = Map.copyOf(errors);
        }
    }

    /**
     * Saves a list of rows, continuing after a rejected row.
     *
     * @param results result application service
     * @param assessmentId assessment of the session
     * @param examSessionId session the result belongs to
     * @param maximumScore assessment maximum score
     * @param rows submitted rows, in candidate order
     * @param enteredBy the signed-in account
     * @return the saved, unchanged and rejected rows
     */
    static Outcome save(ResultService results, UUID assessmentId, UUID examSessionId,
                        BigDecimal maximumScore, List<SubmittedRow> rows, String enteredBy)
    {
        Objects.requireNonNull(results, "results is required");
        Objects.requireNonNull(assessmentId, "assessmentId is required");
        Objects.requireNonNull(examSessionId, "examSessionId is required");
        Objects.requireNonNull(maximumScore, "maximumScore is required");
        Objects.requireNonNull(rows, "rows is required");
        Objects.requireNonNull(enteredBy, "enteredBy is required");

        Set<Long> saved = new LinkedHashSet<>();
        Set<Long> unchanged = new LinkedHashSet<>();
        Map<Long, RowError> errors = new LinkedHashMap<>();
        int skipped = 0;

        for (SubmittedRow row : rows)
        {
            Objects.requireNonNull(row, "a row is required");

            String rawStatus = trim(row.status());
            String rawScore = trim(row.score());

            if (rawStatus.isEmpty())
            {
                if (rawScore.isEmpty())
                {
                    skipped++;
                }
                else
                {
                    errors.put(row.studentPersonId(), RowError.status(
                            Messages.get("results.entry.chooseStatusFirst")));
                }
                continue;
            }

            ResultStatus status;
            try
            {
                status = ResultStatus.valueOf(rawStatus);
            }
            catch (IllegalArgumentException exception)
            {
                errors.put(row.studentPersonId(), RowError.status(
                        Messages.get("results.entry.invalidStatus")));
                continue;
            }

            BigDecimal score = null;
            if (!rawScore.isEmpty())
            {
                try
                {
                    score = new BigDecimal(rawScore);
                }
                catch (NumberFormatException exception)
                {
                    errors.put(row.studentPersonId(), RowError.score(
                            Messages.get("results.entry.scoreNumber")));
                    continue;
                }

                if (score.compareTo(BigDecimal.ZERO) < 0)
                {
                    errors.put(row.studentPersonId(), RowError.score(
                            Messages.get("results.entry.scoreNegative")));
                    continue;
                }
                if (score.scale() > 2)
                {
                    errors.put(row.studentPersonId(), RowError.score(
                            Messages.get("results.entry.scoreDecimals")));
                    continue;
                }
            }

            if (status == ResultStatus.SCORED)
            {
                if (score == null)
                {
                    errors.put(row.studentPersonId(), RowError.score(
                            Messages.get("results.entry.scoreRequired")));
                    continue;
                }
                if (score.compareTo(maximumScore) > 0)
                {
                    errors.put(row.studentPersonId(), RowError.score(
                            Messages.get("results.entry.scoreTooHigh", plain(maximumScore))));
                    continue;
                }
            }
            else if (score != null)
            {
                errors.put(row.studentPersonId(), RowError.score(
                        Messages.get("results.entry.scoreClear")));
                continue;
            }

            try
            {
                Optional<Result> existing = results.findByAssessmentAndStudent(assessmentId,
                        row.studentPersonId());

                if (existing.isPresent() && sameResult(existing.get(), status, score))
                {
                    unchanged.add(row.studentPersonId());
                    continue;
                }

                if (existing.isPresent())
                {
                    results.correctResult(existing.get().id(),
                            new CorrectResultCommand(score, status, enteredBy));
                }
                else
                {
                    results.recordResult(new RecordResultCommand(assessmentId,
                            examSessionId, row.studentPersonId(), score, status, enteredBy));
                }
                saved.add(row.studentPersonId());
            }
            catch (RuntimeException failure)
            {
                errors.put(row.studentPersonId(), RowError.general(failureMessage(failure)));
            }
        }

        return new Outcome(skipped, saved, unchanged, errors);
    }

    private static boolean sameResult(Result existing, ResultStatus status, BigDecimal score)
    {
        return existing.status() == status && sameScore(existing.score(), score);
    }

    private static boolean sameScore(BigDecimal left, BigDecimal right)
    {
        if (left == null || right == null)
        {
            return left == right;
        }
        return left.compareTo(right) == 0;
    }

    private static String failureMessage(RuntimeException failure)
    {
        if (failure instanceof IneligibleCandidateException)
        {
            return Messages.get("results.entry.ineligible");
        }
        if (failure instanceof DuplicateResultException)
        {
            return Messages.get("results.entry.duplicate");
        }
        if (failure instanceof ResultNotFoundException)
        {
            return Messages.get("results.entry.resultMissing");
        }
        if (failure instanceof AssessmentNotFoundException)
        {
            return Messages.get("results.entry.assessmentMissing");
        }

        String message = failure.getMessage();
        return sentence(message == null || message.isBlank()
                ? Messages.get("results.entry.couldNotSave") : message);
    }

    private static String sentence(String message)
    {
        String text = message.trim();
        if (text.isEmpty())
        {
            return Messages.get("results.entry.couldNotSave");
        }

        String first = text.substring(0, 1).toUpperCase();
        String result = first + text.substring(1);
        char last = result.charAt(result.length() - 1);
        return last == '.' || last == '!' || last == '?' ? result : result + ".";
    }

    private static String plain(BigDecimal value)
    {
        return value.stripTrailingZeros().toPlainString();
    }

    private static String trim(String value)
    {
        return value == null ? "" : value.trim();
    }
}
