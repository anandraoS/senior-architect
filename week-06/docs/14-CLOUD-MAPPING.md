# 14 - Cloud mapping (Week 06, PocketBank Architecture Lab)

Status: GENERATED / NOT EXECUTED. This document maps the Week 06 laboratory (the SAME account-transfer use case built four times as layered, clean, hexagonal and onion Spring Boot applications, behind one HTTP contract, with a persistence adapter that is either an in-process map or PostgreSQL) onto managed cloud services. No cloud account was used and nothing here was deployed, priced or measured. Every statement about a cloud product is an ESTIMATE based on general knowledge at generation time and is UNVERIFIED unless it is tied to [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md), which covers only AWS and Azure; all Google Cloud content here has no support from that file and is UNVERIFIED. Product names, defaults, limits and feature sets change: confirm each against current provider documentation before relying on it. Labels: ESTIMATE (a reasoned expectation), UNVERIFIED (not checked against documentation), ILLUSTRATIVE (an example with invented numbers), NOT REPRODUCED LOCALLY (a cloud property the laboratory cannot show). Known defects are cited as "17 section 8 item N". Everything in PocketBank is fictional: Asha Rao (`ACC-A`) and Bala Iyer (`ACC-B`), their balances and the transfers are simulated; no real bank, card, account number or credential exists anywhere in the project.

Related: [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [08-RUNBOOK.md](08-RUNBOOK.md), [09-SCENARIOS.md](09-SCENARIOS.md), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [15-LEADERSHIP.md](15-LEADERSHIP.md), [17-VERIFICATION.md](17-VERIFICATION.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [adr/ADR-003-layered-variant-and-its-honest-weaknesses.md](adr/ADR-003-layered-variant-and-its-honest-weaknesses.md), [adr/ADR-007-transaction-placement-per-variant.md](adr/ADR-007-transaction-placement-per-variant.md), [adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md](adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md), [adr/ADR-014-lab-endpoints-loopback-and-db-secret-handling.md](adr/ADR-014-lab-endpoints-loopback-and-db-secret-handling.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md).

## 1. What the laboratory is, and what it is not

Week 06 runs up to four Java 21 processes on one Mac, bound to 127.0.0.1: layered 20601, clean 20602, hexagonal 20603, onion 20604, and one PostgreSQL 16 container (Compose project `pocketbank-w06`, container `pocketbank-w06-db`) on 127.0.0.1:20605 that holds four schemas (`pb_layered`, `pb_clean`, `pb_hexagonal`, `pb_onion`) in one database. The "database" of the `memory` adapter is a set of maps behind one `ReentrantLock` with snapshot rollback (17 section 8 item 2). There is no TLS, no authentication on the API (17 section 8 item 5), no second instance of any variant, no load balancer, no network between an application and its database other than loopback, and no clock skew.

What the lab teaches is a code-structure question: where does the transaction live, which ring may import which, and how cheaply can the business rules be tested. What the cloud adds is topology: connection limits, failover that resets connections, secrets that rotate, gateways that retry. The lab does NOT show any throughput or latency difference between the four architectures, and neither does this document: all four share the same lock order (ascending account id) and the same SQL shape, so a difference observed in a cloud deployment would come from configuration (pool size, instance size, isolation, network), not from the architecture style (brief section 8).

Section 5 of [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md) (heading "What a single laptop can never validate") lists what no laptop lab can validate, and the last row of its shared-responsibility table states the point that matters most for a transfer service: managed services move operations, not correctness. A managed PostgreSQL does not make a transfer atomic; the transaction boundary in the code does, and a managed database does not make it idempotent; the unique key on `transfers.idempotency_key` and the replay logic do.

## 2. Element-by-element mapping

AWS and Azure columns follow the entries of [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md) where they exist (4.4 relational database, 4.9 API gateway and load balancer, 4.11 container orchestration, 4.12 identity, 4.13 secrets, 4.14 observability) and are otherwise ESTIMATE; the GCP column is UNVERIFIED throughout.

| PocketBank element | AWS (ESTIMATE) | Azure (ESTIMATE) | GCP (UNVERIFIED) | What carries over | What does not (NOT REPRODUCED LOCALLY) |
|---|---|---|---|---|---|
| One variant jar `pocketbank-<variant>.jar` started by `start.sh` | a container on ECS (Fargate or EC2) or a pod on EKS | Azure Container Apps or AKS | Cloud Run or GKE | the application is stateless once persistence is `jdbc`; the same image can run several replicas | autoscaling signal, rolling update, graceful shutdown with a transfer in flight (a transfer interrupted by SIGKILL is rolled back by the database; nothing in the lab tests it) |
| Four variants side by side on four ports | four services, or four task definitions behind one gateway with path routing | four container apps behind API Management or Application Gateway | four Cloud Run services behind a load balancer | a comparison deployment is possible: the contract is identical, so one smoke suite can target any of them | the lab never needs more than one variant in production; four deployments of the same use case is a teaching device, not a topology |
| `memory` persistence adapter (maps, global lock, snapshot rollback) | none: not a database substitute | none | none | the adapter shows that the inner rings do not know the store | everything a ledger needs: durability, multi-instance, restart (a restart forgets all transfers and idempotency keys, 17 section 8 item 2) |
| `jdbc` persistence adapter over `JdbcClient` and PostgreSQL 16 | RDS for PostgreSQL or Aurora PostgreSQL | Azure Database for PostgreSQL flexible server | Cloud SQL for PostgreSQL or AlloyDB | the SQL (ordered `FOR UPDATE`, unique key, sequence) runs unchanged on a managed PostgreSQL of the same major version (ESTIMATE) | backups and point-in-time recovery, multi-AZ failover, parameter groups, storage growth, patch windows |
| Connection pool of `spring-boot-starter-jdbc` (HikariCP by default, UNVERIFIED for Boot 4) | the same pool inside each task, optionally behind RDS Proxy | the same, optionally behind a connection pooler | the same, optionally behind a pooler | one pooled connection is held for the whole transfer transaction in every variant (the unit of work encloses the use case) | the managed database has a connection limit shared by every replica of every service (see [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), heading "Connection budget across replicas, workers and administrative headroom") |
| `SchemaInitializer` running `db/schema.sql` at start (`CREATE TABLE IF NOT EXISTS`) | a migration tool run from the pipeline (Flyway or Liquibase, NOT IMPLEMENTED here) with its own role | the same | the same | the DDL itself (constraints, checks, unique keys) is the real schema | an application that creates tables at start needs DDL rights; production roles should not have them. The initializer is a lab convenience (see [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md)) |
| One schema per variant selected by the JDBC URL parameter `currentSchema` | one database per service, or a schema per service in one instance | the same | the same | a variant cannot read another's tables in normal operation | one instance hosting four schemas is not four independent databases (17 section 8 item 9): a noisy neighbour or a mistaken URL crosses the boundary |
| Application role `pocketbank_app` (not superuser, owner of the four schemas) and the container superuser `pocketbank_admin` used only by Compose and the init script | an IAM-authenticated or secret-stored database user per service; the master user is never used by an application | Entra ID authentication or a secret-stored user | IAM database authentication or a secret-stored user | least privilege: the application never uses the admin identity | the role owns the schemas, which is more than a production role needs (DDL rights), see the row above |
| `PB_DB_PASSWORD` environment variable, generated per `db-up.sh` into `.run/db-password` (mode 600) | Secrets Manager (with a KMS key) injected into the task at start | Key Vault with a managed identity | Secret Manager with workload identity | the secret is injected at run time, never on a command line, never in a URL, never logged (C-18) | rotation, audit trail, access policy bound to a cloud identity; environment visibility to anyone who can inspect the container |
| `StartupChecks` (unknown persistence value, jdbc without password, non-loopback bind) | the same checks, plus a readiness probe that fails while the application refuses | the same | the same | fail fast with a message that names the variable, not its value | the loopback check has no meaning behind a load balancer: the boundary becomes network policy and identity (see the loopback row) |
| Loopback binding and `pocketbank.lab.enabled=false` | private subnets, security groups, no public address except the gateway | virtual network, network security groups | VPC, firewall rules | "not reachable from outside" | the boundary is now network policy and identity, not a bind address (17 section 8 item 5) |
| Lab endpoints `/lab/reset`, `/lab/failure`, `/lab/info` | NOT deployed; replaced by metrics, logs and traces (CloudWatch, X-Ray, OpenTelemetry) | Azure Monitor, Application Insights | Cloud Monitoring, Cloud Trace | `/lab/info` is a useful idea (an endpoint that states the variant, persistence and transaction placement): production keeps a build-info or version endpoint behind authentication | `/lab/reset` deletes all transfers and ledger lines and must never exist in production; there is no token on these endpoints (17 section 8 item 5) |
| `GET /actuator/health` | load balancer target health check, ECS or EKS probe | Application Gateway probe, container probes | load balancer health check, Cloud Run startup probe | the endpoint answers 200 `{"status":"UP"}` | health here is liveness only: it says nothing about database reachability or pool exhaustion (ESTIMATE; verify what Boot 4 reports for a jdbc variant on the Mac) |
| Idempotency key header and `transfers.idempotency_key` unique | the same constraint in RDS or Aurora; an API-level idempotency layer is a different design | the same | the same | the claim is a unique key shared by every replica; a second replica sees the first replica's key | key retention: keys never expire and are not scoped by caller (17 section 8 item 4); in production expiry, size and scope are policy decisions |
| Ordered row locks (`SELECT ... WHERE id IN (?, ?) ORDER BY id FOR UPDATE`) | the same statement on RDS or Aurora (ESTIMATE) | the same | the same | opposite transfers lock in the same order and cannot deadlock across replicas as well as inside one JVM | lock wait timeouts, statement timeouts and failover mid-transaction are not exercised; no variant retries a serialization failure (17 section 8 item 10) |
| Shared black-box contract suite `ContractSuite` (run once per variant as `VariantContractTest`) | a smoke or acceptance stage in the pipeline pointed at a staging URL (CodeBuild, CodePipeline or GitHub Actions) | Azure Pipelines or GitHub Actions | Cloud Build or GitHub Actions | the suite talks only HTTP, so it can run against a deployed environment if lab mode is on there, which it must NOT be in production | the suite calls `/lab/reset` in `@BeforeEach`: it can only run against an environment where that is allowed |
| ArchUnit tests (`ArchitectureTest`, `ArchitectureViolationProbeTest`) and the Compare tool | a build-stage step that fails the pipeline | the same | the same | the architecture rules run on class files in any CI with Maven and a JDK | CI caching, build time, the policy for who may change a rule (see [15-LEADERSHIP.md](15-LEADERSHIP.md)) |
| `scripts/*.sh`, `scenarios/*.sh` | pipeline stages, deployment jobs, smoke tests | the same | the same | scenarios become smoke tests and drills in a staging environment | the scripts target macOS and are not expected to work under Windows (17 section 8 item 21); environments, approvals and change records do not exist locally |
| Docker Compose `compose.yaml` (127.0.0.1:20605, `mem_limit: 512m`) | not deployed; a managed instance replaces it | the same | the same | the PostgreSQL major version (16) | nothing about Compose's volume or init behaviour is validated (17 section 8 item 21, C-10) |

Nothing in the table claims that a product "supports" a feature in a specific configuration. The cell text is a reading list for a design review, not a verified compatibility statement.

## 3. Reference architectures

### 3.1 The laboratory (local, SIMULATED)

```mermaid
flowchart LR
  T["curl, scripts and contract suite (127.0.0.1)"] --> L["layered JVM 20601 (jdbc only)"]
  T --> C["clean JVM 20602 (memory or jdbc)"]
  T --> H["hexagonal JVM 20603 (memory or jdbc)"]
  T --> O["onion JVM 20604 (memory or jdbc)"]
  L --> P["PostgreSQL 16, container pocketbank-w06-db, port 20605, schema pb_layered (SIMULATED production)"]
  C -.->|"persistence=jdbc"| P2["schema pb_clean"]
  H -.->|"persistence=jdbc"| P3["schema pb_hexagonal"]
  O -.->|"persistence=jdbc"| P4["schema pb_onion"]
  C -->|"persistence=memory (default)"| M1["in-process maps, global lock, snapshot rollback"]
  H -->|"persistence=memory (default)"| M2["in-process maps"]
  O -->|"persistence=memory (default)"| M3["in-process maps"]
  P --- P2
  P --- P3
  P --- P4
```

The four schemas live in one database, so P, P2, P3 and P4 are the same container drawn four times. The diagram is a lab layout, not a recommendation.

### 3.2 A production-shaped deployment of ONE variant (ESTIMATE, UNVERIFIED, NOT BUILT)

```mermaid
flowchart LR
  U["Mobile and web clients"] --> E["Edge: WAF and API gateway (ESTIMATE)"]
  E --> G["Transfer service replicas (several, stateless, any one variant, persistence=jdbc)"]
  G --> X["Connection pooler or proxy (ESTIMATE)"]
  X --> D["Managed PostgreSQL primary: accounts, transfers (unique idempotency key), ledger (ESTIMATE)"]
  D --> R["Standby in another zone (ESTIMATE)"]
  G --> OB["Outbox table in the same transaction (NOT BUILT, see 21)"]
  OB --> Q["Broker topics for transfer events"]
  Q --> N["Notification and statement consumers (idempotent)"]
  K["Secret store and key management"] -.-> G
  M["Metrics, logs, traces, alerts (managed)"] -.-> G
  S["Pipeline: build, architecture tests, contract suite, deploy"] -.-> G
```

The invariants that the lab keeps in Java and SQL stay where they are: one transaction around the whole transfer, ordered row locks, a unique key for the idempotency claim. What changes is everything around them: the database is managed and can fail over, the secret comes from a store, the lab surface is absent, and the architecture rules run in the pipeline so that a review does not have to find a repository call in a controller by eye.

### 3.3 A transfer when the database fails over mid-request (ESTIMATE)

```mermaid
sequenceDiagram
  participant C as "Client"
  participant G as "Gateway"
  participant S as "Transfer service"
  participant D as "Managed PostgreSQL"
  C->>G: "POST /api/v1/transfers, Idempotency-Key K"
  G->>S: "forward"
  S->>D: "BEGIN; lock A and B in id order; insert transfer; update balances; insert ledger"
  D--xS: "connection reset during failover (before COMMIT)"
  S-->>G: "500 transfer_failed (the transaction cannot have committed)"
  G-->>C: "500"
  C->>G: "retry, same Idempotency-Key K"
  G->>S: "forward"
  S->>D: "new transaction: key K unknown, apply once"
  D-->>S: "COMMIT"
  S-->>C: "201 (or 200 replay if the first attempt had in fact committed)"
```

The reset before COMMIT cannot leave a half-applied transfer because the work is one transaction. A reset AFTER the database committed but before the client received the answer is the dangerous case: the client retries with the same key and receives 200 with `Idempotent-Replay: true`, which is exactly what the replay logic is for. NOT REPRODUCED LOCALLY: none of the 12 scenarios kills a connection; `AFTER_CREDIT` throws before the commit, which is a different failure (it tests the rollback path, not the commit-acknowledged-lost path).

## 4. Settings that change behaviour in the cloud

All defaults are ESTIMATE or UNVERIFIED; the point is which setting exists and what it does to a transfer, not its value.

| Setting | Where | Why it matters for Week 06 concepts |
|---|---|---|
| database connection limit and pool size per replica | database and each service | every variant holds one connection for the whole transfer unit; the maximum concurrent transfers per replica is bounded by the pool, whatever the architecture. Replicas times pool size must stay below the database limit minus administrative headroom (CAPACITY_MODEL connection budget) |
| default transaction isolation | database or session | the variants use READ COMMITTED (PostgreSQL's default) with row locks, except audit reads which use REPEATABLE READ read-only transactions in layered, hexagonal and onion and one READ COMMITTED unit in clean (17 section 8 items 10 and 19). A managed service that changes the default changes the audit semantics, not the transfer rules |
| statement timeout and lock timeout | database role or session | a transfer waiting for a row lock behind a stuck transaction would wait forever by default; with a timeout it fails and the unit rolls back, which the variants map to 500 `transfer_failed` (any unexpected exception) |
| gateway or client retries on POST | gateway, mesh, SDK | an automatic retry of `POST /transfers` is safe only because of `Idempotency-Key`; a client that generates a new key per retry defeats the replay and can move money twice. The contract is documented in [01-REQUIREMENTS.md](01-REQUIREMENTS.md) |
| gateway timeout versus service work | gateway | a gateway that times out before the database commits produces an unknown outcome created by the platform: the client sees a timeout for a transfer that later commits; only the idempotency key makes the retry safe |
| managed failover connection reset | database | in-flight transactions are lost; the connection pool must evict dead connections and the service must answer 500 and let the client retry (section 3.3) |
| sequence behaviour | database | `transfer_seq` is not transactional: a rolled-back transfer leaves a gap in `TRF-` numbers on jdbc, while `memory` gives the number back (17 section 8 item 18). Downstream consumers must not assume gap-free ids |
| read replicas | database | a read replica serves `GET /accounts/{id}` and `/ledger` with replication lag; a client that transfers and immediately reads may see the old balance (Week 14 topic). The lab has no replica; the contract's "read your own write" tests assume the primary |
| DDL at application start | service role | the lab's `SchemaInitializer` needs `CREATE` rights; a production role should only have DML. Move the DDL to a migration job |
| log and trace sampling | observability | never log request bodies containing account ids with amounts at a verbosity that copies them to a log store; error bodies already show no exception class or stack (contract) |
| autoscaling signal | orchestrator | a transfer service spends its time waiting on the database, so CPU is a poor signal; in-flight requests and pool wait time are better (ESTIMATE; see [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md)) |
| JVM heap and container memory limit | orchestrator | `start.sh` uses `-Xmx256m` by default; a container limit lower than the heap plus metaspace and thread stacks gets the process OOM-killed. The memory adapter's snapshot copies all state per transfer (O(state)); it is wrong for load (17 section 8 item 2) |

## 5. Does the architecture style change the cloud deployment?

Short answer, PREDICTED: no, not the shape of the deployment, and not the capacity. A layered, clean, hexagonal or onion variant is one jar, one HTTP port, one pooled connection per in-flight transfer and the same SQL. The differences the cloud can see are indirect:

| Question | layered | clean | hexagonal | onion | Reasoning (and what would make it wrong) |
|---|---|---|---|---|---|
| Can it run in a cloud environment with no database for a preview environment? | no: jdbc only, refuses `memory` at start (ADR-003, 17 section 8 item 23) | yes, `pocketbank.persistence=memory` | yes | yes | follows from the code; a preview environment on `memory` is still single-replica and forgets everything |
| Where is the transaction mechanism that must match the database client? | `@Transactional` on the service layer, proxied by Spring | `SpringTransactionBoundary` (a `TransactionTemplate`) in the outermost ring | `TransactionalTransferUseCase` decorator and `SpringTransactionExecutor` in `bootstrap` | `SpringUnitOfWork` in `infrastructure.config` | all four use the same JDBC transaction manager of the same data source; moving to another transaction manager (for example a different client library) touches one outer-ring class in clean, hexagonal and onion and the annotation semantics in layered (ESTIMATE) |
| How many classes must change to move from PostgreSQL to another relational database? | the three repositories, the schema script, and possibly SQL in the service layer's assumptions | the four jdbc gateways, the initializer and the schema | the four jdbc adapters, the initializer and the schema | the four jdbc repositories, `JdbcSql`, the initializer and the schema | PREDICTED to be similar in file count; the inner rings of clean, hexagonal and onion do not change, layered's service does not import SQL types either, but its repositories are concrete classes it names directly |
| Can a contract smoke test run unchanged against any of them in staging? | yes | yes | yes | yes | the contract is one document; message texts differ on purpose and are not compared (17 section 8 item 6); parity gaps the contract does not test are listed in 17 section 8 item 20 |
| Which one is cheapest to run? | not decidable here | not decidable here | not decidable here | not decidable here | any answer would be a configuration effect (heap, pool, instance size); no throughput or latency number was measured (brief section 8) |

Where architecture does matter operationally is the pipeline: the ArchUnit tests and the Compare tool are the controls that keep the deployed code in the shape the design promised. [15-LEADERSHIP.md](15-LEADERSHIP.md) explains how to make them a gate rather than a suggestion, and [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) shows what happens when a rule silently checks nothing.

## 6. How failures differ locally and in the cloud

| Failure | Local lab | Cloud (ESTIMATE) | Consequence for the design |
|---|---|---|---|
| Injected failure in the middle of a transfer (`AFTER_DEBIT`, `AFTER_CREDIT`) | a deliberate `RuntimeException` thrown after a known step; the rollback is exercised on memory (snapshot) and on a real PostgreSQL | a real failure is any of: pool timeout, lock timeout, a killed instance, a reset connection, an out-of-memory error | the same code path: an exception leaves the unit of work, the unit rolls back, the client sees 500 `transfer_failed`. The lab proves the path, not its frequency |
| A crash between COMMIT and the HTTP response | not simulated (`AFTER_CREDIT` is before COMMIT) | possible at any time | the client retries with the same key and must receive the stored transfer with `Idempotent-Replay: true` (S06-03 proves the replay semantics, not the crash) |
| Two replicas receive the same key at once | not simulated (one JVM per variant); S06-07 burst 2 sends ten parallel same-key requests to ONE JVM over jdbc | normal during client retries | the unique key on `idempotency_key` is the arbiter across replicas; the loser re-reads in a new transaction (layered in the controller, the others inside the use case or its decorator) |
| Deadlock between opposite transfers | prevented by ascending id lock order; S06-07 burst 1 | prevented by the same order | unchanged by the cloud; a different statement order in a new adapter would reintroduce it |
| Database restart | `bash scripts/db-down.sh` then `db-up.sh`; S06-05 restarts a variant (not the database) and checks the data survives | managed failover with a connection reset | the pool must recover; no variant has a retry for connection errors (a 500, then a client retry) |
| Secret leak | the password is in `.run/db-password` (mode 600) and the environment of the JVM and the container | secret store with rotation | a heap dump or process listing can expose the environment: treat it as sensitive ([12-SECURITY.md](12-SECURITY.md)) |
| Misconfiguration | `StartupChecks` refuses unknown persistence values and jdbc without a password (S06-11) | the same, plus a failing readiness probe | fail fast is preserved, and the message names the variable, not its value |

## 7. Cost worksheet (structure only, no figures)

Fill the right-hand column yourself; this file prints no prices. ASSUMPTION: one service, one managed PostgreSQL, one environment.

| Line | Driver | Notes |
|---|---|---|
| Compute | replicas times instance size times hours | all four architecture styles are PREDICTED to need the same size; measure heap and CPU on your own load before sizing |
| Database instance | instance class, storage, backup retention, standby | the dominant line for a ledger service (ESTIMATE) |
| Database I/O and storage growth | rows per transfer: one `transfers` row and two `ledger_entries` rows | ledger rows are never deleted by the application (17 section 8 item 12 notes the ledger is not protected against updates) |
| Connection pooler | number of services, connection count | needed when replicas times pool size exceeds the database limit |
| Secret store | number of secrets and API calls | small |
| Observability | log volume, metric cardinality, trace sampling | do not label metrics by account id |
| Pipeline | build minutes per commit | four variants times (compile plus `mvn test`) is the only place where "four architectures" multiplies a cost; a real product has one |
| Network | gateway requests, data transfer | per request, independent of the architecture |
| People | review time, onboarding time | see [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) for an ILLUSTRATIVE model; this is where architecture style changes cost most |

## 8. Migration checklist (laboratory to a cloud pilot)

1. Pick ONE variant. Decide by the criteria in [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) and [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), not by liking.
2. Remove the lab: keep `pocketbank.lab.enabled=false` (the default), and in a real build drop the lab controller and the fault seam implementation from the deployable (the seam interface can stay; ADR-011).
3. Replace the schema initializer with a migration job and a DML-only application role.
4. Put the database password in a secret store; inject it as `PB_DB_PASSWORD` at start, or move to workload identity.
5. Add authentication and authorisation (17 section 8 item 5); today anyone who reaches the port can move money between the fixture accounts.
6. Decide idempotency key retention, scope and size (17 section 8 item 4).
7. Add timeouts: client, gateway, statement and lock timeouts that nest (gateway timeout longer than the work it fronts).
8. Add the architecture tests and the Compare tool to the pipeline as gates (see the leadership document).
9. Run the contract suite against staging with lab mode on in staging only, behind network policy.
10. Add the missing runtime pieces that the lab omits: durable ledger protections, an outbox for transfer events, reconciliation ([21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md)).

## 9. Scenario-to-cloud map

| Scenario | Local proof | What a cloud rehearsal would add |
|---|---|---|
| S06-01 standard transfer on all four | 90000/110000, balanced audit, one DEBIT and one CREDIT | the same assertions as a post-deploy smoke test |
| S06-02 rollback on injected failure | memory snapshot and real PostgreSQL rollback | a kill -9 of the process mid-transfer (not scripted) |
| S06-03 idempotency parity | replay returns the stored body with `Idempotent-Replay: true` | replay across two replicas |
| S06-04 validation parity | 34 invalid requests, same status and code everywhere | the gateway's own rejections (size, media type) differ from the application's error body |
| S06-05 PostgreSQL run | real rollback, restart keeps data | failover, backup restore |
| S06-06 persistence swap | memory then jdbc give one signature; layered refuses memory | schema migration while old and new versions run |
| S06-07 concurrency | 20 parallel opposite transfers, 10 parallel same-key requests | several replicas and a small pool |
| S06-08 architecture rules | ArchUnit rules and probes | the same as a pipeline gate |
| S06-09 domain without Spring | plain tests and `inner_spring_imports` | the same as a pipeline report |
| S06-10 transaction placement | `/lab/info` text and `transactional_sites` | the same as an architecture review artefact |
| S06-11 startup refusal | unknown persistence value, no password, lab off, loopback | readiness probe behaviour |
| S06-12 offline suite | totals and skipped counts | the same as the unit stage of a pipeline |

## 10. Signals to watch in the cloud

| Signal | Why | Source |
|---|---|---|
| 5xx rate of `POST /transfers` split by error `transfer_failed` | unexpected exceptions after a rollback (an injected failure never occurs in production) | access log and application log |
| database connection pool wait time and active connections | the pool is the capacity limit of every variant | pool metrics (names UNVERIFIED for Boot 4) |
| lock wait time on `accounts` rows | hot accounts serialise transfers | database statistics |
| deadlock count | should stay at zero with ordered locks | database logs |
| rate of 200 replays (header `Idempotent-Replay: true`) | client retry behaviour and gateway timeouts | access log |
| rate of 422 `idempotency_key_reused` | clients that reuse keys across different requests | application metrics |
| `GET /audit/summary` `balanced` | conservation of money and `ledgerEntries == 2 * transfers`; exact only while no transfer runs (17 section 8 item 19) | scheduled audit job |
| gaps in `TRF-` ids | expected after rollbacks on jdbc (item 18); a large number means many failures | database |
| architecture test pass rate in CI | rule drift | pipeline |

## 11. Interview framing

"The architecture style is a code-structure decision with an operational footprint of almost zero: the same jar, the same SQL, the same pool. I would choose the style by how often the rules change and how fast the rules must be tested without the framework, and I would spend the cloud money and attention on the things the style cannot fix: durability, failover, idempotency retention, authentication and observability. I would not claim that one style is faster, because the lab says nothing about throughput and the variants share their lock order and SQL."

## 12. What is deliberately not claimed

- No claim that any cloud product behaves as described; every row is ESTIMATE or UNVERIFIED.
- No throughput, latency, cost or capacity number for any variant; the lab measured nothing, and the Compare tool counts code, not speed.
- No claim that `memory` is suitable for anything but tests and the lab.
- No claim that a managed PostgreSQL makes the transfer correct; correctness is the transaction boundary, the ordered locks, the unique key and the replay logic in the code.
- No claim that the four-variant layout is a production topology; it is a teaching device.
