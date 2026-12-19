package com.dess.assessment.application.impl;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.ProgramService;
import com.dess.assessment.application.RetakeRule;
import com.dess.academic.application.ProgramEnrollmentService;
import com.dess.academic.application.ProgramVersionCurriculumService;
import com.dess.academic.application.ProgramVersionModuleView;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.ProgramAverage;
import com.dess.assessment.application.ProgramAverageLine;
import com.dess.assessment.application.ProgramAverageRules;
import com.dess.assessment.application.ProgramAverageRules.Attempt;
import com.dess.assessment.application.ProgramAverageService;
import com.dess.assessment.application.ResultService;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.Result;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

/**
 * @brief Gathers the curriculum, assessments and results, then applies
 *        {@link ProgramAverageRules}.
 *
 * <p>Read-only. The program data come from the academic module through its application
 * interfaces only.</p>
 */
@ApplicationScoped
@Transactional
public class ProgramAverageServiceImpl implements ProgramAverageService
{
    /** Academic enrollment status that leaves a student out of the averages. */
    private static final String WITHDRAWN = "WITHDRAWN";

    private ProgramVersionCurriculumService curriculum;
    private ProgramEnrollmentService enrollments;
    private GroupEnrollmentService groupEnrollments;
    private AssessmentService assessments;
    private ResultService results;
    private ProgramService programs;

    /** Required by CDI for the proxy. */
    protected ProgramAverageServiceImpl()
    {
    }

    /**
     * @param curriculum       modules and credits of a program version
     * @param enrollments      students enrolled in a program version
     * @param groupEnrollments groups of a student, for assessments limited to one group
     * @param assessments      assessments of a course
     * @param results          entered results
     * @param programs         programs, for the retake rule chosen per program
     */
    @Inject
    public ProgramAverageServiceImpl(ProgramVersionCurriculumService curriculum,
                                     ProgramEnrollmentService enrollments,
                                     GroupEnrollmentService groupEnrollments,
                                     AssessmentService assessments, ResultService results,
                                     ProgramService programs)
    {
        this.curriculum = curriculum;
        this.enrollments = enrollments;
        this.groupEnrollments = groupEnrollments;
        this.assessments = assessments;
        this.results = results;
        this.programs = programs;
    }

    @Override
    public List<ProgramAverage> forProgramVersion(long programVersionId)
    {
        Program program = program(programVersionId);
        Set<Long> students = new LinkedHashSet<>();
        for (var enrollment : enrollments.listByProgramVersion(programVersionId))
        {
            if (!WITHDRAWN.equals(enrollment.status().name()))
            {
                students.add(enrollment.studentId());
            }
        }
        List<ProgramAverage> averages = new ArrayList<>();
        for (long student : students)
        {
            averages.add(program.averageOf(student));
        }
        return averages;
    }

    @Override
    public ProgramAverage forStudent(long programVersionId, long studentPersonId)
    {
        return program(programVersionId).averageOf(studentPersonId);
    }

    /** Loads the counted assessments and their results once per program version. */
    private Program program(long programVersionId)
    {
        List<Counted> counted = new ArrayList<>();
        for (ProgramVersionModuleView module : curriculum.listModules(programVersionId))
        {
            List<Assessment> ofCourse = assessments.listByCourse(module.courseId());
            Map<UUID, List<Assessment>> retakes = ofCourse.stream()
                    .filter(a -> a.isRetake() && a.active())
                    .collect(Collectors.groupingBy(Assessment::retakeOf));
            ofCourse.stream()
                    .filter(a -> !a.isRetake() && a.active())
                    .sorted(Comparator.comparing(Assessment::title))
                    .forEach(normal -> counted.add(new Counted(normal, module.credits(),
                            retakes.getOrDefault(normal.id(), List.of()))));
        }
        Map<UUID, Map<Long, Result>> resultsByAssessment = new HashMap<>();
        for (Counted line : counted)
        {
            line.attempts().forEach(a -> resultsByAssessment.put(a.id(),
                    results.listByAssessment(a.id()).stream().collect(
                            Collectors.toMap(Result::studentPersonId, r -> r, (x, y) -> x))));
        }
        return new Program(counted, resultsByAssessment, retakeRuleOf(programVersionId));
    }

    private static RetakeRule parseRule(String code)
    {
        try
        {
            return code == null ? RetakeRule.BEST : RetakeRule.valueOf(code.trim().toUpperCase(java.util.Locale.ROOT));
        }
        catch (IllegalArgumentException ignored)
        {
            return RetakeRule.BEST;
        }
    }

    /** The retake rule chosen by the professor for the program of this version. */
    private RetakeRule retakeRuleOf(long programVersionId)
    {
        return programs.findVersion(programVersionId)
                .flatMap(version -> programs.listAll().stream()
                        .filter(program -> program.id() != null
                                && program.id().equals(version.programId()))
                        .findFirst())
                .map(program -> parseRule(program.retakeRuleCode()))
                .orElse(RetakeRule.BEST);
    }

    /** A normal assessment, its credits and its retakes. */
    private record Counted(Assessment normal, int credits, List<Assessment> retakes)
    {
        List<Assessment> attempts()
        {
            List<Assessment> all = new ArrayList<>();
            all.add(normal);
            all.addAll(retakes);
            return all;
        }
    }

    private final class Program
    {
        private final List<Counted> counted;
        private final Map<UUID, Map<Long, Result>> resultsByAssessment;
        private final RetakeRule retakeRule;

        Program(List<Counted> counted, Map<UUID, Map<Long, Result>> resultsByAssessment,
                RetakeRule retakeRule)
        {
            this.counted = counted;
            this.resultsByAssessment = resultsByAssessment;
            this.retakeRule = retakeRule;
        }

        ProgramAverage averageOf(long student)
        {
            Set<UUID> groups = groupEnrollments.listByStudent(student).stream()
                    .map(enrollment -> enrollment.groupId())
                    .collect(Collectors.toSet());
            List<ProgramAverageLine> lines = new ArrayList<>();
            for (Counted line : counted)
            {
                UUID group = line.normal().studentGroupId();
                if (group != null && !groups.contains(group))
                {
                    continue;
                }
                List<Attempt> attempts = new ArrayList<>();
                for (Assessment assessment : line.attempts())
                {
                    Result result = resultsByAssessment.getOrDefault(assessment.id(), Map.of())
                            .get(student);
                    if (result != null)
                    {
                        attempts.add(new Attempt(assessment.isRetake(), result.status(),
                                result.score(), assessment.maximumScore()));
                    }
                }
                lines.add(ProgramAverageRules.line(line.normal().id(), line.normal().title(),
                        line.normal().courseId(), line.credits(), attempts, retakeRule));
            }
            return ProgramAverageRules.average(student, lines);
        }
    }
}
