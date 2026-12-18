# Industrial Device Management & Telemetry Platform

A Java 17 and Spring Boot reference implementation for device registration, API-key-authenticated telemetry ingestion, time-series persistence, Kafka event delivery, and threshold alerting.

This is a portfolio project and engineering sandbox—not a production deployment or client deliverable. It demonstrates service boundaries, security controls, bounded asynchronous work, and testable failure behavior without using proprietary source code or data.

## What is implemented

- A Spring Cloud API gateway with JWT validation
- User registration and login with BCrypt password hashes and HS256 access tokens
- Device registration, generated API keys, lookup, heartbeat, and deletion
- Telemetry validation through a protected service-to-service API-key check
- A bounded ingestion executor that returns HTTP `429` when its queue is saturated
- InfluxDB writes followed by normalized Kafka event publication
- Device-scoped and global `THRESHOLD` alert rules persisted in PostgreSQL
- A Java CLI that generates sample device telemetry
- Unit and JPA slice tests for authentication, JWT claims/roles, devices, telemetry, backpressure, serialization, and alerts
- Docker Compose infrastructure for local demonstrations

`RATE_OF_CHANGE` and `DEVICE_OFFLINE` exist in the domain model but are not evaluated yet. See [Known limitations](docs/LIMITATIONS.md) for the exact boundary of the implementation.

## Architecture at a glance

```text
                                   JWT-protected routes
User / operator ───────────────► API Gateway ──────────────┐
       │                            :8080                   │
       │                                                   │
       └── register / login ─► Auth Service :8081          │
                                                           ▼
Device / simulator ── X-API-KEY ─► Telemetry Service :8083
                                           │
                          service token + API-key check
                                           │
                                           ▼
                                   Device Service :8082
                                           │
                  ┌────────────────────────┴────────────────┐
                  ▼                                         ▼
            InfluxDB write                        Kafka normalized event
                                                            │
                                                            ▼
                                                  Alert Service :8084
                                                            │
                                                            ▼
                                                        PostgreSQL
```

PostgreSQL stores users, devices, alert rules, and alert events. InfluxDB stores telemetry measurements. Redpanda provides a Kafka-compatible local broker. More detail is in [Architecture](docs/ARCHITECTURE.md).

## Repository layout

| Module | Responsibility |
|---|---|
| `api-gateway` | External routing and JWT authentication |
| `auth-service` | Registration, login, password hashing, JWT issuance |
| `device-service` | Device metadata and API-key validation |
| `telemetry-service` | Admission control, InfluxDB writes, Kafka publication |
| `alert-service` | Threshold-rule management and event evaluation |
| `simulator-cli` | Sample telemetry generator |
| `common-lib` | Shared telemetry DTOs, identifiers, and API errors |

## Build and test

Prerequisites: JDK 17 and Maven 3.9+.

```bash
mvn clean verify
```

The standard test suite does not require Docker. Repository slice tests use in-memory H2; Kafka, InfluxDB, and cross-service behavior are isolated behind test doubles. Docker-backed end-to-end tests remain future work.

## Local demonstration

Prerequisites: Docker with Compose, in addition to JDK and Maven.

```bash
cp .env.example .env
# Replace every placeholder in .env with local random values.
mvn clean package
docker compose up --build
```

External entry point: `http://localhost:8080`.

1. Register with `POST /api/auth/register` and log in with `POST /api/auth/login`.
2. Create a device with `POST /api/devices`, using an `ADMIN` or `ENGINEER` bearer token.
3. Send telemetry to `POST /api/telemetry` with the returned device key in `X-API-KEY`.
4. Create or inspect threshold rules under `/api/alerts` with a bearer token.

Example telemetry:

```json
{
  "deviceId": "WT-ESP32-001",
  "timestamp": "2026-01-05T14:32:10Z",
  "temperature": 42.7,
  "vibration": 0.012,
  "status": "OK"
}
```

An HTTP `202 Accepted` response means the event entered the in-memory ingestion queue. It does **not** guarantee that InfluxDB and Kafka have durably accepted it.

Run the packaged simulator after registering a device:

```bash
java -jar simulator-cli/target/simulator-cli-1.0.0.jar \
  --deviceId WT-ESP32-001 \
  --apiKey '<device-api-key>'
```

## Engineering notes

- [Architecture and data flow](docs/ARCHITECTURE.md)
- [Operations guide](docs/OPERATIONS.md)
- [Security model](docs/SECURITY.md)
- [Known limitations and roadmap](docs/LIMITATIONS.md)
- [AI-assistance disclosure](docs/AI_ASSISTANCE.md)

## License

Licensed under the [MIT License](LICENSE).
