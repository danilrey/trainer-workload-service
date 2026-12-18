package com.author.trainerworkloadservice.infrastructure.messaging.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KafkaMessagingConfigTest {
    private static final String MAIN_TOPIC = "trainer-workload-events";
    private static final String DLT_TOPIC = "trainer-workload-events.dlt";
    private static final int PARTITIONS = 3;
    private static final int REPLICAS = 1;

    private final KafkaMessagingConfig config = new KafkaMessagingConfig();

    @Test
    void createsMainAndDltTopicsFromProperties() {
        KafkaMessagingProperties properties = new KafkaMessagingProperties();
        properties.setTopic(MAIN_TOPIC);
        properties.setDltTopic(DLT_TOPIC);
        properties.setPartitions(PARTITIONS);
        properties.setReplicas(REPLICAS);

        NewTopic mainTopic = config.workloadEventsTopic(properties);
        NewTopic dltTopic = config.workloadEventsDltTopic(properties);

        assertEquals(MAIN_TOPIC, mainTopic.name());
        assertEquals(PARTITIONS, mainTopic.numPartitions());
        assertEquals((short) REPLICAS, mainTopic.replicationFactor());

        assertEquals(DLT_TOPIC, dltTopic.name());
        assertEquals(PARTITIONS, dltTopic.numPartitions());
        assertEquals((short) REPLICAS, dltTopic.replicationFactor());
    }
}
