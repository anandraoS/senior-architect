# 12 - Security

Status: GENERATED / NOT EXECUTED. This is a threat model written by reading the code, the scripts and the tests of PayPlay. No control was exercised, no scan was run and no penetration test was made. Whether a control holds on the Mac depends on behaviour of Spring Boot 4, Spring 7, Tomcat 11, Jackson 3 and the JDK that was not run (checks C-01 to C-20 of [17-VERIFICATION.md](17-VERIFICATION.md)); commands that rely on macOS tools or on that behaviour are marked "verify on the Mac". PayPlay is a laboratory: the only listener is 127.0.0.1:20501, every provider is an in-process simulator, every card, UPI address, wallet and order is fictional, and the "tokens" of the fixture (`tok_card_ok_001`) are test constants, not credentials. Nothing here makes the project production-safe; section 12 lists what a real payment gateway needs beyond this one. Known defects are cited only as "17 section 8 item N".

Related: [01-REQUIREMENTS.md](01-REQUIREMENTS.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [08-RUNBOOK.md](08-RUNBOOK.md), [09-SCENARIOS.md](09-SCENARIOS.md) (S05-03, S05-05, S05-09, S05-10, S05-12), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [17-VERIFICATION.md](17-VERIFICATION.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md), [adr/ADR-002-money-as-long-minor-units-inr-only.md](adr/ADR-002-money-as-long-minor-units-inr-only.md), [adr/ADR-011-idempotency-key-and-order-level-duplicate-guard.md](adr/ADR-011-idempotency-key-and-order-level-duplicate-guard.md), [adr/ADR-012-unknown-state-and-reconciliation.md](adr/ADR-012-unknown-state-and-reconciliation.md), [adr/ADR-013-failover-only-on-not-processed.md](adr/ADR-013-failover-only-on-not-processed.md), [adr/ADR-014-signed-webhooks-and-bounded-wait-over-async-confirmation.md](adr/ADR-014-signed-webhooks-and-bounded-wait-over-async-confirmation.md), [adr/ADR-015-coupled-legacy-baseline-kept-lab-only.md](adr/ADR-015-coupled-legacy-baseline-kept-lab-only.md), [adr/ADR-016-loopback-secrets-and-lab-endpoints.md](adr/ADR-016-loopback-secrets-and-lab-endpoints.md).

## 1. Scope, assets and rules of this document

| Asset | Where it lives | Why it matters |
|---|---|---|
| Webhook secret (HMAC-SHA256 key of the simulated provider callbacks) | generated at EVERY start by `scripts/start.sh` (48 hex characters from `/dev/urandom`), stored in `.run/webhook-secret` (mode 600, `.run` mode 700), handed to the JVM only as environment variable `PAYPLAY_WEBHOOK_SECRET`; read by the lab `Cli` only through `--secret-file` | whoever holds it can make the gateway believe that a provider confirmed, declined or failed any PENDING or UNKNOWN payment |
| Admin token (`X-Admin-Token` of `POST /api/v1/admin/reconcile`) | `.run/admin-token` (mode 600), environment variable `PAYPLAY_ADMIN_TOKEN`; sent to curl only through `-K -` standard input | triggers reconciliation, which changes payment states and makes one provider query per payment |
| Payment state (status, events, refunds, failure codes) | memory of the one JVM (`PaymentStore`, `Payment`) | integrity of the ledger: a wrong SUCCEEDED ships goods unpaid, a wrong FAILED invites a second charge |
| Idempotency registry | memory (`IdempotencyRegistry`) | the guard against duplicate charges; forgotten on restart (17 section 8 items 1 and 7) |
| Instrument data (fictional tokens, UPI addresses, wallet ids) | request bodies, transiently inside `ProviderCharge` and the vendor request; only the mask (`***001`) is stored | stands in for card data: a real gateway must never store or log it (section 12) |
| Remembered webhook event ids | memory (`WebhookProcessor.seenEventIds`, per provider) | the replay defence (17 section 8 item 3) |
| Lab controls | `/lab/**` (only with `payplay.lab.enabled=true`) | reset the fixture, steer the simulated vendors, read internal counters |
| Availability of the runtime | the request-thread pool, the heap | held threads and unbounded memory ([11-PERFORMANCE.md](11-PERFORMANCE.md)) |
| Logs and result files | `.run/logs/app.log`, `.run/results/` | must never contain a secret or an instrument |

Rules followed by the code and by this documentation (organisation rules plus the project brief): no secret in code, configuration, logs, tests, scripts or examples; no secret on a command line; secure defaults (loopback only, lab off, admin endpoint disabled until a token exists, legacy engine refused without lab mode); a security control is never disabled to make something work; external input (headers, query values, bodies, webhook callbacks, files read by the tools) is untrusted, and so is a provider's answer. The test sources never contain a literal secret: `AbstractPayPlayTest` builds the webhook secret and the admin token from random UUIDs in a static initialiser, per JVM. This document quotes no secret and no token value.

Reading the admin token for a manual call without a command-line secret (the helper of `scripts/lib.sh` prints one curl configuration line, `header = "X-Admin-Token: ..."`, and the scenarios feed it to `curl -K -`; use it only as standard input, never in a pipeline that logs it and never with `set -x`; verify on the Mac that the macOS curl accepts it, check C-10):

```bash
# working directory: week-05; the runtime was started with: bash scripts/start.sh --lab
. scripts/lib.sh
curl -sS -X POST "http://127.0.0.1:20501/api/v1/admin/reconcile" \
  -H 'Content-Type: application/json' --data-raw '' \
  -K - < <(admin_token_config)
```

Forging a signed callback for a manual test without putting the secret on a command line: the lab tool reads the secret from the FIRST LINE of a file and prints no secret (`--secret-file`), see section 11.

## 2. Trust boundaries and data flow

```mermaid
flowchart LR
  U["Local user process (same OS user, 127.0.0.1:20501, cleartext HTTP)"] -->|"POST /api/v1/payments, refunds (NO authentication)"| G["PayPlay gateway (one JVM, in-memory state)"]
  U -->|"POST /api/v1/admin/reconcile (X-Admin-Token)"| G
  U -->|"POST /webhooks/{provider} (X-Provider-Signature, HMAC-SHA256)"| G
  U -->|"/lab/** (lab mode only, no token)"| G
  G -->|"in-process calls through ports (SIMULATED providers, no network, no TLS)"| P["CardCo, UpiNet, Walletly, ZenPay simulators"]
  P -->|"in-process callback, signed with the webhook secret (SIMULATED)"| G
  L["Lab Cli (loopback guard, --secret-file)"] --> G
  F[".run/ files, mode 600: webhook-secret, admin-token, pid, logs"] -.-> G
```

Boundaries: (1) the machine boundary: the only listener is `server.address=127.0.0.1`, enforced at start by `StartupChecks`; (2) the OS user boundary: any process of the same user can connect, read `.run/` and read the environment of the JVM (17 section 8 item 14); (3) the application boundary: every header, path segment, query value, JSON body and webhook body is untrusted; (4) the provider boundary: in a real system it is the Internet (TLS, vendor authentication, signed callbacks); here it is a method call, so the lab can say NOTHING about vendor authentication or transport security (17 section 8 item 2). The simulated provider callback is signed with the same code path as a real one: the in-process emitter calls `WebhookSigner.sign` and then `PaymentFacade.webhook`, so the verifier is exercised even though no socket is.

## 3. Threat model (STRIDE summary)

| ID | Threat | S/T/R/I/D/E | Short answer in this lab | Section |
|---|---|---|---|---|
| T-01 | idempotency replay: the same request is sent again (client retry, double click, an attacker replaying a captured request) | T, R | atomic claim on (scope, key), fingerprint check, replay answers the stored payment and never executes again | 4.1 |
| T-02 | duplicate charge: concurrent requests, different keys for one order, a retry after a timeout, a failover after an unknown outcome | T | order guard under a per-order lock, UNKNOWN blocks the order, failover only on NOT_PROCESSED, vendor idempotent by merchant reference | 4.2 |
| T-03 | forged webhook: an unauthenticated caller claims a provider result | S, T | HMAC-SHA256 over the raw body, 401 before the body is interpreted | 4.3 |
| T-04 | replayed webhook: a captured valid callback is sent again, or sent to another provider's path | T | event id remembered per provider (duplicate), provider mismatch ignored; no timestamp window (17 section 8 item 3) | 4.4 |
| T-05 | timing side channel on a secret comparison | I | `MessageDigest.isEqual`; the admin token is hashed first | 4.5 |
| T-06 | unauthorised reconciliation | S, T, D, E | token, constant-time compare, 503 while no token exists | 4.6 |
| T-07 | the merchant API has no authentication: anyone who reaches the port can pay, refund and read; ids are sequential | S, I, E | NOT mitigated, by design of the lab (loopback only) | 4.7 |
| T-08 | the service is reachable from other machines | S, I, E | loopback binding checked at start | 4.8 |
| T-09 | a secret or an instrument is exposed (process list, files, logs, responses, dumps) | I | environment variables, mode 600 files, masks, masked `toString`, no echo; residual same-user visibility | 4.9 |
| T-10 | hostile bodies: oversize, chunked, wrong media type, duplicate keys, unknown fields, wrong types | T, D | 4096-byte limit decided from the header, exact media type, strict reader, strict webhook parser | 4.10 |
| T-11 | card data enters the system: a PAN-like instrument is sent | I | grammar of tokens only; rejected without echo; only the mask is stored | 4.11 |
| T-12 | error bodies and logs reveal internals | I | one error body, generic 500, no body in logs | 4.12 |
| T-13 | log forging or response splitting through `X-Request-Id` | T, R | accepted only when 1 to 64 of `[A-Za-z0-9_-]` | 4.13 |
| T-14 | the lab endpoints are used to reset, steer or read the gateway (also from a web page: DNS rebinding, cross-site POST) | T, I, D | lab flag plus loopback; NOT mitigated against a page in the user's browser (17 section 8 items 12 and 14) | 4.14 |
| T-15 | the defective legacy engine runs where it should not | T | refused at start without lab mode | 4.15 |
| T-16 | the lab tool is pointed at a remote host, or a secret reaches a command line | T, I | loopback guard before any socket, secret only from a file | 4.16 |
| T-17 | resource exhaustion: parked threads (`waitMs`, duplicates, refund queue), unbounded memory, reconciliation cost | D | bounded waits, but no bulkhead, no expiry, no rate limit | 4.17 |
| T-18 | money tampering: wrong amount, over-refund, refund of an unpaid payment, concurrent refunds | T | amount equals the order total, refund state and cumulative cap under a lock, integer money | 4.18 |
| T-19 | a late or contradicting provider callback corrupts a settled payment | T | state machine refuses the transition; the webhook is acknowledged and `ignored` | 4.19 |
| T-20 | repudiation: nobody can tell who paid, who refunded or who reconciled | R | no identity, in-memory audit trail only | 4.20 |

## 4. Controls, their residual risk and the defect items

Each subsection names the code that implements the control (as read), what it does, what it does not do, and a residual risk. Nothing was run; "the test proves" always means "the test, once run, is written to prove".

### 4.1 Idempotency replay (T-01)

Code: `IdempotencyRegistry.claim` (`ConcurrentHashMap.putIfAbsent` on the record `Key(scope, key)`), `PaymentService.pay` and `refund`, `RequestValidation.fingerprint`, `PaymentController` (status 200 and `Idempotent-Replay: true`).

What it does: the first caller for (scope, key) gets a fresh claim and executes; every other caller gets the same `CompletableFuture` and waits at most `payplay.idempotency.wait-ms` (3000 ms) for the resource id, then answers the CURRENT state of that payment as a replay (200). The fingerprint is a SHA-256 hex of `orderId|amount|currency|method|instrument|providerHint` (refund: `paymentId|amount|reason`); a key reused with a different fingerprint is 422 `idempotency_key_reused` and nothing is executed. Scopes `pay` and `refund` are independent. Validation runs BEFORE the claim and has no side effect, so a malformed request never consumes a key; errors are never stored (`abandon` frees the key and releases waiters with 409 `idempotency_abandoned`), so a client may retry a failed request with the same key. The key grammar is `^[A-Za-z0-9._-]{8,64}$`.

What it does not do: authenticate the caller (the key plus an identical body is the only credential of a replay, and the body contains the instrument, which makes a blind replay harder but not impossible); expire keys or bound the registry (17 section 8 item 7); survive a restart or work across instances (17 section 8 item 1); namespace keys per merchant (single tenant here).

Residual risk: a replay returns the current payment view to anyone who can present the same key and body (a lab with no accounts has no one else to protect it from). The security property that matters, one execution per key, is tested at three levels: `IdempotencyRegistryTest` (`thirtyTwoThreadClaimRaceGivesExactlyOneFreshClaim`, `abandonReleasesWaitersWith409AndFreesTheKey`, `awaitResourceIdTimesOutWith503RequestInProgress`), `IdempotencyTest` (sequential replay charges once, key reuse is 422, errors are not stored), and scenario S05-03 (20 concurrent requests, vendor `charges` 1).

### 4.2 Duplicate charge (T-02)

Code: `PaymentService.createUnderOrderGuard` and `guardOrder` (one `synchronized` block per order, `PaymentStore.orderLock`), `PaymentService.charge` (candidate loop), `PaymentService.applyOutcome`, `ProviderCharge.merchantRef` = payment id, `Reconciler`.

What it does, as a chain (each link covers a different way to pay twice):

1. the idempotency key covers the same request sent twice (4.1);
2. the order guard covers a DIFFERENT key for the same order: another payment of the order that is SUCCEEDED, PARTIALLY_REFUNDED or REFUNDED is 409 `order_already_paid`; one that is CREATED, PENDING or UNKNOWN is 409 `payment_in_progress`; DECLINED and FAILED never block. The check and the creation are one critical section per order, so two concurrent requests cannot both pass;
3. the UNKNOWN state blocks the order exactly like PENDING (ADR-012): a customer who retries after a timeout with a new key is refused until reconciliation decides, which is the property the coupled baseline lacks (its timeout is FAILED, so the retry charges again; `LegacyPaymentProcessorTest.timeoutIsFailedAndTheCustomersRetryChargesAgain`);
4. failover happens only when the provider answered NOT_PROCESSED ("certainly did nothing"); UNKNOWN is never followed by a second provider, because the first may have charged (ADR-013; `FailoverTest.anUnknownOutcomeNeverFailsOver`);
5. the provider reference is the payment id, so a vendor that deduplicates by reference (CardCo, UpiNet, ZenPay) cannot charge one payment twice; Walletly is deliberately NOT idempotent (`WalletlyApiTest.walletlyIsNotIdempotentSoACallTwiceChargesTwice`), so for wallets the gateway's own guards are the only defence;
6. reconciliation resolves an unknown outcome by asking the vendor, never by charging again.

What it does not do: protect across restarts or instances (items 1, 7), or across a gateway crash between "vendor charged" and "state recorded" (there is no durable intent log; the vendor ledger would show a charge the gateway never recorded, and `ledgerMismatches` would only reveal it for payments the gateway still remembers). The `fee` of a payment is the first candidate's and is not updated after a failover (a documented simplification, not a security matter).

Residual risk: single process, in-memory; a real gateway makes the key and the order guard database constraints (section 12). Tests: `OrderGuardTest` (4), `FailoverTest` (7), `ReconciliationTest` (11), scenarios S05-03, S05-04, S05-05.

### 4.3 Forged webhook (T-03)

Code: `WebhookController.receive`, `PaymentService.webhook` -> `WebhookProcessor.process`, `WebhookSigner.verify`.

What it does: the controller does NOT parse the body; it hands the raw bytes and the `X-Provider-Signature` header to the engine, because the HMAC must cover the bytes exactly as sent. The order of checks is: size and length (411, 413, in `BodyLimitFilter`), media type (415), provider enabled (404 `unknown_provider`), signature missing, empty or not verifying (401 `webhook_signature_invalid`), strict body shape (400 `invalid_webhook`: exactly the three string properties `eventId`, `merchantRef`, `event`, ids matching their grammars, `event` one of `payment.succeeded`, `payment.declined`, `payment.failed`), payment exists (404 `payment_not_found`). Payment existence is therefore revealed only to a caller that already holds a valid signature. The webhook counters distinguish applied, duplicate, ignored and rejected (400, 401 and 404 answers).

What it does not do: use a separate secret per provider (one shared secret, 17 section 8 item 3), bind a signature to a timestamp, or authenticate the sender in any other way. The unknown-provider answer precedes the signature check, which tells an unauthenticated caller which provider names are enabled; the same list is public at `GET /api/v1/providers`, so nothing new is disclosed (`WebhookTest.anUnknownProviderIsNotFoundBeforeAnySignatureCheck`).

Tests: `WebhookTest.aBadOrMissingSignatureIsRejectedAndChangesNothing`, `WebhookApiTest.aMissingOrWrongSignatureIs401AndChangesNothing`, `WebhookApiTest.anUnknownProviderIs404AndAnInvalidBodyIs400`, scenarios S05-09 and S05-12.

### 4.4 Replayed webhook, duplicate event, cross-provider replay (T-04)

Code: `WebhookProcessor.process` (`seenEventIds`: provider name to a concurrent set; `Set.add` is atomic), `Payment.apply`.

What it does: of two concurrent deliveries of one event id exactly one proceeds; the other is answered 200 `duplicate` (and the audit event `webhook.duplicate` records it). Event ids are remembered per provider and ONLY after the signature, the shape and the payment lookup succeeded (`WebhookTest.anUnknownPaymentIsNotFoundAndItsEventIdIsNotRemembered`, `eventIdsAreRememberedPerProvider`), so an attacker cannot burn a legitimate id with an unsigned request. A valid callback sent to the wrong provider path is 200 `ignored` with reason `provider_mismatch`; a repeat for a payment already in the target status is `ignored` `already_applied`; a callback the state machine does not accept (a late `payment.failed` for a SUCCEEDED payment) is `ignored` `illegal_transition` (see 4.19). The status of the payment never changes in any of these cases.

What it does not do: there is no timestamp and no replay window (a captured callback replayed after the event store was lost, or after a restart, is accepted again if the payment's state allows it: a replayed `payment.succeeded` for a PENDING payment would apply); the remembered set is unbounded (17 section 8 item 3). A captured callback replayed to a DIFFERENT provider's path consumes that provider's id slot (the signature verifies because the secret is shared); the effect is `ignored`, not a state change.

Residual risk: bounded by the fact that a replay can only repeat a result the real provider already sent for that payment id. Production adds a signed timestamp with a tolerance window, a bounded store with expiry, and a secret per provider (section 12).

### 4.5 HMAC and constant-time comparison (T-05)

Code: `WebhookSigner` (HmacSHA256, `HexFormat.of().formatHex`, `MessageDigest.isEqual`), `AdminController.authorize` (SHA-256 of both sides, then `MessageDigest.isEqual`).

What it does: the signature is lower-case hex of the HMAC-SHA256 of the raw body; `verify` recomputes it and compares the two ASCII byte arrays with `MessageDigest.isEqual`, whose running time does not depend on how many leading bytes matched (the length of a SHA-256 hex string is public, so a length mismatch returning early leaks nothing). Upper-case hex and other lengths are simply false (`WebhookSignerTest.theContractIsLowerCaseHexOnly`, `verifyHandlesSignaturesOfOtherLengthsWithoutThrowing`, `verifyRejectsATamperedSignature`). A new `Mac` instance is created per call because a `Mac` is not thread safe. The admin token is compared after hashing both sides with SHA-256, so neither the content nor the LENGTH of the presented token changes the comparison time. Secrets must be at least 16 characters (`StartupChecks`; `start.sh` generates 48 hex characters, 192 bits).

What it does not do: prove constant time empirically (no test measures timing; `MessageDigest.isEqual` being constant time is a documented JDK property, not a measured one here: check C-04). Network jitter would hide any timing difference on loopback anyway.

### 4.6 Admin token and reconciliation (T-06)

Code: `AdminController` (`/api/v1/admin/reconcile`), `PayPlayProperties.adminToken`, `StartupChecks`, `BodyLimitFilter` (the one exception for a body-less POST).

What it does: while no admin token is configured the endpoint answers 503 `admin_disabled` for EVERY request, with or without a header (secure default: no token, no operation; `LabDisabledTest.withoutAnAdminTokenReconcileIs503AndNothingElseChanges`); with a token, a missing or wrong `X-Admin-Token` is 401 `unauthorized` before any work is done (`AdminApiTest.aMissingOrWrongTokenIs401`). A configured token must be at least 16 characters. The filter order means an oversize body is 413 before the token is looked at (`InputHardeningTest.anOversizeBodyIs413BeforeAnyTokenOrJsonCheck`). The endpoint ignores its body, and a plain command line client sends no `Content-Length` for a body-less POST, so a missing header is tolerated for this one path only (a chunked request is still 411).

What it does not do (17 section 8 item 10): one shared token, no rotation, no per-operator identity, no rate limit or lockout, no audit of who called it. The token travels in a header over cleartext loopback HTTP. Reconciliation is also an availability lever: it makes one guarded provider query per payment that has a provider, sequentially, so its cost grows with the history ([11-PERFORMANCE.md](11-PERFORMANCE.md) section 5.1 and P-07); that is another reason the token matters. A degraded vendor can also make `ledgerMismatches` report a false mismatch (17 section 8 item 16).

### 4.7 The merchant API has no authentication (T-07)

Facts, read from the code: there is no security library on the class path (`pom.xml` has `spring-boot-starter-webmvc`, `spring-boot-starter-actuator` and the test starter), no filter that reads `Authorization`, no API key. Only two surfaces authenticate: `/api/v1/admin/**` (token) and `/webhooks/**` (HMAC). `POST /api/v1/payments`, `POST /api/v1/payments/{id}/refunds`, `GET /api/v1/payments/{id}`, `GET /api/v1/payments?orderId=`, `GET /api/v1/payments/{id}/events` and `GET /api/v1/providers` are open to any process that can connect to 127.0.0.1:20501.

Consequences: anyone on the machine can create a payment for any order, REFUND any payment (a valid key, an amount up to the refundable balance and a reason are enough), read the masked instrument, the provider, the fee and the full event history of any payment, and enumerate payments because ids are sequential (`PAY-000001`, `PAY-000002`, ...; the format is validated by `^PAY-[0-9]{6}$`, which also bounds the space to a million ids). Idempotency keys chosen by clients are the only secret-like value and they are chosen, not issued.

Classification: a LAB SIMPLIFICATION, accepted because the process is single-user, loopback-only and fictional; it is not one of the numbered defects of 17 section 8 and should be read together with items 12 and 14. It is NOT a pattern to copy: a real gateway authenticates every call (API keys or OAuth 2.0 client credentials, mTLS for service callers), authorises per merchant (a merchant sees and refunds only its own payments), issues non-guessable ids or checks ownership on every read, rate-limits per client, and namespaces idempotency keys per merchant. Section 8 (decision D-01) records the options.

### 4.8 Loopback binding (T-08)

Code: `application.properties` (`server.address=127.0.0.1`), `StartupChecks.validate` and `isLoopback`, `lab/Loopback` (the tool side).

What it does: the server binds to 127.0.0.1; `StartupChecks` refuses to start (an `IllegalStateException` with a clear message and no secret in it) when `server.address` is missing (which would bind every interface) or is not `127.x.x.x`, `localhost`, `::1`, `[::1]` or `0:0:0:0:0:0:0:1`. Because the check reads the Spring `Environment`, an ambient `SERVER_ADDRESS` is checked too; `start.sh` additionally removes `SERVER_*`, `SPRING_*`, `PAYPLAY_*` (except the heap tunable), `MANAGEMENT_*`, `JAVA_TOOL_OPTIONS`, `JDK_JAVA_OPTIONS` and `_JAVA_OPTIONS` from its own environment and starts the JVM from a subshell that unsets every exported variable except PATH, HOME, LANG and TMPDIR, plus the two secret variables. Test: `StartupChecksTest.aNonLoopbackServerAddressIsRefused`, `thePackagedDefaultsAreLoopbackSingleInstanceAndLabOff`. The actuator exposes `health` only (`management.endpoints.web.exposure.include=health`, `show-details=never`; `LabDisabledTest.theApiKeepsWorkingAndOnlyHealthIsExposed` expects 404 for the other actuator endpoints), and `spring.web.resources.add-mappings=false` switches static resources off.

What it does not do: protect against another local process or user (they can connect), or against a port forward someone sets up; cleartext HTTP means anything that can sniff loopback sees tokens (a local-only risk). Whether the socket really binds only to loopback is not tested by a connection test (verify with `lsof`, section 11).

### 4.9 Secrets handling per start, and instruments in memory and logs (T-09)

Code and scripts: `scripts/start.sh` (generation, files, environment hygiene), `scripts/lib.sh` (`admin_token_config`, `_scrub_environment`), `PayPlayProperties.toString`, `StartupChecks` (lengths only), `ProviderCharge.toString`, vendor request records, `ApiExceptionHandler`, `lab/WebhookCommand`.

What it does, per start:

| Item | Handling |
|---|---|
| generation | new webhook secret and new admin token at EVERY start: 24 random bytes from `/dev/urandom` as 48 hex characters each (`od -An -N24 -tx1`), so a leaked value dies with the process |
| files | `umask 077`, `.run` mode 700, `.run/webhook-secret` and `.run/admin-token` mode 600, written by the script and never printed; `reset.sh --yes` deletes `.run/` |
| JVM | only environment variables `PAYPLAY_WEBHOOK_SECRET` and `PAYPLAY_ADMIN_TOKEN`; the JVM arguments carry only non-secret settings (`--payplay.engine=...`); the secret variables are set inside a subshell right before `exec java`, so they are never in an argument list |
| curl | the admin token only through `curl -K -` standard-input configuration |
| lab `Cli` | the webhook secret only from a file (`--secret-file`, first line, trimmed, at most a small size, an empty first line is refused); `--bad-signature` sends a well-formed wrong signature instead; a usage error never echoes the secret (`CliGatewayTest.webhookUsageErrorsExitTwoAndNeverEchoTheSecret`) |
| `.env` | `env.example` holds `PAYPLAY_HEAP` only; the scripts ignore secrets from `.env` |
| configuration | `application.properties` has only empty-default placeholders (`${PAYPLAY_WEBHOOK_SECRET:}`); `PayPlayProperties.toString` prints `webhookSecret=***, adminToken=***` (asserted in `StartupChecksTest`, the packaged-defaults test); startup refusals name the property and a length, never a value (`aBlankOrShortWebhookSecretIsRefusedWithoutEchoingIt`) |
| tests | secrets are random UUID-based values per JVM, never literals |
| instruments | the request instrument is held only transiently (the `Validated` record, `ProviderCharge`, the vendor request); the payment stores the mask (`***` plus the last three characters, UPI `***001@payplay`), the registry stores a SHA-256 fingerprint; `ProviderCharge.toString`, `CardCoRequest.toString`, `WalletDebit.toString` and `ZenPayOrder.toString` print `***` for the instrument (`ProviderChargeTest.toStringNeverShowsTheInstrument`; the vendor records have no test of their own: UNVERIFIED by a test) |
| logs | the only logging is `ApiExceptionHandler` (an unexpected 500 and a framework 5xx: exception plus request id, never the request body) and `InProcessWebhookEmitter` (the provider name and the exception CLASS name); scenario S05-12 greps `.run/logs/app.log` for both secrets and counts 0 (PREDICTED) |

What it does not do (17 section 8 item 14, check C-11): hide the environment from the same OS user (`ps eww`, `/proc`), and the files are readable by the same user. JFR recordings, heap dumps and crash reports of the JVM contain the environment and therefore both secrets: never record, dump or share them from a lab JVM ([11-PERFORMANCE.md](11-PERFORMANCE.md) uses `jcmd GC.heap_info` only). An exception message from a vendor or a library that happened to contain an instrument would reach the log through the 500 handler; the simulators' messages contain none.

### 4.10 Body limits, media type and strict JSON (T-10)

Code: `RequestIdFilter` (+10), `RequestStatsFilter` (+20), `BodyLimitFilter` (+30, `Limits.MAX_BODY_BYTES` = 4096), `BodyReader` (`requireJson`, `readBytes`, `readObject`, `requiredString`, `requiredInteger`), `core/StrictJson` (webhook body), the strict mapper bean in `ServiceBeans`.

What it does: for every POST under `/api/v1/` and `/webhooks/`, a missing `Content-Length` (chunked or unknown length) is 411 `length_required` (except the body-less reconcile call), a non-numeric or negative length is 400, a declared length above 4096 bytes is 413 `payload_too_large`; the decision uses the header alone, so the server never buffers or parses a large body first, and it happens before any token, media-type or JSON check (`InputHardeningTest.aMissingContentLengthIs411BeforeAnyOtherCheck`, `anOversizeBodyIs413BeforeAnyTokenOrJsonCheck`). `BodyReader.readBytes` still reads at most 4097 bytes, so a lying `Content-Length` cannot smuggle more. The media type must be exactly `application/json`, with no charset or UTF-8 only (415 otherwise; `onlyApplicationJsonWithUtf8IsAccepted`). The bytes are decoded as strict UTF-8 (malformed input is reported, not replaced), parsed with duplicate-key detection and trailing-token rejection (400 `malformed_json`, check C-02), must be an object, may contain only the known properties (400 `invalid_request` for an unknown property, a missing one or a wrong type: a number is never coerced into a string or the reverse, a fraction or a string is never an integer). Query values are matched against small grammars first (`waitMs` is `^[0-9]{1,5}$` and at most 5000). The webhook body is parsed by a second, tiny strict parser that accepts exactly one object of string properties and rejects `null` and invalid UTF-8 (`StrictJsonTest`). Parser syntax messages are never returned or logged because they may quote the body.

What it does not do: any limit on the header size or on a slow body (slowloris) beyond Tomcat's defaults (UNVERIFIED for Tomcat 11), any rate limit, any request timeout of the server; HTTP/2 is not enabled. Container-level rejections (an invalid request line, bad percent-encoding) use Boot's error body, not the contract body (17 section 8 item 15). The check of the filter order relies on Spring MVC filter ordering (check C-19).

### 4.11 Instruments: tokens only, no PAN, no echo (T-11)

Code: `core/method/RegexMethodHandler.validate` (whole-string grammar), `CardHandler`, `UpiHandler`, `WalletHandler`, `MethodHandlers`, `Errors.invalidInstrument`, `Payment` (stores `instrumentMask` only).

What it does: the instrument must match the grammar of its method (card `^tok_card_(ok|decline|slow|timeout|late|error)_[0-9]{3}$`, wallet `^wal_(ok|low|timeout|late|error)_[0-9]{3}$`, UPI `^(ok|slow|fail|never)[0-9]{3}@payplay$`). A 16-digit PAN-like value fails with 400 `invalid_instrument`, the message is a fixed text that never contains the input, and nothing is stored or counted for it (`PaymentValidationTest.aPanLikeInstrumentIsRejectedAndNeverEchoed`, `InputHardeningTest.aCardNumberLikeInstrumentIsRejectedAndNeverEchoed`: "appears in no body and no statistic", scenario S05-12). Masks keep the last three characters or digits (`MethodHandlersTest.masksKeepOnlyTheLastThreeCharactersOrDigits`) and masking an invalid instrument is refused instead of leaking it. The legacy engine duplicates the regex inline (part of its lesson), so it has the same grammar without the shared handler.

What it does not do: anything a real gateway needs for card data. PayPlay never receives a card number by design: the "instrument" is a token that stands in for what a hosted field, a wallet or a UPI collect request would give the gateway. Section 12 lists the PCI scope questions that begin where this lab stops.

### 4.12 Error bodies without internals; logs (T-12)

Code: `api/ApiExceptionHandler` (a `ResponseEntityExceptionHandler`), `api/ApiErrors`, `core/Errors`, `api/ErrorBody`, `NoStoreFilter`.

What it does: every error has the same body `{"status":N,"error":"code","message":"fixed text"}`; a `PayPlayException` carries its own status, code and a fixed message that never contains the request value; a framework 404 or 405 maps to `not_found` or `method_not_allowed`; any other exception is 500 `internal_error` with a generic message, and the detail (exception plus request id, never the body) goes to the server log only. Every `/api/v1` response carries `Cache-Control: no-store` and an `X-Request-Id`. Tests: `InputHardeningTest.noErrorBodyLeaksInternals` (no stack trace, package or class name), `everyApiAndWebhookResponseIsNoStore`, scenario S05-12 (19 assertions, 0 secret occurrences).

What it does not do: container-level rejections (invalid request line, bad percent-encoding) use Boot's error body (17 section 8 item 15), and the MVC handler may add `not_acceptable` (406) and `request_error` for other framework 4xx statuses. The 500 log line holds a stack trace, which can name internal classes: logs are for the operator and must be protected as such.

### 4.13 Request id (T-13)

Code: `api/RequestIdFilter` (first filter, +10). An incoming `X-Request-Id` is echoed only when it matches `[A-Za-z0-9_-]{1,64}`; anything else (too long, spaces, control characters, line breaks) is replaced by a fresh UUID, so a caller cannot forge log lines or split a response through the header. Test: `InputHardeningTest.theRequestIdIsEchoedWhenValidAndReplacedWhenNot`. Residual risk: none worth listing; the request id is not an identity.

### 4.14 Lab endpoints (T-14, 17 section 8 items 12 and 14)

Code: `api/LabController` (`@ConditionalOnProperty(name = "payplay.lab.enabled", havingValue = "true")`), `api/LabDisabledController`, `scripts/start.sh --lab`.

What it does: without `payplay.lab.enabled=true` EVERY request under `/lab/**`, any method, any depth, answers 404 `not_found` (`LabDisabledTest.everyMethodOnLabPathsIs404NotFoundWhenLabModeIsOff`); lab mode is off by default (`application.properties`, `thePackagedDefaultsAreLoopbackSingleInstanceAndLabOff`). With the flag on, the surface is: `GET /lab/stats`, `/lab/config`, `/lab/vendors`, `/lab/patterns`, and the state-changing `POST /lab/reset`, `/lab/stats/reset`, `/lab/config?routing=`, `/lab/vendors/{name}/mode`, `/lab/vendors/reset`, `/lab/listeners/faulty`. No response contains a secret. `POST /lab/config` rejects every query parameter except `routing` with 400.

What it does not do: authenticate. The lab endpoints have no token, only the loopback address and the flag. Reasoning about browsers (UNVERIFIED, no browser test exists):

- cross-site request: a web page the user visits while lab mode is on can make the browser send a POST to `http://127.0.0.1:20501/lab/reset` with no body and no custom header. That is a "simple" request, so the browser sends it without a preflight, and the side effect happens even though the page cannot read the answer: it can wipe payments, set a vendor DOWN, switch routing to FAILOVER or LOWEST_FEE (which changes which simulated provider gets a payment) or turn on the faulty listener;
- DNS rebinding: the `Host` header is not validated, so a page whose domain is re-pointed to 127.0.0.1 becomes same-origin with the service and can also READ every GET (`/lab/stats`, every payment);
- `/api/v1` POSTs require `Content-Type: application/json`, which makes them non-simple (a preflight without CORS headers blocks them from a foreign page); the admin and webhook endpoints additionally need a secret header. DNS rebinding bypasses the same-origin barrier, not the token or the signature.

Residual risk: accepted for a local lab, mitigated by procedure: run with `--lab` only while experimenting, stop the application afterwards (`bash scripts/stop.sh`), do not browse untrusted pages meanwhile. Section 8 (D-01) lists the options.

### 4.15 The defective legacy engine (T-15)

Code: `StartupChecks` (`engine=legacy` requires `payplay.lab.enabled=true`), `start.sh` (`--engine legacy` is refused without `--lab`), `legacy/LegacyPaymentProcessor`. The baseline has no idempotency, no order guard, no amount check, treats a timeout as FAILED, allows cumulative over-refund and blocks request threads on UPI (17 section 8 item 6: defective on purpose; its defects are the lesson, `LegacyPaymentProcessorTest` documents each). The refusal without lab mode keeps it from running in a configuration that looks real (`StartupChecksTest.theLegacyEngineNeedsLabModeAndUnknownEnginesAreRefused`). Its in-process UPI confirmations still reach `facade.webhook` and are answered 404 (17 section 8 item 23).

### 4.16 The lab tool (T-16)

Code: `lab/Loopback.base`, `lab/WebhookCommand`, `lab/Args`. Every `--base` is parsed before any socket opens and refused (exit 2) unless the host of the parsed URI is exactly `127.0.0.1` or `localhost`, with no user info, no path and no query (`http://127.0.0.1@example.com` and `http://127.0.0.1.example.com` are refused because the host is taken from the parsed URI, not from a substring). The `webhook` command signs with a secret read from a file; refusing every other host means a typo cannot send a signed callback to a foreign server (`CliGatewayTest.webhookToANonLoopbackHostIsRefusedBeforeAnySocketIsOpened`, `webhookIsSignedWithTheFirstLineOfTheSecretFile`, `webhookBadSignatureSendsADifferentWellFormedSignatureAndReportsTheRejection`). Residual risk: `localhost` may resolve to `::1` while the server listens on IPv4 only (use `127.0.0.1`; verify on the Mac).

### 4.17 Availability: waits, queues and unbounded state (T-17)

Bounded: a provider call (guard timeout, default 800 ms, 1 to 10000), a client wait (`waitMs` 0 to 5000), a duplicate's wait (3000 ms, then 503 `request_in_progress`), the body (4096 bytes), at most one payment in flight per order (so at most three with the fixture). NOT bounded, and therefore the abuse paths: the number of concurrent provider calls (no bulkhead, no breaker, 17 section 8 item 8); the queue of refunds behind one payment's lock, which has no timeout and is held across the provider call (item 18); the memory of payments, audit events, receipts, idempotency entries and webhook event ids (items 1, 3, 7); the list endpoint, which is not paginated; the cost of one reconciliation call, which makes a provider query per payment; the synchronous event bus (item 11); request rates (no rate limit anywhere). `POST /lab/reset` and the payment reset are not atomic against in-flight requests (item 19, lab use only). Analysis and predictions: [11-PERFORMANCE.md](11-PERFORMANCE.md). Residual risk: a local caller can exhaust the heap or the 200-thread pool (ASSUMPTION) by repeating requests; a real gateway needs admission control, per-client quotas, bulkheads, expiry and bounded stores.

### 4.18 Money tampering (T-18)

Code: `RequestValidation.requireAmountInRange` (1 to 10,000,000), `PaymentService.validate` (currency must be the order's, amount must EQUAL the order total: 422 `amount_mismatch`), `PaymentService.refundLocked`, `Payment.addRefund` (synchronized: status and cumulative amount checked together), `PaymentStore.refundLock` and `refundIdFor`, `PercentFee` (`Math.multiplyExact`).

What it does: the client never chooses the price (the order fixture does; a different amount is refused), money is a `long` in minor units (ADR-002), so there is no floating point and a multiplication overflow throws instead of wrapping. A refund needs a SUCCEEDED or PARTIALLY_REFUNDED payment (409 `invalid_refund_state`), at most the refundable balance (422 `refund_exceeds_captured`), a reason of 1 to 100 characters; refunds of one payment are serialized by a lock so two concurrent refunds cannot both pass the balance check; the refund id (also the provider's refund reference) is allocated once per idempotency key plus fingerprint and remembered (`refundIdFor`), so a client retry after a 502 reuses it and a vendor that deduplicates by refund reference cannot refund twice. A refund the provider declined is 422 `refund_declined` and records nothing; any other provider outcome is 502 `provider_unavailable`, records nothing and abandons the claim so the retry can proceed. Tests: `PaymentRefundTest` (`cumulativeOverRefundIsRejected`, `concurrentRefundsNeverExceedTheCapturedAmount`), `RefundTest` (`refundsOfOnePaymentAreSerializedSoTheTotalNeverExceedsTheCapture`, `anUnavailableProviderIs502AbandonsTheClaimAndTheRetryReusesTheRefundReference`), scenario S05-08. The baseline contrast: `LegacyPaymentProcessorTest.overRefundAcrossCallsIsPossible`.

What it does not do: authorise who may refund (4.7), support more than INR or one capture per payment (17 section 8 item 5), or make a refund that timed out at the vendor visible (item 9: the refund may have happened at the vendor while the gateway recorded nothing until the retry).

### 4.19 Late or contradicting callbacks (T-19)

Code: `domain/state/*` (the transition table), `Payment.apply` (synchronized, appends the event, `notifyAll`), `WebhookProcessor.process`, `Transitions.tryApply`. The transition table accepts 19 of the 80 (state, trigger) cells and the three terminal states (DECLINED, FAILED, REFUNDED) accept nothing (`PaymentStateTableTest`); two conflicting triggers racing for one payment let exactly one win (`PaymentTest.concurrentConflictingTriggersLetExactlyOneWin`). A callback the state does not accept is acknowledged with 200 `ignored` (a provider must get a 2xx to stop retrying) and recorded as the audit event `webhook.ignored`; the status does not change (`WebhookApiTest.aLateContradictingEventIsIgnoredAndTheStatusStays`, `WebhookTest.aLateFailureForASucceededPaymentIsIgnoredAsIllegalTransition`, `aWebhookAfterReconciliationIsIgnoredAsAlreadyApplied`). The same table protects reconciliation (`tryApply` leaves a payment that a webhook decided meanwhile alone; 17 section 8 item 17 notes the cosmetic counter effect).

### 4.20 Repudiation and audit (T-20)

Code: `observer/AuditTrailListener`, `domain/PaymentEvent`, `GET /api/v1/payments/{id}/events`. Every state change is recorded with a sequence number, the trigger, a detail text and a UTC timestamp, and the bus keeps an audit trail per payment. There is no actor: nothing says WHO paid, refunded or reconciled (no identity, 4.7 and 4.6), the trail lives in memory and is lost on restart (item 1), and it is unbounded until reset. A real gateway keeps an append-only audit log with actor, source, request id and a retention policy.

## 5. Controls table: where each control lives and which test covers it

The IDs K-nn are control IDs of this document (not the check IDs C-01 to C-20 of [17-VERIFICATION.md](17-VERIFICATION.md)). Class names are under `com.senior.payplay`; tests are under the same packages in `src/test/java`. All tests are PREDICTED to pass and none was executed.

| ID | Control | Where in the code | Tests that cover it | Scenario | Threat |
|---|---|---|---|---|---|
| K-01 | atomic idempotency claim, one execution per (scope, key) | `idempotency.IdempotencyRegistry.claim`, `core.PaymentService.pay`, `refund` | `IdempotencyRegistryTest` (13, e.g. `thirtyTwoThreadClaimRaceGivesExactlyOneFreshClaim`), `IdempotencyTest` (8), `PaymentApiTest` (replay 200 with the header) | S05-03 | T-01 |
| K-02 | request fingerprint, key reuse is 422 | `core.RequestValidation.fingerprint`, `PaymentService.replayOfPayment`, `replayOfRefund` | `RequestValidationTest.fingerprintIsADeterministicSha256HexOfTheParts`, `IdempotencyTest.reusingAKeyWithAnotherRequestIsUnprocessableAndChargesNothingMore`, `RefundTest.reusingARefundKeyForAnotherRequestIsUnprocessable` | S05-03 | T-01 |
| K-03 | errors are never stored, claim abandoned, waiters released | `IdempotencyRegistry.abandon`, `PaymentService.pay` (finally) | `IdempotencyTest.errorsAreNotStoredSoTheSameKeyCanBeRetried`, `anInternalProviderErrorFailsThePaymentAnswers500AndFreesTheKey`, `IdempotencyRegistryTest.abandonReleasesWaitersWith409AndFreesTheKey` | S05-03 | T-01 |
| K-04 | order guard under a per-order lock | `PaymentService.createUnderOrderGuard`, `guardOrder`, `PaymentStore.orderLock` | `OrderGuardTest` (4) | S05-03 | T-02 |
| K-05 | UNKNOWN blocks the order, failover never follows UNKNOWN or a decline | `PaymentService.charge`, `applyOutcome` | `OrderGuardTest.pendingUnknownAndCreatedPaymentsBlockWithPaymentInProgress`, `FailoverTest.anUnknownOutcomeNeverFailsOver`, `aDeclineNeverFailsOver` | S05-04, S05-05 | T-02 |
| K-06 | vendor reference = payment id; vendor-side idempotency (not Walletly) | `port.ProviderCharge` (`merchantRef`), vendor ledgers | `ProviderContractTest.theSameMerchantReferenceChargedTwiceFollowsTheVendorsIdempotency`, `CardCoClientTest.aSecondCallWithTheSameReferenceIsDeduplicated`, `WalletlyApiTest.walletlyIsNotIdempotentSoACallTwiceChargesTwice` | S05-03 | T-02 |
| K-07 | reconciliation instead of retry | `core.Reconciler`, `PaymentService.reconcile` | `ReconciliationTest` (11), `AdminApiTest.aProviderTimeoutIsResolvedByReconciliationAndTheLedgersAgree` | S05-05, S05-07 | T-02 |
| K-08 | HMAC-SHA256 over the raw body, lower-case hex | `core.WebhookSigner.sign`, `verify`, `api.WebhookController` | `WebhookSignerTest` (6), `WebhookTest.aBadOrMissingSignatureIsRejectedAndChangesNothing`, `WebhookApiTest.aMissingOrWrongSignatureIs401AndChangesNothing` | S05-09, S05-12 | T-03 |
| K-09 | constant-time comparison | `WebhookSigner.verify` (`MessageDigest.isEqual`), `api.AdminController.authorize` (SHA-256 then `isEqual`) | `WebhookSignerTest.verifyHandlesSignaturesOfOtherLengthsWithoutThrowing` (behaviour, not timing) | none | T-05 |
| K-10 | event-id dedupe, remembered only after verification, per provider | `core.WebhookProcessor.process` (`seenEventIds`) | `WebhookTest.aDuplicateEventIdIsAnsweredAndNotAppliedTwice`, `eventIdsAreRememberedPerProvider`, `anUnknownPaymentIsNotFoundAndItsEventIdIsNotRemembered`, `WebhookApiTest.aSignedSuccessEventIsAppliedAndARepeatedEventIdIsADuplicate` | S05-09 | T-04 |
| K-11 | provider mismatch, already applied and illegal transition are acknowledged and ignored | `WebhookProcessor.process`, `Transitions.tryApply` | `WebhookTest.aWebhookFromAnotherProviderIsIgnoredWithProviderMismatch`, `aSecondConfirmationIsIgnoredAsAlreadyApplied`, `aLateFailureForASucceededPaymentIsIgnoredAsIllegalTransition`, `WebhookApiTest.aWebhookForAnotherProviderIsIgnoredAsProviderMismatch` | S05-09 | T-04, T-19 |
| K-12 | payment state machine (19 of 80 cells accepted, terminal states accept nothing) | `domain.state.*`, `domain.Payment.apply` | `PaymentStateTableTest` (9), `PaymentTest.concurrentConflictingTriggersLetExactlyOneWin` | S05-09 | T-19 |
| K-13 | admin token, 401 on missing or wrong | `api.AdminController.authorize` | `AdminApiTest.aMissingOrWrongTokenIs401` | S05-05, S05-12 | T-06 |
| K-14 | admin endpoint disabled until a token exists (503) | `AdminController.authorize`, `config.StartupChecks` (token length) | `LabDisabledTest.withoutAnAdminTokenReconcileIs503AndNothingElseChanges`, `StartupChecksTest.aShortAdminTokenIsRefusedButABlankOneIsAllowed` | none (`start.sh` always sets a token) | T-06 |
| K-15 | loopback binding, refused otherwise | `application.properties`, `StartupChecks.isLoopback` | `StartupChecksTest.aNonLoopbackServerAddressIsRefused`, `thePackagedDefaultsAreLoopbackSingleInstanceAndLabOff` | none | T-08 |
| K-16 | startup refusals (secret length, engine without lab, routing, providers, ranges) | `config.StartupChecks.validate` | `StartupChecksTest` (9) | none | T-09, T-15 |
| K-17 | per-start random secrets, mode 600 files, environment-only delivery, scrubbed environment | `scripts/start.sh`, `scripts/lib.sh` (`_scrub_environment`, `admin_token_config`) | none (shell; static review only) | S05-12 (greps responses and the log) | T-09 |
| K-18 | secrets and instruments masked in `toString`, no echo in messages | `config.PayPlayProperties.toString`, `port.ProviderCharge.toString`, vendor request records, `core.Errors` | `ProviderChargeTest.toStringNeverShowsTheInstrument`, `StartupChecksTest` (packaged defaults: the secret is not in `toString`), `aBlankOrShortWebhookSecretIsRefusedWithoutEchoingIt` | S05-12 | T-09, T-11 |
| K-19 | body size and length decided from the header, before any other check | `api.BodyLimitFilter`, `api.Limits`, `BodyReader.readBytes` | `InputHardeningTest.aMissingContentLengthIs411BeforeAnyOtherCheck`, `anOversizeBodyIs413BeforeAnyTokenOrJsonCheck`, `AdminApiTest.theBodyIsIgnoredAndAMissingContentLengthIsTolerated` | S05-12 | T-10 |
| K-20 | exact media type `application/json`, UTF-8 only | `BodyReader.requireJson` | `InputHardeningTest.onlyApplicationJsonWithUtf8IsAccepted`, `WebhookApiTest.theMediaTypeMustBeJson` | S05-12 | T-10 |
| K-21 | strict JSON: duplicate keys, trailing tokens, unknown or wrongly typed properties; strict webhook parser | `BodyReader.readObject`, `requiredString`, `requiredInteger`, `ServiceBeans.payPlayJsonMapper`, `core.StrictJson` | `InputHardeningTest.syntaxErrorsEmptyBodyDuplicateKeysAndTrailingTokensAreMalformedJson`, `wrongShapesUnknownPropertiesAndWrongTypesAreInvalidRequest`, `StrictJsonTest` (3) | S05-12 | T-10 |
| K-22 | instrument grammar per method, only masks stored | `core.method.RegexMethodHandler`, `CardHandler`, `UpiHandler`, `WalletHandler` | `MethodHandlersTest` (6), `PaymentValidationTest.aPanLikeInstrumentIsRejectedAndNeverEchoed`, `InputHardeningTest.aCardNumberLikeInstrumentIsRejectedAndNeverEchoed` | S05-12 | T-11 |
| K-23 | one error body, generic 500, no body in logs | `api.ApiExceptionHandler`, `api.ApiErrors`, `api.ErrorBody` | `InputHardeningTest.noErrorBodyLeaksInternals` | S05-12 | T-12 |
| K-24 | request id accepted only when well formed | `api.RequestIdFilter` | `InputHardeningTest.theRequestIdIsEchoedWhenValidAndReplacedWhenNot` | none | T-13 |
| K-25 | `Cache-Control: no-store` on every API and webhook response | `api.NoStoreFilter` | `InputHardeningTest.everyApiAndWebhookResponseIsNoStore` | none | T-12 |
| K-26 | lab endpoints absent unless the flag is on | `api.LabController` (`@ConditionalOnProperty`), `api.LabDisabledController` | `LabDisabledTest.everyMethodOnLabPathsIs404NotFoundWhenLabModeIsOff`, `LabApiTest` (10) | S05-02 to S05-12 use lab mode | T-14 |
| K-27 | lab tool loopback guard and secret only from a file | `lab.Loopback.base`, `lab.WebhookCommand` | `CliGatewayTest` (11, e.g. `webhookToANonLoopbackHostIsRefusedBeforeAnySocketIsOpened`, `webhookUsageErrorsExitTwoAndNeverEchoTheSecret`), `ArgsTest` (5) | S05-09 | T-16 |
| K-28 | refund state, cumulative cap and per-payment lock | `PaymentService.refundLocked`, `domain.Payment.addRefund`, `core.PaymentStore.refundLock` | `PaymentRefundTest` (11), `RefundTest` (12), `RefundApiTest` (5) | S05-08 | T-18 |
| K-29 | the client cannot choose the price (amount equals the order total, INR only, integer money) | `PaymentService.validate`, `core.RequestValidation.requireAmountInRange`, `provider.fee.PercentFee` | `PaymentValidationTest` (`eachValidationCodeIsRaisedWithItsStatus`), `FeePolicyTest` | S05-12 (`amount_mismatch`) | T-18 |
| K-30 | the defective legacy engine is lab-only | `StartupChecks`, `scripts/start.sh` | `StartupChecksTest.theLegacyEngineNeedsLabModeAndUnknownEnginesAreRefused`, `LegacyEngineTest` (4) | S05-06 | T-15 |
| K-31 | actuator health only, no static resources | `application.properties` | `LabDisabledTest.theApiKeepsWorkingAndOnlyHealthIsExposed` | none | T-08, T-12 |
| K-32 | provider isolation: vendor types never leave the adapter, the core never imports a vendor | `provider.AbstractProviderAdapter`, `ArchitectureRulesTest` | `ArchitectureRulesTest` (7) | S05-11 | T-12 (a vendor failure never reaches a client as a vendor exception) |

## 6. Abuse cases

| ID | Attack | Expected result (PREDICTED) | Control | Test or scenario |
|---|---|---|---|---|
| AC-01 | resend a successful payment request 20 times in parallel with one key | one payment, 19 replays (200), vendor `charges` 1 | K-01 | S05-03 |
| AC-02 | same key, different amount or order | 422 `idempotency_key_reused`, nothing executed | K-02 | `IdempotencyTest`, S05-03 |
| AC-03 | 20 different keys for one order at once | one payment, 19 x 409 (`payment_in_progress` or `order_already_paid`), vendor `charges` 1 | K-04 | `OrderGuardTest`, S05-03 |
| AC-04 | the customer retries with a new key after a timeout | 409 `payment_in_progress` while the payment is UNKNOWN, then reconciliation decides | K-05, K-07 | S05-05 |
| AC-05 | a provider is slow, the client hopes a failover will charge another provider | no failover after UNKNOWN; failover only after NOT_PROCESSED | K-05 | `FailoverTest`, S05-04 |
| AC-06 | unsigned or wrongly signed webhook "payment succeeded" | 401 `webhook_signature_invalid`, status unchanged | K-08 | S05-09, S05-12 |
| AC-07 | correctly signed duplicate of a real callback | 200 `duplicate`, no second state change, one receipt | K-10 | S05-09, S05-10 |
| AC-08 | a signed late `payment.failed` for a SUCCEEDED payment | 200 `ignored` `illegal_transition`, status stays SUCCEEDED | K-11, K-12 | S05-09 |
| AC-09 | a captured upinet callback sent to `/webhooks/cardco` | 200 `ignored` `provider_mismatch` (or 404 `payment_not_found` for an unknown reference); status unchanged | K-11 | `WebhookTest` |
| AC-10 | `POST /api/v1/admin/reconcile` without or with a wrong token | 401 `unauthorized` | K-13 | S05-05, `AdminApiTest` |
| AC-11 | body of 5000 bytes, chunked body, `text/plain`, duplicate JSON keys, unknown property | 413, 411, 415, 400 `malformed_json`, 400 `invalid_request` | K-19, K-20, K-21 | S05-12 |
| AC-12 | a 16-digit card-number-like instrument | 400 `invalid_instrument`, value not echoed or stored | K-22 | S05-12 |
| AC-13 | refund more than was captured, twice in parallel, or on an unpaid payment | 422 `refund_exceeds_captured`; the total never exceeds the amount; 409 `invalid_refund_state` | K-28 | S05-08 |
| AC-14 | pay with a different amount than the order's | 422 `amount_mismatch` | K-29 | S05-12 |
| AC-15 | an unauthenticated local process pays or refunds an order | SUCCEEDS (no authentication, section 4.7) | none | not a test: a documented gap |
| AC-16 | a web page triggers `POST /lab/reset` while lab mode is on | likely SUCCEEDS (simple request, section 4.14; UNVERIFIED) | none (procedure only) | not a test: a documented gap |
| AC-17 | enumerate `PAY-000001`, `PAY-000002`, ... | every existing payment is readable (section 4.7) | none | not a test: a documented gap |
| AC-18 | 200 parallel `POST /api/v1/payments?waitMs=5000` requests with `never001@payplay` (a callback that never comes) | the fixture caps payments in flight at three (one per order) and refuses the rest at the order guard, so the thread pool survives; with many independent orders it would not ([11-PERFORMANCE.md](11-PERFORMANCE.md) section 5.4) | bounded `waitMs` only | none |

## 7. Supply chain and build

`pom.xml` uses `spring-boot-starter-parent` 4.0.0 (UNVERIFIED: only 4.0.3 and 4.1.0 jars were available to the generator; if 4.0.0 does not resolve, pin 4.0.3: 17 section 8 item 26, check C-01), Java 21, and exactly three dependencies: `spring-boot-starter-webmvc`, `spring-boot-starter-actuator` and `spring-boot-starter-test` (test scope). There is no security starter, no Mockito, no AssertJ, no ArchUnit; the lab `Cli` uses JDK classes only (no Jackson, no Spring). No Maven wrapper is shipped (local Maven). `.gitignore` excludes `.run/`, `target/`, `.env`, `*.hprof`, `*.jfr`, `*.log`, so secrets, dumps and logs are not committed by accident. Not done: dependency and licence scanning, a lock or a BOM check, a software bill of materials, signed artefacts, a pinned JDK vendor. Production: all of those in CI, plus a patch policy for the framework and the embedded Tomcat.

## 8. Decisions with options (safest default first)

These are the open security decisions of the laboratory. Under the project rule for uncertain security choices, each lists the options, labels the safest default and records the trade-off; this documentation proceeds with the safest default and changes no code.

| ID | Decision | Options | Safest default (recommended) | Trade-off |
|---|---|---|---|---|
| D-01 | protect the lab POST endpoints against a web page | (A) keep flag plus loopback only (today); (B) require a token on every POST under `/lab/**` (read from a mode 600 file, sent through `curl -K -`); (C) validate the `Host` header and reject non-loopback names; (D) a separate management port | B, then C | A is the simplest and matches the scripts and scenarios; B changes the scripts, the scenarios and the 404 contract of lab mode and keeps the lab endpoints from being a free cross-site lever; C blocks DNS rebinding but not a cross-site POST to the real loopback address; D needs a second listener |
| D-02 | authentication of the merchant API | (A) none (today); (B) a per-start API key in a mode 600 file, compared in constant time, required on `/api/v1/payments/**`; (C) OAuth 2.0 client credentials or mTLS with per-merchant authorisation (the real answer) | C for a real gateway, B for the lab on a shared machine | B touches every script, scenario and test (they would read the key like the admin token) and still has no per-merchant identity; C needs infrastructure the lab does not have |
| D-03 | webhook replay and secret scope | (A) event id only, one shared secret (today); (B) a signed timestamp header with a tolerance window and a bounded, expiring event store; (C) one secret per provider with rotation (two secrets accepted during the switch) | B and C together | B changes the signed message format and the simulators; C changes the configuration shape; both are Week-12-style hardening, not pattern teaching |
| D-04 | secret visibility to the same OS user | (A) environment variable (today); (B) the JVM reads the secret from a mode 600 file at start and the environment is cleared; (C) a platform secret store | B for a lab on a shared machine, C for any real deployment | B removes the `ps eww` exposure (the file stays readable by the same user) and needs code and a changed start script; C needs infrastructure the lab does not have |
| D-05 | idempotency store growth | (A) unbounded until restart (today); (B) a TTL longer than any client retry horizon plus a size cap; (C) a durable store with a unique constraint and a TTL (what a real gateway does) | C for a real gateway, B for the lab | evicting a key early re-opens the duplicate-charge window for that request, so the TTL must exceed the longest retry horizon; B needs a clock-driven sweeper and tests with a controllable clock |
| D-06 | rate limiting and bulkheads | (A) none (today); (B) a per-provider permit pool and a breaker in the decorator chain (design in [11-PERFORMANCE.md](11-PERFORMANCE.md) section 8); (C) per-client token bucket in a filter | B, then C | B changes timing assertions and must answer NOT_PROCESSED when no permit is free, so failover stays safe; C needs a client identity (D-02) |

## 9. Control-to-item mapping (17 section 8 items 1 to 27)

| Item | Topic | Where covered here |
|---|---|---|
| 1 | in-memory state | 4.1, 4.2, 4.17, 4.20 |
| 2 | vendors are simulators: no vendor authentication, TLS or socket timeouts | 1, 2, 12 |
| 3 | one shared HMAC secret, no timestamp, unbounded event ids | 4.3, 4.4, 4.17, D-03 |
| 4 | reconciliation only on demand | 4.6, 12 |
| 5 | one currency, one capture, no 3-D Secure, no fraud checks | 4.18, 12 |
| 6 | legacy engine defective on purpose | 4.15 |
| 7 | idempotency registry without expiry or bound | 4.1, 4.17, D-05 |
| 8 | guard executor without a bulkhead | 4.17, D-06 |
| 9 | a refund that timed out at the vendor is invisible until retried | 4.18 |
| 10 | one shared admin token, no rotation, no rate limit | 4.6 |
| 11 | synchronous event bus | 4.17 |
| 12 | lab endpoints without a token, DNS rebinding, cross-site POST | 4.14, AC-16, D-01 |
| 13 | pattern density is for teaching | not a security matter |
| 14 | secrets visible through `ps eww` and `.run/` | 4.9, D-04 |
| 15 | container-level rejection bodies, extra codes `not_acceptable` and `request_error` | 4.10, 4.12 |
| 16 | `ledgerMismatches` can report a false mismatch for a degraded vendor | 4.6 |
| 17 | webhook decided between status read and resolve; `provider_closed` at shutdown | 4.19 |
| 18 | refund lock held across the provider call | 4.17 |
| 19 | lab reset not atomic against in-flight requests | 4.17 |
| 20 | refund error texts exist twice | not a security matter (both texts are fixed and contain no input) |
| 21 | `UpiNetAdapterContractTest` skips 2 inherited tests | 10 |
| 22 | `lib.sh need_cmd` exit code | not a security matter |
| 23 | legacy in-process UPI confirmations answered 404 | 4.15 |
| 24 | body shape checked before the Idempotency-Key | 4.10 (a request with two faults answers `invalid_request`; no information difference) |
| 25 | `ProviderFactory` executor leak on a failing constructor, metrics reset race, package cycle | 4.17 (resources) |
| 26 | Spring Boot 4.0.0 pin not verified | 7 |
| 27 | review fixes (duplicate `Content-Type` in S05-12 made the 415 case unreachable) | 4.10, 10 |

## 10. What the tests prove about security, and what they do not

Proved by tests (once run; all PREDICTED): one execution per idempotency key under a 32-thread claim race; key reuse refused; errors not stored; the order guard; no failover after UNKNOWN or a decline; reconciliation of the late and the never-recorded charge; the HMAC reference value, tamper and length handling and lower-case hex; webhook rejection, duplicate, provider mismatch and illegal-transition handling; the 19-of-80 state table; the admin token (401, 503, short token refused); the loopback refusal and the packaged defaults; the order of the 411, 413, 415 and 400 responses; strict JSON; the PAN-like instrument never echoed; the uniform error body without internals; request-id replacement; `no-store`; the lab surface being absent without the flag; the legacy engine refused without lab mode; refund caps under concurrency; the lab tool's loopback guard and secret-file handling.

Not proved by any test: timing equality of the comparisons (K-09); that the socket binds only to loopback (no connection test; `lsof`, section 11); behaviour under a slow-body client; header-size limits; `Host` header handling and cross-site requests (4.14); that the `toString` of the vendor request records masks the instrument (only `ProviderCharge` has a test); that the secrets appear in no log line of any run (scenario S05-12 greps one run's log); anything about Tomcat limits; the shell scripts' environment hygiene (static review only, checks C-09 to C-12); any scan result. The 2 skipped inherited UPI contract tests (17 section 8 item 21) are not security tests: `timeout` and `late` do not exist as UPI keywords.

## 11. Verification commands

```bash
# working directory: week-05. Nothing here prints a secret. Verify on the Mac (macOS curl, lsof, ps).
# 1. the listener is on loopback only (expect 127.0.0.1:20501)
lsof -nP -iTCP:20501 -sTCP:LISTEN
# 2. the lab surface is absent on a normal start (expect 404 for each, lab mode off)
bash scripts/stop.sh && bash scripts/start.sh
curl -s -o /dev/null -w '%{http_code}\n' "http://127.0.0.1:20501/lab/stats"
curl -s -o /dev/null -w '%{http_code}\n' -X POST "http://127.0.0.1:20501/lab/reset"
curl -s -o /dev/null -w '%{http_code}\n' "http://127.0.0.1:20501/actuator/env"
curl -s "http://127.0.0.1:20501/actuator/health"
# 3. admin endpoint without a token (expect 401; start.sh always configures one, so 503 is only reachable in the tests)
curl -s -w ' %{http_code}\n' -X POST "http://127.0.0.1:20501/api/v1/admin/reconcile" -H 'Content-Type: application/json' --data-raw ''
# 4. body limits: chunked (expect 411) and 5000 bytes (expect 413), then a wrong media type (expect 415)
curl -s -w ' %{http_code}\n' -X POST "http://127.0.0.1:20501/api/v1/payments" -H 'Content-Type: application/json' -H 'Transfer-Encoding: chunked' --data '{}'
printf '%5000s' x | curl -s -w ' %{http_code}\n' -X POST "http://127.0.0.1:20501/api/v1/payments" -H 'Content-Type: application/json' --data-binary @-
curl -s -w ' %{http_code}\n' -X POST "http://127.0.0.1:20501/api/v1/payments" -H 'Content-Type: text/plain' -H 'Idempotency-Key: probe-key-0001' --data 'x'
# 5. a card-number-like instrument (expect 400 invalid_instrument, and the digits must not appear in the answer)
curl -s -w ' %{http_code}\n' -X POST "http://127.0.0.1:20501/api/v1/payments" -H 'Content-Type: application/json' -H 'Idempotency-Key: probe-key-0002' \
  --data '{"orderId":"O1","amount":99900,"currency":"INR","method":"CARD","instrument":"1234567812345678"}'
# 6. forged and genuine callbacks (lab mode: the secret is read by the tool from the file, never typed)
bash scripts/stop.sh && bash scripts/start.sh --lab && bash scripts/seed.sh
curl -s -X POST "http://127.0.0.1:20501/api/v1/payments" -H 'Content-Type: application/json' -H 'Idempotency-Key: probe-key-0003' \
  --data '{"orderId":"O1","amount":99900,"currency":"INR","method":"UPI","instrument":"never001@payplay"}'      # PAY-000001 stays PENDING (no callback)
bash scripts/tool.sh webhook --base http://127.0.0.1:20501 --provider upinet --merchant-ref PAY-000001 --event payment.succeeded --event-id evt-probe-0001 --bad-signature   # expect http_status=401
bash scripts/tool.sh webhook --base http://127.0.0.1:20501 --provider upinet --merchant-ref PAY-000001 --event payment.succeeded --event-id evt-probe-0002 --secret-file .run/webhook-secret   # expect result=applied
bash scripts/tool.sh webhook --base http://127.0.0.1:20501 --provider upinet --merchant-ref PAY-000001 --event payment.succeeded --event-id evt-probe-0002 --secret-file .run/webhook-secret   # expect result=duplicate
bash scripts/tool.sh webhook --base http://127.0.0.1:20501 --provider upinet --merchant-ref PAY-000001 --event payment.failed --event-id evt-probe-0003 --secret-file .run/webhook-secret      # expect result=ignored reason=illegal_transition
# 7. file modes (expect -rw------- twice and drwx------ for .run) and environment NAMES only (values stripped by sed)
ls -l .run/webhook-secret .run/admin-token && ls -ld .run
ps eww -p "$(cat .run/app.pid)" | tr ' ' '\n' | grep -E '^PAYPLAY_' | sed 's/=.*//'
# 8. neither secret occurs in the application log (counts only; expect 0 and 0; patterns come from the files)
grep -c -F -f .run/webhook-secret .run/logs/app.log; grep -c -F -f .run/admin-token .run/logs/app.log
# 9. scenarios that assert security behaviour
bash scripts/run-scenario.sh S05-03
bash scripts/run-scenario.sh S05-09
bash scripts/run-scenario.sh S05-12
```

Notes: in step 6 the `webhook` command prints its own `result` BEFORE the final `result=done` line (the first `result=` line is the webhook's). The `ps eww` line shows that the environment of the JVM is readable by the same user (17 section 8 item 14); the `sed` removes the values so that nothing secret reaches your terminal history. Do not run `ps eww` without the filter and do not paste its output anywhere. Record results in the blank table below; an unexpected result is a finding to report, not a reason to relax a control.

| Check | Expected | Observed | Date | Notes |
|---|---|---|---|---|
| listener on 127.0.0.1 only | one LISTEN line with 127.0.0.1:20501 | | | |
| `/lab/stats` on a normal start | 404 | | | |
| `/actuator/env` | 404 | | | |
| admin reconcile without token | 401 | | | |
| chunked payment POST | 411 | | | |
| 5000-byte POST | 413 | | | |
| `text/plain` POST | 415 | | | |
| 16-digit instrument | 400 `invalid_instrument`, digits not echoed | | | |
| forged callback | `http_status=401` | | | |
| genuine callback, then the same event id | `applied`, then `duplicate` | | | |
| late `payment.failed` after success | `ignored`, `illegal_transition` | | | |
| `.run` file modes | `-rw-------`, `drwx------` | | | |
| `PAYPLAY_` names in the JVM environment | `PAYPLAY_WEBHOOK_SECRET`, `PAYPLAY_ADMIN_TOKEN` | | | |
| secret counts in `app.log` | 0 and 0 | | | |

## 12. What a real payment gateway needs beyond this laboratory

General knowledge as pointers, not legal or compliance advice and not checked against the current text of any standard (ASSUMPTION: confirm the current version of each standard for your case).

1. Card-data scope (PCI DSS). Decide first whether card numbers ever touch your systems. With hosted fields or a redirect to the provider the merchant's scope is small; the moment a PAN reaches your servers the cardholder-data environment, network segmentation, logging, scanning, penetration tests and key management requirements apply. Never store the security code; mask the PAN everywhere it is displayed; keep card data out of logs, error messages, analytics and support tools. PayPlay avoids the whole question by accepting tokens only (4.11); a real gateway must say who tokenises.
2. Tokenisation. A vault issues non-reversible tokens for stored instruments, only the vault can de-tokenise, and provider-specific or network tokens replace PANs for recurring payments; point-to-point encryption protects data from the device to the vault.
3. Key and secret management. Secrets in a secret manager or an HSM with workload identity, not environment dumps; per-provider webhook secrets; rotation with an overlap window in which two secrets are accepted; short-lived or per-operator admin credentials with a rotation policy and an audit of use; no secret in an image, a crash report or a heap dump.
4. Transport. TLS 1.2 or 1.3 everywhere with managed certificates and automatic renewal; mutual TLS between services and towards providers that support it; certificate pinning where a contract allows; HSTS wherever a browser is involved.
5. Webhooks. A signed timestamp and a tolerance window (for example a few minutes, ASSUMPTION), a bounded event-id store that expires after the window, a secret per provider, source IP allow-lists where the provider publishes them, constant-time comparison (done here), a fast 2xx path with asynchronous processing, and alerting on a rising rejection rate.
6. Authentication and authorisation. API keys stored hashed or OAuth 2.0 client credentials with scopes; every payment and refund belongs to a merchant and every read and write checks ownership; idempotency keys namespaced per merchant with a TTL longer than the longest client retry horizon; maker-checker or limits on refunds; non-guessable identifiers.
7. Durability and consistency. State in a database with unique constraints on the idempotency key and on the order guard, so many instances cannot both pass; encryption at rest; an outbox for events that must not be lost; a durable record of the intent BEFORE calling the provider so that a crash between "provider charged" and "state recorded" is recoverable; scheduled reconciliation against the provider's settlement files with alerting on mismatches and on the age of the oldest PENDING or UNKNOWN payment.
8. Payment-specific controls missing here (17 section 8 item 5): strong customer authentication and 3-D Secure, fraud scoring and velocity limits, chargebacks and disputes, authorisation then capture, multi-currency, refunds with provider fees, settlement and payout.
9. Abuse resistance. Rate limits and quotas per client, admission control, bulkheads and breakers per provider (see [11-PERFORMANCE.md](11-PERFORMANCE.md) section 8), request timeouts and header limits at the edge, a WAF for public endpoints, no lab or management endpoints on a public interface.
10. Audit, privacy and operations. An append-only audit log with actor, source, request id and retention; privacy rules for personal data (retention, deletion, access); log hygiene reviews; dependency and image scanning, signed artefacts, a software bill of materials and a patch policy; a threat model reviewed against the real deployment; a penetration test; an incident-response runbook (see [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md)); compliance reviews that the organisation requires.
