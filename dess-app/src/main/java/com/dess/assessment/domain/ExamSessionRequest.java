package com.dess.assessment.domain;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
                                 UUID createdSessionId,
                                 PlacementMode placementMode,
                                 Map<Long, Integer> proposedSeats,
                                 List<Integer> blockedSeats,
                                 ExamSessionKind kind)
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
        java.util.Set<Long> candidateSet = new HashSet<>(candidatePersonIds);
        invigilatorPersonIds = List.copyOf(invigilatorPersonIds);
        placementMode = placementMode == null ? PlacementMode.ASSIGNED
                : placementMode;
        kind = kind == null ? ExamSessionKind.NORMAL : kind;
        proposedSeats = proposedSeats == null ? Map.of()
                : Map.copyOf(new LinkedHashMap<>(proposedSeats));
        blockedSeats = blockedSeats == null ? List.of()
                : List.copyOf(blockedSeats);
        Map<Long, Integer> seatsCopy = proposedSeats;
        if (placementMode == PlacementMode.FREE && !proposedSeats.isEmpty())
        {
            throw new IllegalArgumentException(
                    "free placement carries no proposed seats");
        }
        if (proposedSeats.keySet().stream()
                .anyMatch(person -> !candidateSet.contains(person)))
        {
            throw new IllegalArgumentException(
                    "proposed seat for a person who is not a candidate");
        }
        if (new HashSet<>(proposedSeats.values()).size()
                != proposedSeats.size()
                || proposedSeats.values().stream()
                        .anyMatch(seat -> seat == null || seat <= 0))
        {
            throw new IllegalArgumentException(
                    "proposed seats must be positive and unique");
        }
        if (blockedSeats.stream().anyMatch(seat -> seat == null || seat <= 0)
                || blockedSeats.stream()
                        .anyMatch(seat -> seatsCopy.containsValue(seat)))
        {
            throw new IllegalArgumentException(
                    "blocked seats must be positive and unassigned");
        }
    }

    public ExamSessionRequest(UUID id, long professorPersonId,
                              UUID courseOfferingId, UUID assessmentId,
                              UUID roomId, OffsetDateTime startsAt,
                              OffsetDateTime endsAt,
                              List<Long> candidatePersonIds,
                              List<Long> invigilatorPersonIds,
                              ExamSessionRequestStatus status,
                              OffsetDateTime createdAt, OffsetDateTime decidedAt,
                              String decidedBy, String decisionReason,
                              UUID createdSessionId)
    {
        this(id, professorPersonId, courseOfferingId, assessmentId, roomId,
                startsAt, endsAt, candidatePersonIds, invigilatorPersonIds,
                status, createdAt, decidedAt, decidedBy, decisionReason,
                createdSessionId, PlacementMode.ASSIGNED, Map.of(), List.of(), ExamSessionKind.NORMAL);
    }

    public ExamSessionRequest(UUID id, long professorPersonId,
                              UUID courseOfferingId, UUID assessmentId,
                              UUID roomId, OffsetDateTime startsAt,
                              OffsetDateTime endsAt,
                              List<Long> candidatePersonIds,
                              List<Long> invigilatorPersonIds,
                              ExamSessionRequestStatus status,
                              OffsetDateTime createdAt, OffsetDateTime decidedAt,
                              String decidedBy, String decisionReason,
                              UUID createdSessionId,
                              PlacementMode placementMode,
                              Map<Long, Integer> proposedSeats,
                              List<Integer> blockedSeats)
    {
        this(id, professorPersonId, courseOfferingId, assessmentId, roomId,
                startsAt, endsAt, candidatePersonIds, invigilatorPersonIds,
                status, createdAt, decidedAt, decidedBy, decisionReason,
                createdSessionId, placementMode, proposedSeats, blockedSeats,
                ExamSessionKind.NORMAL);
    }

    /** Same request with an adjusted placement, admin approval adjustment. */
    public ExamSessionRequest withPlacement(PlacementMode mode,
                                            Map<Long, Integer> seats,
                                            List<Integer> blocked)
    {
        return new ExamSessionRequest(id, professorPersonId, courseOfferingId,
                assessmentId, roomId, startsAt, endsAt, candidatePersonIds,
                invigilatorPersonIds, status, createdAt, decidedAt, decidedBy,
                decisionReason, createdSessionId, mode, seats, blocked, kind);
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
                null, sessionId, placementMode, proposedSeats, blockedSeats, kind);
    }

    public ExamSessionRequest rejected(String by, OffsetDateTime at, String reason)
    {
        return new ExamSessionRequest(id, professorPersonId, courseOfferingId, assessmentId,
                roomId, startsAt, endsAt, candidatePersonIds, invigilatorPersonIds,
                ExamSessionRequestStatus.REJECTED, createdAt, at, by, reason, null,
                placementMode, proposedSeats, blockedSeats, kind);
    }

    public ExamSessionRequest withKind(ExamSessionKind newKind)
    {
        return new ExamSessionRequest(id, professorPersonId, courseOfferingId,
                assessmentId, roomId, startsAt, endsAt, candidatePersonIds,
                invigilatorPersonIds, status, createdAt, decidedAt, decidedBy,
                decisionReason, createdSessionId, placementMode, proposedSeats,
                blockedSeats, newKind);
    }

    public boolean isRetake() { return kind == ExamSessionKind.RETAKE; }
}
