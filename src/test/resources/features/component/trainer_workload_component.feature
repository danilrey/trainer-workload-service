Feature: Trainer Workload Service Component Behavior
  As the trainer-workload-service microservice
  I want to process authorized ADD/DELETE workload events, route invalid events to DLT, and serve monthly summaries via REST
  So that trainer hours are calculated accurately and invalid/unauthorized messages never corrupt state

  Scenario: Process multiple ADD and DELETE workload events and query summaries via REST
    Given a valid service JWT token
    When a workload event arrives for trainer "John.Doe" named "John" "Doe" active true on "2026-06-10" with duration 60 and action "ADD" and transactionId "wl-comp-1"
    And a workload event arrives for trainer "John.Doe" named "John" "Doe" active true on "2026-06-20" with duration 45 and action "ADD" and transactionId "wl-comp-2"
    And a workload event arrives for trainer "John.Doe" named "John" "Doe" active true on "2026-07-05" with duration 30 and action "ADD" and transactionId "wl-comp-3"
    Then querying GET "/api/workloads/John.Doe" with valid JWT returns status 200 and month 6 of year 2026 has duration 105
    And querying GET "/api/workloads/John.Doe/years/2026/months/7" with valid JWT returns status 200 and duration 30
    And searching trainers by firstName "John" and lastName "Doe" with valid JWT returns status 200 and 1 trainer
    When a workload event arrives for trainer "John.Doe" named "John" "Doe" active true on "2026-06-20" with duration 45 and action "DELETE" and transactionId "wl-comp-4"
    Then querying GET "/api/workloads/John.Doe/years/2026/months/6" with valid JWT returns status 200 and duration 60
    When a workload event arrives for trainer "John.Doe" named "John" "Doe" active true on "2026-06-10" with duration 60 and action "DELETE" and transactionId "wl-comp-5"
    Then querying GET "/api/workloads/John.Doe/years/2026/months/6" with valid JWT returns status 200 and duration 0

  Scenario: Deleting workload for an unknown trainer or exceeding duration clamps safely without DLT
    Given a valid service JWT token
    When a workload event arrives for trainer "Unknown.Coach" named "Unknown" "Coach" active true on "2026-05-01" with duration 60 and action "DELETE" and transactionId "wl-comp-noop"
    Then no DLT message should be published
    And querying GET "/api/workloads/Unknown.Coach" with valid JWT returns status 404

  Scenario: Negative REST API scenarios return 401, 400, and 404
    Given a valid service JWT token
    When an unauthenticated client queries GET "/api/workloads/John.Doe"
    Then the workload REST response status should be 401
    When a client with invalid JWT queries GET "/api/workloads/John.Doe"
    Then the workload REST response status should be 401
    When querying GET "/api/workloads/Missing.Trainer" with valid JWT
    Then the workload REST response status should be 404
    When querying GET "/api/workloads/Missing.Trainer/years/2026/months/13" with valid JWT
    Then the workload REST response status should be 400

  Scenario: Invalid or unauthorized Kafka messages are routed to the Dead Letter Topic
    When an unauthorized raw Kafka message arrives with key "Bad.Auth", payload "{}", and transactionId "wl-dlt-auth"
    Then a DLT message should be published with key "Bad.Auth", transactionId "wl-dlt-auth", and error containing "Bearer JWT"
    Given a valid service JWT token
    When a raw Kafka message arrives with valid JWT, key "Bad.Json", payload "{malformed-json", and transactionId "wl-dlt-json"
    Then a DLT message should be published with key "Bad.Json", transactionId "wl-dlt-json", and error containing "Invalid JSON"
    When a raw Kafka message arrives with valid JWT, key "Bad.Fields", payload "{\"trainerUsername\":\"Bad.Fields\",\"trainerFirstName\":\"\",\"trainerLastName\":\"Doe\",\"isActive\":true,\"trainingDate\":\"2026-06-15\",\"trainingDuration\":60,\"actionType\":\"ADD\"}", and transactionId "wl-dlt-fields"
    Then a DLT message should be published with key "Bad.Fields", transactionId "wl-dlt-fields", and error containing "first name"
