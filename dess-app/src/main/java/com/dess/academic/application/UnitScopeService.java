package com.dess.academic.application;

import com.dess.academic.domain.StudentGroup;
import com.dess.people.application.CreateStudentCommand;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Limits what an account tied to one unit of the institution can see and create (task PPL-4).
 *
 * <p>A scope is a unit identifier. A group is inside the scope when its owning unit is that
 * unit or a unit below it in the institution tree. A student is inside the scope when a
 * current enrollment puts the student in such a group (decision DEC-3: the class of a student
 * is a group). A null scope means the whole institution, so every check passes.</p>
 */
public interface UnitScopeService
{
    /**
     * @param unitId      unit to test
     * @param scopeUnitId scope of the account, or null for the whole institution
     * @return true when the unit is the scope unit or below it
     */
    boolean unitInScope(String unitId, String scopeUnitId);

    /**
     * @param groupId     group to test
     * @param scopeUnitId scope of the account, or null for the whole institution
     * @return true when the group exists and its owning unit is inside the scope
     */
    boolean groupInScope(UUID groupId, String scopeUnitId);

    /**
     * @param scopeUnitId scope of the account, or null for the whole institution
     * @return the active leaf groups inside the scope: the classes a student can be created in
     */
    List<StudentGroup> classesInScope(String scopeUnitId);

    /**
     * @param scopeUnitId scope of the account; must not be null
     * @return identifiers of the students with a current enrollment in a group of the scope
     */
    Set<Long> studentsInScope(String scopeUnitId);

    /**
     * @param studentId   student person identifier
     * @param scopeUnitId scope of the account, or null for the whole institution
     * @return true when the scope is null or the student is enrolled in a group of the scope
     */
    boolean studentInScope(long studentId, String scopeUnitId);

    /**
     * @brief Creates a student and enrolls them in one class of the scope, in one transaction.
     *
     * <p>An account limited to a unit creates students this way, so a new student is never
     * outside its scope. If the enrollment is refused, the student is not created.</p>
     *
     * @param command     the student to create, checked by the people rules
     * @param groupId     leaf group to enroll the student in
     * @param scopeUnitId scope of the account, or null for the whole institution
     * @return the person identifier of the new student
     * @throws com.dess.academic.exception.OutsideUnitScopeException when the group is outside
     *         the scope or unknown
     */
    long createStudentInGroup(CreateStudentCommand command, UUID groupId, String scopeUnitId);
}
