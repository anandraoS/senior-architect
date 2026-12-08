# Week 04 - ParcelPath: a parcel tracking API laboratory (REST, gRPC, TLS, deadlines, contracts)

Verified locally on Apple Silicon with Java 21. All 330 Maven tests and all 12 lab scenarios passed with no skips.
Some sections retain the original predictions and estimates.

Part of the Senior Architect Masterclass. Repository-wide files live in `../00-foundation/`
([README](../00-foundation/README.md), [ROADMAP](../00-foundation/ROADMAP.md), [PROGRESS](../00-foundation/PROGRESS.md),
[LOCAL_ENVIRONMENT](../00-foundation/LOCAL_ENVIRONMENT.md), [CAPACITY_MODEL](../00-foundation/CAPACITY_MODEL.md),
[CLOUD_EQUIVALENCE](../00-foundation/CLOUD_EQUIVALENCE.md), [ARCHITECTURE_CATALOG](../00-foundation/ARCHITECTURE_CATALOG.md),
[TECHNOLOGY_DECISION_MATRIX](../00-foundation/TECHNOLOGY_DECISION_MATRIX.md),
[repository SCENARIO_COVERAGE](../00-foundation/SCENARIO_COVERAGE.md)). The Week 04 scenario map is
[SCENARIO_COVERAGE.md](SCENARIO_COVERAGE.md). Previous week: [Week 03 PocketBank](../week-03/README.md).

## 1. The business story (fictional)

ParcelPath is the tracking system of an invented courier company. Customers look up a parcel by its tracking number
(`PP-000050`); couriers scan parcels at hubs and post status events; a partner system (a web shop, say) reads tracking either
over REST or, because it wants a typed contract and deadlines, over gRPC; and an estimated time of arrival comes from a
separate, slow courier-planning service that the tracking system does not own. Every parcel, courier, city and hub is invented;
there is no real carrier, no real tracking number, no personal data and no secret in any file.

The fixture is 100 synthetic parcels `PP-000001` .. `PP-000100` (regex `^PP-[0-9]{6}$`; `PP-000000` matches the regex and
answers 404 `parcel_not_found`), couriers `CR-01` .. `CR-05` (regex `^CR-[0-9]{2}$`). Parcels 1..30 are `CREATED`, 31..70
`IN_TRANSIT`, 71..100 `DELIVERED`. The history has 383 events in total (30 + 203 + 150). `PP-000050` is special: it has 45
events, so a page size of 20 gives pages of 20, 20 and 5. Everything is in memory; a restart re-creates the fixture and forgets
every courier event (ADR-002, [17 section 8](docs/17-VERIFICATION.md) item 1).

The business promise: **a partner always gets the same answer on either protocol, a bad request is refused cleanly with a
stable code and no internals, a slow courier never freezes tracking, a caller that gives up stops costing us work where the
protocol allows it, and the API grows without breaking old clients.**

The rest of the week is the engineering underneath: what a connection costs and when to reuse it, what HTTP/2 changes
(multiplexing on one connection, cleartext h2c versus ALPN over TLS), what a TLS handshake costs, why Protobuf is smaller than
JSON and when that matters, why a deadline is a budget that shrinks across hops, why a timeout without cancellation leaks
work, what blocking threads, virtual threads and a reactive runtime each do while a downstream is slow, why keyset cursors
beat offsets, how an idempotent event ingest survives a retry, and how an additive-only change keeps old consumers working.

| Symptom the business would notice | Planted cause (or property) in the lab | What the lab teaches |
|---|---|---|
| "Partner screens show a different status than our app" | Two protocols behind two adapters could drift apart | One shared `TrackingService` behind REST and gRPC; the `parity` tool compares all 100 parcels (S04-01) |
| "Our integration broke after your release" | A renamed response field breaks a strict consumer | Tolerant reader, consumer-driven contract files, additive-only evolution, proto field numbers (S04-11) |
| "Tracking is down whenever the courier planner is slow" | The ETA call waits for the courier without a bound (the flawed baseline `--unbounded-courier`) | Timeout budget `max(1, remaining - 50)`, 504 `deadline_exceeded`, bulkheads by endpoint (S04-05) |
| "Callers that gave up still cost us work" | A REST handler on a blocking thread does not notice a client disconnect | gRPC deadline and cancellation reach the courier call; MVC REST does not (known defect 7); WebFlux does (S04-06) |
| "Every request feels slow even on a fast network" | A new TCP connection per request | Keep-alive, HTTP/2 multiplexing, `distinctRemotePorts` as a proxy for connections (S04-07) |
| "The API must be encrypted, but my script says certificate error" | A self-signed local certificate that is trusted only when the PEM is passed | TLS 1.3 and 1.2, ALPN `h2`, never `curl -k`, what the handshake costs (S04-08) |
| "gRPC is faster, so let us switch" | Folklore | Payload bytes (asserted), latency (report only, workload dependent) (S04-09) |
| "A burst of ETA calls exhausted the server" | 20 worker threads and a 500 ms courier | Platform versus virtual versus reactive under a slow dependency, Little's law (S04-10) |
| "Someone posted garbage and we crashed" | Malformed JSON, unknown property, oversize body, wrong media type | Strict reader, uniform error body, 411/413/415, no stack trace in any body (S04-02) |
| "The courier planner is down, is tracking down too?" | Courier stopped | 502 `courier_unavailable` only on ETA; tracking and history stay 200; recovery without restart (S04-12) |

## 2. Architecture summary

Java 21, Spring Boot 4.0.0 (pinned, UNVERIFIED, check C-01), Maven multi-module without a wrapper, no database, no Docker. Six
modules under `backend/`: `core` (all business rules, DTOs, error model, cursor, deadline budget, consumer-contract checker and
the REST contract suite; Jackson 3 only, no Spring), `grpc-contract` (the proto file and generated stubs), `tracking-mvc`
(Spring MVC REST on 20401, gRPC on 20402, optional TLS connector on 20403, JDK `HttpClient` towards the courier),
`tracking-reactive` (Spring WebFlux REST on 20404, `WebClient`, same REST contract, no gRPC, no TLS), `courier-sim` (the slow
downstream on 20405, plain JDK `HttpServer` on virtual threads) and `lab-tools` (the command line tools). Exactly one tracking
runtime runs at a time, plus the courier simulator. Everything is bound to `127.0.0.1`.

```mermaid
flowchart LR
    P["Partner system or customer (curl, lab tools): SIMULATED client"] -->|"HTTP/1.1 or h2c, 20401"| T["tracking-mvc: Tomcat 11, filters, controllers"]
    P -->|"HTTPS TLS 1.3/1.2 with ALPN h2, 20403 (only with --tls)"| T
    P -->|"gRPC plaintext HTTP/2, 20402"| G["grpc-java server (inside tracking-mvc)"]
    P -->|"HTTP/1.1 or h2c, 20404 (reactive runtime instead of tracking-mvc)"| R["tracking-reactive: Netty, WebFilter, controllers"]
    T --> S["core: TrackingService (in memory, 100 parcels, 383 events)"]
    G --> S
    R --> S
    T -->|"ETA only: JDK HttpClient, timeout max(1, remaining - 50) ms"| C["courier-sim 20405: SIMULATED slow courier planner"]
    G -->|"GetEta: same client, cancelled with the call"| C
    R -->|"ETA only: WebClient, dedicated pool of 512"| C
    L["Lab endpoints /lab/* (only with --lab)"] --> T
    O["Operator: scripts/*.sh, scenarios, lab tools"] -.->|"start, observe, assert"| T
```

The design ideas the week hangs on:

1. **One service, two protocols.** REST and gRPC are thin adapters over one `TrackingService`; the same-result rule is checked
   field by field for all 100 parcels (`parity`, `ProtocolParityTest`, S04-01). Error codes map one to one: `invalid_*` to
   `INVALID_ARGUMENT`, `parcel_not_found` to `NOT_FOUND`, `already_delivered` to `FAILED_PRECONDITION`, `deadline_exceeded` to
   `DEADLINE_EXCEEDED`, `courier_unavailable` to `UNAVAILABLE`; the REST code string travels as trailer `error-code`.
2. **A deadline is a budget.** The client sends `X-Deadline-Ms` (1..5000, default 1000) or a gRPC deadline; the handler starts a
   `DeadlineBudget` and the courier call gets `max(1, remaining - 50)` ms. A timeout is 504, a refused or malformed courier answer
   is 502 (ADR-008). Tracking and history never call the courier, so a slow courier cannot slow them down.
3. **Cancellation is a separate duty from timeouts.** gRPC and WebFlux cancel the in-flight courier call when the caller leaves;
   Spring MVC REST deliberately does not (known defect 7, shown on purpose in S04-06). With a client deadline the courier call
   normally ends as a courier TIMEOUT about 50 ms before the gRPC context deadline (`courier.timeouts`), while an explicit
   client cancel is counted as `courier.cancelled`; both close the HTTP exchange so the simulator sees an abort.
4. **Keyset cursors, not offsets.** `history` and the parcel list return an opaque cursor (base64url of `h1:<seq>` or
   `l1:<parcelId>`); an event appended between two pages is neither duplicated nor skipped (ADR-006, S04-03).
5. **Idempotent event ingest.** `POST /events` is idempotent by `eventId`: replay is 200 `replayed:true` and appends nothing, the
   same id with different content is 409 `event_id_reused` (ADR-014, S04-04).
6. **Additive-only evolution.** Response fields are only added (v1.1 added `courierId`, `estimatedDelivery`, `weightGrams`; the
   proto added `courier_id = 8` and `estimated_delivery = 9`); two consumer contract files list only what a v1 consumer reads;
   a renamed field is detected (ADR-012, S04-11).
7. **Three thread models, one contract.** `mvc-platform` (Tomcat worker threads), `mvc-virtual`
   (`spring.threads.virtual.enabled=true`) and `reactive` (Netty event loops, nonblocking `WebClient`) answer the same REST
   contract; S04-10 compares them under a slow courier without declaring a winner in advance (ADR-001, ADR-015).
8. **Secure defaults.** Loopback only, strict JSON reader, uniform error body without internals, body limit 16384 bytes, courier
   token per start (503 while unset), `/lab/**` is 404 unless lab mode is on, the flawed unbounded baseline refuses to start
   without lab mode (ADR-007, ADR-013).

Full detail: [docs/03-ARCHITECTURE.md](docs/03-ARCHITECTURE.md); concepts: [docs/04-CONCEPTS.md](docs/04-CONCEPTS.md).

## 3. Ports and runtime modes

All ports are fixed (no `--port` option) and bound to `127.0.0.1` ([LOCAL_ENVIRONMENT](../00-foundation/LOCAL_ENVIRONMENT.md)
lists the repository-wide port table).

| Port | What | When it exists |
|---|---|---|
| 20401 | REST over cleartext HTTP (HTTP/1.1, h2c enabled), actuator `health` and `metrics`, `/lab/**` in lab mode | `mvc-platform` and `mvc-virtual` |
| 20402 | gRPC `parcelpath.v1.ParcelTracking`, plaintext, no reflection | `mvc-platform` and `mvc-virtual`, unless `--grpc-off` |
| 20403 | REST over TLS (TLS 1.3 and 1.2, ALPN `h2` and `http/1.1`, self-signed certificate) | only with `start.sh --tls` after `tls-setup.sh` |
| 20404 | WebFlux REST (same contract, no gRPC, no TLS) | `reactive` runtime only |
| 20405 | Courier simulator (the slow downstream) | started by `start.sh` and `courier.sh start`, unless `--no-courier` |

| `start.sh --runtime` | Module | Handler threads | Ports |
|---|---|---|---|
| `mvc-platform` (default) | `tracking-mvc` | Tomcat platform threads (`server.tomcat.threads.max=200`, `--tomcat-threads N` 1..500); gRPC on grpc-java's default cached executor | 20401, 20402, optional 20403 |
| `mvc-virtual` | `tracking-mvc` with `spring.threads.virtual.enabled=true` | One virtual thread per request in Tomcat; gRPC on a virtual-thread-per-task executor | 20401, 20402, optional 20403 |
| `reactive` | `tracking-reactive` | Reactor Netty event loops, nonblocking `WebClient` | 20404 |

The courier simulator is always started next to the runtime (a healthy one that already runs is reused).

## 4. Interfaces

### 4.1 REST (identical on 20401, 20403 and 20404; base path `/api/v1`)

| Method and path | Purpose | Notes |
|---|---|---|
| `GET /api/v1/parcels/{id}/tracking` | `parcelId`, `status`, `origin`, `destination`, `weightGrams`, `eventCount`, `lastEvent`, `courierId`, `estimatedDelivery` | `Cache-Control: no-store`; `estimatedDelivery` is JSON `null` (property kept) for DELIVERED |
| `GET /api/v1/parcels/{id}/history?limit=&cursor=` | Events oldest first, `nextCursor` (null on the last page), `limit` echoes the effective limit | `limit` 1..100, empty `limit=` means the default 20 (not an error); keyset cursor |
| `GET /api/v1/parcels?status=&limit=&cursor=` | Parcel list in ascending id | `status` exact upper-case name; `limit=100` returns all 100 in one page; `limit=20` gives five pages |
| `POST /api/v1/parcels/{id}/events` | Courier posts `{"eventId","status","location","note"}` | Header `X-Courier-Token`, `Content-Type: application/json`; strict reader; 201 new, 200 replay; `eventId` `^[A-Za-z0-9._-]{8,64}$`, `status` IN_TRANSIT or DELIVERED, `location` `^[A-Za-z0-9 .,'-]{1,60}$`, `note` at most 200 characters |
| `GET /api/v1/parcels/{id}/eta` | `parcelId`, `courierId`, `etaMinutes`, `source` (always `courier`) | Header `X-Deadline-Ms` 1..5000 (default 1000); the only call that touches the courier |
| `GET /actuator/health` | `{"status":"UP"}` | Actuator exposes `health` and `metrics` only, no details |
| `GET /lab/stats` (`?format=flat` or `json`), `POST /lab/stats/reset`, `POST /lab/reset`, `GET /lab/config` | Counters, reset, effective settings | Only with `parcelpath.lab.enabled=true`; otherwise every method on `/lab/**` is 404 `not_found`; loopback, no token |

Every failure body has the same shape `{"status":404,"error":"parcel_not_found","message":"..."}`. Every response carries
`X-Request-Id` (an incoming value of 1-64 characters `[A-Za-z0-9_-]` is echoed, anything else is replaced by a UUID). The body
limit is 16384 bytes (411 `length_required` without `Content-Length`, 413 `payload_too_large` above). Timestamps are UTC
ISO-8601 with seconds and `Z` (`2026-01-01T00:00:00Z`).

The 21 error codes of the OpenAPI `ErrorBody.error` enum (`contracts/openapi-v1.yaml`):

| Status | Codes |
|---|---|
| 400 | `invalid_parcel_id`, `invalid_limit`, `invalid_cursor`, `invalid_status`, `invalid_request`, `malformed_json`, `invalid_deadline` |
| 401 | `unauthorized` |
| 404 | `parcel_not_found`, `not_found` (unknown path, and every `/lab/**` path while lab mode is off) |
| 405 | `method_not_allowed` |
| 409 | `invalid_transition`, `event_id_reused`, `already_delivered` |
| 411, 413, 415 | `length_required`, `payload_too_large`, `unsupported_media_type` |
| 500 | `internal_error` (no internals in the body) |
| 502, 503, 504 | `courier_unavailable`, `courier_updates_disabled` (token not configured), `deadline_exceeded` |

Clients must rely on the status and the `error` code, never on the `message` text: several message texts differ between the MVC
and the reactive runtime ([17 section 8](docs/17-VERIFICATION.md) item 18), a POST to an unknown path under `/api/v1` is 405 on
MVC and 404 on reactive (item 17), and rejections made by Tomcat before the servlet use Boot's error body (item 16).

### 4.2 gRPC (`127.0.0.1:20402`, plaintext, package `parcelpath.v1`, service `ParcelTracking`)

| Method | Request | Reply | Notes |
|---|---|---|---|
| `GetTracking` | `TrackingRequest{parcel_id}` | `TrackingReply` (fields 1..7 from v1.0; `courier_id = 8`, `estimated_delivery = 9` added in v1.1) | Same values as REST; empty string where REST has `null` |
| `ListHistory` | `HistoryRequest{parcel_id, limit, cursor}` | `HistoryReply{parcel_id, items, next_cursor, limit}` | `limit` 0 means the default 20; same items, cursor and limit as REST |
| `GetEta` | `EtaRequest{parcel_id}` | `EtaReply{parcel_id, courier_id, eta_minutes, source}` | Budget is the client deadline (at most 5000 ms) or the server default 1000 ms; cancelled with the call |

The proto file is `backend/grpc-contract/src/main/proto/parcelpath/v1/parcel_tracking.proto`. There is no reflection service,
so `grpcurl` needs `-proto` ([docs/02-SETUP.md](docs/02-SETUP.md)). gRPC over TLS and mutual TLS are not demonstrated.

## 5. Prerequisites

Target machine: Apple Silicon MacBook (M1, 16 GB RAM), macOS, system bash 3.2. No Docker, no database. The step-by-step
installation and verification is [docs/02-SETUP.md](docs/02-SETUP.md).

| Tool | Version | Purpose | Check |
|---|---|---|---|
| Java JDK | 21 (LTS), already installed | Build, run, `keytool` for the local certificate | `java -version`, `keytool -help` |
| Maven | 3.9.x, already installed | Multi-module build and tests (no wrapper) | `mvn -v` |
| curl | any recent | Requests and scripted assertions | `curl --version` |
| bash | 3.2 or newer | All scripts (bash 3.2 compatible) | `bash --version` |
| openssl | optional | A TLS 1.1 refusal check in S04-08 (skipped when the flag is unsupported) | `openssl version` |
| grpcurl | optional, not installed by any script | A second view of gRPC; `grpc-call` is the supported client | `grpcurl -version` |

The scripts never read or set `JAVA_HOME`; they require `java` on `PATH` to be version 21. Resources (ESTIMATE, not measured):
the tracking JVM runs with `-Xmx512m` by default (`PARCELPATH_HEAP`), the courier simulator is a small JVM, the lab tools are
short-lived JVMs; allow a few hundred MiB of disk for the Maven repository on the first build (internet needed once), plus
`target/` and `.run/`.

## 6. Quick start

All commands run from the `week-04` folder. The parent folder name contains a space, so quote the path; replace the placeholder
with the place where you copied the repository.

```bash
cd "/path/to/senior -architect/senior-architect/week-04"
```

### 6.1 Check the tools

```bash
java -version
mvn -v
curl --version
keytool -help
```

Predicted: `java -version` reports `21.x`; `mvn -v` shows Maven 3.9.x running on Java 21 (output formats: verify on the Mac).

### 6.2 TLS material (optional, only for `--tls` and S04-08)

```bash
bash scripts/tls-setup.sh
```

Predicted: creates `.run/tls/keystore.p12` (PKCS12, RSA 2048, alias `parcelpath`, `CN=localhost`, SAN `DNS:localhost,IP:127.0.0.1`,
valid 30 days), a random password in `.run/tls/keystore.pass` (mode 600, never printed, never on a command line) and the
certificate `.run/tls/parcelpath-localhost.pem` (the trust anchor for `curl --cacert` and for the lab tools `--cacert`); prints
the SHA-256 fingerprint line and `next: bash scripts/start.sh --tls --lab`. An existing keystore is never overwritten without
`--force`. The keytool options are UNVERIFIED (check C-06). S04-08 runs this script itself when the keystore is missing.

### 6.3 Build

```bash
bash scripts/build.sh
```

Runs `mvn -q -Dmaven.test.skip=true package` once (the first run needs internet access so Maven can download the pinned
dependencies; tests are neither compiled nor run, so a broken test never blocks the lab). Predicted: one `artefact ok:` line for
`backend/tracking-mvc/target/tracking-mvc-1.0.0.jar`, `backend/tracking-reactive/target/tracking-reactive-1.0.0.jar`,
`backend/courier-sim/target/classes` (main class `CourierSimMain`), `backend/lab-tools/target/classes` and the dependency jars
in `backend/lab-tools/target/lib/`, then `build complete`. Every script that needs a jar calls the build itself first (before any
timed window), so this step is only to see compile errors early. The Spring Boot 4 starter names, the grpc-java and protobuf
versions and the protobuf Maven plugin are UNVERIFIED (checks C-01, C-02).

### 6.4 Run the tests (optional, needs no running lab)

```bash
bash scripts/test.sh
bash scripts/test.sh --module core
```

Predicted counts (recounted by reading the sources): 330 declared `@Test` methods: `core` 95, `grpc-contract` 8, `tracking-mvc`
130 in 17 classes, `tracking-reactive` 49 in 7 classes, `courier-sim` 15, `lab-tools` 33. Executions: 330, all PREDICTED to pass,
none executed. The Spring tests start their own servers on ephemeral ports with a fake courier, so they collide with nothing.
Details: [docs/10-TESTING.md](docs/10-TESTING.md). Output is saved under `.run/results/`.

### 6.5 Start

```bash
bash scripts/start.sh --lab
```

`--lab` turns on the `/lab/**` endpoints that the scenarios and `seed.sh` use. Predicted output (the `[parcelpath]` lines go to
standard error; the process id and the order of the settings will differ; exact wording is UNVERIFIED):

```text
[parcelpath] effective runtime         = mvc-platform
[parcelpath] effective lab endpoints   = true
[parcelpath] effective heap            = 512m  (source: script default)
[parcelpath] effective tomcat threads  = application default (200)
[parcelpath] effective grpc / tls      = on / off
[parcelpath] effective unbounded ETA   = false
[parcelpath] effective courier delay   = 0 ms
[parcelpath] ignored inherited variables: none
[parcelpath] courier simulator ready: http://127.0.0.1:20405 (pid 12345, default delay 0 ms)
[parcelpath] pid 12346, log .run/logs/tracking.log, courier token file .run/courier-token (mode 600, never printed; delete .run with: bash scripts/reset.sh --yes)
started runtime=mvc-platform rest=http://127.0.0.1:20401 grpc=127.0.0.1:20402 tls=off courier=http://127.0.0.1:20405 lab=true
```

A new random courier token is generated at every start into `.run/courier-token` and handed to the JVM only through the
environment variable `PB_COURIER_TOKEN`; the TLS keystore password only through `PB_TLS_KEYSTORE_PASSWORD`. Neither is on a
command line or printed. The JVM starts with a cleaned environment (no ambient `SPRING_*`, `SERVER_*`, `PARCELPATH_*`, `PB_*`,
`JAVA_TOOL_OPTIONS`, `JDK_JAVA_OPTIONS`). Other start modes (all flags in [docs/07-CONFIGURATION.md](docs/07-CONFIGURATION.md)):

```bash
bash scripts/start.sh --runtime mvc-virtual --lab
bash scripts/start.sh --runtime reactive --lab
bash scripts/start.sh --lab --tls
bash scripts/start.sh --lab --tomcat-threads 20 --courier-delay-ms 500
bash scripts/start.sh --lab --unbounded-courier --courier-delay-ms 3000
```

`--unbounded-courier` is the flawed baseline and is refused without `--lab`; `--tls` is refused with `--runtime reactive`.

### 6.6 Seed

```bash
bash scripts/seed.sh
```

The fixture is created at every start. With lab mode on, `seed.sh` calls `POST /lab/reset` to re-create it without a restart
(forgetting every courier event). Predicted: `{"status":"reset","parcels":100,"events":383}`. Without lab mode it says that a
restart re-creates the fixture and exits 2.

### 6.7 Health

```bash
bash scripts/health.sh
```

Predicted (one key per line, then a final line):

```text
runtime=mvc-platform
rest=UP
grpc=UP
courier=UP
tls=off
HEALTHY
```

`grpc=` is a TCP connect to 20402 (known defect 19), `tls=UP` appears only with `--tls`. Exit status 0 when everything that runs
is UP, 1 when something is DOWN, 2 when nothing is started.

### 6.8 The first requests, by hand

```bash
curl -s -i "http://127.0.0.1:20401/api/v1/parcels/PP-000050/tracking"
curl -s "http://127.0.0.1:20401/api/v1/parcels/PP-000050/history?limit=20"
curl -s "http://127.0.0.1:20401/api/v1/parcels?status=IN_TRANSIT&limit=5"
curl -s -H 'X-Deadline-Ms: 500' "http://127.0.0.1:20401/api/v1/parcels/PP-000050/eta"
bash scripts/grpc.sh --method GetTracking --parcel PP-000050
```

Predicted: tracking answers 200 with `"status":"IN_TRANSIT"`, `"eventCount":45`, `"courierId":"CR-01"` and `Cache-Control: no-store`
(property order is the record order; Jackson 3 behaviour UNVERIFIED); history returns 20 items with `seq` 1..20 and a non-null
`nextCursor`; the list returns five items and a cursor; the ETA answers 200 with `"etaMinutes":35` (formula
`15 + (parcelIndex * 7) % 165`, so `15 + 350 % 165 = 35`) because the courier delay is 0; the gRPC call prints `grpc_status=OK`,
`error_code=`, a one-line `body=` equal in shape to the REST body and `result=done`. To post a courier event, the token is sent
through curl's stdin configuration, never on the command line (verify on the Mac):

```bash
curl -s -i -X POST -H 'Content-Type: application/json' --data '{"eventId":"demo-event-0001","status":"IN_TRANSIT","location":"Aster Hub","note":"manual test"}' -K - "http://127.0.0.1:20401/api/v1/parcels/PP-000030/events" < <(printf 'header = "X-Courier-Token: %s"\n' "$(cat .run/courier-token)")
```

Predicted: HTTP 201 with `"replayed":false`; the identical second call is HTTP 200 with `"replayed":true` and the event count does
not grow; the same `eventId` with another `location` is 409 `event_id_reused`. `PP-000030` is CREATED, so IN_TRANSIT may follow;
`seed.sh` restores it.

### 6.9 Scenarios

```bash
bash scripts/run-scenario.sh list
bash scripts/run-scenario.sh S04-01
bash scripts/run-scenario.sh all
```

See section 7. Stop everything when finished:

```bash
bash scripts/stop.sh
```

Predicted: SIGTERM, a bounded wait of 10 seconds, then SIGKILL, only for the pids recorded in `.run/` after confirming the process
is one of ours (jar name or `CourierSimMain`); never `pkill`. `bash scripts/stop.sh --keep-courier` stops only the tracking
runtime.

## 7. Scenarios

Twelve scripted scenarios. A scenario prints `PASS` and `FAIL` lines and a final line `scenario_result=PASS|FAIL|SKIPPED
assertions=N failed=M`; it exits 0 for PASS, 1 for FAIL and 2 when a precondition is missing (nothing asserted). A PASS means the
scripted assertions held on that run on that machine; it is never a performance claim: timings are REPORT ONLY wherever they depend
on scheduling. The assertion counts come from the scenario headers.

| ID | Title (from the scenario script header) | Assertions | Needs |
|---|---|---|---|
| S04-01 | REST and gRPC return the same tracking result | 11 | default runtime with `--lab` (gRPC exists only in `tracking-mvc`) |
| S04-02 | Invalid ids and payloads are rejected, on both protocols | 32 | default runtime, courier token (generated by `start.sh`) |
| S04-03 | Pagination walks a 45-event history without gaps or duplicates | 16 | `--lab`, any runtime (REST only) |
| S04-04 | Courier updates, transitions and duplicate suppression | 24 | default runtime with `--lab` (resets the fixture) |
| S04-05 | A delayed courier triggers a bounded timeout; the unbounded baseline hangs | 12 | restarts the app itself (default, then `--lab --unbounded-courier`), courier delay 3000 ms |
| S04-06 | Deadlines propagate and cancellation reaches the courier | 7 | default runtime with `--lab`, courier delay 3000 ms |
| S04-07 | Connection reuse: new connection per request vs keep-alive vs HTTP/2 | 8 | `--lab`, any runtime |
| S04-08 | Local TLS | 10 (+1 conditional) | runs `tls-setup.sh` when needed, restarts with `--lab --tls` |
| S04-09 | REST vs gRPC overhead | 9 | default runtime (`--lab` is fine) |
| S04-10 | Thread models under a slow courier: platform vs virtual vs WebFlux | 9 | restarts through the three runtimes, `--tomcat-threads 20`, courier delay 500 ms |
| S04-11 | Backward-compatible contract evolution | 8 (+1 conditional) | restarts into the reactive runtime and back; `--with-tests` only by running the script directly (known defect 20) |
| S04-12 | Courier outage and recovery | 12 | restarts the app itself |

Scenarios S04-01, S04-02, S04-04, S04-06 and S04-09 need the default runtime already running (`bash scripts/start.sh --lab`);
S04-03 and S04-07 work on any runtime; S04-05, S04-08, S04-10, S04-11 and S04-12 restart the application themselves and restore
the default (`bash scripts/start.sh --lab`) in their exit trap. `run-scenario.sh all` prepares each scenario itself and prints a
PASS / FAIL / SKIPPED table (a predicted last line of `failed=0` is a prediction, not a result; no scenario uses the SKIPPED
convention, known defect 21). Output is saved under `.run/results/`. Details, fault injection, expected evidence, recovery and
cleanup: [docs/09-SCENARIOS.md](docs/09-SCENARIOS.md); requirement-to-scenario map: [SCENARIO_COVERAGE.md](SCENARIO_COVERAGE.md).

Individual tools, for experiments outside the scenarios (every command is one `Cli`; output is one `key=value` per line ending in
`result=done`):

```bash
java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli parity --rest http://127.0.0.1:20401 --grpc 127.0.0.1:20402 --parcels 100
java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli connbench --mode h1-keepalive --base http://127.0.0.1:20401 --requests 200
java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli slowload --base http://127.0.0.1:20401 --requests 60 --concurrency 60 --deadline-ms 2000
java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli serbench --events 20
bash scripts/courier.sh delay 500
bash scripts/courier.sh stats
```

| Command | Purpose |
|---|---|
| `parity` | All parcels over REST and gRPC: `tracking_mismatches`, `history_mismatches`, `parity_ok` |
| `connbench` | Sequential GETs: `h1-new`, `h1-keepalive`, `h2c`, `tls-h1-new`, `tls-h1`, `tls-h2` (TLS modes need `--cacert`) |
| `grpcbench` | gRPC calls over one reused channel or a new channel per call |
| `serbench` | JSON versus Protobuf bytes (plain and gzip) and a timed encoding loop of one history page |
| `slowload` | N concurrent ETA calls: counts of 200, 504, 502, 503, client timeouts, percentiles |
| `abort` | Raw-socket REST clients that disconnect after X ms |
| `contract` | Consumer contract check against a running runtime, optional `--mutate` |
| `grpc-call` | One gRPC call with optional `--deadline-ms` and `--cancel-after-ms`; accepts any identifier-shaped `--parcel` so malformed ids can reach the server |

The tools refuse a target that is not `127.0.0.1` or `localhost`. `serbench`, `connbench` and `grpcbench` are simple timed loops,
not JMH (known defect 9).

## 8. How to read results

- A scenario PASS proves only what it asserts: a status, an error code, a count, a bound, an equality. It does not prove that the
  system is fast, safe or production ready.
- Timings are REPORT ONLY unless a scenario header says otherwise. The only timing assertions are generous bounds (for example
  the 504 within 1500 ms for a 500 ms budget, PREDICTED within budget plus 150 ms, check C-20; a baseline that must take at least
  2500 ms). On a laptop, loopback numbers are small and noisy.
- Never declare a winner in advance. The predicted directions are in the documents with their reasoning and with the
  condition that would make them wrong: for example Protobuf is PREDICTED smaller than JSON for the same page (asserted on bytes
  only), while latency and throughput of REST versus gRPC, of platform versus virtual threads versus WebFlux, are workload dependent
  and must be measured on your machine and written into the blank tables of [docs/11-PERFORMANCE.md](docs/11-PERFORMANCE.md).
- `distinctRemotePorts` is a proxy for the number of client connections, not a counter (known defect 8); `maxInFlight` and
  `distinctHandlerThreads` are counters of this process only.
- When a result disagrees with a prediction, the documents say what to check first (the check IDs C-01 .. C-20 in
  [docs/17-VERIFICATION.md](docs/17-VERIFICATION.md)) before blaming the code.

## 9. Safe handling of artefacts and the destructive reset

`.run/` holds the pid files, the per-start courier token (`.run/courier-token`, mode 600), the TLS material in `.run/tls/`
(keystore, password file, certificate; mode 700 and 600), logs and results. The TLS enabled flag file is `.run/tls-enabled`;
`.run/tls/` is only the keystore directory. The token and the keystore password are visible to the same OS user through
`ps eww` (the JVM environment) and the mode 600 files: acceptable for a local laboratory, wrong for production
([docs/12-SECURITY.md](docs/12-SECURITY.md), known defect 11). Heap dumps and Java Flight Recorder files, if you take them, may
contain the process environment and therefore the token. Treat `.run/` as sensitive; it is git-ignored together with `*.p12`,
`*.pem` and `*.pass`.

```bash
bash scripts/reset.sh --yes
```

The reset is destructive and opt-in: without `--yes` nothing happens. It stops the tracking runtime and the courier simulator, then
deletes only `<project>/.run` (after checking that it is a real directory, not a symbolic link, whose resolved path is exactly
`<project>/.run`). Sources and `target/` are untouched. There is no database and no container to clean up.

## 10. Repository map

```text
week-04/
  README.md                       this file
  SCENARIO_COVERAGE.md            requirement to scenario to test map for this week
  GENERATION_BRIEF.md             design contract and known-defects list for the generation tools and authors
  pom.xml                         Maven parent (Spring Boot 4.0.0, Java 21, grpc-java 1.71.0, protobuf-java 3.25.5; UNVERIFIED), six modules
  env.example                     template for .env (PARCELPATH_HEAP, PARCELPATH_TOMCAT_THREADS only; no secret)
  .gitignore, .gitattributes
  backend/
    core/                         com.senior.parcelpath.core: domain, api (DTOs, ErrorBody, Limits, RequestValidation), service
                                  (TrackingService, Fixture), deadline (DeadlineBudget), contract (ContractChecker, HttpContractSuite)
    grpc-contract/                src/main/proto/parcelpath/v1/parcel_tracking.proto and the generated stubs
    tracking-mvc/                 com.senior.parcelpath.mvc: api (controllers, filters, exception handler), config (properties, startup
                                  checks, TLS connector, gRPC lifecycle), courier (JDK HttpClient), grpc (service, mapper, errors), stats
    tracking-reactive/            com.senior.parcelpath.reactive: api (controllers, WebFilter, error handlers), config, courier (WebClient), stats
    courier-sim/                  com.senior.parcelpath.courier: CourierSimMain, CourierHandlers, CourierStats
    lab-tools/                    com.senior.parcelpath.lab: Cli and the eight commands, Args, Loopback, PemTrust, Percentiles, GrpcSupport
  contracts/                      consumer-v1-tracking.json, consumer-v1-history.json, openapi-v1.yaml, README.md
  scripts/                        lib, build, start, stop, health, seed, test, run-scenario, tls-setup, courier, grpc, reset (12 .sh files)
  scenarios/                      S04-01.sh .. S04-12.sh
  docs/                           22 documents (06a-06c are tool-generated listings) and adr/
  .run/                           created at run time: pids, mode, port, lab, tls-enabled, grpc, courier-token, logs/, results/, tls/ (git-ignored)
```

Build products used by the scripts: the two Spring Boot jars (`java -jar`), `backend/courier-sim/target/classes` and
`backend/lab-tools/target/classes` plus `backend/lab-tools/target/lib/*` (`java -cp`). Surefire passes `contracts/` to the tests as
the system property `parcelpath.contracts.dir`.

## 11. Documentation map

| Document | Contents |
|---|---|
| [docs/01-REQUIREMENTS.md](docs/01-REQUIREMENTS.md) | Actors, use cases, FR/NFR/INV/AC identifiers, acceptance matrix, assumptions, scope and exclusions, spec trace |
| [docs/02-SETUP.md](docs/02-SETUP.md) | macOS Apple Silicon setup, first build, every script with usage, the `.run/` layout, troubleshooting |
| [docs/03-ARCHITECTURE.md](docs/03-ARCHITECTURE.md) | Modules, runtimes, Mermaid request flows for REST, gRPC, ETA with the deadline budget, the TLS connector, the courier simulator, threading models |
| [docs/04-CONCEPTS.md](docs/04-CONCEPTS.md) | Study guide: REST versus gRPC, HTTP/1.1 versus HTTP/2 versus h2c, connection reuse, TLS and ALPN, Protobuf encoding, deadlines, thread models, keyset pagination, idempotency, schema evolution |
| [docs/05-NOTES.md](docs/05-NOTES.md) | Study notes, formulas, mental models, production checklist, anti-patterns, glossary |
| [docs/06-CODE-WALKTHROUGH.md](docs/06-CODE-WALKTHROUGH.md) | File-by-file and method-by-method explanation |
| [docs/06a-SOURCE-LISTING-MAIN.md](docs/06a-SOURCE-LISTING-MAIN.md) | Generated full listing of the main sources and resources |
| [docs/06b-SOURCE-LISTING-TEST.md](docs/06b-SOURCE-LISTING-TEST.md) | Generated full listing of the tests |
| [docs/06c-SOURCE-LISTING-SCRIPTS.md](docs/06c-SOURCE-LISTING-SCRIPTS.md) | Generated full listing of scripts, scenarios and contracts |
| [docs/07-CONFIGURATION.md](docs/07-CONFIGURATION.md) | Every property, environment variable and script option |
| [docs/08-RUNBOOK.md](docs/08-RUNBOOK.md) | Bootstrap, start order, readiness, logs, stop, reset, troubleshooting tree |
| [docs/09-SCENARIOS.md](docs/09-SCENARIOS.md) | S04-01 .. S04-12 in full |
| [docs/10-TESTING.md](docs/10-TESTING.md) | Every test class and test, determinism, limitations, pending tests |
| [docs/11-PERFORMANCE.md](docs/11-PERFORMANCE.md) | Workload assumptions, Little's law, load profiles, blank result templates |
| [docs/12-SECURITY.md](docs/12-SECURITY.md) | Threat model, trust boundaries, abuse cases, lab-only shortcuts, residual risks |
| [docs/13-QUESTIONS.md](docs/13-QUESTIONS.md) | Interview questions with answers and senior-architect defence questions |
| [docs/14-CLOUD-MAPPING.md](docs/14-CLOUD-MAPPING.md) | Production cloud services versus local substitutes |
| [docs/15-LEADERSHIP.md](docs/15-LEADERSHIP.md) | Stakeholders, ADR defence, delegation, risk register, estimation, incident communication |
| [docs/16-DAILY-LESSONS.md](docs/16-DAILY-LESSONS.md) | Six daily sessions, optional revision day, mastery rubric |
| [docs/17-VERIFICATION.md](docs/17-VERIFICATION.md) | Checks C-01 .. C-20, known defects and limitations (section 8), results template |
| [docs/18-TECHNOLOGY-COMPARISONS.md](docs/18-TECHNOLOGY-COMPARISONS.md) | REST versus gRPC, HTTP versions, thread models, JSON versus Protobuf, with predicted directions and blank tables |
| [docs/19-CAPACITY-PLANNING.md](docs/19-CAPACITY-PLANNING.md) | Traffic model, thread and connection budgets, scaling stages; see also [CAPACITY_MODEL](../00-foundation/CAPACITY_MODEL.md) |
| [docs/20-INCIDENTS-AND-RCA.md](docs/20-INCIDENTS-AND-RCA.md) | Scenario runbooks, decision trees, blameless postmortems |
| [docs/21-MIGRATION-AND-EVOLUTION.md](docs/21-MIGRATION-AND-EVOLUTION.md) | Triggers to evolve, compatibility, rollout, rollback, one executable drill |
| [docs/22-DECISION-DEFENSE.md](docs/22-DECISION-DEFENSE.md) | Stakeholder challenges, competing proposals, reversal conditions |
| [SCENARIO_COVERAGE.md](SCENARIO_COVERAGE.md) | Requirement to scenario to test map for this week |

Architecture decision records ([index](docs/adr/README.md)):

| ADR | Decision |
|---|---|
| [ADR-001](docs/adr/ADR-001-java-21-boot-4-mvc-default-with-webflux-variant.md) | Java 21 and Spring Boot 4 with Spring MVC as the default and a WebFlux variant |
| [ADR-002](docs/adr/ADR-002-in-memory-store-no-database.md) | In-memory store, no database |
| [ADR-003](docs/adr/ADR-003-rest-json-primary-contract.md) | REST with JSON as the primary contract |
| [ADR-004](docs/adr/ADR-004-grpc-protobuf-second-protocol.md) | gRPC with Protobuf as the second protocol |
| [ADR-005](docs/adr/ADR-005-grpc-java-and-protoc-maven-plugin-without-spring-grpc.md) | grpc-java and the protobuf Maven plugin, without Spring gRPC |
| [ADR-006](docs/adr/ADR-006-keyset-cursor-pagination.md) | Keyset cursor pagination |
| [ADR-007](docs/adr/ADR-007-uniform-error-model-and-input-validation.md) | Uniform error model and input validation |
| [ADR-008](docs/adr/ADR-008-deadline-header-and-timeout-budget.md) | Deadline header and timeout budget |
| [ADR-009](docs/adr/ADR-009-jdk-httpclient-and-webclient-for-courier-calls.md) | JDK HttpClient and WebClient for courier calls |
| [ADR-010](docs/adr/ADR-010-http2-and-connection-reuse-policy.md) | HTTP/2 and connection reuse policy |
| [ADR-011](docs/adr/ADR-011-local-tls-with-self-signed-keystore.md) | Local TLS with a self-signed keystore |
| [ADR-012](docs/adr/ADR-012-additive-only-evolution-with-consumer-contract-tests.md) | Additive-only evolution with consumer contract tests |
| [ADR-013](docs/adr/ADR-013-loopback-token-and-lab-endpoints.md) | Loopback binding, courier token and lab endpoints |
| [ADR-014](docs/adr/ADR-014-idempotent-courier-events-by-event-id.md) | Idempotent courier events by event id |
| [ADR-015](docs/adr/ADR-015-webflux-variant-for-nonblocking-courier-dependency.md) | WebFlux variant for a nonblocking courier dependency |
| [ADR-016](docs/adr/ADR-016-multi-module-maven-and-script-driven-runtime-modes.md) | Multi-module Maven and script-driven runtime modes |

The complete source, scripts, scenarios and tests are printed in the generated volumes 06a, 06b and 06c, linked from
[docs/06-CODE-WALKTHROUGH.md](docs/06-CODE-WALKTHROUGH.md).

## 12. Honest status and limitations

| Item | Status | Note |
|---|---|---|
| Source code (`backend/*/src/main`) | GENERATED / NOT EXECUTED | Never compiled. Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 / grpc-java API shapes are UNVERIFIED (checks C-01, C-02, C-03, C-05) |
| Tests (330 declared `@Test`; 330 executions PREDICTED to pass) | GENERATED / NOT EXECUTED | The totals are predictions; no test was compiled or run. Per module: core 95, grpc-contract 8, tracking-mvc 130, tracking-reactive 49, courier-sim 15, lab-tools 33 |
| Scripts (bash 3.2 style) | GENERATED / NOT EXECUTED | Never run, not even syntax-checked by a shell (check C-16) |
| Scenarios S04-01 .. S04-12 | GENERATED / NOT EXECUTED | All expectations are PREDICTIONS; timing bounds are generous and checked by C-20 |
| Maven resolution (Spring Boot 4.0.0, starters, grpc-java 1.71.0, protobuf 3.25.5, protobuf Maven plugin 3.3.0, protoc for macOS arm64) | UNVERIFIED | Checks C-01, C-02; a fallback plugin is described in `pom.xml` and in [17](docs/17-VERIFICATION.md) |
| h2c through `server.http2.enabled=true`, programmatic TLS connector with ALPN `h2` | UNVERIFIED | Checks C-04, C-05; Tomcat HTTP/2 limits are left at defaults (known defect 14) |
| keytool options, curl `--cacert`, `--http2`, `%{http_version}` on macOS | UNVERIFIED | Checks C-06, C-07 |
| `spring.threads.virtual.enabled` reaching Tomcat's executor; cancellation of `sendAsync`; WebFlux disconnect cancel | UNVERIFIED | Checks C-08, C-09, C-10, C-11, C-12 |
| Performance numbers | None exist | Every measurement table is blank; see [docs/11-PERFORMANCE.md](docs/11-PERFORMANCE.md) |
| Known OPEN limitations | OPEN | Items 1-23 of [17 section 8](docs/17-VERIFICATION.md): in-memory state, unauthenticated reads with sequential ids, one shared courier token, no gRPC/TLS in WebFlux, plaintext gRPC, 30-day self-signed certificate, MVC REST does not cancel on client disconnect (item 7), `distinctRemotePorts` is a proxy, microbenchmarks are not JMH, cursor limits, secrets visible through `ps eww`, strict reader makes request-side evolution non-additive, `/lab/**` has no token, HTTP/2 limits at defaults, the simulator ignores `X-Deadline-Ms`, Tomcat-level rejections use Boot's error body, 405 versus 404 on unknown POST paths, differing message texts, `health.sh` checks gRPC with a TCP connect, `--with-tests` cannot pass through `run-scenario.sh`, a missing tool exits 1 not 2, the contract suite assumes a fresh fixture, the reactive runtime also accepts UTF-16 and UTF-32 bodies |
| Review-round fixes | FIXED in the files, static reading only | Items 24-35 of [17 section 8](docs/17-VERIFICATION.md): TLS flag file `.run/tls-enabled`, `grpc-call` identifier-shaped ids and READY wait, environment scrub, dedicated WebClient pool of 512 connections, reactive parity fixes, counter ordering, S04-10 bound `max(4, CPU cores)`, `courier.cancelled` asserted only after an explicit cancel. Nothing was compiled or run after the fixes |
| Maven wrapper | Not generated | Generate on the Mac if you want one, see [docs/02-SETUP.md](docs/02-SETUP.md) |
| Not demonstrated | Out of scope | gRPC over TLS, mutual TLS, a real DNS lookup (everything is `127.0.0.1` or `localhost`), a reverse proxy or gateway, a service mesh, rate limiting, authentication of readers, durable storage, multiple instances |
| Documents (22 plus ADRs) | GENERATED | Static consistency review only |
| `.executed` marker | Absent | Create it only after your own runs, see [LOCAL_ENVIRONMENT](../00-foundation/LOCAL_ENVIRONMENT.md) |

Verification order and the results template: [docs/17-VERIFICATION.md](docs/17-VERIFICATION.md).
