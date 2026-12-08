# 09 - Scenarios (S05-01 .. S05-12)

Status: GENERATED / NOT EXECUTED. Nothing in this document was compiled or run: no Maven, no JVM, no curl, no script, no scenario. Every number below is labelled PREDICTED (derived from stated assumptions and from reading the scripts and the code), ILLUSTRATIVE (a worked example) or ESTIMATE. Measured-result tables are blank on purpose.
Commands that depend on macOS, JDK output formats, Maven resolution, or Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 behaviour are marked "verify on the Mac" and tied to a check id in [17-VERIFICATION.md](17-VERIFICATION.md) (check ids C-01 .. C-20). Defects found by reading are listed in [17-VERIFICATION.md](17-VERIFICATION.md) and cited here as "17 section 8 item N".
All data is fictional (the shop, the providers CardCo, UpiNet, Walletly, ZenPay, the tokens `tok_card_ok_001`, the UPI addresses, the orders O1, O2, O3). Every provider is a simulator inside the application. No command in this document carries a secret: the webhook secret and the admin token live in `.run/webhook-secret` and `.run/admin-token` (mode 600), reach the JVM only through environment variables, reach `curl` only through `-K -` stdin and reach the lab `Cli` only through `--secret-file`.

Related documents: [08-RUNBOOK.md](08-RUNBOOK.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [05-NOTES.md](05-NOTES.md), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md), [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md).

## 1. How the scenarios are built

Every scenario is a self-contained bash script `scenarios/S05-NN.sh` (bash 3.2 compatible, run as `bash scenarios/S05-NN.sh` or `bash scripts/run-scenario.sh S05-NN`, working directory `week-05`). It drives a bounded workload on loopback (port 20501 only), prints evidence, evaluates assertions printed as `PASS` or `FAIL`, and ends with
`scenario_result=PASS|FAIL assertions=N failed=M` (exit 0 for PASS, non-zero for FAIL). The assertion helpers live in `scripts/lib.sh`: `assert_eq`, `assert_ne`, `assert_ge`, `assert_le`, `assert_lt`, `assert_contains`, `assert_not_contains`, `finish_assertions`. One rule matters for reading a FAIL: an EMPTY actual value is always a failure ("no value extracted"), so a scenario can never pass because both sides are empty.
Output is kept in `.run/results/S05-NN-<timestamp>.txt` (`result_file`); `run-scenario.sh` also keeps `.run/results/last-S05-NN.txt`. Each script puts its cleanup trap INSIDE the `tee` group, so the trap that restores the default runtime runs in the same shell that restarted it.
A PASS means "the scripted assertions held on that run on that machine"; it is never a performance claim. Assertions are correctness and safety properties (exact status and error codes, vendor ledger counters, state names, bounded waits with generous slack). Elapsed times are printed as `REPORT` lines, never asserted against a performance limit; the only timing assertions are lower or upper bounds that follow from a simulated delay (1000 ms at least for a 1500 ms UPI confirmation, under 2500 ms for a 300 ms guard).

Two facts shape every assertion. First, the truth about money is the VENDOR ledger, not the HTTP answer: scenarios read `charges`, `uniqueMerchantRefs` and `refundedTotal` from `GET /lab/vendors` (helper `vendor_stat`), because a gateway can answer 201 while the vendor charged twice. Second, every state-changing scenario calls `POST /lab/reset` (helper `lab_reset`) first, so payment ids restart at `PAY-000001`, idempotency keys, vendor ledgers and modes, metrics, bus counters, listener memory, the faulty flag and the routing mode `BY_METHOD` are cleared; the three providers enabled at start do not change.

The scenarios fall into three kinds, which decides what you must do before a single run (`bash scripts/run-scenario.sh all` prepares each one itself: it stops what runs, starts `bash scripts/start.sh --lab`, runs the scenario and goes on after a failure):

| Kind | Scenarios | Behaviour | Exit 2 (precondition not met) |
|---|---|---|---|
| dependent (default runtime, lab, refactored engine) | S05-03, S05-07, S05-08, S05-09, S05-10, S05-11, S05-12 | use the application that is ALREADY running (`bash scripts/start.sh --lab`) and restart nothing | application not running or not answering within 10 s, lab off, engine not `refactored`; S05-11 also when `mvn` is missing; S05-12 also when `.run/webhook-secret`, `.run/admin-token` or `.run/logs/app.log` is missing or empty |
| part dependent, part restarting | S05-02, S05-04 | part A uses the running default runtime, part B restarts with `--providers cardco,upinet,walletly,zenpay` and the EXIT trap restores the default (`restore_default_runtime`, which is `bash scripts/start.sh --lab`); when no restart happened yet, the trap calls `lab_reset` so a failure in part A cannot leave routing on `LOWEST_FEE` or cardco DOWN | the dependent rules above; S05-02 also when zenpay is already enabled |
| self-restarting | S05-01, S05-05, S05-06 | stop and start the runtime themselves (S05-01: default then zenpay; S05-05: `--timeout-ms 300`; S05-06: default then `--engine legacy --lab`) and restore the default at the end, also on failure or Ctrl-C | none (they need no running application) |

Exit status 2 means "nothing was asserted": `run-scenario.sh` prints a hint, and `all` lists the scenario as FAIL with the note `(exit 2: precondition missing)`. A missing `java`, `mvn` or `curl` exits 1 through `need_cmd` (17 section 8 item 22). No Week 05 scenario uses the SKIPPED convention (`skip_scenario` exists in `lib.sh` and is called by none of the twelve): `all` therefore predicts `skipped=0`.

The failure-first workflow used by the scenarios (spec 7A.A):

```mermaid
flowchart LR
    A["Known state: orders O1=99900, O2=250000, O3=4950 (INR minor units), no payments, fixture re-created by a restart or POST /lab/reset"] --> B["Baseline: the correct default behaviour for the request"]
    B --> C["Fault injection: duplicate burst, vendor DOWN, late or never-recorded charge, slow or lost UPI callback, forged webhook, bad refund, bad input, coupled legacy engine"]
    C --> D["Observation: HTTP status and error code, vendor ledger from GET /lab/vendors, GET /lab/stats (flat), event history, lab Cli key=value lines"]
    D --> E["Hypotheses and the evidence that separates them"]
    E --> F["Root cause, fix, retest under the same workload"]
    F --> G["Rollback and cleanup: POST /lab/reset, default runtime restored, optional reset.sh --yes"]
```

The system under test (simulated infrastructure on one laptop, everything on 127.0.0.1:20501, one process, no database, no Docker):

```mermaid
flowchart LR
    L["curl and lab Cli (simulated shopper, merchant, provider callbacks)"] --> W["api: filters (request id, no-store, stats, body limit), controllers, ApiExceptionHandler"]
    W --> F["PaymentFacade seam: PaymentService (refactored) or LegacyPaymentProcessor (coupled baseline, lab only)"]
    F --> R["RoutingStrategy (BY_METHOD, FAILOVER, LOWEST_FEE) over ProviderRegistry"]
    R --> D["Metered(TimeoutGuard(adapter)) per provider (SIMULATED providers)"]
    D --> V["VendorSimulators: CardCoClient, UpiNetGateway, WalletlyApi, ZenPayClient (in-process adaptees, own APIs)"]
    V -->|"UpiNet confirmation after 200 or 1500 ms: WebhookEmitter"| E["InProcessWebhookEmitter signs and calls facade.webhook"]
    E --> F
    F --> B["PaymentEventBus: AuditTrailListener, ReceiptListener, CounterListener, FaultyListener (lab)"]
    A["lab endpoints /lab/** (lab mode, loopback, no token)"] --> F
```

Index (assertion counts were recounted by reading the `assert_*` lines of each script and agree with the script headers: 11 + 18 + 15 + 15 + 20 + 11 + 16 + 15 + 18 + 15 + 17 + 19 = 190; there is no conditional assertion):

| ID | Title | Script | Fault or flawed baseline | Corrected or control | Kind | Asserted | Duration (ESTIMATE) |
|---|---|---|---|---|---|---|---|
| S05-01 | Add a provider without changing the orchestration | `scenarios/S05-01.sh` | zenpay hint while zenpay is not enabled | one blueprint class plus one name in a list; core scan finds no provider name | self-restarting | 11 | 1 to 3 min |
| S05-02 | Strategy: payment method handlers, routing and fee strategies | `scenarios/S05-02.sh` | invalid instruments, routing modes | MethodHandler, FeePolicy, RoutingStrategy switched at run time | part dependent | 18 | 1 to 2 min |
| S05-03 | Duplicate payment produces one charge | `scenarios/S05-03.sh` | 20 concurrent requests, same key and different keys | atomic idempotency claim plus order guard | dependent | 15 | 10 to 30 s |
| S05-04 | Provider failure: fail fast, or fail over only when nothing was charged | `scenarios/S05-04.sh` | cardco DOWN, late card, declined card | failover only on NOT_PROCESSED | part dependent | 15 | 1 to 2 min |
| S05-05 | Provider timeout: explicit unknown state and reconciliation | `scenarios/S05-05.sh` | late and never-recorded charge with a 300 ms guard | UNKNOWN state, replay, order guard, reconcile | self-restarting | 20 | 1 to 2 min |
| S05-06 | Coupled baseline versus refactor | `scenarios/S05-06.sh` | the legacy engine (flawed on purpose) | the refactored engine behind the same seam | self-restarting | 11 | 2 to 4 min |
| S05-07 | Synchronous versus asynchronous confirmation | `scenarios/S05-07.sh` | slow, lost and failed UPI callbacks | 202 PENDING, bounded `waitMs`, reconciliation | dependent | 16 | 15 to 30 s |
| S05-08 | Invalid refunds are rejected | `scenarios/S05-08.sh` | refund of unpaid, zero, excessive, repeated amounts | aggregate rules plus idempotent refund claim | dependent | 15 | 5 to 15 s |
| S05-09 | The state machine and webhook safety | `scenarios/S05-09.sh` | duplicate, late, forged, misrouted callbacks | State pattern, HMAC, event-id dedupe | dependent | 18 | 15 to 30 s |
| S05-10 | Observer: listeners observe, never break the payment | `scenarios/S05-10.sh` | a listener that throws on every event | failure isolation at the bus, one receipt per payment | dependent | 15 | 10 to 25 s |
| S05-11 | Every pattern has code and a test | `scenarios/S05-11.sh` | catalogue drift | `GET /lab/patterns` plus `ArchitectureRulesTest` | dependent | 17 | 30 s to 2 min |
| S05-12 | Input hardening and secrets | `scenarios/S05-12.sh` | twelve bad inputs, secret leakage search | one error body, no echo, secrets nowhere | dependent | 19 | about 10 s |

Recommended order for a first run on the Mac (verify on the Mac): `bash scripts/start.sh --lab`, then the dependent scenarios in cheap-first order S05-12, S05-03, S05-08, S05-09, S05-10, S05-07, S05-11, then the part-dependent S05-02 and S05-04 (they restart the runtime for part B), then the self-restarting S05-01, S05-05, S05-06 (each ends in the default mode), then `bash scripts/run-scenario.sh all` for the full table. Run ONE scenario at a time: they share port 20501, the in-memory state and `.run/`. Expected total for `all` (ESTIMATE): 10 to 20 minutes after the first Maven build; the restarts (about 5 to 15 s each, 60 s limit) dominate.

Reading the result tables: `bash scripts/run-scenario.sh all` ends with `passed=N failed=M skipped=K total=12`. PREDICTED (UNVERIFIED until run): `passed=12 failed=0 skipped=0 total=12`. The prediction would be wrong if the build fails (C-01), if a Spring Boot 4 behaviour differs (C-02, C-03, C-12, C-15, C-17), or if a simulated delay exceeds its generous bound on a loaded machine (C-13).

## 2. S05-01 Add a provider without changing the orchestration

### 2.1 Purpose and business impact

The shop wants a fourth provider (ZenPay, flat INR 10 per card payment, cheaper than CardCo's 2 percent on INR 999). In a gateway built on if/else a new vendor means edits inside the payment method (and a new chance to break CardCo, UpiNet and Walletly). With the Factory plus registry plus Adapter design the new provider is one blueprint class and one name in a configuration list. The scenario proves it from the outside: the provider is visible only when enabled, it takes a real payment, and a static text scan finds no provider name and no vendor import in the `core` package.
Proves: Open/Closed Principle, Dependency Inversion (core depends on `ChargePort`, `RefundPort`, `StatusPort`), the Factory (`ProviderFactory`, `ProviderBlueprint`) and the registry (`ProviderRegistry`) made visible through `GET /api/v1/providers`.

### 2.2 How to run

```bash
# working directory: week-05 (quote the path if it contains a space)
bash scripts/run-scenario.sh S05-01        # self-restarting: needs no running application
bash scenarios/S05-01.sh                   # the same, directly
```

Prerequisites: Java 21, Maven (the first build downloads dependencies), `curl`, port 20501 free. The scenario restarts the application twice and restores the default runtime in its EXIT trap (the `RESTARTED` flag is set before the first restart, so the trap always restores).

### 2.3 Steps

1. `restart_runtime --lab` (default providers), `refresh_urls`, `lab_reset`.
2. `GET /api/v1/providers`; the number of `"name"` occurrences is counted with `grep -o`. `POST /api/v1/payments` for O1 (99900), CARD, `tok_card_ok_001`, with `"provider":"zenpay"`.
3. `restart_runtime --lab --providers cardco,upinet,walletly,zenpay` (only the configuration changed, no code), `lab_reset`, `GET /api/v1/providers`, the same payment with a new idempotency key, then `vendor_stat zenpay charges` (from `GET /lab/vendors`).
4. `run_tool changecost --root .` (the lab `Cli`, JDK classes only): a static scan of `src/main/java/com/senior/payplay` that prints `core_provider_mentions` and `core_vendor_imports` among other keys.

### 2.4 Fixed assertions (11, from the script)

| # | Assertion | Expected (PREDICTED) |
|---|---|---|
| 1 | default runtime: the provider list has 3 names | `3` |
| 2 | default runtime: a zenpay hint answers 400 | `400` |
| 3 | default runtime: error code of the zenpay hint | `unsupported_provider` |
| 4 | zenpay enabled: the provider list has 4 names | `4` |
| 5 | zenpay enabled: zenpay is in the provider list (`"zenpay"` found) | match |
| 6 | zenpay enabled: the payment answers 201 | `201` |
| 7 | zenpay enabled: payment status | `SUCCEEDED` |
| 8 | zenpay enabled: payment provider | `zenpay` |
| 9 | zenpay enabled: the zenpay vendor ledger shows 1 charge | `1` |
| 10 | changecost: the core mentions no provider name (`core_provider_mentions`) | `0` |
| 11 | changecost: the core imports nothing from `provider.vendor` (`core_vendor_imports`) | `0` |

### 2.5 PREDICTED outcome

Default runtime: the registry lists `cardco`, `upinet`, `walletly` (ascending by name). The hint `zenpay` is rejected 400 `unsupported_provider` during validation, before any idempotency claim, payment or vendor call (order of checks in `PaymentService.pay`: provider hint registered comes after order, currency, amount, method and instrument checks). After the restart four names are listed; the hinted payment is routed to zenpay alone (a hint always routes to that provider alone in every mode), the ZenPay vendor approves at once (`tok_card_ok_001` matches the shared card grammar), so the answer is 201 SUCCEEDED with `provider` `zenpay`, and the zenpay ledger holds `charges` 1. The scan prints `core_provider_mentions=0` and `core_vendor_imports=0` because the core only knows the ports; `ArchitectureRulesTest` enforces the same rule on every build (see [10-TESTING.md](10-TESTING.md)).
Timing (ESTIMATE): three application starts (default, zenpay, restore) of about 5 to 15 s each plus a first Maven build when `target/` is missing.

### 2.6 What a failure would mean

| Observed | Meaning | Evidence |
|---|---|---|
| 3 names with zenpay enabled | `start.sh` did not pass `--providers` | `.run/providers`, `bash scripts/health.sh` prints `providers=` |
| 422 `provider_not_capable` | the ZenPay blueprint does not declare CARD | `GET /api/v1/providers` shows `methods` of zenpay |
| `core_provider_mentions` above 0 | a provider name leaked into `core` (vendor knowledge in the orchestration) | the scan counts the words cardco, upinet, walletly, zenpay case-insensitively under `core/`; `grep -ril cardco src/main/java/com/senior/payplay/core` names the file |
| zenpay `charges` 0 with SUCCEEDED | the payment went to another provider: the hint was not honoured by routing | `provider` field of the answer; `RoutingStrategiesTest.aProviderHintWinsInEveryModeAndIsAlone` |
| the first `restart_runtime` fails | a build or startup problem, not a design problem | `.run/logs/app.log`, checks C-01, C-03, C-17 |

### 2.7 Pattern or principle proven, fix, rollback

Factory plus registry (ADR-004), Adapter (one `ZenPayAdapter` over the incompatible `ZenPayClient` API), Open/Closed and Dependency Inversion (ADR-010). Fix when it fails: keep provider-specific code in one adapter plus one blueprint per provider, let the core depend on the three ports only, and select providers by configuration name through the factory. Rollback: `bash scripts/start.sh --lab` (the default runtime without zenpay); the trap does this. Cleanup: `bash scripts/reset.sh --yes` removes `.run/` (it stops the application first).
Production adaptation: register providers through a plugin or service-loader mechanism with a contract test every adapter must pass (the repository has it: `ProviderContractTest`), enable a new provider per merchant or per percentage of traffic, keep the vendor SDK dependency inside the adapter module.

### 2.8 Results (blank)

| Field | Value |
|---|---|
| Date and machine | |
| `scenario_result` line | |
| Assertions passed / failed | |
| Default provider names observed | |
| zenpay charges observed | |
| `core_provider_mentions`, `core_vendor_imports`, `core_lines`, `legacy_lines` observed (REPORT) | |
| Notes | |

## 3. S05-02 Strategy: payment method handlers, routing and fee strategies

### 3.1 Purpose and business impact

A shop that sells with cards, UPI and wallets needs three input grammars, three fee policies and, as soon as a second card provider exists, a rule for which provider gets the payment (first by name, cheapest, or the next one when the first is down). Written as nested if/else these rules grow into one unreadable method. As Strategy objects (`MethodHandler`, `FeePolicy`, `RoutingStrategy`) each rule is small, testable and replaceable at run time: operations switch the routing mode without a deploy (`POST /lab/config?routing=`).
Proves: Strategy in three places (method handlers in `core.method`, fee policies `FlatFee` and `PercentFee`, routing strategies `ByMethodRouting`, `FailoverRouting`, `LowestFeeRouting` behind `SwitchableRouting`), Single Responsibility, Open/Closed, Protected Variations.

### 3.2 How to run

```bash
# working directory: week-05
bash scripts/start.sh --lab                 # default providers WITHOUT zenpay
bash scripts/run-scenario.sh S05-02         # part B restarts with zenpay and restores the default at the end
```

Prerequisites: the default runtime with lab endpoints, Java 21 (lab tools), `curl`. Exit 2 when the application is not reachable, lab mode is off, the engine is not refactored, or zenpay is already enabled (`.run/providers`).

### 3.3 Steps

Part A (default providers): for each of three payments `lab_reset` then pay O1 once: CARD `tok_card_ok_001`; UPI `ok001@payplay` with `waitMs=3000` (`pay_wait`); WALLET `wal_ok_001`. Then three invalid instruments (`not-a-card` for CARD, `not-a-upi-address` for UPI, `x` for WALLET) and `probe_provider LOWEST_FEE` (reset, switch the routing mode, pay O1 by card, print the provider).
Part B: `restart_runtime --lab --providers cardco,upinet,walletly,zenpay`, then `probe_provider` five times: `LOWEST_FEE`; `BY_METHOD`; `LOWEST_FEE` with hint `cardco`; `BY_METHOD` with hint `zenpay`; `FAILOVER` with hint `zenpay`. Every probe resets first, so the order guard of O1 never interferes (the probes use idempotency keys 7 to 12).

### 3.4 Fixed assertions (18, from the script)

| # | Assertion | Expected (PREDICTED) |
|---|---|---|
| 1-3 | CARD, UPI (waitMs=3000), WALLET each answer `201 SUCCEEDED` | `201 SUCCEEDED` x 3 |
| 4-6 | routed to cardco, upinet, walletly | `cardco`, `upinet`, `walletly` |
| 7-9 | fees (integer arithmetic, rounded down): CARD 2 percent of 99900, UPI flat 0, WALLET 1 percent of 99900 | `1998`, `0`, `999` |
| 10-12 | invalid CARD, UPI, WALLET instrument | `400 invalid_instrument` x 3 |
| 13 | LOWEST_FEE with zenpay not enabled still picks | `cardco` |
| 14 | LOWEST_FEE with zenpay enabled picks (flat 1000 beats 1998) | `zenpay` |
| 15 | BY_METHOD picks the first capable provider by name | `cardco` |
| 16 | hint cardco wins in LOWEST_FEE | `cardco` |
| 17 | hint zenpay wins in BY_METHOD | `zenpay` |
| 18 | hint zenpay wins in FAILOVER | `zenpay` |

### 3.5 PREDICTED outcome

Fees on O1 (99900): CardCo `PercentFee(200)` gives 99900 * 200 / 10000 = 1998; Walletly `PercentFee(100)` gives 999; UpiNet `FlatFee(0)` gives 0; ZenPay `FlatFee(1000)`. UPI is asynchronous: `collect` answers ACCEPTED_PENDING at once, the confirmation arrives after about 200 ms through the in-process webhook emitter, and `waitMs=3000` holds the request until the payment is SUCCEEDED, so the answer is 201 (without the wait it would be 202 PENDING; S05-07). The instrument grammar is checked in validation before any provider is called: a bad instrument is 400 `invalid_instrument` and nothing is created. With zenpay enabled the CARD candidates ascending by name are cardco and zenpay; `LOWEST_FEE` compares `feeFor(99900)` (1998 versus 1000) and picks zenpay; `BY_METHOD` takes the first capable provider by name (cardco) even though zenpay is cheaper; a hint routes to that provider alone whatever the mode. Duration (ESTIMATE): one start plus a restore, short requests; the UPI wait is about 0.3 s.

### 3.6 What a failure would mean

| Observed | Meaning |
|---|---|
| a wrong fee | the blueprint names the wrong `FeePolicy` or the arithmetic is not integer rounded down (`FeePolicyTest`) |
| 202 PENDING for the UPI payment | `waitMs` was ignored or the confirmation (webhook emitter) did not arrive: read `webhooks.rejected` and `webhooks.applied` with `curl -sS 'http://127.0.0.1:20501/lab/stats?format=flat'` (and see S05-09) |
| LOWEST_FEE chooses cardco with zenpay enabled | the strategy compares the wrong amount or ignores the registry |
| a hint loses in one mode | that strategy forgot the hint rule (`RoutingStrategiesTest.aProviderHintWinsInEveryModeAndIsAlone`) |
| `invalid_instrument` missing | a `MethodHandler` accepts a grammar that is too wide (`MethodHandlersTest`) |

### 3.7 Pattern or principle proven, fix, rollback

Strategy (ADR-003), Open/Closed (a new fee schedule is a new class, not an edit), Single Responsibility (the orchestration never contains the rules). Fix: one small class per rule behind an interface, a registry the strategy asks, and a switch that replaces the strategy object (not an `if` inside the orchestration). Rollback: `bash scripts/start.sh --lab`; `POST /lab/reset` puts the routing mode back to BY_METHOD. The EXIT trap restores the default runtime after part B (and runs `lab_reset` when only part A ran).
Production adaptation: drive the routing mode from a feature flag per merchant, add success rate and latency to the routing inputs, keep every strategy covered by a table-driven test so that a new fee schedule cannot silently change money.

### 3.8 Results (blank)

| Field | Value |
|---|---|
| Date and machine | |
| `scenario_result` line | |
| Fees observed (CARD, UPI, WALLET) | |
| Providers observed per routing probe (A, B-LOWEST_FEE, B-BY_METHOD, three hints) | |
| UPI elapsed with waitMs=3000 (REPORT) | |

## 4. S05-03 Duplicate payment produces one charge

### 4.1 Purpose and business impact

A shopper double-clicks "Pay", a mobile client retries after a lost response, two browser tabs pay the same order. Each arrives as several requests within milliseconds. If each is a new payment the shopper is charged twice and support refunds by hand. Two guards stop it: the Idempotency-Key (the same request is answered again, never executed again) and the order-level guard (a different request for an order that is already paid or being paid is refused). The scenario fires 20 truly concurrent requests of each kind (all released together by a latch inside `Cli duplicates`) and counts the charges at the VENDOR.
Proves: `IdempotencyRegistry` (Pure Fabrication, atomic claim), the per-order lock in `PaymentService` (never held across the provider call), vendor idempotency by merchantRef as the last line of defence, Information Expert (the payment aggregate owns its status).

### 4.2 How to run

```bash
# working directory: week-05
bash scripts/start.sh --lab
bash scripts/run-scenario.sh S05-03
```

Prerequisites: default runtime with lab endpoints, Java 21 (the `Cli` runs from `target/classes`), `curl`. Exit 2 when not reachable, lab off or engine not refactored.

### 4.3 Steps

1. `lab_reset`; `run_tool duplicates --base $BASE_URL --order O1 --count 20 --mode same-key --method CARD --instrument tok_card_ok_001`; created = `created_201` + `accepted_202`; `vendor_stat cardco charges`.
2. `lab_reset`; the same with `--mode different-keys`; `GET /api/v1/payments?orderId=O1` and count `"status":"SUCCEEDED"`; `vendor_stat cardco charges`.
3. `lab_reset`; one key: `pay` (expect 201), `pay` again with the same key and body (expect 200 and header `Idempotent-Replay: true`), then the same key with order O2 and amount 250000 (expect 422).

### 4.4 Fixed assertions (15, from the script)

| # | Assertion | Expected (PREDICTED) |
|---|---|---|
| 1 | same key: exactly 1 request created the payment (`created_201` + `accepted_202`) | `1` |
| 2 | same key: requests answered as replay (`replay_200`) | `19` |
| 3 | same key: no other status (`other`) | `0` |
| 4 | same key: one distinct payment id (`distinct_payment_ids`) | `1` |
| 5 | same key: the vendor charged once (cardco `charges`) | `1` |
| 6 | different keys: exactly 1 request created a payment | `1` |
| 7 | different keys: requests refused with 409 (`conflict_409`) | `19` |
| 8 | different keys: SUCCEEDED payments for O1 | `1` |
| 9 | different keys: the vendor charged once | `1` |
| 10 | sequential: the first request answers | `201` |
| 11 | sequential: the replay answers | `200` |
| 12 | sequential: the replay carries `Idempotent-Replay: true` | header matches |
| 13 | sequential: the replay returns the same payment id | equal ids |
| 14 | key reuse with another order and amount answers | `422` |
| 15 | key reuse: error code | `idempotency_key_reused` |

### 4.5 PREDICTED outcome

Same key: the claim (scope `pay`, key, fingerprint = SHA-256 hex of `orderId|amount|currency|method|instrument|providerHint`) is atomic, so one request creates and charges; the other 19 wait for the creator (at most `payplay.idempotency.wait-ms`, default 3000, longer than a card payment) and answer 200 with the same payment id (`distinct_payment_ids=1`); cardco `charges=1`. Different keys: one request wins the order guard and creates the payment (201 final for a card); the others get 409 `payment_in_progress` while the winner works and 409 `order_already_paid` afterwards, nothing is created for them (`conflict_409=19`), cardco `charges=1`. Which of the two 409 codes each loser sees is timing dependent and NOT asserted (only the status 409 count). Key reuse: validation precedes the claim, so changing only the amount would be 422 `amount_mismatch`; order O2 with its own total passes validation and then fails the fingerprint comparison, 422 `idempotency_key_reused`. Duration (ESTIMATE): 10 to 30 s (the first `run_tool` builds the lab classes when `target/` is stale).
Would be wrong when: a loaded machine delays the creator past the 3000 ms wait (503 `request_in_progress` lands in `other`, assertion 3 fails; this is a correct protective behaviour, not a double charge).

### 4.6 What a failure would mean

| Observed | Meaning | Evidence |
|---|---|---|
| charges above 1 with `replay_200` below 19 | the claim is not atomic (check-then-act race in `IdempotencyRegistry`) | `IdempotencyRegistryTest.thirtyTwoThreadClaimRaceGivesExactlyOneFreshClaim`, `IdempotencyTest.thirtyTwoConcurrentRequestsWithTheSameKeyChargeOnce` |
| charges 1 but `other` above 0 with 503 | `payplay.idempotency.wait-ms` is shorter than the payment | `GET /lab/config` shows `idempotencyWaitMs` |
| `created_201` above 1 in the different-keys run | the per-order lock does not cover check and creation together | `OrderGuardTest.concurrentRequestsWithDifferentKeysLetExactlyOnePaymentProceed` |
| 409 count below 19 with a second SUCCEEDED payment | the double charge this scenario exists to catch | list `GET /api/v1/payments?orderId=O1` |

### 4.7 Pattern or principle proven, fix, rollback

Pure Fabrication (the registry), GRASP Information Expert, defence in depth (gateway claim, order guard, vendor merchantRef idempotency; ADR-011). Fix: atomic claim (putIfAbsent) before any side effect, a per-order lock around check-and-create (never around the provider call), idempotency in the vendor call as the last line of defence (merchantRef = payment id). Rollback: none needed (memory only); `POST /lab/reset` or `bash scripts/seed.sh`. Known limits: the registry has no expiry or size bound and is per instance (17 section 8 items 1 and 7).
Production adaptation: store keys durably with expiry (a unique constraint), scope keys per merchant and endpoint, return the original response for a replay, and run the same burst against a staging environment with real providers in the pipeline.

### 4.8 Results (blank)

| Field | Value |
|---|---|
| Date and machine | |
| `scenario_result` line | |
| same-key burst: created, replay, other, distinct ids, charges | |
| different-keys burst: created, conflict, SUCCEEDED count, charges | |
| `elapsed_ms` of both bursts (REPORT) | |

## 5. S05-04 Provider failure: fail fast, or fail over only when nothing was charged

### 5.1 Purpose and business impact

A card provider goes down during a sale. With one card provider every card payment fails (acceptable if it fails fast and honestly). With a second provider the gateway can fail over, BUT only when the first provider certainly did nothing (outcome NOT_PROCESSED). If the first provider timed out it may have charged: trying the second risks a double charge. A declined card is a business answer, not a failure: it is never retried elsewhere. The scenario shows all three situations and reads the vendor ledgers.
Proves: the five-outcome vocabulary of `ProviderResult` (APPROVED, DECLINED, ACCEPTED_PENDING, NOT_PROCESSED, UNKNOWN), `FailoverRouting` as a Strategy, the Adapter translating each vendor's own failure style, and why a blind retry of a charge is dangerous (ADR-013).

### 5.2 How to run

```bash
# working directory: week-05
bash scripts/start.sh --lab
bash scripts/run-scenario.sh S05-04      # part B restarts with zenpay; the EXIT trap restores the default
```

Exit 2 when not reachable, lab off or engine not refactored (zenpay may or may not be enabled at the start: part A only needs the default routing).

### 5.3 Steps

Part A: `lab_reset`; `vendor_mode cardco DOWN` (`POST /lab/vendors/cardco/mode?mode=DOWN`); pay O1 CARD `tok_card_ok_001` with routing BY_METHOD (one candidate); `vendor_stat cardco charges`.
Part B: `restart_runtime --lab --providers cardco,upinet,walletly,zenpay`. For each case: `lab_reset`, `set_routing FAILOVER` (candidates cardco then zenpay), then B1 cardco DOWN with `tok_card_ok_001`; B2 `tok_card_late_001` (CardCo records the charge immediately and answers after 1500 ms, the 800 ms guard answers first); B3 `tok_card_decline_001`. Counters: `vendor_stat cardco|zenpay charges` and `bus_count payment.failover` (flat key `bus.byType.payment.failover` of `GET /lab/stats?format=flat`, 0 when never published). The scenario reads the event bus counter, not the audit trail itself, because `AuditTrailListener` has no HTTP endpoint (the brief's wording "audit trail" is covered by the counter that the same event stream feeds).

### 5.4 Fixed assertions (15, from the script)

| # | Assertion | Expected (PREDICTED) |
|---|---|---|
| 1 | A: cardco down, no second provider | `201 FAILED` |
| 2 | A: the payment carries the vendor's failure code (not `null`) | `provider_down` (not asserted by value, only `!= null`) |
| 3 | A: nothing was charged at cardco | `0` |
| 4 | B1: cardco down, FAILOVER | `201 SUCCEEDED` |
| 5 | B1: the payment was completed by | `zenpay` |
| 6 | B1: cardco `charges` | `0` |
| 7 | B1: zenpay `charges` | `1` |
| 8 | B1: `payment.failover` events | at least `1` (predicted exactly 1) |
| 9 | B2: late card | `202 UNKNOWN` |
| 10 | B2: NO failover after a timeout: zenpay `charges` | `0` |
| 11 | B2: the charge exists at cardco although the gateway does not know | `1` |
| 12 | B2: `payment.failover` events | `0` |
| 13 | B3: declined card | `201 DECLINED` |
| 14 | B3: a decline never fails over: zenpay `charges` | `0` |
| 15 | B3: `payment.failover` events | `0` |

### 5.5 PREDICTED outcome

A: the DOWN vendor throws its own connection exception before recording anything; the adapter translates it to NOT_PROCESSED `provider_down`; there is no second candidate, so `PROVIDER_FAILURE` moves the payment CREATED or PENDING to FAILED at once with the vendor's code: 201 FAILED, cardco `charges=0`. B1: cardco NOT_PROCESSED, the next candidate by name is zenpay, one `payment.failover` event is published, zenpay approves: 201 SUCCEEDED on zenpay, cardco 0 and zenpay 1 charges. The fee shown in the payment is the first candidate's fee at creation (documented simplification, brief section 3.3). B2: the late card is recorded at CardCo before it sleeps, the guard returns UNKNOWN `provider_timeout` after about 800 ms, the payment is UNKNOWN (202) and the code NEVER fails over: zenpay 0, cardco 1; the charge exists that the gateway does not yet know about (S05-05 resolves it). B3: DECLINED (`insufficient_funds`) is a final business answer: 201 DECLINED, zenpay untouched.
Timing (ESTIMATE): one restart; the late request takes about 0.8 s.

### 5.6 What a failure would mean

| Observed | Meaning |
|---|---|
| zenpay `charges` 1 in B2 | the failover rule treats UNKNOWN like NOT_PROCESSED: the double-charge defect (`FailoverTest.anUnknownOutcomeNeverFailsOver`) |
| FAILED in B1 | routing is not FAILOVER or zenpay is not enabled: `curl -sS http://127.0.0.1:20501/lab/config` shows `routing` and `providersEnabled` |
| cardco `charges` 0 in B2 | the late vendor does not record before sleeping (the interrupt then loses the charge): `CardCoClientTest.lateRecordsTheChargeBeforeSleepingSoALaterQueryFindsIt` |
| failover events above 0 in B3 | a decline is mistaken for a failure (`FailoverTest.aDeclineNeverFailsOver`) |
| part A answers 500 or 502 | an exception escaped the adapter: the translation of the vendor's own exception is missing |

### 5.7 Pattern or principle proven, fix, rollback

Strategy (`FailoverRouting`), Adapter (vendor failure vocabulary to port vocabulary), Liskov (every adapter honours the same outcome contract, proved by `ProviderContractTest`), ADR-013. Fix: classify provider outcomes, fail over on NOT_PROCESSED only, treat UNKNOWN as an explicit state resolved by reconciliation, make every vendor call idempotent by merchantRef. Rollback: `bash scripts/start.sh --lab`; `POST /lab/reset` sets every vendor UP and the routing mode to BY_METHOD (the trap calls `lab_reset` when no restart happened). Retry and circuit breaker are deliberately NOT built here (Week 12).
Production adaptation: health-based circuit breakers per provider, per-provider timeouts from measured latency, an alert on UNKNOWN payments older than a threshold, an automatic reconciliation job; never retry a charge without an idempotency key at the vendor.

### 5.8 Results (blank)

| Field | Value |
|---|---|
| Date and machine | |
| `scenario_result` line | |
| A: HTTP, status, failureCode, cardco charges | |
| B1: provider, cardco and zenpay charges, failover events | |
| B2: HTTP, status, cardco and zenpay charges, failover events | |
| B3: HTTP, status, zenpay charges, failover events | |

## 6. S05-05 Provider timeout: explicit unknown state and reconciliation

### 6.1 Purpose and business impact

The worst answer in payments is "I do not know". The provider is slow, the gateway gives up, and the money may or may not have moved. Treating the timeout as a failure invites the customer to pay again (a double charge: the legacy baseline of S05-06); treating it as a success ships goods that were never paid. PayPlay records an explicit UNKNOWN state, refuses a second payment of the order while it is unresolved, answers the client's retry with the same unknown state, and resolves it by asking the provider (reconciliation): the late charge becomes SUCCEEDED, the never-recorded one becomes FAILED. The scenario shows both outcomes and the admin token check.
Proves: the State pattern (`UnknownState`, trigger `PROVIDER_TIMEOUT`, then `RECONCILED_SUCCESS` or `RECONCILED_FAILURE`), the Decorator `TimeoutGuardProvider` (cancel with interrupt, UNKNOWN `provider_timeout`), idempotency replay, the order guard, reconciliation by `StatusPort.queryStatus`.

### 6.2 How to run

```bash
# working directory: week-05
bash scripts/run-scenario.sh S05-05        # self-restarting: start.sh --lab --timeout-ms 300, restores bash scripts/start.sh --lab
```

Prerequisites: Java 21, Maven, `curl`, port 20501 free. The admin token comes from `.run/admin-token` (generated by `start.sh`, delivered to curl through `-K -` stdin by `admin_reconcile`, never printed).

### 6.3 Steps

1. `restart_runtime --lab --timeout-ms 300`, `refresh_urls`.
2. Part 1 (the vendor records, then answers late): `lab_reset`; pay O1 CARD `tok_card_late_001` under key K (the answer time is `HTTP_TIME_MS`); `vendor_stat cardco charges`; the same request with the same key K; a new key for the same order; `admin_reconcile`; `GET /api/v1/payments/{id}`.
3. Part 2 (the vendor never records): `lab_reset`; pay O2 (250000) CARD `tok_card_timeout_001` (the vendor sleeps 5000 ms and records NOTHING); `admin_reconcile`; `GET` payment; `vendor_stat cardco charges`.
4. Part 3: `POST /api/v1/admin/reconcile` with `Content-Type: application/json` and an empty body (Content-Length 0, so the size and media type filters pass and the token check decides), no `X-Admin-Token`.

### 6.4 Fixed assertions (20, from the script)

| # | Assertion | Expected (PREDICTED) |
|---|---|---|
| 1 | late card: the request answers (created, not final) | `202` |
| 2 | late card: explicit status | `UNKNOWN` |
| 3 | late card: the answer arrives in under 2500 ms (timeout 300 ms; `assert_lt`) | about 300 ms |
| 4 | late card: the vendor holds charges | `1` |
| 5 | replay of the same key answers | `200` |
| 6 | replay: still | `UNKNOWN` |
| 7 | replay: vendor charges still | `1` |
| 8 | new key for the same order answers | `409` |
| 9 | new key: error code | `payment_in_progress` |
| 10 | reconcile answers | `200` |
| 11 | reconcile resolved the late charge to | `SUCCEEDED` |
| 12 | reconcile: `ledgerMismatches` is an empty list (regex `"ledgerMismatches" *: *\[ *\]`) | match |
| 13 | timeout card: | `202 UNKNOWN` |
| 14 | timeout card: no charge was recorded | `0` |
| 15 | timeout card: reconcile answers | `200` |
| 16 | timeout card: reconciled to | `FAILED` |
| 17 | timeout card: failureCode | `not_found_at_provider` |
| 18 | timeout card: vendor charges still | `0` |
| 19 | reconcile without a token answers | `401` |
| 20 | reconcile without a token: error code | `unauthorized` |

### 6.5 PREDICTED outcome

The late card is recorded by CardCo at once and answers after 1500 ms; the 300 ms guard cancels the wait (the vendor thread is interrupted) and the payment is UNKNOWN (202) after about 300 ms (asserted under 2500 ms for slack, check C-13). The charge exists (`charges=1`). The retry with the same key is a replay (200, current state UNKNOWN, `Idempotent-Replay: true`, still one charge); a new key for O1 is refused 409 `payment_in_progress` because the order guard treats PENDING, UNKNOWN and CREATED payments as in progress. Reconciliation (`min-age-ms` 0) asks the vendor: `queryStatus(PAY-000001)` answers APPROVED from the vendor's own ledger, the payment moves UNKNOWN to SUCCEEDED (`RECONCILED_SUCCESS`), and the ledger comparison finds gateway SUCCEEDED and vendor APPROVED, so `ledgerMismatches` is `[]`. The `timeout` card sleeps without recording: after the cancel nothing exists at the vendor, `queryStatus` answers NOT_PROCESSED (no record), and reconciliation moves the payment to FAILED with `failureCode` `not_found_at_provider`. Without the token the endpoint answers 401 `unauthorized` before doing anything (503 `admin_disabled` only when no token is configured, which `start.sh` never allows).
Duration (ESTIMATE): 1 to 2 minutes (one start plus the restore; the timed requests take about 0.3 s each).
Would be wrong when: the machine is so loaded that the guard's 300 ms window fires late (the 2500 ms bound has 2200 ms of slack) or the reconcile runs while the vendor is SLOW (then UNKNOWN stays and counts in `stillUnknown`; known defect 16 shows a false mismatch line for a degraded vendor, 17 section 8 item 16).

### 6.6 What a failure would mean

| Observed | Meaning |
|---|---|
| FAILED right after the first call | the timeout is mapped to failure: the legacy flaw |
| `charges` 0 for the late card | the vendor records after sleeping, so the interrupt loses the charge (`WalletlyApiTest.lateRecordsTheDebitBeforeSleeping`, `CardCoClientTest.lateRecords...`) |
| 201 for a second payment of O1 | the order guard ignores UNKNOWN (`OrderGuardTest.pendingUnknownAndCreatedPaymentsBlockWithPaymentInProgress`) |
| `resolved` 0 with `min-age-ms` above 0 | the payment is younger than the minimum age (`ReconciliationTest.onlyPaymentsOldEnoughAreExamined`) |
| 503 `admin_disabled` | `start.sh` did not pass the admin token to the JVM (check C-12) |
| `ledgerMismatches` not empty | names the payment whose gateway status and vendor ledger disagree |
| the retry (new key) accepted | `PaymentService` lets a new request pass for an unresolved order |

### 6.7 Pattern or principle proven, fix, rollback

State (ADR-007), Decorator (ADR-006), reconciliation (ADR-012), idempotency (ADR-011). Fix: model UNKNOWN as a first-class state, block new charges for the order while it exists, never retry blindly, resolve by querying the provider by merchant reference (an idempotent status query), then alert on payments stuck in UNKNOWN. Rollback: `bash scripts/start.sh --lab` (the default 800 ms timeout); the trap does it. Reconciliation is only run on demand (17 section 8 item 4) and the admin token is a single shared secret (17 section 8 item 10).
Production adaptation: run reconciliation on a schedule with backoff, compare against the provider's settlement files, page an operator when a payment stays UNKNOWN longer than the provider's documented processing window, keep the endpoint behind real authentication with per-operator identity.

### 6.8 Results (blank)

| Field | Value |
|---|---|
| Date and machine | |
| `scenario_result` line | |
| Late card: HTTP, status, elapsed ms, cardco charges | |
| Replay: HTTP, status, charges; new key: HTTP and error | |
| Reconcile report (`examined`, `resolved`, `stillUnknown`, `ledgerMismatches`) | |
| Timeout card: final status, failureCode, charges | |
| No-token reconcile: HTTP, error | |

## 7. S05-06 Coupled baseline versus refactor

### 7.1 Purpose and business impact

The old payment code is one class with `if (CARD) ... else if (UPI) ... else if (WALLET)`: it works on the happy path, so nobody dares to touch it. Its hidden costs show under stress: no idempotency (a double click charges twice), a timeout treated as a failure (the customer's retry charges again), no order guard, and every new provider is another branch inside the same method. The refactored engine implements the same `PaymentFacade` seam, so the SAME request sequence runs against both engines and the difference is measured at the vendor ledger. Same behaviour on the happy path, different behaviour where money is at risk.
Proves: the cost of coupling (what a change costs in each design, printed by `changecost`), the value of the seam (Dependency Inversion, Protected Variations), a characterisation approach to refactoring (same table on both engines), and why the baseline is kept lab-only (ADR-015). The legacy defects are the lesson, not bugs to fix (17 section 8 item 6).

### 7.2 How to run

```bash
# working directory: week-05
bash scripts/run-scenario.sh S05-06        # self-restarting: default, then --engine legacy --lab; restores bash scripts/start.sh --lab
```

Prerequisites: Java 21, Maven, `curl`, port 20501 free. The legacy engine needs `--lab` (StartupChecks refuse it otherwise).

### 7.3 Steps

1. Part A: `restart_runtime --lab`; `GET /lab/config` (engine); `happy_table` (see below); `lab_reset`; `run_tool duplicates ... --count 20 --mode same-key` and `vendor_stat cardco charges`; `run_tool changecost --root .` plus a REPORT line (`core_lines`, `legacy_lines`, `core_branches`, `legacy_branches`, `provider_files`).
2. Part B: `restart_runtime --engine legacy --lab`; the same `happy_table`; the same 20-request burst; `lab_reset`; the legacy-only timeout story: pay O1 CARD `tok_card_late_001` (key 21), then a customer retry with a new key (key 22) and `tok_card_ok_001`; `vendor_stat cardco charges` and `uniqueMerchantRefs`.

`happy_table` runs the identical nine cases on whichever engine runs, each after `lab_reset`, and waits (at most 40 x 0.2 s) until the payment is no longer CREATED or PENDING so a late UPI confirmation cannot reach the next case after the reset; it prints the status class (`2xx`, `4xx`) of the pay answer: CARD ok, CARD decline, CARD `not-a-card`, UPI `ok001@payplay`, UPI `fail001@payplay`, UPI `not-a-upi-address`, WALLET `wal_ok_001`, WALLET `wal_low_001`, WALLET `x`.

### 7.4 Fixed assertions (11, from the script)

| # | Assertion | Expected (PREDICTED) |
|---|---|---|
| 1 | refactored: `/lab/config` reports the engine | `refactored` |
| 2 | refactored: nine-case status classes | `2xx 2xx 4xx 2xx 2xx 4xx 2xx 2xx 4xx` |
| 3 | refactored: 20 same-key requests charge exactly once (cardco `charges`) | `1` |
| 4 | changecost: the core mentions no provider name (`core_provider_mentions`) | `0` |
| 5 | changecost: the legacy class mentions provider names (`legacy_provider_mentions`, at least) | at least `1` (many predicted) |
| 6 | legacy: `/lab/config` reports the engine | `legacy` |
| 7 | legacy: nine-case status classes are identical to the refactored engine | equal strings |
| 8 | legacy: 20 same-key requests charge at least (no idempotency) | at least `2` (20 predicted) |
| 9 | legacy: a provider timeout is treated as | `FAILED` |
| 10 | legacy: the customer's retry makes the vendor charge count | `2` |
| 11 | legacy: two different merchant references were charged for one order (`uniqueMerchantRefs`) | `2` |

### 7.5 PREDICTED outcome

Both engines give the same nine status classes: the refactored UPI payments answer 202 PENDING (asynchronous, not final) and the legacy engine blocks the request thread polling the vendor (every 50 ms, at most 2500 ms) and answers 201; both are 2xx. Decline is still 201 (the resource exists, the outcome is in `status`); an invalid instrument is 400 on both (the legacy engine duplicates the regex check inline, which is part of the lesson). Same-key burst x 20: refactored charges once, legacy has no idempotency and every request uses a fresh merchantRef `LEG-<n>` so `charges` equals the request count (20 predicted, 2 or more asserted). Legacy timeout: the 800 ms timeout is treated as FAILED (201 FAILED, `provider_timeout`) while CardCo holds the charge (`late` records first); the retry with a new key and no order guard charges again: `charges=2`, `uniqueMerchantRefs=2` (`LEG-1`, `LEG-2`). `changecost`: the core mentions no provider name and has no vendor import; the legacy class mentions them many times; the line and branch counts are REPORT ONLY, indicative and not a quality metric. The legacy engine allocates its payment id only after validation (review fix, 17 section 8 item 27), so the invalid cases consume no id.
Duration (ESTIMATE): 2 to 4 minutes (three starts; the legacy UPI cases block up to a few seconds each).
Side effect to expect, not asserted: under the legacy engine the in-process UPI confirmations still call `facade.webhook`, which answers 404 `not_found` and increments `webhooks.rejected` (cosmetic, 17 section 8 item 23).

### 7.6 What a failure would mean

| Observed | Meaning |
|---|---|
| a different class at one position in the table | the printed table names the case: compare position by position with the list in 7.3 |
| legacy burst charges 1 | the legacy class gained idempotency: it is no longer the baseline |
| legacy late card UNKNOWN or 202 | the baseline was "fixed" |
| a table of empty classes (`err`) | the engine did not start: `.run/logs/app.log` |
| `legacy_provider_mentions` 0 | `changecost` scans the wrong root (the tool needs `--root .` from `week-05`; C-16) |
| refactored burst charges above 1 | the double-charge defect of S05-03 appears here too |

### 7.7 Pattern or principle proven, fix, rollback

Strategy plus Factory plus Adapter behind one seam versus a branch chain; Open/Closed and Single Responsibility violated on purpose by the baseline (ADR-015, ADR-010). Fix: replace the branch chain by Strategy, Factory and Adapter behind the same seam, add the idempotency claim and the UNKNOWN state first (they stop real money loss), then move providers one by one; keep the old engine only as a characterisation baseline. Rollback: `bash scripts/start.sh --lab`.
Production adaptation: characterisation tests around the legacy path before refactoring, route a small share of traffic to the new engine behind a flag (strangler pattern), compare ledgers and not only HTTP statuses, as this scenario does.

### 7.8 Results (blank)

| Field | Value |
|---|---|
| Date and machine | |
| `scenario_result` line | |
| Refactored table and legacy table (status classes) | |
| Burst: refactored charges, legacy charges (created, replay) | |
| Legacy late card status; retry result; charges and uniqueMerchantRefs | |
| REPORT: `core_lines`, `legacy_lines`, `core_branches`, `legacy_branches`, `provider_files`, `provider_lines` | |

## 8. S05-07 Synchronous versus asynchronous confirmation

### 8.1 Purpose and business impact

A card answers inside the request ("approved"). A UPI collect request only says "accepted": the shopper confirms on a phone and the provider calls back later (a webhook), or never (a lost callback). A gateway that pretends everything is synchronous either blocks request threads for seconds or reports success it does not have. PayPlay returns 202 PENDING for an accepted asynchronous payment, lets the client poll or ask the gateway to wait a bounded time (`waitMs`, 0 to 5000), and resolves a lost callback by reconciliation. The scenario compares the modes and prints the elapsed times (REPORT ONLY: timings on a laptop are not a contract).
Proves: the bounded synchronous wait over an asynchronous provider (`Payment.awaitSettled`), signed webhooks as the confirmation channel, the State pattern (PENDING decided by the webhook or by reconciliation), and the million-user lab item 2 in miniature (a slow dependency inside the request path costs a request thread; 17 section 8 item 11 notes the bus is synchronous too).

### 8.2 How to run

```bash
# working directory: week-05
bash scripts/start.sh --lab
bash scripts/run-scenario.sh S05-07
```

The scenario calls `ensure_built` before the timed part so that a Maven build can never run inside the timed window. Prerequisites: default runtime with lab endpoints, Java 21 (the `timeline` tool), `curl`; `perl` is used for millisecond wall-clock readings when present (without it the clock has one-second resolution, which keeps the lower-bound assertion sound: it can pass a little early, never fail on a correct run).

### 8.3 Steps

1. Case 1: `lab_reset`; CARD `tok_card_ok_001` (synchronous).
2. Case 2: `lab_reset`; read the wall clock T0; pay UPI `slow001@payplay` WITHOUT waiting; `run_tool timeline --payment-id ID --timeout-ms 8000` (polls `GET /api/v1/payments/{id}` until the status is not CREATED or PENDING); read T1; the confirmation time is T1 minus T0 (measured by the scenario around both calls, NOT the tool's own `elapsed_ms`, which starts after the JVM start; review fix, 17 section 8 item 27).
3. Case 3: `lab_reset`; the same payment with `waitMs=3000`.
4. Case 4: `lab_reset`; `waitMs=300`, then `wait_status` polls (at most 40 x 0.25 s) for SUCCEEDED.
5. Case 5: `lab_reset`; UPI `never001@payplay` (the vendor records the success and NEVER emits the callback); `sleep 1`; `GET` payment; `admin_reconcile`; `GET` payment.
6. Case 6: `lab_reset`; UPI `fail001@payplay`; `wait_status` for DECLINED.

### 8.4 Fixed assertions (16, from the script)

| # | Assertion | Expected (PREDICTED) |
|---|---|---|
| 1 | card: 201 SUCCEEDED in the request (code and status together) | `201 SUCCEEDED` |
| 2 | card: status | `SUCCEEDED` |
| 3 | UPI without wait: accepted, not final | `202` |
| 4 | UPI without wait: status | `PENDING` |
| 5 | UPI without wait: the timeline `final_status` | `SUCCEEDED` |
| 6 | UPI slow001: wall clock from the request to the final status, at least (ms) | at least `1000` (about 1500 predicted) |
| 7 | UPI waitMs=3000: the request answers | `201` |
| 8 | UPI waitMs=3000: status | `SUCCEEDED` |
| 9 | UPI waitMs=300: the request answers | `202` |
| 10 | UPI waitMs=300: status when the wait ended | `PENDING` |
| 11 | UPI waitMs=300: later | `SUCCEEDED` |
| 12 | never001: the request answers | `202` |
| 13 | never001: still after one second (lost callback) | `PENDING` |
| 14 | never001: reconcile answers | `200` |
| 15 | never001: reconciliation resolved the payment to | `SUCCEEDED` |
| 16 | fail001: the provider's decline arrives, payment | `DECLINED` |

### 8.5 PREDICTED outcome

Card: 201 SUCCEEDED in a few milliseconds. UPI `slow001` without waiting: 202 PENDING at once; UpiNet confirms after 1500 ms through its single scheduler thread and the in-process emitter (signs the body with the secret, calls `facade.webhook`, which applies PROVIDER_SUCCESS); the timeline sees SUCCEEDED, so T1 minus T0 is about 1500 ms plus tool start (the assertion is at least 1000 ms). With `waitMs=3000` the request is held until the confirmation (about 1500 ms) and answers 201 SUCCEEDED; with `waitMs=300` the wait ends first: 202 PENDING, SUCCEEDED later. `never001` keeps PENDING: reconciliation asks the vendor (`queryStatus` answers APPROVED because the success was recorded) and the payment becomes SUCCEEDED. `fail001` is confirmed as declined after about 200 ms: DECLINED, failure code from the webhook path. REPORT ONLY values (not asserted): elapsed of the card call, of the UPI 202 call, of `waitMs=3000` (about 1500 ms predicted), of `waitMs=300` (about 300 ms predicted), timeline `polls` and `elapsed_ms`.
Duration (ESTIMATE): 15 to 30 s (three waits of about 1.5 s, two short ones, one second for the lost-callback check).
Would be wrong when: timing on a loaded machine delays the scheduler thread past the 3000 ms wait of case 3 (the answer would be 202; raise `waitMs` up to the 5000 limit and retry), or perl is absent and the one-second clock rounds (see 8.2). Check C-06 (single scheduler thread orders confirmations) and C-13.

### 8.6 What a failure would mean

| Observed | Meaning |
|---|---|
| 201 instead of 202 without waiting | the facade blocks for the confirmation (the thread-holding design the lab warns about) |
| a timeline that ends before 1000 ms | the vendor delay is not applied (`UpiNetGatewayTest.slowConfirmsAfterAboutAnAndAHalfSeconds`) |
| a `never001` payment that leaves PENDING by itself | a webhook was emitted: the lost-callback simulation is off |
| reconcile `resolved` 0 | the vendor query did not see the charge |
| DECLINED never reached | the webhook was rejected: read `webhooks.rejected` in `/lab/stats?format=flat` |

### 8.7 Pattern or principle proven, fix, rollback

Observer-like callback delivery over a Decorated provider (ADR-014), State (ADR-007), idempotent webhooks (event id) and a bounded wait; reconciliation as the backstop for lost callbacks (ADR-012). Fix: accept asynchronous payments with 202 and a status resource, bound any server-side wait, authenticate and deduplicate the callbacks, reconcile payments whose callback never arrives. Rollback: none (memory only); `POST /lab/reset`.
Production adaptation: prefer polling or push (server-sent events, a client webhook) over holding a request open, cap the number of waiting requests, expire pending payments, monitor the age of the oldest PENDING payment as the callback-health signal.

### 8.8 Results (blank)

| Field | Value |
|---|---|
| Date and machine (perl present? yes or no) | |
| `scenario_result` line | |
| Card elapsed (ms) / UPI no-wait 202 elapsed (ms) / UPI waitMs=3000 elapsed (ms) / UPI waitMs=300 elapsed (ms) (REPORT) | |
| Wall clock request-to-final (ms), timeline `polls`, `elapsed_ms` | |
| never001: status after 1 s, reconcile HTTP, final status | |
| fail001: final status | |

## 9. S05-08 Invalid refunds are rejected

### 9.1 Purpose and business impact

A refund moves money OUT. The merchant (or an attacker with a stolen session, or a buggy client that retries) must never refund a payment that did not succeed, refund more than was captured, or refund the same amount twice because a request was repeated. The rules live in the payment aggregate (status and remaining amount) and in the idempotency registry (a repeated request is answered, not executed again). The scenario tries every wrong refund and checks the vendor's own refund ledger, not only the HTTP answers.
Proves: Information Expert (`Payment.addRefund` checks status and refundable amount under the instance lock), the State pattern (`SucceededState` and `PartiallyRefundedState` accept refunds, `RefundedState` is terminal), idempotent refunds (scope `refund`), vendor refund idempotency by `refundRef`, and the cure of the legacy cumulative over-refund defect.

### 9.2 How to run

```bash
# working directory: week-05
bash scripts/start.sh --lab
bash scripts/run-scenario.sh S05-08
```

Exit 2 when not reachable, lab off, or the engine is not refactored (the legacy engine has the over-refund defect on purpose).

### 9.3 Steps

1. `lab_reset`; pay UPI `never001@payplay` on O1 (stays PENDING) and CARD `tok_card_decline_001` on O2 (DECLINED); `refund_pay` of 1000 with reason `damaged` on both.
2. `lab_reset`; pay CARD `tok_card_ok_001` on O1 (99900, SUCCEEDED); refunds of 0, 100000, then KEY1 30000, then 69900, then 100; read `vendor_stat cardco refundedTotal`.
3. Replay the 30000 request with KEY1 (same key, same body); read `refundedTotal` again; `GET` the payment; `refund_pay PAY-999999` (well-formed, unknown).

### 9.4 Fixed assertions (15, from the script)

| # | Assertion | Expected (PREDICTED) |
|---|---|---|
| 1 | refund of a PENDING payment is refused | `409 invalid_refund_state` |
| 2 | refund of a DECLINED payment is refused | `409 invalid_refund_state` |
| 3 | refund amount 0 is refused | `400 invalid_refund_amount` |
| 4 | refund above the captured amount (100000 above 99900) | `422 refund_exceeds_captured` |
| 5 | partial refund 30000 | `201 PARTIALLY_REFUNDED` |
| 6 | partial refund: `refundedAmount` | `30000` |
| 7 | refund of the rest 69900 | `201 REFUNDED` |
| 8 | refund of the rest: `refundedAmount` equals the captured amount | `99900` |
| 9 | a further refund of a REFUNDED payment is refused | `409 invalid_refund_state` |
| 10 | vendor refund total equals the captured amount (`refundedTotal` before the replay) | `99900` |
| 11 | replay of the first refund answers | `200` |
| 12 | replay carries `Idempotent-Replay: true` | header matches |
| 13 | replay did not refund again at the vendor (`refundedTotal` after) | `99900` |
| 14 | gateway refunded total never exceeds the captured amount (`assert_le`) | at most `99900` (exactly 99900 predicted) |
| 15 | refund of an unknown payment | `404 payment_not_found` |

### 9.5 PREDICTED outcome

A PENDING or DECLINED payment accepts no refund: 409 `invalid_refund_state`. Amount 0 fails validation (400 `invalid_refund_amount`) before any state check; 100000 exceeds the refundable 99900: 422 `refund_exceeds_captured`. The 30000 refund moves SUCCEEDED to PARTIALLY_REFUNDED (`refundedAmount=30000`); 69900 brings the total to 99900 and the payment to REFUNDED (terminal); the next refund is 409. The replay of the first refund (same key and body) returns the stored result as 200 although the payment is REFUNDED now, because the idempotency claim precedes the state check; the vendor's `refundedTotal` stays 99900. An unknown but well-formed id is 404 `payment_not_found`. Refund validation order: id format, payment exists, amount at least 1, reason 1..100 characters; then the claim; then status and refundable amount; then the provider call (APPROVED records and publishes `refund.completed`, DECLINED is 422 `refund_declined`, anything else is 502 `provider_unavailable` with nothing recorded and the claim abandoned).
Duration (ESTIMATE): 5 to 15 s.

### 9.6 What a failure would mean

| Observed | Meaning |
|---|---|
| `refundedTotal` above 99900 | a repeated request refunded again (the claim does not cover the refund) or the cumulative check uses the original amount only (the legacy defect) |
| 409 for the replay | the state check runs before the idempotency claim |
| 201 for the further refund | REFUNDED is not terminal (`PaymentStateTableTest`) |
| 502 for a normal refund | the vendor refund failed: `curl -sS http://127.0.0.1:20501/lab/vendors` shows the mode (a leftover DOWN or SLOW) |
| 422 for amount 0 | validation runs after the lookups |

### 9.7 Pattern or principle proven, fix, rollback

State, Information Expert, idempotency (ADR-007, ADR-011). Fix: keep refundable money in the aggregate and check it under the payment lock, claim the idempotency key before any provider call, send the vendor a refund reference derived from the gateway's own id (idempotent at the vendor), record only confirmed refunds. Known limits: the per-payment refund lock is held across the provider call (17 section 8 item 18); a refund timeout is reported 502 and a refund that really happened at the vendor stays invisible until retried (17 section 8 item 9).
Rollback: none (memory only); `POST /lab/reset`. Production adaptation: a second approver above a threshold, rate-limit refunds per operator, reconcile refund ledgers with the provider daily, a separate permission for refunds.

### 9.8 Results (blank)

| Field | Value |
|---|---|
| Date and machine | |
| `scenario_result` line | |
| Pending / declined refund answers | |
| Amount 0 / 100000 answers | |
| 30000 and 69900: HTTP, status, `refundedAmount` | |
| Further refund; replay HTTP; vendor `refundedTotal` before and after | |
| Unknown payment answer | |

## 10. S05-09 The state machine and webhook safety

### 10.1 Purpose and business impact

A payment moves through a small set of states and the history must show exactly how it got there (support and audit read it). Providers call back by webhook, possibly twice, possibly late, possibly forged. A forged "payment succeeded" would ship goods for free; a duplicate must not apply twice; a late "failed" must not turn a succeeded payment into a failed one; a callback from the wrong provider must not touch someone else's payment. The State pattern makes illegal moves impossible; the HMAC-SHA256 signature and the remembered event id make the callbacks safe. A webhook that is merely useless is answered 2xx with a reason, so the provider stops retrying.
Proves: State (the 19 accepted cells of the 8 x 10 transition table, proved exhaustively by `PaymentStateTableTest`), signed webhooks (`WebhookSigner`, constant-time compare, signature checked over the raw bytes before the body is interpreted), event-id deduplication per provider, provider mismatch handling, and the audit event history (`GET /api/v1/payments/{id}/events`).

### 10.2 How to run

```bash
# working directory: week-05
bash scripts/start.sh --lab
bash scripts/run-scenario.sh S05-09
```

Prerequisites: default runtime with lab endpoints, Java 21 (`run_tool webhook` signs the body from the file `.run/webhook-secret`; the secret is never printed and never on a command line), `curl`.

### 10.3 Steps

1. `lab_reset`; pay CARD `tok_card_ok_001`; `GET /api/v1/payments/{id}/events`.
2. `lab_reset`; pay UPI `ok001@payplay` with `waitMs=3000`; `GET` events; poll `lab_stat webhooks.applied` (at most 20 x 0.1 s, because the waiting request is released the moment the payment turns SUCCEEDED while the webhook counter is written a moment later by the callback thread; review fix, 17 section 8 item 27).
3. `lab_reset`; pay UPI `never001@payplay` on O1 and `never002@payplay` on O2 (both PENDING: the vendor sends no callback). Then through `run_tool webhook --provider P --merchant-ref ID --event E --event-id EID --secret-file .run/webhook-secret`: a signed `payment.succeeded` for the first payment (W1) and `GET` status; the same event id again (W2); a signed late `payment.failed` with a new event id (W3) and `GET` status; the second payment with `--bad-signature` (W4), `GET` status, `lab_stat webhooks.rejected`; a correctly signed callback for the second payment on the path `walletly` (W5); a signed callback on the path `nosuchpay` (W6).

### 10.4 Fixed assertions (18, from the script)

| # | Assertion | Expected (PREDICTED) |
|---|---|---|
| 1 | card history: CREATED to PENDING (regex on `"from":"CREATED","to":"PENDING"`) | match |
| 2 | card history: PENDING to SUCCEEDED | match |
| 3 | card history: exactly 2 events (count of `"seq"`) | `2` |
| 4 | UPI history: ends SUCCEEDED | match |
| 5 | UPI history: exactly 2 events | `2` |
| 6 | UPI: the transition was applied through the webhook (`webhooks.applied`) | `1` |
| 7 | signed webhook on a PENDING payment | `applied` |
| 8 | after the webhook the payment is | `SUCCEEDED` |
| 9 | the same signed webhook again | `duplicate` |
| 10 | late `payment.failed` for a SUCCEEDED payment | `ignored` |
| 11 | late `payment.failed`: reason | `illegal_transition` |
| 12 | late `payment.failed`: the status stays | `SUCCEEDED` |
| 13 | bad signature answers (`http_status`) | `401` |
| 14 | bad signature: the payment stays | `PENDING` |
| 15 | bad signature: `webhooks.rejected` counted (at least) | at least `1` |
| 16 | webhook on another provider's path | `ignored` |
| 17 | webhook on another provider's path: reason | `provider_mismatch` |
| 18 | webhook for an unknown provider answers | `404` |

### 10.5 PREDICTED outcome

The card history is seq 1 CREATED to PENDING (trigger SENT) and seq 2 PENDING to SUCCEEDED (PROVIDER_SUCCESS). The UPI history has the same two events, the second caused by the provider's callback (the simulator confirms after 200 ms and the in-process emitter signs and delivers it; `webhooks.applied` becomes 1). The first signed webhook for the `never001` payment is applied (200 `applied`, status SUCCEEDED); repeating the same event id is `duplicate` (the id is remembered per provider and only after a valid, verified webhook); `payment.failed` for a SUCCEEDED payment is not an accepted transition and is answered 200 `ignored` with reason `illegal_transition` (the audit event `webhook.ignored` records it; the provider must get 2xx so that it stops retrying); a wrong signature is 401 `webhook_signature_invalid` and changes nothing (`webhooks.rejected` counts it); a correctly signed callback arriving on the `walletly` path for an upinet payment is `ignored` `provider_mismatch`; a path with no such provider is 404 `unknown_provider`. The check order in `PaymentService.webhook`: provider enabled (404), signature (401), body shape (400 `invalid_webhook`), payment known (404), duplicate event id, provider mismatch, already applied, illegal transition, apply. Note the lab `Cli` prints the webhook's own `result=` line BEFORE the final `result=done`, and the shell helper `kv` takes the FIRST match.
Duration (ESTIMATE): 15 to 30 s (the first call includes the lab tools build; one UPI wait of about 0.2 s).

### 10.6 What a failure would mean

| Observed | Meaning |
|---|---|
| a status other than SUCCEEDED after the late `payment.failed` | the state table allows SUCCEEDED to FAILED (`PaymentStateTableTest.everyOneOfTheEightyCellsMatchesTheContractTable`) |
| a duplicate answered `applied` | the event id is stored after the transition and not before the next request, or not stored per provider (`WebhookTest.eventIdsAreRememberedPerProvider`) |
| 200 instead of 401 for the bad signature | the verify step is skipped or not compared against the right value (`WebhookSignerTest`) |
| `webhooks.applied` 0 for the UPI payment | the simulator's confirmation did not reach the facade: check the webhook emitter and `webhooks.rejected`; check C-06 and C-17 |
| exit 3 from the tool | the request could not be made (loopback guard or connection refused) |

### 10.7 Pattern or principle proven, fix, rollback

State (ADR-007), signed webhooks (ADR-014), idempotency by event id. Fix: keep the transition table in one place (one class per state), verify the HMAC over the raw bytes before parsing, remember event ids per provider, answer useless callbacks 2xx with a reason, audit every ignored one. Known limits: one shared secret for all providers, no timestamp or replay window, an unbounded event-id store (17 section 8 item 3). Rollback: none; `POST /lab/reset`.
Production adaptation: a timestamp in the signed material and a replay window, one secret per provider with rotation, a bounded event-id store with expiry, a dead-letter queue plus an alert for callbacks ignored as illegal transitions.

### 10.8 Results (blank)

| Field | Value |
|---|---|
| Date and machine | |
| `scenario_result` line | |
| Card and UPI event histories (from, to, trigger) | |
| W1 to W6: `http_status`, `result`, `reason` | |
| Statuses after W1, W3, W4; `webhooks.applied`; `webhooks.rejected` | |

## 11. S05-10 Observer: listeners observe, never break the payment

### 11.1 Purpose and business impact

Around a payment there are side jobs: an audit trail, a receipt for the shopper, metrics counters. If the payment code calls each of them directly, a bug in the receipt printer can fail a payment that the provider has already approved (money taken, order not confirmed). With the Observer pattern the payment publishes domain events and the listeners subscribe; a listener that throws is caught and counted, the payment and the other listeners carry on. The receipt must also be issued exactly once even when the same SUCCEEDED transition is reported again by a duplicate callback.
Proves: Observer (`PaymentEventBus`, synchronous, subscription order, exceptions caught and counted in `listenerFailures`), Open/Closed (a new listener needs no change in `PaymentService`), the idempotent listener (`ReceiptListener` issues one `RCT-` receipt per payment on its first `payment.state_changed` to SUCCEEDED).

### 11.2 How to run

```bash
# working directory: week-05
bash scripts/start.sh --lab
bash scripts/run-scenario.sh S05-10
```

Prerequisites: default runtime with lab endpoints, Java 21 (`run_tool webhook`, secret read from `.run/webhook-secret`, never printed), `curl`. The EXIT trap switches the faulty listener off again (`POST /lab/listeners/faulty?enabled=false`), whatever happened.

### 11.3 Steps

1. `lab_reset`; pay CARD `tok_card_ok_001`; read `bus.byType.payment.created`, `bus.byType.payment.state_changed` and `receipts.issued` from `GET /lab/stats?format=flat` (via `lab_stat`).
2. `lab_reset`; `POST /lab/listeners/faulty?enabled=true` (expect 200); pay CARD again; read `bus.listenerFailures` and the same counters; switch the listener off again.
3. `lab_reset`; pay UPI `never001@payplay`; a signed `payment.succeeded` (event id E, expect `applied`) and `receipts.issued`; the same event id again (expect `duplicate`); a new event id with the same status (expect `ignored`) and `receipts.issued`.

The audit trail itself (`AuditTrailListener.trail(paymentId)`) has no HTTP endpoint, so the scenario reads the event bus counters that the same event stream feeds (a difference from the brief's wording "the audit trail has ...": the trail content is proved by `ListenersTest.auditTrailKeepsEventsPerPaymentInArrivalOrder` and `ObserverAndResetTest.aCardPaymentPublishesCreatedAndTwoStateChangesInOrder`).

### 11.4 Fixed assertions (15, from the script)

| # | Assertion | Expected (PREDICTED) |
|---|---|---|
| 1 | card payment: `payment.created` published once | `1` |
| 2 | card payment: `payment.state_changed` published twice | `2` |
| 3 | card payment: one receipt issued | `1` |
| 4 | faulty listener: enabling answers | `200` |
| 5 | faulty listener: the payment still answers | `201` |
| 6 | faulty listener: the payment is | `SUCCEEDED` |
| 7 | faulty listener: failures were counted, not propagated (`bus.listenerFailures`, at least) | at least `1` (at least 3 predicted) |
| 8 | faulty listener: the other listeners still saw `payment.created` | `1` |
| 9 | faulty listener: ... `payment.state_changed` twice | `2` |
| 10 | faulty listener: the receipt was still issued | `1` |
| 11 | receipt: the first signed callback is | `applied` |
| 12 | receipt: one receipt after the callback moved the payment to SUCCEEDED | `1` |
| 13 | receipt: the same event id is | `duplicate` |
| 14 | receipt: a new event id for the same status is | `ignored` |
| 15 | receipt: still exactly one receipt after the duplicate callbacks | `1` |

### 11.5 PREDICTED outcome

A card payment publishes `payment.created`, then `payment.state_changed` (CREATED to PENDING) and `payment.state_changed` (PENDING to SUCCEEDED); the receipt listener issues one receipt. With the faulty listener enabled it throws `IllegalStateException` on every event; the bus catches and counts the failures (at least 3 for the three events) and keeps calling the remaining listeners, so the counters and the receipt are unchanged and the payment is 201 SUCCEEDED. The UPI payment gets its single receipt when the first signed callback moves it to SUCCEEDED; the duplicate callback is answered `duplicate` and a second callback with a new event id finds the payment already SUCCEEDED, so it is `ignored` (`already_applied`) and publishes no new SUCCEEDED transition: the receipt count stays 1.
Duration (ESTIMATE): 10 to 25 s (the first call includes the lab tools build).
Honest limit: the bus is synchronous, so a SLOW listener slows the payment; only failures are isolated (17 section 8 item 11). No scenario measures a slow listener.

### 11.6 What a failure would mean

| Observed | Meaning |
|---|---|
| 500 for the payment with the faulty listener on | the bus propagates a listener exception (the coupling this pattern removes; `PaymentEventBusTest.aFailingListenerIsCountedAndNeverStopsTheOthersOrThePublisher`) |
| counters lower than without the fault | the bus stops at the first failing listener |
| `receipts.issued` 2 | the receipt listener issues on every SUCCEEDED event instead of on the first one per payment (`ListenersTest.repeatedSucceededEventsIssueExactlyOneReceiptAndKeepTheFirst`) |
| `bus.byType` counters missing entirely | the flat key names differ: open `curl -sS 'http://127.0.0.1:20501/lab/stats?format=flat'` and compare with `bus.byType.<type>` |

### 11.7 Pattern or principle proven, fix, rollback

Observer (ADR-008). Fix: catch and count every listener exception at the bus, keep listener work off the payment's critical section, make listeners idempotent per payment, alert on `listenerFailures`. Rollback: `POST /lab/listeners/faulty?enabled=false` (`POST /lab/reset` also turns it off).
Production adaptation: publish events to a durable queue so that listeners run asynchronously with retry and a dead-letter queue, version the event schema, make the receipt service consume events idempotently by payment id.

### 11.8 Results (blank)

| Field | Value |
|---|---|
| Date and machine | |
| `scenario_result` line | |
| Step 1: created, state_changed, receipts | |
| Step 2: HTTP, status, `listenerFailures`, created, state_changed, receipts | |
| Step 3: W1, W2, W3 results; receipts after W1 and after W3 | |

## 12. S05-11 Every pattern has code and a test

### 12.1 Purpose and business impact

A design that is described in a document but not found in the code (or found in the code but not guarded by a test) rots: the next change quietly breaks the structure that made the gateway cheap to extend. The scenario asks the RUNNING application which design pattern each class implements (the lab pattern catalogue checks every class name with `Class.forName` inside the packaged jar) and runs the architecture rules test, which reads the sources and fails when a package imports something it must not know (domain knows nobody, core never imports a vendor, api never imports the legacy engine).
Proves: the traceability "pattern, class, test" (11 groups: Strategy, Factory, Adapter, Decorator, Observer, Builder, State, Template Method, Dependency Inversion, SOLID, GRASP; 82 class entries counted by reading `PatternCatalog`), Dependency Inversion made executable (`ArchitectureRulesTest`, see [10-TESTING.md](10-TESTING.md)).

### 12.2 How to run

```bash
# working directory: week-05
bash scripts/start.sh --lab
bash scripts/run-scenario.sh S05-11
```

Prerequisites: default runtime with lab endpoints, Java 21, Maven on the `PATH` (exit 2 otherwise: this one precondition is checked in the script with `command -v mvn`), `curl`. The architecture test runs through `bash scripts/test.sh --class ArchitectureRulesTest` (about a minute on a cold build); the full suite is NOT run here.

### 12.3 Steps

1. `GET /lab/patterns`; count the `"exists" : false` and `"exists" : true` matches (regex with optional spaces).
2. `bash scripts/test.sh --class ArchitectureRulesTest`: it unsets ambient `PAYPLAY_*`, `SPRING_*`, `SERVER_*`, `MANAGEMENT_*`, runs `mvn -q test -Dtest=ArchitectureRulesTest -Dsurefire.failIfNoSpecifiedTests=false` and prints one summary line `tests_run=N failures=N errors=N skipped=N` computed from the surefire report files newer than a marker file. The last 25 lines of its output are printed above the assertions.

### 12.4 Fixed assertions (17, from the script)

| # | Assertion | Expected (PREDICTED) |
|---|---|---|
| 1 | `GET /lab/patterns` answers | `200` |
| 2-8 | the catalogue names the group as a standalone word, one assertion each for Strategy, Factory, Adapter, Decorator, Observer, Builder, State (regex `(^\|[^A-Za-z])Word([^A-Za-z]\|$)`, so a class name such as `RoutingStrategy` or `PaymentState` cannot satisfy it) | match, 7 assertions |
| 9-12 | the catalogue contains the phrase `Template Method`, `Dependency Inversion`, `SOLID`, `GRASP`, one assertion each | match, 4 assertions |
| 13 | no listed class is missing (count of `"exists":false`) | `0` |
| 14 | at least 11 listed classes exist (count of `"exists":true`) | at least `11` (82 predicted) |
| 15 | architecture rules test: `failures` | `0` |
| 16 | architecture rules test: `errors` | `0` |
| 17 | architecture rules test: `tests_run` | at least `1` (7 predicted) |

Count: 1 + 7 + 4 + 1 + 1 + 3 = 17, as in the script header and the file.

### 12.5 PREDICTED outcome

The catalogue lists the eleven groups with fully qualified class names; every class is found in the fat jar (`"exists":true`, check C-20), none is missing; the architecture rules test runs 7 tests (the scenario asserts only at least 1) and all pass: `failures=0 errors=0`. `ArchitectureRulesTest` finds, among others, that `domain` and `domain.state` import nothing from other project packages, that `core` imports nothing from `provider.vendor`, `legacy`, `api`, `config`, `lab`, that `port` imports only `domain` and `provider.fee`, that `provider.vendor` imports nothing from `core`, `api`, `legacy`, and that `api` imports nothing from `provider.vendor` or `legacy`.
Duration (ESTIMATE): 30 s to 2 min (the test run compiles when `target/` is stale).

### 12.6 What a failure would mean

| Observed | Meaning |
|---|---|
| an `"exists":false` entry | a class was renamed or removed (the catalogue and the code drifted apart) or `Class.forName` cannot see it in the fat jar (a repackaging problem, C-20) |
| `failures` above 0 in the architecture test | a forbidden import was added; the printed test output names the rule and the file with the line (`file:line refers to package`) |
| `tests_run` 0 | the test class was not found (wrong class name) or surefire did not run (compile error: C-01) |
| a missing group name | the catalogue was edited without the pattern |

### 12.7 Pattern or principle proven, fix, rollback

Dependency Inversion enforced by a test (ADR-010); Information Expert is not tested here. Fix: keep the catalogue next to the code it describes, make the architecture test part of every build, fix the dependency, not the rule, when it fails. Limits: the rules are a text scan of `src/main/java` (plain JUnit, no ArchUnit), `provider` and `provider.vendor` form a cycle that the rules allow (17 section 8 item 25), and `observer`, `idempotency`, `provider.decorator` and `provider.routing` have no import rule. Rollback: none (read only; the test run only writes under `target/` and `.run/results/`).
Production adaptation: an architecture-testing library (for example ArchUnit) in a real project, the rule set published in the engineering handbook, a tracked count of waived violations.

### 12.8 Results (blank)

| Field | Value |
|---|---|
| Date and machine | |
| `scenario_result` line | |
| `classes found`, `classes missing` | |
| `tests_run`, `failures`, `errors`, `skipped` of the architecture test | |

## 13. S05-12 Input hardening and secrets

### 13.1 Purpose and business impact

A payment API is attacked first at its edges: oversized bodies, ambiguous JSON, wrong media types, forged callbacks, and probes that try to make the server reveal itself (stack traces, class names) or the shopper's instrument (an echoed card number in an error message, which then lands in logs and support tickets). Every bad input must get the same predictable error body `{"status","error","message"}` and nothing more. The two secrets of the gateway (webhook secret, admin token) must never travel in a response or reach the log. The scenario sends twelve bad inputs, then searches everything it received, and the application log, for the secrets (counts only; the secrets are never printed).
Proves: the filter and check order (size and length first, then media type, JSON syntax and shape, headers, business validation), the strict reader (`BodyReader`: duplicate key and trailing token are `malformed_json`; unknown property, missing property and wrong type are `invalid_request`), no echo of the instrument, the central `ApiExceptionHandler`, and the secret-handling design (environment and files with mode 600 only).

### 13.2 How to run

```bash
# working directory: week-05
bash scripts/start.sh --lab
bash scripts/run-scenario.sh S05-12
```

Prerequisites: default runtime with lab endpoints, `curl`, and the files `.run/webhook-secret`, `.run/admin-token` (mode 600, written by `start.sh`) and `.run/logs/app.log` (non-empty). The secrets are read only by `grep -c -F -f FILE` (patterns from a file) and by `admin_reconcile` (`curl -K -` stdin); they never appear on a command line or in the output. The scenario collects every response (headers and body) in `.run/results/s0512-<pid>-responses.txt` and the EXIT trap deletes that file.

### 13.3 Steps and the twelve inputs

| # | Input | Exact request |
|---|---|---|
| 1 | bad `Idempotency-Key` | key `short` (5 characters), good body |
| 2 | `waitMs` out of range | `waitMs=99999`, good body and key |
| 3 | truncated JSON | `{"orderId":"O1","amount":` |
| 4 | unknown property | good body plus `"bogus":1` |
| 5 | amount as a string | `"amount":"99900"` |
| 6 | body above 4096 bytes | about 5050 bytes (a `padding` property of 5000 zero characters) |
| 7 | no Content-Length | header `Transfer-Encoding: chunked` (curl sends no Content-Length) |
| 8 | wrong media type | `Content-Type: text/plain` as the ONLY Content-Type (the `pay` helper adds its own JSON header only when none is given; review fix, 17 section 8 item 27) |
| 9 | unknown order | `O9` |
| 10 | amount differs from the order total | O1 with 5000 |
| 11 | 16-digit instrument for CARD | `1234567890123456` (a fictional PAN-like value) |
| 12 | wrong webhook signature | `POST /webhooks/upinet` with 64 zero characters in `X-Provider-Signature` |

Then `admin_reconcile` (token from the file through stdin), then four `grep -c -F -f` counts (webhook secret and admin token, over the collected responses and over `.run/logs/app.log`).

### 13.4 Fixed assertions (19, from the script)

| # | Assertion | Expected (PREDICTED) |
|---|---|---|
| 1 | bad Idempotency-Key | `400 invalid_idempotency_key` |
| 2 | `waitMs` out of range | `400 invalid_wait` |
| 3 | truncated JSON | `400 malformed_json` |
| 4 | unknown property | `400 invalid_request` |
| 5 | amount given as a string | `400 invalid_request` |
| 6 | body above 4096 bytes | `413 payload_too_large` |
| 7 | no Content-Length (chunked) | `411 length_required` |
| 8 | media type `text/plain` | `415 unsupported_media_type` |
| 9 | unknown order | `404 unknown_order` |
| 10 | amount differs from the order total | `422 amount_mismatch` |
| 11 | 16-digit instrument for CARD | `400 invalid_instrument` |
| 12 | wrong webhook signature | `401 webhook_signature_invalid` |
| 13 | the PAN-like instrument is not echoed in its error body | pattern absent |
| 14 | no response contains a stack trace or class name (regex on `Exception`, `Error:`, `at a.b.`, `com.senior`, `org.springframework`, `java.lang`, `jakarta.`, `tools.jackson`, `.java:N`) | pattern absent |
| 15 | admin reconcile with the token from the file answers | `200` |
| 16 | the webhook secret occurs in no response | `0` |
| 17 | the admin token occurs in no response | `0` |
| 18 | the webhook secret occurs nowhere in `.run/logs/app.log` | `0` |
| 19 | the admin token occurs nowhere in `.run/logs/app.log` | `0` |

### 13.5 PREDICTED outcome

The size and length filter answers first (413, 411), then the media type (415), then the JSON syntax (400 `malformed_json`) and shape (400 `invalid_request` for an unknown property or a wrong type), then the headers (400 `invalid_idempotency_key`, 400 `invalid_wait`), then business validation in the contract order (404 `unknown_order`, 422 `amount_mismatch`, 400 `invalid_instrument`). The instrument is never in a message. A wrong webhook signature is 401 before the body is interpreted. No body contains a stack trace, package name or class name. Both secret counters are 0 in the responses and in the log. Case 8 really reaches 415 because the scenario no longer sends two Content-Type headers (before the review fix curl sent both and the server saw the JSON one first).
Order subtlety (17 section 8 item 24): `PaymentController` shape-checks the body before the Idempotency-Key check, so a request with BOTH a bad key and a bad body answers `invalid_request`; case 1 uses a good body and case 3 a good key, so each is unambiguous. Case 2 uses a good body too.
Duration (ESTIMATE): about 10 s. Checks: C-02 (strict reader), C-15 (411 for chunked), C-11 (secrets visible through `ps eww` is a separate accepted risk), C-10 (curl `-K -`).
Would be wrong when: Tomcat itself rejects case 6 or case 7 before the filter runs (the answer would then be Boot's error body: 17 section 8 item 15), or Spring Boot 4 logs the effective configuration with a secret (assertions 18 and 19 would fail and name the file).

### 13.6 What a failure would mean

| Observed | Meaning |
|---|---|
| 400 instead of 413 for the large body | the body is parsed before the size check |
| 500 for malformed JSON | a raw parser exception reaches the handler (the contract says every error has the same body) |
| a secret count above 0 | the file name tells where: a response header or body that echoes configuration, or a log line from a startup banner or a debug statement |
| an instrument echo | a validation message includes the input value (`PaymentValidationTest.aPanLikeInstrumentIsRejectedAndNeverEchoed`) |
| 200 or 201 for case 7 | the length rule is missing or Tomcat buffered the chunked body (C-15) |
| `FAIL` on assertion 14 with a legitimate message | the message contains the word `Exception` or a package name: fix the message |

### 13.7 Pattern or principle proven, fix, rollback

Centralised error mapping (`ApiExceptionHandler`), validate-before-side-effects, secure defaults (ADR-016). Fix: one exception handler that maps every failure to the fixed error body, validation messages that never include user input or secrets, size and media-type checks before any parsing, secrets only through the environment or files with mode 600. The scenario creates no payment (every request is refused before a payment exists), so no rollback is needed. Accepted residual risks: the secrets are visible to the same OS user through `ps eww` and the `.run/` files (17 section 8 item 14), lab endpoints have no token (17 section 8 item 12), the lab speaks cleartext HTTP on loopback only.
Production adaptation: a secret scanner in the pipeline and in log shipping, rotate secrets, a schema-based fuzzer against the API in CI, TLS terminated in front of the service.

### 13.8 Results (blank)

| Field | Value |
|---|---|
| Date and machine | |
| `scenario_result` line | |
| Twelve answers (status and error), cases 1 to 12 | |
| Secret counts: webhook secret (responses, log), admin token (responses, log) | |
| Anything unexpected in the log (names only, never values) | |

## 14. Running order, dependencies and summary

| Order | Scenario | Needs | Leaves behind |
|---|---|---|---|
| 1 | S05-12 | default runtime (`--lab`) | nothing (creates no payment) |
| 2 | S05-03 | default runtime | payments in memory (reset by the next scenario) |
| 3 | S05-08 | default runtime | payments |
| 4 | S05-09 | default runtime | payments, event ids |
| 5 | S05-10 | default runtime | payments; faulty listener OFF (trap) |
| 6 | S05-07 | default runtime, built `target/` | payments |
| 7 | S05-11 | default runtime, Maven | `target/surefire-reports` |
| 8 | S05-02 | default runtime without zenpay | restores default; routing reset |
| 9 | S05-04 | default runtime | restores default |
| 10 | S05-01, S05-05, S05-06 | nothing running | each restores default |

Total fixed assertions: 190 (11 + 18 + 15 + 15 + 20 + 11 + 16 + 15 + 18 + 15 + 17 + 19). PREDICTED total result: 190 PASS, 0 FAIL. A FAIL is information, not an embarrassment: copy the failing lines and the `.run/logs/app.log` tail (never the secret files) into [17-VERIFICATION.md](17-VERIFICATION.md) section 6 and look up the matching check ID.
Failures that are NOT design findings: a Maven or Spring Boot 4 resolution problem (C-01), the strict reader differing (C-02), bash 3.2 or macOS tool behaviour (C-09, C-10), timing on a loaded machine (C-13), chunked requests handled by Tomcat before the filter (C-15). Run the scenario again before believing a timing failure.
Mapping of scenario to pattern, principle, check and defect: [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md). Incident-style narratives for S05-04, S05-05, S05-09: [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md).
