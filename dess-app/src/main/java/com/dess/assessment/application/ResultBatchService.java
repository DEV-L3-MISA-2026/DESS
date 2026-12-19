package com.dess.assessment.application;

import java.util.List;
import java.util.UUID;

/**
 * Saves the results of one exam session together (task ASM-2).
 *
 * <p>The batch is all or nothing: the entries are saved in one transaction, so a refused entry
 * leaves every stored result as it was. Nothing is shown as saved before the server confirms
 * the whole batch.</p>
 */
public interface ResultBatchService
{
    /**
     * @brief Records or corrects every entry, or none of them.
     * @param assessmentId  assessment of the session
     * @param examSessionId session the results belong to
     * @param entries       checked entries, one per candidate
     * @param enteredBy     signed-in account
     * @return the saved and unchanged candidates
     * @throws com.dess.assessment.exception.ResultBatchFailedException when one entry is
     *         refused; no entry of the batch is kept
     */
    ResultBatchOutcome saveAll(UUID assessmentId, UUID examSessionId, List<ResultEntry> entries,
                               String enteredBy);
}
