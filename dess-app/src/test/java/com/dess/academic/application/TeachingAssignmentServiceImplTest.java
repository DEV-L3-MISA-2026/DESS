package com.dess.academic.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.academic.application.impl.TeachingAssignmentServiceImpl;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.domain.TeachingAssignment;
import com.dess.academic.exception.CourseOfferingNotFoundException;
import com.dess.academic.exception.DuplicateTeachingAssignmentException;
import com.dess.academic.exception.OfferingAlreadyHasTeacherException;
import com.dess.academic.exception.TeachingAssignmentNotFoundException;

class TeachingAssignmentServiceImplTest
{
    private TeachingPathFakes.InMemoryTeachingAssignmentRepository assignments;
    private TeachingPathFakes.InMemoryCourseOfferingRepository offerings;
    private TeachingPathFakes.FakeTeachingPeopleService people;
    private TeachingAssignmentServiceImpl service;
    private CourseOffering offering;

    @BeforeEach
    void setUp()
    {
        assignments = new TeachingPathFakes.InMemoryTeachingAssignmentRepository();
        offerings = new TeachingPathFakes.InMemoryCourseOfferingRepository();
        people = new TeachingPathFakes.FakeTeachingPeopleService(
                Set.of(7L, 8L, 9L), Set.of(7L, 8L));
        service = new TeachingAssignmentServiceImpl(assignments, offerings, people);

        StudentGroup group = new StudentGroup("G1", "Group G1", "unit-1", 7L);
        offering = offerings.save(CourseOffering.create(UUID.randomUUID(), 7L,
                List.of(group)));
    }

    @Test
    void assignsAndReadsBackTheTeacher()
    {
        TeachingAssignment assignment = service.assign(offering.id(), 7L);

        assertEquals(assignment, assignments.findByOfferingAndTeacher(offering.id(), 7L)
                .orElseThrow());
        assertEquals(List.of(assignment), service.findByOffering(offering.id()));
        assertEquals(7L, assignment.teacherPersonId());
    }

    @Test
    void rejectsADuplicateAssignment()
    {
        service.assign(offering.id(), 7L);

        DuplicateTeachingAssignmentException error = assertThrows(
                DuplicateTeachingAssignmentException.class,
                () -> service.assign(offering.id(), 7L));

        assertTrue(error.getMessage().contains("teacher 7"));
        assertTrue(error.getMessage().contains(offering.id().toString()));
    }

    @Test
    void rejectsASecondTeacherForAnOfferingThatAlreadyHasOne()
    {
        service.assign(offering.id(), 7L);

        OfferingAlreadyHasTeacherException error = assertThrows(
                OfferingAlreadyHasTeacherException.class,
                () -> service.assign(offering.id(), 8L));

        assertTrue(error.getMessage().contains("already has teacher 7"));
        assertTrue(error.getMessage().contains("teacher 8"));
        assertEquals(1, service.findByOffering(offering.id()).size());
    }

    @Test
    void rejectsAnUnknownTeacher()
    {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.assign(offering.id(), 99L));

        assertEquals("teacher not found: 99", error.getMessage());
    }

    @Test
    void rejectsAPersonWithoutATeacherProfile()
    {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.assign(offering.id(), 9L));

        assertEquals("person 9 is not a professor", error.getMessage());
    }

    @Test
    void rejectsAnUnknownOffering()
    {
        UUID unknown = UUID.randomUUID();

        assertThrows(CourseOfferingNotFoundException.class,
                () -> service.assign(unknown, 7L));
    }

    @Test
    void removesAnAssignment()
    {
        service.assign(offering.id(), 7L);

        service.remove(offering.id(), 7L);

        assertTrue(service.findByOffering(offering.id()).isEmpty());
    }

    @Test
    void rejectsRemovingAnAssignmentThatDoesNotExist()
    {
        TeachingAssignmentNotFoundException error = assertThrows(
                TeachingAssignmentNotFoundException.class,
                () -> service.remove(offering.id(), 8L));

        assertTrue(error.getMessage().contains("teacher 8"));
        assertTrue(error.getMessage().contains(offering.id().toString()));
    }
}
