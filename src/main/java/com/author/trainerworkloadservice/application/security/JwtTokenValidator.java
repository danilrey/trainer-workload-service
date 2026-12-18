package com.author.trainerworkloadservice.application.security;

import java.util.Optional;

public interface JwtTokenValidator {
    Optional<JwtClaims> parseToken(String token);
}
