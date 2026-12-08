# 20 - Incidents and RCA

Status: GENERATED / NOT EXECUTED. The runbooks below were written from the code, the scripts and the scenarios; none was exercised on a running system. The seven incident narratives are FICTIONAL, blameless teaching stories, not records of real events: every name, clock time, count and duration in them is invented and labelled ILLUSTRATIVE. Predicted symptoms are PREDICTIONS. Metric names marked UNVERIFIED depend on Spring Boot 4 / Micrometer / Tomcat 11 behaviour. Commands that depend on macOS, the JDK, curl or openssl builds, or on Boot 4 are marked "verify on the Mac". Defects are cited as "17 section 8 item N". The working directory for every command is `week-04`. The courier company, parcels, partners and tracking numbers are fictional.

Related: [09-SCENARIOS.md](09-SCENARIOS.md) (the scripted forms of the incidents), [08-RUNBOOK.md](08-RUNBOOK.md) (start, stop, reset), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [10-TESTING.md](10-TESTING.md), [17-VERIFICATION.md](17-VERIFICATION.md), [15-LEADERSHIP.md](15-LEADERSHIP.md) (incident communication), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) (the arithmetic behind the incidents), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [04-CONCEPTS.md](04-CONCEPTS.md), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) (graceful degradation priorities, retry amplification).

Which scenario reproduces which incident:

| Incident | Narrative | Scenario | Tests that prove the mechanism |
|---|---|---|---|
| INC-01 | A slow courier exhausts the request threads | S04-05, S04-10 | `EtaTimeoutTest`, `UnboundedBaselineTest`, `VirtualThreadModeTest` |
| INC-02 | The retry and timeout storm | S04-05, S04-06 | `EtaTimeoutTest`, `RestDisconnectIsNotCancelledTest` |
| INC-03 | Connection churn from a partner script | S04-07, S04-08 | `ConnectionReuseTest`, `Http2CleartextTest`, `TlsTest` |
| INC-04 | The expired local TLS certificate | S04-08 | `TlsTest` |
| INC-05 | A breaking proto change | S04-11 | `ProtoCompatibilityTest`, `ContractCheckerTest` |
| INC-06 | The cancelled client and the work that kept running | S04-06 | `RestDisconnectIsNotCancelledTest`, `GrpcDeadlineAndCancelTest` |
| INC-07 | The courier planner outage and the restart that erased events | S04-12 | `EtaTimeoutTest`, `TrackingServiceTest` |

## 1. Observability inventory (what a responder actually has)

| Source | How to read it | What it tells you | Limits |
|---|---|---|---|
| HTTP status and body | `curl -sS -i URL`; the body is `{"status":N,"error":"code","message":"text"}` | the error CODE separates causes: `deadline_exceeded` (504), `courier_unavailable` (502), `invalid_deadline` (400), `unauthorized` (401), `courier_updates_disabled` (503), `invalid_transition` and `event_id_reused` (409), `already_delivered` (409), `payload_too_large` (413), `length_required` (411), `unsupported_media_type` (415), `not_found` (404), `parcel_not_found` (404), `internal_error` (500), plus the `invalid_*` family (400); 21 codes in total | message texts differ between MVC and reactive (17 section 8 item 18): alert on status and code only; rejections by Tomcat before the servlet use Boot's body and carry no `X-Request-Id` (17 section 8 item 16) |
| `X-Request-Id` | echoed on every response (an incoming id of 1 to 64 characters of `A-Za-z0-9_-`, otherwise a UUID); forwarded to the courier as `X-Request-Id` | correlate a client report, the tracking log and the courier log | the courier simulator logs no request id; the application log does not print one for every request |
| gRPC status | `bash scripts/grpc.sh --method GetEta --parcel PP-000050 --deadline-ms 300` prints `grpc_status`, `error_code` (the REST code, from the `error-code` trailer), `body` | `DEADLINE_EXCEEDED`, `CANCELLED`, `UNAVAILABLE`, `NOT_FOUND`, `INVALID_ARGUMENT`, `FAILED_PRECONDITION`, `RESOURCE_EXHAUSTED` | plaintext only, no reflection (17 section 8 item 5) |
| `GET /lab/stats?format=flat` (lab mode only) | `curl -sS "$B/lab/stats?format=flat"` | `requests.total`, `requests.inFlight`, `requests.maxInFlight`, `requests.byStatus.<code>`, `connections.distinctRemotePorts`, `threads.distinctHandlerThreads`, `threads.virtualHandlerThreads`, `courier.calls`, `courier.ok`, `courier.timeouts`, `courier.unavailable`, `courier.cancelled`, `grpc.calls`, `grpc.byCode.<CODE>` | lab endpoints have no token and exist only with `--lab` (17 section 8 item 13); `distinctRemotePorts` is a proxy (item 8); counters reset on restart and by `POST /lab/stats/reset` |
| `GET /lab/config` (lab mode only) | `curl -sS "$B/lab/config"` | effective mode, virtual threads, `tomcatMaxThreads`, ports, deadline default, maximum and reserve, `courier.unbounded`, `courier.updatesEnabled`, grpc and tls flags | never includes the token or the keystore password |
| Courier simulator | `bash scripts/courier.sh stats` | `requests`, `completed`, `aborted`, `inFlight`, `maxInFlight`, `defaultDelayMs`, `lastDeadlineHeaderMs` | `aborted` counts a failed write after a client disconnect; it sees only what reached it |
| `bash scripts/health.sh` | prints `runtime=`, `rest=`, `grpc=`, `courier=`, `tls=` | what is up | gRPC is a TCP connect, not a call (17 section 8 item 19); exit 2 when nothing is started |
| Application log | `.run/logs/tracking.log` | start-up refusals, bind errors, gRPC unexpected errors (`unexpected gRPC handler error`), reactive courier failures (`courier call failed: <ExceptionClass>`) | format UNVERIFIED; no per-request access log is configured |
| Courier log | `.run/logs/courier.log` | simulator start, port conflicts | minimal |
| `/actuator/health`, `/actuator/metrics` | `curl -sS "$B/actuator/health"`; `curl -sS "$B/actuator/metrics"` | liveness (`{"status":"UP"}`, no details); the metric names that Micrometer registers (JVM, `http.server.requests`; names UNVERIFIED on Boot 4) | Tomcat thread gauges need `server.tomcat.mbeanregistry.enabled=true`, which `application.properties` does not set (UNVERIFIED: check the metric list on the Mac); health is liveness only and does not report the courier |
| Thread dump | `jcmd "$(cat .run/tracking.pid)" Thread.print` (verify on the Mac; the pid file holds the JVM's pid) | request threads parked in `CompletableFuture.get` inside `CourierClient.awaitEta` (blocking runtimes), event-loop thread names `reactor-http-*` | a thread dump contains class and method names, not the environment |
| JFR recording and heap dump | `jcmd <pid> JFR.start` / `GC.heap_dump` | allocation, GC, sockets; object contents | A JFR recording and a heap dump MAY CONTAIN THE ENVIRONMENT of the JVM and objects in memory, including the courier token (`PB_COURIER_TOKEN`) and the keystore password (`PB_TLS_KEYSTORE_PASSWORD`). Never attach one to a ticket; keep it in a private folder and delete it afterwards |
| Connections | `lsof -nP -iTCP:20401 -sTCP:ESTABLISHED`, `netstat -an -p tcp` (verify on the Mac) | established connections, TIME_WAIT counts | OS level; the lab proxy is `distinctRemotePorts` |
| Certificates | `openssl x509 -in .run/tls/parcelpath-localhost.pem -noout -subject -enddate`; `openssl x509 -in .run/tls/parcelpath-localhost.pem -noout -checkend 86400` | validity, SAN, days remaining | macOS ships LibreSSL: flag names and output differ from OpenSSL (verify on the Mac) |
| Lab tools | `lab connbench`, `slowload`, `abort`, `contract`, `parity` (see [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) for the `lab` helper) | reproductions and parity checks | simple timed loops (17 section 8 item 9) |
| Traces and dashboards | none | n/a | later weeks |

Helpers for the commands below (paste once; working directory `week-04`; verify on the Mac):

```bash
B=http://127.0.0.1:20401
lab() { java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli "$@"; }
stats() { curl -sS "$B/lab/stats?format=flat"; }
```

## 2. Universal triage

First five minutes, in this order (each step is one command):

```bash
# working directory: week-04
bash scripts/health.sh                                                   # 1. what is up: rest, grpc (TCP only), courier, tls
stats | grep -E '^(runtime|requests\.(total|inFlight|maxInFlight)|threads\.|courier\.|connections\.)'   # 2. the counters (lab mode only)
bash scripts/courier.sh stats                                            # 3. what the courier simulator saw
tail -n 100 .run/logs/tracking.log                                       # 4. start-up refusals, bind errors, unexpected errors
curl -sS -i "$B/api/v1/parcels/PP-000001/tracking"                       # 5. is the cheap path healthy (200, X-Request-Id, Cache-Control: no-store)
```

```mermaid
flowchart TD
    S["Symptom reported by a client or an alert"] --> H{"health.sh: rest=UP?"}
    H -- "no" --> R8["RB-08 start-up and environment"]
    H -- "yes" --> T{"tracking answers 200 quickly?"}
    T -- "no, all endpoints slow" --> TH{"requests.inFlight at the thread limit? threads parked in awaitEta?"}
    TH -- "yes" --> INC1["INC-01 slow courier exhausts threads"]
    TH -- "no, CPU or GC" --> CPU["profile: JFR, GC log (private)"]
    T -- "yes, only ETA is wrong" --> E{"ETA status"}
    E -- "504 deadline_exceeded" --> E1{"courier.timeouts rising and inbound ETA rate far above normal?"}
    E1 -- "yes" --> INC2["INC-02 retry and timeout storm"]
    E1 -- "no" --> INC1
    E -- "502 courier_unavailable" --> INC7["INC-07 courier outage"]
    E -- "200 but slow" --> INC1
    T -- "connect errors, many TIME_WAIT, high distinctRemotePorts" --> INC3["INC-03 connection churn"]
    T -- "curl exit 60 on 20403" --> INC4["INC-04 expired local TLS certificate"]
    T -- "partner field zero or empty after a release" --> INC5["INC-05 breaking contract change"]
    T -- "courier completed far above what clients received" --> INC6["INC-06 cancelled clients, running work"]
    T -- "events vanished after a restart" --> INC7
```

Rules: (1) do not restart first: a restart clears the counters, the thread state and the in-memory events (17 section 8 item 1) and almost never fixes a dependency problem; capture the counters, a thread dump and the logs first; (2) change one thing at a time; (3) record the timeline as you go (section 7); (4) never paste a token, password, keystore, JFR file or heap dump into a ticket (the courier token is in `.run/courier-token`, the keystore password in `.run/tls/keystore.pass`, both mode 600); (5) never "fix" a certificate problem with `curl -k`; (6) protect cheap, important traffic (tracking, event ingest) before the ETA (the priority order is in [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), heading "Graceful degradation priorities").

## 3. Incident narratives and runbooks

Each incident has: the story (ILLUSTRATIVE), a timeline (ILLUSTRATIVE clock times), detection, root cause, mitigation, fix, prevention, and the scenario that reproduces it safely.

### INC-01 A slow courier exhausts the request threads (reproduced by S04-05 and S04-10)

Story (ILLUSTRATIVE). A fictional tracking team ships a build whose courier call has no timeout, because a reviewer accepted the argument that "the planner always answers in 120 ms". In the lab this is the flawed baseline `--lab --unbounded-courier`. On a Tuesday the planning team deploys a change that makes some answers take 10 seconds. The tracking API has 200 request threads and serves 32 ETA requests per second at the peak.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| 10:02 | The planner deploy finishes; its p99 latency rises from 300 ms to several seconds |
| 10:04 | ETA p50 climbs from 125 ms to 2 s; the partner dashboards show "ETA slow" tickets |
| 10:06 | Busy threads reach about 70 percent: every ETA holds a thread for the planner's latency (L = 32.2 x 2 = 64 of 200 at first, then more as the hang spreads) |
| 10:08 | Tracking and history also slow down: they queue for a thread behind the stuck ETAs; the dashboard that polls tracking times out |
| 10:09 | The alert on tracking p99 fires; the on-call engineer opens the dashboard |
| 10:14 | Threads are all in `awaitEta`; requests queue on accepted connections (up to `max-connections`, then the OS backlog); some partner connections fail to connect |
| 10:17 | The team runs the triage commands below, sees `courier.timeouts` at 0 and `courier.ok` flat, and finds that no timeout fires |
| 10:25 | Mitigation: the build with the budget-derived timeout is rolled back in; ETA now answers 504 within the caller's budget; tracking recovers within seconds |
| 11:30 | The planner team fixes its regression; ETA returns to 200 |

Detection (commands).

```bash
# working directory: week-04
stats | grep -E '^(requests\.(inFlight|maxInFlight)|threads\.distinctHandlerThreads|courier\.(calls|ok|timeouts|unavailable|cancelled))='
curl -sS "$B/lab/config"                                                  # courier.unbounded true is the smoking gun in the lab
bash scripts/courier.sh stats                                             # inFlight and maxInFlight at the courier
jcmd "$(cat .run/tracking.pid)" Thread.print | grep -c 'CourierClient.awaitEta'     # threads parked waiting for the courier (verify on the Mac)
curl -sS -o /dev/null -w '%{http_code} %{time_total}\n' "$B/api/v1/parcels/PP-000050/tracking"   # the cheap path is slow too
```

Signals (PREDICTED): `requests.inFlight` at or near the thread limit (200, or the `--tomcat-threads` value); `courier.calls` above `courier.ok` plus `courier.timeouts` plus `courier.unavailable` (calls that never finished); `courier.timeouts` at 0 while the courier is slow; the courier simulator's `inFlight` equal to the number of stuck callers; the tracking endpoint slow although it never calls the courier.

Root cause (PREDICTED from the code). `parcelpath.lab.unbounded-courier=true` makes `CourierClient` build the request without `timeout(...)` and `awaitEta` call `future.get()` without a limit, so the handler thread waits for the courier's own latency (the simulator caps it at 10 s). The platform-thread pool is shared by every endpoint, so the stuck ETAs take threads from the cheap endpoints. By Little's Law the threads held are lambda x W: 32.2 per second x 10 s = 322 of 200 ([19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), heading "The courier degrades: the ETA holds threads"). The contributing causes: no timeout, no bulkhead, one shared pool, a dependency assumed to be fast.

Mitigation. Run the build with the budget-derived timeout (the default of the project; the unbounded option is refused at start-up unless `parcelpath.lab.enabled=true`, `StartupChecks`); lower the maximum budget; if a bulkhead exists, shrink it; in the lab, `bash scripts/start.sh --lab` restarts into the safe default. Do not add threads as the fix: the pool bound is T / W and W is the problem.

Fix. Every outbound call gets a timeout derived from the caller's remaining budget: `max(1, remaining - 50)` ms, a wait margin of 25 ms, 504 `deadline_exceeded` on timeout, 502 `courier_unavailable` on refusal or a bad answer (ADR-008). Then isolate the ETA from the cheap endpoints (a semaphore or executor of its own; NOT implemented, see section 8).

Prevention. A review rule and a test that no outbound call exists without a timeout (`UnboundedBaselineTest` proves the flaw is only reachable in lab mode; add an architecture test for "no `HttpRequest` without `.timeout`"); an alert on threads busy above 80 percent and on `courier.calls` minus completed calls; run S04-05 and S04-10 in the release checklist; a per-dependency concurrency limit; document that virtual threads or WebFlux change the thread bill but not the dependency's capacity (S04-10).

### INC-02 The retry and timeout storm (reproduced by S04-05 and S04-06; arithmetic in 19-CAPACITY-PLANNING.md)

Story (ILLUSTRATIVE). A partner's integration script calls the ETA with a client timeout of 800 ms and retries immediately, twice, on any failure. During the planner's slow period of INC-01 the tracking API is running the correct build with a budget of 1000 ms. The client gives up at 800 ms, before the server's 504 at about 1000 ms, and retries.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| 14:00 | The planner starts answering in 2 s; the tracking API answers ETA with 504 at about 1000 ms |
| 14:01 | The partner's clients time out at 800 ms (earlier than the server's budget) and retry at once; each logical ETA becomes three attempts |
| 14:02 | The offered ETA rate triples from 32.2 to about 96.6 attempts per second; threads held rise from about 31 to about 94 of 200 |
| 14:03 | The planner's own queue lengthens because the abandoned calls are still running on the REST path (the server does not notice the disconnect, 17 section 8 item 7); its latency rises to 4 s |
| 14:05 | A second partner adds its own retries; the attempt rate passes 150 per second; the tracking threads approach exhaustion |
| 14:08 | The tracking on-call sees `requests.byStatus.504` growing and `courier.timeouts` far above the number of distinct callers |
| 14:15 | Mitigation: the largest partner is asked to stop retrying; the maximum deadline is lowered |
| 14:25 | The planner recovers; the retries stop; the tracking API returns to normal within a minute |

Detection (commands).

```bash
# working directory: week-04
stats | grep -E '^(requests\.(total|inFlight|byStatus\.504|byStatus\.200)|courier\.(calls|timeouts|ok))='
bash scripts/courier.sh stats                                  # requests at the courier far above completed: abandoned work
lab abort --base "$B" --requests 3 --abort-after-ms 300 --deadline-ms 5000   # the reproduction of "client left, server kept working" (uses the courier delay you set)
```

Signals (PREDICTED): the ratio `requests.total` (ETA part) divided by distinct parcels climbs; `courier.timeouts` grows at about the attempt rate; many 504 with the same parcel ids in quick succession (the `X-Request-Id` of a retry is whatever the client sends); the simulator's `requests` minus `completed` minus `aborted` (still in flight) is large.

Root cause (PREDICTED). Three defects compound: (1) a client timeout (800 ms) shorter than the server budget (1000 ms) plus margin, so the client abandons what the server is still doing; (2) retries without jitter, without a retry budget and without a circuit breaker, so attempts = r + 1 = 3 during a hung dependency (CAPACITY_MODEL, retry amplification: 1 + p + p^2 + ... + p^r with p = 1); (3) on MVC REST the abandoned requests keep their threads and their courier calls (INC-06). The server's own contribution: no `Retry-After` on 504 (UNVERIFIED: the code does not send it) and no admission limit.

Mitigation. Ask the partner to stop retrying or to back off; shorten the maximum budget so abandoned work ends sooner (D_max <= s x T / lambda_ETA, [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), heading "The maximum budget as a capacity parameter"); shed ETA first (graceful degradation priority 5); use the gRPC `GetEta` path or the reactive runtime where a disconnect cancels the courier call.

Fix. Client side: a client timeout larger than the server budget plus the 25 ms margin and the handling time (so the server's 504 arrives first), exponential backoff with full jitter, a retry budget (for example retries at most 10 percent of original requests), no retry of 504 or 502 during a known incident, and idempotent retries only (the ETA is a read; the event POST is idempotent by `eventId`). Server side: propagate cancellation (INC-06) and bound concurrency per dependency.

Prevention. Publish retry guidance next to the contract (see [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), heading "Deprecation policy" for how contract notes are communicated); an alert on the 504 rate per partner; load-test the retry behaviour of every integration with `slowload`-style closed tools AND an open-rate tool (CAPACITY_MODEL, coordinated omission); a circuit breaker and bulkhead (week 12).

### INC-03 Connection churn from a partner script (reproduced by S04-07; TLS cost by S04-08)

Story (ILLUSTRATIVE). A partner's nightly batch job reads 400,000 tracking pages. The author builds a fresh HTTP client for every call, which opens a new connection and, over TLS, a new handshake each time. On the tracking side the CPU doubles; on the partner side the host runs out of ephemeral ports and starts failing to connect.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| 01:00 | The batch starts at 600 requests per second, one connection per request |
| 01:02 | The tracking API's CPU rises: a handshake costs about as much as two requests (ASSUMPTION A16 against A15 of the capacity plan) |
| 01:06 | The partner host shows tens of thousands of TIME_WAIT sockets and its first `Cannot assign requested address` errors |
| 01:07 | The partner's job logs connection failures and retries; the retries add more connections |
| 01:15 | The tracking on-call sees `connections.distinctRemotePorts` almost equal to `requests.total` in the lab stats and thousands of established connections in `lsof` |
| 01:30 | The partner is asked to use one shared client; the next run uses 4 pooled keep-alive connections and finishes in a fraction of the time |

Detection (commands).

```bash
# working directory: week-04
stats | grep -E '^(requests\.total|connections\.distinctRemotePorts)='      # reset first with: curl -sS -X POST "$B/lab/stats/reset"
lsof -nP -iTCP:20401 -sTCP:ESTABLISHED | wc -l                              # established connections (verify on the Mac)
netstat -an -p tcp | grep -c TIME_WAIT                                      # TIME_WAIT sockets (verify on the Mac)
lab connbench --mode h1-new --base "$B" --requests 200                      # the reproduction (raw sockets, Connection: close)
lab connbench --mode h1-keepalive --base "$B" --requests 200                # the fix, for comparison
```

Signals (PREDICTED): `distinctRemotePorts` close to `requests.total` (lower if the OS reuses source ports, 17 section 8 item 8); `http_version_seen` HTTP/1.1; a high count of connections that served a single request; on TLS, CPU growing faster than the request rate.

Root cause (PREDICTED). Connection reuse was not used, so every request paid a TCP handshake and (on 20403) a TLS handshake, a socket, an accept and a TIME_WAIT. The server tolerates it up to `max-connections` 2,000 and the accept queue of 100, so the first visible failure is on the client. The service did not cause the problem but amplified it: there is no per-client connection limit and no guidance in the contract.

Mitigation. Ask the partner to reuse connections; shorten nothing on the server (a lower `max-connections` would turn slow churn into refusals); if the partner cannot change, terminate TLS at a proxy that pools connections to the application.

Fix. One shared client (a connection pool) per target; keep-alive on; HTTP/2 where the proxy and client support it end to end; client idle timeout below the server's 5 s keep-alive timeout and below any load balancer's idle timeout; the server's 100-requests-per-connection limit must be tolerated by the client (it reconnects).

Prevention. A section "Client guidelines" in the API documentation; `connbench` as an onboarding check for partners; a dashboard of new connections per second and of the ratio of requests per connection; alerting on `distinctRemotePorts` growth in lab-like environments; automated TLS session resumption and ECDSA certificates to lower handshake cost at the edge.

### INC-04 The expired local TLS certificate (reproduced by S04-08)

Story (ILLUSTRATIVE). A developer set up the lab TLS 31 days ago with `bash scripts/tls-setup.sh`. The certificate is self-signed, valid 30 days, RSA 2048, CN=localhost, SAN `DNS:localhost,IP:127.0.0.1`. On day 31 a demo with `bash scripts/start.sh --lab --tls` fails. In a real environment the same mechanism takes down every client of a service on the day a certificate expires.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| Day 0 | The keystore and PEM are created |
| Day 30, 23:59 | The certificate expires (nothing happens to the running process: the keystore is loaded, expiry is checked by clients) |
| Day 31, 09:00 | The developer starts the application with `--tls`; the start script waits for HTTPS readiness with `curl --cacert` and never sees `UP` |
| Day 31, 09:01 | After 60 seconds `start.sh` prints "the runtime did not become ready within 60 seconds", the last 30 log lines, stops what it started and exits 1 |
| Day 31, 09:05 | The developer runs curl by hand and reads `certificate has expired` with exit 60 |
| Day 31, 09:10 | `bash scripts/tls-setup.sh --force` creates a new keystore, password and certificate together; `start.sh --lab --tls` succeeds |

Detection (commands).

```bash
# working directory: week-04
openssl x509 -in .run/tls/parcelpath-localhost.pem -noout -enddate            # notAfter (LibreSSL on macOS: verify on the Mac)
openssl x509 -in .run/tls/parcelpath-localhost.pem -noout -checkend 86400; echo "exit $?"   # 0 valid for at least a day, 1 expired or expiring
curl -sS --cacert .run/tls/parcelpath-localhost.pem https://localhost:20403/actuator/health; echo "curl exit $?"
openssl x509 -in .run/tls/parcelpath-localhost.pem -noout -fingerprint -sha256            # compare with the fingerprint tls-setup.sh printed
```

Signals (PREDICTED): curl exit 60 with a message that the certificate has expired; `start.sh --tls` exits 1 after its 60 second wait; `connbench --mode tls-h1` reports `errors` equal to `requests`; S04-08 fails at its first positive assertion (HTTPS with the PEM answers 200). Exit 60 on the NEGATIVE test (no PEM) is the expected success, so read which test failed before diagnosing (S04-08 header: "exit 60 for the request WITH `--cacert` means the PEM does not match the keystore certificate, the SAN lacks localhost, or the certificate expired").

Root cause (PREDICTED). A 30-day certificate with no expiry check and no rotation drill (17 section 8 item 6); the readiness check of `start.sh` verifies the certificate like a client would, so an expired certificate blocks the start. The deeper cause in production is the same: certificates are operational state that needs monitoring and automation.

Mitigation. `bash scripts/tls-setup.sh --force` (replaces keystore, password file and PEM together; the old PEM stops being a valid trust anchor, so every client that pinned it must receive the new PEM), then `bash scripts/start.sh --lab --tls`. Do NOT use `curl -k` or `--insecure`: that gives encryption without server authentication.

Fix. Automate issuance and renewal (ACME or an internal PKI), shorter validity with automation rather than long validity without it, distribute trust through a trust store rather than a hand-copied PEM, terminate TLS at an edge that renews certificates (18-TECHNOLOGY-COMPARISONS.md, CMP-07).

Prevention. An expiry alert at 14, 7 and 1 days (`-checkend` in a scheduled check); a runbook for rotation with a drill; a monitor that connects with the real trust store; for gRPC TLS, which this project does not demonstrate (17 section 8 item 5), the same alert applies.

### INC-05 A breaking proto change (reproduced in miniature by S04-11 and `ProtoCompatibilityTest`)

Story (ILLUSTRATIVE). While "tidying" the proto file, a developer changes `event_count = 6` from `int32` to `string` in `TrackingReply` (to show "45 events") and renumbers `courier_id` from 8 to 10 in the same edit. The REST change that was made in the same pull request (renaming `status` to `state` in `TrackingView`) is caught by the consumer contract check in CI. The proto change is not: the descriptor test is edited in the same commit to match, and no check compares the new proto with the released one.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| Mon 11:00 | The pull request is reviewed; the contract suite fails on the REST rename, the author reverts that part |
| Mon 11:20 | The proto part is merged with an updated `trackingReplyFieldNumbersMatchTheDocumentedTable` expectation |
| Tue 09:00 | Release; the server is on the new proto, the partner's gRPC client is still on the old one |
| Tue 09:30 | A partner dashboard shows `event_count` as 0 for every parcel and `courier_id` empty (an old reader meets a length-delimited field where it expects a varint at number 6: the value is kept as an unknown field, so the property reads as its default 0 without an error; and number 8, where the old reader looks for `courier_id`, is now empty) |
| Tue 10:15 | The partner opens a ticket: "numbers are all zero since this morning" |
| Tue 11:00 | The proto is reverted to `int32 event_count = 6` and `courier_id = 8`; any new string form of the count would get a NEW number with `reserved` on anything removed; a corrected release goes out |

Detection (commands).

```bash
# working directory: week-04
bash scripts/test.sh --module grpc-contract                      # ProtoCompatibilityTest: 8 tests; the field-number table must match
bash scripts/grpc.sh --method GetTracking --parcel PP-000050     # eventCount in the body: does it read 45?
lab parity --rest "$B" --grpc 127.0.0.1:20402 --parcels 100       # REST and gRPC must agree; a mismatch names the parcel and field
lab contract --base "$B" --contracts contracts                    # REST consumer contracts (this one passes: the REST shape was reverted)
lab contract --base "$B" --contracts contracts --mutate           # shows that a rename IS detected (mutation_detected=true)
```

Signals (PREDICTED): `parity` reports `tracking_mismatches` above 0 (when the server and the lab tool use different proto versions the tool itself may fail to decode); a partner reports default values (0, empty string) for fields that exist; no exception anywhere, because protobuf treats a mismatched wire type as an unknown field rather than an error.

Root cause (PREDICTED). The evolution rules were not followed: the type of an existing field number was changed and a released field was renumbered (ADR-012; the rules in the proto header: never change the number or type of an existing field, never reuse a number, `reserved` for removed numbers). The guard was incomplete: `ProtoCompatibilityTest` checks the numbers of the CURRENT file against a table that lives in the same repository and can be edited in the same commit; the real gate is a comparison against the PREVIOUSLY RELEASED proto (a breaking-change detector), which is not part of the pipeline.

Mitigation. Revert the proto to the released form, release, and tell the partner that values recorded during the window are wrong. Rolling forward with a NEW field number is the correct way to add `courier_id`-style data.

Fix. Restore numbers and types; add the new data under new numbers; add `reserved` entries for anything removed; keep enum value 0 as the unspecified default.

Prevention. A breaking-change check against the last released proto in CI (a `buf breaking` style gate, see [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), heading "Protobuf field rules"); consumer-driven contract files for gRPC consumers too (this project has them for REST only); a rule that the test table of numbers is updated only with a reviewer from the consuming side; publish the proto as a versioned artefact; scenario S04-11 and `bash scripts/test.sh --module core` in the release checklist.

### INC-06 The cancelled client and the work that kept running (reproduced by S04-06, known defect 7)

Story (ILLUSTRATIVE). A mobile app screen shows the ETA; users who open and leave the screen cancel the request within 300 ms. The tracking API's REST path on Spring MVC does not notice. During a slow-planner period, each abandoned request still holds a platform thread and keeps a courier call alive until the answer arrives or the budget ends. The team's dashboards show healthy client-side success (users left) and an unhealthy server.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| 16:00 | The planner is slow (2 s); the app's ETA screen is popular; about 40 percent of requests are abandoned at 300 ms |
| 16:05 | Server threads held rise although fewer users are waiting; the number of completed courier calls exceeds the number of responses clients received |
| 16:10 | The courier simulator-equivalent dashboard shows `completed` rising while the ETA success rate seen by clients falls |
| 16:20 | An engineer runs the abort reproduction and sees that the courier's `aborted` stays 0: the server never cancelled |
| 16:30 | The team shortens the maximum budget and routes the app's ETA to the gRPC path |

Detection (commands).

```bash
# working directory: week-04   (lab mode, courier delay 3000 ms: bash scripts/courier.sh delay 3000)
bash scripts/courier.sh reset
curl -sS -X POST "$B/lab/stats/reset" > /dev/null
lab abort --base "$B" --requests 3 --abort-after-ms 300 --deadline-ms 5000     # client side aborted=3
sleep 4; bash scripts/courier.sh stats                                          # PREDICTED: completed 3, aborted 0 (defect 7)
stats | grep -E '^courier\.'                                                    # PREDICTED: cancelled 0
bash scripts/grpc.sh --method GetEta --parcel PP-000050 --cancel-after-ms 200   # the contrast: CANCELLED
sleep 4; bash scripts/courier.sh stats; stats | grep -E '^courier\.cancelled='  # PREDICTED: aborted >= 1, cancelled >= 1
bash scripts/courier.sh delay 0
```

Signals (PREDICTED): the courier's `completed` (calls that finished and wrote successfully) is far higher than the number of ETA responses delivered to clients; `courier.cancelled` stays 0 on the REST path; `aborted` stays 0; thread-dump entries for `awaitEta` with no live client socket.

Root cause (PREDICTED from the code). `EtaController` (MVC) blocks in `courier.awaitEta(...)`; Tomcat does not interrupt the servlet thread on a client disconnect, and nothing registers a callback, so the `CompletableFuture` of `CourierClient` is never cancelled. In gRPC the context listener of `ParcelTrackingGrpcService` cancels the future; in WebFlux Reactor Netty cancels the subscription (check C-12). The behaviour difference is intentional in the lab (17 section 8 item 7, OPEN).

Mitigation. A short server budget bounds the waste (the default 1000 ms); lower the maximum; route clients that abandon often to the gRPC or reactive path; shed the ETA first under load.

Fix. Propagate disconnects: an asynchronous handler with a disconnect callback (servlet async support; disconnect detection with servlet containers is limited, UNVERIFIED for Tomcat 11) or move the endpoint to the non-blocking runtime; keep a bounded server-side timeout as the safety net when the protocol cannot signal cancellation.

Prevention. A metric "courier calls whose caller was already gone" (completed calls minus responses delivered); S04-06 keeps asserting `aborted == 0` on MVC as documentation of the limitation, and when the defect is fixed the assertion flips (the scenario header says so); client guidance to give up only after the server's 504, to avoid abandoned work.

### INC-07 The courier planner outage and the restart that erased events (reproduced by S04-12)

Story (ILLUSTRATIVE). The courier planner is down for 25 minutes. ParcelPath's ETA answers 502 `courier_unavailable` immediately (connection refused) while tracking, history and event ingest keep working. An engineer sees the 502s on the dashboard, assumes the tracking service is stuck, and restarts it. Because state lives only in memory (ADR-002), the restart drops every courier event accepted since the process started and re-creates the 100-parcel fixture.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| 08:00 | The planner stops; the next ETA answers 502 `courier_unavailable` within a few milliseconds (a refused connection is not a timeout) |
| 08:02 | Partners report "ETA broken"; tracking and history are healthy; `courier.unavailable` rises |
| 08:10 | An engineer restarts the tracking application "to clear the errors"; the 502s continue (the cause is the courier) |
| 08:11 | The restart re-creates the fixture: the 1,243 events accepted since the last start (ILLUSTRATIVE count) are gone; PP-000030 is CREATED with 1 event again |
| 08:25 | The planner returns; ETA answers 200 on the next request with no application restart needed (the client opens a new connection per attempt) |
| 09:00 | Couriers discover that their scans disappeared and re-send them; idempotency by `eventId` makes the replays safe |

Detection (commands).

```bash
# working directory: week-04
bash scripts/health.sh                                                          # courier=DOWN while rest=UP
curl -sS -i "$B/api/v1/parcels/PP-000050/eta"                                   # PREDICTED 502 courier_unavailable in milliseconds
curl -sS -o /dev/null -w '%{http_code}\n' "$B/api/v1/parcels/PP-000050/tracking"  # 200
stats | grep -E '^courier\.(unavailable|timeouts)='
bash scripts/courier.sh status                                                  # courier=DOWN, exit 1
```

Signals (PREDICTED): 502 (not 504) because a refused connection fails fast; 504 would mean the connect hung (a firewall drop or a wrong host; the 200 ms connect timeout then decides, and the mapping is 504 in both runtimes); `courier.unavailable` rising, `courier.timeouts` flat; tracking latency unchanged.

Root cause (PREDICTED). Two separate things. (1) The courier is a dependency outside the service; the service degraded correctly (fail fast, keep the core features). (2) The operator's action destroyed data: in-memory state is volatile (17 section 8 item 1) and nothing in the tooling warned that a restart forgets accepted events. Health is liveness only (it does not report the courier), so the dashboard could not say "dependency down".

Mitigation. Do not restart the tracking service for a dependency outage. Start the courier simulator or the planner (`bash scripts/courier.sh start`); the first ETA after it is up answers 200. If events were lost, couriers re-send them: the endpoint is idempotent by `eventId` (200 replayed, or 201 when the event is new).

Fix. Persist accepted events (a durable store or log) so that a restart or a deploy never loses an acknowledged business event; add a dependency health indicator that is separate from liveness; add a circuit breaker with half-open probes so that recovery is automatic and visible.

Prevention. A runbook line "502 courier_unavailable: check the courier, do not restart tracking"; a restart guard in the lab tooling (the lab accepts the loss: S04-12 asserts it on purpose); alerts on `courier.unavailable` rate; graceful degradation priority 5 (ETA is shed first); rehearse S04-12.

### RB-08 Start-up and environment failures (found by reading the scripts; scenarios restart the application themselves)

| Symptom | Cause (from the code) | Check | Fix |
|---|---|---|---|
| `start.sh` exits 1 immediately with a port message | A needed port (20401 or 20404, 20402, 20403, 20405) is in use by a process that is not ours (no matching `.run` pid file) | `port_owner_hint` output, `lsof -nP -iTCP:20401 -sTCP:LISTEN` | stop that process or free the port; the ports are fixed, there is no `--port` |
| `--unbounded-courier is the flawed lab baseline ... refused without --lab` | the flag needs `--lab` | the message | add `--lab` for a lab experiment; never in a shared environment |
| `--tls is supported by the mvc runtimes only` | `--runtime reactive --tls` | the message | use `mvc-platform` or `mvc-virtual` (17 section 8 item 4) |
| "TLS needs a local keystore ..." | `.run/tls/keystore.p12`, `keystore.pass` or the PEM is missing | `ls .run/tls` | `bash scripts/tls-setup.sh` |
| "did not become ready within 60 seconds" | the JVM exited, a port conflict, a bad property, an expired certificate (INC-04), or a refused option (`StartupChecks` messages name the property, never a secret) | the last 30 log lines that `start.sh` prints; `.run/logs/tracking.log` | read the message; fix the property or the certificate |
| `parcelpath.deadline.reserve-ms must be at least 0 and below parcelpath.deadline.default-ms` | the invariant `reserve < default <= max` | the `StartupChecks` message | restore the defaults 50, 1000, 5000 |
| `gRPC server could not bind 127.0.0.1:20402` | another process holds 20402 | log | free the port or start with `--grpc-off` |
| Java version error | `start.sh` requires Java 21 on PATH | `java -version` | use the Java 21 `java` on PATH (the project never reads or sets `JAVA_HOME`) |
| Everything works but `POST /events` answers 503 `courier_updates_disabled` | the token variable is empty (the application was started without `start.sh`) | `GET /lab/config` field `courier.updatesEnabled` | start through `bash scripts/start.sh`, which generates `.run/courier-token` and passes it as `PB_COURIER_TOKEN` |
| `401 unauthorized` on `POST /events` | the token is wrong or from a previous start (a new token is generated at EVERY start) | `.run/courier-token` is overwritten on every start | send the current token through curl's standard input configuration, never on a command line |
| Lab endpoints answer 404 `not_found` | the runtime was started without `--lab` | `bash scripts/health.sh`, `.run/lab` | `bash scripts/start.sh --lab` |
| A scenario exits 1 for a missing tool | `need_cmd` exits 1, not 2 (17 section 8 item 21) | the message | install or put the tool on PATH |
| `S04-11 --with-tests` is not accepted by `run-scenario.sh` | 17 section 8 item 20 | | run `bash scenarios/S04-11.sh --with-tests` directly |
| The contract suite fails after earlier writes | it assumes a fresh fixture (17 section 8 item 22) | `curl -sS -X POST "$B/lab/reset"` | reset, or restart, before the suite |

## 4. Mitigation catalogue (what each lever does and costs)

| Lever | What it does | Cost or risk |
|---|---|---|
| Lower `X-Deadline-Ms` (client) or the maximum (server, `parcelpath.deadline.max-ms`) | bounds the thread and connection time per ETA | more 504 for a healthy but slow courier; restart needed for a property change |
| Raise nothing: do not add Tomcat threads | none | adding threads raises W and memory under a saturated dependency (CAPACITY_MODEL, why bigger pools worsen saturation) |
| Switch runtime (`mvc-virtual`, `reactive`) | removes the thread limit on waiting | the dependency receives every caller at once (no natural throttle); a restart; the reactive runtime has no gRPC and no TLS |
| Shed the ETA (a fast 503 or 504 at the edge) | protects tracking and events | the ETA is unavailable |
| Ask a client to stop retrying | removes amplification | a manual, social action |
| Route disconnect-prone clients to gRPC or the reactive runtime | cancellation reaches the courier | client change |
| Restart | clears threads, counters | LOSES EVERY COURIER EVENT (in-memory state) and the evidence; rarely fixes a dependency problem |
| `bash scripts/courier.sh delay N`, `stop`, `start` | reproduces the dependency state in the lab | lab only |
| `bash scripts/tls-setup.sh --force` | new keystore, password and certificate | the old PEM no longer trusts the service |
| Revert a proto or contract change | restores the released wire shape | data written during the window is wrong |

## 5. Illustrative alert rules (NOT implemented in Week 04)

All numbers ILLUSTRATIVE; they show the shape of an alert, not a recommended threshold. No alerting stack exists in this project; the lab statistics are the closest equivalent.

| Alert | Condition (illustrative) | Incident | Source today |
|---|---|---|---|
| Threads near the limit | busy request threads above 80 percent of `server.tomcat.threads.max` for 2 minutes | INC-01 | Tomcat gauges need `server.tomcat.mbeanregistry.enabled=true` (not set, UNVERIFIED); lab: `requests.inFlight` against `/lab/config` `tomcatMaxThreads` |
| Calls that never finish | `courier.calls` minus (`ok` + `timeouts` + `unavailable` + `cancelled`) above 20 for 2 minutes | INC-01 | `/lab/stats` |
| ETA 504 rate | 504 share of ETA requests above 5 percent for 5 minutes | INC-01, INC-02 | `requests.byStatus.504` (lab) |
| ETA attempt rate | ETA request rate above 2 times the same hour of last week | INC-02 | needs time series (not in the lab) |
| Courier unavailable | `courier.unavailable` rate above 0 for 1 minute | INC-07 | `/lab/stats` |
| Connection churn | requests per connection below 5 over 10 minutes | INC-03 | proxy: `distinctRemotePorts` against `requests.total` |
| Certificate expiry | days to `notAfter` below 14, 7, 1 | INC-04 | `openssl x509 -checkend` in a scheduled job |
| Breaking contract | CI check: proto and REST consumer contracts against the released version | INC-05 | `ContractChecker`, `buf breaking` style gate (not present for proto) |
| Abandoned work | courier `completed` above responses delivered by more than 10 percent | INC-06 | needs a response counter at the edge |

## 6. Blameless postmortem template

Copy this for a real incident; fill it from evidence, not memory.

| Field | Content |
|---|---|
| Title and ID |  |
| Dates and duration |  |
| Impact (who, which endpoints, how many requests, SLO budget consumed; see the SLO section of [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md)) |  |
| Detection (alert, customer, engineer; time to detect) |  |
| Timeline (UTC, one line per event, include the mitigations tried and their effect) |  |
| Root cause (mechanism, not a person) |  |
| Contributing factors (what made it possible or worse) |  |
| What went well |  |
| What went badly |  |
| Where we got lucky |  |
| Corrective actions (owner, due date, preventive or detective or mitigating) |  |
| Evidence (counters, log lines, scenario that reproduces it) |  |
| Sensitive artefacts removed (tokens, keystores, JFR, heap dumps) |  |
| Status | NOT EXECUTED (template) |

## 7. Exercises (tabletop, no execution needed)

1. INC-01: with 200 threads, a hung courier (10 s) and 32.2 ETA requests per second, how long until the pool is exhausted, and what do tracking clients see? (Answer sketch: threads fill in about 200 / 32.2 = 6.2 s; every other request then queues.)
2. INC-02: your client timeout is 800 ms and the server budget is 1000 ms. Which side gives up first, and what does the server do with the abandoned request on MVC REST? On gRPC?
3. INC-03: compute the handshakes per second and the CPU for 600 requests per second with one connection per request at 1 ms per handshake (0.6 cores).
4. INC-04: list three different causes of curl exit 60 and the command that separates them.
5. INC-05: which of these proto edits are safe: add a field with a new number, rename a field, change `int32` to `int64`, remove a field without `reserved`, add an enum value? (Safe: add a field, rename in the proto with the wire unchanged but JSON names or generated accessors affect source compatibility, add an enum value after announcing it; unsafe: type change of a field number, removing without `reserved`.)
6. INC-06: why does S04-06 set the REST abort deadline to 5000 ms and not the default 1000 ms?
7. INC-07: which of the three actions is correct when ETA answers 502: restart tracking, restart the courier, increase the deadline?

## 8. Prevention backlog derived from reading the code

These are observations from the files, not claims that anything is broken; each is a candidate for a future change (none was made).

| ID | Observation | Evidence | Candidate action |
|---|---|---|---|
| B-01 | The ETA shares Tomcat threads with the cheap endpoints in `mvc-platform`; gRPC `GetEta` runs on an unbounded executor | `EtaController`, `GrpcServerLifecycle` | a semaphore or dedicated executor per dependency; a cap on concurrent `GetEta` calls |
| B-02 | No response carries `Retry-After` | the controllers and handlers | send it on 503 and 504 (UNVERIFIED client behaviour) |
| B-03 | `server.shutdown` is not set in `application.properties`; whether Boot 4 defaults to immediate or graceful is to be verified | `application.properties` | set `server.shutdown=graceful` and a timeout; the gRPC server already drains for 2 s |
| B-04 | Health is liveness only and does not show the courier | `management.endpoint.health.show-details=never`, `health.sh` | a dependency indicator that does not fail liveness |
| B-05 | Tomcat thread gauges are not enabled | `application.properties` | set the Tomcat MBean registry property after checking the Boot 4 name |
| B-06 | The REST disconnect is not propagated (17 section 8 item 7) | `EtaController` | async handler or the reactive runtime |
| B-07 | Rejections by Tomcat before the servlet use Boot's body and have no request id (17 section 8 item 16) | `ApiExceptionHandler` scope | an `ErrorController` for `/error` |
| B-08 | No breaking-change gate for the proto | `ProtoCompatibilityTest` compares to a table in the repository | compare to the previously released proto |
| B-09 | State is volatile (17 section 8 item 1) | ADR-002 | a durable event store |
| B-10 | No per-client admission or rate limit | all controllers | a limit per partner at the proxy |
| B-11 | A single shared courier token (17 section 8 item 3) | `CourierEventController.authorize` | per-courier credentials, rotation, expiry |
| B-12 | The certificate is valid 30 days with no alert (17 section 8 item 6) | `tls-setup.sh` | an expiry check job |
