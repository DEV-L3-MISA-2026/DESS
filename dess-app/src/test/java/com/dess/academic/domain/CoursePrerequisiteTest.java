package com.dess.academic.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class CoursePrerequisiteTest
{
    private static final UUID COURSE_ID = UUID.randomUUID();
    private static final UUID REQUIRED_ID = UUID.randomUUID();

    @Test
    void createsAPrerequisiteWithItsMinimumGrade()
    {
        CoursePrerequisite prerequisite = CoursePrerequisite.create(COURSE_ID, REQUIRED_ID,
                new BigDecimal("10.50"));

        assertEquals(COURSE_ID, prerequisite.courseId());
        assertEquals(REQUIRED_ID, prerequisite.requiredCourseId());
        assertEquals(0, new BigDecimal("10.50").compareTo(prerequisite.minimumGrade()));
        assertNotNull(prerequisite.createdAt());
    }

    @Test
    void acceptsAZeroGrade()
    {
        CoursePrerequisite prerequisite = CoursePrerequisite.create(COURSE_ID, REQUIRED_ID,
                BigDecimal.ZERO);

        assertEquals(0, BigDecimal.ZERO.compareTo(prerequisite.minimumGrade()));
    }

    @Test
    void rejectsACourseAsItsOwnPrerequisite()
    {
        assertThrows(IllegalArgumentException.class,
                () -> CoursePrerequisite.create(COURSE_ID, COURSE_ID, BigDecimal.TEN));
    }

    @Test
    void rejectsMissingIds()
    {
        assertThrows(NullPointerException.class,
                () -> new CoursePrerequisite(null, REQUIRED_ID, BigDecimal.TEN, Instant.now()));
        assertThrows(NullPointerException.class,
                () -> new CoursePrerequisite(COURSE_ID, null, BigDecimal.TEN, Instant.now()));
        assertThrows(NullPointerException.class,
                () -> new CoursePrerequisite(COURSE_ID, REQUIRED_ID, null, Instant.now()));
        assertThrows(NullPointerException.class,
                () -> new CoursePrerequisite(COURSE_ID, REQUIRED_ID, BigDecimal.TEN, null));
    }

    @Test
    void rejectsANegativeGrade()
    {
        assertThrows(IllegalArgumentException.class,
                () -> CoursePrerequisite.create(COURSE_ID, REQUIRED_ID, new BigDecimal("-0.01")));
    }

    @Test
    void rejectsAGradeWithMoreThanTwoDecimals()
    {
        assertThrows(IllegalArgumentException.class,
                () -> CoursePrerequisite.create(COURSE_ID, REQUIRED_ID, new BigDecimal("10.555")));
    }
}
