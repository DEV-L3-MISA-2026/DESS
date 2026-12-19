package com.dess.platform.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.assessment.application.CorrectResultCommand;
import com.dess.assessment.application.impl.ResultBatchServiceImpl;
import com.dess.assessment.application.RecordResultCommand;
import com.dess.assessment.application.ResultService;
import com.dess.assessment.application.spi.NotificationSender;
import com.dess.assessment.domain.Result;
import com.dess.assessment.domain.ResultCorrection;
import com.dess.assessment.domain.ResultDelivery;
import com.dess.assessment.domain.ResultPublication;
import com.dess.assessment.domain.ResultStatus;
import com.dess.assessment.exception.InvalidResultException;
import com.dess.assessment.exception.ResultNotFoundException;
import com.dess.shared.i18n.Messages;

class ResultEntryBatchTest
{
    private static final long STUDENT = 1L;
    private static final long SECOND_STUDENT = 2L;
    private static final long THIRD_STUDENT = 3L;
    private static final UUID ASSESSMENT_ID = UUID.randomUUID();
    private static final UUID SESSION_ID = UUID.randomUUID();
    private static final BigDecimal MAXIMUM = new BigDecimal("20");

    private FakeResultService service;

    @BeforeEach
    void setUp()
    {
        service = new FakeResultService();
    }

    @Test
    void recordsANewResultWithTheSession()
    {
        ResultEntryBatch.Outcome outcome = save(row(STUDENT, "SCORED", "12.50"));

        assertEquals(Set.of(STUDENT), outcome.saved());
        assertEquals(0, outcome.errors().size());
        RecordResultCommand command = service.recorded.get(0);
        assertEquals(SESSION_ID, command.examSessionId());
        assertEquals("professor@example.com", command.enteredBy());
        assertEquals(new BigDecimal("12.50"),
                service.findByAssessmentAndStudent(ASSESSMENT_ID, STUDENT)
                        .orElseThrow().score());
    }

    @Test
    void skipsARowThatWasNotEntered()
    {
        ResultEntryBatch.Outcome outcome = save(row(STUDENT, "", ""));

        assertEquals(1, outcome.skipped());
        assertEquals(0, outcome.saved().size());
        assertTrue(service.recorded.isEmpty());
    }

    @Test
    void rejectsAStatusWithoutAScore()
    {
        ResultEntryBatch.Outcome outcome = save(row(STUDENT, "SCORED", ""));

        assertEquals(1, outcome.errors().size());
        assertEquals("Enter a score for a scored result.",
                outcome.errors().get(STUDENT).scoreMessage());
        assertTrue(service.recorded.isEmpty());
    }

    @Test
    void rejectsAScoreForAnAbsentResult()
    {
        ResultEntryBatch.Outcome outcome = save(row(STUDENT, "ABSENT", "10"));

        assertEquals("Clear the score for an absent or excused result.",
                outcome.errors().get(STUDENT).scoreMessage());
        assertTrue(service.recorded.isEmpty());
    }

    @Test
    void rejectsAnUnknownStatus()
    {
        ResultEntryBatch.Outcome outcome = save(row(STUDENT, "PASSED", "10"));

        assertEquals("Choose a valid status.", outcome.errors().get(STUDENT).statusMessage());
        assertTrue(service.recorded.isEmpty());
    }

    @Test
    void rejectsAScoreAboveTheMaximum()
    {
        ResultEntryBatch.Outcome outcome = save(row(STUDENT, "SCORED", "20.01"));

        assertEquals("The score must be at most 20.",
                outcome.errors().get(STUDENT).scoreMessage());
        assertTrue(service.recorded.isEmpty());
    }

    @Test
    void rejectsAScoreWithMoreThanTwoDecimalPlaces()
    {
        ResultEntryBatch.Outcome outcome = save(row(STUDENT, "SCORED", "10.123"));

        assertEquals("Use at most two decimal places.",
                outcome.errors().get(STUDENT).scoreMessage());
        assertTrue(service.recorded.isEmpty());
    }

    @Test
    void correctsAnExistingResultAndKeepsTheEntryAuditFields()
    {
        Result existing = service.seed(Result.create(ASSESSMENT_ID, SESSION_ID, STUDENT,
                new BigDecimal("10"), ResultStatus.SCORED, "first@example.com"));

        ResultEntryBatch.Outcome outcome = save(row(STUDENT, "SCORED", "14"));

        assertEquals(Set.of(STUDENT), outcome.saved());
        assertEquals(1, service.corrected.size());
        Result corrected = service.findByAssessmentAndStudent(ASSESSMENT_ID, STUDENT)
                .orElseThrow();
        assertEquals(new BigDecimal("14"), corrected.score());
        assertEquals("first@example.com", corrected.enteredBy());
        assertEquals(existing.enteredAt(), corrected.enteredAt());
    }

    @Test
    void leavesAnUnchangedResultAlone()
    {
        service.seed(Result.create(ASSESSMENT_ID, SESSION_ID, STUDENT,
                new BigDecimal("10.00"), ResultStatus.SCORED, "professor@example.com"));

        ResultEntryBatch.Outcome outcome = save(row(STUDENT, "SCORED", "10"));

        assertEquals(Set.of(STUDENT), outcome.unchanged());
        assertEquals(0, outcome.saved().size());
        assertTrue(service.corrected.isEmpty());
    }

    @Test
    void savesNothingWhileOneRowIsWrong()
    {
        ResultEntryBatch.Outcome outcome = save(
                row(STUDENT, "SCORED", "12"),
                row(SECOND_STUDENT, "SCORED", "25"),
                row(THIRD_STUDENT, "ABSENT", ""));

        assertTrue(outcome.saved().isEmpty());
        assertEquals(Set.of(SECOND_STUDENT), outcome.errors().keySet());
        assertTrue(service.recorded.isEmpty(), "a row was saved before the whole form was valid");
    }

    @Test
    void reportsTheRowTheServerRefusedAndShowsNothingAsSaved()
    {
        service.failFor(SECOND_STUDENT);

        ResultEntryBatch.Outcome outcome = save(
                row(STUDENT, "SCORED", "12"),
                row(SECOND_STUDENT, "SCORED", "13"),
                row(THIRD_STUDENT, "ABSENT", ""));

        // The transaction of ResultBatchServiceImpl rolls the first row back in the
        // application; this fake has no transaction, so only the outcome is checked here.
        assertTrue(outcome.saved().isEmpty());
        assertEquals(1, outcome.errors().size());
        assertEquals(Messages.get("error.invalidResult"),
                outcome.errors().get(SECOND_STUDENT).message());
        assertFalse(service.findByAssessmentAndStudent(ASSESSMENT_ID, THIRD_STUDENT).isPresent());
    }

    @Test
    void acceptsADecimalComma()
    {
        ResultEntryBatch.Outcome outcome = save(row(STUDENT, "SCORED", "12,5"));

        assertEquals(Set.of(STUDENT), outcome.saved());
        assertEquals(0, new BigDecimal("12.5").compareTo(
                service.findByAssessmentAndStudent(ASSESSMENT_ID, STUDENT).orElseThrow().score()));
    }

    @Test
    void rejectsAScoreWithoutAStatus()
    {
        ResultEntryBatch.Outcome outcome = save(row(STUDENT, "", "10"));

        assertEquals("Choose a status before entering a score.",
                outcome.errors().get(STUDENT).statusMessage());
        assertTrue(service.recorded.isEmpty());
    }

    private ResultEntryBatch.Outcome save(ResultEntryBatch.SubmittedRow row,
                                          ResultEntryBatch.SubmittedRow... more)
    {
        List<ResultEntryBatch.SubmittedRow> rows = new ArrayList<>();
        rows.add(row);
        rows.addAll(List.of(more));
        return ResultEntryBatch.save(new ResultBatchServiceImpl(service), ASSESSMENT_ID,
                SESSION_ID, MAXIMUM, rows,
                "professor@example.com");
    }

    private static ResultEntryBatch.SubmittedRow row(long studentPersonId, String status,
                                                     String score)
    {
        return new ResultEntryBatch.SubmittedRow(studentPersonId, status, score);
    }

    private static final class FakeResultService implements ResultService
    {
        private final Map<Long, Result> results = new HashMap<>();
        private final Set<Long> failing = new HashSet<>();
        private final List<RecordResultCommand> recorded = new ArrayList<>();
        private final List<CorrectResultCommand> corrected = new ArrayList<>();

        Result seed(Result result)
        {
            results.put(result.studentPersonId(), result);
            return result;
        }

        void failFor(long studentPersonId)
        {
            failing.add(studentPersonId);
        }

        @Override
        public Result recordResult(RecordResultCommand command)
        {
            if (failing.contains(command.studentPersonId()))
            {
                throw new InvalidResultException("database said no");
            }
            Result result = Result.create(command.assessmentId(), command.examSessionId(),
                    command.studentPersonId(), command.score(), command.status(),
                    command.enteredBy());
            recorded.add(command);
            results.put(result.studentPersonId(), result);
            return result;
        }

        @Override
        public Result correctResult(UUID resultId, CorrectResultCommand command)
        {
            Result existing = findById(resultId)
                    .orElseThrow(() -> new ResultNotFoundException("result not found"));
            if (failing.contains(existing.studentPersonId()))
            {
                throw new InvalidResultException("database said no");
            }
            Result correctedResult = existing.corrected(command.score(), command.status());
            corrected.add(command);
            results.put(existing.studentPersonId(), correctedResult);
            return correctedResult;
        }

        @Override
        public Optional<Result> findById(UUID id)
        {
            return results.values().stream().filter(result -> result.id().equals(id)).findFirst();
        }

        @Override
        public Optional<Result> findByAssessmentAndStudent(UUID assessmentId,
                                                           long studentPersonId)
        {
            return Optional.ofNullable(results.get(studentPersonId))
                    .filter(result -> result.assessmentId().equals(assessmentId));
        }

        @Override
        public List<Result> listByAssessment(UUID assessmentId)
        {
            return results.values().stream()
                    .filter(result -> result.assessmentId().equals(assessmentId))
                    .toList();
        }

        @Override
        public List<Result> listByStudent(long studentPersonId)
        {
            return results.values().stream()
                    .filter(result -> result.studentPersonId() == studentPersonId)
                    .toList();
        }

        @Override
        public List<ResultCorrection> correctionsFor(UUID resultId)
        {
            return List.of();
        }

        @Override
        public ResultDetail detail(UUID id)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public ResultPublication publishResults(UUID assessmentId, String publishedBy)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public Optional<ResultPublication> publicationFor(UUID assessmentId)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public List<ResultDelivery> deliveriesFor(UUID assessmentId)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public List<ResultDelivery> notifyCandidates(UUID assessmentId, NotificationSender sender)
        {
            throw new UnsupportedOperationException("not used by this test");
        }
    }
}
