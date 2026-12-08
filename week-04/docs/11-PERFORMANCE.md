# 11 - Performance

Status: GENERATED / NOT EXECUTED. Nothing in this document was measured. Every number is labelled PREDICTED (a direction or an order of magnitude derived from reading the code), ILLUSTRATIVE (arithmetic with invented inputs, to teach a formula), ESTIMATE, ASSUMPTION or UNVERIFIED. Every result table is BLANK on purpose: fill it only from a run on your own Mac, together with the machine notes of section 14. Commands that depend on macOS, on the JDK, on Maven resolution or on the behaviour of Spring Boot 4, Spring 7, Tomcat 11, Jackson 3 or grpc-java 1.71.0 are marked "verify on the Mac". No sentence here claims that REST or gRPC, platform or virtual threads, or WebFlux is faster in general: the only claims are about what each tool measures, which direction the reasoning predicts for THIS laboratory, and what result would contradict the prediction.

Related: [01-REQUIREMENTS.md](01-REQUIREMENTS.md), [04-CONCEPTS.md](04-CONCEPTS.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [08-RUNBOOK.md](08-RUNBOOK.md), [09-SCENARIOS.md](09-SCENARIOS.md) (S04-05, S04-07 to S04-10), [10-TESTING.md](10-TESTING.md), [12-SECURITY.md](12-SECURITY.md), [17-VERIFICATION.md](17-VERIFICATION.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md), [adr/ADR-004-grpc-protobuf-second-protocol.md](adr/ADR-004-grpc-protobuf-second-protocol.md), [adr/ADR-008-deadline-header-and-timeout-budget.md](adr/ADR-008-deadline-header-and-timeout-budget.md), [adr/ADR-010-http2-and-connection-reuse-policy.md](adr/ADR-010-http2-and-connection-reuse-policy.md), [adr/ADR-011-local-tls-with-self-signed-keystore.md](adr/ADR-011-local-tls-with-self-signed-keystore.md), [adr/ADR-015-webflux-variant-for-nonblocking-courier-dependency.md](adr/ADR-015-webflux-variant-for-nonblocking-courier-dependency.md). Known defects are cited only as "17 section 8 item N".

## 1. Purpose and what is deliberately not claimed

Week 04 is about the cost structure of one request: the connection (TCP and TLS set-up, HTTP/1.1 versus HTTP/2), the encoding (JSON versus Protobuf), the waiting (a slow dependency and the thread that waits for it) and the bound on that waiting (a deadline budget). The laboratory lets you put numbers next to each of those, on one machine, with every actor on 127.0.0.1.

What these experiments can show:

- how the measured number moves when ONE factor changes (connection reuse on or off, TLS on or off, thread model, deadline bound or no bound);
- whether the direction matches the prediction written BEFORE the run;
- where a limit appears (ports, threads, in-flight requests) and which counter reveals it.

What they cannot show, and what this document refuses to claim:

- a verdict that one protocol or runtime "is faster": the loopback has no latency, no loss, no middlebox and no real client population; the server, the client tool and the fake courier share one CPU, one memory bus and one JVM-heavy laptop;
- production capacity: the data set is 100 parcels in memory, there is no database, no disk, no network and no authentication cost beyond one token compare (see [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) for the structure of a real sizing and [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md));
- any statement about percentiles beyond what a few hundred samples support (17 section 8 item 9);
- anything about Boot 4, Tomcat 11 or grpc-java behaviour that was not run (checks C-01 to C-20 of [17-VERIFICATION.md](17-VERIFICATION.md)).

Tests ([10-TESTING.md](10-TESTING.md)) never assert throughput or percentiles; scenarios S04-07 to S04-10 print durations as REPORT ONLY. This document is the only place where the numbers are meant to be read, and only after they exist.

## 2. Workload assumptions

| ID | Assumption | Value | Where it comes from |
|---|---|---|---|
| A-01 | Data set | 100 parcels, 383 events, `PP-000050` with 45 events | fixture ([01-REQUIREMENTS.md](01-REQUIREMENTS.md)) |
| A-02 | Hot read | `GET /api/v1/parcels/PP-000001/tracking` for `connbench` and `grpcbench` (`GetTracking`) | tool default `--parcel PP-000001` |
| A-03 | Slow call | `GET /api/v1/parcels/PP-000050/eta` for `slowload` and `abort` | tool default `--parcel PP-000050` |
| A-04 | Courier latency | set by `--courier-delay-ms` (0 to 10000) or `bash scripts/courier.sh delay N`; the simulator sleeps at least that long and ignores `X-Deadline-Ms` (17 section 8 item 15) | simulator |
| A-05 | Client model | `slowload` is a CLOSED model: C workers, each sends its next request when the previous one returns | tool |
| A-06 | Message sizes | a tracking reply is a few hundred bytes of JSON; a 20-event history page is about 2.4 KB of JSON | ESTIMATE, to be read from `serbench` |
| A-07 | Host | one Apple-silicon Mac (assumed M1 class), no other heavy process, power adapter connected, display sleep disabled | ASSUMPTION; record the real one in section 14 |
| A-08 | Heap | default of `start.sh` unless `--heap 512m` is given | `start.sh` |
| A-09 | Loopback | all traffic on 127.0.0.1; no NIC, no packet loss, round trip below a millisecond | design rule |

The ETA path is the interesting one for capacity because it is the only call that waits on another process. Tracking, history and list are CPU-only memory reads.

## 3. Metrics and where each is read

| Metric | Source | Key or command | Notes |
|---|---|---|---|
| p50, p95, p99 latency (ms) | `slowload`, `connbench`, `grpcbench` | `p50_ms`, `p95_ms`, `p99_ms` | nearest-rank on the sample set; few samples make p99 equal to the maximum |
| maximum latency | `slowload` | `max_ms` | |
| wall time | all three | `elapsed_ms` | measured with `System.nanoTime` around the whole run, including the first connection |
| throughput | `connbench`, `grpcbench` | `throughput_per_s` | requests divided by wall time, closed loop of one client |
| outcome classes | `slowload` | `ok_200`, `deadline_504`, `unavailable_502`, `busy_503`, `other`, `errors`, `client_timeouts` | a run with errors is not a performance result, it is a failure to investigate |
| HTTP version actually used | `connbench` | `http_version_seen` | the proof that h2c or ALPN worked; read it before reading any time |
| in-flight peak | server | `requests.maxInFlight` in `GET /lab/stats?format=flat` | needs `--lab` |
| handler threads | server | `threads.distinctHandlerThreads`, `threads.virtualHandlerThreads` | needs `--lab` |
| distinct client ports | server | `connections.distinctRemotePorts` | a proxy for connections, not a counter (17 section 8 item 8) |
| courier outcomes | server | `courier.ok`, `courier.timeouts`, `courier.cancelled`, `courier.unavailable` | |
| courier side | simulator | `bash scripts/courier.sh stats`: `requests`, `completed`, `aborted`, `inFlight`, `maxInFlight` | how many calls the dependency really received |
| message size | `serbench` | `json_bytes`, `protobuf_bytes`, `json_gzip_bytes`, `protobuf_gzip_bytes` | exact byte counts, deterministic |
| encode cost | `serbench` | `json_ns_per_op`, `protobuf_ns_per_op` | indicative only |
| process CPU and memory | macOS | `top -pid <pid> -stats pid,cpu,mem` or Activity Monitor | verify on the Mac; the pid is in `.run/` (see [08-RUNBOOK.md](08-RUNBOOK.md)) |

Quote paths with spaces. Working directory for every command in this document: `week-04`. Read the lab statistics without a secret: the `/lab/**` endpoints have no token and answer only on loopback with lab mode on.

```bash
# working directory: week-04
# a shell function so the java command is typed once (the quoted classpath contains a glob that java expands itself)
lab() { java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli "$@"; }
curl -s "http://127.0.0.1:20401/lab/stats?format=flat"      # server counters, lab mode on (bash scripts/start.sh --lab)
bash scripts/courier.sh stats                              # what the dependency saw
```

The tools build first when needed through `scripts/lib.sh` `run_lab`; calling the class directly as above needs `bash scripts/build.sh` once (verify on the Mac: Maven resolution, check C-01).

## 4. Little's law, with the lab's numbers (ILLUSTRATIVE)

Little's law: L = lambda x W, where L is the average number of requests inside the system, lambda the arrival rate and W the average time each spends inside. It holds for any stable system and needs no assumption about distributions. For a service that waits on a dependency W is mostly the dependency's latency, so L is mostly requests parked on a thread.

| Case | lambda | W | L = lambda x W | Reading |
|---|---|---|---|---|
| ILLUSTRATIVE, ETA, courier 500 ms | 40 req/s | 0.5 s | 20 | 20 requests are always inside the handler: the Tomcat pool of 20 threads (S04-10 setting `--tomcat-threads 20`) is exactly full |
| ILLUSTRATIVE, same pool, arrival 100 req/s | 100 req/s | 0.5 s needed | 50 wanted, 20 available | the pool caps throughput at 20 / 0.5 = 40 req/s; the other 60 req/s queue in the accept backlog and wait |
| ILLUSTRATIVE, default pool 200 threads | cap 400 req/s | 0.5 s | 200 | the ceiling is 200 / 0.5 = 400 req/s before the pool, not the CPU, is spent |
| ILLUSTRATIVE, courier 3 s, deadline 1 s (default budget) | 40 req/s | 1.0 s (bounded) | 40 | with a bound W cannot exceed the budget; without it W would be 3 s and L would be 120 |
| ILLUSTRATIVE, `slowload --requests 60 --concurrency 60`, 20 threads | closed, 60 callers | about 0.5 s service | 60 callers, 20 served at a time | 60 / 20 = 3 waves of 0.5 s, so about 1.5 s wall time (the S04-10 header says "elapsed about 1.5 to 2 s") |
| ILLUSTRATIVE, same load on virtual threads or WebFlux | closed, 60 callers | about 0.5 s | up to 60 in flight | one wave: about 0.5 s plus overheads (S04-10 header: "about 0.6 to 1 s") |

Rules of thumb to carry out of the table, all ILLUSTRATIVE:

- threads needed = arrival rate x time per request: size a pool from the dependency's latency, not from the CPU count;
- a thread pool that is smaller than L turns a slow dependency into a queue in front of every endpoint that shares the pool;
- a deadline bounds W, therefore bounds L, therefore bounds the memory and threads a stuck dependency can pin;
- virtual threads and non-blocking clients make a waiting request cheap, but they do not add capacity to the dependency: the courier still receives all 60 calls (S04-10 prints that sentence on purpose) and, if it can only serve 20 at a time, W grows for everyone.

Deadline arithmetic (ILLUSTRATIVE, from the code as read): a request with `X-Deadline-Ms: 300` has a 300 ms budget that starts when the handler starts. The courier call timeout is `max(1, remaining - 50)` ms, about 250 ms, with a 200 ms connect timeout. The MVC handler waits `courierTimeoutMs + 25` ms, about 275 ms, for its own future. Expect the 504 to arrive at roughly the budget minus a few tens of milliseconds, never much later; `EtaTimeoutTest` asserts only "under 900 ms" for this case (section 7 of [10-TESTING.md](10-TESTING.md)).

## 5. Open versus closed load, and coordinated omission

`slowload` is a closed model: it starts C worker threads (C up to 2000; one platform `Thread` per worker, read from `SlowLoadCommand`), and each worker sends its next request only when the previous one has finished. Consequences:

1. When the server slows down, the clients slow down with it, so the offered load falls exactly when it should rise. A closed run therefore UNDERSTATES the latency a fixed arrival rate (an open model, like real users) would see, and the tail percentiles are the most affected. This is coordinated omission: the samples that never got taken (the requests that WOULD have been sent during the stall) are missing from the percentile.
2. A closed run is good at one question: "how many requests are in flight when C callers push as hard as they can", which is what S04-10 needs. It is not a model of users arriving at a rate.
3. For this lab the remedy is only to name the limitation: report the concurrency C next to every percentile, never say "the service handles N req/s at p99 X ms", and treat any p99 from fewer than about 1000 samples as the maximum.

`connbench` and `grpcbench` are closed loops of ONE client sending one request at a time. Their throughput is 1 / mean latency by construction and says nothing about how many clients the server can serve; they measure the cost of setting up and using a connection, not capacity.

## 6. Laptop limits, warm-up, GC and clocks

Applies to every number in this document (17 section 8 item 9: the tools are simple timed loops, not JMH).

- JIT warm-up: the JVM interprets and compiles lazily. `connbench` and `grpcbench` send 10 warm-up requests that are not counted, `serbench` runs a warm-up loop, but the server's own hot paths (Tomcat, Jackson 3, the service code) are not warmed except by earlier traffic. Run each experiment at least three times and discard the first when it is clearly slower. ESTIMATE: tens of requests are enough for the common path, thousands for the slowest tiers of the JIT; use the repeated runs to see convergence.
- Garbage collection: young collections of a few milliseconds can fall inside a timed window and appear as a p99 or a maximum. Do not compare a maximum across runs; compare medians first, then tails.
- Clock: `System.nanoTime` is monotonic with a resolution far below a microsecond on macOS (verify on the Mac), but a loop that takes 50 microseconds per iteration is dominated by the cost of the call itself; `serbench` divides total time by iterations and so reports a mean, with no distribution.
- Dead-code elimination and allocation: a serialisation loop whose result is unused can be optimised away by the JIT. `serbench` keeps the results (it reads the byte lengths), but this is a safeguard of a simple tool, not a JMH guarantee; the `note=microbenchmark_not_JMH_indicative_only` line is printed for that reason.
- Thermal and power: a laptop on battery or hot may throttle within minutes; an M-series efficiency core runs the same thread slower than a performance core, and the operating system decides which one you get. Run on power, note the temperature state, and put the three repetitions in separate minutes.
- Shared CPU: the load tool, the application, the courier simulator, Maven, the IDE and the browser compete. Close everything else and do not run `scripts/test.sh` at the same time ([10-TESTING.md](10-TESTING.md), section 3).
- Loopback is not a network: it has no propagation delay, no congestion control cost to speak of and no packet loss, so anything that depends on those (the benefit of HTTP/2 over lossy links, the real cost of a TLS round trip, TCP slow start) is under-represented or invisible. Mark every loopback result "LOOPBACK ONLY".
- Ephemeral port exhaustion: a client that opens a new connection per request consumes a source port per connection, held after close in TIME_WAIT by whichever side closes first. ASSUMPTION, verify on the Mac (`sysctl net.inet.ip.portrange.first net.inet.ip.portrange.last net.inet.tcp.msl`): the default dynamic range is 49152 to 65535, that is 16384 ports, and a hold time of about 30 s, which gives 16384 / 30 = about 546 new connections per second before the client runs out. Keep `connbench --mode h1-new` and `tls-h1-new` at the documented request counts; do not raise them to the 100000 maximum without checking.

## 7. How each tool works (read from the code)

| Tool | What one iteration does | Warm-up | Output keys | Limits |
|---|---|---|---|---|
| `connbench --mode M --base URL [--requests 200] [--cacert PEM] [--parcel ID]` | one tracking GET. Modes: `h1-new` (new connection per request, `Connection: close`), `h1-keepalive` (one HTTP/1.1 client, reused connection), `h2c` (HTTP/2 over cleartext, requested by the client), `tls-h1-new`, `tls-h1` (HTTPS, HTTP/1.1, new or reused), `tls-h2` (HTTPS with ALPN `h2`) | 10 requests, not counted | `mode requests ok errors http_version_seen elapsed_ms p50_ms p95_ms p99_ms throughput_per_s` | one thread; `--requests` 1 to 100000; TLS modes need an `https://` base and a readable `--cacert`, cleartext modes an `http://` base; loopback hosts only |
| `grpcbench --target HOST:PORT --mode reuse\|new-channel [--requests 200]` | one `GetTracking` call. `reuse` keeps one channel, `new-channel` builds and shuts down a channel per call | 10 calls, not counted | `mode requests ok errors elapsed_ms p50_ms p95_ms p99_ms throughput_per_s` | one thread; each call has a 5 s deadline; plaintext only (17 section 8 item 5) |
| `serbench [--events 20] [--iterations 20000]` | encodes one history page of N events as JSON (Jackson 3 record writer) and as the protobuf message, repeatedly; also gzips each once | yes, a warm-up loop (UNVERIFIED how long) | `events json_bytes protobuf_bytes json_gzip_bytes protobuf_gzip_bytes json_ns_per_op protobuf_ns_per_op iterations note` | no server involved; measures encoding only, no decoding, no network, no allocation profile; `--iterations` up to 5,000,000 |
| `slowload --base URL --requests N --concurrency C [--deadline-ms D] [--parcel ID] [--client-timeout-ms 8000]` | ETA GET with `X-Deadline-Ms: D` when given, through one shared JDK client with a per-request timeout | none | `requests ok_200 deadline_504 unavailable_502 busy_503 other errors client_timeouts p50_ms p95_ms p99_ms max_ms elapsed_ms` | closed model; `--concurrency` up to 2000; the 8000 ms client timeout is longer than any server bound, so a stuck server shows as `client_timeouts` |
| `abort --base URL --requests K --abort-after-ms X [--deadline-ms D]` | K raw sockets send an ETA request and close it without reading after X ms | none | `requests aborted` | used with the server and courier counters to see whether a disconnect reaches the dependency |

All tools print only `key=value` lines on standard output and end with `result=done`; errors go to standard error and a usage error exits 2.

## 8. Experiments

Before each experiment write your PREDICTION in the table of its section, run, then fill the result next to it. A result that contradicts the prediction is the useful outcome: use the "would be wrong when" column, then check the diagnostic hypotheses before you change anything. Always reset counters between runs (`curl -s -X POST http://127.0.0.1:20401/lab/stats/reset`, `bash scripts/courier.sh reset`) and start from a fresh runtime (`bash scripts/stop.sh`, then the start command shown).

Common start (cleartext, mvc-platform, lab mode on, courier delay 0):

```bash
# working directory: week-04
bash scripts/start.sh --lab
bash scripts/health.sh
```

```mermaid
flowchart LR
  T["Lab tool (client, one JVM)"] --> A["ParcelPath runtime on 127.0.0.1"]
  A -->|"ETA only"| C["Courier simulator (SIMULATED dependency, 127.0.0.1:20405)"]
  T -. "reads counters" .-> S["/lab/stats and /courier/stats"]
  A --- S
```

The diagram shows the only path under test: the tool, the runtime and (for ETA) the simulated courier. The courier is a program of this lab, not a real carrier system (17 section 8 item 15).

### E-01 Connection reuse: HTTP/1.1 new connection versus keep-alive versus h2c

Question: how much of a small request's cost is connection set-up? Related: S04-07, ADR-010.

```bash
# working directory: week-04 (runtime started with: bash scripts/start.sh --lab)
lab connbench --mode h1-new       --base http://127.0.0.1:20401 --requests 200
lab connbench --mode h1-keepalive --base http://127.0.0.1:20401 --requests 200
lab connbench --mode h2c          --base http://127.0.0.1:20401 --requests 200
curl -s "http://127.0.0.1:20401/lab/stats?format=flat" | grep connections
```

PREDICTED direction (reasoning, not a measurement): keep-alive finishes with a lower median than a new connection per request, because the new-connection mode adds a TCP three-way handshake and a socket close per call; on loopback the handshake is tens of microseconds, so the gap is a fraction of a millisecond per request and may be small relative to the variance. The reused-connection modes should show about 1 distinct remote port (the test `ConnectionReuseTest` allows 2); `h1-new` about as many ports as requests. h2c should look like keep-alive: one connection, `http_version_seen=HTTP/2` if the upgrade or prior-knowledge request worked.

Would be wrong when: `http_version_seen` for the h2c mode is `HTTP/1.1` (the client never upgraded: the number then measures HTTP/1.1 and must not be reported as h2c; 17 section 8 item 14, check C-04); the new-connection mode is not slower (the cost is below the noise: raise `--requests`, repeat three times, compare medians, do not claim a difference you cannot reproduce); ports are reused, so the distinct count is below the request count (17 section 8 item 8).

| Mode | requests | ok | errors | http_version_seen | p50_ms | p95_ms | p99_ms | throughput_per_s | distinct remote ports | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| h1-new | | | | | | | | | | |
| h1-keepalive | | | | | | | | | | |
| h2c | | | | | | | | | | |

### E-02 TLS: handshake cost and how reuse amortises it

Question: how much does TLS add, and how much of it disappears when the connection is reused? Related: S04-08, ADR-011.

```bash
# working directory: week-04
bash scripts/tls-setup.sh                       # creates .run/tls/ (keystore, PEM); the keystore password stays in a mode 600 file
bash scripts/stop.sh
bash scripts/start.sh --lab --tls
lab connbench --mode tls-h1-new --base https://127.0.0.1:20403 --cacert ".run/tls/parcelpath-localhost.pem" --requests 100
lab connbench --mode tls-h1     --base https://127.0.0.1:20403 --cacert ".run/tls/parcelpath-localhost.pem" --requests 100
lab connbench --mode tls-h2     --base https://127.0.0.1:20403 --cacert ".run/tls/parcelpath-localhost.pem" --requests 100
```

The password is never passed on a command line here: `tls-setup.sh` and `start.sh` read it from the file. Use `https://127.0.0.1:20403` because the certificate carries an IP subject alternative name and `localhost` may resolve to `::1` while the connector listens on IPv4 only (verify on the Mac; the keytool options that create the certificate are check C-06 in [17-VERIFICATION.md](17-VERIFICATION.md)).

PREDICTED direction: a full TLS handshake per request (`tls-h1-new`) is the slowest of all modes in this document because it adds key exchange and certificate verification to the TCP set-up; `tls-h1` and `tls-h2` reuse one connection and pay the handshake once, so their per-request cost approaches the cleartext keep-alive cost plus the record encryption cost, which is small on hardware AES. ASSUMPTION, ILLUSTRATIVE: a TLS 1.3 handshake with an RSA or EC certificate costs on the order of 1 ms of CPU on this machine class; 100 requests then add about 100 ms for `tls-h1-new` and about 1 ms for the reused modes. `http_version_seen` for `tls-h2` should be `HTTP/2` (ALPN negotiated; check C-05 UNVERIFIED).

Would be wrong when: the JDK client resumes TLS sessions, so a "new connection" does not pay the full handshake (session resumption can make `tls-h1-new` cheaper than the arithmetic says: record whether the JDK reuses sessions; verify on the Mac); `tls-h2` reports `HTTP/1.1` (ALPN failed: do not report it as HTTP/2); the difference between `tls-h1` and cleartext `h1-keepalive` is within the noise (then say "not distinguishable", not "TLS is free").

| Mode | requests | ok | errors | http_version_seen | p50_ms | p95_ms | p99_ms | throughput_per_s | Notes |
|---|---|---|---|---|---|---|---|---|---|
| tls-h1-new | | | | | | | | | |
| tls-h1 | | | | | | | | | |
| tls-h2 | | | | | | | | | |

The lab certificate is self-signed and trusted only by passing the PEM (17 section 8 item 6); no experiment here says anything about certificate-authority validation, revocation or OCSP cost.

### E-03 gRPC channel reuse versus a channel per call, and against REST keep-alive

Question: is the cost of a call dominated by the call or by the channel? Related: S04-09, ADR-004.

```bash
# working directory: week-04 (cleartext runtime, gRPC on 127.0.0.1:20402)
bash scripts/stop.sh && bash scripts/start.sh --lab
lab grpcbench --target 127.0.0.1:20402 --mode reuse       --requests 200
lab grpcbench --target 127.0.0.1:20402 --mode new-channel --requests 200
lab connbench --mode h1-keepalive --base http://127.0.0.1:20401 --requests 200
```

PREDICTED direction: a channel per call is clearly slower than a reused channel, because each call then adds a TCP connect, the HTTP/2 preface and settings exchange and the channel start-up (thread pool and name resolver creation inside grpc-java); the effect is larger than for HTTP/1.1 connection reuse because a channel is heavier than a socket. Comparing the reused channel with REST keep-alive on the same request is NOT a protocol verdict: the two clients are different libraries (grpc-java and the JDK `HttpClient`), the gRPC reply carries a binary message and the REST reply JSON text, and both are warm after different warm-up work. State the three numbers, state the confounders, draw no winner.

Would be wrong when: the order of the two gRPC modes reverses (an error in the run: check `errors`, the JVM did not warm up, or the `new-channel` path reuses a cached resolver); any `errors` greater than 0 (a 5 s deadline was hit: check the runtime log in `.run/logs/`).

| Run | requests | ok | errors | p50_ms | p95_ms | p99_ms | throughput_per_s | Notes (client library, warm-up) |
|---|---|---|---|---|---|---|---|---|
| grpc reuse | | | | | | | | |
| grpc new-channel | | | | | | | | |
| REST h1-keepalive (same parcel) | | | | | | | | |

### E-04 Encoding size and cost: JSON versus Protobuf

Question: what does the schema and the binary form save, and what does it cost to encode? Related: S04-09, ADR-003, ADR-004.

```bash
# working directory: week-04 (no runtime needed)
lab serbench --events 1
lab serbench --events 20
lab serbench --events 100 --iterations 20000
```

PREDICTED direction (sizes are deterministic, times are not): for the same history page the Protobuf message has fewer bytes than the JSON text, because it replaces property names and quotes by numeric field tags and stores enumerations and integers as varints; ESTIMATE from reading the two encodings, ILLUSTRATIVE: about 2.4 KB of JSON against about 1.13 KB of Protobuf for 20 events, a ratio near 2, whose exact value `serbench` prints. After gzip the gap narrows, because compression removes the repeated property names that cause most of the difference, so `json_gzip_bytes` should be much closer to `protobuf_gzip_bytes` than the raw sizes are. Encode time per operation: the sign of the difference is not predicted; Protobuf encoding avoids number-to-text conversion but the JSON path is a mature, heavily optimised writer, and the measured time depends on the warm-up state. `SerBenchTest` asserts only that Protobuf is smaller than JSON and that the keys are printed.

Would be wrong when: the size ratio is far from 2 for a long page (the event text fields, not the property names, dominate; the gain is then smaller); the Protobuf time is larger than the JSON time and does not flip over three runs (a legitimate result, not a bug: write it down as such); two runs with different `--iterations` give very different `ns_per_op` (warm-up not finished).

| events | json_bytes | protobuf_bytes | json_gzip_bytes | protobuf_gzip_bytes | json_ns_per_op | protobuf_ns_per_op | iterations | Notes |
|---|---|---|---|---|---|---|---|---|
| 1 | | | | | | | | |
| 20 | | | | | | | | |
| 100 | | | | | | | | |

### E-05 Deadline budget versus an unbounded courier call

Question: what does a bound on waiting buy when the dependency is slow? Related: S04-05, ADR-008.

```bash
# working directory: week-04
bash scripts/stop.sh && bash scripts/start.sh --lab --courier-delay-ms 3000
lab slowload --base http://127.0.0.1:20401 --requests 40 --concurrency 20 --deadline-ms 300
bash scripts/stop.sh && bash scripts/start.sh --lab --unbounded-courier --courier-delay-ms 3000
lab slowload --base http://127.0.0.1:20401 --requests 40 --concurrency 20 --deadline-ms 300
```

The second start is the deliberately flawed lab baseline: it needs `--lab` and is refused otherwise, so it cannot be enabled by accident (ADR-013).

PREDICTED direction: with the budget, every request answers 504 `deadline_exceeded` at about the deadline (the courier is given `max(1, remaining - 50)` ms), so the median is a few hundred milliseconds and `deadline_504` equals the request count; with the unbounded baseline the header is ignored and each request waits for the courier, about 3000 ms, so the median is about the courier delay plus queueing and `ok_200` equals the request count. With 20 concurrent callers and the default 200 Tomcat threads nothing queues in either case, so the difference is the bound itself, not a thread shortage. To see the thread effect, repeat with `--tomcat-threads 20 --concurrency 60` and compare the p95 and `elapsed_ms`.

Would be wrong when: `deadline_504` is less than the request count with the bound in place (some courier calls returned inside the budget: the courier delay was not applied, check `bash scripts/courier.sh stats`); the unbounded run shows 504 (the baseline did not start: check `/lab/config`); `client_timeouts` is greater than 0 (the 8000 ms client timeout fired: the server held requests longer than any intended bound).

| Variant | requests | concurrency | ok_200 | deadline_504 | other, errors, client_timeouts | p50_ms | p95_ms | max_ms | elapsed_ms | courier requests | courier aborted | Notes |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| budget 300 ms, courier 3000 ms | | | | | | | | | | | | |
| unbounded, courier 3000 ms | | | | | | | | | | | | |

### E-06 Thread models under a slow courier: platform, virtual, WebFlux

Question: where does waiting live, and what does it cost? Related: S04-10, ADR-015. S04-10 automates exactly this and asserts only the deterministic parts (200 for all 60, thread-count bounds).

```bash
# working directory: week-04 (three starts; the courier delay is 500 ms each time)
bash scripts/stop.sh && bash scripts/start.sh --lab --tomcat-threads 20 --courier-delay-ms 500
curl -s -X POST http://127.0.0.1:20401/lab/stats/reset
lab slowload --base http://127.0.0.1:20401 --requests 60 --concurrency 60 --deadline-ms 2000
curl -s "http://127.0.0.1:20401/lab/stats?format=flat" | grep -E "maxInFlight|HandlerThreads"
# repeat with:  --runtime mvc-virtual --tomcat-threads 20   and   --runtime reactive   (REST on 20404, no Tomcat flag)
bash scripts/start.sh --lab        # restore the default runtime at the end
```

For the reactive runtime the REST port is 20404: read the base URL printed by `start.sh` or `bash scripts/health.sh` instead of assuming 20401 (verify on the Mac).

PREDICTED direction (S04-10 header, same reasoning as section 4): platform threads: at most 20 requests in the handler at once, `maxInFlight` about 20, three waves of 500 ms, `elapsed_ms` about 1500 to 2000, up to 20 distinct handler threads. Virtual threads: `maxInFlight` about 60, `elapsed_ms` about 600 to 1000, `virtualHandlerThreads` at least 1 and the distinct count approaching one per request. WebFlux: `maxInFlight` about 60, `elapsed_ms` about 600 to 1000, a handful of event-loop threads (about the number of CPU cores, bounded by `max(4, cores)`). In all three the courier receives 60 calls: none of the models adds capacity behind the slow dependency. This is a statement about WAITING, not a ranking: for a CPU-bound handler the three would converge to the cores of the machine, and WebFlux would add the cost of the reactive programming model; this experiment cannot show that.

Would be wrong when: platform elapsed is about 500 ms (the 20-thread flag was not applied: read `tomcatMaxThreads` in `/lab/config`); virtual elapsed is about 1500 ms or `virtualHandlerThreads` is 0 (the property did not switch Tomcat's executor: check C-08, which depends on Boot 4 and Tomcat 11); reactive distinct threads above the core count or an elapsed time of about 1500 ms (something blocks an event-loop thread); `busy_503` greater than 0 (the accept queue overflowed, not expected at 60); results that differ strongly between the first and third repetition (warm-up).

| Runtime | ok_200 | errors | p50_ms | p95_ms | elapsed_ms | maxInFlight | distinctHandlerThreads | virtualHandlerThreads | courier requests | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| mvc-platform (20 threads) | | | | | | | | | | |
| mvc-virtual | | | | | | | | | | |
| reactive | | | | | | | | | | |

Optional second pass for the dependency's own limit: run the same three with `--courier-delay-ms 500` and a simulator that serves fewer than 60 at once. The simulator in this lab has no concurrency limit (`maxInFlight` can reach 60), so this pass needs a change of the simulator and is listed in section 10 as pending.

### E-07 Cancellation: does a disconnect reach the dependency?

Question: when the client gives up, does the server stop the work it started? Related: S04-06, 17 section 8 item 7.

```bash
# working directory: week-04
bash scripts/stop.sh && bash scripts/start.sh --lab --courier-delay-ms 2000
bash scripts/courier.sh reset ; curl -s -X POST http://127.0.0.1:20401/lab/stats/reset
lab abort --base http://127.0.0.1:20401 --requests 20 --abort-after-ms 300 --deadline-ms 5000
sleep 3
bash scripts/courier.sh stats
curl -s "http://127.0.0.1:20401/lab/stats?format=flat" | grep courier
# then the gRPC variant (explicit cancel) and the reactive runtime for comparison
lab grpc-call --target 127.0.0.1:20402 --method GetEta --parcel PP-000050 --cancel-after-ms 300
```

PREDICTED direction: on the MVC REST path a client disconnect is not propagated to the courier call (17 section 8 item 7): the handler thread keeps waiting until the courier answers or the budget ends, so the simulator reports `requests` 20, `completed` about 20 and `aborted` near 0, with the handler threads busy for about the courier delay although nobody reads the answers. gRPC and WebFlux do cancel: the explicit gRPC cancel is counted as `courier.cancelled` and the simulator sees an abort; a deadline instead ends as a courier timeout about 50 ms before the context deadline (17 section 8 items 30 and 35). The measurable cost of the missing cancellation is time during which threads and a connection stay occupied by work nobody wants: Little's law with the useful fraction of W reduced to zero.

Would be wrong when: MVC shows `aborted` greater than 0 (a later change made it cancel: update item 7, and `RestDisconnectIsNotCancelledTest` fails on purpose); the gRPC variant shows neither `cancelled` nor an abort (check C-10 for grpc-java 1.71.0, check C-12 for WebFlux: the cancellation semantics were not run).

| Path | requests | courier requests | completed | aborted | courier.cancelled | courier.timeouts | Notes |
|---|---|---|---|---|---|---|---|
| mvc REST (abort 300 ms) | | | | | | | |
| reactive REST (abort 300 ms) | | | | | | | |
| gRPC explicit cancel | | | | | | | |
| gRPC deadline | | | | | | | |

### E-08 Isolation: does a stuck ETA path slow the cheap endpoints?

Question: do requests that need the slow courier harm requests that do not? Related: `EtaTimeoutTest.trackingStaysFastWhileAnEtaCallIsStuck`, S04-05.

```bash
# working directory: week-04 (two terminals; reuse the Section 8 start with a 20 thread pool)
bash scripts/stop.sh && bash scripts/start.sh --lab --tomcat-threads 20 --courier-delay-ms 3000
# terminal 1: fill the pool with waiting ETA calls
lab slowload --base http://127.0.0.1:20401 --requests 200 --concurrency 100 --deadline-ms 5000
# terminal 2, while terminal 1 runs: cheap endpoint latency
lab connbench --mode h1-keepalive --base http://127.0.0.1:20401 --requests 100
```

PREDICTED direction: with fewer worker threads than waiting ETA calls (20 threads, 100 callers) the cheap tracking requests queue behind the ETA calls for a thread, so their latency rises to the order of the ETA wait (up to the budget); with the default 200 threads and 100 callers there is spare capacity and the cheap path stays fast; with virtual threads or WebFlux the cheap path stays fast because waiting does not hold a scarce thread. This is the argument for a bulkhead: bound the number of concurrent courier calls so the slow dependency cannot consume the shared pool.

Would be wrong when: the cheap path stays fast even with 20 threads (the connection of the second tool was already accepted and its thread was free, repeat with the second tool started after the first has saturated the pool, or open the keep-alive connection before the load starts); the cheap path is slow in the virtual or reactive runtime (a blocking call on an event loop).

| Runtime and threads | ETA load (requests, concurrency) | cheap-path p50_ms | cheap-path p95_ms | cheap-path errors | Notes |
|---|---|---|---|---|---|
| mvc-platform, 20 threads | | | | | |
| mvc-platform, 200 threads | | | | | |
| mvc-virtual | | | | | |
| reactive | | | | | |

## 9. Predicted behaviour summary

All rows PREDICTED; none measured. "Cost driver" is the factor the prediction relies on.

| Question | Predicted direction | Cost driver | Contradicted by |
|---|---|---|---|
| New HTTP/1.1 connection per request versus keep-alive | keep-alive lower per-request time | TCP set-up and close per call | no gap above noise (loopback is cheap) |
| h2c versus HTTP/1.1 keep-alive | similar for one sequential client | one connection either way; multiplexing needs parallel requests | `http_version_seen` shows HTTP/1.1 |
| TLS handshake per request versus reused TLS | per-request handshake far above reused | key exchange and certificate verification | session resumption hides the cost |
| TLS reused versus cleartext keep-alive | small overhead | record encryption | not distinguishable from noise |
| gRPC channel per call versus reused channel | per-call channel clearly slower | channel creation, connect, HTTP/2 preface | order reverses |
| JSON versus Protobuf size | Protobuf smaller, about half for 20 events (ILLUSTRATIVE) | field names and quotes versus tags and varints | long text fields dominate |
| JSON versus Protobuf after gzip | gap narrows | compression removes repeated names | gap unchanged |
| Bounded versus unbounded courier call | bounded answers 504 near the deadline; unbounded waits for the courier | the deadline bound | `deadline_504` below the request count |
| 60 simultaneous slow ETA calls on 20 platform threads | about three waves | pool size / courier latency | elapsed near one wave |
| same on virtual threads and WebFlux | about one wave | waiting is cheap, the dependency is not scaled | elapsed near three waves |
| client disconnect on MVC REST | not propagated to the courier | no cancellation wiring (item 7) | `aborted` greater than 0 |
| client disconnect on gRPC and WebFlux | propagated | cancellation wiring | no abort seen |
| cheap path while the ETA path is stuck | slows down only when the shared pool is exhausted | shared thread pool | cheap path slow with spare threads |

## 10. Pending experiments (no tool yet)

| ID | Experiment | What is missing | Related |
|---|---|---|---|
| X-01 | HTTP/2 multiplexing under parallel requests on one connection (many streams, head-of-line behaviour versus HTTP/1.1 with several connections) | a tool that sends N concurrent requests on ONE connection and reports per-stream latency; `connbench` is one request at a time | ADR-010, 17 section 8 item 14 |
| X-02 | page size effect: history `limit` 1, 20, 100 on bytes and time, REST and gRPC | a loop over limits in a tool | ADR-006 |
| X-03 | a dependency that serves at most K calls at once, to see virtual threads and WebFlux queue at the dependency | a concurrency limit in the courier simulator | S04-10, 17 section 8 item 15 |
| X-04 | open-model load at a fixed arrival rate to remove coordinated omission | an open-loop generator | section 5 |
| X-05 | server-side encode cost inside the real stack (Jackson 3 writer, protobuf marshaller) rather than a standalone loop | a per-request timing counter in `/lab/stats` | E-04 |
| X-06 | memory per waiting request (a platform thread stack versus a virtual thread versus a reactive pipeline) | heap and thread-stack measurement during `slowload` | E-06 |
| X-07 | JMH replacement for `serbench` | a JMH module (not added: static generation, dependency risk) | 17 section 8 item 9 |
| X-08 | tail behaviour of `PP-000050` history pages under concurrent event appends | a mixed read and write load tool | S04-03 |

## 11. Tuning knobs and what they change

| Setting | How to set | Effect | Risk |
|---|---|---|---|
| `server.tomcat.threads.max` | `start.sh --tomcat-threads N` (1 to 500) | caps concurrent handlers on MVC platform threads; the reactive runtime ignores it | too low: queueing as in section 4; too high: memory and context switching |
| virtual threads | `start.sh --runtime mvc-virtual` (sets `spring.threads.virtual.enabled`) | one virtual thread per request | does not remove limits of the dependency, the courier connection pool or memory; pinning issues are not tested (UNVERIFIED) |
| courier delay | `start.sh --courier-delay-ms N`, `bash scripts/courier.sh delay N` | simulates a slower dependency | simulator ignores `X-Deadline-Ms` |
| request deadline | `X-Deadline-Ms` 1 to 5000, default 1000 | bounds the ETA wait (`max(1, remaining - 50)` ms to the courier) | too small and the call is rejected before the dependency can answer; too large and a stuck dependency pins threads |
| JVM heap | `start.sh --heap 512m` | changes GC pressure | a small heap makes GC pauses visible as tail latency |
| gRPC | `start.sh --grpc-off` | removes the second protocol for comparison | |
| TLS | `start.sh --tls` | adds 20403; mvc runtimes only | handshake cost; self-signed certificate (item 6) |
| keep-alive and HTTP/2 limits | Tomcat defaults (5 s idle, 100 requests per connection as read; HTTP/2 limits at defaults, item 14) | connection lifetime | not tuned; not measured |
| reactive connection pool | 512 connections, 1024 pending, 10 s acquire, 10 s idle (item 28, FIXED) | prevents queueing of 60 concurrent ETA calls | with the default Reactor Netty pool the calls queued and lost budget |

Production-minded additions that this lab does not implement and does not measure: a per-dependency bulkhead (semaphore), load shedding with 429 or 503 when queue depth passes a limit, retries with jitter and a retry budget, connection pool sizing against the dependency's capacity, and server-side deadline propagation to the dependency. Name them in the interview; do not claim they were tested.

## 12. Interpretation checklist

1. Did every run end with `errors=0` (or the expected `deadline_504` count)? If not, fix that before reading any time.
2. Does `http_version_seen` match the mode you meant to test?
3. Did the courier receive as many calls as the client sent (`bash scripts/courier.sh stats`)? A mismatch means some requests never reached the dependency.
4. Were counters reset and the runtime freshly started?
5. Is the spread between three repetitions smaller than the difference you want to claim? If not, write "not distinguishable".
6. Is the metric a median first? Report the tail only with enough samples and name the closed-model caveat (section 5).
7. Did something else use the CPU (Spotlight indexing, a browser, Maven)? Note it.
8. Is the claim phrased as "in this laboratory, on this machine, loopback only" with the date and the JDK version?
9. Is any sentence a verdict about a technology in general? Delete it.

Report format for each experiment: question, prediction (written before the run), command, machine and JDK, the filled table, the observed direction, whether it matched, the likely reason, and the limits.

## 13. Correctness gates before performance

Do not run an experiment unless these hold (otherwise a fast wrong answer looks like a good result):

- `bash scripts/health.sh` reports every component up;
- `lab parity --rest http://127.0.0.1:20401 --grpc 127.0.0.1:20402` reports parity for the 100 parcels (S04-01), so REST and gRPC answer the same question;
- `lab contract --base http://127.0.0.1:20401 --contracts contracts` passes on a fresh fixture (S04-11; the suite assumes a fresh fixture, 17 section 8 item 22);
- `bash scripts/test.sh` was green on the same build (all counts PREDICTED in [10-TESTING.md](10-TESTING.md));
- `slowload` against an idle courier (`--courier-delay-ms 0`) returns 200 for every request.

## 14. Machine notes template (blank)

| Field | Value |
|---|---|
| Date and time | |
| Mac model, chip, RAM, macOS version | |
| Power state, thermal state | |
| `java -version`, `mvn -v` | |
| Git commit or archive checksum | |
| Start command | |
| Other load (apps open, indexing) | |
| `sysctl net.inet.ip.portrange.first net.inet.ip.portrange.last net.inet.tcp.msl` | |
| Repetitions and which were discarded | |

## 15. Limitations and defects (cited, not duplicated)

- 17 section 8 item 9: the three benchmarks are simple timed loops, not JMH; numbers indicative after execution only.
- 17 section 8 item 8: `distinctRemotePorts` is a proxy for connections.
- 17 section 8 item 15: the courier simulator ignores `X-Deadline-Ms` and cannot model partial responses, slow bodies, resets or TLS.
- 17 section 8 item 7: MVC REST does not cancel the courier call on client disconnect.
- 17 section 8 item 14: h2c depends on the client; Tomcat HTTP/2 limits are at defaults.
- 17 section 8 item 5: gRPC is plaintext only, so no gRPC TLS experiment exists.
- 17 section 8 item 4: the WebFlux variant has no gRPC and no TLS, so E-02 and E-03 cover the MVC runtimes only.
- 17 section 8 item 1: state is in memory; a restart resets the fixture and the events, which is also why each experiment starts from a fresh runtime.
- Loopback, one machine, one JVM-heavy laptop, 100 parcels: nothing here predicts production numbers.
