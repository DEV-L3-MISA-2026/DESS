package com.dess.assessment.application.impl;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import com.dess.assessment.application.CorrectResultCommand;
import com.dess.assessment.application.EligibilityService;
import com.dess.assessment.application.RecordResultCommand;
import com.dess.assessment.application.ResultService;
import com.dess.assessment.application.spi.AssessmentRepository;
import com.dess.assessment.application.spi.NotificationSender;
import com.dess.assessment.application.spi.ResultCorrectionRepository;
import com.dess.assessment.application.spi.ResultDeliveryRepository;
import com.dess.assessment.application.spi.ResultPublicationRepository;
import com.dess.assessment.application.spi.ResultRepository;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.Result;
import com.dess.assessment.domain.ResultCorrection;
import com.dess.assessment.domain.ResultDelivery;
import com.dess.assessment.domain.ResultDeliveryStatus;
import com.dess.assessment.domain.ResultPublication;
import com.dess.assessment.domain.ResultStatus;
import com.dess.assessment.presentation.EligibilityPresentation;
import com.dess.assessment.exception.AssessmentNotFoundException;
import com.dess.assessment.exception.DuplicateResultException;
import com.dess.assessment.exception.IneligibleCandidateException;
import com.dess.assessment.exception.InvalidResultException;
import com.dess.assessment.exception.ResultNotFoundException;

/**
 * @brief Application rules of the result entry and retrieval.
 *
 * <p>A result is recorded only for an existing assessment and an
 * eligible student, and only once per assessment and student. The
 * score must fit the assessment maximum score. A correction keeps
 * the entry audit fields and only moves the update time, and it
 * appends one entry to the correction trail with the previous value,
 * the new value and who corrected it.</p>
 */
@ApplicationScoped
@Transactional
public class ResultServiceImpl implements ResultService
{
    private final ResultRepository results;
    private final AssessmentRepository assessments;
    private final EligibilityService eligibilityService;
    private final ResultCorrectionRepository corrections;
    private final ResultPublicationRepository publications;
    private final ResultDeliveryRepository deliveries;

    @Inject
    public ResultServiceImpl(ResultRepository results, AssessmentRepository assessments,
                             EligibilityService eligibilityService,
                             ResultCorrectionRepository corrections,
                             ResultPublicationRepository publications,
                             ResultDeliveryRepository deliveries)
    {
        this.results = results;
        this.assessments = assessments;
        this.eligibilityService = eligibilityService;
        this.corrections = corrections;
        this.publications = publications;
        this.deliveries = deliveries;
    }

    @Override
    public Result recordResult(RecordResultCommand command)
    {
        if (command == null)
        {
            throw new IllegalArgumentException("command is required");
        }
        Assessment assessment = assessments.findById(command.assessmentId())
                .orElseThrow(() -> new AssessmentNotFoundException(
                        "assessment not found: " + command.assessmentId()));
        EligibilityService.Eligibility eligibility =
                eligibilityService.check(command.assessmentId(), command.studentPersonId());
        if (!eligibility.eligible())
        {
            throw new IneligibleCandidateException("student " + command.studentPersonId()
                    + " is not eligible for assessment " + command.assessmentId() + ": "
                    + EligibilityPresentation.reasonMessages(eligibility,
                            command.studentPersonId()));
        }
        if (results.existsByAssessmentAndStudent(command.assessmentId(), command.studentPersonId()))
        {
            throw new DuplicateResultException("a result already exists for assessment "
                    + command.assessmentId() + " and student " + command.studentPersonId());
        }
        checkScoreAgainstMaximum(command.score(), command.status(), assessment);
        return results.save(Result.create(command.assessmentId(), command.examSessionId(),
                command.studentPersonId(), command.score(), command.status(), command.enteredBy()));
    }

    @Override
    public Result correctResult(UUID resultId, CorrectResultCommand command)
    {
        if (resultId == null)
        {
            throw new IllegalArgumentException("resultId is required");
        }
        if (command == null)
        {
            throw new IllegalArgumentException("command is required");
        }
        Result result = results.findById(resultId)
                .orElseThrow(() -> new ResultNotFoundException("result not found: " + resultId));
        Assessment assessment = assessments.findById(result.assessmentId())
                .orElseThrow(() -> new AssessmentNotFoundException(
                        "assessment not found: " + result.assessmentId()));
        checkScoreAgainstMaximum(command.score(), command.status(), assessment);
        Result corrected = result.corrected(command.score(), command.status());
        Result saved = results.save(corrected);
        corrections.save(ResultCorrection.create(result.id(), result.score(), result.status(),
                corrected.score(), corrected.status(), command.correctedBy(),
                corrected.updatedAt()));
        return saved;
    }

    @Override
    public Optional<Result> findById(UUID id)
    {
        if (id == null)
        {
            throw new IllegalArgumentException("id is required");
        }
        return results.findById(id);
    }

    @Override
    public Optional<Result> findByAssessmentAndStudent(UUID assessmentId, long studentPersonId)
    {
        if (assessmentId == null)
        {
            throw new IllegalArgumentException("assessmentId is required");
        }
        return results.findByAssessmentAndStudent(assessmentId, studentPersonId);
    }

    @Override
    public List<Result> listByAssessment(UUID assessmentId)
    {
        if (assessmentId == null)
        {
            throw new IllegalArgumentException("assessmentId is required");
        }
        return results.findByAssessment(assessmentId);
    }

    @Override
    public List<Result> listByStudent(long studentPersonId)
    {
        return results.findByStudent(studentPersonId);
    }

    @Override
    public List<ResultCorrection> correctionsFor(UUID resultId)
    {
        if (resultId == null)
        {
            throw new IllegalArgumentException("resultId is required");
        }
        return corrections.findByResultId(resultId);
    }

    @Override
    public ResultDetail detail(UUID id)
    {
        if (id == null)
        {
            throw new IllegalArgumentException("id is required");
        }
        Result result = results.findById(id)
                .orElseThrow(() -> new ResultNotFoundException("result not found: " + id));
        return new ResultDetail(result, corrections.findByResultId(id));
    }

    @Override
    public ResultPublication publishResults(UUID assessmentId, String publishedBy)
    {
        if (assessmentId == null)
        {
            throw new IllegalArgumentException("assessmentId is required");
        }
        assessments.findById(assessmentId)
                .orElseThrow(() -> new AssessmentNotFoundException(
                        "assessment not found: " + assessmentId));
        if (publications.findByAssessmentId(assessmentId).isPresent())
        {
            throw new IllegalArgumentException(
                    "results for this assessment are already published");
        }
        ResultPublication publication = publications.save(
                ResultPublication.publish(assessmentId, publishedBy));
        for (Result result : results.findByAssessment(assessmentId))
        {
            deliveries.save(ResultDelivery.pending(assessmentId, result.studentPersonId()));
        }
        return publication;
    }

    @Override
    public Optional<ResultPublication> publicationFor(UUID assessmentId)
    {
        if (assessmentId == null)
        {
            throw new IllegalArgumentException("assessmentId is required");
        }
        return publications.findByAssessmentId(assessmentId);
    }

    @Override
    public List<ResultDelivery> deliveriesFor(UUID assessmentId)
    {
        if (assessmentId == null)
        {
            throw new IllegalArgumentException("assessmentId is required");
        }
        return deliveries.findByAssessmentId(assessmentId);
    }

    @Override
    public List<ResultDelivery> notifyCandidates(UUID assessmentId, NotificationSender sender)
    {
        if (assessmentId == null)
        {
            throw new IllegalArgumentException("assessmentId is required");
        }
        if (sender == null)
        {
            throw new IllegalArgumentException("notification sender is required");
        }
        if (publications.findByAssessmentId(assessmentId).isEmpty())
        {
            throw new IllegalStateException("results for this assessment are not published yet");
        }
        List<ResultDelivery> updated = new ArrayList<>();
        for (ResultDelivery delivery : deliveries.findByAssessmentId(assessmentId))
        {
            if (delivery.status() == ResultDeliveryStatus.SENT)
            {
                updated.add(delivery);
                continue;
            }
            updated.add(deliver(delivery, sender));
        }
        return updated;
    }

    private ResultDelivery deliver(ResultDelivery delivery, NotificationSender sender)
    {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        Result result = results.findByAssessmentAndStudent(delivery.assessmentId(),
                delivery.studentPersonId()).orElse(null);
        if (result == null)
        {
            return deliveries.save(delivery.failed("result not found", now));
        }
        try
        {
            NotificationSender.DeliveryOutcome outcome = sender.send(result);
            if (outcome.delivered())
            {
                return deliveries.save(delivery.delivered(now));
            }
            return deliveries.save(delivery.failed(outcome.failureReason(), now));
        }
        catch (RuntimeException failure)
        {
            String reason = failure.getMessage() == null
                    ? failure.getClass().getSimpleName() : failure.getMessage();
            return deliveries.save(delivery.failed(reason, now));
        }
    }

    private void checkScoreAgainstMaximum(BigDecimal score, ResultStatus status,
                                          Assessment assessment)
    {
        if (status == ResultStatus.SCORED && score != null
                && score.compareTo(assessment.maximumScore()) > 0)
        {
            throw new InvalidResultException("score " + score
                    + " exceeds the assessment maximum score " + assessment.maximumScore());
        }
    }
}
