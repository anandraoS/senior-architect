# 09 - Scenarios (S07-01 .. S07-12)

Status: GENERATED / NOT EXECUTED. Nothing in this document was compiled or run: no Maven, no JVM, no curl, no script, no scenario. Every outcome below is labelled PREDICTED (derived from stated assumptions and from reading the scripts and the code), ILLUSTRATIVE (a worked example) or ESTIMATE. Measured-result tables are blank on purpose and stay blank until the owner fills them from a real run on the Mac.
Commands that depend on macOS, Maven resolution, ArchUnit 1.4.1, build-helper-maven-plugin 3.6.0 or Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3 behaviour are marked "verify on the Mac" and tied to a check id of [17-VERIFICATION.md](17-VERIFICATION.md) (check ids C-01 .. C-20). Defects and limits found by reading are listed in its section 8 and cited here as "17 section 8 item N".
All data is fictional and simulated: the shop "OrderTown", customer `C-100`, product `P1` "Notebook" (INR 250.00 = 25000 minor units, stock 5) and `P2` "Desk Lamp" (INR 1,200.00 = 120000 minor units, stock 1), the carrier `SIMPOST`. There is no database, no token and no password anywhere in this week; no command below carries a secret.

Related documents: [08-RUNBOOK.md](08-RUNBOOK.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [05-NOTES.md](05-NOTES.md), [17-VERIFICATION.md](17-VERIFICATION.md), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md), [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md), [../../00-foundation/ARCHITECTURE_CATALOG.md](../../00-foundation/ARCHITECTURE_CATALOG.md).

## 1. How the scenarios are built

Every scenario is a self-contained bash script [`scenarios/S07-NN.sh`](../scenarios/S07-01.sh) (bash 3.2 compatible, run as `bash scenarios/S07-NN.sh` or `bash scripts/run-scenario.sh S07-NN`, working directory `week-07`). It drives the SAME black-box HTTP calls against the modular app (port 20701) and the tightly coupled baseline (20702), or against the modular app and the extracted fulfilment service (20703), or it runs Maven (S07-05) or the Coupling tool and refusal starts (S07-12). It prints evidence, evaluates assertions printed as `PASS` or `FAIL`, and ends with
`scenario_result=PASS|FAIL assertions=N failed=M` (exit 0 for PASS, 1 for FAIL, 2 when a precondition is missing and nothing was asserted). The assertion helpers live in `scripts/lib.sh`: `assert_eq`, `assert_ne`, `assert_ge`, `assert_contains`, `assert_not_contains`, `finish_assertions`; the request helpers are `api NAME METHOD PATH [BODY] [curl args]` (sets `HTTP_CODE`, `HTTP_BODY`, `HTTP_HEADERS`; a POST below `/lab/` automatically carries `X-OrderTown-Lab: 1` unless a scenario asks otherwise), `http_call METHOD URL [curl args]`, `std_order NAME` (the standard order of `C-100`, 2 x `P1`), `lab_reset`, `lab_fail`, `lab_mode`, `json_val`. Output is kept in `.run/results/` (`result_file`).
Each script puts its cleanup trap inside the `tee` group, so the trap that stops the apps it started runs in the shell that started them (`scenario_cleanup`: `kill_background_jobs`, then `stop_app` for every app in `STARTED`), also on failure and on Ctrl-C (`trap 'exit 130' INT TERM HUP`).
A PASS means "the scripted assertions held on that run on that machine". It is never a performance claim and never a verdict on which structure is better. The scenarios assert correctness, parity and boundary properties only (exact status codes, error codes, balances, counters, rule and test counts, startup refusals, Coupling directions). No scenario compares the throughput or latency of modular and baseline and none may be read that way (brief section 10). The only timed assertion is the bound of S07-10 (a request returns within 10 seconds although the service would take 4), which measures the client timeout, not a structure.

Five facts shape every assertion:

1. One contract, two implementations. The scenarios never look inside an application; they compare what an HTTP client can see. A parity assertion compares a normalised body (timestamps replaced by a constant) or a `status:error` signature of the first app with that of the second.
2. Message texts are free. The contract compares status and `error` code; the error body must have exactly the three fields `status`, `error`, `message` in that order, and the scenarios check that SHAPE with a regular expression.
3. The baseline is deliberately flawed (ADR-001, [ADR-001](adr/ADR-001-modular-monolith-with-a-measured-tightly-coupled-baseline.md)). Where the apps differ (an injected failure: modular 201 with a recorded `FAILED` delivery, baseline 500 `order_failed`), the scenario says so and asserts each side's own documented behaviour. The baseline has no events, no `/lab/events`, no redelivery (404 `not_found`).
4. The extraction scenarios (S07-09, S07-10, S07-11) need the third process, `fulfilment-service` on 20703, and start the modular app with `--fulfilment-mode remote`. The check that the service is reachable happens at call time, not at startup.
5. Every scenario that mutates state calls `POST /lab/reset` first (`lab_reset`), so ids restart at `ORD-000001`, `INV-000001`, `SHP-000001`, `EVT-000001`, the failing listener is `none`, the event log and the processed-event sets are empty. All `/lab/**` requests pass the lab guard (flag, then Host `127.0.0.1:<port>` or `localhost:<port>`, then for POST the header `X-OrderTown-Lab: 1`); the scripts add the header for you.

The scenarios fall into four kinds:

| Kind | Scenarios | Behaviour | Exit 2 (precondition not met) |
|---|---|---|---|
| two apps (modular and baseline) | S07-01, S07-02, S07-03, S07-04, S07-07 | start both JVMs with `--lab`, run the same calls on each, stop both in the EXIT trap | `curl` or `java` missing, a jar missing (`bash scripts/build.sh all`) |
| modular alone | S07-06, S07-08 | one JVM, in-process fulfilment | the modular jar missing |
| modular plus fulfilment service | S07-09, S07-10, S07-11 | service on 20703, modular in `remote` mode (S07-09 starts the modular app in-process first) | a jar missing |
| Maven or tool and refusal starts | S07-05 (Maven), S07-12 (Coupling tool, refused starts, lab off and on) | S07-05 runs `bash scripts/test.sh modular --tests CLASS`; S07-12 runs `bash scripts/compare.sh --format flat`, `start.sh` refusals and `java -jar` refusals bounded to 60 s each | S07-05 `mvn` or `java` missing; S07-12 a jar missing |

Exit status 2 means "nothing was asserted": `run-scenario.sh` prints a hint, and `all` counts it as FAIL. `bash scripts/run-scenario.sh all` never builds anything and never starts anything on its own account except what each scenario starts itself; it stops every app before each scenario and after the last one (stopping is not starting) and keeps going after a failure. Its final line is `passed=N failed=M skipped=K total=12 assertions=A assertion_failures=B`. PREDICTED (UNVERIFIED until run, jars built, Maven able to resolve): `passed=12 failed=0 skipped=0 total=12 assertions=713 assertion_failures=0`. The prediction would be wrong if the build or a dependency does not resolve (C-01, C-02, C-03), if a Boot 4 / Jackson 3 / Spring 7 behaviour differs (strict JSON, error mapping, startup refusal text: S07-02, S07-12), if a macOS tool differs (`lsof`, `/dev/tcp`, `ps -p`: 17 section 8 item 15), or if a timing bound is not met on a loaded machine (S07-10). No scenario uses the SKIPPED convention (`skip_scenario` exists in `lib.sh`; none of the twelve calls it); a SKIPPED scenario would never be a PASS.

The failure-first workflow of the scenarios (spec 7A.A), adapted to the modular-monolith lab:

```mermaid
flowchart LR
    A["Known state: P1 5, P2 1, no orders, fixture restored by a start or POST /lab/reset"] --> B["Baseline run: the standard order, C-100 orders 2 x P1"]
    B --> C["Fault injection: 39 invalid requests, a race for the last unit, a failing listener, a duplicate or late event, a failing or slow service, a bad configuration, a hostile Host header"]
    C --> D["Observation: HTTP status and error code, stock, /lab/consistency, /lab/events, test.sh summary line, Coupling keys"]
    D --> E["Hypotheses and the evidence that separates them"]
    E --> F["Root cause, fix in the module, retest with the same script"]
    F --> G["Rollback and cleanup: POST /lab/reset, the trap stops the apps, bash scripts/stop.sh all"]
```

The system under test (SIMULATED infrastructure on one laptop: up to three JVMs on loopback; no database, no broker, no container; the event bus is an in-process queue and every module store is an in-memory map):

```mermaid
flowchart LR
    S["scenario script (bash and curl: simulated shop client)"] --> M["modular app 20701 (five modules, in-process event bus, in-memory stores)"]
    S --> B["baseline app 20702 (one synchronous call chain, shared repositories, SIMULATED tangle)"]
    S --> F["fulfilment service 20703 (extracted module, SIMULATED separate service)"]
    M -.->|"mode remote: HttpFulfilmentPort, connect 500 ms, request 2000 ms"| F
    T["scenario script (Maven, Coupling tool, refused starts)"] --> R["apps/modular and apps/baseline sources, surefire reports, ArchUnit rules, tools/Coupling.java"]
```

Index. Assertion counts were RECOUNTED by reading the `assert_*` and `expect` lines of each script, expanding the loops and helper functions, and they agree with the script headers: 50 + 294 + 54 + 52 + 10 + 31 + 50 + 35 + 30 + 37 + 17 + 53 = 713. Every assertion is unconditional. Durations are ESTIMATES taken from the script headers, not measurements.

| ID | Title | Script | Needs | Fault or control | Property proven | Asserted | Duration (ESTIMATE) |
|---|---|---|---|---|---|---|---|
| S07-01 | The standard order gives the same result in the modular app and in the baseline | [`S07-01.sh`](../scenarios/S07-01.sh) | modular, baseline | the standard order (2 x P1) | one contract, two structures | 50 | 1 to 2 min |
| S07-02 | Invalid requests are refused the same way, and the lab guard holds on both | [`S07-02.sh`](../scenarios/S07-02.sh) | modular, baseline | 39 invalid requests, 7 refused lab requests | error parity, strict JSON, order of checks, the lab guard | 294 | 1 to 3 min |
| S07-03 | The inventory invariant: nothing is reserved on a rejection, two lines are all or nothing, a race for the last unit has one winner | [`S07-03.sh`](../scenarios/S07-03.sh) | modular, baseline | too much stock, mixed lines, 10 parallel orders for P2, 8 for P1 | all-or-nothing reservation under one lock | 54 | 1 to 3 min |
| S07-04 | The order lifecycle: a shipped order cannot be cancelled, a cancelled order cannot be cancelled again, a cancel releases the stock | [`S07-04.sh`](../scenarios/S07-04.sh) | modular, baseline | cancel of SHIPPED, cancel twice, unknown ids, armed billing | the state machine and the release of the reservation | 52 | 1 to 2 min |
| S07-05 | Module boundaries are enforced by tests: the rules pass and every violation probe is caught | [`S07-05.sh`](../scenarios/S07-05.sh) | mvn, java | `ModuleBoundaryTest`, `ModuleBoundaryViolationProbeTest` | the module rule as an executable fitness function | 10 | 2 to 6 min |
| S07-06 | A duplicate event does not duplicate the invoice, the shipment or the stock movement | [`S07-06.sh`](../scenarios/S07-06.sh) | modular | `POST /lab/redeliver` of one event twice, then the whole log | idempotent consumers | 31 | 1 min |
| S07-07 | A failing listener heals by redelivery in the modular app and leaves a stuck order in the baseline | [`S07-07.sh`](../scenarios/S07-07.sh) | modular, baseline | `POST /lab/fail?listener=billing` | eventual consistency versus a half-applied call chain | 50 | 1 to 2 min |
| S07-08 | A cancelled order ignores late events when the cancellation is seen first, and the redelivery order decides when it is not | [`S07-08.sh`](../scenarios/S07-08.sh) | modular | Part A causal redelivery, Part B `redeliver-failed` (known defect 18) | late events are ignored and counted; the hazard of non-causal replay | 35 | 1 min |
| S07-09 | Extracting fulfilment into a service changes nothing for the customer | [`S07-09.sh`](../scenarios/S07-09.sh) | modular, fulfilment | `ordertown.fulfilment.mode` in-process versus remote | the explicit interface `FulfilmentPort` | 30 | 1 to 2 min |
| S07-10 | A failing or slow service leaves the order INVOICED within a bound, and redelivery ships it without a duplicate | [`S07-10.sh`](../scenarios/S07-10.sh) | modular, fulfilment | service mode FAIL, then SLOW (4000 ms) | bounded timeouts, recovery by redelivery, idempotent callee | 37 | 1 to 2 min |
| S07-11 | Backward-compatible contract evolution: the service adds a field and the monolith keeps working | [`S07-11.sh`](../scenarios/S07-11.sh) | modular, fulfilment | service mode EVOLVED (`estimatedDeliveryDays`) | the tolerant reader | 17 | 1 to 2 min |
| S07-12 | The Coupling tool measures the difference; the shop refuses unsafe configuration, hides its lab by default and guards it when on | [`S07-12.sh`](../scenarios/S07-12.sh) | java, curl, jars | tool run, 6 refused starts, lab off, lab on with hostile requests | measurable coupling directions, fail-fast startup, the lab guard | 53 | 2 to 5 min |

Recount arithmetic (each term is the number of assertions that EXECUTE, loops expanded):

| ID | Recount |
|---|---|
| S07-01 | 2 apps x 23 + 4 parity = 50 (the 27 assertion lines of the script: 23 in the loop, 4 in the second-app branch) |
| S07-02 | 2 apps x 146 + 2 parity = 294; per app 39 table cases x 3 = 117, + 3 (no stock reserved, no order created) = 120, + 7 refused lab requests x 3 = 21 gives 141, + 4 for the two accepted ones gives 145, + 1 plain `/lab/info` = 146 |
| S07-03 | 2 apps x 27 = 54; per app 7 + 6 + 8 + 6 |
| S07-04 | 2 apps x 26 = 52 |
| S07-05 | 2 classes x 5 = 10 (the five assertions of `run_class`) |
| S07-06 | 2 + 4 + 4 + 6 + 12 + 3 = 31 (the three redeliveries of the whole log sit in one loop line) |
| S07-07 | modular 10 + 13 + 7 = 30, baseline 20, total 50 |
| S07-08 | Part A 3 + 4 + 3 + 2 + 13 = 25, Part B 10, total 35 |
| S07-09 | 4 + 5 + 18 + 3 = 30 (the 18 parity assertions sit in helper loops) |
| S07-10 | 11 + 7 + 19 = 37 |
| S07-11 | 3 + 4 + 10 = 17 |
| S07-12 | 9 + 12 + 13 + 19 = 53 |
| total | 713 |

Recommended order for a first run on the Mac (verify on the Mac): the database-free, app-free scenario first (S07-05, Maven only; it also proves the resolution of ArchUnit and the contract sources, C-02 and C-03), then S07-01 (the cheapest proof that both jars start and agree), S07-06 and S07-08 (one JVM), S07-02, S07-03, S07-04, S07-07, then the extraction trio S07-09, S07-10, S07-11, then S07-12, then `bash scripts/run-scenario.sh all` for the full table. Run ONE scenario at a time: they share the ports 20701 .. 20703 and `.run/`. Expected total for `all` (ESTIMATE): 12 to 30 minutes after the first Maven download; JVM starts (about 20 in total) and the two Maven runs of S07-05 dominate.

Reading the result tables: every "x.8 Results (blank)" table below has the same columns and is filled by the owner from `.run/results/last-S07-NN.txt` (never edit a PREDICTED line afterwards; a wrong prediction is a lesson).

## 2. S07-01 The standard order gives the same result in the modular app and in the baseline

### 2.1 Purpose and business impact

Customer `C-100` orders 2 x `P1` "Notebook". Whatever the internal structure of the shop (five modules that talk through events, or one tangled call chain), the customer must see the same business result: an order of 50000 minor units that ends `SHIPPED`, an invoice of 50000 + 9000 tax = 59000, the shipment `SHP-000001`, and stock that goes from on hand 5 to on hand 3 with nothing reserved. Equal behaviour is what makes the structural comparison of the rest of the week fair. Proves: one HTTP contract implemented two ways (the shared `OrderTownContract`, 60 tests, runs once per app, [10-TESTING.md](10-TESTING.md)). It does NOT prove that the two are equally easy to change; that is S07-05 and S07-12.

### 2.2 How to run

```bash
# working directory: week-07
bash scripts/build.sh all                  # three jars (-Dmaven.test.skip=true)
bash scripts/run-scenario.sh S07-01        # starts and stops modular and baseline itself
bash scenarios/S07-01.sh                   # the same, directly
```

Needs: Java 21, `curl`, the two jars `apps/modular/target/ordertown-modular.jar` and `apps/baseline/target/ordertown-baseline.jar`, ports 20701 and 20702 free. A missing jar exits 2 with one line.

### 2.3 Steps

1. For each app in the order modular, baseline: stop a leftover instance, `start_app NAME` (lab mode on).
2. `lab_reset`; `GET /lab/info`; `GET /api/v1/stock/P1` (before); `std_order` (`POST /api/v1/orders` with `C-100`, 2 x `P1`); `GET /api/v1/invoices/ORD-000001`; `GET /api/v1/shipments/ORD-000001`; `GET /api/v1/stock/P1` (after); `GET /lab/consistency`.
3. The order, invoice, shipment and consistency bodies of the first app are kept with every `createdAt`, `issuedAt`, `shippedAt` and `occurredAt` replaced by a constant; the second app's bodies are compared with them.

### 2.4 Fixed assertions (50 = 2 x 23 + 4)

Per app (23): `/lab/info` names the app (1); before: P1 on hand 5, reserved 0 (2); the order answers 201, `orderId` `ORD-000001`, status `SHIPPED`, `totalMinor` 50000 (4); the raw order body keeps the contract field order `orderId, customerId, status, lines, totalMinor, currency, createdAt` (1); the invoice answers 200, `invoiceId` `INV-000001`, subtotal 50000, tax 9000, total 59000 (5); the shipment answers 200, `shipmentId` `SHP-000001`, `trackingCode` `TRK-000001`, carrier `SIMPOST` (4); after: on hand 3, reserved 0, available 3 (3); consistency `true`, `"violations":[]`, `stuckOrders` 0 (3). Parity (4, once, for the second app): the order, invoice, shipment and consistency bodies equal those of the first app.

### 2.5 PREDICTED outcome

Both apps answer 201 with `ORD-000001` `SHIPPED`, invoice `INV-000001` 59000 (tax 9000 = (50000 x 18 + 50) / 100), shipment `SHP-000001` with `TRK-000001`, stock on hand 3 reserved 0 available 3, and a consistency report that says consistent with no violation and no stuck order. On the modular app the event log holds `EVT-000001` `OrderConfirmed`, `EVT-000002` `InvoiceIssued`, `EVT-000003` `OrderShipped`, each with four delivery records (S07-06 reads it).

### 2.6 What a failure means

A start failure: a missing jar or a busy port (read `.run/NAME.log`). An order that stays `CONFIRMED` or `INVOICED`: a downstream step did not run (modular: a subscriber failed, read `GET /lab/events`; baseline: the call chain stopped). A different invoice total: the tax rule differs between the apps. A parity failure names the body that differs: compare the field order of the records.

### 2.7 Property proven, fix, rollback

Property: behaviour independent of structure. Fix: keep the contract of the brief identical in both apps and re-run the shared contract suite (`bash scripts/test.sh all`). Rollback: none (the lab reset restores the fixture; nothing outside `.run/` is written).

### 2.8 Results (blank)

| Run date | passed / total assertions | failed | REPORT ONLY duration | notes |
|---|---|---|---|---|
| | | | | |

## 3. S07-02 Invalid requests are refused the same way, and the lab guard holds on both

### 3.1 Purpose and business impact

Client teams write one error handler. If the modular shop answers a malformed order with 400 and the baseline with 422, or one of them leaks a framework error page, every client needs special cases and a later structural migration silently changes the API. The contract fixes status and error code for every kind of invalid request and an error body of exactly `status`, `error`, `message`. The lab endpoints can destroy the shop state, so every `/lab/**` request must also pass the lab guard: a `Host` header of `127.0.0.1:PORT` or `localhost:PORT` (else 403 `forbidden_host`; this stops DNS rebinding) and, for POST, `X-OrderTown-Lab: 1` (else 400 `lab_header_required`; a custom header forces a CORS preflight that no endpoint answers, which stops simple cross-origin POSTs; 17 section 8 item 5 says plainly that this is not authentication).

### 3.2 How to run

```bash
# working directory: week-07
bash scripts/run-scenario.sh S07-02
```

Needs: Java 21, `curl`, both jars, ports 20701 and 20702.

### 3.3 Steps

For each app: `lab_reset`, then the 39 requests of the table below through `api` or `http_call`, then `GET /api/v1/stock/P1`, `GET /api/v1/stock/P2`, `GET /api/v1/orders`, then the 7 refused lab requests and the 2 accepted ones. The `status:error` pairs of the app are collected in a signature and the second app's signatures are compared with the first's.

### 3.4 The 39 table cases (status, error code)

| Cases | Request | Expected |
|---|---|---|
| 01 to 03 | `GET /products/NOPE`, `GET /products/bad_id`, `GET /stock/NOPE` | 404 `product_not_found` |
| 04, 05 | `GET /orders/ORD-999999`, `GET /orders/notanid` | 404 `order_not_found` |
| 06, 07 | `GET /invoices/ORD-999999`, `GET /shipments/ORD-999999` | 404 `invoice_not_found`, 404 `shipment_not_found` |
| 08 | `POST /orders/ORD-999999/cancel` | 404 `order_not_found` |
| 09 to 23 | malformed JSON; trailing tokens; unknown property; unknown property inside a line; duplicate property; quantity as a string; quantity 2.5; quantity beyond the int range; missing `customerId`; missing `lines`; empty body; `customerId` not matching its regex; `productId` not matching its regex; `lines` not an array; a JSON array instead of an object | 400 `invalid_request` |
| 24 to 26 | empty `lines`; six lines; the same `productId` twice | 422 `invalid_lines` |
| 27 to 29 | quantity 0, 101, -1 | 422 `invalid_quantity` |
| 30 | unknown product `P9` | 404 `product_not_found` |
| 31 | `P2` x 2 against a stock of 1 | 422 `insufficient_stock` |
| 32, 33 | `text/plain`; `application/json; charset=ISO-8859-1` | 415 `unsupported_media_type` |
| 34 | `GET /api/v1/nothing-here` | 404 `not_found` |
| 35, 36 | `DELETE /api/v1/orders`, `POST /api/v1/products` | 405 `method_not_allowed` |
| 37 | duplicate `productId` together with a bad quantity | 422 `invalid_lines` (lines are judged before quantities) |
| 38 | unknown product with quantity 0 | 422 `invalid_quantity` (quantities before existence) |
| 39 | insufficient `P2` line followed by an unknown product | 404 `product_not_found` (existence before stock) |

The order of checks that cases 37 to 39 pin: media type, JSON shape and id patterns, `invalid_lines`, `invalid_quantity`, product existence (line order), stock (all or nothing). The 7 refused lab requests: `Host: evil.example:PORT` (403 `forbidden_host`); `Host: 127.0.0.1:1` (403 `forbidden_host`); `POST /lab/reset` without the header (400 `lab_header_required`); the same with `X-OrderTown-Lab: 0` (400 `lab_header_required`); with the header but `Host: evil.example:PORT` (403 `forbidden_host`); `POST /lab/fail?listener=bogus` (400 `invalid_request`); `GET /lab/nothing` (404 `not_found`). Only the first five are guard decisions; the last two are normal lab answers that prove the guard does not swallow them.

### 3.5 Fixed assertions (294 = 2 x 146 + 2)

Per app: every table case and refused lab request is three assertions (HTTP status, `error` code, the raw body matches `{"status":N,"error":"...","message":"..."}` exactly); after the table P1 reserved 0, P2 reserved 0 and `GET /api/v1/orders` is exactly `{"orders":[]}` (3); the two accepted lab requests are 4 (`/lab/info` through `Host: localhost:PORT` answers 200 and names the app; `POST /lab/reset` with header and that Host answers 200 and `status` `reset`); one plain `/lab/info` answers 200 (1). Parity (2, once): the 39 `status:error` pairs and the 7 guard pairs equal the first app's.

### 3.6 PREDICTED outcome

Both apps answer every case identically with the status and code listed; no order, reservation or invoice exists afterwards; the guard refuses the five hostile or incomplete lab requests and accepts the two well-formed ones. A header line of the script says "refuses the five hostile or incomplete lab requests"; the script has seven refused requests of which five are guard decisions (see above).

### 3.7 What a failure means, property proven, fix, rollback

A 500 or an HTML body for cases 09 to 23: an app relies on the framework's lenient conversion instead of the strict reader (Jackson 3, `tools.jackson`; verify on the Mac, C-01). 422 instead of 400 for case 21: the id pattern is checked after the line rules. A different code for cases 37 to 39: the order of checks differs. 200 for the `Host: evil.example` request: the guard is missing or reads the wrong header. A 500 for case 34 or 35: the framework 404 or 405 is not mapped to the contract body (17 section 8 item 26 lists the protocol-level errors that never reach a controller and are therefore NOT in the contract shape; this scenario sends none of them). Property: error parity and a guarded lab. Fix: read POST bodies as a tree with a strict mapper, run the checks in the documented order, map every framework exception in one handler, run the guard before any lab logic. Rollback: none (the final lab reset of the guard step restores the fixture).

### 3.8 Results (blank)

| Run date | passed / total assertions | failed | REPORT ONLY duration | notes |
|---|---|---|---|---|
| | | | | |

## 4. S07-03 The inventory invariant: nothing is reserved on a rejection, two lines are all or nothing, a race for the last unit has one winner

### 4.1 Purpose and business impact

A shop that sells the same last Desk Lamp to two customers, or that keeps stock reserved for an order it refused, loses money and trust. The rule is the same in both structures: an order is reserved ALL OR NOTHING, a rejected order leaves no reservation and no order behind, and when ten customers fire at the single `P2` unit at the same moment exactly one gets it. The modular app keeps the rule inside the inventory module (`InMemoryInventory.reserve`: one lock, check every line, then apply); the baseline keeps it inside a shared repository. `/lab/consistency` recomputes the stock from the orders and must stay consistent on both ([ADR-009](adr/ADR-009-inventory-reservation-all-or-nothing-and-the-concurrency-invariant.md)).

### 4.2 How to run

```bash
# working directory: week-07
bash scripts/run-scenario.sh S07-03
```

Needs: Java 21, `curl`, both jars, ports 20701 and 20702. The two bursts are released together through a barrier file (bounded wait; no sleep decides the result); the scenario removes its temporary folder in the trap.

### 4.3 Steps

Per app: `lab_reset`; step A: `POST /orders` for `P2` x 2 (422), `GET /stock/P2`, `POST /orders` for `P1` x 6 (422), `GET /stock/P1`; step B: `lab_reset`, an order with lines `P1` x 1 and `P2` x 2 (422), stock, `GET /orders`, `GET /lab/consistency`; burst 1: `lab_reset`, 10 parallel `POST /orders` (`P2` x 1), stock, orders, consistency; burst 2: `lab_reset`, 8 parallel orders of `P1` x 1 (stock 5), stock, consistency.

### 4.4 Fixed assertions (54 = 2 x 27)

Per app: step A (7): `P2` x 2 answers 422 `insufficient_stock`, `P2` on hand 1, reserved 0, available 1, `P1` x 6 answers 422, `P1` reserved 0. Step B (6): 422 `insufficient_stock`, `P1` reserved 0 (the first line was NOT kept), `P2` reserved 0, orders exactly `{"orders":[]}`, consistent. Burst 1 (8): exactly one 201, exactly nine 422 `insufficient_stock`, no 5xx, `P2` on hand 0, reserved 0, consistent true, `"violations":[]`, exactly one order. Burst 2 (6): exactly five 201, exactly three 422, no 5xx, `P1` on hand 0, reserved 0, consistent true.

### 4.5 PREDICTED outcome

Every rejection leaves stock and orders untouched; each burst has exactly the predicted winners; `P2` and `P1` end at on hand 0 reserved 0 because the winners were shipped synchronously before the request returned; consistency stays true. Burst answers are 201 or 422 only, never 5xx.

### 4.6 What a failure means

`P1` reserved 1 after step B: the reserve applied line 1 before failing on line 2 (no atomicity). Two 201 in burst 1, or six or more winners in burst 2: a check-then-act race on the stock (no lock around read and update). A 5xx with a lock message in `.run/NAME.log`: a deadlock or an unhandled exception in the reservation. `consistent` false: the reserved counter drifted from the orders. A transient mismatch of the consistency report DURING a concurrent order is possible by design (17 section 8 item 20); this scenario reads the report only after the burst finished, so it is not affected.

### 4.7 Property proven, fix, rollback

Property: the stock invariant `0 <= reserved <= onHand`, `available = onHand - reserved`, enforced in exactly one class under one lock (and serialised, 17 section 8 item 17: correct and simple, wrong for load). Fix: check every line and apply them under one lock. Rollback: none (lab reset).

### 4.8 Results (blank)

| Run date | passed / total assertions | failed | REPORT ONLY duration | notes |
|---|---|---|---|---|
| | | | | |

## 5. S07-04 The order lifecycle: a shipped order cannot be cancelled, a cancelled order cannot be cancelled again, a cancel releases the stock

### 5.1 Purpose and business impact

An order moves `CONFIRMED` -> `INVOICED` -> `SHIPPED`, or `CONFIRMED` -> `CANCELLED`, and nothing else. A customer who cancels a parcel that already left the warehouse, or who cancels twice and so releases the same stock twice, corrupts the stock the next customer sees. The state machine is the same in both structures (409 `invalid_transition`, 404 `order_not_found`). To get a `CANCELLED` order the scenario first needs a stuck `CONFIRMED` one. On the MODULAR app a listener failure is armed (`POST /lab/fail?listener=billing`): the order is stored `CONFIRMED`, the downstream deliveries fail, so the order can still be cancelled. On the BASELINE the same lab call makes the synchronous call chain throw after the stock was reserved, which leaves a `CONFIRMED` order behind (the documented baseline flaw): the client gets 500 `order_failed` and the order is cancelled by hand ([ADR-008](adr/ADR-008-order-lifecycle-state-machine-and-ignored-late-events.md)).

### 5.2 How to run

```bash
# working directory: week-07
bash scripts/run-scenario.sh S07-04
```

Needs: Java 21, `curl`, both jars, ports 20701 and 20702.

### 5.3 Steps

Per app: `lab_reset`; `std_order` (`ORD-000001`, `SHIPPED`); `POST /orders/ORD-000001/cancel`; `lab_fail billing`; `std_order` (`ORD-000002`, stuck `CONFIRMED`); `lab_fail none`; `GET /orders/ORD-000002`; `GET /stock/P1`; `POST /orders/ORD-000002/cancel` twice; cancel of `ORD-999999` and of `notanid`; `GET /invoices/ORD-000002`; `GET /shipments/ORD-000002`; `GET /lab/consistency`.

### 5.4 Fixed assertions (52 = 2 x 26)

Per app: the standard order answers 201 and is `SHIPPED` (2); cancel of the shipped order answers 409 `invalid_transition`, the order is still `SHIPPED`, `P1` on hand 3 and reserved 0 (5); with billing armed the order answers the app's own status (modular 201, baseline 500) and marker (modular status `CONFIRMED`, baseline error `order_failed`) (2); `GET /orders/ORD-000002` shows `CONFIRMED` (1); `P1` reserved 2 (1); the cancel answers 200 with status `CANCELLED` (2); `P1` reserved 0 and available 3 (2); a second cancel answers 409 `invalid_transition` and the order is still `CANCELLED` (3); invoice and shipment of `ORD-000002` answer 404 (2); cancel of `ORD-999999` answers 404 `order_not_found` (2); cancel of `notanid` answers 404 (1); consistency true, `"violations":[]`, `stuckOrders` 0 (3).

### 5.5 PREDICTED outcome

The shipped order refuses to be cancelled; the stuck order is cancelled once and releases its reservation (`P1` reserved 2 -> 0); the second cancel is a 409; no invoice or shipment exists for the cancelled order; consistency is true with no stuck order on both apps. On the modular app the release is done by `InventorySubscriber` handling `OrderCancelled`; on the baseline by the service itself.

### 5.6 What a failure means

200 on the cancel of the shipped order: the transition check is missing (the stock of a shipped order would be released although it left). `P1` reserved above 0 after the cancel: the release is not wired (modular: the inventory subscriber did not handle `OrderCancelled`). `P1` available 5 after the second cancel: a double release. Status `INVOICED` for `ORD-000002` on the modular app: billing was not armed (read `/lab/info`).

### 5.7 Property proven, fix, rollback

Property: the transition table lives in the order aggregate only (`OrderStatus.canMoveTo`) and the release happens once per cancelled order. Fix: keep the table in the aggregate, make the release idempotent per order, map invalid transitions to 409 in one handler. Rollback: none (the lab reset restores the fixture and disarms the failure).

### 5.8 Results (blank)

| Run date | passed / total assertions | failed | REPORT ONLY duration | notes |
|---|---|---|---|---|
| | | | | |

## 6. S07-05 Module boundaries are enforced by tests: the rules pass and every violation probe is caught

### 6.1 Purpose and business impact

A modular monolith stays modular only while someone notices the first wrong import. Under deadline a developer calls `billing.internal` from `ordering`, or lets two modules depend on each other, and the boundary is gone without any test failing. The modular app carries executable rules (ArchUnit core library 1.4.1, called from plain JUnit tests; UNVERIFIED, C-02). `ModuleBoundaryTest` runs the 21 rule factories of `ArchitectureRules` (MR1 .. MR8) against the production classes; `ModuleBoundaryViolationProbeTest` feeds each rule a deliberately violating TEST-ONLY class and requires the rule to FAIL, so a rule that silently checks nothing is caught too ([ADR-002](adr/ADR-002-module-boundaries-with-archunit-instead-of-spring-modulith.md), [ADR-003](adr/ADR-003-module-public-api-and-internal-package-convention.md)). The scenario runs both classes and requires them green, not skipped and not empty.

### 6.2 How to run

```bash
# working directory: week-07
bash scripts/run-scenario.sh S07-05
# the two commands the scenario runs (verify on the Mac)
bash scripts/test.sh modular --tests ModuleBoundaryTest
bash scripts/test.sh modular --tests ModuleBoundaryViolationProbeTest
```

Needs: Java 21 and Maven on `PATH` (the first run needs internet access for dependencies, UNVERIFIED C-01 .. C-03). No running app, no port. `test.sh` removes ambient `SPRING_*`, `SERVER_*`, `MANAGEMENT_*`, `ORDERTOWN_*`, `FULFILMENT_*` variables, builds a marker file and prints `app=modular tests_run=N failures=N errors=N skipped=N` from the surefire reports written by THIS run. Without `mvn` or `java` the scenario exits 2.

### 6.3 Steps

1. `run_class ModuleBoundaryTest 8`: run, print the last 12 lines, parse the summary line.
2. `run_class ModuleBoundaryViolationProbeTest 7`: the same.

### 6.4 Fixed assertions (10 = 2 x 5)

Per class: `test.sh` exits 0; `tests_run` is at least the documented minimum; failures 0; errors 0; skipped 0. The minima are 8 and 7 (an ASSUMED floor: one test per rule family, and one per probe class). The DECLARED counts read from the files are 27 and 13 ([10-TESTING.md](10-TESTING.md)): the scenario would therefore still pass if 19 tests of the first class or 6 of the second were deleted. That is the same kind of limit Week 06 had for its count floors; check C-19 compares the exact counts, not this scenario (listed as an observation in 17 section 8.2, not as a numbered defect).

### 6.5 PREDICTED outcome

Every rule passes on the production classes and every probe makes its rule throw an `AssertionError`, so both classes are green: PREDICTED `tests_run=27 failures=0 errors=0 skipped=0` and `tests_run=13 failures=0 errors=0 skipped=0` (ESTIMATE of the printed numbers; they follow the declared counts if Surefire reports each method once).

### 6.6 What a failure means

`tests_run=0`: a class name differs from the contract or the run stopped before the test phase (read the Maven output and `.run/results/test-modular-*.txt`). Errors with a class-file exception: ArchUnit cannot read Java 21 class files (C-02). A failing `ModuleBoundaryTest` names the violated rule and the offending class: repair the production dependency, not the rule. A failing probe test means a rule does not detect the violation it claims to: read the probe class header; remember that a rule that judges the accessed side only sees classes the test imported (17 section 8 item 7).

### 6.7 Property proven, the manual experiment, rollback

Property: the module rule is an executable fitness function (MR1 internal packages private; MR2 no slice cycles; MR3 only the allowed edges; MR4 framework-free shared kernel outside `shared.web`; MR5 module APIs do not depend on their `internal`; MR6 `java.net.http` only in `fulfilment.internal.remote`; MR7 modules never depend on `platform`; MR8 controllers in `internal.web` or `platform.web`). Manual experiment, documented and NOT executed by the script: add `import com.senior.ordertown.ordering.internal.OrderService;` to a class in `apps/modular/src/main/java/com/senior/ordertown/billing/internal` and use the type once, run `bash scripts/test.sh modular --tests ModuleBoundaryTest`; PREDICTED: `ModuleBoundaryTest` fails; two rules should report it, `mr1OrderingInternalIsPrivate` (somebody outside `ordering` uses `ordering.internal`) and `mr3BillingDependsOnSharedOnly` (billing may depend on `shared` only), and the message names the billing class. Remove the import and re-run: green. Rollback: nothing is changed by the script (`target/` is rebuilt by Maven). Limits: ArchUnit sees static class-file dependencies only (17 section 8 item 6).

### 6.8 Results (blank)

| Run date | passed / total assertions | `ModuleBoundaryTest` tests_run | `ModuleBoundaryViolationProbeTest` tests_run | notes |
|---|---|---|---|---|
| | | | | |

## 7. S07-06 A duplicate event does not duplicate the invoice, the shipment or the stock movement

### 7.1 Purpose and business impact

Domain events are delivered at least once: a broker, a retry or an operator replaying a log delivers the same event again. If billing issued a second invoice for the same `OrderConfirmed`, the customer would be charged twice; if inventory committed a second `OrderShipped`, the shelf would show two units fewer than were shipped. Every subscriber of the modular app is an idempotent consumer: it remembers the events it processed (the sets live in the subscribers, not in the bus) and checks the state of the order, so a redelivered event is ignored and counted in `duplicateEventsIgnored` instead of applied. `POST /lab/redeliver?eventId=` re-delivers a recorded event to EVERY subscriber that handles its type, including those that already processed it ([ADR-007](adr/ADR-007-idempotent-consumers-and-duplicate-events.md), [ADR-006](adr/ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md)).

### 7.2 How to run

```bash
# working directory: week-07
bash scripts/run-scenario.sh S07-06
```

Needs: Java 21, `curl`, the modular jar, port 20701. The app runs in-process fulfilment. The baseline has no events and answers 404 on the redelivery endpoints, so it is not part of this scenario.

### 7.3 Steps

`start_app modular`; `lab_reset`; `std_order` (events `EVT-000001` `OrderConfirmed`, `EVT-000002` `InvoiceIssued`, `EVT-000003` `OrderShipped`); `GET /lab/events`; `GET /lab/consistency` (the duplicate counters before); `POST /lab/redeliver?eventId=EVT-000001` twice; `GET /invoices`; `GET /shipments`; `GET /orders/ORD-000001`; consistency; `POST /lab/redeliver?eventId=EVT-00000N` for N = 1, 2, 3 (the whole log once); invoices, shipments, order, stock P1, consistency; `POST /lab/redeliver?eventId=EVT-999999`; `POST /lab/redeliver?eventId=bogus`.

### 7.4 Fixed assertions (31)

The order (2): 201 and `SHIPPED`. The event log (4): exactly three events; the raw body contains `"eventId":"EVT-000001","type":"OrderConfirmed"`, `"eventId":"EVT-000002","type":"InvoiceIssued"`, `"eventId":"EVT-000003","type":"OrderShipped"`. Two redeliveries of `OrderConfirmed` (4): the first answers 200, names `EVT-000001` and reports `deliveries` 4 (billing, fulfilment, inventory, ordering all receive every envelope and those that do not handle the type ignore it); the second answers 200. After the two (6): exactly one invoice; consistent true; the billing duplicate counter is at least 2; the total counter grew by at least 2; the order is still `SHIPPED`; exactly one shipment. The whole log redelivered once (12): three redeliveries answer 200 (3); still one invoice, one shipment, the order `SHIPPED`, consistency true (4); the total counter grew by at least 1 (1); `P1` on hand 3 and reserved 0 (2); the inventory counter at least 1 and the ordering counter at least 1 (2). Errors (3): `EVT-999999` answers 404 `event_not_found` (2); `bogus` answers 400 (1).

### 7.5 PREDICTED outcome

Invoices stay 1, shipments stay 1, the order stays `SHIPPED`, stock stays on hand 3 reserved 0, the duplicate counters grow (billing at least 2 after the two `OrderConfirmed` redeliveries, inventory and ordering at least 1 after the whole log), the report stays consistent.

### 7.6 What a failure means

Two invoices: billing neither remembers the `eventId` nor checks that the order already has an invoice. `P1` on hand 1: inventory committed the redelivered `OrderShipped` again (no per-event or per-state guard). An order status other than `SHIPPED`: ordering applied a late `InvoiceIssued` backwards. Counters that do not grow: the duplicate is dropped silently (right behaviour, wrong metric). `deliveries` other than 4: the lab redelivery did not reach every subscriber. Limits: a crash between a state change and the publish loses the event, and `BillingSubscriber` marks an event processed BEFORE it publishes `InvoiceIssued`, so a failure between the two leaves the invoice stored and the follow-up unpublished (17 section 8 items 3 and 23); this scenario does not provoke either.

### 7.7 Property proven, fix, rollback

Property: idempotent consumers: remember processed event ids AND check the business state, count what is ignored. Production adaptation: store the processed ids in the same transaction as the state change. Fix: keep the processed sets in the subscribers. Rollback: none (lab reset clears the log, the processed sets and the counters).

### 7.8 Results (blank)

| Run date | passed / total assertions | failed | REPORT ONLY duration | notes |
|---|---|---|---|---|
| | | | | |

## 8. S07-07 A failing listener heals by redelivery in the modular app and leaves a stuck order in the baseline

### 8.1 Purpose and business impact

The billing step breaks for ten minutes (a bug, a restart, a full disk). In the MODULAR app the order is still accepted (201): the stock is reserved and `OrderConfirmed` is published, the failing delivery is recorded `FAILED`, the consistency report shows one STUCK order but no violation, and once billing works again `POST /lab/redeliver-failed` re-delivers only the failed deliveries and the order moves on to `INVOICED` and `SHIPPED` by itself: eventual consistency. In the tightly coupled BASELINE the same failure happens in the middle of one synchronous call chain: the customer gets 500 `order_failed`, the order stays `CONFIRMED` with its stock reserved, nothing can redeliver (the lab endpoints answer 404), and the only way out is a manual cancel; for an order stuck `INVOICED` after a fulfilment failure not even that (409). The `order_failed` answer is the baseline's own contract for an injected failure and is NOT part of the shared suite ([ADR-005](adr/ADR-005-synchronous-module-calls-versus-domain-events.md), [ADR-006](adr/ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md)).

### 8.2 How to run

```bash
# working directory: week-07
bash scripts/run-scenario.sh S07-07
```

Needs: Java 21, `curl`, both jars, ports 20701 and 20702.

### 8.3 Steps

Modular: `lab_reset`; `lab_fail billing`; `std_order`; stock, consistency, `GET /invoices/ORD-000001`, `GET /lab/events`, `GET /lab/info`; `lab_fail none`; the order; `POST /lab/redeliver-failed` twice; invoice, shipment, stock; then a second stuck order with billing armed again, `redeliver-failed` while still armed, disarm, redeliver. Baseline: `lab_reset`; `lab_fail billing`; `std_order`; the order, stock, consistency; `POST /lab/redeliver-failed`; `GET /lab/events`; `POST /lab/fail?listener=inventory`; `lab_fail none`; cancel; `lab_fail fulfilment`; `std_order`; the order `ORD-000002`; its cancel.

### 8.4 Fixed assertions (50 = modular 30 + baseline 20)

Modular part A, billing armed (10): the order answers 201 and is `CONFIRMED`; `P1` reserved 2; consistency true, `"violations":[]`, `stuckOrders` 1; the invoice answers 404; the event log shows `"subscriber":"billing","status":"FAILED"`; `/lab/info` reports `failingListener` `billing`; `lab_fail none` answers `failingListener` `none`. Part B, redelivery (13): the order is still `CONFIRMED` after disarming (nothing heals by itself); `redeliver-failed` answers 200, `redelivered` at least 1, `stillFailing` 0; the order is `SHIPPED`; invoice `INV-000001`; shipment `SHP-000001`; `P1` on hand 3 and reserved 0; consistency true and `stuckOrders` 0; a second `redeliver-failed` reports `redelivered` 0 and `stillFailing` 0. Part C, sticky failure (7): with billing armed the second order answers 201 and is `CONFIRMED`; `redeliver-failed` while armed reports `stillFailing` at least 1; the order is still `CONFIRMED`; after disarming and one more redelivery it is `SHIPPED`, consistency true, `P1` on hand 1. Baseline (20): 500 `order_failed`; `ORD-000001` `CONFIRMED`; exactly one order; `P1` reserved 2; consistency true and `stuckOrders` 1; `POST /lab/redeliver-failed` 404 `not_found`; `GET /lab/events` 404; `POST /lab/fail?listener=inventory` 400 `invalid_request`; after `lab_fail none` still `CONFIRMED`; the manual cancel answers 200 `CANCELLED`, `P1` reserved 0; with fulfilment armed a new order answers 500, is stored `INVOICED`, `P1` reserved 2, and its cancel answers 409.

### 8.5 PREDICTED outcome

Modular: 201 `CONFIRMED`, one stuck order, no violation, redelivery moves it to `SHIPPED` with `INV-000001` and `SHP-000001`; the failure is sticky until disarmed (the armed subscriber misses EVERY event, also those it would ignore, and each is recorded `FAILED`). Baseline: 500 `order_failed`, a `CONFIRMED` order that holds stock, 404 on every redelivery endpoint, a manual cancel releases the stock, an `INVOICED` order refuses to be cancelled.

### 8.6 What a failure means

A 500 on the modular app: the failure reached the publisher (the bus must isolate subscriber failures and record the exception class name only). `stuckOrders` 0 right after the armed order: billing was not armed or the failure fired after the work. `stillFailing` 0 while armed: the switch is not sticky for redelivery. An order that stays `CONFIRMED` after redelivery: the failed delivery was not recorded or `redeliver-failed` skipped it. On the baseline a 201 with billing armed: the switch is not wired into `BillingService.issueInvoice`. A modular-only caveat: a failed `inventory` listener leaves stock reserved until it heals (17 section 8 item 4); a crash loses an unpersisted event (item 3).

### 8.7 Property proven, fix, rollback

Property: isolation of subscriber failures plus recorded redelivery gives eventual consistency, and the cost is a window in which the order, invoice and shipment disagree (a stuck order is informational, not a violation). Fix: isolate every delivery in the bus, record `FAILED`, make redelivery re-run exactly the failed deliveries. Rollback: none (lab reset; the script also disarms).

### 8.8 Results (blank)

| Run date | passed / total assertions | failed | REPORT ONLY duration | notes |
|---|---|---|---|---|
| | | | | |

## 9. S07-08 A cancelled order ignores late events when the cancellation is seen first, and the redelivery order decides when it is not

### 9.1 Purpose and business impact

Events travel at their own pace. The customer cancels while billing is still down; later billing recovers and the old `OrderConfirmed` is delivered to it. PART A shows the designed behaviour: when billing sees the cancellation first (`OrderCancelled` is redelivered before `OrderConfirmed`), the late `OrderConfirmed` is IGNORED and COUNTED: no invoice, no shipment, the order stays `CANCELLED`, the stock stays released. PART B shows the HAZARD of known defect 18 (17 section 8 item 18, OPEN): the armed billing listener failed BOTH deliveries, so the generic recovery `POST /lab/redeliver-failed` re-delivers the OLDEST failed delivery first, `OrderConfirmed`, before billing ever heard of the cancellation; billing issues an invoice for a `CANCELLED` order, and the consistency report (invariant: no `CANCELLED` order has an invoice or a shipment) answers `consistent` false. Eventual consistency is only safe when consumers check the order state or redelivery preserves per-order ordering. PART B documents a flaw; it does not endorse it ([ADR-008](adr/ADR-008-order-lifecycle-state-machine-and-ignored-late-events.md), [ADR-007](adr/ADR-007-idempotent-consumers-and-duplicate-events.md)).

### 9.2 How to run

```bash
# working directory: week-07
bash scripts/run-scenario.sh S07-08
```

Needs: Java 21, `curl`, the modular jar, port 20701.

### 9.3 Steps

PART A: `lab_reset`; `lab_fail billing`; `std_order` (`CONFIRMED`); stock; `POST /orders/ORD-000001/cancel`; stock; `GET /lab/events` (two events: `EVT-000001` `OrderConfirmed`, `EVT-000002` `OrderCancelled`); consistency; `lab_fail none`; `POST /lab/redeliver?eventId=EVT-000002` FIRST, then `EVT-000001`; invoices, shipments, the order, stock, consistency. PART B: `lab_reset`; `lab_fail billing`; `std_order`; cancel; `lab_fail none`; `POST /lab/redeliver-failed`; the invoice; consistency; the order; stock.

### 9.4 Fixed assertions (35 = Part A 25 + Part B 10)

Part A: armed order (3: 201, `CONFIRMED`, `P1` reserved 2); cancel (4: 200, `CANCELLED`, reserved 0, available 5); event log (3: exactly two events, the two raw fragments); late events (2: both redeliveries answer 200); afterwards (13): invoices exactly `{"invoices":[]}`, shipments exactly `{"shipments":[]}`, invoice and shipment of `ORD-000001` 404, the order still `CANCELLED`, `P1` on hand 5, reserved 0, available 5, consistency true, `"violations":[]`, `stuckOrders` 0, the billing and the fulfilment duplicate counters grew. Part B (10): 201 `CONFIRMED`; cancel 200 `CANCELLED`; `redeliver-failed` 200; the invoice of `ORD-000001` answers 200 (PREDICTED hazard); consistency `false` and a violation text that mentions `ORD-000001`; the order is still `CANCELLED`; `P1` reserved 0.

### 9.5 PREDICTED outcome

Part A: no invoice and no shipment ever exist for `ORD-000001`, the order stays `CANCELLED`, stock on hand 5 reserved 0, the billing and fulfilment counters grew. Part B (known defect 18, OPEN): the recovery in event order invoices the cancelled order and the consistency report flags it (the PER-SUBSCRIBER event-order replay is pinned by `ModularBehaviourTest.redeliverFailedInLogOrderIssuesAnInvoiceForACancelledOrderAndTheReportDetectsIt`). Part B expects the flaw; if the flaw is ever fixed, the two Part B expectations and the header change together (the script's own diagnostic says so).

### 9.6 What a failure means

Part A: an invoice for the cancelled order means billing does not remember cancelled orders before acting on the late `OrderConfirmed`; a shipment means fulfilment shipped for an already cancelled order; `P1` reserved above 0 or available below 5 means the release was lost or applied twice; counters that did not grow mean the late events were dropped silently. Part B: if the invoice is NOT issued and consistency stays true, defect 18 was fixed in the code.

### 9.7 Property proven, fix, rollback

Property A: a cancelled-order set in billing and fulfilment is checked before acting, so late events are ignored. Property B: replay in event order is not causal. A real system needs event versions or a per-order sequence check, an outbox with ordered delivery, or a compensating void; for the exercise: keep the cancelled set and redeliver per order, cancellation first, or let the consumer ask the order module for the state. Rollback: none (lab reset restores the fixture, clears the log and the cancelled sets; the script disarms billing).

### 9.8 Results (blank)

| Run date | Part A passed / 25 | Part B passed / 10 | failed | notes |
|---|---|---|---|---|
| | | | | |

## 10. S07-09 Extracting fulfilment into a service changes nothing for the customer: remote mode equals in-process mode, field by field

### 10.1 Purpose and business impact

The fulfilment module hides behind the explicit interface `FulfilmentPort` ([source](../apps/modular/src/main/java/com/senior/ordertown/fulfilment/FulfilmentPort.java)). With `ordertown.fulfilment.mode=remote` the module calls the separate `fulfilment-service` over HTTP (`HttpFulfilmentPort`) instead of the in-process `LocalFulfilmentPort`, with no change to `FulfilmentSubscriber`, the events or any other module. The customer must not notice: the same order, the same invoice, the same shipment id and tracking code, the same stock. The scenario places the standard order in both modes, compares every field, then checks that the shipment exists in BOTH processes with the same id (the monolith's view and the service's own record). What the extraction costs is operational (a second process, latency, timeouts), not functional: S07-10 shows that side ([ADR-010](adr/ADR-010-fulfilment-extraction-behind-fulfilmentport.md)).

### 10.2 How to run

```bash
# working directory: week-07
bash scripts/run-scenario.sh S07-09
```

Needs: Java 21, `curl`, the modular and fulfilment-service jars (`ordertown-modular.jar`, `fulfilment-service.jar`), ports 20701 and 20703. The scenario starts modular in-process first, stops it, starts the service, starts modular in remote mode against the default URL `http://127.0.0.1:20703`.

### 10.3 Steps

`start_app modular --fulfilment-mode in-process`; `lab_reset`; `std_order`; invoices, shipments, stock, consistency; `stop_app modular`; `start_app fulfilment`; `lab_reset fulfilment`; `start_app modular --fulfilment-mode remote`; `GET /lab/info`; `lab_reset`; `std_order`; the same four reads; `GET http://127.0.0.1:20703/api/v1/shipments/ORD-000001`.

### 10.4 Fixed assertions (30)

In-process run (4): 201, `SHIPPED`, invoice total 59000, shipment `SHP-000001`. Remote run (5): `/lab/info` reports `fulfilmentMode` `remote`; 201, `SHIPPED`, invoice total 59000, `SHP-000001`. Field-by-field parity (18): order `orderId`, `customerId`, `status`, `totalMinor`, `currency` (5); invoice `invoiceId`, `orderId`, `subtotalMinor`, `taxMinor`, `totalMinor`, `currency` (6); shipment `shipmentId`, `orderId`, `carrier`, `trackingCode`, `status` (5); the stock bodies are equal (1); the consistency bodies are equal (1). The shipment in both processes (3): the service answers 200, with the same `shipmentId` and the same `trackingCode` as the monolith's view.

### 10.5 PREDICTED outcome

Both runs give `ORD-000001` `SHIPPED`, `INV-000001` (59000, tax 9000) and `SHP-000001` with `TRK-000001`; the service holds the shipment too with the same id. `shippedAt` is a timestamp and is not compared.

### 10.6 What a failure means

A start failure of the modular app in remote mode: the mode value is refused (read `.run/modular.log`); the service being down is NOT checked at startup. An order that stays `INVOICED` in the remote run: the HTTP call failed (read `GET /lab/events`: `fulfilment` `FAILED`, and `.run/fulfilment.log`). A different `shipmentId`: the two implementations number differently (both start at `SHP-000001` after a reset). A different `trackingCode`: the rule `TRK-` plus the six digits drifted in one copy. The two implementations are deliberate duplicates (17 section 8 item 11), they differ on a repeated `orderId` with different lines (item 24), and `LocalFulfilmentPort` is not covered by `ShipmentContract` (item 12); this scenario compares the common cases only.

### 10.7 Property proven, fix, rollback

Property: the explicit interface is the only thing the subscriber knows. Fix: keep the two implementations of the shipment rules identical and the shared `ShipmentContract` green against the service. Production adaptation: run the same comparison in staging with the real service before every switch. Rollback: none (both lab resets restore the fixtures).

### 10.8 Results (blank)

| Run date | passed / total assertions | failed | REPORT ONLY duration | notes |
|---|---|---|---|---|
| | | | | |

## 11. S07-10 A failing or slow service leaves the order INVOICED within a bound, and redelivery ships it without a duplicate

### 11.1 Purpose and business impact

Once fulfilment is a separate process, it can be down or slow, and the monolith must neither hang nor lose the order. The remote client (`HttpFulfilmentPort`) has a connect timeout of 500 ms and a request timeout of 2000 ms (the defaults of this lab, properties `ordertown.fulfilment.connect-timeout-ms` and `ordertown.fulfilment.read-timeout-ms`, no retry): when the service answers 503, or answers after 4 seconds, the call becomes a `FulfilmentUnavailableException`, the delivery is recorded `FAILED`, the customer still gets 201 with the order `INVOICED` (invoice issued, parcel not yet shipped), and the request returns within a bound (well under 10 seconds). When the service is healthy again, one `POST /lab/redeliver-failed` ships the stuck orders. The service is idempotent per `orderId`, so a request that timed out on the client but still completed on the service creates no second shipment when it is redelivered ([ADR-012](adr/ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md)). The request timeout bounds only the wait for the response headers and the 64 KiB cap is checked after buffering (17 section 8 item 22); this scenario does not provoke a slow body.

### 11.2 How to run

```bash
# working directory: week-07
bash scripts/run-scenario.sh S07-10
```

Needs: Java 21, `curl`, the modular and fulfilment-service jars, ports 20701 and 20703. The service runs with its default `fulfilment.lab.slow-ms` 4000 and mode `NORMAL`; modular runs in remote mode with the DEFAULT client timeouts. Maven never runs inside the timed request.

### 11.3 Steps

`start_app fulfilment`; `start_app modular --fulfilment-mode remote`; `lab_reset` on both; `lab_mode FAIL`; `std_order`; invoice, shipment, stock, consistency, `GET /lab/events`; the service `GET /actuator/health` and `GET /api/v1/shipments/ORD-000001`; `lab_mode SLOW`; `std_order` (timed); modular health; consistency; poll the service for `ORD-000002` (bounded); `lab_mode NORMAL`; `POST /lab/redeliver-failed` twice; both orders, shipments, the service's two records; a direct replay `POST` of `ORD-000002` to the service; stock.

### 11.4 Fixed assertions (37)

FAIL mode (11): 201 and `INVOICED`; the invoice answers 200; the shipment 404; `P1` reserved 2; consistency true and `stuckOrders` 1; the event log shows `"subscriber":"fulfilment","status":"FAILED"`; the service health answers 200 (a lab mode does not touch it); the service answers `GET /api/v1/shipments/ORD-000001` with 503 `service_unavailable`. SLOW mode (7): the second order answers 201 and is `INVOICED`; the elapsed time is at least 1500 ms (the delay was real) and at most 9999 ms (the bound); the modular health still answers 200; consistency true and `stuckOrders` 2. Recovery (19): `redeliver-failed` answers 200, `redelivered` at least 2, `stillFailing` 0 (3); both orders `SHIPPED` (2); consistency true and `stuckOrders` 0 (2); exactly two shipments (1); the service answers 200 for both orders (2); the same `shipmentId` as the monolith's view for both (2); the two ids differ (1); a direct replay of `ORD-000002` answers 200, with header `Idempotent-Replay: true`, with the same `shipmentId` (3); a second `redeliver-failed` redelivers 0 (1); `P1` on hand 1 and reserved 0 (2).

### 11.5 PREDICTED outcome

FAIL and SLOW both give 201 with `INVOICED`; the SLOW request returns after about 2 seconds (the request timeout), not after 4; after `NORMAL` one `redeliver-failed` ships both orders, each exists once in the service, and consistency is true with no stuck order. Direction of cost (PREDICTED, blank measurement in [11-PERFORMANCE.md](11-PERFORMANCE.md)): remote mode adds one network call to every order; no claim is made about how much, and none about modular versus baseline.

### 11.6 What a failure means

A 5xx on the order in FAIL or SLOW mode: the remote failure reached the customer. An elapsed time near or above 4000 ms: the timeout is not applied. Status `SHIPPED` in SLOW mode: the client waited the full delay. An order that stays `INVOICED` after redelivery: the service still fails (read its `/lab/info`) or the failed delivery was not recorded. A replay that answers 201: the service created a second shipment. Timing bounds are the only timing-sensitive assertions of the week; repeat three times on an idle machine before calling a failure a finding. A wrong HTTP method on the service in FAIL mode answers 405 and not 503 (17 section 8 item 21); not asserted here.

### 11.7 Property proven, fix, rollback

Property: bounded calls, one unavailable exception, a recorded failure, redelivery, an idempotent callee. Production adaptation: add retries with backoff and a circuit breaker only after the timeouts are right (17 section 8 item 10), alert on the age of the oldest `INVOICED` order. Rollback: none (lab resets; the script also sets `NORMAL` before it ends).

### 11.8 Results (blank)

| Run date | passed / total assertions | failed | SLOW request elapsed ms (REPORT ONLY) | notes |
|---|---|---|---|---|
| | | | | |

## 12. S07-11 A backward-compatible contract evolution: the service adds a field and the monolith, a tolerant reader, keeps working

### 12.1 Purpose and business impact

The fulfilment team ships a new version of its service that adds `estimatedDeliveryDays` to every shipment. If the monolith's client rejected unknown fields (a strict reader), every order would fail the moment the service is deployed: a breaking change disguised as an addition, and the two teams would deploy in lock step. `HttpFulfilmentPort` is a TOLERANT READER: it ignores unknown JSON fields and checks only the fields it needs ([ADR-011](adr/ADR-011-tolerant-reader-and-backward-compatible-contract-evolution.md)). The scenario switches the service to `EVOLVED`, shows the extra field on the service's own responses (always appended after `status`), and shows that the monolith keeps shipping orders and that its own shipment view does NOT carry the unknown field (its published language did not change).

### 12.2 How to run

```bash
# working directory: week-07
bash scripts/run-scenario.sh S07-11
```

Needs: Java 21, `curl`, the modular and fulfilment-service jars, ports 20701 and 20703.

### 12.3 Steps

`start_app fulfilment`; `start_app modular --fulfilment-mode remote`; `lab_reset fulfilment`; direct `POST` of `ORD-000900` in mode `NORMAL`; `lab_reset fulfilment`; `lab_mode EVOLVED`; direct `POST` of `ORD-000901`; `GET` of it; `lab_reset fulfilment`; `lab_mode EVOLVED`; `lab_reset modular`; `std_order`; invoice; `GET /shipments/ORD-000001` on the monolith; the service's `GET /api/v1/shipments/ORD-000001`; stock; consistency.

### 12.4 Fixed assertions (17)

NORMAL shape of the service (3): the direct `POST` answers 201; the raw body has no `estimatedDeliveryDays`; the raw body is exactly `{"shipmentId":"SHP-000001","orderId":"ORD-000900","carrier":"SIMPOST","trackingCode":"TRK-000001","status":"SHIPPED"}`. EVOLVED shape (4): 201; the raw body is the five fields followed by `"estimatedDeliveryDays":2`; the JSON value is 2; the `GET` carries the field too. The monolith against the EVOLVED service (10): the standard order answers 201 and is `SHIPPED`; invoice total 59000; the monolith's shipment answers 200 with `SHP-000001`; its raw body has no `estimatedDeliveryDays` and is exactly the six contract fields `shipmentId, orderId, carrier, trackingCode, status, shippedAt` in that order; the service's own record has `estimatedDeliveryDays` 2; `P1` on hand 3; consistency true.

### 12.5 PREDICTED outcome

The service adds the field only in `EVOLVED`, always after `status`; the monolith keeps working (order `SHIPPED`, invoice 59000, shipment `SHP-000001`), its own shipment view stays at six fields, the service's record keeps the extra field.

### 12.6 What a failure means

An order that stays `INVOICED` against the EVOLVED service: the client is a strict reader (read `.run/modular.log`). `estimatedDeliveryDays` inside the monolith's shipment body: the field leaked through the module boundary (the view record must not carry it). A field order other than the pinned one in the service: its JSON is built from an alphabetically sorting mapper.

### 12.7 Property proven, fix, rollback

Property: additions at the end are compatible when the consumer is tolerant. Production adaptation: publish the contract with consumer-driven tests, deprecate in two releases, version the API when a break is unavoidable. Fix: ignore unknown fields, check required ones, keep the module's own view records independent of the wire format. Rollback: none (lab resets set the service back to `NORMAL`).

### 12.8 Results (blank)

| Run date | passed / total assertions | failed | REPORT ONLY duration | notes |
|---|---|---|---|---|
| | | | | |

## 13. S07-12 The Coupling tool measures the difference, and the shop refuses unsafe configuration, hides its lab by default and guards it when on

### 13.1 Purpose and business impact

Two claims of the week must be checked from the outside. (1) "The modular app is less coupled than the baseline" is only a slogan until a tool counts it: the Coupling tool ([`tools/Coupling.java`](../tools/Coupling.java), JDK only, no network, never writes files) reads both source trees and reports area cycles, bidirectional area pairs and references into another module's internals; the PREDICTED direction is zero for the modular app and above zero for the baseline (indicative numbers only, 17 section 8 item 14; [ADR-014](adr/ADR-014-coupling-tool-metrics-and-their-limits.md)). (2) A shop that starts with a typo in its fulfilment mode, a remote URL that points to a stranger's machine, a timeout of 5 ms or a bind to every interface fails later and in a confusing place; failing fast at startup with a message that names the property is cheaper. The lab endpoints must answer 404 unless explicitly enabled and be guarded by a Host check and a custom header when enabled ([ADR-013](adr/ADR-013-lab-guard-host-header-and-custom-header.md)).

### 13.2 How to run

```bash
# working directory: week-07
bash scripts/run-scenario.sh S07-12
bash scripts/compare.sh --format flat       # the tool part alone (verify on the Mac, C-15)
```

Needs: Java 21, `curl`, the modular and baseline jars, ports 20701 and 20702. No Maven run. The refusal cases run `java -jar apps/modular/target/ordertown-modular.jar` on port 0, loopback, with ambient `SPRING_*`, `SERVER_*`, `MANAGEMENT_*`, `ORDERTOWN_*`, `FULFILMENT_*`, `OT_*` and `JAVA_TOOL_OPTIONS` variables removed, lab off, each bounded to 60 s (a refusal that times out reports exit status -1: the app started although it must not).

### 13.3 Steps

1. `bash scripts/compare.sh --format flat`. 2. `start.sh` refusals: `--fulfilment-mode bogus`; `--fulfilment-mode remote --fulfilment-url http://192.0.2.10:20703`. 3. `java -jar` refusals: `--ordertown.fulfilment.mode=bogus`; `--ordertown.fulfilment.read-timeout-ms=5`; `--server.address=0.0.0.0`; mode `remote` with the URL `http://127.0.0.1:20703/evil` (a path). 4. Lab off: `start.sh --app modular` and `--app baseline` WITHOUT `--lab`, then `GET /lab/info`, `POST /lab/reset`, `POST /lab/fail?listener=none`, `GET /lab/events`, `GET /lab/consistency`, a hostile `Host`, `GET /actuator/health`, `GET /api/v1/products`. 5. Lab on (modular): the five hostile or incomplete requests and the two accepted ones.

### 13.4 Fixed assertions (53 = 9 + 12 + 13 + 19)

Coupling tool (9): `compare.sh` exits 0; modular classes at least 1 and baseline classes at least 1; `area_cycles` 0 for modular and at least 1 for baseline; `cross_area_internal_refs` 0 and at least 1; `bidirectional_area_pairs` 0 and at least 1. Refusals (12 = 6 x 2): each refusal exits at least 1 and its output names the property (`--fulfilment-mode`, `ordertown.fulfilment.url` twice, `ordertown.fulfilment.mode`, `ordertown.fulfilment.read-timeout-ms`, `server.address`). Lab off (13): modular 404 `not_found` on `/lab/info` (status and error code, 2), 404 on `POST /lab/reset`, `POST /lab/fail`, `GET /lab/events`, `GET /lab/consistency` (4), and 404 on `/lab/info` with `Host: evil.example:20701` (1; the flag is checked BEFORE the guard), then health 200 and products 200 (2), which is 9; baseline 404 on `/lab/info`, `POST /lab/reset`, a hostile-Host `/lab/info`, and health 200 (4). Lab guard on (19): five refused requests x 3 = 15 (`Host: evil.example:20701` 403 `forbidden_host`; `Host: 127.0.0.1:1` 403 `forbidden_host`; `POST /lab/reset` without the header 400 `lab_header_required`; with `X-OrderTown-Lab: 0` 400 `lab_header_required`; with the header but a hostile Host 403 `forbidden_host`) and two accepted requests x 2 = 4.

### 13.5 PREDICTED outcome

The tool reports `area_cycles` 0, `cross_area_internal_refs` 0 and `bidirectional_area_pairs` 0 for the modular app and values above 0 for the baseline. Hand estimates by the reviewer (UNVERIFIED, blank until run): modular about 70 classes and `main_files`, `area_edges` 2, `fan_out_max` about 3; baseline about 37 files, `area_edges` about 8, `bidirectional_area_pairs` about 3, `area_cycles` 1, `fan_out_max` about 7, `cross_area_internal_refs` about 13 (the scenario asserts only the directions, not these numbers). The six refusals exit non-zero with a message that names the property: the modular `StartupChecks` is a `BeanFactoryPostProcessor` that reads the `Environment` before any other bean exists, and `PortSelection` has a fourth bean that refuses an unknown mode, so the message names the property instead of a generic "no qualifying bean". Lab off: every `/lab/**` call answers 404 `not_found` while health and the API work. Lab on: 403 or 400 to the five unsafe requests, 200 to the two well-formed ones.

### 13.6 What a failure means

A modular `area_cycles` or internal-reference count above 0: a real cross-area reference in `src/main/java` (the tool's reference metrics use MAIN sources only, so the test-only probe classes never count; look for the import with `grep`). A refusal that times out (exit -1): `StartupChecks` is missing or too late. Output without the property name: a bare stack trace instead of a clear message. `/lab/info` answering 200 with the lab off: the gate is missing. 200 for the hostile Host: the guard is missing or reads the wrong header. The baseline and the service use `InitializingBean` checks instead (they have nothing that fails earlier); the baseline refuses only a non-loopback `server.address`. Startup refusal text and Boot's behaviour on exit are UNVERIFIED (C-01, C-16).

### 13.7 Property proven, fix, rollback

Property: coupling directions are measurable, and the secure defaults (loopback, lab off, guard on) are checked from outside. Production adaptation: add the startup checks to the deployment pipeline (a smoke start with a broken configuration must fail), run the coupling report on every merge and watch the trend, and put authentication in front of any administrative endpoint (17 section 8 item 5). Fix: validate every property in `StartupChecks` with a message that names it; gate `LabController` on the flag before the guard; run the guard (Host, then header) before any lab logic. Rollback: none (the final lab reset restores the fixture; the trap kills any refusal JVM still alive, stops every app and removes the temporary folder).

### 13.8 Results (blank)

| Run date | passed / total assertions | failed | `area_cycles` modular / baseline | `cross_area_internal_refs` modular / baseline | notes |
|---|---|---|---|---|---|
| | | | | | |

## 14. Running order, dependencies and troubleshooting

| Symptom | Likely cause | Where to look |
|---|---|---|
| a scenario exits 2 | a jar missing, or `curl`, `java` or `mvn` missing | the one explanatory line; `bash scripts/build.sh all` |
| `start of NAME failed` | a busy port or a failed startup check | `.run/NAME.log`; `bash scripts/stop.sh all`; the port table of [07-CONFIGURATION.md](07-CONFIGURATION.md) |
| S07-05 `tests_run=0` | a test class name differs, or the Maven run stopped before the test phase | `.run/results/test-modular-*.txt`, [10-TESTING.md](10-TESTING.md) |
| S07-02 one app differs from the other | strict reader, error mapping or the order of checks differs | the `status:error` pair printed per case |
| S07-10 elapsed time not near 2 s | the request timeout is not applied, or a loaded machine | repeat three times on an idle machine; the properties in [07-CONFIGURATION.md](07-CONFIGURATION.md) |
| everything fails on the first run | Boot 4.0.0, ArchUnit 1.4.1 or build-helper 3.6.0 does not resolve | checks C-01, C-02, C-03 in [17-VERIFICATION.md](17-VERIFICATION.md) (17 section 8 items 8 and 9) |

Cleanup after any run: `bash scripts/stop.sh all` (idempotent). The scenarios write only under `.run/` (and S07-03, S07-12 their own temporary folder, removed in the trap).
