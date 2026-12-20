package com.dess.assessment.application.impl;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.dess.assessment.application.spi.AssessmentRepository;
import com.dess.assessment.application.spi.ExamSessionRepository;
import com.dess.assessment.application.spi.ResultRepository;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.Result;
import com.dess.assessment.domain.ResultStatus;

class RetakeSessionValidatorTest
{
    private static final UUID ASSESSMENT = UUID.randomUUID();
    private static final OffsetDateTime START =
            OffsetDateTime.of(2026, 12, 20, 5, 0, 0, 0, ZoneOffset.UTC);
    private static final OffsetDateTime END = START.plusHours(2);

    private RetakeSessionValidator validator(List<Result> results)
    {
        Assessment assessment = new Assessment(ASSESSMENT, UUID.randomUUID(),
                "Examen", AssessmentType.EXAM, new BigDecimal("20"), 120,
                true, START);
        ExamSession normal = ExamSession.create(ASSESSMENT, UUID.randomUUID(),
                        START, END, "admin")
                .withCandidates(List.of(1L, 2L, 3L))
                .withInvigilators(List.of(9L));
        AssessmentRepository assessments = new AssessmentRepository()
        {
            public Assessment save(Assessment value) { return value; }
            public Optional<Assessment> findById(UUID id) { return Optional.of(assessment); }
            public List<Assessment> findAll() { return List.of(assessment); }
            public List<Assessment> findByCourseId(UUID courseId) { return List.of(assessment); }
        };
        ExamSessionRepository sessions = new ExamSessionRepository()
        {
            public ExamSession save(ExamSession value) { return value; }
            public Optional<ExamSession> findById(UUID id) { return Optional.of(normal); }
            public List<ExamSession> findAll() { return List.of(normal); }
            public List<ExamSession> findByDay(LocalDate day) { return List.of(normal); }
        };
        ResultRepository resultRepository = new ResultRepository()
        {
            public Result save(Result value) { return value; }
            public Optional<Result> findById(UUID id) { return Optional.empty(); }
            public Optional<Result> findByAssessmentAndStudent(UUID id, long student)
            {
                return results.stream()
                        .filter(result -> result.studentPersonId() == student)
                        .findFirst();
            }
            public List<Result> findByAssessment(UUID id) { return results; }
            public List<Result> findByStudent(long student) { return results; }
            public boolean existsByAssessmentAndStudent(UUID id, long student)
            {
                return findByAssessmentAndStudent(id, student).isPresent();
            }
        };
        return new RetakeSessionValidator(assessments, sessions, resultRepository);
    }

    private List<Result> allResults()
    {
        return List.of(
                Result.create(ASSESSMENT, null, 1L, new BigDecimal("8"),
                        ResultStatus.SCORED, "prof"),
                Result.create(ASSESSMENT, null, 2L, null,
                        ResultStatus.ABSENT, "prof"),
                Result.create(ASSESSMENT, null, 3L, new BigDecimal("14"),
                        ResultStatus.SCORED, "prof"));
    }

    @Test
    void refusedBeforeAndDuringNormalSession()
    {
        var validator = validator(allResults());
        var before = assertThrows(IllegalArgumentException.class, () ->
                validator.validate(ASSESSMENT, List.of(1L), END.plusDays(1),
                        START.minusHours(1)));
        assertTrue(before.getMessage().contains("session normale se termine"));
        assertThrows(IllegalArgumentException.class, () ->
                validator.validate(ASSESSMENT, List.of(1L), END.plusDays(1),
                        START.plusHours(1)));
    }

    @Test
    void refusedWhenGradesMissingWithCount()
    {
        var validator = validator(allResults().subList(0, 2));
        var error = assertThrows(IllegalArgumentException.class, () ->
                validator.validate(ASSESSMENT, List.of(1L), END.plusDays(1),
                        END.plusHours(1)));
        assertTrue(error.getMessage().contains("1 note(s)"));
    }

    @Test
    void failedAndAbsentAllowedAfterNormalAndGrades()
    {
        var validator = validator(allResults());
        assertDoesNotThrow(() -> validator.validate(ASSESSMENT, List.of(1L, 2L),
                END.plusDays(1), END.plusHours(1)));
    }

    @Test
    void passedStudentRefused()
    {
        var validator = validator(allResults());
        var error = assertThrows(IllegalArgumentException.class, () ->
                validator.validate(ASSESSMENT, List.of(3L), END.plusDays(1),
                        END.plusHours(1)));
        assertTrue(error.getMessage().contains("déjà la moyenne"));
    }
}
