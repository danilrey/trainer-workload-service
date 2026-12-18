# Trainer Workload Service

Spring Boot microservice that tracks and aggregates each trainer's monthly training duration in an in-memory H2 database. Workload updates are consumed asynchronously from **Apache Kafka** (with a Dead Letter Topic for invalid messages), while read queries are served over REST with JWT Bearer authentication, Eureka service discovery, and `X-Transaction-Id` distributed tracing.

## Architecture

Structured using **Onion Architecture**:

- `domain` — Core domain models (`TrainerWorkload`, `YearSummary`, `MonthSummary`, `WorkloadAction`, `ActionType`), validation rules, exceptions, and repository port.
- `application` — Use-case services (`TrainerWorkloadService`) and JWT validation port.
- `infrastructure` — H2/JPA persistence adapter, stateless Spring Security JWT filter chain, and Apache Kafka consumer + DLT publisher (`infrastructure/messaging`).
- `presentation` — Read-only REST controller (Richardson Maturity Model Level 2), DTOs, mappers, RFC 7807 `ProblemDetail` exception handler, and `RestTransactionFilter`.

## Prerequisites

- **Java 17**
- **Maven 3.9+**
- **Apache Kafka** (running on `localhost:9092` by default)
- **Eureka Discovery Server** (optional for local standalone run; disable via `EUREKA_CLIENT_ENABLED=false`)

## Quick Setup & Run

### 1. Build and run unit tests

```bash
mvn clean test
```

### 2. Run the service

With Eureka (`http://localhost:8761/eureka/`) and Kafka (`localhost:9092`) running:

```bash
mvn spring-boot:run
```

Standalone (without Eureka):

```powershell
$env:EUREKA_CLIENT_ENABLED="false"
mvn spring-boot:run
```

By default, the service starts on port **8081**.

## Configuration

| Environment Variable | Default | Description |
| --- | --- | --- |
| `SERVER_PORT` | `8081` | HTTP server port |
| `JWT_SECRET` | Shared Base64 dev secret matching `gym_crm` | Base64-encoded HMAC-SHA secret (at least 256 bits) |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` | Apache Kafka bootstrap servers |
| `WORKLOAD_KAFKA_TOPIC` | `trainer-workload-events` | Main Kafka topic for trainer workload events |
| `WORKLOAD_KAFKA_DLT_TOPIC` | `trainer-workload-events.dlt` | Dead Letter Topic for invalid/unauthorized messages |
| `WORKLOAD_KAFKA_GROUP_ID` | `trainer-workload-service` | Kafka consumer group ID |
| `WORKLOAD_KAFKA_PARTITIONS` | `1` | Partition count for auto-created topics |
| `WORKLOAD_KAFKA_REPLICAS` | `1` | Replication factor for auto-created topics |
| `EUREKA_CLIENT_ENABLED` | `true` | Enables/disables Eureka client |
| `EUREKA_REGISTER` | `true` | Registers this instance with Eureka |
| `EUREKA_FETCH_REGISTRY` | `true` | Fetches registry from Eureka |
| `EUREKA_URI` | `http://localhost:8761/eureka/` | Eureka server URL |
| `DATASOURCE_URL` | `jdbc:h2:mem:trainer_workload_db;DB_CLOSE_DELAY=-1` | In-memory H2 JDBC URL |

## Kafka Messaging Contract

- **Main topic:** `trainer-workload-events` (`String` key = `trainerUsername`, `String` value = JSON)
- **Dead Letter Topic:** `trainer-workload-events.dlt` (preserves key, value, `X-Transaction-Id`, and adds `X-Error-Message`)
- **Headers (UTF-8):**
  - `Authorization`: `Bearer <jwt>` (validated using `JWT_SECRET`)
  - `X-Transaction-Id`: `<uuid>` (propagated into SLF4J MDC; auto-generated if missing)

```json
{
  "trainerUsername": "John.Doe",
  "trainerFirstName": "John",
  "trainerLastName": "Doe",
  "isActive": true,
  "trainingDate": "2026-06-15",
  "trainingDuration": 60,
  "actionType": "ADD"
}
```

`actionType` accepts `ADD` or `DELETE`. Invalid messages (missing/invalid JWT, malformed JSON, missing required fields, or validation failures) are routed directly to `trainer-workload-events.dlt` without retry loops.

## REST API (Read Queries)

All `/api/**` endpoints require `Authorization: Bearer <jwt>` and support `X-Transaction-Id` header propagation (auto-generated if omitted and echoed in the response).

### Get Full Trainer Workload Summary

- **GET** `/api/workloads/{trainerUsername}` — returns `200 OK` or `404 Not Found`

```json
{
  "trainerUsername": "John.Doe",
  "trainerFirstName": "John",
  "trainerLastName": "Doe",
  "trainerStatus": true,
  "years": [
    {
      "year": 2026,
      "months": [
        {
          "month": 6,
          "trainingSummaryDuration": 60
        }
      ]
    }
  ]
}
```

### Get Monthly Training Duration

- **GET** `/api/workloads/{trainerUsername}/years/{year}/months/{month}` — returns `200 OK` or `404 Not Found`

```json
{
  "trainerUsername": "John.Doe",
  "year": 2026,
  "month": 6,
  "trainingSummaryDuration": 60
}
```

### Health Check

- **GET** `/actuator/health` (public, no JWT required)
