package com.dess.platform.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.dess.assessment.domain.Result;
import com.dess.assessment.domain.ResultStatus;

class ResultPresentationTest
{
    private static final UUID ASSESSMENT_ID =
            UUID.fromString("00000000-0000-4000-8000-000000000102");

    @Test
    void scoredResultShowsTheScoreAndTheMaximum()
    {
        Result result = result(new BigDecimal("12.5"), ResultStatus.SCORED);

        assertEquals("Scored", ResultPresentation.statusLabel(ResultStatus.SCORED));
        assertEquals("ok", ResultPresentation.statusBadge(ResultStatus.SCORED).getTone());
        assertEquals("12.5 / 20", ResultPresentation.scoreLabel(result, new BigDecimal("20")));
    }

    @Test
    void absentResultCarriesNoScore()
    {
        Result result = result(null, ResultStatus.ABSENT);

        assertEquals("Absent", ResultPresentation.statusLabel(ResultStatus.ABSENT));
        assertEquals("warn", ResultPresentation.statusBadge(ResultStatus.ABSENT).getTone());
        assertEquals("No score", ResultPresentation.scoreLabel(result, new BigDecimal("20")));
        assertEquals("Absent", ResultPresentation.valueLabel(null, ResultStatus.ABSENT));
    }

    @Test
    void excusedResultCarriesNoScore()
    {
        Result result = result(null, ResultStatus.EXCUSED);

        assertEquals("Excused", ResultPresentation.statusLabel(ResultStatus.EXCUSED));
        assertEquals("info", ResultPresentation.statusBadge(ResultStatus.EXCUSED).getTone());
        assertEquals("No score", ResultPresentation.scoreLabel(result, new BigDecimal("20")));
    }

    @Test
    void aCorrectionValueKeepsTheScore()
    {
        assertEquals("Scored 10", ResultPresentation.valueLabel(
                new BigDecimal("10"), ResultStatus.SCORED));
    }

    @Test
    void aValueWithoutTrailingZerosIsShownAsEntered()
    {
        assertEquals("15", ResultPresentation.plain(new BigDecimal("15.00")));
        assertEquals("12.5", ResultPresentation.plain(new BigDecimal("12.50")));
    }

    @Test
    void aMissingStatusIsRejected()
    {
        assertThrows(NullPointerException.class,
                () -> ResultPresentation.statusLabel(null));
    }

    private static Result result(BigDecimal score, ResultStatus status)
    {
        return Result.create(ASSESSMENT_ID, null, 91001L, score, status, "professor");
    }
}
