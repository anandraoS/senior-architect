# 03 - Architecture (Week 04, ParcelPath)

Status: GENERATED / NOT EXECUTED. The diagrams describe the architecture read from the generated code; nothing was compiled or run.
All numbers are ILLUSTRATIVE, ASSUMPTION or PREDICTED. Framework behaviour that was never observed (Spring Boot 4, Spring 7,
Tomcat 11, Jackson 3, grpc-java, the JDK `HttpClient`, Reactor Netty) is marked UNVERIFIED or "verify on the Mac" with a check ID
from [17 Verification](17-VERIFICATION.md). Every component named "SIMULATED" stands for a system that would be separate in
production.

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [04 Concepts](04-CONCEPTS.md) |
[06 Code walkthrough](06-CODE-WALKTHROUGH.md) | [07 Configuration](07-CONFIGURATION.md) | [09 Scenarios](09-SCENARIOS.md) |
[11 Performance](11-PERFORMANCE.md) | [18 Technology comparisons](18-TECHNOLOGY-COMPARISONS.md) |
[19 Capacity planning](19-CAPACITY-PLANNING.md) | [ADR index](adr/README.md) | repository files:
[ARCHITECTURE_CATALOG](../../00-foundation/ARCHITECTURE_CATALOG.md), [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md),
[CLOUD_EQUIVALENCE](../../00-foundation/CLOUD_EQUIVALENCE.md)

## 1. Architectural drivers

| Driver | Consequence for the design |
|---|---|
| The same answer on REST and gRPC | One `TrackingService` in the `core` module behind two thin adapters; one error model with a mapping table (ADR-003, ADR-004) |
| A slow downstream must not become an outage | A deadline budget per request, a bounded courier call, 504 versus 502, tracking and history never call the courier (ADR-008, ADR-009) |
| Work for a departed caller is waste | gRPC cancels the courier call through the call context; WebFlux cancels through the subscription; MVC REST does not (known defect 7, shown on purpose) |
| The thread model must be a comparison, not a belief | Three runtimes with one contract: `mvc-platform`, `mvc-virtual`, `reactive`, selected by `start.sh --runtime` (ADR-001, ADR-015) |
| Connections are expensive, so reuse must be visible | Keep-alive and h2c on 20401, TLS on 20403, a proxy counter `distinctRemotePorts` and a `connbench` tool (ADR-010) |
| Contracts must evolve without breaking consumers | Additive-only changes, consumer contract files, a tolerant reader, proto field numbers (ADR-012) |
| Safe by default, flawed on request | Loopback only, strict reader, `/lab/**` 404 unless lab mode, the unbounded baseline refuses to start without lab mode (ADR-013) |
| Nothing may need Docker or a database | In-memory state, plain JDK courier simulator, `keytool` for TLS (ADR-002, ADR-011) |
| Reproducibility on a laptop | Fixed ports, per-start token, a deterministic fixture, scripts that restart runtimes themselves (ADR-016) |

Quality attribute ranking for this week: correctness of contracts, then bounded failure, then capacity protection, then speed.

## 2. C4 level 1: system context

```mermaid
flowchart TB
    CUST["Customer or partner system (SIMULATED by curl and lab tools)"]
    COUR["Courier scanner app (SIMULATED by curl with a token)"]
    OP["Lab operator (you) with scripts and scenarios"]
    PP["ParcelPath tracking system: REST, gRPC, TLS endpoint, in-memory parcels"]
    PLAN["Courier planning service (SIMULATED by courier-sim, slow on purpose)"]
    CUST -->|"read tracking, history, list, ETA over REST or gRPC"| PP
    COUR -->|"post status events with X-Courier-Token"| PP
    OP -->|"start, stop, seed, observe, inject delay or outage"| PP
    OP -->|"set delay, stop, start, read stats"| PLAN
    PP -->|"GET /courier/{id}/eta with X-Request-Id and X-Deadline-Ms"| PLAN
```

There is no external system: the partner, the courier app and the planning service are all local stand-ins, every address is
`127.0.0.1` or `localhost`, and DNS is not exercised (the TLS certificate names `localhost`; a real deployment adds a DNS name, a
CA-issued certificate and a load balancer, see [14 Cloud mapping](14-CLOUD-MAPPING.md)).

## 3. C4 level 2: containers

```mermaid
flowchart LR
    subgraph clients["Clients (SIMULATED)"]
        CURL["curl"]
        TOOLS["lab-tools Cli: parity, connbench, grpcbench, serbench, slowload, abort, contract, grpc-call"]
    end
    subgraph runtime["One tracking runtime at a time (start.sh --runtime)"]
        MVC["tracking-mvc JVM: Tomcat 11 on 20401 (HTTP/1.1 and h2c), optional TLS connector on 20403, grpc-java on 20402"]
        RX["tracking-reactive JVM: Reactor Netty on 20404 (REST only)"]
    end
    CORE["core library: TrackingService, Fixture, Cursor, RequestValidation, DeadlineBudget, ContractChecker (inside each JVM)"]
    PROTO["grpc-contract library: generated stubs (inside tracking-mvc and lab-tools)"]
    SIM["courier-sim JVM: JDK HttpServer on 20405, virtual-thread executor (SIMULATED slow courier planner)"]
    RUN[(".run/: pids, mode, port, lab, tls-enabled, grpc, courier-token, logs, results, tls/")]
    CURL -->|"HTTP"| MVC
    CURL -->|"HTTP"| RX
    TOOLS -->|"HTTP, HTTPS, gRPC"| MVC
    TOOLS -->|"HTTP"| RX
    MVC --> CORE
    RX --> CORE
    MVC --> PROTO
    MVC -->|"JDK HttpClient, HTTP/1.1, timeout from the budget"| SIM
    RX -->|"WebClient, dedicated pool"| SIM
    SCRIPTS["scripts/*.sh and scenarios/*.sh"] -->|"java -jar, java -cp, curl, keytool"| MVC
    SCRIPTS --> RX
    SCRIPTS --> SIM
    SCRIPTS --> RUN
```

| Container | Process | Port | Technology | Owns |
|---|---|---|---|---|
| `tracking-mvc` | `java -jar backend/tracking-mvc/target/tracking-mvc-1.0.0.jar` | 20401, 20402, 20403 (optional) | Spring Boot 4.0.0, Spring MVC on Tomcat 11, grpc-java 1.71.0 with the shaded Netty transport, JDK `HttpClient` | REST adapters, the gRPC adapter, filters, the TLS connector, counters |
| `tracking-reactive` | `java -jar backend/tracking-reactive/target/tracking-reactive-1.0.0.jar` | 20404 | Spring Boot 4.0.0, Spring WebFlux on Reactor Netty, `WebClient` | The same REST contract, a `WebFilter`, counters |
| `courier-sim` | `java -cp backend/courier-sim/target/classes com.senior.parcelpath.courier.CourierSimMain --port 20405 --delay-ms N` | 20405 | JDK `com.sun.net.httpserver.HttpServer`, virtual threads, no Spring | The slow ETA answer and its counters |
| `lab-tools` | `java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli <command>` | none (client) | JDK `HttpClient`, raw sockets, grpc-java stubs | Measurement and probing |
| `core` and `grpc-contract` | libraries, no process | none | Jackson 3 (core); protobuf and gRPC stubs | Rules, DTOs, the contract |

State lives only in the heap of the running tracking JVM (ADR-002). The two tracking runtimes never run together and share nothing.

## 4. C4 level 3: components

### 4.1 `core` (no Spring)

```mermaid
flowchart TB
    API["api: DTO records (TrackingView, HistoryPage, ParcelPage, EtaView, AddEventResult, EventCommand), ErrorBody, ParcelPathException, Limits, RequestValidation"]
    DOM["domain: ParcelStatus (transition table), Parcel, TrackingEvent, ParcelId, Cursor"]
    SVC["service: TrackingService (thread safe, per-parcel ReentrantLock), Fixture (deterministic data)"]
    DL["deadline: DeadlineBudget (System.nanoTime, courierTimeoutMs)"]
    CT["contract: ContractChecker (tolerant reader), HttpContractSuite (REST behaviour against a live runtime)"]
    SVC --> DOM
    SVC --> API
    API --> DOM
    CT --> API
    DL -.->|"used by both runtimes and the gRPC service, not by TrackingService"| SVC
```

`TrackingService` holds a volatile array of per-parcel states. Each state has a `ReentrantLock`, an event list and an `eventId`
map; an append and every read of that parcel take the same lock, so a reader sees a status, an event count and a last event that
belong together, and two appends never produce the same `seq`. Different parcels never contend. `reset()` builds a fresh array and
publishes it through the volatile field; calls already running keep the old states.

### 4.2 `tracking-mvc`

```mermaid
flowchart TB
    subgraph web["Servlet chain on Tomcat (REST 20401 and TLS 20403 share it)"]
        F1["RequestIdFilter (order HIGHEST+10): echo or generate X-Request-Id"]
        F2["RequestStatsFilter (HIGHEST+20): in-flight gauge, status, remote port, thread (only /api/v1/**)"]
        F3["BodyLimitFilter (HIGHEST+30): POST /api/v1/ needs Content-Length (411), at most 16384 (413)"]
        DS["DispatcherServlet"]
        C1["TrackingController: tracking, history, list"]
        C2["CourierEventController: token, media type, strict parse, addEvent"]
        C3["EtaController: budget, courier call, wait"]
        LC["LabController or LabDisabledController (conditional on parcelpath.lab.enabled)"]
        EH["ApiExceptionHandler: ParcelPathException and framework errors to the uniform body"]
        F1 --> F2 --> F3 --> DS
        DS --> C1
        DS --> C2
        DS --> C3
        DS --> LC
        DS -.-> EH
    end
    subgraph grpcside["gRPC server on 20402 (grpc-java, NettyServerBuilder)"]
        GL["GrpcServerLifecycle: SmartLifecycle, executor choice, 2 s graceful stop"]
        GS["ParcelTrackingGrpcService: GetTracking, ListHistory, GetEta"]
        GM["GrpcMapper and GrpcErrors: proto mapping, status mapping, error-code trailer"]
        GL --> GS --> GM
    end
    TLS["TlsConnectorConfig: additional Tomcat connector 20403 (only with parcelpath.tls.enabled=true)"]
    CC["CourierClient: shared JDK HttpClient, sendAsync, cancellable, awaitEta"]
    ST["ServiceStats: counters behind /lab/stats"]
    SC["StartupChecks: refuse unsafe or inconsistent settings"]
    TS["core TrackingService"]
    C1 --> TS
    C2 --> TS
    C3 --> TS
    C3 --> CC
    GS --> TS
    GS --> CC
    F2 --> ST
    GS --> ST
    CC --> ST
    TLS -.-> DS
    SC -.-> web
```

### 4.3 `tracking-reactive`

```mermaid
flowchart TB
    WF["RequestFilters (WebFilter, order HIGHEST): request id, stats on /api/v1/**, 411 and 413 for POST"]
    RC["TrackingController, CourierEventController, EtaController (annotated, return Mono)"]
    JR["JsonResponses: one strict mapper for success and error bodies"]
    EH["ApiExceptionHandler and GlobalErrorWebExceptionHandler: contract error body for every failure"]
    CW["CourierWebClient: WebClient on a dedicated Reactor Netty pool, Mono.timeout, doOnCancel"]
    RS["ReactiveStats"]
    TS["core TrackingService (CPU only, runs on the event loop)"]
    WF --> RC
    RC --> TS
    RC --> CW
    RC --> JR
    RC -.-> EH
    WF --> RS
    CW --> RS
```

### 4.4 `courier-sim` and `lab-tools`

```mermaid
flowchart LR
    subgraph sim["courier-sim"]
        MAIN["CourierSimMain: --port, --delay-ms, virtual-thread executor, loopback"]
        H["CourierHandlers: /courier/health, /courier/stats, /courier/stats/reset, /courier/config, /courier/{id}/eta"]
        S["CourierStats: requests, completed, aborted, inFlight, maxInFlight, defaultDelayMs, lastDeadlineHeaderMs"]
        MAIN --> H --> S
    end
    subgraph tools["lab-tools"]
        CLI["Cli dispatcher and Args and Loopback guard"]
        CMD["ParityCommand, ConnBenchCommand, GrpcBenchCommand, SerBenchCommand, SlowLoadCommand, AbortCommand, ContractCommand, GrpcCallCommand"]
        SUP["Json, PemTrust, Percentiles, GrpcSupport"]
        CLI --> CMD --> SUP
    end
```

## 5. Deployment view

Everything runs on one machine, as separate processes, all bound to `127.0.0.1`.

```mermaid
flowchart TB
    subgraph mac["Apple Silicon Mac (your machine), loopback only"]
        subgraph jvmA["JVM tracking (-Xmx512m)"]
            P1["20401 REST HTTP/1.1 and h2c"]
            P2["20402 gRPC plaintext"]
            P3["20403 REST TLS (only with --tls)"]
            P4["20404 WebFlux REST (instead of the three above, reactive runtime)"]
        end
        subgraph jvmB["JVM courier-sim"]
            P5["20405 courier ETA, stats, config"]
        end
        FS[(".run/ files, mode 600 and 700")]
        JVMT["short-lived JVMs: lab tools, grpc-call"]
    end
    JVMT --> P1
    JVMT --> P2
    JVMT --> P3
    JVMT --> P4
    P1 --> P5
    P2 --> P5
    P4 --> P5
```

Start order (`start.sh`): validate flags, build when stale, stop the running tracking runtime (keeping a healthy simulator),
check ports, start the simulator, generate the token, start the JVM in a cleaned environment, wait for REST, gRPC, TLS and courier
health. Stop order (`stop.sh`): tracking runtime first, then the simulator.

## 6. Maven module dependencies

```mermaid
flowchart LR
    PARENT["parcelpath parent pom: Spring Boot 4.0.0, Java 21, grpc-bom 1.71.0, protobuf 3.25.5"]
    CORE["parcelpath-core: jackson-databind (Jackson 3)"]
    GC["parcelpath-grpc-contract: grpc-stub, grpc-protobuf, protobuf-java, protobuf plugin"]
    MVC["tracking-mvc: starter-webmvc, starter-actuator, grpc-netty-shaded"]
    RX["tracking-reactive: starter-webflux, starter-actuator"]
    SIM["courier-sim: no dependency"]
    LAB["lab-tools: core, grpc-contract, grpc-netty-shaded, jackson-databind, copy-dependencies"]
    PARENT --> CORE
    PARENT --> GC
    MVC --> CORE
    MVC --> GC
    RX --> CORE
    LAB --> CORE
    LAB --> GC
```

`courier-sim` depends on nothing but the JDK, which is why it can model "a different company's service". `tracking-reactive` does
not depend on `grpc-contract`: it has no gRPC (known defect 4). The starter names and the plugin resolution are UNVERIFIED (checks
C-01, C-02).

## 7. In-memory model (no schema, and why)

There is no database, so there is no schema: the model is a few immutable records and one lock per parcel. A database would add
connection pools, transactions and SQL, which is the subject of Week 03; Week 04 is about the network in front of the data
(ADR-002). The cost is stated plainly: no durability, no second instance, no failover (known defect 1).

```mermaid
classDiagram
    class TrackingService {
        +tracking(parcelId) TrackingView
        +history(parcelId, limit, cursor) HistoryPage
        +list(status, limit, cursor) ParcelPage
        +addEvent(parcelId, command) AddEventResult
        +courierFor(parcelId) String
        +reset()
        +parcelCount() int
        +eventCount() int
    }
    class ParcelState {
        -ReentrantLock lock
        -Parcel parcel
        -List events
        -Map eventIds
        +snapshot()
        +slice(afterSeq, limit)
        +append(eventId, status, location, note, clock)
    }
    class Parcel {
        +String id
        +ParcelStatus status
        +String origin
        +String destination
        +int weightGrams
        +String courierId
        +Instant createdAt
        +Instant estimatedDelivery
    }
    class TrackingEvent {
        +int seq
        +ParcelStatus status
        +String location
        +String note
        +Instant occurredAt
        +String eventId
    }
    class ParcelStatus {
        <<enumeration>>
        CREATED
        IN_TRANSIT
        DELIVERED
        +canBeFollowedBy(next) boolean
    }
    TrackingService "1" --> "100" ParcelState : volatile array
    ParcelState "1" --> "1" Parcel
    ParcelState "1" --> "1..*" TrackingEvent
    Parcel --> ParcelStatus
    TrackingEvent --> ParcelStatus
```

Fixture rules (deterministic): parcel `i` is `PP-` plus `%06d`; status 1..30 CREATED, 31..70 IN_TRANSIT, 71..100 DELIVERED; origin
`CITIES[i % 8]`, destination `CITIES[(i + 3) % 8]`; `weightGrams = 200 + (i * 37) % 4800`; courier `CR-(i % 5) + 1`; `createdAt =
2026-01-01T00:00:00Z + (i - 1)` hours; estimate `createdAt + 72` hours unless DELIVERED. Events: seq 1 CREATED at the origin; IN_TRANSIT
parcels have `1 + (i % 5)` transit events at `HUBS[(i + k) % 12]`; DELIVERED parcels have the same transit events plus a DELIVERED
event; `PP-000050` has 44 transit events (45 in total). Totals: 30 + 203 + 150 = 383.

Status machine of one parcel (the only legal moves, INV-STATUS):

```mermaid
stateDiagram-v2
    [*] --> CREATED
    CREATED --> IN_TRANSIT : event IN_TRANSIT
    IN_TRANSIT --> IN_TRANSIT : another scan
    IN_TRANSIT --> DELIVERED : event DELIVERED
    DELIVERED --> [*]
```

An event that would move a parcel anywhere else is 409 `invalid_transition`; `CREATED` is a valid status name but is always refused as
a posted event.

## 8. Package map

| Module | Package | Contents |
|---|---|---|
| `core` | `com.senior.parcelpath.core.domain` | `ParcelStatus`, `Parcel`, `TrackingEvent`, `ParcelId`, `Cursor` |
| `core` | `...core.api` | DTO records, `ErrorBody`, `ParcelPathException`, `Limits`, `RequestValidation` |
| `core` | `...core.service` | `TrackingService`, `Fixture` (package private) |
| `core` | `...core.deadline` | `DeadlineBudget` |
| `core` | `...core.contract` | `ContractChecker`, `HttpContractSuite` |
| `grpc-contract` | `com.senior.parcelpath.grpc.v1` (generated) | messages, `ParcelTrackingGrpc` stubs from `parcel_tracking.proto` |
| `tracking-mvc` | `com.senior.parcelpath.mvc` | `ParcelPathMvcApplication` |
| `tracking-mvc` | `...mvc.api` | controllers, `ApiExceptionHandler`, `RequestIdFilter`, `RequestStatsFilter`, `BodyLimitFilter`, lab controllers |
| `tracking-mvc` | `...mvc.config` | `ParcelPathProperties`, `RuntimeInfo`, `StartupChecks`, `ServiceBeans`, `TlsConnectorConfig`, `GrpcServerLifecycle` |
| `tracking-mvc` | `...mvc.courier`, `...mvc.grpc`, `...mvc.stats` | `CourierClient`; `ParcelTrackingGrpcService`, `GrpcMapper`, `GrpcErrors`; `ServiceStats` |
| `tracking-reactive` | `com.senior.parcelpath.reactive` and `.api`, `.config`, `.courier`, `.stats` | application, controllers, `RequestFilters`, error handlers, `JsonResponses`, properties, `StartupChecks`, `CourierWebClient`, `ReactiveStats` |
| `courier-sim` | `com.senior.parcelpath.courier` | `CourierSimMain`, `CourierHandlers`, `CourierStats` |
| `lab-tools` | `com.senior.parcelpath.lab` | `Cli`, `Args`, `Loopback`, `PemTrust`, `Percentiles`, `Json`, `GrpcSupport`, eight `*Command` classes |

## 9. Request flow: REST read (tracking, history, list)

```mermaid
sequenceDiagram
    participant C as Client (SIMULATED)
    participant T as Tomcat connector 20401
    participant F as Filters (id, stats, body limit)
    participant K as TrackingController
    participant V as RequestValidation
    participant S as TrackingService
    C->>T: GET /api/v1/parcels/PP-000050/history?limit=20
    T->>F: servlet request
    F->>F: set X-Request-Id, count in-flight, record remote port and thread
    F->>K: chain continues (GET needs no body check)
    K->>V: parcelId and limit
    V-->>K: valid (else ParcelPathException 400)
    K->>S: history(id, 20, cursor or null)
    S->>S: lock this parcel, copy slice, unlock
    S-->>K: HistoryPage (nextCursor h1:20 as base64url)
    K-->>F: 200 JSON, Cache-Control no-store
    F->>F: record status 200, decrement in-flight, total counted last
    F-->>C: response with X-Request-Id
```

A validation failure throws `ParcelPathException`, which `ApiExceptionHandler` turns into `{"status":400,"error":"invalid_limit",...}`;
the stats filter still records the 400. Query parameters are taken as raw strings on purpose so that the core, not a framework
type converter, decides the error code. The id is validated before the lookup, so a malformed id is always 400 and an unknown
well-formed id is 404 (`PP-000000` is well-formed).

## 10. Request flow: courier event (`POST`)

```mermaid
sequenceDiagram
    participant C as Courier (SIMULATED)
    participant F as Filters
    participant B as BodyLimitFilter
    participant E as CourierEventController
    participant S as TrackingService
    C->>F: POST /api/v1/parcels/PP-000030/events with Content-Length
    F->>B: id and stats already set
    B->>B: Content-Length present and at most 16384 else 411 or 413
    B->>E: continue
    E->>E: token configured else 503, token equal (constant time) else 401
    E->>E: parcel id valid else 400
    E->>E: Content-Type application/json UTF-8 else 415
    E->>E: read at most 16385 bytes, strict UTF-8, parse (malformed_json, unknown property, wrong type: invalid_request)
    E->>S: addEvent(id, EventCommand)
    S->>S: parcel exists (404), eventId, status, location, note rules (400)
    S->>S: under the parcel lock: same eventId and same content = replay, same eventId other content = 409, transition check = 409, append
    S-->>E: AddEventResult(replayed true or false)
    E-->>C: 201 new or 200 replay
```

The order of checks is part of the contract (ADR-007): the body-size filter first because it uses only headers and must not make the
server buffer a large body; the token before everything else about the body so that an unauthenticated caller learns nothing
about the shape rules; then the id, the media type, the body syntax, the field rules and the transition. The reactive runtime
reproduces the same order with a `WebFilter` and a controller. Where the two runtimes differ (`message` texts, POST to an unknown
path) is listed in [17 section 8](17-VERIFICATION.md) items 17 and 18.

## 11. Request flow: gRPC `GetTracking` and `ListHistory`

```mermaid
sequenceDiagram
    participant C as gRPC client (grpc-call, SIMULATED)
    participant N as grpc-java server 20402
    participant G as ParcelTrackingGrpcService
    participant S as TrackingService
    participant M as GrpcMapper and GrpcErrors
    C->>N: HTTP/2 stream, parcelpath.v1.ParcelTracking/ListHistory, HistoryRequest (parcel_id, limit 0, cursor empty)
    N->>G: handler on the executor (cached pool or virtual threads)
    G->>G: stats.grpcStarted (in-flight and thread sets shared with REST)
    G->>G: limit 0 means default 20, empty cursor means first page
    G->>S: history(id, 20, null)
    S-->>G: HistoryPage
    G->>M: toProto
    M-->>G: HistoryReply (items, next_cursor empty on the last page, limit)
    G-->>N: onNext, onCompleted
    N-->>C: HEADERS, DATA, trailers grpc-status 0
    Note over G,M: on ParcelPathException: status by code, trailer error-code carries the REST code
    G->>G: stats.grpcFinished(code name), total counted last
```

Mapping table (`GrpcErrors`): any code starting `invalid_` gives `INVALID_ARGUMENT`; `parcel_not_found` and `not_found` give `NOT_FOUND`;
`already_delivered` gives `FAILED_PRECONDITION`; `deadline_exceeded` gives `DEADLINE_EXCEEDED`; `courier_unavailable` gives `UNAVAILABLE`;
`internal_error` gives `INTERNAL`; unknown codes fall back by HTTP status (400, 401, 404, 409, 502 and 503, 504, other). An inbound
message above 65536 bytes is `RESOURCE_EXHAUSTED` from grpc-java itself.

## 12. Request flow: ETA with the deadline budget

The ETA call is the only one that touches the slow downstream. The budget starts when the handler starts and every hop receives only
what is left.

```mermaid
sequenceDiagram
    participant C as Client
    participant E as EtaController (a Tomcat worker thread)
    participant B as DeadlineBudget
    participant S as TrackingService
    participant H as CourierClient (JDK HttpClient)
    participant W as courier-sim 20405 (SIMULATED)
    C->>E: GET /eta with X-Deadline-Ms 500
    E->>E: validate id and deadline (1..5000, digits only)
    E->>B: ofMillis(500), clock starts
    E->>S: courierFor(id): 404 or 409 already_delivered before any courier traffic
    E->>H: etaAsync(courier, id, budget)
    H->>B: courierTimeoutMs(50) = max(1, remaining - 50) = about 450
    H->>W: GET /courier/CR-01/eta?parcel=PP-000050, X-Request-Id, X-Deadline-Ms remaining
    Note over E,H: the handler thread blocks in future.get(courierTimeout + 25 ms)
    W-->>H: 200 etaMinutes after the delay (if the delay is shorter than the timeout)
    H-->>E: EtaView (courier.ok counted)
    E-->>C: 200 with Cache-Control no-store
```

Budget arithmetic (ILLUSTRATIVE, PREDICTED; the handler start is taken as time zero and overhead is ignored):

| Client `X-Deadline-Ms` | Courier request timeout `max(1, remaining - 50)` | Handler waits at most (+25 ms) | Courier delay 300 ms | Courier delay 3000 ms |
|---|---|---|---|---|
| 5000 | about 4950 ms | about 4975 ms | 200 after about 300 ms | 200 after about 3000 ms |
| 1000 (default) | about 950 ms | about 975 ms | 200 | 504 after about 950 ms |
| 500 | about 450 ms | about 475 ms | 200 | 504 after about 450 ms (asserted: under 1500 ms; PREDICTED within budget plus 150 ms, check C-20) |
| 60 | about 10 ms | about 35 ms | 504 after about 10 ms | 504 after about 10 ms |
| 1 | 1 ms (never zero) | 26 ms | 504 | 504 |

The reserve of 50 ms is the time kept back for writing the answer; the extra 25 ms is slack so that the client's own request
timeout normally fires before the handler's wait. `DeadlineBudget.remainingMs()` rounds up, so a budget that has not expired
reports at least 1.

### 12.1 Timeout (504) and unavailable (502)

```mermaid
sequenceDiagram
    participant C as Client
    participant E as EtaController
    participant H as CourierClient
    participant W as courier-sim (SIMULATED)
    C->>E: GET /eta, X-Deadline-Ms 500, courier delay 3000 ms
    E->>H: etaAsync, timeout about 450 ms
    H->>W: GET /courier/CR-01/eta
    Note over H,W: no answer within 450 ms
    H-->>E: HttpTimeoutException becomes 504 deadline_exceeded (courier.timeouts counted)
    H->>W: exchange closed by the client, the simulator later sees an aborted write
    E-->>C: 504 {"status":504,"error":"deadline_exceeded",...}
    Note over E,C: tracking and history stay fast: they never call the courier
```

```mermaid
sequenceDiagram
    participant C as Client
    participant E as EtaController
    participant H as CourierClient
    participant W as courier-sim (stopped)
    C->>E: GET /eta
    E->>H: etaAsync
    H->>W: connect to 127.0.0.1:20405
    W--xH: connection refused (or reset, non-2xx, wrong JSON shape)
    H-->>E: 502 courier_unavailable (courier.unavailable counted)
    E-->>C: 502 {"status":502,"error":"courier_unavailable",...}
```

The ETA future is completed by whichever side finishes first (the HTTP client's timeout or the handler's own wait), so a timeout
is counted once; cancellation is counted by whoever cancels on purpose. A courier answer is trusted only if it is a JSON object
whose `courierId` and `parcelId` equal the ones asked and whose `etaMinutes` is a non-negative integer.

### 12.2 The flawed baseline

With `parcelpath.lab.unbounded-courier=true` the request has no timeout and `awaitEta` calls `future.get()` without a limit: the
only bound is the simulator's own cap of 10 s on a delay. A burst of such calls holds one thread per call for the whole delay
(platform runtime) and nothing tells the client to stop waiting. The startup check refuses the option without lab mode, and the
stats report `runtime.unboundedCourier` so that a lab run can never be mistaken for a safe one (S04-05).

## 13. Request flow: gRPC `GetEta` with deadline and cancellation

```mermaid
sequenceDiagram
    participant C as gRPC client (grpc-call)
    participant N as grpc-java server
    participant G as ParcelTrackingGrpcService
    participant X as Context (call deadline and cancellation)
    participant H as CourierClient
    participant W as courier-sim (SIMULATED)
    C->>N: GetEta with a deadline of 300 ms (or a later cancel after 200 ms)
    N->>G: handler thread
    G->>X: Context.current().getDeadline(): budget = max(1, min(5000, remaining)), default 1000 when none
    G->>H: etaAsync(courier, id, budget), timeout max(1, remaining - 50)
    G->>X: addListener(cancel the courier future, counted courier.cancelled if it really stopped it)
    H->>W: GET /courier/CR-01/eta
    alt deadline passes (courier slower than the budget)
        H-->>G: courier timeout about 50 ms before the context deadline (courier.timeouts)
        G-->>C: DEADLINE_EXCEEDED, error-code deadline_exceeded
    else client cancels explicitly
        X->>G: context cancelled
        G->>H: future.cancel(true) closes the HTTP exchange (courier.cancelled)
        W->>W: later write raises IOException (aborted counted)
        G-->>C: CANCELLED observed by the client
    end
    G->>X: removeListener in finally
```

With a client deadline the courier call normally ends as a courier TIMEOUT about 50 ms before the gRPC context deadline (counted
`courier.timeouts`), because the courier timeout is `remaining - 50`; an explicit client cancel is counted `courier.cancelled`. Both
close the HTTP exchange, so the simulator sees an abort (checks C-09, C-10, C-11; known defects 30 and 35). `serve()` maps a
`CancellationException` to `DEADLINE_EXCEEDED` when the context deadline has expired and to `CANCELLED` otherwise, and swallows
the `StatusRuntimeException` that `onNext` throws on an already-closed call.

### 13.1 REST client disconnect: MVC versus WebFlux

```mermaid
sequenceDiagram
    participant C as REST client
    participant M as MVC handler thread (blocked in future.get)
    participant HC as CourierClient
    participant W as courier-sim (SIMULATED)
    C->>M: GET /eta, X-Deadline-Ms 5000
    M->>HC: etaAsync
    HC->>W: GET (courier delay 3000 ms)
    C--xM: client closes the socket after 300 ms
    Note over M: the servlet thread does not notice, no cancel reaches the courier call
    W-->>HC: 200 after 3000 ms, write succeeds (aborted stays 0)
    HC-->>M: EtaView
    M-->>C: response written to a closed socket, discarded
```

```mermaid
sequenceDiagram
    participant C as REST client
    participant R as Reactor Netty and the Mono
    participant CW as CourierWebClient
    participant W as courier-sim (SIMULATED)
    C->>R: GET /eta
    R->>CW: Mono subscribed, no thread blocks
    CW->>W: GET (delay 3000 ms)
    C--xR: client disconnects
    R->>CW: cancel signal travels upstream through timeout to the WebClient exchange
    CW->>W: connection closed, doOnCancel counts courier.cancelled
    W->>W: later write raises IOException (aborted)
    R->>R: request recorded as status 499 in the stats
```

This difference is deliberate and visible (S04-06): MVC REST does not propagate a disconnect (known defect 7) while gRPC and WebFlux do.
The mitigation on MVC is the bounded budget (waste is at most the budget), not detection; production fixes are async servlet
handlers with a disconnect callback or an edge that enforces timeouts (see [21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md)).

## 14. Local TLS: connector, handshake and ALPN

```mermaid
flowchart LR
    subgraph setup["scripts/tls-setup.sh (once, UNVERIFIED keytool options, C-06)"]
        K1["keytool -genkeypair: RSA 2048, alias parcelpath, CN=localhost, SAN dns:localhost and ip:127.0.0.1, 30 days"]
        K2["keytool -exportcert -rfc: parcelpath-localhost.pem"]
        PW["password: 32 random characters in .run/tls/keystore.pass, read with -storepass:file"]
        K1 --> K2
        PW --> K1
    end
    subgraph start["start.sh --tls"]
        ENV["PB_TLS_KEYSTORE_PASSWORD in the JVM environment only"]
        APP["--parcelpath.tls.enabled=true and --parcelpath.tls.keystore-path=.run/tls/keystore.p12"]
    end
    subgraph conn["TlsConnectorConfig (Tomcat 11 API, UNVERIFIED, C-05)"]
        CN["additional Connector Http11NioProtocol on 127.0.0.1:20403, SSLEnabled, protocols TLSv1.3 and TLSv1.2, PKCS12 key alias parcelpath"]
        UP["Http2Protocol upgrade protocol: ALPN offers h2 then http/1.1"]
        CN --> UP
    end
    setup --> start --> conn
```

```mermaid
sequenceDiagram
    participant C as Client (curl --cacert PEM or lab tool)
    participant T as TLS connector 20403
    participant D as Same DispatcherServlet and filters as 20401
    C->>T: TCP connect to localhost:20403
    C->>T: ClientHello (supported versions, SNI localhost, ALPN h2 and http/1.1)
    T-->>C: ServerHello (TLS 1.3 or 1.2), ALPN h2, certificate CN=localhost
    C->>C: verify certificate chain against the PEM trust anchor, name localhost, validity window
    C->>T: finished, encrypted application data
    C->>T: HTTP/2 stream GET /api/v1/parcels/PP-000001/tracking
    T->>D: same routes and the same bodies as cleartext
    D-->>C: 200 over the encrypted connection
    Note over C,T: no PEM: verification fails (curl exit 60 PREDICTED). Plain HTTP to 20403: not served. TLS 1.1: refused.
```

What the TLS connector adds is confidentiality, integrity and server authentication for the courier token and the tracking data on
that port; what it does not add is client authentication (mutual TLS is not demonstrated), gRPC over TLS (known defect 5), a trusted CA
or rotation (known defect 6). The certificate is self-signed and trusted only when the PEM is passed explicitly; `curl -k` is
never used. A handshake costs round trips and public-key work, which is why the `connbench` modes `tls-h1-new`, `tls-h1` and
`tls-h2` are reported side by side (S04-08, REPORT ONLY).

## 15. HTTP versions and connection reuse

```mermaid
flowchart TB
    subgraph h1new["h1-new: connection per request (Connection: close)"]
        A1["TCP connect"] --> A2["request"] --> A3["response"] --> A4["close"]
    end
    subgraph h1keep["h1-keepalive: one shared client"]
        B1["TCP connect once"] --> B2["request 1 .. n on the same connection, one at a time"]
    end
    subgraph h2c["h2c: HTTP/2 over cleartext"]
        C1["TCP connect once"] --> C2["upgrade to h2c"] --> C3["many streams multiplexed on one connection"]
    end
    subgraph tls["TLS modes (20403)"]
        D1["TCP and TLS handshake"] --> D2["tls-h1: keep-alive over TLS"]
        D1 --> D3["tls-h2: ALPN h2, streams over TLS"]
    end
```

Server limits that shape reuse (from `application.properties`): `server.tomcat.keep-alive-timeout=5s`, `max-keep-alive-requests=100`,
`connection-timeout=10s`, `max-connections=2000`, `accept-count=100`. Consequence (PREDICTED by reasoning from the properties, UNVERIFIED,
check C-14): a long keep-alive run is expected to show a few `distinctRemotePorts` (the server closes a connection after 100
requests), not exactly one; that is why S04-07 asserts "at least 1" for keep-alive and "at least ten times the keep-alive value" for
`h1-new`. The counter `distinctRemotePorts` is a proxy (ports can be reused after a close, IPv6, NAT), not a connection counter (known defect 8).
HTTP/2 limits (maximum concurrent streams, header size) are left at Tomcat's defaults (known defect 14).

## 16. Courier simulator internals

```mermaid
stateDiagram-v2
    [*] --> Received : GET /courier/CR-01/eta?parcel=PP-000050
    Received --> Rejected : bad courier id, parcel or delay (400 invalid_request)
    Received --> Sleeping : requestStarted, inFlight up, maxInFlight tracked, X-Deadline-Ms recorded only
    Sleeping --> Writing : delay elapsed (Thread.sleep on a virtual thread)
    Writing --> Completed : headers and two body halves written with a 2 ms pause, close ok
    Writing --> Aborted : IOException because the client disconnected
    Sleeping --> Dropped : simulator stopping (interrupt)
    Completed --> [*]
    Aborted --> [*]
    Rejected --> [*]
    Dropped --> [*]
```

`etaMinutes = 15 + (parcelIndex * 7) % 165`, so `PP-000050` gives `15 + 350 % 165 = 35`. The body is written in two halves with a 2 ms pause because
the first write after a client abort is accepted by the local TCP stack and only provokes the peer's reset; the second write then
fails reliably (check C-11). The simulator never obeys `X-Deadline-Ms`: it only records `lastDeadlineHeaderMs`, so the cancel in
S04-06 can only be observed through `aborted` (known defect 15). It models neither partial responses, slow bodies, TCP resets nor TLS.

## 17. Threading models

```mermaid
flowchart TB
    subgraph plat["mvc-platform (default)"]
        PA["Tomcat acceptor and poller threads"] --> PW["worker pool http-nio-20401-exec-N, max 200 (S04-10 uses 20)"]
        PW -->|"ETA handler blocks in future.get"| PH["JDK HttpClient: selector thread and its executor"]
        GA["gRPC Netty I/O threads"] --> GE["grpc default executor: cached pool of platform threads, unbounded"]
        GE -->|"GetEta blocks"| PH
    end
    subgraph virt["mvc-virtual"]
        VA["Tomcat acceptor and poller"] --> VW["one virtual thread per request (spring.threads.virtual.enabled=true)"]
        VW -->|"blocking wait parks the virtual thread"| VH["JDK HttpClient"]
        VG["gRPC Netty I/O"] --> VE["virtual-thread-per-task executor owned by GrpcServerLifecycle"]
        VE --> VH
    end
    subgraph rx["reactive (tracking-reactive)"]
        EL["Reactor Netty event loops reactor-http-*: a few threads, cores by default (UNVERIFIED)"] --> RM["Mono pipeline, no thread waits"]
        RM --> RC["WebClient on a dedicated pool: 512 connections, 1024 pending, 10 s acquire, 10 s idle"]
    end
```

| Aspect | `mvc-platform` | `mvc-virtual` | `reactive` |
|---|---|---|---|
| Thread per request | A pooled platform thread, held for the whole request including the courier wait | A new virtual thread, cheap to hold while parked | None: the event loop runs short callbacks |
| Hard cap | `server.tomcat.threads.max` (200, 20 in S04-10); further requests wait in Tomcat's executor queue on accepted connections (up to `max-connections` 2000), and `accept-count` 100 is only the operating system backlog beyond that (Tomcat NIO behaviour per its documentation, UNVERIFIED, check C-14) | No thread cap; the courier simulator, the HTTP client and the budget are the bounds | Pool of 512 connections and 1024 pending acquirers |
| What a slow courier costs | One worker per slow ETA until the budget ends | One parked virtual thread per slow ETA | One subscription and one pooled connection |
| gRPC | grpc default cached executor | virtual-thread-per-task executor | not offered (known defect 4) |
| Handler threads counted by `/lab/stats` | distinct Tomcat thread names | distinct names, `virtualHandlerThreads` at least 1 | distinct threads accepting `/api/v1/**` requests (S04-10: at most `max(4, CPU cores)`) |
| Courier call API | `sendAsync` plus a blocking `get` with timeout | same | `WebClient` plus `Mono.timeout` |
| Disconnect | not propagated (known defect 7) | not propagated | cancels the courier call |
| Risk to remember | Pool exhaustion makes unrelated endpoints queue behind slow ones | `synchronized` pinning or unbounded concurrency downstream (not exercised here) | Any blocking call on an event loop (the core service is CPU only on purpose) |

PREDICTED direction (never measured): with a 20-thread pool and 60 simultaneous 500 ms ETA calls, `mvc-platform` needs about three waves
(about 1.5 s plus overhead), while `mvc-virtual` and `reactive` finish in about one courier delay plus overhead; all three answer 200
for every request (asserted); durations are REPORT ONLY. The prediction would be wrong if the courier simulator, the HTTP client's
own executor or the lab tool became the bottleneck, or if the machine had too few cores for 60 concurrent clients. Virtual threads
and reactive code do not add capacity to the courier: they only stop each waiting call from costing a platform thread
(ADR-001, ADR-015; Week 15 repeats this for a database).

## 18. Little's law applied (ILLUSTRATIVE)

`L = lambda x W`: the average number of calls in the system equals the arrival rate times the time each spends there
([CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md)). For the ETA endpoint on platform threads, `L` is the number of busy workers and `W`
the time a request holds one.

| Case (ASSUMPTION: only ETA traffic, W is the courier delay) | lambda | W | L (busy workers) | Reading |
|---|---|---|---|---|
| 20 workers, delay 500 ms, budget 2000 | up to 40 per second | 0.5 s | 20 | Ceiling `20 / 0.5 = 40` per second; a burst of 60 queues for three waves |
| 200 workers, delay 500 ms | up to 400 per second | 0.5 s | 200 | The ceiling is 400 per second before requests start to queue for a worker |
| 200 workers, delay 3000 ms, budget 1000 (bounded) | up to 200 per second | about 0.95 s (the budget) | 200 | The bound caps `W`, so a courier outage costs at most about one second per call |
| 200 workers, delay 3000 ms, unbounded baseline | 66 per second at the ceiling | 3 s | 200 | `200 / 3 = 66.7`; above that, requests wait for a worker in Tomcat's queue and the wait grows without a bound other than `max-connections` and the clients' own timeouts (UNVERIFIED, check C-14) |
| mvc-virtual or reactive, same arrival 200 per second, W 0.95 s | 200 per second | 0.95 s | about 190 in flight, no worker held | The concurrency exists but costs no platform thread |

The honest point: a bound on `W` (the budget) bounds `L` for a given arrival rate; a thread model changes what each unit of `L`
costs. Neither speeds up the courier. A bulkhead (a separate pool for ETA calls) is the classic remedy when platform threads are
shared with fast endpoints; this lab shows the failure instead (tracking is fast only while the pool has a free worker).

## 19. Lab mode, startup checks and the counters

```mermaid
flowchart TB
    S["Spring Boot start"] --> SC["StartupChecks (InitializingBean)"]
    SC -->|"unbounded-courier=true and lab.enabled=false"| X1["IllegalStateException: refuse to start"]
    SC -->|"tls.enabled=true and no keystore path, password or file"| X2["IllegalStateException"]
    SC -->|"reserve not in 0..default-1, default not in 1..max, bad ports, bad courier URL"| X3["IllegalStateException"]
    SC -->|"all rules hold"| OK["context starts"]
    OK -->|"lab.enabled=true"| LC["LabController: /lab/stats, /lab/stats/reset, /lab/reset, /lab/config"]
    OK -->|"lab.enabled=false or absent"| LD["LabDisabledController: every method on /lab/** is 404 not_found"]
```

`ServiceStats` counters (both runtimes expose the same keys, a value that does not exist in a runtime is `null`): `runtime`
(`mode`, `virtualThreads`, `tomcatMaxThreads`, `deadlineDefaultMs`, `unboundedCourier`), `requests` (`total`, `inFlight`, `maxInFlight`,
`byStatus`), `connections.distinctRemotePorts`, `threads` (`distinctHandlerThreads`, `virtualHandlerThreads`), `courier` (`calls`, `ok`,
`timeouts`, `unavailable`, `cancelled`), `grpc` (`calls`, `byCode`). REST under `/api/v1/` and gRPC share the in-flight gauge and
the thread sets; `requests.total` and `byStatus` are REST only; `/lab/**` and `/actuator/**` are not counted. The total is
incremented last, so a reader that sees the new total also sees the other counters of that request (known defect 31). The sets of
ports and thread names are capped at 100000. The configuration never includes the token or the keystore password.

## 20. Process lifecycle

```mermaid
sequenceDiagram
    participant U as You
    participant ST as start.sh
    participant SIM as courier-sim JVM
    participant APP as tracking JVM
    participant R as .run/
    U->>ST: bash scripts/start.sh --lab
    ST->>ST: validate flags, ensure_built, stop old runtime (keep courier), check ports
    ST->>SIM: java -cp courier-sim classes CourierSimMain --port 20405 --delay-ms N
    SIM-->>R: courier.pid, logs/courier.log
    ST->>ST: new token (48 hex) into .run/courier-token mode 600
    ST->>APP: subshell: scrub environment, export PB_COURIER_TOKEN, exec java -jar with non-secret flags
    APP-->>R: tracking.pid, logs/tracking.log
    ST->>ST: write mode, port, lab, tls-enabled, grpc
    loop at most 60 s
        ST->>APP: GET /actuator/health, gRPC port open, TLS health, courier health
    end
    ST-->>U: started runtime=... rest=... grpc=... tls=... courier=... lab=...
```

## 21. Failure modes

| Failure | Detection | Behaviour | Where shown |
|---|---|---|---|
| Courier slower than the budget | `courier.timeouts` | 504 `deadline_exceeded`; tracking and history unaffected | S04-05 |
| Courier stopped or refusing | `courier.unavailable` | 502 `courier_unavailable`; recovers when the courier returns, no restart | S04-12 |
| Courier answers 500, bad JSON or another parcel's id | `courier.unavailable` | 502 `courier_unavailable` (the courier body is not passed on) | `EtaTimeoutTest`, `ReactiveEtaTest` |
| Courier faster than the budget | `courier.ok` | 200 with `source:"courier"` | all ETA tests |
| Client deadline or cancel on gRPC | `grpc.byCode`, `courier.timeouts` or `courier.cancelled`, simulator `aborted` | `DEADLINE_EXCEEDED` or `CANCELLED`; the courier call is ended | S04-06 |
| Client disconnect on MVC REST | simulator `aborted` stays 0 | The handler thread keeps waiting until the answer or the budget (known defect 7) | S04-06 |
| Worker pool exhausted (platform runtime, slow ETA calls) | `maxInFlight` at the thread cap | New requests wait for a worker in Tomcat's queue (connections up to `max-connections` 2000 are accepted; `accept-count` 100 is the OS backlog beyond that); fast endpoints wait too | S04-10 (20 threads), [20 Incidents](20-INCIDENTS-AND-RCA.md) |
| Oversize or length-less POST | 413, 411 | Rejected from the headers before any body read | S04-02 |
| Malformed or unknown-property body | 400 `malformed_json`, `invalid_request` | Nothing stored | S04-02 |
| Tampered cursor | 400 `invalid_cursor` | No state change | S04-03 |
| Duplicate event | 200 `replayed:true` or 409 `event_id_reused` | Nothing appended | S04-04 |
| Certificate unknown to the client | curl exit 60 | Handshake fails; no data flows | S04-08 |
| Application restart | all courier events gone | Fixture re-created (known defect 1) | S04-12 |
| Tomcat rejects a request before the servlet (bad request line, bad percent-encoding) | status 400 | Boot's error body, no `X-Request-Id` (known defect 16) | [17](17-VERIFICATION.md) |

## 22. Boundaries: synchronous and asynchronous

| Boundary | Style | Why |
|---|---|---|
| Client to REST or gRPC | Synchronous request and reply | The week is about request-response behaviour |
| ETA to courier | Synchronous from the caller's view; asynchronous inside (`sendAsync`, `Mono`) with a bounded wait | The async API makes cancellation possible |
| Event ingest | Synchronous, idempotent | The courier needs to know it was stored |
| Events and queues | None | No broker in this week (Week 06 and later) |
| Lab tools to runtimes | Synchronous clients with their own timeouts (client timeout 8000 ms in `slowload`) | A tool must never hang |

## 23. Technology alternatives (decision map)

| Decision | Chosen | Alternatives and why not (here) | Reversal condition |
|---|---|---|---|
| Default runtime | Spring MVC on Tomcat | WebFlux as default: harder to read, no gain while the dependency is one HTTP call; kept as the comparison runtime (ADR-001, ADR-015) | Measured evidence that event loops win for the real workload and the team can operate them |
| Second protocol | gRPC with grpc-java | Spring gRPC starter: a newer moving part for Boot 4; plain grpc-java keeps the lifecycle visible (ADR-005) | The starter is mature for Boot 4 and removes code |
| Courier client | JDK `HttpClient` (MVC), `WebClient` (WebFlux) | Apache HttpClient, OkHttp: extra dependency without a lesson (ADR-009) | A need for features the JDK client lacks |
| Pagination | Keyset cursors | Offset and limit: duplicates and gaps under writes, cost grows with offset (ADR-006) | Random page access becomes a requirement |
| State | In-memory | A database: Week 03 (ADR-002) | Durability or more than one instance |
| TLS | Self-signed keystore, programmatic connector | A reverse proxy (nginx, Envoy), a managed edge: realistic but not a Java lesson here (ADR-011) | Any deployment beyond the laptop |
| Contract testing | Own small checker plus OpenAPI document | Pact or Spring Cloud Contract: heavy for two files (ADR-012) | Many consumers and a pipeline |
| Benchmarks | Simple timed loops | JMH: more rigorous, more setup (known defect 9) | A real performance claim is needed |

## 24. Scaling evolution (design text, ILLUSTRATIVE, not implemented)

1. This week: one tracking JVM, one simulator, in-memory state, loopback.
2. Several tracking instances: externalise the state first (a database with keyset queries on `(parcel_id, seq)` and a unique key on
   `(parcel_id, event_id)` for idempotency); sticky sessions are not needed because the service is stateless once state moves.
3. A gateway or load balancer terminates TLS, enforces timeouts, rate limits and authentication, and propagates a deadline header;
   the in-process budget stays as the inner bound.
4. gRPC between internal services with deadlines by default; REST at the edge for browsers and partners; a schema registry or a
   contract test pipeline guards both.
5. A circuit breaker and a bulkhead (separate pool or concurrency limit) in front of the courier call; retries only for idempotent
   calls with backoff and jitter and only within the remaining budget.
6. Event ingest through a queue when courier volume demands it (Week 06 onwards); the idempotency key stays the arbiter.

## 25. Where each architecture question is answered

| Question | Answer |
|---|---|
| Why two protocols over one service? | Sections 1, 4.2, 11; ADR-003, ADR-004; [18](18-TECHNOLOGY-COMPARISONS.md) |
| What happens to a slow courier call? | Sections 12 to 13; ADR-008, ADR-009; S04-05, S04-06 |
| What does cancellation reach? | Section 13.1; known defect 7; S04-06 |
| How do threads behave under load? | Sections 17, 18; ADR-001, ADR-015; S04-10; [11](11-PERFORMANCE.md), [19](19-CAPACITY-PLANNING.md) |
| What does TLS add and cost? | Section 14; ADR-011; S04-08; [12](12-SECURITY.md) |
| How is reuse shown? | Section 15; ADR-010; S04-07 |
| How is evolution kept safe? | [04 Concepts](04-CONCEPTS.md) (schema evolution); ADR-012; S04-11 |
| What is in memory and what is lost on restart? | Section 7; ADR-002; S04-12 |
| Which defects are known? | [17 section 8](17-VERIFICATION.md) |
