# 14 - Cloud mapping (Week 07, OrderTown modular shop)

Status: GENERATED / NOT EXECUTED. This document maps the Week 07 laboratory (one tiny online shop built twice behind the same HTTP contract, as a MODULAR MONOLITH with five rule-checked modules and an in-process event bus, and as a deliberately TIGHTLY COUPLED BASELINE, plus an extracted `fulfilment-service` behind the interface `FulfilmentPort`) onto managed cloud services. No cloud account was used and nothing here was deployed, priced, run or measured. Every statement about a cloud product is an ASSUMPTION built from general knowledge at generation time and is UNVERIFIED unless it is tied to [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md), which covers only AWS and Azure; all Google Cloud (GCP) content has no support from that file and is UNVERIFIED throughout. Product names, delivery guarantees, quotas and feature sets change: confirm each against current provider documentation before relying on it. Labels used here: ASSUMPTION (a reasoned expectation or an input chosen by the author), UNVERIFIED (not checked against documentation), ILLUSTRATIVE (an example with invented numbers), PREDICTED (derived from the code by reading), NOT REPRODUCED LOCALLY (a cloud property the laboratory cannot show). Commands or behaviour that depend on macOS, Maven resolution, ArchUnit 1.4.1, Spring Boot 4.0.0, Spring 7, Tomcat 11 or Jackson 3 are "verify on the Mac". Known defects are cited as "17 section 8 item N". Everything in OrderTown is fictional: the products (P1 "Notebook", P2 "Desk Lamp"), the customer `C-100`, the invoices and the shipments are simulated; no real shop, carrier, payment or credential exists, and there is no secret anywhere in Week 07 (no database, no token, no password).

Related: [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [08-RUNBOOK.md](08-RUNBOOK.md), [09-SCENARIOS.md](09-SCENARIOS.md), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [15-LEADERSHIP.md](15-LEADERSHIP.md), [17-VERIFICATION.md](17-VERIFICATION.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [adr/ADR-005-synchronous-module-calls-versus-domain-events.md](adr/ADR-005-synchronous-module-calls-versus-domain-events.md), [adr/ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md](adr/ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md), [adr/ADR-010-fulfilment-extraction-behind-fulfilmentport.md](adr/ADR-010-fulfilment-extraction-behind-fulfilmentport.md), [adr/ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md](adr/ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md), [adr/ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md](adr/ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md), [adr/ADR-016-when-to-stay-modular-and-when-to-extract.md](adr/ADR-016-when-to-stay-modular-and-when-to-extract.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md).

## 1. What the laboratory is, and what it is not

Week 07 runs up to three Java 21 processes on one Mac, all bound to 127.0.0.1: the modular app on 20701, the baseline app on 20702 and the extracted fulfilment service on 20703. There is no database, no Docker, no Compose, no broker and no network between components other than loopback. Every module owns private in-memory state (ADR-015), a restart loses everything (17 section 8 item 2), there is no authentication on any endpoint (17 section 8 item 5) and the "event bus" is a Java class: `InProcessEventBus` keeps a FIFO queue, drains it on the calling thread under one bus-wide lock, wraps every delivery so that a subscriber exception becomes a `FAILED` delivery record, and keeps at most 1000 envelopes in an `EventLog` for lab redelivery.

What the lab teaches is a structure question: which package may use which, how a module hides behind a public API, how modules cooperate through the published language of events, and what an extraction of one module costs when the module already hides behind an interface. What a cloud adds is topology: durable brokers with their own delivery semantics, separate deployables with separate failure domains, networks that time out, and identities and secrets. The lab shows the shape of the first and the seam of the second; it does not show any throughput, latency or availability difference between the three apps, and neither does this document. The only direction it states is PREDICTED and reasoned: the remote fulfilment mode adds one network call per order and one new failure mode, and the measurement tables in [11-PERFORMANCE.md](11-PERFORMANCE.md) are blank.

Section "What a single laptop can never validate" of [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md) applies in full, and so does the last row of its shared-responsibility table: managed services move operations, not correctness. A managed broker does not make a consumer idempotent (the processed-event sets in the subscribers do), does not make delivery causally ordered (known defect 18 survives any transport unless the design changes), and does not make a stock reservation all-or-nothing (the single check-then-apply under one lock in `InMemoryInventory.reserve` does).

## 2. Element-by-element mapping

AWS and Azure columns follow the entries of [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md) where they exist (entries "Queues", "Pub/sub and event routing", "Streaming", "API gateway and load balancer", "Container orchestration", "Identity", "Secrets", "Observability", "Relational database") and are otherwise ASSUMPTION; the GCP column is UNVERIFIED throughout.

| OrderTown element | AWS (ASSUMPTION) | Azure (ASSUMPTION) | GCP (UNVERIFIED) | What carries over | What does not (NOT REPRODUCED LOCALLY) |
|---|---|---|---|---|---|
| The modular app, one jar `ordertown-modular.jar`, five modules in one JVM | one container on ECS (Fargate or EC2) or a pod on EKS | Azure Container Apps or AKS | Cloud Run or GKE | the module boundaries, the contract tests and the architecture tests travel with the code; one deployable means one release, one rollback | stateless replicas: the lab state is in memory, so two replicas would disagree about stock and orders (see the data row below) |
| The baseline app, one jar, tangled areas | the same | the same | the same | a measured comparison object for the Coupling tool | nothing: it is a teaching device, never a target |
| `InProcessEventBus` (FIFO queue, isolated delivery, bus-wide lock, sticky failure switch) | SNS topic with SQS queues per subscriber; or EventBridge bus with rules; or MSK or Kinesis for a log | Service Bus topic with one subscription per subscriber; or Event Grid; or Event Hubs for a log | Pub/Sub topic with one subscription per subscriber | one publisher, several independent subscribers, each gets its own copy; a failing subscriber must not break the publisher | broker durability, retry schedules, dead-letter queues, replay, partitions, quotas, cross-AZ behaviour, back-pressure; and the lab bus delivers inside the HTTP request, a broker delivers after it (the 201 would no longer show `SHIPPED`, see section 5) |
| `EventEnvelope` (`eventId` `EVT-000001`.., `occurredAt`, payload), the sealed `DomainEvent` types in `shared` | the message body plus message attributes (type, event id); optionally a schema in EventBridge Schema Registry or a Glue registry | message body plus application properties (type, message id); optionally Event Grid schemas | message data plus attributes; optionally a Pub/Sub schema | the published language: the event type names and fields are the contract between modules or services | schema governance, compatibility checks, versioning policy (Week 08 builds on the vocabulary) |
| `EventLog` (last 1000 envelopes, per-subscriber `DELIVERED` or `FAILED`) | CloudWatch Logs and metrics, SQS dead-letter queue, EventBridge archive | Azure Monitor, Service Bus dead-letter sub-queue | Cloud Logging, Pub/Sub dead-letter topic | the idea that every delivery outcome is recorded per subscriber and visible to an operator | retention, query, alerting; the lab log is volatile and bounded, so `redeliver` of an older event answers 404 `event_not_found` |
| `POST /lab/redeliver`, `POST /lab/redeliver-failed` | SQS redrive from a dead-letter queue to the source queue; EventBridge archive replay | Service Bus resubmit from the dead-letter sub-queue | Pub/Sub dead-letter redrive or seek to a timestamp | redelivery to the subscriber that failed, and the consumer must be idempotent | per-order ordering: the lab replays oldest first per subscriber (known defect 18); a FIFO queue with a message group id per order, or a partition keyed by `orderId`, gives per-order order in a managed service (ASSUMPTION) |
| `FailureSwitch` and `POST /lab/fail?listener=` | fault injection service, chaos tooling | Azure Chaos Studio | fault injection tooling | a controlled way to make one subscriber fail on demand | the lab switch is sticky and global; real failures are partial, intermittent and correlated |
| Idempotent consumers (processed event ids and state checks in the four subscribers) | the same code behind SQS, SNS or Lambda; at-least-once is the default of the standard services (ASSUMPTION) | the same behind Service Bus peek-lock | the same behind Pub/Sub | the consumer rule: a duplicate or late delivery changes nothing and is counted | the processed-id sets live in module memory; in production they live in the module's own database table, written in the same transaction as the effect |
| Module-private in-memory stores (`InMemoryCatalog`, `InMemoryInventory`, `InMemoryOrderStore`, `InMemoryInvoiceStore`, `InMemoryShipmentStore`) | one schema per module in RDS or Aurora PostgreSQL, or one database per extracted service | Azure Database for PostgreSQL flexible server, a schema per module | Cloud SQL for PostgreSQL | data ownership: only the owner reads or writes its data; others use the API or events | durability, transactions across the module's own tables, migrations, backups; the next step is documented in ADR-015 and NOT built |
| `FulfilmentPort` with `LocalFulfilmentPort` and `HttpFulfilmentPort` | the same interface; the adapter calls a service behind an ALB, API Gateway or service discovery; or an adapter that publishes to SQS | the same, behind Application Gateway or API Management | the same, behind a load balancer or Cloud Run URL | the seam: the subscriber does not change when the adapter changes (ADR-010) | service discovery, TLS, authentication of the call, retries and circuit breakers, load balancing between several service replicas |
| `fulfilment-service` jar on 20703 (own rules, own in-memory store, idempotent per `orderId`) | an ECS or EKS service with its own database | a Container App or AKS service with its own database | a Cloud Run or GKE service with its own database | an independent deployable with its own state and its own contract tests (`ShipmentContract`) | independent scaling, independent release cadence and failure isolation: the lab starts it by hand and it shares the laptop's failure domain |
| `HttpFulfilmentPort` bounded timeouts (connect 500 ms, read 2000 ms), no retry, no circuit breaker | client timeouts in the SDK, retry with backoff and jitter, App Mesh or a library breaker (ASSUMPTION) | the same via Polly-style or mesh policies (ASSUMPTION) | the same via Cloud Run or mesh policies (ASSUMPTION) | every remote call is bounded and every failure becomes one exception (`FulfilmentUnavailableException`) | managed retry policies, gateway timeouts that must be coordinated with the client's (see section 4) |
| Tolerant reader and `EVOLVED` mode (`estimatedDeliveryDays`) | consumer-driven contract tests in the pipeline; API Gateway or OpenAPI validation at the edge | the same with API Management policies | the same | additive change is safe for a reader that ignores unknown fields | schema registries and breaking-change detection tooling; the lab has one consumer and one provider |
| `GET /lab/consistency` (cross-module invariants through public APIs) | a reconciliation job and a dashboard | the same | the same | an invariant checker that reads only public APIs; it is also a good production reconciliation idea | the report is a snapshot of one process; across services it becomes a reconciliation over several stores, with lag (17 section 8 item 20) |
| Lab guard (flag, Host check, `X-OrderTown-Lab: 1`) and `/lab/**` | NOT deployed: replaced by authenticated admin tooling behind a private network or a bastion | NOT deployed | NOT deployed | the habit of a default-off, guarded administrative surface | the guard is not authentication (17 section 8 item 5); `/lab/reset` must never exist in production |
| `StartupChecks` (mode, loopback URL, timeouts 100..10000 ms, `server.address`) | the same checks in the container entrypoint plus a readiness probe that fails while the application refuses | the same | the same | fail fast with a message that names the property, never a value | loopback and `server.address` checks mean nothing behind a load balancer: the boundary becomes network policy and identity |
| `GET /actuator/health` | target group health check, ECS or EKS probe | Application Gateway probe, container probes | load balancer or Cloud Run health check | answers 200 `{"status":"UP"}` | liveness only: it says nothing about the remote service or about stuck orders (ASSUMPTION; verify what Boot 4 reports on the Mac) |
| ArchUnit rules MR1..MR8 (21 rule factories) and the seven violation probe classes (13 tests in `ModuleBoundaryViolationProbeTest`) | a pipeline step that fails the build (CodeBuild, CodePipeline, GitHub Actions) | Azure Pipelines or GitHub Actions | Cloud Build or GitHub Actions | the rules run on class files in any CI with Maven and a JDK | CI caching, build time and the policy for who may change a rule (see [15-LEADERSHIP.md](15-LEADERSHIP.md)) |
| Coupling tool (`tools/Coupling.java`) | a scheduled pipeline job that publishes the trend | the same | the same | counts from sources, no network, indicative only (17 section 8 item 14) | the numbers are hand-estimated until run; a trend needs history |
| `scripts/*.sh`, `scenarios/S07-NN.sh` | pipeline stages, deployment jobs, smoke tests and game-day drills | the same | the same | scenarios become smoke tests and drills in a staging environment | the scripts target macOS (17 section 8 item 15); environments, approvals and change records do not exist locally |

Nothing in the table claims that a product "supports" a feature in a specific configuration. The cell text is a reading list for a design review, not a verified compatibility statement.

## 3. The bus on four transports (SNS/SQS, Kafka, EventBridge, and the Azure and GCP counterparts)

Section "Pub/sub and event routing" of [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md) says: one publisher, many independent subscribers, filtering by attribute, each subscriber gets its own copy, and "Event envelope and schema versioning matter more than transport; keep handlers idempotent so a transport change only changes the adapter". The table compares the semantics that matter to the four OrderTown subscribers (billing, fulfilment, inventory, ordering). Every cell about a product is an ASSUMPTION about general behaviour at generation time (UNVERIFIED; check the provider's current documentation, especially ordering scopes, deduplication windows, retention and quotas).

| Semantic | OrderTown in-process bus (from the code) | SNS fan-out to SQS (ASSUMPTION) | Kafka topic with consumer groups (ASSUMPTION; foundation "Streaming") | EventBridge bus with rules (ASSUMPTION) | Service Bus topic and subscriptions (ASSUMPTION) | Pub/Sub topic and subscriptions (UNVERIFIED) |
|---|---|---|---|---|---|---|
| Fan-out to four subscribers | the bus calls every `EventSubscriber`, sorted by `name()`: billing, fulfilment, inventory, ordering; each ignores the types it does not handle | one topic, four subscribed queues; filter policies can replace the "ignore the types I do not handle" switch | one topic, four consumer groups; each group reads the whole log | one rule per target, or a pattern per subscriber | one subscription per subscriber, with filters | one subscription per subscriber, with filters |
| Delivery guarantee | exactly one attempt per publish; a failure is recorded `FAILED`; redelivery only by hand (`/lab/redeliver*`) | at-least-once with retries until the queue accepts; the consumer polls and deletes | at-least-once per consumer group; offsets commit after processing | at-least-once to each target with a retry window, then a dead-letter queue if configured | at-least-once with peek-lock and a delivery count, then dead-letter | at-least-once with acknowledgement deadline, then dead-letter topic if configured |
| Ordering | strict FIFO across all events (one queue, one loop, one lock); redelivery is NOT causally ordered (17 section 8 item 18) | standard queues: best effort only; FIFO queues order within a message group id (use `orderId`) | order within a partition; choose the partition key `orderId` to order one order's events | no ordering guarantee between events (ASSUMPTION) | sessions give ordered groups (session id `orderId`) | ordering keys give order per key when enabled |
| Duplicates | the bus never duplicates by itself; the lab can (`redeliver`); subscribers count ignored duplicates | possible; deduplication windows exist on FIFO queues (verify) | possible after rebalances or retries; idempotent producer helps the producer side only | possible | duplicate detection exists on some entities (verify) | possible |
| Redelivery of a failed delivery | `POST /lab/redeliver-failed`: only the failed subscriber, oldest first | automatic via visibility timeout, then the redrive policy to a dead-letter queue; manual redrive back | the consumer does not advance its offset, or republishes to a retry topic | automatic retry policy, then dead-letter; archive and replay exist (verify) | lock expiry and delivery count, then dead-letter; resubmit by hand | redelivery after the ack deadline, then dead-letter; seek to a timestamp or snapshot for replay |
| Replay of history | `redeliver?eventId=` for any of the last 1000 events, to every subscriber | not built in: the queue forgets consumed messages | retention-based: a new consumer group reads from the beginning | archive and replay of selected events (verify) | not built in for consumed messages | seek to a timestamp when retention is configured (verify) |
| Atomic "state change plus publish" | none: `OrderService.place` stores the order, then calls `publish`; a crash between them loses the event (17 section 8 item 3) | none by itself: the outbox pattern is needed (Week 10) | none by itself; transactions cover Kafka writes, not your database | none by itself | none by itself | none by itself |
| Publisher sees subscriber failure | never: isolated delivery, the HTTP client gets 201 whatever happened | never: the publish only means "accepted by the topic" | never | never | never | never |
| Request response shape | the 201 carries the state AFTER delivery (`SHIPPED` normally) because delivery is synchronous | the 201 can only carry `CONFIRMED`; the customer polls or is pushed the later state | the same as SNS/SQS | the same | the same | the same |
| Typical latency added | none beyond method calls (PREDICTED; unmeasured) | network hop plus polling or long polling | network hop plus batching | network hop | network hop | network hop |

### 3.1 The consequence the lab hides: the response contract changes

In the lab `POST /orders` answers 201 with `status` `SHIPPED` because the request thread runs every subscriber before it returns (contract rule of the brief: the order is read AFTER all synchronous event delivery finished). On any broker the request returns once the order is stored and the event is accepted; the customer sees `CONFIRMED`. Everything in the shared `OrderTownContract` that asserts a final status immediately after the POST would have to become "poll until `SHIPPED` or time out", which is how the eventual consistency of known defect 4 (17 section 8 item 4) would look to a client in production. This is the single biggest semantic difference between the lab and every row above, and it is a design decision for the product owner, not an implementation detail.

### 3.2 What a broker would and would not fix

| Known defect (17 section 8) | Fixed by moving to a managed broker? | What actually fixes it |
|---|---|---|
| item 3 (no outbox, event lost between state change and publish) | NO | an outbox table written in the same transaction as the order, relayed to the broker (Week 10 builds it; see ADR-015 for the data-ownership step that makes a transaction possible) |
| item 18 (redelivery not causally ordered) | PARTLY: per-key ordering (message group id, partition key, session id, ordering key) keeps `OrderConfirmed` before `OrderCancelled` for one order, if every producer uses the order id as the key (ASSUMPTION) | a version or sequence number per order that the consumer checks (billing cannot know an order was cancelled if it has not yet seen the cancellation, so a state check alone is not enough), or a compensating void invoice, plus the per-key ordering above |
| item 23 (`BillingSubscriber` marks processed before it publishes) | NO | mark processed and write the follow-up event to an outbox in one transaction |
| item 17 (one lock serialises every order) | YES for the bus lock: consumers run in parallel on their own threads | but the inventory lock (one lock for all stock) remains; per-product locking or optimistic versions are the next step |
| item 10 (no retry, no breaker) | NO | client policy for the remote call (retry with backoff and jitter on idempotent calls, a circuit breaker), designed after the timeouts are right |

## 4. Module to service mapping

If the shop outgrew one deployable, the modules suggest these services. This is an ASSUMPTION-level sketch, not a recommendation; ADR-016 and [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) give the conditions under which extraction is justified.

| Module (public API) | Candidate service | Data it would own | How others reach it today | How others would reach it as a service | Extraction difficulty (ASSUMPTION) |
|---|---|---|---|---|---|
| `fulfilment` (`FulfilmentPort`, `FulfilmentApi`) | `fulfilment-service` (BUILT as a lab: port 20703) | shipments, shipment sequence | `FulfilmentSubscriber` calls `FulfilmentPort.ship` | the same call through `HttpFulfilmentPort`; or an event to a queue the service consumes | lowest: one outbound port, idempotent per `orderId`, no other module calls it |
| `billing` (`BillingApi`) | `billing-service` | invoices, invoice sequence, processed event ids, cancelled-order set | events only (`OrderConfirmed`, `OrderCancelled` in; `InvoiceIssued` out) | the same events over a broker; `GET /invoices/{orderId}` through the gateway | low: it already talks only through events, which is why it is the second-best first extraction after fulfilment |
| `catalog` (`CatalogApi`) | `catalog-service` | products and prices | a synchronous call from `ordering` | a synchronous call with a cache in `ordering`, or a price snapshot in the order | medium: a synchronous dependency in the hot path of every order (latency and availability now depend on it) |
| `inventory` (`InventoryApi`, one lock) | `inventory-service` | stock levels, reservations | a synchronous call from `ordering` (`reserve`); events in (`OrderShipped`, `OrderCancelled`) | a synchronous reserve call plus events; or move to an asynchronous reservation saga (Week 10) | high: the all-or-nothing, atomic reservation is a synchronous invariant (ADR-009); splitting it adds a distributed transaction question |
| `ordering` (`OrderingApi`, the state machine) | `order-service` | orders, order sequence, order state | the HTTP controller in the same process; events in (`InvoiceIssued`, `OrderShipped`) | the orchestrating service the client talks to | highest: it holds the synchronous edges to catalog and inventory and owns the response contract |
| `shared` kernel | a versioned event schema package or registry | none | compile-time dependency | a schema registry or a published artifact | the kernel is the coupling every service would still share: see ADR-004 |
| `platform` (bus, lab, consistency) | broker, gateway, observability stack | none | composition root | the managed equivalents of section 2 | the platform disappears into infrastructure |

```mermaid
flowchart LR
  subgraph L["Laboratory (SIMULATED, one Mac, 127.0.0.1)"]
    C1["curl, scripts, contract suites"] --> M["modular JVM 20701: five modules + InProcessEventBus"]
    C1 --> B["baseline JVM 20702: tangled call chain"]
    M -- "ordertown.fulfilment.mode=remote: HttpFulfilmentPort, connect 500 ms, read 2000 ms" --> F["fulfilment-service JVM 20703 (own in-memory store)"]
  end
```

```mermaid
flowchart LR
  U["Shoppers"] --> E["Edge: WAF and API gateway (ASSUMPTION)"]
  E --> O["ordering service replicas (stateless)"]
  O -->|"sync: product and price"| CA["catalog service"]
  O -->|"sync: reserve stock"| IN["inventory service"]
  O --> OB["outbox table in the order database (NOT BUILT)"]
  OB --> BR["Broker topic: OrderConfirmed, OrderCancelled, InvoiceIssued, OrderShipped (ASSUMPTION)"]
  BR --> BI["billing service (own database, idempotent consumer)"]
  BR --> FU["fulfilment service (own database, idempotent consumer)"]
  BR --> IN
  BR --> O
  BI --> BR
  FU --> BR
  DLQ["Dead-letter queues and alarms on oldest message age (ASSUMPTION)"] -.-> BR
  OBS["Metrics, logs, traces (managed)"] -.-> O
```

The invariants that the lab keeps in Java stay in Java: the order state machine (`OrderStatus.canMoveTo`), the all-or-nothing reservation, the tax rule, the per-order idempotency. What changes is everything around them: the bus is a broker with its own failure modes, the stores are databases with transactions that finally make an outbox possible, the lab surface is absent, and the architecture rules run in the pipeline so that a review does not have to find a cross-module import by eye.

## 5. A shipment when the service is slow (ASSUMPTION; the lab shows the first half)

```mermaid
sequenceDiagram
  participant C as "Client"
  participant M as "Modular app (OrderService, bus)"
  participant F as "FulfilmentSubscriber"
  participant H as "HttpFulfilmentPort"
  participant S as "fulfilment-service (SLOW mode, lab)"
  C->>M: "POST /api/v1/orders"
  M->>M: "reserve stock, store CONFIRMED, publish OrderConfirmed"
  M->>M: "billing issues the invoice, publishes InvoiceIssued"
  M->>F: "InvoiceIssued"
  F->>H: "ship(orderId, lines)"
  H->>S: "POST /api/v1/shipments (read timeout 2000 ms)"
  S--xH: "no answer within 2000 ms (the service answers after 4000 ms)"
  H-->>F: "FulfilmentUnavailableException"
  F-->>M: "delivery recorded FAILED for fulfilment (not marked processed)"
  M-->>C: "201, status INVOICED"
  Note over S: "the service may still complete the shipment: a redelivery is a replay (200, Idempotent-Replay: true), never a second shipment"
```

In production the part the lab cannot show is the gateway and load balancer in front of the service. Idle and request timeouts of a managed gateway or load balancer must be longer than the client's read timeout or shorter on purpose, never accidentally different, and a gateway retry of a `POST` is safe here only because the service is idempotent per `orderId` (CLOUD_EQUIVALENCE entry "API gateway and load balancer": "retry policy at gateway and client can multiply load"). Because the lab bus holds ONE lock while it drains, a slow remote call also holds every other order's publish for up to the read timeout (PREDICTED by reading `InProcessEventBus.publish`; see [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) section "The bus lock and the remote call" and [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) INC-04); a broker-based design removes that coupling.

## 6. Settings that change behaviour in the cloud

All values are ASSUMPTION or UNVERIFIED; the point is which setting exists and what it does to an order, not its value.

| Setting | Where | Why it matters for Week 07 concepts |
|---|---|---|
| client connect and read timeout of the remote port | the monolith (`ordertown.fulfilment.connect-timeout-ms`, `read-timeout-ms`, accepted range 100..10000 ms) | bounds how long a request thread waits for the service; with the lab bus the wait also holds the bus lock (see section 5). The `StartupChecks` range is a lab choice, not a recommendation |
| queue visibility timeout, lock duration, acknowledgement deadline | the broker subscription | must exceed the consumer's worst-case processing time, else a slow handler produces a duplicate delivery of an event it is still handling; idempotent consumers make that harmless, a consumer that is not idempotent double-invoices |
| maximum delivery count and dead-letter policy | the broker subscription | decides when a poison event stops being retried; the lab has no such limit: a `FAILED` delivery stays `FAILED` until someone calls `redeliver-failed` |
| message ordering key (message group id, partition key, session id, ordering key) | producer and subscription | `orderId` as the key is the managed-service answer to the causality hazard of known defect 18 (ASSUMPTION); the wrong key (for example the customer id) orders unrelated orders and still lets one order's events race |
| retention of the log or the archive | broker | decides how far back a redelivery or a new subscriber can go; the lab keeps 1000 envelopes in memory (`EventLog.MAX_EVENTS`) and loses them on restart |
| gateway or load balancer retries of `POST` | edge or service mesh | safe for `POST /api/v1/shipments` only because the service is idempotent per `orderId` and answers 409 `shipment_conflict` for the same order with different lines; NOT safe for `POST /api/v1/orders` (no idempotency key exists: a retry creates a second order, an omission of the contract recorded for the product owner) |
| connection limit and pool of the service's database | database | once `fulfilment` owns a schema, replicas times pool size must stay below the database limit minus headroom ([../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), heading "Connection budget across replicas, workers and administrative headroom") |
| readiness probe | container orchestrator | should include "is the broker reachable" and "did `StartupChecks` pass"; liveness alone would keep a refused configuration looking healthy |
| network policy and identity | VPC or VNet, workload identity | replaces `server.address=127.0.0.1`, the loopback-only URL rule and the Host/header lab guard; the service-to-service call needs an identity (none exists in the lab) |

## 7. Operations that move to you, and migration implications

| Concern | In the lab | In a cloud deployment of the same design (ASSUMPTION) |
|---|---|---|
| Deploy the monolith | `bash scripts/build.sh modular`, `bash scripts/start.sh --app modular` | an image build, a rolling update behind a load balancer; because state is in memory, a rolling update with two replicas loses orders: a database is a precondition, not an option |
| Extract a module | switch `--fulfilment-mode remote` and start the service by hand | a second pipeline, a second image, a second database, a contract test stage, a rollout plan with the in-process adapter as the rollback ([21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md)) |
| Find a stuck order | `GET /lab/consistency` (`stuckOrders`) and `GET /lab/events` | an alarm on the age of the oldest `INVOICED` order and on the dead-letter queue depth; the lab endpoints are replaced by a read-only admin API behind authentication |
| Recover a failed delivery | `POST /lab/redeliver-failed` | redrive from the dead-letter queue, after fixing the cause, with idempotent consumers |
| Change an event | edit the record in `shared`, recompile everything | add the field in a backward-compatible way, tolerant readers first, then producers (ADR-011), with a schema registry or contract tests to enforce it |
| Prove the boundaries | `mvn test` runs `ModuleBoundaryTest` | the same in CI as a required check; a cross-module import is a red build, not a review comment |

### 7.1 Cost worksheet (structure only; no prices)

No price is given or implied. To estimate a deployment, fill each unit price from the provider's current published price list on the day of the estimate and mark the result ESTIMATE. The quantity drivers below come from stated assumptions, none from a Week 07 measurement.

| Line | Quantity driver | Unit price | Monthly estimate |
|---|---|---|---|
| Compute for the monolith | replicas x hours x size | from price list | quantity x price |
| Compute for an extracted service | replicas x hours x size | from price list | quantity x price |
| Load balancer or gateway | hours + processed volume | from price list | quantity x price |
| Broker | messages (orders x events per order x subscribers) + retention | from price list | quantity x price |
| Databases (one per extracted service plus one for the monolith modules) | instance hours + storage + backup | from price list | quantity x price |
| Telemetry | ingested volume + retention | from price list | quantity x price |
| Data transfer between zones and out | GB | from price list | quantity x price |

Message arithmetic (PREDICTED from the code, exact for the lab): one successful order produces 3 events (`OrderConfirmed`, `InvoiceIssued`, `OrderShipped`) and the bus performs 4 deliveries per event (one per subscriber), 12 delivery records in total; a cancelled order produces 2 events (`OrderConfirmed`, `OrderCancelled`). With a broker and four subscriptions, 3 published messages become 12 consumed messages per order, before any retry; at 1 million orders a month that is 3 million published and 12 million consumed messages (ILLUSTRATIVE arithmetic).

### 7.2 Verification on the Mac (nothing here is a cloud action)

The only checks this document asks for are local and about the lab itself; run them from `week-07` after the apps are built, and record results in [17-VERIFICATION.md](17-VERIFICATION.md) rather than here.

```bash
# working directory: week-07 (verify on the Mac)
bash scripts/run-scenario.sh S07-09    # in-process and remote fulfilment give the same order, invoice and shipment
bash scripts/run-scenario.sh S07-10    # remote FAIL and SLOW leave the order INVOICED within a bound; redelivery ships it once
bash scripts/run-scenario.sh S07-11    # contract evolution: the tolerant reader ignores estimatedDeliveryDays
```

Blank result table for the cloud-relevant scenarios:

| Scenario | Date | Exit code | Assertions passed / total | Notes |
|---|---|---|---|---|
| S07-09 | | | / 30 | |
| S07-10 | | | / 37 | |
| S07-11 | | | / 17 | |

## 8. Honest summary

- The seam that makes a cloud move possible is already in the code: `FulfilmentPort` hides a local and a remote adapter, and the event types in `shared` are a published language that a broker can carry unchanged (ADR-004, ADR-010).
- The things a cloud move forces that the lab never needed: durable state and a transaction for the outbox (ADR-015), a response contract that tolerates `CONFIRMED` as the first answer, per-order ordering, retries designed after timeouts, identities between services, and operations (alarms on stuck orders and dead-letter depth).
- No claim is made that a managed broker or a service split is faster, cheaper or simpler. The PREDICTED direction is that each adds a network hop and a failure mode; the benefit is independent release, scaling and failure isolation, which matters only if a team or a load profile needs it (ADR-016).


