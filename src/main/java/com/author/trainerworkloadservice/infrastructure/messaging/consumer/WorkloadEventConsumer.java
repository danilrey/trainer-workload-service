package com.author.trainerworkloadservice.infrastructure.messaging.consumer;

import com.author.trainerworkloadservice.application.security.JwtTokenValidator;
import com.author.trainerworkloadservice.application.service.TrainerWorkloadService;
import com.author.trainerworkloadservice.domain.exception.ValidationException;
import com.author.trainerworkloadservice.domain.model.WorkloadAction;
import com.author.trainerworkloadservice.domain.validation.WorkloadValidator;
import com.author.trainerworkloadservice.infrastructure.messaging.dlt.WorkloadDeadLetterPublisher;
import com.author.trainerworkloadservice.infrastructure.messaging.dto.WorkloadEventPayload;
import com.author.trainerworkloadservice.infrastructure.security.jwt.BearerTokenResolver;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

@Component
public class WorkloadEventConsumer {
    public static final String TRANSACTION_ID_KEY = "transactionId";
    public static final String TRANSACTION_HEADER = "X-Transaction-Id";
    public static final String AUTHORIZATION_HEADER = "Authorization";
    private static final Logger LOG = LoggerFactory.getLogger(WorkloadEventConsumer.class);
    private static final JsonMapper JSON_MAPPER = JsonMapper.builder()
            .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
            .build();
    private static final String INVALID_OR_MISSING_TOKEN_MESSAGE = "Invalid or missing Bearer JWT token";
    private static final String EMPTY_PAYLOAD_MESSAGE = "Message payload must not be blank";
    private static final String INVALID_JSON_TEMPLATE = "Invalid JSON payload: %s";
    private static final String ACTIVE_STATUS_REQUIRED_MESSAGE = "Trainer active status is required";
    private static final String TRAINING_DURATION_REQUIRED_MESSAGE = "Training duration is required";

    private final TrainerWorkloadService workloadService;
    private final JwtTokenValidator jwtTokenValidator;
    private final WorkloadDeadLetterPublisher deadLetterPublisher;

    public WorkloadEventConsumer(TrainerWorkloadService workloadService,
                                 JwtTokenValidator jwtTokenValidator,
                                 WorkloadDeadLetterPublisher deadLetterPublisher) {
        this.workloadService = workloadService;
        this.jwtTokenValidator = jwtTokenValidator;
        this.deadLetterPublisher = deadLetterPublisher;
    }

    @KafkaListener(topics = "${workload.kafka.topic}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(ConsumerRecord<String, String> record) {
        String transactionId = resolveTransactionId(record);

        try (MDC.MDCCloseable ignored = MDC.putCloseable(TRANSACTION_ID_KEY, transactionId)) {
            LOG.info("Kafka message received topic={} partition={} offset={} key={}",
                    record.topic(), record.partition(), record.offset(), record.key());

            if (!isAuthorized(record)) {
                deadLetterPublisher.publish(
                        record.key(),
                        record.value(),
                        transactionId,
                        INVALID_OR_MISSING_TOKEN_MESSAGE
                );

                return;
            }

            try {
                WorkloadEventPayload payload = parsePayload(record.value());
                WorkloadAction action = toWorkloadAction(payload);
                workloadService.processWorkload(action);
                LOG.info("Kafka message processed topic={} partition={} offset={} key={}",
                        record.topic(), record.partition(), record.offset(), record.key());
            } catch (ValidationException exception) {
                deadLetterPublisher.publish(record.key(), record.value(), transactionId, exception.getMessage());
            }
        }
    }

    private boolean isAuthorized(ConsumerRecord<String, String> record) {
        return readHeader(record, AUTHORIZATION_HEADER)
                .flatMap(BearerTokenResolver::resolveHeader)
                .flatMap(jwtTokenValidator::parseToken)
                .isPresent();
    }

    private WorkloadEventPayload parsePayload(String rawPayload) {
        if (rawPayload == null || rawPayload.isBlank()) {
            throw new ValidationException(EMPTY_PAYLOAD_MESSAGE);
        }

        try {
            WorkloadEventPayload payload = JSON_MAPPER.readValue(rawPayload, WorkloadEventPayload.class);

            if (payload == null) {
                throw new ValidationException(EMPTY_PAYLOAD_MESSAGE);
            }

            return payload;
        } catch (JacksonException exception) {
            throw new ValidationException(INVALID_JSON_TEMPLATE.formatted(exception.getOriginalMessage()));
        }
    }

    private WorkloadAction toWorkloadAction(WorkloadEventPayload payload) {
        if (payload.isActive() == null) {
            throw new ValidationException(ACTIVE_STATUS_REQUIRED_MESSAGE);
        }
        if (payload.trainingDuration() == null) {
            throw new ValidationException(TRAINING_DURATION_REQUIRED_MESSAGE);
        }

        WorkloadAction action = new WorkloadAction(
                payload.trainerUsername(),
                payload.trainerFirstName(),
                payload.trainerLastName(),
                payload.isActive(),
                payload.trainingDate(),
                payload.trainingDuration(),
                payload.actionType()
        );
        WorkloadValidator.validateAction(action);

        return action;
    }

    private String resolveTransactionId(ConsumerRecord<String, String> record) {
        return readHeader(record, TRANSACTION_HEADER)
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .orElseGet(() -> UUID.randomUUID().toString());
    }

    private Optional<String> readHeader(ConsumerRecord<String, String> record, String headerName) {
        Header header = record.headers().lastHeader(headerName);

        if (header == null || header.value() == null) {
            return Optional.empty();
        }

        return Optional.of(new String(header.value(), StandardCharsets.UTF_8));
    }
}
