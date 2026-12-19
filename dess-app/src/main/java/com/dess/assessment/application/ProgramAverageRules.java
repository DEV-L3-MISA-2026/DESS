package com.dess.assessment.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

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
 *   <li>A normal assessment and its retakes form one line. The better grade counts (decision
 *       taken for Sergio on 2026-12-19, option ii). On a tie, the normal grade is named.</li>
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
