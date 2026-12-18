package com.author.trainerworkloadservice.infrastructure.security.jwt;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;

import java.util.Optional;

public final class BearerTokenResolver {
    private static final String BEARER_PREFIX = "Bearer ";
    private static final int PREFIX_START_INDEX = 0;

    private BearerTokenResolver() {
    }

    public static Optional<String> resolve(HttpServletRequest request) {
        return resolveHeader(request.getHeader(HttpHeaders.AUTHORIZATION));
    }

    public static Optional<String> resolveHeader(String header) {
        if (header == null || !header.regionMatches(
                true,
                PREFIX_START_INDEX,
                BEARER_PREFIX,
                PREFIX_START_INDEX,
                BEARER_PREFIX.length())) {
            return Optional.empty();
        }

        String token = header.substring(BEARER_PREFIX.length()).trim();

        return token.isEmpty() ? Optional.empty() : Optional.of(token);
    }
}
