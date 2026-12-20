package com.dess.assessment.application.spi;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.assessment.domain.ExamSessionRequest;

/** Persistence port for professor exam session requests. */
public interface ExamSessionRequestRepository
{
    ExamSessionRequest save(ExamSessionRequest request);

    Optional<ExamSessionRequest> findById(UUID id);

    List<ExamSessionRequest> findByProfessor(long professorPersonId);

    List<ExamSessionRequest> findAll();
}
