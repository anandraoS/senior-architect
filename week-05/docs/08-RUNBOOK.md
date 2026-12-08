# 08 - Runbook (Week 05, PayPlay)

Status: GENERATED / NOT EXECUTED. Every command was written by reading the scripts and the code; every response, log line and number below is PREDICTED (derived from the code and the fixture) or ILLUSTRATIVE (an invented example value such as a pid, a request id or a timestamp that depends on the run).
Nothing was compiled or started, so nothing here has been observed. Commands that depend on macOS, JDK output formats, Maven resolution, or Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 behaviour are marked "verify on the Mac" and name a check id (C-01 .. C-20, defined in [17-VERIFICATION.md](17-VERIFICATION.md)).
All data is fictional (providers CardCo, UpiNet, Walletly and ZenPay, cards, UPI addresses, wallets and orders are invented and simulated inside the application) and no real payment network, card number or personal data is involved. No secret is written in this document: the webhook secret and the admin token are generated per start into `.run/`.

Related: configuration keys and flags in [07-CONFIGURATION.md](07-CONFIGURATION.md), the code behind each response in [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md), the scenarios in [09-SCENARIOS.md](09-SCENARIOS.md), the test strategy in [10-TESTING.md](10-TESTING.md),
first-time setup in [02-SETUP.md](02-SETUP.md), incident write-ups in [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), the security notes in [12-SECURITY.md](12-SECURITY.md), the performance method in [11-PERFORMANCE.md](11-PERFORMANCE.md), the design reasoning for unknown outcomes in
[ADR-012](adr/ADR-012-unknown-state-and-reconciliation.md) and for failover in [ADR-013](adr/ADR-013-failover-only-on-not-processed.md), and the local environment of the whole curriculum in [LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md).
"Known defect N" means "[17 section 8](17-VERIFICATION.md) item N".

Contents: 1 Conventions, 2 Bootstrap, 3 Build, start, runtime recipes and readiness, 4 Seed and reset of the fixture, 5 Sample requests with predicted responses, 6 Lab mode: configuration, routing and vendor modes, 7 Reading the statistics,
8 Procedure: reconcile an UNKNOWN or stuck payment, 9 Drill: a vendor goes DOWN, 10 Drill: a vendor is slow, a callback is lost, a listener fails, 11 Restarting, 12 Scenarios and tests, 13 Lab tools, 14 Stop, reset and what resets what,
15 Backup and restore (not applicable), 16 Troubleshooting tree, 17 Symptom table, 18 Command cheat sheet, 19 Daily checklist.

---

## 1. Conventions

- Working directory is `week-05` unless a block says otherwise. The folder name of the curriculum contains a space, so quote it:

```bash
# working directory: anywhere (adjust to where the folder was copied)
cd "$HOME/Downloads/senior -architect/senior-architect/week-05"
```

- Scripts are invoked as `bash scripts/<name>.sh` (no execute bit needed). Everything is bound to `127.0.0.1`. There is ONE process and ONE port; there is no `--port` option:

| Port | What | When |
|---|---|---|
| 20501 | the PayPlay application: `/api/v1/**`, `/webhooks/{provider}`, `/actuator/health`, and `/lab/**` in lab mode; cleartext HTTP/1.1 | always while started |

- There is no database, no Docker, no TLS, no gRPC and no second process. The four providers are in-process simulators of the same JVM (labelled SIMULATED INFRASTRUCTURE in every diagram). State is in memory ([ADR-001](adr/ADR-001-java-21-boot-4-mvc-single-module-in-memory.md), known defect 1): a restart forgets payments,
  idempotency keys and webhook event ids and re-creates the fixture (orders O1 = 99900, O2 = 250000, O3 = 4950 minor units of INR; no payments).
- Base URL in the examples: `http://127.0.0.1:20501`. The scripts read `.run/port` by themselves; for hand-typed commands the port is always 20501.
- Money is a `long` in minor units (INR, 100 minor units per rupee), so O1 = 99900 means INR 999.00. Payment ids look like `PAY-000001`, refund ids `RFD-000001`, receipts `RCT-000001`. An idempotency key must match `^[A-Za-z0-9._-]{8,64}$` and is remembered until the next restart or `POST /lab/reset`.
- The admin token and the webhook secret are NEVER put on a command line. The only patterns used here are curl's stdin configuration (the idea of `admin_token_config` in `scripts/lib.sh`) and the lab tool's `--secret-file`:

```bash
# working directory: week-05  (the token is read from .run/admin-token and travels over standard input)
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -sS -K - -X POST \
  "http://127.0.0.1:20501/api/v1/admin/reconcile" -H 'Content-Type: application/json' --data-raw ''
```

  `printf` is a shell builtin, so the token is in no argument list that `ps` can show; the `cat` inside the command substitution receives only a file name (verify on the Mac, check C-10). Never echo the token, never paste it into a ticket or a chat. The `--data-raw ''` makes curl send
  `Content-Length: 0`, which the body-limit filter requires on every `POST` under `/api/v1/` (a missing length is 411).
- "PREDICTED" means read from the code, not observed. Replace the prediction by what you see and record any difference in [17-VERIFICATION.md](17-VERIFICATION.md).
- macOS is the target (bash 3.2, BSD tools). The scripts avoid GNU-only options, but `lsof`, `curl` flags and `ps` output are checked only on the Mac (checks C-09, C-10). Under Git Bash on Windows everything is UNVERIFIED.
- Responses in this document are shown compact; the application writes compact JSON. Property order is the record order of the view class. `null` properties are written as `null` (UNVERIFIED: no inclusion setting was found in the code, check C-02).

---

## 2. Bootstrap

First-time preparation is in [02-SETUP.md](02-SETUP.md). The short form, each line with its expected result:

```bash
# working directory: week-05
java -version 2>&1 | sed -n '1,2p'     # a line with version "21..." (the scripts parse the major version and refuse anything else)
mvn -v | sed -n '1p'                   # Maven 3.9.x on Java 21 (no wrapper is committed)
command -v curl od tr lsof             # all four are on macOS; lsof is optional (only a hint when the port is busy)
bash -n scripts/lib.sh && bash -n scripts/start.sh && echo syntax-ok    # a syntax check only, runs nothing
```

The scripts never read or set `JAVA_HOME`: whatever `java` and `mvn` are on `PATH` are used, and `java` must be major version 21 (`require_java21` stops with a message otherwise).

---

## 3. Build, start, runtime recipes and readiness

### 3.1 Build

```bash
# working directory: week-05
bash scripts/build.sh
```

PREDICTED output (standard error, prefix `[payplay]`; the first run downloads dependencies and needs internet, check C-01):

```text
[payplay] building: mvn -q -Dmaven.test.skip=true package   (in <path>/week-05)
[payplay] artefact ok:      target/payplay.jar
[payplay] artefact ok:      target/classes/com/senior/payplay/lab/Cli.class
[payplay] build complete
```

Tests are neither compiled nor run by `build.sh`. `start.sh`, `tool.sh` and every scenario call `ensure_built` themselves, so a separate build is optional (it compares the times of `src/main` and `pom.xml` with the artefacts; a change under `src/test` does not trigger a build).

### 3.2 start.sh: flags

```bash
# working directory: week-05
bash scripts/start.sh [--engine refactored|legacy] [--routing BY_METHOD|FAILOVER|LOWEST_FEE] [--providers a,b,c] [--lab] [--timeout-ms N] [--min-age-ms N] [--heap 512m]
```

| Flag | Default | Meaning |
|---|---|---|
| `--engine` | `refactored` | `legacy` is the coupled lab baseline and is refused without `--lab` ([ADR-015](adr/ADR-015-coupled-legacy-baseline-kept-lab-only.md)) |
| `--routing` | `BY_METHOD` | the routing strategy at start; changeable at run time in lab mode |
| `--providers` | `cardco,upinet,walletly` | comma list from cardco, upinet, walletly, zenpay; adding `zenpay` is the "new provider" of S05-01 |
| `--lab` | off | enables `/lab/**` (no token, loopback only: known defect 12) and the lab-only engine option |
| `--timeout-ms` | application default 800 | provider timeout of the guard decorator, 1..10000 |
| `--min-age-ms` | application default 0 | minimum age of a PENDING or UNKNOWN payment before reconciliation examines it, 0..3600000 |
| `--heap` | `PAYPLAY_HEAP` or `512m` | `-Xmx`, pattern `^[0-9]{1,5}[mMgG]$` |

Order of work (validation happens before anything is built or stopped): validate flags, check Java 21 and the tools, `ensure_built`, stop a running instance, refuse when port 20501 is held by a process that is not ours, print the effective settings, generate NEW secrets, start the JVM with a cleaned environment, wait at most 60 s for
`/actuator/health`. PREDICTED output of the default lab start:

```text
[payplay] effective engine          = refactored
[payplay] effective routing         = BY_METHOD
[payplay] effective providers       = cardco,upinet,walletly
[payplay] effective lab endpoints   = true
[payplay] effective provider timeout = application default (800 ms)
[payplay] effective reconcile min age = application default (0 ms)
[payplay] effective heap            = 512m  (source: script default)
[payplay] effective port            = 20501 (127.0.0.1 only, cleartext HTTP)
[payplay] secrets                   = new webhook secret and admin token in .run/ (mode 600, never printed)
[payplay] ignored inherited variables: none
[payplay] pid 12345, log .run/logs/app.log, secret files .run/webhook-secret and .run/admin-token (mode 600, never printed; delete .run with: bash scripts/reset.sh --yes)
started engine=refactored routing=BY_METHOD providers=cardco,upinet,walletly lab=true url=http://127.0.0.1:20501
```

(the pid is ILLUSTRATIVE). The start takes a few seconds (ESTIMATE; nothing measured). A start with ambient `SPRING_*`, `SERVER_*`, `PAYPLAY_*`, `MANAGEMENT_*`, `JAVA_TOOL_OPTIONS`, `JDK_JAVA_OPTIONS` or `_JAVA_OPTIONS` prints their names (never values) after "ignored inherited variables" and starts anyway without them.

### 3.3 Runtime recipes

Each row is one start command. The scenarios use the same commands and always restore the default (`bash scripts/start.sh --lab`) at the end.

| Goal | Command | Notes |
|---|---|---|
| default, no lab (the safe state) | `bash scripts/start.sh` | `/lab/**` answers 404 `not_found`; `seed.sh` exits 2; the admin token still exists, so reconcile works |
| default with lab (what the scenarios expect) | `bash scripts/start.sh --lab` | the working state of this runbook |
| add the fourth provider | `bash scripts/start.sh --lab --providers cardco,upinet,walletly,zenpay` | S05-01, S05-02; `GET /api/v1/providers` then lists four names |
| provider fail-over | `bash scripts/start.sh --lab --providers cardco,upinet,walletly,zenpay --routing FAILOVER` | S05-04 part B; needs `zenpay` as the second card provider |
| cheapest provider | `bash scripts/start.sh --lab --providers cardco,upinet,walletly,zenpay --routing LOWEST_FEE` | CARD at 99900: cardco fee 1998, zenpay fee 1000, so `zenpay` |
| short provider timeout | `bash scripts/start.sh --lab --timeout-ms 300` | S05-05: `tok_card_late_001` becomes UNKNOWN after about 300 ms |
| the coupled baseline | `bash scripts/start.sh --engine legacy --lab` | S05-06; no idempotency, no UNKNOWN state, UPI blocks the request thread |
| reconcile only old payments | `bash scripts/start.sh --lab --min-age-ms 60000` | reconcile skips payments younger than a minute (section 8.4) |
| bigger heap | `bash scripts/start.sh --lab --heap 1g` | or `PAYPLAY_HEAP=1g` in the environment or `.env` |

Every start generates new secrets, forgets all state, and replaces `.run/logs/app.log`. A second `start.sh` while the application runs stops the old instance first.

### 3.4 Readiness

```bash
# working directory: week-05
bash scripts/health.sh; echo "exit=$?"
```

PREDICTED when healthy (stdout; the word `HEALTHY` on the last line):

```text
engine=refactored
routing=BY_METHOD
providers=cardco,upinet,walletly
lab=true
app=UP
HEALTHY
exit=0
```

| Exit | Meaning | Output on standard error |
|---|---|---|
| 0 | `GET /actuator/health` answers `{"status":"UP"}` | none |
| 1 | a pid file exists or the process runs, but the health call does not answer UP | `UNHEALTHY: the application is started but does not answer UP (log: .run/logs/app.log)` |
| 2 | no pid file and no live process | `not running (start it with: bash scripts/start.sh --lab)` (the printed `engine=none` `routing=none` `providers=none` `lab=false` `app=DOWN` come first) |

The `engine`, `routing`, `providers` and `lab` lines come from `.run/` files written at start: they show the values at START (a runtime `POST /lab/config?routing=` is reflected by `.run/routing` only when the scripts made it; use `GET /lab/config` for the live value). The health endpoint shows status only (no details):

```bash
# working directory: week-05
curl -sS http://127.0.0.1:20501/actuator/health      # PREDICTED: {"status":"UP"}
```

---

## 4. Seed and reset of the fixture

The fixture is three orders and no payments. It exists at every start. With lab mode on, `seed.sh` re-creates that state without a restart:

```bash
# working directory: week-05
bash scripts/seed.sh; echo "exit=$?"
```

PREDICTED: the line `{"status":"reset","orders":3}` and `exit=0`. Without `--lab` it prints that the fixture lives in memory and exits 2; with nothing running it exits 2 as well. The reset is NOT atomic against requests in flight (known defect 19): do not reset while a scenario or a load run is active.

What `POST /lab/reset` (and therefore `seed.sh`) clears, compared with the other ways to forget state:

| State | `seed.sh` / `POST /lab/reset` | `POST /lab/stats/reset` | `POST /lab/vendors/reset` | `stop.sh` then `start.sh` | `reset.sh --yes` |
|---|---|---|---|---|---|
| payments, events, refunds (ids restart at `PAY-000001`) | cleared | kept | kept | cleared | cleared (and the process stopped) |
| idempotency keys and `idempotency.replays` | cleared | `replays` cleared, `entries` kept | kept | cleared | cleared |
| webhook event ids already seen | cleared | kept | kept | cleared | cleared |
| vendor ledgers (`charges`, `refunds`) | cleared | kept | cleared | cleared | cleared |
| vendor modes (UP, DOWN, SLOW) | set to UP | kept | set to UP | UP | UP |
| provider metrics (`providers.*`) | cleared | kept | kept | cleared | cleared |
| event bus counters, audit trail, receipts | cleared | kept | kept | cleared | cleared |
| faulty listener flag | switched off | kept | kept | off | off |
| routing mode | back to `BY_METHOD` | kept | kept | the `--routing` flag value | the default |
| webhook counters (`webhooks.applied`, `.duplicate`, `.ignored`, `.rejected`) | cleared (they are "domain counters") | cleared | kept | cleared | cleared |
| HTTP request counters (`requests.total`, `requests.byStatus.*`, `requests.maxInFlight`) | KEPT (the lab reset does not touch them) | cleared (the in-flight gauge is kept and becomes the new maximum) | kept | cleared | cleared |
| engine, provider list, lab flag, timeout, minimum age | unchanged (start settings) | unchanged | unchanged | the new flags | defaults |
| webhook secret and admin token | unchanged | unchanged | unchanged | NEW values | deleted with `.run/` (new ones at the next start) |
| `.run/logs/app.log` | kept | kept | kept | replaced by the new start | deleted |
| `.run/results/` | kept | kept | kept | kept | deleted |

The table follows `LabResetService.resetAll()` (it calls `ServiceStats.resetDomainCounters()`, which clears the replay and webhook counters) and `ServiceStats.reset()` (which clears the request counters as well). Verify on the Mac: after a reset `requests.total` is still above 0 while `webhooks.applied` is 0 (known defect 19 for the non-atomic part).
Reset BOTH before a measurement:

```bash
# working directory: week-05
bash scripts/seed.sh
curl -sS -X POST http://127.0.0.1:20501/lab/stats/reset      # PREDICTED: {"status":"reset"}
```

---

## 5. Sample requests with predicted responses

All responses are PREDICTED from the code (timestamps, ids that depend on order of creation, and the pid are ILLUSTRATIVE). Start with `bash scripts/start.sh --lab` and `bash scripts/seed.sh`. Every `/api/v1` response carries `X-Request-Id` and `Cache-Control: no-store`; add `-i` to see headers.

### 5.1 Providers (the Factory and registry made visible)

```bash
# working directory: week-05
curl -sS http://127.0.0.1:20501/api/v1/providers
```

PREDICTED (default provider list; the fee text comes from the fee policies):

```json
{"items":[{"name":"cardco","methods":["CARD"],"asynchronous":false,"fee":"2.00 percent of the amount"},{"name":"upinet","methods":["UPI"],"asynchronous":true,"fee":"flat 0 minor units"},{"name":"walletly","methods":["WALLET"],"asynchronous":false,"fee":"1.00 percent of the amount"}]}
```

With `zenpay` enabled a fourth item `{"name":"zenpay","methods":["CARD"],"asynchronous":false,"fee":"flat 1000 minor units"}` follows (ascending by name).

### 5.2 A card payment, a replay, and the history

```bash
# working directory: week-05
curl -sS -i -X POST "http://127.0.0.1:20501/api/v1/payments" \
  -H 'Idempotency-Key: rb-pay-0001' -H 'Content-Type: application/json' \
  --data-raw '{"orderId":"O1","amount":99900,"currency":"INR","method":"CARD","instrument":"tok_card_ok_001"}'
```

PREDICTED: status `201`, headers `Location: /api/v1/payments/PAY-000001` and `Cache-Control: no-store`, body:

```json
{"paymentId":"PAY-000001","orderId":"O1","amount":99900,"currency":"INR","method":"CARD","instrumentMask":"***001","provider":"cardco","fee":1998,"status":"SUCCEEDED","refundedAmount":0,"failureCode":null,"createdAt":"2026-01-15T09:30:00Z","updatedAt":"2026-01-15T09:30:00Z"}
```

The fee is 2 percent of 99900 rounded down, 1998. Send the SAME command again (same key, same body):

```bash
# working directory: week-05  (identical to the previous call)
curl -sS -i -X POST "http://127.0.0.1:20501/api/v1/payments" \
  -H 'Idempotency-Key: rb-pay-0001' -H 'Content-Type: application/json' \
  --data-raw '{"orderId":"O1","amount":99900,"currency":"INR","method":"CARD","instrument":"tok_card_ok_001"}'
```

PREDICTED: status `200` with the header `Idempotent-Replay: true` and the SAME payment id (no second charge). The same key with another body (for example another amount) is `422 idempotency_key_reused`; a different key for the same order is `409 order_already_paid`. Then read the payment, its events and the order's payments:

```bash
# working directory: week-05
curl -sS http://127.0.0.1:20501/api/v1/payments/PAY-000001
curl -sS http://127.0.0.1:20501/api/v1/payments/PAY-000001/events
curl -sS "http://127.0.0.1:20501/api/v1/payments?orderId=O1"
```

PREDICTED: the first call returns the `PaymentView` above; the second returns `{"paymentId":"PAY-000001","items":[...]}` with exactly two events, `seq` 1 `CREATED` to `PENDING` trigger `SENT` and `seq` 2 `PENDING` to `SUCCEEDED` trigger `PROVIDER_SUCCESS` (each with a `detail` text and an `at` timestamp);
the third returns `{"items":[<the PaymentView>]}`. Error shapes: a malformed id `PAY-1` is `400 invalid_payment_id`, an unknown id `PAY-000099` is `404 payment_not_found`, `?orderId=O9` is `404 unknown_order`, a missing `orderId` is `400 invalid_order_id`.

### 5.3 UPI: asynchronous confirmation and the bounded wait

```bash
# working directory: week-05  (after: bash scripts/seed.sh)
curl -sS -i -X POST "http://127.0.0.1:20501/api/v1/payments" \
  -H 'Idempotency-Key: rb-upi-0001' -H 'Content-Type: application/json' \
  --data-raw '{"orderId":"O3","amount":4950,"currency":"INR","method":"UPI","instrument":"ok001@payplay"}'
sleep 1
curl -sS http://127.0.0.1:20501/api/v1/payments/PAY-000001
```

PREDICTED: the first answer is `202` with `"status":"PENDING"`, `"provider":"upinet"`, `"fee":0`, `"instrumentMask":"***001@payplay"` and a `Location` header (the vendor accepted the collect and confirms after about 200 ms through a signed in-process webhook); the second shows `"status":"SUCCEEDED"`.
With a bounded wait the request itself waits for the final status:

```bash
# working directory: week-05  (after: bash scripts/seed.sh)
curl -sS -i -X POST "http://127.0.0.1:20501/api/v1/payments?waitMs=3000" \
  -H 'Idempotency-Key: rb-upi-0002' -H 'Content-Type: application/json' \
  --data-raw '{"orderId":"O3","amount":4950,"currency":"INR","method":"UPI","instrument":"ok001@payplay"}'
```

PREDICTED: `201` and `SUCCEEDED` after roughly 200 ms of waiting. `slow001@payplay` confirms after about 1500 ms (so `waitMs=300` returns `202` PENDING and `waitMs=3000` returns `201`); `fail001@payplay` ends `DECLINED`; `never001@payplay` stays `PENDING` until reconciliation (section 8). `waitMs` must be 0..5000 (`400 invalid_wait` otherwise).
`waitMs` holds the request thread: that is the price of a synchronous facade over an asynchronous provider (see [11-PERFORMANCE.md](11-PERFORMANCE.md)).

### 5.4 Refunds

```bash
# working directory: week-05  (after a SUCCEEDED payment PAY-000001 of O1, section 5.2)
curl -sS -X POST "http://127.0.0.1:20501/api/v1/payments/PAY-000001/refunds" \
  -H 'Idempotency-Key: rb-rfd-0001' -H 'Content-Type: application/json' \
  --data-raw '{"amount":30000,"reason":"customer request"}'
```

PREDICTED: `201` and `{"refundId":"RFD-000001","paymentId":"PAY-000001","amount":30000,"reason":"customer request","paymentStatus":"PARTIALLY_REFUNDED","refundedAmount":30000,"createdAt":"2026-01-15T09:31:00Z"}`. A second refund of 69900 (key `rb-rfd-0002`) completes the refund: `paymentStatus` `REFUNDED`.
Refusals: amount 0 is `400 invalid_refund_amount`; more than the remaining 69900 is `422 refund_exceeds_captured`; a refund of a payment that is not SUCCEEDED or PARTIALLY_REFUNDED is `409 invalid_refund_state`; repeating a refund with the same key and body is `200` with `Idempotent-Replay: true` and no second refund at the vendor.

### 5.5 A signed webhook and the lab tool

The webhook secret never appears on a command line. The lab tool reads it from the file and computes the HMAC itself:

```bash
# working directory: week-05  (a PENDING UPI payment PAY-000001 must exist, for example from `never001@payplay`)
bash scripts/tool.sh webhook --base http://127.0.0.1:20501 --provider upinet --merchant-ref PAY-000001 \
  --event payment.succeeded --event-id rb-evt-0001 --secret-file .run/webhook-secret
```

PREDICTED output (key=value lines, the webhook's own `result` is printed BEFORE the final `result=done`, so consumers take the FIRST `result=` line):

```text
http_status=200
result=applied
reason=
body={"result":"applied","paymentId":"PAY-000001","paymentStatus":"SUCCEEDED","reason":null}
result=done
```

(the exact rendering of an empty `reason` is UNVERIFIED). Send the same command again: `result=duplicate`. Use `--bad-signature` instead of `--secret-file` to see `http_status=401` and the error code `webhook_signature_invalid`; the payment is untouched.
A late `payment.failed` for a SUCCEEDED payment is `result=ignored` with `reason=illegal_transition`; a webhook addressed to another provider than the payment's is `ignored` with `reason=provider_mismatch`; an unknown provider path is `404 unknown_provider`.

### 5.6 Admin reconciliation without and with the token

```bash
# working directory: week-05
curl -sS -i -X POST "http://127.0.0.1:20501/api/v1/admin/reconcile" -H 'Content-Type: application/json' --data-raw ''
```

PREDICTED: `401` and `{"status":401,"error":"unauthorized","message":"..."}` (no token). With the token over stdin (section 1) and nothing to reconcile: `200` and

```json
{"examined":0,"resolved":0,"stillUnknown":0,"items":[],"ledgerMismatches":[]}
```

A JVM started by hand without an admin token answers `503 admin_disabled` to both calls. `start.sh` always sets a token.

---

## 6. Lab mode: configuration, routing and vendor modes

Lab endpoints exist only after `bash scripts/start.sh --lab`; without it every `/lab/**` request, any method, answers `404 not_found`. They have no token and rely on loopback only (known defect 12): never leave lab mode on overnight or on a shared machine.

```bash
# working directory: week-05
curl -sS http://127.0.0.1:20501/lab/config
curl -sS -X POST "http://127.0.0.1:20501/lab/config?routing=FAILOVER"
curl -sS http://127.0.0.1:20501/lab/vendors
curl -sS -X POST "http://127.0.0.1:20501/lab/vendors/cardco/mode?mode=DOWN"
curl -sS -X POST "http://127.0.0.1:20501/lab/vendors/cardco/mode?mode=SLOW&delayMs=1200"
curl -sS -X POST "http://127.0.0.1:20501/lab/vendors/reset"
curl -sS -X POST "http://127.0.0.1:20501/lab/listeners/faulty?enabled=true"
curl -sS http://127.0.0.1:20501/lab/patterns
```

| Call | PREDICTED answer | Refusals |
|---|---|---|
| `GET /lab/config` | `{"engine":"refactored","routing":"BY_METHOD","providersEnabled":["cardco","upinet","walletly"],"providersAvailable":["cardco","upinet","walletly","zenpay"],"providerTimeoutMs":800,"idempotencyWaitMs":3000,"minReconcileAgeMs":0,"faultyListener":false}` | none |
| `POST /lab/config?routing=FAILOVER` | the same document with `"routing":"FAILOVER"` | another value or another parameter: 400 `invalid_request` |
| `GET /lab/vendors` | `{"items":[{"name":"cardco","mode":"UP","delayMs":0,"charges":0,"chargedTotal":0,"uniqueMerchantRefs":0,"refunds":0,"refundedTotal":0},...]}` for cardco, upinet, walletly, zenpay (all four vendors are listed even when zenpay is not enabled) | none |
| `POST /lab/vendors/cardco/mode?mode=DOWN` | the cardco snapshot with `"mode":"DOWN"` | unknown vendor 404 `unknown_provider`; bad mode or `delayMs` with a mode other than SLOW 400 `invalid_request` |
| `...mode=SLOW&delayMs=1200` | the snapshot with `"mode":"SLOW","delayMs":1200` (SLOW without `delayMs` uses 500; maximum 5000) | `delayMs` above 5000 or not digits 400 `invalid_request` |
| `POST /lab/vendors/reset` | `{"status":"reset"}`; every vendor UP, ledgers empty | none |
| `POST /lab/listeners/faulty?enabled=true` | `{"faultyListener":true}` | any other value 400 `invalid_request` |
| `GET /lab/patterns` | the 11 pattern groups with fully qualified class names and `"exists":true` or `"exists":false` per class (C-20) | none |

Routing semantics to keep in mind (see [03-ARCHITECTURE.md](03-ARCHITECTURE.md)): `BY_METHOD` picks the first capable provider by name; `FAILOVER` lists every capable provider by name (CARD: cardco then zenpay) and moves to the next ONLY when the answer was `NOT_PROCESSED`; `LOWEST_FEE` picks the cheapest capable provider;
a provider hint in the request (`"provider":"zenpay"`) routes to that provider alone in every mode and is `400 unsupported_provider` when that provider is not enabled. Switching the routing mode or a vendor mode changes only the in-memory object: a restart goes back to the start flags.

---

## 7. Reading the statistics

```bash
# working directory: week-05
curl -sS "http://127.0.0.1:20501/lab/stats?format=flat"      # sorted path=value lines, easy to grep
curl -sS "http://127.0.0.1:20501/lab/stats"                  # the same data as JSON
```

The flat form is plain text, one `path=value` per line, sorted. Keys that matter (the event-type keys appear only after at least one such event; the `byStatus` keys always exist):

| Key | Meaning | Look at it when |
|---|---|---|
| `engine`, `routing`, `providersEnabled` | the live values | a behaviour does not match the flags you thought you used |
| `payments.total`, `payments.byStatus.<STATUS>` | payments per status (all eight statuses always present) | a payment is stuck: count of `PENDING` and `UNKNOWN` |
| `idempotency.replays`, `idempotency.entries` | duplicate requests answered from the registry; keys remembered | duplicates are suspected; the registry grows (known defect 7) |
| `bus.listeners`, `bus.listenerFailures` | subscribed listeners (four); listener exceptions swallowed | `listenerFailures` above 0 means a listener is failing while payments still succeed |
| `bus.byType.payment.created`, `bus.byType.payment.state_changed`, `bus.byType.payment.failover` | domain events published | failover happened (`payment.failover`); every payment has one `created` |
| `bus.byType.refund.completed`, `bus.byType.webhook.applied`, `bus.byType.webhook.duplicate`, `bus.byType.webhook.ignored`, `bus.byType.reconcile.resolved` | other event types | confirmations, replays and reconciliation passes |
| `providers.<name>.calls`, `.approved`, `.declined`, `.pending`, `.notProcessed`, `.unknown`, `.charges`, `.refunds`, `.queries` | per provider call counts from the metrics decorator | `.unknown` above 0: timeouts; `.queries` above 0: reconciliation or status checks |
| `webhooks.applied`, `webhooks.duplicate`, `webhooks.ignored`, `webhooks.rejected` | webhook outcomes; `rejected` counts webhooks answered 400, 401 or 404 (bad signature, bad body, unknown provider or payment) | a callback is not changing a payment |
| `receipts.issued` | receipts (one per payment that reached SUCCEEDED) | a receipt count different from the number of successful payments |
| `requests.total`, `requests.byStatus.<code>`, `requests.inFlight`, `requests.maxInFlight` | HTTP counters for `/api/v1/**` and `/webhooks/**` only (not `/lab`, not `/actuator`); `maxInFlight` is the high-water mark | requests are slow (`inFlight` stays above 0) or a burst was larger than expected |

To prove that one charge happened for many requests, compare the HTTP side with the vendor side, not with the gateway alone:

```bash
# working directory: week-05
curl -sS "http://127.0.0.1:20501/lab/stats?format=flat" | grep -E '^(payments.total|idempotency.replays|requests.total)='
curl -sS http://127.0.0.1:20501/lab/vendors
```

`charges` equal to `uniqueMerchantRefs` for a vendor means no double charge; `charges` above `uniqueMerchantRefs` proves one (Walletly is deliberately NOT idempotent, and the legacy engine allocates a fresh reference per request).
The statistics are counters of THIS process since the last start or reset; there is no history and no persistence.

---

## 8. Procedure: reconcile an UNKNOWN or stuck payment

### 8.1 Why this exists

When a call to a provider times out, the gateway does not know whether money moved. The honest state is UNKNOWN (not FAILED: a FAILED payment lets the customer pay again and a charge may already exist). PENDING has the same problem for asynchronous providers whose confirmation never arrives
(a lost callback). The way out is to ask the provider's own ledger with the payment id as the merchant reference. In PayPlay that is `POST /api/v1/admin/reconcile`. It runs only when somebody calls it: there is no schedule, no backoff and no alert (known defect 4); in production that call would be a scheduled job
with alerting ([ADR-012](adr/ADR-012-unknown-state-and-reconciliation.md)). While a payment is UNKNOWN or PENDING, a new attempt for the same order is refused with `409 payment_in_progress`, and the same idempotency key replays the current state with `200`.

### 8.2 Find the candidates

```bash
# working directory: week-05
curl -sS "http://127.0.0.1:20501/lab/stats?format=flat" | grep -E '^payments\.byStatus\.(PENDING|UNKNOWN)='
curl -sS "http://127.0.0.1:20501/api/v1/payments?orderId=O1"
curl -sS http://127.0.0.1:20501/api/v1/payments/PAY-000001/events
```

A payment is a candidate when its `status` is `PENDING` or `UNKNOWN` for longer than the provider's normal confirmation time (about 200 to 1500 ms for the simulated UPI provider). The events show the trigger that moved it (`PROVIDER_TIMEOUT` for UNKNOWN).

### 8.3 Run it and read the report

```bash
# working directory: week-05  (the token travels over stdin, never on the command line)
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -sS -K - -X POST \
  "http://127.0.0.1:20501/api/v1/admin/reconcile" -H 'Content-Type: application/json' --data-raw ''
```

The report is `{"examined":N,"resolved":N,"stillUnknown":N,"items":[{"paymentId","provider","before","after","reason"}],"ledgerMismatches":[...]}`. What the provider answered decides the outcome:

| Provider's own answer to the status query | Payment moves to | `reason` in the item | Meaning for the customer |
|---|---|---|---|
| APPROVED (a recorded approved charge) | SUCCEEDED (trigger `RECONCILED_SUCCESS`) | `vendor_approved` | the money moved; the order is paid; a receipt is issued |
| DECLINED (a recorded decline) | DECLINED (`RECONCILED_DECLINE`), `failureCode` = the vendor's code | `vendor_declined` | no money moved; a new attempt is allowed |
| NOT_PROCESSED (the vendor has no record) | FAILED (`RECONCILED_FAILURE`), `failureCode` `not_found_at_provider` | `not_found_at_provider` | nothing was charged; a new attempt is allowed |
| ACCEPTED_PENDING (an asynchronous confirmation is still scheduled) or UNKNOWN (vendor DOWN, vendor slower than the guard timeout, status query failed) | unchanged | none (counted in `stillUnknown`) | still not known; fix the cause and run it again |

Only payments in PENDING or UNKNOWN and at least `payplay.reconcile.min-age-ms` old are examined (default 0, so every one; with `--min-age-ms 60000` a younger payment is skipped and not counted in `examined`). Every resolution publishes `reconcile.resolved` (visible in `bus.byType.reconcile.resolved`).
`ledgerMismatches` is a SECOND check over every payment that has a provider and a settled status: one line `paymentId=PAY-000001 gateway=FAILED vendor=APPROVED` per disagreement about whether money moved; an empty list means the ledgers agree. A mismatch where the gateway says FAILED or DECLINED and the vendor says APPROVED is a real
problem (a customer was charged for a failed payment). A mismatch that shows `vendor=UNKNOWN` for a SUCCEEDED payment while a vendor is DOWN or slow is a FALSE alarm (known defect 16): bring the vendor back UP and run the reconciliation again before acting.

### 8.4 Worked example A: the charge exists but the gateway timed out (`tok_card_late_001`)

```bash
# working directory: week-05
bash scripts/start.sh --lab --timeout-ms 300
bash scripts/seed.sh
curl -sS -i -X POST "http://127.0.0.1:20501/api/v1/payments" -H 'Idempotency-Key: rb-late-0001' -H 'Content-Type: application/json' \
  --data-raw '{"orderId":"O1","amount":99900,"currency":"INR","method":"CARD","instrument":"tok_card_late_001"}'
curl -sS http://127.0.0.1:20501/lab/vendors
```

PREDICTED: status `202`, `"status":"UNKNOWN"`, answered after about 300 ms (the guard gave up; the vendor had already recorded the approved charge and was going to answer after 1500 ms). The vendor list shows cardco `"charges":1,"uniqueMerchantRefs":1`: a charge exists although the gateway does not know.
Repeating the same request returns `200` with the same payment, still `UNKNOWN`, and `charges` stays 1 (no second charge). A different key for O1 is `409 payment_in_progress`. After the reconcile call of 8.3 the report shows one item `{"paymentId":"PAY-000001","provider":"cardco","before":"UNKNOWN","after":"SUCCEEDED","reason":"vendor_approved"}`
and `ledgerMismatches` is empty; the payment is SUCCEEDED and a refund is now possible. This is the scenario S05-05, case 1 ([09-SCENARIOS.md](09-SCENARIOS.md)).

### 8.5 Worked example B: nothing was charged (`tok_card_timeout_001`)

```bash
# working directory: week-05  (same runtime as 8.4, after: bash scripts/seed.sh)
curl -sS -i -X POST "http://127.0.0.1:20501/api/v1/payments" -H 'Idempotency-Key: rb-timeout-0001' -H 'Content-Type: application/json' \
  --data-raw '{"orderId":"O2","amount":250000,"currency":"INR","method":"CARD","instrument":"tok_card_timeout_001"}'
```

PREDICTED: `202` UNKNOWN after about 300 ms; the vendor sleeps 5000 ms and records nothing, so cardco `charges` is 0. Reconcile: item `before` `UNKNOWN`, `after` `FAILED`, `reason` `not_found_at_provider`; `GET /api/v1/payments/PAY-000001` shows `"failureCode":"not_found_at_provider"`. The customer may now pay O2 again with a new key.

### 8.6 Worked example C: a lost UPI callback (`never001@payplay`)

```bash
# working directory: week-05  (default runtime, after: bash scripts/seed.sh)
curl -sS -X POST "http://127.0.0.1:20501/api/v1/payments" -H 'Idempotency-Key: rb-never-0001' -H 'Content-Type: application/json' \
  --data-raw '{"orderId":"O3","amount":4950,"currency":"INR","method":"UPI","instrument":"never001@payplay"}'
sleep 2
curl -sS http://127.0.0.1:20501/api/v1/payments/PAY-000001
```

PREDICTED: `202` PENDING, and still PENDING after two seconds (the vendor recorded the success but never emits the confirmation). Reconcile (8.3): the status query answers APPROVED, so the item is `PENDING` to `SUCCEEDED` with `reason` `vendor_approved`. The alternative is a signed callback by hand (section 5.5); after either, the other path
answers `ignored` (`already_applied`) or `duplicate`, never a second state change.

### 8.7 What not to do

- Do not run a new payment for the same order to "fix" an UNKNOWN one: it is refused with `409 payment_in_progress`, and if the guard did not exist a retry could charge twice ([ADR-013](adr/ADR-013-failover-only-on-not-processed.md)).
- Do not read `FAILED` after a timeout as "the customer was not charged": only the reconciliation (or a final webhook) can say so.
- Do not reconcile while the vendor is still DOWN or slower than the timeout: the query itself fails and the payments stay unchanged (`stillUnknown`).
- There is no endpoint to set a status by hand, on purpose; restarting forgets the payment but not the charge at a real provider (here the simulators restart as well, so the evidence disappears: copy the report first).

---

## 9. Drill: a vendor goes DOWN

Goal: see the difference between "nothing was processed" (safe to fail over) and "unknown" (never fail over), and what the gateway and the reconciliation say while a vendor is down.

```bash
# working directory: week-05
bash scripts/start.sh --lab --providers cardco,upinet,walletly,zenpay
bash scripts/seed.sh
curl -sS -X POST "http://127.0.0.1:20501/lab/vendors/cardco/mode?mode=DOWN"
```

Step 1, BY_METHOD (the default): a card payment fails fast.

```bash
# working directory: week-05
curl -sS -i -X POST "http://127.0.0.1:20501/api/v1/payments" -H 'Idempotency-Key: rb-down-0001' -H 'Content-Type: application/json' \
  --data-raw '{"orderId":"O1","amount":99900,"currency":"INR","method":"CARD","instrument":"tok_card_ok_001"}'
```

PREDICTED: `201` (FAILED is a final state, the resource exists) with `"status":"FAILED"`, `"provider":"cardco"`, `"failureCode":"provider_down"`; cardco `charges` is 0; `providers.cardco.notProcessed` is 1. Repeating the SAME key replays this FAILED payment (`200`), it does not retry. A NEW key is allowed (a FAILED payment does not block the order).

Step 2, FAILOVER: the next capable provider is tried because cardco certainly did nothing.

```bash
# working directory: week-05
curl -sS -X POST "http://127.0.0.1:20501/lab/config?routing=FAILOVER"
curl -sS -i -X POST "http://127.0.0.1:20501/api/v1/payments" -H 'Idempotency-Key: rb-down-0002' -H 'Content-Type: application/json' \
  --data-raw '{"orderId":"O1","amount":99900,"currency":"INR","method":"CARD","instrument":"tok_card_ok_001"}'
curl -sS "http://127.0.0.1:20501/lab/stats?format=flat" | grep -E '^bus.byType.payment.failover='
```

PREDICTED: `201` SUCCEEDED with `"provider":"zenpay"`, cardco `charges` 0, zenpay `charges` 1, `bus.byType.payment.failover=1`. The `fee` still shows the FIRST candidate's fee (1998 for cardco; a documented simplification). Without `zenpay` enabled FAILOVER has only one candidate and behaves like BY_METHOD.
The same drill with `tok_card_late_001` shows the other half of the rule: UNKNOWN is never failed over (zenpay `charges` stays 0, [ADR-013](adr/ADR-013-failover-only-on-not-processed.md), scenario S05-04).

Step 3, what the reconciliation says while a vendor is down (a false alarm to recognise):

```bash
# working directory: week-05
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -sS -K - -X POST \
  "http://127.0.0.1:20501/api/v1/admin/reconcile" -H 'Content-Type: application/json' --data-raw ''
```

PREDICTED: `examined` counts only PENDING or UNKNOWN payments (none here). The status query to a DOWN vendor answers UNKNOWN (`provider_down`), so nothing is resolved. For a SUCCEEDED payment of a DOWN vendor `ledgerMismatches` can contain `paymentId=PAY-000001 gateway=SUCCEEDED vendor=UNKNOWN` (known defect 16);
in this drill the zenpay payment is not affected, but a cardco payment made before step 1 would be. Recovery:

```bash
# working directory: week-05
curl -sS -X POST "http://127.0.0.1:20501/lab/vendors/cardco/mode?mode=UP"
curl -sS -X POST "http://127.0.0.1:20501/lab/config?routing=BY_METHOD"
```

After UP, a new card payment (new key, a fresh order state: `bash scripts/seed.sh` first if the order is already paid) goes to cardco again, and a reconciliation pass shows an empty `ledgerMismatches`. Keep your notes in the structure used by [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) (timeline, impact, cause, fix).

---

## 10. Drill: a vendor is slow, a callback is lost, a listener fails

### 10.1 A slow vendor above the guard timeout

```bash
# working directory: week-05  (default runtime with --lab, after: bash scripts/seed.sh)
curl -sS -X POST "http://127.0.0.1:20501/lab/vendors/cardco/mode?mode=SLOW&delayMs=1200"
curl -sS -i -X POST "http://127.0.0.1:20501/api/v1/payments" -H 'Idempotency-Key: rb-slow-0001' -H 'Content-Type: application/json' \
  --data-raw '{"orderId":"O1","amount":99900,"currency":"INR","method":"CARD","instrument":"tok_card_ok_001"}'
```

PREDICTED: after about 800 ms (the default guard timeout) the answer is `202` UNKNOWN: the vendor was still sleeping (SLOW sleeps BEFORE recording), the guard cancelled the call with an interrupt and the vendor recorded nothing, so cardco `charges` is 0. With `delayMs` below 800 (for example 300) the payment simply succeeds, slower.
Do NOT reconcile yet: the status query is also delayed by 1200 ms, times out, and the payment stays UNKNOWN. Set the vendor back first, then reconcile:

```bash
# working directory: week-05
curl -sS -X POST "http://127.0.0.1:20501/lab/vendors/cardco/mode?mode=UP"
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -sS -K - -X POST \
  "http://127.0.0.1:20501/api/v1/admin/reconcile" -H 'Content-Type: application/json' --data-raw ''
```

PREDICTED: item `UNKNOWN` to `FAILED`, reason `not_found_at_provider`. The number of simultaneous abandoned vendor calls is not limited (virtual-thread executor without a bulkhead, known defect 8); a real system needs a bulkhead and a circuit breaker ([ADR-006](adr/ADR-006-decorators-for-timeout-and-metrics.md) and the retry/breaker material of a later week, not built here).

### 10.2 A lost confirmation

Section 8.6: `never001@payplay` stays PENDING; reconcile or a signed callback resolves it. Check the counters afterwards: `webhooks.applied` stays 0 for the reconciliation path, because only a callback increments it.

### 10.3 A failing listener

```bash
# working directory: week-05  (after: bash scripts/seed.sh)
curl -sS -X POST "http://127.0.0.1:20501/lab/listeners/faulty?enabled=true"
curl -sS -X POST "http://127.0.0.1:20501/api/v1/payments" -H 'Idempotency-Key: rb-fault-0001' -H 'Content-Type: application/json' \
  --data-raw '{"orderId":"O3","amount":4950,"currency":"INR","method":"WALLET","instrument":"wal_ok_001"}'
curl -sS "http://127.0.0.1:20501/lab/stats?format=flat" | grep -E '^(bus.listenerFailures|receipts.issued|payments.byStatus.SUCCEEDED)='
curl -sS -X POST "http://127.0.0.1:20501/lab/listeners/faulty?enabled=false"
```

PREDICTED: the payment still succeeds (`201`), `bus.listenerFailures` is above 0 (the faulty listener throws on every event and the bus counts and swallows it), and `receipts.issued` is 1 because the other listeners still ran. `POST /lab/reset` also switches the faulty listener off.
The bus is synchronous: only exceptions are isolated, a SLOW listener would slow the payment (known defect 11, [ADR-008](adr/ADR-008-observer-event-bus-with-failure-isolation.md)).

---

## 11. Restarting

State is in memory, so a restart is a reset of everything (section 4) plus NEW secrets. Use it for a start setting that cannot change at run time (engine, provider list, lab flag, timeout, minimum age, heap; full matrix in [07-CONFIGURATION.md](07-CONFIGURATION.md)).

```bash
# working directory: week-05
cp .run/logs/app.log "$HOME/payplay-app-before-restart.log"     # optional: keep the evidence (it holds no secret; the path is yours)
bash scripts/start.sh --lab --timeout-ms 300                     # stops the old instance first, then starts with the new flags
bash scripts/health.sh
```

After a restart: re-read `.run/admin-token` (every helper does at call time; a value you copied earlier is stale and answers 401), forget every payment id and idempotency key (they restart at `PAY-000001`), and set vendor modes and the routing mode again if you changed them at run time.
`start.sh` refuses to start while port 20501 is held by a process that is not ours (it prints an `lsof` line when `lsof` exists and never kills it). If the JVM crashed, `stop.sh` removes the stale pid file; a pid reused by another program after a reboot is detected by its command line (`payplay.jar`) and never signalled.
A graceful stop gives the JVM 10 seconds after SIGTERM and then SIGKILLs that process tree only.

---

## 12. Scenarios and tests

### 12.1 Scenarios

```bash
# working directory: week-05
bash scripts/run-scenario.sh list          # one line per scenario: id and title
bash scripts/start.sh --lab                # the default state most scenarios expect
bash scripts/run-scenario.sh S05-03        # one scenario against the running application
bash scripts/run-scenario.sh all           # restarts the application for each scenario, then stops it
```

A single run uses the application that is ALREADY running. A scenario that needs lab mode or the default configuration exits 2 ("precondition not met", nothing asserted) when it is not reachable or configured differently. Scenarios that need another configuration (another provider list, the legacy engine, a shorter timeout) restart the application
themselves and restore `bash scripts/start.sh --lab` in their EXIT trap. `all` prepares each scenario (stop, `start.sh --lab`, run), keeps going after a failure, stops the application at the end and prints a table plus `passed=N failed=M skipped=K total=12`; a scenario exit 2 and a missing script count as FAIL there (known defect 22).
Output is kept in `.run/results/last-<id>.txt` and `.run/results/<id>-<timestamp>.txt`. PREDICTED assertion counts (from the scenario headers): S05-01 11, S05-02 18, S05-03 15, S05-04 15, S05-05 20, S05-06 11, S05-07 16, S05-08 15, S05-09 18, S05-10 15, S05-11 17, S05-12 19, 190 in total (all NOT RUN). A PASS means the scripted assertions held on that run on that
machine; it is not a performance claim. Timing assertions use generous bounds (check C-13); the elapsed times the scenarios print are REPORT ONLY. The full list with business impact, predicted outcome and rollback is in [09-SCENARIOS.md](09-SCENARIOS.md).

### 12.2 Tests

```bash
# working directory: week-05
bash scripts/test.sh                              # every test class (mvn -q test)
bash scripts/test.sh --class ArchitectureRulesTest
bash scripts/test.sh --class 'ArchitectureRulesTest,PaymentStateTableTest'     # a surefire -Dtest pattern: a comma list of class names, or Class#method
```

The Spring tests start their own server on a random port with random secrets, so they need no running application and do not touch port 20501. The script removes ambient `PAYPLAY_*`, `SPRING_*`, `SERVER_*` and `MANAGEMENT_*` variables first. The last lines are the totals taken from the surefire reports newer than the start of the run:

```text
tests_run=N failures=N errors=N skipped=N
maven_exit_status=N
```

PREDICTED: `failures=0 errors=0`. The number N is derived, not observed: 437 declared test methods, of which the 14 inherited adapter contract tests run once per adapter (known defect 21: the 115 declared provider tests execute as 157), so about 479 executed; `skipped=2` (two inherited UPI contract tests are skipped with `assumeTrue`).
The exact figure belongs to [10-TESTING.md](10-TESTING.md) and [17-VERIFICATION.md](17-VERIFICATION.md); record what you see. Maven needs internet access on the first run (check C-01).

---

## 13. Lab tools

`scripts/tool.sh` runs the JDK-only lab tool (`java -cp target/classes com.senior.payplay.lab.Cli`). Output is `key=value` lines ending with `result=done`; exit 0 ok, 2 usage error, 3 a request could not be made (an error status from the gateway is still exit 0: the caller judges it). `--base` must be an origin on `127.0.0.1` or `localhost`
without a path or query (`http://127.0.0.1:20501`); anything else is exit 2. `bash scripts/tool.sh --help` prints the usage.

| Command | Typical call | Keys printed |
|---|---|---|
| `duplicates` | `bash scripts/tool.sh duplicates --base http://127.0.0.1:20501 --order O1 --count 20 --mode same-key` | `requests`, `created_201`, `accepted_202`, `replay_200`, `conflict_409`, `unprocessable_422`, `other`, `distinct_payment_ids`, `elapsed_ms` |
| `webhook` | `bash scripts/tool.sh webhook --base http://127.0.0.1:20501 --provider upinet --merchant-ref PAY-000001 --event payment.succeeded --event-id rb-evt-0002 --secret-file .run/webhook-secret` | `http_status`, `result`, `reason`, `body`, then `result=done` |
| `timeline` | `bash scripts/tool.sh timeline --base http://127.0.0.1:20501 --payment-id PAY-000001` | `first_status`, `final_status`, `polls`, `elapsed_ms` |
| `changecost` | `bash scripts/tool.sh changecost --root .` | `core_files`, `core_lines`, `core_branches`, `core_provider_mentions`, `core_vendor_imports`, the same four for `legacy_`, `provider_files`, `provider_lines` |

`duplicates` options: `--count` 1..200 (required), `--mode same-key|different-keys` (required), `--order` (default O1), `--method CARD|UPI|WALLET` (default CARD), `--instrument` (default depends on the method), `--concurrency` 1..64 (default the smaller of count and 64), `--amount` in minor units (default the order total).
All requests are released together by a latch. PREDICTED for 20 requests with one key on the refactored engine: `created_201` or `accepted_202` is 1 in total, `replay_200` is 19, `distinct_payment_ids` is 1, and the vendor shows `charges` 1. With `different-keys`, exactly one payment succeeds and the others are `conflict_409` (`payment_in_progress` or `order_already_paid`).
The same call against `--engine legacy` shows many charges (S05-06). `webhook` takes exactly one of `--secret-file` and `--bad-signature`. `timeline` polls `GET /api/v1/payments/{id}` until the status is neither CREATED nor PENDING (`--timeout-ms` default 5000, `--interval-ms` default 50). `changecost` is a static text scan, indicative only.
Its numbers are blank in [09-SCENARIOS.md](09-SCENARIOS.md) until you run it.

---

## 14. Stop, reset and what resets what

```bash
# working directory: week-05
bash scripts/stop.sh
```

PREDICTED: `[payplay] payplay: stopping pid N (SIGTERM)` then `[payplay] payplay: stopped`; with nothing running `[payplay] payplay: not running (no pid file)`; always exit 0. It removes `.run/app.pid`, `port`, `lab`, `engine`, `routing` and `providers`, and leaves the secret files, the log and the results in place.

```bash
# working directory: week-05  (DESTRUCTIVE for local files only; nothing outside .run is touched)
bash scripts/reset.sh --yes
```

Without `--yes` nothing happens (exit 1). With it the script stops the application and deletes `.run/` (pid file, logs, both secrets, results) after checking that `.run` is a real directory that resolves to `<project>/.run`; `target/` and the sources are kept. There is no database and no container to clean.
The complete table of what each reset clears is in section 4. Lab mode is never left on overnight: `bash scripts/stop.sh` at the end of the day.

---

## 15. Backup and restore (not applicable)

There is nothing to back up: the application keeps no data on disk. The only files worth copying before a reset are `.run/results/*` (scenario and test output, no secret) and `.run/logs/app.log` (no secret, but it may contain request ids and error stack traces). Never copy `.run/webhook-secret` or `.run/admin-token` anywhere.
A real gateway needs durable payments, ledgers and idempotency keys with backup, restore and a tested recovery point; that is the first item of the production gap ([14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), known defect 1).

---

## 16. Troubleshooting tree

```mermaid
flowchart TD
    S["Something is wrong"] --> Q1{"bash scripts/health.sh says HEALTHY?"}
    Q1 -->|"exit 2: nothing started"| A0["bash scripts/start.sh --lab"]
    Q1 -->|"exit 1: app=DOWN"| Q2{"Is a JVM recorded? cat .run/app.pid then ps -p"}
    Q2 -->|"no JVM"| A2["tail -n 50 .run/logs/app.log, fix the cause: startup refusal, port, Java 21, then bash scripts/start.sh"]
    Q2 -->|"JVM alive, no answer"| A3["Still starting? wait up to 60 s. Else read the log and restart"]
    Q1 -->|"HEALTHY"| Q3{"What does the client see?"}
    Q3 -->|"404 not_found on /lab"| A13["Lab mode is off: bash scripts/start.sh --lab"]
    Q3 -->|"401 on reconcile"| A11["Token read before a restart: re-read .run/admin-token, a NEW token every start"]
    Q3 -->|"503 admin_disabled"| A12["JVM started by hand without PAYPLAY_ADMIN_TOKEN: start through bash scripts/start.sh"]
    Q3 -->|"202 with UNKNOWN"| Q4{"Did the vendor record a charge? GET /lab/vendors"}
    Q4 -->|"charges 1"| A7["Reconcile: SUCCEEDED expected, section 8.4"]
    Q4 -->|"charges 0"| A8["Reconcile: FAILED not_found_at_provider expected, section 8.5. Vendor still slow or down? set it UP first"]
    Q3 -->|"202 with PENDING"| A9["UPI confirmation pending or lost: wait 1.5 s, then reconcile or send a signed webhook, section 8.6"]
    Q3 -->|"409 payment_in_progress"| A10["Another attempt for the order is PENDING or UNKNOWN: resolve it first, section 8"]
    Q3 -->|"409 order_already_paid"| A14["The order has a SUCCEEDED payment: refund it or seed.sh for a fresh fixture"]
    Q3 -->|"422 idempotency_key_reused"| A15["Same key, different request: use a new key for a new request"]
    Q3 -->|"503 request_in_progress"| A16["A duplicate waited past the idempotency wait: the first request is slow, check the provider timeout"]
    Q3 -->|"411, 413, 415"| A17["Client problem: send Content-Length, at most 4096 bytes, Content-Type application/json"]
    Q3 -->|"webhook 401"| A18["Signature wrong: the secret changed at the last start, use the tool with --secret-file .run/webhook-secret"]
    Q3 -->|"500 internal_error"| A19["grep 'unexpected error' .run/logs/app.log for the stack trace with the request id"]
    Q3 -->|"charges above payments"| A20["Double charge: is it the legacy engine or walletly? Compare charges with uniqueMerchantRefs"]
```

---

## 17. Symptom table

| Symptom | Likely cause | Diagnose | Fix |
|---|---|---|---|
| `start.sh`: `required command not found: java` or `Java 21 is required but found major version N` | wrong JDK on `PATH` | `java -version` | select a JDK 21 on `PATH` (the scripts never read or set `JAVA_HOME`) |
| `start.sh`: `port 20501 is already in use by a process that is not ours` | a foreign process, or a JVM started by hand | `lsof -nP -iTCP:20501 -sTCP:LISTEN` (verify on the Mac) | stop that process; the script never kills it |
| `start.sh`: `--engine legacy is the coupled lab baseline (defective on purpose): it is refused without --lab` | missing `--lab` | message | add `--lab` (lab only) |
| `start.sh`: `--providers: unknown provider 'x'`, `... is listed twice`, or `without empty entries` | bad list | message | names are cardco, upinet, walletly, zenpay, each once, comma separated |
| `start.sh`: `--timeout-ms must be between 1 and 10000`, `--min-age-ms must be between 0 and 3600000`, `--heap must look like 512m or 2g`, `--port is not offered` | out of range or unsupported | message | use a value in range; the port is fixed |
| `the application did not become ready within 60 seconds (or exited)` | startup refusal or a slow machine | the last 30 log lines the script prints; `.run/logs/app.log` | fix the cause named in the log (property, port, Java) |
| JVM exits at start: `payplay.webhook-secret must be set` or `... at least 16 characters` | a JVM started by hand without the secret variable | log | start through `bash scripts/start.sh`, or the subshell pattern of [07-CONFIGURATION.md](07-CONFIGURATION.md) |
| JVM exits at start naming `payplay.engine=legacy` or `server.address` | a hand-started override | log | remove the override; legacy needs lab mode and the address must be loopback |
| Maven: `Could not resolve dependencies` or a starter or plugin name error | offline, or Spring Boot 4.0.0 is not resolvable (check C-01, known defect 26) | Maven output | go online; if 4.0.0 does not resolve, pin 4.0.3 in `pom.xml` and record it in [17-VERIFICATION.md](17-VERIFICATION.md) |
| `build.sh`: `artefact MISSING` | the build finished without the jar or the `Cli` class | the Maven output | rerun; check that `target/payplay.jar` exists |
| `test.sh`: `no surefire report files from this run were found` | compilation error or no test matched `--class` | the Maven output above the summary | fix the compilation error or the class pattern |
| `test.sh` prints `skipped=2` | expected: two inherited UPI contract tests are skipped (known defect 21) | n/a | none |
| `seed.sh` exit 2 | nothing running, or lab mode off | message | `bash scripts/start.sh --lab` |
| `run-scenario.sh` exit 2 for a scenario | wrong runtime or none | the HINT lines | start `bash scripts/start.sh --lab`, or use `all` |
| a scenario exits 1 at once with `required command not found` | a missing tool (known defect 22) | message | install or select the tool (this is exit 1, not 2) |
| 404 `not_found` on `/lab/**` | lab mode off | `cat .run/lab` | `bash scripts/start.sh --lab` |
| 401 `unauthorized` on reconcile | wrong, missing or stale token | `ls -l .run/admin-token` | re-read the file after every `start.sh`; send the header through `-K -` |
| 503 `admin_disabled` | no admin token configured in that JVM | `GET /lab/config` does not show it; the process was started by hand | start through `bash scripts/start.sh` |
| 400 `invalid_idempotency_key` | the header is missing or does not match `^[A-Za-z0-9._-]{8,64}$` | the request headers | send a key of 8..64 allowed characters |
| 400 `invalid_request` for a body that looks fine | unknown property, wrong type or missing property; a bad body is reported before a bad key (known defect 24) | the exact message in the body | send exactly `orderId`, `amount` (integer), `currency`, `method`, `instrument` and optionally `provider` |
| 400 `malformed_json` | syntax error, duplicate key or trailing text | the body | fix the JSON |
| 400 `invalid_instrument` | the instrument does not match the method grammar (for example a 16-digit number) | the instrument text and the method of the request | use a fictional token such as `tok_card_ok_001`, `ok001@payplay`, `wal_ok_001` |
| 411 `length_required` from curl | a `POST` sent chunked or without a length (for example `-T -`, or an empty `POST` without `--data-raw ''`) | the request headers | use `--data-raw` (curl then sends `Content-Length`) |
| 413 `payload_too_large` | body above 4096 bytes | `wc -c` of the body | a smaller body |
| 415 `unsupported_media_type` | a `Content-Type` other than `application/json` | the request headers | send `Content-Type: application/json` |
| 422 `amount_mismatch` | the amount differs from the order total (O1 99900, O2 250000, O3 4950) | the amount in the request against the fixed order totals | send the order total in minor units |
| 409 `order_already_paid` | the order already has a SUCCEEDED, PARTIALLY_REFUNDED or REFUNDED payment | the payments of the order | refund and re-pay is not offered; `bash scripts/seed.sh` for a fresh fixture |
| 409 `payment_in_progress` | another payment of the order is CREATED, PENDING or UNKNOWN | the payments of the order | resolve it (section 8) |
| 422 `idempotency_key_reused` | the same key with another body | the first request | a new key for a new request |
| 503 `request_in_progress` | a duplicate waited `payplay.idempotency.wait-ms` (3000) for a first request that did not finish | `bus.byType` and the provider timeout | keep the provider timeout well below the idempotency wait |
| payment `UNKNOWN` | the provider call timed out (`PROVIDER_TIMEOUT`) | `GET /lab/vendors` `charges`; the events | section 8 |
| payment `PENDING` for a long time | asynchronous provider with no confirmation (`never001@payplay`), or a lost callback | the events; `providers.upinet.pending` | section 8.6 |
| `202` for `tok_card_late_001` even with the default timeout | `late` answers after 1500 ms, the guard gives up at 800 ms | n/a | expected |
| 502 `provider_unavailable` on a refund | the provider was DOWN or timed out; nothing was recorded and the claim was abandoned | `GET /lab/vendors` mode | set the vendor UP and retry with the SAME key (the vendor dedupes by refund reference, known defect 9) |
| 422 `refund_exceeds_captured` | the refund is more than the remaining amount | `refundedAmount` of the payment | refund at most the difference |
| webhook 401 `webhook_signature_invalid` | the secret in the file belongs to the last start only, or `--bad-signature` | `ls -l .run/webhook-secret` | use `--secret-file .run/webhook-secret` against the same run |
| webhook `ignored` | `already_applied`, `illegal_transition` or `provider_mismatch` | the `reason` | expected for late or foreign callbacks; the payment is unchanged |
| `bus.listenerFailures` above 0 | the faulty listener is on | `GET /lab/config` `faultyListener` | `POST /lab/listeners/faulty?enabled=false` or `POST /lab/reset` |
| vendor `charges` above `uniqueMerchantRefs` | a double charge: the legacy engine, or walletly called twice | `GET /lab/vendors`; `GET /lab/config` engine | the refactored engine prevents it; see S05-06 |
| `webhooks.rejected` rising under the legacy engine | the in-process UPI confirmation calls a webhook endpoint the legacy engine does not have (known defect 23) | `GET /lab/config` engine | cosmetic, lab only |
| a Boot-shaped JSON error without `X-Request-Id` | Tomcat rejected the request before the servlet (known defect 15) | bad percent-encoding or request line | fix the client URL |
| `tool.sh`: exit 2 and `--base must target 127.0.0.1 or localhost` | a non-loopback base | message | use `http://127.0.0.1:20501` |
| `tool.sh`: exit 3 | the request could not be made (application not running) | `bash scripts/health.sh` | start the application |
| `stop.sh`: `pid N is not the expected process; refusing to signal it` | a stale pid file after a reboot or pid reuse | n/a | nothing: the file is removed and nothing is signalled |
| `reset.sh`: `Refusing without --yes` or `refusing to delete unexpected path` | missing flag, or `.run` is a link or resolves elsewhere | message; `ls -ld .run` | pass `--yes`; inspect `.run` before deleting by hand |

---

## 18. Command cheat sheet

All commands run from `week-05`. Nothing here needs sudo.

```bash
# --- build and test
bash scripts/build.sh                                  # mvn -q -Dmaven.test.skip=true package
bash scripts/test.sh [--class NAME]                    # 437 declared tests, PREDICTED to pass

# --- start, switch runtime, stop
bash scripts/start.sh --lab                            # default: refactored, BY_METHOD, three providers, lab on
bash scripts/start.sh --lab --providers cardco,upinet,walletly,zenpay [--routing FAILOVER|LOWEST_FEE]
bash scripts/start.sh --lab --timeout-ms 300
bash scripts/start.sh --engine legacy --lab
bash scripts/health.sh                                 # exit 0 healthy, 1 unhealthy, 2 nothing started
bash scripts/stop.sh                                   # idempotent
bash scripts/reset.sh --yes                            # DESTRUCTIVE: deletes .run/

# --- fixture, counters, configuration (lab mode)
bash scripts/seed.sh                                   # POST /lab/reset
curl -sS -X POST http://127.0.0.1:20501/lab/stats/reset
curl -sS "http://127.0.0.1:20501/lab/stats?format=flat"
curl -sS http://127.0.0.1:20501/lab/config
curl -sS -X POST "http://127.0.0.1:20501/lab/config?routing=FAILOVER"
curl -sS http://127.0.0.1:20501/lab/vendors
curl -sS -X POST "http://127.0.0.1:20501/lab/vendors/cardco/mode?mode=DOWN"
curl -sS -X POST "http://127.0.0.1:20501/lab/vendors/cardco/mode?mode=SLOW&delayMs=1200"
curl -sS -X POST http://127.0.0.1:20501/lab/vendors/reset
curl -sS -X POST "http://127.0.0.1:20501/lab/listeners/faulty?enabled=true"

# --- API probes
curl -sS http://127.0.0.1:20501/actuator/health
curl -sS http://127.0.0.1:20501/api/v1/providers
curl -sS http://127.0.0.1:20501/api/v1/payments/PAY-000001
curl -sS http://127.0.0.1:20501/api/v1/payments/PAY-000001/events
curl -sS "http://127.0.0.1:20501/api/v1/payments?orderId=O1"

# --- reconcile (token over stdin)
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -sS -K - -X POST \
  http://127.0.0.1:20501/api/v1/admin/reconcile -H 'Content-Type: application/json' --data-raw ''

# --- lab tools
bash scripts/tool.sh duplicates --base http://127.0.0.1:20501 --order O1 --count 20 --mode same-key
bash scripts/tool.sh webhook --base http://127.0.0.1:20501 --provider upinet --merchant-ref PAY-000001 --event payment.succeeded --event-id evt-manual-0001 --secret-file .run/webhook-secret
bash scripts/tool.sh timeline --base http://127.0.0.1:20501 --payment-id PAY-000001
bash scripts/tool.sh changecost --root .

# --- scenarios
bash scripts/run-scenario.sh list | S05-NN | all

# --- evidence
cat .run/engine .run/routing .run/providers .run/lab .run/port
tail -n 50 .run/logs/app.log
ls -t .run/results | head
```

---

## 19. Daily checklist

Start of the day:

1. `cd` to `week-05` (quoted path); `java -version` shows 21; `command -v curl mvn` finds both.
2. `bash scripts/start.sh --lab` and expect the line `started engine=refactored routing=BY_METHOD providers=cardco,upinet,walletly lab=true url=http://127.0.0.1:20501`.
3. `bash scripts/health.sh`: `HEALTHY`; one probe: `curl -sS http://127.0.0.1:20501/api/v1/providers`.
4. `bash scripts/seed.sh` when you need a known fixture; `curl -sS -X POST http://127.0.0.1:20501/lab/stats/reset` before a measurement.

During work:

5. After any experiment that changed a vendor mode, the routing mode or the faulty listener, run `bash scripts/seed.sh` (it puts all three back) and confirm with `GET /lab/config` and `GET /lab/vendors`.
6. After a scenario that restarts the application, `cat .run/engine` must print `refactored` and `cat .run/providers` the default list.
7. Copy interesting `.run/results/` files out before any reset; write observed values into the blank tables of [09-SCENARIOS.md](09-SCENARIOS.md), [11-PERFORMANCE.md](11-PERFORMANCE.md) and [17-VERIFICATION.md](17-VERIFICATION.md), replacing a prediction only with an observation.
8. Keep one application; restart rather than stacking. Never run lab mode on a shared or exposed machine.

End of the day:

9. `bash scripts/stop.sh`; lab mode is never left on overnight.
10. Weekly or before sharing the folder: `bash scripts/reset.sh --yes` to delete `.run/` (both secrets, logs, results). Never commit `.run/` or paste a secret anywhere.
