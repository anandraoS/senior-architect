# 14 - Cloud Mapping (Week 01, BookNest)

Status: GENERATED / NOT EXECUTED. This is an architecture-reasoning document. No cloud account, credential or paid service is used or required anywhere in Week 01. Nothing here was deployed, priced or measured. Every cloud product name is "as understood at generation time"; confirm names, limits, features and prices against the provider's current documentation before relying on them (label: VERIFY AGAINST PROVIDER DOCUMENTATION).

Honesty labels used here: PREDICTED, ILLUSTRATIVE, ESTIMATE, UNVERIFIED, VERIFY ON THE MAC, NOT REPRODUCED LOCALLY. The cost section gives structure only and contains no prices.

Reading order: this file extends the worked example in [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md) section 8 (BookNest mapped to a cloud deployment) and must agree with it. Capacity arithmetic is in [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) and [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md); evolution triggers in [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md); security in [12-SECURITY.md](12-SECURITY.md); local environment rules in [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md).

## 1. What is being mapped

BookNest is one Spring Boot JVM (Java 21, Spring Boot 4.0.0 pinned and UNVERIFIED, Spring MVC) holding everything in process memory: 10,000 synthetic books in an immutable `CatalogSnapshot` (list, id map, SKU set, inverted index) published through a volatile reference in `CatalogStore`; 100 synthetic customers; a bounded LRU recommendation cache (`BoundedRecommendationCache`, 500 entries by default, leaky baseline only in lab mode); endpoints `GET /books`, `GET /books/{id}`, `GET /recommendations`, `GET /cache/stats`, token-protected `POST /admin/import` and `POST /admin/cache/clear`, lab-only `/lab/*`, actuator `health` and `metrics`. It listens on 127.0.0.1:20101. There is no database, no message broker and no container.

Because the application is a single stateful process, a cloud mapping is a thought exercise about what must change, not a lift-and-shift recipe. The most important sentence of this document: moving this JVM behind a load balancer is a design change, because the catalogue has to leave process memory.

## 2. Element-by-element mapping

Columns follow the ten-field convention of CLOUD_EQUIVALENCE (production service, local substitute, equivalent semantics, differences, migration implications, operations). "AWS" and "Azure" entries are plausible choices, not recommendations, and none is required.

| # | BookNest element (file) | Local form | AWS (plausible) | Azure (plausible) | Semantics that carry over | Differences and NOT REPRODUCED LOCALLY | Migration implication | Who operates it in the cloud |
|---|---|---|---|---|---|---|---|---|
| 1 | Application process (`BookNestApplication`, `target/booknest.jar`) | `java -jar` started by `scripts/start.sh` | Container image on ECS (Fargate) or EKS | Azure Container Apps or AKS | Same JVM, same flags, same health endpoint | Heap now bounded by a container memory limit; CPU limits can throttle GC and JIT threads; start-up and warm-up affect autoscaling | Size `-Xmx` as a fraction of the limit, not host RAM; confirm container awareness for your JDK build; add liveness and readiness probes | Platform: scheduling and restarts. You: image, JVM flags, probes |
| 2 | Catalogue state (`CatalogStore`, `CatalogSnapshot`, `SyntheticData`) | In-process immutable snapshot | RDS or Aurora PostgreSQL | Azure Database for PostgreSQL | Consistent read view per request (a snapshot is one version); versioned data | Durability, replication, backups, failover, multi-writer concurrency are NOT REPRODUCED LOCALLY | Catalogue leaves the process. Keep the snapshot as a read-through cache keyed by a version number; import becomes a transactional job | Provider: engine patching, backups. You: schema, indexes, restore tests |
| 3 | Search index (`IndexedBookSearch`, `Tokens`, posting lists) | Inverted index per snapshot | OpenSearch Service, or PostgreSQL full-text search | Azure AI Search, or PostgreSQL full-text search | All-tokens-must-match, deterministic ordering (rating then id) | Managed engines add stemming, fuzzy match, relevance scoring and their own consistency delay; ordering must be reproduced explicitly or parity is lost | Re-run the equivalence idea (S01-07, `SearchEquivalenceTest`) between old and new engines on sampled queries before switching | Provider: cluster. You: mappings, analysers, reindex, capacity |
| 4 | Recommendation cache (`BoundedRecommendationCache`) | In-process bounded LRU | ElastiCache (Redis or Valkey), or keep per-replica | Azure Cache for Redis, or keep per-replica | Key/value with bounded size, eviction, hit ratio | Local cache has no network hop and no failover; a shared cache adds latency, timeouts and an outage mode | Decide shared versus per-replica explicitly (section 5); bound memory by entries and bytes; TTL with jitter; bounded fallback when the cache is down (Week 13) | Provider: node health. You: eviction policy, key design, hot keys, client timeouts |
| 5 | CSV import (`AdminController.importCsv`, `CsvImporter`) | Synchronous POST, 5 MiB, 50,000 rows | Upload to S3, then a job (Lambda, ECS task or Step Functions) | Blob Storage then a Container Apps job or Durable Functions | Header validation, per-row validation, idempotent re-send, row and size limits | Object storage durability, event notifications and workflow retries are NOT REPRODUCED LOCALLY | Import becomes asynchronous, idempotent (SKU uniqueness), observable (job status), and writes to the database, not a snapshot in one JVM | Provider: storage, workflow. You: validation rules, quarantine of bad files, audit |
| 6 | Admin authentication (`AdminAuth`, `X-Admin-Token`) | Static per-run token, loopback only | Cognito or IAM-based identity, API Gateway authorizers | Entra ID, managed identities | Deny by default; constant-time compare; explicit failure codes | Real identity, MFA, rotation and audit are NOT REPRODUCED LOCALLY; a shared static token is a lab shortcut | Replace with OIDC tokens and role checks (Week 19); log who imported what | Provider: IdP. You: roles, scopes, revocation |
| 7 | Secrets (`.run/admin-token`, `BOOKNEST_ADMIN_TOKEN`) | Random per run, mode 600 file, environment variable | Secrets Manager (and KMS) | Key Vault | Secret never in source, never on a command line | Managed rotation, access policies and audit NOT REPRODUCED LOCALLY | Inject at start-up from the secret store; avoid the environment where the platform offers file or API injection (environment is visible to the same user and can enter JFR files and heap dumps, check C-13) | Provider: storage, encryption. You: access policy, rotation schedule |
| 8 | Front door and TLS (none locally) | Direct to `127.0.0.1:20101` | ALB (HTTP) with ACM certificates | Application Gateway or Front Door | Request routing, health-based removal | TLS termination, WAF, DDoS protection, global routing NOT REPRODUCED LOCALLY | Timeouts, idle limits and health checks now sit in front of the JVM; align them (section 6) | Provider: edge. You: rules, timeouts, certificates lifecycle |
| 9 | Health and metrics (`/actuator/health`, `/actuator/metrics`) | Two actuator endpoints, details never | Container health checks and target group checks; CloudWatch via Micrometer or OpenTelemetry | Container probes; Azure Monitor via Micrometer or OpenTelemetry | Health semantics (UP) and metric names | Managed retention, dashboards, alarms, paging NOT REPRODUCED LOCALLY | Expose a separate readiness signal; never expose detailed health publicly; ship metrics, not scrape-by-hand | Provider: storage, alerting engine. You: SLIs, thresholds, runbooks |
| 10 | Profiling (JFR, `jcmd`, `scripts/jfr-hotspots.sh`) | Files under `.run/` | JFR files copied to S3; continuous JFR where policy allows | JFR files copied to Blob Storage | JFR is JVM-level and identical anywhere | Attaching `jcmd` to a container needs `docker exec` or the platform equivalent; recordings may contain environment data | Treat recordings as sensitive artefacts: access control, retention, scrubbing; overhead discipline | You, entirely; provider only stores the file |
| 11 | Load generation (`LoadGenerator`) | Loopback-only Java tool | Distributed load tools in a test VPC (external to this curriculum) | Same idea in a test virtual network | Open versus closed arrival models, latency from intended send time | Real network, real TLS, real autoscaling NOT REPRODUCED LOCALLY; loopback guard must not be removed | Load-test a production-like environment you own, never a shared or third-party one | You |
| 12 | Scaling (none) | Single instance | Auto scaling on CPU or request rate | KEDA or autoscale rules | n/a | Warm-up (JIT, caches) makes new replicas slow at first; scale-out with in-memory state diverges | Needs section 5 first | You: policies. Provider: mechanics |

## 3. Reference architectures (ILLUSTRATIVE, not deployed)

### 3.1 Step 0: the local lab

```mermaid
flowchart LR
    DEV["Developer on the Mac"] -->|"curl and load.sh to 127.0.0.1:20101"| APP["BookNest JVM: Spring MVC, in-memory catalogue, bounded cache"]
    APP --> FILES[".run/: logs, JFR files, heap dumps, admin-token"]
    DEV -->|"jcmd, jfr"| APP
```

### 3.2 Step 1: naive lift and shift (what not to do)

```mermaid
flowchart LR
    U["Shoppers"] --> LB["Load balancer"]
    LB --> R1["BookNest replica 1: own catalogue, own cache"]
    LB --> R2["BookNest replica 2: own catalogue, own cache"]
    LB --> R3["BookNest replica 3: own catalogue, own cache"]
    A["Admin import"] --> R1
```

Failure modes of step 1 (PREDICTED from the code): an import reaches one replica only, so `/books` answers differ by replica and `catalogVersion` diverges; the cache hit ratio falls roughly in proportion to the replica count because each replica has its own entries and the cache key embeds the local version; the admin token is per process; replicas warm up independently. The acceptance criterion "identical search results" is violated across the fleet even though each replica passes its own tests.

### 3.3 Step 2: re-architected for replicas

```mermaid
flowchart LR
    U["Shoppers"] --> LB["Load balancer with TLS"]
    LB --> R1["BookNest replica 1"]
    LB --> R2["BookNest replica 2"]
    R1 --> C["Shared cache: Redis-compatible"]
    R2 --> C
    R1 --> DB["Managed PostgreSQL: books, customers"]
    R2 --> DB
    ADM["Administrator"] --> UP["Object storage: uploaded CSV"]
    UP --> JOB["Import job: validate, upsert by SKU, bump version"]
    JOB --> DB
    R1 --> OTEL["Telemetry: metrics, traces, logs"]
    R2 --> OTEL
```

What each replica keeps in memory in step 2: a read-through snapshot of the catalogue refreshed when the version number in the database changes, so the immutable-snapshot design (ADR-004) survives; the inverted index is rebuilt per replica from the database or replaced by a search service (decision in ADR-005 terms: the triggers are catalogue size, update rate and need for relevance or prefix search).

## 4. What changes in the JVM when it runs in a container

| Topic | Local behaviour | In a container (VERIFY ON THE MAC and in the target platform) |
|---|---|---|
| Heap limit | `-Xms512m -Xmx512m` from `scripts/start.sh` | Choose the heap as a fraction of the container memory limit. If no `-Xmx` is given, the JVM derives a default maximum heap from the limit (a quarter of the limit unless `-XX:MaxRAMPercentage` is set; verify for your JDK build) |
| Non-heap memory | Not limited except by RAM | Metaspace, thread stacks (up to 200 Tomcat threads by default here), code cache, direct buffers, GC structures and JFR buffers all count towards the limit |
| Out-of-memory | `OutOfMemoryError` in Java, see S01-08 | The platform may kill the process (exit status 137) with no Java error at all (Q28 in [13-QUESTIONS.md](13-QUESTIONS.md)); `-XX:+ExitOnOutOfMemoryError` plus a restart policy handles real Java OOMs |
| CPU | All cores of the Mac | A CPU limit can throttle JIT and GC threads and distort latency; `Runtime.availableProcessors()` follows the limit |
| GC choice | G1 default, ZGC comparison (ADR-007) | A small CPU allowance changes the G1 versus ZGC trade-off; repeat S01-03 inside the limits you will use |
| Diagnostics | `jcmd PID` from the same user | Run `jcmd` through the platform's exec facility; heap dumps and JFR files need a writable, protected volume |
| Shutdown | `scripts/stop.sh` sends SIGTERM and waits up to 25 seconds | The platform sends SIGTERM and a grace period; Spring's graceful shutdown must be configured (not enabled in Week 01); a JFR recording is dumped on exit only if the JVM exits cleanly (check C-20) |
| Time to ready | `wait_ready` polls `/actuator/health` for up to 90 s | Readiness probe must wait for catalogue construction; a cold JVM serves the first requests slower (JIT warm-up) |

Week 01 deliberately uses no containers (ADR-013, [adr/ADR-013-no-containers-in-week-01.md](adr/ADR-013-no-containers-in-week-01.md)); container limits first become a lab in the container-orchestration week.

## 5. Decisions the migration forces

| Decision | Options | Considerations specific to BookNest | Default recommendation (ILLUSTRATIVE) |
|---|---|---|---|
| Where the catalogue lives | PostgreSQL; document store; keep in-memory fed by a feed | Reads are 100 percent in-memory today; imports are rare; need durability and multi-replica consistency | PostgreSQL as the system of record, snapshot per replica as a cache |
| How replicas learn about imports | Poll a version number; event notification; restart | Immutable snapshots make "swap on new version" trivial; polling interval defines staleness | Poll a version row every few seconds; swap the snapshot atomically (same volatile publication) |
| Cache scope | Per replica; shared | Recommendation computation is O(N log limit) over 10,000 books (CPU), so misses are not free; the key contains `session` | Per replica first (simplest, no network failure mode); shared only if measured hit ratio demands it; drop `session` from the key |
| Import path | Synchronous endpoint; upload then job | 5 MiB and 50,000 rows are lab limits; copy-on-write rebuild is O(N) | Upload then job; keep idempotency by SKU |
| Search | Keep the index; PostgreSQL full-text; OpenSearch | Equivalence of ordering must be preserved or consciously changed | Keep the in-process index until a trigger in ADR-005 fires |
| Admin identity | Static token; OIDC | Static token has no identity or audit | OIDC with a dedicated admin role |
| Observability | Actuator only; Micrometer registry; OpenTelemetry | Metric names are UNVERIFIED (check C-10) | Micrometer or OpenTelemetry export, SLIs on latency and error rate |

## 6. Timeouts, probes and limits that must line up

A frequent production incident is two layers disagreeing about time. For this service (all values ILLUSTRATIVE, to be tuned from measurement):

| Layer | Setting | Relation |
|---|---|---|
| Client | request timeout | Must exceed the load balancer's if the client should see the balancer's error; otherwise it fires first |
| Load balancer | idle timeout | Must be larger than the application's keep-alive timeout so the application is the one closing idle connections, avoiding resets |
| Application server | Tomcat `server.tomcat.threads.max=200`, `accept-count=100`, `max-connections=8192` (all in `application.properties`) | Bound the queue; beyond them clients see connection errors or timeouts |
| Probes | Liveness (restart if hung) and readiness (take out of rotation) | Readiness failing under overload sheds load; liveness failing under overload causes a restart storm: never base liveness on a dependency or on load |
| Import | 5 MiB body, 50,000 rows | Gateway body limit should match or be lower |
| Shutdown | Grace period | Longer than the longest in-flight request (search worst case) plus drain time |

## 7. Operational responsibilities

| Concern | Locally (Week 01) | Managed cloud | Still yours in the cloud |
|---|---|---|---|
| Hardware, hypervisor | The Mac | Provider | Nothing |
| JVM patching and flags | You | You (image) | Everything |
| Database backups | Not applicable (no database) | Provider automates | Restore tests, retention |
| Capacity | `scripts/load.sh`, estimates in doc 19 | Autoscaling within limits | Limits, cost control, warm-up |
| Secrets rotation | Per-run token | Rotation features | Schedule, consumers' reload |
| Incident response | You, using docs 08 and 20 | Provider status plus your on-call | Detection, communication, postmortem |
| Application correctness | You | You | Idempotency, invariants (identical results, bounded cache) |

Managed services move operations, not correctness: the properties "search engines return identical results" and "the cache never exceeds its bound" remain your tests.

## 8. Cost worksheet (structure only, no prices)

ILLUSTRATIVE. Fill each unit price from the provider's current published price list on the day you estimate, and label the total ESTIMATE. Quantities below are assumptions to replace.

| Line | Quantity driver | Assumed quantity (ILLUSTRATIVE) | Unit price | Monthly estimate |
|---|---|---|---|---|
| Compute | replicas x hours x size | 2 replicas, 730 hours, 1 vCPU and 1 GiB each | to fill from price list | blank |
| Load balancer | hours + processed volume | 1, 730 hours | to fill | blank |
| Database | instance hours + storage + backup | 1 small instance, 5 GiB | to fill | blank |
| Object storage | GiB stored + requests | 1 GiB, few requests | to fill | blank |
| Cache | node hours | 0 or 1 small node | to fill | blank |
| Telemetry | ingested GiB + retention | 5 GiB | to fill | blank |
| Data transfer out | GiB | 20 GiB | to fill | blank |

Total = sum of the lines; blank until you fill it. The cost of the architecture change in section 5 (engineering time) usually exceeds the recurring infrastructure cost for a catalogue this small; estimate both (see [15-LEADERSHIP.md](15-LEADERSHIP.md) section on estimation).

## 9. What a laptop cannot validate

From CLOUD_EQUIVALENCE section 5, applied to BookNest: multi-AZ availability; real network latency between replicas, cache and database; managed failover; provider throttling and quotas (design for 429 and 503 responses); geographic edge behaviour; durability claims; real cost; managed IAM posture; real million-user load. A passing S01 scenario says nothing about these. The loopback load generator and the server share one CPU and memory (that is why `LoadGenerator` reports `generator_max_lag_ms`).

## 10. Migration checklist (ordered)

1. Re-run the unit tests and S01-07 equivalence against the new data path with the same fixture.
2. Move the catalogue to a database; load the deterministic 10,000-book fixture; compare counts and checksums with `scripts/seed.sh --export`.
3. Introduce version-based snapshot refresh; keep the volatile swap.
4. Move import to upload plus job; keep SKU idempotency; keep the 50,000-row and size limits.
5. Replace the static token with an identity provider; remove token-in-environment.
6. Put the service behind a load balancer; align timeouts (section 6); add probes.
7. Decide cache scope with measured hit ratios; add bounds by bytes.
8. Load-test in a production-like environment with open-model arrivals; compare with the local PREDICTED values in doc 19 (they are not a forecast).
9. Run a game day: kill a replica, fail the cache, delay the database; write the postmortem ([20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md)).

## 11. Verification status

| Claim | Status |
|---|---|
| Mapping table is consistent with CLOUD_EQUIVALENCE section 8 and the code | Statically reviewed text only |
| Container memory accounting statements | UNVERIFIED, VERIFY ON THE MAC (no containers in Week 01) |
| Product names and features | VERIFY AGAINST PROVIDER DOCUMENTATION |
| Any number | ILLUSTRATIVE or ESTIMATE; no measurement exists |

## 12. Scenario-to-cloud mapping: what each Week 01 scenario becomes in production

Each scenario teaches a failure or technique that has a managed-platform counterpart. The right-hand column states what the managed platform changes about detection or response; the scenario's own evidence (see [09-SCENARIOS.md](09-SCENARIOS.md)) remains the way to understand the mechanism.

| Scenario | Local lesson | Cloud counterpart | What the platform changes | What stays yours |
|---|---|---|---|---|
| S01-01 leaky versus bounded cache | Heap after GC trend, histogram, `/cache/stats` | Memory growth ending in an orchestrator kill or Java OOM; shared cache memory policies | Restart policy hides the leak by cycling instances; autoscaling can mask it with cost | Alert on heap-after-GC trend and cache size and evictions; bound keys |
| S01-02 allocation pressure | Young collection counts, allocation sites | CPU throttling by container limits worsens GC cost | CPU limit may starve GC threads | Find the allocation site; size heap and CPU together |
| S01-03 G1 versus ZGC | Same workload, same heap, GC logs | Instance size choice (vCPU, memory) interacts with collector choice | Smaller instances favour simpler collectors; bigger heaps favour concurrent collectors | Measure on the instance size you will pay for |
| S01-04 CPU hotspot (JFR) | Samples name the hot method | Continuous profiling and APM traces | Managed profilers exist (names and costs: verify); access is a policy matter | Fix the algorithm before scaling out |
| S01-05 thread dump | BLOCKED group and owner stack | Thread dumps through the platform's exec facility; latency percentile alarms | Dump retrieval needs permissions and an exec path | Interpreting the dump; fixing the critical section |
| S01-06 JFR allocation analysis | Allocation samples by stack | Same, on a replica taken out of rotation | Detaching a replica for profiling is a platform operation | Reviewing recordings for sensitive data |
| S01-07 search equivalence over HTTP | Same answers from two engines | Blue-green or canary with shadow comparison before traffic switch | Routing split is provided; comparison logic is not | The equivalence check itself |
| S01-08 controlled OOM | Dump on OOM, guard variant | Container out-of-memory kill with no Java error; heap dump to a protected volume | Kill happens at the limit regardless of `-Xmx` | Heap fraction, `ExitOnOutOfMemoryError`, dump handling |
| S01-09 ArrayList versus HashMap | Choose structure by access pattern | Same in any language; also database index choice | None | Measuring with the right tool (JMH when ratios are small) |
| S01-10 CSV import | Validation, idempotency, access control | Upload to object storage, job, audit | Storage events and retries are managed | Validation rules, idempotency by SKU, who may import |

## 13. Signals: from local metrics to managed monitoring

Names below come from Spring Boot Actuator and Micrometer conventions and are UNVERIFIED for Boot 4.0.0 (check C-10); confirm them with `curl -s http://127.0.0.1:20101/actuator/metrics` on the Mac before building dashboards.

| Signal | Local source | Cloud destination (plausible) | Use |
|---|---|---|---|
| Heap used and heap after GC | `/actuator/metrics/jvm.memory.used?tag=area:heap` (used by `heap_used_mib` in `scripts/lib.sh`) | CloudWatch or Azure Monitor via a Micrometer registry or OpenTelemetry | Leak trend alert; saturation |
| GC pause time and count | `jvm.gc.pause` style metric (name UNVERIFIED), GC log | Same | Pause-versus-latency correlation (Q27) |
| Thread counts | `jvm.threads.live`, thread dumps | Same | Contention and pool saturation |
| Request latency and errors | `http.server.requests` style metric (name UNVERIFIED) | Same, plus load balancer metrics | SLO: latency percentile and error rate |
| Cache size, evictions, hit ratio | `/cache/stats` (application endpoint, not a Micrometer metric) | Export as custom metrics | Leak and efficiency; hit ratio per replica |
| Catalogue version | `catalogVersion` field in `/books` and `/recommendations` responses | Custom metric per replica | Detect divergence between replicas after an import (the step 1 failure in section 3.2) |
| Health | `/actuator/health` (status only) | Probes and target group checks | Liveness and readiness (see section 6) |

SLO example for illustration (ILLUSTRATIVE, not measured): "99 percent of search requests complete in under 100 ms over 30 days at up to 200 requests per second; error rate below 0.1 percent." The error budget is the allowed remainder (1 percent of requests slower than 100 ms); burn-rate alerts page when the budget would be exhausted early. Week 20 builds this; Week 01 only fixes the vocabulary.

## 14. Interview framing

If asked "how would you run BookNest in the cloud?" structure the answer in four steps: (1) state that the first problem is state, not hosting (section 3.2); (2) give the target shape (section 3.3) and say which Week 01 properties you would keep as tests (identical results, bounded cache, version-keyed cache); (3) name the JVM-in-container pitfalls (section 4); (4) say what you would validate before trusting it (section 9) and what you would not claim. Link back to Q14 and Q28 in [13-QUESTIONS.md](13-QUESTIONS.md) and to the ADR reversal triggers in [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md).
