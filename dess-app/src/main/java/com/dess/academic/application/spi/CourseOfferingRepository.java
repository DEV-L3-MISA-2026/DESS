package com.dess.academic.application.spi;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.academic.domain.CourseOffering;

/**
 * @brief Persistence port for course offerings.
 *
 * <p>The application layer uses this interface; the JPA adapter lives in the
 * infrastructure package. No other module reads the offering tables.</p>
 */
public interface CourseOfferingRepository
{
    /**
     * @param offering offering to insert or update
     * @return the stored offering
     */
    CourseOffering save(CourseOffering offering);

    /**
     * @param id offering id
     * @return the stored offering, or an empty result
     */
    Optional<CourseOffering> findById(UUID id);

    /**
     * @param academicPeriodId period id
     * @return the offerings of that period, oldest first
     */
    List<CourseOffering> findByPeriod(long academicPeriodId);

    /**
     * @param courseId course id
     * @return every offering of that course, oldest first
     */
    List<CourseOffering> findByCourse(UUID courseId);
}
