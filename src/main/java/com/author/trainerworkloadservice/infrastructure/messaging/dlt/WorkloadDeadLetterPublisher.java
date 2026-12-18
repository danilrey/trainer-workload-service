package com.author.trainerworkloadservice.infrastructure.messaging.dlt;

import com.author.trainerworkloadservice.infrastructure.messaging.config.KafkaMessagingProperties;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
public class WorkloadDeadLetterPublisher {
    public static final String TRANSACTION_HEADER = "X-Transaction-Id";
    public static final String ERROR_MESSAGE_HEADER = "X-Error-Message";
    private static final String UNKNOWN_ERROR_REASON = "Invalid workload message";
    private static final Logger LOG = LoggerFactory.getLogger(WorkloadDeadLetterPublisher.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final KafkaMessagingProperties properties;

    public WorkloadDeadLetterPublisher(KafkaTemplate<String, String> kafkaTemplate,
                                       KafkaMessagingProperties properties) {
        this.kafkaTemplate = kafkaTemplate;
        this.properties = properties;
    }

    public void publish(String key, String payload, String transactionId, String errorReason) {
        String reason = (errorReason == null || errorReason.isBlank()) ? UNKNOWN_ERROR_REASON : errorReason;
        ProducerRecord<String, String> dltRecord = new ProducerRecord<>(properties.getDltTopic(), key, payload);

        if (transactionId != null && !transactionId.isBlank()) {
            dltRecord.headers().add(TRANSACTION_HEADER, transactionId.getBytes(StandardCharsets.UTF_8));
        }
        dltRecord.headers().add(ERROR_MESSAGE_HEADER, reason.getBytes(StandardCharsets.UTF_8));

        kafkaTemplate.send(dltRecord);
        LOG.warn("Routed invalid Kafka message to DLT topic={} key={} reason={}",
                properties.getDltTopic(), key, reason);
    }
}
