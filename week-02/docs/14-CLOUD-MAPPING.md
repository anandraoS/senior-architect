# 14 - Cloud Mapping (Week 02, PhoneRush)

Status: GENERATED / NOT EXECUTED. This is an architecture-reasoning document. NO CLOUD DEPLOYMENT IS REQUIRED: no cloud account, credential or paid service is used anywhere in Week 02, and nothing here was deployed, priced or measured. Every cloud product name is "as understood at generation time"; confirm names, limits, defaults and features against the provider's current documentation before relying on them (marked VERIFY below).

Honesty labels used here: PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION, UNVERIFIED, VERIFY ON THE MAC, VERIFY IN PROVIDER DOCS, NOT REPRODUCED LOCALLY. The cost section gives structure only and contains no prices.

Reading order: this file extends [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md) (entries 4.4 relational database, 4.9 API gateway and load balancer, 4.11 container orchestration, 4.13 secrets, 4.14 observability) and must agree with it. Capacity arithmetic is in [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) and [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) (section 4, connection budget). Migration steps are in [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md). Scenarios are in [09-SCENARIOS.md](09-SCENARIOS.md).

## 1. What is being mapped

PhoneRush is one Spring Boot JVM (Java 21, Spring Boot 4.0.0 pinned and UNVERIFIED, Spring MVC) that talks to one PostgreSQL 16 container through `JdbcClient` and a HikariCP pool (10 connections, 1000 ms connection timeout). It reserves stock for a fictional flash sale (`PHONE-001`, stock 3, ten shoppers) with one atomic conditional UPDATE, an idempotency key backed by a unique constraint, guarded expiry updates, and two bounded admission lanes (`checkout`, `read`). Everything is bound to 127.0.0.1: app 20201, PostgreSQL 20202, flawed baseline instance 20203, Compose project `phonerush-w02`, container `phonerush-w02-db`.

Unlike BookNest (Week 01), the state already lives outside the JVM, so this application is much closer to a cloud-shaped service. What the mapping teaches is where the bottleneck sits when you leave the laptop (the database and its connection budget, not the application threads), what the managed services change about it, and what they do not: managed services move operations, not correctness (CLOUD_EQUIVALENCE section 6). Idempotency, the atomic stock update, expiry guards and bounded admission remain your code.

## 2. Element-by-element mapping

Columns follow the ten-field convention of CLOUD_EQUIVALENCE (production service, local substitute, equivalent semantics, differences, migration implications, operations). AWS and Azure entries are plausible choices, not recommendations, and none is required.

| # | PhoneRush element (file) | Local form | AWS (plausible) | Azure (plausible) | Semantics that carry over | Differences and NOT REPRODUCED LOCALLY | Migration implication | Who operates it in the cloud |
|---|---|---|---|---|---|---|---|---|
| 1 | Relational store (`db/schema.sql`, `compose.yaml`) | PostgreSQL 16 container, volume `phonerush-w02-pgdata`, `max_connections=100`, 512 MB memory limit | RDS for PostgreSQL or Aurora PostgreSQL | Azure Database for PostgreSQL flexible server | SQL, ACID, MVCC, row locks, constraints, partial indexes, `UPDATE ... RETURNING`, SQLSTATE codes, READ COMMITTED behaviour | Automated backups and point-in-time recovery, Multi-AZ failover, storage scaling, parameter groups, patch windows, Aurora's distributed storage (behaviour and limits can differ from plain PostgreSQL: VERIFY IN PROVIDER DOCS) | Same driver and SQL; connection limits depend on instance class; failover resets connections; extensions you rely on (`pg_stat_statements`) must be enabled through parameter groups | Provider: hardware, engine patching, backups, failover. You: schema, indexes, vacuum health, connection budget, restore drills |
| 2 | Connection pool (`spring.datasource.hikari.*`) | HikariCP in each JVM, fixed size 10 (`maximum-pool-size` = `minimum-idle`), `connection-timeout=1000` | RDS Proxy (managed pooler) or PgBouncer on ECS or EC2; HikariCP stays in the app | PgBouncer on a VM or container (Azure also offers a built-in PgBouncer option on the flexible server, VERIFY IN PROVIDER DOCS) | Bounded concurrent use of a scarce resource; wait-then-fail on exhaustion | A proxy multiplexes many client connections onto few server connections (transaction pooling); session state (`SET`, advisory locks, some prepared-statement uses) behaves differently. RDS Proxy "pinning" is a different phenomenon from Java virtual-thread pinning: the names collide, the mechanisms do not | App pool becomes small and per replica; total server connections capped at the proxy; lock contention and hold time are unchanged by the proxy | You operate the pooler configuration (limits, timeouts); provider operates RDS Proxy's infrastructure |
| 3 | Front door (none locally; direct `127.0.0.1:20201`) | Loopback only, no TLS | Application Load Balancer or API Gateway, ACM certificates | Application Gateway, Front Door or API Management | Routing, health checks, timeouts, header pass-through (`Idempotency-Key`, `X-Request-Id`, `X-Deadline-Ms`) | TLS termination, WAF, DDoS absorption, per-client rate limiting (the right place for 429), connection draining, managed autoscaling of the gateway NOT REPRODUCED LOCALLY | Timeouts must nest (section 5); retries at gateway AND client multiply load; the gateway must not retry a non-idempotent call | Provider: gateway infrastructure. You: routes, limits, timeouts, WAF rules |
| 4 | Observability (`/actuator/health`, `/actuator/metrics`, `/admin/stats`, `db.sh activity`) | Two actuator endpoints, token-protected admin stats, `pg_stat_activity`, `pg_locks`, `pg_stat_statements` | CloudWatch metrics, logs and alarms; RDS Performance Insights and enhanced monitoring (names VERIFY IN PROVIDER DOCS); X-Ray or OpenTelemetry | Azure Monitor, Application Insights, Query Performance Insight | Pool, lane and error-rate gauges; slow-statement evidence; per-request correlation by `X-Request-Id` | Managed retention, alarm routing, anomaly detection, cost-per-metric cardinality limits | Keep instrumentation vendor-neutral (Micrometer metrics, OpenTelemetry); metric names UNVERIFIED (C-05); dashboards and alarms are new work | You: dashboards, alarms, on-call. Provider: storage of telemetry |
| 5 | Secrets (`.run/db-admin-password`, `.run/db-app-password`, `.run/admin-token`, mode 600) | Generated per run by `scripts/db-up.sh` and `scripts/start.sh`, passed by environment variable or curl stdin, never argv | AWS Secrets Manager (with KMS), or RDS IAM authentication and managed master user secret (VERIFY IN PROVIDER DOCS) | Azure Key Vault, managed identity to the database where supported | Secret never in source, never on a command line, injected at start | Rotation automation, audit trail, access policy bound to identity NOT REPRODUCED; the local container environment is readable through `docker inspect`, which is not acceptable in production (ADR-014) | Move to workload identity; fetch at start-up or mount; support rotation (a pool must reconnect with a new password); drop the generated-file mechanism | You: secret ownership, rotation policy. Provider: encrypted storage, audit |
| 6 | Runtime (`compose.yaml`, `scripts/start.sh`) | One JVM from `java -jar`, one database container, Compose project `phonerush-w02` | ECS (Fargate or EC2) or EKS | Azure Container Apps or AKS | Health probe (`/actuator/health`), restart on crash, memory limits, environment-based config | Multi-node scheduling, AZ spread, rolling updates, autoscaling, service discovery NOT REPRODUCED. A container memory limit (the lab database has `mem_limit: 512m`) bounds the JVM heap and PostgreSQL differently from a laptop | JVM heap sized against the container limit; readiness must wait for the pool and the schema; start-up ordering against the database is no longer a script | Provider: control plane. You: images, manifests or task definitions, resource sizing, probes |
| 7 | Admission lanes (`AdmissionGate`, `Admission`) | Per-JVM semaphores: checkout 4/8/500 ms, read 4/8/500 ms | Application-level (unchanged), plus gateway or WAF rate limiting by client | Same | Bounded concurrency and queue, 503 with `Retry-After` | Per-replica counters: N replicas give N times the permits; per-client fairness absent (the gateway supplies 429) | Re-derive permits from the shared database budget divided by replica count (section 4) | You |
| 8 | Expiry worker (`ExpiryWorker`, `@Scheduled`) | One scheduled task per JVM, every 1000 ms, batch 50 | The same code on every replica (safe because updates are guarded); or EventBridge Scheduler or a single-runner job | Same ideas (Container Apps jobs, Functions timers) | At-most-once release per reservation | Many replicas sweeping at once is safe but multiplies load; the worker uses pool connections outside the lanes (17 section 8 item 26) | Decide: keep per-replica, or elect a leader | You |
| 9 | Time (`ClockConfig`, injected `Clock.systemUTC()`) | One host clock | Amazon Time Sync Service (host clocks synchronised; behaviour VERIFY IN PROVIDER DOCS) | Hyper-V/host time sync on Azure VMs (VERIFY IN PROVIDER DOCS) | `Instant` and `timestamptz` semantics | Skew between replicas is small but nonzero and non-uniform; one misconfigured host breaks expiry fairness (17 section 8 item 27) | Consider passing database time into the guarded statements | Provider: time source. You: monitoring and the decision |
| 10 | Schema management (`spring.sql.init.mode=always`, `db/schema.sql`, `db/init/10-roles-and-schemas.sh`) | Idempotent `CREATE ... IF NOT EXISTS` at every start; roles and schemas created once at volume initialisation | Flyway or Liquibase run as a deploy step; roles and schemas created by IaC | Same | Idempotent, additive DDL | Rolling deploys, locking DDL on large tables, rollback of a migration are NOT REPRODUCED | ADR-016: replace `schema.sql` with versioned migrations before any real deployment; the app role must not own the schema in production | You |
| 11 | Payment (`SimulatedPayment`, outside any transaction) | Pure function, no network | A payment service provider API behind a VPC endpoint or NAT, with idempotency keys | Same | Call outside the transaction; decline versus failure versus timeout are different outcomes | Latency, partial failure, webhooks, refunds, reconciliation NOT REPRODUCED (the lab has no void on a lost race, see [13-QUESTIONS.md](13-QUESTIONS.md) Q30) | Add an idempotent authorise/capture/void protocol and reconciliation | You: integration. Provider: money movement |
| 12 | Tests (`scripts/test.sh`, Compose database, schema `phonerush_test`) | Maven against the Compose database | CI job with Testcontainers or a disposable RDS-compatible container service | Same | Real PostgreSQL semantics in CI | Build agents need a Docker daemon; parallel jobs need isolated databases (ADR-012) | Move to per-job isolation | You |

## 3. Reference architectures (ILLUSTRATIVE, not deployed)

### 3.1 Step 0: the local lab

```mermaid
flowchart LR
    C["curl, LoadGenerator, FlashSaleClient (loopback)"] --> A["PhoneRush JVM :20201 (simulated host)"]
    A --> P["HikariCP pool 10 (in JVM)"]
    P --> D["PostgreSQL 16 container :20202 (simulated database service)"]
    B["Baseline JVM :20203 (flawed, lab only)"] --> D
    W["Expiry worker (in JVM)"] --> P
```

One JVM, one pool, one database, one machine, one failure domain. Throughput of anything that touches the database is bounded by `pool / hold time` and by the single-row lock on a hot SKU.

### 3.2 Step 1: naive lift and shift (what not to do)

Run twelve copies of the same container behind an ALB, each with a pool of 10 and the default lane permits, against a managed PostgreSQL with 100 usable connections, and point retries at the load balancer and the client. Failure modes that follow from the code as written:
- 12 x 10 = 120 connections is above `max_connections` of 100 minus reserves: some replicas cannot initialise their pool, or statements fail with "too many clients" (ILLUSTRATIVE, `max_connections` is a parameter you set per instance class; VERIFY IN PROVIDER DOCS).
- The lanes are per replica: 12 x 4 = 48 concurrent checkouts against one hot row; the row lock serialises them, so the extra replicas add waiters, not throughput.
- The injected clock differs between replicas (17 section 8 item 27).
- Every replica runs the expiry worker: safe (guarded updates) but 12 sweepers hitting `reservations_expiry`.
- The ALB retries a timed-out POST: with an `Idempotency-Key` that is safe, without one it is a double decrement. The key is client-supplied; make sure no layer drops the header.

### 3.3 Step 2: re-architected for replicas

```mermaid
flowchart LR
    U["Shoppers"] --> E["Edge: CDN and rate limit (429 per client)"]
    E --> LB["Load balancer: ALB or API Gateway (simulated)"]
    LB --> R1["PhoneRush replica 1: pool 4"]
    LB --> R2["PhoneRush replica 2: pool 4"]
    LB --> R3["PhoneRush replica N: pool 4"]
    R1 --> X["Pooler: RDS Proxy or PgBouncer (transaction pooling)"]
    R2 --> X
    R3 --> X
    X --> DB["Managed PostgreSQL primary, Multi-AZ standby"]
    R1 --> T["Telemetry: Micrometer and OpenTelemetry to CloudWatch or Azure Monitor"]
    DB --> M["Performance Insights and slow-query log"]
    S["Secret store: Secrets Manager or Key Vault"] -.-> R1
    S -.-> X
```

What changed and why:
1. Smaller pools per replica, sized from `lambda * W` (Q13 in [13-QUESTIONS.md](13-QUESTIONS.md)), with the total capped at the pooler.
2. Per-client rate limiting at the edge (429) in front of the per-replica 503 admission.
3. A secret store instead of `.run/` files and container environment.
4. Metrics and alarms on pool `pending`, lane rejections, `db_busy` rate, deadlock count, and database CPU and connections.
5. The hot row is still one row: no tier above the database changes that ([22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) sections 3.3 and 3.4, Q28 in [13-QUESTIONS.md](13-QUESTIONS.md)).

## 4. The connection budget across replicas (ILLUSTRATIVE arithmetic)

Rule: `replicas * pool + workers + migration and admin sessions + monitoring <= max_connections - reserved`.

| Quantity | Value | Label |
|---|---|---|
| `max_connections` (lab) | 100 (`compose.yaml`) | configured |
| Superuser reserve | 3 by default | PostgreSQL default, VERIFY |
| Usable | about 97, minus admin, monitoring and migration sessions (say 7) = 90 | ASSUMPTION |
| Replicas allowed at pool 10 | 90 / 10 = 9 | ILLUSTRATIVE |
| Replicas allowed at pool 4 | 90 / 4 = 22 | ILLUSTRATIVE |
| Pool needed per replica for 300 checkouts/s total over 12 replicas, hold 3 ms | 25 per replica per second x 0.003 = 0.075 average connections: a pool of 2 to 4 is ample | ASSUMPTION (hold time) |

A pooler in transaction mode lets 12 replicas x 10 client connections share, for example, 20 server connections; it protects the connection count but does nothing about a slow statement or the hot-row lock, and it changes what session-level features you can use. Whether to adopt RDS Proxy or PgBouncer is a decision with its own ADR when it happens; here it is a reasoning exercise.

## 5. Timeouts, probes and limits that must line up

Every layer has a timeout; they must nest so the innermost expires first and the user sees one clear error. Defaults below are from the code; cloud values are ASSUMPTION or VERIFY IN PROVIDER DOCS.

| Layer | Setting | Value here | Production consideration |
|---|---|---|---|
| Client | request timeout and `X-Deadline-Ms` (1..30000) | client chooses | The client's budget; propagate it |
| Gateway or ALB | idle or request timeout | none locally | Must be longer than the service's slowest legitimate call, shorter than the client's patience (a default idle timeout of tens of seconds is common, VERIFY) |
| Tomcat | `connection-timeout` | 10 s | Aligned with the gateway keep-alive behaviour |
| Admission lane | `max-wait-ms` | 500 ms (checkout and read) | Shed early; smaller than the client deadline |
| HikariCP | `connection-timeout` | 1000 ms | Wait for a connection at most this long, then 503 `db_busy` |
| JDBC | `spring.jdbc.template.query-timeout` | 2 s (overridden inside a transaction by the transaction timeout) | Set a server-side `statement_timeout` and `lock_timeout` per role as a backstop |
| Transaction | `TransactionTemplate` timeout | 5 s checkout and expiry, 10 s read-only product reads | Shorter than the pool's patience times the replica count |
| Readiness | `/actuator/health` | exposed, details never | Gate traffic on pool initialisation (`initialization-fail-timeout=10000`) |
| Shutdown | graceful drain | Spring default | In-flight reserves must finish; a client retry with the same key is safe |

Retry rule: retry only idempotent calls or calls carrying an `Idempotency-Key`. Gateway retries plus client retries plus the `Retry-After: 1` herd multiply load exactly when capacity is lowest; use jittered backoff and a retry budget.

## 6. Failure behaviour that differs from the laptop

| Event | Local behaviour | Managed behaviour (VERIFY IN PROVIDER DOCS) | What the code does |
|---|---|---|---|
| Primary failover | Not reproducible (single container) | Connections reset; DNS endpoint moves; seconds to about a minute | Hikari discards dead connections; in-flight transactions fail and roll back (atomic design: no half state); statements fail with connection errors mapped to 503 `db_busy`; client retries with the same key |
| Read-after-write on a replica | Not applicable | Replica lag can serve stale `available` | Reads in this lab use the primary; if reads move to a replica, `available` shown may lag; the conditional UPDATE remains authoritative |
| Maintenance restart | `docker restart` by hand | Scheduled window | Same as failover; startup retry via `initialization-fail-timeout` |
| Storage full or I/O throttling | Disk of the laptop | Provisioned I/O limits | Slower statements raise W; the pool saturates first (Q2) |
| Credential rotation | Delete `.run/` and restart | Automated rotation | Pool must create new connections with the new password |

None of these can be demonstrated on the laptop; the scenarios teach the application-side reaction (S02-08 pool saturation and recovery), not the provider behaviour.

## 7. Operational responsibilities

| Responsibility | Local | Managed PostgreSQL | Still yours in the cloud |
|---|---|---|---|
| Install and patch the engine | `docker pull postgres:16` by hand | Provider, in windows | Compatibility testing before the window |
| Backups | None (volume only) | Automated snapshots and PITR | Restore drills; retention policy |
| High availability | None | Multi-AZ standby | Client reconnect, idempotent retries |
| Monitoring | `db.sh activity`, `db.sh locks`, `pg_stat_statements` | Provider metrics and Performance Insights | Alarm thresholds, dashboards, on-call |
| Connection limits | `max_connections=100` | Derived from instance class (parameter group) | The connection budget (section 4) |
| Schema migrations | `schema.sql` at start (ADR-016) | Not provided | Versioned migrations, rollback plan |
| Query tuning | `bash scripts/db.sh plan` | Same tools plus advisors | Indexes, plans, vacuum, bloat |
| Secrets | Files in `.run/` | Secret store | Rotation, least privilege |
| Application correctness | You | You | Idempotency, atomic stock, expiry guards, admission, deadlines |

## 8. Cost worksheet (structure only, no prices)

ILLUSTRATIVE. No prices are given or implied. To estimate, fill each unit price from the provider's current price list at the time of the estimate and mark the result as an estimate.

| Line | Quantity driver | Unit price | Monthly estimate |
|---|---|---|---|
| Application compute | replicas x hours x size | from price list | quantity x price |
| Load balancer or API gateway | hours plus processed volume or requests | from price list | quantity x price |
| Managed PostgreSQL instance | instance hours (primary plus standby) | from price list | quantity x price |
| Database storage and I/O | GB stored, provisioned or consumed I/O | from price list | quantity x price |
| Backups beyond free allowance | GB retained | from price list | quantity x price |
| Pooler (RDS Proxy or self-run) | vCPU-hours of the database, or compute hours | from price list | quantity x price |
| Telemetry | ingested volume, retention, alarms | from price list | quantity x price |
| Secrets | secrets stored, API calls | from price list | quantity x price |
| Data transfer out | GB | from price list | quantity x price |

Total = sum of the lines. For a flash sale the dominant cost question is burst capacity: a database sized for the peak minute sits idle the rest of the month; the alternative is rejecting more requests (admission, waiting room) than provisioning for the peak. That trade-off between cost and rejection rate is a business decision ([15-LEADERSHIP.md](15-LEADERSHIP.md)).

## 9. What a laptop cannot validate

| Property | Why not locally | What the lab still teaches |
|---|---|---|
| Multi-AZ failover and its duration | One container, one machine | That the atomic design leaves no half state and retries are safe with a key |
| Real network latency between app and database | Loopback is near zero; hold times here are optimistic | The structure of `N / W`: add the real round trip to W |
| Pooler behaviour (transaction pooling, session state) | No pooler in the lab | The reasoning about session-level features (`SET LOCAL` is safe) |
| Provider quotas and throttling | None | Designing for 503 and 429 |
| Noisy neighbours, shared CPU credits | Single known machine | Resource-limit effects (`mem_limit: 512m`) |
| True million-user load | The load generator, JVM and database share cores; never above 200 virtual users locally | Bottleneck order and saturation shape |
| Clock skew across hosts | One clock | The failure mode in ADR-006 |
| Security posture of managed IAM and network policy | Loopback only | Application-level controls (ADR-013, ADR-014) |

## 10. Migration checklist (ordered)

1. Replace `schema.sql` initialisation with versioned migrations (ADR-016); create roles and schemas with infrastructure code; the application role gets only DML rights.
2. Move secrets to a secret store; remove the per-run `.run/` mechanism and container-environment secrets (ADR-014).
3. Size pools from `lambda * W`; compute the total connection budget and set it at the pooler.
4. Put timeouts in nested order (section 5); add `statement_timeout`, `lock_timeout` and `idle_in_transaction_session_timeout` at the role level.
5. Add per-client rate limiting at the edge; keep per-replica admission as the last line.
6. Decide the clock policy (database time or tolerated skew) and the expiry worker policy (every replica or one).
7. Make the payment integration idempotent with authorise, capture and void; add reconciliation ([13-QUESTIONS.md](13-QUESTIONS.md) Q30).
8. Remove lab code from the production image or disable it by configuration with a startup assertion; the lab flag already refuses unsafe strategies.
9. Dashboards and alarms for pool pending, lane rejections, `db_busy`, deadlock count, expiry lag, database connections and CPU.
10. Load-test the real topology with a ramp; compare against section 4 and [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md).
11. Rehearse failover and restore; verify clients reconnect and retries with the same key do not double-reserve.

## 11. Scenario-to-cloud mapping: what each Week 02 scenario becomes in production

| Scenario | Local demonstration | Production equivalent | Where it shows up |
|---|---|---|---|
| S02-01 healthy flash sale | 3 reserved, 7 `out_of_stock`, INV-STOCK holds | A reconciliation query or job comparing stock to reservations | Dashboard: `reconciled` fraction; alarm on any false |
| S02-02 duplicate key | One decrement; 422 on reuse | Client retries, gateway retries, mobile double-taps | Rate of `replayed: true` responses (healthy) and 422 (client bug) |
| S02-03 unsafe versus atomic | Oversell on the baseline | A regression after a refactor that removes the conditional UPDATE | Reconciliation job; stock events disagree with stock |
| S02-04 expiry | Sweep returns one unit; confirm after expiry is 409 | Scheduled sweeper; payment webhook arriving late | Expiry lag, confirm-409 rate, authorised-but-expired reconciliation |
| S02-05 virtual threads | Same `pool / hold` ceiling | Enabling virtual threads in production | Pool `pending`, p99, rejections unchanged: the change did not help |
| S02-06 pool sweep | Ceilings 10, 25, 50 per second | Choosing pool size per replica | Pool utilisation versus database CPU |
| S02-07 bounded versus unbounded | Fast 503 versus long tail | Load shedding at the service and the edge | Reject rate, p99, checkout success during a spike |
| S02-08 slow SQL and pool timeout | `db_busy`, `pg_stat_activity` evidence | A slow report or a missing index in production | Performance Insights top SQL, connection count |
| S02-09 pinning | `jdk.VirtualThreadPinned` | A library using `synchronized` around I/O | JFR on one replica, thread dumps with virtual threads |
| S02-10 context and cancellation | Lost request id; deadline cancels; disconnect does not | Tracing gaps across async hops; orphaned queries after client timeouts | Trace coverage; long-running statements with no client |

## 12. Signals: from local evidence to managed monitoring

| Local signal | Where it comes from | Managed counterpart (names VERIFY IN PROVIDER DOCS) |
|---|---|---|
| Pool active, idle, pending, total, max | `GET /admin/stats` (token) and Hikari metrics (names UNVERIFIED, check C-05) | Micrometer or OpenTelemetry metrics exported to CloudWatch or Azure Monitor |
| Lane inflight, waiting, rejected counters | `GET /admin/stats` | Same export; alarm on rejection rate |
| `db_busy`, `admission_rejected`, `deadline_exceeded` rates | API error codes | Metrics from structured logs or the gateway |
| Active sessions, wait events | `bash scripts/db.sh activity` | Performance Insights database load; `pg_stat_activity` through a read-only role |
| Lock waits | `bash scripts/db.sh locks` | Lock wait metrics and the database log (`log_lock_waits`) |
| Slow statements | `log_min_duration_statement=250`, `pg_stat_statements` | Slow query log and Query Performance Insight |
| Deadlocks | Database log | Database log metrics; alarm on any |
| Virtual-thread pinning | JFR `jdk.VirtualThreadPinned`, `bash scripts/jfr.sh pinned` | Continuous JFR on one replica where policy allows |
| Request correlation | `X-Request-Id` header and `RequestContext` | Trace id propagated through the gateway |

## 13. Interview framing

How to answer "how would you deploy this on AWS?" in two minutes: name the stateless application on containers behind a load balancer, a managed PostgreSQL with a standby, a pooler if the connection budget needs it, a secret store, and telemetry; then say the points that distinguish a senior answer. (1) The database connection budget is the first thing that breaks when replicas multiply: replicas times pool must fit under `max_connections`. (2) The hot row is untouched by any of it; scaling out adds waiters. (3) Idempotency keys and the atomic conditional UPDATE are application correctness, not provided by RDS. (4) Failover resets connections: retries need keys. (5) Timeouts must nest; the admission lanes and rejection are still needed; 429 belongs at the edge, 503 at the service. (6) You have not deployed it: say what you verified locally (nothing in this repository was run yet) and what you would verify in staging (failover, pooler behaviour, load at the real topology).
