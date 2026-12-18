package com.author.trainerworkloadservice.infrastructure.messaging.dlt;

import com.author.trainerworkloadservice.infrastructure.messaging.config.KafkaMessagingProperties;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.Header;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class WorkloadDeadLetterPublisherTest {
    private static final String DLT_TOPIC = "trainer-workload-events.dlt";
    private static final String KEY = "John.Doe";
    private static final String PAYLOAD = "{\"broken\":true}";
    private static final String TRANSACTION_ID = "tx-dlt-1";
    private static final String ERROR_REASON = "Invalid JSON payload";
    private static final String BLANK_REASON = "   ";
    private static final String FALLBACK_REASON = "Invalid workload message";

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    private WorkloadDeadLetterPublisher publisher;

    @BeforeEach
    void setUp() {
        KafkaMessagingProperties properties = new KafkaMessagingProperties();
        properties.setDltTopic(DLT_TOPIC);
        publisher = new WorkloadDeadLetterPublisher(kafkaTemplate, properties);
    }

    @Test
    @SuppressWarnings("unchecked")
    void publishesRecordToDltWithPreservedKeyPayloadAndHeaders() {
        publisher.publish(KEY, PAYLOAD, TRANSACTION_ID, ERROR_REASON);

        ArgumentCaptor<ProducerRecord<String, String>> captor = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafkaTemplate).send(captor.capture());

        ProducerRecord<String, String> sent = captor.getValue();
        assertEquals(DLT_TOPIC, sent.topic());
        assertEquals(KEY, sent.key());
        assertEquals(PAYLOAD, sent.value());
        assertEquals(TRANSACTION_ID, readHeader(sent, WorkloadDeadLetterPublisher.TRANSACTION_HEADER));
        assertEquals(ERROR_REASON, readHeader(sent, WorkloadDeadLetterPublisher.ERROR_MESSAGE_HEADER));
    }

    @Test
    @SuppressWarnings("unchecked")
    void usesFallbackReasonWhenErrorMessageIsBlank() {
        publisher.publish(KEY, PAYLOAD, TRANSACTION_ID, BLANK_REASON);

        ArgumentCaptor<ProducerRecord<String, String>> captor = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafkaTemplate).send(captor.capture());

        assertEquals(FALLBACK_REASON, readHeader(captor.getValue(), WorkloadDeadLetterPublisher.ERROR_MESSAGE_HEADER));
    }

    private static String readHeader(ProducerRecord<String, String> record, String headerName) {
        Header header = record.headers().lastHeader(headerName);
        assertNotNull(header);

        return new String(header.value(), StandardCharsets.UTF_8);
    }
}
