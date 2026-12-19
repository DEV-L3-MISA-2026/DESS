package com.dess.assessment.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class AttendanceTokenServiceTest
{
    private final AttendanceTokenService tokens =
            new AttendanceTokenService("test-secret-for-attendance");
    private final UUID sessionId = UUID.randomUUID();
    private final OffsetDateTime now =
            OffsetDateTime.of(2026, 12, 21, 8, 0, 0, 0, ZoneOffset.UTC);

    @Test
    void validTokenVerifiesSessionAndPerson()
    {
        String token = tokens.issue(sessionId, 9201L, now.plusHours(3));

        var claims = tokens.verify(token, now);

        assertTrue(claims.isPresent());
        assertEquals(sessionId, claims.get().sessionId());
        assertEquals(9201L, claims.get().personId());
    }

    @Test
    void expiredTokenIsRefusedAndNamedExpired()
    {
        String token = tokens.issue(sessionId, 9201L, now.minusMinutes(1));

        assertTrue(tokens.verify(token, now).isEmpty());
        assertTrue(tokens.isExpired(token, now));
    }

    @Test
    void forgedTokenIsRefused()
    {
        String token = tokens.issue(sessionId, 9201L, now.plusHours(3));
        String forged = token.substring(0, token.length() - 2) + "AA";

        assertTrue(tokens.verify(forged, now).isEmpty());
        assertFalse(tokens.isExpired(forged, now));
        assertTrue(tokens.verify("not-a-token", now).isEmpty());
        assertTrue(tokens.verify("", now).isEmpty());
    }

    @Test
    void manualCodeMatchesOnlyItsCandidateAndSession()
    {
        String code = tokens.manualCode(sessionId, 9201L);

        assertEquals(9, code.length());
        assertTrue(tokens.codeMatches(sessionId, 9201L, code));
        assertTrue(tokens.codeMatches(sessionId, 9201L,
                code.replace("-", "").toLowerCase(java.util.Locale.ROOT)));
        assertFalse(tokens.codeMatches(sessionId, 9202L, code));
        assertFalse(tokens.codeMatches(UUID.randomUUID(), 9201L, code));
    }
}
