# 18 - Technology comparisons (Week 05, PayPlay)

Status: GENERATED / NOT EXECUTED. Nothing in this document was compiled, started or measured. Every number is PREDICTED (derived from stated reasoning), ILLUSTRATIVE (a worked example), ESTIMATE, ASSUMPTION or UNVERIFIED. Every results table is blank; a blank row means NOT EXECUTED. Commands whose output depends on macOS, the JDK, Maven resolution, curl builds or on Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 behaviour are marked "verify on the Mac". Each comparison states its criteria, a PREDICTED verdict with the reasoning behind it, and the observation or circumstance that would flip it. A verdict is a prediction for this project and its stated goals, never a universal ranking. Where an arm does not exist in the project (sandbox accounts, a rules engine, Spring's `ApplicationEventPublisher`, a broker, Redis, a database unique key, polling endpoints at scale, Resilience4j) the arm is labelled NOT IMPLEMENTED and is compared by reasoning only. Nothing was installed to make a comparison possible.

Working directory for every command is `week-05` unless stated. The parent folder name of the repository contains a space, so quote any absolute path you build yourself. The only port is 127.0.0.1:20501. Exactly one PayPlay process runs at a time. There is no database and no Docker: state is in memory and a restart re-creates the fixture (orders O1=99900, O2=250000, O3=4950 minor units of INR) and forgets payments, keys and event ids. No command in this file puts a secret on a command line: the webhook secret lives in `.run/webhook-secret` and the admin token in `.run/admin-token` (both generated per start by `bash scripts/start.sh`, mode 600) and are only read by the lab tool from a file (`--secret-file`) or sent to curl through standard-input configuration (`-K -`).

Related documents: [09-SCENARIOS.md](09-SCENARIOS.md) (scenarios S05-01 to S05-12), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [17-VERIFICATION.md](17-VERIFICATION.md) (checks C-01 to C-20 in its checks section; known defects in section 8), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [12-SECURITY.md](12-SECURITY.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), the decisions in [adr/README.md](adr/README.md), and the foundation documents [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (decisions D-04 protecting an invariant against concurrent writers, D-06 messaging, D-09 cache, D-18 resilience controls, D-24 migration style) and [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) (Little's Law, retry amplification, why laptop numbers diverge from production).

This document answers the specification row for Week 05 (provider adapters, a payment state machine, duplicate protection, provider failure, coupled baseline versus refactor, synchronous versus asynchronous confirmation) with eight comparisons:

| ID | Comparison | Arms | Implemented in the project |
|---|---|---|---|
| CMP-01 | How to test provider integrations | in-process simulators, provider sandbox accounts, contract tests | simulators and contract tests; sandbox NOT IMPLEMENTED |
| CMP-02 | Variation by method, routing and fee | Strategy, if/else, a rules engine | Strategy (refactored) and if/else (legacy); rules engine NOT IMPLEMENTED |
| CMP-03 | Announcing payment events | PayPlay's own event bus, Spring `ApplicationEventPublisher`, a message broker | own bus; the other two NOT IMPLEMENTED |
| CMP-04 | Where duplicate protection lives | own idempotency registry, a database unique key, Redis | own registry; the other two NOT IMPLEMENTED |
| CMP-05 | Learning an asynchronous outcome | webhook, polling, the bounded wait `waitMs` | webhook and `waitMs`; polling is the `timeline` tool (client side) |
| CMP-06 | Handling a provider fault | Resilience4j-style retry and breaker, the deliberate failover rule | the deliberate rule; retry and breaker NOT IMPLEMENTED |
| CMP-07 | Coupled baseline versus pattern-based engine | legacy engine, refactored engine | both |
| CMP-08 | Protecting "one live payment per order" | JVM monitor per order, database constraint, optimistic version | JVM monitor; the other two NOT IMPLEMENTED |

## 1. Method shared by all comparisons

### 1.1 What a fair comparison needs

| Rule | Why | How it is applied here |
|---|---|---|
| Same requirement | An engine that returns different answers is not faster, safer or simpler. | CMP-02 and CMP-07 start from the nine-case parity table of scenario S05-06 (3 methods times ok, decline and invalid instrument): both engines must give identical status classes before any other number is read. |
| Same workload | A different request mix changes the answer. | The duplicate arms use the same `duplicates` command (`--count`, `--mode`, `--order O1`) and the same instrument. Provider behaviour is deterministic: the instrument keyword decides it (`tok_card_ok_001`, `tok_card_late_001`, `ok001@payplay`, `never001@payplay`, `wal_late_001`). |
| One variable | Two changes at once cannot be attributed. | One start flag per comparison: `--engine`, `--routing`, `--providers`, `--timeout-ms`, or one `waitMs` value. |
| Fresh state | Leftover payments, keys and counters distort counts and the order guard. | `bash scripts/seed.sh` (it calls `POST /lab/reset`; exit 2 when lab mode is off) before each arm. Payment ids restart at `PAY-000001`. |
| Repeat and alternate | One run proves nothing; the OS and the JIT cause order effects. | Three runs per arm in the order A B B A A B; record the order; keep the median and the min and max. Most arms here compare counts (charges, statuses), which are deterministic, and need one run. |
| State the model | A closed generator slows down when the server slows down. | The lab `duplicates` command releases all requests together by a latch (a burst, not an arrival rate). It cannot show queue growth at a fixed offered rate (see [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), heading "Closed versus open workload models"). |
| Loopback is not a network | Round trip is about zero, nothing is lost or reordered. | Every comparison that is about a network says what loopback hides. |
| Counts before timings | A correctness difference outranks a latency difference. | Verdicts are decided by deterministic counts first (vendor `charges`, `distinct_payment_ids`, `bus.listenerFailures`); timings are REPORT ONLY. |

### 1.2 Run header (copy once per session; blank)

| Field | Value |
|---|---|
| Comparison ID and scenario ID |  |
| Date |  |
| Machine (model, RAM), macOS version |  |
| JDK vendor and full version (`java -version`) |  |
| Spring Boot version resolved (C-01) |  |
| `start.sh` `effective ...` lines (engine, routing, providers, lab, provider timeout, reconcile min age, heap, ignored variables) |  |
| `.run/engine`, `.run/routing`, `.run/providers`, `.run/lab` |  |
| Workload (command line of `duplicates`, instrument, `waitMs`) |  |
| Other applications running, battery or mains power, thermal state |  |
| Repeats and order |  |
| Status | NOT EXECUTED |

### 1.3 Helpers (paste once into ONE terminal; working directory `week-05`; verify on the Mac)

```bash
B=http://127.0.0.1:20501
tool()  { bash scripts/tool.sh "$@"; }
stats() { curl -sS "$B/lab/stats?format=flat"; }
reset() { bash scripts/seed.sh; }
vendors() { curl -sS "$B/lab/vendors"; }
mkdir -p .run/results
```

`tool` runs the lab `Cli` (`duplicates`, `webhook`, `timeline`, `changecost`); it builds first when the artefacts are missing (needs Maven and internet access the first time; verify on the Mac). `stats`, `reset` and `vendors` need a runtime started with `--lab` (otherwise every `/lab/**` request answers 404 `not_found`). `?format=flat` prints one sorted `path=value` line per number, for example `bus.byType.payment.created`, `bus.byType.payment.state_changed`, `bus.byType.payment.failover`, `bus.listenerFailures`, `receipts.issued`, `webhooks.applied`, `webhooks.rejected`. The vendor ledgers (`charges`, `uniqueMerchantRefs`, `refunds`) come from `GET /lab/vendors`; `charges` greater than `uniqueMerchantRefs` proves a double charge. A payment is created with:

```bash
# working directory: week-05; no secret is used; the key is an arbitrary client-chosen string matching ^[A-Za-z0-9._-]{8,64}$
curl -sS -i -X POST "$B/api/v1/payments" \
  -H "Content-Type: application/json" -H "Idempotency-Key: cmp-demo-0001" \
  --data '{"orderId":"O1","amount":99900,"currency":"INR","method":"CARD","instrument":"tok_card_ok_001"}'
```

### 1.4 Facts about what the project can and cannot measure (read before predicting)

| Fact | Consequence for the comparisons |
|---|---|
| The runtime is one JVM with in-process vendors and an in-process callback path (`InProcessWebhookEmitter`); there is no network. | Nothing here can compare real provider latency, TLS, DNS, packet loss or a real message broker. Differences between arms are about semantics and code shape, not about wire cost. |
| `duplicates` releases N requests together by a latch and reports `created_201`, `accepted_202`, `replay_200`, `conflict_409`, `unprocessable_422`, `other`, `distinct_payment_ids`, `elapsed_ms`. | Correctness counts are deterministic; `elapsed_ms` is REPORT ONLY (C-08 covers concurrency reliability on the Mac). |
| The legacy engine is defective on purpose (17 section 8 item 6) and returns the same JSON shapes. | A "win" of the refactored engine on duplicates or timeouts is a property of the design under comparison, not of an optimisation. |
| `timeline` polls `GET /api/v1/payments/{id}` every 50 ms by default until the status is not CREATED or PENDING, and measures from its own start. | It shows how long a client polling takes to learn the outcome; S05-07 measures wall clock around it because the tool's own timer starts after JVM start. |
| The event bus, the idempotency registry and the event-id store are in memory and unbounded (17 section 8 items 3, 7). | Memory growth over time is visible only with a long run, which no scenario performs. |
| The provider timeout is 800 ms by default; `late` answers after 1500 ms; `timeout` sleeps 5000 ms; UPI `ok` and `fail` confirm after 200 ms, `slow` after 1500 ms. | A timing claim must be read against these constants; the scenarios assert deterministic facts and treat durations as REPORT ONLY. |
| `UpiNetAdapterContractTest` skips 2 inherited tests (17 section 8 item 21). | `bash scripts/test.sh --class UpiNetAdapterContractTest` is PREDICTED to report skipped=2, not zero. |

### 1.5 The real flags and commands used in this file

| Tool | Flags used here (all exist in the scripts and classes) |
|---|---|
| `scripts/start.sh` | `--engine refactored|legacy` (legacy needs `--lab`), `--routing BY_METHOD|FAILOVER|LOWEST_FEE`, `--providers a,b,c` (cardco, upinet, walletly, zenpay), `--lab`, `--timeout-ms N` (1..10000), `--min-age-ms N` (0..3600000), `--heap SIZE` |
| `scripts/tool.sh` | `duplicates --base URL --order O1 --count N --mode same-key|different-keys [--method CARD --instrument tok_card_ok_001 --concurrency C]`; `timeline --base URL --payment-id PAY-000001 [--timeout-ms 5000] [--interval-ms 50]`; `webhook --base URL --provider upinet --merchant-ref PAY-000001 --event payment.succeeded --event-id ID (--secret-file FILE | --bad-signature)`; `changecost --root .` |
| `scripts/run-scenario.sh` | `S05-01` to `S05-12` and `all`; the script restarts the runtime when a scenario needs another configuration and restores the default (`bash scripts/start.sh --lab`) at the end |
| `scripts/test.sh` | no argument (all tests) or `--class NAME`; prints `tests_run=N failures=N errors=N skipped=N` |
| `POST /lab/config?routing=` | switches the routing mode at runtime without a restart |
| `POST /lab/vendors/{name}/mode?mode=UP|DOWN|SLOW[&delayMs=N]` | injects a vendor fault (`delayMs` 0..5000, only for SLOW) |
| `POST /lab/listeners/faulty?enabled=true|false` | turns the failing listener on or off |

### 1.6 Which comparison answers which question

```mermaid
flowchart TD
    Q["What are you deciding?"] --> D1["How do we test a provider integration?"]
    Q --> D2["How do we vary behaviour by method, route and fee?"]
    Q --> D3["How do other parts learn that a payment changed?"]
    Q --> D4["Where does duplicate protection live?"]
    Q --> D5["How do we learn an asynchronous outcome?"]
    Q --> D6["Do we retry and break, or fail over by rule?"]
    Q --> D7["What does the coupled design cost?"]
    Q --> D8["How is one live payment per order enforced?"]
    D1 --> C1["CMP-01, S05-04 and S05-05, contract tests"]
    D2 --> C2["CMP-02, S05-01 and S05-02"]
    D3 --> C3["CMP-03, S05-10"]
    D4 --> C4["CMP-04, S05-03"]
    D5 --> C5["CMP-05, S05-07 and S05-09"]
    D6 --> C6["CMP-06, S05-04 and S05-05"]
    D7 --> C7["CMP-07, S05-06"]
    D8 --> C8["CMP-08, S05-03"]
```

### 1.7 Confidence labels used in the predictions

HIGH: follows from the code alone (control flow, constants in `application.properties`, the brief). MEDIUM: follows from the code plus typical JDK, Spring and Tomcat behaviour. LOW: depends on hardware, timing, library versions, the macOS network stack or the JIT, or on a system that does not exist in the project. A prediction that turns out wrong is a result, not an embarrassment: record it and explain it.

### 1.8 Constants that every prediction below relies on (read from the files)

| Constant | Value | Source |
|---|---|---|
| Provider guard budget | 800 ms (`payplay.provider.timeout-ms`, range 1..10000); `--timeout-ms 300` in S05-05 | `application.properties`, `start.sh` |
| Idempotency wait | 3000 ms (`payplay.idempotency.wait-ms`, range 100..30000) | `application.properties` |
| `waitMs` | 0..5000 ms per request, default 0 | `RequestValidation`, brief section 3.1 |
| Body limit | 4096 bytes (411 without Content-Length, 413 above, 415 wrong media type) | `api` filters |
| Vendor timings | `late` records at once and answers after 1500 ms; `timeout` sleeps 5000 ms and records nothing; `slow` card 300 ms; UPI confirm 200 ms (`ok`, `fail`) or 1500 ms (`slow`) | brief section 3.3 |
| Fees | cardco `PercentFee(200)` text "2.00 percent of the amount" (1998 on 99900); walletly `PercentFee(100)` (999); upinet `FlatFee(0)`; zenpay `FlatFee(1000)` text "flat 1000 minor units", only when enabled | brief section 3.3 |
| Outcomes | APPROVED, DECLINED, ACCEPTED_PENDING, NOT_PROCESSED, UNKNOWN; failover only on NOT_PROCESSED | `PaymentService.charge` |
| State table | 8 states times 10 triggers, 19 accepted cells of 80 | `PaymentStateTableTest` |
| Order guard | another SUCCEEDED, PARTIALLY_REFUNDED or REFUNDED payment: 409 `order_already_paid`; PENDING, UNKNOWN or CREATED: 409 `payment_in_progress`; DECLINED or FAILED does not block | `PaymentService.guardOrder` |
| Event bus | synchronous, subscription order (audit, receipt, counter, faulty), exceptions caught and counted, slowness not isolated | `PaymentEventBus` |
| Legacy engine | no idempotency (`LEG-<n>` per request), timeout is FAILED, UPI polled every 50 ms for at most 2500 ms, no webhook support, no events, cumulative over-refund possible | `LegacyPaymentProcessor` |
| Test counts (declared, reviewers recounted; PREDICTED to pass, none executed) | 437 declared `@Test` methods; provider tests 115 declared run as 157 executions; skipped=2 | brief section 9 item 21 |

---

## 2. CMP-01: in-process simulators versus provider sandbox accounts versus contract tests

Decision records: [adr/ADR-004-factory-and-registry-for-provider-creation.md](adr/ADR-004-factory-and-registry-for-provider-creation.md), [adr/ADR-005-adapter-per-vendor-with-template-method.md](adr/ADR-005-adapter-per-vendor-with-template-method.md), [adr/ADR-010-dependency-inversion-ports-and-architecture-test.md](adr/ADR-010-dependency-inversion-ports-and-architecture-test.md). Scenarios S05-04 (provider failure), S05-05 (provider timeout), S05-01 (add a provider). Foundation: [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md) section 1.2 ("Substitutes are not emulators").

### 2.1 Question

How do you gain confidence that an adapter behaves correctly when the real provider is slow, down, ambiguous or duplicated: by running the application against in-process fakes that you control, by calling the provider's own test environment, or by one shared contract that every adapter must satisfy?

### 2.2 Arms

| Arm | What it is here | Status |
|---|---|---|
| A. In-process simulators | `provider.vendor` classes (`CardCoClient`, `UpiNetGateway`, `WalletlyApi`, `ZenPayClient`) with deterministic behaviour chosen by instrument keyword, modes `UP`, `DOWN`, `SLOW`, and their own ledgers | IMPLEMENTED |
| B. Provider sandbox accounts | a test environment operated by the real provider, reached over the network with test credentials | NOT IMPLEMENTED (no network, no account, no credential in this project) |
| C. Contract tests | `ProviderContractTest` (14 inherited tests) run once per adapter through four subclasses, plus `ExtensibilityTest` for the factory | IMPLEMENTED |

### 2.3 Criteria

| Criterion | A simulators | B sandbox | C contract tests |
|---|---|---|---|
| Determinism | total: the keyword fixes the outcome and the timing | partial: shared environment, rate limits, resets outside your control | total when run against simulators, partial against a sandbox |
| Fidelity to real failure behaviour | only as good as the author's model of the vendor (UNVERIFIED for any real provider) | higher for happy paths; sandboxes often cannot reproduce "charged but no answer" or "callback lost" | none by itself: it checks conformance to the port, not truth about a vendor |
| Failure injection | easy: `DOWN`, `SLOW`, `late`, `timeout`, `never` | rarely offered | depends on the arm underneath |
| Speed and CI use | fast, offline, no secrets | slow, network, credentials in CI, flaky | as fast as the arm underneath |
| Cost and risk | zero money, no credential | may need a contract; test credentials are still secrets | low |
| Drift detection | none: the simulator never changes by itself | detects vendor API changes | detects adapter divergence from the port, not vendor change |
| What it protects | the gateway's handling of ambiguity (UNKNOWN, NOT_PROCESSED) | the adapter's real request and response mapping | Liskov: every adapter classifies failures the same way |

### 2.4 Setup (working directory `week-05`; verify on the Mac)

```bash
# working directory: week-05
bash scripts/run-scenario.sh S05-04      # failure modes with FAILOVER (restarts the runtime with zenpay enabled)
bash scripts/run-scenario.sh S05-05      # late and timeout cards: UNKNOWN, then reconciliation
bash scripts/test.sh --class CardCoAdapterContractTest
bash scripts/test.sh --class UpiNetAdapterContractTest   # PREDICTED skipped=2 (the keywords timeout and late do not exist for UPI)
bash scripts/test.sh --class ExtensibilityTest           # a test-only blueprint is built by the unchanged factory
```

### 2.5 Semantic differences (read from the code)

1. The contract test asserts, for every adapter, that a down vendor is NOT_PROCESSED (`aDownVendorIsNotProcessedBecauseNothingHappened`), that a status query on a down vendor is UNKNOWN and not "no record" (`aDownVendorCannotAnswerAStatusQueryAndThatIsUnknownNotNoRecord`), that a vendor slower than the guard is UNKNOWN with nothing recorded, that the `late` keyword is UNKNOWN while the vendor holds the charge, and that a refund is idempotent by refund reference. These are exactly the properties a sandbox rarely lets you provoke.
2. The simulators encode the dangerous cases on purpose: Walletly is not idempotent (`walletlyIsNotIdempotentSoACallTwiceChargesTwice`), `late` records before answering, `never` records but never calls back.
3. `queryStatus` answers from the vendor's own ledger: this is the same capability reconciliation needs from a real provider (ADR-012 states the requirement; a provider without it cannot be onboarded for card traffic).
4. Simulators and contract tests share a blind spot: both encode what the author believes. Neither can find a failure mode that nobody thought of.

### 2.6 PREDICTED verdict

For the goals of this project (prove the gateway's handling of ambiguity and hold every adapter to one failure policy) the combination of simulators and contract tests is PREDICTED to be the right base, and the sandbox is PREDICTED to be a pre-release smoke check of the real request mapping, not a place to test failure policy. Confidence HIGH for the first claim (follows from the test list above), MEDIUM for the second (depends on what a real sandbox offers, UNVERIFIED). The three arms are complementary rather than competing: simulators find policy bugs, contract tests prevent adapter drift, sandboxes find mapping bugs.

### 2.7 When the verdict flips

- If a real provider is observed to produce an outcome that no simulator keyword models (for example an accepted-then-reversed payment), add that behaviour to the simulator first, then to the contract; do not trust a sandbox to reproduce it.
- If the provider's sandbox supports fault injection (delays, dropped callbacks), a nightly sandbox run of the contract becomes worth its cost.
- If the number of adapters stays at two, the shared contract is still cheap, but the Template Method base class becomes questionable (ADR-005, 17 section 8 item 13).
- If simulators are never updated after a provider changes its behaviour, they become a source of false confidence: schedule a review whenever a provider announces a change.

### 2.8 Counterexamples and threats to validity

A green simulator run proves nothing about a vendor's wire format. The `Locale.ROOT` and guard-timeout fixes of the review round (17 section 8 item 27) were found by reading, not by running: no result in this file is a measurement. The 800 ms budget in the simulators was chosen so that `late` (1500 ms) exceeds it; a real provider's distribution is unknown.

### 2.9 Results (blank)

| Arm and run | Scenario or test | Result | Notes |
|---|---|---|---|
| A, S05-04 |  |  |  |
| A, S05-05 |  |  |  |
| C, CardCo contract |  |  |  |
| C, UpiNet contract (skipped expected) |  |  |  |
| B, sandbox | NOT IMPLEMENTED | n/a | n/a |

---

## 3. CMP-02: Strategy versus if/else versus a rules engine

Decision records: [adr/ADR-003-strategy-for-methods-routing-and-fees.md](adr/ADR-003-strategy-for-methods-routing-and-fees.md), [adr/ADR-015-coupled-legacy-baseline-kept-lab-only.md](adr/ADR-015-coupled-legacy-baseline-kept-lab-only.md). Scenarios S05-01 (add a provider), S05-02 (Strategy), S05-06 (baseline versus refactor). Foundation: [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md).

### 3.1 Question

Three payment methods, four providers, three routing modes and two fee rules: where should the variation live: as Strategy objects selected by registration, as conditional branches in one class, or as data interpreted by a rules engine?

### 3.2 Arms

| Arm | Where it is | Status |
|---|---|---|
| A. Strategy | `MethodHandler` (three implementations), `RoutingStrategy` (`ByMethodRouting`, `FailoverRouting`, `LowestFeeRouting`, `SwitchableRouting`), `FeePolicy` (`FlatFee`, `PercentFee`), selected through `MethodHandlers`, `ProviderRegistry` and `payplay.routing` | IMPLEMENTED (refactored engine) |
| B. if/else | `LegacyPaymentProcessor.pay`: `if (method.equals("CARD")) ... else if ("WALLET") ... else` with inline fee arithmetic (`amount * 200 / 10000`), inline regular expressions and direct vendor calls | IMPLEMENTED (legacy engine, lab only) |
| C. Rules engine | routing, validation and fees as rows in a decision table or expressions in a rule language, loaded at runtime | NOT IMPLEMENTED |

### 3.3 Criteria

| Criterion | A Strategy | B if/else | C rules engine |
|---|---|---|---|
| Cost of the first version | more files (a handler per method, a policy per fee, a strategy per mode) | one class, fastest to write | an engine, a rule format, an editor, a test harness |
| Cost of adding a provider | one adapter, one blueprint, one configuration entry; core unchanged (`core_provider_mentions` 0 and `core_vendor_imports` 0 by design) | edit the long method in several places and the fixed provider list (`providers()` is a literal) | add rules; adapter still required |
| Cost of adding a method | one handler, one enum constant, one registration, at least one capable provider | another branch in `pay`, in the refund path and in the validation | rules plus an adapter |
| Testability | each strategy tested alone (`MethodHandlersTest`, `RoutingStrategiesTest`, `FeePolicyTest`) | one large integration path; branches share state | rules testable as data, engine behaviour must also be tested |
| Runtime changeability | routing switchable at runtime in lab mode; adding a provider needs a restart | none (code change) | high: the point of the arm |
| Safety of change | compile-time interfaces; the state machine and the idempotency protocol are untouched by a strategy change | every change touches money-handling code | a wrong rule is a production incident without a compile error |
| Readability for three methods | indirection costs a reader several files | one screen scroll | rules separate from code, a second place to look |
| Performance | a virtual call and a map lookup: negligible next to a provider call (ESTIMATE) | none | interpretation overhead, usually small next to a provider call (ESTIMATE) |
| Governance | pull request and tests | pull request, but with high conflict | needs access control, versioning, audit and an approval workflow for rules |

### 3.4 Setup (working directory `week-05`; verify on the Mac)

```bash
# working directory: week-05
bash scripts/run-scenario.sh S05-06                       # self-restarting: default engine, then --engine legacy --lab
bash scripts/tool.sh changecost --root .                  # static text scan, indicative, not a quality metric
bash scripts/start.sh --lab --providers cardco,upinet,walletly,zenpay --routing FAILOVER
curl -sS "$B/api/v1/providers"                           # four names ascending, with fee texts
curl -sS -X POST "$B/lab/config?routing=LOWEST_FEE"      # runtime switch; CARD at 99900: cardco 1998, zenpay 1000
```

### 3.5 Semantic differences

1. The legacy engine has no routing choice, no provider hint and no failover; it also validates inline with copied regular expressions, so a grammar change must be made in two places (the class comment lists this as a deliberate defect).
2. Routing strategies return an ordered list of candidates; a provider hint always routes to that provider alone in every mode (`aProviderHintRoutesToThatProviderAloneEvenWhenItIsDown`). A rules engine would have to reproduce that precedence rule, and a wrong precedence is silent.
3. The fee shown in `PaymentView` is the first candidate's fee and is not updated after a failover (documented simplification); with rules, the same simplification would hide in a rule.
4. The `changecost` scan counts the words cardco, upinet, walletly and zenpay (case-insensitively, comments included) and the lines that import `provider.vendor`; a grep of the core package finds zero such words, and the legacy package finds 27 lines that contain one. The metric is indicative: it shows coupling, not quality.

### 3.6 PREDICTED verdict

With three methods and four providers, Strategy is PREDICTED to cost more at the first change and less at every later one; if/else is PREDICTED cheaper on day one and more expensive by the third provider; a rules engine is PREDICTED to be justified only if non-engineers must change routing or fee rules more often than engineers can release. Evidence available after execution: S05-01 asserts `core_provider_mentions` 0 and `core_vendor_imports` 0 after the fourth provider is enabled; S05-06 asserts `legacy_provider_mentions` greater than 0. Confidence MEDIUM (structural claim from code, cost claim from experience).

### 3.7 When the verdict flips

- One provider and one method for the foreseeable future: the if/else (or a single class) is the better choice and the patterns are ceremony (17 section 8 item 13).
- Routing rules change weekly, owned by a payments operations team: a rules table (data, versioned, audited) beats a release. Keep the Strategy interface and add one `RulesRouting` implementation rather than replacing it.
- Tenants with different fee contracts: a fee table keyed by tenant and provider, behind the existing `FeePolicy` interface.

### 3.8 Counterexamples and threats to validity

A `switch` on an enum in one place is not the legacy defect: the defect is the same branch repeated in validation, fee, execution, refund and masking. The legacy class is deliberately worse than a normal hurried first version. Line counts of `changecost` include comments.

### 3.9 Results (blank)

| Run | `core_files` | `core_lines` | `core_provider_mentions` | `legacy_files` | `legacy_lines` | `legacy_provider_mentions` | `provider_files` | `provider_lines` | S05-06 result |
|---|---|---|---|---|---|---|---|---|---|
|  |  |  |  |  |  |  |  |  |  |

---

## 4. CMP-03: PayPlay's event bus versus Spring `ApplicationEventPublisher` versus a message broker

Decision records: [adr/ADR-008-observer-event-bus-with-failure-isolation.md](adr/ADR-008-observer-event-bus-with-failure-isolation.md). Scenario S05-10. Foundation: D-06 (Kafka, RabbitMQ or none) in [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) and entries 4.1 and 4.2 of [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md).

### 4.1 Question

A payment changes state and four things must react (audit trail, receipt, counters, a failure-injecting listener in the lab): how should the change be announced?

### 4.2 Arms

| Arm | What it is | Status |
|---|---|---|
| A. Own bus | `observer.PaymentEventBus`: `CopyOnWriteArrayList` of `PaymentListener`, synchronous, subscription order, a listener `RuntimeException` is caught and counted in `listenerFailures`, per-type counts incremented after all listeners ran; plain Java, no framework type | IMPLEMENTED |
| B. Spring `ApplicationEventPublisher` | events published through the application context; `@EventListener` methods; optionally `@Async` or `@TransactionalEventListener` | NOT IMPLEMENTED |
| C. Message broker | events written to a topic (outbox plus relay) and consumed by independent subscribers | NOT IMPLEMENTED |

### 4.3 Criteria

| Criterion | A own bus | B Spring publisher | C broker |
|---|---|---|---|
| Framework independence of the core | complete: `observer` imports nothing from Spring; the core publishes a record | the publisher type is a Spring type; the core would import `org.springframework` (the architecture rules do not forbid it, the design intent does) | the core depends on a producer interface; transport is an adapter |
| Delivery semantics | in-process, exactly the listeners subscribed at publish time, no durability, lost on crash | in-process, synchronous by default; exception propagation to the publisher depends on the multicaster configuration (UNVERIFIED for Spring 7) | at-least-once with acknowledgement, durable, replayable depending on the broker |
| Failure isolation | exceptions only: caught and counted, others still run | by default a listener exception may reach the publisher unless an error handler is configured (UNVERIFIED) | per consumer: retries, dead-letter queue |
| Slow listener | slows the payment (17 section 8 item 11) | the same when synchronous; `@Async` moves it to another thread pool with its own limits | does not slow the payment; slowness becomes consumer lag |
| Ordering | subscription order per event; events of one payment in publish order on the publishing thread | the same, unless `@Async` | ordering scope depends on the broker (per key or partition), UNVERIFIED |
| Atomicity with the payment's own state | none needed (in memory) | `@TransactionalEventListener(AFTER_COMMIT)` ties it to a transaction | outbox table written in the same transaction; relay publishes after commit |
| Operational cost | none | none | a broker to run, secure, monitor and upgrade |
| Observability | `bus.byType.*`, `bus.listenerFailures`, `bus.listeners` | whatever is built | broker metrics, consumer lag |
| Testability | plain unit tests (`PaymentEventBusTest` 8 tests, `ListenersTest` 11) | needs a context for realistic tests | needs a broker or a fake |

### 4.4 Setup (working directory `week-05`; verify on the Mac)

```bash
# working directory: week-05
bash scripts/run-scenario.sh S05-10
# manual version
bash scripts/start.sh --lab && bash scripts/seed.sh
curl -sS -X POST "$B/lab/listeners/faulty?enabled=true"
curl -sS -X POST "$B/api/v1/payments" -H "Content-Type: application/json" -H "Idempotency-Key: cmp03-card-001" \
  --data '{"orderId":"O1","amount":99900,"currency":"INR","method":"CARD","instrument":"tok_card_ok_001"}'
stats | grep -E '^(bus\.|receipts\.)'
```

### 4.5 Semantic differences (read from the code)

1. `PaymentEventBus.publish` runs every listener inside a `try` and increments `failures` on `RuntimeException`; the per-type counter is incremented after the loop (the "total last" rule), so a reader that sees a type count also sees the failures it caused. Registered order is audit, receipt, counter, faulty: the faulty listener is last, so the other three observe an event before the faulty one fails.
2. A card payment publishes three events: `payment.created`, then two `payment.state_changed` (CREATED to PENDING, PENDING to SUCCEEDED). With the faulty listener enabled, PREDICTED `bus.listenerFailures` is 3 for that payment (one failure per event) while `bus.byType.payment.created` is 1 and `bus.byType.payment.state_changed` is 2 and the payment is still 201 SUCCEEDED (S05-10 asserts "greater than 0", not 3).
3. `ReceiptListener` issues exactly one receipt per payment even if the SUCCEEDED transition is repeated by a duplicate webhook: the one-receipt rule lives in the listener (a map keyed by payment id), which is the idempotent-consumer pattern a broker would force on every consumer.
4. The bus never redelivers: a listener that fails misses the event for good. With a broker the listener would see the event again, which is why consumer idempotency is the price of durable delivery.
5. Webhook-driven transitions publish from the vendor scheduler thread; a slow listener there delays every later UPI confirmation, because the simulator uses one scheduler thread (check C-06).

### 4.6 PREDICTED verdict

For one process and four fast local listeners, the own bus is PREDICTED to be the simplest correct choice, and the Spring publisher is PREDICTED to add framework coupling without adding isolation. A broker is not an upgrade of the bus; it is a different guarantee (durability and decoupled speed) that costs an outbox, idempotent consumers and a broker to operate. The decision criterion is not elegance but what must survive a crash and who owns the consumers. Confidence MEDIUM (Spring behaviour UNVERIFIED for Spring 7).

### 4.7 When the verdict flips

- A listener becomes slow or remote (a CRM call, an e-mail, a ledger export): leave the in-process bus for such work and move it behind a broker, or the payment's latency becomes the slowest listener's latency.
- A reaction must not be lost when the process crashes between "payment succeeded" and "receipt issued": durable delivery (outbox plus broker) is required.
- Reactions belong to other teams or other services: the bus becomes an API, and an API needs a schema and versioning.
- The team already runs Spring everywhere and accepts the coupling: arm B is acceptable if the listener error handling is configured and tested.

### 4.8 Counterexamples and threats to validity

No arm B or C code exists; claims about them come from general knowledge. The lab has no listener that sleeps, so the slow-listener cost is reasoned (3 events times the listener delay per card payment, ILLUSTRATIVE: a 200 ms listener adds about 600 ms to every card payment), not demonstrated.

### 4.9 Results (blank)

| Run | `bus.listenerFailures` | `bus.byType.payment.created` | `bus.byType.payment.state_changed` | `receipts.issued` | Payment status |
|---|---|---|---|---|---|
| faulty off |  |  |  |  |  |
| faulty on |  |  |  |  |  |

---

## 5. CMP-04: own idempotency registry versus a database unique key versus Redis

Decision records: [adr/ADR-011-idempotency-key-and-order-level-duplicate-guard.md](adr/ADR-011-idempotency-key-and-order-level-duplicate-guard.md), [adr/ADR-001-java-21-boot-4-mvc-single-module-in-memory.md](adr/ADR-001-java-21-boot-4-mvc-single-module-in-memory.md). Scenario S05-03. Foundation: D-04 (protecting an invariant) and D-09 (cache: none, Caffeine or Redis) in [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md): "the database invariant remains authoritative in every case; a Redis lock is an optimisation, never the correctness mechanism".

### 5.1 Question

Ten identical requests arrive together after a client timeout. Where does the guarantee "one payment, nine replays" live?

### 5.2 Arms

| Arm | What it is | Status |
|---|---|---|
| A. Own registry | `IdempotencyRegistry`: `ConcurrentHashMap<(scope, key), Entry>` with `putIfAbsent`; the first caller is fresh, duplicates wait on a `CompletableFuture` for the payment id; `complete` publishes the id, `abandon` removes the entry and releases waiters with 409 `idempotency_abandoned` | IMPLEMENTED |
| B. Database unique key | a table with a unique constraint on `(scope, key)`, a fingerprint column and a nullable resource id; the insert is the claim; a duplicate catches the violation and reads the row | NOT IMPLEMENTED |
| C. Redis | `SET key value NX PX ttl` as the claim, a value that holds the fingerprint and later the resource id | NOT IMPLEMENTED |

### 5.3 Criteria

| Criterion | A own registry | B database unique key | C Redis |
|---|---|---|---|
| Atomic claim | yes, inside one JVM | yes, by the constraint, across instances | yes for the single command; durability depends on persistence and failover settings (UNVERIFIED) |
| Survives a restart | no: a restart forgets keys (17 section 8 item 1) | yes | depends on configuration; failover can lose recent keys (UNVERIFIED) |
| Multi-instance | no | yes | yes |
| Duplicate waits for the original | yes, in memory, up to `payplay.idempotency.wait-ms` (3000), then 503 `request_in_progress` | needs polling the row, a lock or a returned "in progress" answer | needs polling or a pub/sub signal |
| Expiry and bounded size | none (17 section 8 item 7) | a retention job or a partition drop | native TTL |
| Fingerprint check (same key, different body: 422) | in the entry | a column compared after the violation | a stored value |
| Failure when the creator dies after claiming | in-process: a `finally` completes or abandons; a killed process loses everything | a "claimed but not completed" row must be reaped by a timeout rule | a TTL expires the claim, which also allows a second creator while the first may still be running |
| Latency of a claim | a map operation (negligible) | a database round trip | a network round trip (ESTIMATE) |
| Operational cost | none | already running for payments | another system to run and secure |

### 5.4 Setup (working directory `week-05`; verify on the Mac)

```bash
# working directory: week-05
bash scripts/run-scenario.sh S05-03
# manual version: twenty concurrent identical requests, then twenty with different keys
bash scripts/start.sh --lab && bash scripts/seed.sh
bash scripts/tool.sh duplicates --base "$B" --order O1 --count 20 --mode same-key
vendors | head -c 600
bash scripts/seed.sh
bash scripts/tool.sh duplicates --base "$B" --order O1 --count 20 --mode different-keys
vendors | head -c 600
```

### 5.5 Semantic differences (read from the code)

1. The registry's entry monitor makes "complete or abandon, exactly once" atomic: `abandon` is a no-op when the future is already done (a resource exists and the entry must stay), `complete` after `abandon` is a no-op because the entry is gone.
2. Errors are never stored. A guard failure (409), a validation error after the claim, or an internal error abandons the claim; the same key may be retried. A database design must decide the same: do not persist the failure under the key, or a transient problem becomes a permanent answer.
3. The claim is taken after validation and before the order guard, and the original completes the claim before it waits for a webhook confirmation, so a duplicate waits only for the charge call (at most about the provider budget), not for `waitMs`.
4. The protection is layered: (1) the key makes a retry a replay; (2) the per-order guard stops a different key from creating a second live payment for the same order; (3) the provider reference (the payment id as `merchantRef`) lets a vendor that deduplicates by reference refuse a second charge. Walletly does not deduplicate, which shows why layers 1 and 2 matter.
5. The fingerprint is the SHA-256 hex of `orderId|amount|currency|method|instrument|providerHint`; reusing a key with another amount is 422 `idempotency_key_reused`.

### 5.6 PREDICTED verdict

For the lab (one process, no durability goal) the own registry is PREDICTED to be sufficient and the others pointless to run. For any deployment with more than one instance or a restart that must not forget keys, the database unique key is PREDICTED to be the authority, because the payment record and the key must commit together. Redis is PREDICTED to be useful as a fast path or to hold keys with a TTL, but only with the database as the final guard. Expected observations after execution: S05-03 reports exactly one created payment, nineteen replays (200) for the same-key burst, `distinct_payment_ids` 1 and vendor `charges` 1; the different-keys burst reports exactly one SUCCEEDED payment, the rest 409, vendor `charges` 1. Confidence HIGH for the counts (they follow from the claim and the guard), LOW for any timing.

### 5.7 When the verdict flips

- Two instances behind a load balancer: the own registry fails the very first duplicate that lands on the other instance; a shared store is not optional. This is the first change in [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) that touches correctness.
- Key volume grows beyond what the relational store should hold with TTL semantics: move claims to a store with native expiry, keep the payment's own unique id as the final guard.
- The payment store is not transactional: then a conditional write that behaves like a unique key (put if absent) is the minimum.
- A client that cannot hold a key stable across retries: no store helps; fix the client contract.

### 5.8 Counterexamples and threats to validity

A burst of 20 on one machine may be serialised by the scheduler so that most duplicates arrive after the original completed (replay) rather than during (wait); both paths are correct and both end in 200, and the test `thirtyTwoConcurrentRequestsWithTheSameKeyChargeOnce` covers both without distinguishing them. `elapsed_ms` is REPORT ONLY.

### 5.9 Results (blank)

| Run | `created_201` | `accepted_202` | `replay_200` | `conflict_409` | `unprocessable_422` | `other` | `distinct_payment_ids` | vendor `charges` | `uniqueMerchantRefs` |
|---|---|---|---|---|---|---|---|---|---|
| same-key |  |  |  |  |  |  |  |  |  |
| different-keys |  |  |  |  |  |  |  |  |  |

---

## 6. CMP-05: webhook versus polling versus the bounded wait (`waitMs`)

Decision records: [adr/ADR-014-signed-webhooks-and-bounded-wait-over-async-confirmation.md](adr/ADR-014-signed-webhooks-and-bounded-wait-over-async-confirmation.md), [adr/ADR-012-unknown-state-and-reconciliation.md](adr/ADR-012-unknown-state-and-reconciliation.md). Scenarios S05-07 (synchronous versus asynchronous confirmation), S05-09 (webhook safety), S05-05 (reconciliation). Foundation: [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) (Little's Law).

### 6.1 Question

UpiNet accepts a collect request at once (ACCEPTED_PENDING) and decides later. How should the gateway, and then the shop, learn the outcome: wait for the provider to call back, ask the provider repeatedly, or hold the shopper's request open for a while?

### 6.2 Arms

| Arm | What it is | Status |
|---|---|---|
| A. Webhook | `POST /webhooks/{provider}`: signed (`X-Provider-Signature`, HMAC-SHA256 hex over the raw body), strict three-property body, event-id deduplication, results `applied`, `duplicate`, `ignored`; in the lab the simulator calls it in-process through `InProcessWebhookEmitter` after 200 ms or 1500 ms | IMPLEMENTED |
| B. Polling | repeated reads until the status settles: the client side polls `GET /api/v1/payments/{id}` (the `timeline` tool does it every 50 ms by default); the gateway side polls the provider with `queryStatus` (what reconciliation does once, on demand); the legacy engine polls the vendor every 50 ms for at most 2500 ms inside the request | client polling and reconciliation IMPLEMENTED; scheduled gateway polling NOT IMPLEMENTED |
| C. Bounded wait | `POST /api/v1/payments?waitMs=N` (0..5000): the request thread waits on `Payment.awaitSettled` for at most N ms; 201 if settled in time, else 202 PENDING | IMPLEMENTED |

### 6.3 Criteria

| Criterion | A webhook | B polling | C bounded wait |
|---|---|---|---|
| Latency to learn the outcome | the provider's own delay plus one hop (200 ms or 1500 ms in the lab) | up to one polling interval after the outcome | at most the wait; the answer arrives as soon as the state settles |
| Load on the gateway | one inbound request per event | requests per payment per second times the number of open payments | one held request thread per waiting payment |
| Load on the provider | none | provider rate limits apply to gateway-side polling | none |
| Failure: lost callback | the payment stays PENDING until reconciliation (`never001@payplay`) | not affected | the request returns 202 after N ms; the callback is still needed |
| Failure: duplicate or forged callback | handled: event-id dedupe, state table, HMAC | not applicable | not applicable |
| Security surface | an inbound endpoint that changes payment state | none inbound | none |
| Thread cost | none while waiting | none while waiting (the client sleeps) | a request thread is held for up to N ms; Little's law: threads = rate times wait |
| Simplicity for the shop | needs a way to learn the result anyway | needs a loop and a stop rule | one call, but the shop must still handle 202 |
| Ordering and races | webhook versus the request's own result (`tryApply` leaves a payment that a callback decided first) | none | the waiting request wakes on any settlement, including a webhook |

### 6.4 Setup (working directory `week-05`; verify on the Mac)

```bash
# working directory: week-05
bash scripts/run-scenario.sh S05-07
bash scripts/run-scenario.sh S05-09
# manual: UPI slow confirmation, no wait, then watch it settle
bash scripts/start.sh --lab && bash scripts/seed.sh
curl -sS -i -X POST "$B/api/v1/payments" -H "Content-Type: application/json" -H "Idempotency-Key: cmp05-upi-001" \
  --data '{"orderId":"O1","amount":99900,"currency":"INR","method":"UPI","instrument":"slow001@payplay"}'
bash scripts/tool.sh timeline --base "$B" --payment-id PAY-000001
# bounded wait variants (reset first so the order is free again)
bash scripts/seed.sh
curl -sS -i -X POST "$B/api/v1/payments?waitMs=3000" -H "Content-Type: application/json" -H "Idempotency-Key: cmp05-upi-002" \
  --data '{"orderId":"O1","amount":99900,"currency":"INR","method":"UPI","instrument":"slow001@payplay"}'
# lost callback: stays PENDING until reconciliation
bash scripts/seed.sh
curl -sS -X POST "$B/api/v1/payments" -H "Content-Type: application/json" -H "Idempotency-Key: cmp05-upi-003" \
  --data '{"orderId":"O1","amount":99900,"currency":"INR","method":"UPI","instrument":"never001@payplay"}'
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -sS -K - -X POST "$B/api/v1/admin/reconcile"
```

The last command passes the admin token to curl through standard input, not on the command line, and the token value is never printed.

### 6.5 Semantic differences (read from the code)

1. `PaymentService.pay` completes the idempotency claim before `awaitConfirmation`, so a duplicate request never waits for `waitMs`; and `awaitConfirmation` only waits while the status is PENDING, so `waitMs` is ignored for a synchronous provider (`waitMsIsIgnoredWhenTheProviderAnswersSynchronously`) and a replay does not wait again (`aReplayDoesNotWaitAgain`).
2. A webhook that arrives for a payment already decided by the request is ignored, not an error: `already_applied` when the status equals the target, `illegal_transition` when the table does not accept it, `provider_mismatch` when the path provider differs from the payment's provider.
3. The event id is remembered only after a valid, verified webhook, so an unauthenticated flood cannot fill the set; an authenticated storm still can (17 section 8 item 3).
4. The legacy engine's polling blocks the request thread for up to 2500 ms and then leaves the payment PENDING for ever, because the legacy engine has no webhook and no reconciliation.
5. Gateway timeouts nest around this: the gateway timeout must exceed `waitMs` plus the provider budget (800 ms by default). With `waitMs=5000` and a gateway limit of 5000 ms the shop sees a gateway error for a payment that is still being decided; the shop retries with the same key and receives the current state as a replay. See [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md) section "Timeouts and retries that must nest".

### 6.6 PREDICTED verdict

Webhook plus reconciliation is PREDICTED to be the correct primary design for an asynchronous provider: the webhook is fast and cheap, and reconciliation is the safety net for the lost callback (S05-07 predicts that `never001@payplay` stays PENDING until `reconcile` resolves it to SUCCEEDED). Client polling of the gateway's own endpoint is PREDICTED to be the cheapest way to give the shop a result; provider-side polling is only for providers without callbacks and is limited by their rate limits. The bounded wait is PREDICTED to be a convenience with a capacity price: ILLUSTRATIVE arithmetic, 40 UPI payments per second with `waitMs=3000` and a 1500 ms confirmation hold about 60 request threads at once (40 times 1.5), against the default Tomcat limit of 200 threads (ASSUMPTION: Boot's default, `application.properties` does not set it). Expected observations after execution: S05-07 predicts the UPI `slow001@payplay` payment without wait is 202 PENDING and ends SUCCEEDED with at least 1000 ms wall clock between the pay call and the end of `timeline` (about 1500 ms PREDICTED); with `waitMs=3000` it answers 201 SUCCEEDED; with `waitMs=300` it answers 202 PENDING and becomes SUCCEEDED later. Elapsed times are REPORT ONLY. Confidence MEDIUM (timing depends on the scheduler, check C-13).

### 6.7 When the verdict flips

- A provider without callbacks: gateway-side polling with a schedule, backoff and a per-provider rate budget becomes the primary mechanism; the reconciliation algorithm is reused.
- Very high volume or long confirmation times (real UPI approvals depend on a person, UNVERIFIED): drop `waitMs` and use push (a notification to the shop) or client polling.
- A shop that cannot expose or receive callbacks: polling of the gateway's endpoint is the only integration.
- A provider whose callbacks are unreliable or unsigned: do not trust the webhook alone; poll the provider more often.

### 6.8 Counterexamples and threats to validity

The lab's callback travels through memory and cannot be lost by the network; only the `never` keyword simulates a loss. The `slow` UPI delay and the 1500 ms `late` delay are the same number by construction, which makes timing comparisons look tidier than any real provider's. `timeline` measures from its own start; S05-07 therefore measures wall clock around the call.

### 6.9 Results (blank)

| Mode | HTTP status of the pay call | Final status | Wall clock pay-to-settled (ms) | Notes |
|---|---|---|---|---|
| no wait (`ok001@payplay`) |  |  |  |  |
| no wait (`slow001@payplay`) with `timeline` |  |  |  |  |
| `waitMs=3000` (`slow001@payplay`) |  |  |  |  |
| `waitMs=300` (`slow001@payplay`) |  |  |  |  |
| `never001@payplay` then reconcile |  |  |  |  |

---

## 7. CMP-06: Resilience4j-style retry and circuit breaker versus the deliberate failover rule

Decision records: [adr/ADR-013-failover-only-on-not-processed.md](adr/ADR-013-failover-only-on-not-processed.md), [adr/ADR-012-unknown-state-and-reconciliation.md](adr/ADR-012-unknown-state-and-reconciliation.md), [adr/ADR-006-decorators-for-timeout-and-metrics.md](adr/ADR-006-decorators-for-timeout-and-metrics.md). Scenarios S05-04 and S05-05. Foundation: D-18 (which resilience controls, and in which order) in [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md); Week 12 of the roadmap in [../../00-foundation/ROADMAP.md](../../00-foundation/ROADMAP.md) builds retries and breakers.

### 7.1 Question

A provider call fails. Should the gateway retry with backoff, trip a circuit breaker and shed load, or follow a fixed rule: timeout means UNKNOWN, only a certain non-processing may fail over, nothing is retried?

### 7.2 Arms

| Arm | What it is | Status |
|---|---|---|
| A. Deliberate rule | `TimeoutGuardProvider` (800 ms, UNKNOWN on expiry) plus the candidate loop in `PaymentService.charge`: failover only on NOT_PROCESSED and only with routing FAILOVER; UNKNOWN never fails over; a decline never fails over; reconciliation resolves UNKNOWN | IMPLEMENTED |
| B. Retry with backoff and jitter | re-send the same call after a delay, a bounded number of times, with a retry budget (a Resilience4j-style retry; no library is used or installed here) | NOT IMPLEMENTED |
| C. Circuit breaker and bulkhead | count failures per provider; when open, fail fast; probe in half-open state; cap concurrent calls per provider | NOT IMPLEMENTED |

### 7.3 Criteria

| Criterion | A deliberate rule | B retry | C breaker and bulkhead |
|---|---|---|---|
| Risk of a duplicate charge | none from the gateway: nothing is re-sent after UNKNOWN | real: a retried charge after UNKNOWN may charge again unless the provider deduplicates by reference | none by itself: an open breaker means nothing was sent, which is NOT_PROCESSED |
| Fits transient faults | no: a transient connect error on a single candidate fails the payment | yes, for read-only and idempotent operations | partly: protects the provider and the pool |
| Load amplification | none | up to attempts times the offered load while the provider is slow (3 layers of 3 retries: 27, ILLUSTRATIVE) | reduces load on a failing provider |
| Latency | bounded by one guard budget per candidate | multiplied by attempts plus backoff | bounded; open breakers answer at once |
| Unknown outcomes | modelled as a state and resolved later | hidden until the retries run out, then still unknown | not addressed |
| Complexity and tuning | small, no tuning | needs budget, jitter, per-operation policy | needs thresholds, windows, half-open probes, alerting so that an open breaker is not silent |
| Interaction with idempotency | consistent: same key, same payment | must reuse the merchant reference and must know which vendors deduplicate (CardCo, ZenPay and UpiNet do in the lab; Walletly does not) | none |
| Operability | the state of a payment explains what happened | needs retry counters and dashboards | needs breaker state metrics |

### 7.4 Setup (working directory `week-05`; verify on the Mac)

```bash
# working directory: week-05
bash scripts/run-scenario.sh S05-04       # DOWN with BY_METHOD, DOWN with FAILOVER, late card with FAILOVER, decline
bash scripts/run-scenario.sh S05-05       # --timeout-ms 300: UNKNOWN, replay, blocked order, reconcile
# the contract test that records which vendors deduplicate by merchant reference
bash scripts/test.sh --class CardCoAdapterContractTest
bash scripts/test.sh --class WalletlyAdapterContractTest
bash scripts/test.sh --class FailoverTest
```

### 7.5 Semantic differences (read from the code)

1. Outcome classification is the crux: `AbstractProviderAdapter.failure` turns the vendor's own connection exception into NOT_PROCESSED for `charge` and `refund` (the request never left) and into UNKNOWN for `queryStatus` (a read that failed proves nothing about the charge); any other exception becomes UNKNOWN `provider_error`. The guard turns an expired budget into UNKNOWN `provider_timeout`. A retry library has no such classification unless it is written for it.
2. `tok_card_late_001`: the vendor records the approved charge immediately and answers after 1500 ms. The 800 ms guard returns UNKNOWN, the payment becomes UNKNOWN, a retry is NOT sent, and with FAILOVER the second candidate (zenpay) is NOT tried (`anUnknownOutcomeNeverFailsOver`; S05-04 predicts zenpay charges 0). Reconciliation then finds the vendor charge and resolves the payment to SUCCEEDED.
3. What a blind retry would do (reasoning, not demonstrable in the lab because no retry exists): with `wal_late_001` the first call records a debit and the guard times out; a second call with the same merchant reference debits again because Walletly is not idempotent (`walletlyIsNotIdempotentSoACallTwiceChargesTwice`), so vendor `charges` would exceed `uniqueMerchantRefs`. With CardCo or ZenPay the second call returns the first result (`theSameMerchantReferenceChargedTwiceFollowsTheVendorsIdempotency`), so a retry would be safe there. The gateway cannot assume which kind of vendor it talks to unless a capability says so.
4. The legacy engine is the retry-minded design: a timeout becomes FAILED, and the customer's retry (a new key, ignored anyway) is a blind second charge (S05-06 part B).
5. There is no bulkhead (17 section 8 item 8): the guard runs each call on a virtual-thread-per-task executor with no limit; cancelled calls end by interrupt, but their number is unbounded.

### 7.6 PREDICTED verdict

For charges, the deliberate rule is PREDICTED to be the correct default and a retry layer is PREDICTED to be a liability until the provider's idempotency is declared and verified. For read-only calls (`queryStatus`) and for refunds that carry a stable refund reference (all four vendors are idempotent by refund reference in the lab), retry with backoff and jitter inside a retry budget is PREDICTED to be safe and useful. A circuit breaker and a bulkhead are PREDICTED to be worthwhile additions around every provider, with one rule: an open breaker answers NOT_PROCESSED (nothing was sent), which is exactly the outcome that permits failover. Expected observations after execution: S05-04 predicts the cardco DOWN payment is FAILED with vendor charges 0 under BY_METHOD, SUCCEEDED on zenpay under FAILOVER with cardco charges 0 and zenpay 1, the late card UNKNOWN with zenpay charges 0, and a declined card DECLINED with no failover. Confidence HIGH for the classification claims (control flow), LOW for any claim about real provider behaviour.

### 7.7 When the verdict flips

- A provider documents idempotency by merchant reference and the contract test proves it for its adapter: add a capability flag (for example `idempotentByReference`) and allow one retry of a charge with the same reference inside the budget. Without the flag, no retry.
- Transient connect errors dominate and each costs a payment: retry the connection step only (before the request is sent), which is NOT_PROCESSED by definition.
- A provider repeatedly saturates the pool: add the bulkhead first, the breaker second.
- Failover becomes frequent: alert on `payment.failover` rate, because moving traffic between providers changes fees (zenpay flat 1000 versus cardco 2.00 percent) and risk.

### 7.8 Counterexamples and threats to validity

No retry or breaker exists, so arms B and C are compared by reasoning only. The vendors are simulators: their idempotency declarations are the author's choices (UNVERIFIED for any real provider). The DOWN mode throws at once; a real outage usually fails slowly, which makes the guard (and a real connect timeout) the more important control.

### 7.9 Results (blank)

| Scenario | Payment status | Vendor `charges` per vendor | `payment.failover` count | Notes |
|---|---|---|---|---|
| cardco DOWN, BY_METHOD |  |  |  |  |
| cardco DOWN, FAILOVER |  |  |  |  |
| late card, FAILOVER |  |  |  |  |
| declined card, FAILOVER |  |  |  |  |

---

## 8. CMP-07: the coupled legacy engine versus the pattern-based engine

Decision records: [adr/ADR-015-coupled-legacy-baseline-kept-lab-only.md](adr/ADR-015-coupled-legacy-baseline-kept-lab-only.md), [adr/ADR-007-state-pattern-for-payment-lifecycle.md](adr/ADR-007-state-pattern-for-payment-lifecycle.md), [adr/ADR-010-dependency-inversion-ports-and-architecture-test.md](adr/ADR-010-dependency-inversion-ports-and-architecture-test.md). Scenario S05-06. Foundation: D-24 (migration style) in [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md).

### 8.1 Question

What does the first, coupled design cost compared with the refactor, in behaviour (duplicates, timeouts, refunds, asynchronous confirmation) and in change cost (adding a provider)?

### 8.2 Arms

| Arm | What it is | Status |
|---|---|---|
| A. Refactored engine | `core.PaymentService` behind `PaymentFacade`, `payplay.engine=refactored` (default) | IMPLEMENTED |
| B. Legacy engine | `legacy.LegacyPaymentProcessor` behind the same `PaymentFacade`, `payplay.engine=legacy` (needs `--lab`; startup refuses it otherwise) | IMPLEMENTED |

### 8.3 Criteria and measurable observations

| Criterion | A refactored | B legacy | How it is observed |
|---|---|---|---|
| 20 identical requests (same key) | one payment created (201 or 202), the rest replay (200), vendor `charges` 1 | the key is ignored: every request charges (`LEG-<n>` merchant references), vendor `charges` equals the request count | S05-03 and S05-06 (legacy asserts charges at least 2) |
| Provider timeout (`tok_card_late_001`) | 202 UNKNOWN, vendor charges 1, reconciled to SUCCEEDED | FAILED `provider_timeout`; the customer's retry charges again: vendor `charges` 2 and `uniqueMerchantRefs` 2 | S05-06, S05-05 |
| Second payment for a paid order | 409 `order_already_paid` | allowed: no order guard | `OrderGuardTest` versus `LegacyPaymentProcessorTest.noOrderGuardTwoPaymentsForTheSameOrderBothSucceed` |
| Amount check against the order | 422 `amount_mismatch` | none beyond 1..10000000 | `PaymentValidationTest` versus `LegacyPaymentProcessorTest.noOrderAmountCheckAnyAmountInRangeIsCharged` |
| Refunds | cumulative limit, per-payment lock, refund id reused per key, state machine | per-call limit only (`amount <= original`): cumulative over-refund possible; check-then-act race | `RefundTest` versus `LegacyPaymentProcessorTest.overRefundAcrossCallsIsPossible` |
| UPI (asynchronous provider) | 202 PENDING at once; webhook or reconcile decides; `waitMs` optional | the request thread polls the vendor every 50 ms for at most 2500 ms; if still pending the payment stays PENDING for ever | S05-07 on the refactored engine; `LegacyPaymentProcessorTest` |
| Webhook, reconcile, events | supported | 404 `not_found`, empty report, empty list (and in-process confirmations still call the webhook path and are counted as `webhooks.rejected`: 17 section 8 item 23) | S05-06 |
| Status model | eight states with a table (19 accepted cells of 80) | a String that is overwritten | `PaymentStateTableTest` |
| Shape of the HTTP answers | same records | same records | S05-06 nine-case parity table |
| Change cost of a provider | adapter plus blueprint; core unchanged | edit `pay`, the refund path, the fixed provider list and the validation | `changecost` |
| Lines of code | many small files with comments | one class of 414 lines (counted), comments included | `changecost` |
| First version effort | higher | lower | judgment |

### 8.4 Setup (working directory `week-05`; verify on the Mac)

```bash
# working directory: week-05
bash scripts/run-scenario.sh S05-06      # starts the default runtime, then the legacy one, restores the default at the end
bash scripts/tool.sh changecost --root .
# manual legacy run
bash scripts/start.sh --engine legacy --lab && bash scripts/seed.sh
bash scripts/tool.sh duplicates --base "$B" --order O1 --count 20 --mode same-key
vendors | head -c 600           # PREDICTED: charges equals 20 (or the number of requests that were accepted), uniqueMerchantRefs equals charges
curl -sS "$B/lab/config"        # engine is legacy
bash scripts/start.sh --lab     # back to the default engine
```

### 8.5 Semantic differences (read from the code)

1. The legacy class comment lists ten deliberate defects (no idempotency, no order guard, timeout treated as FAILED, no UNKNOWN or reconciliation, no state machine, over-refund, blocking UPI poll, no webhook or events, duplicated validation, a race in refund and an unbounded vendor-call pool). The lab keeps them alive so that the price is a number, not an opinion (17 section 8 item 6: they are the lesson, not bugs to fix).
2. Because both engines implement `PaymentFacade`, the same HTTP tests and scenarios drive both (`LegacyEngineTest` 4 tests, `LegacyParityTest` 2, `LegacyPaymentProcessorTest` 24). That is the same seam a strangler migration would use ([21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md)).
3. The legacy engine allocates the payment id only after validation (review fix, 17 section 8 item 27), so a rejected request does not burn a number.

### 8.6 PREDICTED verdict

The refactored engine is PREDICTED to be better on every correctness criterion in the table by construction, and the legacy engine is PREDICTED to be better only on lines written and time to first version. Expected observations after execution: parity of the nine-case table, one charge versus N charges, `core_provider_mentions` 0 and `core_vendor_imports` 0 versus `legacy_provider_mentions` greater than 0. The sizes of the `changecost` columns are REPORT ONLY. Confidence HIGH (control flow). The cost side of the refactor (more files, more indirection, a longer path to read) is real and is why 17 section 8 item 13 exists.

### 8.7 When the verdict flips

A throw-away prototype with one provider and no real money does not need idempotency machinery, an UNKNOWN state or reconciliation; the legacy shape is the right shape for a proof of concept that will be discarded. It stops being acceptable the day a retry can reach a real provider.

### 8.8 Counterexamples and threats to validity

The legacy engine is deliberately worse than a typical hurried first version: a real legacy system would perhaps have some form of idempotency. The comparison shows the cost of specific omissions, not of "legacy code" in general. `changecost` is a text scan that counts words in comments too.

### 8.9 Results (blank)

| Measure | Refactored | Legacy |
|---|---|---|
| requests in the burst |  |  |
| vendor `charges` |  |  |
| `uniqueMerchantRefs` |  |  |
| status of `tok_card_late_001` |  |  |
| vendor `charges` after the customer retry |  |  |
| `changecost` provider mentions |  |  |

---

## 9. CMP-08: protecting "one live payment per order": JVM monitor versus database constraint versus optimistic version

Decision records: [adr/ADR-011-idempotency-key-and-order-level-duplicate-guard.md](adr/ADR-011-idempotency-key-and-order-level-duplicate-guard.md). Scenario S05-03 (second half). Foundation: D-04 (how to protect an invariant against concurrent writers) in [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md).

### 9.1 Question

Twenty requests with different idempotency keys race to pay order O1. Exactly one payment may proceed; how is that enforced?

### 9.2 Arms

| Arm | What it is | Status |
|---|---|---|
| A. JVM monitor per order | `synchronized (store.orderLock(orderId))` around "guard the order, create the payment"; the lock is released before any provider call | IMPLEMENTED |
| B. Database constraint | a unique rule that admits at most one payment per order whose status is not DECLINED or FAILED (for example a partial unique index on the order id restricted to live statuses; the exact syntax is database specific, UNVERIFIED) | NOT IMPLEMENTED |
| C. Optimistic version | a version column on the order row, incremented in the same transaction that creates the payment; a conflict is retried or answered with 409 | NOT IMPLEMENTED |

### 9.3 Criteria

| Criterion | A monitor | B constraint | C optimistic version |
|---|---|---|---|
| Correct with two instances | no | yes | yes |
| Hold time | only guard plus create; PayPlay proves the lock is not held during the provider call (`theOrderLockIsNotHeldWhileTheProviderIsCalled`) | none (the database serialises the conflicting insert) | none until commit |
| Expressing "live" statuses | a loop over the order's payments reading mutable statuses | the set of blocking statuses (everything except DECLINED and FAILED) must be encoded in the rule, and a payment leaving the live set must release the slot in the same transaction that changes its status | the invariant lives in the code that reads and compares versions |
| Failure answer | 409 `order_already_paid` or `payment_in_progress` from the guard | a unique violation translated into the same 409s | a version conflict translated into the same 409s or retried |
| Conflict rate expectation | very low: one shopper per order | very low | very low, so retries are rare and cheap |
| Test reliability | a latch-released 20-thread test (check C-08) | needs a database in tests | needs a database in tests |
| Operational cost | none | already present | already present |

### 9.4 Setup (working directory `week-05`; verify on the Mac)

```bash
# working directory: week-05
bash scripts/run-scenario.sh S05-03
bash scripts/test.sh --class OrderGuardTest
```

### 9.5 Semantic differences (read from the code)

1. The guard reads the other payments' statuses at the moment of the check: a SUCCEEDED, PARTIALLY_REFUNDED or REFUNDED payment gives 409 `order_already_paid`; a PENDING, UNKNOWN or CREATED one gives 409 `payment_in_progress`; DECLINED and FAILED do not block (`declinedAndFailedPaymentsDoNotBlockANewAttempt`). The blocking set is the complement of DECLINED and FAILED, which is what a partial unique rule would encode.
2. A guard failure abandons the idempotency claim, so the same key may be retried later; the error is not stored.
3. The payment id comes from an atomic sequence inside the lock; `PAY-000001` onward, restarting at 1 after reset.
4. The provider call runs outside the lock; the cost is that a second request can see the first payment as CREATED or PENDING and be refused with `payment_in_progress`, which is the intended behaviour.

### 9.6 PREDICTED verdict

The monitor is PREDICTED to be correct for one process and wrong for two; the database rule is PREDICTED to be the authority in a deployment, with the monitor (or nothing) as an optimisation; an optimistic version is PREDICTED to fit equally well when conflicts are rare, which they are for an order. Expected observations after execution (S05-03): 20 concurrent requests with different keys for O1 give exactly one payment SUCCEEDED, the others 409 (`payment_in_progress` or `order_already_paid`), vendor `charges` 1; `OrderGuardTest` reports the guard cases green. Confidence HIGH for the counts, MEDIUM for the reliability of the concurrency tests on the Mac (C-08).

### 9.7 When the verdict flips

Two instances, or a restart that must not forget the guard: the monitor is replaced by the constraint. A model where several payments per order are legitimate (split tender, instalments): the invariant changes from "one live payment" to "the sum of live payments does not exceed the order total", which a unique index cannot express and an atomic conditional update on a running total can (the "atomic conditional update" row of D-04).

### 9.8 Counterexamples and threats to validity

Only the monitor arm exists. A constraint can reject a legitimate retry after a DECLINED payment if the status change and the slot release are not in one transaction; the in-memory guard re-reads statuses and never has that problem.

### 9.9 Results (blank)

| Run | payments created | SUCCEEDED | 409 `payment_in_progress` | 409 `order_already_paid` | vendor `charges` |
|---|---|---|---|---|---|
|  |  |  |  |  |  |

---

## 10. Summary of decisions and where they are defended

| Comparison | PREDICTED verdict for this project | Flips when | Defended in |
|---|---|---|---|
| CMP-01 simulators, sandbox, contract tests | simulators for failure policy, contract tests for adapter drift, sandbox as pre-release smoke | a real provider shows a behaviour no simulator models | [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), ADR-005 |
| CMP-02 Strategy, if/else, rules engine | Strategy at this size; if/else for one provider; rules only for non-engineer changes | one provider forever, or weekly rule changes by operations | ADR-003, ADR-015 |
| CMP-03 own bus, Spring publisher, broker | own bus for fast local listeners; broker for durable or slow or remote reactions | a listener becomes slow or must survive a crash | ADR-008 |
| CMP-04 own registry, database key, Redis | own registry in the lab; database unique key as the authority in a deployment | more than one instance, or restart must not forget | ADR-011, ADR-001 |
| CMP-05 webhook, polling, bounded wait | webhook plus reconciliation primary; client polling for UX; `waitMs` small and sparing | a provider without callbacks, or long confirmations | ADR-014, ADR-012 |
| CMP-06 retry and breaker, deliberate rule | no retry of charges; retry for idempotent reads and refunds; breaker as a NOT_PROCESSED source | a provider guarantees idempotency by reference and the contract proves it | ADR-013 |
| CMP-07 legacy, refactored | refactored better on every correctness criterion; legacy only for disposable prototypes | a one-provider prototype | ADR-015 |
| CMP-08 monitor, constraint, version | monitor for one process; constraint or version for several | a second instance | ADR-011 |

Every verdict above is a prediction. None may be quoted as a result until a person has run the scenarios, filled the blank tables and compared them with the PREDICTED lines.
