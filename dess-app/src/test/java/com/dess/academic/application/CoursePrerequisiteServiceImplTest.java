package com.dess.academic.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.academic.application.impl.CoursePrerequisiteServiceImpl;
import com.dess.academic.application.spi.CoursePrerequisiteRepository;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.CoursePrerequisite;
import com.dess.academic.exception.CourseNotFoundException;
import com.dess.academic.exception.CoursePrerequisiteCycleException;
import com.dess.academic.exception.CoursePrerequisiteNotFoundException;
import com.dess.academic.exception.DuplicateCoursePrerequisiteException;
import com.dess.academic.infrastructure.CourseRepository;

class CoursePrerequisiteServiceImplTest
{
    private static final BigDecimal PASS_GRADE = new BigDecimal("10.00");

    private InMemoryCourseRepository courses;
    private InMemoryCoursePrerequisiteRepository prerequisites;
    private CoursePrerequisiteServiceImpl service;

    private Course algorithms;
    private Course mathematics;
    private Course physics;

    @BeforeEach
    void setUp()
    {
        courses = new InMemoryCourseRepository();
        prerequisites = new InMemoryCoursePrerequisiteRepository();
        service = new CoursePrerequisiteServiceImpl(prerequisites, courses);

        algorithms = courses.save(Course.create("INF101", "Algorithmique"));
        mathematics = courses.save(Course.create("MATH101", "Mathématiques"));
        physics = courses.save(Course.create("PHY101", "Physique"));
    }

    @Test
    void addsAPrerequisiteAndReturnsTheRequiredCourseDetails()
    {
        CoursePrerequisiteView view = service.add(new AddCoursePrerequisiteCommand(
                algorithms.id(), mathematics.id(), PASS_GRADE));

        assertEquals(algorithms.id(), view.courseId());
        assertEquals(mathematics.id(), view.requiredCourseId());
        assertEquals("MATH101", view.requiredCourseCode());
        assertEquals("Mathématiques", view.requiredCourseTitle());
        assertEquals(0, PASS_GRADE.compareTo(view.minimumGrade()));
        assertTrue(prerequisites.find(algorithms.id(), mathematics.id()).isPresent());
    }

    @Test
    void rejectsAnUnknownCourse()
    {
        assertThrows(CourseNotFoundException.class,
                () -> service.add(new AddCoursePrerequisiteCommand(UUID.randomUUID(),
                        mathematics.id(), PASS_GRADE)));
    }

    @Test
    void rejectsAnUnknownRequiredCourse()
    {
        assertThrows(CourseNotFoundException.class,
                () -> service.add(new AddCoursePrerequisiteCommand(algorithms.id(),
                        UUID.randomUUID(), PASS_GRADE)));
    }

    @Test
    void rejectsACourseAsItsOwnPrerequisite()
    {
        assertThrows(IllegalArgumentException.class,
                () -> service.add(new AddCoursePrerequisiteCommand(algorithms.id(),
                        algorithms.id(), PASS_GRADE)));
    }

    @Test
    void rejectsADuplicatePrerequisite()
    {
        service.add(new AddCoursePrerequisiteCommand(algorithms.id(), mathematics.id(),
                PASS_GRADE));

        assertThrows(DuplicateCoursePrerequisiteException.class,
                () -> service.add(new AddCoursePrerequisiteCommand(algorithms.id(),
                        mathematics.id(), new BigDecimal("12.00"))));
    }

    @Test
    void rejectsADirectCycle()
    {
        service.add(new AddCoursePrerequisiteCommand(algorithms.id(), mathematics.id(),
                PASS_GRADE));

        CoursePrerequisiteCycleException error = assertThrows(
                CoursePrerequisiteCycleException.class,
                () -> service.add(new AddCoursePrerequisiteCommand(mathematics.id(),
                        algorithms.id(), PASS_GRADE)));

        assertEquals(List.of("MATH101", "INF101", "MATH101"), error.path());
        assertEquals(1, prerequisites.findAll().size());
    }

    @Test
    void rejectsAnIndirectCycle()
    {
        service.add(new AddCoursePrerequisiteCommand(algorithms.id(), mathematics.id(),
                PASS_GRADE));
        service.add(new AddCoursePrerequisiteCommand(mathematics.id(), physics.id(),
                PASS_GRADE));

        CoursePrerequisiteCycleException error = assertThrows(
                CoursePrerequisiteCycleException.class,
                () -> service.add(new AddCoursePrerequisiteCommand(physics.id(),
                        algorithms.id(), PASS_GRADE)));

        assertEquals(List.of("PHY101", "INF101", "MATH101", "PHY101"), error.path());
        assertEquals(2, prerequisites.findAll().size());
    }

    @Test
    void allowsADiamondWithoutACycle()
    {
        service.add(new AddCoursePrerequisiteCommand(algorithms.id(), physics.id(), PASS_GRADE));
        service.add(new AddCoursePrerequisiteCommand(mathematics.id(), physics.id(),
                PASS_GRADE));
        service.add(new AddCoursePrerequisiteCommand(algorithms.id(), mathematics.id(),
                PASS_GRADE));

        assertEquals(3, prerequisites.findAll().size());
    }

    @Test
    void removesAPrerequisite()
    {
        service.add(new AddCoursePrerequisiteCommand(algorithms.id(), mathematics.id(),
                PASS_GRADE));

        service.remove(algorithms.id(), mathematics.id());

        assertTrue(prerequisites.find(algorithms.id(), mathematics.id()).isEmpty());
        assertEquals(List.of(), service.listForCourse(algorithms.id()));
    }

    @Test
    void rejectsRemovingAnUnknownPrerequisite()
    {
        assertThrows(CoursePrerequisiteNotFoundException.class,
                () -> service.remove(algorithms.id(), mathematics.id()));
    }

    @Test
    void listsNothingWhenTheCourseHasNoPrerequisite()
    {
        assertEquals(List.of(), service.listForCourse(algorithms.id()));
    }

    @Test
    void listsPrerequisitesSortedByRequiredCourseCode()
    {
        service.add(new AddCoursePrerequisiteCommand(algorithms.id(), physics.id(), PASS_GRADE));
        service.add(new AddCoursePrerequisiteCommand(algorithms.id(), mathematics.id(),
                PASS_GRADE));

        assertEquals(List.of("MATH101", "PHY101"),
                service.listForCourse(algorithms.id()).stream()
                        .map(CoursePrerequisiteView::requiredCourseCode)
                        .toList());
    }

    @Test
    void rejectsListingAnUnknownCourse()
    {
        assertThrows(CourseNotFoundException.class,
                () -> service.listForCourse(UUID.randomUUID()));
    }

    @Test
    void rejectsAMissingCommandOrGrade()
    {
        assertThrows(IllegalArgumentException.class, () -> service.add(null));
        assertThrows(NullPointerException.class,
                () -> service.add(new AddCoursePrerequisiteCommand(algorithms.id(),
                        mathematics.id(), null)));
    }

    @Test
    void rejectsANegativeGrade()
    {
        assertThrows(IllegalArgumentException.class,
                () -> service.add(new AddCoursePrerequisiteCommand(algorithms.id(),
                        mathematics.id(), new BigDecimal("-1"))));
    }

    private static final class InMemoryCourseRepository implements CourseRepository
    {
        private final Map<UUID, Course> values = new LinkedHashMap<>();

        @Override
        public Course save(Course course)
        {
            values.put(course.id(), course);
            return course;
        }

        @Override
        public Optional<Course> findById(UUID id)
        {
            return Optional.ofNullable(values.get(id));
        }

        @Override
        public Optional<Course> findByCode(String code)
        {
            return values.values().stream()
                    .filter(course -> course.code().equals(code))
                    .findFirst();
        }

        @Override
        public boolean existsByCode(String code)
        {
            return findByCode(code).isPresent();
        }

        @Override
        public List<Course> findAll()
        {
            return values.values().stream()
                    .sorted((left, right) -> left.code().compareTo(right.code()))
                    .toList();
        }
    }

    private static final class InMemoryCoursePrerequisiteRepository
            implements CoursePrerequisiteRepository
    {
        private final Map<String, CoursePrerequisite> values = new LinkedHashMap<>();

        @Override
        public CoursePrerequisite save(CoursePrerequisite prerequisite)
        {
            values.put(key(prerequisite.courseId(), prerequisite.requiredCourseId()),
                    prerequisite);
            return prerequisite;
        }

        @Override
        public Optional<CoursePrerequisite> find(UUID courseId, UUID requiredCourseId)
        {
            return Optional.ofNullable(values.get(key(courseId, requiredCourseId)));
        }

        @Override
        public List<CoursePrerequisite> findByCourse(UUID courseId)
        {
            return values.values().stream()
                    .filter(prerequisite -> prerequisite.courseId().equals(courseId))
                    .toList();
        }

        @Override
        public List<CoursePrerequisite> findAll()
        {
            return List.copyOf(values.values());
        }

        @Override
        public void delete(CoursePrerequisite prerequisite)
        {
            values.remove(key(prerequisite.courseId(), prerequisite.requiredCourseId()));
        }

        private static String key(UUID courseId, UUID requiredCourseId)
        {
            return courseId + "|" + requiredCourseId;
        }
    }
}
