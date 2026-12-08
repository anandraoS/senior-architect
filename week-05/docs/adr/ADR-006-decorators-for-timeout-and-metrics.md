# ADR-006: Decorators for the provider timeout guard and the call metrics

## Status

- Decision status: ACCEPTED for Week 05.
- Evidence status: GENERATED / NOT EXECUTED. The decorator tests and every timing in this record are PREDICTED, not measured; whether `Future.cancel(true)` on a virtual-thread executor interrupts the vendor's sleep is check C-05 (verify on the Mac). Limits: 17 section 8 items 8, 9, 13 and 25 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-001](ADR-001-java-21-boot-4-mvc-single-module-in-memory.md), [ADR-004](ADR-004-factory-and-registry-for-provider-creation.md), [ADR-005](ADR-005-adapter-per-vendor-with-template-method.md), [ADR-012](ADR-012-unknown-state-and-reconciliation.md), [ADR-013](ADR-013-failover-only-on-not-processed.md).

## Context

### Business context

A provider that does not answer must not hold the shopper's request, and a provider that did not answer must not be reported as "failed": the money may have moved. The gateway therefore needs two cross-cutting behaviours around every provider call that have nothing to do with any one vendor: a time bound (with an honest answer when it expires) and counters that tell operations how each provider behaves. Neither belongs inside `PaymentService` (it would grow a `try`/`catch` per call) nor inside each adapter (four copies would drift).

### Functional requirements

- Every call of every provider (`charge`, `refund`, `queryStatus`) is bounded by `payplay.provider.timeout-ms` (default 800, range 1..10000). On expiry the call returns `UNKNOWN` with code `provider_timeout`, and the vendor thread is cancelled with an interrupt so that a vendor sleep ends.
- A vendor "down" exception is translated by the adapter, never by the guard ([ADR-005](ADR-005-adapter-per-vendor-with-template-method.md)). A bug in the delegate (an unexpected runtime exception) is rethrown unchanged, so it is visible as a bug and not disguised as an outcome. The caller's own interrupt is restored and answered `UNKNOWN provider_interrupted`. A call that cannot even be submitted because the executor is shut down is `NOT_PROCESSED provider_closed`.
- Metrics per provider: `calls`, `approved`, `declined`, `pending`, `notProcessed`, `unknown`, `charges`, `refunds`, `queries`; visible in `GET /lab/stats` under `providers`.
- The assembly order is fixed: `MeteredProvider(TimeoutGuardProvider(adapter))`.

### Non-functional requirements

- The guard must not change what a provider means, only when it gives up; the metrics decorator must not change any result.
- Counter snapshots must not show more calls than outcomes under concurrency.
- No library: no Resilience4j, no Micrometer, no AOP.

### Constraints

- Circuit breakers, retries and bulkheads are deliberately NOT built (they belong to Week 12; ADR-013 explains why a blind retry of a charge is dangerous). The lab shows the timeout and the metrics only.
- The vendors are in-process simulators whose sleeps respond to interrupts; a real vendor client may not (item 2).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Two Decorators implementing `PaymentProvider`, `TimeoutGuardProvider` (a virtual-thread executor owned by the factory) and `MeteredProvider` (counters in `ProviderMetrics`), assembled by `ProviderFactory` (chosen) | Yes | Behaviour added without touching adapters or the core; each decorator unit-tests with a fake delegate; the order is explicit and in one place. |
| B. Timeout and metrics code inside each adapter (the Template Method skeleton) | Yes | One `try` less in the factory. The time bound would be coupled to vendor code; the guard needs an executor, which an adapter should not own. |
| C. `CompletableFuture.orTimeout` in the core | Yes | Short. It completes the future but does not interrupt the vendor call, so a timed-out vendor thread keeps running and a `late` charge is still recorded long after the answer; it also leaves the call in the core. |
| D. Resilience4j `TimeLimiter`, `CircuitBreaker`, `Bulkhead` | Yes | The production toolbox, battle-tested. A dependency and a different learning goal (Week 12); hides the UNKNOWN semantics the week wants to expose. |
| E. Spring AOP `@Around` advice on providers | Yes | Declarative; needs proxies, makes the order of advice implicit, and the providers are not Spring beans (the factory creates them). |
| F. One combined decorator | Yes | One class instead of two; mixes a behaviour that changes outcomes (timeout) with one that must not (metrics), and cannot be reordered or tested apart. |
| G. Socket and read timeouts inside the real vendor client | Yes | The correct production layer for network calls; the simulators have no sockets (item 2), and a guard is still needed for a call that is slow inside a vendor SDK. |

Selection criteria, in order: (1) the bound ends a vendor call, not only the wait for it (interrupt), (2) the timeout answer is UNKNOWN, never FAILED, (3) no vendor knowledge in the decorator, (4) metrics never alter results, (5) an explicit, testable order, (6) no dependency.

## Decision

Option A.

- `provider.decorator.TimeoutGuardProvider(delegate, executor, timeoutMs)` (`timeoutMs` below 1 is rejected). `guarded(Callable)` submits the call to the executor and `future.get(timeoutMs, MILLISECONDS)`:
  - `TimeoutException`: `future.cancel(true)` (interrupts the vendor's sleep) and `ProviderResult.unknown("provider_timeout", ...)`.
  - `InterruptedException` (the caller was interrupted): cancel, restore the interrupt flag, `UNKNOWN provider_interrupted`.
  - `RejectedExecutionException` on submit: `NOT_PROCESSED provider_closed`.
  - `ExecutionException`: a `RuntimeException` or `Error` cause is rethrown unchanged; anything else is wrapped in `IllegalStateException`.
- `provider.decorator.MeteredProvider(delegate, metrics)` times each call and records outcome and operation in `ProviderMetrics`; a call that ends in an exception is counted as `UNKNOWN` and the exception is rethrown (the `finally` block records). Results are returned unchanged.
- `provider.decorator.ProviderMetrics`: `ConcurrentHashMap<String, Counters>` of `AtomicLong`; `record` increments outcome and operation counters first and `calls` last, `snapshot` reads `calls` first, so a reader never sees more calls than outcomes; `snapshot()` is ordered by provider name and counter in the documented order. The duration argument `nanos` is accepted for the decorator contract but not aggregated: no latency histogram exists.
- Assembly in `ProviderFactory.build`: `new MeteredProvider(new TimeoutGuardProvider(adapter, executor, timeoutMs), metrics)`. Metered is outermost on purpose: the counters record what the core actually received (a guard timeout counts as `unknown`), not what the vendor eventually did. The factory owns the executor (`Executors.newVirtualThreadPerTaskExecutor()`) and `close()` shuts it down.
- The core's use: `PaymentService.charge` calls `candidate.charge(request)` on a `PaymentProvider` and handles five outcomes; it does not know decorators exist. The request thread (a platform Tomcat thread) waits at most the timeout per provider call; the vendor work runs on a virtual thread.

Worked example (PREDICTED values from the simulator contract, not measured): with the default 800 ms guard, `tok_card_slow_001` (CardCo approves after 300 ms) is APPROVED; `tok_card_late_001` (CardCo records the charge at once and answers after 1500 ms) is `UNKNOWN provider_timeout` after about 800 ms while the vendor ledger holds one charge; `tok_card_timeout_001` (the vendor sleeps 5000 ms and records nothing) is `UNKNOWN` after about 800 ms with no charge. With `--timeout-ms 300` (S05-05) the UNKNOWN answer is PREDICTED within 2500 ms.

SOLID and GRASP mapping:

| Principle | Where |
|---|---|
| Open/Closed, Protected Variations | Timeout and metrics added to every provider with no change to adapters or core |
| Liskov Substitution | Both decorators are `PaymentProvider`s: `name()` and `capabilities()` delegate; the contract test runs through the real chain |
| Single Responsibility | Guard: time. Metered: counting. Factory: assembly order. Adapter: translation |
| Pure Fabrication, Indirection (GRASP) | `ProviderMetrics` is a class that exists only to keep counting out of the domain |

## Rejected alternatives and reasons

- B: couples vendor code to execution policy and duplicates it four times.
- C: right when the underlying call is already nonblocking and cancellable; here the interrupt is the point.
- D: right in production, and Week 12 will use it; here it would hide the explicit UNKNOWN state behind a library's open/half-open vocabulary.
- E: providers are created by a factory, not by Spring, so there is nothing to proxy.
- F: cannot test or reorder the two concerns.
- G: belongs in a real vendor client and is complementary: the guard is the gateway's own last line.

## Consequences

### Positive

- The core never waits longer than the bound for one provider call and never mistakes a timeout for a failure: UNKNOWN is a state ([ADR-012](ADR-012-unknown-state-and-reconciliation.md)), the order is blocked until it is reconciled ([ADR-011](ADR-011-idempotency-key-and-order-level-duplicate-guard.md)), and no failover follows ([ADR-013](ADR-013-failover-only-on-not-processed.md)).
- A `late` vendor charge survives the cancel (the vendor recorded first): the scenario shows a real charge the gateway does not know about, which reconciliation finds.
- Counters tell operations how each provider behaves (`unknown` growing is a symptom) and are consistent under concurrency (`aReaderNeverSeesMoreCallsThanOutcomes`).
- Guard and metrics are tested without Spring and without a vendor, with small blocking and buggy fakes.

### Negative

- No bulkhead: the virtual-thread executor is unbounded, so a slow provider can accumulate abandoned vendor calls (cancelled by interrupt, but not limited in number; item 8). ILLUSTRATIVE arithmetic (Little's Law, [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md)): L = lambda x W; at 50 payments per second against a vendor client that ignores interrupts and hangs for 30 s, about 1500 abandoned calls would be alive at once, each holding a vendor connection in a real system. Not measured; the simulators end at once on interrupt.
- No circuit breaker and no retry: every payment pays the full timeout while a vendor is slow, and nothing sheds load. Deliberate (Week 12).
- Latency is measured and then dropped: `ProviderMetrics.record` ignores `nanos`, so there is no latency view.
- The timeout is global (`payplay.provider.timeout-ms`), not per provider or per operation; a refund and a charge share the bound.
- A refund that times out is reported 502 `provider_unavailable` and not recorded, so a refund that happened at the vendor stays invisible until the client retries (the vendor dedupes by `refundRef`; item 9).
- `ProviderMetrics.reset()` can lose in-flight increments (item 25).

## Risks and failure modes

- Another thread than the Tomcat thread does the vendor work: anything thread-bound (a `ThreadLocal`, a security context) is not visible inside the call. The simulators use none.
- A `synchronized` block around a blocking vendor call would pin a carrier thread on Java 21; the simulators sleep outside their locks (a ledger lock never spans a sleep), but a real vendor client must be reviewed for it (verify on the Mac).
- A vendor client that ignores interrupts turns each timeout into a leaked worker (see arithmetic above).
- Setting `payplay.provider.timeout-ms` below a vendor's normal latency turns healthy payments into UNKNOWN; the range check (1..10000) cannot know the vendor.
- Changing the decoration order (guard outside metrics) would make the counters record the late result of an abandoned call.

## Operational burden

One knob: `payplay.provider.timeout-ms` (start with `bash scripts/start.sh --timeout-ms N`, shown in `GET /lab/config` as `providerTimeoutMs`). One view: `GET /lab/stats` (`providers`; `?format=flat` for sorted `path=value` lines). `POST /lab/stats/reset` clears them. A growing `unknown` counter means ask the vendor: `POST /api/v1/admin/reconcile` ([08-RUNBOOK](../08-RUNBOOK.md)).

## Reversibility

HIGH. Decorators are removable by changing one line in `ProviderFactory.build`; replacing them with a library (option D) touches the factory and the two decorator classes, not the core or adapters.

## Evidence and verification

- Tests (PREDICTED to pass, not run; counts are declared `@Test` methods): `TimeoutGuardProviderTest` (7: `aFastCallPassesThroughUnchangedAndNameAndCapabilitiesAreDelegated`, `aHangingChargeIsUnknownProviderTimeoutNearTheBound`, `theTimeoutInterruptsTheVendorThread`, `refundAndStatusQueryAreGuardedToo`, `aBugInTheDelegateIsRethrownNotTurnedIntoAResult`, `aClosedExecutorGivesNotProcessed`, `aCallersInterruptIsRestoredAndAnswersUnknownInterrupted`), `MeteredProviderTest` (4: `everyCallAndItsOutcomeAreCounted`, `theResultAndTheNameAreDelegatedUnchanged`, `anExceptionIsCountedAsUnknownAndRethrown`, `everyProviderHasItsOwnCounters`), `ProviderMetricsTest` (5: `theSnapshotHasAllNineCountersInTheDocumentedOrderAndProvidersAscending`, `resetClearsEveryCounter`, `concurrentRecordsAreAllCounted`, `aReaderNeverSeesMoreCallsThanOutcomes`, `anUnknownOperationCountsOnlyTheCallAndItsOutcome`), `ProviderFactoryTest` (`everyBuiltProviderIsMetered`, `everyBuiltProviderIsGuardedByTheConfiguredTimeout`, `afterCloseACallIsNotProcessedBecauseTheGuardExecutorIsGone`), `ProviderContractTest` (`aVendorSlowerThanTheGuardIsUnknownWithinTheBoundAndNothingIsRecorded`, `theTimeoutKeywordIsUnknownAndRecordsNothing`, `theLateKeywordIsUnknownButTheVendorHoldsTheCharge`; guard timeout 600 ms in the contract tests, a review fix), `PaymentApiTest.aProviderTimeoutIsTheExplicitUnknownState`, `LabApiTest.vendorsListsLedgersAndModesCanBeSteered`.
- Scenarios: S05-05 (`--timeout-ms 300`: `tok_card_late_001` answers 202 UNKNOWN within 2500 ms with one vendor charge; `tok_card_timeout_001` UNKNOWN then reconciled FAILED `not_found_at_provider`, vendor charges 0), S05-04 (`late` with `FAILOVER` is UNKNOWN and never fails over), S05-06 (the legacy engine treats the same timeout as FAILED).
- Checks pending: C-05 (`Future.cancel(true)` on a virtual-thread executor interrupts the vendor's sleep), C-13 (timing tolerances) in [17-VERIFICATION](../17-VERIFICATION.md) section 4.
- No latency, throughput or thread count was measured; every timing above is PREDICTED, and would be wrong if `cancel(true)` does not interrupt on the Mac or if the machine is slower than the tolerances.

## Migration trigger

Reconsider if: a real network client replaces a simulator (set socket connect and read timeouts there and keep the guard as the outer bound); more than one slow vendor appears (add a per-provider bulkhead and a circuit breaker, Week 12, keeping UNKNOWN semantics: an open breaker must answer NOT_PROCESSED only when the call was truly not attempted); the timeout must differ per operation or provider (a per-provider property); operations need latency (aggregate `nanos` into a histogram).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-07 threading model, D-18 resilience controls), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../08-RUNBOOK.md](../08-RUNBOOK.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../11-PERFORMANCE.md](../11-PERFORMANCE.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md)
- Known limitations: [17 section 8 item 8](../17-VERIFICATION.md), [item 9](../17-VERIFICATION.md), [item 13](../17-VERIFICATION.md), [item 25](../17-VERIFICATION.md)
