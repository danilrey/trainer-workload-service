package com.author.trainerworkloadservice.bdd.integration;

import com.author.trainerworkloadservice.bdd.support.InMemoryMongoSupport;
import com.author.trainerworkloadservice.bdd.support.TestJwtFactory;
import com.author.trainerworkloadservice.bdd.support.WorkloadBddSupport;
import com.author.trainerworkloadservice.infrastructure.messaging.consumer.WorkloadEventConsumer;
import com.author.trainerworkloadservice.infrastructure.messaging.dlt.WorkloadDeadLetterPublisher;
import com.author.trainerworkloadservice.infrastructure.persistence.repository.SpringDataTrainerWorkloadMongoRepository;
import com.author.trainerworkloadservice.infrastructure.security.config.SecurityProperties;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.awaitility.Awaitility;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.AUTO_OFFSET_RESET_LATEST;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.AWAIT_TIMEOUT;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.DLT_TOPIC;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.DLT_VERIFIER_GROUP_PREFIX;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.FIELD_TRAINING_SUMMARY_DURATION;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.KAFKA_PARTITION_ZERO;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.MAIN_TOPIC;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.POLL_INTERVAL;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.ROLE_SERVICE;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.SERVICE_SUBJECT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

public class WorkloadKafkaIntegrationSteps {
    private static final String MSG_EXPECTED_DLT_RECORD = "Expected DLT record for key %s";

    private final MockMvc mockMvc;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final EmbeddedKafkaBroker embeddedKafkaBroker;
    private final SpringDataTrainerWorkloadMongoRepository mongoRepository;
    private final SecurityProperties securityProperties;

    private String validJwt;
    private Consumer<String, String> dltConsumer;

    public WorkloadKafkaIntegrationSteps(MockMvc mockMvc,
                                         KafkaTemplate<String, String> kafkaTemplate,
                                         EmbeddedKafkaBroker embeddedKafkaBroker,
                                         SpringDataTrainerWorkloadMongoRepository mongoRepository,
                                         SecurityProperties securityProperties) {
        this.mockMvc = mockMvc;
        this.kafkaTemplate = kafkaTemplate;
        this.embeddedKafkaBroker = embeddedKafkaBroker;
        this.mongoRepository = mongoRepository;
        this.securityProperties = securityProperties;
    }

    @Before
    public void setUpScenario() {
        InMemoryMongoSupport.bindInMemoryStore(mongoRepository);
        validJwt = TestJwtFactory.createValidToken(securityProperties, SERVICE_SUBJECT, List.of(ROLE_SERVICE));

        Map<String, Object> consumerProps = KafkaTestUtils.consumerProps(
                embeddedKafkaBroker, WorkloadBddSupport.prefixedRandomId(DLT_VERIFIER_GROUP_PREFIX), true);
        consumerProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, AUTO_OFFSET_RESET_LATEST);
        consumerProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        consumerProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);

        dltConsumer = new DefaultKafkaConsumerFactory<String, String>(consumerProps).createConsumer();
        List<TopicPartition> dltPartitions = List.of(new TopicPartition(DLT_TOPIC, KAFKA_PARTITION_ZERO));
        dltConsumer.assign(dltPartitions);
        dltConsumer.seekToEnd(dltPartitions);
        dltPartitions.forEach(dltConsumer::position);
    }

    @After
    public void tearDownScenario() {
        if (dltConsumer != null) {
            dltConsumer.close();
        }
    }

    @When("an authenticated {word} Kafka message is sent for {string} named {string} {string} on {string} with duration {int} and transactionId {string}")
    public void sendAuthenticatedActionMessage(String actionType,
                                               String username,
                                               String firstName,
                                               String lastName,
                                               String date,
                                               int duration,
                                               String transactionId) throws Exception {
        String payload = WorkloadBddSupport.workloadEventJson(
                username, firstName, lastName, true, date, duration, actionType);
        sendKafkaRecord(username, payload, WorkloadBddSupport.bearerHeader(validJwt), transactionId);
    }

    @When("an unauthenticated Kafka message with key {string} and payload {string} is sent with transactionId {string}")
    public void sendUnauthenticatedMessage(String key, String payload, String transactionId) throws Exception {
        sendKafkaRecord(key, payload, null, transactionId);
    }

    @When("an authenticated raw Kafka message with key {string} and payload {string} is sent with transactionId {string}")
    public void sendAuthenticatedRawMessage(String key, String payload, String transactionId) throws Exception {
        sendKafkaRecord(key, payload, WorkloadBddSupport.bearerHeader(validJwt), transactionId);
    }

    @Then("GET {string} should eventually return duration {int}")
    public void eventuallyReturnsDuration(String path, int expectedDuration) {
        Awaitility.await()
                .atMost(AWAIT_TIMEOUT)
                .pollInterval(POLL_INTERVAL)
                .untilAsserted(() -> {
                    MvcResult result = mockMvc.perform(get(path)
                                    .header(HttpHeaders.AUTHORIZATION, WorkloadBddSupport.bearerHeader(validJwt)))
                            .andReturn();
                    assertEquals(HttpStatus.OK.value(), result.getResponse().getStatus());
                    JsonNode json = WorkloadBddSupport.jsonMapper().readTree(result.getResponse().getContentAsString());
                    assertEquals(expectedDuration, json.path(FIELD_TRAINING_SUMMARY_DURATION).asInt());
                });
    }

    @Then("real DLT topic {string} should receive a record for key {string} with transactionId {string} and error containing {string}")
    public void realDltReceivesRecord(String dltTopic,
                                      String expectedKey,
                                      String expectedTransactionId,
                                      String expectedErrorSubstring) {
        ConsumerRecord<String, String> matched = null;
        long deadline = System.currentTimeMillis() + AWAIT_TIMEOUT.toMillis();

        while (System.currentTimeMillis() < deadline && matched == null) {
            ConsumerRecords<String, String> polled = dltConsumer.poll(POLL_INTERVAL);
            for (ConsumerRecord<String, String> record : polled.records(dltTopic)) {
                if (expectedKey.equals(record.key())) {
                    matched = record;
                    break;
                }
            }
        }

        assertNotNull(matched, String.format(MSG_EXPECTED_DLT_RECORD, expectedKey));
        assertEquals(expectedTransactionId, WorkloadBddSupport.headerValue(matched.headers(), WorkloadDeadLetterPublisher.TRANSACTION_HEADER));
        String errorMessage = WorkloadBddSupport.headerValue(matched.headers(), WorkloadDeadLetterPublisher.ERROR_MESSAGE_HEADER);
        WorkloadBddSupport.assertErrorContainsIgnoreCase(errorMessage, expectedErrorSubstring);
    }

    private void sendKafkaRecord(String key, String payload, String authHeader, String transactionId) throws Exception {
        ProducerRecord<String, String> record = new ProducerRecord<>(MAIN_TOPIC, key, payload);
        if (authHeader != null) {
            record.headers().add(WorkloadEventConsumer.AUTHORIZATION_HEADER, authHeader.getBytes(StandardCharsets.UTF_8));
        }
        if (transactionId != null) {
            record.headers().add(WorkloadEventConsumer.TRANSACTION_HEADER, transactionId.getBytes(StandardCharsets.UTF_8));
        }
        kafkaTemplate.send(record).get();
    }
}
