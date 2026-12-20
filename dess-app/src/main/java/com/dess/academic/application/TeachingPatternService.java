package com.dess.academic.application;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.academic.domain.TeachingPattern;

/**
 * @brief Weekly teaching patterns and their dated occurrences.
 *
 * <p>A pattern is the weekly model of a class: one offering, one room and one
 * weekday time range. Generating a term unfolds the pattern into dated teaching
 * sessions through {@link TeachingSessionService}, so every occurrence keeps the
 * existing room, teacher and group conflict rules.</p>
 *
 * <p>Cancelling an occurrence cancels the matching session only. The pattern
 * stays stored, so later generations keep the model.</p>
 */
public interface TeachingPatternService
{
    /**
     * @brief Stores a weekly pattern after checking the offering and the room.
     * @param command offering, room, weekday, time range and creating account
     * @return the persisted pattern
     * @throws com.dess.academic.exception.CourseOfferingNotFoundException when the offering
     *         does not exist
     * @throws IllegalArgumentException when the room is unknown or the command is invalid
     */
    TeachingPattern create(CreateTeachingPatternCommand command);

    /**
     * @param id pattern id
     * @return the stored pattern, or an empty result
     */
    Optional<TeachingPattern> findById(UUID id);

    /**
     * @param courseOfferingId offering id
     * @return the patterns of the offering, oldest first
     */
    List<TeachingPattern> findByOffering(UUID courseOfferingId);

    /**
     * @return every weekly pattern, oldest first
     */
    List<TeachingPattern> findAll();

    /**
     * @brief Unfolds the pattern into dated sessions over a term range.
     *
     * <p>Every date in {@code [from, to]} whose weekday matches the pattern is
     * turned into one session. An occurrence that clashes with an existing
     * reservation is skipped and reported, so the rest of the term is still
     * generated. A date that already has a session for the pattern is ignored,
     * which makes the call idempotent.</p>
     *
     * @param command pattern, inclusive date range and generating account
     * @return the created sessions and the conflicting dates
     * @throws com.dess.academic.exception.TeachingPatternNotFoundException when the pattern
     *         does not exist
     * @throws IllegalArgumentException when the range or the account is invalid
     */
    TeachingPatternGenerationResult generate(GenerateTeachingPatternCommand command);

    /**
     * @brief Cancels one dated occurrence and keeps the pattern.
     * @param patternId pattern that owns the occurrence
     * @param date calendar date of the occurrence to cancel
     * @param cancelledBy account that cancels the occurrence
     * @throws com.dess.academic.exception.TeachingPatternNotFoundException when the pattern
     *         does not exist
     * @throws com.dess.academic.exception.TeachingSessionNotFoundException when no active
     *         session exists for that pattern and date
     * @throws IllegalArgumentException when the date or the account is invalid
     */
    void cancelOccurrence(UUID patternId, LocalDate date, String cancelledBy);

    /**
     * @brief Removes the weekly pattern itself, every week.
     * @param patternId pattern to remove
     */
    void delete(UUID patternId);
}
