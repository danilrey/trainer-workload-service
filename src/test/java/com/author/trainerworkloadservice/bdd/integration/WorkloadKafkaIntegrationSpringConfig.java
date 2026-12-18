package com.author.trainerworkloadservice.bdd.integration;

import com.author.trainerworkloadservice.infrastructure.persistence.repository.SpringDataTrainerWorkloadMongoRepository;
import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@CucumberContextConfiguration
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "eureka.client.enabled=false",
                "spring.cloud.discovery.enabled=false",
                "spring.data.mongodb.auto-index-creation=false",
                "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
                "workload.kafka.partitions=1",
                "workload.kafka.replicas=1"
        }
)
@EmbeddedKafka(
        partitions = 1,
        topics = {"trainer-workload-events", "trainer-workload-events.dlt"}
)
@AutoConfigureMockMvc
public class WorkloadKafkaIntegrationSpringConfig {

    @MockitoBean
    private SpringDataTrainerWorkloadMongoRepository mongoRepository;
}
