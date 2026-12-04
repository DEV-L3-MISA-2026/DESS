package com.dess.academic.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class CourseOfferingTest
{
    private static final long PERIOD_ID = 7L;
    private static final UUID COURSE_ID = UUID.randomUUID();

    @Test
    void createsAnOfferingWithItsGroups()
    {
        StudentGroup first = group("G1", PERIOD_ID);
        StudentGroup second = group("G2", PERIOD_ID);

        CourseOffering offering = CourseOffering.create(COURSE_ID, PERIOD_ID,
                List.of(first, second));

        assertNotNull(offering.id());
        assertEquals(COURSE_ID, offering.courseId());
        assertEquals(PERIOD_ID, offering.academicPeriodId());
        assertEquals(List.of(first.id(), second.id()), offering.groupIds());
        assertNotNull(offering.createdAt());
    }

    @Test
    void rejectsAnOfferingWithoutGroups()
    {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> CourseOffering.create(COURSE_ID, PERIOD_ID, List.of()));

        assertEquals("a course offering needs at least one student group", error.getMessage());
    }

    @Test
    void rejectsTheSameGroupTwice()
    {
        StudentGroup group = group("G1", PERIOD_ID);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> CourseOffering.create(COURSE_ID, PERIOD_ID, List.of(group, group)));

        assertEquals("a student group must appear only once in a course offering",
                error.getMessage());
    }

    @Test
    void rejectsAGroupFromAnotherPeriod()
    {
        StudentGroup otherPeriod = group("G9", 8L);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> CourseOffering.create(COURSE_ID, PERIOD_ID, List.of(otherPeriod)));

        assertEquals("student group G9 belongs to period 8, not 7", error.getMessage());
    }

    @Test
    void rejectsANonPositivePeriod()
    {
        StudentGroup group = group("G1", PERIOD_ID);

        assertThrows(IllegalArgumentException.class,
                () -> new CourseOffering(UUID.randomUUID(), COURSE_ID, 0,
                        List.of(group.id()), java.time.Instant.now()));
    }

    private static StudentGroup group(String code, long periodId)
    {
        return new StudentGroup(code, "Group " + code, "unit-1", periodId);
    }
}
