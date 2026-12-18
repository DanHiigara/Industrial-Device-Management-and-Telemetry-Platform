# Operations guide

## Prerequisites

- JDK 17
- Maven 3.9+
- Docker with Compose for the full local stack

## Configuration

Copy `.env.example` to `.env` and replace every placeholder. Compose supplies development defaults, but they are unsuitable for shared or internet-facing environments.

| Variable | Purpose |
|---|---|
| `POSTGRES_PASSWORD` | Database password |
| `INFLUX_ADMIN_PASSWORD` | InfluxDB administrator password |
| `INFLUX_TOKEN` | Telemetry write token |
| `JWT_SECRET` | Shared HS256 key; minimum 32 random bytes |
| `INTERNAL_SERVICE_TOKEN` | Authenticates internal API-key checks |

Environment variables are a local-demo mechanism, not production secret distribution.

## Build, test, and package

```bash
mvn clean verify
mvn clean package
java -jar simulator-cli/target/simulator-cli-1.0.0.jar --help
```

## Start and stop

```bash
docker compose up --build
docker compose down
```

`docker compose down -v` also deletes the local PostgreSQL and InfluxDB volumes.

| Component | Port |
|---|---:|
| API gateway | 8080 |
| Auth / Device / Telemetry / Alert | 8081 / 8082 / 8083 / 8084 |
| InfluxDB / PostgreSQL / Redpanda | 8086 / 5432 / 9092 |

Only the gateway should be internet-facing in a real deployment. Direct ports are exposed for local inspection.

## Operational behavior

- The telemetry queue defaults to 5,000 tasks and eight workers.
- `429` callers should retry with bounded exponential backoff and jitter.
- Compose startup ordering does not prove dependency readiness.
- JPA uses `ddl-auto: update`; introduce migrations before shared deployment.
- There are no Actuator probes, metrics/tracing backend, or alert delivery integration yet.

## Troubleshooting

- JWT startup errors: use the same `JWT_SECRET` of at least 32 bytes in all JWT-aware services.
- `403 invalid_api_key`: confirm device ID and API key belong together.
- `403 invalid_internal_token`: device and telemetry services need the same internal token.
- `429`: the in-memory queue is full; reduce input rate or measure before tuning capacity.
- Missing alerts: only enabled `THRESHOLD` rules are evaluated, using strict `>` comparison.
