# 20 - Incidents and RCA (Week 07, OrderTown modular shop)

Status: GENERATED / NOT EXECUTED. The runbooks below were written from the code, the scripts, the scenarios and the tests; none was exercised on a running system. The ten incident narratives are FICTIONAL, blameless teaching stories, not records of real events: every name, clock time, count and duration in them is invented and labelled ILLUSTRATIVE. Predicted symptoms are PREDICTED (derived from the code by reading). Commands that depend on macOS, Maven resolution, ArchUnit 1.4.1, the JDK or Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3 behaviour are marked "verify on the Mac". Defects are cited as "17 section 8 item N". The working directory for every command is `week-07`. The shop, the products (P1 "Notebook" 25000, P2 "Desk Lamp" 120000), customer `C-100`, the invoices (INV-000001 total 59000 for the standard order) and the people are fictional and simulated. No secret exists in Week 07 (no database, no token, no password), so none appears here and none must be added to a ticket or a log.

Related: [09-SCENARIOS.md](09-SCENARIOS.md) (the scripted forms of the incidents), [08-RUNBOOK.md](08-RUNBOOK.md) (start, stop, reset), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [15-LEADERSHIP.md](15-LEADERSHIP.md) (fitness functions, review exercises, incident communication), [17-VERIFICATION.md](17-VERIFICATION.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [04-CONCEPTS.md](04-CONCEPTS.md), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), and the decisions [adr/ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md](adr/ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md), [adr/ADR-007-idempotent-consumers-and-duplicate-events.md](adr/ADR-007-idempotent-consumers-and-duplicate-events.md), [adr/ADR-008-order-lifecycle-state-machine-and-ignored-late-events.md](adr/ADR-008-order-lifecycle-state-machine-and-ignored-late-events.md), [adr/ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md](adr/ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md), [adr/ADR-013-lab-guard-host-header-and-custom-header.md](adr/ADR-013-lab-guard-host-header-and-custom-header.md), [adr/ADR-002-module-boundaries-with-archunit-instead-of-spring-modulith.md](adr/ADR-002-module-boundaries-with-archunit-instead-of-spring-modulith.md).

Which scenario or test reproduces which incident (the last column says honestly how much of the incident the scenario shows):

| Incident | Narrative | Scenario | Tests that prove the mechanism | How much is reproduced |
|---|---|---|---|---|
| INC-01 | A listener fails: billing (and the same pattern for fulfilment, inventory, ordering) | S07-07 | `ModularBehaviourTest`: `billingListenerFailureLeavesTheOrderConfirmedWithStockReserved`, `billingFailureIsRecordedInTheEventLogForThatSubscriberOnly`, `billingFailureHealsStepByStepWithRedeliverFailed`, `redeliverFailedWhileTheListenerIsStillArmedChangesNothing`, the fulfilment, inventory and ordering pairs; `BaselineFlawTest` for the contrast | the mechanism and the recovery completely; the real-world cause of the failure is simulated by the sticky failure switch |
| INC-02 | Out-of-order redelivery acts on a cancelled order (known defect 18, OPEN) | S07-08 (Part A safe order, Part B hazard) | `lateOrderConfirmedAfterTheCancelIsIgnoredAndCreatesNoInvoiceNorShipment` (safe), `redeliverFailedInLogOrderIssuesAnInvoiceForACancelledOrderAndTheReportDetectsIt` (pins the flaw) | the hazard and its detection completely; the harm to a customer (a wrong invoice) is PREDICTED, there is no void invoice in the lab |
| INC-03 | The remote fulfilment service is down (FAIL mode) | S07-10 | `ModularRemoteModeTest`: `serviceUnavailableLeavesTheOrderInvoicedWithTheDeliveryFailed`, `redeliverFailedWhileTheServiceIsStillDownKeepsTheOrderInvoiced`, `afterTheServiceRecoversRedeliverFailedShipsTheOrderExactlyOnce`, `redeliveringInvoiceIssuedAfterShippingCreatesNoSecondRemoteShipment`; `HttpFulfilmentPortAdapterTest` | the loop completely; a crash or a network partition is simulated by the 503 mode |
| INC-04 | The remote fulfilment service is slow (SLOW mode) and the bus lock compounds it | S07-10 | `HttpFulfilmentPortAdapterTest` (timeout against a fake server); S07-10 asserts the bound for ONE order | the bounded timeout for one order; the effect on concurrent orders is PREDICTED from the code, no scenario times it (19 section "The bus lock and the remote call") |
| INC-05 | A boundary violation reaches a pull request | S07-05 | `ModuleBoundaryTest` (27), `ModuleBoundaryViolationProbeTest`: `mr1FailsWhenBillingTouchesTheOrderingInternal`, `mr3FailsWhenBillingDependsOnOrdering`, `mr2FailsWhenCatalogDependsOnOrderingAndClosesACycle`, `mr1AcceptsTheCatalogProbeBecauseItUsesOnlyAnApi` and the others | the rule and its probe completely; the human side of the pull request is a story |
| INC-06 | A duplicate event arrives (a replay) | S07-06 | `orderConfirmedRedeliveredTwiceKeepsOneInvoiceAndGrowsTheCounters`, `redeliveringTheWholeLogChangesNothingButTheIgnoredCounters`, the subscribers' plain tests | the idempotency completely; the double charge of a non-idempotent consumer is NOT shipped |
| INC-07 | The lab guard is misused or misunderstood | S07-02 (guard part), S07-12 (19 guard assertions) | `labPostNeedsTheLabHeaderAndLabGetDoesNot`, `labRequestWithAForeignHostHeaderIsForbidden`, `LabGuardPlainTest`, `ModularLabOffTest` | the guard answers completely; a browser cross-origin attack is NOT executed |
| INC-08 | A deploy starts with an unsafe configuration and is refused | S07-12 (12 refusal assertions) | `StartupChecksPlainTest` (platform config, and one per app) | the refusals completely, including the non-zero exit; the orchestrator side (a crash loop) is PREDICTED |
| INC-09 | A burnt order id is read as a lost order | S07-03 (rejections leave nothing behind) | `rejectedOrdersPublishNoEventAndReserveNothing`; `OrderIdSequencePlainTest` | the gap is PREDICTED from the code; no test asserts the next id after a rejection (17 section 8 items 16 and 19) |
| INC-10 | A provider renames a response field (a breaking contract change) | S07-11 shows the SAFE (additive) change | `ModularRemoteModeTest`: `anEvolvedShipmentWithAnUnknownFieldIsReadTolerantlyAndTheFieldDoesNotLeak`, `aMalformedAnswerIsAFailedDeliveryAndNotACrash`; `HttpFulfilmentPortAdapterTest`; `ShipmentContract` | the tolerant read and the failed delivery for a malformed answer; the BREAKING rename is not shipped, it is PREDICTED from `HttpFulfilmentPort.parse` |

## 1. Observability inventory (what a responder actually has)

| Source | How to read it | What it tells you | Limits |
|---|---|---|---|
| HTTP status and body | `curl -sS -i URL`; every failure body is `{"status":N,"error":"code","message":"text"}` with exactly these three fields in this order | the error CODE separates causes: `invalid_request`, `invalid_lines`, `invalid_quantity`, `product_not_found`, `insufficient_stock`, `order_not_found`, `invalid_transition`, `invoice_not_found`, `shipment_not_found`, `unsupported_media_type`, `not_found`, `method_not_allowed`, `internal_error`; lab: `forbidden_host`, `lab_header_required`, `event_not_found`; baseline only: `order_failed` (500) | message texts are free and not contract; a 500 body never shows an exception class or a stack; protocol-level errors that never reach a controller come in Boot's shape (17 section 8 item 26) |
| `GET /lab/consistency` (lab on) | `curl -sS "$B/lab/consistency"` | `consistent`, `violations` (one text per broken invariant), per-product stock, counts of orders, invoices, shipments, `stuckOrders`, and `duplicateEventsIgnored` per module | a snapshot; can show a transient mismatch while an order is being placed (17 section 8 item 20); a stuck order is NOT a violation |
| `GET /lab/events` (modular only) | `curl -sS "$B/lab/events"` | the last at most 1000 events, oldest first, and per event the per-subscriber `DELIVERED` or `FAILED` | the failed delivery records only the exception CLASS NAME (the simple name, for example `InjectedFailureException` or `FulfilmentUnavailableException`), and nothing logs the message: a failed fulfilment delivery cannot be told apart by cause here (see INC-03, INC-04, INC-10 for how to separate them) |
| `GET /lab/info` | `curl -sS "$B/lab/info"` | `application`, `fulfilmentMode` (`in-process` or `remote`), `failingListener`, `labEnabled`; service: `service`, `mode`, `labEnabled` | answers 404 `not_found` with the lab flag off |
| `GET /api/v1/orders`, `/invoices`, `/shipments`, `/stock` | `curl -sS "$B/api/v1/orders"` | the state of each module through its public API | eventually consistent; no history |
| `GET /actuator/health` | `curl -sS "$B/actuator/health"` | `{"status":"UP"}` | liveness only; says nothing about the remote service or stuck orders |
| `bash scripts/compare.sh --format flat` | `app.<name>.<key>=<value>` lines | the Coupling keys | text based, indicative (17 section 8 item 14); UNVERIFIED until run |
| `bash scripts/test.sh NAME` | `app=NAME tests_run=N failures=N errors=N skipped=N` and a total | the unit result | needs Maven and the Mac |
| `bash scripts/run-scenario.sh S07-NN` | exit 0 pass, 1 fail, 2 precondition missing; `all` counts 2 as FAIL and starts nothing itself | the scripted check | needs the Mac |
| `bash scripts/health.sh [NAME|all]` | exit codes | liveness of each app | liveness only |
| Application log | `.run/modular.log`, `.run/baseline.log`, `.run/fulfilment.log` | start-up refusals (`StartupChecks` messages name the PROPERTY, never a value) and `unexpected error` lines from `ApiExceptionHandler` | failed event deliveries are NOT logged anywhere (found by reading: the only loggers are in `ApiExceptionHandler`); treat logs as possibly sensitive although no secret exists this week |
| Thread dump | `jcmd "$(cat .run/modular.pid)" Thread.print` (verify on the Mac) | threads blocked on the bus lock (waiting in `InProcessEventBus.publish`) or inside `HttpFulfilmentPort.ship` | a dump holds class and method names, not secrets |
| JFR recording or heap dump | `jcmd <pid> JFR.start`, `GC.heap_dump` | allocation, GC, objects | may contain the environment and in-memory orders; no secret exists in Week 07, but make the habit: never attach one to a ticket |

Helpers for the commands below (paste once; working directory `week-07`; verify on the Mac; the lab must be on: start with `bash scripts/start.sh --app modular --lab`; the port is 20701 modular, 20702 baseline, 20703 fulfilment service):

```bash
B=http://127.0.0.1:20701
S=http://127.0.0.1:20703
H='X-OrderTown-Lab: 1'
info()             { curl -sS "$B/lab/info"; echo; }
events()           { curl -sS "$B/lab/events"; echo; }
consistency()      { curl -sS "$B/lab/consistency"; echo; }
fail()             { curl -sS -X POST -H "$H" "$B/lab/fail?listener=$1"; echo; }      # billing|fulfilment|inventory|ordering|none
redeliver()        { curl -sS -X POST -H "$H" "$B/lab/redeliver?eventId=$1"; echo; }
redeliver_failed() { curl -sS -X POST -H "$H" "$B/lab/redeliver-failed"; echo; }
service_mode()     { curl -sS -X POST -H "$H" "$S/lab/mode?name=$1"; echo; }          # NORMAL|FAIL|SLOW|EVOLVED
order()            { curl -sS -i -X POST "$B/api/v1/orders" -H 'Content-Type: application/json' \
                       --data "{\"customerId\":\"C-100\",\"lines\":[{\"productId\":\"$1\",\"quantity\":$2}]}"; }
```

## 2. Universal triage

First five minutes, in this order (each step is one command):

```bash
# working directory: week-07
bash scripts/health.sh                      # 1. is each app up
consistency                                 # 2. consistent? violations? stuckOrders? duplicateEventsIgnored?
events                                      # 3. which deliveries are FAILED, for which subscriber, for which event type
info                                        # 4. fulfilment mode? is a failure armed (failingListener)?
tail -n 100 ".run/modular.log"              # 5. start-up refusals, unexpected errors (no failed-delivery lines exist)
```

```mermaid
flowchart TD
    S["Symptom: a customer, the consistency report, a red build or a refused start"] --> H{"health.sh: up?"}
    H -- "no" --> R8["INC-08: read .run/modular.log, the message names the property"]
    H -- "yes" --> T{"What is wrong?"}
    T -- "order CONFIRMED or INVOICED for a long time" --> A{"events: which subscriber FAILED?"}
    A -- "billing, ordering, inventory" --> INC1["INC-01 listener failure"]
    A -- "fulfilment, mode remote" --> B{"service up? answer shape?"}
    B -- "down or 503" --> INC3["INC-03 service down"]
    B -- "up but slow" --> INC4["INC-04 service slow"]
    B -- "up, fast, 200 but still FAILED" --> INC10["INC-10 contract changed"]
    T -- "consistent false after a redelivery" --> INC2["INC-02 out-of-order redelivery"]
    T -- "invoice count differs from orders" --> INC6["INC-06 duplicate event"]
    T -- "build red on the architecture tests" --> INC5["INC-05 boundary violation"]
    T -- "lab answers 404, 403 or 400" --> INC7["INC-07 lab guard"]
    T -- "gap in order ids" --> INC9["INC-09 burnt id"]
```

Rules, in this order of importance:

1. Do not restart first. All state of the lab apps is in memory (17 section 8 item 2): a restart loses every order, invoice, shipment, event record and processed-event set, and with them the evidence. Capture the output of `consistency`, `events`, `GET /api/v1/orders`, `/invoices`, `/shipments` before anything changes (redirect each to a file in a private folder).
2. Do not call `POST /lab/reset` to "fix" anything: it deletes the orders, invoices, shipments, the event log, the processed sets and the cancelled sets, restarts every sequence and clears the failing listener.
3. Disarm a failure with `fail none`; it heals nothing by itself (there is no background retry): recovery is an explicit `redeliver_failed`.
4. Before `redeliver_failed`, run the pre-check of INC-02: redelivery is not causally ordered and can invoice a cancelled order.
5. Never retry `POST /api/v1/orders` whose outcome is unknown: no idempotency key exists, a retry creates a second order. Read `GET /api/v1/orders` first.
6. Never "fix" a failing architecture test by loosening the rule, and never skip it.
7. Change one thing at a time and write the timeline as you go.

## 3. Incident narratives and runbooks

Each incident has: the story (ILLUSTRATIVE), a timeline (ILLUSTRATIVE clock times), detection, root cause, mitigation, fix, prevention, and the scenario or tests that reproduce it.

### INC-01 A listener fails and orders wait (modular; reproduced by S07-07)

Story (ILLUSTRATIVE). The fictional billing squad ships a change to the invoice step. For orders with a particular shape it throws an exception inside `BillingSubscriber`. The bus isolates the failure: the customer still receives 201, the stock is reserved, the order is stored, but the status in the answer is `CONFIRMED` and no invoice exists. Support tickets say "my order never moved on". In the lab the cause is simulated: `POST /lab/fail?listener=billing` arms a sticky failure that the bus throws BEFORE the subscriber's own code runs.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| Tue 09:10 | the billing change is deployed |
| Tue 09:12 | first order answers 201 `CONFIRMED`; stock P1 shows reserved 2, available 3 |
| Tue 09:40 | a customer asks where the invoice is; support finds `GET /api/v1/invoices/ORD-000001` answering 404 `invoice_not_found` |
| Tue 09:50 | `consistency` shows `"consistent":true` and `stuckOrders` 11: not a violation, and growing |
| Tue 09:55 | `events` shows `"subscriber":"billing","status":"FAILED"` for every `OrderConfirmed`, while fulfilment, inventory and ordering are `DELIVERED` |
| Tue 10:20 | the change is rolled back |
| Tue 10:25 | `redeliver_failed` answers `{"redelivered":11,"stillFailing":0}`; the 11 orders end `SHIPPED`, `stuckOrders` is 0 |

Detection (commands; verify on the Mac; the mechanism, not the data, is reproducible).

```bash
# working directory: week-07; lab on
fail billing
order P1 2                  # PREDICTED: 201, "status":"CONFIRMED"
consistency                 # PREDICTED: "consistent":true,"violations":[],"stuckOrders":1,"invoices":0
events                      # PREDICTED: EVT-000001 OrderConfirmed with billing FAILED, the other three DELIVERED
curl -sS "$B/api/v1/stock/P1"   # PREDICTED: onHand 5, reserved 2, available 3
bash scripts/run-scenario.sh S07-07
```

Which listener is armed decides the symptom (PREDICTED from the `ModularBehaviourTest` pairs):

| Armed | Order status in the 201 | Invoice | Shipment | Stock P1 | `consistent` | Heals with `redeliver_failed`? |
|---|---|---|---|---|---|---|
| billing | `CONFIRMED` | none | none | reserved 2, available 3 | true, `stuckOrders` 1 | yes: 1 redelivery, chain runs to `SHIPPED` |
| fulfilment | `INVOICED` | 1 (59000) | none | reserved 2 | true, `stuckOrders` 1 | yes: 2 redeliveries (the lines were remembered from `OrderConfirmed`) |
| inventory | `SHIPPED` | 1 | 1 | on hand 5 reserved 2 (the commit was missed) | FALSE, violations name the stock | yes: 3 redeliveries, stock back to on hand 3 reserved 0 |
| ordering | `CONFIRMED` | 1 | 1 | on hand 3 reserved 0 | FALSE, violations (a shipped order is still `CONFIRMED`) | yes: 3 redeliveries through `INVOICED` to `SHIPPED` |

Root cause. Two causes. (1) The change raised an exception in a subscriber; the bus did exactly what it was designed to do (isolate, record, never fail the customer). (2) Nothing watched the age of the oldest order that is not `SHIPPED`, so the failure was found by a customer. A third, structural cause: the failed-delivery record carries only the exception class name and nothing logs the message, so the responder knows WHO failed and WHEN but not WHY.

Mitigation. Do not restart (rule 1). Roll back or fix the cause, `fail none` in the lab, then `redeliver_failed`. It re-delivers each `FAILED` delivery only to the subscriber that failed, oldest event first, and drains the events the retried handler publishes right after each retry; a delivery that now succeeds is recorded `DELIVERED`. While the listener is still armed it changes nothing (`stillFailing` 1; `redeliverFailedWhileTheListenerIsStillArmedChangesNothing`).

Fix. Correct the subscriber; add a plain test for the input that made it throw (`BillingSubscriberPlainTest` is the place).

Prevention. An alarm on "oldest order older than N minutes and not `SHIPPED` or `CANCELLED`" (the lab's `stuckOrders` is the count); run the consistency report as a post-deploy check (FF-06 of [15-LEADERSHIP.md](15-LEADERSHIP.md)); log the exception message of a failed delivery (an improvement the lab lacks; see the report of defects). Baseline contrast, to say aloud in a review: in the baseline the same failure is `500 order_failed` for the customer, the order stays `CONFIRMED` with the stock reserved, there is no redelivery and only a manual `POST /api/v1/orders/{id}/cancel` heals it (S07-04, S07-07, `BaselineFlawTest`); the modular design converts a customer-visible failure into a delayed, recoverable one, at the price of eventual consistency (17 section 8 items 4 and 13).

Reproduced by. S07-07 and the `ModularBehaviourTest` methods listed in the table at the top.

### INC-02 Out-of-order redelivery invoices a cancelled order (known defect 18, OPEN; reproduced by S07-08)

Story (ILLUSTRATIVE). Billing is down. A customer places an order and cancels it while billing is still failing. Billing recovers. An operator, wanting to flush everything that failed, calls `POST /lab/redeliver-failed`. Billing missed BOTH `OrderConfirmed` (EVT-000001) and `OrderCancelled` (EVT-000002). The recovery replays oldest first for that subscriber, so billing handles `OrderConfirmed` before it has heard of the cancellation, issues INV-000001 for a CANCELLED order, and publishes `InvoiceIssued`. Fulfilment knew about the cancellation and ships nothing; ordering ignores the late `InvoiceIssued` (the state machine refuses a move out of `CANCELLED`); inventory already released the stock. The customer has an invoice for an order they cancelled.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| Wed 11:00 | billing is armed (or failing); order ORD-000001 answers 201 `CONFIRMED` |
| Wed 11:03 | the customer cancels: 200 `CANCELLED`, stock released (reserved 0, available 5) |
| Wed 11:30 | billing recovers; the operator runs `redeliver_failed` and sees `{"redelivered":2,"stillFailing":0}` |
| Wed 11:31 | `GET /api/v1/invoices/ORD-000001` answers 200 for a cancelled order |
| Wed 11:35 | `consistency` answers `"consistent":false` with a violation text that names ORD-000001 |

Detection (verify on the Mac).

```bash
# working directory: week-07; lab on; the sequence of S07-08 Part B
fail billing
order P1 2
curl -sS -X POST "$B/api/v1/orders/ORD-000001/cancel"
fail none
redeliver_failed            # PREDICTED: {"redelivered":2,"stillFailing":0}
curl -sS "$B/api/v1/invoices/ORD-000001"   # PREDICTED: 200, an invoice for a cancelled order
consistency                 # PREDICTED: "consistent":false, one violation that mentions ORD-000001
bash scripts/run-scenario.sh S07-08
```

The pre-check that avoids it (run BEFORE `redeliver_failed`): read `events`; if one subscriber has `FAILED` on an `OrderConfirmed` and `FAILED` on a later `OrderCancelled` of the SAME order, do not run `redeliver_failed`. Redeliver the cancellation first by hand, then the confirmation (the safe order of S07-08 Part A):

```bash
redeliver EVT-000002        # OrderCancelled first: billing remembers the order as cancelled
redeliver EVT-000001        # then the late OrderConfirmed: billing ignores it and counts it
```

Root cause. `InProcessEventBus.redeliverFailed` walks the log oldest first and retries each failed (event, subscriber) pair; `redeliver` re-sends one event to every subscriber. Neither knows causality between events of the same order. `BillingSubscriber` decides from its own knowledge only (the cancelled-order set and the processed ids), and it cannot ask ordering because MR3 forbids the edge. A late `OrderConfirmed` is safe only if the cancellation reached billing first. The code comment of the safe case and the test that pins the flaw both say so (`ModularBehaviourTest`).

Mitigation. Stop redelivering. The lab has no void invoice or credit note: a real system would issue a compensating void (a new event and a new state), never a deletion. In the lab the repair is a lab reset, which loses the evidence (take rule 1 first).

Fix (OPEN, left as the exercise of S07-08). Options in order of cost: (a) a per-order sequence number or version in the event envelope, checked by consumers, so an event older than the order's known state is ignored; (b) redelivery that groups by order and delivers cancellations first, or in causal order; (c) a managed-broker ordering key by `orderId` (14 section "A broker would and would not fix"); (d) a compensating void when a late invoice is detected by the consistency check.

Prevention. The invariant "no `CANCELLED` order has an invoice or a shipment" is already in the consistency report; run it after every redelivery; treat `redeliver_failed` as a command that needs the pre-check, not as a harmless refresh.

Reproduced by. S07-08 (Part A 25 assertions, Part B 10 assertions); the two `ModularBehaviourTest` methods named in the table; known defect 18 (17 section 8 item 18).

### INC-03 The remote fulfilment service is down (FAIL mode; reproduced by S07-10)

Story (ILLUSTRATIVE). The fulfilment service is extracted and the monolith runs with `ordertown.fulfilment.mode=remote`. During a deploy of the service every shipment request answers 503 `service_unavailable` (lab FAIL mode); in a real outage the connection would be refused. The monolith keeps answering 201 with the order `INVOICED`: the invoice was issued, the parcel was not created. `HttpFulfilmentPort` turns a non-2xx status or an I/O error into a `FulfilmentUnavailableException`; `FulfilmentSubscriber` lets it propagate; the bus records the `InvoiceIssued` delivery to `fulfilment` as `FAILED` and does not mark the event processed.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| Thu 14:00 | the service deploy starts; shipment requests answer 503 |
| Thu 14:02 | orders answer 201 `INVOICED`; `GET /api/v1/shipments/ORD-00000N` answers 404 `shipment_not_found` |
| Thu 14:10 | `consistency`: `"consistent":true`, `stuckOrders` 6, invoices 6, shipments 0 |
| Thu 14:12 | `events`: fulfilment `FAILED` on each `InvoiceIssued`; the service health still answers 200 in FAIL mode (the lab mode does not touch health); in a real outage it would not answer |
| Thu 14:30 | the service is healthy; `redeliver_failed` answers `{"redelivered":6,"stillFailing":0}`; six orders `SHIPPED`; no order has two shipments |

Detection (verify on the Mac; needs both apps; S07-10 starts them itself).

```bash
# working directory: week-07; both apps started with --lab, the modular app with --fulfilment-mode remote
service_mode FAIL
order P1 2                                   # PREDICTED: 201, "status":"INVOICED"
curl -sS -i "$S/api/v1/shipments/ORD-000001" # PREDICTED: 503 service_unavailable (GET also fails in FAIL mode)
curl -sS "$S/actuator/health"                # PREDICTED: 200 {"status":"UP"}: the lab mode does not touch health
consistency                                  # PREDICTED: consistent true, stuckOrders 1
service_mode NORMAL
redeliver_failed                             # PREDICTED: redelivered 1 (more with more orders), stillFailing 0
bash scripts/run-scenario.sh S07-10
```

Separating this incident from INC-04 and INC-10, because `events` shows only the class name `FulfilmentUnavailableException` for all three: call the service directly. A refused connection or a 503 is INC-03; a request that hangs (use `curl --max-time 5`) is INC-04; a fast 200 or 201 whose body lacks a required field is INC-10.

Root cause. The service was unavailable, and the monolith deliberately does not make fulfilment a precondition of an order: the remote call is behind a port, bounded, and its failure is isolated. What turns an outage into a backlog is only that nothing retries by itself (17 section 8 item 10).

Mitigation. Restore the service, then `redeliver_failed`. It is safe to repeat: the service is idempotent per `orderId` (a repeat of the same lines answers 200 with `Idempotent-Replay: true` and the same shipment id), and `FulfilmentSubscriber` ignores an `InvoiceIssued` for an order already shipped, so a redelivery after a shipment exists creates no second shipment (`redeliveringInvoiceIssuedAfterShippingCreatesNoSecondRemoteShipment`).

Fix. In production: a retry with backoff and jitter for an idempotent call, a circuit breaker, an alarm on the age of the oldest `INVOICED` order and on the dead-letter depth (CLOUD_EQUIVALENCE entries "Queues" and "Pub/sub and event routing").

Prevention. Keep the service idempotent per business key; keep `ShipmentContract` green on the service side; run S07-10 after any change to `HttpFulfilmentPort`.

Reproduced by. S07-10 (FAIL part: 11 of its 37 assertions); `ModularRemoteModeTest` (8 tests) against a fake server.

### INC-04 The remote fulfilment service is slow, and the bus lock compounds it (SLOW mode; one order reproduced by S07-10, the concurrency effect PREDICTED)

Story (ILLUSTRATIVE). The service is not down, it is degraded: every shipment answer takes about 4 seconds (the lab SLOW mode, `fulfilment.lab.slow-ms` default 4000, range 100..30000). The monolith's request timeout is 2000 ms, so `HttpFulfilmentPort` gives up after about 2 seconds, throws `FulfilmentUnavailableException`, and the order answers 201 `INVOICED`. For ONE order that is exactly the designed, bounded behaviour. The incident is what happens under concurrency: `InProcessEventBus` holds one bus-wide lock for the whole drain, and the remote call is inside the drain, so every other `POST /orders` and `POST /orders/{id}/cancel` queues behind the order that is waiting for the service. Reads that do not touch the bus keep answering.

Timeline (ILLUSTRATIVE; the arithmetic is the model of 19 section "The bus lock and the remote call" with the assumed arrival rate of 2 orders per second).

| Time | Event |
|---|---|
| Fri 16:00 | the service starts answering after about 4 seconds |
| Fri 16:00:30 | the median `POST /orders` latency is no longer milliseconds: it is a multiple of 2 seconds, the larger the longer the queue; `GET /api/v1/products` is still fast |
| Fri 16:02 | the backlog grows by about 1.5 requests per second (2 arriving, 0.5 completing); after about 133 seconds the 200 servlet threads (UNVERIFIED default) are all waiting |
| Fri 16:03 | health and read endpoints also stop answering (no free thread); the orchestrator would restart the container, which in the lab would lose all state |
| Fri 16:20 | the service recovers; the backlog drains in seconds |
| Fri 16:25 | `redeliver_failed` ships the orders that stayed `INVOICED`; the service answers 200 `Idempotent-Replay: true` for any shipment it had completed after the client gave up |

Detection (verify on the Mac).

```bash
# working directory: week-07; both apps with --lab, modular in remote mode
service_mode SLOW
time order P1 2                                   # PREDICTED: about 2 s (the read timeout, not 4 s), 201, "status":"INVOICED"
curl -sS "$S/api/v1/shipments/ORD-000001"         # the service may complete the shipment after the client gave up: poll briefly
curl -sS --max-time 5 -o /dev/null -w '%{http_code} %{time_total}\n' "$S/api/v1/shipments/ORD-000001"   # PREDICTED: the service answers slowly (about 4 s)
service_mode NORMAL
redeliver_failed
bash scripts/run-scenario.sh S07-10
```

To see the lock effect yourself (PREDICTED; no scenario does this, the blank table is in 19 section 12.2): with the service in SLOW mode, send two `POST /orders` at the same moment and time both; the second should take about two timeouts. A thread dump (`jcmd "$(cat .run/modular.pid)" Thread.print`, verify on the Mac) should show one thread inside `HttpFulfilmentPort.ship` and the others waiting in `InProcessEventBus.publish`.

Root cause. A network call with a bounded timeout is placed inside a global critical section (17 section 8 item 17 names the serialisation; item 10 names the missing breaker and retry; the combination is an additional doubt of this document). A slow dependency is more dangerous than a dead one: failing fast costs nothing, hanging costs the full timeout inside a global lock.

Mitigation. Put the service back to normal or make it fail fast (in the lab `service_mode FAIL`; in production take it out of rotation); then `redeliver_failed`. Do not raise the read timeout (the setting is bounded 100..10000 ms by `StartupChecks` for a reason: at the upper limit the ceiling is 0.1 order per second per process).

Fix. Short timeouts for an idempotent call; a circuit breaker so that after a few failures the call fails immediately; a bulkhead that bounds concurrent remote calls; and moving the remote call out of the request thread and out of the lock (a worker per subscriber or a broker). Each is a Week 09 topic; the lab documents the hazard and does not fix it.

Prevention. An alarm on request latency percentile approaching the read timeout; an alarm on thread pool saturation; a game-day drill with the SLOW mode and a second concurrent order; keep the timeouts in the deployment configuration under review.

Reproduced by. S07-10 for the single-order bound (the elapsed time of the timed POST is at least 1500 ms and at most 9999 ms, 2 of its 37 assertions); the concurrent effect is NOT reproduced.

### INC-05 A boundary violation reaches a pull request (reproduced by S07-05)

Story (ILLUSTRATIVE). The fictional billing squad is two days from a deadline. To print the order creation time on an invoice a developer imports `com.senior.ordertown.ordering.internal.InMemoryOrderStore` into `billing.internal` and reads the order directly, "because the event does not carry it" (`OrderConfirmed` carries the order id, the customer id, the lines and the subtotal, not `createdAt`). The code compiles, the unit tests pass, the HTTP contract is green. In the same sprint another developer, to show a product name on an order, makes a `catalog` class call the `OrderingApi` (a public API, so MR1 is satisfied) which closes a cycle with the real `ordering` to `catalog` edge.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| Mon 15:00 | the first change is pushed; the fast tests are green |
| Mon 15:06 | `ModuleBoundaryTest` fails: `mr1OrderingInternalIsPrivate` and `mr3BillingDependsOnSharedOnly` name the class and the rule text; the pull request cannot merge |
| Mon 15:30 | the developer adds the creation time to `OrderConfirmed` instead (published-language change, section 4 of [15-LEADERSHIP.md](15-LEADERSHIP.md)); 7 test files that construct the record need an update (COUNTED, 19 section 3) |
| Tue 11:00 | the second change is pushed; MR1 passes (the catalog uses only a public API) but `mr2TopLevelSlicesAreFreeOfCycles` and `mr3CatalogDependsOnSharedOnly` fail |

Detection (verify on the Mac).

```bash
# working directory: week-07
bash scripts/test.sh modular --tests ModuleBoundaryTest                      # the rules on the production classes
bash scripts/test.sh modular --tests ModuleBoundaryViolationProbeTest        # proof that each rule can fail
bash scripts/run-scenario.sh S07-05
bash scripts/compare.sh --format flat | grep -E 'area_cycles|cross_area_internal_refs|bidirectional_area_pairs'   # PREDICTED: modular 0, 0, 0 on the original lab
```

Root cause. Two causes. (1) The need was real (an invoice header wants the order time) and the architecture offered no cheap legitimate way, so the shortcut was tempting; (2) without an enforced rule the shortcut compiles and passes every functional test. The rules exist as separate checks because each has a different reason: MR1 forbids internals, MR3 forbids undeclared edges (so a catalog-to-ordering API call is caught even though it uses only a public type), MR2 forbids the cycle (`mr1AcceptsTheCatalogProbeBecauseItUsesOnlyAnApi` pins that distinction).

Mitigation. The pull request does not merge. Never "fix" the test by adding an exclusion.

Fix. Move the data through the published language (an event field) or through a public API along a declared edge; if a new edge is truly needed, change the module map by ADR and update the rules together.

Prevention. The architecture tests are a required check (FF-01, FF-02); every rule has a violation probe (7 probe classes, 13 tests) and a guard that its selection is non-empty (guard tests in `ModuleBoundaryTest`), because a rule that silently judges an empty set passes forever (17 section 8 item 7; ArchUnit 1.4.1 behaviour on empty selections is UNVERIFIED, C-02). Know the limits: ArchUnit sees class-file dependencies only, so reflection, bean-name wiring and event payloads by string are invisible (17 section 8 item 6).

Reproduced by. S07-05 (10 assertions: 2 test classes x 5) and the probe tests.

### INC-06 A duplicate event arrives (reproduced by S07-06)

Story (ILLUSTRATIVE). A dashboard shows fewer invoices than orders for an hour because a downstream consumer was lagging. An operator replays the event log "to be safe": `POST /lab/redeliver?eventId=EVT-000001` twice and then every event once. Delivery is at least once in any broker, and a replay is the human version. A non-idempotent billing would issue a second invoice (the customer is charged twice), inventory would commit `OrderShipped` twice (the shelf shows two units fewer than were shipped), and fulfilment would create a second shipment. In the modular app every subscriber is an idempotent consumer: it remembers the event ids it processed and checks the order state, so a duplicate is ignored and counted.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| Sat 10:00 | the dashboard shows 98 invoices for 100 orders |
| Sat 10:05 | the operator replays EVT-000001 twice and the whole log once; each redelivery answers 200 and `"deliveries":4` |
| Sat 10:07 | invoices still equal orders; `duplicateEventsIgnored` grew in billing, fulfilment, inventory and ordering; `consistent` is true |

Detection (verify on the Mac).

```bash
# working directory: week-07; lab on
order P1 2                                           # the standard order: EVT-000001 OrderConfirmed, EVT-000002 InvoiceIssued, EVT-000003 OrderShipped
redeliver EVT-000001                                 # PREDICTED: {"eventId":"EVT-000001","deliveries":4}
redeliver EVT-000001
curl -sS "$B/api/v1/invoices"                        # PREDICTED: exactly one invoice
consistency                                          # PREDICTED: consistent true; duplicateEventsIgnored.billing at least 2
bash scripts/run-scenario.sh S07-06
```

Root cause (of the risk). At-least-once delivery. The protection lives in four places: `InvoiceService.issueFor` ignores an event id it already processed, an order that already has an invoice and an order known as cancelled; `OrderSubscriber` and `InventorySubscriber` remember ids only after a transition was APPLIED and also let the order state machine and the reservation state decide; `FulfilmentSubscriber` ignores an `InvoiceIssued` for an order already shipped or cancelled; each counts what it ignores.

Mitigation. Nothing is needed: a replay is harmless in the lab. What a replay does NOT repair: a duplicate protection cannot create a missing follow-up. Known defect 23: `BillingSubscriber` marks the event processed before it publishes `InvoiceIssued`; if the process died between the two statements the invoice would exist, the follow-up event would never be published, and a redelivery of the same `OrderConfirmed` would be a no-op (an order stuck `CONFIRMED` with an invoice; the consistency report does not call it a violation). In the lab a crash empties memory, so this is a design note for the durable version (an outbox, ADR-015).

Fix. None needed for duplicates; for defect 23 write the processed mark and the follow-up event in one transaction.

Prevention. Keep S07-06 as a regression; require idempotency in review (checklist item 4 of [15-LEADERSHIP.md](15-LEADERSHIP.md)); watch the ignored counters: a sudden growth means someone is replaying or a producer is duplicating. The processed-id sets grow without bound (19 section 10).

Reproduced by. S07-06 (31 assertions); `orderConfirmedRedeliveredTwiceKeepsOneInvoiceAndGrowsTheCounters`; `redeliveringTheWholeLogChangesNothingButTheIgnoredCounters`; the plain tests of each subscriber.

### INC-07 The lab guard is misused or misunderstood (reproduced by S07-02 and S07-12)

Story (ILLUSTRATIVE). A new engineer runs `curl -X POST http://127.0.0.1:20701/lab/reset` and gets `400 lab_header_required`; he does not know the header and decides the endpoint is broken. A colleague reaches the app through a name that is not `127.0.0.1` or `localhost` (a reverse proxy, a container alias) and gets `403 forbidden_host`; she proposes to "turn the guard off". A third person starts the app without `--lab` and sees `404 not_found` on `/lab/info`, which looks like a missing route. Each response is designed: the guard order is flag (404), then Host (403), then header for a POST (400), and the guard runs before any lab logic (`LabGuardFilter`, `LabGuard.check`). The 404 comes first on purpose, so that a probe cannot tell whether a lab exists. The header forces a CORS preflight that no endpoint answers (no CORS configuration exists anywhere), and the Host check blunts DNS rebinding.

Symptom, cause and the right and wrong fixes (PREDICTED from `LabGuard`):

| Symptom | Cause | Right fix | Wrong fix |
|---|---|---|---|
| 404 `not_found` on any `/lab/**`, API fine | `ordertown.lab.enabled=false` (the default) | start with `bash scripts/start.sh --app modular --lab` | removing the flag check |
| 403 `forbidden_host` | the `Host` header is not exactly `127.0.0.1:<port>` or `localhost:<port>` (the port is the connection's port, never read from a header; `[::1]`, `127.0.0.2` and other names are refused) | call `http://127.0.0.1:20701/...` or `http://localhost:20701/...` | allowing any host |
| 400 `lab_header_required` on a POST | missing header, or a value other than `1` (`X-OrderTown-Lab: 0` is refused) | add `-H 'X-OrderTown-Lab: 1'` | dropping the header check for convenience |
| a browser page on another origin cannot call the lab | the custom header triggers a preflight and no endpoint answers it | none needed: this is the protection | adding a permissive CORS configuration |
| a scripted check fails only on a `GET /lab/info` with the wrong Host | the Host check applies to GET too | use a correct Host | exempting GET |

Detection (verify on the Mac).

```bash
# working directory: week-07
curl -sS -i -X POST "$B/lab/reset"                                    # PREDICTED: 400 lab_header_required
curl -sS -i -X POST -H "$H" -H 'Host: evil.example:20701' "$B/lab/reset"   # PREDICTED: 403 forbidden_host (the Host check comes first)
curl -sS -i -X POST -H "$H" "$B/lab/reset"                            # PREDICTED: 200 {"status":"reset"}
bash scripts/run-scenario.sh S07-12                                   # 19 guard assertions and 13 lab-off assertions
```

Root cause. A guard with three layers and a deliberate order, whose messages are terse. Remember what it is not: it is not authentication (17 section 8 item 5), and the app also refuses to start on any address other than `127.0.0.1` (INC-08).

Mitigation and fix. Document the three answers in the runbook ([08-RUNBOOK.md](08-RUNBOOK.md)) and print the header in every example; keep helper functions (`lib.sh` adds the header to every lab POST). Never weaken the guard to make a script pass.

Prevention. Tests for each branch (`LabGuardPlainTest`, `labPostNeedsTheLabHeaderAndLabGetDoesNot`, `labRequestWithAForeignHostHeaderIsForbidden`, `ModularLabOffTest` for the flag); S07-12 asserts both the response codes and the exact three-field body. A doubt for the reviewer: the header requirement applies to the method `POST` only, so another mutating method to `/lab/**` would pass the guard without the header; no lab handler accepts one today (it would answer 405), but a future `DELETE` handler would need the check added.

Reproduced by. S07-02 (guard part), S07-12 (13 lab-off and 19 guard assertions of its 53), `ModularBehaviourTest`, `ModularLabOffTest` (4 tests).

### INC-08 A deploy starts with an unsafe configuration and is refused (reproduced by S07-12)

Story (ILLUSTRATIVE). A release engineer sets `ordertown.fulfilment.mode=remtoe` (a typo), another deploy points the remote URL at a machine that is not loopback, a third sets a read timeout of 5 ms "to be fast", a fourth binds the server to `0.0.0.0` so a colleague can reach it. Each of these would otherwise fail later and in a confusing place (a missing bean, a connection that goes to a stranger's host, every call timing out, an unguarded lab on the network). The modular app refuses to start and exits non-zero, with a message that names the PROPERTY and never a value.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| Mon 08:30 | the deploy with `ordertown.fulfilment.mode=remtoe` starts; the process exits within seconds |
| Mon 08:31 | `.run/modular.log` ends with `ordertown.fulfilment.mode must be in-process or remote`; `start.sh` reports a failed start |
| Mon 08:40 | the property is corrected; the app starts; `GET /lab/info` shows `"fulfilmentMode":"in-process"` |

The refusals, with the exact messages of `platform.config.StartupChecks.check` (an `IllegalStateException`; the first violation wins, in this order):

| Condition | Message |
|---|---|
| `ordertown.fulfilment.mode` not `in-process` or `remote` | `ordertown.fulfilment.mode must be in-process or remote` |
| mode `remote` with no URL | `ordertown.fulfilment.url is required when ordertown.fulfilment.mode=remote` |
| mode `remote` with a URL that is not exactly `http://127.0.0.1:<port>` or `http://localhost:<port>` (port 1..65535, no user info, path empty or `/`, no query, no fragment) | `ordertown.fulfilment.url must be http://127.0.0.1:<port> or http://localhost:<port> (loopback only, no user info, no path)` |
| connect timeout missing or outside 100..10000 ms | `ordertown.fulfilment.connect-timeout-ms must be between 100 and 10000` |
| read timeout missing or outside 100..10000 ms | `ordertown.fulfilment.read-timeout-ms must be between 100 and 10000` |
| `server.address` not `127.0.0.1` (a missing value would bind every interface and is refused too) | `server.address must be 127.0.0.1: OrderTown is a local lab` |

Detection (verify on the Mac; S07-12 runs all of these; the jar must be built).

```bash
# working directory: week-07
bash scripts/start.sh --app modular --fulfilment-mode bogus --lab    # refused by start.sh itself: exit status 1 or more, its message names --fulfilment-mode
bash scripts/start.sh --app modular --lab --fulfilment-mode remote --fulfilment-url http://192.0.2.10:20703
tail -n 20 ".run/modular.log"                                        # PREDICTED: the message names ordertown.fulfilment.url
java -jar apps/modular/target/ordertown-modular.jar --server.port=0 --server.address=127.0.0.1 --ordertown.fulfilment.read-timeout-ms=5
java -jar apps/modular/target/ordertown-modular.jar --server.port=0 --server.address=0.0.0.0
bash scripts/run-scenario.sh S07-12
```

Root cause. Configuration drift with no validation, which the application turns into a startup refusal. WHY the check is a `BeanFactoryPostProcessor`: it runs after the bean definitions are loaded and before any singleton is created, reading the same `Environment` that the binder uses. A plain bean would be created in registration order, after the billing and fulfilment beans; with a bad mode no `FulfilmentPort` bean exists, the wiring of `FulfilmentSubscriber` would fail first with a generic "no qualifying bean" message, and the check that names the property would never be reached. UNVERIFIED on Spring Boot 4.0.0 / Spring 7 (verify on the Mac that the message appears and no other error precedes it). The baseline and the service use `InitializingBean` checks because they have no such bean-order problem.

Mitigation. Correct the property. Never relax the check, never set `server.address` to a wider value to "make it reachable": the boundary in a shared environment is network policy and identity (14 section 6), not a bind address.

Fix. Add a smoke start with a deliberately broken configuration to the deployment pipeline: it must fail (the same idea as S07-12). Keep the messages naming the property.

Prevention. `StartupChecksPlainTest` for each app tests the pure `check` method without Spring; S07-12 tests the real refusals including the exit status; the readiness probe in an orchestrator would keep the broken instance out of rotation (PREDICTED; a crash loop in an orchestrator is NOT reproduced).

Reproduced by. S07-12 (12 refusal assertions of its 53: six cases x 2) and the platform `StartupChecksPlainTest`.

### INC-09 A burnt order id is read as a lost order (known defects 16 and 19; PREDICTED, no scenario asserts it)

Story (ILLUSTRATIVE). Support's weekly reconciliation assumes order ids are consecutive and flags "missing order ORD-000001" after a customer's request for the last Desk Lamp was refused with 422 `insufficient_stock`. Nothing is missing: `OrderService.place` draws the order id AFTER validation and pricing and BEFORE the reservation, so a reservation that fails burns the id. The rejected order is not stored, no event is published and nothing stays reserved (`rejectedOrdersPublishNoEventAndReserveNothing`). The baseline draws its id only after the reservation succeeded, so it does NOT burn an id: for the same sequence of requests the two apps agree on every contract assertion and disagree on the id that follows a rejection (17 section 8 item 19), a trap for any script that compares ids across the two apps.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| Wed 09:00 | the last P2 is reserved by another customer's order |
| Wed 09:05 | a second request for P2 answers 422 `insufficient_stock`; the id ORD-000002 is drawn and lost |
| Wed 09:10 | the next accepted order is ORD-000003; `GET /api/v1/orders` shows ORD-000001 and ORD-000003 |
| Fri 17:00 | the weekly check flags ORD-000002 as missing |

Detection (verify on the Mac).

```bash
# working directory: week-07; lab on; fresh reset on both apps
order P2 2                                    # PREDICTED: 422 insufficient_stock (stock of P2 is 1); the id ORD-000001 is burnt on the modular app
order P1 2                                    # PREDICTED: 201 with "orderId":"ORD-000002" on the modular app (the baseline would answer ORD-000001)
curl -sS "$B/api/v1/orders"                   # PREDICTED: one order, ORD-000002
consistency                                   # PREDICTED: consistent true
```

Which rejections burn an id (PREDICTED by reading `OrderService.place`): `invalid_lines`, `invalid_quantity` and `product_not_found` happen before the id is drawn and burn nothing; `insufficient_stock` happens after and burns one. The reason for the order of operations is in the code comment: the aggregate is built (and so validated) before the reservation so that no failure after the reservation can leave stock held for an order that was never stored.

Root cause. Two designs, each defensible, and an unstated assumption in a consumer (consecutive ids). The contract does not promise consecutive ids, and no test asserts the next id after a rejection (17 section 8 item 16).

Mitigation and fix. Teach consumers that order ids are unique and increasing, not gapless (the recommended fix). The alternative, drawing the id after a successful reservation, changes the failure handling (a failure between the reservation and the draw would leave stock reserved without an order) and should be an ADR.

Prevention. State "ids are unique, never gapless" in [01-REQUIREMENTS.md](01-REQUIREMENTS.md) and the runbook; never compare ids across the modular and the baseline app after a rejection; reconcile on state, not on id gaps.

Reproduced by. Not reproduced: S07-03 asserts that a rejection leaves stock and orders untouched on both apps, which is the invariant that matters; the id gap itself is PREDICTED.

### INC-10 A provider renames a response field (a breaking contract change; the safe additive case is S07-11)

Story (ILLUSTRATIVE). The fulfilment team "cleans up" the service response and renames `trackingCode` to `tracking`. The service-side build runs `ShipmentContract` (20 tests) and fails, but the change is merged with the test marked as expected to fail, and deployed. From that moment the monolith's `HttpFulfilmentPort` finds no `trackingCode` in a perfectly healthy 201 answer, throws `FulfilmentUnavailableException` ("the fulfilment answer lacks the field trackingCode") and every `InvoiceIssued` delivery to fulfilment is `FAILED`. Customers get 201 `INVOICED`. The dangerous part: the service HAS created the shipment (a real parcel in a real system) while the monolith records none, so the two processes disagree.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| Tue 13:00 | the renamed response is deployed |
| Tue 13:05 | orders answer 201 `INVOICED`; `stuckOrders` grows |
| Tue 13:20 | `events` shows fulfilment `FAILED` on each `InvoiceIssued`, class name `FulfilmentUnavailableException`; the service health answers 200 and a direct POST answers 201 quickly (so it is neither INC-03 nor INC-04) |
| Tue 13:35 | `GET $S/api/v1/shipments/ORD-000001` answers 200 with the new shape; `GET $B/api/v1/shipments/ORD-000001` answers 404: the two processes disagree |
| Tue 14:00 | the service change is rolled back; `redeliver_failed` gets the old shape, which the tolerant reader accepts; the monolith records the shipments; each redelivery was a replay (200, `Idempotent-Replay: true`), so no parcel was created twice |

Detection (verify on the Mac; the lab can only simulate the SAFE change with the `EVOLVED` mode, which ADDS `estimatedDeliveryDays`; a rename needs a code change on a scratch copy).

```bash
# working directory: week-07; both apps with --lab, modular in remote mode
service_mode EVOLVED
order P1 2                                    # PREDICTED: 201 "status":"SHIPPED": the unknown field is ignored (the tolerant reader)
curl -sS "$S/api/v1/shipments/ORD-000001"     # PREDICTED: the extra field "estimatedDeliveryDays":2 is visible on the service
curl -sS "$B/api/v1/shipments/ORD-000001"     # PREDICTED: the monolith's own view does not contain it
service_mode NORMAL
bash scripts/run-scenario.sh S07-11
```

Root cause. A removal (a rename is a removal plus an addition) of a field that a consumer requires, released without the provider's contract suite as a gate. The tolerant reader was designed for ADDITIVE change: unknown fields are ignored, but the five required fields (`shipmentId`, `orderId`, `carrier`, `trackingCode`, `status`) must be present as non-blank strings, and a body larger than 64 KiB or an answer for a different order is also refused (`HttpFulfilmentPort.parse`; the 64 KiB cap is checked after the body is buffered, 17 section 8 item 22).

Mitigation. Roll the provider back, then `redeliver_failed`. Check the two processes agree afterwards (`GET /api/v1/shipments` on both).

Fix. Expand then contract: add `tracking` next to `trackingCode`, migrate every reader, then remove `trackingCode` in a later release (ADR-011; [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md)).

Prevention. Make `ShipmentContract` a required check on the provider's pipeline (no "expected to fail" marks); add a consumer-side test for each required field (`HttpFulfilmentPortAdapterTest` covers malformed answers against a fake server); consider consumer-driven contracts when more than one consumer exists (18 CMP-05 and CMP-07); log the message of a failed delivery so the cause names the missing field (an improvement the lab lacks).

Reproduced by. S07-11 (17 assertions) shows the safe additive case; `aMalformedAnswerIsAFailedDeliveryAndNotACrash` and `HttpFulfilmentPortAdapterTest` show that a bad answer becomes a failed delivery; the rename itself is PREDICTED.

## 4. Blameless post-incident review template

| Section | Content |
|---|---|
| Summary | one paragraph: customer effect, duration, detection, resolution |
| Impact | orders affected, orders stuck, invoices wrong, parcels created, stock held (read from `consistency` and the list endpoints, not from memory) |
| Timeline | UTC times of: first symptom, detection, first action, mitigation, resolution |
| Detection | who or what noticed, and how long after the first symptom |
| Root cause | the mechanism, naming the code path (class and method) and the condition that triggered it |
| Contributing factors | what made it hard to see (for example: failed deliveries log only a class name) |
| What went well | rules, tests, guards that worked |
| Fixes | with owner and date; each fix names the test or rule that will keep it fixed |
| Open items | the known defect numbers of 17 section 8 that remain OPEN |
| Evidence kept | the captured outputs of `consistency`, `events` and the list endpoints, stored privately |

## 5. Blank incident log (fill in when a scenario or a drill is run on the Mac)

| Incident | Scenario run | Date | Exit code | Assertions passed / total | Matches the narrative? | Notes |
|---|---|---|---|---|---|---|
| INC-01 | S07-07 | | | / 50 | | |
| INC-02 | S07-08 | | | / 35 | | |
| INC-03, INC-04 | S07-10 | | | / 37 | | |
| INC-05 | S07-05 | | | / 10 | | |
| INC-06 | S07-06 | | | / 31 | | |
| INC-07, INC-08 | S07-12 | | | / 53 | | |
| INC-09 | S07-03 (partial) | | | / 54 | | |
| INC-10 | S07-11 (safe case) | | | / 17 | | |

## 6. Defects and doubts found while writing this document (not in 17 section 8 at the time of writing)

1. Failed deliveries are not logged: the bus records the exception class name only and no logger exists in the bus, the subscribers or the remote adapter (found by reading: the only loggers are in `ApiExceptionHandler`). The cause of a failed delivery (for example the `FulfilmentUnavailableException` messages "did not answer in time", "answered status 503", "lacks the field trackingCode") is lost, so INC-03, INC-04 and INC-10 look identical in `GET /lab/events`.
2. The remote call is made inside the bus-wide lock, so a slow service stalls every other order and cancel for up to the read timeout each (INC-04): a compounding of 17 section 8 items 10 and 17, PREDICTED from the code, not covered by a test or scenario.
3. The lab guard requires the custom header only for the method `POST`; another mutating method to `/lab/**` would pass the guard without it (no such handler exists today).
4. `POST /api/v1/orders` has no idempotency key, so a retry after an unknown outcome creates a second order; this is a contract omission, not a code defect, and it matters the moment a gateway or a client retries.
5. Event ids are marked processed at different moments in different subscribers (billing and the remember and cancel steps of fulfilment mark first; ordering, inventory and the shipping step of fulfilment mark after the effect): each choice is defensible, none is recorded in one place.

## 7. What this document does not claim

No incident was reproduced on a running system; no time, count or duration is a measurement; no claim is made that the modular design avoids incidents (it changes their shape: a customer-visible failure becomes a delayed, recoverable one, at the price of eventual consistency and of a hazard, known defect 18, that the baseline does not have because it has no events). Real-world causes (a bug, an outage, a network partition) are simulated by the sticky failure switch and by the service lab modes, which are more regular than reality.


