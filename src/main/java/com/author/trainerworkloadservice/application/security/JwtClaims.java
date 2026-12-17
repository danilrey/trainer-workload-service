package com.author.trainerworkloadservice.application.security;

import java.time.Instant;
import java.util.List;

public record JwtClaims(String tokenId, String username, List<String> roles, Instant expiresAt) {
    public JwtClaims {
        roles = roles == null ? List.of() : List.copyOf(roles);
    }
}
