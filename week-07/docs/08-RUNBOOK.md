# 08 - Runbook (Week 07, OrderTown Modular Shop Lab)

Status: GENERATED / NOT EXECUTED. Every command and every output below is a PREDICTION read from the code, the scripts and the tests; nothing was run, and no output shown here was observed. Commands that depend on macOS, Maven resolution, ArchUnit, `build-helper-maven-plugin` or Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3 behaviour are to be verified on the Mac. Timestamps in outputs are ILLUSTRATIVE.

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [02 Setup](02-SETUP.md) | [07 Configuration](07-CONFIGURATION.md) | [09 Scenarios](09-SCENARIOS.md) | [10 Testing](10-TESTING.md) | [12 Security](12-SECURITY.md) | [17 Verification](17-VERIFICATION.md) | [20 Incidents and RCA](20-INCIDENTS-AND-RCA.md) | [ADR-006](adr/ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md) | [ADR-012](adr/ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md) | [ADR-013](adr/ADR-013-lab-guard-host-header-and-custom-header.md)

Conventions: every command runs from `week-07` (the parent folder name contains a space: quote paths in your own shell). The three apps are `modular` (20701), `baseline` (20702) and `fulfilment` (20703, the extracted service), all on `127.0.0.1`, cleartext HTTP, no authentication, lab only. All state is in memory: nothing survives a stop. There is no database, no container and no secret.

## 1. Bootstrap and start order

One-time preparation (details and the Boot 4.0.0 caveats are in [02 Setup](02-SETUP.md)):

```bash
# working directory: week-07
java -version
mvn -v
bash scripts/build.sh all
```

PREDICTED: Java 21.x twice, three `artefact ok:` lines and `build complete: modular baseline fulfilment`. A jar that is missing or older than its sources is rebuilt by `start.sh` by itself, so `build.sh` is only needed up front.

Which processes to start for which exercise (start order matters in exactly one case: the service before the modular app in `remote` mode, so the first order does not meet a closed port; nothing refuses otherwise):

| Exercise | Start | Scenarios that cover it |
|---|---|---|
| the modular app alone (events, redelivery, the architecture tests need no app) | `bash scripts/start.sh --app modular --lab` | S07-06, S07-08 |
| modular against the baseline (same contract, flaw and consistency) | modular and baseline, both with `--lab` | S07-01 .. S07-04, S07-07 |
| extraction (remote fulfilment) | `bash scripts/start.sh --app fulfilment --lab`, then `bash scripts/start.sh --app modular --lab --fulfilment-mode remote` | S07-09 .. S07-11 |
| everything at once | the service, then modular (remote or in-process), then baseline | all, one at a time |

```bash
# working directory: week-07
bash scripts/start.sh --app fulfilment --lab
bash scripts/start.sh --app modular --lab --fulfilment-mode remote
bash scripts/start.sh --app baseline --lab
bash scripts/health.sh
```

PREDICTED start lines (one per call, standard output): `started app=fulfilment mode=service lab=true url=http://127.0.0.1:20703`, `started app=modular mode=remote lab=true url=http://127.0.0.1:20701`, `started app=baseline mode=in-process lab=true url=http://127.0.0.1:20702`. Progress lines on standard error show the effective settings (`effective app`, `effective fulfilment mode`, `effective lab endpoints`, `effective heap = 256m (source: script default)`, `effective port = ... (127.0.0.1 only, cleartext HTTP)`, `ignored inherited variables: none`) and `pid N, log .run/<app>.log`.

What `start.sh` refuses (exit 1, nothing started or stopped): an unknown `--app`, `--fulfilment-mode` or `--fulfilment-url` on an app other than `modular`, a URL without `--fulfilment-mode remote`, a bad heap, `--port`, a live pid file of the same app (`stop.sh` first), a foreign process on the port. Without `--lab` the lab endpoints do not exist (404). A start takes at most 60 seconds to become ready; after that the script prints the last 30 log lines, stops what it started and exits 1.

## 2. Readiness and health

| Check | Command | PREDICTED when healthy |
|---|---|---|
| script view of every app | `bash scripts/health.sh` | one line per app `app=<n> port=<p> status=UP mode=<in-process\|remote\|service> lab=<true\|false>` then `HEALTHY`, exit 0 |
| one app | `bash scripts/health.sh modular` | one line then `HEALTHY` |
| raw health | `curl -sS http://127.0.0.1:20701/actuator/health` | `{"status":"UP"}` (health only, no details; the lab mode of the service does not change it) |
| what is running, in detail | `curl -sS http://127.0.0.1:20701/lab/info` | `{"application":"modular","fulfilmentMode":"in-process","failingListener":"none","labEnabled":true}` |
| the service | `curl -sS http://127.0.0.1:20703/lab/info` | `{"service":"fulfilment","mode":"NORMAL","labEnabled":true}` |
| data consistency | `curl -sS http://127.0.0.1:20701/lab/consistency` | `{"consistent":true,"violations":[],...}` |

`health.sh` exit status: 0 every started app answers UP; 1 a started app does not (it prints `UNHEALTHY: N started app(s) do not answer UP (logs: .run/<app>.log)`); 2 nothing selected is running (`not running (start one with: bash scripts/start.sh --app <name> --lab)` on standard error). The `mode` and `lab` columns are read from `.run/<app>.mode` and `.run/<app>.lab`, written at start: they show what the script started, not what the process currently does; `/lab/info` is the truth for the modular app and the baseline (modular `fulfilmentMode`, `failingListener`), the service answers its current mode there.
Readiness is "health answers UP": the apps hold no external connection, so UP says only that the context started and the port answers. It does not say that the fulfilment service is reachable from the modular app in `remote` mode (that is first seen when an order meets a dead service: `INVOICED`, see section 7).

## 3. Sample requests

All reads are plain `GET`. The write requests of the business API need `Content-Type: application/json` and no other header; only `/lab/**` POSTs need the lab header (section 6).

```bash
# working directory: week-07
curl -sS http://127.0.0.1:20701/api/v1/products
curl -sS http://127.0.0.1:20701/api/v1/stock
curl -sS -i -X POST http://127.0.0.1:20701/api/v1/orders -H 'Content-Type: application/json' \
  -d '{"customerId":"C-100","lines":[{"productId":"P1","quantity":2}]}'
curl -sS http://127.0.0.1:20701/api/v1/orders/ORD-000001
curl -sS http://127.0.0.1:20701/api/v1/invoices/ORD-000001
curl -sS http://127.0.0.1:20701/api/v1/shipments/ORD-000001
curl -sS http://127.0.0.1:20701/api/v1/stock/P1
curl -sS -X POST http://127.0.0.1:20701/api/v1/orders/ORD-000001/cancel
```

PREDICTED on a fresh fixture (timestamps ILLUSTRATIVE): products `{"products":[{"id":"P1","name":"Notebook","priceMinor":25000,"currency":"INR"},{"id":"P2","name":"Desk Lamp","priceMinor":120000,"currency":"INR"}]}`; stock `{"stock":[{"productId":"P1","onHand":5,"reserved":0,"available":5},{"productId":"P2","onHand":1,"reserved":0,"available":1}]}`;
the order `201` with `{"orderId":"ORD-000001","customerId":"C-100","status":"SHIPPED","lines":[{"productId":"P1","quantity":2,"unitPriceMinor":25000,"lineTotalMinor":50000}],"totalMinor":50000,"currency":"INR","createdAt":"2026-01-01T12:00:00Z"}`;
the invoice `{"invoiceId":"INV-000001","orderId":"ORD-000001","subtotalMinor":50000,"taxMinor":9000,"totalMinor":59000,"currency":"INR","issuedAt":"2026-01-01T12:00:00Z"}`;
the shipment `{"shipmentId":"SHP-000001","orderId":"ORD-000001","carrier":"SIMPOST","trackingCode":"TRK-000001","status":"SHIPPED","shippedAt":"2026-01-01T12:00:00Z"}`;
stock `{"productId":"P1","onHand":3,"reserved":0,"available":3}`; the cancel of that `SHIPPED` order `409` `{"status":409,"error":"invalid_transition","message":"..."}`.

Error samples (status and `error` are contractual, message texts are free; the baseline answers the same status and `error`):

| Request | PREDICTED answer |
|---|---|
| `POST /api/v1/orders` with `Content-Type: text/plain` | `415` `unsupported_media_type` |
| `POST /api/v1/orders` with body `{"customerId":"C-100"` (truncated) | `400` `invalid_request` |
| lines: none, six lines, or `P1` twice | `422` `invalid_lines` |
| `"quantity":0` or `101` | `422` `invalid_quantity` |
| `"productId":"P9"` | `404` `product_not_found` |
| `"quantity":6` of `P1` (stock 5) | `422` `insufficient_stock`, nothing reserved |
| `GET /api/v1/orders/ORD-999999` or `/api/v1/orders/x` | `404` `order_not_found` |
| `GET /api/v1/nothing` | `404` `not_found` |
| `DELETE /api/v1/products` or `GET /api/v1/orders/ORD-000001/cancel` | `405` `method_not_allowed` |

Read the three-field body with one `curl -sS -i`: the first field is `status`, then `error`, then `message`. A body that shows an exception class or a stack trace is a defect (an unexpected exception must answer `500` `internal_error`, nothing more).

## 4. Logs

| What | Where | How to read |
|---|---|---|
| application log of one app | `.run/modular.log`, `.run/baseline.log`, `.run/fulfilment.log` | `tail -n 50 .run/modular.log` (from `week-07`); truncated at each start of that app, kept after `stop.sh` |
| scenario output | `.run/results/S07-NN-<timestamp>.txt` and `.run/results/last-S07-NN.txt` | `PASS`, `FAIL` and `NOTE` lines and a last line `scenario_result=PASS\|FAIL\|SKIPPED assertions=N failed=M` |
| test output | `.run/results/test-<app>-<timestamp>.txt` | the Maven output of one `test.sh` run |
| the event log of the modular app | `GET /lab/events` | per event the delivery status per subscriber (`DELIVERED` or `FAILED`); the exception class name only is recorded by the bus |

The logs contain request paths, statuses and your own `curl` calls and nothing secret (there is no secret). A refused start leaves the refusal in `.run/<app>.log`: search for the property name (`grep -n "ordertown\|server.address\|fulfilment" .run/modular.log`). Do not paste a log into a ticket without reading it first; it is yours.

## 5. Stop, reset and what resets what

| Action | Command | Effect |
|---|---|---|
| stop one app | `bash scripts/stop.sh modular` | SIGTERM, a 10 s wait, then SIGKILL of that pid tree only; removes `.pid`, `.mode`, `.lab`; ALL in-memory state of that app is lost |
| stop everything | `bash scripts/stop.sh all` (or no argument) | the same for every app; idempotent; exit 0 (nothing running is not an error); an unknown app name exits 1 |
| reset the lab state, apps keep running | `bash scripts/reset.sh all` (or one name) | `POST /lab/reset` with the lab header; prints `app=<n> reset=ok`, `reset=skipped (not running)` or `reset=failed http=<code>` |
| restart | `stop.sh NAME` then `start.sh --app NAME ...` | state is lost, the log is truncated |

What `POST /lab/reset` clears, per app:

| App | Cleared | Not touched |
|---|---|---|
| modular | fixture restored (P1 5, P2 1), all orders, invoices, shipments (local ledger), the event log, the processed-event sets and cancelled-order sets of the subscribers, every sequence (orders, invoices, shipments, events), the failing listener (`none`) | the fulfilment service (a separate process), the baseline, the configuration |
| baseline | fixture restored, orders, invoices, shipments, sequences, the failing call (`none`) | everything else |
| fulfilment service | all shipments, the shipment sequence, the lab mode (`NORMAL`) | the modular app |

IMPORTANT in `remote` mode: resetting only the modular app does NOT reset the service. After `reset.sh modular` the next order is `ORD-000001` again, and the service still holds a shipment for `ORD-000001` from the previous run: with the SAME lines it replays (200, the old `SHP-000001`, no new shipment), with DIFFERENT lines it answers `409 shipment_conflict`, which the client treats as a failed delivery (the order stays `INVOICED`). Reset both: `bash scripts/reset.sh all`, or `reset.sh modular` and `reset.sh fulfilment`.
`reset.sh` exit status: 0 every selected running app answered 200 (for `all`, at least one); 1 a reset failed (for example 404: the app runs without `--lab`); 2 a NAMED app is not running, or for `all` none is.

Cleanup of artefacts is in [02 Setup](02-SETUP.md) section 10. Nothing else exists to clean: no container, volume, database, file the apps wrote, or secret.

## 6. The lab endpoints and their exact guard rules

The lab endpoints exist to break things on purpose. They are OFF by default and, when on, guarded. The rules below are the code of `shared.web.LabGuard` plus `platform.web.LabGuardFilter` (modular), `config.LabGuardFilter` (baseline) and `api.LabGuard` plus `api.LabGuardFilter` (service); the contract is the same, the spelling of the checks differs slightly (section 6.4). The guard is not authentication: it raises the bar against a browser (a simple cross-origin POST, a DNS-rebinding page), not against a program on your machine ([12 Security](12-SECURITY.md), known defect 5).

### 6.1 Decision order (the order is part of the contract)

```mermaid
flowchart TD
    R["request whose path is under /lab (SIMULATED client on this Mac)"] --> F{"lab flag on? ordertown.lab.enabled or fulfilment.lab.enabled"}
    F -->|"no, ANY method"| N404["404 not_found (before the guard: a probe cannot tell that a guard exists)"]
    F -->|"yes"| H{"Host header = 127.0.0.1:port or localhost:port, port of the connection?"}
    H -->|"no, or no Host header"| N403["403 forbidden_host"]
    H -->|"yes"| P{"method is POST?"}
    P -->|"no (GET and every other method)"| C["controller"]
    P -->|"yes"| X{"header X-OrderTown-Lab is exactly 1?"}
    X -->|"no"| N400["400 lab_header_required"]
    X -->|"yes"| C
    C --> L["lab logic: 200, or 400 invalid_request, 404 event_not_found, 404 not_found for an unknown lab path, 405 method_not_allowed for a wrong method"]
```

| Step | Rule | Answer | Notes |
|---|---|---|---|
| 0 | the path is a lab path | the guard applies | modular: the raw URI is decoded, `;x=y` path parameters are removed, repeated slashes and dot segments are normalised and `lab` is compared ignoring case; an URI that cannot be decoded counts as a lab path (errs on the side of matching). Baseline: `;...` removed, `/lab` or `/lab/` prefix, on the raw URI and on the servlet path. Service: the decoded servlet path, `/lab` or `/lab/` prefix |
| 1 | the flag is `false` (the default) | `404` `not_found` for EVERY method, also `POST` without the header and a hostile `Host` | checked BEFORE the guard: S07-12 asserts that a hostile Host on `/lab/info` with the lab off still answers 404 |
| 2 | the flag is `true` and the `Host` header is not `127.0.0.1:<port>` or `localhost:<port>` | `403` `forbidden_host` | `<port>` is the port of the CONNECTION (`getLocalPort`), never a value from a header; no `Host` header, a `Host` without a port, `[::1]:<port>`, another name or another port are all refused; the check applies to GET too |
| 3 | the method is `POST` and the header `X-OrderTown-Lab` is not exactly `1` | `400` `lab_header_required` | only `POST` is checked; a `GET` needs no header; a value such as `0`, `true` or an empty header is refused |
| 4 | the request passes | the lab controller | an unknown lab path is `404` `not_found`; a wrong method on a known lab path (for example `GET /lab/reset`, or `PUT` anything) is `405` `method_not_allowed`; a bad query parameter is `400` `invalid_request` |

The rejections are written by the filter in the contract body, before any controller, parameter binding or exception handler runs. No CORS configuration exists anywhere; PREDICTED: no answer carries an `Access-Control-Allow-*` header (verify on the Mac), so a browser preflight triggered by the custom header fails. Modular message texts: `not_found` "no such resource", `forbidden_host` "the Host header must be 127.0.0.1:<port> or localhost:<port>", `lab_header_required` "POST to /lab needs the header X-OrderTown-Lab: 1" (message texts are free and may differ in the other apps).

Probing the guard (modular, lab on; PREDICTED answers, status then `error`):

```bash
# working directory: week-07
curl -sS -i -H 'Host: evil.example:20701' http://127.0.0.1:20701/lab/info
curl -sS -i -H 'Host: 127.0.0.1:1' http://127.0.0.1:20701/lab/info
curl -sS -i -X POST http://127.0.0.1:20701/lab/reset
curl -sS -i -X POST -H 'X-OrderTown-Lab: 0' http://127.0.0.1:20701/lab/reset
curl -sS -i -X POST -H 'X-OrderTown-Lab: 1' -H 'Host: evil.example:20701' http://127.0.0.1:20701/lab/reset
curl -sS -i -H 'Host: localhost:20701' http://127.0.0.1:20701/lab/info
curl -sS -i -X POST -H 'X-OrderTown-Lab: 1' -H 'Host: localhost:20701' http://127.0.0.1:20701/lab/reset
```

PREDICTED, in order: `403 forbidden_host`; `403 forbidden_host`; `400 lab_header_required`; `400 lab_header_required`; `403 forbidden_host` (the Host is judged before the header); `200` with `"application":"modular"`; `200` `{"status":"reset"}`. With the lab off (start without `--lab`) all seven answer `404` `not_found`.

### 6.2 Endpoint reference

Shorthand used below: every `POST` carries `-H 'X-OrderTown-Lab: 1'`. `PORT` is 20701 (modular), 20702 (baseline) or 20703 (service).

| Endpoint | Apps | Request | Success | Failures | Notes |
|---|---|---|---|---|---|
| `POST /lab/reset` | all | no body | `200` `{"status":"reset"}` | guard answers | modular: also clears the event log, the processed-event sets and the cancelled-order sets, restarts every sequence, disarms the failing listener, and runs while holding the bus lock so no delivery is in the middle of it. Service: clears shipments and the sequence, mode `NORMAL` |
| `POST /lab/fail?listener=L` | modular, baseline | `L` is `billing`, `fulfilment`, `inventory`, `ordering` or `none` (exact spelling) | `200` `{"failingListener":"L"}` | `400` `invalid_request` for another value or a missing parameter (the setting is unchanged) | STICKY: while armed, EVERY delivery to that subscriber fails until `none`, a reset or a restart. Baseline accepts only `billing`, `fulfilment`, `none`: `inventory` and `ordering` answer `400` (it has no such subscribers); armed, the named service call throws and the order answers `500` `order_failed` |
| `POST /lab/redeliver?eventId=EVT-NNNNNN` | modular | the id of a logged event | `200` `{"eventId":"EVT-000001","deliveries":4}` | `400` `invalid_request` for a missing or malformed id (the pattern `^EVT-[0-9]{6}$` is checked first); `404` `event_not_found` for an unknown id | re-delivers the recorded event to EVERY subscriber that handles its type, also those that already processed it (they must ignore it and count it); `deliveries` is 4 on a fresh reset. Baseline: `404` `not_found` (after the guard) |
| `POST /lab/redeliver-failed` | modular | no body | `200` `{"redelivered":N,"stillFailing":M}` | guard answers | re-delivers every delivery recorded `FAILED`, ONLY to that subscriber, oldest event first; a delivery that now succeeds becomes `DELIVERED`. While the listener is still armed it changes nothing (`stillFailing` stays). Baseline: `404` `not_found` |
| `GET /lab/events` | modular | | `200` `{"events":[{"eventId","type","orderId","occurredAt","deliveries":[{"subscriber","status"}]}]}` | guard answers | oldest first, at most the last 1000 (`EventLog.MAX_EVENTS`); baseline: `404` `not_found` |
| `GET /lab/info` | all | | modular and baseline `{"application":"modular\|baseline","fulfilmentMode":"in-process\|remote","failingListener":"none\|billing\|...","labEnabled":true}`; service `{"service":"fulfilment","mode":"NORMAL\|FAIL\|SLOW\|EVOLVED","labEnabled":true}` | guard answers | baseline: `fulfilmentMode` is always `in-process` |
| `GET /lab/consistency` | modular, baseline | | `200` the report of [01 Requirements](01-REQUIREMENTS.md) FR-25 | guard answers | modular builds it while holding the bus lock; baseline returns all duplicate counters 0. Service: `404` `not_found` |
| `POST /lab/mode?name=M` | service | `M` is `NORMAL`, `FAIL`, `SLOW` or `EVOLVED` (exact upper case) | `200` `{"mode":"M"}` | `400` `invalid_request` for another value or none (the mode is unchanged) | sticky; `FAIL` answers every `/api/v1/shipments` request `503` `service_unavailable`, `SLOW` sleeps `fulfilment.lab.slow-ms` then answers normally, `EVOLVED` adds `"estimatedDeliveryDays":2` after `status`; health is never affected. The modular app and the baseline answer `404` `not_found` for `/lab/mode` |

PREDICTED sample after one standard order on a fresh reset (timestamps ILLUSTRATIVE; the order of the delivery records is the order the bus recorded them, PREDICTED billing, fulfilment, inventory, ordering):

```bash
# working directory: week-07
curl -sS http://127.0.0.1:20701/lab/events
curl -sS http://127.0.0.1:20701/lab/consistency
curl -sS -X POST -H 'X-OrderTown-Lab: 1' "http://127.0.0.1:20701/lab/redeliver?eventId=EVT-000001"
```

```text
{"events":[{"eventId":"EVT-000001","type":"OrderConfirmed","orderId":"ORD-000001","occurredAt":"2026-01-01T12:00:00Z","deliveries":[{"subscriber":"billing","status":"DELIVERED"},{"subscriber":"fulfilment","status":"DELIVERED"},{"subscriber":"inventory","status":"DELIVERED"},{"subscriber":"ordering","status":"DELIVERED"}]},
            {"eventId":"EVT-000002","type":"InvoiceIssued", ...same four deliveries...},
            {"eventId":"EVT-000003","type":"OrderShipped", ...same four deliveries...}]}
{"consistent":true,"violations":[],"products":[{"productId":"P1","onHand":3,"reserved":0,"available":3},{"productId":"P2","onHand":1,"reserved":0,"available":1}],"orders":1,"invoices":1,"shipments":1,"stuckOrders":0,"duplicateEventsIgnored":{"billing":0,"fulfilment":0,"inventory":0,"ordering":0}}
{"eventId":"EVT-000001","deliveries":4}
```

(The first block is wrapped and abbreviated for reading: the real answer is one line with all three events spelled out.) After the redelivery the four duplicate counters are PREDICTED to grow by at least one for `billing` (a second invoice is refused) while invoices, shipments and stock stay 1, 1 and 3/0/3 (S07-06).

### 6.3 What to use when

| Goal | Endpoint | Remember |
|---|---|---|
| a clean start | `bash scripts/reset.sh all` | in `remote` mode reset BOTH processes |
| break one listener | `POST /lab/fail?listener=billing` | sticky: disarm with `none` or the next order fails too |
| see what happened | `GET /lab/events` then `GET /lab/consistency` | `stuckOrders` is informational; `violations` is not |
| heal | disarm, then `POST /lab/redeliver-failed` | not causally ordered: read section 7 first (known defect 18) |
| prove idempotency | `POST /lab/redeliver?eventId=...` | the answer is 200 and nothing changes except the counters |
| break the service | `POST http://127.0.0.1:20703/lab/mode?name=FAIL` (or `SLOW`) | the mode is runtime state of the service, `NORMAL` after its reset |

### 6.4 Differences between the three guard implementations (documented from the code, UNVERIFIED until run)

| Aspect | modular | baseline | service |
|---|---|---|---|
| lab path detection | normalises the raw URI (percent-decoding, `;x=y`, slashes, dot segments), `lab` compared ignoring case | `;...` removed, then `/lab` or `/lab/` (case-sensitive) on the raw URI and on the servlet path | decoded servlet path, `/lab` or `/lab/` (case-sensitive) |
| `Host` comparison | `127.0.0.1:<port>` exact, `localhost:<port>` ignoring case | stripped and lower-cased, then both forms | both forms ignoring case |
| header value | exactly `1` | `1` after stripping blanks | exactly `1` |
| where the flag is read | `OrderTownProperties` (binder) at each request; the controller is also `@ConditionalOnProperty(... havingValue = "true")` | `Environment` once, as a Boolean, when the filter is created; the controller is always registered (the filter is the gate) | `FulfilmentProperties` at each request; the controller is `@ConditionalOnProperty(... havingValue = "true")` |
| filter order | `HIGHEST_PRECEDENCE + 20` | `HIGHEST_PRECEDENCE + 10` | `HIGHEST_PRECEDENCE + 20` |

In practice the HTTP layer trims header values, so the stripping differences are invisible to `curl`; the path-detection differences matter only for disguised paths, which Spring MVC would not route to the lab controller anyway. The contract (status and `error` of every refusal) is identical and is tested by `LabGuardPlainTest` (modular 7, service 9), `LabGuardFilterPlainTest` (baseline 4), `ModularLabOffTest`, `LabOffTest` and S07-02, S07-12.

## 7. Recovery by redelivery

Nothing heals in the background: there is no retry, no timer and no dead-letter queue. A failed delivery is RECORDED (`FAILED` in `/lab/events`) and stays so until an operator disarms the cause and asks for a redelivery. Disarming alone changes nothing (`ModularBehaviourTest`, `billingFailureHealsStepByStepWithRedeliverFailed`, step 2). The numbers below are what the tests assert (PREDICTED until you run them: verify on the Mac); an order placed with the standard body is ORD-000001 with product P1 (stock 5 on hand before) and total 59000 minor units.

### 7.1 The generic recipe

1. Find the symptom: `GET /api/v1/orders/ORD-000001` for the status, `GET /lab/consistency` for `violations` and `stuckOrders`, `GET /lab/events` for the `FAILED` pairs (subscriber plus event).
2. Remove the cause: `POST /lab/fail?listener=none` (local failure) or `POST http://127.0.0.1:20703/lab/mode?name=NORMAL` (service failure).
3. Replay: `POST /lab/redeliver-failed`. Read `redelivered` (pairs retried) and `stillFailing` (pairs that failed again). `stillFailing` greater than 0 means the cause is still there: go back to step 2, the call is safe to repeat.
4. Verify: the order is `SHIPPED`, `GET /lab/consistency` says `"consistent":true` and `stuckOrders` is 0, `GET /lab/events` shows only `DELIVERED`.

```bash
# working directory: week-07, modular app started with --lab, the standard order placed while billing was armed
curl -sS -X POST -H 'X-OrderTown-Lab: 1' "http://127.0.0.1:20701/lab/fail?listener=none"
curl -sS -X POST -H 'X-OrderTown-Lab: 1' http://127.0.0.1:20701/lab/redeliver-failed
curl -sS http://127.0.0.1:20701/api/v1/orders/ORD-000001
curl -sS http://127.0.0.1:20701/lab/consistency
```

PREDICTED: `{"failingListener":"none"}`, then `{"redelivered":1,"stillFailing":0}`, then the order with `"status":"SHIPPED"`, then `"consistent":true` and `"stuckOrders":0`.

### 7.2 Per armed listener (in-process mode, one standard order, then disarm and `redeliver-failed`)

| Armed listener | Symptom while armed (PREDICTED, from the tests) | Missed pairs | `redelivered` after disarming | After healing |
|---|---|---|---|---|
| `billing` | order `CONFIRMED`, no invoice, stock P1 on hand 5, reserved 2, available 3; one event in the log, billing `FAILED`; `stuckOrders` 1, `consistent` true | billing missed OrderConfirmed | 1 | the chain ran on: invoice (59000), shipment SHP-000001, stock commit to 3/0/3, 3 events all `DELIVERED`, order `SHIPPED`, consistent |
| `fulfilment` | the order answers `INVOICED`; invoice exists; `GET /api/v1/shipments/ORD-000001` is `404` `shipment_not_found`; stock 5/2/3; fulfilment `FAILED` on events 1 and 2; `stuckOrders` 1, `consistent` true, `shipments` 0. A cancel of this order answers `409` `invalid_transition` and keeps the reservation | fulfilment missed OrderConfirmed and InvoiceIssued | 2 | replayed in event order (fulfilment remembers the lines from the first event), shipment SHP-000001, stock 3/0/3, one invoice, order `SHIPPED` |
| `inventory` | the order answers `SHIPPED` but the stock was never committed: 5/2/3 (known defect 4 of the brief); `consistent` FALSE with at least one violation; inventory `FAILED` on all three events | inventory missed three events | 3 | stock 3/0/3, order `SHIPPED`, all `DELIVERED`, `violations` empty, consistent |
| `ordering` | the order stays `CONFIRMED` while invoice and shipment exist and the stock is committed (3/0/3); `consistent` FALSE with at least one violation | ordering missed three events | 3 | replayed through `INVOICED` to `SHIPPED`, all `DELIVERED`, consistent |

The same arm and heal drills exist in the baseline for `billing` and `fulfilment` through `/lab/fail`, but the baseline has no event log and no `redeliver-failed`: its recovery is a manual repair that this lab does not provide (that asymmetry is deliberate, see [01 Requirements](01-REQUIREMENTS.md) and the baseline notes in [README](../README.md)). In the baseline an armed service call throws and the order answers `500` `order_failed`; after `/lab/fail?listener=none` a new order works, the failed one needs a `bash scripts/reset.sh baseline`.

### 7.3 Remote mode: the fulfilment service is the cause

Start both processes (`bash scripts/start.sh --app fulfilment --lab`, then `bash scripts/start.sh --app modular --lab --fulfilment-mode remote`; see section 1 and [07 Configuration](07-CONFIGURATION.md)).

| Step | Command (lab headers omitted for brevity: every POST carries `X-OrderTown-Lab: 1`) | PREDICTED effect |
|---|---|---|
| 1 | `POST :20703/lab/mode?name=FAIL` | `{"mode":"FAIL"}`; the service answers every `/api/v1/shipments` request `503` `service_unavailable`; its health stays up |
| 2 | place the standard order on :20701 | the order answers `INVOICED`; exactly ONE attempt reached the service (the client has no retry); `/lab/events` shows fulfilment `FAILED` on InvoiceIssued; `stuckOrders` 1, `consistent` true (a stuck order is not a violation) |
| 3 | `POST :20701/lab/redeliver-failed` while the service is still in `FAIL` | `stillFailing` 1; the order stays `INVOICED`; one more attempt reaches the service |
| 4 | `POST :20703/lab/mode?name=NORMAL` | `{"mode":"NORMAL"}` |
| 5 | `POST :20701/lab/redeliver-failed` | `{"redelivered":1,"stillFailing":0}`; order `SHIPPED`, shipment SHP-000001, stock 3/0/3, three events `DELIVERED`, consistent |
| 6 | `GET :20703/lab/info` and `GET :20703/api/v1/shipments/ORD-000001` | one shipment in the service: the replay produced it exactly once |

`SLOW` behaves like `FAIL` from the modular side when the sleep exceeds the 2000 ms request timeout (`fulfilment.lab.slow-ms` against `ordertown.fulfilment.read-timeout-ms`, [07 Configuration](07-CONFIGURATION.md)): the call times out, the delivery is `FAILED`, and the CLIENT cannot know whether the service shipped anyway. That is why the service accepts a repeated request for the same order and answers it as a replay (PREDICTED: the response carries `Idempotent-Replay: true` and the same shipment id, S07-09 and the shared service contract). If a timed-out call did ship, the redelivery therefore does not create a second shipment. If you reset ONLY the modular app in `remote` mode while the service still holds the shipment, the next ORD-000001 meets the old shipment with a different payload and the service answers `409` `shipment_conflict`: reset both (`bash scripts/reset.sh all`).

### 7.4 The hazard: redelivery is not causally ordered (known defect 18)

`redeliver-failed` replays per subscriber in LOG ORDER. Take this sequence: billing armed, standard order placed (billing misses OrderConfirmed), the customer cancels (`POST /api/v1/orders/ORD-000001/cancel`, `200`; billing misses OrderCancelled too), billing disarmed, `redeliver-failed`. PREDICTED, from `ModularBehaviourTest.redeliverFailedInLogOrderIssuesAnInvoiceForACancelledOrderAndTheReportDetectsIt`: `redelivered` 2, `stillFailing` 0; billing handles OrderConfirmed BEFORE it learns of the cancellation and issues an invoice for a CANCELLED order. The order status stays `CANCELLED`, there is no shipment (fulfilment knew about the cancel), stock is 5/0/5, and `/lab/consistency` says `"consistent":false` with a violation that names ORD-000001.

| Rule for the operator | Why |
|---|---|
| after ANY `redeliver-failed`, read `/lab/consistency` before declaring victory | the replay can create a state that no single event explains; the report is the detector, not the cure |
| if an order was cancelled while a listener was down, replay the CANCELLATION first with `POST /lab/redeliver?eventId=EVT-nnnnnn` (the id of the OrderCancelled event in `/lab/events`), then `redeliver-failed` | a delivered cancel marks the order cancelled in billing, and the late OrderConfirmed is then ignored and counted (the safe-order variant is tested in the same class, the late events are ignored and no new event is published) |
| do not use `redeliver-failed` as a routine | a production system needs causal order, per-aggregate sequencing or an outbox; this lab shows the gap on purpose (see [17 Verification](17-VERIFICATION.md), section 8 item 18) |

The remedy for an invoice that already exists for a cancelled order is not in this lab: reset and replay the scenario. The report is the evidence that the defect is observable.

## 8. Troubleshooting

### 8.1 Where is the order stuck?

```mermaid
flowchart TD
    S["the order is not SHIPPED: GET /api/v1/orders/ORD-000001"] --> Q{"status"}
    Q -->|"CONFIRMED"| B["billing did not issue the invoice, or ordering missed the later events: GET /lab/events, look for FAILED"]
    Q -->|"INVOICED"| F{"remote mode?"}
    Q -->|"CANCELLED"| C["a cancel won: check /lab/consistency for an invoice of a cancelled order (section 7.4)"]
    Q -->|"SHIPPED but the stock or the report is wrong"| I["inventory or ordering missed events: GET /lab/consistency, violations"]
    F -->|"no"| L["local fulfilment failed or is armed: GET /lab/info, failingListener"]
    F -->|"yes"| R["service down, slow or in FAIL: GET :20703/actuator/health and GET :20703/lab/info"]
    B --> H["disarm the cause, POST /lab/redeliver-failed, verify (section 7.1)"]
    L --> H
    R --> H
    I --> H
```

### 8.2 Symptom table

| Symptom | Likely cause | Check | Fix |
|---|---|---|---|
| `start.sh` prints `app <app> is already running (pid N): stop it first with: bash scripts/stop.sh <app>` | a live pid file of the same app | `bash scripts/health.sh` | `bash scripts/stop.sh <app>`, then start again |
| `ERROR: port 20701 is already in use by a process that is not ours` (or 20702, 20703) | a foreign process holds the port; `start.sh` never stops it | the owner hint printed below the message (verify the hint on the Mac) | stop or move that process; the ports are fixed and `--port` is refused |
| `--port is not offered: the ports are fixed (20701, 20702, 20703)` | an attempt to choose a port | n/a | none: this is a deliberate refusal ([07 Configuration](07-CONFIGURATION.md)) |
| `start.sh` exits 1 after about 60 s and prints the last 30 log lines | the app did not become ready (a startup refusal, a wrong JDK, a port race) | `.run/<app>.log`; the refusal table of [07 Configuration](07-CONFIGURATION.md) | fix the named property, or set the JDK 21 path per [02 Setup](02-SETUP.md) |
| `--fulfilment-url needs --fulfilment-mode remote`, `--fulfilment-mode is only valid for --app modular`, `--heap must look like 256m or 2g` | a refused flag combination | the message | correct the command; nothing was started |
| the modular app refuses to start in `remote` mode | `ordertown.fulfilment.url` missing or not a loopback `http` URL, or an unknown mode | the log line of the startup check | pass `--fulfilment-url` correctly or leave the default `in-process` |
| every `/lab/**` request answers `404` `not_found` | the lab flag is off (the default) | `cat .run/<app>.lab` (written at start) | stop, then `start.sh --app <app> --lab` |
| `/lab/**` answers `403` `forbidden_host` | the `Host` header is not `127.0.0.1:<port>` or `localhost:<port>`: a proxy, an IPv6 `[::1]` URL, a hand-written `Host`, or a request through a hostname | the URL you typed | use `http://127.0.0.1:<port>/...` or `http://localhost:<port>/...` |
| `POST /lab/...` answers `400` `lab_header_required` | the header is missing or its value is not exactly `1` | the command line | add `-H 'X-OrderTown-Lab: 1'` |
| `POST /lab/fail?listener=...` answers `400` `invalid_request` | a value outside `billing`, `fulfilment`, `inventory`, `ordering`, `none` (the baseline: only `billing`, `fulfilment`, `none`) | the app on that port | use an accepted value (the setting is unchanged) |
| `POST /lab/redeliver` answers `404` `event_not_found` | the id is not in the log (it holds 1000 events; a reset empties it) | `GET /lab/events` | use an id from the log |
| `/lab/redeliver`, `/lab/redeliver-failed` or `/lab/events` answer `404` `not_found` on port 20702 | the baseline has no event bus: these endpoints do not exist there | none | expected: use the modular app |
| orders answer `500` `order_failed` on the baseline | a failing service is armed (`/lab/fail`) | `GET :20702/lab/info` | `POST /lab/fail?listener=none`, then reset |
| every order of the modular app stays `CONFIRMED` | a sticky failure is armed on billing | `GET /lab/info`: `failingListener` | `none`, then `redeliver-failed` |
| the shipment answers `409` `shipment_conflict` in remote mode | one-sided reset: the service still holds the shipment of an order id that the modular app has reused | `GET :20703/api/v1/shipments/ORD-000001` | `bash scripts/reset.sh all` |
| orders in remote mode answer `INVOICED` right after the start | the service is not running, or not ready, or in `FAIL` / `SLOW` | `bash scripts/health.sh`; `GET :20703/lab/info` | start the service first, set `NORMAL`, then section 7.3 |
| `curl` answers `Connection refused` | the app is not running | `bash scripts/health.sh` (exit 2 when nothing runs) | `start.sh --app <name>` |
| `/lab/consistency` reports `"consistent":false` | a stock invariant or an order/invoice/shipment disagreement | the text of `violations` | section 7.2 and 7.4; if none applies, `reset.sh` and replay the scenario |
| `stuckOrders` greater than 0 but `consistent` true | an order is waiting for a missed delivery | `GET /lab/events` for the `FAILED` pair | section 7.1; stuck orders are informational |
| `POST /api/v1/orders` answers `400` `invalid_request` for a large or empty body | the request cap is 16 KiB (an empty body is refused too) | the body size | send a smaller body (the cap is not configurable, [07 Configuration](07-CONFIGURATION.md)) |
| `Unsupported class file major version` or a `release version 21 not supported` message during the build | the wrong JDK is first on the PATH | `java -version` | per [02 Setup](02-SETUP.md): `PATH="<JDK21_HOME>/bin:$PATH"` for that one command; never export `JAVA_HOME` globally |
| the scripts print `ignored` variables | an `OT_`, `ORDERTOWN_`, `FULFILMENT_`, `SPRING_`, `SERVER_`, `MANAGEMENT_` or `JAVA_TOOL_OPTIONS` variable was exported | the printed list | none: `start.sh` scrubs them on purpose; use flags or `.env` (`OT_HEAP` only) |

The exact startup-refusal wording and the port-owner hint are the least certain rows (UNVERIFIED: read the app log and [07 Configuration](07-CONFIGURATION.md) for the verbatim text). When a result disagrees with a prediction in this file, [17 Verification](17-VERIFICATION.md) says what to check first before blaming the code.

### 8.3 Collecting evidence before you reset

A reset destroys the evidence (event log, counters, sequences). Before `reset.sh`:

```bash
# working directory: week-07
mkdir -p .run/evidence
curl -sS http://127.0.0.1:20701/lab/events      > .run/evidence/events.json
curl -sS http://127.0.0.1:20701/lab/consistency > .run/evidence/consistency.json
curl -sS http://127.0.0.1:20701/lab/info        > .run/evidence/info.json
tail -n 200 .run/modular.log                    > .run/evidence/modular.log.txt
```

The files hold fictional lab data only. `.run/` is local runtime state: do not commit it and do not copy it to another machine (verify that `.gitignore` covers it on the Mac).

## 9. Operational limits and honest status

| Limit | Consequence |
|---|---|
| everything is in memory | a restart is also a reset; there is nothing to back up and nothing to restore |
| one JVM per app, one dispatch loop, one bus-wide lock | the lab shows correctness, not capacity; no throughput or latency claim is made here, and none about modular versus baseline ([11 Performance](11-PERFORMANCE.md) has blank measurement tables) |
| the event log keeps the last 1000 events | an older event cannot be redelivered by id after it has been evicted |
| there is no authentication | the lab guard is a browser guard only; keep the apps bound to 127.0.0.1 ([12 Security](12-SECURITY.md)) |
| there is no retry, no dead-letter queue, no outbox | recovery is manual redelivery, in the order of section 7 |
| redelivery is not causally ordered | known defect 18; read section 7.4 |
| the runbook is a prediction | every output above is PREDICTED or ILLUSTRATIVE; nothing was executed when this file was generated |

Related documents: [02 Setup](02-SETUP.md) for the first build, [07 Configuration](07-CONFIGURATION.md) for every property, [09 Scenarios](09-SCENARIOS.md) for the scripted runs of these drills, [10 Testing](10-TESTING.md) for the tests quoted here, [17 Verification](17-VERIFICATION.md) for the checks and the results template, [20 Incidents and RCA](20-INCIDENTS-AND-RCA.md) for the narrated failures.
