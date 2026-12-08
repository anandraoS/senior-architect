# Technology Decision Matrix - Senior Architect Masterclass

This matrix is required by spec section 7A.E. It records, for each major technology or architecture choice in the curriculum, the decision question, the options, how the options compare on the nine decision criteria, when to choose and when not to choose each, the week that demonstrates it, and the current evidence status.

Everything here describes a fictional educational curriculum. No real company or client system is represented, all data is synthetic, and all money is simulated.

No option in this matrix is claimed to be universally best. Every row is conditional on the access pattern, the invariants and the team. Where a comparison could not be run locally, that is stated in the week's `docs/18-TECHNOLOGY-COMPARISONS.md`.

## 1. How to read this matrix

1. Start from the business requirement and the invariant (what must never be wrong), not from a product name.
2. Find the decision (D-01 and following). Each decision has two tables.
3. The first table (criteria profile) summarises how each option behaves on the nine criteria, grouped into four columns to stay readable:
   - Consistency and transaction boundaries: which guarantees hold and over what scope.
   - Access pattern and query flexibility: which questions the option answers well and which it answers badly.
   - Scaling and recovery: how it grows, how it fails and how data or service is recovered.
   - Cost, team skills, operability: licence-free local cost, learning curve, day-two burden.
4. The second table says when to choose each option, when not to, the week that demonstrates it, and the evidence status.
5. Words such as "typically", "usually" and "can" are deliberate. They mean the statement depends on configuration and workload.
6. Cells never contain measured numbers. Where a week will measure, the cell says so and the measurement is a blank slot in that week's `docs/11-PERFORMANCE.md`.

Evidence status values:

| Value | Meaning |
|---|---|
| pending: not executed | The comparison is designed and, for Week 01, generated as text, but no one has run it. No result exists. |
| executed: see `week-NN/docs/17-VERIFICATION.md` | Reserved for the future, after a personal-machine run records evidence there. No row uses this value yet. |

Week 01 (`../week-01/README.md`, BookNest) is the only generated week, and it is GENERATED / NOT EXECUTED, so its decisions also read "pending: not executed".

The nine criteria, defined once:

| Criterion | Question it answers |
|---|---|
| Consistency | Which anomalies are possible (stale read, lost update, duplicate, out-of-order)? |
| Transaction boundaries | What is atomic: one row, one document, one partition, one service, or nothing? |
| Access pattern | Is the workload point lookups, range scans, joins, aggregations, time series, graph traversals, text search or streaming? |
| Query flexibility | How cheaply can new questions be asked after the model is fixed? |
| Scaling | What is the first thing that saturates, and how does the option scale beyond it? |
| Recovery | What are the backup, restore, replay and failover stories, and who owns them locally? |
| Cost | Compute, memory, storage, licence and cognitive cost on a single personal machine and in principle in production. |
| Team skills | How much specialised knowledge is needed to build and debug it safely? |
| Operability | How hard is it to deploy, observe, upgrade and run an incident on it? |

A first-pass flow for the storage decision (D-01). It ends in candidates to test, never in a verdict:

```mermaid
flowchart TD
    A["State the invariant and the access pattern"] --> B{"Multi-row invariant<br/>needing transactions?"}
    B -->|"yes"| C["Relational candidate: PostgreSQL<br/>or document store with transactions"]
    B -->|"no"| D{"Dominant access pattern?"}
    D -->|"key-value or cache"| E["Redis candidate"]
    D -->|"wide partitioned writes by known key"| F["Cassandra candidate"]
    D -->|"text relevance"| G["Search candidate: PostgreSQL full-text or OpenSearch"]
    D -->|"relationship traversal"| H["Graph candidate: Neo4j"]
    D -->|"metrics over time"| I["Time-series candidate: Prometheus"]
    C --> J["Prototype with the real access pattern, then decide"]
    E --> J
    F --> J
    G --> J
    H --> J
    I --> J
```

## 2. Decisions

### D-01 Which datastore fits this access pattern?

| Option | Consistency and transaction boundaries | Access pattern and query flexibility | Scaling and recovery | Cost, team skills, operability |
|---|---|---|---|---|
| PostgreSQL | ACID transactions across rows and tables; constraints enforce invariants; MVCC | Joins, ad hoc queries, indexes, full-text; very flexible | Vertical first; read replicas and sharding add complexity; backup and restore are our job locally | Widely known; moderate operations; one container |
| MongoDB | Single-document atomicity; multi-document transactions on a replica set | Document-shaped aggregates, flexible schema, rich queries on embedded data; cross-document joins are weaker | Replica sets and sharding; local transactions need a replica set | Document modelling skill needed; replica-set setup adds ops |
| Cassandra | Tunable per-operation consistency; no multi-partition ACID; lightweight transactions are limited to one partition | Queries must follow the partition and clustering key design; low ad hoc flexibility | Designed for partitioned writes across nodes; local single node does not show distributed behaviour | Steep modelling skill; heavy memory locally; optional sequential profile |
| Redis | Single-command atomicity; durability is configurable and weaker by default | Key lookups, counters, TTL, sets; little ad hoc querying | Memory-bound; eviction policy matters; no managed HA locally | Simple to start; easy to misuse as a source of truth |
| Graph (Neo4j) | Transactional within the engine | Relationship traversal queries are natural | Scaling depends on model; optional small example only | Different query language; niche skill |
| Time-series (Prometheus TSDB) | Not a transactional store; append of samples | Aggregations over time and labels; poor for entity updates | Local retention and compaction; recovery by restoring data directory | Natural for metrics; wrong for business records |
| Search engine (OpenSearch) | Eventually consistent index of data owned elsewhere | Relevance, facets, autocomplete; not a transactional source of truth | Memory-hungry locally; optional profile | Separate cluster to operate; sync pipeline needed |

| Option | Choose when | Do NOT choose when | Week | Evidence status |
|---|---|---|---|---|
| PostgreSQL | Invariants span rows (money, stock, seats); joins and ad hoc queries matter | The workload is only massive key-based writes with no cross-row rules and no relational queries, and the team can run something more fitting | `week-02`, `week-03`, `week-13`, `week-14` | pending: not executed |
| MongoDB | The aggregate is read and written as a nested document and cross-document transactions are rare | The core invariant needs many-way joins or multi-document transactions on a hot path | `week-03`, `week-13`, `week-21` | pending: not executed |
| Cassandra | Writes are partitioned by a known key and queries are designed up front (event history by region) | Strict stock reservation, ad hoc queries or small data that one node serves easily | `week-14` | pending: not executed |
| Redis | Cache, TTL state, counters, short-lived coordination aids | It would be the only copy of money, stock or booking truth | `week-13`, `week-16` | pending: not executed |
| Graph | The key question is a multi-hop relationship traversal | Relationships are shallow and joins answer them | optional example, placement proposed in `week-13` | pending: not executed |
| Time-series | Metrics and samples queried by time and labels | Business entities that need updates and transactions | `week-20` | pending: not executed |
| Search engine | Relevance ranking, prefix and facet search over data stored elsewhere | You need it as the transactional system, or PostgreSQL full-text already meets the requirement | `week-13` (optional profile) | pending: not executed |

### D-02 PostgreSQL or MongoDB for a given aggregate (catalogue and transfer)

| Option | Consistency and transaction boundaries | Access pattern and query flexibility | Scaling and recovery | Cost, team skills, operability |
|---|---|---|---|---|
| PostgreSQL with native relational schema | Row and multi-row ACID with constraints | Normalised queries, joins, flexible filters | Scale-up, replicas; restore from dump or base backup | Familiar; schema migrations needed |
| MongoDB with native document schema | Atomic per document; replica-set transactions across documents with extra cost | Embedded data reads in one fetch; rich filters with correct indexes | Replica set; transaction retry handling in code | Needs replica set locally for transactions; modelling discipline |

| Option | Choose when | Do NOT choose when | Week | Evidence status |
|---|---|---|---|---|
| PostgreSQL | Cross-entity constraints and flexible reporting matter | Documents are deeply nested, self-contained, and rarely joined | `week-03`, `week-13` | pending: not executed |
| MongoDB | The product page or customer document is the unit of read and write | You depend on foreign keys and multi-table integrity in every write | `week-03`, `week-13` | pending: not executed |

Note: the Week 03 variant tests the same transfer invariant on both. The spec forbids the claim that MongoDB lacks ACID; the comparison is about transaction scope, retry behaviour and modelling cost.

### D-03 JDBC or JPA for data access?

| Option | Consistency and transaction boundaries | Access pattern and query flexibility | Scaling and recovery | Cost, team skills, operability |
|---|---|---|---|---|
| JDBC (explicit SQL) | Explicit transactions and statements; behaviour is visible | Full SQL control, including conditional updates | Predictable queries; easy to inspect with `EXPLAIN` | More boilerplate; strong SQL skill |
| JPA | Persistence context, dirty checking, lazy loading; flush timing needs care | Productive for entity graphs; complex SQL is awkward | Risk of N+1 queries and hidden round trips | Faster to start; harder to debug |

| Option | Choose when | Do NOT choose when | Week | Evidence status |
|---|---|---|---|---|
| JDBC | Hot paths, atomic conditional updates, tight control of SQL and connection hold time | Large CRUD surface where hand-written SQL would repeat itself | `week-02`, `week-03` | pending: not executed |
| JPA | Entity-centred domain models with moderate query complexity | You need predictable SQL on the contention-sensitive path without careful tuning | `week-03`, `week-23` (N+1 defect) | pending: not executed |

### D-04 How to protect an invariant against concurrent writers?

| Option | Consistency and transaction boundaries | Access pattern and query flexibility | Scaling and recovery | Cost, team skills, operability |
|---|---|---|---|---|
| Atomic conditional update (single UPDATE with a guard on available stock, then check affected rows) | Single statement is atomic; invariant enforced by the database | Fits counters and stock; not for multi-row business rules | Low lock hold; contention concentrates on hot rows | Simple; easy to test |
| Optimistic locking (version column) | Detects conflicting writes at commit; caller retries | Fits low conflict and longer edit flows | Retry storms when conflict is high | Retry logic required |
| Pessimistic locking (row lock with SELECT FOR UPDATE) | Serialises writers on selected rows | Fits high conflict on few rows | Longer hold time; deadlock risk with inconsistent lock order | Lock order discipline needed |
| Distributed lock with fencing token | Lock alone is not safe across pauses and expiry; fencing plus database check restores safety | Coordination across processes | Lock service failure and lease expiry must be handled | Highest conceptual cost |

| Option | Choose when | Do NOT choose when | Week | Evidence status |
|---|---|---|---|---|
| Atomic conditional update | The invariant is a single-row inequality such as stock at least zero | The rule depends on many rows read together | `week-02`, `week-16` | pending: not executed |
| Optimistic locking | Conflicts are rare and retries are cheap | A hot row gets frequent conflicting writes | `week-03`, `week-08`, `week-16` | pending: not executed |
| Pessimistic locking | Conflicts are frequent and the critical section is short | Long critical sections or many resources with unordered locking | `week-03`, `week-16` | pending: not executed |
| Distributed lock with fencing | The database cannot express the rule, and a monotonically increasing token is checked at the resource | The database constraint alone is sufficient; a lock as the only guard | `week-14`, `week-16` | pending: not executed |

The database invariant remains authoritative in every case; a Redis lock is an optimisation, never the correctness mechanism.

### D-05 Which transaction isolation level?

| Option | Consistency and transaction boundaries | Access pattern and query flexibility | Scaling and recovery | Cost, team skills, operability |
|---|---|---|---|---|
| READ COMMITTED (PostgreSQL default) | Each statement sees committed data; non-repeatable reads and lost updates are possible without extra guards | Fine for most short statements | Few aborts | Easiest |
| REPEATABLE READ (snapshot) | One snapshot per transaction; write conflicts abort and must be retried | Consistent reads within a transaction | Retry on serialization failure | Needs retry handling |
| SERIALIZABLE | Detects dangerous dependency patterns and aborts one transaction; retry required | Strongest guarantee for complex multi-row rules | More aborts under contention | Needs retry and monitoring |

| Option | Choose when | Do NOT choose when | Week | Evidence status |
|---|---|---|---|---|
| READ COMMITTED | Statements are self-contained or use atomic updates | A transaction reads, decides, then writes on that read | `week-03` | pending: not executed |
| REPEATABLE READ | A consistent snapshot across several reads is needed | The code cannot retry aborted transactions | `week-03` | pending: not executed |
| SERIALIZABLE | Multi-row rules cannot be expressed as constraints | Retries are not implemented or contention is already high | `week-03` | pending: not executed |

### D-06 Which messaging approach: Kafka, RabbitMQ or none?

| Option | Consistency and transaction boundaries | Access pattern and query flexibility | Scaling and recovery | Cost, team skills, operability |
|---|---|---|---|---|
| Kafka (single-node KRaft locally) | Ordering within a partition; at-least-once by default; offsets committed by the consumer; idempotent effects needed | Retained log; replay by offset; consumer groups | Scale by partitions; replay for recovery; local single node shows no multi-broker behaviour | Concepts of partitions and offsets take time; heavier locally |
| RabbitMQ | Per-queue ordering with caveats under redelivery; acknowledgements; routing by exchange | Flexible routing, per-message acks, dead-letter exchanges | Scale by queues and consumers; no replay of consumed messages unless designed | Easier routing model; broker state is operational |
| No broker (synchronous call or database polling) | Simplest consistency story if one transaction suffices | Request-response | Coupled availability | Lowest cost; limited decoupling |

| Option | Choose when | Do NOT choose when | Week | Evidence status |
|---|---|---|---|---|
| Kafka | You need replay, partitioned ordering by key, high fan-in and retained history | You only need a simple task queue with per-message routing and acknowledgements | `week-11`, `week-24` | pending: not executed |
| RabbitMQ | Work queues, routing rules, per-message acknowledgement and dead-letter handling | You need long-term retained, replayable event history | `week-11`, `week-24` | pending: not executed |
| No broker | One process or one transaction can do the job; low volume | Producers and consumers must be decoupled in time, or failure isolation matters | `week-02`, `week-07` | pending: not executed |

Neither broker creates capacity or guarantees global FIFO. Both require idempotent consumers. Week 11 compares both with the same workload in separate profiles.

### D-07 Which threading model for request handling?

| Option | Consistency and transaction boundaries | Access pattern and query flexibility | Scaling and recovery | Cost, team skills, operability |
|---|---|---|---|---|
| Platform threads with a bounded pool | Familiar blocking code; transaction per thread | Blocking JDBC and HTTP calls | Pool size bounds concurrency; threads are costly | Easy to reason about |
| Virtual threads (Java 21) | Same blocking style; transaction per thread | Cheap blocking waits; `synchronized` blocking can pin carriers on Java 21 | More concurrent waiters, but the database pool and database remain the limit | Easy to adopt; pinning and ThreadLocal use need review |
| Reactive (Reactor, WebFlux) | Different programming and transaction model; needs end-to-end nonblocking | Streaming, nonblocking I/O, backpressure | Few threads for many connections only if the whole path is nonblocking | Steepest skills; debugging cost |

| Option | Choose when | Do NOT choose when | Week | Evidence status |
|---|---|---|---|---|
| Platform threads | Moderate concurrency and simple code | Large numbers of slow blocking waits | `week-02`, `week-04` | pending: not executed |
| Virtual threads | Many concurrent blocking I/O waits with Spring MVC and JDBC | Expecting more database throughput; heavy `synchronized` around blocking calls without review | `week-02`, `week-04`, `week-15` | pending: not executed |
| Reactive | Truly nonblocking dependencies and streaming or backpressure needs | Blocking JDBC underneath; team without reactive experience | `week-04` | pending: not executed |

Virtual threads do not increase database capacity. The comparison in Week 02 uses a small pool and bounded waits to show that the bottleneck remains the database.

### D-08 REST or gRPC?

| Option | Consistency and transaction boundaries | Access pattern and query flexibility | Scaling and recovery | Cost, team skills, operability |
|---|---|---|---|---|
| REST over HTTP | No transaction semantics of its own; idempotency by design | Resource-oriented, cacheable, easy to inspect | Standard infrastructure; conditional requests | Lowest barrier; verbose payloads |
| gRPC over HTTP/2 | Same absence of transactions; deadlines and cancellation are built in | Strongly typed contracts, streaming | Efficient on persistent connections; browser use needs a proxy layer | Protobuf contract tooling; harder ad hoc debugging |

| Option | Choose when | Do NOT choose when | Week | Evidence status |
|---|---|---|---|---|
| REST | Public or browser-facing APIs, cacheable resources | Chatty internal calls where a typed contract and streaming matter more | `week-04`, `week-09`, `week-24` | pending: not executed |
| gRPC | Internal service-to-service calls with strict contracts and deadlines | Browser clients without a proxy, or teams without protobuf tooling | `week-04` | pending: not executed |

### D-09 Cache: none, Caffeine or Redis?

| Option | Consistency and transaction boundaries | Access pattern and query flexibility | Scaling and recovery | Cost, team skills, operability |
|---|---|---|---|---|
| No cache | Always reads the source of truth | Any query | Database absorbs every read | Simplest |
| Caffeine (in-process) | Per-instance copies can disagree across replicas; bounded by size and TTL | Hot key reads by key | Lost on restart; scales with replicas but duplicates memory | Library only |
| Redis (shared) | Shared view across replicas; invalidation and TTL jitter needed | Key lookups | Outage must have a bounded fallback to the database | Extra component to operate |
| HTTP conditional caching (ETag, 304) via reverse proxy | Validators let clients revalidate | Resource reads | Saves bandwidth and render work | Needs consistent validators |

| Option | Choose when | Do NOT choose when | Week | Evidence status |
|---|---|---|---|---|
| No cache | Load is low or data must always be fresh | The database saturates on repeated identical reads | `week-13` | pending: not executed |
| Caffeine | A small hot working set tolerates short staleness on each replica | Replicas must see the same value immediately | `week-13` | pending: not executed |
| Redis | Shared hot data across replicas with a defined staleness budget | Stock or reservation authority; no outage fallback exists | `week-13`, `week-15` | pending: not executed |
| ETag and 304 | Read-mostly resources with a cheap validator | Resources without a stable version signal | `week-13` | pending: not executed |

A stale stock cache is never the reservation authority.

### D-10 Search: PostgreSQL full-text, OpenSearch or something simpler?

| Option | Consistency and transaction boundaries | Access pattern and query flexibility | Scaling and recovery | Cost, team skills, operability |
|---|---|---|---|---|
| Linear scan | Reads the source directly | Any predicate, slow as data grows | Cost grows with data size | Trivial |
| In-memory inverted index (Week 01 lab) | Built from the source; rebuild after change | Term lookup with identical results required | Memory-bound; rebuilt on restart | Small code, owned by the application |
| PostgreSQL full-text | Same transaction as the data | Ranking and stemming within PostgreSQL features | Scales with the database | No extra component |
| OpenSearch | Index is eventually consistent with the source | Rich relevance, facets, autocomplete | Own cluster and memory | Separate system and sync pipeline |

| Option | Choose when | Do NOT choose when | Week | Evidence status |
|---|---|---|---|---|
| Linear scan | Tiny data or a baseline for comparison | Interactive search over large data | `week-01` (baseline) | pending: not executed |
| In-memory inverted index | Learning the structure; small static catalogue | Data larger than memory or frequent updates without rebuild | `week-01` | pending: not executed |
| PostgreSQL full-text | Moderate search needs already inside PostgreSQL | Heavy faceting, typo tolerance or relevance tuning | `week-13` | pending: not executed |
| OpenSearch | Search quality and facets are product requirements and the team can run it | Memory is tight or a PostgreSQL feature already satisfies the need | `week-13` (optional) | pending: not executed |

### D-11 Which in-memory structure for lookup?

| Option | Consistency and transaction boundaries | Access pattern and query flexibility | Scaling and recovery | Cost, team skills, operability |
|---|---|---|---|---|
| ArrayList scan | Not thread-safe by itself | Linear lookup; good for ordered iteration and small sizes | O(n) per lookup | Trivial |
| HashMap | Not thread-safe by itself | Average constant-time lookup by key | Memory overhead per entry | Trivial; key equality must be correct |
| Inverted index | Application-managed | Lookup by term over many documents | Memory and rebuild cost | More code |

| Option | Choose when | Do NOT choose when | Week | Evidence status |
|---|---|---|---|---|
| ArrayList | Small data, ordered iteration, no key lookups | Repeated lookup by key on large data | `week-01` | pending: not executed |
| HashMap | Repeated lookup by a stable key | Range or prefix queries, or ordered traversal | `week-01` | pending: not executed |
| Inverted index | Text or multi-term lookup | Single-key identity lookups | `week-01` | pending: not executed |

### D-12 Which garbage collector: G1 or ZGC?

| Option | Consistency and transaction boundaries | Access pattern and query flexibility | Scaling and recovery | Cost, team skills, operability |
|---|---|---|---|---|
| G1 | Not applicable | Balanced throughput and pause goals; the Java 21 default | Tunable pause target; behaviour depends on heap size | Familiar tuning flags |
| ZGC | Not applicable | Aims at very short pauses, mostly concurrent work; Java 21 also offers a generational mode | Uses extra CPU and memory headroom for concurrency | Fewer pause-tuning knobs; read GC logs |

| Option | Choose when | Do NOT choose when | Week | Evidence status |
|---|---|---|---|---|
| G1 | General services, moderate heaps, throughput matters | Latency requirement is stricter than pauses G1 can meet after tuning | `week-01` | pending: not executed |
| ZGC | Pause-sensitive services with enough CPU and heap headroom | Small container with tight CPU or memory | `week-01` | pending: not executed |

Week 01 compares both on the same bounded heap and workload. The result is a blank slot until executed.

### D-13 In-process structure: layered, clean, hexagonal or onion?

| Option | Consistency and transaction boundaries | Access pattern and query flexibility | Scaling and recovery | Cost, team skills, operability |
|---|---|---|---|---|
| Layered | Transactions at the service layer; dependencies point downward | Simple CRUD flows | No throughput difference expected | Lowest ceremony; coupling to persistence can creep in |
| Clean | Use cases own transaction intent; entities central | Business rules testable without frameworks | No throughput difference expected | More classes and mapping |
| Hexagonal | Ports define what the domain needs; adapters implement | Swap adapters (database, in-memory) in tests | No throughput difference expected | Port and adapter discipline |
| Onion | Domain model at the centre; layers wrap it | Similar to clean with different vocabulary | No throughput difference expected | Concept overlap needs a team convention |

| Option | Choose when | Do NOT choose when | Week | Evidence status |
|---|---|---|---|---|
| Layered | Small CRUD systems with stable infrastructure | Rich domain rules that must be tested without the framework | `week-02`, `week-06` | pending: not executed |
| Clean | Use-case-driven applications with long life | Throwaway prototypes | `week-06` | pending: not executed |
| Hexagonal | Several adapters or strict test isolation needed | A single adapter forever and a tiny domain | `week-06` | pending: not executed |
| Onion | The team already thinks in domain-centric layers | Team has no agreed conventions for layers | `week-06` | pending: not executed |

The week-06 comparison is about coupling, testability and transaction placement, not throughput.

### D-14 Deployment unit: monolith, modular monolith or microservices?

| Option | Consistency and transaction boundaries | Access pattern and query flexibility | Scaling and recovery | Cost, team skills, operability |
|---|---|---|---|---|
| Tightly coupled monolith | One transaction across everything; hidden dependencies | Easy cross-data queries | Scales as one unit | Cheapest start, expensive to change later |
| Modular monolith | One deployable and one transaction scope; module boundaries enforced by tests | Cross-module queries remain possible but governed | Scales as one unit; extraction is possible | Needs boundary discipline and tooling |
| Microservices | Database per service; no cross-service ACID; sagas and eventual consistency | Cross-service queries need composition | Independent scaling and deployment; network failure modes | Highest operational and skills cost |

| Option | Choose when | Do NOT choose when | Week | Evidence status |
|---|---|---|---|---|
| Tightly coupled monolith | Only as a measured baseline | As a target design for a growing team | `week-07` (baseline) | pending: not executed |
| Modular monolith | One team or a few teams, clear module contracts, one release cadence | Teams need independent release cadence and failure isolation now | `week-07`, `week-24` | pending: not executed |
| Microservices | Independent deployment, scaling or ownership is a proven need | Small team, shared data model, no platform capability | `week-09`, `week-24` | pending: not executed |

### D-15 State model: CRUD, CQRS or event sourcing?

| Option | Consistency and transaction boundaries | Access pattern and query flexibility | Scaling and recovery | Cost, team skills, operability |
|---|---|---|---|---|
| CRUD | Current state in one transaction | Direct queries on current state | Backup and restore of state | Simplest |
| CQRS | Writes and read models separated; read side eventually consistent | Read models shaped per query | Read side scales separately; projection lag must be monitored | Two models to keep aligned |
| Event sourcing | State derived from immutable events with aggregate versions | History is queryable; replay and audit | Recovery by replay and snapshots; schema evolution is a long-term cost | Highest skills cost |

| Option | Choose when | Do NOT choose when | Week | Evidence status |
|---|---|---|---|---|
| CRUD | Current state is all that matters | Audit and replay are core requirements | `week-03`, `week-08` (baseline) | pending: not executed |
| CQRS | Read and write shapes differ strongly | Read-your-writes is required everywhere and lag is unacceptable | `week-08` | pending: not executed |
| Event sourcing | History and replay have business value | The team cannot maintain event schemas or the domain is simple CRUD | `week-08` | pending: not executed |

### D-16 Distributed workflow: orchestration saga, choreography saga or one transaction?

| Option | Consistency and transaction boundaries | Access pattern and query flexibility | Scaling and recovery | Cost, team skills, operability |
|---|---|---|---|---|
| Single local transaction | ACID within one database | Simple | Bounded by one database | Cheapest; only valid inside one data owner |
| Saga, orchestration | Eventual consistency; explicit compensations coordinated centrally | State visible in the orchestrator | Central component must be durable and recoverable | Clear flow, central coupling |
| Saga, choreography | Eventual consistency; reactions to events | Flow is implicit across services | No central point; harder to see and debug the whole flow | Cyclic dependencies and tracing cost |

| Option | Choose when | Do NOT choose when | Week | Evidence status |
|---|---|---|---|---|
| Single local transaction | All writes belong to one data owner | Steps span services with separate stores | `week-03`, `week-07` | pending: not executed |
| Orchestration | Few steps, strong need to see state and handle stuck sagas | The orchestrator would become a shared dumping ground for business rules | `week-10` | pending: not executed |
| Choreography | Loose coupling and few reactions per event | Many steps with compensation ordering | `week-10` | pending: not executed |

Both sagas need an outbox, idempotent consumers and a reconciliation path for payment-success-then-booking-failure.

### D-17 Data distribution: single PostgreSQL, read replica, sharding or Cassandra?

| Option | Consistency and transaction boundaries | Access pattern and query flexibility | Scaling and recovery | Cost, team skills, operability |
|---|---|---|---|---|
| Single PostgreSQL | Strong, simple | Any query | Vertical scaling; one failure domain | Cheapest |
| Read replica | Replica lag; read-your-writes needs routing | Reads scale; writes do not | Failover and fencing must be handled and are only conceptual locally | Routing logic needed |
| Application sharding | Transactions limited to a shard; cross-shard queries are costly | Key-based routing | Hot shards and rebalancing | High complexity |
| Cassandra (bounded variant) | Tunable consistency per operation | Predefined partitioned queries | Partitioned writes; not a replacement for strict stock reservation | Heavy local profile |

| Option | Choose when | Do NOT choose when | Week | Evidence status |
|---|---|---|---|---|
| Single PostgreSQL | It meets capacity and availability needs | Single-node capacity or availability is proven insufficient | `week-14` | pending: not executed |
| Read replica | Read-heavy load tolerates bounded staleness | Reads must always see the latest write | `week-14` | pending: not executed |
| Application sharding | Write volume or data size exceeds one node and a good shard key exists | No good shard key, or cross-shard transactions dominate | `week-14` | pending: not executed |
| Cassandra | Regional event history with known partition keys | Strict reservation invariants | `week-14` | pending: not executed |

### D-18 Which resilience controls, and in which order?

| Option | Consistency and transaction boundaries | Access pattern and query flexibility | Scaling and recovery | Cost, team skills, operability |
|---|---|---|---|---|
| Timeout and deadline | No effect on consistency but outcome may be unknown | Applies to every remote call | Frees resources; bounds waiting | Cheap |
| Retry with backoff and jitter | Requires idempotent operations | Transient faults only | Amplifies load if unbounded | Needs retry budget |
| Circuit breaker | Failing fast changes visible behaviour | Protects callers from a failing dependency | Recovery through half-open probing | Needs tuning |
| Bulkhead | None | Isolates resource pools per dependency | Contains cascade | Needs sizing |
| Rate limit and load shedding | Rejected requests need a defined response | Protects capacity | Controlled 429 or 503 | Needs policy |

| Option | Choose when | Do NOT choose when | Week | Evidence status |
|---|---|---|---|---|
| Timeout and deadline | Every remote call | Never skip | `week-04`, `week-12` | pending: not executed |
| Retry with jitter | The call is idempotent and the fault is transient | The dependency is overloaded and no budget limits retries | `week-12` | pending: not executed |
| Circuit breaker | A dependency fails or slows for long periods | It would hide failures from alerting | `week-12` | pending: not executed |
| Bulkhead | A slow dependency could exhaust shared threads or connections | There is only one dependency and no shared pool | `week-12` | pending: not executed |
| Rate limit and load shedding | Demand exceeds protected capacity | You need to serve everyone and capacity is not the issue | `week-12`, `week-15`, `week-22` | pending: not executed |

### D-19 Admission model: direct checkout, bounded queue or waiting room?

| Option | Consistency and transaction boundaries | Access pattern and query flexibility | Scaling and recovery | Cost, team skills, operability |
|---|---|---|---|---|
| Direct checkout | Correct if the database enforces the invariant | Simple | Database connections saturate under bursts | Cheapest |
| Bounded queue | Excess requests rejected explicitly | Protects the database | Queue depth and drain time must be monitored | Moderate |
| Virtual waiting room with admission tokens | Fairness is defined explicitly, not implied by FIFO | Controlled admission rate | More components and UI | Highest |

| Option | Choose when | Do NOT choose when | Week | Evidence status |
|---|---|---|---|---|
| Direct checkout | Expected load is within connection budget | Bursts can exceed database capacity | `week-02`, `week-15` | pending: not executed |
| Bounded queue | Protecting checkout capacity from overload is the goal | Unbounded waiting would be accepted | `week-15` | pending: not executed |
| Waiting room | Scarce stock draws a surge larger than capacity | Normal traffic with no scarcity | `week-15`, `week-24` | pending: not executed |

### D-20 Authentication state: server-side session or JWT?

| Option | Consistency and transaction boundaries | Access pattern and query flexibility | Scaling and recovery | Cost, team skills, operability |
|---|---|---|---|---|
| Server-side session | State held on the server; revocation is immediate | Lookup per request | Needs shared session store across replicas | Simple model, state to operate |
| JWT (self-contained token) | Valid until expiry; revocation needs extra mechanism | Verification without lookup; claims must be kept small | Key rotation and audience checks are mandatory | Easy to misuse; short expiry recommended |

| Option | Choose when | Do NOT choose when | Week | Evidence status |
|---|---|---|---|---|
| Server-side session | Browser-based application with immediate revocation needs | Many independent services needing stateless verification | `week-19` | pending: not executed |
| JWT | Stateless verification across services with short lifetime and rotated keys | Long-lived tokens with no revocation plan | `week-19`, `week-24` | pending: not executed |

### D-21 Tenancy model: shared table, schema per tenant or database per tenant?

| Option | Consistency and transaction boundaries | Access pattern and query flexibility | Scaling and recovery | Cost, team skills, operability |
|---|---|---|---|---|
| Shared table with tenant id | Isolation depends on every query filtering; leak risk | Cross-tenant analytics easy | Noisy neighbours share resources | Cheapest |
| Schema per tenant | Stronger logical isolation; per-tenant migrations | Per-tenant queries simple | Connection and migration overhead grows with tenants | Moderate |
| Database per tenant | Strongest isolation | Cross-tenant queries hard | Connection budget and operations grow per tenant | Highest |

| Option | Choose when | Do NOT choose when | Week | Evidence status |
|---|---|---|---|---|
| Shared table | Many small tenants with uniform needs and strict query discipline | Contract demands hard isolation | `week-22` | pending: not executed |
| Schema per tenant | Moderate tenant count and per-tenant customisation | Thousands of tenants within a small connection budget | `week-22` | pending: not executed |
| Database per tenant | Few large tenants with strict isolation or residency needs | Many tenants and a small operations team | `week-22` | pending: not executed |

### D-22 Local orchestration: Docker Compose or kind/k3d?

| Option | Consistency and transaction boundaries | Access pattern and query flexibility | Scaling and recovery | Cost, team skills, operability |
|---|---|---|---|---|
| Docker Compose | Not applicable | Simple service definitions, health checks, profiles | Restart policies; single host | Light on memory; quick to start |
| kind or k3d (Kubernetes) | Not applicable | Probes, services, ingress, rolling updates, resource requests and limits | Models orchestration semantics; a laptop is still not multi-AZ | Heavier memory; Kubernetes skills |

| Option | Choose when | Do NOT choose when | Week | Evidence status |
|---|---|---|---|---|
| Docker Compose | Local labs, few services, limited memory | You must learn rolling updates, probes and scheduling semantics | `week-02` onward, `week-17` | pending: not executed |
| kind or k3d | Learning or validating Kubernetes behaviour | The laptop cannot spare the memory (use the Compose fallback and label it) | `week-17` | pending: not executed |

### D-23 Release strategy: rolling, blue-green or canary?

| Option | Consistency and transaction boundaries | Access pattern and query flexibility | Scaling and recovery | Cost, team skills, operability |
|---|---|---|---|---|
| Rolling | Old and new versions coexist; schema must be compatible with both | Gradual replacement | Rollback is another rollout | Cheapest |
| Blue-green | Two slots; switch is atomic at the router; schema must support both during the switch | Instant cutover | Instant rollback while the old slot is kept | Double capacity |
| Canary | Small traffic share to the new version; requires compatible data | Evidence from live traffic before full rollout | Abort on bad signals | Needs routing and metrics |

| Option | Choose when | Do NOT choose when | Week | Evidence status |
|---|---|---|---|---|
| Rolling | Backward-compatible changes and spare capacity | Incompatible schema changes | `week-17`, `week-18` | pending: not executed |
| Blue-green | Fast rollback matters and capacity for two slots exists | Capacity is tight | `week-18` | pending: not executed |
| Canary | You can observe health per version | No metrics to judge the canary | `week-18` | pending: not executed |

### D-24 Migration style: big-bang, strangler or expand-contract?

| Option | Consistency and transaction boundaries | Access pattern and query flexibility | Scaling and recovery | Cost, team skills, operability |
|---|---|---|---|---|
| Big-bang cutover | One switch moment; high-risk window | None during cutover | Rollback is difficult after writes | Short plan, high risk |
| Strangler fig | Ownership moves per route; duplicate writes must be prevented | Facade routes by rule; dual-read comparison | Rollback by routing | Longer duration, facade to run |
| Expand-contract (schema) | Both versions work during the transition | Additive changes first | Contract step happens only when old version is gone | Needs discipline and several releases |

| Option | Choose when | Do NOT choose when | Week | Evidence status |
|---|---|---|---|---|
| Big-bang | Only as analysis of risk, or tiny systems with downtime allowed | Business needs continuous service | `week-21` (risk analysis) | pending: not executed |
| Strangler fig | A legacy module must be replaced with continuous service | The legacy module cannot be isolated behind a facade | `week-21` | pending: not executed |
| Expand-contract | Database or contract changes under continuous service | A maintenance window is available and simpler | `week-18` | pending: not executed |

### D-25 Observability depth: logs only, or metrics and traces?

| Option | Consistency and transaction boundaries | Access pattern and query flexibility | Scaling and recovery | Cost, team skills, operability |
|---|---|---|---|---|
| Logs only | Not applicable | Free-text search; correlation IDs help | Volume grows quickly; slow incident triage | Cheapest |
| Metrics | Not applicable | Aggregates, alerts, SLOs | Cheap to retain; low cardinality required | Needs dashboard skills |
| Traces | Not applicable | Per-request latency across services | Sampling decisions; storage cost | Instrumentation effort |

| Option | Choose when | Do NOT choose when | Week | Evidence status |
|---|---|---|---|---|
| Logs only | Tiny single-process lab | Multi-service incidents need quick triage | `week-20` (baseline) | pending: not executed |
| Metrics | You need alerting, SLOs and error budgets | Debugging a single request path | `week-20`, `week-24` | pending: not executed |
| Traces | Latency spans services or dependencies | A single process with simple flow | `week-20`, `week-24` | pending: not executed |

## 3. Decision defence questions

Use these for any row above. A decision is defended only when each question has a specific answer tied to the requirement, not to a product's reputation.

1. What is the invariant that must never be violated, and which component enforces it?
2. What is the dominant access pattern (reads, writes, ratio, key distribution), and what evidence do you have for it?
3. What is the transaction boundary, and what happens to the business operation if it crosses that boundary?
4. What anomalies can the option permit (stale read, duplicate, reorder, lost update), and how does the design tolerate them?
5. What saturates first, and how do you know? What would you measure?
6. How is the option recovered after failure, and who is responsible for that locally and in production?
7. What does it cost in memory, CPU, money and attention, stated with explicit assumptions?
8. What does the team need to learn to operate it at three in the morning?
9. What is the cheaper alternative you rejected, and under what condition would you have chosen it?
10. What would make you reverse this decision, and what is the migration path and its risk?
11. Which part of the claim is measured and which is predicted? (In this repository, all of it is currently not executed.)
12. What does the local single-node result not prove about production?

## 4. Updating this matrix

When a week is executed on the personal machine and its results are recorded in `week-NN/docs/17-VERIFICATION.md` and `docs/11-PERFORMANCE.md`, change only the Evidence status cells for the affected rows to `executed: see week-NN/docs/17-VERIFICATION.md`, and add the link to the week's ADR that records the final decision. Do not change the guidance text unless the measured evidence contradicts it; if it does, record the contradiction in the week's `docs/22-DECISION-DEFENSE.md`.

Related files: [ARCHITECTURE_CATALOG.md](ARCHITECTURE_CATALOG.md) (where each technology is demonstrated), [CAPACITY_MODEL.md](CAPACITY_MODEL.md) (Little's Law and connection budgets), [SCENARIO_COVERAGE.md](SCENARIO_COVERAGE.md) (requirement to evidence map).
