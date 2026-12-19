package com.dess.assessment.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.dess.academic.domain.RetakeRule;
import com.dess.assessment.domain.ResultStatus;

/**
 * @brief Calculation rules of the program average (ASM-1, DEC-2).
 *
 * <ul>
 *   <li>Average = sum(grade x credits) / sum(credits), over the assessments of the program
 *       that count for the student.</li>
 *   <li>Each grade is brought to a scale of 20 first, so an assessment marked on 10 and one
 *       marked on 20 weigh the same for the same credits.</li>
 *   <li>ABSENT and EXCUSED count as 0; their credits stay in the divisor.</li>
 *   <li>A normal assessment and its retakes form one line. How they count is the
 *       program's {@link RetakeRule}, chosen by the professor per program among three shown
 *       options: the better grade, the retake replaces, or the average of both.</li>
 *   <li>While one line has no grade at all, there is no average: the result is INCOMPLETE,
 *       never a zero.</li>
 *   <li>No business rounding and no pass mark. Divisions keep 10 decimal places so the
 *       stored value is exact for any display.</li>
 * </ul>
 */
public final class ProgramAverageRules
{
    /** Scale every grade is brought to. */
    public static final BigDecimal SCALE = new BigDecimal("20");

    private static final int DECIMALS = 10;

    private ProgramAverageRules()
    {
    }

    /**
     * @brief One entered result of a normal assessment or of one of its retakes.
     *
     * @param retake  true for a retake
     * @param status  status of the result
     * @param score   score for a SCORED result, otherwise null
     * @param maximum maximum score of the assessment
     */
    public record Attempt(boolean retake, ResultStatus status, BigDecimal score,
                          BigDecimal maximum)
    {
        public Attempt
        {
            Objects.requireNonNull(status, "status");
            Objects.requireNonNull(maximum, "maximum");
            if (maximum.signum() <= 0)
            {
                throw new IllegalArgumentException("maximum must be positive");
            }
            if (status == ResultStatus.SCORED && score == null)
            {
                throw new IllegalArgumentException("a scored attempt needs a score");
            }
        }
    }

    /**
     * @param attempt an entered result
     * @return its grade on 20; ABSENT and EXCUSED give 0
     */
    public static BigDecimal gradeOn20(Attempt attempt)
    {
        if (attempt.status() != ResultStatus.SCORED)
        {
            return BigDecimal.ZERO;
        }
        if (attempt.maximum().compareTo(SCALE) == 0)
        {
            return attempt.score();
        }
        return attempt.score().multiply(SCALE)
                .divide(attempt.maximum(), DECIMALS, RoundingMode.HALF_EVEN);
    }

    /**
     * @brief Folds a normal assessment and its retakes into one counted line.
     * @param assessmentId the normal assessment
     * @param title        its title
     * @param courseId     its course
     * @param credits      credits of the course in the program version
     * @param attempts     entered results of the student; empty when none is entered yet
     * @return the line with the better grade, or a missing grade when nothing is entered
     */
    public static ProgramAverageLine line(UUID assessmentId, String title, UUID courseId,
                                          int credits, List<Attempt> attempts)
    {
        return line(assessmentId, title, courseId, credits, attempts, RetakeRule.BEST);
    }

    /**
     * @brief Folds a normal assessment and its retakes into one counted line, by the program rule.
     * @param assessmentId the normal assessment
     * @param title        its title
     * @param courseId     its course
     * @param credits      credits of the course in the program version
     * @param attempts     entered results of the student; empty when none is entered yet
     * @param rule         how the normal grade and the retakes count together
     * @return the counted line, or a missing grade when nothing is entered
     */
    public static ProgramAverageLine line(UUID assessmentId, String title, UUID courseId,
                                          int credits, List<Attempt> attempts, RetakeRule rule)
    {
        Objects.requireNonNull(rule, "rule");
        if (attempts.isEmpty())
        {
            return new ProgramAverageLine(assessmentId, title, courseId, credits, null, false);
        }
        return switch (rule)
        {
            case BEST -> bestLine(assessmentId, title, courseId, credits, attempts);
            case REPLACE -> replaceLine(assessmentId, title, courseId, credits, attempts);
            case AVERAGE -> averageLine(assessmentId, title, courseId, credits, attempts);
        };
    }

    private static ProgramAverageLine bestLine(UUID assessmentId, String title, UUID courseId,
                                               int credits, List<Attempt> attempts)
    {
        BigDecimal best = null;
        boolean fromRetake = false;
        for (Attempt attempt : attempts)
        {
            BigDecimal grade = gradeOn20(attempt);
            boolean better = best == null || grade.compareTo(best) > 0;
            boolean tieWithNormal = best != null && grade.compareTo(best) == 0
                    && !attempt.retake();
            if (better || tieWithNormal)
            {
                best = grade;
                fromRetake = attempt.retake();
            }
        }
        return new ProgramAverageLine(assessmentId, title, courseId, credits, best, fromRetake);
    }

    private static ProgramAverageLine replaceLine(UUID assessmentId, String title, UUID courseId,
                                                  int credits, List<Attempt> attempts)
    {
        Attempt chosen = null;
        for (Attempt attempt : attempts)
        {
            if (attempt.retake())
            {
                chosen = attempt;
            }
        }
        if (chosen == null)
        {
            chosen = attempts.get(0);
        }
        return new ProgramAverageLine(assessmentId, title, courseId, credits,
                gradeOn20(chosen), chosen.retake());
    }

    private static ProgramAverageLine averageLine(UUID assessmentId, String title, UUID courseId,
                                                  int credits, List<Attempt> attempts)
    {
        BigDecimal sum = BigDecimal.ZERO;
        boolean anyRetake = false;
        for (Attempt attempt : attempts)
        {
            sum = sum.add(gradeOn20(attempt));
            anyRetake |= attempt.retake();
        }
        BigDecimal average = sum.divide(BigDecimal.valueOf(attempts.size()), DECIMALS,
                RoundingMode.HALF_EVEN);
        return new ProgramAverageLine(assessmentId, title, courseId, credits, average, anyRetake);
    }

    /**
     * @param studentPersonId the student
     * @param lines           the counted lines
     * @return the average, or INCOMPLETE / NO_ASSESSMENT without an average
     */
    public static ProgramAverage average(long studentPersonId, List<ProgramAverageLine> lines)
    {
        if (lines.isEmpty())
        {
            return new ProgramAverage(studentPersonId, ProgramAverageStatus.NO_ASSESSMENT, null,
                    lines);
        }
        if (lines.stream().anyMatch(ProgramAverageLine::missing))
        {
            return new ProgramAverage(studentPersonId, ProgramAverageStatus.INCOMPLETE, null,
                    lines);
        }
        BigDecimal weighted = BigDecimal.ZERO;
        int credits = 0;
        for (ProgramAverageLine line : lines)
        {
            weighted = weighted.add(line.gradeOn20().multiply(BigDecimal.valueOf(line.credits())));
            credits += line.credits();
        }
        BigDecimal average = weighted.divide(BigDecimal.valueOf(credits), DECIMALS,
                RoundingMode.HALF_EVEN);
        return new ProgramAverage(studentPersonId, ProgramAverageStatus.COMPLETE, average, lines);
    }
}
