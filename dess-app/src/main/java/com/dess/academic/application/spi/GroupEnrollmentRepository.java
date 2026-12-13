package com.dess.academic.application.spi;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.academic.domain.GroupEnrollment;

/**
 * @brief Persistence port for group enrollments.
 *
 * <p>The student and period identifiers are numeric because they point at rows
 * owned by the people module and the {@code period} table. Only the group and
 * the enrollment itself use generated identifiers.</p>
 */
public interface GroupEnrollmentRepository
{
    /**
     * @param enrollment enrollment to insert or update
     * @return the stored enrollment
     */
    GroupEnrollment save(GroupEnrollment enrollment);

    /**
     * @param id enrollment id
     * @return the stored enrollment, or an empty result
     */
    Optional<GroupEnrollment> findById(UUID id);

    /**
     * @param studentId numeric person id of the student
     * @param groupId group id
     * @param periodId academic period id
     * @return true when the same enrollment already exists
     */
    boolean exists(long studentId, UUID groupId, long periodId);

    /**
     * @param enrollmentId enrollment id
     */
    void delete(UUID enrollmentId);

    /**
     * @param groupId group id
     * @param periodId academic period id
     * @return the current enrollments of the group for the period (no exit date),
     *         oldest first
     */
    List<GroupEnrollment> findByGroupAndPeriod(UUID groupId, long periodId);

    /**
     * @param groupId group id
     * @param periodId academic period id
     * @return every enrollment of the group for the period, including past ones
     *         (with an exit date), oldest first
     */
    List<GroupEnrollment> findAllByGroupAndPeriod(UUID groupId, long periodId);

    /**
     * @param studentId numeric person id of the student
     * @return the current enrollments of the student (no exit date), oldest first
     */
    List<GroupEnrollment> findCurrentByStudent(long studentId);

    /**
     * @param exception exception raised while storing an enrollment
     * @return true when the cause is the unique enrollment constraint
     */
    boolean isDuplicateConstraintViolation(RuntimeException exception);
}
