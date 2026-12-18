package com.author.trainerworkloadservice.bdd.component;

import com.author.trainerworkloadservice.infrastructure.persistence.repository.SpringDataTrainerWorkloadMongoRepository;
import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@CucumberContextConfiguration
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "eureka.client.enabled=false",
                "spring.cloud.discovery.enabled=false",
                "spring.data.mongodb.auto-index-creation=false",
                "spring.kafka.listener.auto-startup=false",
                "spring.kafka.admin.auto-create=false",
                "spring.kafka.admin.fail-fast=false"
        }
)
@AutoConfigureMockMvc
public class WorkloadComponentSpringConfig {

    @MockitoBean
    private SpringDataTrainerWorkloadMongoRepository mongoRepository;

    @MockitoBean
    private KafkaTemplate<String, String> kafkaTemplate;
}
