package com.dess.assessment.application;

import java.util.Set;

/**
 * What a saved batch changed.
 *
 * @param saved     candidates whose result was recorded or corrected
 * @param unchanged candidates whose submitted result matched the stored one
 */
public record ResultBatchOutcome(Set<Long> saved, Set<Long> unchanged)
{
    public ResultBatchOutcome
    {
        saved = Set.copyOf(saved);
        unchanged = Set.copyOf(unchanged);
    }
}
