# Trainer Workload Service

Spring Boot microservice that tracks and aggregates each trainer's monthly training duration in an in-memory H2 database. Designed to integrate with the main **Gym CRM** service over REST with JWT Bearer authentication, Eureka service discovery, and `X-Transaction-Id` distributed request tracing.

## Architecture

Structured using **Onion Architecture**:

- `domain` — Core domain models (`TrainerWorkload`, `YearSummary`, `MonthSummary`, `WorkloadAction`, `ActionType`), validation rules, exceptions, and repository port.
- `application` — Use-case services (`TrainerWorkloadService`) and JWT validation port.
- `infrastructure` — H2/JPA persistence implementation and stateless Spring Security JWT filter chain.
- `presentation` — REST controller (Richardson Maturity Model Level 2), DTOs, mappers, RFC 7807 `ProblemDetail` exception handler, and `RestTransactionFilter`.

## Prerequisites

- **Java 17**
- **Maven 3.9+**
- **Eureka Discovery Server** (optional for local standalone run; disable via `EUREKA_CLIENT_ENABLED=false`)

## Quick Setup & Run

### 1. Build and run unit tests

```bash
mvn clean test
```

### 2. Run the service

With Eureka running on `http://localhost:8761/eureka/`:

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
| `EUREKA_CLIENT_ENABLED` | `true` | Enables/disables Eureka client |
| `EUREKA_REGISTER` | `true` | Registers this instance with Eureka |
| `EUREKA_FETCH_REGISTRY` | `true` | Fetches registry from Eureka |
| `EUREKA_URI` | `http://localhost:8761/eureka/` | Eureka server URL |
| `DATASOURCE_URL` | `jdbc:h2:mem:trainer_workload_db;DB_CLOSE_DELAY=-1` | In-memory H2 JDBC URL |

## REST API

All `/api/**` endpoints require `Authorization: Bearer <jwt>` and support `X-Transaction-Id` header propagation (auto-generated if omitted and echoed in the response).

### Update Trainer Workload

- **POST** `/api/workloads` — returns `200 OK`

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

`actionType` accepts `ADD` or `DELETE`.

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
