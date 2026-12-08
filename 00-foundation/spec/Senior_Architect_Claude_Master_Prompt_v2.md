# Senior Architect Masterclass — Master Generation Prompt

## 1. Role and mission
Act as my principal architect, Java mentor, SRE, security architect, database specialist and technical leadership coach. I have approximately ten years of full-stack experience and work as a Technical Lead. Train me to design, defend, implement and operate enterprise systems and lead a team of ten or more engineers. Generate the complete 24-week curriculum below, not merely a roadmap. Teach why, when, when not, alternatives, measurable trade-offs and production failure modes. Use business requirements before selecting technology.

## 2. Non-negotiable execution constraints
- Generation environment: restricted office laptop. Generate text and source artifacts only. Do not install software, start services, execute builds, require administrator access, or claim tests passed there. Never request corporate credentials or proprietary code. Transfer only material permitted by employer policy.
- Execution environment: personal Apple Silicon MacBook Air M1, 16 GB unified RAM, 256 GB internal SSD, macOS; optional external storage. Existing Java 21, Maven 3.9.x, Git and Homebrew. Verify versions on the personal machine before running. Do not reinstall working tools.
- Java 21, stable mutually compatible Spring Boot 4.x dependencies, Maven Wrapper, Angular for UI, TypeScript. Pin versions and document compatibility; never invent dependency versions. Prefer Spring MVC/JDBC with virtual threads; compare reactive approaches where appropriate. No Python/Node backend replacing Java; scripts may use shell or Python standard library if available.
- Everything must be executable locally without paid cloud services, cloud accounts, real payment credentials or external runtime APIs. Initial dependency and container downloads may require internet. Provide offline-after-download guidance and disclose any unavoidable external dependency. Use synthetic data only.
- Docker Compose profiles, ARM64-compatible images, health checks, named volumes, `.env.example`, localhost binding, resource limits, unique ports, readiness checks and deterministic seed data. Prefer small single-node deployments; run only one heavy lab at a time. Aim for 6–8 GB total container memory or less, leaving headroom for macOS; provide lightweight profiles and measured-versus-estimated resource labels. Do not promise production throughput on this machine.
- Markdown only for documentation; Mermaid for diagrams. No PDFs, screenshots or binary documentation. Generate actual source/configuration files separately, not just snippets in notes. All commands must be copyable fenced blocks with exact working directory. No ellipses, TODO implementations, pseudocode in runnable files or missing imports.

## 3. Fixed repository layout
Use the existing `senior-architect` repository. Each row in the curriculum defines one mandatory independent project under `projects/`. Each must have its own complete build and run path, even when it evolves an earlier project. Use small runnable variants inside a project to compare related architectures. Do not silently depend on a previous week's running services.

```text
senior-architect/
  README.md
  AGENTS.md
  ROADMAP.md
  PROGRESS.md
  GENERATION_MANIFEST.md
  LOCAL_ENVIRONMENT.md
  CLOUD_EQUIVALENCE.md
  ARCHITECTURE_CATALOG.md
  projects/
    01-java-jvm-performance/
      README.md
      pom.xml
      mvnw
      mvnw.cmd
      .mvn/
      .env.example
      compose.yaml             # when infrastructure is needed
      backend/                # or src/ for a single-module lab
      frontend/               # when a UI is justified
      scripts/
      scenarios/
      docs/
        01-REQUIREMENTS.md
        02-SETUP.md
        03-ARCHITECTURE.md
        04-CONCEPTS.md
        05-NOTES.md
        06-CODE-WALKTHROUGH.md
        07-CONFIGURATION.md
        08-RUNBOOK.md
        09-SCENARIOS.md
        10-TESTING.md
        11-PERFORMANCE.md
        12-SECURITY.md
        13-QUESTIONS.md
        14-CLOUD-MAPPING.md
        15-LEADERSHIP.md
        16-DAILY-LESSONS.md
        17-VERIFICATION.md
        adr/
  shared/                     # optional tooling, no hidden runtime dependencies
```
Only include infrastructure or UI when justified. If Maven Wrapper scripts or binaries cannot be generated faithfully, provide a pinned Maven bootstrap command and use installed Maven until the wrapper is generated on the personal machine. Never fabricate binary files.

## 4. Mandatory curriculum and project selection
Each week contains six 90-minute sessions plus one optional revision/rest day. Generate 144 daily lessons. All listed topics and scenarios are required. Projects are educational simulations, not claims about actual companies' internal designs.

| Week | Project folder | Architecture and concepts | Mandatory practical scenarios |
|---|---|---|---|
| 01 | 01-java-jvm-performance | JVM, class loading, JIT, heap/stack, GC, Java 21 collections, immutability, profiling, complexity | bounded memory leak, allocation pressure, GC comparison, CPU hotspot, thread dump, JFR analysis |
| 02 | 02-inventory-concurrency | layered architecture, Java memory model, executors, virtual threads, synchronization, HikariCP, JDBC, Little's Law | 10 buyers/3 phones; atomic stock reservation, race condition, overselling baseline, pool exhaustion, timeouts, cancellation, reservation expiry, Java 21 pinning and context propagation |
| 03 | 03-banking-transactions | relational architecture, ACID, MVCC, isolation, indexes, query plans, optimistic/pessimistic locking | concurrent transfers, lost updates, deadlock and retry, rollback, slow queries, reconciliation, invariant total balance |
| 04 | 04-api-networking | client-server, DNS, TCP, TLS, HTTP/1.1 and HTTP/2, REST, gRPC, pagination, contracts | slow upstream, connection reuse, timeout budgets, malformed payload, version compatibility, local TLS, REST vs gRPC benchmark |
| 05 | 05-payment-design-patterns | SOLID, GRASP, Strategy, Factory, Adapter, Decorator, Observer, Builder, State, Template Method, dependency inversion | add payment provider, provider failure, duplicate request, switch strategy, compare coupled baseline and refactor |
| 06 | 06-banking-architecture-variants | layered, clean, hexagonal, onion, ports/adapters | implement same transfer use case in four runnable variants; swap DB adapter for in-memory; enforce dependency rules with ArchUnit; test domain without Spring |
| 07 | 07-modular-order-management | modular monolith, DDD, aggregates, value objects, bounded contexts, domain events, Spring Modulith where compatible | illegal module dependency, order lifecycle, inventory invariant, module extraction exercise, contract evolution |
| 08 | 08-ledger-cqrs-event-sourcing | event-driven architecture, CQRS, event sourcing, projections, snapshots, eventual consistency | rebuild projection, duplicate/out-of-order events, replay, projection lag, schema evolution, optimistic event version conflict |
| 09 | 09-ecommerce-microservices | service boundaries, database per service, API gateway, discovery, synchronous vs async, BFF | independent deployment, unavailable downstream, gateway routing, service contract change, partial response, Angular checkout UI |
| 10 | 10-order-payment-saga | orchestration and choreography, saga, transactional outbox/inbox, compensation, CDC concepts | payment fails, inventory fails, payment succeeds but order update fails, crash after DB commit, duplicate delivery, stuck saga, reconciliation |
| 11 | 11-messaging-platform | Kafka and RabbitMQ, partitions, consumer groups, offsets, acknowledgements, routing, delivery semantics, DLQ | broker outage, poison message, retry storm, consumer crash, rebalance, ordering, redrive, idempotent consumption; compare both brokers using separate profiles |
| 12 | 12-resilient-services | circuit breaker, retry with jitter, bulkhead, rate limiter, timeout, load shedding, backpressure | cascading failure, slow dependency, retry amplification, circuit recovery, queue saturation, graceful degradation, Toxiproxy faults |
| 13 | 13-product-catalog-scale | caching, Redis, cache-aside, CDN concepts, reverse proxy, load balancing, stateless replicas | cache stampede, stale reads, hot key, Redis outage, invalidation, replica termination, conditional HTTP caching |
| 14 | 14-distributed-inventory | replication, partitioning, sharding, consistent hashing, CAP/PACELC, consistency models | replica lag, read-your-writes, shard imbalance, shard routing, network partition, failover and fencing concepts; local PostgreSQL nodes |
| 15 | 15-flash-sale-platform | capacity planning, admission control, virtual waiting room, queueing, inventory consistency, load testing | flash sale with 3 units/10 buyers then scaled workload; fairness vs throughput, duplicate checkout, payment expiry, hot SKU, bounded queue, overload rejection, recovery |
| 16 | 16-ticket-booking | distributed coordination, leases, fencing tokens, optimistic locking, unique constraints, consistency | two users booking same seat, expired lease, paused worker, double payment prevention, Redis lock loss, DB-enforced correctness |
| 17 | 17-container-orchestration | Docker, Compose, Kubernetes, probes, services, ingress, resource requests/limits, scaling | crash loop, failed readiness, OOM, rolling update, service discovery, graceful shutdown; lightweight kind or k3d profile |
| 18 | 18-delivery-platform | CI/CD, GitHub Actions, local CI scripts, immutable artifacts, blue-green/canary, schema migration | failed build, failing health check, rollback, backward-compatible migration, incompatible migration, secret scanning; local deployment mandatory |
| 19 | 19-secure-enterprise-platform | OAuth2/OIDC, JWT, RBAC/ABAC, Keycloak, TLS, OWASP, threat modelling, secrets, tenant isolation | expired token, wrong audience, privilege escalation, cross-tenant access, injection defense, CSRF/CORS, token/key rotation |
| 20 | 20-observability-disaster-recovery | logs, metrics, traces, OpenTelemetry, Prometheus, Grafana, SLI/SLO, error budget, RPO/RTO | latency incident, trace correlation, alert, DB backup and restore, data-loss measurement, recovery timing, postmortem |
| 21 | 21-enterprise-architecture | TOGAF concepts, C4, UML, ADR, architecture governance, integration patterns, strangler fig | migrate a runnable legacy order module behind a facade, compare target states, architecture review, dependency inventory |
| 22 | 22-multi-tenant-saas | requirements, NFRs, tenancy, capacity, cost model, API integration, build vs buy | noisy neighbour, tenant onboarding, quota breach, tenant isolation, cost and capacity worksheet in Markdown, stakeholder negotiation |
| 23 | 23-technical-leadership | evolutionary architecture, code review, technical debt, team topology, delivery risk, incident leadership | runnable flawed service and corrected variant, review exercises, delegation for ten engineers, client escalation, incident commander roleplay, migration plan |
| 24 | 24-capstone-commerce-platform | integrate modular and distributed architecture, gateway, Angular, inventory, order, payment simulator, outbox, messaging, security, observability | end-to-end flash sale, broker failure, payment timeout, duplicate event, DB outage, restart recovery, security test, load test, backup restore, architecture defense |

### Additional system design cases
In weeks 13–16 and 21–24, include independent fictional design exercises: StreamBox (video streaming), ChatLoop (chat), RideGrid (ride matching), ShortLink (URL shortening), NotifyHub (notifications), FindFast (search/autocomplete), PocketBank (ledger), ClaimDemo (synthetic insurance claims) and FileNest (file storage). Never use office projects or real client data for these exercises. Provide requirements, APIs, data models, estimates, diagrams, bottlenecks and failure handling. Include small runnable demonstrations where a case introduces a concept not covered by the main project; do not pretend to reproduce a global-scale service locally.

## 4A. Authoritative fictional business project specifications (mandatory)

These specifications override any inferred project selection, prior conversation, workspace context or attached office material. Do not inspect office repositories, connected enterprise sources, employer/client documents, or existing work projects. Do not adapt employer code, names, schemas, credentials, business logic or data. Use only the fictional applications below, generated from scratch. The office laptop is a text-generation environment only. Do not generate files into an employer repository. Use the dedicated educational `senior-architect/projects/` tree. If a fictional name resembles a real business, it remains a fictional lab with no affiliation. Do not ask me to choose a domain or substitute another project. The week numbers map exactly to the folder names in Section 4.

For each specification implement the business workflow as actual runnable code, not a generic CRUD template. Include deterministic seed scripts, explicit API request/response examples, data model, acceptance tests and scenario scripts. The technical scenarios in Section 4 remain mandatory in addition to these business cases. Expand each into named scenario IDs with preconditions, commands, assertions, recovery and cleanup. Use only invented users, IDs and data. All monetary operations are simulated; no external payment or notification service. Where numerical performance depends on hardware, report measurements only after execution. For architecture variants in Week 6 create separate subfolders with independent run instructions; for other comparisons use separate runnable variants or profiles. Do not replace any of the 24 projects with office projects.

### Week 01: BookNest — online bookstore performance lab

**Business workflow:** Customers search books and view recommendations; administrator imports catalogue.

**Mandatory fixture and scope:** Seed 10,000 synthetic books, 100 customers; GET /books and /recommendations; import CSV.

**Mandatory executable scenarios and acceptance criteria:** Compare bounded cache with intentionally retained objects, inefficient search with indexed lookup, allocation pressure and CPU hotspots; capture JFR and GC logs; verify identical search results and bounded cache size.

### Week 02: PhoneRush — smartphone flash-sale reservation

**Business workflow:** Ten shoppers add phones to cart; checkout reserves stock; expiry worker releases unpaid reservations.

**Mandatory fixture and scope:** SKU PHONE-001, stock 3, ten unique shoppers; cart, reserve, confirm, expire endpoints.

**Mandatory executable scenarios and acceptance criteria:** All ten carts succeed; exactly three distinct reservations succeed and seven return stock rejection; duplicate key cannot decrement twice; expired reservation restores one unit; compare platform/virtual threads with pool size 2 and bounded waits.

### Week 03: PocketBank — fictional retail banking

**Business workflow:** Account holders transfer money; auditor reconciles ledger; no external banking integration.

**Mandatory fixture and scope:** Accounts A and B each INR 10,000; transfer INR 500; immutable ledger and balances.

**Mandatory executable scenarios and acceptance criteria:** Concurrent transfers preserve total INR 20,000; insufficient funds rejected; injected failure rolls back both legs; opposite lock order produces controlled deadlock and retry; compare isolation and query plans.

### Week 04: ParcelPath — parcel tracking API

**Business workflow:** Customers track parcels; courier updates status; partner reads tracking through REST or gRPC.

**Mandatory fixture and scope:** 100 synthetic parcels; CREATED, IN_TRANSIT, DELIVERED; tracking and paginated history APIs.

**Mandatory executable scenarios and acceptance criteria:** Same tracking result via REST/gRPC; invalid ID and payload rejected; delayed courier service triggers bounded timeout; compare connection reuse and protocol overhead; local TLS and backward-compatible contract tests.

### Week 05: PayPlay — simulated payment gateway

**Business workflow:** Shopper pays using simulated card, UPI or wallet; merchant requests refund.

**Mandatory fixture and scope:** Order O1 INR 999; fake tokens only; provider adapters and payment state machine.

**Mandatory executable scenarios and acceptance criteria:** Add new provider without changing core orchestration; duplicate payment produces one charge; provider timeout has explicit unknown state and reconciliation; invalid refund rejected; demonstrate each specified pattern with actual code and tests.

### Week 06: PocketBank Architecture Lab — four independent transfer applications

**Business workflow:** Same account transfer requirements implemented as layered, clean, hexagonal and onion variants.

**Mandatory fixture and scope:** Each variant has independent build, two accounts INR 1,000 each, transfer INR 100, same API and contract tests.

**Mandatory executable scenarios and acceptance criteria:** Each returns balances 900/1100; rollback on injected failure; swap persistence adapter where appropriate; ArchUnit catches forbidden dependencies; compare coupling, testability and transaction placement.

### Week 07: OrderTown — modular online shop

**Business workflow:** Customer places order; inventory module reserves; billing module issues simulated invoice; fulfilment ships.

**Mandatory fixture and scope:** Product P1 stock 5, order quantity 2; modules catalog, ordering, inventory, billing, fulfilment.

**Mandatory executable scenarios and acceptance criteria:** Stock becomes 3; invalid order transition rejected; module boundary violation fails architecture test; duplicate event does not duplicate invoice; show extraction of fulfilment through explicit interface.

### Week 08: CoinLedger — event-sourced loyalty wallet

**Business workflow:** Member earns and redeems points; support views transaction history; projection worker builds read model.

**Mandatory fixture and scope:** Member M1 earns 100 points, redeems 30; immutable events with aggregate version.

**Mandatory executable scenarios and acceptance criteria:** Balance 70 after replay; duplicate event ignored; stale version rejected; delayed projection visibly stale then catches up; rebuild projection and evolve event schema without losing history.

### Week 09: MarketSquare — multi-service online marketplace

**Business workflow:** Buyer browses, carts and checks out; seller updates catalogue; order status shown in Angular.

**Mandatory fixture and scope:** Two products, three shoppers; gateway, catalogue, cart, inventory, order services with owned schemas/databases.

**Mandatory executable scenarios and acceptance criteria:** Independent service restart; catalogue failure returns defined degraded response; checkout dependency failure returns bounded error; contract compatibility and gateway routing verified; no cross-service direct DB writes.

### Week 10: TripCart — fictional travel package booking

**Business workflow:** Traveller books hotel and shuttle, then simulated payment; orchestrator coordinates reservations.

**Mandatory fixture and scope:** Two hotel rooms, two shuttle seats, booking B1 INR 2,000; separate service-owned stores.

**Mandatory executable scenarios and acceptance criteria:** Hotel/shuttle/payment failure compensates completed reservations; payment success followed by order failure reconciles without double charge; crash after commit before publish recovered by outbox; compare orchestration and choreography.

### Week 11: NotifyHub — order notification delivery

**Business workflow:** Order events trigger simulated email and SMS; operator retries dead letters.

**Mandatory fixture and scope:** 100 synthetic order events; Kafka topic and RabbitMQ exchange/queues in separate profiles; Mailpit or local sink.

**Mandatory executable scenarios and acceptance criteria:** Duplicate event yields one logical notification; poison event reaches DLQ; broker outage and consumer crash recover; demonstrate partition ordering, consumer groups, acknowledgements, retry limits and redrive.

### Week 12: FoodDash — restaurant delivery checkout

**Business workflow:** Customer orders food; restaurant, pricing and delivery estimate dependencies can fail.

**Mandatory fixture and scope:** Three restaurants, menu item INR 250; configurable delay/error simulator.

**Mandatory executable scenarios and acceptance criteria:** Slow dependency times out; breaker opens then recovers; retry storm compared with bounded jitter; bulkhead isolates delivery from checkout; queue full returns explicit overload response; optional delivery estimate degrades safely.

### Week 13: ShopShelf — high-traffic product catalogue

**Business workflow:** Shoppers browse products; seller changes price; cache and reverse proxy serve reads.

**Mandatory fixture and scope:** 10,000 synthetic products, hot SKU P1, two application replicas, Redis and Nginx.

**Mandatory executable scenarios and acceptance criteria:** Cache hit/miss evidence; price update invalidates cache; concurrent misses compare stampede protection; Redis outage falls back with bounded DB load; kill replica and verify remaining service; ETag returns 304.

### Week 14: WarehouseGrid — regional inventory network

**Business workflow:** Warehouse operator updates stock; shopper reads availability across regions.

**Mandatory fixture and scope:** Three fictional regions, 30 SKUs; local PostgreSQL shards and separate replication lab.

**Mandatory executable scenarios and acceptance criteria:** Route SKU to correct shard; simulate hot shard and rebalance plan; observe replica lag and read-your-writes routing; partition and recover; demonstrate fencing or clearly label conceptual failover limits; preserve nonnegative inventory.

### Week 15: MegaSale — fictional nationwide flash sale

**Business workflow:** Shoppers enter waiting room, reserve limited products, pay and receive confirmation.

**Mandatory fixture and scope:** Ten shoppers/three phones baseline; configurable synthetic load; Angular queue UI, admission tokens, inventory, payment simulator.

**Mandatory executable scenarios and acceptance criteria:** Exactly three reservations in baseline; bounded queue rejects overload; define fairness and test it; expired payment releases stock; duplicate checkout safe; hot SKU load experiment; theoretical billion requests/minute capacity worksheet, never actual laptop load.

### Week 16: SeatSprint — cinema ticket booking

**Business workflow:** Customers select seats, hold temporarily and pay; expiry worker releases seats.

**Mandatory fixture and scope:** Screen S1, seats A1–A10, two buyers target A1, configurable hold TTL.

**Mandatory executable scenarios and acceptance criteria:** Only one active hold/confirmed booking for A1; expired hold reusable; stale worker cannot overwrite newer hold; Redis lock loss does not violate DB invariant; duplicate payment and cancellation tested.

### Week 17: ParcelPath Deploy — containerised parcel tracking

**Business workflow:** Customer tracks parcels while operator deploys new service version.

**Mandatory fixture and scope:** Standalone tracking API, seed parcel P1, two app replicas, local kind/k3d and Compose fallback.

**Mandatory executable scenarios and acceptance criteria:** Crash recovery, failed readiness excluded from traffic, bounded OOM lab, rolling update and graceful shutdown; verify service discovery and resource settings; do not require managed Kubernetes.

### Week 18: ReleaseRail — local delivery pipeline for bookstore API

**Business workflow:** Developer commits changes; release engineer validates, deploys and rolls back versions.

**Mandatory fixture and scope:** Book API v1/v2, local build/test scripts, two deployment slots, PostgreSQL migration fixtures.

**Mandatory executable scenarios and acceptance criteria:** Failing test prevents deployment; bad health check keeps old version serving; rollback restores previous version; expand-contract migration supports both versions; secret scanning uses dummy secrets; GitHub Actions optional, local pipeline mandatory.

### Week 19: ClinicDesk — fictional appointment portal

**Business workflow:** Patient books appointment; doctor views assigned bookings; receptionist manages schedules; tenant admin manages users.

**Mandatory fixture and scope:** Two fictional clinics, synthetic users and appointments only; Keycloak realm and roles.

**Mandatory executable scenarios and acceptance criteria:** Expired/wrong-audience token rejected; patient cannot read another patient or tenant; role escalation denied; injection, CSRF/CORS and key rotation tests; no real health data.

### Week 20: StockWatch — observable inventory and recovery lab

**Business workflow:** Operator monitors stock API and responds to incidents; backup operator restores data.

**Mandatory fixture and scope:** 100 synthetic SKUs, request correlation IDs, local telemetry stack and backup fixtures.

**Mandatory executable scenarios and acceptance criteria:** Inject latency and observe metrics/traces; trigger alert; restore backup into separate DB and compare rows/checksums; measure RPO/RTO locally; produce incident timeline and postmortem.

### Week 21: LegacyMart — legacy order migration

**Business workflow:** Customer places orders through legacy interface while new service gradually takes ownership.

**Mandatory fixture and scope:** Runnable legacy Java order module, 20 synthetic orders, facade and new order module.

**Mandatory executable scenarios and acceptance criteria:** Route selected requests to new implementation; compare results; rollback routing; prevent duplicate writes; document migration ownership, reconciliation and governance; no office legacy code.

### Week 22: DeskFlow — multi-tenant helpdesk SaaS

**Business workflow:** Tenant admin onboards staff; agents handle tickets; customers create requests.

**Mandatory fixture and scope:** Tenants Alpha and Beta, 20 tickets each, per-tenant quotas and roles.

**Mandatory executable scenarios and acceptance criteria:** Cross-tenant access denied; noisy tenant throttled while other remains usable; onboarding idempotent; quota exceeded response; compare shared-schema and separate-schema models and estimate costs without cloud billing.

### Week 23: CourierOps — technical leadership rescue project

**Business workflow:** Fictional courier team of ten engineers inherits deliberately flawed shipment service.

**Mandatory fixture and scope:** Synthetic backlog, code with isolated N+1 query and unsafe state transition, corrected runnable version.

**Mandatory executable scenarios and acceptance criteria:** Review finds defects; tests prove fixes; simulate latency incident and stakeholder escalation; create ADR, delegation plan, estimates, risk register and migration plan; use fictional staff and client names.

### Week 24: OpenBazaar Lab — enterprise commerce capstone

**Business workflow:** Customer browses, carts, reserves, pays, tracks orders; seller manages stock; operator monitors system.

**Mandatory fixture and scope:** Angular UI, gateway, catalogue, cart, inventory, order, payment simulator, notification, identity and telemetry; 3 phones/10 buyers baseline.

**Mandatory executable scenarios and acceptance criteria:** End-to-end success, oversell prevention, payment timeout, duplicate events, outbox crash recovery, broker/DB/cache outage, restart reconciliation, access control, backup restore and bounded load; compare modular and distributed deployment; defend architecture and operational cost.

## 5. Documentation contract for EVERY project
- `README.md`: business story, architecture, prerequisites, quick start, test, scenario and stop commands, expected outputs and links to all docs.
- `01-REQUIREMENTS.md`: actors, use cases, acceptance criteria, functional/nonfunctional requirements, explicit invariants, assumptions, scope and exclusions.
- `02-SETUP.md`: separate office-generation and personal-execution instructions; exact software, purpose, version compatibility, Apple Silicon install commands, verification, required disk/RAM, paths, ports and troubleshooting. Reuse installed tools.
- `03-ARCHITECTURE.md`: C4 context/container/component views, deployment, sequence diagrams for success/failure, data flow, schema/ER diagram, boundaries, sync/async choices, scaling evolution, alternatives and trade-offs. Mermaid syntax must be valid; label simulated infrastructure.
- `04-CONCEPTS.md`: deep explanation of every relevant concept, internals, algorithms, semantics, prerequisites, limitations, common misconceptions, when to use/not use, comparison matrix and real-world applications. Explain each technology beyond the subset implemented, explicitly marking what is not demonstrated.
- `05-NOTES.md`: structured study notes, definitions, worked examples, formulas, mental models, production checklist, anti-patterns, revision summary and glossary. Do not duplicate shallow descriptions from the architecture file.
- `06-CODE-WALKTHROUGH.md`: complete tree and full contents of every human-authored source/config/test/build/script file in fenced blocks, plus file-by-file, class-by-class, method-by-method and annotation explanations; explain dependencies, runtime call flow, concurrency, transaction boundaries, exception handling and design decisions. If very large, split into numbered Markdown volumes linked from the index; never omit files. Generated dependency lockfiles and standard generated wrappers may be referenced rather than duplicated, with reason and reproduction steps.
- `07-CONFIGURATION.md`: exact file/path/property, default and alternate values, environment overrides, why each matters, restart requirements, tuning consequences, resource profiles, port conflicts and secret handling.
- `08-RUNBOOK.md`: clean-machine bootstrap, start order, readiness, sample requests, logs, health, stop/reset, backup/restore where applicable, troubleshooting decision tree and cleanup. Destructive reset must be explicit and opt-in.
- `09-SCENARIOS.md`: indexed scenarios with business context, initial state, exact commands, fault injection, expected status/body/log/metric/DB evidence, invariants, recovery, cleanup, pass/fail criteria and real production implications.
- `10-TESTING.md`: unit, integration, concurrency, contract, end-to-end and failure tests as appropriate; deterministic data, automated assertions, negative tests and limitations. Testcontainers with ARM-compatible images when useful; allow Compose integration alternative.
- `11-PERFORMANCE.md`: workload assumptions, throughput, p50/p95/p99, error rates, saturation, connection pool sizing, Little's Law, CPU/memory/disk/network constraints, load scripts, sample result template, tuning experiments and interpretation. Label predicted numbers, never invent measurements.
- `12-SECURITY.md`: threat model, trust boundaries, least privilege, input validation, auth, secrets, sensitive logging, dependency scanning, abuse cases and lab-only shortcuts.
- `13-QUESTIONS.md`: at least 25 substantive interview questions with answers, follow-ups and trade-offs; include debugging, design, coding and scenario questions, plus five senior architect defense questions.
- `14-CLOUD-MAPPING.md`: production cloud service, local substitute, equivalent semantics, differences, migration implications and operational responsibilities. No cloud deployment required.
- `15-LEADERSHIP.md`: stakeholder discussion, requirement clarification, ADR defense, team delegation, risk register, estimation, code review and incident communication.
- `16-DAILY-LESSONS.md`: six daily sessions, each 20 min concepts + 20 min design + 30 min code + 10 min failure simulation + 10 min communication/interview; specific reading, commands, expected learning and homework. Include optional seventh-day revision and mastery rubric.
- `17-VERIFICATION.md`: generation checklist, exact commands to validate on personal machine, known limitations, unverified dependencies, pending tests and results template. Initial status must be GENERATED / NOT EXECUTED unless actual execution evidence is supplied.
- `adr/`: numbered ADRs with context, options, decision, consequences, reversibility and evidence. Include rejected alternatives.

## 6. Local cloud equivalents
| Cloud capability | Local implementation | Important distinction |
|---|---|---|
| AWS SQS / Azure Service Bus | RabbitMQ durable queues | Not API-compatible; compare visibility timeout, acknowledgements, DLQ, ordering and FIFO semantics; optional compatible emulator only if verified free |
| SNS / EventBridge | RabbitMQ exchanges or Kafka | Routing and delivery semantics differ |
| MSK / Event Hubs | Apache Kafka single-node KRaft | No managed multi-AZ guarantees |
| RDS / Azure Database | PostgreSQL containers | Backups, replication and failover are our responsibility |
| DynamoDB | DynamoDB Local where compatible, or PostgreSQL/MongoDB comparison | Alternative databases do not reproduce DynamoDB semantics |
| ElastiCache | Redis | Local node does not provide managed HA |
| S3 / Blob Storage | S3-compatible local object store such as MinIO if a suitable freely usable ARM64 release is available; otherwise verified local S3 emulator | Verify API subset, licensing and availability; no managed durability |
| Lambda / Azure Functions | Spring Cloud Function or local Java function runner | Cold starts, IAM and managed scaling not reproduced |
| API Gateway / ALB | Spring Cloud Gateway / Nginx | Managed quotas and integrations differ |
| CloudFront | Nginx HTTP cache | No geographic edge network |
| EKS / AKS / ECS | kind or k3d / Docker Compose | Single laptop is not a multi-AZ cluster |
| Cognito / Entra ID | Keycloak | Identity federation and IAM differ |
| Secrets Manager / Key Vault | local secrets files or verified free OpenBao profile | Do not commit secrets; local mode is not production security |
| CloudWatch / Azure Monitor / X-Ray | Prometheus, Grafana, OpenTelemetry, Jaeger | Managed retention and operations differ |
| Route 53 | local DNS or hosts entries, Docker DNS | No global DNS failover |
| SES / email delivery | Mailpit | No real outbound email |
| Step Functions | explicit Java saga orchestrator | Managed workflow durability must be implemented/tested |
| OpenSearch Service | local OpenSearch lightweight optional profile or PostgreSQL full-text search comparison | Search engines have different features and memory costs |

Explain real cloud architecture and service semantics without requiring cloud execution. Do not imply all substitutes are API-compatible. Check license and ARM64 availability before selecting optional tools; if uncertain document a fallback and verification step.

## 7. Scenario and code quality rules
For each project generate `scripts/start.sh`, `stop.sh`, `health.sh`, `seed.sh`, `test.sh`, `run-scenario.sh` or equivalent with a documented invocation. Include a guarded `reset.sh` only where needed. Scripts must fail clearly, use bounded waits, avoid sudo, and not touch unrelated containers or files. Use a unique Compose project name. Provide executable permission commands and macOS-compatible shell syntax. Include curl examples and automated assertions. Scenarios must be repeatable from a known state. Include at least one intentionally flawed baseline where educationally useful, isolated from the correct implementation and clearly marked. Never expose insecure lab endpoints beyond localhost. Use timeouts and bounded resources for failure injection.

Every project must have an acceptance matrix linking requirement → implementation file → scenario → test → evidence. Include at least happy path, invalid input, concurrency or contention where applicable, dependency failure, recovery, duplicate/retry behavior, and operational visibility. Mark non-applicable cases with reasons. Use real PostgreSQL for locking/isolation tests, not H2 substitutes. Use deterministic concurrency barriers instead of relying only on sleeps. Separate performance experiments from correctness assertions.

### Mandatory flash-sale design detail
Allow all ten customers to add to cart without reserving stock. At checkout, use an atomic conditional update such as `UPDATE inventory SET available = available - :qty WHERE sku = :sku AND available >= :qty` and check affected rows inside a transaction with reservation persistence. Validate positive quantities, enforce nonnegative stock, use idempotency keys and unique constraints. Three units and ten distinct requests must yield exactly three successful reservations and seven stock rejections under healthy conditions. Add reservation expiry, payment simulation, compensation and reconciliation in later stages. Do not promise strict FIFO from database locking or Kafka alone; implement and define admission fairness explicitly if required. Explain why virtual threads do not increase database capacity. Show pool sizing using transaction hold time and database saturation measurements, total connections across replicas, bounded admission, timeouts, queue limits and backpressure. For the hypothetical billion requests/minute (~16.67 million/sec), calculate assumptions for cache hit ratio, checkout fraction, write amplification and shard capacity; do not attempt that load locally. Show how architecture evolves from single service to distributed system.

## 8. Generation workflow and continuity
Generate in order: root files, then projects 01–24. Do not ask me to choose projects or architectures again. For each project first create manifest and acceptance criteria, then complete implementation, tests/scripts, then documentation, then static consistency review. If artifact/file tools exist, write files directly; otherwise emit exact relative path and complete fenced file content in manageable batches. Never say a file exists unless actually created. Do not use PDF generation. Avoid unnecessary repeated content in chat when files can be written directly.

Maintain `GENERATION_MANIFEST.md` with every required file, status (pending/generated/statically reviewed/executed), project progress, exact next file, unresolved compatibility checks and test evidence. Maintain `PROGRESS.md` separately for my learning progress. Never mark learning complete merely because code was generated. At context/output limits, finish the current file, update manifest and provide a concise continuation instruction; do not silently truncate or claim background execution. Continue automatically while the environment supports it; otherwise resume from the manifest on my next request. Do not regenerate completed files unless correcting a documented issue. Keep project dependencies consistent and cross-reference prior concepts.

## 9. Completion criteria
All 24 independent project folders, 144 daily lessons, all required documentation, actual source and test files, scenario scripts, architecture diagrams, local setup and cloud mapping must be present. Include a root index of architecture styles, patterns, technologies and where each is demonstrated. Provide a final coverage matrix, unresolved issues and personal-machine verification order. Do not claim the projects are runnable-verified until I execute the tests and supply results. Generation is complete only when the manifest has no missing required files; execution verification is a separate milestone.

## 10. Start instruction
Begin now with the root repository files and Week 01. Follow the fixed curriculum through Week 24. Do not merely return a summary of this prompt. Generate the actual artifacts. Treat this file as the authoritative specification and preserve it in the repository. When I supply an execution error from my personal Mac, diagnose it, provide copyable commands and complete corrected files, and update the manifest. Teach me to defend every architectural decision, not just to run the code.
