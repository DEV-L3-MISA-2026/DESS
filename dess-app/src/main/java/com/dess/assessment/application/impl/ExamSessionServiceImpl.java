package com.dess.assessment.application.impl;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import com.dess.assessment.application.AssessmentHierarchyService;
import com.dess.assessment.application.EligibilityService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.application.SeatAutoAssigner;
import com.dess.assessment.application.spi.AssessmentRepository;
import com.dess.assessment.application.spi.ExamSessionRepository;
import com.dess.assessment.application.spi.SeatAssignmentRepository;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.ExamSessionKind;
import com.dess.assessment.domain.ExamSessionConflictException;
import com.dess.assessment.domain.SeatAssignment;
import com.dess.assessment.exception.IneligibleCandidateException;
import com.dess.assessment.presentation.EligibilityPresentation;
import com.dess.people.application.PeopleService;
import com.dess.scheduling.application.BookingConflictMessage;
import com.dess.scheduling.application.BookingRequest;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.application.RoomCapacityExceededException;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Booking;
import com.dess.scheduling.domain.BookingSlot;
import com.dess.scheduling.domain.BookingStatus;
import com.dess.scheduling.domain.ResourceRef;
import com.dess.scheduling.domain.ResourceType;
import com.dess.scheduling.domain.Room;
import com.dess.scheduling.domain.RoomLayout;
import com.dess.academic.application.CourseOfferingService;
import com.dess.academic.application.PeriodService;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.assessment.exception.ExamSessionOutsidePeriodException;

/**
 * @brief Application service of the assessment module.
 *
 * <p>The class is {@code @Transactional}: a rejected booking rolls back both the
 * booking write and the session write, so a conflict never leaves a confirmed session.</p>
 */
@ApplicationScoped
@Transactional
public class ExamSessionServiceImpl implements ExamSessionService
{
    private final ExamSessionRepository repository;
    private final BookingService bookingService;
    private final RoomService roomService;
    private final PeopleService peopleService;
    private final SeatAssignmentRepository seats;
    private final EligibilityService eligibility;
    private final AssessmentHierarchyService hierarchy;
    private final AssessmentRepository assessments;
    private final RetakeSessionValidator retakeValidator;
    private final boolean enforceCandidates;

    /** Academic lookups for the period check (issue #106); null in legacy tests. */
    @Inject
    private PeriodService periods;

    @Inject
    private CourseOfferingService offerings;

    @Inject
    public ExamSessionServiceImpl(ExamSessionRepository repository,
                                  BookingService bookingService,
                                  RoomService roomService,
                                  PeopleService peopleService,
                                  SeatAssignmentRepository seats,
                                  EligibilityService eligibility,
                                  AssessmentHierarchyService hierarchy,
                                  AssessmentRepository assessments,
                                  RetakeSessionValidator retakeValidator)
    {
        this.repository = repository;
        this.bookingService = bookingService;
        this.roomService = roomService;
        this.peopleService = peopleService;
        this.seats = seats;
        this.eligibility = eligibility;
        this.hierarchy = hierarchy;
        this.assessments = assessments;
        this.retakeValidator = retakeValidator;
        this.enforceCandidates = true;
    }

    public ExamSessionServiceImpl(ExamSessionRepository repository,
                                  BookingService bookingService,
                                  RoomService roomService,
                                  PeopleService peopleService,
                                  SeatAssignmentRepository seats,
                                  EligibilityService eligibility,
                                  AssessmentHierarchyService hierarchy,
                                  AssessmentRepository assessments)
    {
        this(repository, bookingService, roomService, peopleService, seats,
                eligibility, hierarchy, assessments, null);
    }

    /** Legacy manual constructor for isolated booking tests. Production uses CDI. */
    public ExamSessionServiceImpl(ExamSessionRepository repository,
                                  BookingService bookingService,
                                  RoomService roomService,
                                  PeopleService peopleService,
                                  SeatAssignmentRepository seats)
    {
        this.repository = repository;
        this.bookingService = bookingService;
        this.roomService = roomService;
        this.peopleService = peopleService;
        this.seats = seats;
        this.eligibility = null;
        this.hierarchy = null;
        this.assessments = null;
        this.retakeValidator = null;
        this.enforceCandidates = false;
    }

    @Override
    public ExamSession create(UUID assessmentId, UUID roomId,
                              OffsetDateTime startsAt, OffsetDateTime endsAt, String createdBy)
    {
        return create(assessmentId, roomId, startsAt, endsAt, List.of(), createdBy);
    }

    @Override
    public ExamSession create(UUID assessmentId, UUID roomId,
                              OffsetDateTime startsAt, OffsetDateTime endsAt,
                              List<Long> invigilatorPersonIds, String createdBy)
    {
        return createWithCandidates(assessmentId, roomId, startsAt, endsAt, List.of(),
                invigilatorPersonIds, createdBy, null);
    }

    @Override
    public ExamSession createWithCandidates(UUID assessmentId, UUID roomId,
                                            OffsetDateTime startsAt, OffsetDateTime endsAt,
                                            List<Long> candidatePersonIds,
                                            List<Long> invigilatorPersonIds,
                                            String createdBy, UUID clientRequestId)
    {
        return createWithCandidates(assessmentId, roomId, startsAt, endsAt,
                candidatePersonIds, invigilatorPersonIds, createdBy, clientRequestId,
                ExamSessionKind.NORMAL);
    }

    @Override
    public ExamSession createWithCandidates(UUID assessmentId, UUID roomId,
                                            OffsetDateTime startsAt, OffsetDateTime endsAt,
                                            List<Long> candidatePersonIds,
                                            List<Long> invigilatorPersonIds,
                                            String createdBy, UUID clientRequestId,
                                            ExamSessionKind kind)
    {
        if (clientRequestId != null)
        {
            var existing = repository.findByClientRequestId(clientRequestId);
            if (existing.isPresent())
            {
                return existing.get();
            }
        }
        ExamSession session = ExamSession.create(assessmentId, roomId, startsAt, endsAt,
                        createdBy)
                .withCandidates(candidatePersonIds == null ? List.of() : candidatePersonIds)
                .withInvigilators(invigilatorPersonIds == null ? List.of() : invigilatorPersonIds)
                .withClientRequestId(clientRequestId)
                .withKind(kind == null ? ExamSessionKind.NORMAL : kind);
        requireWithinPeriod(session);
        requireEligibleCandidates(session.assessmentId(),
                session.candidatePersonIds());
        if (session.kind() == ExamSessionKind.RETAKE)
        {
            if (retakeValidator == null)
            {
                throw new IllegalArgumentException("retake session unsupported");
            }
            retakeValidator.validate(session.assessmentId(),
                    session.candidatePersonIds(), session.startsAt(),
                    OffsetDateTime.now(ZoneOffset.UTC));
        }
        requireProfessors(session.invigilatorPersonIds());
        requireCombinedCapacity(session, session.candidatePersonIds().size());
        reserve(session, session.invigilatorPersonIds());
        return repository.save(session);
    }

    /**
     * A session must lie inside its academic period when that period has dates
     * (issue #106). The period is deduced from the offerings of the assessment's
     * course (restricted to its group when the assessment names one). Periods
     * without dates yet stay unchecked, for backward compatibility.
     */
    private void requireWithinPeriod(ExamSession session)
    {
        if (periods == null || offerings == null || assessments == null)
        {
            return;
        }
        var assessment = assessments.findById(session.assessmentId()).orElse(null);
        if (assessment == null)
        {
            return;
        }
        var courseOfferings = offerings.findByCourse(assessment.courseId());
        if (assessment.studentGroupId() != null)
        {
            courseOfferings = courseOfferings.stream()
                    .filter(offering -> offering.groupIds() != null
                            && offering.groupIds().contains(assessment.studentGroupId()))
                    .toList();
        }
        java.util.Map<Long, AcademicPeriod> bounded = new java.util.LinkedHashMap<>();
        for (var offering : courseOfferings)
        {
            periods.listAll().stream()
                    .filter(period -> period.id() != null
                            && period.id().equals(offering.academicPeriodId())
                            && period.startsAt() != null)
                    .forEach(period -> bounded.putIfAbsent(period.id(), period));
        }
        if (bounded.isEmpty())
        {
            return;
        }
        java.time.LocalDate startDay = session.startsAt().toLocalDate();
        java.time.LocalDate endDay = session.endsAt().toLocalDate();
        boolean inside = bounded.values().stream().anyMatch(period ->
                !startDay.isBefore(period.startsAt()) && !endDay.isAfter(period.endsAt()));
        if (!inside)
        {
            AcademicPeriod period = bounded.values().iterator().next();
            throw new ExamSessionOutsidePeriodException(periodLabelOf(period),
                    period.startsAt(), period.endsAt());
        }
    }

    private static String periodLabelOf(AcademicPeriod period)
    {
        return period.label() != null ? period.label()
                : period.academicYear() + " term " + period.term();
    }

    /**
     * A session is never created or kept without candidates, and every
     * candidate must be eligible for this exact assessment. The hierarchy
     * link is checked again here so an old orphan assessment cannot gain a
     * new session.
     */
    private void requireEligibleCandidates(UUID assessmentId,
                                           List<Long> candidatePersonIds)
    {
        if (!enforceCandidates)
        {
            return;
        }
        List<Long> candidates = candidatePersonIds == null
                ? List.of() : candidatePersonIds;
        if (candidates.isEmpty())
        {
            throw new IneligibleCandidateException(
                    "exam session requires at least one eligible candidate");
        }
        if (new HashSet<>(candidates).size() != candidates.size())
        {
            throw new IneligibleCandidateException(
                    "exam session candidates must not contain duplicates");
        }
        StringBuilder refused = new StringBuilder();
        for (Long personId : candidates)
        {
            if (personId == null)
            {
                refused.append("unknown candidate; ");
                continue;
            }
            EligibilityService.Eligibility result =
                    eligibility.check(assessmentId, personId);
            if (!result.eligible())
            {
                String name = peopleService.findById(personId)
                        .map(person -> (person.firstName() + " "
                                + person.lastName()).trim())
                        .filter(value -> !value.isBlank())
                        .orElse("candidate " + personId);
                refused.append(name).append(": ")
                        .append(EligibilityPresentation.reasonMessages(
                                result, personId))
                        .append("; ");
            }
        }
        if (!refused.isEmpty())
        {
            throw new IneligibleCandidateException(
                    "ineligible exam session candidates: " + refused);
        }
        requireHierarchyForAssessment(assessmentId);
    }

    private void requireHierarchyForAssessment(UUID assessmentId)
    {
        if (assessmentId == null || assessments == null || hierarchy == null)
        {
            throw new IneligibleCandidateException(
                    "exam session requires an assessment linked to the hierarchy");
        }
        var assessment = assessments.findById(assessmentId)
                .orElseThrow(() -> new IneligibleCandidateException(
                        "exam session assessment not found: " + assessmentId));
        hierarchy.requireLinked(assessment.courseId(),
                assessment.studentGroupId());
    }

    @Override
    public List<ExamSession> sharedRoomSessions(UUID sessionId)
    {
        ExamSession session = find(sessionId);
        if (session.isCancelled())
        {
            return List.of(session);
        }
        return repository.findAll().stream()
                .filter(other -> !other.isCancelled())
                .filter(other -> other.roomId().equals(session.roomId()))
                .filter(other -> other.overlaps(session))
                .sorted(Comparator.comparing(ExamSession::startsAt)
                        .thenComparing(other -> other.id().toString()))
                .toList();
    }

    @Override
    public int sharedRoomUsedCapacity(UUID roomId, OffsetDateTime startsAt,
                                      OffsetDateTime endsAt, UUID excludingSessionId)
    {
        return bookingService.examRoomUsedCapacity(roomId, startsAt, endsAt, excludingSessionId);
    }

    @Override
    public boolean isRoomAvailableForExam(UUID roomId, OffsetDateTime startsAt,
                                          OffsetDateTime endsAt, int candidateCount,
                                          UUID excludingSessionId)
    {
        return bookingService.isExamRoomAvailable(roomId, startsAt, endsAt, candidateCount,
                excludingSessionId);
    }

    @Override
    public ExamSession withInvigilators(UUID sessionId, List<Long> invigilatorPersonIds)
    {
        ExamSession updated = requireActive(find(sessionId))
                .withInvigilators(invigilatorPersonIds);
        rebook(updated);
        return repository.save(updated);
    }

    @Override
    public ExamSession withCandidates(UUID sessionId, List<Long> candidatePersonIds)
    {
        ExamSession current = requireActive(find(sessionId));
        ExamSession updated = current.withCandidates(candidatePersonIds);
        requireEligibleCandidates(updated.assessmentId(),
                updated.candidatePersonIds());
        requireCombinedCapacity(updated, updated.candidatePersonIds().size());
        bookingService.updateExamRoomCapacity(updated.id(), updated.roomId(),
                updated.startsAt(), updated.endsAt(), updated.candidatePersonIds().size());
        ExamSession saved = repository.save(updated);
        var kept = new HashSet<>(updated.candidatePersonIds());
        seats.findBySessionId(sessionId).stream()
                .filter(seat -> !kept.contains(seat.personId()))
                .forEach(seat -> seats.delete(sessionId, seat.personId()));
        return saved;
    }

    @Override
    public ExamSession reschedule(UUID sessionId, UUID roomId,
                                  OffsetDateTime startsAt, OffsetDateTime endsAt)
    {
        ExamSession current = requireActive(find(sessionId));
        ExamSession updated = current.withSchedule(roomId, startsAt, endsAt);
        requireCombinedCapacity(updated, updated.candidatePersonIds().size());
        requireSeatPlanFits(updated);
        rebook(updated);
        ExamSession saved = repository.save(updated);
        pruneInvalidSeats(saved);
        return saved;
    }

    @Override
    public void cancel(UUID sessionId, String cancelledBy)
    {
        ExamSession session = find(sessionId);
        if (session.isCancelled())
        {
            throw new ExamSessionConflictException(
                    "exam session is already cancelled: " + sessionId);
        }
        cancelActiveBooking(sessionId);
        repository.save(session.cancelled(cancelledBy, OffsetDateTime.now(ZoneOffset.UTC)));
    }

    @Override
    public SeatAssignment assignSeat(UUID sessionId, long personId, int seatNumber)
    {
        ExamSession session = requireActive(find(sessionId));
        requireCandidate(session, personId);
        var room = roomService.findById(session.roomId());
        if (room.isPresent())
        {
            RoomLayout layout = room.get().effectiveLayout();
            if (!layout.containsSeat(seatNumber))
            {
                throw new IllegalArgumentException(
                        "seat " + seatNumber + " does not exist in this room");
            }
            if (layout.isBlocked(seatNumber))
            {
                throw new IllegalArgumentException("seat " + seatNumber + " is blocked");
            }
        }
        else if (seatNumber <= 0)
        {
            throw new IllegalArgumentException("seat number must be positive");
        }
        boolean taken = sharedSeatingList(sessionId).stream()
                .anyMatch(seat -> seat.seatNumber() == seatNumber
                        && !(seat.sessionId().equals(sessionId) && seat.personId() == personId));
        if (taken)
        {
            throw new ExamSessionConflictException(
                    "seat " + seatNumber + " is already assigned in this room");
        }
        return seats.save(new SeatAssignment(sessionId, personId, seatNumber,
                SeatAssignment.Source.MANUAL));
    }

    @Override
    public List<SeatAssignment> seatingList(UUID sessionId)
    {
        find(sessionId);
        return seats.findBySessionId(sessionId);
    }

    @Override
    public List<SeatAssignment> sharedSeatingList(UUID sessionId)
    {
        return sharedRoomSessions(sessionId).stream()
                .flatMap(session -> seats.findBySessionId(session.id()).stream())
                .sorted(Comparator.comparingInt(SeatAssignment::seatNumber))
                .toList();
    }

    @Override
    public List<SeatAssignment> occupiedSeats(UUID roomId,
            java.time.OffsetDateTime startsAt, java.time.OffsetDateTime endsAt)
    {
        return repository.findAll().stream()
                .filter(other -> !other.isCancelled())
                .filter(other -> other.roomId().equals(roomId))
                .filter(other -> other.startsAt().isBefore(endsAt)
                        && other.endsAt().isAfter(startsAt))
                .flatMap(session -> seats.findBySessionId(session.id()).stream())
                .sorted(Comparator.comparingInt(SeatAssignment::seatNumber))
                .toList();
    }

    @Override
    public void removeSeat(UUID sessionId, long personId)
    {
        requireActive(find(sessionId));
        seats.delete(sessionId, personId);
    }

    @Override
    public void swapSeats(UUID firstSessionId, long firstPersonId,
                          UUID secondSessionId, long secondPersonId)
    {
        ExamSession firstSession = requireActive(find(firstSessionId));
        ExamSession secondSession = requireActive(find(secondSessionId));
        requireCandidate(firstSession, firstPersonId);
        requireCandidate(secondSession, secondPersonId);
        if (!sharedRoomSessions(firstSessionId).stream()
                .anyMatch(session -> session.id().equals(secondSessionId)))
        {
            throw new IllegalArgumentException("sessions do not share the same room plan");
        }
        SeatAssignment first = seats.findBySessionId(firstSessionId).stream()
                .filter(seat -> seat.personId() == firstPersonId).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("first candidate has no seat"));
        SeatAssignment second = seats.findBySessionId(secondSessionId).stream()
                .filter(seat -> seat.personId() == secondPersonId).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("second candidate has no seat"));
        seats.delete(firstSessionId, firstPersonId);
        seats.delete(secondSessionId, secondPersonId);
        seats.save(new SeatAssignment(firstSessionId, firstPersonId, second.seatNumber(),
                SeatAssignment.Source.MANUAL));
        seats.save(new SeatAssignment(secondSessionId, secondPersonId, first.seatNumber(),
                SeatAssignment.Source.MANUAL));
    }

    @Override
    public List<SeatAssignment> previewAutoSeats(UUID sessionId,
                                                 List<SeatAutoAssigner.Candidate> candidates,
                                                 SeatAutoAssigner.Mode mode,
                                                 boolean redoAutomatic)
    {
        ExamSession session = requireActive(find(sessionId));
        validateAutoCandidates(session, candidates);
        return SeatAutoAssigner.assign(layoutOf(session), candidates,
                sharedSeatingList(sessionId), mode, redoAutomatic);
    }

    @Override
    public List<SeatAssignment> applyAutoSeats(UUID sessionId,
                                               List<SeatAutoAssigner.Candidate> candidates,
                                               SeatAutoAssigner.Mode mode,
                                               boolean redoAutomatic)
    {
        List<SeatAssignment> proposed = previewAutoSeats(sessionId, candidates, mode,
                redoAutomatic);
        if (redoAutomatic)
        {
            clearAutomaticSeats(sessionId);
        }
        proposed.forEach(seats::save);
        return proposed;
    }

    @Override
    public int clearAutomaticSeats(UUID sessionId)
    {
        requireActive(find(sessionId));
        List<SeatAssignment> automatic = sharedSeatingList(sessionId).stream()
                .filter(seat -> !seat.isManual())
                .toList();
        automatic.forEach(seat -> seats.delete(seat.sessionId(), seat.personId()));
        return automatic.size();
    }

    private void requireCandidate(ExamSession session, long personId)
    {
        if (!session.candidatePersonIds().contains(personId))
        {
            throw new IllegalArgumentException(
                    "person " + personId + " is not a candidate of this session");
        }
    }

    private void validateAutoCandidates(ExamSession session,
                                        List<SeatAutoAssigner.Candidate> candidates)
    {
        if (candidates == null)
        {
            throw new IllegalArgumentException("candidates are required");
        }
        var shared = sharedRoomSessions(session.id());
        for (SeatAutoAssigner.Candidate candidate : candidates)
        {
            ExamSession owner = shared.stream()
                    .filter(other -> other.id().equals(candidate.sessionId()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "candidate session is not in the shared room plan"));
            requireCandidate(owner, candidate.personId());
        }
    }

    private RoomLayout layoutOf(ExamSession session)
    {
        return roomService.findById(session.roomId())
                .map(Room::effectiveLayout)
                .orElse(RoomLayout.defaultForCapacity(
                        Math.max(1, session.candidatePersonIds().size())));
    }

    private void requireSeatPlanFits(ExamSession updated)
    {
        RoomLayout layout = layoutOf(updated);
        var ownSeats = seats.findBySessionId(updated.id());
        for (SeatAssignment seat : ownSeats)
        {
            if (!layout.isUsable(seat.seatNumber()))
            {
                throw new ExamSessionConflictException("seat " + seat.seatNumber()
                        + " is not usable in the new room; clear or move seats first");
            }
        }
        var shared = repository.findAll().stream()
                .filter(other -> !other.isCancelled())
                .filter(other -> !other.id().equals(updated.id()))
                .filter(other -> other.roomId().equals(updated.roomId()))
                .filter(other -> other.overlaps(updated))
                .toList();
        var taken = new HashSet<Integer>();
        shared.forEach(other -> seats.findBySessionId(other.id())
                .forEach(seat -> taken.add(seat.seatNumber())));
        for (SeatAssignment seat : ownSeats)
        {
            if (taken.contains(seat.seatNumber()))
            {
                throw new ExamSessionConflictException("seat " + seat.seatNumber()
                        + " is already assigned in this room");
            }
        }
    }

    private void pruneInvalidSeats(ExamSession session)
    {
        RoomLayout layout = layoutOf(session);
        seats.findBySessionId(session.id()).stream()
                .filter(seat -> !layout.isUsable(seat.seatNumber()))
                .forEach(seat -> seats.delete(session.id(), seat.personId()));
    }

    @Override
    public Optional<ExamSession> findById(UUID id)
    {
        return repository.findById(id);
    }

    @Override
    public List<ExamSession> findAll()
    {
        return repository.findAll();
    }

    @Override
    public List<ExamSession> findByDay(LocalDate day)
    {
        return repository.findByDay(day);
    }

    private ExamSession find(UUID sessionId)
    {
        return repository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("exam session not found: " + sessionId));
    }

    /**
     * A cancelled session keeps its row, but it can no longer be
     * changed and it no longer holds any booking.
     */
    private ExamSession requireActive(ExamSession session)
    {
        if (session.isCancelled())
        {
            throw new ExamSessionConflictException(
                    "exam session " + session.id() + " is cancelled");
        }
        return session;
    }

    /**
     * Exam sessions may share a room. The combined candidate count of
     * overlapping exam sessions must fit; a teaching booking remains a
     * conflict and is checked by the booking service.
     */
    private void requireCombinedCapacity(ExamSession session, int candidateCount)
    {
        roomService.findById(session.roomId()).ifPresent(room ->
        {
            if (!room.active())
            {
                throw new IllegalArgumentException("room is inactive: " + room.code());
            }
            int used = bookingService.examRoomUsedCapacity(session.roomId(),
                    session.startsAt(), session.endsAt(), session.id());
            if (used + candidateCount > room.capacity())
            {
                throw new RoomCapacityExceededException(room.code(), room.capacity(),
                        used, candidateCount);
            }
        });
    }

    /**
     * Every invigilator must be an existing person with a teacher
     * profile. A student id or an unknown id is rejected, and the
     * message names the offending id.
     */
    private void requireProfessors(List<Long> invigilatorPersonIds)
    {
        for (Long personId : invigilatorPersonIds)
        {
            if (peopleService.findById(personId).isEmpty())
            {
                throw new IllegalArgumentException("invigilator not found: " + personId);
            }
            if (!peopleService.teacherExists(personId))
            {
                throw new IllegalArgumentException(
                        "invigilator " + personId + " is not a professor");
            }
        }
    }

    private void reserve(ExamSession session, List<Long> invigilatorPersonIds)
    {
        List<ResourceRef> resources = Stream.concat(
                        Stream.of(ResourceRef.room(session.roomId())),
                        invigilatorPersonIds.stream().map(ResourceRef::personId))
                .toList();
        String roomLabel = BookingConflictMessage.roomLabel(
                roomService.findById(session.roomId()).map(Room::code).orElse(null));

        for (int index = 0; index < resources.size(); index++)
        {
            ResourceRef resource = resources.get(index);
            for (Booking conflict : findConflicts(resource, session.startsAt(),
                    session.endsAt()))
            {
                if (conflict.ownerId().equals(session.id())
                        && BookingService.EXAM_SESSION_OWNER.equals(conflict.ownerType()))
                {
                    continue;
                }
                if (index == 0
                        && BookingService.EXAM_SESSION_OWNER.equals(conflict.ownerType()))
                {
                    continue;
                }
                if (index > 0
                        && BookingService.EXAM_SESSION_OWNER.equals(conflict.ownerType())
                        && session.roomId().equals(bookingRoomId(conflict)))
                {
                    // One invigilator covers the whole shared room.
                    continue;
                }
                String label = index == 0
                        ? roomLabel
                        : personLabel(invigilatorPersonIds.get(index - 1));
                throw new ExamSessionConflictException(BookingConflictMessage.describe(
                        label, conflict.startsAt(), conflict.endsAt(), conflict.ownerType()),
                        label, conflict.startsAt(), conflict.endsAt(), conflict.ownerType());
            }
        }

        BookingRequest request = new BookingRequest(BookingService.EXAM_SESSION_OWNER,
                session.id(), session.startsAt(), session.endsAt(), resources);
        try
        {
            bookingService.createExamSession(request, session.candidatePersonIds().size());
        }
        catch (IllegalArgumentException exception)
        {
            throw new ExamSessionConflictException(exception.getMessage());
        }
    }

    private String personLabel(long personId)
    {
        return peopleService.findById(personId)
                .map(person -> person.firstName() + " " + person.lastName())
                .orElse(BookingConflictMessage.teacherLabel(personId));
    }

    private void cancelActiveBooking(UUID sessionId)
    {
        bookingService.findByOwner(BookingService.EXAM_SESSION_OWNER, sessionId).stream()
                .filter(booking -> booking.status() == BookingStatus.ACTIVE)
                .forEach(booking -> bookingService.cancel(booking.id()));
    }

    /**
     * Releases the current bookings of the session, attempts the new
     * reservations for the updated session, and restores the released
     * bookings when the new ones conflict, so a failed move leaves the
     * session exactly where it was.
     *
     * <p>The invigilators are validated before anything is released, so
     * an invalid list never touches the existing bookings.</p>
     */
    private void rebook(ExamSession updated)
    {
        requireProfessors(updated.invigilatorPersonIds());
        List<Booking> released = activeBookings(updated.id());
        cancelActiveBooking(updated.id());
        try
        {
            reserve(updated, updated.invigilatorPersonIds());
        }
        catch (RuntimeException failure)
        {
            restoreBookings(released, failure);
            throw failure;
        }
    }

    private List<Booking> activeBookings(UUID sessionId)
    {
        return bookingService.findByOwner(BookingService.EXAM_SESSION_OWNER, sessionId).stream()
                .filter(booking -> booking.status() == BookingStatus.ACTIVE)
                .toList();
    }

    /**
     * Re-creates the released bookings after a failed re-booking, so the
     * session keeps its previous room, time and invigilators. The restored
     * bookings are new rows; the cancelled ones stay cancelled. A restore
     * failure is attached to the original failure instead of hiding it.
     */
    private void restoreBookings(List<Booking> released, RuntimeException failure)
    {
        for (Booking booking : released)
        {
            try
            {
                List<ResourceRef> resources = bookingService.findSlotsByBookingId(booking.id())
                        .stream().map(this::toRef).toList();
                BookingRequest request = new BookingRequest(booking.ownerType(), booking.ownerId(),
                        booking.startsAt(), booking.endsAt(), resources);
                if (BookingService.EXAM_SESSION_OWNER.equals(booking.ownerType()))
                {
                    int capacity = bookingService.findSlotsByBookingId(booking.id()).stream()
                            .filter(slot -> ResourceType.ROOM.name().equals(slot.resourceType()))
                            .mapToInt(BookingSlot::requiredCapacity).findFirst().orElse(0);
                    bookingService.createExamSession(request, capacity);
                }
                else
                {
                    bookingService.create(request);
                }
            }
            catch (RuntimeException restoreFailure)
            {
                failure.addSuppressed(restoreFailure);
            }
        }
    }

    private ResourceRef toRef(BookingSlot slot)
    {
        return switch (ResourceType.valueOf(slot.resourceType()))
        {
            case ROOM -> ResourceRef.room(slot.resourceId());
            case PERSON -> ResourceRef.person(slot.resourceId());
            case STUDENT_GROUP -> ResourceRef.studentGroup(slot.resourceId());
        };
    }

    private List<Booking> findConflicts(ResourceRef resource, OffsetDateTime startsAt,
                                        OffsetDateTime endsAt)
    {
        return bookingService.findAll().stream()
                .filter(booking -> booking.status() == BookingStatus.ACTIVE)
                .filter(booking -> bookingService.findSlotsByBookingId(booking.id()).stream()
                        .anyMatch(slot -> slot.status() == BookingStatus.ACTIVE
                                && slot.resourceType().equals(resource.typeName())
                                && slot.resourceId().equals(resource.id())
                                && slot.startsAt().isBefore(endsAt)
                                && slot.endsAt().isAfter(startsAt)))
                .toList();
    }

    private UUID bookingRoomId(Booking booking)
    {
        return bookingService.findSlotsByBookingId(booking.id()).stream()
                .filter(slot -> slot.status() == BookingStatus.ACTIVE
                        && ResourceType.ROOM.name().equals(slot.resourceType()))
                .map(BookingSlot::resourceId)
                .findFirst()
                .orElse(null);
    }
}
