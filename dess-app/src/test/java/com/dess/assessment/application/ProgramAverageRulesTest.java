package com.dess.assessment.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.dess.assessment.application.ProgramAverageRules.Attempt;
import com.dess.academic.domain.RetakeRule;
import com.dess.assessment.domain.ResultStatus;

/**
 * ASM-1: the average rules with values computed by hand.
 */
class ProgramAverageRulesTest
{
    private static final BigDecimal ON_20 = new BigDecimal("20");
    private static final BigDecimal ON_10 = new BigDecimal("10");

    @Test
    void creditWeightedAverageCountsAnAbsentAsZero()
    {
        // (15 x 4 + 0 x 2 + 16 x 6) / 12 = 156 / 12 = 13
        ProgramAverage average = ProgramAverageRules.average(7L, List.of(
                line(4, normal(ResultStatus.SCORED, "15", ON_20)),
                line(2, normal(ResultStatus.ABSENT, null, ON_20)),
                line(6, normal(ResultStatus.SCORED, "8", ON_10))));

        assertEquals(ProgramAverageStatus.COMPLETE, average.status());
        assertEquals(0, new BigDecimal("13").compareTo(average.average()));
        assertEquals(12, average.countedCredits(), "the absent keeps its credits");
    }

    @Test
    void anExcusedResultAlsoCountsAsZero()
    {
        // (12 x 1 + 0 x 1) / 2 = 6
        ProgramAverage average = ProgramAverageRules.average(7L, List.of(
                line(1, normal(ResultStatus.SCORED, "12", ON_20)),
                line(1, normal(ResultStatus.EXCUSED, null, ON_20))));

        assertEquals(0, new BigDecimal("6").compareTo(average.average()));
    }

    @Test
    void aGradeOnTenIsBroughtToTwenty()
    {
        assertEquals(0, new BigDecimal("15").compareTo(
                ProgramAverageRules.gradeOn20(normal(ResultStatus.SCORED, "7.5", ON_10))));
    }

    @Test
    void theAverageIsNotRoundedToTwoDecimals()
    {
        // (10 x 1 + 11 x 2) / 3 = 10.666...
        ProgramAverage average = ProgramAverageRules.average(7L, List.of(
                line(1, normal(ResultStatus.SCORED, "10", ON_20)),
                line(2, normal(ResultStatus.SCORED, "11", ON_20))));

        assertEquals(new BigDecimal("10.6666666667"), average.average());
    }

    @Test
    void aBetterRetakeReplacesTheNormalGrade()
    {
        ProgramAverageLine line = line(3, normal(ResultStatus.SCORED, "6", ON_20),
                retake(ResultStatus.SCORED, "14"));

        assertEquals(0, new BigDecimal("14").compareTo(line.gradeOn20()));
        assertTrue(line.fromRetake());
    }

    @Test
    void aWorseRetakeNeverLowersTheNormalGrade()
    {
        ProgramAverageLine line = line(3, normal(ResultStatus.SCORED, "12", ON_20),
                retake(ResultStatus.SCORED, "9"));

        assertEquals(0, new BigDecimal("12").compareTo(line.gradeOn20()));
        assertFalse(line.fromRetake());
    }

    @Test
    void anAbsentRetakeNeverLowersTheNormalGrade()
    {
        ProgramAverageLine line = line(3, normal(ResultStatus.SCORED, "11", ON_20),
                retake(ResultStatus.ABSENT, null));

        assertEquals(0, new BigDecimal("11").compareTo(line.gradeOn20()));
        assertFalse(line.fromRetake());
    }

    @Test
    void aTieNamesTheNormalGrade()
    {
        ProgramAverageLine line = line(3, retake(ResultStatus.SCORED, "10"),
                normal(ResultStatus.SCORED, "10", ON_20));

        assertFalse(line.fromRetake());
    }

    @Test
    void replaceRuleUsesTheRetakeGradeEvenWhenItIsWorse()
    {
        ProgramAverageLine line = ProgramAverageRules.line(UUID.randomUUID(), "Exam",
                UUID.randomUUID(), 3, List.of(
                        normal(ResultStatus.SCORED, "12", ON_20),
                        retake(ResultStatus.SCORED, "9")),
                RetakeRule.REPLACE);

        assertEquals(0, new BigDecimal("9").compareTo(line.gradeOn20()));
        assertTrue(line.fromRetake());
    }

    @Test
    void replaceRuleKeepsTheNormalGradeWhenThereIsNoRetake()
    {
        ProgramAverageLine line = ProgramAverageRules.line(UUID.randomUUID(), "Exam",
                UUID.randomUUID(), 3, List.of(normal(ResultStatus.SCORED, "12", ON_20)),
                RetakeRule.REPLACE);

        assertEquals(0, new BigDecimal("12").compareTo(line.gradeOn20()));
        assertFalse(line.fromRetake());
    }

    @Test
    void averageRuleAveragesTheNormalGradeAndTheRetakes()
    {
        ProgramAverageLine line = ProgramAverageRules.line(UUID.randomUUID(), "Exam",
                UUID.randomUUID(), 3, List.of(
                        normal(ResultStatus.SCORED, "10", ON_20),
                        retake(ResultStatus.SCORED, "16")),
                RetakeRule.AVERAGE);

        assertEquals(0, new BigDecimal("13").compareTo(line.gradeOn20()));
        assertTrue(line.fromRetake());
    }

    @Test
    void averageRuleCountsAnAbsentRetakeAsZero()
    {
        ProgramAverageLine line = ProgramAverageRules.line(UUID.randomUUID(), "Exam",
                UUID.randomUUID(), 3, List.of(
                        normal(ResultStatus.SCORED, "12", ON_20),
                        retake(ResultStatus.ABSENT, null)),
                RetakeRule.AVERAGE);

        assertEquals(0, new BigDecimal("6").compareTo(line.gradeOn20()));
    }

    @Test
    void aRetakeAloneCountsWhenTheNormalGradeIsMissing()
    {
        ProgramAverageLine line = line(3, retake(ResultStatus.SCORED, "9"));

        assertEquals(0, new BigDecimal("9").compareTo(line.gradeOn20()));
        assertTrue(line.fromRetake());
    }

    @Test
    void oneMissingGradeMakesTheAverageIncompleteNotZero()
    {
        ProgramAverage average = ProgramAverageRules.average(7L, List.of(
                line(4, normal(ResultStatus.SCORED, "15", ON_20)),
                line(2)));

        assertEquals(ProgramAverageStatus.INCOMPLETE, average.status());
        assertNull(average.average());
        assertEquals(1, average.missingCount());
    }

    @Test
    void noCountedAssessmentGivesNoAverage()
    {
        ProgramAverage average = ProgramAverageRules.average(7L, List.of());

        assertEquals(ProgramAverageStatus.NO_ASSESSMENT, average.status());
        assertNull(average.average());
    }

    @Test
    void aScoredAttemptWithoutAScoreIsRefused()
    {
        assertThrows(IllegalArgumentException.class,
                () -> new Attempt(false, ResultStatus.SCORED, null, ON_20));
    }

    @Test
    void aLineWithoutCreditsIsRefused()
    {
        assertThrows(IllegalArgumentException.class,
                () -> ProgramAverageRules.line(UUID.randomUUID(), "Exam", UUID.randomUUID(), 0,
                        List.of()));
    }

    private static ProgramAverageLine line(int credits, Attempt... attempts)
    {
        return ProgramAverageRules.line(UUID.randomUUID(), "Exam", UUID.randomUUID(), credits,
                List.of(attempts));
    }

    private static Attempt normal(ResultStatus status, String score, BigDecimal maximum)
    {
        return new Attempt(false, status, score == null ? null : new BigDecimal(score), maximum);
    }

    private static Attempt retake(ResultStatus status, String score)
    {
        return new Attempt(true, status, score == null ? null : new BigDecimal(score), ON_20);
    }
}
