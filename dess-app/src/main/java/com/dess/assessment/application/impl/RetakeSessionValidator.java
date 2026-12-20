package com.dess.assessment.application.impl;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;

import com.dess.assessment.application.spi.AssessmentRepository;
import com.dess.assessment.application.spi.ExamSessionRepository;
import com.dess.assessment.application.spi.ResultRepository;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.ExamSessionKind;
import com.dess.assessment.domain.Result;
import com.dess.assessment.domain.ResultStatus;

/**
 * Retake gate: same exam, normal session finished, every normal grade
 * entered, candidates only failed or absent students.
 */
@Dependent
public class RetakeSessionValidator
{
    private final AssessmentRepository assessments;
    private final ExamSessionRepository sessions;
    private final ResultRepository results;

    @Inject
    public RetakeSessionValidator(AssessmentRepository assessments,
                                  ExamSessionRepository sessions,
                                  ResultRepository results)
    {
        this.assessments = assessments;
        this.sessions = sessions;
        this.results = results;
    }

    /** Step gate, before candidates and date: normal finished, grades in. */
    public void validateGate(UUID assessmentId, OffsetDateTime now)
    {
        Assessment assessment = assessments.findById(assessmentId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "exam not found: " + assessmentId));
        if (assessment.isRetake())
        {
            throw new IllegalArgumentException(
                    "rattrapage refusé : utilisez l'examen d'origine, "
                            + "le rattrapage est une session du même examen");
        }
        List<ExamSession> normal = normalSessions(assessmentId);
        if (normal.isEmpty())
        {
            throw new IllegalArgumentException(
                    "rattrapage refusé : aucune session normale pour cet examen");
        }
        OffsetDateTime normalEnd = normal.stream().map(ExamSession::endsAt)
                .max(OffsetDateTime::compareTo).orElseThrow();
        String normalEndLabel = normalEnd.atZoneSameInstant(ZoneId.of("Indian/Antananarivo"))
                .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        if (now.isBefore(normalEnd))
        {
            throw new IllegalArgumentException(
                    "rattrapage refusé : la session normale se termine le "
                            + normalEndLabel + " (heure de Madagascar)");
        }
        Set<Long> normalCandidates = normal.stream()
                .flatMap(session -> session.candidatePersonIds().stream())
                .collect(Collectors.toSet());
        Map<Long, Result> byStudent = results.findByAssessment(assessmentId).stream()
                .collect(Collectors.toMap(Result::studentPersonId, Function.identity(),
                        (first, second) -> second));
        long missing = normalCandidates.stream()
                .filter(personId -> !byStudent.containsKey(personId)).count();
        if (missing > 0)
        {
            throw new IllegalArgumentException(
                    "rattrapage refusé : " + missing
                            + " note(s) de la session normale pas encore saisie(s)");
        }
    }

    /** Failed or absent normal candidates, the only retake candidates. */
    public List<Long> eligibleRetakeCandidates(UUID assessmentId)
    {
        Assessment assessment = assessments.findById(assessmentId).orElse(null);
        if (assessment == null)
        {
            return List.of();
        }
        Map<Long, Result> byStudent = results.findByAssessment(assessmentId).stream()
                .collect(Collectors.toMap(Result::studentPersonId, Function.identity(),
                        (first, second) -> second));
        BigDecimal pass = assessment.maximumScore().divide(BigDecimal.valueOf(2));
        return normalSessions(assessmentId).stream()
                .flatMap(session -> session.candidatePersonIds().stream())
                .distinct()
                .filter(personId -> {
                    Result result = byStudent.get(personId);
                    return result != null
                            && (result.status() == ResultStatus.ABSENT
                                    || result.status() == ResultStatus.EXCUSED
                                    || (result.score() != null
                                            && result.score().compareTo(pass) < 0));
                })
                .toList();
    }

    private List<ExamSession> normalSessions(UUID assessmentId)
    {
        return sessions.findAll().stream()
                .filter(session -> session.assessmentId().equals(assessmentId))
                .filter(session -> session.kind() == ExamSessionKind.NORMAL)
                .filter(session -> !session.isCancelled())
                .toList();
    }

    public void validate(UUID assessmentId, List<Long> candidatePersonIds,
                         OffsetDateTime retakeStartsAt, OffsetDateTime now)
    {
        Assessment assessment = assessments.findById(assessmentId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "exam not found: " + assessmentId));
        if (assessment.isRetake())
        {
            throw new IllegalArgumentException(
                    "rattrapage refusé : utilisez l'examen d'origine, "
                            + "le rattrapage est une session du même examen");
        }
        List<ExamSession> normal = sessions.findAll().stream()
                .filter(session -> session.assessmentId().equals(assessmentId))
                .filter(session -> session.kind() == ExamSessionKind.NORMAL)
                .filter(session -> !session.isCancelled())
                .toList();
        if (normal.isEmpty())
        {
            throw new IllegalArgumentException(
                    "rattrapage refusé : aucune session normale pour cet examen");
        }
        OffsetDateTime normalEnd = normal.stream().map(ExamSession::endsAt)
                .max(OffsetDateTime::compareTo).orElseThrow();
        String normalEndLabel = normalEnd.atZoneSameInstant(ZoneId.of("Indian/Antananarivo"))
                .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        if (now.isBefore(normalEnd) || !retakeStartsAt.isAfter(normalEnd))
        {
            throw new IllegalArgumentException(
                    "rattrapage refusé : la session normale se termine le "
                            + normalEndLabel + " (heure de Madagascar)");
        }
        Set<Long> normalCandidates = normal.stream()
                .flatMap(session -> session.candidatePersonIds().stream())
                .collect(Collectors.toSet());
        Map<Long, Result> byStudent = results.findByAssessment(assessmentId).stream()
                .collect(Collectors.toMap(Result::studentPersonId, Function.identity(),
                        (first, second) -> second));
        long missing = normalCandidates.stream()
                .filter(personId -> !byStudent.containsKey(personId)).count();
        if (missing > 0)
        {
            throw new IllegalArgumentException(
                    "rattrapage refusé : " + missing
                            + " note(s) de la session normale pas encore saisie(s)");
        }
        BigDecimal pass = assessment.maximumScore().divide(BigDecimal.valueOf(2));
        for (Long candidateId : candidatePersonIds)
        {
            if (!normalCandidates.contains(candidateId))
            {
                throw new IllegalArgumentException(
                        "rattrapage refusé : candidat " + candidateId
                                + " absent de la session normale");
            }
            Result result = byStudent.get(candidateId);
            boolean failed = result.status() == ResultStatus.ABSENT
                    || result.status() == ResultStatus.EXCUSED
                    || (result.score() != null && result.score().compareTo(pass) < 0);
            if (!failed)
            {
                throw new IllegalArgumentException(
                        "rattrapage refusé : candidat " + candidateId
                                + " a déjà la moyenne à la session normale");
            }
        }
    }
}
