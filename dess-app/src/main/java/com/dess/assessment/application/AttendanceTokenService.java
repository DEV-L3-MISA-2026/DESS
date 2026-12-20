package com.dess.assessment.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import jakarta.enterprise.context.ApplicationScoped;

/**
 * Signed personal attendance token shown as a QR code in the student
 * space only, never displayed in the room.
 *
 * <p>The payload carries the session id, the internal person id and
 * an expiry instant. The registration number is never in clear. The
 * signature is HMAC SHA-256 with a server secret from the
 * {@code DESS_ATTENDANCE_QR_SECRET} environment variable or the
 * {@code dess.attendance.qr.secret} system property. Without a
 * configured secret an ephemeral one is generated for this JVM:
 * tokens then stop working at restart and the student simply
 * reloads the page. Set the secret in production.</p>
 *
 * <p>A short code is derived the same way for manual entry when the
 * camera cannot be used.</p>
 */
@ApplicationScoped
public class AttendanceTokenService
{
    public record Claims(UUID sessionId, long personId, OffsetDateTime expiresAt)
    {
    }

    private final byte[] secret;

    public AttendanceTokenService()
    {
        this(configuredSecret());
    }

    /** Test seam with an explicit secret. */
    public AttendanceTokenService(String secret)
    {
        if (secret == null || secret.isBlank())
        {
            throw new IllegalArgumentException("attendance QR secret is required");
        }
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    private static String configuredSecret()
    {
        String value = System.getProperty("dess.attendance.qr.secret");
        if (value == null || value.isBlank())
        {
            value = System.getenv("DESS_ATTENDANCE_QR_SECRET");
        }
        if (value == null || value.isBlank())
        {
            byte[] generated = new byte[32];
            new SecureRandom().nextBytes(generated);
            value = Base64.getEncoder().encodeToString(generated);
        }
        return value;
    }

    /** Token for one candidate of one session, expiring at the given instant. */
    public String issue(UUID sessionId, long personId, OffsetDateTime expiresAt)
    {
        String payload = sessionId + "|" + personId + "|"
                + expiresAt.toEpochSecond();
        return "v1." + encode(payload.getBytes(StandardCharsets.UTF_8))
                + "." + encode(sign(payload));
    }

    /**
     * Verifies signature and expiry. Empty when the token is malformed,
     * forged or expired; the caller tells the reason apart with
     * {@link #isExpired(String, OffsetDateTime)}.
     */
    public Optional<Claims> verify(String token, OffsetDateTime now)
    {
        Optional<Claims> claims = parseSigned(token);
        if (claims.isEmpty() || !claims.get().expiresAt().isAfter(now))
        {
            return Optional.empty();
        }
        return claims;
    }

    /** True when the signature is valid but the expiry has passed. */
    public boolean isExpired(String token, OffsetDateTime now)
    {
        return parseSigned(token)
                .map(claims -> !claims.expiresAt().isAfter(now))
                .orElse(false);
    }

    private Optional<Claims> parseSigned(String token)
    {
        if (token == null)
        {
            return Optional.empty();
        }
        String[] parts = token.trim().split("\\.", -1);
        if (parts.length != 3 || !"v1".equals(parts[0]))
        {
            return Optional.empty();
        }
        try
        {
            String payload = new String(Base64.getUrlDecoder().decode(parts[1]),
                    StandardCharsets.UTF_8);
            byte[] signature = Base64.getUrlDecoder().decode(parts[2]);
            if (!MessageDigest.isEqual(sign(payload), signature))
            {
                return Optional.empty();
            }
            String[] fields = payload.split("\\|", -1);
            if (fields.length != 3)
            {
                return Optional.empty();
            }
            return Optional.of(new Claims(UUID.fromString(fields[0]),
                    Long.parseLong(fields[1]),
                    OffsetDateTime.ofInstant(
                            java.time.Instant.ofEpochSecond(Long.parseLong(fields[2])),
                            java.time.ZoneOffset.UTC)));
        }
        catch (RuntimeException exception)
        {
            return Optional.empty();
        }
    }

    /**
     * Short manual code for one candidate of one session, eight
     * characters, grouped for reading aloud. It proves the same
     * binding as the QR token without a camera.
     */
    public String manualCode(UUID sessionId, long personId)
    {
        byte[] digest = sign("code|" + sessionId + "|" + personId);
        String alphabet = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
        StringBuilder code = new StringBuilder();
        for (int index = 0; index < 8; index++)
        {
            code.append(alphabet.charAt((digest[index] & 0xff) % alphabet.length()));
        }
        return code.substring(0, 4) + "-" + code.substring(4);
    }

    /** Constant time comparison of a typed code with the expected one. */
    public boolean codeMatches(UUID sessionId, long personId, String typed)
    {
        if (typed == null)
        {
            return false;
        }
        String normalized = typed.replace("-", "").replace(" ", "")
                .toUpperCase(java.util.Locale.ROOT);
        String expected = manualCode(sessionId, personId).replace("-", "");
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                normalized.getBytes(StandardCharsets.UTF_8));
    }

    private byte[] sign(String payload)
    {
        try
        {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        }
        catch (Exception exception)
        {
            throw new IllegalStateException("attendance token signing failed", exception);
        }
    }

    private static String encode(byte[] bytes)
    {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
