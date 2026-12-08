# Week 05 - PayPlay: a payment gateway laboratory (SOLID, GRASP, design patterns, idempotency, unknown outcomes)

Verified locally on Apple Silicon with Java 21. Maven reported 477 passing tests and two expected skips for scenarios the simulated UpiNet adapter does not support. All 12 lab scenarios passed. Some sections retain the original predictions and estimates.

Part of the Senior Architect Masterclass. Repository-wide files live in `../00-foundation/` ([README](../00-foundation/README.md), [ROADMAP](../00-foundation/ROADMAP.md), [PROGRESS](../00-foundation/PROGRESS.md), [LOCAL_ENVIRONMENT](../00-foundation/LOCAL_ENVIRONMENT.md),
[CAPACITY_MODEL](../00-foundation/CAPACITY_MODEL.md), [CLOUD_EQUIVALENCE](../00-foundation/CLOUD_EQUIVALENCE.md), [ARCHITECTURE_CATALOG](../00-foundation/ARCHITECTURE_CATALOG.md), [TECHNOLOGY_DECISION_MATRIX](../00-foundation/TECHNOLOGY_DECISION_MATRIX.md),
[repository SCENARIO_COVERAGE](../00-foundation/SCENARIO_COVERAGE.md)). The Week 05 scenario map is [SCENARIO_COVERAGE.md](SCENARIO_COVERAGE.md). Previous week: [Week 04 ParcelPath](../week-04/README.md). The design contract of this week is [GENERATION_BRIEF.md](GENERATION_BRIEF.md).

## 1. The business story (fictional)

PayPlay is the payment gateway of an invented online shop. A shopper pays an order with a simulated card, a UPI address or a wallet; the gateway routes the payment to one of four invented providers (CardCo, UpiNet, Walletly, ZenPay), keeps the state of the payment, answers a repeated request safely,
resolves a provider timeout by asking the provider afterwards, and refunds fully or partly when the merchant asks. Every provider, card, UPI address, wallet and order is invented and simulated inside the application; there is no real payment network, no real card number, no personal data and no secret in any file.
The "tokens" in the fixture (`tok_card_ok_001`) are fictional test constants, not credentials.

The fixture is three orders (`O1` = 99900, `O2` = 250000, `O3` = 4950 minor units of INR, that is INR 999.00, 2500.00 and 49.50) and no payments. Money is a `long` in minor units, INR only. Payment ids are `PAY-000001`, refund ids `RFD-000001`, receipts `RCT-000001`.
Everything is in memory; a restart re-creates the fixture and forgets every payment, idempotency key and webhook event id ([ADR-001](docs/adr/ADR-001-java-21-boot-4-mvc-single-module-in-memory.md), [17 section 8](docs/17-VERIFICATION.md) item 1).

The business promise: **a payment is charged once however often the request is repeated, an unclear outcome is recorded as unknown and resolved by evidence (never guessed as failed), a provider is switched or added without touching the orchestration, only a provider that certainly did nothing is ever failed over, and a callback changes a payment only when it is signed and new.**

The rest of the week is the engineering underneath: SOLID and GRASP mapped to real classes; the patterns Strategy (payment methods, routing, fees), Factory (provider creation), Adapter with Template Method (four vendors with deliberately incompatible APIs), Decorator (timeout guard, metrics), Observer (event bus), Builder (immutable requests) and State (the payment lifecycle);
dependency inversion enforced by a test that reads the imports; and the payment problems underneath all of them: idempotency, order-level duplicate guard, timeouts, reconciliation, signed webhooks, and the cost of turning an asynchronous provider into a bounded synchronous wait. A coupled if/else engine (the legacy engine) runs the same requests so you can SEE what each of those costs when it is missing.

| Symptom the business would notice | Planted cause (or property) in the lab | What the lab teaches |
|---|---|---|
| "The customer was charged twice" | Concurrent or repeated requests; the legacy engine and the non-idempotent Walletly API | Idempotency key plus order guard; vendor `charges` versus `uniqueMerchantRefs` as evidence (S05-03, S05-06) |
| "We cannot add a new provider without a release of the whole system" | One coupled class with provider names and vendor imports everywhere | Ports, adapters, blueprints and a factory; `changecost` counts provider mentions in `core` (S05-01, S05-06) |
| "The provider timed out, was the customer charged?" | Card `late` records a charge but answers too late; card `timeout` records nothing | UNKNOWN as an explicit state, reconciliation with the provider's own ledger, ledger mismatch report (S05-05) |
| "Our payment page hangs for UPI" | An asynchronous provider behind a synchronous façade | 202 PENDING plus a signed callback, or a bounded wait `waitMs`, and what the wait costs (S05-07) |
| "A fail-over made the customer pay twice" | A retry after an ambiguous answer | Fail over only on NOT_PROCESSED, never after UNKNOWN or DECLINED (S05-04) |
| "Support refunded more than was paid" | A per-call refund check only (legacy) | Cumulative refund guard, partial and full refund states, idempotent refunds (S05-08) |
| "A late callback flipped a paid order to failed" | An unsigned or unordered callback | HMAC-SHA256 signature, event-id dedupe, a state machine that refuses illegal moves (S05-09) |
| "One broken listener took down checkout" | A synchronous subscriber that throws | Observer with failure isolation, one receipt per payment (S05-10) |
| "Which pattern is where, and is it tested?" | Folklore | `GET /lab/patterns`, `ArchitectureRulesTest`, one ADR per decision (S05-11) |
| "Someone posted garbage, or read a secret in a log" | Malformed JSON, oversize body, wrong media type, a card-like instrument | Strict reader, uniform error body, 411/413/415, no instrument or secret echoed (S05-12) |

## 2. Architecture summary

Java 21, Spring Boot 4.0.0 (pinned, UNVERIFIED, check C-01), Spring MVC on the default Tomcat, Jackson 3, Maven single module without a wrapper, no database, no Docker, no extra library (JUnit 5 and the Spring Boot test starter only; no Mockito, no AssertJ, no ArchUnit). One process, one port.

```mermaid
flowchart LR
    Shop["Shopper or shop backend (curl)"] -->|"POST /api/v1/payments"| API["api: filters and controllers on 127.0.0.1:20501"]
    Ops["Operator"] -->|"POST /api/v1/admin/reconcile with X-Admin-Token"| API
    API --> Facade["PaymentFacade: the single seam"]
    Facade --> Svc["PaymentService: refactored engine"]
    Facade -.->|"payplay.engine=legacy, lab only"| Leg["LegacyPaymentProcessor: coupled baseline"]
    Svc --> Idem["IdempotencyRegistry and order guard"]
    Svc --> Route["SwitchableRouting: ByMethod, Failover, LowestFee"]
    Route --> Reg["ProviderRegistry built by ProviderFactory from Blueprints"]
    Reg --> Dec["Metered wraps TimeoutGuard wraps Adapter"]
    Dec --> Sim["SIMULATED INFRASTRUCTURE: CardCo, UpiNet, Walletly, ZenPay simulators in the same JVM"]
    Sim -.->|"signed callback by UpiNet"| Hook["POST /webhooks/provider"]
    Hook --> API
    Svc --> Bus["PaymentEventBus: audit, receipt, counter, faulty listeners"]
    Svc --> Rec["Reconciler: asks the provider's own ledger"]
```

The payment lifecycle (State pattern; 19 accepted transitions of the 80 state and trigger pairs, proved by `PaymentStateTableTest`):

```mermaid
stateDiagram-v2
    [*] --> CREATED
    CREATED --> PENDING: SENT
    CREATED --> FAILED: no provider could be tried
    PENDING --> SUCCEEDED: provider success or reconciled success
    PENDING --> DECLINED: provider decline or reconciled decline
    PENDING --> FAILED: provider failure or reconciled failure
    PENDING --> UNKNOWN: provider timeout
    UNKNOWN --> SUCCEEDED: callback or reconciled success
    UNKNOWN --> DECLINED: callback or reconciled decline
    UNKNOWN --> FAILED: callback or reconciled failure
    SUCCEEDED --> PARTIALLY_REFUNDED: partial refund
    SUCCEEDED --> REFUNDED: full refund
    PARTIALLY_REFUNDED --> PARTIALLY_REFUNDED: partial refund
    PARTIALLY_REFUNDED --> REFUNDED: refund reaches the amount
    DECLINED --> [*]
    FAILED --> [*]
    REFUNDED --> [*]
```

Where each pattern lives (details in [docs/03-ARCHITECTURE.md](docs/03-ARCHITECTURE.md), [docs/04-CONCEPTS.md](docs/04-CONCEPTS.md) and the ADRs):

| Pattern or principle | Where | Decision |
|---|---|---|
| Strategy | `core/method/*` (payment method handlers), `provider/routing/*`, `provider/fee/*` | [ADR-003](docs/adr/ADR-003-strategy-for-methods-routing-and-fees.md) |
| Factory and registry | `provider/ProviderFactory.java`, `ProviderBlueprint.java`, `ProviderRegistry.java` | [ADR-004](docs/adr/ADR-004-factory-and-registry-for-provider-creation.md) |
| Adapter and Template Method | `provider/AbstractProviderAdapter.java` and one adapter per vendor over `provider/vendor/*` | [ADR-005](docs/adr/ADR-005-adapter-per-vendor-with-template-method.md) |
| Decorator | `provider/decorator/TimeoutGuardProvider.java`, `MeteredProvider.java` | [ADR-006](docs/adr/ADR-006-decorators-for-timeout-and-metrics.md) |
| State | `domain/state/*`, `domain/Payment.java` | [ADR-007](docs/adr/ADR-007-state-pattern-for-payment-lifecycle.md) |
| Observer | `observer/*` | [ADR-008](docs/adr/ADR-008-observer-event-bus-with-failure-isolation.md) |
| Builder | `domain/PaymentRequest.java`, `port/ProviderCharge.java` | [ADR-009](docs/adr/ADR-009-builder-for-immutable-requests.md) |
| Dependency inversion, interface segregation | `port/*`, `ArchitectureRulesTest` | [ADR-010](docs/adr/ADR-010-dependency-inversion-ports-and-architecture-test.md) |
| Idempotency and order guard | `idempotency/IdempotencyRegistry.java`, `core/PaymentService.java` | [ADR-011](docs/adr/ADR-011-idempotency-key-and-order-level-duplicate-guard.md) |
| Unknown state and reconciliation | `core/Reconciler.java` | [ADR-012](docs/adr/ADR-012-unknown-state-and-reconciliation.md) |
| Fail-over only on NOT_PROCESSED | `core/PaymentService.java`, `provider/routing/FailoverRouting.java` | [ADR-013](docs/adr/ADR-013-failover-only-on-not-processed.md) |
| Signed webhooks, bounded wait | `core/WebhookProcessor.java`, `core/WebhookSigner.java`, `waitMs` | [ADR-014](docs/adr/ADR-014-signed-webhooks-and-bounded-wait-over-async-confirmation.md) |
| Coupled baseline kept (lab only) | `legacy/LegacyPaymentProcessor.java` | [ADR-015](docs/adr/ADR-015-coupled-legacy-baseline-kept-lab-only.md) |
| Loopback, secrets, lab endpoints | `config/StartupChecks.java`, `api/LabController.java`, `scripts/start.sh` | [ADR-016](docs/adr/ADR-016-loopback-secrets-and-lab-endpoints.md) |
| GRASP (Controller, Creator, Information Expert, Pure Fabrication, Indirection, Protected Variations) | across the packages; the mapping is in the concepts and walkthrough documents | [docs/04-CONCEPTS.md](docs/04-CONCEPTS.md), [docs/06-CODE-WALKTHROUGH.md](docs/06-CODE-WALKTHROUGH.md) |

## 3. Ports and runtime modes

| Port | What | When |
|---|---|---|
| 20501 | PayPlay: `/api/v1/**`, `/webhooks/{provider}`, `/actuator/health`, and `/lab/**` in lab mode; cleartext HTTP on `127.0.0.1` only | always while started |

There is exactly one process. The four providers are simulators inside it (SIMULATED INFRASTRUCTURE in every diagram); there is no second port, no TLS, no gRPC and no container. Start-time choices (all through `bash scripts/start.sh`, all in [docs/07-CONFIGURATION.md](docs/07-CONFIGURATION.md)):

| Choice | Values | Default | Note |
|---|---|---|---|
| Engine | `refactored`, `legacy` | `refactored` | `legacy` is the coupled lab baseline and is refused without `--lab` |
| Routing | `BY_METHOD`, `FAILOVER`, `LOWEST_FEE` | `BY_METHOD` | switchable at run time in lab mode |
| Providers | any of `cardco`, `upinet`, `walletly`, `zenpay` | `cardco,upinet,walletly` | adding `zenpay` is the "new provider" of S05-01 |
| Lab mode | `--lab` | off | enables `/lab/**` (no token, loopback only) |
| Provider timeout | `--timeout-ms` 1..10000 | 800 | S05-05 uses 300 |
| Reconcile minimum age | `--min-age-ms` 0..3600000 | 0 | |
| Heap | `--heap` | `512m` | or `PAYPLAY_HEAP` |

## 4. Interfaces

### 4.1 REST (`http://127.0.0.1:20501`, base path `/api/v1`, JSON, UTF-8)

Every error has the body `{"status":409,"error":"order_already_paid","message":"..."}`; no body contains a stack trace, a class name or the instrument. Every `/api/v1` response carries `X-Request-Id` and `Cache-Control: no-store`. A `POST` needs `Content-Length` (411 `length_required`),
at most 4096 bytes (413 `payload_too_large`) and `Content-Type: application/json` (415 `unsupported_media_type`); the size and length check answers before any token or JSON check. Full request and response shapes are in [docs/08-RUNBOOK.md](docs/08-RUNBOOK.md) section 5 and [docs/01-REQUIREMENTS.md](docs/01-REQUIREMENTS.md).

| Endpoint | Purpose | Key rules |
|---|---|---|
| `POST /api/v1/payments` | Create a payment | Header `Idempotency-Key` `^[A-Za-z0-9._-]{8,64}$`; optional `?waitMs=0..5000`; body `orderId`, `amount`, `currency` (INR), `method` (CARD, UPI, WALLET), `instrument`, optional `provider`. 201 final (SUCCEEDED, DECLINED, FAILED), 202 not final (PENDING, UNKNOWN), 200 replay with `Idempotent-Replay: true` |
| `GET /api/v1/payments/{id}` | Read a payment | 400 `invalid_payment_id`, 404 `payment_not_found` |
| `GET /api/v1/payments?orderId=O1` | Payments of an order | 400 `invalid_order_id`, 404 `unknown_order` |
| `GET /api/v1/payments/{id}/events` | State changes with `seq` from 1 | |
| `POST /api/v1/payments/{id}/refunds` | Refund fully or partly | Header `Idempotency-Key`; body `amount`, `reason` (1..100 characters); 201, replay 200; 409 `invalid_refund_state`, 422 `refund_exceeds_captured`, 422 `refund_declined`, 502 `provider_unavailable` |
| `GET /api/v1/providers` | The enabled providers | ascending by name; methods, `asynchronous`, fee description |
| `POST /webhooks/{provider}` | Simulated provider callback | Header `X-Provider-Signature` (lower-case hex HMAC-SHA256 of the raw body); body `eventId`, `merchantRef`, `event` (`payment.succeeded`, `payment.declined`, `payment.failed`); 200 `applied`, `duplicate` or `ignored`; 401, 400, 404 |
| `POST /api/v1/admin/reconcile` | Resolve PENDING and UNKNOWN payments | Header `X-Admin-Token`; 503 `admin_disabled` without a configured token; 401 `unauthorized`; 200 `ReconcileReport` |
| `GET /actuator/health` | Readiness | `{"status":"UP"}`, no details |

Simulated instruments (fictional constants; the three digits can be any): cards `tok_card_(ok|decline|slow|timeout|late|error)_001`, UPI `(ok|slow|fail|never)001@payplay`, wallets `wal_(ok|low|timeout|late|error)_001`. What each keyword does is in [docs/08-RUNBOOK.md](docs/08-RUNBOOK.md) and the simulator table of [docs/03-ARCHITECTURE.md](docs/03-ARCHITECTURE.md).

### 4.2 Lab endpoints (only with `--lab`; otherwise 404 `not_found` for every method)

`GET /lab/stats` (`?format=flat`), `POST /lab/stats/reset`, `POST /lab/reset`, `GET` and `POST /lab/config?routing=...`, `GET /lab/vendors`, `POST /lab/vendors/{name}/mode?mode=UP|DOWN|SLOW[&delayMs=N]`, `POST /lab/vendors/reset`, `POST /lab/listeners/faulty?enabled=true|false`, `GET /lab/patterns`.
They have no token and rely on loopback only (known defect 12); never leave lab mode on overnight.

### 4.3 The lab tool

`bash scripts/tool.sh <command> ...` runs a JDK-only program (`java -cp target/classes com.senior.payplay.lab.Cli`): `duplicates` (release N concurrent requests together, same key or different keys), `webhook` (send a signed callback; the secret is read only from a file), `timeline` (poll a payment until it is no longer pending),
`changecost` (count branches, provider mentions and vendor imports in `core` and `legacy`). Output is `key=value` lines ending in `result=done`; exit 0 ok, 2 usage error, 3 a request could not be made.

## 5. Prerequisites

| Need | Version | Note |
|---|---|---|
| macOS on Apple Silicon | current | the target; bash 3.2 runs the scripts |
| JDK | 21 | the scripts accept major version 21 only and never read or set `JAVA_HOME` |
| Maven | 3.9.x | no wrapper is committed; internet access on the first build |
| curl | as shipped | `-K -` stdin configuration is used for the admin token |
| `od`, `tr`, `awk`, `sed`, `grep`, `ps`, `lsof` | as shipped | secret generation and port hints |
| Docker, a database | not needed | |

The full list, the `JAVA_HOME` trap and the first-run checklist with the evidence to paste back are in [docs/02-SETUP.md](docs/02-SETUP.md).

## 6. Quick start

All commands run from `week-05`. The parent folder name contains a space: quote paths in your own shell.

### 6.1 Check the tools

```bash
# working directory: week-05
java -version
mvn -v
for f in scripts/*.sh scenarios/*.sh; do /bin/bash -n "$f" || echo "SYNTAX ERROR: $f"; done
```

### 6.2 Build

```bash
# working directory: week-05
bash scripts/build.sh
```

PREDICTED: `[payplay] build complete` and the two artefacts `target/payplay.jar` and `target/classes/com/senior/payplay/lab/Cli.class`. If Spring Boot 4.0.0 does not resolve, see check C-01 and known defect 26 (pin 4.0.3).

### 6.3 Run the tests (optional, needs no running application)

```bash
# working directory: week-05
bash scripts/test.sh
```

PREDICTED: `failures=0 errors=0 skipped=2` and `maven_exit_status=0` (437 declared tests, about 479 executions because the adapter contract tests run once per adapter, known defect 21). The Spring tests start their own server on a random port; port 20501 is not touched.

### 6.4 Start

```bash
# working directory: week-05
bash scripts/start.sh --lab
```

PREDICTED last line: `started engine=refactored routing=BY_METHOD providers=cardco,upinet,walletly lab=true url=http://127.0.0.1:20501`. New secrets are written to `.run/webhook-secret` and `.run/admin-token` (mode 600, never printed).

### 6.5 Seed and health

```bash
# working directory: week-05
bash scripts/seed.sh
bash scripts/health.sh
```

PREDICTED: `{"status":"reset","orders":3}`; then `engine=refactored`, `routing=BY_METHOD`, `providers=cardco,upinet,walletly`, `lab=true`, `app=UP`, `HEALTHY` (exit 0; exit 1 when started but not UP, exit 2 when nothing runs).

### 6.6 The first requests, by hand

```bash
# working directory: week-05
curl -sS http://127.0.0.1:20501/api/v1/providers
curl -sS -i -X POST "http://127.0.0.1:20501/api/v1/payments" \
  -H 'Idempotency-Key: readme-pay-0001' -H 'Content-Type: application/json' \
  --data-raw '{"orderId":"O1","amount":99900,"currency":"INR","method":"CARD","instrument":"tok_card_ok_001"}'
```

PREDICTED: the first lists three providers; the second answers `201` with `"paymentId":"PAY-000001"`, `"provider":"cardco"`, `"fee":1998`, `"status":"SUCCEEDED"`. Run the second command again unchanged: `200` with `Idempotent-Replay: true` and the same payment (one charge for two requests).
More requests (UPI and the bounded wait, refunds, signed callbacks, the admin reconciliation) with predicted answers: [docs/08-RUNBOOK.md](docs/08-RUNBOOK.md) section 5.

### 6.7 Scenarios

```bash
# working directory: week-05
bash scripts/run-scenario.sh list
bash scripts/run-scenario.sh S05-03
bash scripts/run-scenario.sh all
```

A single run uses the application that is already running (`bash scripts/start.sh --lab`); scenarios that need another configuration restart it themselves and restore the default at the end. `all` prepares each scenario, runs the twelve in order, stops the application and prints `passed=N failed=M skipped=K total=12`.

### 6.8 Stop

```bash
# working directory: week-05
bash scripts/stop.sh
```

## 7. Scenarios

Each scenario script has the full header (business impact, prerequisites, commands, assertions, PREDICTED outcome, hypotheses, fix, rollback, cleanup, runtime ESTIMATE, production adaptation); the narrative is in [docs/09-SCENARIOS.md](docs/09-SCENARIOS.md). Assertion counts are from the scenario headers; none was run.

| ID | Title | Application state it needs | Assertions | What it proves |
|---|---|---|---|---|
| S05-01 | Add a provider without changing the orchestration | restarts itself: default, then with `zenpay` | 11 | a fourth provider appears by configuration alone; `core` mentions no provider and imports no vendor |
| S05-02 | Strategy: payment method handlers, routing and fee strategies | default, restarts itself with `zenpay` | 18 | three methods route to three providers with fees 1998, 0, 999; routing switches at run time; a hint wins in every mode |
| S05-03 | Duplicate payment produces one charge | default `--lab` running | 15 | 20 concurrent same-key requests create one payment and one vendor charge; 20 different keys leave one SUCCEEDED payment |
| S05-04 | Provider failure: fail fast, or fail over only when nothing was charged | default, restarts itself with `zenpay` | 15 | DOWN fails fast, FAILOVER succeeds on zenpay, a late card is UNKNOWN with no fail-over |
| S05-05 | Provider timeout: explicit unknown state and reconciliation | restarts itself with `--timeout-ms 300` | 20 | UNKNOWN while a charge exists, replay stays UNKNOWN, new key refused, reconciliation resolves it; nothing charged resolves to FAILED |
| S05-06 | Coupled baseline versus refactor | restarts itself: default, then `--engine legacy --lab` | 11 | same happy path on both engines; the legacy engine double charges and treats a timeout as failure; `changecost` columns |
| S05-07 | Synchronous versus asynchronous confirmation | default `--lab` running | 16 | card immediate; UPI pending then confirmed; `waitMs` turns the wait synchronous; a lost callback needs reconciliation; times are REPORT ONLY |
| S05-08 | Invalid refunds are rejected | default `--lab` running | 15 | state, amount and cumulative checks; partial then full refund; replay does not refund twice |
| S05-09 | The state machine and webhook safety | default `--lab` running | 18 | event history, duplicate, late, foreign and unsigned callbacks change nothing they must not |
| S05-10 | Observer: listeners observe, never break the payment | default `--lab` running | 15 | audit trail, one receipt, a failing listener is isolated and counted |
| S05-11 | Every pattern has code and a test | default `--lab` running | 17 | `GET /lab/patterns` lists 11 groups with every class present; `ArchitectureRulesTest` passes |
| S05-12 | Input hardening and secrets | default `--lab` running | 19 | twelve bad inputs with exact statuses; no internals, instrument or secret in any body or in the log |

The total is 190 assertions.

## 8. How to read results

- A scenario PASS proves only what it asserts: a status, an error code, a count, a bound, an equality. It does not prove that the system is fast, safe or production ready.
- Timings are REPORT ONLY unless a scenario header says otherwise. The only timing assertions are generous bounds (for example UNKNOWN within 2500 ms for a 300 ms timeout, check C-13; a slow UPI confirmation of at least 1000 ms of wall clock, PREDICTED about 1500). On a laptop, loopback numbers are small and noisy.
- Never declare a winner in advance. The predicted directions are in the documents with their reasoning and with the condition that would make them wrong. The comparison of the two engines is on behaviour (charges, statuses, branch counts), not on speed.
- Compare the gateway with the provider, not with itself: `charges` equal to `uniqueMerchantRefs` in `GET /lab/vendors` means no double charge; `charges` above it proves one. A payment that is UNKNOWN is not a failure and not a success until a provider answer, a verified callback or a reconciliation says so.
- When a result disagrees with a prediction, the documents say what to check first (the check IDs C-01 .. C-20 in [docs/17-VERIFICATION.md](docs/17-VERIFICATION.md)) before blaming the code.

## 9. Safe handling of artefacts and the destructive reset

`.run/` holds the pid file, the per-start webhook secret (`.run/webhook-secret`, mode 600) and admin token (`.run/admin-token`, mode 600), the small state files (`port`, `lab`, `engine`, `routing`, `providers`), logs and results. The two secrets are random at every start and are visible to the same OS user
through `ps eww` (the JVM environment) and the mode 600 files: acceptable for a local laboratory, wrong for production ([docs/12-SECURITY.md](docs/12-SECURITY.md), known defect 14). Heap dumps and Java Flight Recorder files, if you take them, may contain the process environment and therefore both secrets.
Treat `.run/` as sensitive; it is git-ignored together with `target/`, `.env`, `*.hprof`, `*.jfr` and `*.log`. Never paste a secret, the output of `ps eww`, `env` or a copy of `.run/` into a ticket or a chat; the first-run checklist in [docs/02-SETUP.md](docs/02-SETUP.md) lists what is safe to share.

```bash
# working directory: week-05
bash scripts/reset.sh --yes
```

The reset is destructive and opt-in: without `--yes` nothing happens. It stops the application, then deletes only `<project>/.run` (after checking that it is a real directory, not a symbolic link, whose resolved path is exactly `<project>/.run`). Sources and `target/` are untouched. There is no database and no container to clean up.
`bash scripts/stop.sh` (idempotent) keeps the secret files and logs; `POST /lab/reset` and a restart forget payments (what resets what is a table in [docs/08-RUNBOOK.md](docs/08-RUNBOOK.md) section 4).

## 10. Repository map

```text
week-05/
  README.md                       this file
  SCENARIO_COVERAGE.md            requirement to scenario to test map for this week
  GENERATION_BRIEF.md             design contract and known-defects list for the generation tools and authors
  pom.xml                         Maven single module payplay (Spring Boot 4.0.0, Java 21; UNVERIFIED); finalName payplay
  env.example                     template for .env (PAYPLAY_HEAP only; no secret)
  .gitignore, .gitattributes
  src/main/java/com/senior/payplay/
    domain/ domain/state/         Payment aggregate, statuses, triggers, orders, exceptions; one class per state
    idempotency/                  IdempotencyRegistry
    observer/                     PaymentEventBus, listeners (audit, receipt, counter, faulty), Receipt
    core/ core/method/ core/view/ PaymentFacade, PaymentService, Reconciler, WebhookProcessor, WebhookSigner, validation, method handlers, views
    port/                         ChargePort, RefundPort, StatusPort, PaymentProvider, ProviderResult, ProviderCharge ...
    provider/                     ProviderFactory, ProviderRegistry, AbstractProviderAdapter, four adapters and blueprints
    provider/decorator/           TimeoutGuardProvider, MeteredProvider, ProviderMetrics
    provider/routing/ provider/fee/   routing strategies; fee policies
    provider/vendor/              the four simulated vendors with their own request and response types
    legacy/                       LegacyPaymentProcessor (the coupled baseline, lab only)
    lab/                          Cli (duplicates, webhook, timeline, changecost) and helpers
    api/                          filters, controllers, exception handler, lab controllers
    config/                       PayPlayProperties, ServiceBeans, StartupChecks, InProcessWebhookEmitter, ServiceStats, LabResetService, PatternCatalog
  src/main/resources/application.properties
  src/test/java/...               437 declared @Test methods in 63 test classes (mirror of the main packages)
  scripts/                        lib, build, start, stop, health, seed, test, run-scenario, tool, reset (10 .sh files)
  scenarios/                      S05-01.sh .. S05-12.sh
  docs/                           22 documents (06a-06c are tool-generated listings) and adr/
  .run/                           created at run time: app.pid, port, lab, engine, routing, providers, webhook-secret, admin-token, logs/, results/ (git-ignored)
```

Build products used by the scripts: `target/payplay.jar` (`java -jar`, the repackaged Spring Boot jar) and `target/classes` (`java -cp`, for the lab tool, JDK classes only).

## 11. Documentation map

| Document | Contents |
|---|---|
| [docs/01-REQUIREMENTS.md](docs/01-REQUIREMENTS.md) | Actors, use cases, FR/NFR/INV/AC identifiers, acceptance matrix, assumptions, scope and exclusions, spec trace |
| [docs/02-SETUP.md](docs/02-SETUP.md) | macOS Apple Silicon setup, first build, first-run checklist and evidence to paste back, every script with usage, the `.run/` layout, troubleshooting |
| [docs/03-ARCHITECTURE.md](docs/03-ARCHITECTURE.md) | Packages, patterns with real code, Mermaid flows for payment, fail-over, callback and reconciliation, the simulators, the legacy engine |
| [docs/04-CONCEPTS.md](docs/04-CONCEPTS.md) | Study guide: SOLID, GRASP, the patterns, idempotency, unknown outcomes, reconciliation, signed webhooks, synchronous versus asynchronous confirmation |
| [docs/05-NOTES.md](docs/05-NOTES.md) | Study notes, formulas, mental models, production checklist, anti-patterns, glossary |
| [docs/06-CODE-WALKTHROUGH.md](docs/06-CODE-WALKTHROUGH.md) | File-by-file and method-by-method explanation |
| [docs/06a-SOURCE-LISTING-MAIN.md](docs/06a-SOURCE-LISTING-MAIN.md) | Generated full listing of the main sources and resources |
| [docs/06b-SOURCE-LISTING-TEST.md](docs/06b-SOURCE-LISTING-TEST.md) | Generated full listing of the tests |
| [docs/06c-SOURCE-LISTING-SCRIPTS.md](docs/06c-SOURCE-LISTING-SCRIPTS.md) | Generated full listing of scripts and scenarios |
| [docs/07-CONFIGURATION.md](docs/07-CONFIGURATION.md) | Every property, environment variable and script option, validation, secret handling, restart matrix |
| [docs/08-RUNBOOK.md](docs/08-RUNBOOK.md) | Start order, readiness, sample requests, lab mode, statistics, reconciling an UNKNOWN payment, the vendor DOWN drill, what resets what, troubleshooting tree and table |
| [docs/09-SCENARIOS.md](docs/09-SCENARIOS.md) | S05-01 .. S05-12 in full |
| [docs/10-TESTING.md](docs/10-TESTING.md) | Every test class and test, determinism, limitations, pending tests |
| [docs/11-PERFORMANCE.md](docs/11-PERFORMANCE.md) | Workload assumptions, the cost of a synchronous wait, load profiles, blank result templates |
| [docs/12-SECURITY.md](docs/12-SECURITY.md) | Threat model, trust boundaries, abuse cases, lab-only shortcuts, residual risks |
| [docs/13-QUESTIONS.md](docs/13-QUESTIONS.md) | Interview questions with answers and senior-architect defence questions |
| [docs/14-CLOUD-MAPPING.md](docs/14-CLOUD-MAPPING.md) | Production cloud services versus local substitutes |
| [docs/15-LEADERSHIP.md](docs/15-LEADERSHIP.md) | Stakeholders, ADR defence, delegation, risk register, estimation, incident communication |
| [docs/16-DAILY-LESSONS.md](docs/16-DAILY-LESSONS.md) | Daily sessions, optional revision day, mastery rubric |
| [docs/17-VERIFICATION.md](docs/17-VERIFICATION.md) | Checks C-01 .. C-20, known defects and limitations (section 8), results template |
| [docs/18-TECHNOLOGY-COMPARISONS.md](docs/18-TECHNOLOGY-COMPARISONS.md) | Technology and design alternatives with predicted directions and blank tables |
| [docs/19-CAPACITY-PLANNING.md](docs/19-CAPACITY-PLANNING.md) | Traffic model, thread and wait budgets, scaling stages; see also [CAPACITY_MODEL](../00-foundation/CAPACITY_MODEL.md) |
| [docs/20-INCIDENTS-AND-RCA.md](docs/20-INCIDENTS-AND-RCA.md) | Scenario runbooks, decision trees, blameless postmortems |
| [docs/21-MIGRATION-AND-EVOLUTION.md](docs/21-MIGRATION-AND-EVOLUTION.md) | Triggers to evolve, compatibility, rollout, rollback |
| [docs/22-DECISION-DEFENSE.md](docs/22-DECISION-DEFENSE.md) | Stakeholder challenges, competing proposals, reversal conditions |
| [SCENARIO_COVERAGE.md](SCENARIO_COVERAGE.md) | Requirement to scenario to test map for this week |

Architecture decision records ([index](docs/adr/README.md)):

| ADR | Decision |
|---|---|
| [ADR-001](docs/adr/ADR-001-java-21-boot-4-mvc-single-module-in-memory.md) | Java 21, Spring Boot 4, Spring MVC, a single Maven module, state in memory |
| [ADR-002](docs/adr/ADR-002-money-as-long-minor-units-inr-only.md) | Money as `long` minor units, INR only |
| [ADR-003](docs/adr/ADR-003-strategy-for-methods-routing-and-fees.md) | Strategy for payment methods, routing and fees |
| [ADR-004](docs/adr/ADR-004-factory-and-registry-for-provider-creation.md) | Factory and registry for provider creation |
| [ADR-005](docs/adr/ADR-005-adapter-per-vendor-with-template-method.md) | One adapter per vendor with a Template Method |
| [ADR-006](docs/adr/ADR-006-decorators-for-timeout-and-metrics.md) | Decorators for timeout and metrics |
| [ADR-007](docs/adr/ADR-007-state-pattern-for-payment-lifecycle.md) | State pattern for the payment lifecycle |
| [ADR-008](docs/adr/ADR-008-observer-event-bus-with-failure-isolation.md) | Observer event bus with failure isolation |
| [ADR-009](docs/adr/ADR-009-builder-for-immutable-requests.md) | Builder for immutable requests |
| [ADR-010](docs/adr/ADR-010-dependency-inversion-ports-and-architecture-test.md) | Dependency inversion: ports and an architecture test |
| [ADR-011](docs/adr/ADR-011-idempotency-key-and-order-level-duplicate-guard.md) | Idempotency key and an order-level duplicate guard |
| [ADR-012](docs/adr/ADR-012-unknown-state-and-reconciliation.md) | An explicit unknown state and reconciliation |
| [ADR-013](docs/adr/ADR-013-failover-only-on-not-processed.md) | Fail over only on NOT_PROCESSED |
| [ADR-014](docs/adr/ADR-014-signed-webhooks-and-bounded-wait-over-async-confirmation.md) | Signed webhooks and a bounded wait over asynchronous confirmation |
| [ADR-015](docs/adr/ADR-015-coupled-legacy-baseline-kept-lab-only.md) | The coupled legacy baseline kept, lab only |
| [ADR-016](docs/adr/ADR-016-loopback-secrets-and-lab-endpoints.md) | Loopback binding, per-start secrets and lab endpoints |

The complete source, scripts, scenarios and tests are printed in the generated volumes 06a, 06b and 06c, linked from [docs/06-CODE-WALKTHROUGH.md](docs/06-CODE-WALKTHROUGH.md).

## 12. Honest status and limitations

| Item | Status | Note |
|---|---|---|
| Source code (`src/main`) | GENERATED / NOT EXECUTED | Never compiled. Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 API shapes are UNVERIFIED (checks C-01, C-02, C-03) |
| Tests (437 declared `@Test`; about 479 executions PREDICTED to pass, `skipped=2`) | GENERATED / NOT EXECUTED | The totals are predictions recounted by reading the files, not by running them. Per group: domain, state, idempotency and observer 85; core 99; port and provider 115 (157 executions); legacy and lab 54; api, config and architecture 84 |
| Scripts (bash 3.2 style) | GENERATED / NOT EXECUTED | Never run, not even syntax-checked by a shell (checks C-09, C-10) |
| Scenarios S05-01 .. S05-12 (190 assertions) | GENERATED / NOT EXECUTED | All expectations are PREDICTIONS; timing bounds are generous and checked by C-13 |
| Maven resolution (Spring Boot 4.0.0 and its starters) | UNVERIFIED | Check C-01; fall back to 4.0.3 if 4.0.0 does not resolve (known defect 26) |
| Jackson 3 strict reader, `@ConfigurationProperties` binding of records and the environment placeholders | UNVERIFIED | Checks C-02, C-03, C-12 |
| Cancellation of the guard's future interrupting the simulators; the async scheduler thread; timing tolerances | UNVERIFIED | Checks C-05, C-06, C-13 |
| `@ConditionalOnProperty` engine switch and the lazy webhook emitter; `Class.forName` inside the fat jar | UNVERIFIED | Checks C-17, C-20 |
| macOS tools (`curl -K -`, `od`, `ps`, `lsof`) and bash 3.2 | UNVERIFIED | Checks C-09, C-10, C-11 |
| Performance numbers | None exist | Every measurement table is blank; see [docs/11-PERFORMANCE.md](docs/11-PERFORMANCE.md) and [docs/07-CONFIGURATION.md](docs/07-CONFIGURATION.md) section 17 |
| Static review rounds | Done by reading only | Reviewers recounted the declared tests and the scenario assertions, read every script, and applied the fixes of known defect 27; nothing was compiled or run after the fixes |
| Maven wrapper | Not generated | Generate on the Mac if you want one, see [docs/02-SETUP.md](docs/02-SETUP.md) |
| Not demonstrated | Out of scope | A real provider, a database or any durable storage, multiple instances, retries with backoff, a circuit breaker, a bulkhead, scheduled reconciliation, chargebacks, multi-currency, fraud checks, 3-D Secure, a real card number |
| Documents (22 plus ADRs) | GENERATED | Static consistency review only |
| `.executed` marker | Absent | Create it only after your own runs, see [LOCAL_ENVIRONMENT](../00-foundation/LOCAL_ENVIRONMENT.md) |

Known limitations (the numbering is that of [17 section 8](docs/17-VERIFICATION.md); items 1 to 26 are OPEN, item 27 is FIXED in the files by static reading only):

| # | Limitation | Status |
|---|---|---|
| 1 | State in memory: a restart forgets payments, idempotency keys and event ids; no multi-instance idempotency | OPEN |
| 2 | The providers are in-process simulators with invented APIs; no network, TLS or vendor authentication | OPEN |
| 3 | One shared HMAC secret, no timestamp or replay window; the event-id store is unbounded | OPEN |
| 4 | Reconciliation runs only when called; no schedule, backoff or alert | OPEN |
| 5 | One currency, one capture per payment; no chargebacks, fraud checks or 3-D Secure | OPEN |
| 6 | The legacy engine is defective on purpose; its defects are the lesson | OPEN |
| 7 | The idempotency registry has no expiry and no size bound | OPEN |
| 8 | The timeout guard has no bulkhead: abandoned vendor calls can accumulate | OPEN |
| 9 | A refund that timed out at the vendor is invisible until retried (the vendor dedupes by refund reference) | OPEN |
| 10 | One shared admin token; no rotation, per-operator identity or rate limit | OPEN |
| 11 | The event bus is synchronous: a slow listener slows the payment | OPEN |
| 12 | `/lab/**` has no token; DNS rebinding and a visited web page can reach the lab POST endpoints while lab mode is on | OPEN |
| 13 | The pattern density is for teaching; a small real gateway would use fewer patterns | OPEN |
| 14 | Secrets are visible to the same OS user through `ps eww` and the mode 600 files | OPEN |
| 15 | Container-level rejections use Boot's error body; the handler adds `not_acceptable` and `request_error` | OPEN |
| 16 | `ledgerMismatches` can show a false line for a SUCCEEDED payment while a vendor is DOWN or slow | OPEN |
| 17 | A payment decided by a webhook during a reconciliation is counted in `stillUnknown`; a shut-down guard executor would answer `provider_closed` | OPEN |
| 18 | The per-payment refund lock is held across the provider refund call | OPEN |
| 19 | `/lab/reset` is not atomic against requests in flight | OPEN |
| 20 | Three refund error texts exist twice (`core/Errors` and `domain/Payment`) | OPEN |
| 21 | `UpiNetAdapterContractTest` skips 2 inherited tests; the 115 declared provider tests execute as 157 | OPEN |
| 22 | `lib.sh need_cmd` exits 1 for a missing tool where the convention says 2 | OPEN |
| 23 | In-process UPI confirmations call a webhook endpoint the legacy engine lacks (cosmetic, lab only) | OPEN |
| 24 | A bad body is reported (`invalid_request`) before a bad Idempotency-Key | OPEN |
| 25 | `ProviderFactory` can leak its executor if its constructor throws; `ProviderMetrics.reset()` can lose in-flight increments; `provider` and `provider.vendor` form an allowed package cycle | OPEN |
| 26 | Spring Boot 4.0.0 was not resolvable locally for verification; pin 4.0.3 if it does not resolve | OPEN |
| 27 | Static review fixes (S05-12 duplicate header, S05-07 wall-clock timing, S05-09 polling, EXIT-trap resets, test and message fixes, `Locale.ROOT`) | FIXED |

Verification order and the results template: [docs/17-VERIFICATION.md](docs/17-VERIFICATION.md).
