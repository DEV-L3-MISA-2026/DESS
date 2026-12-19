package com.dess.scheduling.application;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.scheduling.domain.Booking;
import com.dess.scheduling.domain.BookingSlot;
import com.dess.scheduling.domain.OwnerType;
import com.dess.scheduling.domain.ResourceRef;
import java.time.LocalDate;

/**
 * Booking of shared resources for teaching sessions and exam sessions.
 *
 * <p>
 * Frozen contract, agreed for the DESS MVP. A booking reserves one
 * or more resources for a half open time range, [startsAt, endsAt).
 * A booking that starts exactly when another one ends does not
 * overlap it. All instants are stored in UTC. The resource types are
 * the frozen set in the scheduling domain: ROOM, PERSON and
 * STUDENT_GROUP. Creating a booking is atomic: either every resource
 * is reserved, or nothing is reserved and the call fails. Cancelling
 * a booking frees all of its slots.
 * </p>
 *
 * <p>
 * Callers should use {@link BookingRequest} and {@link ResourceRef}.
 * The String based methods stay for the existing callers and map to
 * the same behaviour.
 * </p>
 */
public interface BookingService {
    /** Owner type of a booking made for a teaching session. */
    String TEACHING_SESSION_OWNER = OwnerType.SESSION.name();

    /** Owner type of a booking made for an exam session. */
    String EXAM_SESSION_OWNER = OwnerType.EXAM_SESSION.name();

    Booking create(String ownerType, UUID ownerId, OffsetDateTime startsAt,
            OffsetDateTime endsAt, List<ResourceRequest> resources);

    /**
     * Creates a booking from a frozen {@link BookingRequest}.
     * The request already carries the validated owner, the UTC time
     * range and the typed resources.
     */
    default Booking create(BookingRequest request) {
        List<ResourceRequest> resources = request.resources().stream()
                .map(ref -> new ResourceRequest(ref.typeName(), ref.id()))
                .toList();
        return create(request.ownerType(), request.ownerId(), request.startsAt(),
                request.endsAt(), resources);
    }

    /**
     * Creates an exam booking whose room may be shared with other exam
     * sessions at the same time, as long as the combined candidate
     * count fits the room. A teaching booking in the room stays a
     * conflict. An invigilator may cover several overlapping exam
     * sessions in that same room, never another room or a teaching
     * session at the same time.
     */
    default Booking createExamSession(BookingRequest request, int candidateCount) {
        throw new UnsupportedOperationException("shared exam room is not supported");
    }

    /**
     * Rechecks and updates the candidate count of an existing exam
     * room booking, for candidate changes after creation.
     */
    default void updateExamRoomCapacity(UUID examSessionId, UUID roomId,
                                        OffsetDateTime startsAt, OffsetDateTime endsAt,
                                        int candidateCount) {
        throw new UnsupportedOperationException("shared exam room is not supported");
    }

    /** True when an exam session can use the room for this many candidates. */
    default boolean isExamRoomAvailable(UUID roomId, OffsetDateTime startsAt,
                                        OffsetDateTime endsAt, int candidateCount,
                                        UUID excludingExamSessionId) {
        return isAvailable(ResourceRef.room(roomId), startsAt, endsAt);
    }

    /**
     * True when this person can invigilate an exam in the given room:
     * overlapping exam sessions in the same room are compatible, any
     * other overlapping booking is not.
     */
    default boolean isExamInvigilatorAvailable(UUID personResourceId, UUID roomId,
                                               OffsetDateTime startsAt,
                                               OffsetDateTime endsAt,
                                               UUID excludingExamSessionId) {
        return isAvailable("PERSON", personResourceId, startsAt, endsAt);
    }

    /** Candidate places already used by overlapping exam sessions in a room. */
    default int examRoomUsedCapacity(UUID roomId, OffsetDateTime startsAt,
                                     OffsetDateTime endsAt, UUID excludingExamSessionId) {
        return 0;
    }

    Booking cancel(UUID bookingId);

    /**
     * Cancels a booking and records the audit trail: {@code cancelledBy}
     * names the account that cancelled it and the returned booking carries
     * the cancellation instant. The booking stays readable and all of its
     * slots are freed. A null {@code cancelledBy} cancels without naming
     * an account, like {@link #cancel(UUID)}.
     */
    Booking cancel(UUID bookingId, String cancelledBy);

    Optional<Booking> findById(UUID id);

    List<Booking> findAll();

    List<Booking> findByOwner(String ownerType, UUID ownerId);

    List<BookingSlot> findSlotsByBookingId(UUID bookingId);

    boolean isAvailable(String resourceType, UUID resourceId,
            OffsetDateTime startsAt, OffsetDateTime endsAt);

    /**
     * Returns true when the given resource is free for the whole half
     * open range [startsAt, endsAt). A range that only touches an
     * existing booking at its end is free.
     */
    default boolean isAvailable(ResourceRef resource, OffsetDateTime startsAt, OffsetDateTime endsAt) {
        return isAvailable(resource.typeName(), resource.id(), startsAt, endsAt);
    }

    /**
     * One resource to reserve. {@code requiredCapacity} is the number of
     * people the resource must hold; it is only checked for a ROOM, where
     * a caller using this String based form must state it. The two
     * argument constructor states no capacity (0) and stays for the
     * existing callers and for the frozen {@link BookingRequest} mapping,
     * whose {@link ResourceRef} carries no capacity.
     */
    record ResourceRequest(String resourceType, UUID resourceId, int requiredCapacity) {
        public ResourceRequest(String resourceType, UUID resourceId) {
            this(resourceType, resourceId, 0);
        }
    }
     /**
     * Taken and free intervals of one room for one day (UTC). A booking
     * ending at 10:00 frees the room from 10:00: intervals are half-open.
     */
    RoomAvailability findRoomAvailability(UUID roomId, LocalDate day);

}
