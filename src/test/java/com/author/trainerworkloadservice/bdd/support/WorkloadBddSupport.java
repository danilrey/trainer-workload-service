package com.author.trainerworkloadservice.bdd.support;

import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.header.Headers;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.BEARER_PREFIX;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.FIELD_ACTION_TYPE;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.FIELD_IS_ACTIVE;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.FIELD_TRAINER_FIRST_NAME;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.FIELD_TRAINER_LAST_NAME;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.FIELD_TRAINER_USERNAME;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.FIELD_TRAINING_DATE;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.FIELD_TRAINING_DURATION;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public final class WorkloadBddSupport {
    private static final JsonMapper JSON = JsonMapper.shared();
    private static final String BEARER_HEADER_FORMAT = "%s%s";
    private static final String PREFIXED_ID_FORMAT = "%s-%s";
    private static final String MSG_ERROR_MISMATCH = "Expected error containing '%s', got '%s'";

    private WorkloadBddSupport() {
    }

    public static JsonMapper jsonMapper() {
        return JSON;
    }

    public static String bearerHeader(String token) {
        return String.format(BEARER_HEADER_FORMAT, BEARER_PREFIX, token);
    }

    public static String prefixedRandomId(String prefix) {
        return String.format(PREFIXED_ID_FORMAT, prefix, UUID.randomUUID());
    }

    public static String headerValue(Headers headers, String headerName) {
        Header header = headers.lastHeader(headerName);
        return header != null ? new String(header.value(), StandardCharsets.UTF_8) : null;
    }

    public static String workloadEventJson(String username,
                                           String firstName,
                                           String lastName,
                                           boolean active,
                                           String date,
                                           int duration,
                                           String actionType) {
        return JSON.writeValueAsString(Map.of(
                FIELD_TRAINER_USERNAME, username,
                FIELD_TRAINER_FIRST_NAME, firstName,
                FIELD_TRAINER_LAST_NAME, lastName,
                FIELD_IS_ACTIVE, active,
                FIELD_TRAINING_DATE, date,
                FIELD_TRAINING_DURATION, duration,
                FIELD_ACTION_TYPE, actionType
        ));
    }

    public static void assertErrorContainsIgnoreCase(String actualError, String expectedSubstring) {
        assertNotNull(actualError);
        assertTrue(
                actualError.toLowerCase(Locale.ROOT).contains(expectedSubstring.toLowerCase(Locale.ROOT)),
                String.format(MSG_ERROR_MISMATCH, expectedSubstring, actualError)
        );
    }
}
