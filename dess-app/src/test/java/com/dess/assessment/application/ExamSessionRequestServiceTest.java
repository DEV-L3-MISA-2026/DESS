package com.dess.assessment.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.dess.academic.application.CourseOfferingService;
import com.dess.academic.application.CourseOfferingView;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.application.TeachingAssignmentService;
import com.dess.academic.application.UnitScopeService;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.domain.TeachingAssignment;
import com.dess.assessment.application.impl.AssessmentHierarchyServiceImpl;
import com.dess.assessment.application.impl.ExamSessionRequestServiceImpl;
import com.dess.assessment.application.spi.ExamSessionRequestRepository;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.ExamSessionRequest;
import com.dess.assessment.domain.ExamSessionRequestStatus;
import com.dess.institution.application.HierarchyService;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Room;

class ExamSessionRequestServiceTest
{
    private final UUID courseId = UUID.randomUUID();
    private final UUID roomId = UUID.randomUUID();
    private final StudentGroup group = new StudentGroup(UUID.randomUUID(), "L1",
            "Licence 1", "programme-info", 1L, true, Instant.now());
    private final CourseOffering offering = new CourseOffering(UUID.randomUUID(),
            courseId, 1L, List.of(group.id()), Instant.now());
    private final Assessment assessment = Assessment.create(courseId, group.id(),
            "Algorithmique", AssessmentType.EXAM, new BigDecimal("20"), 60);
    private final OffsetDateTime start = OffsetDateTime.parse("2027-01-10T08:00:00Z");
    private boolean sessionConflict;

    @Test
    void professorRequestsOnlyTaughtCourseWithEligibleCandidates()
    {
        ExamSessionRequestService service = service();
        ExamSessionRequest request = create(service, 10L, List.of(1L));
        assertEquals(ExamSessionRequestStatus.PENDING, request.status());
        // Co-teacher of the same offering is allowed too.
        assertEquals(ExamSessionRequestStatus.PENDING,
                create(service, 11L, List.of(1L)).status());
        assertThrows(IllegalArgumentException.class,
                () -> create(service, 99L, List.of(1L)));
        assertThrows(IllegalArgumentException.class,
                () -> create(service, 10L, List.of()));
        IllegalArgumentException ineligible = assertThrows(
                IllegalArgumentException.class,
                () -> create(service, 10L, List.of(2L)));
        assertTrue(ineligible.getMessage().contains("Aina Solo"));
    }

    @Test
    void assessmentOfAnotherCourseIsRefused()
    {
        ExamSessionRequestService service = service();
        Assessment other = Assessment.create(UUID.randomUUID(), group.id(), "Autre",
                AssessmentType.EXAM, new BigDecimal("20"), 60);
        assertThrows(IllegalArgumentException.class, () -> service.create(10L,
                offering.id(), other.id(), roomId, start, start.plusHours(1),
                List.of(1L), List.of(10L)));
    }

    @Test
    void approvalCreatesSessionAndRejectionKeepsReason()
    {
        ExamSessionRequestService service = service();
        ExamSessionRequest request = create(service, 10L, List.of(1L));
        ExamSessionRequest approved = service.approve(request.id(), roomId, start,
                start.plusHours(1), List.of(10L), "admin", "sciences");
        assertEquals(ExamSessionRequestStatus.APPROVED, approved.status());
        assertTrue(approved.createdSessionId() != null);
        assertThrows(IllegalArgumentException.class, () -> service.approve(
                request.id(), roomId, start, start.plusHours(1), List.of(10L),
                "admin", null));

        ExamSessionRequest second = create(service, 10L, List.of(1L));
        assertThrows(IllegalArgumentException.class,
                () -> service.reject(second.id(), " ", "admin", null));
        assertThrows(IllegalArgumentException.class,
                () -> service.reject(second.id(), "Salle", "admin-droit", "droit"));
        ExamSessionRequest rejected = service.reject(second.id(),
                "Créneau impossible", "admin", "sciences");
        assertEquals("Créneau impossible", rejected.decisionReason());
    }

    @Test
    void approvalConflictLeavesRequestPending()
    {
        sessionConflict = true;
        ExamSessionRequestService service = service();
        ExamSessionRequest request = create(service, 10L, List.of(1L));
        assertThrows(IllegalArgumentException.class, () -> service.approve(
                request.id(), roomId, start, start.plusHours(1), List.of(10L),
                "admin", null));
        assertEquals(ExamSessionRequestStatus.PENDING,
                service.findById(request.id()).orElseThrow().status());
    }

    private ExamSessionRequest create(ExamSessionRequestService service,
                                      long professorId, List<Long> candidates)
    {
        return service.create(professorId, offering.id(), assessment.id(), roomId,
                start, start.plusHours(1), candidates, List.of(professorId));
    }

    private ExamSessionRequestService service()
    {
        Map<UUID, ExamSessionRequest> stored = new HashMap<>();
        ExamSessionRequestRepository repository = new ExamSessionRequestRepository()
        {
            public ExamSessionRequest save(ExamSessionRequest request)
            {
                stored.put(request.id(), request);
                return request;
            }
            public Optional<ExamSessionRequest> findById(UUID id)
            {
                return Optional.ofNullable(stored.get(id));
            }
            public List<ExamSessionRequest> findByProfessor(long professorId)
            {
                return stored.values().stream()
                        .filter(item -> item.professorPersonId() == professorId)
                        .toList();
            }
            public List<ExamSessionRequest> findAll()
            {
                return new ArrayList<>(stored.values());
            }
        };
        TeachingAssignmentService teaching = proxy(TeachingAssignmentService.class,
                (method, args) -> {
                    if ("findByOffering".equals(method))
                    {
                        return List.of(
                                TeachingAssignment.create(offering.id(), 10L),
                                TeachingAssignment.create(offering.id(), 11L));
                    }
                    throw new UnsupportedOperationException(method);
                });
        CourseOfferingService offerings = proxy(CourseOfferingService.class,
                (method, args) -> switch (method)
                {
                    case "findViewById" -> offering.id().equals(args[0])
                            ? Optional.of(new CourseOfferingView(offering.id(),
                                    offering.courseId(), offering.academicPeriodId(),
                                    offering.groupIds()))
                            : Optional.empty();
                    case "findViewsByCourse" -> courseId.equals(args[0])
                            ? List.of(new CourseOfferingView(offering.id(),
                                    offering.courseId(), offering.academicPeriodId(),
                                    offering.groupIds()))
                            : List.of();
                    default -> throw new UnsupportedOperationException(method);
                });
        AssessmentService assessments = proxy(AssessmentService.class,
                (method, args) -> {
                    if ("get".equals(method))
                    {
                        if (assessment.id().equals(args[0]))
                        {
                            return assessment;
                        }
                        return Assessment.create(UUID.randomUUID(), group.id(),
                                "Autre", AssessmentType.EXAM,
                                new BigDecimal("20"), 60);
                    }
                    throw new UnsupportedOperationException(method);
                });
        EligibilityService eligibility = new EligibilityService()
        {
            public Eligibility check(UUID id, long personId)
            {
                return personId == 1L
                        ? new Eligibility(true, List.of())
                        : new Eligibility(false,
                                List.of(EligibilityReason.NO_OFFERING_ENROLLMENT));
            }
            public List<Long> eligibleStudents(UUID id, List<Long> ids)
            {
                return ids.stream().filter(item -> check(id, item).eligible())
                        .toList();
            }
            public List<com.dess.academic.application.CoursePrerequisiteView>
                    prerequisitesOf(UUID id)
            {
                return List.of();
            }
        };
        PeopleService people = proxy(PeopleService.class, (method, args) ->
                switch (method)
                {
                    case "teacherExists" -> true;
                    case "findById" -> Optional.of(new Person((Long) args[0],
                            "aina@example.mg", "Solo", "Aina", true));
                    default -> throw new UnsupportedOperationException(method);
                });
        RoomService rooms = proxy(RoomService.class, (method, args) ->
        {
            if ("findById".equals(method))
            {
                return Optional.of(new Room(roomId, "SALLE-B", "Salle B", 20));
            }
            throw new UnsupportedOperationException(method);
        });
        ExamSessionService sessions = proxy(ExamSessionService.class,
                (method, args) -> {
                    if ("createWithCandidates".equals(method))
                    {
                        if (sessionConflict)
                        {
                            throw new IllegalArgumentException(
                                    "room conflict: SALLE-B");
                        }
                        return ExamSession.create(assessment.id(), roomId, start,
                                start.plusHours(1), "admin")
                                .withCandidates(List.of(1L))
                                .withInvigilators(List.of(10L));
                    }
                    throw new UnsupportedOperationException(method);
                });
        UnitScopeService scope = proxy(UnitScopeService.class, (method, args) ->
        {
            if ("unitInScope".equals(method))
            {
                return "sciences".equals(args[1]);
            }
            throw new UnsupportedOperationException(method);
        });
        return new ExamSessionRequestServiceImpl(repository, teaching, offerings,
                assessments, hierarchy(offerings), eligibility, people, rooms,
                sessions, scope);
    }

    private AssessmentHierarchyService hierarchy(CourseOfferingService offerings)
    {
        StudentGroupService groups = new StudentGroupService(null)
        {
            @Override
            public Optional<StudentGroup> findById(UUID id)
            {
                return group.id().equals(id) ? Optional.of(group) : Optional.empty();
            }
        };
        List<OrganizationalUnit> path = List.of(
                unit("univ", "Université d'Antananarivo", null),
                unit("sciences", "Faculté des Sciences", "univ"),
                unit("info", "Mention Informatique", "sciences"),
                unit("programme-info", "Parcours Génie Logiciel", "info"));
        HierarchyService hierarchy = proxy(HierarchyService.class,
                (method, args) -> switch (method)
                {
                    case "getById" -> path.stream()
                            .filter(unit -> unit.id().equals(args[0])).findFirst();
                    case "isLastEntity" -> true;
                    case "getPath" -> path;
                    default -> throw new UnsupportedOperationException(method);
                });
        return new AssessmentHierarchyServiceImpl(offerings, groups, hierarchy);
    }

    private interface Handler
    {
        Object handle(String method, Object[] args) throws Throwable;
    }

    private <T> T proxy(Class<T> type, Handler handler)
    {
        return type.cast(Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {type},
                (proxy, method, args) -> handler.handle(method.getName(),
                        args == null ? new Object[0] : args)));
    }

    private static OrganizationalUnit unit(String id, String name, String parent)
    {
        return new OrganizationalUnit(id, id.toUpperCase(), name, null, "UNIT",
                parent, Map.of());
    }
}
