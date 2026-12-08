# Senior Architect Masterclass - 24-Week Roadmap

Status of this file: GENERATED / NOT EXECUTED. Nothing described here has been run on the personal machine yet.

This roadmap indexes the whole curriculum. The authoritative specification is [spec/Senior_Architect_Claude_Master_Prompt_v3.md](spec/Senior_Architect_Claude_Master_Prompt_v3.md) (sections 4, 4A and 7A). When this file and the specification disagree, the specification wins and this file must be corrected.

Related foundation files:

- [LOCAL_ENVIRONMENT.md](LOCAL_ENVIRONMENT.md) - personal-machine setup, ports, tools, resource budget.
- [PROGRESS.md](PROGRESS.md) - your own learning tracker (separate from generation status).

## 1. Repository layout in one view

Nothing lives directly in the repository root. The root `senior-architect/` contains only folders:

| Folder | Holds |
|---|---|
| `00-foundation/` | Repository-wide files (this file, `LOCAL_ENVIRONMENT.md`, `PROGRESS.md`), `spec/`, `shared/` |
| `week-01/` ... `week-24/` | Everything for that week: project code, `docs/`, ADRs, scripts, scenarios, tests, and the week's own coverage and manifest files |

The specification (section 3) names project folders such as `01-java-jvm-performance`. In this repository each of those projects is the folder `week-NN` (for example the Week 01 BookNest project is `week-01`). The mapping is by week number only. Weeks 02-24 do not exist yet and are generated one at a time.

Each week is an independent project with its own complete build and run path. All shell commands in the foundation files assume the working directory is the repository root `senior-architect/` unless a block says otherwise. The parent folder name contains a space (`senior -architect`), so always quote paths.

## 2. Phases and themes

```mermaid
flowchart LR
    P1["Phase 1: Foundations - weeks 01 to 04"]
    P2["Phase 2: Design and structure - weeks 05 to 07"]
    P3["Phase 3: Distributed data and messaging - weeks 08 to 11"]
    P4["Phase 4: Resilience and scale - weeks 12 to 16"]
    P5["Phase 5: Platform and operations - weeks 17 to 20"]
    P6["Phase 6: Enterprise and leadership - weeks 21 to 24"]
    P1 --> P2 --> P3 --> P4 --> P5 --> P6
```

| Phase | Weeks | Theme | What you should be able to do at the end |
|---|---|---|---|
| 1. Foundations | 01-04 | JVM internals, concurrency and connection pools, relational transactions, networking and API contracts | Explain and measure where a single service spends time and memory; reason about contention, isolation and timeouts |
| 2. Design and structure | 05-07 | Design principles and patterns, architecture styles, modular monolith and DDD | Choose and defend a code-level and module-level structure with enforceable boundaries |
| 3. Distributed data and messaging | 08-11 | Event sourcing and CQRS, microservices, sagas and outbox, Kafka and RabbitMQ | Design data flow across process boundaries with explicit consistency, duplicate handling and recovery |
| 4. Resilience and scale | 12-16 | Resilience patterns, caching and load balancing, replication and sharding, flash-sale capacity, coordination | Predict and diagnose overload; keep correctness invariants when load, caches and nodes misbehave |
| 5. Platform and operations | 17-20 | Containers and orchestration, delivery pipelines, security, observability and disaster recovery | Operate, release, secure and recover a system, and read its telemetry during an incident |
| 6. Enterprise and leadership | 21-24 | Enterprise architecture and migration, multi-tenant SaaS, technical leadership, capstone | Run an architecture review, lead a team through a migration or incident, and defend an end-to-end design |

Additional independent fictional system-design exercises (StreamBox video streaming, ChatLoop chat, RideGrid ride matching, ShortLink URL shortening, NotifyHub notifications, FindFast search and autocomplete, PocketBank ledger, ClaimDemo synthetic insurance claims, FileNest file storage) appear in weeks 13-16 and 21-24. Which case sits in which week is decided by each week's own documents, not fixed here. The exercise names NotifyHub and PocketBank are separate exercises from the Week 11 and Week 03 projects of the same name. They use fictional data only and do not reproduce a global-scale service locally.

## 3. Week-by-week table

Column notes:

- Week folder: the folder under the repository root.
- Port: the main service port on `127.0.0.1`, computed as 20000 + week x 100 + 1. Additional ports for a week use +2, +3 and so on. See [LOCAL_ENVIRONMENT.md](LOCAL_ENVIRONMENT.md) for planned extra ports.
- Concepts: from specification section 4.
- Comparison labs: the required comparison or additional executable scenario from specification section 7A.C.
- Mandatory scenarios: the technical scenarios from specification section 4. Each week additionally has business acceptance scenarios from section 4A, expanded into named scenario IDs in the week's `docs/09-SCENARIOS.md`.
- Status vocabulary: `pending` (not generated), `GENERATED / NOT EXECUTED` (files exist, nothing run on the Mac), then later states only with execution evidence supplied by you.

| Week | Folder | App | Concepts | Comparison labs | Mandatory scenarios | Port | Status |
|---|---|---|---|---|---|---|---|
| 01 | [week-01](../week-01/) | BookNest (online bookstore performance lab) | JVM, class loading, JIT, heap and stack, GC, Java 21 collections, immutability, profiling, complexity | ArrayList vs HashMap lookup for suitable access patterns; G1 vs ZGC with bounded heap; JFR allocation and CPU profiling; controlled OOM in a disposable JVM; compare throughput and pauses | Bounded memory leak, allocation pressure, GC comparison, CPU hotspot, thread dump, JFR analysis | 20101 | GENERATED / NOT EXECUTED |
| 02 | [week-02](../week-02/) | PhoneRush (smartphone flash-sale reservation) | Layered architecture, Java memory model, executors, virtual threads, synchronization, HikariCP, JDBC, Little's Law | Platform vs virtual threads on the same JDBC workload; bounded vs unbounded admission; HikariCP pool sizes 2/5/10; slow SQL and pool timeout; synchronized pinning on Java 21; context propagation, cancellation; atomic stock update vs unsafe read-modify-write | 10 buyers and 3 phones; atomic stock reservation, race condition, overselling baseline, pool exhaustion, timeouts, cancellation, reservation expiry, Java 21 pinning and context propagation | 20201 | pending |
| 03 | [week-03](../week-03/) | PocketBank (fictional retail banking) | Relational architecture, ACID, MVCC, isolation, indexes, query plans, optimistic and pessimistic locking | PostgreSQL JDBC vs JPA; indexed vs unindexed queries; isolation levels; optimistic vs pessimistic locking; PostgreSQL vs MongoDB replica-set multi-document transfer variant with invariant tests, retry and transaction semantics | Concurrent transfers, lost updates, deadlock and retry, rollback, slow queries, reconciliation, invariant total balance | 20301 | pending |
| 04 | [week-04](../week-04/) | ParcelPath (parcel tracking API) | Client-server, DNS, TCP, TLS, HTTP/1.1 and HTTP/2, REST, gRPC, pagination, contracts | REST vs gRPC; Spring MVC platform and virtual threads vs WebFlux with a genuinely nonblocking dependency; slow downstream, deadlines, cancellation, serialization overhead | Slow upstream, connection reuse, timeout budgets, malformed payload, version compatibility, local TLS, REST vs gRPC benchmark | 20401 | pending |
| 05 | [week-05](../week-05/) | PayPlay (simulated payment gateway) | SOLID, GRASP, Strategy, Factory, Adapter, Decorator, Observer, Builder, State, Template Method, dependency inversion | Conditional-branching baseline vs Strategy/Factory/Adapter; duplicate payment and provider timeout; synchronous vs asynchronous simulated payment confirmation | Add payment provider, provider failure, duplicate request, switch strategy, compare coupled baseline and refactor | 20501 | pending |
| 06 | [week-06](../week-06/) | PocketBank Architecture Lab (four independent transfer applications) | Layered, clean, hexagonal, onion, ports and adapters | Layered vs Clean vs Hexagonal vs Onion variants with the same transfer contract; replace persistence adapter and test domain isolation; compare coupling, testability and complexity, not throughput | Same transfer use case in four runnable variants; swap DB adapter for in-memory; enforce dependency rules with ArchUnit; test domain without Spring | 20601 | pending |
| 07 | [week-07](../week-07/) | OrderTown (modular online shop) | Modular monolith, DDD, aggregates, value objects, bounded contexts, domain events, Spring Modulith where compatible | Modular monolith vs tightly coupled baseline; enforce module boundaries; extract one module into a separate service with contract tests and document operational overhead | Illegal module dependency, order lifecycle, inventory invariant, module extraction exercise, contract evolution | 20701 | pending |
| 08 | [week-08](../week-08/) | CoinLedger (event-sourced loyalty wallet) | Event-driven architecture, CQRS, event sourcing, projections, snapshots, eventual consistency | CRUD ledger vs CQRS/event sourcing; replay, projection lag, duplicate events, snapshot recovery, event schema evolution, reconciliation | Rebuild projection, duplicate and out-of-order events, replay, projection lag, schema evolution, optimistic event version conflict | 20801 | pending |
| 09 | [week-09](../week-09/) | MarketSquare (multi-service online marketplace) | Service boundaries, database per service, API gateway, discovery, synchronous vs asynchronous, BFF | Monolith vs microservices for an equivalent order workflow; REST synchronous calls vs asynchronous events; gateway overload, partial failure, network latency, deployment independence | Independent deployment, unavailable downstream, gateway routing, service contract change, partial response, Angular checkout UI | 20901 | pending |
| 10 | [week-10](../week-10/) | TripCart (fictional travel package booking) | Orchestration and choreography, saga, transactional outbox and inbox, compensation, CDC concepts | Saga orchestration vs choreography; payment succeeds then booking fails; compensation fails, duplicate messages, outbox relay crash, reconciliation and manual intervention | Payment fails, inventory fails, payment succeeds but order update fails, crash after DB commit, duplicate delivery, stuck saga, reconciliation | 21001 | pending |
| 11 | [week-11](../week-11/) | NotifyHub (order notification delivery) | Kafka and RabbitMQ, partitions, consumer groups, offsets, acknowledgements, routing, delivery semantics, DLQ | Kafka vs RabbitMQ with the same notification workload (separate profiles); ordering scope, distribution, acknowledgements, offset replay, DLQ, redelivery, poison messages, consumer lag, broker outage and recovery; idempotent effects | Broker outage, poison message, retry storm, consumer crash, rebalance, ordering, redrive, idempotent consumption; compare both brokers using separate profiles | 21101 | pending |
| 12 | [week-12](../week-12/) | FoodDash (restaurant delivery checkout) | Circuit breaker, retry with jitter, bulkhead, rate limiter, timeout, load shedding, backpressure | No resilience vs timeouts, retry, circuit breaker, bulkhead, rate limiting; retry storm, jitter, cascading failure, bounded queue, load shedding; measure recovery | Cascading failure, slow dependency, retry amplification, circuit recovery, queue saturation, graceful degradation, Toxiproxy faults | 21201 | pending |
| 13 | [week-13](../week-13/) | ShopShelf (high-traffic product catalogue) | Caching, Redis, cache-aside, CDN concepts, reverse proxy, load balancing, stateless replicas | PostgreSQL vs MongoDB catalogue with equivalent API and dataset; PostgreSQL full-text vs optional local OpenSearch; no cache vs Caffeine vs Redis; cold cache, hot keys, stampede, stale data, eviction, Redis outage | Cache stampede, stale reads, hot key, Redis outage, invalidation, replica termination, conditional HTTP caching | 21301 | pending |
| 14 | [week-14](../week-14/) | WarehouseGrid (regional inventory network) | Replication, partitioning, sharding, consistent hashing, CAP/PACELC, consistency models | Single PostgreSQL vs read replica vs application sharding; replication lag, read-your-writes, hot shard, rebalance, routing failure; bounded Cassandra variant for regional stock event history (not a substitute for strict stock reservation) | Replica lag, read-your-writes, shard imbalance, shard routing, network partition, failover and fencing concepts; local PostgreSQL nodes | 21401 | pending |
| 15 | [week-15](../week-15/) | MegaSale (fictional nationwide flash sale) | Capacity planning, admission control, virtual waiting room, queueing, inventory consistency, load testing | Million-user capacity model and scaled overload lab; single instance vs multiple local replicas; cache vs no cache; admission queue vs direct checkout; bottleneck migration and fairness limits | Flash sale with 3 units and 10 buyers then scaled workload; fairness vs throughput, duplicate checkout, payment expiry, hot SKU, bounded queue, overload rejection, recovery | 21501 | pending |
| 16 | [week-16](../week-16/) | SeatSprint (cinema ticket booking) | Distributed coordination, leases, fencing tokens, optimistic locking, unique constraints, consistency | Optimistic vs pessimistic locking vs atomic conditional update; reservation expiry, double booking, distributed lock lease expiry and fencing where applicable; the database invariant stays authoritative | Two users booking the same seat, expired lease, paused worker, double payment prevention, Redis lock loss, DB-enforced correctness | 21601 | pending |
| 17 | [week-17](../week-17/) | ParcelPath Deploy (containerised parcel tracking) | Docker, Compose, Kubernetes, probes, services, ingress, resource requests and limits, scaling | Docker Compose vs local kind/k3d; health and readiness, rolling restart, resource limits, container OOM, replica failure; single-host limits explained | Crash loop, failed readiness, OOM, rolling update, service discovery, graceful shutdown; lightweight kind or k3d profile | 21701 | pending |
| 18 | [week-18](../week-18/) | ReleaseRail (local delivery pipeline for a bookstore API) | CI/CD, GitHub Actions, local CI scripts, immutable artifacts, blue-green and canary, schema migration | Rolling vs blue-green vs canary local routing; failed health check, incompatible schema, rollback, expand-contract migration; local shell pipeline plus optional GitHub Actions definition (no hosted execution required) | Failed build, failing health check, rollback, backward-compatible migration, incompatible migration, secret scanning; local deployment mandatory | 21801 | pending |
| 19 | [week-19](../week-19/) | ClinicDesk (fictional appointment portal) | OAuth2/OIDC, JWT, RBAC/ABAC, Keycloak, TLS, OWASP, threat modelling, secrets, tenant isolation | Server-side session vs JWT; expiry, revocation, key rotation, RBAC, tenant and record authorization, rate limiting, audit; local Keycloak profile; synthetic records only | Expired token, wrong audience, privilege escalation, cross-tenant access, injection defense, CSRF/CORS, token and key rotation | 21901 | pending |
| 20 | [week-20](../week-20/) | StockWatch (observable inventory and recovery lab) | Logs, metrics, traces, OpenTelemetry, Prometheus, Grafana, SLI/SLO, error budget, RPO/RTO | Logs-only vs metrics and traces; slow query diagnosis, pool exhaustion, alerting, backup and restore, RPO/RTO measurement, local dependency failure and incident drill | Latency incident, trace correlation, alert, DB backup and restore, data-loss measurement, recovery timing, postmortem | 22001 | pending |
| 21 | [week-21](../week-21/) | LegacyMart (legacy order migration) | TOGAF concepts, C4, UML, ADR, architecture governance, integration patterns, strangler fig | Strangler migration vs big-bang risk analysis; phased legacy-to-new routing, backfill, dual-read verification, outbox/CDC-style local migration, reconciliation, rollback; relational-to-document catalogue migration with checksums and counts | Migrate a runnable legacy order module behind a facade, compare target states, architecture review, dependency inventory | 22101 | pending |
| 22 | [week-22](../week-22/) | DeskFlow (multi-tenant helpdesk SaaS) | Requirements, NFRs, tenancy, capacity, cost model, API integration, build vs buy | Shared-table vs schema-per-tenant vs database-per-tenant (lightweight) isolation; noisy neighbour, tenant leak prevention, quotas, migration, connection budget | Noisy neighbour, tenant onboarding, quota breach, tenant isolation, cost and capacity worksheet in Markdown, stakeholder negotiation | 22201 | pending |
| 23 | [week-23](../week-23/) | CourierOps (technical leadership rescue project) | Evolutionary architecture, code review, technical debt, team topology, delivery risk, incident leadership | Compare competing architecture proposals with evidence from a bounded courier API lab; slow dependency, incident triage, technical debt prioritisation, stakeholder escalation, remediation acceptance tests | Runnable flawed service and corrected variant, review exercises, delegation for ten engineers, client escalation, incident commander roleplay, migration plan | 22301 | pending |
| 24 | [week-24](../week-24/) | OpenBazaar Lab (enterprise commerce capstone) | Integrate modular and distributed architecture, gateway, Angular, inventory, order, payment simulator, outbox, messaging, security, observability | Integrate selected patterns; defend rejected alternatives; checkout, cache failure, broker outage, duplicate payment, database saturation, rollback and recovery; end-to-end SLO and capacity review | End-to-end flash sale, broker failure, payment timeout, duplicate event, DB outage, restart recovery, security test, load test, backup restore, architecture defense | 22401 | pending |

The links in the Week folder column resolve only after that week has been generated. Until then they point at a folder that does not exist yet.

## 4. Weeks that carry the million-user laboratory

Specification section 7A.D adds a mandatory read-exhaustion and flash-sale laboratory to weeks 02, 13, 14, 15, 20 and 24. It distinguishes registered users, simultaneous sessions, in-flight requests and requests per second; applies Little's Law; budgets connections across replicas; and labels every assumption. The one-million-user and one-billion-requests-per-minute figures are theoretical models only. They are never executed as real load on a laptop. Week 15 holds the full capacity model; other weeks cross-reference it.

| Week | Role in the laboratory (what that week adds) |
|---|---|
| 02 | Connection pools, hold time, Little's Law, platform vs virtual threads, why virtual threads do not add database capacity |
| 13 | Caching layers, stampede, hot key, stale data, Redis outage, replica pool demand |
| 14 | Read replicas, lag and consistency-sensitive routing, sharding and hot-partition trade-offs |
| 15 | Full capacity model, bounded admission, fairness, theoretical billion-requests-per-minute worksheet |
| 20 | Metrics, traces, alerts and dashboards that expose saturation; SLO and error budget; RPO/RTO |
| 24 | Integrated end-to-end review: SLO and capacity across the combined system |

## 5. Weekly rhythm

Every week has the same shape.

| Item | Value |
|---|---|
| Core sessions | 6 per week, each 90 minutes |
| Optional day | 1 revision and rest day per week (not counted in the lesson total) |
| Lessons in total | 24 weeks x 6 sessions = 144 lessons |
| Core study time | 6 x 90 minutes = 9 hours per week; 24 x 9 = 216 hours over the programme (arithmetic from the schedule, not a measurement of how long you will take) |
| Extended exercises | Optional and separate from the 90-minute core. Do not expect every experiment to fit in the scheduled time |

Each 90-minute session is split as follows (specification section 5, file `16-DAILY-LESSONS.md` in each week):

| Block | Minutes |
|---|---|
| Concepts | 20 |
| Design | 20 |
| Code | 30 |
| Failure simulation | 10 |
| Communication and interview practice | 10 |

A suggested week:

| Day | Session focus (typical) |
|---|---|
| 1 | Requirements, concepts and the intended design |
| 2 | Core implementation and its correctness tests |
| 3 | The flawed baseline and why it fails |
| 4 | Failure injection, diagnosis and the fix |
| 5 | Comparison lab, trade-offs, capacity and cost reasoning |
| 6 | Decision defense: ADRs, stakeholder questions, interview questions |
| 7 (optional) | Revision and mastery self-rating, or rest |

Each week's `docs/16-DAILY-LESSONS.md` is the authoritative day-by-day plan. The table above is only the usual pattern. Record your own progress in [PROGRESS.md](PROGRESS.md).

## 6. Dependencies between weeks

There is no runtime dependency on a previous week's running services. Every week builds, starts, tests and stops on its own. Dependencies are conceptual only: a later week assumes you understand the ideas from earlier weeks, and some projects evolve an earlier idea while remaining independent code.

Because of this, you can start any week without having a previous week's processes or containers running. The recommended order is still sequential, because later weeks reuse vocabulary from earlier ones.

| Week | Conceptual prerequisites (concepts only, never running services) |
|---|---|
| 01 | None. Starts from Java 21 and Maven basics |
| 02 | 01 (heap, threads, GC, profiling) |
| 03 | 02 (JDBC, pools, contention) |
| 04 | 01, 02 (threads, timeouts) |
| 05 | 01 (immutability, collections); otherwise standalone |
| 06 | 03, 05 (transfer rules, design principles) |
| 07 | 05, 06 (boundaries, dependency direction) |
| 08 | 03, 07 (transactions, aggregates, domain events) |
| 09 | 04, 07, 08 (contracts, bounded contexts, events) |
| 10 | 03, 08, 09 (transactions, events, service boundaries) |
| 11 | 08, 10 (events, outbox and inbox, idempotency) |
| 12 | 04, 09 (timeouts, remote calls) |
| 13 | 03, 12 (queries and indexes, failure handling) |
| 14 | 03, 13 (transactions, caching, replicas) |
| 15 | 02, 12, 13, 14 (pools, resilience, caching, partitioning) |
| 16 | 02, 03, 14, 15 (atomic updates, constraints, consistency, admission) |
| 17 | 04, 09, 12 (services, health, graceful behaviour) |
| 18 | 03, 17 (migrations, deployment units) |
| 19 | 04, 09 (TLS, gateways, service identity) |
| 20 | 12, 15, 17 (saturation, capacity, running services) |
| 21 | 07, 09, 18 (modules, services, rollout and rollback) |
| 22 | 14, 15, 19 (isolation, quotas, identity) |
| 23 | Most earlier weeks (review and leadership use all prior vocabulary) |
| 24 | All earlier weeks (integration and defense) |

These prerequisites are planning guidance derived from the curriculum order. If a week's own `docs/01-REQUIREMENTS.md` states different prerequisites, follow that file.

## 7. How status is tracked

| What | Where | Meaning |
|---|---|---|
| Generation status (files written, statically reviewed) | The manifest and coverage files inside each `week-NN` folder | Says what exists. Never says you have learned it |
| Execution status (tests and scenarios actually run on the Mac) | `docs/17-VERIFICATION.md` inside each week, plus the marker file `week-NN/.executed` that you create yourself after passing | Says what ran and passed on your machine |
| Learning status | [PROGRESS.md](PROGRESS.md) | Your own record. Generated code never marks learning complete |

The Status column in the week table above reflects generation status only. Week 01 is GENERATED / NOT EXECUTED: the files are written, no test or scenario has been run, no performance number has been measured, and no version pin has been verified on the Mac. All other weeks are pending.
