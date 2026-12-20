package com.dess.assessment.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.assessment.application.spi.ExamSessionRequestRepository;
import com.dess.assessment.domain.ExamSessionRequest;
import com.dess.assessment.infrastructure.persistence.entity.ExamSessionRequestEntity;
import jakarta.persistence.EntityManager;

/** JPA adapter of the exam session request repository port. */
public class JpaExamSessionRequestRepository implements ExamSessionRequestRepository
{
    private final EntityManager entityManager;

    public JpaExamSessionRequestRepository(EntityManager entityManager)
    {
        this.entityManager = entityManager;
    }

    @Override
    public ExamSessionRequest save(ExamSessionRequest request)
    {
        ExamSessionRequestEntity entity = entityManager.find(
                ExamSessionRequestEntity.class, request.id());
        if (entity == null)
        {
            entity = new ExamSessionRequestEntity(request.id(), request.professorPersonId(),
                    request.courseOfferingId(), request.assessmentId(), request.roomId(),
                    request.startsAt(), request.endsAt(), request.candidatePersonIds(),
                    request.invigilatorPersonIds(), request.status(), request.createdAt(),
                    request.decidedAt(), request.decidedBy(), request.decisionReason(),
                    request.createdSessionId());
            entityManager.persist(entity);
        }
        else
        {
            entity.update(request.roomId(), request.startsAt(), request.endsAt(),
                    request.candidatePersonIds(), request.invigilatorPersonIds(),
                    request.status(), request.decidedAt(), request.decidedBy(),
                    request.decisionReason(), request.createdSessionId());
        }
        return toDomain(entity);
    }

    @Override
    public Optional<ExamSessionRequest> findById(UUID id)
    {
        return Optional.ofNullable(entityManager.find(ExamSessionRequestEntity.class, id))
                .map(this::toDomain);
    }

    @Override
    public List<ExamSessionRequest> findByProfessor(long professorPersonId)
    {
        return entityManager.createQuery(
                        "select r from ExamSessionRequestEntity r "
                                + "where r.professorPersonId = :professorId "
                                + "order by r.createdAt desc",
                        ExamSessionRequestEntity.class)
                .setParameter("professorId", professorPersonId)
                .getResultStream().map(this::toDomain).toList();
    }

    @Override
    public List<ExamSessionRequest> findAll()
    {
        return entityManager.createQuery(
                        "select r from ExamSessionRequestEntity r "
                                + "order by case when r.status = "
                                + "com.dess.assessment.domain.ExamSessionRequestStatus.PENDING "
                                + "then 0 else 1 end, r.startsAt asc, r.createdAt desc",
                        ExamSessionRequestEntity.class)
                .getResultStream().map(this::toDomain).toList();
    }

    private ExamSessionRequest toDomain(ExamSessionRequestEntity entity)
    {
        return new ExamSessionRequest(entity.getId(), entity.getProfessorPersonId(),
                entity.getCourseOfferingId(), entity.getAssessmentId(), entity.getRoomId(),
                entity.getStartsAt(), entity.getEndsAt(),
                List.copyOf(entity.getCandidatePersonIds()),
                List.copyOf(entity.getInvigilatorPersonIds()), entity.getStatus(),
                entity.getCreatedAt(), entity.getDecidedAt(), entity.getDecidedBy(),
                entity.getDecisionReason(), entity.getCreatedSessionId());
    }
}
