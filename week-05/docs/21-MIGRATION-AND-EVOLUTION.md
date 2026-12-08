# 21 - Migration and evolution (Week 05, PayPlay)

Status: GENERATED / NOT EXECUTED. This document is a plan, not a record. Nothing described here was built, run, deployed or measured, except the single executable drill of section 12, which uses only existing scripts and has not been run either. Every schema, query and sequence below is ILLUSTRATIVE and UNVERIFIED (database syntax in particular). Numbers are ILLUSTRATIVE or PREDICTED. The shop, providers and orders are fictional. Known defects are cited as "17 section 8 item N".

Related: [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [15-LEADERSHIP.md](15-LEADERSHIP.md), [17-VERIFICATION.md](17-VERIFICATION.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [adr/README.md](adr/README.md), [adr/ADR-001-java-21-boot-4-mvc-single-module-in-memory.md](adr/ADR-001-java-21-boot-4-mvc-single-module-in-memory.md), [adr/ADR-011-idempotency-key-and-order-level-duplicate-guard.md](adr/ADR-011-idempotency-key-and-order-level-duplicate-guard.md), [adr/ADR-012-unknown-state-and-reconciliation.md](adr/ADR-012-unknown-state-and-reconciliation.md), [adr/ADR-015-coupled-legacy-baseline-kept-lab-only.md](adr/ADR-015-coupled-legacy-baseline-kept-lab-only.md), [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-24 migration style: big-bang, strangler or expand-contract; D-04 protecting an invariant; D-16 distributed workflow), [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md).

## 1. Triggers: when to change the architecture

A change is justified by an observed or predicted measurement that crosses a stated line, never by taste. PREDICTED lines below come from the arithmetic of [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) and the incident write-ups of [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md).

| Trigger | Line (ILLUSTRATIVE) | Change it justifies | Why |
|---|---|---|---|
| Any real money or a real provider | the first one | durable store with constraints, merchant references that never repeat | in-memory state forgets keys and restarts payment ids at 1 (INC-07, 17 section 8 items 1 and 7) |
| A second gateway instance | the first | shared idempotency claim and order guard in the store | the JVM monitor and the in-memory registry protect nothing across instances |
| Payments UNKNOWN or PENDING older than the service level | more than 0 for 15 minutes (ILLUSTRATIVE) | scheduled reconciliation with backoff and alert | manual reconciliation does not scale (INC-04, item 4) |
| Heap retained by payment state | above 50 percent of the heap | retention rules, bounded audit trail, durable store | the time-to-fill table under "Memory budget" in [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) |
| Webhook rejection or duplicate ratio above a baseline | alert fires | per-provider secrets, rotation window, replay window, bounded event ids | INC-02, INC-06, item 3 |
| A listener that is remote or slow | any | broker plus outbox for that reaction | INC-05, item 11 |
| A provider that saturates the shared pool | one slow provider affects others | bulkhead and breaker per provider | item 8 |
| A new provider or method | each | follow sections 3 and 4 | the design's reason to exist |
| Legacy engine still reachable from a shared environment | any | remove it from the deployable (section 2) | defects on purpose (item 6) |
| Several payments per order become legitimate (split tender) | the product decision | the invariant changes from "one live payment" to "sum of live payments at most the total" | CMP-08 in [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) |
| Chargebacks, authorisation then capture, multi-currency, fraud checks, 3-D Secure | any | a larger domain redesign: new states, new events | out of the lab's scope (item 5) |

## 2. Strangler migration from the legacy engine to the refactored engine behind `PaymentFacade`

Decision style: strangler fig (D-24 in [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md)): a legacy module must be replaced with continuous service and can be isolated behind a facade. Both engines already implement `PaymentFacade`; the web layer, the tests and the scenarios talk only to that interface, which is the seam a strangler needs. A big-bang cutover is rejected because rollback after money has moved is difficult (a payment created by one engine cannot be handled by the other, see below). An expand-contract is the right style for the later data model changes, not for the engine swap.

### 2.1 The current state (what exists)

| Fact | Where |
|---|---|
| One interface, two implementations selected at start by `payplay.engine` (`refactored` default, `legacy` only with `payplay.lab.enabled=true`; startup refuses `legacy` without lab mode) | `ServiceBeans.paymentFacade`, `StartupChecks` |
| The same JSON shapes from both engines, so one HTTP test suite drives both | `LegacyEngineTest`, `LegacyParityTest`, S05-06 nine-case parity table |
| The switch is a restart-time property, not a runtime routing decision | `ServiceBeans` |
| The legacy engine has no idempotency, no order guard, no UNKNOWN, no events, no webhooks | `LegacyPaymentProcessor` |

### 2.2 The migration, step by step

```mermaid
flowchart LR
  A["Step 0: facade seam exists (both engines)"] --> B["Step 1: characterise the legacy behaviour with tests"]
  B --> C["Step 2: a routing facade chooses an engine per request (NOT BUILT)"]
  C --> D["Step 3: canary by cohort, 1 percent to 100 percent"]
  D --> E["Step 4: new payments only on the refactored engine; legacy finishes its open payments"]
  E --> F["Step 5: remove the legacy engine and the routing facade"]
```

| Step | Action | Evidence required to proceed | Rollback |
|---|---|---|---|
| 0 | Keep both engines behind `PaymentFacade`; keep the nine-case parity table (3 methods times ok, decline, invalid instrument) green on both | S05-06 PREDICTED parity of status classes; `LegacyParityTest` | none needed |
| 1 | Characterise: write tests for every behaviour the shops rely on in the legacy engine, including the ones that are defects (they may be depended upon: a shop might rely on 201 with FAILED for a timeout) | the characterisation list is reviewed with the shop teams; each defect gets a decision: keep, change with notice, or remove | none |
| 2 | Build `RoutingFacade implements PaymentFacade` that holds both engines and delegates by a rule (shop id, percentage of orders, order id hash). NOT BUILT. Pay and refund of a payment must always go to the engine that created it: keep the engine name in the payment id (a prefix) or in a lookup table | unit tests that a payment created by engine A is never refunded through engine B | switch the rule to 100 percent legacy by configuration (a runtime switch, not a restart) |
| 3 | Canary: route 1 percent of orders by hash to the refactored engine; compare outcome classes, UNKNOWN share, latency, refunds, ledger mismatches against the provider settlement; increase in steps with a fixed observation window | the comparison dashboard shows no regression in decline rate and no ledger mismatch attributable to the new path | set the rule back to 0 percent; payments already on the refactored engine finish there |
| 4 | New payments only on the refactored engine; the legacy engine only serves reads, refunds and webhook-less UPI polling for payments that it already holds, until they are final or reconciled | zero open payments in the legacy engine for a full settlement cycle | route new payments back (only if a severe fault is found) |
| 5 | Remove the legacy engine, its tests that exist only to document defects, the routing facade and `payplay.engine` | a release with the removal passes the full test suite and the scenarios; ADR-015 is updated to "superseded" | revert the commit; legacy payments no longer exist by then |

### 2.3 Why there is no shadow mode for charges

A shadow comparison (send each request to both engines, compare, answer from the old one) is the usual strangler technique for reads. For a charge it is forbidden: running the refactored engine in shadow against a real provider would charge twice. Options that are safe: (a) shadow only the validation and routing decisions (the pure part of `PaymentService.validate`) without any provider call, comparing error codes and chosen provider; (b) point the shadow engine at provider simulators or a sandbox; (c) canary by cohort with the real engine and compare outcomes. The lab's equivalent of (a) is the S05-06 parity table, which compares both engines on the same inputs against the same simulators.

### 2.4 What does not carry over between engines

| Item | Legacy | Refactored | Migration decision |
|---|---|---|---|
| Payment ids | `PAY-` plus six digits, restart after reset | the same format, from a different sequence | prefix or lookup so ids never collide and the owner engine is known |
| Merchant references | `LEG-<n>` | the payment id | a provider that deduplicates by reference must never see the same value from two engines: use disjoint reference spaces |
| Idempotency keys | ignored | claimed per scope and key | keys sent to the legacy engine before the cutover are not known to the new one; a retry of such a request after the cutover is a new purchase; the order guard is the only protection, so keep the cutover window short and retries to the same engine |
| Statuses | strings that are overwritten, no UNKNOWN | eight states with a table | map legacy FAILED with `provider_timeout` to a reconciliation candidate: after the cutover, reconcile them against the provider, because they may have been charged (INC-01) |
| Events | none | state history and audit trail | legacy payments have an empty history |
| Refund state | cumulative over-refund possible | cumulative limit | audit legacy refunds before cutover |

### 2.5 Validation

Before each canary step: the full test suite, S05-06, S05-03 on the refactored side, a ledger comparison of the legacy period (all legacy FAILED `provider_timeout` payments checked against the provider), and a review of the characterisation list. During: counters of UNKNOWN share, declined share, latency, reconciliation results, ledger mismatches per cohort. After: a settlement cycle with zero mismatches.

### 2.6 Risks of the strangler

| Risk | Mitigation |
|---|---|
| A payment created by one engine is refunded through the other | owner engine recorded with the payment; tested |
| Two engines share a merchant reference space | disjoint reference prefixes |
| A shop depends on a legacy quirk (for example 201 FAILED for a timeout) | characterisation tests and announced changes |
| The routing facade becomes permanent | a removal date in the plan and an ADR status |
| Metrics differ between engines | compare outcome classes, not internal counters (the legacy engine has no `bus.*` counters and no events) |

## 3. Adding a provider (the worked example is ZenPay)

ZenPay is the "new provider" of scenario S05-01: it is always discovered by component scan and built only when listed in `payplay.providers.enabled`. The work for a real provider follows the same shape.

| Step | File or setting | Content | Must not change |
|---|---|---|---|
| 1 | `provider/<Name>Adapter.java` | `extends AbstractProviderAdapter<Q, R>`; constructor passes the provider name and `new ProviderCapabilities(Set.of(methods), asynchronous, feePolicy)`; implements `toVendorRequest`, `callVendor`, `translate`, `executeRefund`, `executeQuery`, `isConnectionFailure` | the `final` `charge`, `refund`, `queryStatus` skeleton |
| 2 | `provider/<Name>Blueprint.java` | a `@Component` implementing `ProviderBlueprint` with `name()` and `create(Clock)` | `ProviderFactory`, `ServiceBeans` |
| 3 | the vendor client | for a real provider: a thin HTTP client in a new package with its own request and response types (the vendor's shapes never leave the adapter); the lab uses a simulator in `provider.vendor` | `core`, `api`, `port` |
| 4 | `payplay.providers.enabled` | add the name; `StartupChecks` refuse an unknown name | `PaymentService`, routing classes |
| 5 | tests | a subclass of `ProviderContractTest` (the 14 inherited tests) for the new adapter, plus translation tests specific to its vocabulary | the existing contract tests |
| 6 | classification | write down for each vendor failure whether it is NOT_PROCESSED (certainly nothing happened) or UNKNOWN (may have happened) | |
| 7 | fee policy | reuse `FlatFee` or `PercentFee` or add one `FeePolicy` implementation; integer arithmetic, rounded down, `Locale.ROOT` for text | |
| 8 | documentation | a line in the provider table, the onboarding checklist of [15-LEADERSHIP.md](15-LEADERSHIP.md) filled in | |

What S05-01 proves (PREDICTED): with the default configuration the provider list has three names and a payment with `provider":"zenpay"` is 400 `unsupported_provider`; after a restart with `--providers cardco,upinet,walletly,zenpay` there are four names, a payment with that hint is SUCCEEDED on zenpay and the vendor ledger shows one charge; `changecost` reports `core_provider_mentions` 0 and `core_vendor_imports` 0, which is the quantitative claim of the Open/Closed design. `ExtensibilityTest` proves the same with a test-only blueprint and the unchanged factory.

Rollout of a new provider in production: enable it for a test merchant first (routing by hint), then for a percentage of traffic through a routing rule, with the provider's own sandbox contract tests as a gate. Rollback is removing the name from the enabled list (a restart in the lab; a configuration change in a real deployment). A provider that fails the classification step must not be enabled in FAILOVER routing.

## 4. Adding a payment method

A fictional method NETBANK (instrument grammar `^nb_(ok|decline|error)_[0-9]{3}$`) shows the footprint.

| Step | File | Content |
|---|---|---|
| 1 | `domain/PaymentMethod.java` | one enum constant; `parse` accepts the exact upper-case name |
| 2 | `core/method/NetBankHandler.java` | `extends RegexMethodHandler` with `super(PaymentMethod.NETBANK, GRAMMAR)` and a `mask` that never echoes the instrument |
| 3 | `core/method/MethodHandlers.java` | one `register(new NetBankHandler())` line |
| 4 | at least one provider | its `ProviderCapabilities` must list `NETBANK`; a vendor client that knows the grammar |
| 5 | tests | `MethodHandlersTest` additions (valid, invalid, mask), a happy path, a decline and an invalid-instrument case in the API tests |
| 6 | documentation | the contract: allowed instruments, mask rule, error code `invalid_instrument` |

What does not change: `PaymentService` (it never switches on the method), the state machine (8 states, 10 triggers, 19 accepted cells of 80), `IdempotencyRegistry`, the order guard, `WebhookProcessor`, the architecture rules. What must be reviewed: the instrument grammar for anything that looks like real personal data (the lab rejects a 16-digit PAN-like value and never echoes it: S05-12), the log and trace configuration (an instrument must never reach a log), and the routing: `ByMethodRouting` picks the first capable provider ascending by name, so a new method with two capable providers needs an explicit routing decision. The legacy engine is not updated (it would need a new branch in `pay`, which is the cost the refactor removed).

## 5. A durable store and an outbox

Goal: the invariants that live in Java monitors and maps move into a transactional store; events move into an outbox written in the same transaction as the state change. ILLUSTRATIVE and UNVERIFIED schema (PostgreSQL style):

```sql
CREATE TABLE payment (
  payment_id       text PRIMARY KEY,
  order_id         text   NOT NULL,
  amount           bigint NOT NULL CHECK (amount BETWEEN 1 AND 10000000),
  currency         text   NOT NULL CHECK (currency = 'INR'),
  method           text   NOT NULL,
  instrument_mask  text   NOT NULL,
  provider         text,
  fee              bigint NOT NULL,
  status           text   NOT NULL,
  failure_code     text,
  refunded_amount  bigint NOT NULL DEFAULT 0 CHECK (refunded_amount >= 0 AND refunded_amount <= amount),
  version          bigint NOT NULL DEFAULT 0,
  created_at       timestamptz NOT NULL,
  updated_at       timestamptz NOT NULL
);
CREATE UNIQUE INDEX one_live_payment_per_order ON payment (order_id) WHERE status NOT IN ('DECLINED', 'FAILED');

CREATE TABLE payment_event (
  payment_id  text   NOT NULL REFERENCES payment,
  seq         int    NOT NULL,
  from_status text   NOT NULL,
  to_status   text   NOT NULL,
  trigger     text   NOT NULL,
  detail      text   NOT NULL,
  at          timestamptz NOT NULL,
  PRIMARY KEY (payment_id, seq)
);

CREATE TABLE idempotency_key (
  scope        text NOT NULL,
  key          text NOT NULL,
  fingerprint  text NOT NULL,
  resource_id  text,
  created_at   timestamptz NOT NULL,
  PRIMARY KEY (scope, key)
);

CREATE TABLE refund (
  refund_id    text PRIMARY KEY,
  payment_id   text   NOT NULL REFERENCES payment,
  amount       bigint NOT NULL CHECK (amount >= 1),
  reason       text   NOT NULL,
  state        text   NOT NULL,
  created_at   timestamptz NOT NULL
);

CREATE TABLE webhook_event (
  provider   text NOT NULL,
  event_id   text NOT NULL,
  seen_at    timestamptz NOT NULL,
  PRIMARY KEY (provider, event_id)
);

CREATE TABLE outbox (
  outbox_id     bigserial PRIMARY KEY,
  event_type    text  NOT NULL,
  payload       jsonb NOT NULL,
  created_at    timestamptz NOT NULL,
  published_at  timestamptz
);
```

Mapping from the code to the store:

| In memory today | Becomes | Note |
|---|---|---|
| `PaymentStore.byId`, `byOrder` | `payment` rows | `PAY-` ids from a persistent sequence or a UUID, never reused |
| `PaymentStore.orderLocks` plus `PaymentService.guardOrder` | the partial unique index `one_live_payment_per_order` | the blocking set (everything except DECLINED and FAILED) is the same as the guard's; a violation is translated to 409 `order_already_paid` or `payment_in_progress` by reading the blocking payment's status |
| `Payment.apply` (monitor plus state table) | `UPDATE payment SET status = :to, version = version + 1 WHERE payment_id = :id AND status = :from`, with the table still checked in Java first | zero rows updated means another actor decided first: re-read, then treat as the current `tryApply` does |
| `Payment.events` | `payment_event` rows | `seq` assigned in the same transaction |
| `IdempotencyRegistry` | `idempotency_key` | section 6 |
| `WebhookProcessor.seenEventIds` | `webhook_event` | insert only after the signature and shape are verified, as today |
| `PaymentStore.refundRefs` | `refund` rows | the refund id for a key plus fingerprint must be stable across a retry |
| `PaymentEventBus.publish` plus listeners | `outbox` insert in the transaction, a relay, idempotent consumers | the audit trail becomes `payment_event` plus consumer-side stores |
| `AuditTrailListener`, `ReceiptListener` | consumers of outbox events | one receipt per payment by a unique key on the payment id |

Fingerprint caution: the fingerprint is the SHA-256 of `orderId|amount|currency|method|instrument|providerHint`. With the lab's fake tokens that is harmless. With a real instrument, a plain hash of a low-entropy value can be reversed by brute force; use a keyed hash (HMAC with a secret from the secret store) and never store the instrument (UNVERIFIED compliance question: take advice).

### 5.1 Transaction boundaries (the part that must be right)

The provider call stays outside every transaction (the same rule as today: the charge path holds no lock across a provider call). The write-ahead of intent is the key idea: commit "I am about to send" before sending, so that a crash leaves a payment that reconciliation knows how to resolve.

```mermaid
sequenceDiagram
  participant C as "Client"
  participant S as "Payment service instance"
  participant D as "Store (SIMULATED here, not built)"
  participant P as "Provider"
  C->>S: "POST /api/v1/payments (Idempotency-Key)"
  S->>S: "validate without side effects"
  S->>D: "TX1: insert idempotency_key, insert payment CREATED, insert event, insert outbox (payment.created)"
  D-->>S: "commit, or unique violation: rollback, answer replay or 409"
  S->>D: "TX2: CREATED to PENDING (SENT), provider assigned, event, outbox"
  S->>P: "charge with merchantRef = payment id (outside any transaction)"
  P-->>S: "APPROVED, DECLINED, ACCEPTED_PENDING, NOT_PROCESSED, UNKNOWN"
  S->>D: "TX3: compare-and-set status, event, outbox"
  S-->>C: "201 final or 202 non-final"
```

Crash windows (what a restart finds and who resolves it):

| Crash point | State in the store | Resolution |
|---|---|---|
| after TX1, before TX2 | CREATED, no provider | certainly nothing was sent: a janitor marks it FAILED (a trigger the table already accepts from CREATED) after the minimum age |
| after TX2, before or during the provider call | PENDING | may have been sent: reconciliation asks the provider (`queryStatus`): APPROVED, DECLINED or no record (NOT_PROCESSED, resolved to FAILED `not_found_at_provider`) |
| after the provider answered, before TX3 | PENDING | the same: the provider's ledger knows |
| after TX3 | final | nothing to do |
| outbox written, relay crashed | events unpublished | the relay resumes; consumers deduplicate by event id |

This is why the explicit UNKNOWN and PENDING states and the status port exist: the in-memory design already separates "certainly not sent" (CREATED) from "may have been sent" (PENDING) and "no answer" (UNKNOWN). The durable design makes that separation survive a crash. Testing it needs fault injection between the three transactions, which no lab artefact offers today.

## 6. Multi-instance idempotency

With two or more instances the claim must be a database operation. Protocol (ILLUSTRATIVE):

1. Fresh claim: `INSERT INTO idempotency_key (scope, key, fingerprint, resource_id, created_at) VALUES (...)` inside TX1 together with the payment row. Success means this request owns the key.
2. Duplicate: the insert violates the primary key. Read the row. A different fingerprint answers 422 `idempotency_key_reused`. The same fingerprint answers as a replay: poll the payment until its status leaves CREATED (backoff from 25 ms up to 200 ms, bounded by `payplay.idempotency.wait-ms`, 3000 ms by default), then answer 200 with `Idempotent-Replay: true`; on timeout answer 503 `request_in_progress`. The in-memory implementation waits on a `CompletableFuture`; a database cannot, so the wait becomes polling (or a notification channel).
3. Errors are not stored: a guard failure rolls TX1 back, which removes the key row, so the same key may be retried (the behaviour of `abandon` today).
4. Retention: delete rows older than a retention window (ASSUMPTION: 24 hours to a few days, chosen with the merchants; a retry after the window is a new purchase, so the window must exceed any client retry horizon) with a batched job (this resolves 17 section 8 item 7).
5. Per-order guard: the partial unique index; two instances that both pass validation cannot both insert a live payment for O1.
6. Refunds: replace the per-payment lock held across the provider call (17 section 8 item 18) by write-ahead of intent: insert a refund row in state REQUESTED inside a transaction that also checks `refunded_amount` plus the sum of REQUESTED refunds against the amount, commit, call the provider with the stable refund id, then finalise the row and the payment's refunded amount in a second transaction. A timeout leaves REQUESTED, which a refund reconciler resolves like a payment.
7. Webhooks: insert into `webhook_event` after verification; a unique violation answers `duplicate`; apply with the compare-and-set update; any instance may receive any callback.
8. Reconciliation: exactly one runner at a time (a database advisory lock or a lease row), so two schedulers never query the same payment at once.
9. Clock: use database time for `created_at` and minimum-age comparisons, not the instance clock.

What the tests must prove (the in-memory tests are the specification): the 32-thread same-key test and the 20 different-key test of `IdempotencyTest` and `OrderGuardTest`, run against two service instances sharing one store; the "errors are not stored" test; the replay-shows-current-state test.

## 7. Scheduled reconciliation

Today `POST /api/v1/admin/reconcile` is a manual endpoint behind one shared token (17 section 8 items 4 and 10). A scheduled worker replaces the human:

| Element | Design (ILLUSTRATIVE) |
|---|---|
| Selection | payments PENDING or UNKNOWN older than a minimum age (`payplay.reconcile.min-age-ms`, today 0; production ASSUMPTION a few seconds so that callbacks get the first chance), oldest first, in batches |
| Per payment | `queryStatus(paymentId)`: APPROVED to `RECONCILED_SUCCESS`, DECLINED to `RECONCILED_DECLINE`, no record to `RECONCILED_FAILURE` with `not_found_at_provider`, ACCEPTED_PENDING or UNKNOWN: keep and reschedule (as `Reconciler.resolve` does today) |
| Backoff | a next-attempt time per payment: for example 1 minute, 2, 5, 15, then every 15 minutes with jitter (ASSUMPTION), so a provider outage does not cause a thundering herd when it recovers |
| Rate budget | a per-provider ceiling of status queries per second, below the provider's limit |
| Single runner | one active worker (lease) so that two schedulers never act on the same payment |
| Alert | any payment UNKNOWN or PENDING longer than the service level (ILLUSTRATIVE 15 minutes) pages a person; a run that resolves nothing while a provider is DOWN is expected and must not alert on its own |
| Separation | the ledger comparison (`ledgerMismatches`) leaves the frequent loop: it runs periodically against the provider's settlement report in batches, because today it makes one provider call for every settled payment ([19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) section "Reconciliation cost") and reports false mismatches when a vendor is degraded (17 section 8 item 16) |
| Audit | every resolution publishes `reconcile.resolved` through the outbox |
| Admin endpoint | kept for operators, protected by identity and an audit log, rate limited; the shared token goes away |

Validation: S05-05 behaviour (late card: UNKNOWN then SUCCEEDED, `ledgerMismatches` empty; timeout card: UNKNOWN then FAILED `not_found_at_provider`) must be reproduced by the worker with no call to the endpoint; a drill kills the provider's status endpoint and checks that backoff and the alert behave.

## 8. What changes first (the order, and why)

| Order | Change | Why first | Risk if skipped | Effort (ILLUSTRATIVE person-days) |
|---|---|---|---|---|
| 1 | Durable store with the idempotency key, the order constraint, compare-and-set status, unique merchant references (sections 5 and 6) | every other change depends on state surviving a restart and being shared; it removes INC-07 and enables a second instance | duplicate or crossed charges after any restart | 8 to 12 |
| 2 | Write-ahead of intent (PENDING committed before the provider call) and the janitor for CREATED | makes crashes resolvable | payments lost between transactions | included in 1 |
| 3 | Scheduled reconciliation with backoff and alert (section 7) | UNKNOWN is only safe if it is resolved | INC-04 repeated | 4 to 6 |
| 4 | Webhook hardening: per-provider secrets, a rotation window, a timestamp and replay window, a bounded and expiring event-id store, a cap on audit events per duplicate | INC-02 and INC-06 | storms and rotation outages | 4 to 6 |
| 5 | Outbox and broker for receipts, notifications, ledger export; listener contract | INC-05; decoupled speed | slow consumers slow payments | 8 to 10 |
| 6 | Per-provider breaker and bulkhead; retry only for `queryStatus` and refunds that carry a stable refund id | item 8, INC-03 | one provider exhausts the pool | 5 to 8 |
| 7 | Refund write-ahead and refund reconciliation | INC-08, item 18 | double refunds, refund lock held across a provider call | 4 to 6 |
| 8 | Remove the lab endpoints and the legacy engine from the deployable; real observability | ADR-015, ADR-016, items 6 and 12 | a defective engine or an unauthenticated lab reachable in a shared environment | 3 to 5 |
| 9 | Domain growth: authorisation and capture, chargebacks, multi-currency, fraud checks, 3-D Secure | product needs (item 5) | none until the business needs it | large, out of scope |

Cheap improvements that need no new infrastructure and could be made in the lab code first (reported, not applied here): cap the number of `webhook.duplicate` audit events per payment; expire `seenEventIds`; add a per-listener duration counter; stop `ledgerMismatches` from querying settled payments on every run.

## 9. Compatibility rules during evolution

| Surface | Rule |
|---|---|
| REST shapes and error codes | additive only; a removed code or a changed status is breaking; the strict request reader rejects unknown properties, so a new optional request property needs server-first rollout |
| State machine | a new state or trigger changes the 8 by 10 table: update `PaymentStateTableTest`, `settled()` and `terminal()`; clients with exhaustive status switches need notice |
| Payment id format `PAY-` plus six digits | six digits allow 999,999 payments per sequence; a change of format is breaking for clients that validate it (the API answers 400 `invalid_payment_id` otherwise); plan the format before volume requires it |
| Merchant reference | never reuse; never change the meaning of the value sent to a provider that deduplicates by it |
| Webhook contract | providers must keep sending the three properties; a new event kind needs a trigger mapping and an announcement |
| Events (`payment.created`, `payment.state_changed`, ...) | once consumers exist outside the process they are an API: version the payload, keep old fields |
| Database | expand-contract: add columns and tables first, write both, migrate, then drop (D-24, expand-contract row) |

## 10. Validation and phased rollout

| Phase | What is built | Gate | Rollback |
|---|---|---|---|
| P0 | the lab as it is | all tests PREDICTED to pass; scenarios S05-01 to S05-12; none executed yet | n/a |
| P1 | durable store behind the same interfaces, one instance | the in-memory test suite re-run against the store; S05-03 and S05-05 reproduced; crash-injection tests between the three transactions | route back to the in-memory build only for a lab (no real money before P1 passes) |
| P2 | two instances | the concurrency tests run against two instances sharing the store; no duplicate charge in a day of synthetic traffic | scale back to one instance |
| P3 | scheduled reconciliation and alerts | drill: provider status endpoint down, then up; the alert fires and clears | disable the schedule, keep the endpoint |
| P4 | webhook hardening | rotation drill; replay and storm tests | accept the old secret again during the window |
| P5 | outbox and broker | kill between commit and publish loses no event; consumers idempotent | switch the relay off; events accumulate in the outbox |
| P6 | breaker and bulkhead | fault injection per provider | disable the decorator by configuration |
| P7 | real providers | sandbox contract tests; a canary merchant; settlement comparison | disable the provider by configuration |
| P8 | remove the legacy engine (section 2) | a full settlement cycle with no legacy payments | revert the removal commit |

Each gate is a PREDICTED requirement, not a result.

## 11. Risks of the evolution

| Risk | Mitigation |
|---|---|
| The durable store introduces new failure windows (commit versus provider call) | write-ahead of intent, UNKNOWN and reconciliation (section 5.1); crash-injection tests |
| Unique-index design rejects a legitimate retry because a payment's status change and the slot release are not in one transaction | one transaction for the status change; a test for DECLINED then new attempt |
| Polling for duplicates raises database load | bounded wait, backoff, an index on the key |
| The outbox grows when the relay is down | alert on the oldest unpublished row; relay is idempotent and resumable |
| A new provider's failure classification is wrong | onboarding checklist, contract tests, FAILOVER disabled until reviewed |
| Teams copy the pattern density into services that do not need it | [15-LEADERSHIP.md](15-LEADERSHIP.md) section "Pattern governance" and 17 section 8 item 13 |
| Estimates are optimistic | the estimates are ILLUSTRATIVE; replace them with measurements and team history |

## 12. One executable drill built only from existing scripts: the engine canary and rollback

Purpose: rehearse the decision loop of a migration step (switch, observe, decide, roll back) with the two engines that exist. This is NOT a production migration and nothing in it was run. Working directory `week-05`; verify on the Mac; needs the build artefacts (`bash scripts/build.sh` builds them).

```bash
# working directory: week-05
B=http://127.0.0.1:20501
vendors() { curl -sS "$B/lab/vendors"; }

# 1. baseline on the default (refactored) engine
bash scripts/stop.sh
bash scripts/start.sh --lab
bash scripts/seed.sh
bash scripts/tool.sh duplicates --base "$B" --order O1 --count 20 --mode same-key
vendors | head -c 700          # PREDICTED: cardco charges 1, uniqueMerchantRefs 1 (one payment, nineteen replays)

# 2. "canary": switch to the legacy engine (lab only) and run the same check
bash scripts/stop.sh
bash scripts/start.sh --engine legacy --lab
bash scripts/seed.sh
bash scripts/tool.sh duplicates --base "$B" --order O1 --count 20 --mode same-key
vendors | head -c 700          # PREDICTED: cardco charges 20 (one per request), uniqueMerchantRefs 20: the canary check FAILS

# 3. decision: charges greater than the number of purchases means roll back
bash scripts/stop.sh
bash scripts/start.sh --lab    # rollback to the default engine
bash scripts/seed.sh
bash scripts/tool.sh duplicates --base "$B" --order O1 --count 20 --mode same-key
vendors | head -c 700          # PREDICTED: charges 1 again
bash scripts/tool.sh changecost --root .   # REPORT ONLY: core versus legacy size and coupling
```

Reading the result: the canary check is "vendor charges must equal the number of distinct purchases"; the drill deliberately uses the defective engine as the "bad release" so that the check, the decision and the rollback are practised with real commands. In a real strangler the same check runs on the canary cohort against the provider's settlement, and the rollback is a routing rule, not a restart. Cleanup: `bash scripts/stop.sh` (idempotent); `bash scripts/reset.sh --yes` deletes `.run/` if you want a fully clean folder.

## 13. Reversal conditions and what is not claimed

- Do not start the durable-store work if the product stays a teaching lab; the in-memory design is correct for its purpose (ADR-001).
- Do not build a routing facade if the legacy engine never carried real traffic: remove it instead.
- Do not add a broker for one fast local listener.
- Nothing here asserts that a migration step is safe: each gate is a PREDICTED requirement that a person must check against a running system, and every database detail is UNVERIFIED until tried.
