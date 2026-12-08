# 14 - Cloud mapping (Week 05, PayPlay)

Status: GENERATED / NOT EXECUTED. This document maps the concepts of Week 05 (PayPlay: a payment gateway with provider adapters, a payment state machine, idempotent duplicate handling, unknown outcomes with reconciliation, signed webhooks and a bounded synchronous wait over an asynchronous provider) onto managed cloud services. No cloud account was used and nothing here was deployed, priced or measured. Every statement about a cloud product is an ESTIMATE based on general knowledge at generation time and is UNVERIFIED unless it is tied to [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md), which covers only AWS and Azure; all Google Cloud content here has no support from that file and is UNVERIFIED. Product names, defaults, limits and feature sets change: confirm each against current provider documentation before relying on it. Labels used: ESTIMATE (a reasoned expectation), UNVERIFIED (not checked against documentation), ILLUSTRATIVE (an example with invented numbers), NOT REPRODUCED LOCALLY (a cloud property the laboratory cannot show). Known defects are cited as "17 section 8 item N". Everything in PayPlay is fictional: the providers (CardCo, UpiNet, Walletly, ZenPay), the cards, the UPI addresses, the wallets and the orders are simulated inside one JVM; no real payment network, card data or credential exists anywhere in the project.

Related: [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [08-RUNBOOK.md](08-RUNBOOK.md), [09-SCENARIOS.md](09-SCENARIOS.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [13-QUESTIONS.md](13-QUESTIONS.md), [17-VERIFICATION.md](17-VERIFICATION.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [adr/ADR-001-java-21-boot-4-mvc-single-module-in-memory.md](adr/ADR-001-java-21-boot-4-mvc-single-module-in-memory.md), [adr/ADR-006-decorators-for-timeout-and-metrics.md](adr/ADR-006-decorators-for-timeout-and-metrics.md), [adr/ADR-008-observer-event-bus-with-failure-isolation.md](adr/ADR-008-observer-event-bus-with-failure-isolation.md), [adr/ADR-011-idempotency-key-and-order-level-duplicate-guard.md](adr/ADR-011-idempotency-key-and-order-level-duplicate-guard.md), [adr/ADR-012-unknown-state-and-reconciliation.md](adr/ADR-012-unknown-state-and-reconciliation.md), [adr/ADR-014-signed-webhooks-and-bounded-wait-over-async-confirmation.md](adr/ADR-014-signed-webhooks-and-bounded-wait-over-async-confirmation.md), [adr/ADR-016-loopback-secrets-and-lab-endpoints.md](adr/ADR-016-loopback-secrets-and-lab-endpoints.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md).

## 1. What the laboratory is, and what it is not

PayPlay runs as one Java 21 process on one Mac, bound to 127.0.0.1:20501. The "providers" are Java classes in the same JVM (`provider.vendor`): a call to CardCo is a method call, a "timeout" is a `Thread.sleep` that the timeout guard cancels with an interrupt, and an asynchronous UPI confirmation is a task on one scheduler thread that calls the gateway's own webhook entry point through `InProcessWebhookEmitter`. There is no database (state lives in memory and a restart forgets payments, idempotency keys and webhook event ids: 17 section 8 item 1), no network between the gateway and a provider, no TLS, no provider authentication, no clock skew and no second instance (17 section 8 item 2).

That removes exactly the properties that make payment systems hard in production: a real provider that answers in 40 ms or 40 s, a connection that is reset after the charge was accepted, a callback that arrives twice, late or never, two gateway instances that both receive the same client retry, a database commit that fails after the provider was charged, and an auditor who asks where the card number went. The lab teaches the mechanism (one idempotency key claimed atomically, an explicit UNKNOWN state, failover only when nothing was processed, authenticated and deduplicated callbacks); the cloud adds the topology. Section 5 of [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md) (heading "What a single laptop can never validate") lists what no laptop lab can validate, and the last row of its shared-responsibility table says the point of this week: managed services move operations, not correctness. A managed database does not make a payment idempotent; the unique key and the claim-then-complete protocol do.

## 2. Element-by-element mapping

AWS and Azure columns follow the entries of [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md) where they exist (4.1 queues, 4.2 pub/sub, 4.4 relational database, 4.5 document databases, 4.6 cache, 4.9 API gateway and load balancer, 4.13 secrets, 4.14 observability, 4.17 workflow) and are otherwise ESTIMATE; the GCP column is UNVERIFIED throughout.

| PayPlay element | AWS (ESTIMATE) | Azure (ESTIMATE) | GCP (UNVERIFIED) | What carries over | What does not (NOT REPRODUCED LOCALLY) |
|---|---|---|---|---|---|
| `api` layer: filters (request id, stats, body limit 4096 bytes), strict JSON, uniform error body | API Gateway or an Application Load Balancer with a WAF in front | API Management or Application Gateway with WAF | API Gateway or Cloud Load Balancing with Cloud Armor | size and media-type limits answered before any token check, one error body | managed throttling, bot rules, TLS termination, per-client quotas |
| Idempotency key header and `IdempotencyRegistry` (claim, complete, abandon; scope `pay` or `refund`) | a conditional write in DynamoDB (put if absent) or a unique key in RDS or Aurora | a unique key in Azure SQL or PostgreSQL, or a Cosmos DB create with a unique key policy | a unique key in Cloud SQL or a Firestore create (fails when the document exists) or Spanner | the claim must be atomic and shared by every instance; replay returns the first result; a different fingerprint is 422 | the in-process `CompletableFuture` that makes duplicates wait is replaced by polling, a lock row or a stream; expiry (TTL) and key retention policy (17 section 8 item 7) |
| Per-order guard (`orderLock`, 409 `order_already_paid` or `payment_in_progress`) | a unique partial index or a conditional update on the order row in RDS or Aurora; DynamoDB conditional expression | the same in Azure SQL or PostgreSQL | the same in Cloud SQL or Spanner | the invariant "one live payment per order" enforced by the store, not by a JVM monitor | the synchronized block only works inside one JVM: with two instances it protects nothing |
| `PaymentStore` (payments, events, refunds) | Aurora or RDS PostgreSQL (relational, transactional) | Azure Database for PostgreSQL | Cloud SQL or AlloyDB | one row per payment, one row per `PaymentEvent`, optimistic versioning | durability, backup, restore tests, migrations, failover time |
| State machine (`PaymentState`, 19 accepted cells of 80) | a `status` column plus a conditional update `WHERE status = :from` | the same | the same | the table of brief section 3.2 stays the contract; the store enforces compare-and-set | the in-memory `synchronized` apply of `Payment` |
| Provider adapters (`CardCoAdapter` and the others) calling a vendor | a service in a private subnet calling the real acquirer or PSP through a NAT gateway or PrivateLink | the same through a firewall or private endpoint | the same | the port interfaces (`ChargePort`, `RefundPort`, `StatusPort`) stay unchanged; only `callVendor` changes | real latency, TLS and mTLS to the provider, provider IP allow-lists, provider rate limits and their own sandbox behaviour |
| `TimeoutGuardProvider` (800 ms) and `MeteredProvider` | a client timeout plus a resilience library or a service mesh (Envoy based) for retries and breakers | the same or a Dapr or mesh resilience policy | Cloud Service Mesh or the client library | a bound on every provider call and an UNKNOWN answer when the bound fires | mesh retries that silently re-send a charge (section 5) |
| `PaymentEventBus` (synchronous, in-process) and the listeners | SNS or EventBridge for fan-out, SQS for work queues | Service Bus topics, Event Grid | Pub/Sub | the event types (`payment.created`, `payment.state_changed`, `payment.failover`, `refund.completed`, `webhook.*`, `reconcile.resolved`) become message types | durable delivery, ordering scope, dead-letter queues, replay; the listener contract changes from "isolated exception" to "at-least-once and idempotent" |
| `ReceiptListener` (one receipt per payment) | a consumer that writes the receipt with a unique key on the payment id | the same | the same | exactly-once effect through idempotency, not through the transport | the in-memory `issued` counter |
| Webhook endpoint `POST /webhooks/{provider}` and `WebhookSigner` (HMAC-SHA256) | API Gateway or ALB routing to the service; the secret in Secrets Manager (with a KMS key) | API Management or Application Gateway; the secret in Key Vault | Secret Manager | constant-time signature check, event-id deduplication, 2xx for authentic but inapplicable events | per-provider secrets, rotation windows, timestamp and replay window (17 section 8 item 3), source IP allow-lists |
| Event-id set (`seenEventIds`) | a table with a unique key and a TTL | the same | the same | a deduplication store that survives restarts | the unbounded in-memory set |
| `waitMs` (0..5000 ms bounded synchronous wait) | the gateway's integration timeout and the client timeout must be longer than `waitMs` plus the provider budget | the same | the same | the wait is bounded and the answer is 202 when time runs out | a held request thread now also holds a gateway connection and a pool slot (section 5) |
| `POST /api/v1/admin/reconcile` with `X-Admin-Token` | a scheduled job (EventBridge Scheduler or a cron-style rule invoking a worker) with IAM, no shared token | a timer-triggered function or a Container Apps job with managed identity | Cloud Scheduler calling a private endpoint with a service account | the reconcile algorithm (ask the provider with the same merchant reference) | the schedule, backoff, alerting and per-operator identity (17 section 8 items 4 and 10) |
| Lab endpoints `/lab/**` and `Cli` tools | not deployed; replaced by metrics, logs and traces (CloudWatch, X-Ray, OpenTelemetry) | Azure Monitor, Application Insights | Cloud Monitoring, Cloud Trace | counters: `bus.listenerFailures`, `receipts.issued`, `webhooks.applied`, `webhooks.rejected`, per-provider outcome counts | the lab surface must not exist in production (ADR-016) |
| Webhook secret and admin token (generated per start into `.run/`, passed through environment variables) | Secrets Manager with rotation, injected at task start | Key Vault with managed identity | Secret Manager with workload identity | a secret injected at run time, never on a command line, never in a log | rotation, audit, access policy, environment visibility through `ps eww` (17 section 8 item 14) |
| Loopback binding (`server.address=127.0.0.1`) | private subnets, security groups, no public address except the gateway | virtual network, network security groups | VPC, firewall rules | "not reachable from outside" | the boundary is now network policy and identity, not a bind address (17 section 8 item 12) |
| Legacy engine kept lab-only (`payplay.engine=legacy`) | not deployed; a strangler route or a feature flag during migration only | the same | the same | the facade (`PaymentFacade`) is the seam for a routed migration | traffic splitting, shadow comparison, gradual percentage rollouts |
| Scripts `start.sh`, `run-scenario.sh` | pipelines, deployments, smoke tests | the same | the same | scenarios become smoke and contract tests against a staging endpoint | environments, approvals, change records |

Nothing in the table claims that a product "supports" a feature in a specific configuration. The cell text is the reading list for a design review, not a verified compatibility statement.

## 3. Reference architectures

### 3.1 The laboratory (local, SIMULATED)

```mermaid
flowchart LR
  T["curl, scripts and lab Cli (127.0.0.1)"] --> A["PayPlay JVM 20501: api layer, PaymentService"]
  A --> R["Provider registry: Metered(TimeoutGuard(adapter)) per provider"]
  R --> V["In-process vendor simulators (SIMULATED, no network)"]
  V -->|"scheduler thread, in-process callback"| W["WebhookEmitter signs and calls the facade"]
  W --> A
  A --> B["In-memory event bus and listeners (SIMULATED)"]
```

### 3.2 A production-shaped deployment (ESTIMATE, UNVERIFIED, NOT BUILT)

```mermaid
flowchart LR
  U["Shop front end and merchant back office"] --> E["Edge: WAF and gateway (ESTIMATE)"]
  E --> G["Payment service instances (several, stateless)"]
  G --> D["Relational store: payments, events, refunds, idempotency keys (unique constraints)"]
  G --> O["Outbox table in the same transaction"]
  O --> Q["Message broker: topics for payment events"]
  Q --> C1["Receipt and notification consumers (idempotent)"]
  Q --> C2["Ledger and analytics consumers (idempotent)"]
  G -->|"timeout, no blind retry, private connectivity"| P["Real provider APIs (acquirer, UPI operator, wallet)"]
  P -->|"signed callbacks"| H["Webhook endpoint behind the gateway"]
  H --> G
  S["Scheduler"] --> J["Reconciliation worker: PENDING and UNKNOWN older than a threshold"]
  J --> G
  K["Secret store and key management"] -.-> G
  K -.-> H
  M["Metrics, logs, traces and alerts (managed)"] -.-> G
  M -.-> J
```

The invariants that PayPlay keeps in Java monitors become database constraints (one idempotency key per scope, one live payment per order, compare-and-set on status). The synchronous event bus becomes an outbox plus a broker. The admin endpoint becomes a scheduled worker that no human needs to call. The webhook endpoint stays a thin authenticated, deduplicating adapter. None of those is built in Week 05; [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) orders the steps.

### 3.3 Provider callbacks across a network boundary (ESTIMATE)

```mermaid
sequenceDiagram
  participant P as "Provider (real, outside)"
  participant G as "Gateway and WAF"
  participant S as "Payment service"
  participant D as "Relational store"
  P->>G: "POST /webhooks/upinet, X-Provider-Signature"
  G->>S: "forward raw body unchanged"
  S->>S: "verify HMAC over the raw bytes, then parse strictly"
  S->>D: "insert event id (unique key); on conflict answer duplicate"
  S->>D: "compare-and-set payment status"
  S-->>P: "200 applied, duplicate or ignored (never 5xx for an authentic but inapplicable event)"
```

A proxy that re-serialises the body breaks the signature, because the HMAC is computed over the exact received bytes (`PaymentFacade.webhook(provider, signature, rawBody)`). Configure the edge to pass the body through untouched.

## 4. Settings that change behaviour in the cloud

All defaults are ESTIMATE or UNVERIFIED; the point is which setting exists and what it does to a payment, not its value.

| Setting | Where | Why it matters for Week 05 concepts |
|---|---|---|
| gateway or load balancer integration timeout | gateway | the ceiling for any request the gateway fronts; it must exceed `waitMs` (up to 5000 ms) plus the provider budget (800 ms by default), otherwise the client sees a gateway timeout for a payment that is still being decided: an unknown outcome created by the platform, not by the provider |
| client library timeout and retry policy | the shop front end, a mobile app, a merchant integration | a client that retries on timeout re-sends the same request; this is only safe because of the `Idempotency-Key` header. A client that generates a new key per retry defeats the protocol and relies on the per-order guard alone |
| automatic retries in a mesh, gateway or SDK | proxy or client | a retry layer that re-sends `POST /api/v1/payments` without the same key is the cloud version of the legacy engine's double charge (section 5, [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) INC-01) |
| request size limit of the gateway | gateway | PayPlay answers 413 above 4096 bytes and 411 without Content-Length; whichever limit is smaller wins and gives a different error body (17 section 8 item 15 is the same kind of mismatch) |
| WAF rules on bodies | gateway | a rule that blocks a request body that looks like a card number is useful; a rule that logs full request bodies would copy instruments into a log store, which PayPlay avoids (an invalid instrument is never echoed: scenario S05-12) |
| idle timeout and keep-alive towards the providers | service to provider | a reused connection that the provider closed fails on its next use; the failure must map to NOT_PROCESSED only when the request certainly never left, otherwise UNKNOWN |
| provider connect and read timeouts | `callVendor` in a real adapter | the lab guard has one number (800 ms); a real adapter has a connect timeout (nothing sent: NOT_PROCESSED) and a read timeout (sent, no answer: UNKNOWN), and the difference is the heart of ADR-013 |
| webhook endpoint exposure | gateway | the endpoint must be reachable from the provider and from nobody else that is unauthenticated; the signature is the control, the network allow-list is the second layer |
| secret rotation window | secret store | during a rotation both the old and the new secret must verify, otherwise valid callbacks are rejected 401 `webhook_signature_invalid` (INC-06) |
| message broker visibility timeout, max receives, dead-letter queue | broker | decide how often a listener sees one event and what happens to a poison event; the in-process bus never redelivers and never dead-letters |
| database isolation and constraint behaviour | store | a unique violation must be caught and turned into the duplicate answer (200 replay) instead of a 500 |
| scheduler cadence and overlap policy | scheduler | a reconciliation run must not overlap itself; a run that takes longer than its period needs a lock or a skip rule |
| autoscaling signal | orchestrator | payment instances spend most of their time waiting (provider calls, `waitMs`), so CPU is a poor signal; in-flight requests are better (ESTIMATE; see [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md)) |
| graceful shutdown and connection draining | orchestrator | a payment in flight at shutdown must finish or become UNKNOWN; a killed instance leaves PENDING payments that only a callback or a reconciliation run will resolve |
| log and trace sampling | observability | sampling must never drop the audit events of a payment; use `X-Request-Id` and the payment id as correlation keys |

## 5. Timeouts and retries that must nest

The layers, outermost first, with ILLUSTRATIVE numbers (not defaults of any product; the two PayPlay values are read from `application.properties`):

| Layer | Value | Rule |
|---|---|---|
| shop client library timeout | ILLUSTRATIVE 10000 ms | longer than everything below, so the 201 or 202 arrives before the client gives up |
| gateway or load balancer timeout | ILLUSTRATIVE 8000 ms | longer than `waitMs` plus provider budget plus a reserve |
| `waitMs` of the request | 0 to 5000 ms (PayPlay validates the range) | chosen by the caller; 0 returns 202 PENDING at once for an asynchronous provider |
| provider call budget (`payplay.provider.timeout-ms`) | 800 ms default, 1 to 10000 | the guard returns UNKNOWN when it fires; it applies to each of charge, refund and status query separately |
| idempotency wait (`payplay.idempotency.wait-ms`) | 3000 ms default, 100 to 30000 | how long a duplicate waits for the original; the original completes the claim BEFORE it waits for confirmation, so the duplicate waits only for the charge call, not for `waitMs` |

Worked example (ILLUSTRATIVE arithmetic from the constants): a UPI payment with `waitMs=3000` and `slow001@payplay` (confirmation after 1500 ms) takes about 1500 ms plus overhead and answers 201 SUCCEEDED; the same payment with `waitMs=300` answers 202 PENDING after about 300 ms and becomes SUCCEEDED about 1200 ms later through the webhook (scenario S05-07). The worst case for a card payment is the provider budget: 800 ms, then 202 UNKNOWN. With a gateway timeout below that, the shop sees an error while the gateway still records the payment; the shop then retries with the SAME key, receives 200 with `Idempotent-Replay: true` and the current state, and no second charge happens (scenario S05-03 proves the replay, [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) CMP-05 discusses the layers).

Retries, the rule of this week: a retry of a charge is safe only when (a) the same idempotency key is used and the gateway's claim is shared by every instance, or (b) the provider deduplicates by merchant reference and the gateway reuses the merchant reference (PayPlay uses the payment id; Walletly does NOT deduplicate, which is why the gateway's own key matters). With three layers that each retry three times, one failing call becomes 27 attempts (ILLUSTRATIVE); a payment gateway that adds a retry layer must put it inside the idempotency protocol, never beside it. PayPlay deliberately has no retry and no circuit breaker (ADR-013 explains why a blind retry of a charge is dangerous; Week 12 of the roadmap in [../../00-foundation/ROADMAP.md](../../00-foundation/ROADMAP.md) covers retries and breakers).

## 6. How failures differ locally and in the cloud

| Failure | Laboratory | Cloud (ESTIMATE) |
|---|---|---|
| provider slow | `bash scripts/start.sh --timeout-ms` and `POST /lab/vendors/{name}/mode?mode=SLOW&delayMs=N` give a clean constant delay | variable latency, long tails, regional brown-outs, provider-side queues |
| provider down | `VendorMode DOWN`: every call throws the vendor's own connection exception, at once: NOT_PROCESSED `provider_down`, status query UNKNOWN `provider_down` | connection timeouts that take seconds, resets after sending, TLS failures, DNS failures; many of these are UNKNOWN, not NOT_PROCESSED, and that distinction decides whether failover is safe |
| provider charged but answered late | `tok_card_late_001`: records at once, answers after 1500 ms; the 800 ms guard returns UNKNOWN | any ambiguity between "sent" and "answered"; only the provider's ledger knows |
| callback lost | `never001@payplay`: success recorded, never emitted; `queryStatus` answers APPROVED | firewall changes, provider outages, a provider that gives up after its retry schedule |
| callback duplicated | the same event id posted twice: `duplicate` | providers retry on any non-2xx and sometimes on 2xx; at-least-once is the norm |
| callback forged or mis-signed | wrong signature: 401 `webhook_signature_invalid`, nothing changes | secret rotation mismatch, a proxy that alters the body, a clock-based scheme (not built here) |
| two gateway instances | impossible: one process | the same client retry lands on instance B while instance A is mid-charge: the idempotency claim must be shared (section 8, step 7) |
| restart | forgets payments, keys, event ids; the fixture is re-created | the store survives; in-flight work at the moment of the crash does not: UNKNOWN is a real state |
| clock | one clock (`Clock.systemUTC()`) | skew between hosts; use server-side timestamps for the audit trail and never trust the client's |
| security boundary | loopback and file mode 600 for `.run/webhook-secret` and `.run/admin-token` | identity, network policy, secret manager, audit trail, PCI scope decisions (UNVERIFIED, take advice from a compliance specialist) |
| load | one process, a handful of threads | autoscaling lag, quotas of the provider, 429 from managed layers |

## 7. Cost worksheet (structure only, no figures)

ILLUSTRATIVE structure. Do not fill with invented prices; use the provider calculators and your measured data.

| Line | Driver | Quantity to obtain | Source of the quantity |
|---|---|---|---|
| compute | instance hours, vCPU and memory | peak in-flight payment requests (Little's law with the provider latency and `waitMs`) | [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), then measured on the target |
| gateway or load balancer | requests, capacity units, data processed | payments per month plus webhook deliveries plus status polls | traffic estimate |
| relational store | storage, provisioned capacity or serverless units, backups | payments, events per payment (3 for a card payment, more with refunds and webhooks), idempotency keys retained | [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) section on data volume |
| message broker | messages, retention | events per payment times consumers | design |
| scheduler and worker | runs per day, duration | reconciliation cadence and the number of open payments | design |
| secrets and keys | secret count, API calls, key operations | webhook secrets per provider, admin identities | design |
| observability | log, metric and trace volume, retention | lines per payment, audit retention | [08-RUNBOOK.md](08-RUNBOOK.md) |
| provider fees | the fee policy of each provider (CardCo 200 basis points, Walletly 100 basis points, ZenPay a flat 1000 minor units, UpiNet flat 0 in the lab) | payments per provider per month | routing mode and `LOWEST_FEE` behaviour; the lab values are fictional |
| availability | second zone or region | RPO and RTO of payment data | requirements |

The fee row is the one place where the application's own strategy changes the bill: `LOWEST_FEE` routing picks the provider with the lowest `feeFor(amount)` (CARD at 99900: cardco 1998, zenpay 1000), and a failover moves a payment to a provider with a different fee while the `fee` shown in `PaymentView` stays that of the first candidate (a documented simplification in `PaymentService.validate`). A finance reconciliation in production must use the provider's settlement report, not the gateway's view.

## 8. Migration checklist (laboratory to cloud)

1. Replace the in-memory `PaymentStore` by a relational store with constraints: unique `payment id`, unique `(scope, idempotency key)`, a partial unique rule or conditional update for "one live payment per order", compare-and-set on `status` (17 section 8 item 1; [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md)).
2. Put an outbox table next to the payment table and publish events through a broker; keep every consumer idempotent (the receipt listener's "one receipt per payment" rule becomes a unique key).
3. Move the webhook secret and the admin credentials to a secret store; use one secret per provider, add a rotation window with two valid secrets, add a timestamp and a replay window (17 section 8 items 3 and 10); never put a secret on a command line or in a log.
4. Replace the admin endpoint by a scheduled reconciliation worker with backoff and an alert on payments that stay UNKNOWN longer than a threshold (17 section 8 item 4).
5. Remove the lab endpoints and the legacy engine from the deployable; export the counters as metrics (outcome counts per provider, `listenerFailures`, webhook results, payments by status) and trace the payment id.
6. Replace the vendor simulators by real adapters: keep the three ports, implement `callVendor` and `translate` per provider, and write down for each provider which failures map to NOT_PROCESSED (certainly nothing happened) and which to UNKNOWN.
7. Make idempotency multi-instance safe (shared store, TTL, bounded retention) before running a second instance (17 section 8 item 7).
8. Align the timeouts of client, gateway, `waitMs`, provider budget and idempotency wait (section 5); decide who may retry and under which key.
9. Add contract tests against each provider's sandbox in the pipeline; run the PayPlay scenarios as smoke tests against staging.
10. Repeat the security review ([12-SECURITY.md](12-SECURITY.md)) against the real deployment, including the compliance scope for card data (UNVERIFIED here).

## 9. Scenario-to-cloud map

| Scenario | Cloud counterpart (ESTIMATE) | What changes |
|---|---|---|
| S05-01 add a provider without changing the orchestration | a new adapter and blueprint deployed behind a configuration flag | provider onboarding includes contracts, credentials and certification with the provider |
| S05-02 Strategy: methods, routing, fees | routing rules from configuration or a rules store | rules need an owner and an audit trail |
| S05-03 duplicate payment produces one charge | a shared idempotency store under concurrent instances | the claim must be a database operation, not a JVM map |
| S05-04 failover only when nothing was charged | failover between real providers | classification of real errors into NOT_PROCESSED or UNKNOWN |
| S05-05 timeout: explicit UNKNOWN and reconciliation | a scheduled reconciliation worker against provider APIs | rate limits, backoff, alerting |
| S05-06 coupled baseline versus refactor | a strangler migration behind the facade | traffic splitting and shadow comparison |
| S05-07 synchronous versus asynchronous confirmation | `waitMs` behind a gateway with its own timeout | the gateway timeout must exceed `waitMs` plus the provider budget |
| S05-08 invalid refunds | the same rules against a durable refund table | the per-payment refund lock becomes a row lock or a conditional update |
| S05-09 state machine and webhook safety | callbacks through a WAF and a gateway | body pass-through, per-provider secrets, IP allow-lists |
| S05-10 observer isolation | broker consumers with retries and dead-letter queues | at-least-once delivery replaces isolated exceptions |
| S05-11 every pattern has code and a test | an architecture test in CI | the same, plus dependency scanning |
| S05-12 input hardening and secrets | WAF, managed secrets, log scrubbing | identity and network controls replace file modes |

## 10. Signals to watch in the cloud

| Signal | Why | Lab counterpart |
|---|---|---|
| payments by status, especially PENDING and UNKNOWN with age | stuck payments are lost revenue and blocked orders | `payments.byStatus` in `GET /lab/stats` |
| provider outcome counts per provider (approved, declined, pending, notProcessed, unknown) | provider health and failover rate | `providers` block of `GET /lab/stats` (`ProviderMetrics`) |
| failover count (`payment.failover` events) | a rising rate means a provider is down or flapping | `bus.byType.payment.failover` |
| UNKNOWN rate and time to resolution | ambiguity and reconciliation lag | `payments.byStatus.UNKNOWN`, `reconcile.resolved` events |
| webhook results: applied, duplicate, ignored, rejected | callback health, forged or mis-signed traffic | `webhooks.applied`, `webhooks.rejected` |
| idempotency replays and `idempotency_key_reused` count | client behaviour and key bugs | `idempotency.replays`, `idempotency.entries` |
| listener failures and listener latency | slow or failing consumers | `bus.listenerFailures` (latency has no lab counter: 17 section 8 item 11) |
| in-flight requests and request duration by outcome | thread occupancy | `requests.inFlight`, `requests.maxInFlight` |
| ledger mismatches from reconciliation | money moved on one side only | `ledgerMismatches` in the reconcile report (false positives under a degraded vendor: 17 section 8 item 16) |
| settlement report versus gateway ledger | finance truth | none in the lab |

## 11. Interview framing

A short answer that stays honest: "I built the mechanism locally: providers behind three small ports, a state machine with an explicit UNKNOWN state, an idempotency claim that makes ten concurrent identical requests produce one charge and nine replays, failover only when the provider certainly did nothing, signed and deduplicated callbacks, and a bounded wait that turns an asynchronous confirmation into a synchronous answer, all in one process with the numbers left to be measured. In the cloud the same invariants move into the database and the broker: unique keys instead of a concurrent map, an outbox instead of an in-process bus, a scheduled worker instead of an admin endpoint. The new risks are in the gaps between layers: gateway timeouts shorter than the payment, retry layers that re-send a charge, two instances racing on one key, secrets that rotate, callbacks that arrive twice. I would verify each against the provider documentation before relying on it, because the lab cannot show them." Follow with the cost of each choice and what you would measure first.

Do not say: "the cloud makes payments idempotent", "a retry library makes the charge safe", "exactly-once delivery", "the provider always tells us if it failed", or any product limit from memory without checking.

## 12. What is deliberately not claimed

- No price, no latency, no throughput and no limit of any cloud product or payment provider.
- No statement that a product supports a given timeout, a given body pass-through or a given retry mode, beyond "check this".
- No claim that the lab reproduces cloud behaviour: it demonstrates the mechanism only.
- No claim about card-data compliance scope, certification or legal status: PayPlay uses fake tokens such as `tok_card_ok_001`, which are test constants, not credentials and not card numbers.
- No claim that anything in this document was executed, passed or measured.
