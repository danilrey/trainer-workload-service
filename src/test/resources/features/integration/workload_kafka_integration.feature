Feature: Trainer Workload Service Kafka Integration (Embedded Kafka)
  As the trainer-workload-service microservice
  I want to consume real Kafka messages asynchronously from trainer-workload-events and route invalid messages to trainer-workload-events.dlt
  So that asynchronous microservice communication works end-to-end with authentication and error isolation

  Scenario: Consuming ADD and DELETE messages from real Kafka updates trainer monthly workload
    When an authenticated ADD Kafka message is sent for "Kafka.Coach" named "Kafka" "Coach" on "2026-06-15" with duration 60 and transactionId "wl-int-add-1"
    Then GET "/api/workloads/Kafka.Coach/years/2026/months/6" should eventually return duration 60
    When an authenticated DELETE Kafka message is sent for "Kafka.Coach" named "Kafka" "Coach" on "2026-06-15" with duration 60 and transactionId "wl-int-del-1"
    Then GET "/api/workloads/Kafka.Coach/years/2026/months/6" should eventually return duration 0

  Scenario: Unauthorized and malformed Kafka messages are routed to the real Dead Letter Topic
    When an unauthenticated Kafka message with key "NoAuth.Coach" and payload "{}" is sent with transactionId "wl-int-dlt-auth"
    Then real DLT topic "trainer-workload-events.dlt" should receive a record for key "NoAuth.Coach" with transactionId "wl-int-dlt-auth" and error containing "Bearer JWT"
    When an authenticated raw Kafka message with key "Broken.Json" and payload "{not-valid-json" is sent with transactionId "wl-int-dlt-json"
    Then real DLT topic "trainer-workload-events.dlt" should receive a record for key "Broken.Json" with transactionId "wl-int-dlt-json" and error containing "Invalid JSON"
