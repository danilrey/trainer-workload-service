package com.author.trainerworkloadservice.presentation.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class RestTransactionFilter extends OncePerRequestFilter {
    private static final int REQUEST_BODY_CACHE_LIMIT = 64 * 1024;
    private static final int EMPTY_BODY_LENGTH = 0;
    private static final char QUERY_PAIR_SEPARATOR = '&';
    private static final char QUERY_VALUE_SEPARATOR = '=';
    public static final String TRANSACTION_ID = "transactionId";
    public static final String TRANSACTION_HEADER = "X-Transaction-Id";
    public static final String RESPONSE_MESSAGE = "restResponseMessage";
    private static final Logger LOG = LoggerFactory.getLogger(RestTransactionFilter.class);
    private static final String API_PREFIX = "/api/";
    private static final String MASKED_VALUE = "***";
    private static final String NON_JSON_BODY = "<non-json body>";
    private static final String EMPTY_QUERY = "";
    private static final JsonMapper JSON_MAPPER = JsonMapper.shared();
    private static final Set<String> SENSITIVE_FIELDS = Set.of("password", "token", "secret");
    private static final List<String> QUERY_FIELDS = List.of("trainerUsername", "firstName", "lastName", "year", "month");

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(request.getContextPath() + API_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String transactionId = resolveTransactionId(request);
        response.setHeader(TRANSACTION_HEADER, transactionId);
        ContentCachingRequestWrapper cachedRequest = new ContentCachingRequestWrapper(request, REQUEST_BODY_CACHE_LIMIT);

        try (MDC.MDCCloseable ignored = MDC.putCloseable(TRANSACTION_ID, transactionId)) {
            LOG.info("REST transaction started");
            LOG.info("REST request method={} path={} contentType={} contentLength={} query={}",
                    request.getMethod(), request.getRequestURI(), request.getContentType(),
                    request.getContentLengthLong(), safeQuery(request));

            try {
                chain.doFilter(cachedRequest, response);
            } catch (ServletException | IOException | RuntimeException exception) {
                logRequestBody(cachedRequest);
                logResponse(request, HttpStatus.INTERNAL_SERVER_ERROR.value());

                throw exception;
            }

            logRequestBody(cachedRequest);
            logResponse(request, response.getStatus());
        }
    }

    private String resolveTransactionId(HttpServletRequest request) {
        String incoming = request.getHeader(TRANSACTION_HEADER);

        if (incoming != null && !incoming.isBlank()) {
            return incoming.trim();
        }

        return UUID.randomUUID().toString();
    }

    private String safeQuery(HttpServletRequest request) {
        if (request.getQueryString() == null) {
            return EMPTY_QUERY;
        }

        StringBuilder result = new StringBuilder();

        for (String field : QUERY_FIELDS) {
            String value = request.getParameter(field);

            if (value != null) {
                if (!result.isEmpty()) {
                    result.append(QUERY_PAIR_SEPARATOR);
                }
                result.append(field).append(QUERY_VALUE_SEPARATOR).append(value);
            }
        }

        return result.toString();
    }

    private void logResponse(HttpServletRequest request, int statusCode) {
        HttpStatus status = HttpStatus.resolve(statusCode);
        Object message = request.getAttribute(RESPONSE_MESSAGE);

        if (message == null && status != null) {
            message = status.getReasonPhrase();
        }

        LOG.info("REST response method={} path={} status={} message={}",
                request.getMethod(), request.getRequestURI(), statusCode, message);
    }

    private void logRequestBody(ContentCachingRequestWrapper request) {
        byte[] body = request.getContentAsByteArray();

        if (body.length == EMPTY_BODY_LENGTH) {
            return;
        }

        String sanitizedBody = maskSensitiveFields(new String(body, StandardCharsets.UTF_8));
        LOG.info("REST request body={}", sanitizedBody);
    }

    static String maskSensitiveFields(String rawBody) {
        try {
            JsonNode tree = JSON_MAPPER.readTree(rawBody);

            if (tree == null) {
                return NON_JSON_BODY;
            }
            maskNode(tree);

            return JSON_MAPPER.writeValueAsString(tree);
        } catch (JacksonException exception) {
            return NON_JSON_BODY;
        }
    }

    private static void maskNode(JsonNode node) {
        if (node instanceof ObjectNode objectNode) {
            for (String fieldName : List.copyOf(objectNode.propertyNames())) {
                if (SENSITIVE_FIELDS.contains(fieldName)) {
                    objectNode.put(fieldName, MASKED_VALUE);
                } else {
                    maskNode(objectNode.get(fieldName));
                }
            }
        } else if (node instanceof ArrayNode arrayNode) {
            for (JsonNode element : arrayNode) {
                maskNode(element);
            }
        }
    }
}
