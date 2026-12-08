# Architecture Catalog - Senior Architect Masterclass

This is the repository-wide index of architecture styles, design patterns, technologies and Java platform topics, and of the week in which each one is demonstrated. It satisfies spec section 9 (root index) and section 7A.E (the catalogue must list every comparison variant, scenario ID, ADR, migration drill, load profile and the five additional documents per week).

Everything in this curriculum is an educational simulation of a fictional business. No real company, client, employer system or real data is represented. All money is simulated. All data is synthetic.

## 1. How to use this catalogue

1. Find the topic you want to study or defend (a style, a pattern, a technology, a JVM feature) in sections 6 to 9.
2. Read the "Week" column. The week folder `week-NN` (relative to the repository root `senior-architect/`) holds everything for that week: source, scripts, scenarios and the 22 numbered documents plus `adr/`.
3. For the comparison variants of that week, open `docs/18-TECHNOLOGY-COMPARISONS.md` inside the week folder. For the decision defence, open `docs/22-DECISION-DEFENSE.md`. For failures and incidents, open `docs/09-SCENARIOS.md` and `docs/20-INCIDENTS-AND-RCA.md`.
4. For cross-week technology choices, read [TECHNOLOGY_DECISION_MATRIX.md](TECHNOLOGY_DECISION_MATRIX.md). For capacity reasoning (Little's Law, connection budgets, the million-user model), read [CAPACITY_MODEL.md](CAPACITY_MODEL.md). For the requirement-to-evidence audit, read [SCENARIO_COVERAGE.md](SCENARIO_COVERAGE.md). For generation progress, read [GENERATION_MANIFEST.md](GENERATION_MANIFEST.md). For the cloud service to local substitute map, read [CLOUD_EQUIVALENCE.md](CLOUD_EQUIVALENCE.md).
5. Do not trust a status cell more than its label. A row is only "executed" after you run the project on your personal machine and record evidence in that week's `docs/17-VERIFICATION.md`.

Conventions used in this file:

- Shell commands in prose are run from the repository root `senior-architect/`.
- Links to a week use a relative form such as `../week-01/README.md`. A week folder name is converted from plain text to a link when that week is generated (see section 11).
- `docs/NN-NAME.md` always means a file inside the week folder being discussed.

## 2. Status vocabulary

| Status | Meaning |
|---|---|
| pending | Not generated yet. No files exist for the week. |
| GENERATED / NOT EXECUTED | Source, scripts and documents were written as text. Nothing has been built or run. No test pass is claimed. |
| statically reviewed | A consistency review was done by reading only (no execution). |
| executed | You ran it on the personal machine and recorded evidence in `docs/17-VERIFICATION.md`. |

Numbers in any document are labelled ILLUSTRATIVE (worked example), PREDICTED (derived from a model, unmeasured) or NOT EXECUTED (measurement slot left blank). Measured values appear only after execution.

## 3. The 24-week map

Phases of the curriculum (each week is an independent project; no week depends on another week's running services):

```mermaid
flowchart LR
    A["Foundations<br/>W01 to W04"] --> B["Design<br/>W05 to W07"]
    B --> C["Data and events<br/>W08 to W11"]
    C --> D["Resilience and scale<br/>W12 to W16"]
    D --> E["Platform and operations<br/>W17 to W20"]
    E --> F["Enterprise and leadership<br/>W21 to W24"]
```

| Week | Folder | App (fictional) | One-line description | Comparison labs (spec 7A.C) | Status |
|---|---|---|---|---|---|
| 01 | `week-01` ([link](../week-01/README.md)) | BookNest | Online bookstore performance lab: JVM internals, GC, profiling, collections, complexity | ArrayList vs HashMap lookup; G1 vs ZGC with bounded heap; JFR allocation and CPU profiling; controlled OOM in a disposable JVM; bounded vs leaky cache; linear scan vs inverted index | GENERATED / NOT EXECUTED |
| 02 | `week-02` | PhoneRush | Smartphone flash-sale reservation: 10 buyers, 3 phones, atomic stock, virtual threads, HikariCP | Platform vs virtual threads on the same JDBC workload; bounded vs unbounded admission; HikariCP pool sizes 2/5/10; slow SQL and pool timeout; synchronized pinning; context propagation and cancellation; atomic update vs unsafe read-modify-write | pending |
| 03 | `week-03` | PocketBank | Fictional retail banking: ACID, MVCC, isolation, locking, ledger reconciliation | JDBC vs JPA; indexed vs unindexed queries; isolation levels; optimistic vs pessimistic locking; PostgreSQL vs MongoDB replica-set transfer variant | pending |
| 04 | `week-04` | ParcelPath | Parcel tracking API: DNS, TCP, TLS, HTTP/1.1 and HTTP/2, REST, gRPC, pagination, contracts | REST vs gRPC; Spring MVC (platform and virtual threads) vs WebFlux with a genuinely nonblocking dependency; slow downstream, deadlines, cancellation, serialization overhead | pending |
| 05 | `week-05` | PayPlay | Simulated payment gateway: SOLID, GRASP and GoF patterns, idempotency, unknown payment state | Conditional-branching baseline vs Strategy/Factory/Adapter; synchronous vs asynchronous simulated confirmation | pending |
| 06 | `week-06` | PocketBank Architecture Lab | Same transfer use case in four independent applications | Layered vs Clean vs Hexagonal vs Onion; persistence adapter swap; domain tested without Spring | pending |
| 07 | `week-07` | OrderTown | Modular online shop: DDD, bounded contexts, domain events, Spring Modulith where compatible | Modular monolith vs tightly coupled baseline; extraction of one module into a separate service | pending |
| 08 | `week-08` | CoinLedger | Event-sourced loyalty wallet: CQRS, projections, snapshots, schema evolution | CRUD ledger vs CQRS/event sourcing; replay, projection lag, duplicates, snapshots | pending |
| 09 | `week-09` | MarketSquare | Multi-service marketplace: gateway, discovery, database per service, BFF, Angular checkout | Monolith vs microservices for one workflow; REST synchronous calls vs asynchronous events | pending |
| 10 | `week-10` | TripCart | Travel package booking: sagas, outbox and inbox, compensation, reconciliation | Saga orchestration vs choreography | pending |
| 11 | `week-11` | NotifyHub | Order notification delivery over Kafka and RabbitMQ in separate profiles | Kafka vs RabbitMQ on the same workload | pending |
| 12 | `week-12` | FoodDash | Restaurant delivery checkout with injected faults: resilience controls | No resilience vs timeouts, retry, circuit breaker, bulkhead, rate limiting, load shedding | pending |
| 13 | `week-13` | ShopShelf | High-traffic catalogue: caching, Redis, reverse proxy, stateless replicas | PostgreSQL vs MongoDB catalogue; PostgreSQL full-text vs optional OpenSearch; no cache vs Caffeine vs Redis | pending |
| 14 | `week-14` | WarehouseGrid | Regional inventory: replication, sharding, consistent hashing, CAP/PACELC | Single PostgreSQL vs read replica vs application sharding; bounded Cassandra variant for stock event history | pending |
| 15 | `week-15` | MegaSale | Nationwide flash sale: capacity model, admission control, virtual waiting room | Single instance vs multiple local replicas; cache vs no cache; admission queue vs direct checkout | pending |
| 16 | `week-16` | SeatSprint | Cinema seat booking: leases, fencing tokens, database-enforced correctness | Optimistic vs pessimistic locking vs atomic conditional update; lock lease expiry and fencing | pending |
| 17 | `week-17` | ParcelPath Deploy | Containerised tracking API: Docker, Compose, Kubernetes probes and limits | Docker Compose vs local kind or k3d | pending |
| 18 | `week-18` | ReleaseRail | Local delivery pipeline: CI/CD, immutable artifacts, deployment slots, migrations | Rolling vs blue-green vs canary routing; incompatible schema vs expand-contract migration | pending |
| 19 | `week-19` | ClinicDesk | Fictional appointment portal: OAuth2/OIDC, Keycloak, RBAC/ABAC, tenant isolation | Server-side session vs JWT | pending |
| 20 | `week-20` | StockWatch | Observability and disaster recovery: telemetry, SLOs, backup and restore, RPO/RTO | Logs-only vs metrics and traces | pending |
| 21 | `week-21` | LegacyMart | Legacy order migration behind a facade: strangler fig, reconciliation, governance | Strangler migration vs big-bang risk analysis; relational-to-document catalogue migration | pending |
| 22 | `week-22` | DeskFlow | Multi-tenant helpdesk SaaS: tenancy models, quotas, noisy neighbour, cost model | Shared-table vs schema-per-tenant vs database-per-tenant | pending |
| 23 | `week-23` | CourierOps | Technical leadership rescue: flawed service, review, ADRs, incident leadership | Competing architecture proposals compared with measured evidence from a bounded courier API lab | pending |
| 24 | `week-24` | OpenBazaar Lab | Enterprise commerce capstone integrating modular and distributed architecture | Modular vs distributed deployment; integrated pattern defence | pending |

Per-week documentation set (identical for every week, spec sections 5 and 7A.B): `README.md`, `docs/01-REQUIREMENTS.md` through `docs/17-VERIFICATION.md`, plus the five additional documents `docs/18-TECHNOLOGY-COMPARISONS.md`, `docs/19-CAPACITY-PLANNING.md`, `docs/20-INCIDENTS-AND-RCA.md`, `docs/21-MIGRATION-AND-EVOLUTION.md`, `docs/22-DECISION-DEFENSE.md`, and the folder `docs/adr/`. Each week also holds `scripts/`, `scenarios/`, source and tests.

## 4. Generated week: Week 01 facts

Week 01 is the only generated week. Its status is GENERATED / NOT EXECUTED: no build, test, scenario or benchmark has been run, and no performance number from it exists yet.

| Fact | Value |
|---|---|
| App | BookNest, online bookstore performance lab (fictional) |
| Folder | `week-01` ([README](../week-01/README.md)) |
| Port | 20101 (localhost only) |
| Scenario IDs | S01-01 to S01-10 (ten scenarios; per-ID detail in `docs/09-SCENARIOS.md`) |
| ADRs | ADR-001 to ADR-013 (thirteen decisions, in `docs/adr/`) |
| Fixture (spec 4A) | 10,000 synthetic books, 100 synthetic customers; `GET /books`, `GET /recommendations`, CSV catalogue import |
| Acceptance (spec 4A) | Identical search results across implementations; bounded cache size verified; GC logs and JFR captured |
| Execution status | NOT EXECUTED |

Comparison labs in Week 01:

| Lab | What is compared | Result status |
|---|---|---|
| ArrayList vs HashMap lookup | Sequential scan of a list against hashed key lookup, for the access pattern each suits | NOT EXECUTED |
| G1 vs ZGC with bounded heap | Same workload and fixed heap under each collector; pauses and throughput | NOT EXECUTED |
| JFR allocation and CPU profiling | Allocation pressure and CPU hotspot found with Java Flight Recorder | NOT EXECUTED |
| Controlled OOM in a disposable JVM | Memory exhaustion in a separate, bounded, throwaway JVM process | NOT EXECUTED |
| Bounded vs leaky cache | Size-capped cache against a cache that intentionally retains objects | NOT EXECUTED |
| Linear scan vs inverted index | Inefficient search against indexed lookup, results required to be identical | NOT EXECUTED |

Spec section 4 also requires for Week 01: thread dump capture and JFR analysis, covered by the scenario set above.

## 5. Additional system-design cases (fictional)

Spec section 4 requires independent fictional design exercises in weeks 13 to 16 and 21 to 24. Each case provides requirements, APIs, data model, estimates, diagrams, bottlenecks and failure handling, plus a small runnable demonstration only where the case introduces a concept the main project does not cover. None reproduces a global-scale service locally. None uses office projects or real client data.

The spec fixes the week ranges, not the exact week of each case. The allocation below is the curriculum's proposed placement, chosen so each case lands next to the concept it stresses. It can be revised by recording the change in `GENERATION_MANIFEST.md`.

| Case | Domain (fictional) | Week | Why it sits there | Concept stressed | Status |
|---|---|---|---|---|---|
| ShortLink | URL shortening | `week-13` | Read-heavy lookups beside the catalogue cache work | Key generation, cache-aside, hot keys, redirect latency | pending |
| FindFast | Search and autocomplete | `week-13` | Pairs with PostgreSQL full-text vs optional OpenSearch | Inverted index, prefix queries, relevance, index freshness | pending |
| ChatLoop | Chat | `week-14` | Partitioning by conversation key beside sharding | Per-conversation ordering, fan-out, delivery acknowledgement, presence staleness | pending |
| RideGrid | Ride matching | `week-14` | Geographic partitioning beside regional shards | Spatial partitioning, matching under contention, hot cells | pending |
| StreamBox | Video streaming | `week-15` | Bandwidth and capacity model beside MegaSale | Egress and storage estimates, CDN concepts, adaptive bitrate (conceptual) | pending |
| PocketBank ledger case | Double-entry ledger | `week-16` | Idempotency and unique constraints beside seat booking | Idempotent postings, unique constraints, reconciliation, invariant under retries | pending |
| ClaimDemo | Synthetic insurance claims | `week-21` | A long-running workflow to migrate behind a facade | State machine, audit trail, integration patterns, phased ownership transfer | pending |
| FileNest | File storage | `week-22` | Per-tenant quota and storage cost beside tenancy models | Chunking, object-store semantics, quotas, tenant-scoped keys, cost model | pending |
| NotifyHub design case | Notifications at scale | `week-23` | Delivery risk and incident review exercise | Fan-out, retry policy, rate limits per channel, delivery risk register | pending |

Week 24 introduces no new case; it uses the capstone defence to revisit all nine. The NotifyHub design case is a separate paper exercise from the Week 11 NotifyHub application; they share only the fictional name.

## 6. Architecture styles

| Style | Core idea | Week(s) | Where it appears | Status |
|---|---|---|---|---|
| Layered (n-tier) | Presentation, service, data layers with downward dependencies | `week-02`, `week-06` | PhoneRush service layering; layered variant of PocketBank Architecture Lab | pending |
| Clean architecture | Use cases and entities at the centre; dependencies point inward | `week-06` | Clean variant, same transfer contract | pending |
| Hexagonal (ports and adapters) | Domain exposes ports; adapters implement them for DB, web, messaging | `week-06` | Hexagonal variant; persistence adapter swapped for in-memory | pending |
| Onion architecture | Concentric layers around a domain model; inward-only dependencies | `week-06` | Onion variant; ArchUnit rules | pending |
| Client-server and request-response | Clients call servers over negotiated protocols | `week-04` | ParcelPath REST and gRPC | pending |
| Relational data architecture | Constraints, transactions, MVCC, indexes as the integrity base | `week-03` | PocketBank ledger | pending |
| Tightly coupled baseline (anti-pattern) | Deliberate coupling used as a measured contrast | `week-05`, `week-07` | Flawed baselines isolated from correct code | pending |
| Modular monolith | One deployable with enforced module boundaries | `week-07`, `week-24` | OrderTown modules; Spring Modulith where compatible; capstone modular deployment | pending |
| Domain-driven design (tactical and strategic) | Aggregates, value objects, bounded contexts, domain events | `week-07` | OrderTown | pending |
| Event-driven architecture | State changes published as events and consumed asynchronously | `week-08`, `week-10`, `week-11` | CoinLedger events; TripCart choreography; NotifyHub | pending |
| CQRS | Separate write model and read model | `week-08` | CoinLedger projections | pending |
| Event sourcing | State derived from an immutable event log | `week-08` | CoinLedger replay, snapshots, schema evolution | pending |
| Microservices | Independently deployable services with owned data | `week-09`, `week-24` | MarketSquare; distributed capstone deployment | pending |
| API gateway and BFF | Single entry point and per-client back end | `week-09`, `week-24` | Gateway routing; Angular checkout BFF | pending |
| Saga (orchestration) | Central coordinator drives steps and compensations | `week-10` | TripCart orchestrator | pending |
| Saga (choreography) | Services react to each other's events | `week-10` | TripCart choreography variant | pending |
| Transactional outbox and inbox | Atomic write of state and event; idempotent consumption | `week-10`, `week-24` | TripCart; capstone crash recovery | pending |
| Message-broker architecture | Kafka log and RabbitMQ queue semantics compared | `week-11` | NotifyHub profiles | pending |
| Resilient service architecture | Isolation and degradation under dependency failure | `week-12` | FoodDash | pending |
| Cache-fronted read architecture | Cache and reverse proxy absorb read load | `week-13` | ShopShelf | pending |
| Stateless replicated services | Interchangeable replicas behind a load balancer | `week-13`, `week-15`, `week-17` | ShopShelf; MegaSale replicas; ParcelPath Deploy | pending |
| Replication (read replicas) | Copies of data for read scaling and failover | `week-14` | WarehouseGrid replica lag and read-your-writes | pending |
| Sharding and partitioning | Data split by key across nodes | `week-14` | WarehouseGrid shard routing, hot shard, rebalance | pending |
| Admission control and virtual waiting room | Bounded entry ahead of scarce capacity | `week-15` | MegaSale | pending |
| Distributed coordination (leases, fencing) | Time-bounded ownership with monotonic tokens | `week-16` | SeatSprint | pending |
| Database-enforced correctness | The database constraint is the authoritative invariant | `week-02`, `week-16` | PhoneRush atomic update; SeatSprint unique constraints | pending |
| Containerised and orchestrated deployment | Containers with probes, limits and scheduling | `week-17` | Compose and kind or k3d | pending |
| Progressive delivery (rolling, blue-green, canary) | Controlled exposure of new versions | `week-18` | ReleaseRail deployment slots | pending |
| Secure-by-design platform | Identity, least privilege and defence in depth | `week-19` | ClinicDesk | pending |
| Observability-driven operations | Logs, metrics, traces and SLOs steer operations | `week-20` | StockWatch | pending |
| Disaster recovery | Backup, restore, RPO and RTO as measured properties | `week-20` | StockWatch restore into a separate database | pending |
| Strangler fig | Gradual replacement of a legacy module behind a facade | `week-21` | LegacyMart | pending |
| Multi-tenant (shared table, schema per tenant, database per tenant) | Tenancy isolation spectrum | `week-19`, `week-22` | ClinicDesk tenant authorization; DeskFlow variants | pending |
| Enterprise architecture (TOGAF concepts, C4, UML, ADR governance) | Documented target states and governance | `week-21` | LegacyMart architecture review | pending |
| Evolutionary architecture and fitness functions | Guard architecture characteristics with automated checks | `week-06`, `week-23` | ArchUnit rules; CourierOps remediation | pending |
| Integrated modular plus distributed | Chosen patterns combined and defended | `week-24` | OpenBazaar Lab | pending |

Styles named in general architecture literature that the spec does not require a runnable demonstration for (for example serverless functions, microkernel, space-based, pipes and filters): they may be explained in a week's `docs/04-CONCEPTS.md` and cloud-mapped in `docs/14-CLOUD-MAPPING.md`, but they are explicitly not demonstrated by running code.

## 7. Design patterns and principles

### 7.1 Principles

| Principle | Week | Status |
|---|---|---|
| SOLID (single responsibility, open-closed, Liskov, interface segregation, dependency inversion) | `week-05` | pending |
| GRASP (information expert, creator, controller, low coupling, high cohesion, polymorphism, pure fabrication, indirection, protected variations) | `week-05` | pending |
| Dependency inversion applied at architecture scale | `week-06` | pending |
| Immutability and value semantics | `week-01`, `week-07` | `week-01` GENERATED / NOT EXECUTED; `week-07` pending |

### 7.2 GoF patterns

| Pattern | Intent in this curriculum | Week | Status |
|---|---|---|---|
| Strategy | Swap payment method and provider selection without branching in the orchestrator | `week-05` | pending |
| Factory (Factory Method, Abstract Factory) | Create provider adapters by key | `week-05` | pending |
| Adapter | Wrap each simulated provider behind one interface | `week-05` | pending |
| Decorator | Add logging, retry or metrics around a provider call | `week-05` | pending |
| Observer | Notify listeners of payment state changes | `week-05` | pending |
| Builder | Construct complex requests and value objects | `week-05` | pending |
| State | Payment state machine and unsafe-transition prevention | `week-05`, `week-23` | pending |
| Template Method | Shared payment flow with provider-specific steps | `week-05` | pending |
| Facade | Legacy facade that routes between old and new order modules | `week-21` | pending |
| Proxy | Reverse proxy and fault-injection proxy as network-level proxies | `week-12`, `week-13` | pending |

### 7.3 Enterprise, data and distributed patterns

| Pattern | Week(s) | Notes | Status |
|---|---|---|---|
| Repository and unit of work | `week-03`, `week-06` | Persistence abstraction and transaction placement | pending |
| Idempotency key | `week-02`, `week-05`, `week-10`, `week-11` | Duplicate request, duplicate event, duplicate payment | pending |
| Atomic conditional update | `week-02`, `week-16` | Conditional decrement with affected-row check | pending |
| Optimistic locking (version column) | `week-03`, `week-08`, `week-16` | Includes optimistic event-version conflict in CoinLedger | pending |
| Pessimistic locking and deadlock retry | `week-03`, `week-16` | Opposite lock order produces controlled deadlock | pending |
| Aggregate, value object, domain event | `week-07`, `week-08` | DDD tactical patterns | pending |
| Projection (read model) and snapshot | `week-08` | Rebuild, lag, snapshot recovery | pending |
| Event schema evolution (upcasting) | `week-08` | History preserved across schema versions | pending |
| Anti-corruption layer | `week-07`, `week-21` | Translation at module or legacy boundaries | pending |
| Saga with compensation | `week-10` | Orchestrated and choreographed | pending |
| Transactional outbox, inbox, relay | `week-10`, `week-24` | Crash after commit before publish | pending |
| Change data capture (concept, local CDC-style migration) | `week-10`, `week-21` | Concept in W10; local CDC-style drill in W21 | pending |
| Competing consumers and consumer groups | `week-11` | Kafka groups and RabbitMQ queues compared | pending |
| Dead-letter queue and redrive | `week-11` | Poison message handling | pending |
| Timeout budget and deadline propagation | `week-04`, `week-12` | Bounded waits end to end | pending |
| Retry with exponential backoff and jitter | `week-12` | Contrasted with retry storm | pending |
| Circuit breaker | `week-12` | Open, half-open, recovery | pending |
| Bulkhead | `week-12` | Isolate delivery from checkout | pending |
| Rate limiter | `week-12`, `week-19`, `week-22` | Per caller, per tenant | pending |
| Load shedding and backpressure | `week-12`, `week-15` | Explicit 429 and 503 | pending |
| Graceful degradation | `week-09`, `week-12`, `week-15` | Browse may be stale; payment and inventory correctness are not traded away | pending |
| Cache-aside, TTL jitter, request coalescing | `week-13` | Stampede protection | pending |
| Conditional HTTP caching (ETag, 304) | `week-13` | Validators | pending |
| Service discovery | `week-09`, `week-17` | Docker DNS, Compose, Kubernetes services | pending |
| API gateway and BFF | `week-09`, `week-24` | Routing, aggregation | pending |
| Consistent hashing and shard routing | `week-14` | Key to shard mapping, rebalance plan | pending |
| Read-your-writes routing | `week-14` | Consistency-sensitive reads | pending |
| Lease and fencing token | `week-14`, `week-16` | Stale worker cannot overwrite a newer hold | pending |
| Virtual waiting room and admission token | `week-15` | Bounded queue, fairness definition | pending |
| Expand-contract migration | `week-18` | Both app versions work during migration | pending |
| Dual-read verification, backfill, reconciliation | `week-21` | Strangler support patterns | pending |
| Tenant context and tenant-scoped data access | `week-19`, `week-22` | Leak prevention | pending |
| Quota and noisy-neighbour control | `week-22` | Per-tenant throttling | pending |
| Architecture decision record | all weeks; `week-21`, `week-23` emphasis | Numbered ADRs per week folder | `week-01` GENERATED / NOT EXECUTED; others pending |
| Fitness function (ArchUnit and module tests) | `week-06`, `week-07` | Enforced dependency rules | pending |

## 8. Technologies

All entries are fictional-lab usage on a single personal machine. None of them is presented as universally best; see [TECHNOLOGY_DECISION_MATRIX.md](TECHNOLOGY_DECISION_MATRIX.md) for when each is and is not appropriate.

### 8.1 Data and storage

| Technology | Week(s) | Role | Status |
|---|---|---|---|
| PostgreSQL | `week-02`, `week-03`, `week-13`, `week-14`, `week-18`, `week-20`, `week-24` | Authoritative relational store; locking and isolation tests use real PostgreSQL, not H2 | pending |
| JDBC and HikariCP | `week-02`, `week-03` | Connection pooling, pool sizing, saturation | pending |
| JPA | `week-03` | Compared with plain JDBC | pending |
| R2DBC | `week-04` | Nonblocking dependency for the WebFlux comparison | pending |
| MongoDB (replica set where transactions are needed) | `week-03`, `week-13`, `week-21` | Transfer variant; catalogue comparison; relational-to-document migration target | pending |
| Cassandra (optional, sequential profile) | `week-14` | Bounded regional stock event history; not a substitute for strict stock reservation | pending |
| Redis | `week-13`, `week-16`, `week-24` | Cache, TTL and eviction; lock demonstration where the DB invariant stays authoritative | pending |
| Caffeine | `week-13` | In-process cache variant | pending |
| OpenSearch (optional local profile) | `week-13` | Compared with PostgreSQL full-text search | pending |
| Neo4j (small optional example) | `week-13` | Graph alternative, decision criteria only plus optional example; placement proposed | pending |
| Prometheus as time-series store | `week-20` | Time-series alternative and metrics store | pending |
| DynamoDB Local (where compatible) | none committed | Cloud-mapping comparison only; no week commits to run it | pending |
| S3-compatible local object store (verified free ARM64 release only) | `week-22` | FileNest case discussion; availability and licence must be verified first | pending |

### 8.2 Messaging, APIs and integration

| Technology | Week(s) | Role | Status |
|---|---|---|---|
| REST over HTTP/1.1 and HTTP/2 | `week-04`, `week-09`, `week-24` | Synchronous APIs, pagination, versioning | pending |
| gRPC | `week-04` | Compared with REST | pending |
| Spring MVC with virtual threads | `week-02`, `week-04` | Default execution model | pending |
| WebFlux (reactive) | `week-04` | Comparison where genuinely nonblocking | pending |
| Apache Kafka (single-node KRaft) | `week-11`, `week-24` (and `week-10` where the broker ADR selects it) | Log-based messaging, partitions, offsets, replay | pending |
| RabbitMQ | `week-11`, `week-24` (and `week-10` where the broker ADR selects it) | Queue-based messaging, routing, acknowledgements, DLQ | pending |
| Mailpit | `week-11` | Local email sink (no real email) | pending |
| Spring Cloud Gateway | `week-09`, `week-24` | API gateway | pending |
| Nginx | `week-13`, `week-18`, `week-24` | Reverse proxy, load balancer, HTTP cache, local routing for deployment slots | pending |
| Spring Modulith (where compatible) | `week-07` | Module boundaries and event publication | pending |
| Angular and TypeScript | `week-09`, `week-15`, `week-24` | Checkout UI, queue UI | pending |
| Contract tests | `week-04`, `week-06`, `week-07`, `week-09` | Backward-compatible contract evolution | pending |

### 8.3 Resilience and capacity

| Technology or technique | Week(s) | Role | Status |
|---|---|---|---|
| Timeouts and deadlines | `week-02`, `week-04`, `week-12` | Bounded waits | pending |
| Circuit breaker, bulkhead, rate limiter, retry (library chosen in a week-12 ADR) | `week-12` | Resilience controls | pending |
| Toxiproxy | `week-12` | Network fault injection | pending |
| k6 or JMeter | `week-02`, `week-13`, `week-15`, `week-20`, `week-24` | Bounded load generation | pending |
| Little's Law and connection budgeting | `week-02`, `week-15` | See [CAPACITY_MODEL.md](CAPACITY_MODEL.md) | pending |
| Capacity worksheets (Markdown) | `week-15`, `week-22`, `week-24` | Theoretical model, never actual laptop load | pending |

### 8.4 Security

| Technology or topic | Week(s) | Role | Status |
|---|---|---|---|
| Local TLS | `week-04`, `week-19` | Transport security in the lab | pending |
| OAuth2 and OIDC | `week-19`, `week-24` | Delegated authentication and authorization | pending |
| Keycloak | `week-19`, `week-24` | Local identity provider | pending |
| JWT, expiry, audience, key rotation | `week-19` | Token validation | pending |
| Server-side sessions | `week-19` | Compared with JWT | pending |
| RBAC and ABAC | `week-19` | Role and attribute authorization | pending |
| Tenant and record authorization | `week-19`, `week-22` | Cross-tenant access denial | pending |
| OWASP Top Ten topics, injection defence, CSRF and CORS | `week-19` | Abuse cases and tests | pending |
| Threat modelling | every week (`docs/12-SECURITY.md`), emphasis `week-19` | Trust boundaries | `week-01` GENERATED / NOT EXECUTED; others pending |
| Secrets handling, secret scanning with dummy secrets, optional OpenBao profile | `week-18`, `week-19` | No committed secrets | pending |
| Audit logging | `week-19` | Traceability | pending |

### 8.5 Observability and operations

| Technology or topic | Week(s) | Role | Status |
|---|---|---|---|
| Java Flight Recorder, GC logs, thread dumps | `week-01` | Profiling and diagnosis | GENERATED / NOT EXECUTED |
| `pg_stat_activity` and `EXPLAIN` plans | `week-03`, `week-13`, `week-20` | Database diagnosis | pending |
| Structured logs and correlation IDs | `week-20`, `week-24` | Request tracing | pending |
| Metrics (Micrometer, Prometheus) | `week-20`, `week-24` | Saturation, latency, errors | pending |
| OpenTelemetry and Jaeger (distributed tracing) | `week-20`, `week-24` | Trace correlation | pending |
| Grafana dashboards | `week-20`, `week-24` | Visualization | pending |
| SLI, SLO, error budget, alerting | `week-15`, `week-20`, `week-24` | Reliability targets | pending |
| Backup and restore, RPO and RTO | `week-20`, `week-24` | Recovery measured locally | pending |
| Incident timeline and blameless postmortem | every week (`docs/20-INCIDENTS-AND-RCA.md`), emphasis `week-20`, `week-23` | Incident learning | `week-01` GENERATED / NOT EXECUTED; others pending |

### 8.6 Build, delivery and deployment

| Technology or topic | Week(s) | Role | Status |
|---|---|---|---|
| Maven and Maven Wrapper (pinned versions) | every week | Independent build per week | `week-01` GENERATED / NOT EXECUTED; others pending |
| Docker and Compose profiles (ARM64 images, health checks, named volumes, resource limits) | `week-02` onward where infrastructure is needed | Local infrastructure | pending |
| kind or k3d (optional profile, with Compose fallback) | `week-17` | Local Kubernetes | pending |
| Kubernetes probes, services, ingress, requests and limits | `week-17` | Orchestration semantics | pending |
| Local pipeline scripts; optional GitHub Actions definition | `week-18` | Build, test, deploy, rollback | pending |
| Rolling, blue-green, canary | `week-18` | Release strategies | pending |
| Expand-contract schema migration | `week-18` | Compatible migrations | pending |
| Testcontainers (ARM64-compatible images) and Compose integration | `week-03` onward | Integration tests | pending |
| ArchUnit | `week-06`, `week-07` | Dependency rule enforcement | pending |

## 9. Java platform topics

| Topic | Week(s) | Notes | Status |
|---|---|---|---|
| JVM architecture, class loading | `week-01` | Loading, linking, initialization | GENERATED / NOT EXECUTED |
| Heap, stack, metaspace | `week-01` | Memory areas and sizing | GENERATED / NOT EXECUTED |
| JIT compilation and warm-up | `week-01` | Tiered compilation effects on measurement; warm-up rules | GENERATED / NOT EXECUTED |
| Garbage collection: G1 vs ZGC | `week-01` | Bounded heap comparison; pauses vs throughput | GENERATED / NOT EXECUTED |
| Allocation pressure and memory leaks (bounded and controlled) | `week-01` | Leaky vs bounded cache; disposable-JVM OOM | GENERATED / NOT EXECUTED |
| Profiling: JFR, thread dumps, GC logs | `week-01` | Allocation and CPU hotspots | GENERATED / NOT EXECUTED |
| Java 21 collections, immutability, complexity | `week-01` | ArrayList vs HashMap; linear scan vs inverted index | GENERATED / NOT EXECUTED |
| Java memory model: visibility, happens-before, atomicity | `week-02` | Race condition and unsafe read-modify-write | pending |
| Synchronization primitives and executors | `week-02` | `synchronized`, locks, executors, bounded pools | pending |
| Virtual threads (Java 21) | `week-02`, `week-04`, `week-15` | Do not increase database capacity | pending |
| Virtual-thread pinning with `synchronized` on Java 21 | `week-02` | Diagnosis and fix | pending |
| Context propagation and cancellation | `week-02`, `week-04` | Thread-bound context, interruption, deadlines | pending |
| Little's Law in code | `week-02`, `week-15` | Pool sizing from hold time | pending |
| Reactive (Reactor) vs blocking | `week-04`, `week-12` | Comparison and backpressure | pending |
| Java 21 records, sealed types, pattern matching | `week-05`, `week-06`, `week-07` | Value objects and domain modelling where they fit | pending |
| Preview features in Java 21 (for example structured concurrency, scoped values) | none committed | Not required; if used they require explicit enable-preview and an ADR | pending |
| Spring Boot 4.x with Spring MVC and JDBC | every week | Pinned, mutually compatible versions | `week-01` GENERATED / NOT EXECUTED; others pending |
| Native memory, direct buffers, thread stacks (as OOM variants) | `week-01`, `week-17` | Container memory vs heap limits | pending |
| JVM in containers (memory and CPU limits) | `week-17` | OOM lab and ergonomics | pending |
| Production JVM diagnostics | `week-20`, `week-23` | Metrics, dumps, incident use | pending |

## 10. Cloud equivalence and local substitutes

The spec section 6 equivalence table is maintained in [CLOUD_EQUIVALENCE.md](CLOUD_EQUIVALENCE.md). The weeks where each substitute appears are the weeks listed for the matching technology in section 8. Substitutes are not API-compatible with the cloud services they stand in for, and a single laptop is not a multi-AZ cluster.

| Cloud capability (concept) | Local substitute | Week(s) |
|---|---|---|
| Managed queue and topic services | RabbitMQ, Kafka | `week-11` |
| Managed relational database | PostgreSQL container | `week-03`, `week-14`, `week-20` |
| Managed cache | Redis | `week-13`, `week-16` |
| Managed API gateway and load balancer | Spring Cloud Gateway, Nginx | `week-09`, `week-13`, `week-24` |
| CDN | Nginx HTTP cache (no geographic edge) | `week-13` |
| Managed Kubernetes and container services | kind or k3d, Docker Compose | `week-17` |
| Managed identity | Keycloak | `week-19` |
| Managed observability | Prometheus, Grafana, OpenTelemetry, Jaeger | `week-20` |
| Managed email | Mailpit | `week-11` |
| Workflow service | Explicit Java saga orchestrator | `week-10` |
| Search service | PostgreSQL full-text or optional OpenSearch | `week-13` |
| Object storage | Verified free S3-compatible local store, or documented fallback | `week-22` (FileNest case) |
| Functions and serverless | Spring Cloud Function or local runner (concept only) | none committed |

## 11. Index extensions to append as projects are generated

This is the only section of the catalogue that is edited when a week is generated. Rules:

1. Fill the week's row in the registry (11.1) and copy its scenario IDs, ADR ids, comparison variants, migration drills and load profiles into sections 11.2 to 11.4.
2. Change the week's status in section 3 from `pending` to `GENERATED / NOT EXECUTED`, and convert the plain `week-NN` text in section 3 to a relative link such as `../week-NN/README.md`.
3. Scenario IDs use the form `SNN-MM` (week number, scenario sequence). ADR ids are numbered per week folder starting at ADR-001; cite across weeks as `week-NN/ADR-MMM`.
4. Never mark a row executed here unless `docs/17-VERIFICATION.md` of that week contains the evidence.
5. Record the five additional documents (docs 18 to 22) as present or absent for the week.
6. Run all commands mentioned in the added rows from the repository root `senior-architect/`.

### 11.1 Generation registry

| Week | Scenario IDs | ADR ids | Comparison variants listed | Docs 18-22 present | Status |
|---|---|---|---|---|---|
| 01 | S01-01 to S01-10 | ADR-001 to ADR-013 | 6 labs (section 4) | Required by spec; confirm in `../week-01/README.md` | GENERATED / NOT EXECUTED |
| 02 | none yet | none yet | none yet | no | pending |
| 03 | none yet | none yet | none yet | no | pending |
| 04 | none yet | none yet | none yet | no | pending |
| 05 | none yet | none yet | none yet | no | pending |
| 06 | none yet | none yet | none yet | no | pending |
| 07 | none yet | none yet | none yet | no | pending |
| 08 | none yet | none yet | none yet | no | pending |
| 09 | none yet | none yet | none yet | no | pending |
| 10 | none yet | none yet | none yet | no | pending |
| 11 | none yet | none yet | none yet | no | pending |
| 12 | none yet | none yet | none yet | no | pending |
| 13 | none yet | none yet | none yet | no | pending |
| 14 | none yet | none yet | none yet | no | pending |
| 15 | none yet | none yet | none yet | no | pending |
| 16 | none yet | none yet | none yet | no | pending |
| 17 | none yet | none yet | none yet | no | pending |
| 18 | none yet | none yet | none yet | no | pending |
| 19 | none yet | none yet | none yet | no | pending |
| 20 | none yet | none yet | none yet | no | pending |
| 21 | none yet | none yet | none yet | no | pending |
| 22 | none yet | none yet | none yet | no | pending |
| 23 | none yet | none yet | none yet | no | pending |
| 24 | none yet | none yet | none yet | no | pending |

### 11.2 Scenario ID index

Append one row per scenario when its week is generated.

| Scenario ID | Week | Title | Baseline and fix variants | Status |
|---|---|---|---|---|
| S01-01 to S01-10 | `week-01` | Ten BookNest scenarios; the spec requires these topics across them: bounded memory leak, allocation pressure, GC comparison, CPU hotspot, thread dump, JFR analysis. Exact title and variant per ID are in `../week-01/docs/09-SCENARIOS.md` | Flawed baseline and corrected implementation per spec 7A.A | GENERATED / NOT EXECUTED |

### 11.3 ADR index

| ADR range | Week | Topic area | Status |
|---|---|---|---|
| ADR-001 to ADR-013 | `week-01` | Thirteen decisions for BookNest (titles in `../week-01/docs/adr/`) | GENERATED / NOT EXECUTED; evidence pending |

### 11.4 Migration drills (spec-mandated, to be appended when generated)

Spec 7A.B requires executable migration drills where specified. The weeks whose spec text calls for a migration or evolution exercise are:

| Week | Drill required by spec | Status |
|---|---|---|
| `week-01` | None specified by the spec for this week | GENERATED / NOT EXECUTED |
| `week-07` | Module extraction exercise; contract evolution | pending |
| `week-08` | Event schema evolution; projection rebuild | pending |
| `week-14` | Rebalance plan for a hot shard | pending |
| `week-18` | Backward-compatible (expand-contract) vs incompatible schema migration | pending |
| `week-21` | Phased legacy-to-new routing, backfill, dual-read verification, relational-to-document catalogue migration with checksums and counts | pending |
| `week-22` | Tenancy model migration discussion and onboarding idempotency | pending |
| `week-23` | Migration plan as leadership deliverable | pending |

### 11.5 Load profiles (spec 7A.D, weeks 02, 13, 14, 15, 20, 24)

The million-user laboratory defines six separate load profiles per applicable week. Each runs as a bounded localhost workload starting at 10, 50 and 100 virtual users; the theoretical billion requests per minute case is a worksheet, never a laptop load. Week 01 is not one of the 7A.D weeks, so no load profile is registered for it.

| Week | steady reads | sudden burst | hot SKU | cache cold start | mixed checkout | recovery | Status |
|---|---|---|---|---|---|---|---|
| `week-02` | not generated | not generated | not generated | not generated | not generated | not generated | pending |
| `week-13` | not generated | not generated | not generated | not generated | not generated | not generated | pending |
| `week-14` | not generated | not generated | not generated | not generated | not generated | not generated | pending |
| `week-15` | not generated | not generated | not generated | not generated | not generated | not generated | pending |
| `week-20` | not generated | not generated | not generated | not generated | not generated | not generated | pending |
| `week-24` | not generated | not generated | not generated | not generated | not generated | not generated | pending |

When a week is generated, each "not generated" cell is replaced by the profile's script name and its tool (k6 or JMeter); results stay NOT EXECUTED until you run them.

### 11.6 Status of this catalogue

Only Week 01 is generated, and it is NOT EXECUTED. All other weeks are pending. Every comparison, scenario and decision listed in this catalogue has evidence status "pending: not executed" until your own run on the personal machine says otherwise.
