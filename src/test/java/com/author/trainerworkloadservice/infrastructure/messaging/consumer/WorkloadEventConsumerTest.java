package com.author.trainerworkloadservice.infrastructure.messaging.consumer;

import com.author.trainerworkloadservice.application.security.JwtClaims;
import com.author.trainerworkloadservice.application.security.JwtTokenValidator;
import com.author.trainerworkloadservice.application.service.TrainerWorkloadService;
import com.author.trainerworkloadservice.domain.exception.ValidationException;
import com.author.trainerworkloadservice.domain.model.ActionType;
import com.author.trainerworkloadservice.domain.model.WorkloadAction;
import com.author.trainerworkloadservice.infrastructure.messaging.dlt.WorkloadDeadLetterPublisher;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.MDC;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkloadEventConsumerTest {
    private static final String TOPIC = "trainer-workload-events";
    private static final int PARTITION = 0;
    private static final long OFFSET = 10L;
    private static final String TRAINER_USERNAME = "John.Doe";
    private static final String FIRST_NAME = "John";
    private static final String LAST_NAME = "Doe";
    private static final LocalDate TRAINING_DATE = LocalDate.of(2026, 6, 15);
    private static final int DURATION_60 = 60;
    private static final int DURATION_45 = 45;
    private static final int EXPECTED_TWO_INVOCATIONS = 2;
    private static final String TRANSACTION_ID = "tx-kafka-101";
    private static final String VALID_TOKEN = "valid.jwt.token";
    private static final String INVALID_TOKEN = "invalid.jwt.token";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String TOKEN_ID = "jti-1";
    private static final String SUBJECT = "gym-crm";
    private static final String ROLE_SERVICE = "ROLE_SERVICE";
    private static final Instant EXPIRES_AT = Instant.parse("2026-06-15T13:00:00Z");
    private static final String EXPECTED_AUTH_ERROR = "Invalid or missing Bearer JWT token";
    private static final String EXPECTED_JSON_ERROR_PREFIX = "Invalid JSON payload:";
    private static final String EXPECTED_ACTIVE_REQUIRED = "Trainer active status is required";
    private static final String EXPECTED_DURATION_REQUIRED = "Training duration is required";
    private static final String EXPECTED_USERNAME_REQUIRED = "Trainer username is required";
    private static final String SERVICE_VALIDATION_ERROR = "Domain validation failure";

    private static final String VALID_ADD_JSON = """
            {
              "trainerUsername": "John.Doe",
              "trainerFirstName": "John",
              "trainerLastName": "Doe",
              "isActive": true,
              "trainingDate": "2026-06-15",
              "trainingDuration": 60,
              "actionType": "ADD"
            }
            """;
    private static final String VALID_DELETE_JSON = """
            {
              "trainerUsername": "John.Doe",
              "trainerFirstName": "John",
              "trainerLastName": "Doe",
              "isActive": false,
              "trainingDate": "2026-06-15",
              "trainingDuration": 45,
              "actionType": "DELETE"
            }
            """;
    private static final String MALFORMED_JSON = "{not-valid-json";
    private static final String FLOAT_DURATION_JSON = """
            {
              "trainerUsername": "John.Doe",
              "trainerFirstName": "John",
              "trainerLastName": "Doe",
              "isActive": true,
              "trainingDate": "2026-06-15",
              "trainingDuration": 60.5,
              "actionType": "ADD"
            }
            """;
    private static final String MISSING_ACTIVE_JSON = """
            {
              "trainerUsername": "John.Doe",
              "trainerFirstName": "John",
              "trainerLastName": "Doe",
              "trainingDate": "2026-06-15",
              "trainingDuration": 60,
              "actionType": "ADD"
            }
            """;
    private static final String MISSING_DURATION_JSON = """
            {
              "trainerUsername": "John.Doe",
              "trainerFirstName": "John",
              "trainerLastName": "Doe",
              "isActive": true,
              "trainingDate": "2026-06-15",
              "actionType": "ADD"
            }
            """;
    private static final String MISSING_USERNAME_JSON = """
            {
              "trainerFirstName": "John",
              "trainerLastName": "Doe",
              "isActive": true,
              "trainingDate": "2026-06-15",
              "trainingDuration": 60,
              "actionType": "ADD"
            }
            """;

    @Mock
    private TrainerWorkloadService workloadService;

    @Mock
    private JwtTokenValidator jwtTokenValidator;

    @Mock
    private WorkloadDeadLetterPublisher deadLetterPublisher;

    private WorkloadEventConsumer consumer;

    @BeforeEach
    void setUp() {
        MDC.clear();
        consumer = new WorkloadEventConsumer(workloadService, jwtTokenValidator, deadLetterPublisher);
    }

    @Test
    void processesValidAddMessageAndPropagatesTransactionIdInMdc() {
        ConsumerRecord<String, String> record = createRecord(TRAINER_USERNAME, VALID_ADD_JSON, VALID_TOKEN, TRANSACTION_ID);
        when(jwtTokenValidator.parseToken(VALID_TOKEN))
                .thenReturn(Optional.of(new JwtClaims(TOKEN_ID, SUBJECT, List.of(ROLE_SERVICE), EXPIRES_AT)));

        AtomicReference<String> mdcInsideService = new AtomicReference<>();
        doAnswer(invocation -> {
            mdcInsideService.set(MDC.get(WorkloadEventConsumer.TRANSACTION_ID_KEY));
            return null;
        }).when(workloadService).processWorkload(any(WorkloadAction.class));

        consumer.consume(record);

        ArgumentCaptor<WorkloadAction> actionCaptor = ArgumentCaptor.forClass(WorkloadAction.class);
        verify(workloadService).processWorkload(actionCaptor.capture());
        WorkloadAction action = actionCaptor.getValue();

        assertEquals(TRAINER_USERNAME, action.trainerUsername());
        assertEquals(FIRST_NAME, action.trainerFirstName());
        assertEquals(LAST_NAME, action.trainerLastName());
        assertTrue(action.active());
        assertEquals(TRAINING_DATE, action.trainingDate());
        assertEquals(DURATION_60, action.trainingDuration());
        assertEquals(ActionType.ADD, action.actionType());
        assertEquals(TRANSACTION_ID, mdcInsideService.get());
        assertNull(MDC.get(WorkloadEventConsumer.TRANSACTION_ID_KEY));
        verifyNoInteractions(deadLetterPublisher);
    }

    @Test
    void processesValidDeleteMessageAndGeneratesTransactionIdWhenMissing() {
        ConsumerRecord<String, String> record = createRecord(TRAINER_USERNAME, VALID_DELETE_JSON, VALID_TOKEN, null);
        when(jwtTokenValidator.parseToken(VALID_TOKEN))
                .thenReturn(Optional.of(new JwtClaims(TOKEN_ID, SUBJECT, List.of(ROLE_SERVICE), EXPIRES_AT)));

        AtomicReference<String> generatedTxId = new AtomicReference<>();
        doAnswer(invocation -> {
            generatedTxId.set(MDC.get(WorkloadEventConsumer.TRANSACTION_ID_KEY));
            return null;
        }).when(workloadService).processWorkload(any(WorkloadAction.class));

        consumer.consume(record);

        ArgumentCaptor<WorkloadAction> actionCaptor = ArgumentCaptor.forClass(WorkloadAction.class);
        verify(workloadService).processWorkload(actionCaptor.capture());

        assertEquals(ActionType.DELETE, actionCaptor.getValue().actionType());
        assertEquals(DURATION_45, actionCaptor.getValue().trainingDuration());
        assertFalse(actionCaptor.getValue().active());
        assertNotNull(generatedTxId.get());
        assertFalse(generatedTxId.get().isBlank());
        assertNull(MDC.get(WorkloadEventConsumer.TRANSACTION_ID_KEY));
        verifyNoInteractions(deadLetterPublisher);
    }

    @Test
    void routesToDltWhenAuthorizationHeaderMissingOrInvalid() {
        ConsumerRecord<String, String> missingAuthRecord =
                createRecord(TRAINER_USERNAME, VALID_ADD_JSON, null, TRANSACTION_ID);
        ConsumerRecord<String, String> invalidTokenRecord =
                createRecord(TRAINER_USERNAME, VALID_ADD_JSON, INVALID_TOKEN, TRANSACTION_ID);
        when(jwtTokenValidator.parseToken(INVALID_TOKEN)).thenReturn(Optional.empty());

        consumer.consume(missingAuthRecord);
        consumer.consume(invalidTokenRecord);

        verify(deadLetterPublisher, times(EXPECTED_TWO_INVOCATIONS))
                .publish(TRAINER_USERNAME, VALID_ADD_JSON, TRANSACTION_ID, EXPECTED_AUTH_ERROR);
        verifyNoInteractions(workloadService);
        assertNull(MDC.get(WorkloadEventConsumer.TRANSACTION_ID_KEY));
    }

    @Test
    void routesToDltWhenJsonMalformedOrHasFractionalDuration() {
        when(jwtTokenValidator.parseToken(VALID_TOKEN))
                .thenReturn(Optional.of(new JwtClaims(TOKEN_ID, SUBJECT, List.of(ROLE_SERVICE), EXPIRES_AT)));

        consumer.consume(createRecord(TRAINER_USERNAME, MALFORMED_JSON, VALID_TOKEN, TRANSACTION_ID));
        consumer.consume(createRecord(TRAINER_USERNAME, FLOAT_DURATION_JSON, VALID_TOKEN, TRANSACTION_ID));

        verify(deadLetterPublisher).publish(
                eq(TRAINER_USERNAME), eq(MALFORMED_JSON), eq(TRANSACTION_ID), contains(EXPECTED_JSON_ERROR_PREFIX));
        verify(deadLetterPublisher).publish(
                eq(TRAINER_USERNAME), eq(FLOAT_DURATION_JSON), eq(TRANSACTION_ID), contains(EXPECTED_JSON_ERROR_PREFIX));
        verifyNoInteractions(workloadService);
    }

    @Test
    void routesToDltWhenRequiredFieldsAreMissing() {
        when(jwtTokenValidator.parseToken(VALID_TOKEN))
                .thenReturn(Optional.of(new JwtClaims(TOKEN_ID, SUBJECT, List.of(ROLE_SERVICE), EXPIRES_AT)));

        consumer.consume(createRecord(TRAINER_USERNAME, MISSING_ACTIVE_JSON, VALID_TOKEN, TRANSACTION_ID));
        consumer.consume(createRecord(TRAINER_USERNAME, MISSING_DURATION_JSON, VALID_TOKEN, TRANSACTION_ID));
        consumer.consume(createRecord(TRAINER_USERNAME, MISSING_USERNAME_JSON, VALID_TOKEN, TRANSACTION_ID));

        verify(deadLetterPublisher).publish(TRAINER_USERNAME, MISSING_ACTIVE_JSON, TRANSACTION_ID, EXPECTED_ACTIVE_REQUIRED);
        verify(deadLetterPublisher).publish(TRAINER_USERNAME, MISSING_DURATION_JSON, TRANSACTION_ID, EXPECTED_DURATION_REQUIRED);
        verify(deadLetterPublisher).publish(TRAINER_USERNAME, MISSING_USERNAME_JSON, TRANSACTION_ID, EXPECTED_USERNAME_REQUIRED);
        verifyNoInteractions(workloadService);
    }

    @Test
    void routesToDltWhenServiceThrowsValidationException() {
        when(jwtTokenValidator.parseToken(VALID_TOKEN))
                .thenReturn(Optional.of(new JwtClaims(TOKEN_ID, SUBJECT, List.of(ROLE_SERVICE), EXPIRES_AT)));
        doThrow(new ValidationException(SERVICE_VALIDATION_ERROR))
                .when(workloadService).processWorkload(any(WorkloadAction.class));

        consumer.consume(createRecord(TRAINER_USERNAME, VALID_ADD_JSON, VALID_TOKEN, TRANSACTION_ID));

        verify(deadLetterPublisher).publish(TRAINER_USERNAME, VALID_ADD_JSON, TRANSACTION_ID, SERVICE_VALIDATION_ERROR);
    }

    private static ConsumerRecord<String, String> createRecord(String key,
                                                               String value,
                                                               String jwtToken,
                                                               String transactionId) {
        ConsumerRecord<String, String> record = new ConsumerRecord<>(TOPIC, PARTITION, OFFSET, key, value);

        if (jwtToken != null) {
            record.headers().add(
                    WorkloadEventConsumer.AUTHORIZATION_HEADER,
                    (BEARER_PREFIX + jwtToken).getBytes(StandardCharsets.UTF_8)
            );
        }
        if (transactionId != null) {
            record.headers().add(
                    WorkloadEventConsumer.TRANSACTION_HEADER,
                    transactionId.getBytes(StandardCharsets.UTF_8)
            );
        }

        return record;
    }
}
