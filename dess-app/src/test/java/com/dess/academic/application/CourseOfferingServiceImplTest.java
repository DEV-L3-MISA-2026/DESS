package com.dess.academic.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.academic.application.impl.CourseOfferingServiceImpl;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.exception.CourseNotFoundException;
import com.dess.academic.infrastructure.CourseRepository;

class CourseOfferingServiceImplTest
{
    private TeachingPathFakes.InMemoryCourseRepository courses;
    private TeachingPathFakes.InMemoryPeriodRepository periods;
    private TeachingPathFakes.InMemoryStudentGroupLookup groups;
    private TeachingPathFakes.InMemoryCourseOfferingRepository offerings;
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
        service = new CourseOfferingServiceImpl(offerings, courses, periods, groups);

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

    private StudentGroup group(String code, long periodId)
    {
        StudentGroup group = new StudentGroup(code, "Group " + code, "unit-1", periodId);
        groups.add(group);
        return group;
    }
}
