# 14 - Cloud Mapping (Week 03, PocketBank)

Status: GENERATED / NOT EXECUTED. This is an architecture-reasoning document. NO CLOUD DEPLOYMENT IS REQUIRED: no cloud account, credential or paid service is used anywhere in Week 03, and nothing here was deployed, priced or measured. Every cloud product name is "as understood at generation time"; confirm names, limits, defaults and features against the provider's current documentation before relying on them (marked VERIFY IN PROVIDER DOCS below). Every number in this file is ILLUSTRATIVE or an ASSUMPTION unless it is a setting copied from `compose.yaml` or `application.properties`.

Honesty labels used here: PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION, UNVERIFIED, VERIFY ON THE MAC, VERIFY IN PROVIDER DOCS, NOT REPRODUCED LOCALLY. The cost section gives structure only and contains no prices. The MongoDB variant is UNVERIFIED everywhere it appears, and nothing here says that MongoDB lacks ACID or transactions: managed offerings differ in transaction support and limits, and that is what must be checked.

Reading order: this file extends [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md) (entries 4.4 relational database, 4.5 document databases, 4.9 API gateway and load balancer, 4.11 container orchestration, 4.13 secrets, 4.14 observability) and must agree with it. Capacity arithmetic is in [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) and [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) (connection budget and hot-row sections). Migration steps are in [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), scenarios in [09-SCENARIOS.md](09-SCENARIOS.md), the decision rationale in [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) (shared numbers N1 to N20) and the interview framing in [13-QUESTIONS.md](13-QUESTIONS.md) (Q29).

## 1. What is being mapped

PocketBank is one Spring Boot JVM (Java 21, Spring Boot 4.0.0 pinned and UNVERIFIED, Spring MVC) that moves simulated money between accounts in one PostgreSQL 16 container through a HikariCP pool (10 connections, 1000 ms connection timeout). A transfer is one ACID transaction: a guarded debit and a credit in account-id order, a `transfers` row with a unique idempotency key and two immutable ledger entries; a bounded retry (5 attempts, full jitter 10..200 ms) absorbs deadlocks, serialization failures and lock timeouts; reconciliation proves the books balance. Three persistence adapters exist (`jdbc` primary, `jpa` comparison, `mongo` comparison and UNVERIFIED). Everything is bound to 127.0.0.1: app 20301, PostgreSQL 20302, MongoDB 20303 (profile `mongo`), Compose project `pocketbank-w03`, containers `pocketbank-w03-db` and `pocketbank-w03-mongo`.

What the mapping teaches: the state already lives outside the JVM, so the application is cloud-shaped; the first things that break when you leave the laptop are the database connection budget, the hot-account row lock (no cloud service changes it), failover behaviour and the secret and audit story. Managed services move operations, not correctness (CLOUD_EQUIVALENCE section 6): the guarded UPDATE, the lock order, the idempotency key, the retry policy and reconciliation remain your code.

## 2. Element-by-element mapping

Columns follow the ten-field convention of CLOUD_EQUIVALENCE (production service, local substitute, equivalent semantics, differences, migration implications, operations). AWS, Azure and Google Cloud entries are plausible choices, not recommendations, and none is required.

| # | PocketBank element (file) | Local form | AWS (plausible) | Azure (plausible) | Google Cloud (plausible) | Semantics that carry over | Differences and NOT REPRODUCED LOCALLY | Migration implication | Who operates it in the cloud |
|---|---|---|---|---|---|---|---|---|---|
| 1 | Relational store (`db/schema.sql`, `compose.yaml`) | PostgreSQL 16 container, volume `pocketbank-w03-pgdata`, `max_connections=100`, `mem_limit: 512m` | RDS for PostgreSQL or Aurora PostgreSQL | Azure Database for PostgreSQL flexible server | Cloud SQL for PostgreSQL or AlloyDB | SQL, ACID, MVCC, row locks, isolation levels, constraints, triggers, `UPDATE ... RETURNING`, SQLSTATE codes | Automated backups, point-in-time recovery, Multi-AZ failover, storage scaling, parameter groups, patch windows; Aurora and AlloyDB use distributed storage layers whose behaviour and limits can differ from plain PostgreSQL (VERIFY IN PROVIDER DOCS) | Same driver and SQL; the lock and isolation behaviour the lab teaches is the engine's, but verify on the chosen product; extensions (`pg_stat_statements`) are enabled through parameter groups | Provider: hardware, engine patching, backups, failover. You: schema, indexes, vacuum health, connection budget, restore drills |
| 2 | Transaction and lock settings (`compose.yaml` command, `spring.datasource.hikari.connection-init-sql`) | `deadlock_timeout=500ms`, `log_lock_waits=on`, `max_connections=100`; per connection `statement_timeout=5000`, `lock_timeout=3000` | DB parameter group: `deadlock_timeout`, `log_lock_waits`, `max_connections` (derived from instance class); role-level `ALTER ROLE ... SET` for timeouts | Server parameters of the flexible server | Database flags on Cloud SQL | Same GUC names and semantics (verify the allowed range per product) | Managed products restrict some parameters or set defaults you cannot change; `deadlock_timeout` is the PostgreSQL default of 1 s unless you set it | Move timeouts from the Hikari init SQL to role defaults so a pooler cannot drop them; keep `deadlock_timeout` at a value you can justify (the 500 ms is a lab convenience) | You: choose values, alarm on lock waits |
| 3 | Connection pool (`spring.datasource.hikari.*`) | HikariCP in the one JVM, fixed size 10, `connection-timeout=1000` | RDS Proxy (managed pooler) or PgBouncer on ECS or EC2; HikariCP stays in the app | PgBouncer on a VM or container; a built-in PgBouncer option exists on the flexible server (VERIFY IN PROVIDER DOCS) | Managed connection pooling on Cloud SQL or PgBouncer (VERIFY IN PROVIDER DOCS) | Bounded concurrent use of a scarce resource; wait then fail on exhaustion | A proxy multiplexes many client connections onto few server connections (transaction pooling): session state (`SET`, advisory locks, some prepared-statement uses) behaves differently. RDS Proxy "pinning" is a different phenomenon from Java virtual-thread pinning: the names collide, the mechanisms do not | App pool becomes small and per instance; total server connections capped at the proxy; lock hold time is unchanged by a proxy | You: pooler limits and timeouts. Provider: proxy infrastructure |
| 4 | Read paths (`GET /accounts`, `/accounts/{id}`, `/accounts/{id}/ledger`, `/audit/reconciliation`) | Same primary, same pool | Read replicas of RDS or Aurora (Aurora reader endpoint) | Read replicas of the flexible server | Read replicas of Cloud SQL | Read-only SQL, same statements | Replica lag: a balance read right after a transfer may be stale; the transfer path, the idempotency re-read and any funds decision MUST stay on the primary; reconciliation is a good replica workload only if lag is bounded | Route by endpoint; never read the idempotency key or the balance for a funds decision from a replica (section 6) | You: routing, lag alarms. Provider: replication |
| 5 | Backup and recovery (none locally; volume only) | `bash scripts/reset.sh --yes` deletes everything | Automated snapshots and PITR; cross-region copies | Automated backups and PITR | Automated backups and PITR | The ledger as a fact table makes restore verification possible: restore, then run reconciliation | Restore time, PITR granularity, backup retention and encryption NOT REPRODUCED; a restore is tested by doing it | Define RPO and RTO; a restore drill ends with `GET /audit/reconciliation` on the restored copy (section 7) | You: drills and retention. Provider: snapshot mechanics |
| 6 | Secrets (`.run/db-admin-password`, `.run/db-app-password`, `.run/mongo-root-password`, `.run/mongo-keyfile-content`, `.run/admin-token`, mode 600) | Generated per run by `scripts/db-up.sh` and `scripts/start.sh`, passed by environment variable or curl stdin, never argv | AWS Secrets Manager (with KMS), or RDS IAM authentication and the managed master-user secret (VERIFY IN PROVIDER DOCS) | Azure Key Vault, managed identity to the database where supported | Secret Manager, Cloud SQL IAM authentication (VERIFY IN PROVIDER DOCS) | Secret never in source, never on a command line, injected at start | Rotation automation, audit trail, access policy bound to identity NOT REPRODUCED; the local container environment is readable through `docker inspect`, which is not acceptable in production (ADR-015, 17 section 8 item 62) | Workload identity instead of generated files; rotation means the pool must reconnect with the new password; drop the generated-file mechanism | You: ownership, rotation policy. Provider: encrypted storage, audit |
| 7 | Encryption keys (not present locally) | No encryption at rest or in transit locally (loopback, container volume) | AWS KMS keys for storage and snapshot encryption; TLS to the database (certificate bundles) | Key Vault keys or platform-managed keys; TLS | Cloud KMS (CMEK); TLS | Encrypted at rest and in transit as a property of the service | Key policies, rotation and TLS enforcement NOT REPRODUCED; the JDBC URL here has no `sslmode` | Set `sslmode=verify-full` and a trust bundle; decide customer-managed versus provider-managed keys; money data is a regulated class | You: key policy. Provider: key custody |
| 8 | Front door (none locally; direct `127.0.0.1:20301`) | Loopback only, no TLS | Application Load Balancer or API Gateway, ACM certificates | Application Gateway, Front Door or API Management | Cloud Load Balancing, API Gateway | Routing, health checks, timeouts, header pass-through (`Idempotency-Key`, `X-Request-Id`) | TLS termination, WAF, DDoS absorption, per-client rate limiting (the right place for 429), connection draining NOT REPRODUCED | Timeouts must nest (section 8); retries at the gateway AND the client multiply load; a gateway must not retry a POST that lacks the `Idempotency-Key` | Provider: gateway infrastructure. You: routes, limits, WAF rules |
| 9 | Observability (`/actuator/health`, `/actuator/metrics`, `/admin/stats`, `db.sh activity`, `db.sh locks`) | Two actuator endpoints, token-protected admin stats, `pg_stat_activity`, `pg_locks` | CloudWatch metrics, logs and alarms; RDS Performance Insights and enhanced monitoring (names VERIFY IN PROVIDER DOCS) | Azure Monitor, Application Insights, Query Performance Insight | Cloud Monitoring, Query Insights | Pool gauges, transfer counters, slow-statement evidence, correlation by `X-Request-Id` | Managed retention, anomaly detection, per-metric cost and cardinality limits | Keep instrumentation vendor-neutral (Micrometer, OpenTelemetry); metric names UNVERIFIED (C-05); the counters in `/admin/stats` become metrics | You: dashboards, alarms, on-call. Provider: telemetry storage |
| 10 | Runtime (`compose.yaml`, `scripts/start.sh`) | One JVM from `java -jar`, one database container | ECS (Fargate or EC2) or EKS | Azure Container Apps or AKS | Cloud Run or GKE | Health probe, restart on crash, memory limits, environment-based config | Multi-node scheduling, AZ spread, rolling updates, autoscaling NOT REPRODUCED; a container memory limit bounds the JVM heap and PostgreSQL differently from a laptop | JVM heap sized against the container limit; readiness must wait for the pool and the schema; rolling updates run old and new instances against one database (connection budget, section 5) | Provider: control plane. You: images, sizing, probes |
| 11 | Lab and admin surface (`LabController`, `AdminController`) | Lab endpoints exist only with `pocketbank.lab.enabled=true`; admin needs a token; loopback only | Separate admin service behind an identity-aware proxy; lab removed from the image | Same | Same | Authenticated operations, destructive reset behind a confirm string | Identity, network policy and audit NOT REPRODUCED | Never ship the lab controller or the unsafe strategy to a deployed environment; `fixture/reset` must not exist in production at all (ADR-014) | You |
| 12 | Document database (`engine/mongo`, UNVERIFIED) | `mongo:7` single-node replica set `rs0`, keyfile and root user generated per run | MongoDB Atlas on AWS (preferred for MongoDB compatibility); Amazon DocumentDB is MongoDB-compatible but not MongoDB: verify transaction and operator support (VERIFY IN PROVIDER DOCS) | MongoDB Atlas on Azure; Azure Cosmos DB for MongoDB (different engine, verify transaction scope and limits) | MongoDB Atlas on Google Cloud | MongoDB: multi-document transactions on a replica set, document atomicity, unique indexes, snapshot read concern and majority write concern | Compatible APIs differ in supported features and transaction limits; sharded transaction behaviour, oplog sizing and backup differ; replica-set elections and failover NOT REPRODUCED | The transfer variant's counter document is a hot spot on any product (17 section 8 item 51); re-model ids before any port; use a least-privilege role instead of root (item 17) | Provider (Atlas): cluster operations. You: data model, indexes, shard key, roles |
| 13 | Immutability and audit (`pb_ledger_immutable` trigger, 17 section 8 item 11) | A row trigger; `TRUNCATE` and the owner role are not blocked | Separate table owner role, revoked `TRUNCATE`, `pgaudit` extension where supported, periodic export to S3 with Object Lock | Same ideas with immutable blob storage | Same ideas with a locked bucket | Append-only convention | Tamper evidence (hash chain, signed exports), database audit logs, WORM storage NOT REPRODUCED | Move from a guard to a control: privileges, audit logging, external immutable copy | You |
| 14 | Schema management (`spring.sql.init.mode=always`, `db/schema.sql`, `db/init/10-roles-and-schemas.sh`) | Idempotent `CREATE ... IF NOT EXISTS` at every start; roles and schemas created once at volume initialisation | Flyway or Liquibase as a deploy step; roles and schemas by infrastructure code | Same | Same | Idempotent, additive DDL | Rolling deploys, locking DDL on large tables (an `ALTER TABLE` on `ledger_entries` takes locks that block transfers), rollback of a migration NOT REPRODUCED | ADR-016: versioned migrations before any real deployment; the application role must not own the schema in production | You |
| 15 | Tests (`scripts/test.sh`, Compose database, schema `pocketbank_test`) | Maven against the Compose database, sequential | CI job with Testcontainers or a disposable PostgreSQL service | Same | Same | Real PostgreSQL semantics in CI | Build agents need a Docker daemon; parallel jobs need isolated databases (ADR-013) | Per-job isolation; keep the contract tests against the real engine | You |

## 3. Reference architectures (ILLUSTRATIVE, not deployed)

### 3.1 Step 0: the local lab

```mermaid
flowchart LR
    C["curl, LoadGenerator, TransferClient (loopback)"] --> A["PocketBank JVM :20301 (simulated host)"]
    A --> P["HikariCP pool 10 (in the JVM)"]
    P --> D["PostgreSQL 16 container :20302 (simulated database service)"]
    A -.-> M["MongoDB 7 replica set :20303 (UNVERIFIED comparison, profile mongo)"]
```

One JVM, one pool, one database, one machine, one failure domain. Throughput of a transfer is bounded by `pool / hold time` (N5) and, per account, by the row lock (N4).

### 3.2 Step 1: naive lift and shift (what not to do)

Run twelve copies of the container behind a load balancer, each with a pool of 10, against a managed PostgreSQL with about 90 usable connections, retries at the load balancer and at the client, the lab image with `pocketbank.lab.enabled` left to a stray environment variable. Failure modes that follow from the code as written:
- 12 x 10 = 120 connections is above `max_connections` of 100 minus reserves (ILLUSTRATIVE; the parameter derives from the instance class on managed products, VERIFY IN PROVIDER DOCS): some instances cannot initialise their pool (`initialization-fail-timeout=10000`) or statements fail with "too many clients".
- The hot-account row lock is shared by all instances: 12 instances add waiters, not throughput (N4).
- The load balancer retries a timed-out POST: with an `Idempotency-Key` that is safe, without one it is a double debit. The key is client-supplied; make sure no layer drops or regenerates it (13-QUESTIONS Q6).
- `connection-init-sql` timeouts are set per pooled connection; behind a transaction pooler they may not stick.
- The lab endpoints and `fixture/reset` are reachable if the flag is set: a destructive endpoint in production.

### 3.3 Step 2: re-architected for several instances

```mermaid
flowchart LR
    U["Customers"] --> E["Edge: WAF and rate limit (429 per client), simulated"]
    E --> LB["Load balancer or API gateway (simulated)"]
    LB --> R1["PocketBank instance 1: pool 4"]
    LB --> R2["PocketBank instance 2: pool 4"]
    LB --> R3["PocketBank instance N: pool 4"]
    R1 --> X["Pooler: RDS Proxy or PgBouncer, transaction pooling (simulated)"]
    R2 --> X
    R3 --> X
    X --> DB["Managed PostgreSQL primary with a standby in another zone (simulated)"]
    DB --> RR["Read replica for statements and reconciliation (simulated, lagging)"]
    R1 --> T["Telemetry: Micrometer and OpenTelemetry (simulated)"]
    DB --> PI["Performance Insights and slow-query log (simulated)"]
    S["Secret store and key management (simulated)"] -.-> R1
    S -.-> X
    DB --> B["Automated backups and PITR (simulated)"]
```

What changed and why:
1. Smaller pools per instance, sized from `lambda x W` ([13-QUESTIONS.md](13-QUESTIONS.md) Q17), with the total capped at the pooler.
2. Per-client rate limiting at the edge (429) in front of the service's own 503 `db_busy` and `try_again`.
3. A secret store and encryption keys instead of `.run/` files and container environment.
4. Metrics and alarms on pool `pending`, the `retries`, `deadlocks`, `exhausted` and `lockTimeouts` counters, lock waits in the database and replica lag.
5. Reads of statements and reconciliation may move to a replica; transfers and every funds decision stay on the primary.
6. The hot account is still one row: no tier above the database changes that ([22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) section 6).

## 4. Settings: local value, managed equivalent, what to decide

| Local setting | Value here | Managed equivalent (VERIFY IN PROVIDER DOCS) | Decision |
|---|---|---|---|
| `max_connections` | 100 (`compose.yaml`) | Derived from the instance class; a parameter group entry | Compute the budget (section 5) before choosing a class |
| `deadlock_timeout` | 500 ms (PostgreSQL default 1 s) | Parameter group value | Keep a value you can justify; a short value costs detector runs under heavy lock waits |
| `log_lock_waits` | on | Parameter group value | Keep on; alarm on lock-wait log lines |
| `lock_timeout`, `statement_timeout` | 3 s and 5 s, per connection through `connection-init-sql` | `ALTER ROLE pocketbank_app SET ...` | Move to role level; they must survive a transaction pooler |
| `idle_in_transaction_session_timeout` | not set locally | Parameter or role setting | Set it: a transaction left open holds row locks |
| Hikari `maximum-pool-size`, `connection-timeout` | 10 and 1000 ms | Same property, smaller per instance | Size from the budget |
| Transaction timeout | 5 s (`pocketbank.transaction-timeout-seconds`) | Same property | Must be shorter than the gateway timeout (section 8) |
| `sslmode` | not set (loopback) | `verify-full` with the provider's bundle | Required outside loopback |
| Isolation | READ COMMITTED default | Same | Unchanged; verify on the product |

## 5. The connection budget across instances (ILLUSTRATIVE arithmetic)

Rule: `instances x pool + workers + migration and admin sessions + monitoring <= max_connections - reserved`. This lab runs ONE application instance, so the arithmetic is a reasoning exercise.

| Quantity | Value | Label |
|---|---|---|
| `max_connections` (lab) | 100 (`compose.yaml`) | configured |
| Superuser reserve | 3 by default | PostgreSQL default, VERIFY |
| Usable | about 97, minus administration, monitoring and migration sessions (say 7) = 90 | ASSUMPTION |
| Instances allowed at pool 10 | 90 / 10 = 9 | ILLUSTRATIVE |
| Instances allowed at pool 4 | 90 / 4 = 22 | ILLUSTRATIVE |
| During a rolling update with surge 3 on 9 instances | 12 x 10 = 120 > 90: the rolling-update line of CAPACITY_MODEL section 4 decides, not the steady state | ILLUSTRATIVE |
| Pool needed per instance for 300 transfers per second spread over 12 instances, W = 4 ms | 25 per second per instance x 0.004 = 0.1 connections on average: a pool of 2 to 4 is ample | ASSUMPTION (W) |

A transaction-mode pooler lets many client connections share a few server connections, which protects the count but does nothing about a slow statement or the hot-account lock (a held lock holds its server connection for the whole transaction), and it changes which session features work. Whether to adopt RDS Proxy or PgBouncer is a decision with its own ADR when it happens; here it is a reasoning exercise.

## 6. Read replicas: what may move and what may not

| Endpoint or operation | Replica allowed? | Why |
|---|---|---|
| `POST /transfers` (every strategy) | No | Writes; the funds check and the guarded debit must see the committed balance |
| Idempotency pre-check and the fresh re-read after a race | No | A lagging replica would say "key unknown" and a retry would repeat the work (the unique constraint still protects, but the answer path breaks) |
| `GET /accounts/{id}` before a decision by the same customer | No (read-your-writes) | A stale balance after a transfer is a support ticket |
| `GET /accounts/{id}/ledger` for display | Yes, with a lag label | A statement that is a few seconds behind is acceptable; the index `ledger_entries_account (account_id, id DESC)` serves it |
| `GET /audit/reconciliation` | Yes, if lag is bounded and the replica snapshot is consistent | The scan is O(ledger) (N16); it should not compete with transfers. A reconciliation that runs on a lagging replica can report a transient mismatch while a transfer is in flight on the primary: compare at a consistent point |

Replica lag is not reproduced locally and the lab does not use a replica (Week 14 hosts replication). Under SERIALIZABLE or REPEATABLE READ a hot standby has its own conflict behaviour with long queries (VERIFY IN PROVIDER DOCS).

## 7. Backups, point-in-time recovery and the ledger

1. Local: none. The volume `pocketbank-w03-pgdata` is the only copy and `bash scripts/reset.sh --yes` deletes it.
2. Managed: automated snapshots plus continuous log shipping allow restore to a chosen time within the retention window (VERIFY IN PROVIDER DOCS for granularity and limits). Decide RPO (how much money history may be lost) and RTO (how long transfers may be down) with the business; for a ledger the RPO target is normally near zero, which pushes towards synchronous standby and cross-zone replication.
3. A restore is correct only if it passes the invariants: restore to a new instance, run `GET /audit/reconciliation` (or the SQL in `bash scripts/db.sh invariants`) against it, and check `INV-TOTAL`, `INV-LEDGER` and `INV-PAIRED`. This is the reason the ledger and reconciliation exist as first-class parts of the design (ADR-004, ADR-012).
4. After a point-in-time restore the idempotency table is also rolled back: a client that retried with the same key after the restore point may repeat a transfer. A recovery runbook must say how clients are told and how duplicates are detected (compare keys and amounts from upstream records).
5. Immutable copies: export ledger entries periodically to write-once storage (object lock or immutable blob policy, VERIFY IN PROVIDER DOCS); that is the audit-grade answer to 17 section 8 item 11.
6. Drills: restore into a scratch instance on a schedule; an untested backup is a hope.

## 8. Timeouts, probes and limits that must line up

Every layer has a timeout; they must nest so the innermost expires first and the user sees one clear error. Defaults below are from the code; cloud values are ASSUMPTION or VERIFY IN PROVIDER DOCS.

| Layer | Setting | Value here | Production consideration |
|---|---|---|---|
| Client | request timeout | client chooses | Retry only with the same `Idempotency-Key`; jittered backoff and a retry budget |
| Gateway or load balancer | idle or request timeout | none locally | Longer than the service's worst case for one request, shorter than the client's patience; the service's worst case is about 25 s with the defaults (N7, PREDICTED), so a default idle timeout of 30 to 60 s is common (VERIFY) and must be checked against it |
| Tomcat | `connection-timeout` | 10 s | Aligned with gateway keep-alive behaviour |
| HikariCP | `connection-timeout` | 1000 ms | Wait at most this long for a connection, then 503 `db_busy` |
| Lock wait | `lock_timeout` | 3 s | Shorter than the transaction timeout so the retry path can run |
| Statement | `statement_timeout` | 5 s | Backstop per role; 57014 becomes 504 |
| Transaction attempt | `TransactionTemplate` timeout | 5 s | Overrides the statement timeout inside a transaction (17 section 8 item 3) |
| Service retry | 5 attempts, backoff ceilings 10, 20, 40, 80 ms | worst case about 25.2 s | Lower `max-attempts` if the gateway timeout is shorter |
| Readiness | `/actuator/health` | exposed, details never | Gate traffic on pool initialisation (`initialization-fail-timeout=10000`) |
| Shutdown | graceful drain | Spring default | In-flight transfers must finish or roll back; a client retry with the same key is safe |

Retry rule: retry only calls that carry an `Idempotency-Key`. Gateway retries plus client retries plus the `Retry-After: 1` herd multiply load exactly when capacity is lowest; use jittered backoff and a retry budget.

## 9. Failure behaviour that differs from the laptop

| Event | Local behaviour | Managed behaviour (VERIFY IN PROVIDER DOCS) | What the code does |
|---|---|---|---|
| Primary failover | Not reproducible (single container) | Connections reset; endpoint moves; seconds to about a minute | Hikari discards dead connections; in-flight transactions fail and roll back (no half state: debit, credit and ledger commit together); connection failures map to 503 `db_busy`; the client retries with the same key; a transfer whose commit acknowledgement was lost is answered as a replay |
| Failover during a transfer, commit unknown | Not reproducible | The client may not know whether the commit happened | The same key makes the retry safe: either 200 `replayed:true` or a fresh 201 |
| Replica lag | Not applicable | Stale reads on replicas | Section 6; the transfer path stays on the primary |
| Maintenance restart | `docker restart` by hand | Scheduled window | Same as failover; startup retry via `initialization-fail-timeout` |
| Storage full or I/O throttling | Disk of the laptop | Provisioned I/O limits | Slower statements raise W; locks are held longer; the pool saturates and lock waits rise (13-QUESTIONS Q4) |
| Credential rotation | Delete `.run/` and restart | Automated rotation | Hikari must create new connections with the new password |
| Lock storm on a hot account | `TransferClient --mode hot-account` | Same, plus noisy-neighbour effects | Section 3.3 item 6; counters `retries`, `versionConflicts`, `exhausted` |

None of these can be demonstrated on the laptop; the scenarios teach the application-side reaction (S03-06 deadlock and retry, S03-10 lock wait and saturation), not the provider behaviour.

## 10. Operational responsibilities

| Responsibility | Local | Managed PostgreSQL | Still yours in the cloud |
|---|---|---|---|
| Install and patch the engine | `docker pull postgres:16` by hand | Provider, in windows | Compatibility testing before the window |
| Backups | None (volume only) | Automated snapshots and PITR | Restore drills, retention, post-restore reconciliation |
| High availability | None | Standby in another zone | Client reconnect, idempotent retries |
| Monitoring | `db.sh activity`, `db.sh locks`, `/admin/stats` | Provider metrics and Performance Insights | Alarm thresholds on lock waits, deadlocks, `exhausted`; on-call |
| Connection limits | `max_connections=100` | Derived from instance class | The connection budget (section 5) |
| Lock and timeout settings | `compose.yaml` and init SQL | Parameter groups and role settings | Values and their consistency with app timeouts |
| Schema migrations | `schema.sql` at start (ADR-016) | Not provided | Versioned migrations, lock-aware DDL, rollback plan |
| Query tuning | `bash scripts/db.sh plan` (S03-09) | Same tools plus advisors | Indexes (for example `ledger_entries_account`), plans, vacuum, bloat |
| Secrets and keys | Files in `.run/` | Secret store and KMS | Rotation, least privilege, role design |
| Audit | Trigger and reconciliation | Audit logs where supported | Immutable exports, privileges |
| Application correctness | You | You | Guarded UPDATE, lock order, idempotency, retry, reconciliation |

## 11. Cost worksheet (structure only, no prices)

ILLUSTRATIVE. No prices are given or implied. To estimate, fill each unit price from the provider's current price list at the time of the estimate and mark the result as an estimate.

| Line | Quantity driver | Unit price | Monthly estimate |
|---|---|---|---|
| Application compute | instances x hours x size | from price list | quantity x price |
| Load balancer or API gateway | hours plus processed volume or requests | from price list | quantity x price |
| Managed PostgreSQL instance | instance hours (primary plus standby) | from price list | quantity x price |
| Read replica | instance hours | from price list | quantity x price |
| Database storage and I/O | GB stored (N15: about 0.5 KB per transfer), provisioned or consumed I/O | from price list | quantity x price |
| Backups beyond free allowance | GB retained, retention days | from price list | quantity x price |
| Pooler (RDS Proxy or self-run) | vCPU-hours of the database, or compute hours | from price list | quantity x price |
| Secret store and keys | secrets stored, key count, API calls | from price list | quantity x price |
| Telemetry | ingested volume, retention, alarms | from price list | quantity x price |
| Immutable audit export | GB stored, requests | from price list | quantity x price |
| Data transfer out | GB | from price list | quantity x price |
| Managed MongoDB (only if the variant were adopted, UNVERIFIED) | cluster tier, storage, backup | from price list | quantity x price |

Total = sum of the lines. The dominant design question is not instance price but the hot account: a bigger instance does not raise the per-account ceiling (N4), so money spent on capacity may buy nothing for the hottest accounts; the alternatives (split balances, batching, an asynchronous projection) are design costs ([22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) section 6).

## 12. What a laptop cannot validate

| Property | Why not locally | What the lab still teaches |
|---|---|---|
| Multi-zone failover and its duration | One container, one machine | That a transfer is all-or-nothing and a retry with the key is safe |
| Real network latency between app and database | Loopback is near zero; hold times here are optimistic | The structure of `N / W` and `1 / lock hold`: add the real round trip to W (a 1 ms round trip instead of 0.5 ms doubles the hot-account hold) |
| Pooler behaviour (transaction pooling, session state) | No pooler in the lab | The reasoning about session settings (`connection-init-sql` versus role settings) |
| Replica lag | No replica | Which endpoints must stay on the primary (section 6) |
| Provider quotas and throttling | None | Designing for 503 and 429 |
| Noisy neighbours, shared CPU credits | Single known machine | Resource-limit effects (`mem_limit: 512m`) |
| True load | The generator, JVM and database share cores; never above 200 virtual users locally | Bottleneck order and saturation shape |
| Security posture of managed IAM and network policy | Loopback only | Application-level controls (ADR-014, ADR-015) |
| Managed MongoDB behaviour | UNVERIFIED local replica set | The modelling cost of a counter document and WriteConflict retries |

## 13. Migration checklist (ordered)

1. Replace `schema.sql` initialisation with versioned migrations (ADR-016); create roles and schemas with infrastructure code; give the application role only DML rights (no `TRUNCATE`, no trigger rights, no schema ownership).
2. Move secrets to a secret store and keys to a KMS; remove the per-run `.run/` mechanism and container-environment secrets (ADR-015); enable TLS to the database.
3. Size pools from `lambda x W`; compute the total connection budget including the rolling-update surge and set it at the pooler.
4. Move `lock_timeout`, `statement_timeout` and `idle_in_transaction_session_timeout` to role-level settings; choose `deadlock_timeout` deliberately.
5. Put timeouts in nested order (section 8); check the worst-case request duration against the gateway timeout.
6. Add per-client rate limiting at the edge; keep the service's bounded retry as the last line.
7. Remove the lab controller, `fixture/reset` and the unsafe strategy from the production image; keep the startup refusal of unsafe defaults.
8. Route reads by endpoint (section 6); keep transfers and idempotency reads on the primary.
9. Define RPO and RTO; schedule restore drills that end with reconciliation; export ledger entries to immutable storage.
10. Dashboards and alarms for pool `pending`, `retries`, `deadlocks`, `exhausted`, `lockTimeouts`, lock waits, replica lag, database connections and CPU.
11. Load-test the real topology with a ramp and a hot-account profile; compare against section 5 and [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md).
12. Rehearse failover with transfers in flight; verify that retries with the same key never double-debit and that reconciliation stays `ok`.

## 14. Scenario-to-cloud mapping: what each Week 03 scenario becomes in production

| Scenario | Local demonstration | Production equivalent | Where it shows up |
|---|---|---|---|
| S03-01 healthy transfer | One transfer, replay, reconciliation `ok` | A synthetic canary transfer between two test accounts, plus a replay check | Canary success rate; replay rate of real traffic |
| S03-02 concurrent transfers | 200 mixed transfers, total unchanged | The steady-state invariant of the whole ledger | Reconciliation job result; alarm on any `ok:false` |
| S03-03 lost update baseline | Read-modify-write loses money at READ COMMITTED | A regression that replaces a guarded UPDATE with read-modify-write | Reconciliation breaks; `INV-LEDGER` per account |
| S03-04 insufficient funds | Exactly 2 of 30 commit, 28 get 422 | Overdraft protection under concurrency | Rate of 422 `insufficient_funds`; never a negative balance |
| S03-05 injected failure | All legs rolled back | A crash or failover mid-transaction | No orphan `transfers` rows; `unpairedTransfers` stays 0 |
| S03-06 opposite lock order | Deadlock detected, retried, both commit | A new code path that locks in a different order | Deadlock log lines and the `deadlocks` counter; alarm on any |
| S03-07 locking strategies | Retries and conflicts under low and high contention | Hot merchant or payroll account | `versionConflicts`, `retries`, `exhausted`, lock waits |
| S03-08 isolation levels | Non-repeatable read and write skew | A report that reads twice, a multi-row rule | Anomaly review before choosing an isolation level |
| S03-09 query plans | `Seq Scan` against `Index Scan` | A statement endpoint without its index after a migration | Performance Insights top SQL, plan regression |
| S03-10 lock wait and timeouts | Row locks held 2 s, pool saturation | A slow transaction or a long report on the primary | Lock wait metrics, `db_busy` rate, connection count |
| S03-11 JDBC versus JPA | Same contract, side-by-side counters | Switching an ORM on a money path | Statement counts and flush behaviour (not collected locally, 17 section 8 item 54) |
| S03-12 PostgreSQL versus MongoDB variant (UNVERIFIED) | Transactional invariants, deliberate partial failure | A document store on a multi-record invariant | `mongoTransient` retries, WriteConflict rate, partial-failure reconciliation |

## 15. Signals: from local evidence to managed monitoring

| Local signal | Where it comes from | Managed counterpart (names VERIFY IN PROVIDER DOCS) |
|---|---|---|
| Pool active, idle, pending, total, max | `GET /admin/stats` (token) and Hikari metrics (names UNVERIFIED, check C-05) | Micrometer or OpenTelemetry metrics exported to the provider monitor |
| `attempts`, `committed`, `replayed`, `retries`, `exhausted`, `deadlocks`, `serializationFailures`, `versionConflicts`, `lockTimeouts`, `insufficientFunds`, `injectedFailures`, `mongoTransient` | `GET /admin/stats` | Same export; alarm on `exhausted` rate and any `deadlocks` with lock order `ID` |
| `db_busy`, `try_again`, `deadline_exceeded` rates | API error codes | Metrics from structured logs or the gateway |
| Active sessions, waiting sessions, blocking pids | `bash scripts/db.sh activity` and `locks` | Performance Insights database load; `pg_stat_activity` through a read-only role |
| Deadlock and lock-wait lines | `docker logs pocketbank-w03-db` (`log_lock_waits=on`) | Database log export and log-based metrics |
| Slow statements and plans | `bash scripts/db.sh plan`, `EXPLAIN (ANALYZE, BUFFERS)` | Slow query log, Query Performance Insight, `auto_explain` where supported |
| Books balanced | `GET /audit/reconciliation`, `bash scripts/db.sh invariants` | A scheduled reconciliation job with an alarm |
| Request correlation | `X-Request-Id` header | Trace id propagated through the gateway |

## 16. Interview framing

How to answer "how would you deploy this on AWS?" in two minutes: name the stateless application on containers behind a load balancer, a managed PostgreSQL with a standby in another zone, a pooler if the connection budget needs it, a secret store with KMS, read replicas only for statements, and telemetry; then say the points that distinguish a senior answer. (1) The database connection budget is the first thing that breaks when instances multiply: instances times pool, plus the rolling-update surge, must fit under `max_connections`. (2) The hot account is untouched by any of it; scaling out adds waiters, and the mitigations are design changes (split balances, batching), not instance size. (3) The guarded UPDATE, the lock order, the idempotency key and reconciliation are application correctness, not provided by RDS or Aurora. (4) Failover resets connections and may leave a commit unknown: retries need keys. (5) Timeouts must nest; the worst-case request of this service is about 25 s with the defaults, which must fit under the gateway timeout; 429 belongs at the edge, 503 at the service. (6) Transfers and idempotency reads stay on the primary; replicas serve statements. (7) The lab trigger is a guard, not an audit control: privileges, audit logs and immutable exports close that gap. (8) You have not deployed it: say what you verified locally (nothing in this repository was run yet) and what you would verify in staging (failover with transfers in flight, pooler behaviour, load at the real topology, a restore followed by reconciliation).
