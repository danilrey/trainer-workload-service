package com.author.trainerworkloadservice.infrastructure.security.filter;

import com.author.trainerworkloadservice.application.security.JwtClaims;
import com.author.trainerworkloadservice.application.security.JwtTokenValidator;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {
    private static final String TOKEN = "valid.jwt.token";
    private static final String INVALID_TOKEN = "invalid.jwt.token";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String TOKEN_ID = "jti-1";
    private static final String SUBJECT = "gym-crm-service";
    private static final String RAW_ROLE = "SERVICE";
    private static final String PREFIXED_ROLE = "ROLE_TRAINER";
    private static final String NORMALIZED_SERVICE_ROLE = "ROLE_SERVICE";
    private static final Instant EXPIRES_AT = Instant.parse("2026-06-15T13:00:00Z");

    @Mock
    private JwtTokenValidator jwtTokenValidator;

    @Mock
    private FilterChain filterChain;

    private JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        filter = new JwtAuthenticationFilter(jwtTokenValidator);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void authenticatesValidBearerTokenWithNormalizedRoles() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, BEARER_PREFIX + TOKEN);
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtTokenValidator.parseToken(TOKEN))
                .thenReturn(Optional.of(new JwtClaims(TOKEN_ID, SUBJECT, List.of(RAW_ROLE, PREFIXED_ROLE), EXPIRES_AT)));

        filter.doFilter(request, response, filterChain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(authentication);
        assertEquals(SUBJECT, authentication.getPrincipal());
        Set<String> authorities = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
        assertEquals(Set.of(NORMALIZED_SERVICE_ROLE, PREFIXED_ROLE), authorities);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void leavesSecurityContextEmptyWhenTokenInvalidOrAbsent() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, BEARER_PREFIX + INVALID_TOKEN);
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtTokenValidator.parseToken(INVALID_TOKEN)).thenReturn(Optional.empty());

        filter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
    }
}
