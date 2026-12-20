package com.dess.assessment.domain;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * A concrete session of one assessment: one exam, in one room, at one
 * time, with its candidates and its invigilators.
 *
 * <p>The assessment module owns this type. Scheduling only knows the
 * booking that reserves the room, the group and the invigilators for
 * the same time range. The assessmentId refers to the Assessment
 * definition owned by the assessment module. The session records the
 * id as given; it does not check that the definition exists yet.</p>
 *
 * <p>Rules of the model:</p>
 * <ul>
 *   <li>The time range is half open, [startsAt, endsAt). A session
 *       that starts exactly when another one ends does not overlap
 *       it.</li>
 *   <li>Instants are stored in UTC. Any offset given by a caller is
 *       converted to UTC on construction.</li>
 *   <li>Candidates and invigilators are Person ids, the numeric ids
 *       of the people module. A list never contains a null, never
 *       contains the same person twice, and no person is both a
 *       candidate and an invigilator of the same session.</li>
 *   <li>A session is created without candidates and without
 *       invigilators. Candidates are linked once eligibility is
 *       known, and invigilators are assigned afterwards. Use
 *       {@link #withCandidates(List)} and
 *       {@link #withInvigilators(List)} for that.</li>
 *   <li>A cancelled session stays readable in the list, but it no
 *       longer blocks its room or its invigilators and it cannot
 *       be changed. Use {@link #cancelled(String, OffsetDateTime)}
 *       for that.</li>
 *   <li>The audit trail is part of the session: the creating account
 *       is recorded on creation, and cancelling records who cancelled
 *       and when. A cancelled session keeps both, so it always names
 *       its actor. The status and the cancellation fields always
 *       agree: a session is CANCELLED exactly when it has a
 *       canceller and a cancellation instant.</li>
 * </ul>
 */
public record ExamSession(UUID id, UUID assessmentId, UUID roomId,
                          OffsetDateTime startsAt, OffsetDateTime endsAt,
                          List<Long> candidatePersonIds, List<Long> invigilatorPersonIds,
                          OffsetDateTime createdAt, String createdBy,
                          ExamSessionStatus status,
                          String cancelledBy, OffsetDateTime cancelledAt,
                          UUID clientRequestId, ExamSessionKind kind)
{
    public ExamSession(UUID id, UUID assessmentId, UUID roomId,
                       OffsetDateTime startsAt, OffsetDateTime endsAt,
                       List<Long> candidatePersonIds, List<Long> invigilatorPersonIds,
                       OffsetDateTime createdAt, String createdBy,
                       ExamSessionStatus status,
                       String cancelledBy, OffsetDateTime cancelledAt)
    {
        this(id, assessmentId, roomId, startsAt, endsAt, candidatePersonIds,
                invigilatorPersonIds, createdAt, createdBy, status,
                cancelledBy, cancelledAt, null, ExamSessionKind.NORMAL);
    }

    public ExamSession(UUID id, UUID assessmentId, UUID roomId,
                       OffsetDateTime startsAt, OffsetDateTime endsAt,
                       List<Long> candidatePersonIds, List<Long> invigilatorPersonIds,
                       OffsetDateTime createdAt, String createdBy,
                       ExamSessionStatus status,
                       String cancelledBy, OffsetDateTime cancelledAt,
                       UUID clientRequestId)
    {
        this(id, assessmentId, roomId, startsAt, endsAt, candidatePersonIds,
                invigilatorPersonIds, createdAt, createdBy, status,
                cancelledBy, cancelledAt, clientRequestId, ExamSessionKind.NORMAL);
    }

    public ExamSession
    {
        Objects.requireNonNull(id, "id is required");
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
        Objects.requireNonNull(createdAt, "createdAt is required");
        if (createdBy == null || createdBy.isBlank())
        {
            throw new IllegalArgumentException("createdBy is required");
        }
        if (createdBy.length() > 200)
        {
            throw new IllegalArgumentException(
                    "createdBy must contain at most 200 characters");
        }
        Objects.requireNonNull(status, "status is required");
        kind = kind == null ? ExamSessionKind.NORMAL : kind;
        if (cancelledBy != null)
        {
            cancelledBy = cancelledBy.trim();
            if (cancelledBy.isBlank())
            {
                throw new IllegalArgumentException("cancelledBy must not be blank");
            }
            if (cancelledBy.length() > 200)
            {
                throw new IllegalArgumentException(
                        "cancelledBy must contain at most 200 characters");
            }
        }
        if ((cancelledBy == null) != (cancelledAt == null))
        {
            throw new IllegalArgumentException(
                    "cancelledBy and cancelledAt go together");
        }
        if ((status == ExamSessionStatus.CANCELLED) != (cancelledBy != null))
        {
            throw new IllegalArgumentException(
                    "a cancelled session names its canceller, an active one does not");
        }
        startsAt = startsAt.withOffsetSameInstant(ZoneOffset.UTC);
        endsAt = endsAt.withOffsetSameInstant(ZoneOffset.UTC);
        createdAt = createdAt.withOffsetSameInstant(ZoneOffset.UTC);
        createdBy = createdBy.trim();
        if (cancelledAt != null)
        {
            cancelledAt = cancelledAt.withOffsetSameInstant(ZoneOffset.UTC);
        }
        candidatePersonIds = List.copyOf(candidatePersonIds);
        invigilatorPersonIds = List.copyOf(invigilatorPersonIds);
    }

    /**
     * Creates a session without candidates and without invigilators.
     * Candidates and invigilators are added later, once they are known.
     * @param createdBy the account creating the session
     */
    public static ExamSession create(UUID assessmentId, UUID roomId,
                                     OffsetDateTime startsAt, OffsetDateTime endsAt,
                                     String createdBy)
    {
        return new ExamSession(UUID.randomUUID(), assessmentId, roomId, startsAt, endsAt,
                List.of(), List.of(), OffsetDateTime.now(ZoneOffset.UTC), createdBy,
                ExamSessionStatus.ACTIVE, null, null, null, ExamSessionKind.NORMAL);
    }

    public ExamSession withClientRequestId(UUID requestId)
    {
        return new ExamSession(id, assessmentId, roomId, startsAt, endsAt,
                candidatePersonIds, invigilatorPersonIds, createdAt, createdBy, status,
                cancelledBy, cancelledAt, requestId, kind);
    }

    /** Returns a copy of this session with the given candidates. */
    public ExamSession withKind(ExamSessionKind newKind)
    {
        return new ExamSession(id, assessmentId, roomId, startsAt, endsAt,
                candidatePersonIds, invigilatorPersonIds, createdAt, createdBy, status,
                cancelledBy, cancelledAt, clientRequestId, newKind);
    }

    public boolean isRetake() { return kind == ExamSessionKind.RETAKE; }

    public ExamSession withCandidates(List<Long> candidates)
    {
        return new ExamSession(id, assessmentId, roomId, startsAt, endsAt,
                candidates, invigilatorPersonIds, createdAt, createdBy, status,
                cancelledBy, cancelledAt, clientRequestId, kind);
    }

    /** Returns a copy of this session with the given invigilators. */
    public ExamSession withInvigilators(List<Long> invigilators)
    {
        return new ExamSession(id, assessmentId, roomId, startsAt, endsAt,
                candidatePersonIds, invigilators, createdAt, createdBy, status,
                cancelledBy, cancelledAt, clientRequestId, kind);
    }

    /**
     * Returns a copy of this session marked as cancelled by the given account.
     * @param cancelledBy the account cancelling the session
     * @param cancelledAt when the session was cancelled
     */
    public ExamSession cancelled(String cancelledBy, OffsetDateTime cancelledAt)
    {
        return new ExamSession(id, assessmentId, roomId, startsAt, endsAt,
                candidatePersonIds, invigilatorPersonIds, createdAt, createdBy,
                ExamSessionStatus.CANCELLED, cancelledBy, cancelledAt, clientRequestId, kind);
    }

    /** @return true when the session was cancelled */
    public boolean isCancelled()
    {
        return status == ExamSessionStatus.CANCELLED;
    }

    /** Returns a copy of this session in another room and time range. */
    public ExamSession withSchedule(UUID roomId, OffsetDateTime startsAt, OffsetDateTime endsAt)
    {
        return new ExamSession(id, assessmentId, roomId, startsAt, endsAt,
                candidatePersonIds, invigilatorPersonIds, createdAt, createdBy, status,
                cancelledBy, cancelledAt, clientRequestId, kind);
    }

    /**
     * Returns true when the time ranges of the two sessions overlap.
     * Ranges are half open, so a session that starts exactly when this
     * one ends does not overlap it.
     */
    public boolean overlaps(ExamSession other)
    {
        Objects.requireNonNull(other, "other is required");
        return startsAt.isBefore(other.endsAt) && endsAt.isAfter(other.startsAt);
    }
}
