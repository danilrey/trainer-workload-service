package com.author.trainerworkloadservice.bdd.component;

import com.author.trainerworkloadservice.bdd.support.InMemoryMongoSupport;
import com.author.trainerworkloadservice.bdd.support.TestJwtFactory;
import com.author.trainerworkloadservice.bdd.support.WorkloadBddSupport;
import com.author.trainerworkloadservice.infrastructure.messaging.consumer.WorkloadEventConsumer;
import com.author.trainerworkloadservice.infrastructure.messaging.dlt.WorkloadDeadLetterPublisher;
import com.author.trainerworkloadservice.infrastructure.persistence.repository.SpringDataTrainerWorkloadMongoRepository;
import com.author.trainerworkloadservice.infrastructure.security.config.SecurityProperties;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.mockito.Mockito;
import org.springframework.http.HttpHeaders;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.API_WORKLOADS;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.DLT_TOPIC;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.FIELD_MONTH;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.FIELD_MONTHS;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.FIELD_TRAINING_SUMMARY_DURATION;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.FIELD_YEAR;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.FIELD_YEARS;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.INVALID_BEARER_TOKEN;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.KAFKA_PARTITION_ZERO;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.MAIN_TOPIC;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.PARAM_FIRST_NAME;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.PARAM_LAST_NAME;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.ROLE_SERVICE;
import static com.author.trainerworkloadservice.bdd.support.WorkloadBddConstants.SERVICE_SUBJECT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

public class WorkloadComponentSteps {
    private static final long INITIAL_OFFSET = 0L;
    private static final int MISSING_DURATION_SENTINEL = -1;
    private static final String MSG_EXPECTED_DLT = "Expected a DLT record to be published";

    private final MockMvc mockMvc;
    private final WorkloadEventConsumer consumer;
    private final SpringDataTrainerWorkloadMongoRepository mongoRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final SecurityProperties securityProperties;

    private final List<ProducerRecord<String, String>> dltRecords = new ArrayList<>();
    private String validJwt;
    private MvcResult lastResult;

    public WorkloadComponentSteps(MockMvc mockMvc,
                                  WorkloadEventConsumer consumer,
                                  SpringDataTrainerWorkloadMongoRepository mongoRepository,
                                  KafkaTemplate<String, String> kafkaTemplate,
                                  SecurityProperties securityProperties) {
        this.mockMvc = mockMvc;
        this.consumer = consumer;
        this.mongoRepository = mongoRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.securityProperties = securityProperties;
    }

    @Before
    @SuppressWarnings("unchecked")
    public void setUpScenario() {
        InMemoryMongoSupport.bindInMemoryStore(mongoRepository);
        dltRecords.clear();
        lastResult = null;
        validJwt = null;

        Mockito.reset(kafkaTemplate);
        when(kafkaTemplate.send(any(ProducerRecord.class))).thenAnswer(invocation -> {
            ProducerRecord<String, String> record = invocation.getArgument(0);
            dltRecords.add(record);
            return CompletableFuture.completedFuture(null);
        });
    }

    @Given("a valid service JWT token")
    public void createValidJwt() {
        validJwt = TestJwtFactory.createValidToken(securityProperties, SERVICE_SUBJECT, List.of(ROLE_SERVICE));
    }

    @When("a workload event arrives for trainer {string} named {string} {string} active {word} on {string} with duration {int} and action {string} and transactionId {string}")
    public void consumeStructuredWorkloadEvent(String username,
                                               String firstName,
                                               String lastName,
                                               String active,
                                               String date,
                                               int duration,
                                               String actionType,
                                               String transactionId) {
        String payload = WorkloadBddSupport.workloadEventJson(
                username, firstName, lastName, Boolean.parseBoolean(active), date, duration, actionType);
        consumeRaw(username, payload, WorkloadBddSupport.bearerHeader(validJwt), transactionId);
    }

    @When("an unauthorized raw Kafka message arrives with key {string}, payload {string}, and transactionId {string}")
    public void consumeUnauthorizedMessage(String key, String payload, String transactionId) {
        consumeRaw(key, payload, null, transactionId);
    }

    @When("a raw Kafka message arrives with valid JWT, key {string}, payload {string}, and transactionId {string}")
    public void consumeAuthorizedRawMessage(String key, String payload, String transactionId) {
        consumeRaw(key, payload, WorkloadBddSupport.bearerHeader(validJwt), transactionId);
    }

    @When("an unauthenticated client queries GET {string}")
    public void unauthenticatedGet(String path) throws Exception {
        lastResult = mockMvc.perform(get(path)).andReturn();
    }

    @When("a client with invalid JWT queries GET {string}")
    public void invalidJwtGet(String path) throws Exception {
        lastResult = mockMvc.perform(get(path)
                        .header(HttpHeaders.AUTHORIZATION, INVALID_BEARER_TOKEN))
                .andReturn();
    }

    @When("querying GET {string} with valid JWT")
    public void authenticatedGet(String path) throws Exception {
        lastResult = mockMvc.perform(get(path)
                        .header(HttpHeaders.AUTHORIZATION, WorkloadBddSupport.bearerHeader(validJwt)))
                .andReturn();
    }

    @Then("the workload REST response status should be {int}")
    public void assertLastStatus(int expectedStatus) {
        assertEquals(expectedStatus, lastResult.getResponse().getStatus());
    }

    @Then("querying GET {string} with valid JWT returns status {int}")
    public void queryAndAssertStatus(String path, int expectedStatus) throws Exception {
        authenticatedGet(path);
        assertEquals(expectedStatus, lastResult.getResponse().getStatus());
    }

    @Then("querying GET {string} with valid JWT returns status {int} and duration {int}")
    public void queryMonthlyAndAssertDuration(String path, int expectedStatus, int expectedDuration) throws Exception {
        authenticatedGet(path);
        assertEquals(expectedStatus, lastResult.getResponse().getStatus());
        JsonNode json = WorkloadBddSupport.jsonMapper().readTree(lastResult.getResponse().getContentAsString());
        assertEquals(expectedDuration, json.path(FIELD_TRAINING_SUMMARY_DURATION).asInt());
    }

    @Then("querying GET {string} with valid JWT returns status {int} and month {int} of year {int} has duration {int}")
    public void queryFullSummaryAndAssertMonth(String path, int expectedStatus, int month, int year, int expectedDuration) throws Exception {
        authenticatedGet(path);
        assertEquals(expectedStatus, lastResult.getResponse().getStatus());
        JsonNode json = WorkloadBddSupport.jsonMapper().readTree(lastResult.getResponse().getContentAsString());

        int found = MISSING_DURATION_SENTINEL;
        for (JsonNode yearNode : json.path(FIELD_YEARS)) {
            if (yearNode.path(FIELD_YEAR).asInt() == year) {
                for (JsonNode monthNode : yearNode.path(FIELD_MONTHS)) {
                    if (monthNode.path(FIELD_MONTH).asInt() == month) {
                        found = monthNode.path(FIELD_TRAINING_SUMMARY_DURATION).asInt();
                    }
                }
            }
        }
        assertEquals(expectedDuration, found);
    }

    @Then("searching trainers by firstName {string} and lastName {string} with valid JWT returns status {int} and {int} trainer")
    public void searchTrainersByName(String firstName, String lastName, int expectedStatus, int expectedCount) throws Exception {
        lastResult = mockMvc.perform(get(API_WORKLOADS)
                        .param(PARAM_FIRST_NAME, firstName)
                        .param(PARAM_LAST_NAME, lastName)
                        .header(HttpHeaders.AUTHORIZATION, WorkloadBddSupport.bearerHeader(validJwt)))
                .andReturn();
        assertEquals(expectedStatus, lastResult.getResponse().getStatus());
        JsonNode json = WorkloadBddSupport.jsonMapper().readTree(lastResult.getResponse().getContentAsString());
        assertEquals(expectedCount, json.size());
    }

    @Then("no DLT message should be published")
    public void assertNoDltMessage() {
        assertTrue(dltRecords.isEmpty());
    }

    @Then("a DLT message should be published with key {string}, transactionId {string}, and error containing {string}")
    public void assertDltMessage(String expectedKey, String expectedTransactionId, String expectedErrorSubstring) {
        assertFalse(dltRecords.isEmpty(), MSG_EXPECTED_DLT);
        ProducerRecord<String, String> record = dltRecords.get(dltRecords.size() - 1);
        assertEquals(DLT_TOPIC, record.topic());
        assertEquals(expectedKey, record.key());
        assertEquals(expectedTransactionId, WorkloadBddSupport.headerValue(record.headers(), WorkloadDeadLetterPublisher.TRANSACTION_HEADER));
        String errorMessage = WorkloadBddSupport.headerValue(record.headers(), WorkloadDeadLetterPublisher.ERROR_MESSAGE_HEADER);
        WorkloadBddSupport.assertErrorContainsIgnoreCase(errorMessage, expectedErrorSubstring);
    }

    private void consumeRaw(String key, String payload, String authHeader, String transactionId) {
        ConsumerRecord<String, String> record = new ConsumerRecord<>(MAIN_TOPIC, KAFKA_PARTITION_ZERO, INITIAL_OFFSET, key, payload);
        if (authHeader != null) {
            record.headers().add(WorkloadEventConsumer.AUTHORIZATION_HEADER, authHeader.getBytes(StandardCharsets.UTF_8));
        }
        if (transactionId != null) {
            record.headers().add(WorkloadEventConsumer.TRANSACTION_HEADER, transactionId.getBytes(StandardCharsets.UTF_8));
        }
        consumer.consume(record);
    }
}
