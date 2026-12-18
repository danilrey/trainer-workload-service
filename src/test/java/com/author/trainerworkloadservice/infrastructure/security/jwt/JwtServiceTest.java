package com.author.trainerworkloadservice.infrastructure.security.jwt;

import com.author.trainerworkloadservice.application.security.JwtClaims;
import com.author.trainerworkloadservice.infrastructure.security.config.SecurityProperties;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {
    private static final String VALID_SECRET = "Y2hhbmdlLXRoaXMtc2VjcmV0LWtleS1mb3ItcHJvZHVjdGlvbi1hdC1sZWFzdC0zMi1ieXRlcw==";
    private static final String OTHER_SECRET = "YW5vdGhlci1zZWNyZXQta2V5LXRoYXQtaXMtYXQtbGVhc3QtMzItYnl0ZXMtbG9uZyE=";
    private static final String WEAK_SECRET = "c2hvcnQ=";
    private static final String BLANK_SECRET = "   ";
    private static final String CLAIM_ROLES = "roles";
    private static final String ROLE_TRAINER = "ROLE_TRAINER";
    private static final String SUBJECT = "John.Doe";
    private static final String TOKEN_ID = "token-123";
    private static final String MALFORMED_TOKEN = "not.a.jwt";
    private static final Instant NOW = Instant.parse("2026-06-15T12:00:00Z");
    private static final long ONE_HOUR_SECONDS = 3600L;

    private final Clock fixedClock = Clock.fixed(NOW, ZoneOffset.UTC);

    @Test
    void parsesValidSignedToken() {
        JwtService jwtService = createService(VALID_SECRET);
        String token = buildToken(VALID_SECRET, SUBJECT, NOW.plusSeconds(ONE_HOUR_SECONDS));

        Optional<JwtClaims> parsed = jwtService.parseToken(token);

        assertTrue(parsed.isPresent());
        assertEquals(TOKEN_ID, parsed.get().tokenId());
        assertEquals(SUBJECT, parsed.get().username());
        assertEquals(List.of(ROLE_TRAINER), parsed.get().roles());
    }

    @Test
    void rejectsExpiredInvalidSignatureAndMalformedTokens() {
        JwtService jwtService = createService(VALID_SECRET);

        String expiredToken = buildToken(VALID_SECRET, SUBJECT, NOW.minusSeconds(ONE_HOUR_SECONDS));
        String wrongKeyToken = buildToken(OTHER_SECRET, SUBJECT, NOW.plusSeconds(ONE_HOUR_SECONDS));
        String blankSubjectToken = buildToken(VALID_SECRET, BLANK_SECRET, NOW.plusSeconds(ONE_HOUR_SECONDS));

        assertTrue(jwtService.parseToken(expiredToken).isEmpty());
        assertTrue(jwtService.parseToken(wrongKeyToken).isEmpty());
        assertTrue(jwtService.parseToken(blankSubjectToken).isEmpty());
        assertTrue(jwtService.parseToken(MALFORMED_TOKEN).isEmpty());
        assertTrue(jwtService.parseToken(BLANK_SECRET).isEmpty());
    }

    @Test
    void rejectsBlankOrWeakSecrets() {
        assertThrows(IllegalArgumentException.class, () -> createService(BLANK_SECRET));
        assertThrows(IllegalArgumentException.class, () -> createService(WEAK_SECRET));
    }

    private JwtService createService(String secret) {
        SecurityProperties properties = new SecurityProperties();
        properties.getJwt().setSecret(secret);

        return new JwtService(properties, fixedClock);
    }

    private static String buildToken(String secret, String subject, Instant expiration) {
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));

        return Jwts.builder()
                .id(TOKEN_ID)
                .subject(subject)
                .claim(CLAIM_ROLES, List.of(ROLE_TRAINER))
                .issuedAt(Date.from(NOW))
                .expiration(Date.from(expiration))
                .signWith(key)
                .compact();
    }
}
