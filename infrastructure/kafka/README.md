# Weekly Kafka lab

Use Docker Desktop for one Apache Kafka broker, Kafbat UI, Prometheus, Grafana and a read-only event metrics process. JMX Exporter runs inside the broker. The weekly applications run on the host with Java 21 and Maven. Keep this stack local. The broker is plaintext, Kafka UI allows writes, and Grafana allows anonymous viewing. Published ports bind to loopback.

## Start from the repository root

```bash
bash infrastructure/kafka/setup.sh
bash infrastructure/kafka/configure.sh on
```

Setup downloads and verifies the JMX agent, creates a private Grafana password in the ignored local .env file, and prepares the eight single-partition topics. Docker volumes persist across stops. Use `docker compose -f infrastructure/kafka/compose.yaml stop` and `docker compose -f infrastructure/kafka/compose.yaml start` for subsequent sessions. Keep the existing PostgreSQL and optional MongoDB setup for the database labs.

The toggle creates an ignored .run/kafka.enabled marker per week, including existing local sparse clones. Use `bash infrastructure/kafka/configure.sh off` to remove those markers. Restart the Java apps after toggling. The shell launchers read the marker even when the scenario scripts clear environment variables. Maven tests do not read it. If a reset deletes the .run folder, enable the marker again.

Rebuild after changing shared sources. In Weeks 01–03 run `mvn -Dmaven.test.skip=true package`, in 04–05 run `bash scripts/build.sh`, and in 06–08 run `bash scripts/build.sh all`. Keep 00-foundation alongside the week directory. Maven adds its shared Kafka Java sources during generate-sources.

## IntelliJ IDEA

Import the desired Maven project and reload Maven. Use its Java 21 application run configuration and retain its existing database and token variables. Stop the matching shell-started app first to free its port. Under Run → Edit Configurations → Program arguments add

```text
--lab.kafka.enabled=true --lab.kafka.bootstrap-servers=localhost:9092
```

For Week 06 Clean also use `--pocketbank.persistence=jdbc` to exercise PostgreSQL. For Week 08 Event Sourced use `--coinledger.storage=jdbc`. Kafka works with the in-memory modes too. Inside the Docker network the broker address is `kafka:29092`.

Each module's application.properties sets lab.kafka.topic, lab.kafka.group and lab.kafka.source. For an independent debugging consumer add e.g. `--lab.kafka.group=debug-week03`. A fresh group reads from earliest. Instances in the same group share work, so an idle member is expected when multiple variants share one partition. Keep the standard topic names for the dashboard and verification script. The shared producer and consumer breakpoints are BusinessEvents.send and BusinessEvents.consume under 00-foundation/shared/kafka/common/lab/events.

## Business operations

| Week | Successful REST operation | Topic | Event |
| --- | --- | --- | --- |
| 01 | Search books | week01.book-searched | BookSearched |
| 02 | Confirm a reserved phone for the first time | week02.order-created | OrderCreated |
| 03 | Create a transfer | week03.money-transferred | MoneyTransferred |
| 04 | Read parcel tracking via MVC or WebFlux | week04.parcel-tracked | ParcelTracked |
| 05 | Create a payment that immediately succeeds | week05.payment-completed | PaymentCompleted |
| 06 | Post a transfer in any variant | week06.transfer-posted | TransferPosted |
| 07 | Place an order in modular or baseline | week07.order-confirmed | OrderConfirmed |
| 08 | Earn or redeem points in either app | week08.ledger-events | PointsEarned or PointsRedeemed |

Each record includes a unique id, eventType, source, occurredAt and selected business fields. Replayed responses are excluded. Kafka does not replace the existing in-process ordering or ledger logic. Week 07's optional fulfilment service participates in the consumer group. The courier simulator is unchanged. Background payment transitions and gRPC calls are outside the REST hooks.

## Try it

```bash
curl -fsS 'http://localhost:20101/books?q=garden&limit=2'
```

In [Kafka UI](http://localhost:8080/ui/clusters/senior-architect/all-topics), open week01.book-searched → Messages and select the latest records. Inspect the JSON and key. The demo script sends synthetic records, which are excluded from the business panels.

[Grafana](http://localhost:3000/d/weekly-kafka/kafka-c2b7-weekly-traffic) refreshes every five seconds. The business panels count recognized records read by the independent metrics process, starting from retained history on its last restart. The JMX incoming counter includes demos and resets with the broker. Kafka UI counts retained records. [Prometheus](http://localhost:9090) exposes `sum by (topic,event) (weekly_business_events_total)`. JMX metrics are at http://localhost:9404/metrics.

Run `bash scripts/run-scenario.sh all` inside each built week with the databases ready. Scenarios stop and restart apps and reset fixtures. Back up lab data first. Start Week 03 with `bash scripts/db-up.sh --mongo` before its suite. Restart one application per week afterwards to drain any remaining lag, then run from the root

```bash
bash infrastructure/kafka/verify.sh
```

The check requires all nine event types and zero observed lag for senior-week01 through senior-week08. Pause traffic for a stable reading. It checks existing records, so compare before/after counts for a new run.

## Delivery limits

This is asynchronous lab telemetry. A bounded queue protects HTTP requests. Successful broker writes use idempotence and all available replica acknowledgements. A failed send, saturation or process exit can lose events. There is no atomic database/Kafka transaction or production outbox. Consumers classify events into Micrometer counters (weekly.kafka.consumed), then commit offsets per batch. A retry may recount a batch. Look for "Consumed topic=" and "Kafka publication failed" in the application logs. The metrics process reads partitions directly without committing any application offsets.

For a focused replay test, stop both Week 08 applications and keep other writers off the ledger topic. With Kafka enabled and the Week 08 jars built, run `bash infrastructure/kafka/check-replay.sh`. It starts a temporary memory-backed instance, submits one new command, one replay and one conflict, then checks that the end offset advanced by exactly one. It stops that instance and leaves the test event in Kafka.

## Consumer lag experiment

[Run the isolated 100,000-record lab](lag-lab/README.md) to compare one consumer with six and inspect the backlog in Grafana.
