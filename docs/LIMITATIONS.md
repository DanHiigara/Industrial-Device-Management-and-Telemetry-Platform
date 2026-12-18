# Known limitations and roadmap

| Capability | Status | Notes |
|---|---|---|
| JWT registration/login | Implemented and tested | No refresh or revocation |
| Device CRUD and API keys | Implemented and tested | Plaintext keys; no rotation |
| Internal key validation | Implemented and tested | Shared service token |
| Bounded telemetry admission | Implemented and tested | Queue-full returns `429` |
| InfluxDB write | Implemented, unit-isolated | No Docker integration test |
| Kafka publication | Implemented and serialization-tested | No broker integration/dead letter |
| Threshold alert | Implemented and tested | Strict `value > threshold` |
| Rate-of-change alert | Scaffold only | Requires state/window semantics |
| Device-offline alert | Scaffold only | No scheduler/query |
| Atomic delivery | Not implemented | InfluxDB and Kafka can diverge |
| Idempotency | Not implemented | Retries can duplicate data |
| Observability | Not implemented | No probes, metrics export, or tracing |
| Migrations | Not implemented | JPA update is a demo convenience |
| HA/load validation | Not performed | No load, soak, or chaos tests |
| MQTT/TCP/dashboard | Not implemented | HTTP backend only |

## Prioritized next steps

1. Add durable ingress/outbox, idempotency, retries, and dead-letter handling.
2. Add Testcontainers end-to-end tests for PostgreSQL, InfluxDB, and Kafka.
3. Implement rate windows and scheduled offline evaluation with event-time semantics.
4. Add migrations, probes, metrics, traces, and correlation IDs.
5. Replace shared/plaintext credentials with production identity and key lifecycles.
6. Measure load and failures before making throughput or availability claims.
