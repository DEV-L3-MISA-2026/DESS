package com.dess.academic.application;

import java.time.LocalDate;
import java.util.UUID;

/**
 * @brief Input of {@link TeachingPatternService#generate(GenerateTeachingPatternCommand)}.
 *
 * @param patternId pattern to unfold
 * @param from first calendar date of the term range, inclusive
 * @param to last calendar date of the term range, inclusive
 * @param generatedBy account that triggers the generation
 */
public record GenerateTeachingPatternCommand(UUID patternId, LocalDate from, LocalDate to,
                                            String generatedBy)
{
}
