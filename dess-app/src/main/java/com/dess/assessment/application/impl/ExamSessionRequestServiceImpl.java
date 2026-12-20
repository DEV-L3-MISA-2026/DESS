package com.dess.assessment.application.impl;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.academic.application.CourseOfferingService;
import com.dess.academic.application.TeachingAssignmentService;
import com.dess.academic.application.UnitScopeService;
import com.dess.academic.application.CourseOfferingView;
import com.dess.assessment.application.AssessmentHierarchyService;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.EligibilityService;
import com.dess.assessment.application.ExamSessionRequestService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.application.spi.ExamSessionRequestRepository;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.ExamSessionKind;
import com.dess.assessment.domain.ExamSessionRequest;
import com.dess.assessment.domain.ExamSessionRequestStatus;
import com.dess.assessment.domain.PlacementMode;
import com.dess.assessment.application.AttendanceService;
import java.util.Map;
import com.dess.assessment.presentation.EligibilityPresentation;
import com.dess.people.application.PeopleService;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Room;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

/**
 * Professor session requests. Creation stores a proposal only, with no
 * booking. Approval rechecks every rule, then creates the real session.
 */
@ApplicationScoped
@Transactional
public class ExamSessionRequestServiceImpl implements ExamSessionRequestService
{
    private final ExamSessionRequestRepository requests;
    private final TeachingAssignmentService teaching;
    private final CourseOfferingService offerings;
    private final AssessmentService assessments;
    private final AssessmentHierarchyService hierarchy;
    private final EligibilityService eligibility;
    private final PeopleService people;
    private final RoomService rooms;
    private final ExamSessionService sessions;
    private final UnitScopeService scope;

    @Inject
    private AttendanceService attendance;

    @Inject
    private RetakeSessionValidator retakeValidator;

    @Inject
    public ExamSessionRequestServiceImpl(ExamSessionRequestRepository requests,
                                         TeachingAssignmentService teaching,
                                         CourseOfferingService offerings,
                                         AssessmentService assessments,
                                         AssessmentHierarchyService hierarchy,
                                         EligibilityService eligibility,
                                         PeopleService people, RoomService rooms,
                                         ExamSessionService sessions,
                                         UnitScopeService scope)
    {
        this.requests = requests;
        this.teaching = teaching;
        this.offerings = offerings;
        this.assessments = assessments;
        this.hierarchy = hierarchy;
        this.eligibility = eligibility;
        this.people = people;
        this.rooms = rooms;
        this.sessions = sessions;
        this.scope = scope;
    }

    @Override
    public ExamSessionRequest create(long professorPersonId, UUID courseOfferingId,
                                     UUID assessmentId, UUID roomId,
                                     OffsetDateTime startsAt, OffsetDateTime endsAt,
                                     List<Long> candidatePersonIds,
                                     List<Long> invigilatorPersonIds)
    {
        validate(professorPersonId, courseOfferingId, assessmentId, roomId, startsAt, endsAt,
                candidatePersonIds, invigilatorPersonIds);
        return requests.save(new ExamSessionRequest(UUID.randomUUID(), professorPersonId,
                courseOfferingId, assessmentId, roomId, startsAt, endsAt,
                candidatePersonIds, invigilatorPersonIds, ExamSessionRequestStatus.PENDING,
                OffsetDateTime.now(ZoneOffset.UTC), null, null, null, null));
    }

    @Override
    public ExamSessionRequest create(long professorPersonId, UUID courseOfferingId,
                                     UUID assessmentId, UUID roomId,
                                     OffsetDateTime startsAt, OffsetDateTime endsAt,
                                     List<Long> candidatePersonIds,
                                     List<Long> invigilatorPersonIds,
                                     PlacementMode placementMode,
                                     Map<Long, Integer> proposedSeats,
                                     List<Integer> blockedSeats)
    {
        return create(professorPersonId, courseOfferingId, assessmentId, roomId,
                startsAt, endsAt, candidatePersonIds, invigilatorPersonIds,
                placementMode, proposedSeats, blockedSeats, ExamSessionKind.NORMAL);
    }

    @Override
    public ExamSessionRequest create(long professorPersonId, UUID courseOfferingId,
                                     UUID assessmentId, UUID roomId,
                                     OffsetDateTime startsAt, OffsetDateTime endsAt,
                                     List<Long> candidatePersonIds,
                                     List<Long> invigilatorPersonIds,
                                     PlacementMode placementMode,
                                     Map<Long, Integer> proposedSeats,
                                     List<Integer> blockedSeats,
                                     ExamSessionKind kind)
    {
        validate(professorPersonId, courseOfferingId, assessmentId, roomId, startsAt, endsAt,
                candidatePersonIds, invigilatorPersonIds);
        ExamSessionKind effective = kind == null ? ExamSessionKind.NORMAL : kind;
        if (effective == ExamSessionKind.RETAKE)
        {
            retakeValidator.validate(assessmentId, candidatePersonIds, startsAt,
                    OffsetDateTime.now(ZoneOffset.UTC));
        }
        return requests.save(new ExamSessionRequest(UUID.randomUUID(), professorPersonId,
                courseOfferingId, assessmentId, roomId, startsAt, endsAt,
                candidatePersonIds, invigilatorPersonIds, ExamSessionRequestStatus.PENDING,
                OffsetDateTime.now(ZoneOffset.UTC), null, null, null, null,
                placementMode, proposedSeats, blockedSeats, effective));
    }

    @Override
    public Optional<ExamSessionRequest> findById(UUID id)
    {
        return requests.findById(id);
    }

    @Override
    public List<ExamSessionRequest> findByProfessor(long professorPersonId)
    {
        return requests.findByProfessor(professorPersonId);
    }

    @Override
    public List<ExamSessionRequest> findAll()
    {
        return requests.findAll();
    }

    @Override
    public boolean inScope(ExamSessionRequest request, String scopeUnitId)
    {
        if (scopeUnitId == null || scopeUnitId.isBlank())
        {
            return true;
        }
        Assessment assessment = assessments.get(request.assessmentId());
        return hierarchy.pathsForAssessment(assessment).stream()
                .anyMatch(path -> scope.unitInScope(path.leafUnitId(), scopeUnitId));
    }

    @Override
    public ExamSessionRequest approve(UUID requestId, UUID roomId, OffsetDateTime startsAt,
                                      OffsetDateTime endsAt,
                                      List<Long> invigilatorPersonIds, String decidedBy,
                                      String scopeUnitId)
    {
        ExamSessionRequest request = requirePending(requestId);
        requireScope(request, scopeUnitId);
        validate(request.professorPersonId(), request.courseOfferingId(),
                request.assessmentId(), roomId, startsAt, endsAt,
                request.candidatePersonIds(), invigilatorPersonIds);
        ExamSession session = sessions.createWithCandidates(request.assessmentId(), roomId,
                startsAt, endsAt, request.candidatePersonIds(), invigilatorPersonIds,
                decidedBy, request.id(), request.kind());
        applyPlacement(session.id(), request, decidedBy);
        return requests.save(request.approved(session.id(), decidedBy,
                OffsetDateTime.now(ZoneOffset.UTC), roomId, startsAt, endsAt,
                invigilatorPersonIds));
    }

    @Override
    public ExamSessionRequest approve(UUID requestId, UUID roomId,
                                      OffsetDateTime startsAt,
                                      OffsetDateTime endsAt,
                                      List<Long> invigilatorPersonIds,
                                      String decidedBy, String scopeUnitId,
                                      PlacementMode placementMode,
                                      Map<Long, Integer> proposedSeats,
                                      List<Integer> blockedSeats)
    {
        ExamSessionRequest request = requirePending(requestId);
        requireScope(request, scopeUnitId);
        ExamSessionRequest adjusted = placementMode == null ? request
                : request.withPlacement(placementMode, proposedSeats, blockedSeats);
        requests.save(adjusted);
        return approve(requestId, roomId, startsAt, endsAt, invigilatorPersonIds,
                decidedBy, scopeUnitId);
    }

    private void applyPlacement(UUID sessionId, ExamSessionRequest request,
                                String decidedBy)
    {
        if (attendance != null)
        {
            attendance.setPlacementMode(sessionId, request.placementMode(),
                    decidedBy);
        }
        if (request.placementMode() == PlacementMode.ASSIGNED)
        {
            request.proposedSeats().forEach((personId, seat) ->
                    sessions.assignSeat(sessionId, personId, seat));
        }
    }

    @Override
    public ExamSessionRequest reject(UUID requestId, String reason, String decidedBy,
                                     String scopeUnitId)
    {
        if (reason == null || reason.isBlank())
        {
            throw new IllegalArgumentException("exam session request rejection reason required");
        }
        ExamSessionRequest request = requirePending(requestId);
        requireScope(request, scopeUnitId);
        return requests.save(request.rejected(decidedBy,
                OffsetDateTime.now(ZoneOffset.UTC), reason));
    }

    private ExamSessionRequest requirePending(UUID requestId)
    {
        ExamSessionRequest request = requests.findById(requestId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "exam session request not found: " + requestId));
        if (request.status() != ExamSessionRequestStatus.PENDING)
        {
            throw new IllegalArgumentException("exam session request already decided");
        }
        return request;
    }

    private void requireScope(ExamSessionRequest request, String scopeUnitId)
    {
        if (!inScope(request, scopeUnitId))
        {
            throw new IllegalArgumentException("exam session request outside unit scope");
        }
    }

    private void validate(long professorPersonId, UUID courseOfferingId, UUID assessmentId,
                          UUID roomId, OffsetDateTime startsAt, OffsetDateTime endsAt,
                          List<Long> candidatePersonIds, List<Long> invigilatorPersonIds)
    {
        if (!people.teacherExists(professorPersonId))
        {
            throw new IllegalArgumentException("professor profile required");
        }
        CourseOfferingView offering = offerings.findViewById(courseOfferingId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "course offering not found: " + courseOfferingId));
        boolean teaches = teaching.findByOffering(courseOfferingId).stream()
                .anyMatch(assignment -> assignment.teacherPersonId() == professorPersonId);
        if (!teaches)
        {
            throw new IllegalArgumentException(
                    "professor does not teach this course offering");
        }
        Assessment assessment = assessments.get(assessmentId);
        if (!assessment.active())
        {
            throw new IllegalArgumentException("assessment is not active");
        }
        if (!assessment.courseId().equals(offering.courseId()))
        {
            throw new IllegalArgumentException(
                    "assessment does not belong to this course offering");
        }
        if (assessment.studentGroupId() != null
                && !offering.groupIds().contains(assessment.studentGroupId()))
        {
            throw new IllegalArgumentException(
                    "assessment group does not belong to this course offering");
        }
        hierarchy.requireLinked(assessment.courseId(), assessment.studentGroupId());
        Room room = rooms.findById(roomId)
                .orElseThrow(() -> new IllegalArgumentException("room not found: " + roomId));
        if (!room.active())
        {
            throw new IllegalArgumentException("room is not active");
        }
        if (startsAt == null || endsAt == null || !startsAt.isBefore(endsAt))
        {
            throw new IllegalArgumentException("startsAt must be before endsAt");
        }
        requireEligible(assessmentId, candidatePersonIds);
        requireInvigilators(invigilatorPersonIds, candidatePersonIds);
    }

    private void requireEligible(UUID assessmentId, List<Long> candidatePersonIds)
    {
        if (candidatePersonIds == null || candidatePersonIds.isEmpty())
        {
            throw new IllegalArgumentException(
                    "exam session requires at least one eligible candidate");
        }
        if (new HashSet<>(candidatePersonIds).size() != candidatePersonIds.size())
        {
            throw new IllegalArgumentException("a candidate must appear only once");
        }
        List<String> refused = new ArrayList<>();
        for (Long candidateId : candidatePersonIds)
        {
            if (candidateId == null)
            {
                throw new IllegalArgumentException("person id is required");
            }
            EligibilityService.Eligibility result = eligibility.check(assessmentId, candidateId);
            if (!result.eligible())
            {
                String name = people.findById(candidateId)
                        .map(person -> person.firstName() + " " + person.lastName())
                        .orElse("student " + candidateId);
                refused.add(name + " (" + String.join(", ",
                        EligibilityPresentation.reasonMessages(result, candidateId)) + ")");
            }
        }
        if (!refused.isEmpty())
        {
            throw new IllegalArgumentException(
                    "ineligible exam session candidates: " + String.join("; ", refused));
        }
    }

    private void requireInvigilators(List<Long> invigilatorPersonIds,
                                     List<Long> candidatePersonIds)
    {
        if (invigilatorPersonIds == null || invigilatorPersonIds.isEmpty())
        {
            throw new IllegalArgumentException("at least one invigilator is required");
        }
        if (new HashSet<>(invigilatorPersonIds).size() != invigilatorPersonIds.size())
        {
            throw new IllegalArgumentException("an invigilator must appear only once");
        }
        for (Long invigilatorId : invigilatorPersonIds)
        {
            if (invigilatorId == null || !people.teacherExists(invigilatorId))
            {
                throw new IllegalArgumentException(
                        "invigilator must be a professor: " + invigilatorId);
            }
            if (candidatePersonIds.contains(invigilatorId))
            {
                throw new IllegalArgumentException(
                        "a person cannot be both a candidate and an invigilator");
            }
        }
    }
}
