package com.dess.academic.application.spi;

import java.util.Optional;
import java.util.UUID;

import com.dess.academic.domain.StudentGroup;

/**
 * @brief Read-only access to student groups for the teaching path.
 *
 * <p>The offering and session services need the period and the code of a group.
 * They depend on this small port instead of the JPA repository, so the domain
 * rules stay testable without a database.</p>
 */
public interface StudentGroupLookup
{
    /**
     * @param id group id
     * @return the stored group, or an empty result
     */
    Optional<StudentGroup> findById(UUID id);

    /**
     * @brief Tells whether a group has child groups, so it is not a class.
     * @param id group id
     * @return true when at least one group names it as parent; false by default
     */
    default boolean hasChildren(UUID id)
    {
        return false;
    }
}
