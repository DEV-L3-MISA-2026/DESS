package com.dess.platform.web;

import com.dess.scheduling.application.RoomCapacityExceededException;
import com.dess.assessment.exception.InvalidAssessmentException;
import com.dess.people.exception.DuplicateEmailException;
import com.dess.shared.i18n.Messages;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @brief ErrorMessages picks the most specific localized key and never echoes
 *        the exception text.
 */
class ErrorMessagesTest
{
    @AfterEach
    void clearLocale()
    {
        Messages.clear();
    }

    @Test
    void mapsAKnownFailureToItsKey()
    {
        assertEquals(Messages.get("error.duplicateEmail"),
                ErrorMessages.of(new DuplicateEmailException("someone@example.com")));
    }

    @Test
    void prefersTheMostSpecificType()
    {
        assertEquals(Messages.get("error.invalidAssessment"),
                ErrorMessages.of(new InvalidAssessmentException("course not found")));
    }

    @Test
    void mapsInvalidInputToTheSharedKey()
    {
        assertEquals(Messages.get("error.invalidInput"),
                ErrorMessages.of(new IllegalArgumentException("raw detail")));
    }

    @Test
    void hidesAnUnknownFailureBehindTheGenericMessage()
    {
        assertEquals(Messages.get("error.generic"),
                ErrorMessages.of(new RuntimeException("database said no")));
        assertEquals(Messages.get("error.generic"), ErrorMessages.of(null));
    }

    @Test
    void followsTheCurrentLocale()
    {
        Messages.use(Locale.FRENCH);

        assertEquals(Messages.get(Locale.FRENCH, "error.invalidAssessment"),
                ErrorMessages.of(new InvalidAssessmentException("course not found")));
    }

    @Test
    void namesTheTooSmallRoomAndBothSizes()
    {
        Messages.use(Locale.FRENCH);

        assertEquals("La salle A101 est trop petite : elle accueille 40 personnes et 45 sont attendues.",
                ErrorMessages.of(new RoomCapacityExceededException("A101", 40, 45)));
    }

    @Test
    void aTooSmallRoomIsStillInvalidInputForOlderCallers()
    {
        assertTrue(new RoomCapacityExceededException("A101", 40, 45)
                instanceof IllegalArgumentException);
    }
}
