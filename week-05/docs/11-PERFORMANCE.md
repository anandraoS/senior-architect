# 11 - Performance

Status: GENERATED / NOT EXECUTED. Nothing in this document was measured. Every number is labelled PREDICTED (a direction or an order of magnitude derived from reading the code), ILLUSTRATIVE (arithmetic with invented inputs, to teach a formula), ESTIMATE, ASSUMPTION or UNVERIFIED. Every result table is BLANK on purpose: fill it only from a run on your own Mac, together with the machine notes of section 14. Commands that depend on macOS, on the JDK, on Maven resolution or on the behaviour of Spring Boot 4, Spring 7, Tomcat 11 or Jackson 3 are marked "verify on the Mac". No sentence here claims that one design, thread model or pattern is faster in general: the only claims are about what the laboratory can and cannot show, which direction the reasoning predicts for THIS code, and what result would contradict the prediction.

Related: [01-REQUIREMENTS.md](01-REQUIREMENTS.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [08-RUNBOOK.md](08-RUNBOOK.md), [09-SCENARIOS.md](09-SCENARIOS.md) (S05-03, S05-05, S05-06, S05-07), [10-TESTING.md](10-TESTING.md), [12-SECURITY.md](12-SECURITY.md), [17-VERIFICATION.md](17-VERIFICATION.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md), [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md), [adr/ADR-006-decorators-for-timeout-and-metrics.md](adr/ADR-006-decorators-for-timeout-and-metrics.md), [adr/ADR-008-observer-event-bus-with-failure-isolation.md](adr/ADR-008-observer-event-bus-with-failure-isolation.md), [adr/ADR-011-idempotency-key-and-order-level-duplicate-guard.md](adr/ADR-011-idempotency-key-and-order-level-duplicate-guard.md), [adr/ADR-012-unknown-state-and-reconciliation.md](adr/ADR-012-unknown-state-and-reconciliation.md), [adr/ADR-013-failover-only-on-not-processed.md](adr/ADR-013-failover-only-on-not-processed.md), [adr/ADR-014-signed-webhooks-and-bounded-wait-over-async-confirmation.md](adr/ADR-014-signed-webhooks-and-bounded-wait-over-async-confirmation.md), [adr/ADR-015-coupled-legacy-baseline-kept-lab-only.md](adr/ADR-015-coupled-legacy-baseline-kept-lab-only.md). Known defects are cited only as "17 section 8 item N".

## 1. Purpose and what is deliberately not claimed

Week 05 is about structure (patterns, SOLID, a payment lifecycle that survives duplicates and unknown outcomes), not about speed. Performance still matters here in one precise way: every pattern added to the request path has a cost, and the one dependency in the path that can be slow (the payment provider) decides how long a request thread is held. This document puts a cost model next to each of those, shows where the lab can print a number, and says where it cannot.

What these experiments can show:

- how long a request is held for each combination of provider behaviour (sync, async, late, timeout, down), the guard timeout (`payplay.provider.timeout-ms`, default 800) and the client's `waitMs` (0 to 5000);
- how many requests are inside the gateway at once (`requests.inFlight`, `requests.maxInFlight` of `GET /lab/stats`);
- the direction of the cost of the observer bus (the faulty listener on or off) and of the legacy baseline versus the refactored engine for the same traffic;
- whether the measured direction matches the prediction written BEFORE the run.

What they cannot show, and what this document refuses to claim:

- production capacity: one JVM, one machine, the load tool and the application and every simulated provider share one CPU and one heap; there is no database, no network, no TLS, no real provider, no disk; the fixture has three orders (see section 5.4: that alone caps concurrency);
- that the refactored engine is "faster" or "slower" than the legacy baseline in general: the legacy engine is defective on purpose (17 section 8 item 6) and the comparison is about behaviour under duplicates and timeouts, not about microseconds;
- any percentile of a few dozen samples (the lab tools print totals and elapsed times, not histograms; section 2);
- anything about Spring Boot 4, Tomcat 11, Jackson 3 or JDK 21 behaviour that was not run (checks C-01 to C-20 of [17-VERIFICATION.md](17-VERIFICATION.md); the ones that matter here are C-05, C-06, C-08, C-13 and C-18).

Tests ([10-TESTING.md](10-TESTING.md)) never assert throughput or percentiles. Timing assertions are deliberately loose (a late card answers UNKNOWN "within 2500 ms", a slow UPI confirmation takes "at least 1000 ms") and scenario S05-07 prints the elapsed times of its three confirmation modes as REPORT ONLY. This document is the only place where numbers are meant to be read, and only after they exist.

## 2. What is and is not measured

| Quantity | Measured by the lab? | Where | Note |
|---|---|---|---|
| Requests counted, by HTTP status, in flight now, maximum in flight | yes | `GET /lab/stats` keys `requests.total`, `requests.byStatus.<code>`, `requests.inFlight`, `requests.maxInFlight` (class `RequestStatsFilter`, counters in `ServiceStats`) | counts only `/api/v1/**` and `/webhooks/**`; reading `/lab/**` does not disturb it; `POST /lab/stats/reset` resets the counters |
| Provider calls and outcomes per provider | yes (counts only) | `providers.<name>.calls`, `approved`, `declined`, `pending`, `notProcessed`, `unknown`, `charges`, `refunds`, `queries` (`ProviderMetrics`) | `ProviderMetrics.record` accepts the call duration in nanoseconds and does NOT aggregate it ("no latency histogram is built in this project"): there is no per-provider latency in the lab |
| Events published by type, listener failures | yes | `bus.byType.payment.created`, `bus.byType.payment.state_changed`, `bus.byType.payment.failover`, `bus.listenerFailures` | the counter of a type is incremented after all listeners ran |
| Replays, idempotency entries | yes | `idempotency.replays`, `idempotency.entries` | entries never shrink until a reset (17 section 8 item 7) |
| Webhook outcomes | yes | `webhooks.applied`, `webhooks.duplicate`, `webhooks.ignored`, `webhooks.rejected` | |
| Vendor-side charges, unique merchant references | yes | `GET /lab/vendors` (`charges`, `uniqueMerchantRefs`) | the only count that proves a double charge |
| Wall-clock time of one request | by you | `curl -w '%{time_total}'` (verify on the Mac, check C-10), or the lab `timeline` command | the lab has no latency recorder inside the server |
| Elapsed time of a burst | yes | `duplicates` prints `elapsed_ms`; `timeline` prints `first_status`, `final_status`, `polls`, `elapsed_ms` | `elapsed_ms` starts after the JVM of the tool started (S05-07 therefore measures wall clock itself) |
| Throughput, p50, p95, p99 | NO | no load generator with a percentile report exists in this week | any throughput you compute from `duplicates` (requests divided by `elapsed_ms`) is a closed burst of at most 200 requests, not a rate |
| CPU, heap, GC pauses | by you | `top`, Activity Monitor, `jcmd <pid> GC.heap_info` (verify on the Mac; the pid is in `.run/app.pid`) | JFR recordings and heap dumps contain the environment of the JVM, which holds the webhook secret and the admin token: do not record or dump a lab JVM and share the file |
| Cost of one decorator, one listener, one SHA-256 or HMAC | NO | no microbenchmark (no JMH) | section 6 and 7 give estimates by reading the code, all labelled ESTIMATE |
| Behaviour under sustained load, memory over hours | NO | | the state is unbounded in memory by design (17 section 8 items 1, 3, 7) |

What the lab can therefore answer: "how long is a request held, how many are in flight, how many charges happened". What it cannot answer: "how many payments per second can it take".

## 3. Workload assumptions

| ID | Assumption | Value | Where it comes from |
|---|---|---|---|
| A-01 | Data set | 3 orders: O1 = 99900, O2 = 250000, O3 = 4950 minor units of INR; no payments at start | fixture (`OrderCatalog`), [01-REQUIREMENTS.md](01-REQUIREMENTS.md) |
| A-02 | Hot write path | `POST /api/v1/payments` for O1 with CARD `tok_card_ok_001` (cardco, synchronous, a few milliseconds of simulated work: none for `ok`) | `CardCoClient` keyword `ok` |
| A-03 | Slow provider calls | `late` (records, answers after 1500 ms), `timeout` (sleeps 5000 ms, records nothing), `slow` (300 ms), UPI `slow001@payplay` (confirms after 1500 ms), UPI `ok001@payplay` and `fail001@payplay` (200 ms) | `VendorSupport` constants |
| A-04 | Guard timeout | 800 ms default, `--timeout-ms N` of `start.sh`, 1..10000 | `payplay.provider.timeout-ms` |
| A-05 | Duplicate wait | 3000 ms default, 100..30000 | `payplay.idempotency.wait-ms` |
| A-06 | Client wait | `waitMs` 0..5000, default 0; only for a payment that is PENDING after the charge call | `PaymentController.parseWait`, `PaymentService.awaitConfirmation` |
| A-07 | Request threads | the Spring Boot default Tomcat pool; this project sets no `server.tomcat.*` and no virtual-thread property (the grep of `src/main` finds none), so the default of 200 platform threads is ASSUMED (UNVERIFIED for Boot 4 / Tomcat 11: verify on the Mac) | `application.properties` |
| A-08 | Heap | `-Xmx512m` unless `--heap` or `PAYPLAY_HEAP` says otherwise | `scripts/start.sh` |
| A-09 | Host | one Apple-silicon Mac (assumed M1 class, 16 GB), power connected, nothing else heavy running | ASSUMPTION; record the real one in section 14 |
| A-10 | Network | none: every caller and every simulated provider is on 127.0.0.1 or in the same JVM; a provider call is a method call plus a sleep | design (ADR-001, [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md)) |

The simulated providers have no CPU cost to speak of: their "latency" is `Thread.sleep`. That is useful (a sleeping call costs the gateway a held thread and nothing else) and misleading (a real provider call also costs serialisation, TLS, connection management and retries). Mark every result "SIMULATED PROVIDERS ONLY".

## 4. Metrics and where each is read

| Metric | Source | Key or command | Notes |
|---|---|---|---|
| requests in flight (peak) | server | `requests.maxInFlight` in `curl -s "http://127.0.0.1:20501/lab/stats?format=flat"` | needs `--lab`; `inFlight` is the instant value |
| request outcome classes | server | `requests.byStatus.201`, `.202`, `.200`, `.409`, `.422`, `.503` | a run with `.500` or `.503` is a failure to investigate, not a performance result |
| held time of one request | client | `curl -s -o /dev/null -w '%{http_code} %{time_total}\n' ...` | the held time of the request thread is approximately this number (verify on the Mac) |
| burst elapsed | tool | `bash scripts/tool.sh duplicates ...` keys `requests`, `created_201`, `accepted_202`, `replay_200`, `conflict_409`, `unprocessable_422`, `other`, `distinct_payment_ids`, `elapsed_ms` | `other` greater than 0 names unexpected statuses (for example 503 `request_in_progress`) |
| time to a final status | tool | `bash scripts/tool.sh timeline --base URL --payment-id ID` keys `first_status`, `final_status`, `polls`, `elapsed_ms` | polls `GET /api/v1/payments/{id}` every 50 ms by default |
| vendor ledger | server | `GET /lab/vendors` | `charges` greater than `uniqueMerchantRefs` proves a double charge |
| provider call counts | server | `providers.cardco.charges`, `providers.cardco.unknown`, ... | no durations |
| event volume | server | `bus.byType.*`, `bus.listenerFailures` | events per payment: section 6 |
| process memory | macOS | `jcmd <pid> GC.heap_info`, `top -pid <pid>` (verify on the Mac) | no heap dump, no JFR (they contain the secrets) |

Quote paths with spaces. Working directory for every command in this document: `week-05`. The stats are read without a secret (loopback, lab mode on, no token: 17 section 8 item 12).

```bash
# working directory: week-05
bash scripts/start.sh --lab                                    # prints "started engine=refactored routing=BY_METHOD providers=cardco,upinet,walletly lab=true url=http://127.0.0.1:20501"
curl -s "http://127.0.0.1:20501/lab/stats?format=flat" | grep -E "^(requests|bus|providers|idempotency)"
curl -s "http://127.0.0.1:20501/lab/vendors"
bash scripts/seed.sh                                           # POST /lab/reset between experiments (exit 2 when lab mode is off)
```

## 5. Little's law: the request thread held by `waitMs` and by the provider timeout

Little's law: L = lambda x W, where L is the average number of requests inside the system, lambda the arrival rate and W the average time each spends inside. It holds for any stable system and needs no assumption about distributions. For a gateway that waits on a provider, W is mostly the provider's latency, so L is mostly requests parked on a thread. In this project a parked request is a Tomcat platform thread (assumption A-07), either blocked in `Future.get` inside `TimeoutGuardProvider`, or blocked in `Payment.awaitSettled` (a plain `wait(ms)` on the payment's monitor, woken by `notifyAll` in `Payment.apply`), or blocked on a duplicate's `CompletableFuture`, or blocked on a refund lock.

### 5.1 Where a request thread is held, read from the code

| Place | Class and method | Longest hold | What decides it |
|---|---|---|---|
| provider call (charge) | `TimeoutGuardProvider.guarded`, `future.get(timeoutMs)` | the guard timeout (default 800 ms) | `payplay.provider.timeout-ms`, 1..10000 |
| asynchronous confirmation wait | `PaymentService.awaitConfirmation` -> `Payment.awaitSettled(waitMs)` | `waitMs`, at most 5000 ms | the client's `waitMs` query parameter, only while the payment is PENDING |
| duplicate waiting for the first request | `IdempotencyRegistry.Claim.awaitResourceId(idempotencyWaitMs)` | `payplay.idempotency.wait-ms` (3000 ms), then 503 `request_in_progress` | the first request's time until `idempotency.complete(...)`, which happens AFTER the charge call and BEFORE `awaitConfirmation`: a duplicate therefore waits for the charge call, never for the creator's `waitMs` |
| refund queued behind another refund of the same payment | `PaymentService.refund`, `ReentrantLock.lock()` (no timeout) | the sum of the earlier refunds' provider calls (each at most the guard timeout) | the per-payment refund lock is held across the provider call (17 section 8 item 18) |
| provider status queries during reconciliation | `Reconciler.run` on the admin request thread: one guarded `queryStatus` per PENDING or UNKNOWN payment that is old enough, AND (in `ledgerMismatches`) one more per payment that has a provider and is SUCCEEDED, PARTIALLY_REFUNDED, REFUNDED, DECLINED or FAILED, all sequential | up to (number of payments with a provider) x guard timeout when the provider is slow or down (each degraded query ends UNKNOWN after the full guard timeout) | the size of the payment history, not only the number of unresolved payments: with 5000 old declined payments and a vendor in SLOW mode longer than the guard, one reconcile call would need about 5000 x 0.8 s, ILLUSTRATIVE, more than an hour on one request thread; no bound, no pagination, no time budget |
| legacy UPI | `LegacyPaymentProcessor` blocking poll, every 50 ms for at most 2500 ms | 2500 ms | constants `UPI_POLL_INTERVAL_MS`, `UPI_POLL_BOUND_MS` (lab baseline only) |

### 5.2 Little's law with the lab's numbers (ILLUSTRATIVE)

Pool of 200 request threads (ASSUMPTION A-07). The ceiling for a class of requests that all hold a thread for W seconds is 200 / W requests per second, before the CPU matters.

| Case | lambda | W (held time) | L = lambda x W | Reading |
|---|---|---|---|---|
| ILLUSTRATIVE, card `ok`, synchronous | 100 req/s | about 0.005 s (ASSUMPTION: a few ms of gateway work, the vendor sleeps nothing) | 0.5 | one half of one thread is busy; the pool is irrelevant, the CPU binds first |
| ILLUSTRATIVE, UPI `ok001`, `waitMs` absent (0) | 100 req/s | about 0.005 s: the charge returns ACCEPTED_PENDING at once, the request answers 202 | 0.5 | the confirmation arrives later on the scheduler thread and costs no request thread |
| ILLUSTRATIVE, UPI `slow001`, `waitMs=3000` | 100 req/s | about 1.5 s (confirmation delay) | 150 | 150 of 200 threads parked; ceiling 200 / 1.5 = 133 req/s |
| ILLUSTRATIVE, UPI `never001`, `waitMs=5000` (the lost callback) | 40 req/s | 5.0 s (the whole wait, then 202 PENDING) | 200 | the pool is exactly full at 40 req/s; ceiling 200 / 5 = 40 req/s |
| ILLUSTRATIVE, a provider that never answers, guard 800 ms | 100 req/s | 0.8 s | 80 | the guard bounds W, so it bounds L: without the guard W would be the provider's own time |
| ILLUSTRATIVE, same provider, guard raised to 10000 ms (`--timeout-ms 10000`), vendor `timeout` keyword (5 s) | 40 req/s | 5.0 s (the vendor itself answers `issuer_timeout`) | 200 | ceiling 40 req/s: a generous timeout converts a slow provider into a full pool |
| ILLUSTRATIVE, 20 duplicates of one key while the first call is `late` (800 ms guard) | burst of 20 | 0.8 s each | 20 threads for 0.8 s | the duplicates do not call the provider (one charge), but each holds a thread until the creator's charge call ends |
| ILLUSTRATIVE, 10 refunds with different keys on one payment, provider SLOW 2000 ms (every call 502 after 0.8 s) | burst of 10 | queue: 0.8 s x position | the last waits about 8 s | 10 threads parked behind one lock; the refund lock is the constraint, not the pool |

Rules of thumb to carry out of the table, all ILLUSTRATIVE:

- threads needed = arrival rate x held time; size the pool and the `waitMs` cap from the provider's latency, not from the CPU count;
- every bound on W is a bound on L: the guard timeout bounds the charge call, `waitMs` (max 5000) bounds the confirmation wait, `payplay.idempotency.wait-ms` bounds a duplicate; the refund lock has NO bound (a queued refund waits for the lock indefinitely);
- `waitMs` is opt-in by the client and is paid by the server: a polite client sends 0 and polls (S05-07 `timeline`), an impatient one holds a thread for up to five seconds per payment. ADR-014 records the decision; production would prefer polling or push over holding a request open;
- virtual threads would make a parked request cheap, but they would not add capacity at the provider: the provider still receives the call (see the guard executor, section 8).

### 5.3 The held time in the legacy baseline

The legacy engine always blocks: a UPI payment polls the vendor every 50 ms for at most 2500 ms before it answers, with no `waitMs` and no choice for the client. For UPI `slow001` (confirmation 1500 ms) W is about 1.5 s for every request, so the same arithmetic gives L = 150 at 100 req/s, which is what the refactored engine reaches only when the client asks for `waitMs=3000`. The difference is who decides, not the physics: the refactored engine answers 202 PENDING in a few milliseconds by default and spends a thread only on request. A legacy UPI payment whose callback never comes holds the thread for the full 2500 ms and then leaves the payment PENDING for ever (no webhook, no reconcile).

### 5.4 The fixture is an accidental bulkhead (PREDICTED, from reading `PaymentService.guardOrder`)

The order guard refuses a second payment for an order while another payment of that order is CREATED, PENDING or UNKNOWN (409 `payment_in_progress`), and refuses it after a success (409 `order_already_paid`). With three orders (O1, O2, O3), at most three payments can be in flight in a charge call or in a `waitMs` wait at any moment, whatever the arrival rate. Consequences for the lab:

- `requests.maxInFlight` is expected to stay small in every experiment that creates payments: the creators are at most 3, the rest are rejected immediately with 409 or are same-key duplicates that wait for their creator (at most 3 s each);
- the lab CANNOT demonstrate the exhaustion of the 200-thread pool through `waitMs` or through a slow provider with the shipped fixture: the arithmetic of section 5.2 is the evidence, and to see saturation you would change the fixture (many orders) or lower the pool, which is a code or properties change that this project does not offer as an option (there is no `--tomcat-threads` flag in `start.sh`);
- the cap disappears in a real system with many independent orders, so the table of section 5.2 is the relevant one for design, and section 5.4 is a property of the lab, not of the design.

The same guard has a cost that grows with history, see section 9, experiment P-07.

## 6. Cost of the observer bus on the request path

`PaymentEventBus.publish` runs synchronously on the publishing thread, in subscription order, for four listeners subscribed by `ServiceBeans.paymentEventBus`: `AuditTrailListener`, `ReceiptListener`, `CounterListener`, `FaultyListener`. A listener exception is caught and counted (`bus.listenerFailures`); a SLOW listener is not isolated (17 section 8 item 11, ADR-008). So the bus costs the request, in two parts: the CPU of the four `onEvent` calls per event, and the time any slow listener adds directly to the request.

### 6.1 Events per request (read from `PaymentService`, `Transitions`, `WebhookProcessor`)

| Request | Events published | Thread that publishes them |
|---|---|---|
| card `ok`, `decline`, wallet `ok`, `low` | `payment.created`, `payment.state_changed` (CREATED->PENDING via SENT), `payment.state_changed` (PENDING->SUCCEEDED or DECLINED): 3 | the request thread |
| `late`, `timeout` keywords (guard fires) | the same 3, the last being PENDING->UNKNOWN via PROVIDER_TIMEOUT | the request thread |
| a failover to a second candidate | the 3 plus `payment.failover`: 4 | the request thread |
| UPI accepted | `payment.created`, `payment.state_changed` (SENT): 2 on the request thread; then `payment.state_changed` and `webhook.applied` when the callback lands: 2 more | the request thread, then the scheduler thread `payplay-upinet-scheduler` |
| a refund | `payment.state_changed` and `refund.completed`: 2 | the request thread, WHILE the per-payment refund lock is held |
| a replay (same key) | none | n/a |
| a duplicate webhook | `webhook.duplicate`: 1 | the webhook's thread |
| a reconciliation resolution | at least the state change (see `Reconciler`) | the admin request thread |

Each event goes to four listeners: a happy card payment is 3 x 4 = 12 `onEvent` calls plus 3 counter updates in the bus itself.

### 6.2 CPU cost per event (ESTIMATE, UNVERIFIED: no microbenchmark exists)

| Step | What the code does | Order of magnitude when warm (ESTIMATE) |
|---|---|---|
| bus loop | iterate a `CopyOnWriteArrayList` snapshot (one iterator allocation), try/catch per listener | well under a microsecond |
| `AuditTrailListener` | `ConcurrentHashMap.computeIfAbsent` on the payment id, then `CopyOnWriteArrayList.add` (copies the whole array: a payment has fewer than ten events, so a copy of fewer than ten references) | about one microsecond |
| `ReceiptListener` | `containsKey`; for a payment without a receipt it parses the event detail `FROM->TO via TRIGGER` and, only for a transition to SUCCEEDED, asks the lookup (an in-memory map read) and creates one `Receipt` | about one to a few microseconds, once per payment |
| `CounterListener` | one map increment per event | under a microsecond |
| `FaultyListener` | one volatile read; while enabled it throws `IllegalStateException` on EVERY event | disabled: negligible; enabled: an exception with a stack trace per event, likely several microseconds to tens of microseconds, plus `failures.incrementAndGet()` |
| bus counters | `byType.computeIfAbsent(type).incrementAndGet()` after all listeners ran | under a microsecond |

PREDICTED: tens of microseconds per payment in total, far below the cost of parsing the HTTP request and the JSON body and far below any provider call; experiment P-05 only checks the direction and will probably be inside the noise. The cost that matters is not CPU but coupling: whoever publishes waits for the slowest listener.

### 6.3 What a slow listener would cost (not demonstrable with the shipped lab)

The lab has no sleeping listener; `FaultyListener` throws, it does not wait. The reasoning, by reading the code:

- On the card path the listener time is added to W of every request: with a listener that takes S seconds per event, a happy card payment gains 3 x S (three events), and the thread-held time of section 5 grows by that much. Isolation of exceptions does not help, because the call returns only when the listener returns.
- On the UPI path the confirmation is processed on the single scheduler thread (`ScheduledThreadPoolExecutor(1)`): `UpiNetGateway.confirm` calls the emitter, the emitter calls `PaymentService.webhook`, the webhook applies the transition and publishes on that same thread. A slow listener therefore delays EVERY later confirmation (head-of-line blocking): two UPI payments confirmed 200 ms apart would see the second confirmation delayed by the first one's listener time. This directly distorts the S05-07 timings if a listener were slow (check C-06).
- On the refund path the publication happens while the per-payment refund lock is held, so a slow listener extends the queue of refunds of that payment (section 5.1).
- Memory: `AuditTrailListener` keeps every event of every payment until a reset ("memory is unbounded until clear()"); `ReceiptListener` keeps every receipt. See P-08.

Remedies that a real gateway uses and this lab does not build: publish to a bounded queue drained by a separate worker (an in-process executor or a broker), transactional outbox for events that must not be lost, per-listener timeouts, back-pressure instead of unbounded growth. They are the content of the "Observer" discussion in [04-CONCEPTS.md](04-CONCEPTS.md) and ADR-008.

## 7. Cost of the decorators and of the other fixed per-request work

The provider stack of every enabled provider is `MeteredProvider(TimeoutGuardProvider(adapter))`, built by `ProviderFactory.build` (ADR-006). Per charge call:

| Layer | What it does | Cost (ESTIMATE, UNVERIFIED) |
|---|---|---|
| `MeteredProvider` | two `System.nanoTime()` calls, one `ProviderMetrics.record` (a `ConcurrentHashMap.computeIfAbsent` on the provider name, up to three `AtomicLong` increments, the `calls` counter last); the measured duration is passed in and thrown away | well under a microsecond to about a microsecond; contended `AtomicLong`s on a hot provider are the only scalability concern (they do not serialise requests, they only bounce a cache line) |
| `TimeoutGuardProvider` | wraps the call in a `Callable`, `executor.submit` (one new virtual thread plus a `FutureTask`), the request thread blocks in `future.get(timeout)`, the virtual thread runs the adapter and completes the future, the request thread is woken | a thread start and two park/unpark hand-offs: ESTIMATE a few to a few tens of microseconds per call; negligible against any real provider call (milliseconds), visible only against a simulated vendor that does no work |
| adapter (Template Method) | `validate`, `toVendorRequest` (one object), `callVendor`, `translate`, `afterTranslate`; the exception translation `failure(e, readOnly)` only on the failure path | an allocation and a few virtual calls: nanoseconds |
| vendor simulator | `VendorControl` checks, a ledger lookup, the keyword regex (`Pattern.matcher` on a short string), then for some keywords a sleep | the sleeps of A-03 dominate everything |

Other fixed work per payment request, read from `PaymentService.pay`: strict JSON parse of at most 4096 bytes (Jackson 3 `readTree`, UNVERIFIED C-02), a handful of regex matches (key, ids), one SHA-256 for the fingerprint (`RequestValidation.fingerprint`), one routing call (`routing.route` allocates a list, `List.copyOf`), one `Payment` and its `PaymentEvent`s, the idempotency claim (`putIfAbsent`), the order lock. For a webhook: one `Mac.getInstance("HmacSHA256")` plus `init` per `sign` and per `verify` (the code creates a new `Mac` per call because a `Mac` is not thread safe: "cheap", ESTIMATE microseconds), a constant-time `MessageDigest.isEqual`, a strict parse of at most 4096 bytes. For the admin endpoint: two SHA-256 digests per call.

PREDICTED: for the simulated providers the dominant per-request costs are, in this order, (1) the intentional sleeps of the provider keywords and the `waitMs` wait, (2) HTTP and JSON handling, (3) the thread hand-off in the guard, (4) the observer bus, (5) the rest. For a real provider call (a network round trip) the guard hand-off and the metrics become noise. The decorators buy a bound on W and a count; they do not buy capacity.

Compared with the coupled baseline: the legacy engine also hands every card and wallet call to a cached thread pool (`Executors.newCachedThreadPool`, platform threads, `Future.get(timeout)`), so the hand-off cost is similar; what differs is behaviour (no idempotency, no order guard, a blocking UPI poll, no state machine), which dominates any microsecond difference. `changecost` is a static text scan of the sources (branch and provider-mention counts), not a performance measurement.

## 8. The guard executor of virtual threads and the lack of a bulkhead (17 section 8 item 8)

What exists: `ProviderFactory` owns ONE `Executors.newVirtualThreadPerTaskExecutor()` shared by the guards of all providers. Every guarded `charge`, `refund` and `queryStatus` submits a task; the caller waits at most `timeoutMs`. On timeout the guard calls `future.cancel(true)`, which interrupts the virtual thread; the simulated vendors honour the interrupt (`VendorSupport.sleep` restores the flag and returns false; `CardCoClient.timeout()` then throws its own "call aborted" exception, `late` has already recorded its charge and simply returns). `ProviderFactory.close()` calls `shutdownNow`, so calls still running at shutdown are interrupted; a call submitted after close gets NOT_PROCESSED `provider_closed` (17 section 8 item 17 notes the effect on reconciliation).

What does not exist: any limit on the number of concurrent provider calls, per provider or overall. No semaphore, no permit pool, no queue, no circuit breaker, no retry (ADR-013 explains why a blind retry of a charge is dangerous; Week 12 owns retries and breakers). The number of guarded calls running at once is therefore whatever the callers produce: at most one per request thread currently inside a provider call, plus calls that were abandoned by a timeout and have not yet ended.

PREDICTED consequences, by reading the code:

| Question | Prediction | Reasoning | Would be wrong when |
|---|---|---|---|
| Can abandoned calls pile up in the lab? | no, they end within microseconds to milliseconds of the cancel | every simulated vendor sleeps through `Thread.sleep`, which an interrupt ends at once; `cancel(true)` is called on the timeout path | a vendor call blocks in something that ignores interrupts (a real blocking socket read without its own timeout, a long `synchronized` block, a native call): the virtual thread then runs on until the vendor answers, and abandoned calls accumulate without a limit |
| Is a virtual thread per call expensive? | no | a virtual thread is a few hundred bytes to a few kilobytes of heap while parked; the cost of the call is the held request thread, not the virtual thread (the request thread is a platform thread blocked in `future.get`) | thousands of virtual threads are pinned in `synchronized` or native code on a small carrier pool (JDK 21 pins); not the case for the simulators |
| Does a slow provider hurt requests for other providers? | in a system with many orders, yes: through the shared request-thread pool | the guard bounds each call to the timeout but not how many calls may be in flight to one provider, so up to 200 threads can end up parked on provider X while provider Y's requests queue behind them (this is what a bulkhead prevents) | the fixture has only three orders: the order guard caps in-flight payments at three (section 5.4), so the lab cannot show this effect |
| Does the lack of a limit amplify load on a struggling provider? | yes, in a real system | each timed-out call is followed by the customer's retry (another call, safe because the order guard and the idempotency key stop a second CHARGE, but not a second status query or second refund attempt) and the abandoned call may still be running at the provider | the provider sheds load itself, or is idempotent and cheap |

What a bulkhead would look like (design idea, NOT built, not part of any scenario): a per-provider `Semaphore` with permits = lambda_provider x W_provider (Little's law; for example 40 req/s x 0.8 s = 32 permits, ILLUSTRATIVE) acquired with `tryAcquire` before the call; when no permit is free the guard answers NOT_PROCESSED with a code such as `bulkhead_full`. NOT_PROCESSED is the right outcome because nothing was sent, so FAILOVER routing may safely try the next candidate (ADR-013), and the payment fails fast instead of parking a thread. A circuit breaker would add a fast NOT_PROCESSED while the provider is known to be down. Both belong in the decorator chain (`MeteredProvider(CircuitBreaker(Bulkhead(TimeoutGuard(adapter))))`) without touching `PaymentService`: this is the Open/Closed argument for the Decorator pattern, and the reason item 8 is documented rather than fixed.

## 9. Benchmark plan: experiments with BLANK tables

Method for every experiment: write the PREDICTION in your notes BEFORE the run, run, fill the table, then read the "would be wrong when" column. A result that contradicts the prediction is the useful outcome: check the diagnostic hypotheses (scenario headers in [09-SCENARIOS.md](09-SCENARIOS.md)) before changing anything. Start from a fresh runtime (`bash scripts/stop.sh`, then the start command shown), reset between runs (`bash scripts/seed.sh`), discard the first request after a start (class loading and JIT make it slow: ESTIMATE tens to hundreds of milliseconds), repeat each measurement at least three times and compare medians, not maxima. All experiments are LOOPBACK ONLY and SIMULATED PROVIDERS ONLY.

Shared shell helpers (bash 3.2 compatible; paste once per terminal; the idempotency keys are 8 to 64 characters of `[A-Za-z0-9._-]`; no secret is involved; `-w` and `time_total` behaviour: verify on the Mac, check C-10):

```bash
# working directory: week-05 (runtime started with: bash scripts/start.sh --lab)
BASE="http://127.0.0.1:20501"
pay() {  # usage: pay KEY BODY [QUERY]   prints: HTTP_CODE SECONDS
  curl -s -o /dev/null -w '%{http_code} %{time_total}\n' -X POST "$BASE/api/v1/payments$3" \
    -H 'Content-Type: application/json' -H "Idempotency-Key: $1" -d "$2"
}
CARD_OK='{"orderId":"O1","amount":99900,"currency":"INR","method":"CARD","instrument":"tok_card_ok_001"}'
CARD_DECLINE='{"orderId":"O1","amount":99900,"currency":"INR","method":"CARD","instrument":"tok_card_decline_001"}'
CARD_LATE='{"orderId":"O1","amount":99900,"currency":"INR","method":"CARD","instrument":"tok_card_late_001"}'
CARD_TIMEOUT='{"orderId":"O1","amount":99900,"currency":"INR","method":"CARD","instrument":"tok_card_timeout_001"}'
UPI_O1_SLOW='{"orderId":"O1","amount":99900,"currency":"INR","method":"UPI","instrument":"slow001@payplay"}'
UPI_O2_SLOW='{"orderId":"O2","amount":250000,"currency":"INR","method":"UPI","instrument":"slow001@payplay"}'
UPI_O3_SLOW='{"orderId":"O3","amount":4950,"currency":"INR","method":"UPI","instrument":"slow001@payplay"}'
UPI_O1_NEVER='{"orderId":"O1","amount":99900,"currency":"INR","method":"UPI","instrument":"never001@payplay"}'
flat() { curl -s "$BASE/lab/stats?format=flat"; }
```

### P-01 How long is one request held, per provider behaviour and `waitMs`

Question: does the held time of a request follow the simulated provider's delay, the guard timeout and `waitMs` as section 5 reads the code? Related: S05-05, S05-07.

```bash
# working directory: week-05 ; reset before EVERY line (one payment per order may succeed)
bash scripts/seed.sh && pay perf-ok-0001 "$CARD_OK"
bash scripts/seed.sh && pay perf-decline-0001 "$CARD_DECLINE"
bash scripts/seed.sh && pay perf-late-0001 "$CARD_LATE"
bash scripts/seed.sh && pay perf-timeout-0001 "$CARD_TIMEOUT"
bash scripts/seed.sh && pay perf-upi0-0001 "$UPI_O1_SLOW"                 # no waitMs
bash scripts/seed.sh && pay perf-upi3-0001 "$UPI_O1_SLOW" "?waitMs=3000"
bash scripts/seed.sh && pay perf-upi03-0001 "$UPI_O1_SLOW" "?waitMs=300"
bash scripts/seed.sh && pay perf-never-0001 "$UPI_O1_NEVER" "?waitMs=2000"
```

PREDICTED (reasoning, not a measurement):

- card `ok` and `decline`: HTTP 201 in a few milliseconds after warm-up (no sleep anywhere on the path);
- card `late` (guard 800 ms): 202 UNKNOWN after about 800 ms (the guard fires before the vendor's 1500 ms answer; the vendor has already recorded the charge);
- card `timeout`: 202 UNKNOWN after about 800 ms (the vendor sleeps 5000 ms and records nothing; the cancel interrupts it);
- UPI `slow001` without `waitMs`: 202 PENDING in a few milliseconds (the charge returns ACCEPTED_PENDING at once); with `waitMs=3000`: 201 SUCCEEDED after about 1500 ms (the confirmation delay), held thread for that whole time; with `waitMs=300`: 202 PENDING after about 300 ms;
- UPI `never001` with `waitMs=2000`: 202 PENDING after about 2000 ms (no callback ever comes; the full wait is spent).

Would be wrong when: the `late` or `timeout` request takes about 1500 ms or about 5000 ms (the guard did not cancel: check C-05, the `provider.cardco.unknown` counter and the guard timeout in `GET /lab/config`); the `waitMs=3000` request answers 202 (the confirmation did not arrive within the wait: the scheduler thread is delayed, check C-06 and `webhooks.rejected`); any time exceeds its prediction by more than a few hundred milliseconds consistently (host noise: section 11).

| Case | Expected status (PREDICTED) | Expected time (PREDICTED) | Measured status | Measured seconds, run 1 | run 2 | run 3 | Notes |
|---|---|---|---|---|---|---|---|
| card ok | 201 | few ms | | | | | |
| card decline | 201 (DECLINED) | few ms | | | | | |
| card late | 202 (UNKNOWN) | about 0.8 s | | | | | |
| card timeout | 202 (UNKNOWN) | about 0.8 s | | | | | |
| UPI slow001, no waitMs | 202 (PENDING) | few ms | | | | | |
| UPI slow001, waitMs=3000 | 201 (SUCCEEDED) | about 1.5 s | | | | | |
| UPI slow001, waitMs=300 | 202 (PENDING) | about 0.3 s | | | | | |
| UPI never001, waitMs=2000 | 202 (PENDING) | about 2.0 s | | | | | |

### P-02 The guard timeout as the bound on W

Question: does the provider timeout bound the held time, and what does a larger bound buy and cost? Related: S05-05, ADR-006, ADR-012.

```bash
# working directory: week-05 ; repeat the block for T = 300, 800 (default), 3000, 10000
bash scripts/stop.sh && bash scripts/start.sh --lab --timeout-ms 300
bash scripts/seed.sh && pay perf-t-late-0001 "$CARD_LATE"
bash scripts/seed.sh && pay perf-t-timeout-0001 "$CARD_TIMEOUT"
curl -s "$BASE/lab/config"                      # confirm providerTimeoutMs
bash scripts/stop.sh && bash scripts/start.sh --lab      # restore the default runtime at the end
```

PREDICTED: held time is approximately the smaller of the vendor's own delay and T, plus a few milliseconds.

| T (ms) | `late` (vendor answers at 1500 ms, charge recorded at once) | `timeout` (vendor answers at 5000 ms, charge never recorded) |
|---|---|---|
| 300 | 202 UNKNOWN at about 0.3 s | 202 UNKNOWN at about 0.3 s |
| 800 | 202 UNKNOWN at about 0.8 s | 202 UNKNOWN at about 0.8 s |
| 3000 | 201 SUCCEEDED at about 1.5 s (the vendor answers before the guard fires) | 202 UNKNOWN at about 3.0 s |
| 10000 | 201 SUCCEEDED at about 1.5 s | 202 UNKNOWN at about 5.0 s (the vendor's own `issuer_timeout` answer, translated to UNKNOWN) |

The money-versus-latency trade-off the table shows: a shorter T frees the request thread sooner but turns more slow-but-successful calls into UNKNOWN (the `late` row at 300 and 800 versus 3000), which then need reconciliation; a longer T gives fewer UNKNOWN payments and a longer held time. There is no correct T without the provider's real latency distribution (UNVERIFIED, out of the lab's reach).

Would be wrong when: the `late` row at T=3000 is UNKNOWN (the vendor answered after the guard: timing noise or `--timeout-ms` not applied: read `providerTimeoutMs`); the `timeout` row at T=10000 is not near 5 s (the vendor keyword timing changed).

| T (ms) | late: status | late: seconds | late: vendor charges (`GET /lab/vendors`) | timeout: status | timeout: seconds | timeout: vendor charges | Notes |
|---|---|---|---|---|---|---|---|
| 300 | | | | | | | |
| 800 | | | | | | | |
| 3000 | | | | | | | |
| 10000 | | | | | | | |

PREDICTED vendor charges: 1 for every `late` row (recorded before the sleep), 0 for every `timeout` row.

### P-03 `waitMs` and the number of requests inside the gateway

Question: how many requests are parked at once when three payments wait for a 1.5 s confirmation, and what does the fourth see? Related: S05-07, section 5.4.

```bash
# working directory: week-05
bash scripts/seed.sh
curl -s -X POST "$BASE/lab/stats/reset" >/dev/null
( pay perf-w-o1-0001 "$UPI_O1_SLOW" "?waitMs=3000" &
  pay perf-w-o2-0001 "$UPI_O2_SLOW" "?waitMs=3000" &
  pay perf-w-o3-0001 "$UPI_O3_SLOW" "?waitMs=3000" &
  sleep 0.3 ; pay perf-w-o1-0002 "$UPI_O1_SLOW" "?waitMs=3000" ; wait )
flat | grep -E "^requests\.(maxInFlight|total|byStatus)"
```

PREDICTED: three lines of `201 ~1.5` (one per order) and one line `409 ~0.00x` (the fourth request, a different key for O1 while its payment is PENDING, is refused at the order guard at once); `requests.maxInFlight` is 3 or 4 (the three waiting plus, for a moment, the fourth); `requests.byStatus.201` is 3, `requests.byStatus.409` is 1. Little's law check: three requests of about 1.5 s inside a window of about 1.5 s give L close to 3 over that window.

Would be wrong when: the fourth request waits instead of being refused (the order guard is not applied before the claim: S05-03 diagnostics); `maxInFlight` is 1 (the three requests were serialised by a lock they should not share: the charge path holds no lock across a provider call, 17 section 8 item 18 is about refunds only).

| Quantity | PREDICTED | Measured |
|---|---|---|
| statuses of the three waiting requests | 201, 201, 201 | |
| seconds of the three waiting requests | about 1.5 each | |
| status and seconds of the fourth | 409, a few ms | |
| `requests.maxInFlight` | 3 or 4 | |
| `requests.byStatus.201` / `.409` | 3 / 1 | |

### P-04 Duplicate bursts: what a duplicate costs

Question: do 20 simultaneous duplicates cost 20 provider calls or 20 held threads? Related: S05-03, ADR-011.

```bash
# working directory: week-05
bash scripts/seed.sh && curl -s -X POST "$BASE/lab/stats/reset" >/dev/null
bash scripts/tool.sh duplicates --base "$BASE" --order O1 --count 20 --mode same-key
flat | grep -E "^requests\.maxInFlight"; curl -s "$BASE/lab/vendors"
bash scripts/seed.sh && curl -s -X POST "$BASE/lab/stats/reset" >/dev/null
bash scripts/tool.sh duplicates --base "$BASE" --order O1 --count 20 --mode different-keys
flat | grep -E "^requests\.maxInFlight"; curl -s "$BASE/lab/vendors"
bash scripts/seed.sh && curl -s -X POST "$BASE/lab/stats/reset" >/dev/null
bash scripts/tool.sh duplicates --base "$BASE" --order O1 --count 20 --mode same-key --method CARD --instrument tok_card_late_001
flat | grep -E "^requests\.maxInFlight"
bash scripts/seed.sh && curl -s -X POST "$BASE/lab/stats/reset" >/dev/null
bash scripts/tool.sh duplicates --base "$BASE" --order O1 --count 20 --mode different-keys --method CARD --instrument tok_card_late_001
flat | grep -E "^requests\.maxInFlight"
```

PREDICTED:

- card `ok`, same key: `created_201` 1, `replay_200` 19, `distinct_payment_ids` 1, vendor `charges` 1, `elapsed_ms` a few tens of milliseconds (JIT-dependent);
- card `ok`, different keys: `created_201` 1, `conflict_409` 19, vendor `charges` 1, `elapsed_ms` of the same order;
- card `late`, same key: `accepted_202` 1 and `replay_200` 19 (the creator ends UNKNOWN after the 800 ms guard, the 19 duplicates wait for its `complete`), `elapsed_ms` about 800 to 1000, `requests.maxInFlight` about 20 (19 duplicates parked for the creator's whole call), vendor `charges` 1;
- card `late`, different keys: `accepted_202` 1 and `conflict_409` 19 (a payment CREATED or PENDING or UNKNOWN blocks the order), `elapsed_ms` about 800 to 1000 (set by the creator), `requests.maxInFlight` clearly below 20 (the 19 are refused in microseconds; the peak depends on how closely they arrive), vendor `charges` 1.

The point of the pair: both bursts end with one vendor charge, but the same-key burst PARKS 19 threads for the whole provider call, the different-keys burst does not. Dedupe by idempotency key is not free: a duplicate costs a held thread (Little's law, section 5.2, row "20 duplicates").

Would be wrong when: vendor `charges` is above 1 (a double charge: the claim is not atomic or the order guard is outside the critical section: the exact failure the S05-03 diagnostics describe); `other` is above 0 with 503 (the duplicates waited longer than `payplay.idempotency.wait-ms`); the two `late` bursts show the same `maxInFlight` (the order guard is not refusing fast).

| Run | created_201 | accepted_202 | replay_200 | conflict_409 | other | distinct_payment_ids | elapsed_ms | requests.maxInFlight | vendor charges | Notes |
|---|---|---|---|---|---|---|---|---|---|---|
| ok, same-key | | | | | | | | | | |
| ok, different-keys | | | | | | | | | | |
| late, same-key | | | | | | | | | | |
| late, different-keys | | | | | | | | | | |

### P-05 Observer bus: the faulty listener on and off

Question: does a failing listener cost the request anything visible, and is the failure count exactly the event count? Related: S05-10, ADR-008.

```bash
# working directory: week-05 ; the declined card does not block the order, so 100 payments can follow each other without a reset
bash scripts/seed.sh && curl -s -X POST "$BASE/lab/stats/reset" >/dev/null
for i in $(seq 1 100); do pay "$(printf 'perf-obs-off-%04d' "$i")" "$CARD_DECLINE"; done | awk '{print $2}' | sort -n | sed -n '50p;95p'
flat | grep -E "^bus\."
bash scripts/seed.sh && curl -s -X POST "$BASE/lab/listeners/faulty?enabled=true" >/dev/null
for i in $(seq 1 100); do pay "$(printf 'perf-obs-on-%04d' "$i")" "$CARD_DECLINE"; done | awk '{print $2}' | sort -n | sed -n '50p;95p'
flat | grep -E "^bus\."
curl -s -X POST "$BASE/lab/listeners/faulty?enabled=false" >/dev/null
```

PREDICTED, deterministic part: every declined card payment publishes 3 events, so after 100 payments `bus.byType.payment.created` is 100, `bus.byType.payment.state_changed` is 200, and `bus.listenerFailures` is 0 in the first run and 300 in the second (the faulty listener throws on every event while enabled; the other three listeners still see all 300 events; the audit trail and the counter agree). PREDICTED, timing part: the median held time with the faulty listener enabled is the same as or slightly above the median with it disabled (an exception with a stack trace per event, a few microseconds each, ESTIMATE); the difference is expected to be INSIDE the noise of `curl` and the host, so the honest result may be "not distinguishable".

Would be wrong when: `bus.listenerFailures` is not 300 (an event was published twice or a listener swallowed it; compare with `bus.byType.*`); the median with failures is several times higher (the exception path is much costlier than estimated, for instance logging inside the handler: check the application log for repeated stack traces, which would also be a secret-hygiene question, [12-SECURITY.md](12-SECURITY.md)); the payments stop succeeding or declining (the failure leaked into the payment: a defect, ADR-008 forbids it).

| Run | p50 s | p95 s | `bus.byType.payment.created` | `bus.byType.payment.state_changed` | `bus.listenerFailures` | Notes |
|---|---|---|---|---|---|---|
| faulty off | | | | | | |
| faulty on | | | | | | |

No experiment is offered for a SLOW listener because the lab has none: add a sleeping listener in a test or a scratch class to see section 6.3; this document makes no claim about its size.

### P-06 Legacy baseline versus refactored engine under the same traffic

Question: what do duplicates and an asynchronous provider cost in each engine? Related: S05-06, S05-07, ADR-015, [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md).

```bash
# working directory: week-05
bash scripts/stop.sh && bash scripts/start.sh --lab
bash scripts/seed.sh && bash scripts/tool.sh duplicates --base "$BASE" --order O1 --count 20 --mode same-key
curl -s "$BASE/lab/vendors"
bash scripts/seed.sh && pay perf-e-upi-0001 "$UPI_O1_SLOW"
bash scripts/stop.sh && bash scripts/start.sh --engine legacy --lab
bash scripts/seed.sh && bash scripts/tool.sh duplicates --base "$BASE" --order O1 --count 20 --mode same-key
curl -s "$BASE/lab/vendors"
bash scripts/seed.sh && pay perf-l-upi-0001 "$UPI_O1_SLOW"
bash scripts/stop.sh && bash scripts/start.sh --lab        # restore the default runtime
```

PREDICTED: refactored: 1 created, 19 replays, vendor `charges` 1, the UPI `slow001` request answers 202 in a few milliseconds. Legacy: 20 created (`created_201` 20, `distinct_payment_ids` 20), vendor `charges` 20 with `uniqueMerchantRefs` 20 (every request is a new merchant reference `LEG-<n>`), and the UPI `slow001` request answers after about 1.5 s (the blocking poll every 50 ms until the vendor reports SUCCESS), 201 SUCCEEDED. The legacy numbers are a statement about correctness (twenty charges for one shopper's twenty clicks), not about speed.

Would be wrong when: the legacy burst creates fewer than 20 payments (a different validation order than the brief describes: read `LegacyPaymentProcessor`); the legacy UPI request answers in milliseconds (the poll was skipped); the refactored burst charges more than once (S05-03 diagnostics).

| Engine | created_201 | replay_200 | distinct_payment_ids | vendor charges | vendor uniqueMerchantRefs | `elapsed_ms` (burst) | UPI slow001 status | UPI slow001 seconds |
|---|---|---|---|---|---|---|---|---|
| refactored | | | | | | | | |
| legacy | | | | | | | | |

### P-07 The order guard and the list endpoint grow with history

Question: does the cost of a payment request depend on how many earlier payments the order has? Reading: `PaymentService.guardOrder` iterates `store.forOrder(orderId)`, and `PaymentStore.forOrder` COPIES and SORTS every payment of the order on each call, inside the per-order lock. DECLINED and FAILED payments never block a new attempt, so the history of an order is unbounded.

```bash
# working directory: week-05 ; N sequential declined payments on O1, then time the next request and the list endpoint
bash scripts/seed.sh
for i in $(seq 1 1000); do pay "$(printf 'perf-hist-%05d' "$i")" "$CARD_DECLINE" >/dev/null; done
pay perf-hist-next-0001 "$CARD_DECLINE"
curl -s -o /dev/null -w '%{http_code} %{size_download} bytes %{time_total} s\n' "$BASE/api/v1/payments?orderId=O1"
flat | grep -E "^payments\.total"
```

Repeat with 1000 replaced by 5000 (a few minutes of curl calls: ESTIMATE; run it only with the lab and the machine idle). PREDICTED: the time of the next payment request grows slowly with N (copy plus sort of N items under the lock, ESTIMATE: well under a millisecond at N = 1000 and about one millisecond or a few at N = 5000, so it is hard to see against the noise of `curl`); the list endpoint is unpaginated (`GET /api/v1/payments?orderId=O1` returns every payment of the order), so its body grows linearly: ESTIMATE about 300 bytes per `PaymentView`, so about 0.3 MB at N = 1000 and about 1.5 MB at N = 5000, and its time grows with it. The reconcile endpoint has the same shape of cost, read from `Reconciler.ledgerMismatches`: it asks the provider about EVERY payment that has a provider and a settled status, one guarded query after the other, so `POST /api/v1/admin/reconcile` after the loop above makes about N provider queries (PREDICTED: fast, because the simulated lookups are in-memory, but linear in N; with a vendor in `SLOW` mode above the guard timeout every query would cost the full 0.8 s). Time it once with the admin token read from the file through curl's stdin configuration, never on a command line (the scenarios use the `admin_reconcile` helper of `scripts/lib.sh`, which does exactly that; see [08-RUNBOOK.md](08-RUNBOOK.md) and [12-SECURITY.md](12-SECURITY.md)). Both are consequences of an in-memory, unbounded, unpaginated design (17 section 8 items 1 and 7 cover the unbounded state; there is no numbered item for the missing pagination of the list endpoint, so read it as a lab simplification that belongs with item 1).

Would be wrong when: the next payment's time is flat and the list time is flat too (the sort is cheaper than estimated and the body is smaller: report the real bytes per payment); the next payment gets much slower between 1000 and 5000 (lock contention is not the cause because the loop is sequential: look at GC with `jcmd <pid> GC.heap_info`).

| N earlier payments on O1 | next payment: status | next payment: seconds | list: HTTP code | list: bytes | list: seconds | `payments.total` | Notes |
|---|---|---|---|---|---|---|---|
| 1000 | | | | | | | |
| 5000 | | | | | | | |

### P-08 Memory held per payment (no heap dump)

Question: how much heap does one finished payment keep, given that nothing expires? State kept per payment, read from the code: the `Payment` and its `PaymentEvent`s, the `PaymentStore` maps, one idempotency `Entry` with its `CompletableFuture` (17 section 8 item 7), the audit-trail events (a `CopyOnWriteArrayList` per payment), one `Receipt` for each success, and for UPI the remembered webhook event id (17 section 8 item 3).

```bash
# working directory: week-05 ; jcmd is part of the JDK (verify on the Mac); heap_info prints sizes only, never the environment
bash scripts/seed.sh
PID="$(cat .run/app.pid)"
jcmd "$PID" GC.run >/dev/null; jcmd "$PID" GC.heap_info | head -n 5
for i in $(seq 1 2000); do pay "$(printf 'perf-mem-%05d' "$i")" "$CARD_DECLINE" >/dev/null; done
jcmd "$PID" GC.run >/dev/null; jcmd "$PID" GC.heap_info | head -n 5
bash scripts/seed.sh
jcmd "$PID" GC.run >/dev/null; jcmd "$PID" GC.heap_info | head -n 5
```

Take NO heap dump and NO flight recording of this JVM and do not attach one anywhere: both contain the process environment, which holds the webhook secret and the admin token (known defect 14, [12-SECURITY.md](12-SECURITY.md)). PREDICTED: used heap after the 2000 payments is higher than before by roughly N x B with B in the range of about 1 to 3 KB per payment (ESTIMATE, UNVERIFIED: a `Payment` with three events, three audit events, one idempotency entry, strings and map nodes); extrapolation ILLUSTRATIVE: one million payments would then need about 1 to 3 GB against the default `-Xmx512m`, so the lab would run out of memory long before; after `seed.sh` (`POST /lab/reset`) and a full collection the used heap falls back close to the first reading.

Would be wrong when: the used heap does not fall back after the reset (something outside the reset still holds the payments: the per-order history of section P-07, the `seenEventIds` set or the audit trail; `LabResetService` clears the listeners and the engine's store, event ids and idempotency registry); B is far outside 1 to 3 KB (report the measured value and refine the estimate).

| Reading | used heap | committed heap | Notes |
|---|---|---|---|
| before (after `GC.run`) | | | |
| after 2000 payments (after `GC.run`) | | | |
| after reset (after `GC.run`) | | | |
| computed bytes per payment | | | |

## 10. The million-user note (brief section 8)

Week 05 is not one of the weeks of the million-user lab (spec 7A.D). Item 2 of that list (a slow dependency inside the request path) applies here in miniature: the provider timeout bounds the wait, and `waitMs` shows what a synchronous facade over an asynchronous provider costs a request thread. Item 3 (bounded admission: refuse work early instead of queuing it) belongs to Week 02 and Week 04 and is NOT built here; retries and circuit breakers belong to Week 12 and are deliberately absent (ADR-013 explains why a blind retry of a charge is dangerous). Weeks are listed in [../../00-foundation/ROADMAP.md](../../00-foundation/ROADMAP.md).

ILLUSTRATIVE arithmetic for what "a million users" would mean for the one design decision this lab makes visible (the held request thread), with ASSUMPTIONS stated: 1,000,000 payments per day is 1,000,000 / 86,400 = 11.6 per second on average; a peak of ten times the average (ASSUMPTION) is about 116 per second.

| Design | W | L = 116 x W | Reading |
|---|---|---|---|
| synchronous card path, nothing slow | 0.005 s | 0.6 threads | the pool is irrelevant |
| every payment held for a 1.5 s confirmation (`waitMs` used by every client) | 1.5 s | 174 threads | nearly the whole assumed 200-thread pool at an ordinary daily peak, for one instance and one endpoint |
| 5 percent of payments time out at the 0.8 s guard, the rest take 0.005 s | 0.95 x 0.005 + 0.05 x 0.8 = 0.045 s | 5.2 threads | the guard keeps a bad provider cheap while it is only 5 percent of traffic |
| the same 5 percent, but the guard raised to 5 s | 0.95 x 0.005 + 0.05 x 5 = 0.255 s | 30 threads | six times the held threads: the timeout is a capacity parameter, not only a correctness parameter |
| every payment times out (the provider is down and nothing fails fast) at 0.8 s | 0.8 s | 93 threads | a full outage of one provider consumes about half the pool: this is the case a circuit breaker or a bulkhead (section 8) cuts to about zero |

What would have to change before the design could carry that load, none of it built: (1) state out of the process (a database with a unique constraint on the idempotency key and on the order guard instead of in-memory maps: 17 section 8 items 1 and 7; the memory estimate of P-08 is the reason, about 1 to 3 GB per million payments); (2) the order guard as a database constraint, so that many instances cannot both pass it; (3) bounded admission in front of the gateway and per-provider bulkheads and breakers (section 8); (4) polling or push instead of `waitMs`, and a scheduled reconciliation job instead of an admin button (17 section 8 item 4); (5) an outbox and a bounded queue instead of a synchronous event bus (17 section 8 item 11); (6) an unbounded, unpaginated list endpoint replaced by a paginated one. See [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) for the structure of a real sizing and [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) for the formulas; this laptop can never validate multi-instance behaviour ([../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md)).

## 11. Laptop limits, warm-up, GC and clocks

Applies to every number in this document.

- JIT warm-up: the JVM interprets and compiles lazily. The first payment after a start loads the web stack, Jackson 3 and the engine classes: discard it. The duplicate bursts of P-04 run in a few tens of milliseconds, which is the range where warm-up and a single GC pause dominate.
- Garbage collection: a young collection of a few milliseconds can land inside a timed request and show up as an outlier. Compare medians before maxima. The default heap is small (512 MB), and P-07 and P-08 allocate on purpose.
- `curl` and the shell: `time_total` is measured by `curl` and excludes its process start; a shell loop of sequential `curl` calls measures sequential latency, not throughput. Each loop here is a closed model of ONE caller: when the server slows down the caller slows down with it, so these numbers UNDERSTATE the latency an open arrival rate would see (coordinated omission). Report the concurrency next to every number and never write "the service handles N requests per second".
- Clock: `System.nanoTime` and `time_total` have fine resolution on macOS (verify on the Mac), but a request that takes 3 ms is dominated by the call itself; the `elapsed_ms` of `duplicates` starts after the tool's own JVM started and ends when the last response is read.
- Thread scheduling: the sleeps of the simulated providers and the timeout guard are `Thread.sleep` and timed `Future.get`: they are accurate to a few milliseconds when idle and drift when the laptop is busy; the scenario assertions use wide margins for that reason (check C-13).
- Thermal and power: a laptop on battery or hot may throttle within minutes; an efficiency core runs the same thread slower. Run on power, one repetition per minute, note the temperature state.
- Shared CPU: the application, the tool, `curl`, Maven, the IDE and the browser compete. Close everything else and do not run `bash scripts/test.sh` at the same time (the tests start their own application contexts and use timing-sensitive assertions, [10-TESTING.md](10-TESTING.md)).
- Loopback is not a network: there is no propagation delay, no loss, no TLS here (cleartext on 127.0.0.1, ADR-016). Anything that depends on those is invisible. Mark every result "LOOPBACK ONLY, SIMULATED PROVIDERS ONLY".

## 12. Checklist before believing a number

1. Did the run have `errors` or unexpected statuses (`requests.byStatus.500`, `.503`, `other` greater than 0)? Then it is not a performance result.
2. Was the first request after the start discarded, and was the run repeated at least three times?
3. Was the state reset (`bash scripts/seed.sh`, `POST /lab/stats/reset`) and was the default runtime restored after an experiment that restarted it?
4. Did the prediction exist before the run, and is the contradiction (if any) written down with its diagnostic?
5. Is the vendor ledger consistent with the claim (`charges` and `uniqueMerchantRefs` from `GET /lab/vendors`)?
6. Is the number labelled with its model (closed loop, one caller, loopback, simulated providers)?

## 13. Summary of predictions (all PREDICTED, none measured)

| ID | Prediction in one line | Wrong when |
|---|---|---|
| P-01 | held time = provider delay, guard timeout or `waitMs`, whichever ends first (card ok: milliseconds; late and timeout: about 0.8 s UNKNOWN; UPI slow001 with `waitMs=3000`: about 1.5 s) | the guard does not cancel (C-05) or the confirmation does not arrive (C-06) |
| P-02 | the guard timeout T bounds W; a larger T turns UNKNOWN into SUCCEEDED for `late` and costs held threads | timings do not follow min(vendor delay, T) |
| P-03 | with three orders at most three payments are parked; the fourth is refused with 409 at once; `maxInFlight` is 3 or 4 | the fourth waits, or the three are serialised |
| P-04 | duplicates cost threads, not charges: vendor `charges` 1 in all four bursts; the same-key `late` burst parks about 20 threads, the different-keys one far fewer | any burst charges twice |
| P-05 | 3 events per declined payment; `bus.listenerFailures` 0 versus 300; the timing difference is inside the noise | the failure count differs from the event count, or the failure leaks into the payment |
| P-06 | legacy: 20 charges for 20 same-key requests and about 1.5 s for UPI slow001; refactored: 1 charge and a few milliseconds | the legacy engine behaves like the refactored one |
| P-07 | the cost of the order guard and the size of the unpaginated list grow linearly with the order's history | both are flat |
| P-08 | about 1 to 3 KB of heap per finished payment, reclaimed by `POST /lab/reset` and a collection | the heap does not fall back after a reset |

## 14. Machine notes and results log (BLANK: fill from your own runs)

| Item | Value |
|---|---|
| Date of the run | |
| Mac model, chip, RAM | |
| macOS version | |
| Power and thermal state | |
| `java -version` | |
| `bash scripts/start.sh --lab` effective heap | |
| Other heavy processes closed | |
| Build or test running at the same time | |
| Notes on any run that was repeated or discarded | |
