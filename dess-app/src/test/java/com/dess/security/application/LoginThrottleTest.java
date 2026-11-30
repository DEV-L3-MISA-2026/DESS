package com.dess.security.application;

import com.dess.security.application.impl.LoginThrottle;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the failed-login limiter.
 */
class LoginThrottleTest
{
    @Test
    void locksAfterFiveFailures()
    {
        LoginThrottle throttle = new LoginThrottle();
        String key = "admin|127.0.0.1";

        for (int i = 0; i < 4; i++)
        {
            throttle.recordFailure(key);
            assertFalse(throttle.isBlocked(key));
        }

        throttle.recordFailure(key);
        assertTrue(throttle.isBlocked(key));
    }

    @Test
    void successfulLoginClearsTheCounter()
    {
        LoginThrottle throttle = new LoginThrottle();
        String key = "admin|127.0.0.1";

        throttle.recordFailure(key);
        throttle.recordFailure(key);
        throttle.recordSuccess(key);

        for (int i = 0; i < 4; i++)
        {
            throttle.recordFailure(key);
        }

        assertFalse(throttle.isBlocked(key));
    }

    @Test
    void keysAreIndependent()
    {
        LoginThrottle throttle = new LoginThrottle();
        String blocked = "admin|10.0.0.1";
        String other = "admin|10.0.0.2";

        for (int i = 0; i < 5; i++)
        {
            throttle.recordFailure(blocked);
        }

        assertTrue(throttle.isBlocked(blocked));
        assertFalse(throttle.isBlocked(other));
    }

    @Test
    void lockExpiresAfterFiveMinutes()
    {
        // Horloge simulée que l'on peut avancer dans le temps
        java.time.Instant start = java.time.Instant.parse("2026-11-29T10:00:00Z");
        java.util.concurrent.atomic.AtomicReference<java.time.Instant> currentTime =
                new java.util.concurrent.atomic.AtomicReference<>(start);

        java.time.Clock mutableClock = new java.time.Clock()
        {
            @Override
            public java.time.ZoneId getZone()
            {
                return java.time.ZoneOffset.UTC;
            }

            @Override
            public java.time.Clock withZone(java.time.ZoneId zone)
            {
                return this;
            }

            @Override
            public java.time.Instant instant()
            {
                return currentTime.get();
            }
        };

        LoginThrottle throttle = new LoginThrottle(mutableClock);
        String key = "admin|192.168.1.1";

        // 5 échecs consécutifs
        for (int i = 0; i < 5; i++)
        {
            throttle.recordFailure(key);
        }

        // Le compte doit être bloqué immédiatement
        assertTrue(throttle.isBlocked(key), "Le compte doit être bloqué après 5 échecs");

        // 4 minutes plus tard : toujours bloqué
        currentTime.set(start.plus(java.time.Duration.ofMinutes(4)));
        assertTrue(throttle.isBlocked(key), "Le compte doit rester bloqué après 4 minutes");

        // 5 minutes et 1 seconde plus tard : le blocage a expiré
        currentTime.set(start.plus(java.time.Duration.ofMinutes(5)).plusSeconds(1));
        assertFalse(throttle.isBlocked(key), "Le blocage doit être levé après 5 minutes");
    }

    @Test
    void failureWindowExpiresIfIntervalIsLongerThanFiveMinutes()
    {
        // Si les échecs sont espacés de plus de 5 minutes, le compteur repart à 1
        java.time.Instant start = java.time.Instant.parse("2026-11-29T10:00:00Z");
        java.util.concurrent.atomic.AtomicReference<java.time.Instant> currentTime =
                new java.util.concurrent.atomic.AtomicReference<>(start);

        java.time.Clock mutableClock = new java.time.Clock()
        {
            @Override
            public java.time.ZoneId getZone()
            {
                return java.time.ZoneOffset.UTC;
            }

            @Override
            public java.time.Clock withZone(java.time.ZoneId zone)
            {
                return this;
            }

            @Override
            public java.time.Instant instant()
            {
                return currentTime.get();
            }
        };

        LoginThrottle throttle = new LoginThrottle(mutableClock);
        String key = "admin|192.168.1.1";

        // 4 échecs à 10:00
        for (int i = 0; i < 4; i++)
        {
            throttle.recordFailure(key);
        }
        assertFalse(throttle.isBlocked(key));

        // On avance de 6 minutes (au-delà de la fenêtre de 5 minutes)
        currentTime.set(start.plus(java.time.Duration.ofMinutes(6)));

        // Un 5ème échec arrive, mais la fenêtre est réinitialisée : donc failures = 1, pas 5 !
        throttle.recordFailure(key);
        assertFalse(throttle.isBlocked(key), "La fenêtre ayant expiré, le compteur a été réinitialisé");
    }
}
