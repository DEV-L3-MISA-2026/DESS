package com.dess.academic.application;

import java.time.LocalDate;
import java.util.List;

import com.dess.academic.domain.TeachingSession;

/**
 * @brief Outcome of {@link TeachingPatternService#generate(GenerateTeachingPatternCommand)}.
 *
 * <p>An occurrence that clashes with an existing reservation is skipped and
 * reported in {@code conflicts}; the rest of the term is still generated. Dates
 * that already have a session for the pattern are ignored, so running the
 * generation twice does not create duplicates.</p>
 *
 * @param created sessions created by this generation, earliest first
 * @param conflicts dates skipped because a resource was already booked
 */
public record TeachingPatternGenerationResult(List<TeachingSession> created,
                                              List<LocalDate> conflicts)
{
    public TeachingPatternGenerationResult
    {
        created = List.copyOf(created);
        conflicts = List.copyOf(conflicts);
    }
}
