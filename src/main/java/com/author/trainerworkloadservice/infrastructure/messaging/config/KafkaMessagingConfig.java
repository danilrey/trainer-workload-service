package com.author.trainerworkloadservice.infrastructure.messaging.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@EnableConfigurationProperties(KafkaMessagingProperties.class)
public class KafkaMessagingConfig {
    @Bean
    public NewTopic workloadEventsTopic(KafkaMessagingProperties properties) {
        return TopicBuilder.name(properties.getTopic())
                .partitions(properties.getPartitions())
                .replicas(properties.getReplicas())
                .build();
    }

    @Bean
    public NewTopic workloadEventsDltTopic(KafkaMessagingProperties properties) {
        return TopicBuilder.name(properties.getDltTopic())
                .partitions(properties.getPartitions())
                .replicas(properties.getReplicas())
                .build();
    }
}
