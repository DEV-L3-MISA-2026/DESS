package com.dess.assessment.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.academic.application.AddCoursePrerequisiteCommand;
import com.dess.academic.application.CoursePrerequisiteService;
import com.dess.academic.application.CoursePrerequisiteView;
import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.domain.GroupEnrollment;
import com.dess.assessment.application.impl.EligibilityServiceImpl;
import com.dess.assessment.application.spi.AssessmentRepository;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.exception.AssessmentNotFoundException;
import com.dess.people.application.CreateStudentCommand;
import com.dess.people.application.CreateTeacherCommand;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.people.domain.TeacherProfile;

class EligibilityServiceImplTest
{
    private static final long GROUP_STUDENT = 1L;
    private static final long UNKNOWN_STUDENT = 2L;
    private static final long OUTSIDE_STUDENT = 3L;
    private static final UUID GROUP_ID = UUID.fromString("00000000-0000-0000-0000-000000000010");

    private InMemoryAssessmentRepository assessments;
    private EligibilityServiceImpl service;
    private Assessment assessment;

    @BeforeEach
    void setUp()
    {
        assessments = new InMemoryAssessmentRepository();
        assessment = Assessment.create(UUID.randomUUID(), GROUP_ID, "Final exam",
                AssessmentType.EXAM, new BigDecimal("20"), 90);
        assessments.save(assessment);
        service = new EligibilityServiceImpl(assessments, new StubPeopleService(),
                new StubGroupEnrollmentService(), new StubResultRepository(),
                new StubCoursePrerequisiteService());
    }

    @Test
    void groupMemberIsEligibleWithoutProgramOrOfferingEnrollment()
    {
        EligibilityService.Eligibility eligibility = service.check(assessment.id(), GROUP_STUDENT);

        assertTrue(eligibility.eligible());
        assertTrue(eligibility.reasons().isEmpty());
    }

    @Test
    void studentOutsideTheAssignedGroupIsNotEligible()
    {
        EligibilityService.Eligibility eligibility = service.check(assessment.id(), OUTSIDE_STUDENT);

        assertFalse(eligibility.eligible());
        assertEquals(List.of(EligibilityReason.NOT_IN_ASSIGNED_GROUP), eligibility.reasons());
    }

    @Test
    void assessmentWithoutAGroupHasNoCandidate()
    {
        Assessment withoutGroup = Assessment.create(assessment.courseId(), "Group exam",
                AssessmentType.EXAM, new BigDecimal("20"), 90);
        assessments.save(withoutGroup);

        EligibilityService.Eligibility eligibility = service.check(withoutGroup.id(), GROUP_STUDENT);

        assertFalse(eligibility.eligible());
        assertEquals(List.of(EligibilityReason.NO_GROUP_ASSIGNED), eligibility.reasons());
    }

    @Test
    void unknownStudentIsNotEligible()
    {
        EligibilityService.Eligibility eligibility = service.check(assessment.id(), UNKNOWN_STUDENT);

        assertFalse(eligibility.eligible());
        assertEquals(List.of(EligibilityReason.STUDENT_NOT_FOUND), eligibility.reasons());
    }

    @Test
    void inactiveAssessmentMakesEveryStudentIneligible()
    {
        Assessment inactive = assessment.deactivated();
        assessments.save(inactive);

        EligibilityService.Eligibility eligibility = service.check(inactive.id(), GROUP_STUDENT);

        assertFalse(eligibility.eligible());
        assertEquals(List.of(EligibilityReason.ASSESSMENT_INACTIVE), eligibility.reasons());
    }

    @Test
    void unknownAssessmentThrows()
    {
        assertThrows(AssessmentNotFoundException.class,
                () -> service.check(UUID.randomUUID(), GROUP_STUDENT));
    }

    @Test
    void eligibleStudentsFiltersTheList()
    {
        List<Long> eligible = service.eligibleStudents(assessment.id(),
                List.of(GROUP_STUDENT, UNKNOWN_STUDENT, OUTSIDE_STUDENT));

        assertEquals(List.of(GROUP_STUDENT), eligible);
    }

    @Test
    void queriesThePrerequisitesOfTheAssessmentCourse()
    {
        CoursePrerequisiteView prerequisite = new CoursePrerequisiteView(
                assessment.courseId(), UUID.randomUUID(), "INF101", "Algorithmique",
                new BigDecimal("10.00"));
        EligibilityServiceImpl withPrerequisites = new EligibilityServiceImpl(assessments,
                new StubPeopleService(), new StubGroupEnrollmentService(), new StubResultRepository(),
                new StubCoursePrerequisiteService(List.of(prerequisite)));

        assertEquals(List.of(prerequisite), withPrerequisites.prerequisitesOf(assessment.id()));
    }

    @Test
    void queryingPrerequisitesOfAnUnknownAssessmentThrows()
    {
        assertThrows(AssessmentNotFoundException.class,
                () -> service.prerequisitesOf(UUID.randomUUID()));
        assertThrows(IllegalArgumentException.class, () -> service.prerequisitesOf(null));
    }

    private static class InMemoryAssessmentRepository implements AssessmentRepository
    {
        private final Map<UUID, Assessment> values = new HashMap<>();

        @Override
        public Assessment save(Assessment assessment)
        {
            values.put(assessment.id(), assessment);
            return assessment;
        }

        @Override
        public Optional<Assessment> findById(UUID id)
        {
            return Optional.ofNullable(values.get(id));
        }

        @Override
        public List<Assessment> findAll()
        {
            return new ArrayList<>(values.values());
        }

        @Override
        public List<Assessment> findByCourseId(UUID courseId)
        {
            return values.values().stream()
                    .filter(value -> value.courseId().equals(courseId))
                    .toList();
        }
    }

    private static class StubGroupEnrollmentService implements GroupEnrollmentService
    {
        @Override
        public GroupEnrollment enroll(long studentId, UUID groupId, long periodId)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public void leave(UUID enrollmentId)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public GroupEnrollment get(UUID enrollmentId)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public List<GroupEnrollment> listByGroupAndPeriod(UUID groupId, long periodId)
        {
            return List.of();
        }

        @Override
        public List<GroupEnrollment> listAllByGroupAndPeriod(UUID groupId, long periodId)
        {
            return List.of();
        }

        @Override
        public List<GroupEnrollment> listByStudent(long studentId)
        {
            if (studentId != GROUP_STUDENT)
            {
                return List.of();
            }
            return List.of(new GroupEnrollment(UUID.randomUUID(), studentId, GROUP_ID, 10L,
                    Instant.now(), null));
        }
    }

    private static class StubPeopleService implements PeopleService
    {
        @Override
        public StudentProfile createStudent(CreateStudentCommand command)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public TeacherProfile createTeacher(CreateTeacherCommand command)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public Optional<Person> findById(long id)
        {
            return Optional.empty();
        }

        @Override
        public Optional<Person> findByEmail(String email)
        {
            return Optional.empty();
        }

        @Override
        public List<StudentProfile> listStudents()
        {
            return List.of();
        }

        @Override
        public boolean studentExists(long id)
        {
            return id == GROUP_STUDENT || id == OUTSIDE_STUDENT;
        }

        @Override
        public boolean teacherExists(long id)
        {
            return false;
        }
    }

    private static class StubCoursePrerequisiteService implements CoursePrerequisiteService
    {
        private final List<CoursePrerequisiteView> values;

        StubCoursePrerequisiteService()
        {
            this(List.of());
        }

        StubCoursePrerequisiteService(List<CoursePrerequisiteView> values)
        {
            this.values = values;
        }

        @Override
        public CoursePrerequisiteView add(AddCoursePrerequisiteCommand command)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public void remove(UUID courseId, UUID requiredCourseId)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public List<CoursePrerequisiteView> listForCourse(UUID courseId)
        {
            return values;
        }
    }
    private static class StubResultRepository
            implements com.dess.assessment.application.spi.ResultRepository
    {
        @Override
        public com.dess.assessment.domain.Result save(com.dess.assessment.domain.Result result)
        {
            return result;
        }

        @Override
        public Optional<com.dess.assessment.domain.Result> findById(UUID id)
        {
            return Optional.empty();
        }

        @Override
        public Optional<com.dess.assessment.domain.Result> findByAssessmentAndStudent(
                UUID assessmentId, long studentPersonId)
        {
            return Optional.empty();
        }

        @Override
        public List<com.dess.assessment.domain.Result> findByAssessment(UUID assessmentId)
        {
            return List.of();
        }

        @Override
        public List<com.dess.assessment.domain.Result> findByStudent(long studentPersonId)
        {
            return List.of();
        }

        @Override
        public boolean existsByAssessmentAndStudent(UUID assessmentId, long studentPersonId)
        {
            return false;
        }
    }

}
