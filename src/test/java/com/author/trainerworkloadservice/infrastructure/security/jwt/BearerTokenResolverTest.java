package com.author.trainerworkloadservice.infrastructure.security.jwt;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BearerTokenResolverTest {
    private static final String TOKEN_VALUE = "sample.jwt.token";
    private static final String BEARER_HEADER = "Bearer " + TOKEN_VALUE;
    private static final String LOWERCASE_BEARER_HEADER = "bearer " + TOKEN_VALUE;
    private static final String EMPTY_BEARER_HEADER = "Bearer   ";
    private static final String BASIC_HEADER = "Basic dXNlcjpwYXNz";

    @Test
    void extractsTokenFromValidBearerHeaderCaseInsensitively() {
        MockHttpServletRequest standardRequest = new MockHttpServletRequest();
        standardRequest.addHeader(HttpHeaders.AUTHORIZATION, BEARER_HEADER);

        MockHttpServletRequest lowercaseRequest = new MockHttpServletRequest();
        lowercaseRequest.addHeader(HttpHeaders.AUTHORIZATION, LOWERCASE_BEARER_HEADER);

        assertEquals(TOKEN_VALUE, BearerTokenResolver.resolve(standardRequest).orElseThrow());
        assertEquals(TOKEN_VALUE, BearerTokenResolver.resolve(lowercaseRequest).orElseThrow());
    }

    @Test
    void returnsEmptyForMissingEmptyOrNonBearerHeader() {
        MockHttpServletRequest missingHeader = new MockHttpServletRequest();
        MockHttpServletRequest emptyBearer = new MockHttpServletRequest();
        emptyBearer.addHeader(HttpHeaders.AUTHORIZATION, EMPTY_BEARER_HEADER);
        MockHttpServletRequest basicAuth = new MockHttpServletRequest();
        basicAuth.addHeader(HttpHeaders.AUTHORIZATION, BASIC_HEADER);

        assertTrue(BearerTokenResolver.resolve(missingHeader).isEmpty());
        assertTrue(BearerTokenResolver.resolve(emptyBearer).isEmpty());
        assertTrue(BearerTokenResolver.resolve(basicAuth).isEmpty());
    }
}
