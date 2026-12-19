package com.dess.platform.web.view;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

import com.dess.assessment.application.ProgramAverage;
import com.dess.assessment.application.ProgramAverageLine;
import com.dess.shared.i18n.Messages;

/**
 * @brief One student of the program averages page (ASM-1).
 *
 * <p>The state is always written in words in the badge, so it never depends on colour alone.
 * The calculation lists every counted assessment, so an average can be checked by hand.</p>
 */
public final class ProgramAverageRow
{
    private final String studentName;
    private final String registrationNumber;
    private final String averageLabel;
    private final boolean hasAverage;
    private final Badge state;
    private final List<String> calculation;

    private ProgramAverageRow(String studentName, String registrationNumber, String averageLabel,
                              boolean hasAverage, Badge state, List<String> calculation)
    {
        this.studentName = Objects.requireNonNull(studentName, "studentName");
        this.registrationNumber = registrationNumber == null ? "" : registrationNumber;
        this.averageLabel = averageLabel;
        this.hasAverage = hasAverage;
        this.state = state;
        this.calculation = List.copyOf(calculation);
    }

    /**
     * @param average            the computed average
     * @param studentName        name to show
     * @param registrationNumber registration number, or empty
     * @return the row
     */
    public static ProgramAverageRow of(ProgramAverage average, String studentName,
                                       String registrationNumber)
    {
        Badge state = switch (average.status())
        {
            case COMPLETE -> Badge.of("ok", Messages.get("averages.state.complete"));
            case INCOMPLETE -> Badge.of("warn", Messages.count((int) average.missingCount(),
                    "averages.state.missing.one", "averages.state.missing.many"));
            case NO_ASSESSMENT -> Badge.of("off", Messages.get("averages.state.none"));
        };
        boolean hasAverage = average.average() != null;
        String label = hasAverage ? twoDecimals(average.average())
                : Messages.get("averages.noAverage");
        List<String> calculation = average.lines().stream()
                .map(ProgramAverageRow::describe)
                .toList();
        return new ProgramAverageRow(studentName, registrationNumber, label, hasAverage, state,
                calculation);
    }

    /** Display only: the stored average keeps all its decimals. */
    static String twoDecimals(BigDecimal value)
    {
        return value.setScale(2, RoundingMode.HALF_EVEN).toPlainString();
    }

    private static String describe(ProgramAverageLine line)
    {
        if (line.missing())
        {
            return Messages.get("averages.lineMissing", line.title(), line.credits());
        }
        String grade = line.gradeOn20().stripTrailingZeros().toPlainString();
        return Messages.get(line.fromRetake() ? "averages.lineRetake" : "averages.line",
                line.title(), grade, line.credits());
    }

    public String getStudentName()
    {
        return studentName;
    }

    public String getRegistrationNumber()
    {
        return registrationNumber;
    }

    public String getAverageLabel()
    {
        return averageLabel;
    }

    public boolean isHasAverage()
    {
        return hasAverage;
    }

    public Badge getState()
    {
        return state;
    }

    public List<String> getCalculation()
    {
        return calculation;
    }
}
