package com.dess.assessment.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.dess.academic.application.CourseOfferingService;
import com.dess.academic.application.CourseOfferingView;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.StudentGroup;
import com.dess.assessment.application.impl.AssessmentHierarchyServiceImpl;
import com.dess.assessment.application.impl.ExamSessionServiceImpl;
import com.dess.assessment.application.spi.AssessmentRepository;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.exception.IneligibleCandidateException;
import com.dess.assessment.exception.InvalidAssessmentException;
import com.dess.institution.application.HierarchyService;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.application.RoomService;

class HierarchyEligibilityRulesTest
{
    private final UUID courseId = UUID.randomUUID();
    private final StudentGroup group = new StudentGroup(UUID.randomUUID(),
            "L1", "Licence 1", "programme-info", 1L, true, Instant.now());
    private final CourseOffering offering = new CourseOffering(UUID.randomUUID(),
            courseId, 1L, List.of(group.id()), Instant.now());

    @Test
    void hierarchyPathNeedsOfferingGroupAndRealLeafUnit()
    {
        AssessmentHierarchyService service = hierarchyService(true);
        List<AssessmentHierarchyService.Path> paths =
                service.requireLinked(courseId, group.id());
        assertEquals(1, paths.size());
        assertTrue(paths.get(0).label().contains("Faculty of Sciences"));
        assertTrue(paths.get(0).label().contains("Computer Science"));
        assertThrows(InvalidAssessmentException.class,
                () -> service.requireLinked(UUID.randomUUID(), null));
        assertThrows(InvalidAssessmentException.class,
                () -> hierarchyService(false).requireLinked(courseId, group.id()));
    }

    @Test
    void sessionNeedsAtLeastOneEligibleCandidate()
    {
        Assessment assessment = Assessment.create(courseId, group.id(),
                "Algorithmique", AssessmentType.EXAM, new BigDecimal("20"), 60);
        ExamSessionServiceImpl service = sessionService(assessment);
        OffsetDateTime start = OffsetDateTime.parse("2027-01-10T08:00:00Z");
        assertThrows(IneligibleCandidateException.class,
                () -> service.createWithCandidates(assessment.id(),
                        UUID.randomUUID(), start, start.plusHours(1),
                        List.of(), List.of(), "admin", null));
        IneligibleCandidateException refused =
                assertThrows(IneligibleCandidateException.class,
                        () -> service.createWithCandidates(assessment.id(),
                                UUID.randomUUID(), start, start.plusHours(1),
                                List.of(99L), List.of(), "admin", null));
        assertTrue(refused.getMessage().contains("Aina Solo"));
    }

    private ExamSessionServiceImpl sessionService(Assessment assessment)
    {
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
                return ids.stream().filter(id2 -> check(id, id2).eligible())
                        .toList();
            }
            public List<com.dess.academic.application.CoursePrerequisiteView>
                    prerequisitesOf(UUID id)
            {
                return List.of();
            }
        };
        AssessmentRepository assessments = new AssessmentRepository()
        {
            public Assessment save(Assessment value) { return value; }
            public Optional<Assessment> findById(UUID id)
            {
                return assessment.id().equals(id)
                        ? Optional.of(assessment) : Optional.empty();
            }
            public List<Assessment> findAll() { return List.of(assessment); }
            public List<Assessment> findByCourseId(UUID id)
            {
                return courseId.equals(id) ? List.of(assessment) : List.of();
            }
        };
        PeopleService people = (PeopleService) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[] {PeopleService.class},
                (proxy, method, args) -> {
                    if ("findById".equals(method.getName()))
                    {
                        return Optional.of(new Person(99L, "aina@example.mg",
                                "Solo", "Aina", true));
                    }
                    if ("teacherExists".equals(method.getName())
                            || "studentExists".equals(method.getName()))
                    {
                        return true;
                    }
                    throw new UnsupportedOperationException(method.getName());
                });
        return new ExamSessionServiceImpl(null, null, null, people, null,
                eligibility, hierarchyService(true), assessments);
    }

    private AssessmentHierarchyService hierarchyService(boolean realUnit)
    {
        CourseOfferingService offerings = (CourseOfferingService)
                Proxy.newProxyInstance(getClass().getClassLoader(),
                        new Class<?>[] {CourseOfferingService.class},
                        (proxy, method, args) -> {
                            if ("findViewsByCourse".equals(method.getName()))
                            {
                                return courseId.equals(args[0])
                                        ? List.of(new CourseOfferingView(offering.id(),
                                                offering.courseId(),
                                                offering.academicPeriodId(),
                                                offering.groupIds()))
                                        : List.of();
                            }
                            throw new UnsupportedOperationException(method.getName());
                        });
        StudentGroupService groups = new StudentGroupService(null)
        {
            @Override
            public Optional<StudentGroup> findById(UUID id)
            {
                return group.id().equals(id)
                        ? Optional.of(group) : Optional.empty();
            }
        };
        List<OrganizationalUnit> path = List.of(
                unit("univ", "University", null),
                unit("sciences", "Faculty of Sciences", "univ"),
                unit("info", "Computer Science", "sciences"),
                unit("programme-info", "Software Programme", "info"));
        HierarchyService hierarchy = (HierarchyService) Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[] {HierarchyService.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getById" -> realUnit
                            ? path.stream().filter(unit -> unit.id().equals(args[0]))
                                    .findFirst()
                            : Optional.empty();
                    case "isLastEntity" -> realUnit;
                    case "getPath" -> path;
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        return new AssessmentHierarchyServiceImpl(offerings, groups, hierarchy);
    }

    private static OrganizationalUnit unit(String id, String name, String parent)
    {
        return new OrganizationalUnit(id, id.toUpperCase(), name, null,
                "UNIT", parent, Map.of());
    }
}
