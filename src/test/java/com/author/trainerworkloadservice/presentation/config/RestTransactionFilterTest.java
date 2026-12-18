package com.author.trainerworkloadservice.presentation.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RestTransactionFilterTest {
    private static final String INCOMING_TRANSACTION_ID = "downstream-tx-99";
    private static final String PADDED_TRANSACTION_ID = "  " + INCOMING_TRANSACTION_ID + "  ";
    private static final String BLANK_TRANSACTION_ID = "   ";
    private static final String METHOD_GET = "GET";
    private static final String METHOD_POST = "POST";
    private static final String WORKLOADS_PATH = "/api/workloads";
    private static final String ACTUATOR_HEALTH_PATH = "/actuator/health";
    private static final String SENSITIVE_JSON = "{\"trainerUsername\":\"John.Doe\",\"token\":\"abc123\",\"nested\":{\"secret\":\"top-secret\"}}";
    private static final String EXPECTED_TRAINER_FIELD = "\"trainerUsername\":\"John.Doe\"";
    private static final String EXPECTED_MASKED_TOKEN = "\"token\":\"***\"";
    private static final String EXPECTED_MASKED_SECRET = "\"secret\":\"***\"";
    private static final String RAW_TOKEN_VALUE = "abc123";
    private static final String RAW_SECRET_VALUE = "top-secret";
    private static final String NON_JSON_BODY = "<non-json body>";
    private static final String RAW_NON_JSON = "not-json";
    private static final String CHAIN_FAILURE_MESSAGE = "Chain failure";

    private final RestTransactionFilter filter = new RestTransactionFilter();

    @Test
    void filtersOnlyApiPaths() {
        MockHttpServletRequest apiRequest = new MockHttpServletRequest(METHOD_GET, WORKLOADS_PATH);
        MockHttpServletRequest actuatorRequest = new MockHttpServletRequest(METHOD_GET, ACTUATOR_HEALTH_PATH);

        assertFalse(filter.shouldNotFilter(apiRequest));
        assertTrue(filter.shouldNotFilter(actuatorRequest));
    }

    @Test
    void generatesTransactionIdSetsHeaderAndClearsMdc() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(METHOD_GET, WORKLOADS_PATH);
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> mdcInsideChain = new AtomicReference<>();

        FilterChain chain = (req, res) -> mdcInsideChain.set(MDC.get(RestTransactionFilter.TRANSACTION_ID));

        filter.doFilter(request, response, chain);

        String headerId = response.getHeader(RestTransactionFilter.TRANSACTION_HEADER);
        assertNotNull(headerId);
        assertEquals(headerId, mdcInsideChain.get());
        assertNull(MDC.get(RestTransactionFilter.TRANSACTION_ID));
    }

    @Test
    void propagatesIncomingTransactionIdAndGeneratesWhenBlank() throws Exception {
        MockHttpServletRequest incomingRequest = new MockHttpServletRequest(METHOD_GET, WORKLOADS_PATH);
        incomingRequest.addHeader(RestTransactionFilter.TRANSACTION_HEADER, PADDED_TRANSACTION_ID);
        MockHttpServletResponse incomingResponse = new MockHttpServletResponse();

        filter.doFilter(incomingRequest, incomingResponse, (req, res) -> {
        });

        assertEquals(INCOMING_TRANSACTION_ID,
                incomingResponse.getHeader(RestTransactionFilter.TRANSACTION_HEADER));

        MockHttpServletRequest blankRequest = new MockHttpServletRequest(METHOD_GET, WORKLOADS_PATH);
        blankRequest.addHeader(RestTransactionFilter.TRANSACTION_HEADER, BLANK_TRANSACTION_ID);
        MockHttpServletResponse blankResponse = new MockHttpServletResponse();

        filter.doFilter(blankRequest, blankResponse, (req, res) -> {
        });

        String generatedId = blankResponse.getHeader(RestTransactionFilter.TRANSACTION_HEADER);
        assertNotNull(generatedId);
        assertFalse(generatedId.isBlank());
    }

    @Test
    void masksSensitiveFieldsAndHandlesNonJsonSafely() {
        String masked = RestTransactionFilter.maskSensitiveFields(SENSITIVE_JSON);

        assertTrue(masked.contains(EXPECTED_TRAINER_FIELD));
        assertTrue(masked.contains(EXPECTED_MASKED_TOKEN));
        assertTrue(masked.contains(EXPECTED_MASKED_SECRET));
        assertFalse(masked.contains(RAW_TOKEN_VALUE));
        assertFalse(masked.contains(RAW_SECRET_VALUE));
        assertEquals(NON_JSON_BODY, RestTransactionFilter.maskSensitiveFields(RAW_NON_JSON));
    }

    @Test
    void clearsMdcAndRethrowsExceptionFromChain() {
        MockHttpServletRequest request = new MockHttpServletRequest(METHOD_POST, WORKLOADS_PATH);
        request.setContent(SENSITIVE_JSON.getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse response = new MockHttpServletResponse();

        FilterChain failingChain = (req, res) -> {
            req.getInputStream().readAllBytes();
            throw new ServletException(CHAIN_FAILURE_MESSAGE);
        };

        assertThrows(ServletException.class, () -> filter.doFilter(request, response, failingChain));
        assertNull(MDC.get(RestTransactionFilter.TRANSACTION_ID));
    }
}
