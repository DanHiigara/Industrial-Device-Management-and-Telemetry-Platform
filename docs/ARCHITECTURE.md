# Architecture

## Purpose and scope

The platform is a modular reference backend for managing devices and accepting telemetry. Each service owns one bounded responsibility. The design favors understandable failure semantics over unverified production-scale guarantees.

## Components

### API gateway

Spring Cloud Gateway exposes `/api/*`. Registration/login and telemetry ingestion are public at the gateway because they use their own credentials; other routes require a valid JWT. Downstream device and alert services also validate JWTs.

### Auth service

The auth service stores BCrypt password hashes in PostgreSQL and issues signed HS256 JWTs containing the user's role. Public registration can request `VIEWER` or `ENGINEER`; `ADMIN` self-assignment is rejected. A real deployment would replace open registration with invitation or approval.

### Device service

The device service owns metadata and generates a 32-character random API key. JWT role claims are translated to Spring `ROLE_*` authorities. Telemetry validates device credentials through an internal POST endpoint protected by `X-INTERNAL-TOKEN`; the device key is sent in the request body rather than the URL.

### Telemetry service

The request thread validates the payload and device key, then submits work to a fixed-size executor backed by an `ArrayBlockingQueue`. `AbortPolicy` converts queue saturation into HTTP `429`. The worker writes to InfluxDB and then publishes normalized JSON to `telemetry.normalized`, keyed by device ID.

### Alert service

The alert service consumes normalized events, loads enabled rules, applies optional device scoping, and persists an alert when a numeric metric is strictly greater than a `THRESHOLD`. Rule creation requires `ADMIN` or `ENGINEER`; reads require an authenticated JWT.

`RATE_OF_CHANGE` and `DEVICE_OFFLINE` are domain placeholders only.

## Telemetry sequence

```text
Device       Gateway       Telemetry       Device svc       Influx       Kafka
  | POST + key  |               |               |               |            |
  |------------>|-------------->|               |               |            |
  |             |               | POST validate |               |            |
  |             |               |-------------->|               |            |
  |             |               |<-- valid -----|               |            |
  |             |               | enqueue       |               |            |
  |<-- 202 / 429|<--------------|               |               |            |
  |             |               | worker ---------------------->|            |
  |             |               | worker ----------------------------------->|
```

## Consistency and failure semantics

- Device-key validation happens before queue admission.
- `202` means queued, not durably stored.
- Queue rejection returns `429` and performs no downstream write.
- InfluxDB and Kafka are not wrapped in a distributed transaction.
- InfluxDB succeeds before Kafka is attempted; a Kafka failure can leave telemetry stored without an alert event.
- Worker failures are not retried or placed on a dead-letter queue.
- Kafka messages use `deviceId` as the key for per-device partition ordering.
