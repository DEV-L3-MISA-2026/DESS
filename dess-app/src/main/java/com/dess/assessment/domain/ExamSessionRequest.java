package com.dess.assessment.domain;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * A professor proposal for one session of an existing assessment.
 *
 * <p>A pending request reserves nothing: no room, no invigilator and no
 * candidate place is blocked before an administrator approves it. Approval
 * creates the real exam session through the normal session rules.</p>
 */
public record ExamSessionRequest(UUID id, long professorPersonId, UUID courseOfferingId,
                                 UUID assessmentId, UUID roomId,
                                 OffsetDateTime startsAt, OffsetDateTime endsAt,
                                 List<Long> candidatePersonIds,
                                 List<Long> invigilatorPersonIds,
                                 ExamSessionRequestStatus status,
                                 OffsetDateTime createdAt, OffsetDateTime decidedAt,
                                 String decidedBy, String decisionReason,
                                 UUID createdSessionId)
{
    public ExamSessionRequest
    {
        Objects.requireNonNull(id, "id is required");
        if (professorPersonId <= 0)
        {
            throw new IllegalArgumentException("professorPersonId must be positive");
        }
        Objects.requireNonNull(courseOfferingId, "courseOfferingId is required");
        Objects.requireNonNull(assessmentId, "assessmentId is required");
        Objects.requireNonNull(roomId, "roomId is required");
        Objects.requireNonNull(startsAt, "startsAt is required");
        Objects.requireNonNull(endsAt, "endsAt is required");
        if (!startsAt.isBefore(endsAt))
        {
            throw new IllegalArgumentException("startsAt must be before endsAt");
        }
        Objects.requireNonNull(candidatePersonIds, "candidatePersonIds are required");
        Objects.requireNonNull(invigilatorPersonIds, "invigilatorPersonIds are required");
        if (candidatePersonIds.isEmpty())
        {
            throw new IllegalArgumentException(
                    "exam session requires at least one eligible candidate");
        }
        if (invigilatorPersonIds.isEmpty())
        {
            throw new IllegalArgumentException("at least one invigilator is required");
        }
        if (candidatePersonIds.stream().anyMatch(Objects::isNull)
                || invigilatorPersonIds.stream().anyMatch(Objects::isNull))
        {
            throw new IllegalArgumentException("person id is required");
        }
        if (new HashSet<>(candidatePersonIds).size() != candidatePersonIds.size())
        {
            throw new IllegalArgumentException("a candidate must appear only once");
        }
        if (new HashSet<>(invigilatorPersonIds).size() != invigilatorPersonIds.size())
        {
            throw new IllegalArgumentException("an invigilator must appear only once");
        }
        if (candidatePersonIds.stream().anyMatch(invigilatorPersonIds::contains))
        {
            throw new IllegalArgumentException(
                    "a person cannot be both a candidate and an invigilator");
        }
        Objects.requireNonNull(status, "status is required");
        Objects.requireNonNull(createdAt, "createdAt is required");
        startsAt = startsAt.withOffsetSameInstant(ZoneOffset.UTC);
        endsAt = endsAt.withOffsetSameInstant(ZoneOffset.UTC);
        createdAt = createdAt.withOffsetSameInstant(ZoneOffset.UTC);
        if (decidedAt != null)
        {
            decidedAt = decidedAt.withOffsetSameInstant(ZoneOffset.UTC);
        }
        decidedBy = clean(decidedBy);
        decisionReason = clean(decisionReason);
        candidatePersonIds = List.copyOf(candidatePersonIds);
        invigilatorPersonIds = List.copyOf(invigilatorPersonIds);
    }

    private static String clean(String value)
    {
        if (value == null || value.isBlank())
        {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > 1000)
        {
            throw new IllegalArgumentException("text must contain at most 1000 characters");
        }
        return trimmed;
    }

    public ExamSessionRequest approved(UUID sessionId, String by, OffsetDateTime at,
                                       UUID approvedRoomId, OffsetDateTime approvedStartsAt,
                                       OffsetDateTime approvedEndsAt,
                                       List<Long> approvedInvigilators)
    {
        return new ExamSessionRequest(id, professorPersonId, courseOfferingId, assessmentId,
                approvedRoomId, approvedStartsAt, approvedEndsAt, candidatePersonIds,
                approvedInvigilators, ExamSessionRequestStatus.APPROVED, createdAt, at, by,
                null, sessionId);
    }

    public ExamSessionRequest rejected(String by, OffsetDateTime at, String reason)
    {
        return new ExamSessionRequest(id, professorPersonId, courseOfferingId, assessmentId,
                roomId, startsAt, endsAt, candidatePersonIds, invigilatorPersonIds,
                ExamSessionRequestStatus.REJECTED, createdAt, at, by, reason, null);
    }
}
