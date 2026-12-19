package com.dess.platform.web;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.dess.assessment.application.ResultBatchOutcome;
import com.dess.assessment.application.ResultBatchService;
import com.dess.assessment.application.ResultEntry;
import com.dess.assessment.application.ResultScoreRules;
import com.dess.assessment.domain.ResultStatus;
import com.dess.assessment.exception.ResultBatchFailedException;
import com.dess.assessment.exception.AssessmentNotFoundException;
import com.dess.assessment.exception.DuplicateResultException;
import com.dess.assessment.exception.IneligibleCandidateException;
import com.dess.assessment.exception.ResultNotFoundException;
import com.dess.shared.i18n.Messages;

/**
 * Saves the rows of the bulk result-entry form.
 *
 * <p>Every row is checked first with the rules shared with the sheet import
 * ({@link ResultScoreRules}). The rows are then saved together through
 * {@link ResultBatchService}, all or nothing. A row is skipped when the user
 * leaves it as "not entered", and an unchanged result is not sent again. The
 * errors come back per student, ready for the page to show beside the row.</p>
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
     * Checks every row, then saves all of them in one batch, or none.
     *
     * <p>ASM-2: nothing is saved while one row is wrong, so the page never shows part of the
     * sheet as saved. A refusal from the server while saving rolls the whole batch back and is
     * shown beside the row it concerns.</p>
     *
     * @param batch transactional batch service
     * @param assessmentId assessment of the session
     * @param examSessionId session the result belongs to
     * @param maximumScore assessment maximum score
     * @param rows submitted rows, in candidate order
     * @param enteredBy the signed-in account
     * @return the saved, unchanged and rejected rows
     */
    static Outcome save(ResultBatchService batch, UUID assessmentId, UUID examSessionId,
                        BigDecimal maximumScore, List<SubmittedRow> rows, String enteredBy)
    {
        Objects.requireNonNull(batch, "batch is required");
        Objects.requireNonNull(assessmentId, "assessmentId is required");
        Objects.requireNonNull(examSessionId, "examSessionId is required");
        Objects.requireNonNull(maximumScore, "maximumScore is required");
        Objects.requireNonNull(rows, "rows is required");
        Objects.requireNonNull(enteredBy, "enteredBy is required");

        List<ResultEntry> entries = new ArrayList<>();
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
                    score = ResultScoreRules.parse(rawScore);
                }
                catch (NumberFormatException exception)
                {
                    errors.put(row.studentPersonId(), RowError.score(
                            Messages.get("results.entry.scoreNumber")));
                    continue;
                }
            }

            String problem = ResultScoreRules.problem(status, score, maximumScore);
            if (problem != null)
            {
                errors.put(row.studentPersonId(), RowError.score(problem));
                continue;
            }
            entries.add(new ResultEntry(row.studentPersonId(), status, score));
        }

        if (!errors.isEmpty() || entries.isEmpty())
        {
            return new Outcome(skipped, Set.of(), Set.of(), errors);
        }

        try
        {
            ResultBatchOutcome outcome = batch.saveAll(assessmentId, examSessionId, entries,
                    enteredBy);
            return new Outcome(skipped, outcome.saved(), outcome.unchanged(), Map.of());
        }
        catch (ResultBatchFailedException failure)
        {
            RuntimeException cause = failure.getCause() instanceof RuntimeException runtime
                    ? runtime : failure;
            return new Outcome(skipped, Set.of(), Set.of(), Map.of(failure.getStudentPersonId(),
                    RowError.general(failureMessage(cause))));
        }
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

        return ErrorMessages.of(failure);
    }

    private static String trim(String value)
    {
        return value == null ? "" : value.trim();
    }
}
