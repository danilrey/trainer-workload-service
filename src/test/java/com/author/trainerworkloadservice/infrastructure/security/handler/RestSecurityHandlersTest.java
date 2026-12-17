package com.author.trainerworkloadservice.infrastructure.security.handler;

import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.json.ProblemDetailJacksonMixin;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RestSecurityHandlersTest {
    private static final String REQUEST_URI = "/api/workloads/John.Doe";
    private static final String METHOD_GET = "GET";
    private static final String TRANSACTION_ID = "tx-sec-100";
    private static final String AUTH_ERROR = "bad credentials";
    private static final String ACCESS_ERROR = "forbidden";
    private static final String EXPECTED_UNAUTHORIZED_DETAIL = "Invalid or missing credentials";
    private static final String EXPECTED_FORBIDDEN_DETAIL = "Access denied";
    private static final String FIELD_DETAIL = "detail";
    private static final String FIELD_TRANSACTION_ID = "transactionId";
    private static final String CONTENT_TYPE_DELIMITER = ";";
    private static final int FIRST_INDEX = 0;

    private final JsonMapper jsonMapper = JsonMapper.builder()
            .addMixIn(ProblemDetail.class, ProblemDetailJacksonMixin.class)
            .build();
    private final ProblemDetailWriter writer = new ProblemDetailWriter(jsonMapper);
    private final RestSecurityEntryPoint entryPoint = new RestSecurityEntryPoint(writer);
    private final RestAccessDeniedHandler accessDeniedHandler = new RestAccessDeniedHandler(writer);

    @Test
    void writesUnauthorizedProblemDetailWithTransactionId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(METHOD_GET, REQUEST_URI);
        MockHttpServletResponse response = new MockHttpServletResponse();

        try (MDC.MDCCloseable ignored = MDC.putCloseable(ProblemDetailWriter.TRANSACTION_ID_KEY, TRANSACTION_ID)) {
            entryPoint.commence(request, response, new BadCredentialsException(AUTH_ERROR));
        }

        assertEquals(HttpStatus.UNAUTHORIZED.value(), response.getStatus());
        assertEquals(MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                response.getContentType().split(CONTENT_TYPE_DELIMITER)[FIRST_INDEX]);
        assertEquals(EXPECTED_UNAUTHORIZED_DETAIL,
                request.getAttribute(ProblemDetailWriter.RESPONSE_MESSAGE_ATTRIBUTE));

        JsonNode body = jsonMapper.readTree(response.getContentAsString());
        assertEquals(EXPECTED_UNAUTHORIZED_DETAIL, body.path(FIELD_DETAIL).asString());
        assertEquals(TRANSACTION_ID, body.path(FIELD_TRANSACTION_ID).asString());
    }

    @Test
    void writesForbiddenProblemDetailWithTransactionId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(METHOD_GET, REQUEST_URI);
        MockHttpServletResponse response = new MockHttpServletResponse();

        try (MDC.MDCCloseable ignored = MDC.putCloseable(ProblemDetailWriter.TRANSACTION_ID_KEY, TRANSACTION_ID)) {
            accessDeniedHandler.handle(request, response, new AccessDeniedException(ACCESS_ERROR));
        }

        assertEquals(HttpStatus.FORBIDDEN.value(), response.getStatus());
        assertEquals(EXPECTED_FORBIDDEN_DETAIL,
                request.getAttribute(ProblemDetailWriter.RESPONSE_MESSAGE_ATTRIBUTE));

        JsonNode body = jsonMapper.readTree(response.getContentAsString());
        assertEquals(EXPECTED_FORBIDDEN_DETAIL, body.path(FIELD_DETAIL).asString());
        assertEquals(TRANSACTION_ID, body.path(FIELD_TRANSACTION_ID).asString());
    }
}
