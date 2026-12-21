# Observability for Spring Boot 4 with OpenTelemetry: companion code

Code for the book *Observability for Spring Boot 4 with OpenTelemetry*: traces, metrics and logs with Micrometer, Prometheus, Grafana, Tempo and Loki.

Tested with Java 21, Maven 3.9 and Spring Boot 4.2.1 (Micrometer 1.18.1, OpenTelemetry Java 1.68.0).

## Quick start

```bash
mvn test                      # 19 tests, no Docker needed
mvn -DskipTests package
java -jar shopflow-payments/target/shopflow-payments-1.0.0.jar &
java -jar shopflow-orders/target/shopflow-orders-1.0.0.jar &
curl -XPOST localhost:8081/orders -H 'Content-Type: application/json' \
  -d '{"sku":"BK-1","quantity":2,"unitPriceCents":2500,"customerId":"c-1"}'
```

The services send OTLP/HTTP to `localhost:4318`. Start the stack in `infra/` (`docker compose up -d`) to receive it.

## Chapter to module table

| Chapters | Module / folder | What it contains |
|---|---|---|
| 3 | `ch03-observation` | Observation API, `@Observed`, `TestObservationRegistry` |
| 4-24 | `shopflow-orders` | Order service: traces, metrics, logs, propagation, tests |
| 4-24 | `shopflow-payments` | Payment service: observation, counters |
| 4, 9, 10, 12, 15-18, 22 | `infra/` | Compose, Collector, Tempo, Loki, Prometheus, Grafana, alert rules, Kubernetes sketch |

## What was and was not run

Run: all Java modules and their 19 tests; both services as JARs against a stand-in OTLP listener; the OpenTelemetry Java agent next to the Spring starter; a rough load test.

**Not run:** everything in `infra/`. The files were checked for valid YAML and JSON only, because the author's environment had no Docker engine. Verify them in your environment. Appendix C of the book lists each item.

## Notes

- `shopflow-orders` runs each test class in its own JVM (`reuseForks=false`), because logging configuration is global.
- The Logback appender (`opentelemetry-logback-appender-1.0`) is an alpha release and is versioned separately from the SDK.
- Secrets: none are in this repository. `infra/.env.example` lists the variables a real deployment would set.

## License

MIT. See `LICENSE`.
