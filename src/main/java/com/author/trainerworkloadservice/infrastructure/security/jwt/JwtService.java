package com.author.trainerworkloadservice.infrastructure.security.jwt;

import com.author.trainerworkloadservice.application.security.JwtClaims;
import com.author.trainerworkloadservice.application.security.JwtTokenValidator;
import com.author.trainerworkloadservice.infrastructure.security.config.SecurityProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Clock;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Optional;

@Component
public class JwtService implements JwtTokenValidator {
    private static final Logger LOG = LoggerFactory.getLogger(JwtService.class);
    private static final String CLAIM_ROLES = "roles";
    private static final int MIN_SECRET_KEY_BYTES = 32;
    private static final String EMPTY_SECRET_MESSAGE = "JWT secret must not be blank";
    private static final String WEAK_SECRET_MESSAGE = "JWT secret must be at least 256 bits";

    private final SecretKey signingKey;
    private final Clock clock;

    public JwtService(SecurityProperties securityProperties, Clock clock) {
        String secret = securityProperties.getJwt().getSecret();

        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException(EMPTY_SECRET_MESSAGE);
        }

        byte[] keyBytes = Decoders.BASE64.decode(secret);

        if (keyBytes.length < MIN_SECRET_KEY_BYTES) {
            throw new IllegalArgumentException(WEAK_SECRET_MESSAGE);
        }

        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.clock = clock;
    }

    @Override
    public Optional<JwtClaims> parseToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }

        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            String username = claims.getSubject();
            Date expiration = claims.getExpiration();

            if (username == null || username.isBlank() || expiration == null) {
                return Optional.empty();
            }

            List<String> roles = extractRoles(claims.get(CLAIM_ROLES));

            return Optional.of(new JwtClaims(claims.getId(), username, roles, expiration.toInstant()));
        } catch (JwtException | IllegalArgumentException exception) {
            LOG.debug("Failed to parse JWT token: {}", exception.getMessage());

            return Optional.empty();
        }
    }

    private static List<String> extractRoles(Object rawRoles) {
        if (!(rawRoles instanceof Collection<?> collection)) {
            return List.of();
        }

        return collection.stream()
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .toList();
    }
}
