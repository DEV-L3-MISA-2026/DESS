package com.dess.assessment.application;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.assessment.domain.ExamSessionRequest;
import com.dess.assessment.domain.ExamSessionKind;
import com.dess.assessment.domain.PlacementMode;
import java.util.Map;

/**
 * Professor requests for a session of an existing assessment, and the
 * administrator decision that creates the real session.
 */
public interface ExamSessionRequestService
{
    ExamSessionRequest create(long professorPersonId, UUID courseOfferingId,
                              UUID assessmentId, UUID roomId,
                              OffsetDateTime startsAt, OffsetDateTime endsAt,
                              List<Long> candidatePersonIds,
                              List<Long> invigilatorPersonIds);

    Optional<ExamSessionRequest> findById(UUID id);

    List<ExamSessionRequest> findByProfessor(long professorPersonId);

    List<ExamSessionRequest> findAll();

    /** True when the request hierarchy path is inside the administrator scope. */
    boolean inScope(ExamSessionRequest request, String scopeUnitId);

    ExamSessionRequest approve(UUID requestId, UUID roomId, OffsetDateTime startsAt,
                               OffsetDateTime endsAt, List<Long> invigilatorPersonIds,
                               String decidedBy, String scopeUnitId);

    ExamSessionRequest reject(UUID requestId, String reason, String decidedBy,
                              String scopeUnitId);

    /** Create with the professor placement proposal, free or assigned. */
    default ExamSessionRequest create(long professorPersonId,
                                      UUID courseOfferingId, UUID assessmentId,
                                      UUID roomId, OffsetDateTime startsAt,
                                      OffsetDateTime endsAt,
                                      List<Long> candidatePersonIds,
                                      List<Long> invigilatorPersonIds,
                                      PlacementMode placementMode,
                                      Map<Long, Integer> proposedSeats,
                                      List<Integer> blockedSeats)
    {
        throw new UnsupportedOperationException("placement proposal unsupported");
    }

    default ExamSessionRequest create(long professorPersonId,
                                      UUID courseOfferingId, UUID assessmentId,
                                      UUID roomId, OffsetDateTime startsAt,
                                      OffsetDateTime endsAt,
                                      List<Long> candidatePersonIds,
                                      List<Long> invigilatorPersonIds,
                                      PlacementMode placementMode,
                                      Map<Long, Integer> proposedSeats,
                                      List<Integer> blockedSeats,
                                      ExamSessionKind kind)
    {
        if (kind == ExamSessionKind.RETAKE)
        {
            throw new UnsupportedOperationException("retake request unsupported");
        }
        return create(professorPersonId, courseOfferingId, assessmentId, roomId,
                startsAt, endsAt, candidatePersonIds, invigilatorPersonIds,
                placementMode, proposedSeats, blockedSeats);
    }

    /** Approve, optionally adjusting the placement proposal. */
    default ExamSessionRequest approve(UUID requestId, UUID roomId,
                                       OffsetDateTime startsAt,
                                       OffsetDateTime endsAt,
                                       List<Long> invigilatorPersonIds,
                                       String decidedBy, String scopeUnitId,
                                       PlacementMode placementMode,
                                       Map<Long, Integer> proposedSeats,
                                       List<Integer> blockedSeats)
    {
        return approve(requestId, roomId, startsAt, endsAt, invigilatorPersonIds,
                decidedBy, scopeUnitId);
    }
}
