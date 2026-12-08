# ADR-015: Keep the coupled legacy engine as a lab-only, runnable baseline behind the same facade

## Status

- Decision status: ACCEPTED for Week 05.
- Evidence status: GENERATED / NOT EXECUTED. The tests and scenario S05-06 are PREDICTED to pass, not run; the `changecost` numbers are not claimed anywhere here (the tool prints them when it runs; check C-16). Limits: 17 section 8 items 6, 13 and 23 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-003](ADR-003-strategy-for-methods-routing-and-fees.md), [ADR-005](ADR-005-adapter-per-vendor-with-template-method.md), [ADR-007](ADR-007-state-pattern-for-payment-lifecycle.md), [ADR-010](ADR-010-dependency-inversion-ports-and-architecture-test.md), [ADR-011](ADR-011-idempotency-key-and-order-level-duplicate-guard.md), [ADR-012](ADR-012-unknown-state-and-reconciliation.md), [ADR-016](ADR-016-loopback-secrets-and-lab-endpoints.md).

## Context

### Business context

Every team that refactors a hurried first version meets the same question: how do we show, and keep showing, that the new design is better? Slides and adjectives ("cleaner", "more extensible") do not survive a sceptical reviewer. A running baseline does: the same HTTP requests, the same fake tokens, two engines, and a vendor ledger that counts the charges. The spec for Week 05 asks for exactly that comparison (spec 7A.C: conditional branching baseline versus Strategy, Factory and Adapter; duplicate payment and provider timeout; synchronous versus asynchronous confirmation).

The baseline is not a straw man built from nothing: it is the shape a first version takes. One class, one long `pay` method, a nested `if (method.equals("CARD")) ... else if ("UPI") ... else if ("WALLET")`, direct calls on three vendor clients, inline fee arithmetic (`amount * 200 / 10000`), inline status strings, inline regular expressions. It compiles and it passes the happy path, which is why such code survives review.

### Functional requirements

- `LegacyPaymentProcessor implements PaymentFacade`, so every controller, HTTP test and scenario drives either engine unchanged and receives the same JSON shapes (`payplay.engine=refactored` default, `legacy` optional).
- The defects are deliberate and each one is demonstrated by a test or a scenario: no idempotency (a fresh merchant reference `LEG-<n>` per request, so N identical requests charge N times); no order guard and no order amount check; a provider timeout is FAILED (and a customer retry charges again); no UNKNOWN state and an empty reconcile report; no state machine (the status is a `String` that is overwritten); refunds checked per call only (cumulative over-refund possible); UPI blocks the request thread polling the vendor every 50 ms for at most 2500 ms and stays PENDING forever after that; `webhook` answers 404 `not_found`; `events` is an empty list; `providers` is a fixed literal of three entries; validation regular expressions are duplicated inline instead of shared.
- It must never run by accident: the legacy engine requires `payplay.lab.enabled=true` (`StartupChecks` refuses to start otherwise; `start.sh --engine legacy` is refused without `--lab`).
- A comparison tool must make the coupling countable: the lab command `changecost` scans the source text of `core`, `legacy` and `provider` and prints files, lines, branch tokens, provider-name mentions and vendor imports per group.

### Non-functional requirements

- Isolation: nothing outside `legacy` may import it except the composition root (`ServiceBeans`); the web layer must not (rule 5 of ADR-010).
- No fixing: the class carries a Javadoc warning ("Do not copy this style. Do not fix it: its defects are the lesson") and the defect list is part of 17 section 8 (item 6).
- It must be safe to leave in the artefact: no secret, no network, same loopback binding.

### Constraints

- Single module (ADR-001): the baseline lives in the same jar; its exclusion from production is a configuration rule, not a build rule.
- The baseline uses the same in-process vendor simulators as the refactored engine (so the ledgers can be compared), reached through `VendorSimulators`, never through the ports (legacy knows the vendors; that is the lesson).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Keep the coupled engine in `src/main`, behind `PaymentFacade`, enabled only by `payplay.engine=legacy` together with lab mode (chosen) | Yes | A live, side-by-side comparison with the same requests and the same ledgers. Costs a defective class in the shipped jar and some maintenance. |
| B. Delete it after the refactoring; keep it only in git history | Yes | Cleanest artefact. The comparison becomes a claim ("version 1 had these problems") that nobody can run; reviewers have to believe the author. |
| C. Move it to `src/test` and drive it from unit tests only | Yes | Not shipped, so no risk of running it. No HTTP-level scenario, no side-by-side `changecost`, no engine switch to demonstrate. |
| D. Separate Maven module `legacy` excluded from the production assembly | Yes | The compiler and the assembly keep it out. Needs the multi-module build that this single-module project avoids (ADR-001); a candidate for a later week. |
| E. A characterisation (golden master) test suite only, no running baseline | Yes | The standard refactoring safety net: it records the old behaviour and proves the new one equals it where it should. It cannot show the old defects as running behaviour, and it would encode them as expected results. |
| F. Show the baseline as a code excerpt in the documents only | Yes | Zero runtime risk; no evidence, and the listing can drift from any real code. |
| G. A "strict" flag that disables individual defences of the refactored engine (idempotency off, timeout as failure) | Yes | One code base. The baseline would be the refactored engine with holes, not a coupled design, so the change-cost comparison would measure nothing. |

Selection criteria, in order: (1) the comparison is runnable by the same requests and the same tools, (2) the baseline cannot run by accident, (3) the dependency direction is protected by the architecture test, (4) the coupling can be counted, (5) the cost of keeping it is small and stated.

## Decision

Option A.

- Class: [LegacyPaymentProcessor](../../src/main/java/com/senior/payplay/legacy/LegacyPaymentProcessor.java) (`implements PaymentFacade`, constructor `(Clock, VendorSimulators, long timeoutMs)`), with a `close()` that stops its own unbounded cached thread pool of daemon threads named `legacy-vendor-call`. Payment ids are allocated only after validation (a rejected request does not burn a number); the `not_found` message equals the refactored engine's `"not found"`.
- Selection: [ServiceBeans](../../src/main/java/com/senior/payplay/config/ServiceBeans.java) `paymentFacade(...)` returns `new LegacyPaymentProcessor(clock, vendorSimulators.getObject(), props.provider().timeoutMs())` when `props.engine()` equals `"legacy"`, else a `PaymentService` (and wires the receipt lookup, which the legacy engine does not get: receipts are an observer feature of the refactored engine). `StartupChecks` refuses `payplay.engine=legacy` without `payplay.lab.enabled=true`, and refuses an unknown engine name. `scripts/start.sh` validates the same rule before building anything and `run-scenario.sh` restores the default `--lab` runtime after a scenario that restarted the application.
- Visibility: `GET /lab/config` shows `engine` (`legacy` or `refactored`); `/lab/stats` also carries `engine`; with lab mode off every `/lab/**` request answers 404.
- Comparison tool: [ChangeCostCommand](../../src/main/java/com/senior/payplay/lab/ChangeCostCommand.java) (`bash scripts/tool.sh changecost --root .`) reads every `.java` file under `core`, `legacy` and `provider` and prints `core_files`, `core_lines`, `core_branches`, `core_provider_mentions`, `core_vendor_imports`, the same for `legacy`, and `provider_files`, `provider_lines` (plus `provider_branches`, `provider_provider_mentions`, `provider_vendor_imports`). `branches` sums the tokens `if (`, `else if`, `switch (`, `case `, `?`; `provider_mentions` counts the words cardco, upinet, walletly and zenpay case-insensitively; `vendor_imports` counts lines starting with `import com.senior.payplay.provider.vendor`. It is a text scan: comments and string literals count; the numbers indicate coupling, they are not a quality metric. No value is predicted here beyond the two scenario assertions (`core_provider_mentions` 0, `legacy_provider_mentions` at least 1).
- What a change costs, read off the two classes (a qualitative comparison from the source, not a measurement):

| Change | Legacy engine (one class) | Refactored engine |
|---|---|---|
| Add a fourth provider (ZenPay) | A new `else if` branch in `pay`, another in `refund`, a new literal entry in `providers()`, new inline fee arithmetic, new inline instrument regex, new exception handling; every one of these edits is in code that moves money | `ZenPayBlueprint`, `ZenPayAdapter` and the vendor shapes are new files; `payplay.providers.enabled` lists `zenpay`; `PaymentService`: 0 lines (S05-01 asserts `core_provider_mentions` 0, `core_vendor_imports` 0) |
| Change the CardCo fee | Edit `amount * 200 / 10000` inside `pay` (and the literal text in `providers()`) | Change the argument of `new PercentFee(200)` in the blueprint; `FeePolicyTest` covers the arithmetic |
| Change the instrument grammar of wallets | Edit the inline regular expression in `pay` (the card and UPI expressions sit in the same method) | Edit one `RegexMethodHandler` subclass (`WalletHandler`) and `MethodHandlersTest` |
| Change the timeout policy | Three copies of the wait-and-translate logic (card, wallet, UPI polling) | One `TimeoutGuardProvider` decorator |
| Make a timeout "unknown" instead of "failed" | Add a status string, change three `catch` blocks, invent reconciliation | Already the behaviour (ADR-012) |
| Add a payment state | A new string value and a hunt for every comparison against strings | One state class and the transition table cells (`PaymentStateTableTest`) |

- Worked examples:
  1. Same traffic, two answers. Twenty concurrent requests with one key for O1: refactored, vendor `charges` 1 and `distinct_payment_ids` 1; legacy, the vendor charges once per request and the ids are distinct (S05-06 asserts at least 2; `twentyRequestsWithTheSameKeyChargeTwentyTimes`, `concurrentDuplicatesAreAllChargedAndGetDistinctIds`).
  2. The timeout. `tok_card_late_001` on the legacy engine: FAILED `provider_timeout`, although the vendor recorded the charge; a customer retry with a new key charges again, so the vendor shows two merchant references for one order (`timeoutIsFailedAndTheCustomersRetryChargesAgain`, S05-06). On the refactored engine the same token gives UNKNOWN, 409 for the retry, and reconciliation (ADR-012).
  3. The refund. Two full refunds of 99900 against one 99900 payment: the legacy per-call check accepts both and `refundedAmount` reaches 199800 (INR 1998 refunded for an INR 999 payment; `overRefundAcrossCallsIsPossible`); in the refactored engine the first full refund moves the payment to REFUNDED and the second is refused with 409 `invalid_refund_state` (a smaller second amount after a partial refund gives 422 `refund_exceeds_captured`, `Payment.addRefund`).
  4. Where the engines must agree. The nine happy-path cases (3 methods times ok, decline, invalid instrument) give identical status classes on both engines (`LegacyParityTest.legacyAndTheExpectationFakeAgreeOnAllNineHappyPathCases`, `LegacyEngineTest.theHappyPathTableGivesTheSameShapesAndStatusClasses`, S05-06).

## Rejected alternatives and reasons

- B: no runnable evidence.
- C and D: C removes the HTTP-level comparison and the engine switch; D is the better containment and is deferred to the week that introduces multi-module builds.
- E: valuable as a safety net while refactoring a real system; here the point is to show the defects, which a golden master would freeze as expectations.
- F, G: documentation without evidence, and a baseline that is not coupled.

## Consequences

### Positive

- The claim "the refactoring helps" becomes a set of numbers and ledgers produced by one script (`bash scripts/run-scenario.sh S05-06`), not an opinion.
- The same HTTP tests (`LegacyEngineTest`, the parity table) and the same lab tools drive both engines because both implement `PaymentFacade` (ADR-010).
- The defects are specific and findable (a list in the class Javadoc, a test per defect), which makes the class a teaching tool for code review.
- Containment is layered: engine switch in one bean method, start-up refusal without lab mode, script refusal, `/lab` hidden when lab mode is off, and the `api -> legacy` import ban in `ArchitectureRulesTest`.

### Negative

- Intentionally defective code ships in the same jar and can move (simulated) money wrongly if someone starts it with `--engine legacy --lab`. The refusal rules reduce the chance; they do not remove the class from the artefact (item 6).
- Maintenance: any change to `PaymentFacade`, `PayCommand` or the view records forces a matching change in the legacy class (the compiler enforces it). The class also repeats validation rules on purpose; changing a rule means changing two places, which is the lesson and the nuisance.
- In-process UPI confirmations still call `facade.webhook` under the legacy engine, which answers 404 and counts `webhooks.rejected` (item 23, cosmetic); the legacy UPI poll holds a request thread for up to 2500 ms.
- `changecost` counts text: a vendor name in a comment or a `?` in a Javadoc sentence is counted; the same tool applied to the same files gives the same numbers, so only the comparison carries meaning.
- The baseline shares the vendor simulators and the lab resets, so a stray legacy run changes the same ledgers that the refactored scenarios read; scenarios reset before they mutate state and restore the default runtime afterwards.
- The pattern density of the refactored side (many small types for a gateway that small) is itself a trade-off (item 13): a real team might stop at fewer abstractions.

## Risks and failure modes

- Someone copies the legacy style because it "works": the Javadoc warning and this ADR exist for that; a code review rule should refuse new code that names a vendor outside `provider` and `provider.vendor`.
- Someone "fixes" the legacy engine: the tests (`LegacyPaymentProcessorTest`, 24 tests) assert the defective behaviour, so a fix fails them by design; those tests document the defects and must be changed together with the claims in S05-06.
- An accidental production start with `--engine legacy`: needs both the flag and `--lab`; lab mode also opens `/lab/**` without a token (ADR-016), which is a second reason not to do it.
- A false sense of fairness: the refactored engine has features the baseline lacks, and the comparison counts lines, which favours the smaller baseline. The scenario compares behaviour first (charges, statuses), and reports line counts only as information.

## Operational burden

Low when unused: nothing starts, nothing is scheduled. When used: restart with different flags (`run-scenario.sh` does it and restores the default).

## Reversibility

HIGH. Deleting the `legacy` package, its two tests, its scenario steps and the engine branch in `ServiceBeans` removes it; nothing else depends on it (the architecture test already forbids it).

## Evidence and verification

- Tests (PREDICTED to pass, not run): `LegacyPaymentProcessorTest` (24, among them `twentyRequestsWithTheSameKeyChargeTwentyTimes`, `timeoutIsFailedAndTheCustomersRetryChargesAgain`, `noOrderGuardTwoPaymentsForTheSameOrderBothSucceed`, `noOrderAmountCheckAnyAmountInRangeIsCharged`, `overRefundAcrossCallsIsPossible`, `upiBlockingPollSucceedsWithinItsBoundForAFastConfirmation`, `webhookIsNotSupportedAndAnswersNotFound`, `reconcileEventsAndProvidersAreStubs`), `LegacyParityTest` (2: the nine-case table against a hand-written expectation fake, and `theEnginesMustDifferOnIdempotencyAndLegacyShowsIt`), `LegacyEngineTest` (4: `theLabReportsTheLegacyEngine`, `theHappyPathTableGivesTheSameShapesAndStatusClasses`, `theBaselineHasNoIdempotencyAndTreatsATimeoutAsAFailure`, `whatTheBaselineLacksIsAnsweredInTheSameShapes`), `ChangeCostCommandTest` (3: exact counts on a temporary tree, missing directories, the counting helpers), `StartupChecksTest.theLegacyEngineNeedsLabModeAndUnknownEnginesAreRefused`, `ArchitectureRulesTest.theWebLayerDoesNotReachIntoVendorsOrLegacy`.
- Scenarios: S05-06 (self-restarting: default engine, then `--engine legacy --lab`; the nine-case table equal on both engines; refactored same-key burst charges once, legacy charges at least twice; legacy timeout FAILED and a retry charges again, vendor `uniqueMerchantRefs` 2; `changecost` with `core_provider_mentions` 0 and `legacy_provider_mentions` at least 1; line counts are REPORT ONLY; PREDICTED), S05-01 (the refactored change cost of a new provider), S05-03 (the refactored duplicate protection).
- Checks: C-16 (`changecost` source scan paths and token counting), C-17 (`@ConditionalOnProperty`-style engine switching and no bean cycle), C-08 (the concurrent legacy test).

## Migration trigger

Reconsider if: a reviewer or a student needs the baseline less (delete it, Option B, and keep the numbers in the documents); the artefact is ever deployed beyond a laptop (move the baseline to a separate module or to `src/test`, Option C or D); the refactored engine changes shape so much that the parity table stops being meaningful (retire the baseline with a note in this ADR); a later week needs a second baseline (generalise the facade seam and the `changecost` groups).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (principles and design patterns), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-24 migration style: big-bang, strangler or expand-contract)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md), [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md)
- Known limitations: [17 section 8 item 6](../17-VERIFICATION.md), [item 13](../17-VERIFICATION.md), [item 23](../17-VERIFICATION.md)
