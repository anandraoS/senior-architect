# 18 - Technology comparisons (Week 04, ParcelPath)

Status: GENERATED / NOT EXECUTED. Nothing in this document was compiled, started or measured. Every number is PREDICTED (derived from stated reasoning), ILLUSTRATIVE (a worked example), ESTIMATE, ASSUMPTION or UNVERIFIED. Every results table is blank; a blank row means NOT EXECUTED. Commands whose output depends on macOS, the JDK, Maven resolution, curl or openssl builds, or on Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 / grpc-java 1.71.0 behaviour are marked "verify on the Mac". No comparison below names a winner: each states a PREDICTED direction, the reasoning behind it, and the observation that would prove the prediction wrong. Where a comparison arm does not exist in the project (GraphQL, messaging, RestClient, OkHttp, Spring gRPC, a reverse proxy, HTTP/3) the arm is labelled NOT IMPLEMENTED and is compared by reasoning only.

Working directory for every command is `week-04` unless stated. The parent folder name of the repository contains a space, so quote any absolute path you build yourself. All ports are on 127.0.0.1: 20401 REST (HTTP/1.1 and h2c), 20402 gRPC plaintext (mvc runtimes only), 20403 REST over TLS (only with `start.sh --tls`), 20404 WebFlux REST (reactive runtime only), 20405 courier simulator. Exactly one tracking runtime runs at a time (`start.sh --runtime mvc-platform|mvc-virtual|reactive`) plus the courier simulator. There is no database and no Docker: state is in memory and a restart re-creates the fixture (100 parcels PP-000001..PP-000100, 383 events). No command in this file puts a secret on a command line: the courier token lives in `.run/courier-token` and is only sent through curl's standard-input configuration (`-K -`), and the TLS keystore password lives in `.run/tls/keystore.pass` and only reaches the JVM as the environment variable `PB_TLS_KEYSTORE_PASSWORD` set inside `start.sh`.

Related documents: [09-SCENARIOS.md](09-SCENARIOS.md) (scenarios S04-01 .. S04-12), [11-PERFORMANCE.md](11-PERFORMANCE.md) (load profiles and blank result tables), [10-TESTING.md](10-TESTING.md), [17-VERIFICATION.md](17-VERIFICATION.md) (checks C-01 .. C-20 in its checks section; known defects in section 8), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [12-SECURITY.md](12-SECURITY.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), the decisions in [adr/README.md](adr/README.md), and the foundation documents [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (decisions D-07 threading model, D-08 REST or gRPC, D-18 resilience controls, D-06 messaging) and [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) (Little's Law, retry amplification, why laptop numbers diverge from production).

This document answers the specification row for Week 04: REST/JSON versus gRPC/Protobuf (and, by reasoning only, GraphQL and messaging); HTTP/1.1 versus HTTP/2 versus HTTP/3 and the cost of connection reuse and of TLS; Tomcat platform threads versus virtual threads versus WebFlux on Netty under a slow dependency; the HTTP client libraries that could call the courier (JDK `HttpClient`, `WebClient`, `RestClient`, OkHttp); grpc-java standalone versus Spring gRPC; the protoc code-generation options; TLS terminated at a proxy versus in the application; and the two resilience comparisons that the lab can actually execute (bounded versus unbounded courier call, and cancellation behaviour in the three runtimes).

## 1. Method shared by all comparisons

### 1.1 What a fair comparison needs

| Rule | Why | How it is applied here |
|---|---|---|
| Same requirement | A protocol that returns different answers is not faster. | CMP-01 starts from the parity check: `Cli parity` over all 100 parcels must report `tracking_mismatches=0`, `history_mismatches=0`, `rest_errors=0`, `grpc_errors=0`, `parity_ok=true` before any size or latency number is read (scenario S04-01). The runtime comparison CMP-03 requires every `slowload` request to be 200 in every runtime (asserted by S04-10). A run with a broken requirement is a finding, not a data point. |
| Same workload | A different request mix changes the answer. | Every pair of arms uses the same lab-tool command line (same `--requests`, `--concurrency`, `--deadline-ms`, `--parcel`) and the same courier delay (`bash scripts/courier.sh delay N` or `start.sh --courier-delay-ms N`). The fixture is deterministic, so the same parcel returns the same bytes in every arm. |
| One variable | Two changes at once cannot be attributed. | One start flag per comparison: `--runtime`, `--tomcat-threads`, `--tls`, `--unbounded-courier`, or one `--mode` of a lab tool. |
| Fresh state | Leftover counters and events distort counts. | `curl -sS -X POST "$B/lab/stats/reset"` before each arm (lab mode); `POST /lab/reset` or a restart before anything that appends events (17 section 8 item 22: the contract suite assumes a fresh fixture). |
| Warm-up discarded | JIT, class loading, first connections distort the first seconds. | Every lab tool sends 10 warm-up requests that are not measured (`connbench`, `grpcbench`) or warms up with the same number of iterations as the timed loop (`serbench`). Run the first arm once and discard it when comparing across JVM restarts. |
| Repeat and alternate | One run proves nothing; thermal state and the OS cause order effects. | Three runs per arm in the order A B B A A B; record the order. Compare medians of the three p50 values and keep the min and max. |
| State the model | A closed generator slows down when the server slows down. | `slowload` is a CLOSED model (`--concurrency` workers each send the next request after the previous one finished); `connbench` and `grpcbench` are sequential (concurrency 1). Neither is an open arrival-rate generator, so none of them can show queue growth at a fixed offered rate (see [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), heading "Closed versus open workload models", and coordinated omission). Every result row names the model. |
| One tracking runtime at a time | Two JVMs, the courier simulator and the load tool share the same cores. | `start.sh` stops a running tracking runtime before it starts the next one and keeps a healthy courier simulator; S04-10 restarts through the three runtimes itself. |
| Check for leaked defaults | A stray exported variable would silently change a start mode. | `start.sh` runs the JVM with a cleaned environment (only PATH, HOME, LANG, TMPDIR are inherited) and prints one `effective ...` line per setting plus the names (never values) of ignored `PARCELPATH_*`, `SPRING_*`, `SERVER_*`, `MANAGEMENT_*`, `PB_*`, `JAVA_TOOL_OPTIONS`, `JDK_JAVA_OPTIONS`, `_JAVA_OPTIONS`. Copy those lines into the run header. |
| Loopback is not a network | RTT is about zero, bandwidth is effectively unlimited, there is no packet loss. | Every comparison below that is about the network (HTTP versions, TLS handshakes, payload size) states which part of the production effect loopback hides (see [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), heading "Why laptop numbers diverge from production"). |

### 1.2 Run header (copy once per session; blank)

| Field | Value |
|---|---|
| Comparison ID and scenario ID |  |
| Date |  |
| Machine (model, RAM), macOS version |  |
| JDK vendor and full version (`java -version`) |  |
| Spring Boot version resolved (C-01), grpc-java and protobuf-java versions resolved (C-02) |  |
| `start.sh` `effective ...` lines (runtime, lab, heap, tomcat threads, grpc / tls, unbounded ETA, courier delay, ignored variables) |  |
| `.run/mode` and `.run/port` |  |
| Courier delay (`bash scripts/courier.sh stats` field `defaultDelayMs`) |  |
| Workload model (closed `slowload`, sequential `connbench`, ...), requests, concurrency, deadline |  |
| Other applications running, battery or mains power, thermal state |  |
| Repeats and order |  |
| Status | NOT EXECUTED |

### 1.3 Helpers (paste once into ONE terminal; working directory `week-04`; verify on the Mac)

```bash
B=http://127.0.0.1:20401
lab() { java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli "$@"; }
stats()      { curl -sS "$B/lab/stats?format=flat"; }
statsreset() { curl -sS -X POST "$B/lab/stats/reset" > /dev/null; }
labreset()   { curl -sS -X POST "$B/lab/reset"; }
courier()    { bash scripts/courier.sh "$@"; }
mkdir -p .run/results
```

`lab` is the documented class-path form of the lab tools; the tools must be built first (`bash scripts/build.sh`, which runs `mvn -q -Dmaven.test.skip=true package` once; needs Maven and internet access the first time, verify on the Mac; the class-path separator is `:` on macOS and Linux). Scripts that need the tools (`run-scenario.sh`, `grpc.sh`) build them first. `stats` needs a runtime started with `--lab` (otherwise every `/lab/**` method answers 404 `not_found`); `?format=flat` prints one `path=value` line per number, for example `requests.total`, `requests.maxInFlight`, `connections.distinctRemotePorts`, `threads.distinctHandlerThreads`, `threads.virtualHandlerThreads`, `courier.calls`, `courier.ok`, `courier.timeouts`, `courier.unavailable`, `courier.cancelled`, `grpc.calls`, `grpc.byCode.OK`. `courier` forwards to `scripts/courier.sh` (`start [--delay-ms N]`, `stop`, `delay N`, `stats`, `reset`, `status`). The courier statistics JSON has `requests`, `completed`, `aborted`, `inFlight`, `maxInFlight`, `defaultDelayMs`, `lastDeadlineHeaderMs`.

### 1.4 Facts about what the project can and cannot measure (read before predicting)

| Fact | Consequence for the comparisons |
|---|---|
| `serbench`, `connbench`, `grpcbench` are simple timed loops, not JMH: JIT warm-up, GC and clock resolution apply (17 section 8 item 9). | Every number is indicative after execution only. Sizes (bytes) are exact; times are not. A difference below the run-to-run spread is not a result. |
| `serbench` serialises one history page (`HistoryPage` for PP-000050 as Jackson 3 JSON, `HistoryReply` as protobuf) and never decodes, never frames, never sends. | It compares encode cost and payload size only. Decode cost, HTTP framing, header compression and the network are outside it. |
| `connbench` is sequential (one request at a time). | It shows the cost of opening connections and of TLS handshakes. It CANNOT show HTTP/2 multiplexing, which needs concurrent streams on one connection. No shipped tool runs concurrent HTTP/2 streams (`slowload` uses HTTP/1.1 through one JDK client). |
| `connections.distinctRemotePorts` is the number of distinct client TCP ports seen on tracking requests since the last reset (17 section 8 item 8). | A proxy for the number of client connections, not a counter: a port reused after a close, IPv6 or NAT makes it lower than the true number. It never counts the gRPC port (the counter lives in the REST filter). |
| The lab endpoints exist only with `start.sh --lab` and have no token (17 section 8 item 13). | Every arm that reads counters starts with `--lab`. Never enable them outside a lab. |
| `grpc-call` waits (at most 3 s) for the channel to be READY before it starts its deadline and cancel timers, and accepts any identifier-shaped `--parcel` (1..64 of `A-Za-z0-9._-`). | A deadline of a few milliseconds measures the call, not the channel connect. The other tools keep the strict `PP-nnnnnn` check. |
| The gRPC server has no reflection service. | `grpcurl` needs the proto file (`-import-path` and `-proto`); the project ships `grpc-call` instead (17 section 8 item 5; check C-18). |
| The reactive runtime has no gRPC server and no TLS connector (17 section 8 item 4). | CMP-01 and CMP-07 arms with gRPC or TLS run on `mvc-platform` or `mvc-virtual` only. |
| The tracking runtime and the courier simulator both run on the same laptop as the load generator. | A saturated generator under-reports. The courier simulator is a virtual-thread JDK `HttpServer`: it never limits concurrency (it cannot model a dependency that sheds load; 17 section 8 item 15). |
| With a client deadline the courier call normally ends as a courier TIMEOUT about 50 ms before the gRPC context deadline (`courier.timeouts`); only an explicit client cancel is counted as `courier.cancelled` (17 section 8 item 30 and 35, both FIXED). | A comparison that reads `courier.cancelled` must use `--cancel-after-ms`, never a deadline. |
| All timings in S04-05 and S04-10 are PREDICTED within slack tolerances (check C-20); durations in S04-07, S04-08, S04-09, S04-10 are REPORT ONLY. | The scenarios assert only deterministic facts (status codes, counts, bytes). The comparisons below read the REPORT ONLY lines. |

### 1.5 The real flags used in this file

| Tool | Flags used here (all exist in the scripts and classes) |
|---|---|
| `scripts/start.sh` | `--runtime mvc-platform|mvc-virtual|reactive`, `--tomcat-threads N` (1..500, mvc only), `--lab`, `--tls` (mvc only; needs `bash scripts/tls-setup.sh` first), `--unbounded-courier` (needs `--lab`), `--courier-delay-ms N` (0..10000), `--no-courier`, `--grpc-off` (mvc only), `--heap 512m` |
| `scripts/courier.sh` | `start [--delay-ms N]`, `stop`, `delay N`, `stats`, `reset`, `status` |
| `scripts/grpc.sh` | forwards everything to `grpc-call --target 127.0.0.1:20402`: `--method GetTracking|ListHistory|GetEta --parcel ID [--limit N] [--cursor C] [--deadline-ms D] [--cancel-after-ms X]` |
| `Cli parity` | `--rest URL --grpc HOST:PORT [--parcels 100]` |
| `Cli connbench` | `--mode h1-new|h1-keepalive|h2c|tls-h1-new|tls-h1|tls-h2 --base URL [--requests 200] [--cacert PEM] [--parcel PP-000001]` |
| `Cli grpcbench` | `--target HOST:PORT --mode reuse|new-channel [--requests 200]` |
| `Cli serbench` | `[--events 20] [--iterations 20000]` (events 1..1000, iterations 1..5000000) |
| `Cli slowload` | `--base URL --requests N --concurrency C [--deadline-ms D] [--parcel PP-000050] [--client-timeout-ms 8000]` |
| `Cli abort` | `--base URL --requests K --abort-after-ms X [--deadline-ms D] [--parcel PP-000050]` |
| `Cli contract` | `--base URL --contracts DIR [--mutate]` |
| `scripts/run-scenario.sh` | `S04-01` (parity), `S04-05` (bounded versus unbounded), `S04-06` (cancellation), `S04-07` (connection reuse), `S04-08` (local TLS), `S04-09` (REST versus gRPC overhead), `S04-10` (thread models), `S04-11` (contract evolution), `S04-12` (courier outage) |

### 1.6 Which comparison answers which question

```mermaid
flowchart TD
    Q["What are you deciding?"] --> D1["REST or gRPC for the partner read path?"]
    Q --> D2["How many connections, and does TLS change the cost?"]
    Q --> D3["Which threading model waits for a slow courier?"]
    Q --> D4["Which client library calls the courier?"]
    Q --> D5["grpc-java directly or a Spring starter?"]
    Q --> D6["How are stubs generated?"]
    Q --> D7["Who terminates TLS?"]
    Q --> D8["Why a timeout derived from a budget?"]
    Q --> D9["What happens when the caller leaves?"]
    D1 --> C1["CMP-01, scenarios S04-01 and S04-09"]
    D2 --> C2["CMP-02, scenarios S04-07 and S04-08"]
    D3 --> C3["CMP-03, scenario S04-10"]
    D4 --> C4["CMP-04, scenarios S04-05, S04-06, S04-10 and S04-12"]
    D5 --> C5["CMP-05, reasoning only"]
    D6 --> C6["CMP-06, check C-02"]
    D7 --> C7["CMP-07, scenario S04-08"]
    D8 --> C8["CMP-08, scenario S04-05"]
    D9 --> C9["CMP-09, scenario S04-06"]
```

### 1.7 Confidence labels used in the predictions

HIGH: follows from the code alone (control flow, constants in `application.properties`, the proto file, the fixture). MEDIUM: follows from the code plus typical Tomcat, grpc-java, JDK `HttpClient` or Reactor Netty behaviour. LOW: depends on hardware, timing, library versions, the macOS network stack or the JIT. A prediction that turns out wrong is a result, not an embarrassment: record it and explain it.

### 1.8 Constants that every prediction below relies on (read from the files)

| Constant | Value | Source |
|---|---|---|
| Tomcat `server.tomcat.threads.max` | 200 (S04-10 lowers it to 20 with `--tomcat-threads 20`) | `application.properties`, `start.sh` |
| Tomcat `accept-count`, `max-connections` | 100, 2000 | `application.properties` |
| Tomcat `keep-alive-timeout`, `max-keep-alive-requests`, `connection-timeout` | 5 s, 100, 10 s (Boot 4 property names UNVERIFIED, check C-14) | `application.properties` |
| `server.http2.enabled` | true (h2c upgrade next to HTTP/1.1 on 20401; check C-04) | `application.properties` |
| `spring.threads.virtual.enabled` | false by default; `start.sh --runtime mvc-virtual` passes true (check C-08); the gRPC executor follows the same switch (virtual-thread-per-task executor owned by `GrpcServerLifecycle`; in `mvc-platform` grpc-java's own default executor, an unbounded cached pool of platform threads) | `application.properties`, `GrpcServerLifecycle` |
| gRPC server | `NettyServerBuilder` (grpc-netty-shaded) on 127.0.0.1:20402, `maxInboundMessageSize` 65536, graceful shutdown 2 s | `GrpcServerLifecycle` |
| Deadline budget | default 1000 ms, maximum 5000 ms, reserve 50 ms; courier timeout `max(1, remaining - 50)` ms; the handler waits at most that plus 25 ms (`SAFETY_MS`) | `Limits`, `DeadlineBudget`, `CourierClient` |
| Courier client (MVC) | one shared JDK `HttpClient`, HTTP/1.1, connect timeout 200 ms, `sendAsync` plus `future.get`, per-request timeout from the budget; `X-Request-Id` and `X-Deadline-Ms: <remaining>` forwarded | `CourierClient` |
| Courier client (reactive) | `WebClient` on Reactor Netty, dedicated pool 512 connections, 1024 pending acquires, 10 s acquire timeout, 10 s max idle; connect timeout 200 ms; `Mono.timeout(courierTimeoutMs)` | `CourierWebClient` (17 section 8 item 28, FIXED) |
| Courier simulator | JDK `HttpServer` on a virtual-thread executor, `etaMinutes = 15 + (parcelIndex * 7) % 165` (PP-000050 gives 35), delay 0..10000 ms, ignores `X-Deadline-Ms` | `CourierHandlers` |
| Error mapping | courier timeout (including connect timeout) 504 `deadline_exceeded`; refused, reset, non-2xx or bad JSON 502 `courier_unavailable` | `CourierClient`, `CourierWebClient` |
| Fixture | PP-000050 has 45 events (pages of 20, 20, 5); `PP-000050` courier is CR-01 | brief section 4 |
| Message size cap | gRPC 65536 bytes inbound; REST body 16384 bytes (411 without Content-Length, 413 above) | `GrpcServerLifecycle`, `Limits` |

---

## 2. CMP-01: REST/JSON versus gRPC/Protobuf (and GraphQL and messaging by reasoning)

Decision records: [adr/ADR-003-rest-json-primary-contract.md](adr/ADR-003-rest-json-primary-contract.md), [adr/ADR-004-grpc-protobuf-second-protocol.md](adr/ADR-004-grpc-protobuf-second-protocol.md). Foundation decision D-08 in [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md). Scenarios S04-01 (parity) and S04-09 (overhead).

### 2.1 Hypothesis

H-01: REST/JSON and gRPC/Protobuf return the same values for `tracking` and `history` (the same-result rule of the brief: status enum mapped to the REST string, absent REST null becomes the empty string, `limit` 0 means the default 20), so the choice is about cost, tooling and fit, not correctness. PREDICTED differences, all from reading the proto file, the REST records and the two server paths:

1. Payload: the protobuf form of a history page is smaller than the JSON form, mostly because field names are replaced by one-byte tags, integers use varints and the status is an enum number. S04-09 asserts `protobuf_bytes < json_bytes` (the only deterministic assertion of the comparison). ESTIMATE of the ratio for a 20-event page: about 2 to 2.5 times before compression (arithmetic below), narrowing after gzip because JSON field names compress extremely well.
2. Encode cost: protobuf encoding of the same page is PREDICTED cheaper per operation than Jackson 3 encoding of the equivalent record (no field-name strings, no number-to-text conversion), but the direction is the only claim; the size of the gap is workload dependent and must be measured. Confidence LOW.
3. Latency per request on loopback: PREDICTED dominated by framework overhead (Tomcat plus Spring MVC dispatch versus grpc-netty plus HTTP/2 framing), not by serialization; the two protocols are PREDICTED within a small factor of each other, in either direction. No winner is claimed.
4. Connection behaviour: a long-lived gRPC channel is a single HTTP/2 connection; `grpcbench --mode new-channel` PREDICTED slower than `--mode reuse` for the same reason as `connbench h1-new` versus `h1-keepalive` (a channel build, TCP connect and HTTP/2 preface per call).

Size arithmetic (ILLUSTRATIVE, from the field texts, NOT a measurement): one JSON event such as `{"seq":2,"status":"IN_TRANSIT","location":"Birch Depot","note":"Scanned at hub","occurredAt":"2026-01-01T00:30:00Z"}` is 116 bytes (ASCII count). The protobuf `TrackingEvent` with the same values is 2 (seq tag and varint) + 2 (status tag and enum varint) + 13 (location: tag, length, 11 bytes) + 16 (note: tag, length, 14 bytes) + 22 (occurred_at: tag, length, 20 bytes) = 55 bytes, plus 2 bytes of tag and length when it is an element of the repeated `items` field = 57. 116 / 57 = 2.04 per event. A 20-event page adds the envelope: about 2,320 bytes of events plus roughly 100 bytes of `parcelId`, `nextCursor`, `limit` and punctuation in JSON; about 1,140 bytes of events plus roughly 35 bytes in protobuf. ESTIMATE: 2,400 versus 1,175 bytes, ratio about 2.0. The actual `serbench` page uses six rotating hub names, so its sizes differ slightly. Replace this with the measured `json_bytes` and `protobuf_bytes`.

### 2.2 Alternatives

| Alternative | What it is in this project | Contract | Fit for ParcelPath |
|---|---|---|---|
| REST over HTTP with JSON (primary) | `/api/v1/**` on 20401 (also 20403 and 20404), Spring MVC or WebFlux controllers, Jackson 3 | `contracts/openapi-v1.yaml` (OpenAPI 3.0.3) plus consumer contracts `consumer-v1-*.json` | Public, partner and browser reads; cacheable resources; `curl`-debuggable; error body `{"status","error","message"}` with 21 stable codes |
| gRPC over HTTP/2 with Protobuf (second protocol) | `parcelpath.v1.ParcelTracking` on 20402 (`GetTracking`, `ListHistory`, `GetEta`), grpc-java | `backend/grpc-contract/src/main/proto/parcelpath/v1/parcel_tracking.proto` (v1.1) | Internal and partner service-to-service reads where a typed contract and native deadlines and cancellation matter |
| GraphQL (NOT IMPLEMENTED) | one endpoint, a client-chosen field set, a schema | SDL schema | A mobile or web client that wants one round trip across parcel, history and ETA; no such client exists in the story |
| Messaging (NOT IMPLEMENTED) | courier events published to a broker instead of `POST /api/v1/parcels/{id}/events`; tracking updates pushed to partners | event schema (Avro, Protobuf or JSON Schema) plus a registry | The courier event ingest is the natural candidate (asynchronous, high fan-in, already idempotent by `eventId`); the ETA call is request/reply and a poor fit |

### 2.3 Setup (exact commands and scenario IDs)

Scripted: `bash scripts/run-scenario.sh S04-01` (parity over 100 parcels plus fixture counts 30/40/30) and `bash scripts/run-scenario.sh S04-09` (parity plus `serbench` sizes; latency and throughput REPORT ONLY).

Manual arms (default runtime with lab endpoints; run each arm three times in the order REST gRPC gRPC REST REST gRPC):

```bash
# working directory: week-04
bash scripts/start.sh --lab
lab parity --rest "$B" --grpc 127.0.0.1:20402 --parcels 100 | tee .run/results/cmp01-parity.txt
lab serbench --events 1   --iterations 20000 | tee .run/results/cmp01-ser-1.txt
lab serbench --events 20  --iterations 20000 | tee .run/results/cmp01-ser-20.txt
lab serbench --events 100 --iterations 20000 | tee .run/results/cmp01-ser-100.txt
statsreset
lab connbench --mode h1-keepalive --base "$B" --requests 500 | tee .run/results/cmp01-rest-keepalive.txt
lab grpcbench --target 127.0.0.1:20402 --mode reuse --requests 500 | tee .run/results/cmp01-grpc-reuse.txt
lab grpcbench --target 127.0.0.1:20402 --mode new-channel --requests 200 | tee .run/results/cmp01-grpc-newchannel.txt
stats
bash scripts/grpc.sh --method GetTracking --parcel PP-000050
curl -sS "$B/api/v1/parcels/PP-000050/tracking"
```

The last two lines print the same parcel through both protocols for a visual check (the gRPC tool prints `grpc_status`, `error_code` and a one-line `body` equal in shape to the REST body, then `result=done`).

### 2.4 Variants

| Variant | Commands | Label | Purpose |
|---|---|---|---|
| V1 payload size by page size | `serbench --events 1`, `--events 20`, `--events 100` (100 is the maximum REST page) | RUNNABLE | Shows where the ratio comes from: fixed envelope for one event, per-event cost for a full page |
| V2 gzip | the same `serbench` keys `json_gzip_bytes` and `protobuf_gzip_bytes` | RUNNABLE | PREDICTED: the gap narrows because repeated field names compress well |
| V3 small message | `bash scripts/grpc.sh --method GetEta --parcel PP-000050` against courier delay 0, versus `curl` of the ETA | RUNNABLE | The ETA reply is tens of bytes in both forms: PREDICTED that the absolute saving is negligible next to the 15 to 30 byte headers of any HTTP exchange |
| V4 REST on HTTP/2 | `connbench --mode h2c` against the same parcel | RUNNABLE | Separates "HTTP/2 framing" from "protobuf payload": the closest REST arm to gRPC's transport |
| V5 error path | S04-02 (twelve bad REST inputs, the same bad ids on gRPC) | RUNNABLE | REST statuses 400/404 versus gRPC `INVALID_ARGUMENT`/`NOT_FOUND` with the `error-code` trailer |
| V6 GraphQL and messaging | no command | NOT IMPLEMENTED | Reasoning only, section 2.6 |

### 2.5 Equivalent requirement and workload

Both arms serve the same 100 parcels and the same history paging (limit 20 gives 20, 20, 5 events for PP-000050). `parity` is the equivalence proof. `serbench` builds the same logical page twice (`HistoryPage` with six rotating hub names and `Cursor.encodeSeq(events)` as `nextCursor`, and the equivalent `HistoryReply`). `connbench` and `grpcbench` both call `GetTracking`-equivalent reads (`GET /api/v1/parcels/<id>/tracking`; `GetTracking`), sequentially, `grpcbench` cycling PP-000001..PP-000100 with a 5 s deadline per call.

### 2.6 Semantic differences (read from the code, the proto and the OpenAPI document)

| Aspect | REST/JSON | gRPC/Protobuf | Consequence |
|---|---|---|---|
| Contract artefact | OpenAPI document plus consumer contract files (tolerant reader) | One proto file; generated stubs on both sides | gRPC makes a client without the proto file impossible; REST lets a partner start with `curl` |
| Absent value | JSON `null` is kept (`estimatedDelivery: null` for DELIVERED) | proto3 has no null for strings: empty string | The same-result rule documents the mapping; a client that needs "absent versus empty" must use a wrapper type or `optional` in a new field |
| Default for numbers | missing query parameter means default 20; `limit=` (empty) also means 20 (not an error) | `limit` 0 means the default 20 (proto3 cannot tell unset from 0) | Equal behaviour, different mechanism; a gRPC client sending 0 intending zero gets 20 |
| Errors | HTTP status plus `{"status","error","message"}` (21 codes) | gRPC status plus trailer `error-code` carrying the same REST code string | `invalid_cursor` versus `invalid_limit` are distinguishable on both, through the body or the trailer |
| Error texts | differ between MVC and reactive for the same status and code (17 section 8 item 18) | single implementation (mvc only) | Clients rely on status and code only |
| Deadlines | request header `X-Deadline-Ms` 1..5000 (default 1000), invalid gives 400 `invalid_deadline` | native `grpc-timeout`, exposed as `Context.current().getDeadline()`; budget `max(1, min(5000, timeRemaining))`, default 1000 when absent | gRPC propagates the caller's deadline by protocol; REST needs an agreed header |
| Cancellation | MVC: a client disconnect is NOT propagated (17 section 8 item 7); WebFlux: it is | a listener on the call context cancels the courier future; counted as `courier.cancelled` after an explicit client cancel | CMP-09 |
| Message size | body limit 16384 bytes (411 without Content-Length, 413 above) | inbound message 65536 bytes (`RESOURCE_EXHAUSTED` above, by grpc-java) | Different failure shapes for oversize input |
| Unknown input fields | strict reader: unknown JSON properties in a request body are rejected (`invalid_request`; 17 section 8 item 12) | unknown fields are ignored and preserved (proved by `ProtoCompatibilityTest`) | Request-side evolution is easier on gRPC; response-side evolution is equal on both (tolerant readers) |
| Evolution handle | property names; additive only | field numbers; `reserved` for removed numbers | Heading "Protobuf field rules" in [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) |
| Caching | `Cache-Control: no-store` on tracking, history, list and ETA responses | no HTTP cache semantics | REST resources could be cached by a proxy if the freshness rule allowed it; gRPC responses are not |
| Browser clients | native `fetch` | needs a gRPC-web proxy (not provided) | REST for browsers; gRPC for servers |
| Debugging | `curl`, browser, any proxy | `grpc.sh` / `grpc-call`, optional `grpcurl` with `-proto` and `-plaintext` (UNVERIFIED, check C-18); no reflection | Tooling cost is real and belongs in the comparison |
| Transport security | HTTP, plus TLS on 20403 (`--tls`) | plaintext only; gRPC over TLS and mutual TLS are NOT demonstrated (17 section 8 item 5) | Not comparable on security in this lab |
| Streaming | not offered | not used (three unary methods) | The main gRPC advantage over REST (server and bidirectional streaming) is not exercised; say so when defending the choice |

GraphQL by reasoning (NOT IMPLEMENTED): it would let one client ask for `lastEvent` and `courierId` in one query and nothing else, which removes over-fetch for a mobile screen; it costs a single POST endpoint (HTTP caching and URL-level observability lose), query cost and depth limits (an abuse surface that REST resource paths do not have), N+1 resolver risk against a real store, and no native deadline or cancellation. The ParcelPath story has two fixed read shapes and a flat resource model, so the flexibility is unused. Messaging by reasoning (NOT IMPLEMENTED): the courier `POST /events` is already idempotent by `eventId`, which is the property a broker consumer needs; a queue would decouple courier devices from the tracking service availability and absorb bursts, at the price of a broker to operate, eventual consistency of tracking after the event, and a loss of the synchronous 409 `invalid_transition` answer that the courier app uses today. The ETA is request/reply with a deadline, which is exactly what messaging does badly. Foundation decision D-06 (Kafka, RabbitMQ or none) is compared in Week 11.

### 2.7 Expected observations (PREDICTED)

| Observation | Prediction | Confidence | What would prove it wrong |
|---|---|---|---|
| `parity_ok` | `true`, 0 mismatches over 100 parcels | HIGH | Any `mismatch=` line: a mapper or core divergence (read the line: it names the parcel and field) |
| `protobuf_bytes < json_bytes` | holds for 1, 20 and 100 events (asserted by S04-09 for the default 20) | HIGH | Equal or larger protobuf: the equivalent message was built wrongly (check `buildReply`) |
| Ratio of sizes for 20 events | about 2 to 2.5 times before gzip | MEDIUM (arithmetic from the field texts) | A ratio near 1: the page is dominated by long string values (location and note), where Protobuf has no advantage |
| `*_gzip_bytes` | both smaller than their plain forms; the ratio narrows to well below the plain ratio | MEDIUM | A gzip gap larger than the plain gap: unlikely; check that the same page was compressed |
| `protobuf_ns_per_op < json_ns_per_op` | likely, indicative only | LOW | The reverse, or a gap inside the spread of the three runs: record it and report that the loop is not JMH |
| `grpcbench reuse` versus `new-channel` | `reuse` faster per call, clearly | MEDIUM | Equal: the channel build is cheap on loopback and the JIT hides it; repeat with more requests |
| `grpcbench reuse` versus `connbench h1-keepalive` | within the same order of magnitude, direction not claimed | LOW | One of them an order of magnitude slower: look for a client-side cause (blocking stub with a 5 s deadline versus the JDK client) before blaming the protocol |
| `courier.calls` after these arms | 0 (tracking and history never call the courier) | HIGH | Non-zero: an ETA call slipped into the arm |

### 2.8 How to read the result

Read the equivalence first (`parity_ok=true`), then the sizes (exact), then the times. Report ratios (for example "protobuf was N times smaller for a 20-event page"), never absolute microseconds as a capacity statement. Put the three runs side by side with the spread. If the gap between `json_ns_per_op` and `protobuf_ns_per_op` is smaller than the spread, write "no measurable difference at this iteration count". Do not read `serbench` as a latency prediction for a request: it excludes decode, framing, the socket and the handler.

### 2.9 Decision rule (to apply AFTER the measurement; no result exists yet)

Keep REST/JSON as the primary contract for partner and browser use unless a partner requirement for streaming or a strict typed contract outweighs the tooling cost. Keep gRPC as an additional protocol for internal callers when (a) the measured size or CPU saving on the real payload is material to the real call volume, or (b) native deadlines and cancellation remove work the REST path would otherwise waste (CMP-09). Do NOT switch a public API to gRPC for the payload size alone: on a 2.0 ratio of a 2 KB page the saving per call is about 1.2 KB, which matters only at call volumes where bandwidth, not latency, is the cost (see [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), heading "Bandwidth and payload size"). Reversal condition: a measurement on production-shaped payloads and a real network showing a difference that changes cost or an SLO.

### 2.10 Counterexamples and threats to validity

- Tiny messages: for `GetEta` (a reply of tens of bytes) the saving is negligible and the fixed HTTP overhead dominates.
- JSON with compression on HTTP/1.1 closes much of the size gap; a CDN-cached REST response costs the origin nothing, while gRPC cannot be cached by a generic CDN.
- Microbenchmark limits (17 section 8 item 9): no JMH, a shared JVM, dead-code elimination is guarded only by a checksum, GC pauses land in whichever loop is running.
- `serbench` encodes only; a decode-heavy consumer (a partner parsing a 100-event page) could see a different ratio.
- Loopback hides the network: on a real network the byte count matters through bandwidth and TCP windows; on loopback it matters through memory copies only.
- The reactive runtime has no gRPC arm; the two protocols are compared on `mvc-platform` (and `mvc-virtual`) only.
- The gRPC arm runs plaintext and the REST arm runs cleartext HTTP; neither pays TLS (see CMP-02 and CMP-07).

### 2.11 Results (blank)

| Run | Arm | Command | json_bytes | protobuf_bytes | json_gzip_bytes | protobuf_gzip_bytes | json_ns_per_op | protobuf_ns_per_op | p50_ms | p95_ms | throughput_per_s | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | serbench 20 events |  |  |  |  |  |  |  | n/a | n/a | n/a | NOT EXECUTED |
| 2 | serbench 100 events |  |  |  |  |  |  |  | n/a | n/a | n/a | NOT EXECUTED |
| 3 | connbench h1-keepalive |  | n/a | n/a | n/a | n/a | n/a | n/a |  |  |  | NOT EXECUTED |
| 4 | grpcbench reuse |  | n/a | n/a | n/a | n/a | n/a | n/a |  |  |  | NOT EXECUTED |
| 5 | grpcbench new-channel |  | n/a | n/a | n/a | n/a | n/a | n/a |  |  |  | NOT EXECUTED |

---

## 3. CMP-02: HTTP/1.1 versus HTTP/2 versus HTTP/3, connection reuse and TLS cost

Decision record: [adr/ADR-010-http2-and-connection-reuse-policy.md](adr/ADR-010-http2-and-connection-reuse-policy.md); TLS arms also [adr/ADR-011-local-tls-with-self-signed-keystore.md](adr/ADR-011-local-tls-with-self-signed-keystore.md). Scenarios S04-07 and S04-08.

### 3.1 Hypothesis

H-02: connection reuse removes most of the per-request connection cost, and TLS makes that cost larger; HTTP/2 over one connection reuses like keep-alive and adds multiplexing, which the sequential lab tool cannot show. PREDICTED, from the structure of the three protocols and the code:

1. `h1-new` (a fresh TCP connection per request through a raw socket with `Connection: close`) opens about one connection per request, so `connections.distinctRemotePorts` is about the request count (S04-07 asserts at least 10 times the keep-alive value; the exact count can be lower because the OS may reuse a source port after the close, 17 section 8 item 8).
2. `h1-keepalive` (one shared JDK `HttpClient`) uses one connection, or two: `connbench` sends 10 warm-up requests plus `--requests` measured ones on the same client, and the server closes a connection after `max-keep-alive-requests=100`, so 110 requests cross that limit (PREDICTED ports 1 or 2).
3. `h2c` (the JDK client asking for HTTP/2 over cleartext through the upgrade) uses one connection, PREDICTED ports 1 or 2; `http_version_seen=HTTP/2` if the upgrade works, `HTTP/1.1` if the client fell back (check C-04; 17 section 8 item 14).
4. On loopback the per-request time difference between `h1-new` and `h1-keepalive` is PREDICTED small and noisy: a loopback TCP connect costs microseconds, not a network round trip. The structural cost (a socket, an accept, a thread or a slot per request) is what the port count shows. No timing claim is asserted.
5. TLS adds the handshake to every new connection: `tls-h1-new` PREDICTED clearly slower per request than cleartext `h1-new` (CPU for the asymmetric operations, RSA 2048 signature on the server in this lab certificate; TLS 1.3 needs one extra round trip that loopback hides), while `tls-h1` and `tls-h2` (shared client, reused connection) are PREDICTED close to cleartext keep-alive. The client-side SSL session cache of the `SSLContext` may resume sessions on `tls-h1-new`, so the full handshake may not be paid on every request (UNVERIFIED; this is a threat, not a certainty).
6. HTTP/2 multiplexing benefits (many concurrent requests on one connection, no per-connection head-of-line blocking at the HTTP layer) are NOT measurable with the shipped tools; HTTP/3 is not offered by this project at all.

### 3.2 Alternatives

| Alternative | In this project | Connection model | Notes |
|---|---|---|---|
| HTTP/1.1, new connection per request (`h1-new`, `tls-h1-new`) | raw socket client in `connbench`, header `Connection: close` | one TCP (and TLS) connection per request | The flawed baseline: what a naive partner script that builds a new client per call does |
| HTTP/1.1 keep-alive (`h1-keepalive`, `tls-h1`) | shared JDK `HttpClient` | one connection reused serially; server limits 100 requests and 5 s idle | The pooled-client default; one request in flight per connection, so concurrency needs several connections |
| HTTP/2 cleartext (`h2c`) | JDK client with `Version.HTTP_2` over `http://`, Tomcat `server.http2.enabled=true` | one connection, many streams; started by an upgrade from HTTP/1.1 | h2c depends on the client sending an upgrade or prior knowledge (17 section 8 item 14); browsers do not speak h2c |
| HTTP/2 over TLS (`tls-h2`) | the `--tls` connector offers ALPN `h2` then `http/1.1`; the JDK client asks for HTTP/2 | one TLS connection, many streams, negotiated by ALPN | The deployed form of HTTP/2 for browsers and gRPC |
| gRPC (HTTP/2) | grpc-netty-shaded on 20402, plaintext | one channel = one HTTP/2 connection (reused) | `grpcbench --mode reuse` versus `new-channel` |
| HTTP/3 (QUIC over UDP) | NOT IMPLEMENTED | one QUIC connection, streams without TCP head-of-line blocking, faster resumption | JDK 21's `HttpClient` has no HTTP/3 client (UNVERIFIED for later JDKs) and the Tomcat 11 connector used here offers HTTP/1.1 and HTTP/2 only (UNVERIFIED); compared by reasoning |

### 3.3 Setup (exact commands and scenario IDs)

Scripted: `bash scripts/run-scenario.sh S04-07` (cleartext modes, 100 requests each, asserts 300 answers 200 and the port-count ratio) and `bash scripts/run-scenario.sh S04-08` (creates the keystore if missing, restarts with `--tls`, three TLS benchmarks of 100 requests, restores the default runtime).

Manual arms:

```bash
# working directory: week-04   (cleartext arms)
bash scripts/start.sh --lab
for m in h1-new h1-keepalive h2c; do
  statsreset
  lab connbench --mode "$m" --base "$B" --requests 200 | tee ".run/results/cmp02-$m.txt"
  stats | grep -E '^(connections.distinctRemotePorts|requests.total)='
done

# TLS arms (first time only: create the local keystore, certificate valid 30 days; verify on the Mac)
bash scripts/tls-setup.sh
bash scripts/start.sh --lab --tls
T=https://localhost:20403
PEM=.run/tls/parcelpath-localhost.pem
for m in tls-h1-new tls-h1 tls-h2; do
  lab connbench --mode "$m" --base "$T" --cacert "$PEM" --requests 200 | tee ".run/results/cmp02-$m.txt"
done
curl -sS --cacert "$PEM" --http2 -o /dev/null -w '%{http_version}\n' "$T/api/v1/parcels/PP-000001/tracking"
curl -sS --cacert "$PEM" --http1.1 -o /dev/null -w '%{http_version}\n' "$T/api/v1/parcels/PP-000001/tracking"
```

The `--cacert` PEM is the only trust anchor: never use `curl -k` or `--insecure` (the point of the lab is that verification stays on). `curl` prints `2` for the HTTP/2 line when ALPN selected `h2` (PREDICTED; builds differ, S04-08 therefore asserts one of 2 or 1.1) and `1.1` for the second. Verify on the Mac (checks C-05, C-07).

### 3.4 Variants

| Variant | Commands | Label | Purpose |
|---|---|---|---|
| V1 request count | `--requests 100`, `--requests 1000` | RUNNABLE | Amortisation: with 1000 requests the handshake share of `elapsed_ms` is the same per request, but the 100-request keep-alive limit is crossed ten times |
| V2 keep-alive limit | the limit is 100 requests per connection (`application.properties`); read `distinctRemotePorts` after `h1-keepalive --requests 1000` | RUNNABLE | PREDICTED about 10 or 11 connections: the server closes after 100 requests per connection (Boot 4 property name UNVERIFIED, check C-14) |
| V3 idle timeout | pause 6 s between two `curl` calls on a kept connection (server idle limit 5 s) | RUNNABLE by hand | Shows a connection reaped by the server and why client pools must retire idle connections before the server or a load balancer does |
| V4 ALPN fallback | `curl --http1.1` against 20403 | RUNNABLE | The same answer over HTTP/1.1 on the TLS connector |
| V5 TLS 1.1 refused | `openssl s_client -connect localhost:20403 -tls1_1` only if the local openssl supports the flag | CONDITIONAL (S04-08) | The connector enables TLS 1.3 and 1.2 only |
| V6 plain HTTP to the TLS port | `curl http://127.0.0.1:20403/api/v1/parcels/PP-000001/tracking` | RUNNABLE | PREDICTED: no valid answer (connection closed, or an error from the TLS-aware connector) |
| V7 concurrent HTTP/2 streams versus several HTTP/1.1 connections | none | NOT RUNNABLE | No shipped tool opens concurrent streams; a future exercise could extend `slowload` with a shared HTTP/2 client |
| V8 HTTP/3 | none | NOT IMPLEMENTED | Reasoning only |

### 3.5 Equivalent requirement and workload

All arms send `GET /api/v1/parcels/PP-000001/tracking` (default `--parcel`), 10 warm-up requests, then `--requests` measured requests, sequentially, from one JVM. All must answer 200 (`ok == requests`, `errors == 0`; S04-07 and S04-08 assert this). The TLS arms hit the same routes on 20403 served by an additional Tomcat connector, so the handler code is identical (the `HttpContractSuite` runs on both; `TlsTest` proves identical content).

### 3.6 Semantic differences

| Aspect | HTTP/1.1 | HTTP/2 | HTTP/3 (reasoning) |
|---|---|---|---|
| Concurrency on one connection | one request at a time per connection; parallelism needs several connections | multiplexed streams on one connection; a stream limit applies (Tomcat's `maxConcurrentStreams` left at its default, 17 section 8 item 14) | multiplexed streams over QUIC |
| Header cost | headers repeated as text on every request | HPACK compression | QPACK compression |
| Head-of-line blocking | at the HTTP layer per connection | removed at the HTTP layer, but a lost TCP segment stalls every stream on the connection | removed per stream (loss on one stream does not stall the others) |
| Connection set-up | TCP handshake, plus TLS handshake (TLS 1.3 one round trip, TLS 1.2 two) | the same, plus the HTTP/2 connection preface; ALPN picks the protocol inside the TLS handshake; cleartext uses the h2c upgrade | combined transport and TLS 1.3 handshake in one round trip; 0-RTT resumption possible |
| Server-side cost of idle clients | one socket (and a worker thread while a request runs) per connection | far fewer sockets for the same client count | UDP sockets and QUIC state |
| Load balancers and proxies | universally supported | supported by most; gRPC needs HTTP/2 end to end | support varies; UNVERIFIED per product |
| Debugging | `curl`, any proxy, plain text on the wire without TLS | binary framing; needs tooling | binary and encrypted |
| Idle and request limits here | 5 s keep-alive timeout, 100 requests per connection | Tomcat HTTP/2 defaults (UNVERIFIED) | not offered |
| Body on the upgrade request | n/a | Tomcat's h2c upgrade is documented for requests without a body (UNVERIFIED): a POST with a body would stay on HTTP/1.1 | n/a |

Cost of a new TLS connection (ILLUSTRATIVE accounting, not numbers): a TCP handshake (one round trip), a TLS handshake (key exchange, certificate verification on the client, a signature on the server; with RSA 2048 the private-key operation dominates server CPU), then the request. On loopback the round trips cost almost nothing; on a 20 ms RTT path (ASSUMPTION) a new TLS 1.3 connection costs about 2 round trips = 40 ms before the first request byte, a TLS 1.2 connection about 3 = 60 ms, against 0 ms of connection set-up for a request on a reused connection. That arithmetic, not the loopback timing, is the reason pools exist.

### 3.7 Expected observations (PREDICTED)

| Observation | Prediction | Confidence | What would prove it wrong |
|---|---|---|---|
| `ok` and `errors` in every mode | `ok == requests`, `errors == 0` | HIGH | Errors in `h1-new` point at the accept queue or ephemeral ports (TIME_WAIT); in `h2c` at a failed upgrade |
| `distinctRemotePorts` for `h1-new` | close to the request count plus the 10 warm-up requests (also counted, because the reset happens before the tool starts), possibly lower when the OS reuses a source port | MEDIUM | A value near 1: the raw-socket client reused a connection (it cannot: `Connection: close`) or the proxy counter is wrong (17 section 8 item 8) |
| `distinctRemotePorts` for `h1-keepalive` | 1 or 2 | MEDIUM | About the request count: the client rebuilt connections (it builds one client in `create`) or the server closes after every request |
| `distinctRemotePorts` for `h2c` | 1 or 2 | MEDIUM | About the request count with `http_version_seen=HTTP/1.1`: the upgrade failed and the client fell back per request (check C-04) |
| `http_version_seen` | `HTTP/2` for `h2c`, `tls-h2`; `HTTP/1.1` otherwise | MEDIUM | `HTTP/1.1` for `tls-h2`: ALPN `h2` is not offered (check C-05) |
| per-request time `h1-new` versus `h1-keepalive` on loopback | `h1-new` slower, by a small and noisy amount | LOW | Equal or reversed inside the spread: loopback connect cost is below the noise; nothing is asserted |
| per-request time `tls-h1-new` versus `h1-new` | `tls-h1-new` clearly slower | MEDIUM | Equal: session resumption (UNVERIFIED) hides the handshake, or the loopback numbers are dominated by the JVM |
| `tls-h1`, `tls-h2` versus `h1-keepalive`, `h2c` | close to each other (encrypt and decrypt per record only) | MEDIUM | A large gap: investigate a handshake per request (a client that does not reuse its connection) |
| `curl --http2 -w '%{http_version}'` on 20403 | `2` | MEDIUM | `1.1`: this curl build lacks HTTP/2, or ALPN is not offered |
| plain HTTP to 20403 | no valid answer | MEDIUM | A 200: the TLS connector is not TLS-enabled (it must never be) |

### 3.8 How to read the result

Read the connection counts first: they are deterministic enough to separate "reuses" from "does not reuse". Then compare per-request p50 within a protocol family (`h1-new` against `h1-keepalive`; `tls-h1-new` against `tls-h1`) rather than across families, so that the only variable is reuse. Use the ratio `tls-h1-new / h1-new` as the "TLS handshake factor on this machine", and say that a production factor depends on RTT, certificate type (RSA or ECDSA), session resumption and CPU. Report `http_version_seen` next to every HTTP/2 number: a fallback silently turns an HTTP/2 benchmark into an HTTP/1.1 one.

### 3.9 Decision rule (to apply AFTER the measurement)

Clients of ParcelPath keep one shared client per target (a connection pool) and never build a client per call. Prefer HTTP/2 between a gateway and the service when the proxy supports it end to end and a multiplexing benefit is measured under concurrency; keep HTTP/1.1 keep-alive otherwise. Terminate TLS with ALPN `h2` and `http/1.1` and TLS 1.3 and 1.2 only. HTTP/3 stays a "not now" until the server stack in use offers it and a real-network measurement justifies the operational cost (UDP through firewalls, load balancer support). Reversal condition: connection counts and handshake factor measured on the Mac that contradict the structural prediction (for example no difference at all on a real network path), or a client population that cannot speak HTTP/2.

### 3.10 Counterexamples and threats to validity

- Loopback hides round trips: the real cost of a new connection is mostly latency, which this lab cannot produce.
- Sequential tool: multiplexing and connection-level head-of-line effects are not exercised.
- `connbench` counts warm-up requests in `distinctRemotePorts` because the counters are reset before the tool starts.
- `distinctRemotePorts` is a proxy (17 section 8 item 8): source ports may be reused immediately after a close, so `h1-new` can show fewer ports than requests.
- The keep-alive limit (100 requests, 5 s) shapes the `h1-keepalive` count; changing `application.properties` changes the prediction (Boot 4 property names UNVERIFIED, check C-14).
- The self-signed certificate is RSA 2048 with 30 days validity (17 section 8 item 6); an ECDSA certificate would lower server handshake CPU. The JDK TLS session cache may resume sessions in `tls-h1-new`.
- `curl` and `openssl` on macOS are builds with different feature sets (LibreSSL versus OpenSSL; HTTP/2 support depends on the curl build): flag availability is checked by the scenario, and the TLS 1.1 assertion is conditional.
- The h2c upgrade path differs from prior-knowledge h2c; real deployments use ALPN over TLS.

### 3.11 Results (blank)

| Run | Mode | requests | ok | errors | http_version_seen | elapsed_ms | p50_ms | p95_ms | p99_ms | throughput_per_s | distinctRemotePorts | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | h1-new |  |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 2 | h1-keepalive |  |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 3 | h2c |  |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 4 | tls-h1-new |  |  |  |  |  |  |  |  |  | n/a | NOT EXECUTED |
| 5 | tls-h1 |  |  |  |  |  |  |  |  |  | n/a | NOT EXECUTED |
| 6 | tls-h2 |  |  |  |  |  |  |  |  |  | n/a | NOT EXECUTED |

---

## 4. CMP-03: Tomcat platform threads versus virtual threads versus WebFlux on Netty

Decision records: [adr/ADR-001-java-21-boot-4-mvc-default-with-webflux-variant.md](adr/ADR-001-java-21-boot-4-mvc-default-with-webflux-variant.md), [adr/ADR-015-webflux-variant-for-nonblocking-courier-dependency.md](adr/ADR-015-webflux-variant-for-nonblocking-courier-dependency.md). Foundation decision D-07. Scenario S04-10.

### 4.1 Hypothesis

H-03: when the dependency is slow and a request does nothing but wait, the capacity of a blocking platform-thread server is `threads / wait`, and virtual threads and a non-blocking stack lift that thread limit without adding any capacity behind the dependency. PREDICTED, by Little's Law (L = lambda x W):

1. `mvc-platform` with `--tomcat-threads 20` and a courier delay of 500 ms: at most 20 requests are in the handler at once (`requests.maxInFlight` about 20), so 60 simultaneous requests need about three waves of 500 ms: `elapsed_ms` about 1500 to 2000. The request bound is 20 / 0.5 s = 40 ETA requests per second.
2. `mvc-virtual`: each request runs on a virtual thread, so `maxInFlight` about 60 and `elapsed_ms` about 600 to 1000 (one wait plus overhead); `threads.virtualHandlerThreads >= 1` (asserted), distinct handler thread names can approach 60.
3. `reactive` (WebFlux plus `WebClient`, dedicated pool of 512 connections): `maxInFlight` about 60, `elapsed_ms` about 600 to 1000, and a handful of `reactor-http-*` event-loop threads (asserted at most `max(4, CPU cores)`).
4. Every request answers 200 in every runtime (asserted): the 2000 ms budget of `slowload --deadline-ms 2000` starts when a handler starts, so waiting for a Tomcat thread does not consume it (the client sees queue wait plus budget).
5. The courier simulator receives 60 calls in each run: none of the three models adds capacity to the slow dependency (the sentence S04-10 exists to prove). If the dependency had a hard capacity limit, the models would only differ in where the queue forms and how it fails.

The durations are REPORT ONLY and PREDICTED within check C-20; no ordering between `mvc-virtual` and `reactive` is claimed.

### 4.2 Alternatives

| Alternative | Thread model | Courier client | Where waiting happens | Notes |
|---|---|---|---|---|
| Spring MVC on platform threads (`mvc-platform`, default) | one Tomcat worker per in-flight request (pool `threads.max` 200) | JDK `HttpClient` `sendAsync` plus `future.get(timeout + 25 ms)` | the worker thread parks in `future.get` | Familiar blocking style; the pool is the capacity limit; the gRPC executor is separate and unbounded in this mode |
| Spring MVC on virtual threads (`mvc-virtual`) | one virtual thread per request (`spring.threads.virtual.enabled=true`); gRPC on a virtual-thread-per-task executor | same client | the virtual thread parks (cheap) | Same code and the same blocking style; needs Java 21 and review for pinning |
| Spring WebFlux on Reactor Netty (`reactive`, 20404) | a few event-loop threads | `WebClient` on Reactor Netty, `Mono.timeout` | a subscription, not a thread | The same REST contract; no gRPC, no TLS (17 section 8 item 4); end-to-end non-blocking required |

### 4.3 Setup (exact commands and scenario IDs)

Scripted and self-restarting: `bash scripts/run-scenario.sh S04-10` (three application starts, 60 requests at concurrency 60, courier delay 500 ms, deadline 2000 ms; restores the default runtime at the end).

Manual arms (repeat each arm three times in the order platform virtual reactive reactive virtual platform; restart between arms):

```bash
# working directory: week-04
bash scripts/start.sh --lab --tomcat-threads 20 --courier-delay-ms 500
statsreset
lab slowload --base "$B" --requests 60 --concurrency 60 --deadline-ms 2000 | tee .run/results/cmp03-platform.txt
stats | grep -E '^(requests.maxInFlight|threads.distinctHandlerThreads|threads.virtualHandlerThreads|courier.calls|courier.ok)='
courier stats

bash scripts/start.sh --lab --runtime mvc-virtual --tomcat-threads 20 --courier-delay-ms 500
B=http://127.0.0.1:20401; statsreset
lab slowload --base "$B" --requests 60 --concurrency 60 --deadline-ms 2000 | tee .run/results/cmp03-virtual.txt
stats | grep -E '^(requests.maxInFlight|threads.distinctHandlerThreads|threads.virtualHandlerThreads|courier.calls|courier.ok)='

bash scripts/start.sh --lab --runtime reactive --courier-delay-ms 500
B=http://127.0.0.1:20404; statsreset
lab slowload --base "$B" --requests 60 --concurrency 60 --deadline-ms 2000 | tee .run/results/cmp03-reactive.txt
stats | grep -E '^(requests.maxInFlight|threads.distinctHandlerThreads|threads.virtualHandlerThreads|courier.calls|courier.ok)='
B=http://127.0.0.1:20401
bash scripts/start.sh --lab        # restore the default runtime
```

`start.sh` itself re-creates `.run/port`; the reactive runtime listens on 20404, so the base URL differs for the reactive arm. `--tomcat-threads` is ignored with a note by the reactive runtime. In the reactive runtime `threads.virtualHandlerThreads` is `null` (empty in the flat output); the distinct thread names are `reactor-http-*`.

### 4.4 Variants

| Variant | Commands | Label | Purpose |
|---|---|---|---|
| V1 sweep the platform pool | `--tomcat-threads 10`, `20`, `50`, `200` at the same load | RUNNABLE | PREDICTED elapsed = `ceil(60 / threads) x 0.5 s` until the pool reaches 60: 3.0 s, 1.5 s, 1.0 s, 0.5 s (idealised; overhead adds) |
| V2 sweep the courier delay | `courier delay 200`, `500`, `1000`, `3000` with 200 threads | RUNNABLE | Little: threads busy = `requests per second x delay`; at 3 s only about 66 requests per second fit into 200 threads |
| V3 deadline too short | `--deadline-ms 300` with delay 500 | RUNNABLE | PREDICTED: every request is 504 in every runtime; the models differ in how long the thread or subscription was held (about 300 ms), not in the outcome |
| V4 gRPC under platform mode | `bash scripts/grpc.sh --method GetEta --parcel PP-000050` in parallel from several shells against `--tomcat-threads 20` | RUNNABLE | PREDICTED: the gRPC `GetEta` path is NOT limited by the 20 Tomcat threads, because grpc-java uses its own unbounded executor in `mvc-platform` |
| V5 tracking while ETA is slow | `curl` of `/tracking` during the load | RUNNABLE | PREDICTED: with 20 threads fully busy waiting for the courier, a tracking request queues behind them on `mvc-platform`, but not on `mvc-virtual` or `reactive` (this is the thread-exhaustion incident, [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md)) |
| V6 `maxInFlight` as a gauge | `stats` after the run | RUNNABLE | Shows the concurrency that actually reached the handlers |

### 4.5 Equivalent requirement and workload

Same endpoint (`GET /api/v1/parcels/PP-000050/eta`, courier CR-01, `etaMinutes` 35 for PP-000050), same `slowload` command, same courier delay, same machine. Every request must be 200 with `etaMinutes` 35 (`ok_200 == 60`, `errors == 0`). Same error mapping in the three runtimes (504 `deadline_exceeded`, 502 `courier_unavailable`).

### 4.6 Semantic differences (read from the code)

| Aspect | mvc-platform | mvc-virtual | reactive |
|---|---|---|---|
| What limits in-flight requests | Tomcat `threads.max` (200 default), then queueing on accepted connections (`max-connections` 2000) and the OS accept backlog (`accept-count` 100); queue behaviour UNVERIFIED for Tomcat 11 | memory, the courier, the OS file descriptor limit; no thread pool limit | the Reactor Netty pool towards the courier (512 connections, 1024 pending) and memory |
| Blocking code allowed | yes | yes (cheap blocking), review `synchronized` around blocking calls (pinning on Java 21) | no: a blocking call on an event-loop thread stalls every connection on that loop |
| The shared core | `TrackingService` uses a `ReentrantLock` per parcel (no pinning, short in-memory sections) | same | called directly on the event loop; acceptable only because it is CPU-only and in memory; a database behind it would need a non-blocking driver or an offload |
| gRPC | yes, 20402; executor = grpc default unbounded cached pool | yes; virtual-thread-per-task executor | none |
| TLS connector | yes (`--tls`) | yes | none |
| Client disconnect | not propagated (17 section 8 item 7) | not propagated | cancels the `WebClient` call (check C-12) |
| Error message texts | one set | same set | different texts for 401, 405, 413, 503, unknown property (17 section 8 item 18); status and code are identical |
| Unknown path under `/api/v1` with POST | 405 (resource handler allows GET and HEAD only; item 17) | same | 404 |
| Body decoding | strict UTF-8 | strict UTF-8 | Jackson also accepts UTF-16 and UTF-32 bodies (item 23) |
| Stats counters | `ServiceStats` (LongAdder, concurrent sets) | same | `ReactiveStats` (same keys; `threads.virtualHandlerThreads` is null) |

What virtual threads do and do not change (reasoning; ASSUMPTION about the JVM): a virtual thread that parks in `future.get` releases its carrier thread, so waiting costs a few kilobytes of heap instead of a platform thread stack (default stack reservation about 1 MiB per platform thread on typical 64-bit JVMs, ESTIMATE; committed memory is smaller). They do not make the courier faster, do not add connections to a bounded pool, do not help CPU-bound work, and move the queue from the thread pool to the dependency. `ThreadLocal`-heavy code and `synchronized` blocks around blocking calls (which pin the carrier on Java 21) need review; this project has no `synchronized` on the request path (the only uses are `start()` and `stop()` of the gRPC lifecycle).

### 4.7 Expected observations (PREDICTED)

| Observation | Prediction | Confidence | What would prove it wrong |
|---|---|---|---|
| `ok_200`, `errors` in each runtime | 60, 0 | HIGH for the arithmetic, MEDIUM for the machine | `deadline_504` > 0: the machine is too slow for the 2000 ms budget (three waves plus overhead fit; check C-20) |
| platform `maxInFlight` | about 20 | HIGH | Near 60: the Tomcat thread flag was not applied (read `/lab/config` field `tomcatMaxThreads`) |
| platform `elapsed_ms` | about 1500 to 2000 | MEDIUM | About 500: the thread flag was ignored; about 3000 or more: the generator or the JDK client is the bottleneck |
| virtual `virtualHandlerThreads` | at least 1, about one per request | MEDIUM | 0: the property did not switch the Tomcat executor (check C-08) |
| virtual `maxInFlight`, `elapsed_ms` | about 60, about 600 to 1000 | MEDIUM | `elapsed_ms` about 1500: requests are still limited to 20 at a time |
| reactive `distinctHandlerThreads` | at most `max(4, CPU cores)` (asserted); a handful in practice | MEDIUM | More threads than cores: something blocks an event-loop thread (a sleep or a blocking client in a handler) |
| reactive `maxInFlight`, `elapsed_ms` | about 60, about 600 to 1000 | MEDIUM | `elapsed_ms` about 1500: the Netty pool queued the calls (the 512-connection pool must not; 17 section 8 item 28) |
| `courier.calls` and simulator `requests` | 60 in each run | HIGH | Fewer than 60: calls were rejected before the courier |
| ordering `virtual` versus `reactive` | NOT claimed | n/a | n/a |

### 4.8 How to read the result

Read `ok_200` first (the requirement). Then read `maxInFlight` as the evidence of what actually ran concurrently, and the elapsed time as the consequence. Compare `elapsed_ms` to the idealised waves `ceil(60 / min(threads, 60)) x 0.5 s` and report the overhead per wave. State that the generator is a closed model whose 60 client threads, the three server runtimes and the simulator share the cores. Check `courier stats` field `maxInFlight`: it should be about 20 for platform and about 60 for the other two (the simulator sees the concurrency the runtime allows).

### 4.9 Decision rule (to apply AFTER the measurement)

Default to Spring MVC (the team's skills, the simplest code) with virtual threads where the service mostly waits on blocking I/O and the JDK 21 pinning review passes; keep platform threads where a small bounded pool is a deliberate admission limit; choose WebFlux only for a genuinely non-blocking path end to end, or streaming and back-pressure needs, and accept the skills and debugging cost. In every model, bound the concurrency towards the dependency (a bulkhead) and give every call a deadline (CMP-08). Reversal condition: a measurement on the Mac showing no wave effect at 20 threads (the flag does not bind) or an event-loop starvation in the reactive runtime.

### 4.10 Counterexamples and threats to validity

- CPU-bound handlers: with no waiting the three models are limited by cores alike; the lab only has a waiting handler.
- A dependency with real capacity limits would turn the faster model into an overload source: 60 concurrent calls to a courier that handles 20 would queue or fail there.
- The simulator has unlimited concurrency (virtual threads), so it cannot punish the unbounded models (17 section 8 item 15).
- Thread-count asserts depend on names: `distinctHandlerThreads` counts thread names; a reactor thread pool rename would change the reading (check C-13).
- Tomcat queueing details (accept queue, executor queue) are Tomcat 11 behaviour (UNVERIFIED); read them from `/lab/stats` and the log, not from this table.
- Thermal and load-generator effects: 60 platform threads in the generator plus three JVM restarts on a passively cooled laptop.
- The gRPC executor differs by mode (section 4.6); do not read `--tomcat-threads` as a limit of the whole process.

### 4.11 Results (blank)

| Run | Runtime | Tomcat threads | Courier delay | requests | concurrency | ok_200 | deadline_504 | errors | elapsed_ms | p50_ms | p95_ms | maxInFlight | distinctHandlerThreads | virtualHandlerThreads | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | mvc-platform | 20 | 500 | 60 | 60 |  |  |  |  |  |  |  |  | n/a | NOT EXECUTED |
| 2 | mvc-virtual | 20 | 500 | 60 | 60 |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 3 | reactive | n/a | 500 | 60 | 60 |  |  |  |  |  |  |  |  | n/a | NOT EXECUTED |

---

## 5. CMP-04: HTTP client for the courier call: JDK HttpClient, WebClient, RestClient, OkHttp

Decision record: [adr/ADR-009-jdk-httpclient-and-webclient-for-courier-calls.md](adr/ADR-009-jdk-httpclient-and-webclient-for-courier-calls.md). Scenarios S04-05, S04-06, S04-10, S04-12.

### 5.1 Hypothesis

H-04: the client library decides three things that matter for a slow dependency: whether a per-call deadline can be applied cheaply, whether a call can be cancelled and the connection released, and whether the client bounds its own connections. The two clients in the project are PREDICTED to satisfy the contract identically (same outcomes, same error mapping) and to differ only in thread usage and cancellation; the two clients that are not in the project are compared by reasoning.

### 5.2 Alternatives

| Alternative | In the project | Per-call timeout | Cancellation | Own connection pool | Notes |
|---|---|---|---|---|---|
| JDK `HttpClient` (java.net.http) | YES, `tracking-mvc` (`CourierClient`): one shared client, HTTP/1.1, connect timeout 200 ms | `HttpRequest.timeout(Duration)` per request: `max(1, remaining - 50)` ms | cancelling the `sendAsync` future closes the exchange (check C-09); the result future is wired by hand because a `thenApply` future does not propagate a cancel upstream | internal; HTTP/1.1 connections are created as needed and cached (default limits UNVERIFIED: verify the `jdk.httpclient.*` system properties) | No third-party dependency; `sendAsync` plus `future.get` keeps the caller blocking, `SAFETY_MS = 25` bounds the wait |
| Spring `WebClient` on Reactor Netty | YES, `tracking-reactive` (`CourierWebClient`) | `Mono.timeout(Duration)` on the response, plus a Netty connect-timeout option | dropping the subscription cancels the exchange (check C-12); `doOnCancel` counts it | explicit `ConnectionProvider`: 512 connections, 1024 pending acquires, 10 s acquire timeout, 10 s max idle | Non-blocking; the pool wait is inside the `timeout`, so it consumes the budget |
| Spring `RestClient` | NO | per factory (request-factory read and connect timeouts), not per request; a per-request budget needs a custom factory or a client per call (UNVERIFIED) | none built in (blocking call) | the pool of the underlying factory | Synchronous, simple, idiomatic for MVC; the deadline-budget requirement fits it poorly |
| OkHttp | NO | `Call.timeout()` per call (call timeout covers the whole exchange) and connect, read, write timeouts per client | `Call.cancel()` | `ConnectionPool` with defaults of a few idle connections and minutes of keep-alive (UNVERIFIED defaults) | A third-party dependency (Kotlin runtime); HTTP/2 supported; widely used; per-call timeouts are a good fit |
| Apache HttpClient 5 (not considered) | NO | per request config | abort | `PoolingHttpClientConnectionManager` with explicit per-route limits | Mentioned for completeness |

### 5.3 Setup (exact commands and scenario IDs)

Scripted (the project clients only): S04-05 (JDK client, bounded versus unbounded), S04-06 (cancellation reaches the courier), S04-10 (JDK client versus `WebClient` under 60 concurrent calls), S04-12 (outage and recovery).

Manual arms to compare the two project clients on the SAME requirement:

```bash
# working directory: week-04
bash scripts/start.sh --lab --courier-delay-ms 3000
statsreset; courier reset
curl -sS -H 'X-Deadline-Ms: 500' -w '\n%{http_code} %{time_total}\n' "$B/api/v1/parcels/PP-000050/eta"
curl -sS -H 'X-Deadline-Ms: 5000' -w '\n%{http_code} %{time_total}\n' "$B/api/v1/parcels/PP-000050/eta"
stats | grep -E '^courier\.'
bash scripts/courier.sh stop
curl -sS -w '\n%{http_code} %{time_total}\n' "$B/api/v1/parcels/PP-000050/eta"
bash scripts/courier.sh start --delay-ms 0
bash scripts/start.sh --lab --runtime reactive --courier-delay-ms 3000
B=http://127.0.0.1:20404; statsreset
curl -sS -H 'X-Deadline-Ms: 500' -w '\n%{http_code} %{time_total}\n' "$B/api/v1/parcels/PP-000050/eta"
stats | grep -E '^courier\.'
B=http://127.0.0.1:20401
bash scripts/start.sh --lab        # restore the default runtime
```

### 5.4 Variants

| Variant | Commands | Label | Purpose |
|---|---|---|---|
| V1 connect timeout | point `parcelpath.courier.base-url` at an unroutable address (requires editing configuration; not a script flag) | CONCEPTUAL | PREDICTED 504 in both clients (a connect timeout is classified as a timeout in both: `HttpTimeoutException` subtype in the MVC client, `ConnectTimeoutException` in the reactive one) |
| V2 connection refused | `bash scripts/courier.sh stop` then ETA | RUNNABLE (S04-12) | PREDICTED 502 `courier_unavailable` immediately in both |
| V3 bad answer | none shipped (the tests use a fake courier returning non-JSON, `EtaTimeoutTest`, reactive tests) | TEST ONLY | Both clients map a non-2xx or a wrong JSON shape to 502; the ids in the answer must match the request |
| V4 pool bound (reactive) | `slowload --requests 600 --concurrency 600` against delay 500 | RUNNABLE, heavy | PREDICTED about 600 concurrent calls fit the 512-connection pool only partly: the surplus waits in the 1024 pending queue and loses budget (504 with a short deadline) |
| V5 RestClient and OkHttp arms | none | NOT IMPLEMENTED | Reasoning only |

### 5.5 Equivalent requirement and workload

Both clients must: send `X-Request-Id` and `X-Deadline-Ms: <remaining>` to the courier (the simulator records the last value in `lastDeadlineHeaderMs`, never obeys it), apply a call timeout of `max(1, remaining - 50)` ms, map timeout to 504 and refusal, reset, non-2xx or bad shape to 502, require the courier's reply ids to equal the request ids, and return `EtaView(parcelId, courierId, etaMinutes, "courier")`. `HttpContractSuite` checks the same REST behaviour in both runtimes (through `ContractSuiteTest` in tracking-mvc and `ReactiveRestApiTest` in tracking-reactive).

### 5.6 Semantic differences (read from the code)

| Aspect | JDK `HttpClient` (`CourierClient`) | `WebClient` (`CourierWebClient`) |
|---|---|---|
| Waiting | the handler thread blocks in `future.get(courierTimeoutMs + 25 ms)`; a `TimeoutException` there cancels the future and counts a courier timeout | none: a Mono subscription |
| Who fires the timeout first | the client's own request timeout (normally), the 25 ms safety margin otherwise | `Mono.timeout` |
| Counters | `courier.calls` at the start; `ok`, `timeouts`, `unavailable` by whichever side completes the result first (no double count); `cancelled` by whoever cancels on purpose | `courierCall` at subscription; `doOnCancel` placed downstream of `timeout`, so the cancel that `timeout` sends upstream is not counted |
| Cancellation reach | gRPC path only (context listener cancels the future); the REST handler never cancels on disconnect | the REST subscription is cancelled by Reactor Netty on disconnect |
| Pool | HTTP/1.1 connections created as needed (no explicit bound) | 512 connections, 1024 pending, 10 s acquire, 10 s idle (shorter than the simulator's idle timeout of about 30 s, UNVERIFIED) |
| HTTP version | forced `HTTP_1_1` | Reactor Netty default (HTTP/1.1 to an `http://` URL) |
| Body | `BodyHandlers.ofString(UTF-8)`, own strict shape check | `bodyToMono(String)`, own parse; integral `etaMinutes` must be an int |
| Logging of failures | none beyond counters | one warning with the exception class name only |

### 5.7 Expected observations (PREDICTED)

| Observation | Prediction | Confidence | What would prove it wrong |
|---|---|---|---|
| ETA, deadline 500, delay 3000, MVC | 504 `deadline_exceeded` after about 500 ms (courier timeout 450 ms plus handler overhead; PREDICTED within budget + 150 ms, asserted at 1500 ms) | MEDIUM | About 3000 ms: the budget is not applied (read `/lab/config` field `unbounded`) |
| the same on reactive | 504 after about 500 ms | MEDIUM | 502: the courier is down or the base URL is wrong |
| deadline 5000, delay 3000 | 200 after about 3000 ms, `etaMinutes` 35, in both runtimes | HIGH | 504: the budget path fires early |
| `courier.timeouts` after the first request | at least 1 in both | HIGH | 0: the timeout was classified elsewhere (read `courier.unavailable`) |
| courier stopped | 502 `courier_unavailable` in a few milliseconds in both | HIGH | 504: the connect hung instead of being refused (a firewall drop or a wrong host; the 200 ms connect timeout then decides) |
| `X-Deadline-Ms` seen by the courier | about the remaining budget, never above the client's value | HIGH | A value above the budget: a propagation bug (`EtaTimeoutTest` checks it) |
| RestClient and OkHttp | not measured | n/a | n/a |

### 5.8 How to read the result

For each client compare the four outcomes (timeout, success, refused, bad shape) as a table of status and code; they must be equal. Then compare thread use (`threads.*`) and cancellation (`courier.cancelled`, simulator `aborted`) separately: these are where the clients legitimately differ. A difference in status or code is a defect (record it); a difference in thread names is the expected result.

### 5.9 Decision rule (to apply AFTER the measurement)

Choose the client by the runtime: in a blocking runtime use a client that accepts a per-request deadline and can be cancelled (JDK `HttpClient` or OkHttp); in a reactive runtime use the client of the stack (`WebClient`). Treat `RestClient` as acceptable where a fixed per-client timeout is enough and cancellation does not matter. In every case bound the client's own connections (a pool with a maximum and an acquire timeout) because an unbounded client turns a slow dependency into thread, connection and memory exhaustion. Reversal condition: an incident or measurement that shows the JDK client's unbounded HTTP/1.1 connection creation (verify its defaults on the Mac) multiplying connections to the courier faster than the courier can serve them.

### 5.10 Counterexamples and threats to validity

- The JDK `HttpClient` default executor and connection limits are JVM properties that this project does not set; the behaviour is UNVERIFIED on JDK 21 and must be read from the JDK documentation on the Mac.
- A fake or simulated courier cannot reproduce slow bodies, partial responses, TCP resets or TLS (17 section 8 item 15); a real dependency fails in more ways than the two this lab models.
- The reactive pool was originally Reactor Netty's small default (17 section 8 item 28, FIXED); a different machine with a different core count would have had a different default, which is why the pool is now explicit.
- Comparing client libraries by reasoning alone is weak: RestClient and OkHttp are NOT IMPLEMENTED and carry no result.

### 5.11 Results (blank)

| Run | Runtime | Deadline | Courier delay | HTTP status | error | time_total | courier.timeouts | courier.unavailable | courier.cancelled | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| 1 | mvc-platform | 500 ms | 3000 |  |  |  |  |  |  | NOT EXECUTED |
| 2 | mvc-platform | 5000 ms | 3000 |  |  |  |  |  |  | NOT EXECUTED |
| 3 | mvc-platform | 1000 ms | courier stopped |  |  |  |  |  |  | NOT EXECUTED |
| 4 | reactive | 500 ms | 3000 |  |  |  |  |  |  | NOT EXECUTED |
| 5 | reactive | 5000 ms | 3000 |  |  |  |  |  |  | NOT EXECUTED |

---

## 6. CMP-05: grpc-java standalone versus Spring gRPC

Decision record: [adr/ADR-005-grpc-java-and-protoc-maven-plugin-without-spring-grpc.md](adr/ADR-005-grpc-java-and-protoc-maven-plugin-without-spring-grpc.md). No scenario exercises the Spring gRPC arm (NOT IMPLEMENTED).

### 6.1 Hypothesis

H-05: for a lab whose purpose is to show deadlines, cancellation and error mapping, wiring grpc-java directly (a `NettyServerBuilder` started by a `SmartLifecycle`) keeps every moving part visible and avoids a dependency whose availability and compatibility with Spring Boot 4.0.0 could not be checked here; a Spring gRPC starter would shorten the code and add integration (security, health, reflection, TLS bundles) at the price of a younger dependency. No performance difference is predicted: both would sit on the same grpc-java Netty transport.

### 6.2 Alternatives

| Alternative | In the project | What it provides | Open questions (all UNVERIFIED here) |
|---|---|---|---|
| grpc-java standalone | YES: `GrpcServerLifecycle` builds a `NettyServerBuilder` on 127.0.0.1:20402 with `maxInboundMessageSize` 65536, the service bean registered with `addService`, executor chosen by runtime mode, graceful shutdown 2 s; grpc-netty-shaded carries its own Netty so it cannot clash with the Netty of WebFlux or others | full control and full responsibility | grpc-java 1.71.0 with protobuf-java 3.25.5 resolve together (check C-02); the shaded Netty does not interact with Tomcat |
| Spring gRPC starter | NO | auto-configured server, `@GrpcService`-style registration, interceptor integration, health and reflection, server and client properties | Which release matches Spring Boot 4.0.0; whether it can serve on a separate port next to Tomcat or only inside the servlet container; how it exposes the executor; its default message limits and TLS configuration |
| Armeria, Quarkus, Micronaut gRPC | NO | alternative stacks | Out of scope: they replace the Spring programming model |
| grpc-java plus Envoy as a front proxy (gRPC-web, transcoding) | NO | browsers and REST-to-gRPC transcoding | Operations cost of the proxy |

### 6.3 Setup

Nothing to run for the Spring arm. The standalone arm is exercised by `GrpcApiTest` (11 tests), `GrpcDeadlineAndCancelTest` (4) and S04-01, S04-02, S04-06, S04-09. Read [../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/config/GrpcServerLifecycle.java](../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/config/GrpcServerLifecycle.java) and [../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/grpc/ParcelTrackingGrpcService.java](../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/grpc/ParcelTrackingGrpcService.java) for the wiring.

### 6.4 Variants

| Variant | Description | Label |
|---|---|---|
| V1 disable gRPC | `bash scripts/start.sh --grpc-off` (the lifecycle logs "gRPC server disabled"; `.run/grpc` is `false`; `health.sh` prints `grpc=off`) | RUNNABLE |
| V2 virtual-thread executor | `--runtime mvc-virtual` makes `GrpcServerLifecycle` own an `Executors.newVirtualThreadPerTaskExecutor()` | RUNNABLE |
| V3 Spring gRPC | none | NOT IMPLEMENTED |

### 6.5 Equivalent requirement and workload

Any server must expose `parcelpath.v1.ParcelTracking` with the three methods, honour the client deadline and cancellation in `GetEta`, map errors as `INVALID_ARGUMENT`, `NOT_FOUND`, `FAILED_PRECONDITION`, `DEADLINE_EXCEEDED`, `UNAVAILABLE`, `INTERNAL` with the `error-code` trailer, bind only to loopback, and enforce the 65536-byte inbound limit (`RESOURCE_EXHAUSTED`).

### 6.6 Semantic differences

| Aspect | Standalone (this project) | Spring gRPC (reasoning only) |
|---|---|---|
| Lifecycle | `SmartLifecycle` with phase just below the web server: starts before Tomcat accepts, stops after Tomcat has stopped; graceful 2 s, then forced | provided by the starter |
| Threading | explicit: virtual-thread executor in `mvc-virtual`, grpc default executor in `mvc-platform` | configuration properties (UNVERIFIED) |
| Security | none (plaintext, loopback); no authentication interceptor | integration with Spring Security is the headline feature (UNVERIFIED) |
| Observability | counters in `ServiceStats` (`grpc.calls`, `grpc.byCode.*`) | metrics integration (UNVERIFIED) |
| Bean count and code | one lifecycle class, one service class, one mapper, one error mapper | less glue code |
| Upgrade path | pinned grpc-java and protobuf in the parent pom | follows the starter's BOM |

### 6.7 Expected observations (PREDICTED)

Not applicable to a measurement. PREDICTED for the standalone arm: `bash scripts/start.sh` ends with `grpc=127.0.0.1:20402`; `bash scripts/health.sh` prints `grpc=UP` (a TCP connect, not a call: 17 section 8 item 19); `bash scripts/grpc.sh --method GetTracking --parcel PP-000050` prints `grpc_status=OK`.

### 6.8 How to read the result

If the application does not start, read `.run/logs/tracking.log` for "gRPC server could not bind 127.0.0.1:20402" (a port conflict) before suspecting the library.

### 6.9 Decision rule

Keep the standalone server while the lab needs transparency and version certainty. Re-evaluate when (a) a Spring gRPC release is verified against the pinned Boot version, (b) the service needs authentication, reflection or health on gRPC, and (c) the team prefers framework conventions to explicit wiring. Reversal cost: replace one lifecycle class and annotate the service; the proto file and the clients do not change.

### 6.10 Counterexamples and threats to validity

An explicit server hides nothing but also protects nothing: a production service needs interceptors for authentication, rate limits and logging that the lab omits (17 section 8 item 5). A starter can make a poor default (message limits, executor) invisible. Neither is claimed to be faster.

### 6.11 Results (blank)

| Run | Arm | Observation | Value | Status |
|---|---|---|---|---|
| 1 | standalone start | `grpc=` field of the `start.sh` line |  | NOT EXECUTED |
| 2 | standalone call | `grpc_status` of `grpc.sh GetTracking` |  | NOT EXECUTED |
| 3 | Spring gRPC | not implemented | n/a | NOT IMPLEMENTED |

---

## 7. CMP-06: protoc code generation: Maven plugin options

Decision record: [adr/ADR-005-grpc-java-and-protoc-maven-plugin-without-spring-grpc.md](adr/ADR-005-grpc-java-and-protoc-maven-plugin-without-spring-grpc.md); related [adr/ADR-016-multi-module-maven-and-script-driven-runtime-modes.md](adr/ADR-016-multi-module-maven-and-script-driven-runtime-modes.md). Check C-02.

### 7.1 Hypothesis

H-06: the project needs generated message and stub classes from one proto file on a macOS arm64 machine with Maven and no extra installed software, and the plugin choice decides whether that works offline-after-first-resolution and how reproducible it is. PREDICTED: the `io.github.ascopes:protobuf-maven-plugin` (version 3.3.0 in the parent pom, UNVERIFIED) resolves `protoc` and `protoc-gen-grpc-java` as Maven artifacts for the build machine's operating system and CPU, so no `brew install protobuf` is needed; if it cannot be resolved, the documented fallback is `org.xolstice.maven.plugins:protobuf-maven-plugin` with `os-maven-plugin`, and the proto file does not change.

### 7.2 Alternatives

| Alternative | In the project | How `protoc` is obtained | Notes |
|---|---|---|---|
| `io.github.ascopes:protobuf-maven-plugin` | YES (`parcelpath-grpc-contract/pom.xml`, version `${protobuf.maven.plugin.version}` = 3.3.0, `protocVersion` 3.25.5, `binaryMavenPlugin` `io.grpc:protoc-gen-grpc-java:1.71.0`, option `@generated=omit`) | downloaded from Maven Central for the host OS and CPU | The configuration syntax and the macOS arm64 binaries are UNVERIFIED (check C-02) |
| `org.xolstice.maven.plugins:protobuf-maven-plugin` with `os-maven-plugin` | NO (documented fallback) | classifier artifacts selected by `${os.detected.classifier}` | The most widely used older plugin; needs the extension for OS detection |
| Gradle protobuf plugin | NO | artifacts | The project is Maven-only |
| `buf` (CLI) | NO | installed binary | Adds lint and breaking-change detection (`buf breaking`), generation from remote plugins; software to install, which the lab avoids |
| Hand-installed `protoc` (`brew install protobuf`) | NO | host package manager | Fast, but version drift between machines and an install step |
| Committed generated sources | NO | none | No toolchain needed at build time; generated code in version control drifts and is noisy in review |

### 7.3 Setup

`bash scripts/build.sh` runs `mvn -q -Dmaven.test.skip=true package` once. The proto file is [../backend/grpc-contract/src/main/proto/parcelpath/v1/parcel_tracking.proto](../backend/grpc-contract/src/main/proto/parcelpath/v1/parcel_tracking.proto). Generated classes land in `com.senior.parcelpath.grpc.v1` (messages, `ParcelTrackingGrpc`, outer class `ParcelTrackingProto`, `java_multiple_files = true`). `bash scripts/test.sh --module grpc-contract` runs the eight `ProtoCompatibilityTest` methods (needs the generated classes). Verify on the Mac that the first build downloads `protoc` for `osx-aarch_64`.

### 7.4 Variants

| Variant | Description | Label |
|---|---|---|
| V1 fallback plugin | replace the plugin block with the xolstice plugin and add `os-maven-plugin` as a build extension | CONCEPTUAL (not generated here) |
| V2 breaking-change gate | run a `buf breaking` style check in CI against the previous released proto | CONCEPTUAL, see the heading "Protobuf field rules" in [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) |
| V3 descriptor test | `ProtoCompatibilityTest`: field numbers of every message, exactly nine fields in `TrackingReply`, three service methods, the enum numbers | RUNNABLE after the build |

### 7.5 Equivalent requirement and workload

Every option must produce byte-compatible classes from the same proto: identical field numbers, `parcelpath.v1.ParcelTracking` as the service name, no `javax.annotation` dependency (the `@generated=omit` option stops `@javax.annotation.Generated` being emitted).

### 7.6 Semantic differences

| Aspect | ascopes plugin | xolstice plugin | buf |
|---|---|---|---|
| Binary resolution | built in (Maven coordinates) | via classifier and OS extension | separate install or remote plugins |
| Lint and breaking detection | none | none | yes (`buf lint`, `buf breaking`) |
| Offline repeatability after first build | yes if artifacts are in the local repository | yes | needs the buf cache |
| Maintenance activity and Maven 3.9 / 4 fit | UNVERIFIED | widely deployed, slower releases (UNVERIFIED) | active (UNVERIFIED) |

### 7.7 Expected observations (PREDICTED)

`bash scripts/build.sh` succeeds on the first attempt with internet access (MEDIUM; the plugin version and options are the least certain part of the build, check C-02); the repackaged jar `backend/tracking-mvc/target/tracking-mvc-1.0.0.jar` contains `com/senior/parcelpath/grpc/v1/ParcelTrackingGrpc.class` (MEDIUM, verify on the Mac: `jar tf` on the jar; spring-boot repackaging nests dependency jars under `BOOT-INF/lib`, so look inside `parcelpath-grpc-contract-1.0.0.jar`). A failure is PREDICTED to show as an unresolved plugin or an unresolved `protoc` artifact for the platform, never as a proto syntax error.

### 7.8 How to read the result

A failure before compilation points at plugin resolution (network, version, classifier); a failure in compilation points at the options or the Java version; a failure in `ProtoCompatibilityTest` points at an edit of the proto file.

### 7.9 Decision rule

Keep the ascopes plugin if the first build resolves on the Mac; switch to the xolstice fallback only if C-02 fails (a mechanical change). Add a breaking-change check to the pipeline before the first external consumer, whichever plugin is used. Reversal condition: a plugin release that changes generated output or drops macOS arm64 binaries.

### 7.10 Counterexamples and threats to validity

Plugin and protoc versions must match the runtime library (grpc-java 1.71.0 builds against protobuf-java 3.25.5 in this pin, UNVERIFIED); a mismatch compiles but can fail at run time with a missing method. Corporate proxies and offline machines break artifact resolution for any Maven-based option.

### 7.11 Results (blank)

| Run | Observation | Value | Status |
|---|---|---|---|
| 1 | first `bash scripts/build.sh` result and duration |  | NOT EXECUTED |
| 2 | `bash scripts/test.sh --module grpc-contract` result |  | NOT EXECUTED |
| 3 | protoc platform classifier downloaded |  | NOT EXECUTED |

---

## 8. CMP-07: TLS terminated at a proxy versus in the application

Decision record: [adr/ADR-011-local-tls-with-self-signed-keystore.md](adr/ADR-011-local-tls-with-self-signed-keystore.md). Scenario S04-08. NOT IMPLEMENTED: a reverse proxy arm.

### 8.1 Hypothesis

H-07: terminating TLS in the application (the lab's choice, an additional Tomcat connector on 20403) teaches every TLS concept (keystore, trust anchor, SAN, protocols, ALPN, handshake cost) with no extra software, whereas terminating at a proxy or managed edge is the production default because it centralises certificate issuance, rotation and policy. PREDICTED: the application handler code is identical in both (the same routes on 20401 and 20403); the difference is operational, not functional. Measured effects of the extra proxy hop (latency, CPU split) are not predicted numerically.

### 8.2 Alternatives

| Alternative | In the project | Certificate and key live | Hop security | Notes |
|---|---|---|---|---|
| TLS in the application (additional Tomcat connector, `--tls`) | YES, loopback 127.0.0.1:20403, TLS 1.3 and 1.2, ALPN `h2` then `http/1.1`, PKCS12 keystore from `scripts/tls-setup.sh` (alias `parcelpath`, RSA 2048, CN=localhost, SAN `DNS:localhost,IP:127.0.0.1`, 30 days) | in the application's keystore (password from `PB_TLS_KEYSTORE_PASSWORD`, file mode 600) | encrypted to the JVM | The certificate is self-signed and trusted only when the PEM is passed explicitly (17 section 8 item 6) |
| TLS terminated at a reverse proxy or load balancer, plaintext to the application | NO | at the proxy or the managed service | plaintext on the last hop (loopback, pod network or private subnet) | Standard in cloud deployments; the application sees the proxy's address unless forwarded headers are processed (not configured here); `distinctRemotePorts` would count the proxy's ports |
| Proxy terminates and re-encrypts to the application (TLS to the backend) | NO | both | encrypted on both hops | Defence in depth; two certificates to manage |
| Mutual TLS between services (mTLS) | NO | both sides present certificates | encrypted and authenticated | Not demonstrated (17 section 8 item 5 for gRPC); a service mesh automates it |
| TLS passthrough (proxy forwards TCP) | NO | the application | encrypted end to end | The proxy cannot inspect or route by path |

### 8.3 Setup (exact commands and scenario IDs)

```bash
# working directory: week-04
bash scripts/tls-setup.sh                         # creates .run/tls/keystore.p12, keystore.pass (mode 600), parcelpath-localhost.pem
bash scripts/start.sh --lab --tls
PEM=.run/tls/parcelpath-localhost.pem
T=https://localhost:20403
curl -sS --cacert "$PEM" -w '\n%{http_code}\n' "$T/api/v1/parcels/PP-000001/tracking"
curl -sS -w '\n%{http_code}\n' "$T/api/v1/parcels/PP-000001/tracking"; echo "curl exit: $?"      # PREDICTED 60: certificate not trusted
curl -sS -w '\n%{http_code}\n' "http://127.0.0.1:20403/api/v1/parcels/PP-000001/tracking"; echo "curl exit: $?"
openssl x509 -in "$PEM" -noout -subject -enddate -fingerprint -sha256 -ext subjectAltName
```

Scripted: `bash scripts/run-scenario.sh S04-08` (restarts with `--tls`, asserts the PEM-trusting request is 200, the request without the PEM fails, plain HTTP is not answered with 200, the negotiated version is 2 or 1.1, and three benchmarks complete with `ok == 100`; the TLS 1.1 refusal is checked only when the local openssl supports `-tls1_1`). The `openssl` option names and macOS LibreSSL output differ from OpenSSL: verify on the Mac.

### 8.4 Variants

| Variant | Description | Label |
|---|---|---|
| V1 handshake cost | CMP-02 modes `tls-h1-new` versus `tls-h1` | RUNNABLE |
| V2 expiry | the certificate is valid 30 days; `openssl x509 -in "$PEM" -noout -enddate` and `-checkend 86400` show the remaining validity | RUNNABLE |
| V3 wrong trust anchor | recreate the keystore with `bash scripts/tls-setup.sh --force` and keep trusting the OLD PEM: curl exit 60 | RUNNABLE (destroys the old material: it replaces keystore, password and certificate together) |
| V4 reverse proxy | none | NOT IMPLEMENTED |
| V5 client skips verification | `curl -k` | DELIBERATELY NOT PROVIDED: it gives encryption without server authentication (the lesson of S04-08) |

### 8.5 Equivalent requirement and workload

The same routes and the same contract on 20401 and 20403 (`HttpContractSuite`, `TlsTest`: identical content). The same `connbench` request in the TLS and cleartext modes.

### 8.6 Semantic differences

| Aspect | In the application | At a proxy or edge |
|---|---|---|
| Certificate issuance and renewal | by hand here (30-day self-signed); in production automate with ACME or an internal PKI | one place for all services; renewal automated by the platform |
| Key exposure | the application process holds the private key; the keystore password is in the JVM environment (same-user visible through `ps eww`, 17 section 8 item 11) | the proxy or a managed key store holds it; the application never sees it |
| TLS policy (versions, ciphers) | `TLSv1.3+TLSv1.2` in `TlsConnectorConfig` | central policy and scanning |
| ALPN and HTTP/2 | the connector registers `Http2Protocol`; ALPN offers `h2` first (check C-05, UNVERIFIED) | the edge negotiates with clients independent of the backend protocol |
| Client identity seen by the app | the real client socket address | the proxy's address plus forwarded headers (not processed here) |
| Failure of certificate management | an expired or mismatching certificate fails every client at once (curl exit 60), see [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) | same, but with platform-level monitoring |
| gRPC | not offered over TLS here (plaintext only) | a proxy can terminate TLS for gRPC if it supports HTTP/2 end to end |
| Cost on the application | handshake CPU on the JVM | handshake CPU on the proxy |

### 8.7 Expected observations (PREDICTED)

| Observation | Prediction | Confidence | What would prove it wrong |
|---|---|---|---|
| HTTPS with the PEM | 200 with the contract body | HIGH if the keystore is valid | curl exit 35 or 56: the connector is not speaking TLS (read the log); exit 60 with the PEM: the PEM does not match the keystore or the SAN lacks `localhost` |
| HTTPS without the PEM | curl exit 60, no body | HIGH | Exit 0: the JVM or curl trusts the certificate through another route (the system trust store was modified) |
| plain HTTP to 20403 | no valid answer | MEDIUM | 200: the connector is not TLS-enabled |
| `%{http_version}` with `--http2` | `2` | MEDIUM | `1.1`: ALPN `h2` not offered or the curl build lacks HTTP/2 |
| TLS 1.1 handshake | fails (only 1.3 and 1.2 enabled) | MEDIUM | A completed TLS 1.1 handshake: the protocol list was not applied |
| expiry message | curl exit 60 with a message that the certificate has expired, 30 days after creation | HIGH | A start refusal instead: the keystore loads, expiry is only checked by clients |

### 8.8 How to read the result

Treat curl exit 60 as success in the negative test (verification works) and as failure in the positive one (trust is wrong). Read `openssl x509 ... -ext subjectAltName` to confirm `DNS:localhost` and `IP:127.0.0.1` are in the certificate: a client that connects to `127.0.0.1` needs the IP SAN, a client that connects to `localhost` the DNS SAN.

### 8.9 Decision rule

In production terminate TLS at a managed edge or an ingress that automates certificates, re-encrypt or use mTLS inside the trust boundary where the data classification requires it, and keep application-level TLS only where there is no proxy (a lab, a sidecar-less single binary). Never disable verification to make a client work. Reversal condition: a requirement for end-to-end encryption to the process (passthrough) or a platform that cannot automate certificate rotation at the edge.

### 8.10 Counterexamples and threats to validity

A self-signed lab certificate teaches the mechanism but not the issuance chain, revocation or rotation drills (17 section 8 item 6). Loopback hides the round-trip part of the handshake. Because the reactive runtime has no TLS connector (17 section 8 item 4), this comparison runs on the mvc runtimes only. A proxy arm is not provided, so the "cost of the extra hop" is argued, not measured.

### 8.11 Results (blank)

| Run | Observation | Value | Status |
|---|---|---|---|
| 1 | HTTPS with PEM: status |  | NOT EXECUTED |
| 2 | HTTPS without PEM: curl exit status |  | NOT EXECUTED |
| 3 | plain HTTP to 20403: status or curl exit |  | NOT EXECUTED |
| 4 | `%{http_version}` with `--http2` |  | NOT EXECUTED |
| 5 | certificate `notAfter` |  | NOT EXECUTED |

---

## 9. CMP-08: bounded versus unbounded courier call (the deadline budget)

Decision record: [adr/ADR-008-deadline-header-and-timeout-budget.md](adr/ADR-008-deadline-header-and-timeout-budget.md). Foundation decision D-18 (timeout and deadline: "every remote call, never skip"). Scenario S04-05.

### 9.1 Hypothesis

H-08: a call without a timeout inherits the dependency's latency, a call with a timeout derived from the caller's remaining budget inherits the caller's patience. PREDICTED, for `X-Deadline-Ms: 500` and a courier delay of 3000 ms:

1. Bounded (default): the courier call gets `max(1, 500 - 50) = 450` ms; the answer is 504 `deadline_exceeded` after about 500 ms (PREDICTED within budget + 150 ms, asserted at 1500 ms); tracking stays 200 in a few milliseconds during the same period; `courier.timeouts >= 1`.
2. Unbounded (`--lab --unbounded-courier`, a deliberately flawed baseline): the header is ignored, the request returns 200 only after the courier answered, about 3000 ms (asserted at least 2500 ms), with `etaMinutes` 35 for PP-000050 (15 + (50 x 7) % 165); `runtime.unboundedCourier` is true in `/lab/stats`.
3. Under load the unbounded variant converts the courier's slowness into held threads (platform), connections and memory; the bounded variant caps each held thread at about the budget.

### 9.2 Alternatives

| Alternative | Rule | Notes |
|---|---|---|
| No timeout (flawed baseline, `--unbounded-courier`) | wait for the courier; the simulator's own cap of 10 s is the only bound | Refused at startup unless `parcelpath.lab.enabled=true` (`StartupChecks`) |
| Fixed timeout | the same limit for every call | Ignores that part of the budget has been spent; two sequential hops can exceed the caller's deadline |
| Budget-derived timeout (the default) | `max(1, remaining - reserve)` ms, reserve 50 ms; the budget starts when the handler starts | The reserve is time kept for writing the answer; below about 51 ms the courier timeout is 1 ms |
| Timeout plus retry | retry on timeout | Multiplies load during an incident; needs jitter, a retry budget and idempotency (week 12; [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), heading "Little's Law" and its retry amplification discussion) |
| Timeout plus circuit breaker plus bulkhead | fail fast when the dependency is known bad; cap concurrent calls | NOT IMPLEMENTED here; the prevention list of [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) |

### 9.3 Setup

Scripted: `bash scripts/run-scenario.sh S04-05` (self-restarting: default with `--lab --courier-delay-ms 3000`, then `--lab --unbounded-courier --courier-delay-ms 3000`; restores the default). Isolated baseline commands (from the scenario header):

```bash
# working directory: week-04
bash scripts/start.sh --lab --courier-delay-ms 3000
curl -sS -H 'X-Deadline-Ms: 500' -w '\n%{http_code} %{time_total}\n' "$B/api/v1/parcels/PP-000050/eta"
bash scripts/start.sh --lab --unbounded-courier --courier-delay-ms 3000
curl -sS -H 'X-Deadline-Ms: 500' -w '\n%{http_code} %{time_total}\n' "$B/api/v1/parcels/PP-000050/eta"
bash scripts/courier.sh stats
curl -sS "$B/lab/config"
bash scripts/start.sh --lab        # restore
```

### 9.4 Variants

| Variant | Commands | Label | Purpose |
|---|---|---|---|
| V1 deadline sweep | `X-Deadline-Ms: 1`, `50`, `51`, `52`, `100`, `1000` with delay 3000 | RUNNABLE | PREDICTED 504 for all; deadlines at or below 51 ms give a 1 ms courier timeout (the reserve exceeds the budget) |
| V2 no header | omit `X-Deadline-Ms` | RUNNABLE | default 1000: courier timeout about 950 ms, 504 after about 1000 ms |
| V3 invalid header | `X-Deadline-Ms: 0`, `5001`, `abc` | RUNNABLE | 400 `invalid_deadline` |
| V4 unbounded under load | `lab slowload --base "$B" --requests 40 --concurrency 40 --client-timeout-ms 8000` against `--unbounded-courier --tomcat-threads 20 --courier-delay-ms 3000` | RUNNABLE, heavy | PREDICTED: about two waves of 3 s; with the bounded runtime and a 500 ms deadline every request is a 504 in about 0.5 s per wave |
| V5 gRPC | `bash scripts/grpc.sh --method GetEta --parcel PP-000050 --deadline-ms 300` | RUNNABLE | PREDICTED `grpc_status=DEADLINE_EXCEEDED`; the server budget is the context deadline |

### 9.5 Equivalent requirement and workload

Same parcel (PP-000050), same courier delay, same header. The only difference between the arms is the lab flag. `EtaTimeoutTest` (10 tests) and `UnboundedBaselineTest` (4) check both behaviours with a fake courier.

### 9.6 Semantic differences

| Aspect | Bounded | Unbounded |
|---|---|---|
| Courier request timeout | `max(1, remaining - 50)` ms; the handler waits at most that plus 25 ms | none; the handler waits indefinitely (`future.get()` without a timeout) |
| `X-Deadline-Ms` to the courier | `max(1, remaining)` (recorded by the simulator, never obeyed) | the same header is still sent |
| Outcome after the budget | 504 `deadline_exceeded`, `courier.timeouts` incremented | none until the courier answers; `courier.ok` incremented |
| Thread held (platform) | about the budget | about the courier latency |
| Allowed to run | always | only with `parcelpath.lab.enabled=true` |

### 9.7 Expected observations (PREDICTED)

| Observation | Prediction | Confidence | What would prove it wrong |
|---|---|---|---|
| bounded ETA | 504 `deadline_exceeded`, about 500 ms | MEDIUM | 504 after about 3 s: the baseline path is active |
| tracking during the ETA wait | 200 in well under 500 ms | HIGH | Slow: handler threads exhausted (not expected with 200 threads and one request) |
| unbounded ETA | 200 after at least 2500 ms | HIGH | 504: the flag did not reach the runtime |
| second unbounded ETA | 200 | HIGH | n/a |
| simulator `requests` | at least 2 after the unbounded part | HIGH | n/a |
| V1 `X-Deadline-Ms: 51` | 504 | MEDIUM | 200: the courier answered within 1 ms; only possible with delay 0 |

### 9.8 How to read the result

Compare the time to the answer with the header, not with the courier delay. Read `courier.timeouts` (bounded) and `courier.ok` (unbounded) in `/lab/stats`. A 504 that takes about the courier delay means the budget is not applied.

### 9.9 Decision rule

Every outbound call gets a timeout derived from the caller's remaining budget; the unbounded form exists only as a lab baseline. Pair the timeout with a bulkhead (a cap on concurrent calls to the dependency) and with a retry policy that has jitter and a budget. Reversal condition: none for the principle; the reserve (50 ms) and the maximum budget (5000 ms) are tunable.

### 9.10 Counterexamples and threats to validity

A deadline too short for a healthy dependency turns a healthy system into a 504 generator (the minimum useful deadline is the dependency's typical latency plus the reserve). The reserve is fixed, not proportional. The budget is measured from the start of the handler: queueing before it is not counted. The simulator ignores the deadline header, so propagation to a real dependency that obeys it is not demonstrated (17 section 8 item 15).

### 9.11 Results (blank)

| Run | Runtime flag | Header | Courier delay | HTTP status | error | time_total | tracking status during the wait | courier.timeouts | courier.ok | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| 1 | default | 500 | 3000 |  |  |  |  |  |  | NOT EXECUTED |
| 2 | unbounded | 500 | 3000 |  |  |  | n/a |  |  | NOT EXECUTED |

---

## 10. CMP-09: cancellation when the caller leaves: REST on MVC versus gRPC versus WebFlux

Decision record: [adr/ADR-004-grpc-protobuf-second-protocol.md](adr/ADR-004-grpc-protobuf-second-protocol.md) and [adr/ADR-015-webflux-variant-for-nonblocking-courier-dependency.md](adr/ADR-015-webflux-variant-for-nonblocking-courier-dependency.md). Known defect 7 (17 section 8 item 7, OPEN). Scenario S04-06.

### 10.1 Hypothesis

H-09: only a protocol and a runtime that carry the caller's departure into the handler can stop the downstream work. PREDICTED, courier delay 3000 ms:

1. gRPC `GetEta` with a 300 ms client deadline: `grpc_status=DEADLINE_EXCEEDED` after about 300 ms. The courier call normally ends as a courier TIMEOUT about 50 ms before the context deadline (`courier.timeouts`), closing the exchange; the simulator sees an abort when it writes (17 section 8 item 30 and 35, FIXED).
2. gRPC `GetEta` with an explicit client cancel after 200 ms: `grpc_status=CANCELLED`, `courier.cancelled >= 1` (counted by the context listener) and simulator `aborted >= 1` within the poll window (about 3 s after the request arrived, when the simulator writes its answer).
3. REST on MVC, client disconnects after 300 ms with a 5000 ms budget (the flawed baseline; defect 7): the handler thread keeps waiting for the courier (3 s), the courier writes all answers successfully, so simulator `aborted` stays 0 and `courier.cancelled` stays 0. The abort tool reports `aborted=3` on the client side only.
4. REST on WebFlux (not scripted in S04-06): a disconnect cancels the subscription and with it the `WebClient` call (check C-12); `courier.cancelled` PREDICTED to rise and the simulator's `aborted` with it.

### 10.2 Alternatives

| Alternative | Cancellation behaviour | Where |
|---|---|---|
| gRPC with a context cancellation listener | the listener cancels the courier future with `cancel(true)`; skipped if the future is already done (no double count) | `ParcelTrackingGrpcService` |
| REST on MVC with blocking handler (the baseline) | not propagated; the thread waits for the courier or the budget | `EtaController` |
| REST on MVC with an async handler and disconnect callback | would propagate (NOT IMPLEMENTED) | candidate fix |
| REST on WebFlux | propagated by Reactor Netty cancelling the subscription | `EtaController` (reactive), `CourierWebClient.doOnCancel` |
| Short server-side budget as a safety net | bounds the waste to the budget when the protocol cannot signal cancellation | the default 1000 ms |

### 10.3 Setup

Scripted: `bash scripts/run-scenario.sh S04-06` (default runtime with `--lab`, courier delay 3000; restores delay 0). Manual:

```bash
# working directory: week-04
bash scripts/start.sh --lab
courier delay 3000; statsreset; courier reset
bash scripts/grpc.sh --method GetEta --parcel PP-000050 --deadline-ms 300
bash scripts/grpc.sh --method GetEta --parcel PP-000050 --cancel-after-ms 200
sleep 4; stats | grep -E '^courier\.'; courier stats          # PREDICTED: cancelled >= 1 (cancel arm), aborted >= 1
courier reset; statsreset
lab abort --base "$B" --requests 3 --abort-after-ms 300 --deadline-ms 5000
sleep 4; stats | grep -E '^courier\.'; courier stats          # PREDICTED: aborted 0 and cancelled 0 (defect 7)
courier delay 0
```

For the WebFlux arm start `bash scripts/start.sh --lab --runtime reactive --courier-delay-ms 3000` and run the `abort` command with `--base http://127.0.0.1:20404`.

### 10.4 Variants

| Variant | Description | Label |
|---|---|---|
| V1 REST abort with the default budget | `--deadline-ms 1000` instead of 5000 | RUNNABLE: the handler times out and closes the exchange itself, so the simulator counts an abort that has nothing to do with the client leaving (why S04-06 uses 5000) |
| V2 reactive abort | as above on 20404 | RUNNABLE (not in S04-06) |
| V3 gRPC under `mvc-virtual` | the same two calls | RUNNABLE |

### 10.5 Equivalent requirement and workload

Same endpoint semantics (ETA of PP-000050), same courier delay, same departure time (300 ms for the REST abort, 200 ms for the gRPC cancel, 300 ms for the gRPC deadline). The `abort` tool closes a raw socket after the delay and reports `aborted` on the client side.

### 10.6 Semantic differences

| Aspect | gRPC | REST MVC | REST WebFlux |
|---|---|---|---|
| Signal | RST_STREAM or deadline expiry cancels the call `Context` | TCP close, not observed by the blocked servlet thread | TCP close cancels the subscription |
| Counter that records it | `courier.cancelled` (explicit cancel); deadline path counted as `courier.timeouts` | none | `courier.cancelled` |
| Server-side cleanup | cancel the `sendAsync` future (closes the exchange) | none until the courier answers | cancel the exchange |
| Work wasted | up to the budget | up to the courier latency or the budget | none after the cancel |
| Reply to a gone client | none (the stream is closed; `StatusRuntimeException` from `onNext` is swallowed) | the handler completes and writes into a closed connection | none |

### 10.7 Expected observations (PREDICTED)

| Observation | Prediction | Confidence | What would prove it wrong |
|---|---|---|---|
| gRPC deadline arm `grpc_status` | `DEADLINE_EXCEEDED` | HIGH | `OK`: the budget was not derived from the context deadline |
| gRPC cancel arm `grpc_status` | `CANCELLED` | HIGH | `DEADLINE_EXCEEDED`: the cancel timer fired after the deadline (default 1000 ms is longer than 200 ms, so not expected) |
| `courier.cancelled` after the cancel arm | at least 1 | MEDIUM | 0: the context listener ran after the future completed, or was not registered |
| simulator `aborted` after the cancel arm | at least 1 within a 5 s poll | MEDIUM | 0 with `cancelled >= 1`: the `HttpClient` cancel did not close the exchange (check C-09) or the write failure was not noticed (check C-11) |
| REST MVC abort arm | client `aborted=3`, simulator `aborted=0`, `courier.cancelled=0` | MEDIUM | `aborted > 0`: defect 7 was fixed; update the scenario assertions and the defect register |
| REST WebFlux abort arm | `courier.cancelled >= 1` | MEDIUM | 0: the disconnect was not seen (check C-12) |

### 10.8 How to read the result

Read the client-side outcome first, then `courier.cancelled` (the server decided to stop the call), then the simulator's `aborted` (the stop reached the dependency's socket). Three different facts: the caller left; the server noticed; the dependency noticed. Defect 7 is a failure of the second.

### 10.9 Decision rule

For a service whose slow dependency is expensive, either propagate cancellation (gRPC or an async or reactive REST handler) or keep the budget short enough that unpropagated waste is bounded; measure "work done for callers that were already gone" as a metric. Reversal condition: none; the priority is the cost of the dependency.

### 10.10 Counterexamples and threats to validity

Timer-based client tools have their own jitter; the polling windows are generous on purpose. `CompletableFuture.cancel(true)` does not interrupt anything: it relies on the JDK client closing the exchange (check C-09). The simulator detects an abort only when it writes; a real dependency may never notice until its own timeout. A client library that retries after a cancel would defeat the saving.

### 10.11 Results (blank)

| Run | Arm | Client outcome | courier.cancelled | courier.timeouts | simulator aborted | Status |
|---|---|---|---|---|---|---|
| 1 | gRPC deadline 300 ms |  |  |  |  | NOT EXECUTED |
| 2 | gRPC cancel after 200 ms |  |  |  |  | NOT EXECUTED |
| 3 | REST MVC abort 300 ms, budget 5000 |  |  |  |  | NOT EXECUTED |
| 4 | REST WebFlux abort 300 ms |  |  |  |  | NOT EXECUTED |

---

## 11. Summary of decisions and where they are defended

| Decision | Choice in the project | Foundation decision | ADR | Evidence status |
|---|---|---|---|---|
| Primary contract | REST/JSON, OpenAPI plus consumer contracts | D-08 | [ADR-003](adr/ADR-003-rest-json-primary-contract.md) | pending: not executed (parity S04-01, overhead S04-09) |
| Second protocol | gRPC/Protobuf, additive v1.1 | D-08 | [ADR-004](adr/ADR-004-grpc-protobuf-second-protocol.md) | pending: not executed |
| Threading model | Spring MVC on platform threads by default, virtual threads and WebFlux as comparison runtimes | D-07 | [ADR-001](adr/ADR-001-java-21-boot-4-mvc-default-with-webflux-variant.md), [ADR-015](adr/ADR-015-webflux-variant-for-nonblocking-courier-dependency.md) | pending: not executed (S04-10) |
| Courier clients | JDK `HttpClient` (MVC), `WebClient` (WebFlux) | D-18 | [ADR-009](adr/ADR-009-jdk-httpclient-and-webclient-for-courier-calls.md) | pending: not executed (S04-05, S04-06, S04-10, S04-12) |
| gRPC wiring | grpc-java standalone, no Spring gRPC | D-08 | [ADR-005](adr/ADR-005-grpc-java-and-protoc-maven-plugin-without-spring-grpc.md) | pending: not executed |
| Code generation | ascopes Maven plugin, xolstice documented fallback | none | [ADR-005](adr/ADR-005-grpc-java-and-protoc-maven-plugin-without-spring-grpc.md), [ADR-016](adr/ADR-016-multi-module-maven-and-script-driven-runtime-modes.md) | pending: not executed (check C-02) |
| HTTP versions and connection reuse | HTTP/1.1 keep-alive and h2c on one port, TLS with ALPN | D-08 | [ADR-010](adr/ADR-010-http2-and-connection-reuse-policy.md) | pending: not executed (S04-07, S04-08) |
| TLS | in-application connector for the lab, proxy termination for production | none | [ADR-011](adr/ADR-011-local-tls-with-self-signed-keystore.md) | pending: not executed (S04-08) |
| Timeouts | budget-derived timeout, `max(1, remaining - 50)` ms | D-18 | [ADR-008](adr/ADR-008-deadline-header-and-timeout-budget.md) | pending: not executed (S04-05) |
| Cancellation | propagated in gRPC and WebFlux, not in MVC REST (defect 7) | D-18 | [ADR-004](adr/ADR-004-grpc-protobuf-second-protocol.md), [ADR-015](adr/ADR-015-webflux-variant-for-nonblocking-courier-dependency.md) | pending: not executed (S04-06) |
| Pagination, errors, evolution | keyset cursors, uniform error model, additive-only | none | [ADR-006](adr/ADR-006-keyset-cursor-pagination.md), [ADR-007](adr/ADR-007-uniform-error-model-and-input-validation.md), [ADR-012](adr/ADR-012-additive-only-evolution-with-consumer-contract-tests.md) | pending: not executed (S04-02, S04-03, S04-11) |
| Messaging and GraphQL | not implemented | D-06 (messaging) | none yet | reasoning only |

After a run on the Mac, fill the blank tables above and the run header in section 1, record the totals in [17-VERIFICATION.md](17-VERIFICATION.md) and [11-PERFORMANCE.md](11-PERFORMANCE.md), and change only the evidence-status cells of the affected rows of [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md). If a measurement contradicts a prediction in this document, record the contradiction in [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) instead of rewriting the prediction.
