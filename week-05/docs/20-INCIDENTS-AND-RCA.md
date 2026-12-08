# 20 - Incidents and RCA (Week 05, PayPlay)

Status: GENERATED / NOT EXECUTED. The runbooks below were written from the code, the scripts and the scenarios; none was exercised on a running system. The eight incident narratives are FICTIONAL, blameless teaching stories, not records of real events: every name, clock time, count and duration in them is invented and labelled ILLUSTRATIVE. Predicted symptoms are PREDICTIONS. Metric and flat-statistics key names that depend on how `ServiceStats.flat` flattens nested maps are marked UNVERIFIED until read on the Mac. Commands that depend on macOS, the JDK, curl builds or Boot 4 are marked "verify on the Mac". Defects are cited as "17 section 8 item N". The working directory for every command is `week-05`. The shop, the providers, the cards, the wallets, the UPI addresses and the orders are fictional and simulated; no secret appears here: the webhook secret and the admin token live in `.run/webhook-secret` and `.run/admin-token` and are passed through a file (`--secret-file`) or curl's standard-input configuration, never on a command line.

Related: [09-SCENARIOS.md](09-SCENARIOS.md) (the scripted forms of the incidents), [08-RUNBOOK.md](08-RUNBOOK.md) (start, stop, reset), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [17-VERIFICATION.md](17-VERIFICATION.md), [15-LEADERSHIP.md](15-LEADERSHIP.md) (incident communication), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) (the arithmetic behind several incidents), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [04-CONCEPTS.md](04-CONCEPTS.md), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) (graceful degradation priorities, retry amplification).

Which scenario reproduces which incident (the last column says honestly how much of the incident the scenario shows):

| Incident | Narrative | Scenario | Tests that prove the mechanism | How much is reproduced |
|---|---|---|---|---|
| INC-01 | Double charge after a timeout and a customer retry | S05-06 | `LegacyEngineTest`, `LegacyPaymentProcessorTest` (`timeoutIsFailedAndTheCustomersRetryChargesAgain`), `IdempotencyTest` | the mechanism, on the legacy engine, completely |
| INC-02 | Webhook storm from a provider that replays events | S05-09 (one duplicate only) | `WebhookTest`, `WebhookApiTest`, `PaymentEventBusTest` | one duplicate; the storm and its cost are PREDICTED, not scripted |
| INC-03 | Vendor DOWN: failover on every request and a client retry loop | S05-04 | `FailoverTest`, `RoutingStrategiesTest`, `LabApiTest` | one failover and one fail-fast; the client-side loop only by the manual loop below |
| INC-04 | Payments stuck in UNKNOWN | S05-05 | `ReconciliationTest`, `AdminApiTest`, `PaymentApiTest` | completely, at a small scale |
| INC-05 | A slow observer slows every payment | S05-10 (failure side only) | `ObserverAndResetTest`, `PaymentEventBusTest`, `ListenersTest` | the exception side; the slowness side is NOT REPRODUCED (no sleeping listener exists) |
| INC-06 | Mis-signed webhooks rejected after a secret change | S05-09, S05-12 | `WebhookSignerTest`, `WebhookTest`, `WebhookApiTest` | the rejection and its safety, completely; the rotation itself is PREDICTED |
| INC-07 | A restart forgets keys, payments and event ids | none | `ObserverAndResetTest` (`resetForgetsPaymentsEventIdsSequencesRefundNumbersAndIdempotencyKeys`) | NOT REPRODUCED LOCALLY: the lab's vendors are in the same process and forget too |
| INC-08 | A refund times out although the provider refunded | none | `RefundApiTest`, `RefundTest`, `aRefundIsIdempotentByRefundRef` in the provider contract | the gateway side only; NOT REPRODUCED LOCALLY at the vendor |

## 1. Observability inventory (what a responder actually has)

| Source | How to read it | What it tells you | Limits |
|---|---|---|---|
| HTTP status and body | `curl -sS -i URL`; the body is `{"status":N,"error":"code","message":"text"}` | the error CODE separates causes: `payment_in_progress` and `order_already_paid` (409), `idempotency_key_reused` (422), `request_in_progress` (503), `webhook_signature_invalid` (401), `provider_unavailable` (502), `internal_error` (500), the `invalid_*` family (400); a DECLINED payment is still 201 with the business outcome in `status` | message texts are not contract; container-level rejections use Boot's body (17 section 8 item 15) |
| `X-Request-Id` | echoed on every response (an incoming id of 1 to 64 characters of `A-Za-z0-9_-`, otherwise a UUID) | correlate a client report with a log line | the application log does not print an id for every request |
| `GET /api/v1/payments/{id}` and `GET /api/v1/payments/{id}/events` | `curl -sS "$B/api/v1/payments/PAY-000001/events"` | the state history with `seq`, `from`, `to`, `trigger`, `detail` (for example `PENDING->UNKNOWN via PROVIDER_TIMEOUT`) | per payment only; no search by status |
| `GET /api/v1/payments?orderId=O1` | list of the order's payments ascending by id | several FAILED payments with failureCode `provider_timeout` for one order while the vendor ledger holds one charge per attempt (the double-charge signature in INC-01) | one order at a time |
| `GET /lab/stats?format=flat` (lab mode only) | `curl -sS "$B/lab/stats?format=flat"` | sorted `path=value` lines: `engine`, `routing`, `payments.total`, `payments.byStatus.<STATUS>` (all eight always present), `idempotency.replays`, `idempotency.entries`, `bus.listeners`, `bus.listenerFailures`, `bus.byType.<type>`, `providers.<name>.<counter>` (UNVERIFIED flattening: counters are calls, approved, declined, pending, notProcessed, unknown, charges, refunds, queries), `webhooks.applied`, `webhooks.duplicate`, `webhooks.ignored`, `webhooks.rejected`, `receipts.issued`, `requests.total`, `requests.byStatus.<code>`, `requests.inFlight`, `requests.maxInFlight` | lab endpoints have no token and exist only with `--lab` (17 section 8 item 12); counters reset on restart and by `POST /lab/stats/reset` |
| `GET /lab/vendors` | `curl -sS "$B/lab/vendors"` | per vendor: `mode`, `delayMs`, `charges`, `chargedTotal`, `uniqueMerchantRefs`, `refunds`, `refundedTotal`; `charges` greater than `uniqueMerchantRefs` proves a double charge of one reference | the lab's stand-in for a provider settlement report |
| `GET /lab/config` | `curl -sS "$B/lab/config"` | `engine`, `routing`, `providersEnabled`, `providerTimeoutMs`, `idempotencyWaitMs`, `minReconcileAgeMs`, `faultyListener` | never includes a secret |
| `POST /api/v1/admin/reconcile` | token from `.run/admin-token` through curl's standard input (section 2) | `examined`, `resolved`, `stillUnknown`, `items` (before, after, reason), `ledgerMismatches` | manual only (17 section 8 item 4); false mismatches under a degraded vendor (item 16); duration grows with the number of payments ([19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) section "Reconciliation cost") |
| `bash scripts/health.sh` | exit 0 up, 1 down, 2 not running | what is up | health is liveness only |
| Application log | `.run/logs/app.log` | start-up refusals (`StartupChecks` messages never contain a secret), unexpected errors, `in-process webhook ... was not applied` at debug level | format UNVERIFIED; no per-request access log |
| `/actuator/health` | `curl -sS "$B/actuator/health"` | `{"status":"UP"}` without details | the only exposed actuator endpoint |
| Thread dump | `jcmd "$(cat .run/app.pid)" Thread.print` (verify on the Mac) | threads parked in `Payment.awaitSettled` (`waitMs`), in the guard's `Future.get`, in a listener, in `Claim.awaitResourceId` | a thread dump holds class and method names, not the environment |
| JFR recording and heap dump | `jcmd <pid> JFR.start`, `GC.heap_dump` | allocation, GC, objects | A JFR recording and a heap dump MAY CONTAIN THE ENVIRONMENT of the JVM and objects in memory, including the webhook secret (`PAYPLAY_WEBHOOK_SECRET`) and the admin token (`PAYPLAY_ADMIN_TOKEN`). Never attach one to a ticket; keep it in a private folder and delete it afterwards |
| Lab tools | `bash scripts/tool.sh duplicates|webhook|timeline|changecost` | reproductions | simple tools, not benchmarks |

Helpers for the commands below (paste once; working directory `week-05`; verify on the Mac):

```bash
B=http://127.0.0.1:20501
stats()   { curl -sS "$B/lab/stats?format=flat"; }
vendors() { curl -sS "$B/lab/vendors"; }
reconcile() { printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -sS -K - -X POST "$B/api/v1/admin/reconcile"; }
pay() {  # usage: pay KEY ORDER AMOUNT METHOD INSTRUMENT [waitMs]
  curl -sS -i -X POST "$B/api/v1/payments${6:+?waitMs=$6}" -H "Content-Type: application/json" -H "Idempotency-Key: $1" \
    --data "{\"orderId\":\"$2\",\"amount\":$3,\"currency\":\"INR\",\"method\":\"$4\",\"instrument\":\"$5\"}"
}
```

## 2. Universal triage

First five minutes, in this order (each step is one command):

```bash
# working directory: week-05
bash scripts/health.sh                                                    # 1. is it up
stats | grep -E '^(engine|routing|payments\.byStatus|bus\.listenerFailures|webhooks\.|requests\.(inFlight|maxInFlight))'   # 2. the counters (lab mode only)
vendors                                                                   # 3. what the providers recorded
tail -n 100 .run/logs/app.log                                             # 4. start-up refusals, unexpected errors
curl -sS -i "$B/api/v1/providers"                                         # 5. is the cheap path healthy (200, X-Request-Id, Cache-Control: no-store)
```

```mermaid
flowchart TD
    S["Symptom: shopper, merchant, finance or an alert"] --> H{"health.sh: up?"}
    H -- "no" --> R8["start-up and environment: 08-RUNBOOK"]
    H -- "yes" --> T{"What is wrong?"}
    T -- "a shopper was charged twice" --> INC1["INC-01 double charge (check engine: legacy?) and INC-07 restart"]
    T -- "payments never leave PENDING" --> P{"webhooks.rejected rising?"}
    P -- "yes" --> INC6["INC-06 mis-signed webhooks"]
    P -- "no, webhooks.applied flat" --> INC4B["lost callbacks: reconcile (INC-04 procedure)"]
    T -- "payments in UNKNOWN, orders blocked 409" --> INC4["INC-04 stuck UNKNOWN"]
    T -- "payments slow, providers healthy" --> L{"threads parked in a listener?"}
    L -- "yes" --> INC5["INC-05 slow observer"]
    L -- "no, parked in awaitSettled" --> W["waitMs capacity: 19 section 4.3"]
    T -- "many FAILED provider_down, failover events" --> INC3["INC-03 vendor DOWN and retry loop"]
    T -- "webhook.duplicate count exploding" --> INC2["INC-02 webhook storm"]
    T -- "refund 502, merchant says refunded" --> INC8["INC-08 refund timeout"]
```

Rules: (1) do not restart first: a restart forgets payments, idempotency keys and webhook event ids (17 section 8 item 1) and clears every counter, which is the worst possible move while payments are UNKNOWN; capture the counters, a thread dump and the logs first; (2) change one thing at a time; (3) record the timeline as you go (section 5); (4) never paste a secret, JFR file or heap dump into a ticket; (5) never "fix" a rejected webhook by disabling signature verification; (6) protect the cheap, important traffic first: webhooks and idempotent payment creation before reads, refunds and tools ([19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) section "Graceful degradation priorities"); (7) never retry a payment whose state is UNKNOWN with a new key.

## 3. Incident narratives and runbooks

Each incident has: the story (ILLUSTRATIVE), a timeline (ILLUSTRATIVE clock times), detection, root cause, mitigation, fix, prevention, and the scenario that reproduces it safely.

### INC-01 Double charge after a timeout and a customer retry (reproduced by S05-06)

Story (ILLUSTRATIVE). A fictional shop, Lakeview Goods, launched with the first version of its payment code: one class, a nested `if` per payment method, a bounded wait on the card provider, and "FAILED" for anything that did not come back in time. In the lab this is the baseline engine, `payplay.engine=legacy`. On a Friday evening the card provider's answers slow to about 1.5 seconds while its approvals still go through. The shop's checkout page shows "payment failed, please try again" after the baseline's 800 ms wait; shoppers press the button again.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| 19:02 | The provider's latency rises; its approvals are recorded at once and answered after about 1.5 s |
| 19:03 | The gateway's bounded wait expires: payments are stored as FAILED `provider_timeout`; shoppers see an error |
| 19:05 | Shoppers retry; each retry is a new request, the idempotency key is ignored, a fresh merchant reference is used; the order is not guarded |
| 19:40 | Support receives the first message: "I was charged twice" |
| 21:10 | Finance compares the provider's settlement file with the gateway's SUCCEEDED payments and finds captured amounts with no matching SUCCEEDED payment, two per affected order |
| 21:30 | The team confirms the pattern: orders with two FAILED `provider_timeout` payments and two provider charges |
| 22:00 | Mitigation: card payments are paused at the shop; the duplicates are listed for refund |
| next day | The refactored engine is routed in behind the same facade |

Detection (commands, reproduced on the baseline in lab mode).

```bash
# working directory: week-05
bash scripts/start.sh --engine legacy --lab --timeout-ms 300 && bash scripts/seed.sh
pay retry-key-0001 O1 99900 CARD tok_card_late_001 | head -n 1
pay retry-key-0002 O1 99900 CARD tok_card_late_001 | head -n 1
curl -sS "$B/api/v1/payments?orderId=O1"        # PREDICTED: two payments, both FAILED, failureCode provider_timeout
vendors                                         # PREDICTED: cardco charges 2, uniqueMerchantRefs 2
curl -sS "$B/lab/config"                        # engine is legacy
bash scripts/start.sh --lab                     # restore the default engine
```

Root cause. Four missing properties, each one a decision of the first version: (1) a timeout is mapped to FAILED instead of an explicit unknown state; (2) the idempotency key is ignored and every request uses a fresh merchant reference, so neither the gateway nor a vendor that deduplicates by reference can recognise a retry; (3) no order-level guard stops a second payment for an order whose first attempt is unresolved; (4) reconciliation is an empty stub, so nothing ever compares the two ledgers. The provider's late answer was legitimate; the system's claim that the payment "failed" was the defect.

Mitigation. Stop the retry path (pause card payments or route to the refactored engine), list every order with two payments within a short window and a provider charge for each, refund the duplicates using the provider's refund API (the baseline's refund path works but over-refund is possible, so verify amounts), and tell affected shoppers.

Fix. Route traffic to the refactored engine through the facade seam: a timeout becomes UNKNOWN, the order is locked (409 `payment_in_progress`), the same key replays instead of charging, and reconciliation resolves the payment against the provider's ledger.

Prevention. Never map a timeout to a final failure. Make the idempotency key mandatory for every payment endpoint. Keep a release gate that runs S05-06 and fails if a late card can produce more than one vendor charge per order. Alert on payments with `failureCode` `provider_timeout`. Review every new provider adapter with the onboarding questions (NOT_PROCESSED versus UNKNOWN).

Scenario that reproduces it safely: S05-06 (self-restarting: refactored engine first, then `--engine legacy --lab`); the PREDICTED legacy result is vendor `charges` 2 and `uniqueMerchantRefs` 2 for one order, against one charge on the refactored engine. The same facts are asserted by `LegacyPaymentProcessorTest.timeoutIsFailedAndTheCustomersRetryChargesAgain` and by `IdempotencyTest` on the refactored side.

### INC-02 Webhook storm from a provider that replays events (S05-09 shows one duplicate; the storm is PREDICTED)

Story (ILLUSTRATIVE). A fictional UPI operator has an incident on its side: its delivery service loses track of acknowledgements and replays every callback of the last hour every ten seconds, with the same event ids. All callbacks are authentic (correctly signed). The gateway answers 200 `duplicate` to each, as designed, so the operator's retries never stop.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| 11:20 | The operator's replay starts: 2,000 payments times 6 replays per minute, about 200 callbacks per second |
| 11:22 | Payment latency rises: every duplicate costs an HMAC check, a strict parse, a set lookup and a `webhook.duplicate` event delivered to four listeners |
| 11:25 | Heap usage climbs: each duplicate appends an event to the payment's audit trail (a copy-on-write list, so each append copies the whole trail) |
| 11:31 | GC time rises; request threads queue; shoppers see slow confirmation pages |
| 11:35 | On-call sees `webhooks.duplicate` and `bus.byType.webhook.duplicate` growing by thousands per minute while `webhooks.applied` is flat |
| 11:40 | Mitigation at the edge: rate limit the operator's source; the operator is told to stop |
| 12:10 | Replays stop; the gateway is restarted to clear the trails (which also forgets event ids and payments in a lab, so a durable store would be needed in production) |

Detection (commands).

```bash
# working directory: week-05; approximate a small storm with the lab tool (each invocation starts a JVM; no secret on a command line)
bash scripts/start.sh --lab && bash scripts/seed.sh
pay storm-pay-0001 O1 99900 UPI never001@payplay | head -n 1          # PENDING and the vendor never calls back
bash scripts/tool.sh webhook --base "$B" --provider upinet --merchant-ref PAY-000001 --event payment.succeeded --event-id evt-storm-0001 --secret-file .run/webhook-secret
for i in 1 2 3 4 5 6 7 8 9 10; do
  bash scripts/tool.sh webhook --base "$B" --provider upinet --merchant-ref PAY-000001 --event payment.succeeded --event-id evt-storm-0001 --secret-file .run/webhook-secret | grep -m1 '^result='
done                                                                    # PREDICTED: result=duplicate ten times
stats | grep -E '^(webhooks\.|bus\.byType\.webhook)'                    # PREDICTED: applied 1, duplicate 10
curl -sS "$B/api/v1/payments/PAY-000001/events"                         # the state history stays at 2 entries (CREATED->PENDING, PENDING->SUCCEEDED): duplicates do not change state
```

Root cause. Three properties together: (1) every verified duplicate is announced as a domain event and stored in an unbounded audit trail (a per-payment `CopyOnWriteArrayList`), so cost per duplicate grows with the number of duplicates already seen for that payment; (2) the event-id store has no size bound and no expiry (17 section 8 item 3); (3) no per-provider rate limit exists in the gateway. The design is correct about state (no duplicate ever changes a payment) and weak about cost.

Mitigation. Rate limit or block the provider's source at the edge; ask the provider to stop replaying; if the heap is under pressure, restart only after confirming that no payment is UNKNOWN or PENDING that depends on in-memory state (in a durable design a restart is safe).

Fix. Count duplicates instead of appending an event per duplicate beyond a small cap per payment; bound and expire the event-id store; apply a per-provider rate limit; answer duplicates before doing anything that allocates.

Prevention. A load test that replays one event id many times against one payment; an alert on the ratio of `webhooks.duplicate` to `webhooks.applied`; a provider contract that states its retry schedule and stops on 2xx.

Scenario: S05-09 asserts that a valid signed duplicate is `duplicate` and changes nothing; the cost side is NOT scripted. The ten-fold loop above is a manual demonstration of the safe behaviour at small scale, not a load test.

### INC-03 Vendor DOWN: failover on every request and a client retry loop (S05-04)

Story (ILLUSTRATIVE). Lakeview Goods enables the second card provider (ZenPay) and routing mode FAILOVER so that card payments survive a CardCo outage. On Saturday CardCo is unreachable. The gateway behaves as designed: every card payment tries CardCo, receives NOT_PROCESSED `provider_down` at once, publishes `payment.failover` and succeeds on ZenPay. Finance later notices the fees: ZenPay's flat 1000 minor units against CardCo's 2.00 percent (1998 on INR 999.00), while the `fee` field in the payment view still shows the first candidate's 1998. Two days later a network fault makes both providers unreachable; the shop front end, written to "retry failed payments automatically", sends five attempts per order with a new idempotency key each time.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| Sat 09:00 | CardCo DOWN; FAILOVER routes card payments to ZenPay; `payment.failover` rate equals the card payment rate |
| Sat 09:30 | No customer impact; no alert because nothing failed |
| Mon 14:00 | Both providers unreachable; every card payment is FAILED `provider_down` after two quick failing calls |
| Mon 14:01 | The shop retries every failed payment five times with new keys: load times five, five FAILED payments per order |
| Mon 14:03 | The provider owner sees `providers.cardco.notProcessed` and `providers.zenpay.notProcessed` rising and `payments.byStatus.FAILED` exploding |
| Mon 14:10 | The shop disables automatic retries; the network fault is fixed at 14:25 |

Detection (commands).

```bash
# working directory: week-05; restart with the second provider and FAILOVER routing
bash scripts/start.sh --lab --providers cardco,upinet,walletly,zenpay --routing FAILOVER && bash scripts/seed.sh
curl -sS -X POST "$B/lab/vendors/cardco/mode?mode=DOWN"
pay fo-key-00001 O1 99900 CARD tok_card_ok_001 | sed -n '1p;$p'      # PREDICTED: 201, SUCCEEDED, provider zenpay, fee 1998
vendors | head -c 700                                                 # PREDICTED: cardco charges 0, zenpay charges 1
stats | grep -E '^(bus\.byType\.payment\.failover|providers\.(cardco|zenpay))'   # PREDICTED: failover 1
bash scripts/seed.sh
curl -sS -X POST "$B/lab/vendors/zenpay/mode?mode=DOWN"
for i in 1 2 3 4 5; do pay "loop-key-0000$i" O1 99900 CARD tok_card_ok_001 | head -n 1; done   # PREDICTED: five 201 answers, each FAILED
curl -sS "$B/api/v1/payments?orderId=O1"                              # PREDICTED: five payments, status FAILED, failureCode provider_down
curl -sS -X POST "$B/lab/vendors/reset"                               # vendors back to UP
```

Root cause. The gateway did what it was built to do; the incident is made of two consequences that nobody owned: (1) failover changes the fee and the risk profile silently, and the `fee` shown is the first candidate's (a documented simplification in `PaymentService.validate`); (2) a FAILED payment does not block the order (a DECLINED or FAILED earlier payment never blocks a new attempt), so a client that retries with new keys creates an unbounded stream of payments. There is no loop in the gateway: the loop is in the client, and the gateway has no retry budget, breaker or rate limit to dampen it (ADR-013 deliberately builds none of them).

Mitigation. Disable automatic retries at the client; switch routing back to BY_METHOD if the second provider is the problem; for failover that is working, tell finance which provider carried the volume.

Fix. Client: one retry at most for `provider_down`, with backoff, reusing a stable purchase key only for UNKNOWN outcomes. Gateway: add a per-provider breaker (an open breaker answers NOT_PROCESSED, so failover stays valid), a bulkhead and an alert on the failover rate; make the fee of the provider that actually charged visible.

Prevention. Treat `payment.failover` as an alert signal even when customers are unaffected; reconcile fees against the provider settlement report, never against the view; give the shop a retry contract.

Scenario: S05-04 (default runtime first, then the run with zenpay and FAILOVER) asserts: cardco DOWN with BY_METHOD gives a FAILED payment and vendor charges 0; with FAILOVER a SUCCEEDED payment on zenpay, cardco charges 0, zenpay charges 1 and the `payment.failover` event; `tok_card_late_001` with FAILOVER stays UNKNOWN with zenpay charges 0 (no failover after UNKNOWN); a declined card never fails over. The client-side retry loop above is a manual demonstration, not a scripted assertion.

### INC-04 Payments stuck in UNKNOWN (reproduced by S05-05)

Story (ILLUSTRATIVE). The card provider has a ten-minute brown-out: it records approvals but answers after 2 seconds, longer than the gateway's 800 ms budget. Thirty-seven card payments end as UNKNOWN (HTTP 202). Shoppers who try again meet 409 `payment_in_progress`, because the order is locked while the outcome is unknown. Nobody presses the reconciliation button: the endpoint is manual and its owner is on leave.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| 15:00 | Provider latency rises above the 800 ms guard budget |
| 15:01 | First UNKNOWN payments; the shop shows "we are confirming your payment" (the wording agreed with support) |
| 15:10 | Provider recovers; no new UNKNOWN payments |
| 15:12 | Support receives messages from shoppers who see the pending message and from shoppers whose retry got 409 |
| 15:40 | On-call notices `payments.byStatus.UNKNOWN` at 37 and not decreasing |
| 15:45 | Reconciliation is run by hand: 31 resolved SUCCEEDED, 4 resolved FAILED `not_found_at_provider`, 2 stay UNKNOWN because the provider's status query timed out again |
| 16:00 | The two remaining are resolved on the second run; finance receives the report |

Detection (commands; the small-scale reproduction of S05-05).

```bash
# working directory: week-05
bash scripts/start.sh --lab --timeout-ms 300 && bash scripts/seed.sh
pay late-key-00001 O1 99900 CARD tok_card_late_001 | sed -n '1p;$p'     # PREDICTED: 202, status UNKNOWN, within about 300 ms plus overhead
vendors | head -c 600                                                   # PREDICTED: cardco charges 1 although the gateway does not know
pay late-key-00001 O1 99900 CARD tok_card_late_001 | sed -n '1p;$p'     # PREDICTED: 200 with Idempotent-Replay: true, still UNKNOWN, charges still 1
pay late-key-00002 O1 99900 CARD tok_card_ok_001  | sed -n '1p;$p'      # PREDICTED: 409 payment_in_progress (a new key does not bypass the order guard)
stats | grep -E '^payments\.byStatus\.(PENDING|UNKNOWN|SUCCEEDED|FAILED)'
reconcile                                                               # PREDICTED: examined 1, resolved 1 (UNKNOWN to SUCCEEDED, reason vendor_approved), ledgerMismatches []
bash scripts/seed.sh
pay time-key-00001 O2 250000 CARD tok_card_timeout_001 | sed -n '1p;$p' # PREDICTED: 202 UNKNOWN; the vendor recorded nothing
reconcile                                                               # PREDICTED: resolved to FAILED, reason not_found_at_provider; cardco charges 0
```

Root cause. Not the provider's brown-out: the gateway did the right thing in saying "unknown". The incident is that resolution depends on a person: reconciliation exists only as an admin endpoint (17 section 8 item 4), with no schedule, no backoff and no alert, and the status vocabulary shown to shoppers did not tell them to wait rather than retry. Contributing: while a vendor is DOWN or slow, its status query answers UNKNOWN too (`provider_down`), so a reconciliation run during the outage resolves nothing and counts the payments in `stillUnknown`.

Mitigation. Wait for the provider to recover (a run during the outage is wasted), then run reconciliation, repeat until `stillUnknown` is 0, check `ledgerMismatches` (treat each line as a lead, not a verdict: 17 section 8 item 16), and tell support which orders were unblocked.

Fix. A scheduled reconciliation worker with a minimum age (`payplay.reconcile.min-age-ms` above 0 so that callbacks get the first chance), backoff per payment and per provider, and an alert on any payment UNKNOWN or PENDING for longer than the service level; a separate, batched ledger comparison against the provider's settlement report.

Prevention. A service level on time-to-resolution of UNKNOWN; a drill using S05-05 (`--timeout-ms 300`) in staging; shopper wording that says "being confirmed, please do not pay again"; an alert on the UNKNOWN share.

Scenario: S05-05 asserts all of the above at a small scale, including 401 for reconcile without the token.

### INC-05 A slow observer slows every payment (S05-10 shows only the failure side)

Story (ILLUSTRATIVE). A team adds a listener that notifies a customer-relationship system on every payment event, with a synchronous HTTP call and no timeout. The event bus is synchronous and runs listeners on the payment's own thread. The CRM slows to 2 seconds per call. A card payment publishes three events (`payment.created`, two `payment.state_changed`), so each payment gains about 6 seconds; duplicates arrive while the original is still inside the listener, wait the full 3 seconds of `payplay.idempotency.wait-ms` and receive 503 `request_in_progress`; UPI confirmations, which run on the simulator's single scheduler thread in the lab, queue behind each other.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| 10:00 | The new listener is released; CRM latency is 40 ms: nobody notices |
| 13:30 | The CRM starts to take 2 seconds per call |
| 13:32 | Payment latency p99 rises from 0.4 s to 6.5 s; provider counters look normal (no UNKNOWN, no declines) |
| 13:35 | Shoppers double-click; duplicates answer 503 `request_in_progress` after 3 s; the shop retries with the same key |
| 13:40 | `requests.maxInFlight` approaches the thread limit |
| 13:45 | A thread dump shows request threads inside the new listener's HTTP call |
| 13:50 | Mitigation: the release is rolled back |

Detection (commands). The exception side is reproducible (S05-10); the slowness side is not.

```bash
# working directory: week-05
bash scripts/start.sh --lab && bash scripts/seed.sh
curl -sS -X POST "$B/lab/listeners/faulty?enabled=true"
pay obs-key-000001 O1 99900 CARD tok_card_ok_001 | sed -n '1p;$p'      # PREDICTED: 201 SUCCEEDED despite the failing listener
stats | grep -E '^(bus\.|receipts\.)'                                  # PREDICTED: bus.listenerFailures 3 (one per event), receipts.issued 1, the other listeners counted every event
curl -sS -X POST "$B/lab/listeners/faulty?enabled=false"
# production-style slowness check (cannot be reproduced here): threads parked inside a listener
jcmd "$(cat .run/app.pid)" Thread.print | grep -B2 -A12 'PaymentEventBus.publish'   # verify on the Mac
```

Root cause. The bus isolates exceptions, not time (17 section 8 item 11). The new listener turned a remote system's latency into the payment's latency, and it did so before the idempotency claim was completed: the service completes the claim after the charge, and the listeners run inside the charge path, so a slow listener also delays duplicates. The architecture test cannot see this: the listener imports nothing forbidden.

Mitigation. Roll back the listener; if it cannot be rolled back, scale the thread pool only as a stopgap (it does not fix the cause).

Fix. A listener contract: local, fast, no remote calls; slow reactions go behind a bounded queue or a broker with their own retry and dead-letter policy; every remote call has a timeout; add a per-listener duration counter (none exists today) and alert on it.

Prevention. A review rule (section 3.4 of [15-LEADERSHIP.md](15-LEADERSHIP.md)); a test that subscribes a sleeping listener and asserts the payment's latency budget (NOT written: a recommendation); the `bus.listenerFailures` alert catches exceptions only.

Scenario: S05-10 asserts the exception side (a payment still succeeds with the faulty listener on, `bus.listenerFailures` above 0, the other listeners still counted every event, one receipt). No scenario sleeps a listener; do not describe the slowness as reproduced.

### INC-06 Mis-signed webhooks rejected after a secret change (S05-09 and S05-12)

Story (ILLUSTRATIVE). The security team rotates the shared callback secret at 02:00 and updates the gateway; the UPI operator's configuration is updated by a different team at 09:00. In between, every callback carries a signature computed with the old secret. In a second variant a new reverse proxy re-serialises the JSON body, so the signature (computed over the exact bytes) fails for every callback.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| 02:00 | New secret active at the gateway |
| 02:05 | Callbacks start to arrive with signatures that no longer verify: 401 `webhook_signature_invalid`; the operator retries with backoff |
| 02:10 | UPI payments accumulate in PENDING; shoppers have paid on their phones but the shop shows pending |
| 07:30 | A morning shift notices `webhooks.rejected` high and `webhooks.applied` flat, and PENDING payments aged hours |
| 09:00 | The operator's secret is updated; retried callbacks now verify; many are `applied`, some `ignored` (`already_applied`) because reconciliation or the shopper's retry had decided the payment |
| 09:20 | Reconciliation run resolves the payments whose callbacks the operator had stopped retrying |

Detection (commands).

```bash
# working directory: week-05
bash scripts/start.sh --lab && bash scripts/seed.sh
pay sig-key-0000001 O1 99900 UPI never001@payplay | sed -n '1p;$p'     # PENDING; the vendor will never call back
bash scripts/tool.sh webhook --base "$B" --provider upinet --merchant-ref PAY-000001 --event payment.succeeded --event-id evt-sig-0001 --bad-signature
                                                                      # PREDICTED: http_status=401, result is the error path, nothing changes
curl -sS "$B/api/v1/payments/PAY-000001" | head -c 300                 # PREDICTED: still PENDING
stats | grep -E '^webhooks\.'                                          # PREDICTED: rejected 1, applied 0
bash scripts/tool.sh webhook --base "$B" --provider upinet --merchant-ref PAY-000001 --event payment.succeeded --event-id evt-sig-0002 --secret-file .run/webhook-secret
                                                                      # PREDICTED: http_status=200, result=applied
```

Root cause. One secret shared by all providers, verified by exact match with no overlap window, and no rotation procedure that orders the two sides' changes (17 section 8 item 3). The behaviour of the gateway under the mismatch was correct and safe: authenticate first, change nothing, answer 401. The gap is the process around the secret, plus the lack of an alert on the rejection rate.

Mitigation. Restore a matching secret on whichever side can change fastest; do not disable verification, ever. After the fix, run reconciliation for payments whose callbacks may have been dropped by the operator's retry window.

Fix. Verify against two secrets during a rotation window; one secret per provider; an alert on `webhooks.rejected`; a runbook that states the order of the rotation steps and who performs each; keep the body untouched through every proxy.

Prevention. A rotation drill in staging; a synthetic callback sent every few minutes (a probe whose rejection raises an alert); a pending-age alert as the second line.

Scenario: S05-09 asserts a bad signature is 401 and changes nothing, and an unknown provider is 404; S05-12 includes a bad webhook signature among the twelve bad inputs and asserts that the secret never appears in a response or in `.run/logs/app.log`. The rotation sequence itself is PREDICTED, not scripted.

### INC-07 A restart forgets keys, payments and event ids (NOT REPRODUCED LOCALLY)

Story (ILLUSTRATIVE). The gateway is redeployed during a sale while twelve payments are in flight. State lives in memory (17 section 8 item 1), so the new process has no payments, no idempotency keys and no event ids. Shoppers whose requests were in flight retry with the same keys; the gateway has never seen them and treats them as new purchases. Payment ids restart at `PAY-000001`, which also restarts the merchant references sent to providers. A provider that deduplicates by merchant reference now meets a new payment for a different order whose reference equals one used before the restart and answers the old result, so a payment can be recorded as approved without a matching charge, or a different order's charge is reported for it.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| 16:00 | Deploy: the process restarts; in-flight payments disappear from the gateway's memory |
| 16:01 | Retries with old keys create new payments `PAY-000001` onward |
| 16:03 | A provider answers an idempotent replay for a reused reference |
| next day | Settlement shows charges without matching payments and payments without charges |

Detection. In production: settlement versus ledger comparison; in the lab, nothing to detect, because the vendors live in the same process and are also forgotten (the lab's `POST /lab/reset` and a restart both forget everything). The only local evidence of the mechanism is the unit test that proves a reset forgets payments, event ids, sequences and idempotency keys (`ObserverAndResetTest.resetForgetsPaymentsEventIdsSequencesRefundNumbersAndIdempotencyKeys`).

Root cause. In-memory state with sequential ids and no durable idempotency store: the lab's most important simplification (ADR-001). The reuse of merchant references after a restart is an observation from reading `PaymentStore.nextPaymentId` (a sequence that restarts at 1), not an item of 17 section 8; a durable design must make merchant references globally unique and persistent.

Mitigation. Drain traffic before a restart; after an unplanned restart, reconcile with the provider's settlement before accepting new payments; refund or reverse mismatches.

Fix. A durable store (unique payment id, unique key per scope, unique event id), merchant references that never repeat (for example a UUID or a persistent sequence), graceful shutdown that stops accepting new payments and lets in-flight ones finish, scheduled reconciliation. See [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) section "What changes first".

Prevention. Never run this build as a production gateway; make the durable store the first migration step.

### INC-08 A refund times out although the provider refunded (NOT REPRODUCED LOCALLY at the vendor)

Story (ILLUSTRATIVE). A merchant requests a partial refund of INR 300.00. The provider processes the refund, but its answer takes longer than the 800 ms guard budget. The guard returns UNKNOWN; the gateway answers 502 `provider_unavailable`, records nothing and abandons the idempotency claim (the design for any outcome that is neither approved nor declined). The merchant's support agent, seeing an error, issues the refund manually in the provider's dashboard. Later the merchant's system retries with the same key: the refund id is reused for the same key and fingerprint (`PaymentStore.refundIdFor`), the provider sees the same refund reference and answers that it was already refunded, and the gateway records one refund; the manual refund remains a second, unrecorded refund.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| 11:00 | Refund request; provider refunds; answer arrives after 1.1 s; gateway answers 502 |
| 11:05 | Support issues a manual refund in the provider dashboard |
| 11:10 | The merchant system retries with the same key; the gateway records the refund once (idempotent by refund reference at the provider) |
| next day | Finance sees INR 600.00 refunded at the provider against INR 300.00 recorded |

Detection. Provider settlement versus the gateway's `refundedAmount`. In the lab the refund timeout cannot be produced (the vendors' `late` keyword exists for charges only); the gateway-side behaviour is asserted by `RefundApiTest` (a non-approved, non-declined outcome is 502 `provider_unavailable`, nothing is recorded, the claim is abandoned so the same key may be retried) and the vendor-side idempotency by the provider contract test `aRefundIsIdempotentByRefundRef`.

Root cause. An unknown outcome on a refund is treated as an error visible to a human, with no UNKNOWN refund state and no reconciliation for refunds (17 section 8 item 9); the human acted on an assumption. The per-payment refund lock held across the provider call (17 section 8 item 18) also queues other refunds of the same payment behind the slow call.

Mitigation. Before any manual refund, query the provider for the refund reference; reconcile the refund ledger daily.

Fix. A refund state with the same unknown-then-reconcile discipline as payments; show "refund pending confirmation" instead of an error; retry the same refund reference automatically within a budget (safe, because all four vendors in the lab are idempotent by refund reference).

Prevention. A support runbook rule: never issue a manual refund while the API refund of the same payment is unresolved.

## 4. Cross-incident summary

| Incident | Invariant at risk | Safety mechanism that held or would hold | Gap | 17 section 8 items |
|---|---|---|---|---|
| INC-01 | one charge per purchase | idempotency key, order guard, UNKNOWN state | the legacy engine has none | 6 |
| INC-02 | bounded cost per callback | HMAC, event-id dedupe, state table | unbounded audit and event-id growth, no rate limit | 3 |
| INC-03 | failover only when nothing was processed | the NOT_PROCESSED rule | fee visibility, client retries, no breaker or bulkhead | 8 |
| INC-04 | no payment unresolved for long | UNKNOWN plus reconciliation | manual, no schedule or alert | 4, 16 |
| INC-05 | payment latency independent of observers | exception isolation | slowness is not isolated | 11 |
| INC-06 | only authentic callbacks change state | HMAC, constant-time compare | single secret, no rotation window, no timestamp | 3 |
| INC-07 | idempotency across restarts | none (in memory) | no durability, restarting ids | 1, 7 |
| INC-08 | refund recorded once, matches provider | refund id per key, vendor dedupe | no refund UNKNOWN state, lock across provider call | 9, 18 |

## 5. Timeline and postmortem template (blameless)

Record while it happens: detection time, first action, each change and its effect, mitigation time, resolution time. Afterwards (within five working days): summary in plain words; impact (shoppers, payments, amounts, duration); timeline; what the gateway knew and when (state history of the affected payments); root causes (technical and process); what went well; what did not; action items with owners and dates; whether a rule or an ADR changes; the numbers that were estimated and how they will be measured next time.

## 6. Communication reference

Use the vocabulary of [15-LEADERSHIP.md](15-LEADERSHIP.md) section "Incident communication": "paid", "declined", "not completed", "being confirmed"; never "failed" for UNKNOWN; tell shoppers not to pay again while a payment is being confirmed; tell finance which payments are unresolved and when the next reconciliation runs.
