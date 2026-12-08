# CLOUD_EQUIVALENCE - Local-to-Cloud Mapping for the Whole Curriculum

Status: GENERATED / NOT EXECUTED. This is a reference document. Nothing in it was run, priced, or benchmarked.

Scope: every week of the Senior Architect Masterclass (`week-01` ... `week-24`). The seed table is section 6 of the authoritative specification, `spec/Senior_Architect_Claude_Master_Prompt_v3.md`. This file expands it. Each week also carries its own `14-CLOUD-MAPPING.md` inside its `week-NN/` folder, and those per-week files must agree with this one.

Sibling documents: `ARCHITECTURE_CATALOG.md` (where each pattern and technology is demonstrated) and `CAPACITY_MODEL.md` (the calculation model; its section 14 explains why laptop numbers diverge from production).

All businesses, data, users and prices in this curriculum are fictional. Every project is an educational simulation, not a claim about any real company's internal design.

---

## 1. Ground rules

### 1.1 No cloud account, no paid service

- No lab in this curriculum requires a cloud account, a cloud credential, a paid managed service, a paid licence, or a real payment, email or SMS provider.
- Every cloud capability is represented by a local, free substitute that runs on the personal Apple Silicon MacBook Air (16 GB unified RAM, 256 GB SSD).
- Initial dependency and container-image downloads need internet access. After the first download the labs are designed to run offline.
- Cloud service names below are used for vocabulary and architecture reasoning only. Nothing here asks you to create, deploy to, or pay for any cloud resource.
- If you later choose to deploy to a cloud, that is outside this curriculum and every price, quota, limit and feature must be re-checked against the provider's current documentation.

### 1.2 Substitutes are not emulators

A local substitute reproduces the semantics worth learning (acknowledgement, visibility, consistency, routing, expiry). It does not reproduce the provider's API, durability, scaling, quotas, IAM, billing, or failure behaviour. Unless an entry says otherwise, assume NOT API-compatible. Any "compatible emulator" mentioned as optional must be verified for licence, ARM64 support and API coverage before use.

### 1.3 Honesty labels used in this file

| Label | Meaning |
|---|---|
| GENERATED / NOT EXECUTED | Text or source exists; nothing was run. |
| VERIFY ON THE MAC | An availability, licence, version or architecture claim that must be checked on the execution machine before relying on it. |
| ILLUSTRATIVE | An example built from stated assumptions; not a measurement and not a price. |
| NOT REPRODUCED LOCALLY | A cloud property that the lab cannot demonstrate. |

Product names, service names and feature sets change. Treat every cloud name as "as understood at generation time" and confirm against current provider documentation.

---

## 2. How to read each capability entry

Every entry in section 4 uses the same ten fields:

| Field | Question it answers |
|---|---|
| Production service | What would an AWS or Azure deployment use? |
| Local substitute | What do the labs run instead? |
| Equivalent semantics | What behaviour carries over honestly? |
| Differences / NOT reproduced | What the lab cannot show you. |
| Responsibilities that move to you | What the cloud provider would do that you do by hand (or not at all) locally. |
| Migration implications | What changes in code, config and operations when moving to the managed service. |
| Weeks | Which `week-NN` projects use it. |
| Verification, licence, ARM64 | What to check on the Mac before use. |

---

## 3. Summary map

| # | Capability | AWS (production) | Azure (production) | Local substitute | Weeks |
|---|---|---|---|---|---|
| 4.1 | Queues | SQS | Service Bus queues | RabbitMQ durable queues | 10, 11, 12, 15, 24 |
| 4.2 | Pub/sub and event routing | SNS, EventBridge | Service Bus topics, Event Grid | RabbitMQ exchanges, Kafka topics | 08, 10, 11, 24 |
| 4.3 | Streaming | MSK, Kinesis Data Streams | Event Hubs | Apache Kafka single-node KRaft | 08, 11, 24 |
| 4.4 | Relational database | RDS, Aurora | Azure Database for PostgreSQL | PostgreSQL containers | 02, 03, 06, 07, 10, 13, 14, 16, 18, 20, 21, 22, 24 |
| 4.5 | Document and wide-column | DynamoDB, DocumentDB, Keyspaces | Cosmos DB | MongoDB replica set, Cassandra (optional), DynamoDB Local (optional) | 03, 13, 14, 21 |
| 4.6 | Cache | ElastiCache, MemoryDB | Azure Cache for Redis | Redis, Caffeine | 01, 13, 15, 16, 24 |
| 4.7 | Object storage | S3 | Blob Storage | S3-compatible local store if verified | optional: 18, 20 |
| 4.8 | Functions | Lambda | Azure Functions | Spring Cloud Function or plain Java runner | conceptual |
| 4.9 | API gateway and load balancer | API Gateway, ALB | API Management, Application Gateway | Spring Cloud Gateway, Nginx | 09, 13, 17, 18, 24 |
| 4.10 | CDN | CloudFront | Front Door, Azure CDN | Nginx HTTP cache | 13, 15 |
| 4.11 | Container orchestration | EKS, ECS | AKS, Container Apps | kind or k3d, Docker Compose | 17, 18, 24 |
| 4.12 | Identity | Cognito, IAM | Entra ID, managed identities | Keycloak | 19, 22, 24 |
| 4.13 | Secrets | Secrets Manager, KMS | Key Vault | local secrets files, optional OpenBao | 18, 19 |
| 4.14 | Observability | CloudWatch, X-Ray | Azure Monitor, Application Insights | Prometheus, Grafana, OpenTelemetry, Jaeger | 12, 15, 20, 24 |
| 4.15 | DNS | Route 53 | Azure DNS, Traffic Manager | Docker DNS, hosts entries | 04, 09, 17 |
| 4.16 | Email | SES | Communication Services Email | Mailpit | 11, 24 |
| 4.17 | Workflow and saga | Step Functions | Durable Functions, Logic Apps | explicit Java saga orchestrator | 10, 24 |
| 4.18 | Search | OpenSearch Service | Azure AI Search | PostgreSQL full-text, optional local OpenSearch | 13 |

The "Weeks" column follows the curriculum table (spec section 4 and section 7A.C). Where a capability has no mandatory week it says so; any optional use must be recorded in that week's own `14-CLOUD-MAPPING.md`.

---

## 4. Capability entries

### 4.1 Queues

| Field | Entry |
|---|---|
| Production service | AWS: SQS standard and FIFO queues. Azure: Service Bus queues (also Storage Queues for simple cases). |
| Local substitute | RabbitMQ with durable queues, publisher confirms, manual consumer acknowledgements, dead-letter exchanges. |
| Equivalent semantics | At-least-once delivery with explicit acknowledgement; redelivery of unacknowledged messages; dead-letter handling after repeated failure; consumer-side idempotency still required. |
| Differences / NOT reproduced | SQS uses a visibility timeout and a redrive policy; RabbitMQ uses channel-bound acknowledgements and requeue on channel close. Service Bus uses peek-lock with lock duration, sessions for ordered groups and built-in duplicate detection. SQS FIFO and Service Bus sessions have documented ordering scopes and throughput limits that RabbitMQ queues do not mirror. Managed scaling, quotas, regional replication and cross-AZ durability are NOT REPRODUCED LOCALLY. Not API-compatible. |
| Responsibilities that move to you | Broker upgrades, disk and memory alarms, cluster formation and quorum queue tuning, TLS, user and permission management, capacity monitoring, backup of definitions. |
| Migration implications | Replace the AMQP client with the provider SDK; re-express retry as visibility timeout or lock renewal; re-map DLQ configuration; revisit ordering assumptions (FIFO group id or session id); add IAM or Entra roles instead of broker users. |
| Weeks | `week-10` (outbox relay), `week-11` (RabbitMQ profile), `week-12` (bounded queues), `week-15` (admission queue), `week-24` (capstone). |
| Verification, licence, ARM64 | VERIFY ON THE MAC: RabbitMQ image publishes an arm64 variant; licence believed open source (check current terms). An SQS or Service Bus emulator is optional only if verified free and ARM64-capable; the curriculum does not depend on one. |

### 4.2 Pub/sub and event routing

| Field | Entry |
|---|---|
| Production service | AWS: SNS (fan-out), EventBridge (rule-based routing, schema registry). Azure: Service Bus topics and subscriptions, Event Grid. |
| Local substitute | RabbitMQ topic and fanout exchanges; Kafka topics with several consumer groups. |
| Equivalent semantics | One publisher, many independent subscribers; filtering by routing key or attribute; each subscriber gets its own copy. |
| Differences / NOT reproduced | SNS to SQS fan-out, EventBridge archive and replay, Event Grid push delivery with retry schedules and managed dead-lettering are NOT REPRODUCED. Kafka consumer groups retain history, whereas classic pub/sub services usually do not. Routing and delivery semantics differ between all four. |
| Responsibilities that move to you | Subscription lifecycle, schema governance, poison-message policy per subscriber, ordering expectations. |
| Migration implications | Event envelope and schema versioning matter more than transport; keep handlers idempotent so a transport change only changes the adapter. |
| Weeks | `week-08`, `week-10`, `week-11`, `week-24`. |
| Verification, licence, ARM64 | Same checks as 4.1 and 4.3. |

### 4.3 Streaming

| Field | Entry |
|---|---|
| Production service | AWS: MSK (managed Kafka), Kinesis Data Streams. Azure: Event Hubs (offers a Kafka-compatible endpoint; verify protocol and feature coverage). |
| Local substitute | Apache Kafka, single node, KRaft mode (no ZooKeeper). |
| Equivalent semantics | Partitioned append-only log, offsets, consumer groups, retention-based replay, ordering per partition only, rebalance behaviour. |
| Differences / NOT reproduced | No multi-broker replication, no rack or AZ awareness, no `min.insync.replicas` behaviour under real broker loss, no managed upgrades. Kinesis shards and Event Hubs partitions have their own throughput units and limits. Single-node outage means total outage, which is a different failure from a partial broker loss. |
| Responsibilities that move to you | Broker sizing, partition count decisions (hard to reduce later), retention and disk, replication factor, rebalancing, upgrades, security configuration. |
| Migration implications | Partition key choice determines ordering and hot-partition risk in production; consumer lag alerts move to provider metrics; idempotent producers and transactional semantics must be re-validated on the real cluster. |
| Weeks | `week-08` (event store comparison, optional), `week-11` (Kafka profile), `week-24`. |
| Verification, licence, ARM64 | VERIFY ON THE MAC: pinned Kafka image tag has an arm64 variant and supports KRaft single-node; licence believed Apache 2.0. Memory is significant; run one heavy profile at a time (spec section 2). |

### 4.4 Relational database

| Field | Entry |
|---|---|
| Production service | AWS: RDS for PostgreSQL, Aurora PostgreSQL. Azure: Azure Database for PostgreSQL flexible server. |
| Local substitute | PostgreSQL in a container with a named volume; separate containers for shard and replica labs. |
| Equivalent semantics | SQL, ACID transactions, MVCC, isolation levels, constraints, indexes, query plans, locking, streaming replication behaviour (week 14 lab). |
| Differences / NOT reproduced | Managed automated backups, point-in-time recovery, multi-AZ synchronous failover, storage auto-scaling, parameter groups, engine patching windows, Aurora's distributed storage layer. Aurora is not "PostgreSQL on a different disk"; some behaviour and limits differ. |
| Responsibilities that move to you | Backup and restore drills (week 20), replication setup, failover and fencing (week 14 is conceptual for fencing), vacuum and bloat monitoring, upgrades, connection limits. |
| Migration implications | Connection budget changes (managed proxies such as RDS Proxy exist; verify), extension availability varies, failover causes connection resets that clients must survive, backups are tested by restore not by configuration. |
| Weeks | `week-02`, `03`, `06`, `07`, `10`, `13`, `14`, `16`, `18`, `20`, `21`, `22`, `24`. |
| Verification, licence, ARM64 | VERIFY ON THE MAC: PostgreSQL official image has an arm64 variant; PostgreSQL licence is permissive. Real PostgreSQL, not H2, is mandatory for locking and isolation tests (spec section 7). |

### 4.5 Document and wide-column databases

| Field | Entry |
|---|---|
| Production service | AWS: DynamoDB, DocumentDB (MongoDB-compatible API, not MongoDB itself), Keyspaces (Cassandra-compatible). Azure: Cosmos DB (multiple APIs, including MongoDB and Cassandra compatibility). MongoDB Atlas is available on either cloud. |
| Local substitute | MongoDB as a local replica set (needed for multi-document transactions); optional bounded Cassandra; DynamoDB Local only where verified compatible; PostgreSQL as the comparison baseline. |
| Equivalent semantics | MongoDB: embedding versus referencing, document atomicity, schema validation, replica-set transactions, indexes. Cassandra: partition design, tunable consistency, query-first modelling. |
| Differences / NOT reproduced | Alternative databases do not reproduce DynamoDB semantics (partition and sort keys, capacity modes, conditional writes, global tables). A single-node Cassandra cannot show tunable consistency across replicas; a three-node local ring still shares one machine's failure domain. Cosmos DB consistency levels and request-unit billing are NOT REPRODUCED. Compatibility APIs differ in supported features. MongoDB does support multi-document ACID transactions; the lab compares trade-offs, not a capability gap. |
| Responsibilities that move to you | Replica-set operations, shard keys, compaction and repair (Cassandra), index memory, backup, upgrades. |
| Migration implications | Data model is the migration: access patterns decide partition keys; hot partitions appear only at production skew; transaction scope may be narrower on managed services. |
| Weeks | `week-03` (MongoDB transfer variant), `week-13` (catalogue comparison), `week-14` (Cassandra event history, not stock reservation), `week-21` (relational-to-document migration drill). |
| Verification, licence, ARM64 | VERIFY ON THE MAC: MongoDB and Cassandra images for arm64; MongoDB server is under a source-available licence (SSPL) and not OSI open source, check terms; Cassandra believed Apache 2.0; DynamoDB Local is distributed under AWS terms, check before use. Cassandra and OpenSearch-class profiles need an explicit resource preflight and a documented fallback. |

### 4.6 Cache

| Field | Entry |
|---|---|
| Production service | AWS: ElastiCache (Redis OSS, Valkey, Memcached), MemoryDB. Azure: Azure Cache for Redis (product naming has been evolving; verify current offering). |
| Local substitute | Redis single node; Caffeine in-process cache. |
| Equivalent semantics | Key/value with TTL, eviction policy, atomic operations, cache-aside pattern, hit ratio, stampede and hot-key behaviour. |
| Differences / NOT reproduced | Managed HA (replica promotion, multi-AZ), cluster mode slot migration, in-transit and at-rest encryption defaults, network latency between app and cache across AZs. A local Redis on loopback has near-zero network cost. MemoryDB offers durability semantics that plain cache does not. |
| Responsibilities that move to you | Eviction policy and memory limits, persistence choice, failover handling in clients, hot-key mitigation. A Redis lock is a hint, never correctness authority (week 16). |
| Migration implications | Client must tolerate failover and timeouts; TTL jitter and request coalescing remain application code; cache outage fallback must be bounded so the database is not flattened. |
| Weeks | `week-01` (in-process bounded cache), `week-13`, `week-15`, `week-16`, `week-24`. |
| Verification, licence, ARM64 | VERIFY ON THE MAC: Redis licence terms have changed across releases; check the licence of the pinned version and consider a compatible fork if required. arm64 images exist for common distributions; confirm. |

### 4.7 Object storage

| Field | Entry |
|---|---|
| Production service | AWS: S3. Azure: Blob Storage. |
| Local substitute | An S3-compatible local object store such as MinIO if a freely usable ARM64 release is available; otherwise a verified local S3 emulator; otherwise a plain mounted directory. |
| Equivalent semantics | Bucket and key namespace, put/get/list, presigned-URL style access, immutable-object habits (artifact and backup storage). |
| Differences / NOT reproduced | Eleven-nines style managed durability, cross-region replication, lifecycle tiers, versioning and object lock guarantees, IAM and bucket policy evaluation, request-rate scaling. Verify the API subset the emulator supports. |
| Responsibilities that move to you | Everything about durability: copies, checksums, retention, deletion safety. |
| Migration implications | Swap endpoint and credentials; move from path-style to the provider's addressing; add bucket policies and encryption configuration; model egress and request costs. |
| Weeks | No week mandates it. Optional for artifact storage in `week-18` and backup fixtures in `week-20`; also appears in the worked example in section 8. |
| Verification, licence, ARM64 | VERIFY ON THE MAC: the candidate's current licence, whether prebuilt ARM64 images are still published, and the supported API subset. If any check fails, use the directory fallback and say so in that week's docs. |

### 4.8 Functions

| Field | Entry |
|---|---|
| Production service | AWS: Lambda. Azure: Azure Functions. |
| Local substitute | Spring Cloud Function or a small local Java function runner. |
| Equivalent semantics | Stateless handler invoked per event, input/output contract, idempotent handling, at-least-once triggers. |
| Differences / NOT reproduced | Cold starts, managed scaling to zero and out, per-invocation billing, concurrency limits, IAM execution roles, trigger integrations and event-source retry policies. |
| Responsibilities that move to you | Locally: lifecycle and scaling of the runner. In cloud: timeouts, concurrency caps, downstream connection limits (many concurrent invocations can exhaust a database pool; see `CAPACITY_MODEL.md`). |
| Migration implications | Packaging changes; shared-nothing assumption; connection reuse and database proxying matter; JVM start-up cost needs deliberate treatment. |
| Weeks | Conceptual comparison only; the curriculum table assigns no function-based project. |
| Verification, licence, ARM64 | VERIFY ON THE MAC: Spring Cloud Function version compatible with the pinned Spring Boot 4.x baseline; do not assume. |

### 4.9 API gateway and load balancer

| Field | Entry |
|---|---|
| Production service | AWS: API Gateway (managed APIs), Application Load Balancer. Azure: API Management, Application Gateway, Front Door, Azure Load Balancer. |
| Local substitute | Spring Cloud Gateway (application-level routing, filters); Nginx (reverse proxy, load balancing, caching). |
| Equivalent semantics | Path routing, header transformation, timeouts, retries, rate limiting, round-robin balancing, health-based exclusion. |
| Differences / NOT reproduced | Managed quotas and usage plans, API keys and developer portal, WAF integration, TLS certificate management, cross-AZ balancing and connection draining behaviour, managed autoscaling of the gateway itself. |
| Responsibilities that move to you | Locally you own the gateway as a single point of failure; gateway timeouts must be coordinated with upstream timeouts (week 04 timeout budgets). |
| Migration implications | Idle timeout and request size limits of the managed service shape client behaviour; retry policy at gateway and client can multiply load (week 12). |
| Weeks | `week-09`, `week-13`, `week-17` (ingress), `week-18` (slot routing), `week-24`. |
| Verification, licence, ARM64 | VERIFY ON THE MAC: Spring Cloud Gateway release compatible with the pinned Spring Boot; Nginx image arm64 variant; Nginx is believed permissively licensed. |

### 4.10 CDN

| Field | Entry |
|---|---|
| Production service | AWS: CloudFront. Azure: Front Door and Azure CDN (verify current product lineup). |
| Local substitute | Nginx HTTP cache in front of the application. |
| Equivalent semantics | Cache-Control and ETag handling, conditional requests returning 304, cache keys, TTL, invalidation by purge, origin shielding as a concept. |
| Differences / NOT reproduced | No geographic edge network, no anycast, no regional latency differences, no managed DDoS absorption, no edge compute. One Nginx on one laptop cannot show cache locality per region. |
| Responsibilities that move to you | Cache key design, purge strategy, correct `Vary` handling, never caching personalised or authorised responses by mistake. |
| Migration implications | Invalidation latency and cost are provider-specific; origin must still survive a cold edge (see `CAPACITY_MODEL.md` sections 6 and 8). |
| Weeks | `week-13` (Nginx cache, ETag 304), `week-15` (capacity worksheet, conceptual). |
| Verification, licence, ARM64 | VERIFY ON THE MAC: Nginx image arm64; proxy-cache directives work as documented in the pinned version. |

### 4.11 Container orchestration

| Field | Entry |
|---|---|
| Production service | AWS: EKS, ECS (with Fargate or EC2). Azure: AKS, Azure Container Apps. |
| Local substitute | kind or k3d (single-host Kubernetes), Docker Compose as fallback. |
| Equivalent semantics | Probes, readiness exclusion from traffic, rolling update, resource requests and limits, service discovery, graceful shutdown, restart on crash, OOM kill. |
| Differences / NOT reproduced | Multi-node scheduling, node failure, AZ spread, cluster autoscaler, managed control plane SLA, cloud load balancer integration, managed node upgrades. A single laptop is not a multi-AZ cluster. kind and k3d share the host kernel via the Docker VM. |
| Responsibilities that move to you | Locally: everything. In cloud with managed Kubernetes: still node pools, add-ons, manifests, resource sizing, and upgrade planning. |
| Migration implications | Ingress controller and load balancer annotations are provider-specific; storage classes differ; pod disruption budgets and topology spread only matter with several nodes. |
| Weeks | `week-17`, `week-18`, `week-24`. |
| Verification, licence, ARM64 | VERIFY ON THE MAC: kind or k3d versions, arm64 node images, memory footprint; optional sequential profile with resource preflight and a documented Compose fallback that does not claim cluster guarantees. |

### 4.12 Identity

| Field | Entry |
|---|---|
| Production service | AWS: Cognito (user pools), IAM for workload and operator access. Azure: Microsoft Entra ID (and its customer-facing offerings), managed identities, Azure RBAC. |
| Local substitute | Keycloak with an imported fictional realm and roles. |
| Equivalent semantics | OAuth 2.0 and OIDC flows, JWT issuance and validation (issuer, audience, expiry), roles, token refresh, key rotation via JWKS. |
| Differences / NOT reproduced | Identity federation with enterprise directories, conditional access, MFA services, managed user pools at scale, cloud IAM policy evaluation (a different system from application authorization), workload identity to cloud resources. |
| Responsibilities that move to you | Realm backup, key rotation, patching, session and token lifetime policy, brute-force protection tuning. |
| Migration implications | Issuer URL, JWKS endpoint and claim names change; custom claims mapping differs; tenant model (realm versus tenant claim) needs deliberate redesign. |
| Weeks | `week-19`, `week-22` (tenant roles), `week-24`. |
| Verification, licence, ARM64 | VERIFY ON THE MAC: Keycloak image arm64 variant and memory footprint; Keycloak believed Apache 2.0. Synthetic users only, never real health or personal data. |

### 4.13 Secrets

| Field | Entry |
|---|---|
| Production service | AWS: Secrets Manager, Systems Manager Parameter Store, KMS for keys. Azure: Key Vault. |
| Local substitute | Local secrets files outside version control, or an optional OpenBao profile if verified free. |
| Equivalent semantics | Separation of config from secret, injection at runtime, rotation as a procedure, least-privilege access. |
| Differences / NOT reproduced | Managed encryption with hardware-backed key protection, audit trails, automated rotation integrations, access policies bound to cloud identities. Local mode is not production security. |
| Responsibilities that move to you | Locally: generating, storing and rotating everything; never committing secrets. In this curriculum all values are dummy lab values (week 18 secret scanning uses dummy secrets). |
| Migration implications | Move to workload identity instead of static credentials; add rotation hooks; separate secret from config in deployment manifests. |
| Weeks | `week-18`, `week-19`. |
| Verification, licence, ARM64 | VERIFY ON THE MAC: OpenBao availability, arm64 image, and licence (believed MPL 2.0) before including any profile. |

### 4.14 Observability

| Field | Entry |
|---|---|
| Production service | AWS: CloudWatch (logs, metrics, alarms), X-Ray, managed Prometheus and Grafana offerings. Azure: Azure Monitor, Application Insights, Log Analytics, managed Grafana. |
| Local substitute | Prometheus, Grafana, OpenTelemetry (instrumentation and collector), Jaeger. |
| Equivalent semantics | Metrics scraping and queries, dashboards, alert rules, distributed traces with correlation IDs, SLI and SLO calculation. |
| Differences / NOT reproduced | Managed retention and cost controls, cardinality limits and billing, cross-account aggregation, anomaly detection, managed on-call integration. Local retention is whatever the volume holds. |
| Responsibilities that move to you | Storage sizing, retention, dashboard and alert maintenance, collector configuration, protecting telemetry endpoints (bind to localhost). |
| Migration implications | Keep instrumentation vendor-neutral (OpenTelemetry) so the exporter, not the code, changes; cardinality discipline matters because managed services price by volume. |
| Weeks | `week-12`, `week-15`, `week-20`, `week-24`. |
| Verification, licence, ARM64 | VERIFY ON THE MAC: arm64 images for each component; Grafana is believed AGPL-licensed (check obligations if you redistribute); Prometheus and Jaeger believed Apache 2.0. Run the lightest telemetry profile that answers the question. |

### 4.15 DNS

| Field | Entry |
|---|---|
| Production service | AWS: Route 53. Azure: Azure DNS, Traffic Manager, Front Door for global routing. |
| Local substitute | Docker's embedded DNS, Kubernetes service DNS in kind or k3d, hosts-file entries. |
| Equivalent semantics | Name resolution, TTL and caching effects, service discovery by name, resolution failures as a distinct failure class. |
| Differences / NOT reproduced | Global DNS failover, health-checked records, latency-based and geo routing, resolver caching across the internet, propagation delay. |
| Responsibilities that move to you | Locally: hosts entries are manual and undo-able; none of this validates real propagation behaviour. |
| Migration implications | TTL choice drives failover time; clients and JVMs may cache DNS longer than expected (verify the JVM DNS cache settings you rely on). |
| Weeks | `week-04` (DNS concepts), `week-09` (discovery), `week-17` (cluster DNS). |
| Verification, licence, ARM64 | Nothing to install; hosts-file edits need your own approval on the Mac and are documented per week. Avoid anything requiring sudo unless the week's setup document says so and you agree. |

### 4.16 Email

| Field | Entry |
|---|---|
| Production service | AWS: SES. Azure: Azure Communication Services Email. |
| Local substitute | Mailpit (local SMTP sink with web UI). |
| Equivalent semantics | SMTP submission, message content and headers visible to the tester, retry and failure handling in the sender. |
| Differences / NOT reproduced | No real outbound delivery, no sender reputation, bounce and complaint feedback, DKIM, SPF and DMARC alignment, sandbox and production access gating, sending quotas. No real SMS either; SMS is simulated by a local sink. |
| Responsibilities that move to you | In production: domain authentication, suppression lists, bounce handling. Locally: none of these exist. |
| Migration implications | Delivery is asynchronous and lossy at the edges; the notification record must distinguish "handed to provider" from "delivered". |
| Weeks | `week-11` (NotifyHub), `week-24`. |
| Verification, licence, ARM64 | VERIFY ON THE MAC: Mailpit arm64 image; licence believed MIT. |

### 4.17 Workflow and saga

| Field | Entry |
|---|---|
| Production service | AWS: Step Functions. Azure: Durable Functions, Logic Apps. |
| Local substitute | An explicit Java saga orchestrator with a persisted state table, outbox and inbox. |
| Equivalent semantics | Ordered steps, compensation on failure, retries with backoff, persisted progress, timeouts, manual intervention path. |
| Differences / NOT reproduced | Managed workflow durability, execution history, visual debugging, built-in integrations, service-level execution limits. Durability that a managed engine supplies must be implemented and tested by you locally. |
| Responsibilities that move to you | Persisted state correctness, crash recovery, stuck-saga detection, reconciliation jobs. |
| Migration implications | State machine definitions move from Java code to a provider DSL; idempotency of every step becomes mandatory; timeouts and payload size limits are provider-specific. |
| Weeks | `week-10`, `week-24`. |
| Verification, licence, ARM64 | Pure Java; no extra install. |

### 4.18 Search

| Field | Entry |
|---|---|
| Production service | AWS: OpenSearch Service. Azure: Azure AI Search (not OpenSearch-compatible; different query model). |
| Local substitute | PostgreSQL full-text search (default), optional lightweight local OpenSearch profile. |
| Equivalent semantics | Tokenisation, ranking, filters, prefix and autocomplete approaches, index versus source-of-truth separation. |
| Differences / NOT reproduced | Distributed shard and replica allocation, managed snapshots, relevance tuning at scale, analyzers and plugins breadth, cluster health states under real node loss. Search engines differ in features and memory cost. |
| Responsibilities that move to you | Reindexing, mapping changes (usually require rebuild), heap sizing, snapshots. |
| Migration implications | Treat the index as a rebuildable projection; plan zero-downtime reindex; relevance tests are separate from correctness tests. |
| Weeks | `week-13` (PostgreSQL full-text versus optional OpenSearch); FindFast design exercise in the system design cases. |
| Verification, licence, ARM64 | VERIFY ON THE MAC: OpenSearch image arm64, JVM heap fit within the resource preflight; OpenSearch believed Apache 2.0. Sequential profile only, with a documented fallback that does not claim cluster behaviour. |

---

## 5. What a single laptop can never validate

These properties require production-like infrastructure and separate validation. A passing local lab says nothing about them.

| Property | Why a laptop cannot show it | What the lab can still teach |
|---|---|---|
| Multi-AZ availability | One machine is one failure domain; no independent power, network or hardware | Failure handling code paths (timeouts, retries, reconnect) |
| Geographic edge behaviour | No distance, no regional caches, no anycast | Cache-control correctness, 304 handling, cache key design |
| Managed failover | No automatic replica promotion with real detection and DNS or endpoint switching times | Application behaviour when connections drop; fencing as a concept |
| Real million-user load | The load generator and system under test share one CPU, memory and loopback network | Bottleneck order, saturation shape, correctness under contention |
| Network partitions between sites | Loopback does not partition | Controlled fault injection (for example a proxy that drops traffic) |
| Provider quotas and throttling | Not present | Designing for 429 and 503 responses |
| Durability claims | Local volumes are one disk | Backup and restore procedure, checksum comparison |
| Cost behaviour | No billing exists | Estimation method; see `CAPACITY_MODEL.md` |
| Security posture of managed IAM | Different policy engine and trust model | Application-level authorization and token validation |
| Noisy neighbours, hardware heterogeneity | Single known machine | Resource-limit effects inside containers |

Production-like validation is a separate milestone: staging that mirrors topology, game days with real failure injection, and a gradual ramp with provider-side monitoring. See `CAPACITY_MODEL.md` section 14.

---

## 6. Shared-responsibility shift (summary)

| Concern | Locally | Typical managed cloud service | Still yours in the cloud |
|---|---|---|---|
| Hardware and hypervisor | Laptop | Provider | Nothing |
| Patching engine | You | Provider (windows you choose) | Schedule, compatibility testing |
| Backups | You (week 20 drill) | Provider automates | Restore testing, retention policy |
| Replication and failover | You, partially simulated | Provider | Client reconnect, split-brain impact on data |
| Scaling | Manual | Provider (to limits) | Limits, partition design, cost control |
| Network isolation | Localhost binding | VPC or VNet, firewall rules | Rules, endpoints, egress |
| Authentication to the service | Lab credentials | Cloud IAM | Least privilege, rotation |
| Application correctness | You | You | Everything: idempotency, invariants, retries |

The last row is the point of the curriculum: managed services move operations, not correctness.

---

## 7. Licence and ARM64 verification procedure

This is a checklist for the Mac. Run commands from the repository root `senior-architect/`. Do not reinstall working tools.

```bash
uname -m
docker version
docker buildx version
```

Expected architecture output on Apple Silicon is `arm64`. For every image used by a week, set `IMAGE` to the pinned reference taken from that week's `.env.example` and inspect its platforms:

```bash
IMAGE="replace-with-the-pinned-image-reference"
docker buildx imagetools inspect "$IMAGE"
```

The output must list a `linux/arm64` platform. If it only lists `linux/amd64`, the image would run under emulation (slow, and sometimes unreliable); choose another pinned image or the documented fallback. Record the outcome in that week's verification document with the date and the digest you saw.

Per technology, also record:

1. The licence of the exact pinned version, read from the project's own repository or image labels. Licences for several infrastructure projects have changed in the past; do not rely on this file.
2. Whether the image is still published by the upstream project or only by a third party.
3. Memory use at idle, measured on your machine with `docker stats --no-stream`, labelled MEASURED only if you actually ran it.

---

## 8. Worked example: mapping BookNest (Week 01) to a cloud deployment

ILLUSTRATIVE. This is a thought exercise for architecture reasoning. It was not deployed, measured or priced.

### 8.1 What BookNest is

`week-01` is BookNest, an online bookstore performance lab: one Spring Boot JVM process, an in-memory catalogue of 10,000 synthetic books, 100 synthetic customers, `GET /books`, `GET /recommendations`, and an admin CSV import. There is no database and there are no containers. Its purpose is JVM learning: heap behaviour, garbage collection, JIT, profiling with JFR, allocation pressure and CPU hotspots. See `../week-01/` for the project.

### 8.2 Mapping

| BookNest element | Local form | Plausible cloud form (AWS / Azure) | What changes |
|---|---|---|---|
| Application | One JVM on the Mac | Container image on ECS Fargate or EKS / Azure Container Apps or AKS | Heap must be sized against the container memory limit, not host RAM; verify the JVM's container awareness settings |
| Catalogue state | In-process memory | Durable store such as RDS / Azure Database for PostgreSQL, with a cache | In-memory state is lost on restart and differs per replica; two replicas would show different data after an import |
| CSV import | Admin endpoint reading a local file | Upload to S3 / Blob Storage, then an import job | Import becomes asynchronous, idempotent and observable |
| Bounded cache | In-process, size bounded | Per-replica cache plus optional shared cache (ElastiCache / Azure Cache for Redis) | Hit ratio drops with replica count unless shared |
| Front door | Direct `localhost` | ALB / Application Gateway with TLS | Timeouts and health checks now sit in front of the JVM |
| Profiling | JFR file written locally | JFR files copied to object storage; metrics to CloudWatch / Azure Monitor via OpenTelemetry | Profiling in production needs access control and overhead discipline |
| Secrets | None needed locally | Admin credential in Secrets Manager / Key Vault | New concern the lab did not have |
| Scaling | Not applicable | Autoscaling on CPU or request rate across replicas | JVM warm-up means new replicas are slow at first |

```mermaid
flowchart LR
    U["Shoppers"] --> LB["Load balancer: ALB or Application Gateway"]
    LB --> R1["BookNest replica 1"]
    LB --> R2["BookNest replica 2"]
    R1 --> C["Shared cache"]
    R2 --> C
    R1 --> DB["Managed PostgreSQL"]
    R2 --> DB
    A["Admin CSV upload"] --> OS["Object storage"]
    OS --> J["Import job"]
    J --> DB
    R1 --> T["Telemetry via OpenTelemetry"]
    R2 --> T
```

### 8.3 Architectural lessons

- Moving a stateful single JVM behind a load balancer is not a deployment change; it is a design change. The catalogue has to leave process memory.
- The Week 01 lessons about heap and GC still apply, but the heap budget is now a fraction of a container limit, and an OOM kill replaces an `OutOfMemoryError` in some failure modes.
- Search results must stay identical across replicas, the same acceptance criterion BookNest tests locally for indexed versus inefficient search.

### 8.4 Cost worksheet (structure only)

No prices are given or implied. To estimate, fill each unit price from the provider's current published price list at the time of the estimate and mark the result as an estimate.

| Line | Quantity driver | Unit price | Monthly estimate |
|---|---|---|---|
| Compute | replica count x hours x size | from price list | quantity x price |
| Load balancer | hours + processed volume | from price list | quantity x price |
| Database | instance hours + storage + backup | from price list | quantity x price |
| Object storage | GB stored + requests | from price list | quantity x price |
| Telemetry | ingested volume + retention | from price list | quantity x price |
| Data transfer out | GB | from price list | quantity x price |

Total = sum of the lines. Every quantity must come from an assumption you state; none comes from a BookNest measurement unless you ran the lab and recorded it in that week's results table.

---

## 9. Maintenance rules for this file

1. If a week introduces a substitute not listed here, add it to section 3 and section 4 in the same change.
2. If a verification on the Mac changes a status (for example a substitute is unavailable on ARM64), update the entry and the affected `week-NN` documents together.
3. Never present a cloud limit, price or feature as current fact without a "verify" note.
4. No credential, account identifier or real endpoint may ever appear in this file.
