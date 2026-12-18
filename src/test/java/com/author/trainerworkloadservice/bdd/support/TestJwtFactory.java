package com.author.trainerworkloadservice.bdd.support;

import com.author.trainerworkloadservice.infrastructure.security.config.SecurityProperties;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

public final class TestJwtFactory {
    private static final String CLAIM_ROLES = "roles";
    private static final long TOKEN_TTL_SECONDS = 3600L;

    private TestJwtFactory() {
    }

    public static String createValidToken(SecurityProperties securityProperties, String subject, List<String> roles) {
        SecretKey signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(securityProperties.getJwt().getSecret()));
        Instant now = Instant.now();

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(subject)
                .claim(CLAIM_ROLES, roles)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(TOKEN_TTL_SECONDS)))
                .signWith(signingKey)
                .compact();
    }
}
