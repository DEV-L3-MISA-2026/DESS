package com.dess.academic.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;

import org.junit.jupiter.api.Test;

class TeachingAssignmentTest
{
    @Test
    void createsAnAssignment()
    {
        UUID offeringId = UUID.randomUUID();

        TeachingAssignment assignment = TeachingAssignment.create(offeringId, 42L);

        assertNotNull(assignment.id());
        assertEquals(offeringId, assignment.courseOfferingId());
        assertEquals(42L, assignment.teacherPersonId());
        assertNotNull(assignment.assignedAt());
    }

    @Test
    void rejectsANonPositiveTeacherId()
    {
        assertThrows(IllegalArgumentException.class,
                () -> TeachingAssignment.create(UUID.randomUUID(), 0));
    }

    @Test
    void rejectsAMissingOffering()
    {
        assertThrows(NullPointerException.class,
                () -> TeachingAssignment.create(null, 42L));
    }
}
