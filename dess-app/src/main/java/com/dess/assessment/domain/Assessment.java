package com.dess.assessment.domain;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.UUID;

/**
 * @brief What is evaluated: an exam, a test or a practical evaluation.
 *
 * <p>An assessment is a definition, not an event. The event is the
 * exam session, owned by Christian, which takes place at one time and
 * in one room. One assessment can be held in several sessions.</p>
 *
 * <p>The assessment is associated with a course. The academic module
 * has no course offering yet, so the link is the course id, checked
 * through the academic application interface. When a course offering
 * lands, this link should move to the offering id.</p>
 *
 * <p>An assessment may also name the class (student group) it is for,
 * chosen in the creation dialog. The group link is optional: assessments
 * created before it existed carry no group, and creation is not blocked
 * when no group exists yet. Naming a group does not by itself change
 * eligibility; that rule still comes from the eligibility service.</p>
 *
 * <p>Rules of the model:</p>
 * <ul>
 *   <li>The title is required and has at most 200 characters.</li>
 *   <li>The maximum score is greater than zero and has at most two
 *       decimal places. It is stored as a decimal, never as a float,
 *       so that scores stay exact.</li>
 *   <li>The duration is a positive number of minutes. A missing,
 *       zero or negative duration is rejected. The unit is minutes,
 *       and nothing else: there is no second unit.</li>
 *   <li>Instants are stored in UTC. Any offset given by a caller is
 *       converted to UTC on construction.</li>
 *   <li>An assessment is never deleted. It is deactivated when it
 *       must no longer accept new results.</li>
 * </ul>
 */
public record Assessment(UUID id, UUID courseId, UUID studentGroupId, String title,
                         AssessmentType type,
                         BigDecimal maximumScore, int durationMinutes, boolean active,
                         OffsetDateTime createdAt, UUID retakeOf)
{
    public Assessment
    {
        if (retakeOf != null && retakeOf.equals(id))
        {
            throw new IllegalArgumentException("an assessment cannot be a retake of itself");
        }
        Objects.requireNonNull(id, "id is required");
        Objects.requireNonNull(courseId, "courseId is required");
        if (title == null || title.isBlank())
        {
            throw new IllegalArgumentException("title is required");
        }
        if (title.length() > 200)
        {
            throw new IllegalArgumentException("title must contain at most 200 characters");
        }
        Objects.requireNonNull(type, "type is required");
        Objects.requireNonNull(maximumScore, "maximumScore is required");
        if (maximumScore.compareTo(BigDecimal.ZERO) <= 0)
        {
            throw new IllegalArgumentException("maximumScore must be greater than zero");
        }
        if (maximumScore.scale() > 2)
        {
            throw new IllegalArgumentException("maximumScore must have at most two decimal places");
        }
        if (maximumScore.compareTo(new BigDecimal("9999.99")) > 0)
        {
            throw new IllegalArgumentException("maximumScore must be at most 9999.99");
        }
        if (durationMinutes <= 0)
        {
            throw new IllegalArgumentException("durationMinutes must be greater than zero");
        }
        Objects.requireNonNull(createdAt, "createdAt is required");
        title = title.trim();
        createdAt = createdAt.withOffsetSameInstant(ZoneOffset.UTC);
    }

    /**
     * @brief Creates an active assessment with a new id and creation time.
     *
     * @param courseId the course this assessment evaluates
     * @param title the title shown to teachers and students
     * @param type the kind of evaluation
     * @param maximumScore the highest score a result can carry
     * @param durationMinutes the duration of the assessment, in minutes, greater than zero
     * @return the new assessment
     */
    public Assessment(UUID id, UUID courseId, String title, AssessmentType type,
                      BigDecimal maximumScore, int durationMinutes, boolean active,
                      OffsetDateTime createdAt)
    {
        this(id, courseId, null, title, type, maximumScore, durationMinutes,
                active, createdAt, null);
    }

    /** A normal assessment, not a retake, for a class group. */
    public Assessment(UUID id, UUID courseId, UUID studentGroupId, String title,
                      AssessmentType type, BigDecimal maximumScore, int durationMinutes,
                      boolean active, OffsetDateTime createdAt)
    {
        this(id, courseId, studentGroupId, title, type, maximumScore, durationMinutes,
                active, createdAt, null);
    }

    /**
     * @brief Creates an active retake of a normal assessment (DEC-2).
     *
     * <p>A retake is a new assessment for the same course and class group. The caller
     * checks that the original already had a normal exam session.</p>
     *
     * @param original the normal assessment this one retakes
     * @param title the title shown to teachers and students
     * @param type the kind of evaluation
     * @param maximumScore the highest score a result can carry
     * @param durationMinutes the duration, in minutes, greater than zero
     * @return the new retake
     */
    public static Assessment createRetake(Assessment original, String title,
                                          AssessmentType type, BigDecimal maximumScore,
                                          int durationMinutes)
    {
        Objects.requireNonNull(original, "original is required");
        if (original.isRetake())
        {
            throw new IllegalArgumentException("a retake cannot be retaken");
        }
        return new Assessment(UUID.randomUUID(), original.courseId(), original.studentGroupId(),
                title, type, maximumScore, durationMinutes, true,
                OffsetDateTime.now(ZoneOffset.UTC), original.id());
    }

    /**
     * @return true when this assessment retakes another one
     */
    public boolean isRetake()
    {
        return retakeOf != null;
    }

    public static Assessment create(UUID courseId, String title, AssessmentType type,
                                    BigDecimal maximumScore, int durationMinutes)
    {
        return create(courseId, null, title, type, maximumScore, durationMinutes);
    }

    /**
     * @brief Creates an active assessment for a class group.
     *
     * @param courseId the course this assessment evaluates
     * @param studentGroupId the class group it is for, or null for no group
     * @param title the title shown to teachers and students
     * @param type the kind of evaluation
     * @param maximumScore the highest score a result can carry
     * @param durationMinutes the duration of the assessment, in minutes, greater than zero
     * @return the new assessment
     */
    public static Assessment create(UUID courseId, UUID studentGroupId, String title,
                                    AssessmentType type, BigDecimal maximumScore,
                                    int durationMinutes)
    {
        return new Assessment(UUID.randomUUID(), courseId, studentGroupId, title, type,
                maximumScore, durationMinutes, true,
                OffsetDateTime.now(ZoneOffset.UTC));
    }

    /**
     * @brief Returns a copy of this assessment that no longer accepts new results.
     *
     * <p>Existing results are kept. Only the active flag changes.</p>
     *
     * @return the deactivated assessment
     */
    public Assessment deactivated()
    {
        return new Assessment(id, courseId, studentGroupId, title, type, maximumScore,
                durationMinutes, false, createdAt, retakeOf);
    }

    /**
     * @brief Returns a copy of this assessment that accepts new results again.
     *
     * <p>Only the active flag changes. Existing results are kept.</p>
     *
     * @return the reactivated assessment
     */
    public Assessment reactivated()
    {
        return new Assessment(id, courseId, studentGroupId, title, type, maximumScore,
                durationMinutes, true, createdAt, retakeOf);
    }

    /**
     * @brief Returns a copy of this assessment with edited definition fields.
     *
     * <p>The id, the active flag and the creation time are preserved, so
     * existing results and exam sessions keep pointing at the same
     * definition. The same validation as creation applies.</p>
     *
     * @param courseId the course this assessment evaluates
     * @param title the title shown to teachers and students
     * @param type the kind of evaluation
     * @param maximumScore the highest score a result can carry
     * @param durationMinutes the duration of the assessment, in minutes, greater than zero
     * @return the updated assessment
     */
    public Assessment updated(UUID courseId, String title, AssessmentType type,
                              BigDecimal maximumScore, int durationMinutes)
    {
        return updated(courseId, studentGroupId, title, type, maximumScore,
                durationMinutes);
    }

    /**
     * @brief Returns a copy with edited fields, including the class group.
     *
     * @param courseId the course this assessment evaluates
     * @param studentGroupId the class group it is for, or null for no group
     * @param title the title shown to teachers and students
     * @param type the kind of evaluation
     * @param maximumScore the highest score a result can carry
     * @param durationMinutes the duration of the assessment, in minutes, greater than zero
     * @return the updated assessment
     */
    public Assessment updated(UUID courseId, UUID studentGroupId, String title,
                              AssessmentType type, BigDecimal maximumScore,
                              int durationMinutes)
    {
        return new Assessment(id, courseId, studentGroupId, title, type, maximumScore,
                durationMinutes, active, createdAt, retakeOf);
    }
}
