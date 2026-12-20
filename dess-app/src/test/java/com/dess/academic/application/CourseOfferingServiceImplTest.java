package com.dess.academic.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.academic.application.impl.CourseOfferingServiceImpl;
import com.dess.academic.application.impl.TeachingAssignmentServiceImpl;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.GroupEnrollment;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.exception.CourseNotFoundException;
import com.dess.academic.exception.DuplicateCourseOfferingException;

class CourseOfferingServiceImplTest
{
    private TeachingPathFakes.InMemoryCourseRepository courses;
    private TeachingPathFakes.InMemoryPeriodRepository periods;
    private TeachingPathFakes.InMemoryStudentGroupLookup groups;
    private TeachingPathFakes.InMemoryCourseOfferingRepository offerings;
    private TeachingPathFakes.InMemoryTeachingAssignmentRepository assignments;
    private StubGroupEnrollmentService enrollments;
    private CourseOfferingServiceImpl service;

    private Course course;
    private AcademicPeriod period;
    private StudentGroup firstGroup;
    private StudentGroup secondGroup;

    @BeforeEach
    void setUp()
    {
        courses = new TeachingPathFakes.InMemoryCourseRepository();
        periods = new TeachingPathFakes.InMemoryPeriodRepository();
        groups = new TeachingPathFakes.InMemoryStudentGroupLookup();
        offerings = new TeachingPathFakes.InMemoryCourseOfferingRepository();
        assignments = new TeachingPathFakes.InMemoryTeachingAssignmentRepository();
        TeachingAssignmentServiceImpl assignmentService = new TeachingAssignmentServiceImpl(
                assignments, offerings,
                new TeachingPathFakes.FakeTeachingPeopleService(Set.of(7L), Set.of(7L)));
        enrollments = new StubGroupEnrollmentService();
        service = new CourseOfferingServiceImpl(offerings, courses, periods, groups,
                assignmentService, enrollments);

        course = courses.save(Course.create("CS101", "Computer Science"));
        period = new AcademicPeriod(7L, "2026-2027", 1);
        periods.add(period);
        firstGroup = group("G1", period.id());
        secondGroup = group("G2", period.id());
    }

    @Test
    void createsAndListsOfferingByPeriod()
    {
        CourseOffering offering = service.create(new CreateCourseOfferingCommand(course.id(),
                period.id(), List.of(firstGroup.id(), secondGroup.id())));

        assertEquals(offering, service.findById(offering.id()).orElseThrow());
        assertEquals(List.of(offering), service.findByPeriod(period.id()));
        assertEquals(course.id(), offering.courseId());
    }

    @Test
    void createsAnOfferingWithItsTeacher()
    {
        CourseOffering offering = service.createWithTeacher(
                new CreateCourseOfferingCommand(course.id(), period.id(),
                        List.of(firstGroup.id())), 7L);

        assertEquals(offering.id(),
                assignments.findByOfferingAndTeacher(offering.id(), 7L).orElseThrow()
                        .courseOfferingId());
    }

    @Test
    void rejectsTheSameCourseTwiceForTheSameGroupInTheSamePeriod()
    {
        service.create(new CreateCourseOfferingCommand(course.id(), period.id(),
                List.of(firstGroup.id())));

        DuplicateCourseOfferingException error = assertThrows(
                DuplicateCourseOfferingException.class,
                () -> service.create(new CreateCourseOfferingCommand(course.id(),
                        period.id(), List.of(firstGroup.id()))));

        assertTrue(error.getMessage().contains("already has an offering"));
        assertEquals(1, service.findByPeriod(period.id()).size());
    }

    @Test
    void acceptsTheSameCourseForAnotherGroup()
    {
        service.create(new CreateCourseOfferingCommand(course.id(), period.id(),
                List.of(firstGroup.id())));
        service.create(new CreateCourseOfferingCommand(course.id(), period.id(),
                List.of(secondGroup.id())));

        assertEquals(2, service.findByPeriod(period.id()).size());
    }

    @Test
    void rejectsATeacherWhoDoesNotExist()
    {
        assertThrows(IllegalArgumentException.class,
                () -> service.createWithTeacher(new CreateCourseOfferingCommand(course.id(),
                        period.id(), List.of(firstGroup.id())), 99L));
    }

    @Test
    void rejectsAnOfferingWithoutGroups()
    {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.create(new CreateCourseOfferingCommand(course.id(),
                        period.id(), List.of())));

        assertEquals("a course offering needs at least one student group", error.getMessage());
    }

    @Test
    void rejectsTheSameGroupTwice()
    {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.create(new CreateCourseOfferingCommand(course.id(),
                        period.id(), List.of(firstGroup.id(), firstGroup.id()))));

        assertEquals("a student group must appear only once in a course offering",
                error.getMessage());
    }

    @Test
    void rejectsAGroupFromAnotherPeriod()
    {
        StudentGroup otherPeriod = group("G9", 8L);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.create(new CreateCourseOfferingCommand(course.id(),
                        period.id(), List.of(otherPeriod.id()))));

        assertTrue(error.getMessage().contains("G9"));
        assertTrue(error.getMessage().contains("belongs to period 8, not 7"));
    }

    @Test
    void rejectsAnUnknownCourse()
    {
        assertThrows(CourseNotFoundException.class,
                () -> service.create(new CreateCourseOfferingCommand(UUID.randomUUID(),
                        period.id(), List.of(firstGroup.id()))));
    }

    @Test
    void rejectsAnUnknownPeriod()
    {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.create(new CreateCourseOfferingCommand(course.id(),
                        99L, List.of(firstGroup.id()))));

        assertEquals("academic period not found: 99", error.getMessage());
    }

    @Test
    void rejectsAnUnknownGroup()
    {
        UUID unknown = UUID.randomUUID();

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.create(new CreateCourseOfferingCommand(course.id(),
                        period.id(), List.of(unknown))));

        assertEquals("student group not found: " + unknown, error.getMessage());
    }

    @Test
    void detectsAStudentEnrolledInTheOffering()
    {
        service.create(new CreateCourseOfferingCommand(course.id(), period.id(),
                List.of(firstGroup.id())));
        enrollments.add(new GroupEnrollment(UUID.randomUUID(), 42L, firstGroup.id(),
                period.id(), Instant.now(), null));

        assertTrue(service.isEnrolled(course.id(), null, 42L));
        assertTrue(service.isEnrolled(course.id(), firstGroup.id(), 42L));
        assertFalse(service.isEnrolled(course.id(), secondGroup.id(), 42L));
    }

    @Test
    void aStudentWithoutAGroupEnrollmentIsNotEnrolled()
    {
        service.create(new CreateCourseOfferingCommand(course.id(), period.id(),
                List.of(firstGroup.id())));

        assertFalse(service.isEnrolled(course.id(), null, 42L));
    }

    @Test
    void rejectsAnInvalidStudentId()
    {
        assertThrows(IllegalArgumentException.class,
                () -> service.isEnrolled(course.id(), null, 0L));
    }

    private static final class StubGroupEnrollmentService
            implements GroupEnrollmentService
    {
        private final List<GroupEnrollment> members = new ArrayList<>();

        void add(GroupEnrollment enrollment)
        {
            members.add(enrollment);
        }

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
            return members.stream()
                    .filter(member -> member.studentId() == studentId)
                    .toList();
        }
    }

    private StudentGroup group(String code, long periodId)
    {
        StudentGroup group = new StudentGroup(code, "Group " + code, "unit-1", periodId);
        groups.add(group);
        return group;
    }
}
