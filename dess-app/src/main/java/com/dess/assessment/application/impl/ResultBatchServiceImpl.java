package com.dess.assessment.application.impl;

import com.dess.assessment.application.CorrectResultCommand;
import com.dess.assessment.application.RecordResultCommand;
import com.dess.assessment.application.ResultBatchOutcome;
import com.dess.assessment.application.ResultBatchService;
import com.dess.assessment.application.ResultEntry;
import com.dess.assessment.application.ResultService;
import com.dess.assessment.domain.Result;
import com.dess.assessment.exception.ResultBatchFailedException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Saves a result batch through {@link ResultService} in one transaction.
 *
 * <p>The exception thrown for a refused entry leaves the transaction, so the entries saved
 * before it are rolled back with it.</p>
 */
@ApplicationScoped
@Transactional
public class ResultBatchServiceImpl implements ResultBatchService
{
    private ResultService results;

    /** Required by CDI for the proxy. */
    protected ResultBatchServiceImpl()
    {
    }

    /**
     * @param results service that records and corrects one result
     */
    @Inject
    public ResultBatchServiceImpl(ResultService results)
    {
        this.results = results;
    }

    @Override
    public ResultBatchOutcome saveAll(UUID assessmentId, UUID examSessionId,
                                      List<ResultEntry> entries, String enteredBy)
    {
        Objects.requireNonNull(assessmentId, "assessmentId is required");
        Objects.requireNonNull(examSessionId, "examSessionId is required");
        Objects.requireNonNull(entries, "entries is required");
        Objects.requireNonNull(enteredBy, "enteredBy is required");

        Set<Long> saved = new LinkedHashSet<>();
        Set<Long> unchanged = new LinkedHashSet<>();
        for (ResultEntry entry : entries)
        {
            try
            {
                Optional<Result> existing = results.findByAssessmentAndStudent(assessmentId,
                        entry.studentPersonId());
                if (existing.isPresent() && same(existing.get(), entry))
                {
                    unchanged.add(entry.studentPersonId());
                    continue;
                }
                if (existing.isPresent())
                {
                    results.correctResult(existing.get().id(),
                            new CorrectResultCommand(entry.score(), entry.status(), enteredBy));
                }
                else
                {
                    results.recordResult(new RecordResultCommand(assessmentId, examSessionId,
                            entry.studentPersonId(), entry.score(), entry.status(), enteredBy));
                }
                saved.add(entry.studentPersonId());
            }
            catch (RuntimeException failure)
            {
                throw new ResultBatchFailedException(entry.studentPersonId(), failure);
            }
        }
        return new ResultBatchOutcome(saved, unchanged);
    }

    private static boolean same(Result existing, ResultEntry entry)
    {
        BigDecimal left = existing.score();
        BigDecimal right = entry.score();
        boolean sameScore = left == null || right == null ? left == right : left.compareTo(right) == 0;
        return existing.status() == entry.status() && sameScore;
    }
}
