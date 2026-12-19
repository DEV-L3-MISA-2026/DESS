package com.dess.academic.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.academic.application.impl.GroupEnrollmentServiceImpl;
import com.dess.academic.domain.GroupEnrollment;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.exception.AlreadyLeftEnrollmentException;
import com.dess.academic.exception.DuplicateEnrollmentException;
import com.dess.academic.exception.EnrollmentNotFoundException;
import com.dess.academic.exception.GroupNotLeafException;
import com.dess.academic.exception.InvalidEnrollmentException;

class GroupEnrollmentServiceImplTest
{
    private static final long STUDENT_ID = 9000002L;
    private static final long PERIOD_ID = 9000001L;

    private TeachingPathFakes.InMemoryGroupEnrollmentRepository enrollments;
    private TeachingPathFakes.InMemoryStudentGroupLookup groups;
    private GroupEnrollmentServiceImpl service;
    private StudentGroup group;

    @BeforeEach
    void setUp()
    {
        enrollments = new TeachingPathFakes.InMemoryGroupEnrollmentRepository();
        groups = new TeachingPathFakes.InMemoryStudentGroupLookup();
        TeachingPathFakes.FakeTeachingPeopleService people =
                new TeachingPathFakes.FakeTeachingPeopleService(
                        Set.of(STUDENT_ID), Set.of(), Set.of(STUDENT_ID));
        service = new GroupEnrollmentServiceImpl(enrollments, people, groups);

        group = new StudentGroup("G1", "Group G1", "unit-1", PERIOD_ID);
        groups.add(group);
    }

    @Test
    void enrollsAStudentAndListsTheGroup()
    {
        GroupEnrollment created = service.enroll(STUDENT_ID, group.id(), PERIOD_ID);

        assertEquals(created, service.get(created.id()));
        assertEquals(List.of(created),
                service.listByGroupAndPeriod(group.id(), PERIOD_ID));
        assertEquals(STUDENT_ID, created.studentId());
        assertEquals(group.id(), created.groupId());
        assertEquals(PERIOD_ID, created.academicPeriodId());
    }

    @Test
    void enrollsInALeafGroupOnly()
    {
        StudentGroup child = new StudentGroup("G1A", "Group G1A", "unit-1", PERIOD_ID, group.id());
        groups.add(child);

        assertThrows(GroupNotLeafException.class,
                () -> service.enroll(STUDENT_ID, group.id(), PERIOD_ID));
        assertTrue(service.listByGroupAndPeriod(group.id(), PERIOD_ID).isEmpty());

        GroupEnrollment created = service.enroll(STUDENT_ID, child.id(), PERIOD_ID);
        assertEquals(child.id(), created.groupId());
    }

    @Test
    void rejectsAnUnknownStudent()
    {
        InvalidEnrollmentException error = assertThrows(InvalidEnrollmentException.class,
                () -> service.enroll(404L, group.id(), PERIOD_ID));

        assertTrue(error.getMessage().contains("404"));
    }

    @Test
    void rejectsAnUnknownGroup()
    {
        UUID unknown = UUID.randomUUID();

        InvalidEnrollmentException error = assertThrows(InvalidEnrollmentException.class,
                () -> service.enroll(STUDENT_ID, unknown, PERIOD_ID));

        assertTrue(error.getMessage().contains(unknown.toString()));
    }

    @Test
    void rejectsAGroupFromAnotherPeriod()
    {
        InvalidEnrollmentException error = assertThrows(InvalidEnrollmentException.class,
                () -> service.enroll(STUDENT_ID, group.id(), PERIOD_ID + 1));

        assertTrue(error.getMessage().contains("G1"));
        assertTrue(error.getMessage().contains(String.valueOf(PERIOD_ID)));
    }

    @Test
    void rejectsADuplicateEnrollment()
    {
        service.enroll(STUDENT_ID, group.id(), PERIOD_ID);

        DuplicateEnrollmentException error = assertThrows(
                DuplicateEnrollmentException.class,
                () -> service.enroll(STUDENT_ID, group.id(), PERIOD_ID));

        assertTrue(error.getMessage().contains(String.valueOf(STUDENT_ID)));
        assertTrue(error.getMessage().contains(group.id().toString()));
        assertTrue(error.getMessage().contains(String.valueOf(PERIOD_ID)));
    }

    @Test
    void translatesAConcurrentDuplicateInsert()
    {
        enrollments.failSaveWith(new IllegalStateException(
                "ERROR: duplicate key value violates unique constraint \"uq_group_enrollment\""));

        DuplicateEnrollmentException error = assertThrows(
                DuplicateEnrollmentException.class,
                () -> service.enroll(STUDENT_ID, group.id(), PERIOD_ID));

        assertTrue(error.getMessage().contains(String.valueOf(STUDENT_ID)));
    }

    @Test
    void rejectsNonPositiveIdentifiers()
    {
        assertThrows(IllegalArgumentException.class,
                () -> service.enroll(0L, group.id(), PERIOD_ID));
        assertThrows(IllegalArgumentException.class,
                () -> service.enroll(STUDENT_ID, group.id(), 0L));
        assertThrows(NullPointerException.class,
                () -> service.enroll(STUDENT_ID, null, PERIOD_ID));
        assertThrows(IllegalArgumentException.class,
                () -> service.listByGroupAndPeriod(group.id(), 0L));
    }

    @Test
    void enrollmentIsScopedToItsGroupAndPeriod()
    {
        GroupEnrollment created = service.enroll(STUDENT_ID, group.id(), PERIOD_ID);
        StudentGroup otherGroup = new StudentGroup("G2", "Group G2", "unit-1", PERIOD_ID);
        groups.add(otherGroup);

        assertTrue(service.listByGroupAndPeriod(otherGroup.id(), PERIOD_ID).isEmpty());
        assertTrue(service.listByGroupAndPeriod(group.id(), PERIOD_ID + 1).isEmpty());
        assertEquals(created, service.listByGroupAndPeriod(group.id(), PERIOD_ID).get(0));
    }

    @Test
    void leavingAGroupRecordsTheExitDateAndKeepsTheRow()
    {
        GroupEnrollment created = service.enroll(STUDENT_ID, group.id(), PERIOD_ID);

        service.leave(created.id());

        GroupEnrollment after = service.get(created.id());
        assertNotNull(after.leftAt());
        assertFalse(after.isCurrent());
        // La ligne reste lisible dans l'historique complet.
        assertEquals(1, service.listAllByGroupAndPeriod(group.id(), PERIOD_ID).size());
        // Le membre sortant est exclu de la liste courante.
        assertTrue(service.listByGroupAndPeriod(group.id(), PERIOD_ID).isEmpty());
    }

    @Test
    void leavingAnAlreadyLeftGroupFails()
    {
        GroupEnrollment created = service.enroll(STUDENT_ID, group.id(), PERIOD_ID);
        service.leave(created.id());

        assertThrows(AlreadyLeftEnrollmentException.class, () -> service.leave(created.id()));
    }

    @Test
    void leavingAMissingEnrollmentFailsClearly()
    {
        assertThrows(EnrollmentNotFoundException.class,
                () -> service.leave(UUID.randomUUID()));
    }

    @Test
    void gettingAMissingEnrollmentFailsClearly()
    {
        assertThrows(EnrollmentNotFoundException.class,
                () -> service.get(UUID.randomUUID()));
    }
}
