# Week 05 PayPlay: Testing

Status: **GENERATED / NOT EXECUTED.** No test in this document has been compiled or run. Every count below was RECOUNTED by reading the test sources (`@Test` methods per class). Every number that describes an execution (tests run, skipped, durations) is PREDICTED. Everything that depends on macOS, the JDK, Maven or Spring Boot 4 is marked "verify on the Mac". The result tables are BLANK on purpose; they are filled only from a real run (see [17-VERIFICATION.md](17-VERIFICATION.md)).

Related documents: [03-ARCHITECTURE.md](03-ARCHITECTURE.md) (what is being tested), [09-SCENARIOS.md](09-SCENARIOS.md) (the 12 end-to-end scenarios; they test the running process, this document tests the code), [08-RUNBOOK.md](08-RUNBOOK.md), [12-SECURITY.md](12-SECURITY.md), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md).

## 1. Test strategy

PayPlay is a simulated payment gateway whose point is the structure: Strategy, Factory, Adapter, Template Method, Decorator, Observer, Builder and State, with dependencies pointing inward. The tests are therefore organised in layers that mirror the packages, and each layer proves one kind of claim.

| Layer | Packages tested | Kind of test | What it proves | Spring context |
|---|---|---|---|---|
| Domain | `domain`, `domain/state`, `idempotency`, `observer` | plain JUnit 5, hand-built objects | the value types, the 80-cell state table (19 accepted), refund arithmetic, the idempotency claim, the bus and its failure isolation | none |
| Ports and providers | `port`, `provider`, `provider/vendor`, `provider/decorator`, `provider/fee`, `provider/routing` | plain JUnit 5; one abstract contract run through four adapters | the provider contract (the same 14 behaviours for every adapter), the vendor simulators, the guard, metrics, fees, routing | none |
| Core | `core`, `core/method`, `core/view` | plain JUnit 5 around a real `PaymentService`, real bus, real listeners and real registry, with hand-written fake providers | orchestration rules: validation order, idempotency, order guard, failover only on NOT_PROCESSED, reconciliation, async confirmation, webhooks, refunds | none |
| Legacy and lab | `legacy`, `lab` | plain JUnit 5; the lab `Cli` against a stub HTTP server | the coupled baseline's defects, and the lab tools' argument rules and loopback guard | none |
| API and configuration | `api`, `config` | `@SpringBootTest` on a random port, plus extra contexts started by `StandaloneApp` | the HTTP contract (status, code, headers), input hardening, startup refusals, lab endpoints, statistics | shared (one cached context), plus a few own contexts |
| Architecture | whole `src/main/java` | plain JUnit 5, a text scan | the dependency rules (see section 9) | none |

Design choices that apply to every layer:

1. **No mocking library.** Fakes are hand written (`FakeProvider`, `FakeRouting`, `CapturingEmitter`, `StubGateway`, `MutableClock`), so a test reads as the scenario it proves and does not depend on a mock framework's behaviour. `pom.xml` declares only `spring-boot-starter-webmvc`, `spring-boot-starter-actuator` and `spring-boot-starter-test`.
2. **Real objects where the rule lives.** The core tests use the real service, bus, listeners and registry; only the vendor edge is faked. A rule that lives in the orchestration is then tested at the place it lives.
3. **Deterministic waits instead of sleeps.** Asynchronous effects are awaited with bounded polling (`Waits.until`) and a `MutableClock` moves reconciliation ages (no sleeping). The few fixed delays are the thing under test (a vendor that is slow on purpose) and are listed in section 8.
4. **One state per test.** Every Spring test calls `LabResetService.resetAll()` and `ServiceStats.reset()` before it runs (after waiting, bounded, for the previous request to leave the stats filter). Every core test class builds its own fixture (`PayFixture`), so tests share no state.
5. **No literal secret.** The webhook secret and the admin token used by the tests are random per JVM (`"ws-" + UUID + UUID`, `"at-" + UUID + UUID`), generated in a static initializer and published through `@DynamicPropertySource`. No test contains a secret, a password or a real card number; instruments are fictional tokens such as `tok_card_ok_001`.
6. **Failure paths are first-class.** Every contract has tests for the rejection, the timeout, the duplicate, the illegal transition and the unknown outcome, because a payment system is defined by what it does when something goes wrong.
7. **Tests prove only what they assert.** A green run proves the assertions, not the absence of defects. The known defects are listed in [17-VERIFICATION.md](17-VERIFICATION.md) (heading "8. Known defects").

## 2. Numbers: declared, recounted, predicted

**Recount method.** Every `*Test.java` under `src/test/java` was read and its `@Test` methods counted. The sum is **437 declared test methods in 62 test classes** (one of which, `ProviderContractTest`, is abstract). In addition there are 1 abstract Spring base class (`AbstractPayPlayTest`) and 16 helper classes: 79 Java files in `src/test/java`, 10001 lines (read by listing the files, not by running anything).

| Group | Classes | Declared `@Test` methods |
|---|---|---|
| Domain (domain, domain/state, idempotency, observer) | 9 | 85 |
| Core | 14 | 99 |
| Ports and providers (port, provider, decorator, fee, routing, vendor) | 20 | 115 |
| Legacy and lab | 7 | 54 |
| API, configuration, architecture | 12 | 84 |
| **Total** | **62** | **437** |

Group check: 85 + 99 + 115 + 54 + 84 = 437. The brief's figure for the whole project is 437; the recount agrees.

**Why the surefire total will not be 437 (PREDICTED).** `ProviderContractTest` is abstract and declares 14 tests; it is not executed on its own. Four concrete subclasses run those 14 tests each, and each subclass may add its own:

| Subclass | Inherited and executed | Own tests | Executions |
|---|---|---|---|
| `CardCoAdapterContractTest` | 14 | 1 | 15 |
| `UpiNetAdapterContractTest` | 14 (2 of them skipped) | 2 | 16 |
| `WalletlyAdapterContractTest` | 14 | 1 | 15 |
| `ZenPayAdapterContractTest` | 14 | 1 | 15 |
| total | 56 | 5 | 61 |

Arithmetic: 437 declared, minus the 14 abstract declarations that never run alone, plus 4 x 14 = 56 inherited executions: 437 - 14 + 56 = **479 executions (PREDICTED)**. Of these, **2 are skipped (PREDICTED)**, so a clean run reports `tests_run=479 failures=0 errors=0 skipped=2` (verify on the Mac). This is the author's own derivation; the number that counts is the one `bash scripts/test.sh` prints. Inside the provider group the declared 115 therefore execute as 115 - 14 + 56 = 157 (PREDICTED).

A note on how surefire counts skipped tests: a test that fails an `assumeTrue` is reported as skipped. It is not a pass and not a failure. See section 6.

| Quantity | Declared (recounted) | PREDICTED at run time | Measured |
|---|---|---|---|
| test classes (concrete) | 61 | 61 | ______ |
| `@Test` methods declared | 437 | n/a | n/a |
| test executions (`tests_run`) | n/a | 479 | ______ |
| failures | n/a | 0 | ______ |
| errors | n/a | 0 | ______ |
| skipped | n/a | 2 | ______ |

(61 concrete classes: 62 minus the abstract `ProviderContractTest`.)

## 3. How to run

All commands run from the `week-05` folder. They need a JDK 21 and Maven on the Mac (verify on the Mac; nothing here was run). The first run needs internet access so that Maven can download the pinned dependencies; there is no offline mode in this repository.

| Purpose | Command | Notes |
|---|---|---|
| everything | `bash scripts/test.sh` | runs `mvn -q test`, prints the summary line and `maven_exit_status` |
| one class | `bash scripts/test.sh --class ArchitectureRulesTest` | a surefire `-Dtest` pattern; a comma list and `Class#method` are accepted |
| one method | `bash scripts/test.sh --class 'PaymentTest#illegalTransitionThrowsAndLeavesStatusAndHistoryUnchanged'` | quote the `#` |
| the dependency rules only | `bash scripts/test.sh --class ArchitectureRulesTest` | needs the working directory `week-05` (the scan path is relative) |
| the provider contract only | `bash scripts/test.sh --class '*AdapterContractTest'` | 61 executions (PREDICTED) |
| without the script | `mvn -q test` | prints only failures in quiet mode; read `target/surefire-reports/*.txt` |

What `test.sh` does before it starts Maven:

1. It requires Java 21 (`require_java21`) and the `mvn` command, and refuses an unknown option or a `--class` value that contains anything but letters, digits, `_`, `.`, `*`, `#` and `,`.
2. It removes every ambient variable whose name starts with `PAYPLAY_`, `SPRING_`, `SERVER_` or `MANAGEMENT_`, because Spring would read them and silently change what the tests expect. The tests need neither the admin token nor the webhook secret from `.run/`.
3. It creates the folder `.run/results/` (mode 700) and a marker file `.run/results/.test-marker`, then waits one second so that every report written by this run is newer than the marker, even on a file system with a coarse time stamp.
4. It runs Maven inside `week-05`, copies the output to `.run/results/` (the output contains no secret) and records Maven's exit status.

The Spring tests start their own server on a random port (`RANDOM_PORT`) bound to 127.0.0.1, with random secrets, so no application has to be running, port 20501 is not used, and a running application is not touched.

Surefire is configured in `pom.xml` with `forkCount` 1 and `reuseForks` true: all test classes run one after another in ONE forked JVM, which is what lets them share one in-memory gateway, one cached Spring context and the per-JVM random secrets (check C-18, verify on the Mac). The discovery count and the `local.server.port` lookup that every Spring test relies on are check C-14.

## 4. How `test.sh` reads the surefire reports

After Maven ends (whatever its status), `scripts/test.sh` prints a heading and one summary line.

1. It looks for `target/surefire-reports/*.txt` files **newer than the marker**. A report left by an earlier run is older than the marker and is never counted, so a failed compilation cannot be mistaken for the old green result. If no file qualifies it prints `no surefire report files from this run were found (compilation error, or no test matched)`.
2. From each report it keeps the line that starts with `Tests run:` (surefire writes one such line per class: `Tests run: N, Failures: N, Errors: N, Skipped: N, ...`).
3. An `awk` program walks the words of each line and adds up the numbers that follow `run:`, `Failures:`, `Errors:` and `Skipped:`.
4. It prints `tests_run=N failures=N errors=N skipped=N`, deletes the marker, prints `maven_exit_status=N` and exits with Maven's status.

Consequences to keep in mind (all UNVERIFIED until run on the Mac):

- The totals are sums over classes, so an abstract class never appears (its subclasses do), which is why the PREDICTED `tests_run` is 479 and not 437.
- Quiet mode (`-q`) prints only failures; a green run prints almost nothing above the summary line. The authoritative record is the summary line plus the reports.
- `--class` runs only the matching classes, and the summary then counts only those reports (they are the only ones newer than the marker).
- A non-zero `maven_exit_status` with `failures=0 errors=0` means a build problem (compilation, dependency resolution, a refused startup check outside a test), not a test failure. Read the saved output under `.run/results/`.
- The script does not delete old reports; it only ignores them.

## 5. Every test class and what it proves

Counts are the recounted `@Test` methods of each class. "Spring" means the class extends `AbstractPayPlayTest` (a real server on a random port) unless stated otherwise. Method names are quoted where they carry the claim; the full lists are in the generated listing `06b-SOURCE-LISTING-TEST.md` (written by the generator tool in the same folder).

### 5.1 Domain group: 85 tests in 9 classes

| Class | Tests | What it proves |
|---|---|---|
| `domain/state/PaymentStateTableTest` | 9 | all 80 cells (8 states x 10 triggers) match the contract table; exactly 19 are accepted; DECLINED, FAILED and REFUNDED accept nothing; an illegal move is HTTP 409 with a stable code; states are singletons; `UNKNOWN` is not settled and a second timeout is rejected |
| `domain/DomainBasicsTest` | 10 | terminal statuses are exactly DECLINED, FAILED, REFUNDED; settled is everything except CREATED, PENDING, UNKNOWN; enum sizes; `PaymentMethod.parse` accepts only the exact upper-case name; `PayPlayException` carries status and code; the order catalogue holds exactly O1, O2, O3, ascending, all INR, unknown or wrong-case ids refused, list unmodifiable |
| `domain/PaymentRequestTest` | 8 | the Builder yields an immutable value; the provider hint is optional; missing fields, an amount below 1 or above 10 000 000 are rejected and the boundaries accepted; the error message names the field but never the instrument |
| `domain/PaymentTest` | 12 | a new payment starts CREATED with no history; the success path appends events numbered from 1; the timeout path passes UNKNOWN and is resolved; an illegal transition throws and leaves status and history unchanged; events and refunds are unmodifiable snapshots; `awaitSettled` returns at once when settled, times out while PENDING or UNKNOWN, is woken by another thread, propagates interruption; 16 racing conflicting triggers let exactly one win |
| `domain/PaymentRefundTest` | 11 | refundable equals the amount while SUCCEEDED; partial then remainder ends REFUNDED with refundable 0; over-refund (also cumulative) is 422 and changes nothing; an amount below 1 is 400; a refund in any status except SUCCEEDED or PARTIALLY_REFUNDED is 409; 20 concurrent refunds of 10 000 against 99 900 never exceed the captured amount |
| `idempotency/IdempotencyRegistryTest` | 13 | the first claim is fresh and the second a duplicate; a different fingerprint is flagged; the same key in another scope is independent; `awaitResourceId` returns at once, completes from another thread, or times out with 503 `request_in_progress`; `abandon` releases waiters with 409 and frees the key; a second `complete` does not overwrite; `clear` releases waiters; a 32-thread race gives exactly one fresh claim; the claim future is completed even when the creator fails in a `finally` |
| `observer/PaymentEventBusTest` | 8 | delivery to every listener in subscription order; a failing listener is counted and never stops the others or the publisher; counts per type are sorted and include events a listener failed on; the returned map is a copy; `reset` clears counters but keeps subscriptions; null arguments refused; concurrent publishers lose no count |
| `observer/PaymentDomainEventTest` | 3 | the detail builder produces the exact `key=value` format, parses back to the same values, and malformed or foreign details give empty |
| `observer/ListenersTest` | 11 | the receipt is issued on the first transition to SUCCEEDED only, repeated events keep the first receipt; provider success and reconciled success both count; one receipt per payment even when another listener fails; the audit trail keeps events per payment in arrival order and returns a copy; the counter listener counts per type; the faulty listener is off by default, throws only while enabled, and never breaks the bus |

### 5.2 Core group: 99 tests in 14 classes

| Class | Tests | What it proves |
|---|---|---|
| `core/PaymentHappyPathTest` | 7 | card succeeds with fee, mask and timestamps; UPI stays PENDING (asynchronous provider); wallet uses its provider and fee; a decline is a resource with a failure code; the read side lists payments and events in order and rejects bad or unknown ids; the providers view is ascending |
| `core/PaymentValidationTest` | 7 | the key and `waitMs` are checked first; each validation code is raised with its status; missing fields are `invalid_request`; when several things are wrong the documented order decides the code; a PAN-like instrument is rejected and never echoed; no routing candidate is unprocessable; a validation failure has no side effect (no payment, no key, no event) |
| `core/RequestValidationTest` | 3 | the idempotency key and id formats are exact; limits of `waitMs`, amount and reason; the request fingerprint is a deterministic SHA-256 hex of the parts |
| `core/IdempotencyTest` | 8 | a sequential replay returns the same payment and charges once; 32 concurrent requests with one key charge once; reusing a key with another request is 422 and charges nothing more; errors are not stored, so the key can be retried; an internal provider error fails the payment, answers 500 and frees the key; a duplicate waits for the original and answers as a replay; a duplicate gives up with 503 when the original takes too long; a replay shows the current state |
| `core/OrderGuardTest` | 6 | SUCCEEDED, PARTIALLY_REFUNDED and REFUNDED block the order (409); PENDING, UNKNOWN, CREATED block with `payment_in_progress`; DECLINED and FAILED do not block a new attempt; orders are independent; concurrent requests with different keys let exactly one payment proceed; the order lock is not held while the provider is called |
| `core/FailoverTest` | 7 | NOT_PROCESSED fails over to the next candidate; an attempt that was sent is applied once even after a failover; NOT_PROCESSED on the last candidate fails the payment with that code; UNKNOWN never fails over; a decline never fails over; without FAILOVER routing only the first provider is tried; a provider hint routes to that provider alone even if it is down |
| `core/ReconciliationTest` | 11 | a timeout leaves UNKNOWN with no failure code; reconciliation resolves to success when the vendor charged, to failure when the vendor has no record, to decline when the vendor declined; an ambiguous vendor answer leaves the payment unchanged and counts it still unknown; a lost callback is resolved; only payments old enough are examined (a `MutableClock` moves 999 ms, then 1 ms across the boundary); settled payments are not examined; the ledger mismatch list reports both disagreement directions and is empty when ledgers agree |
| `core/AsyncConfirmationTest` | 6 | an ACCEPTED_PENDING payment is decided by the webhook; `waitMs` turns the asynchronous confirmation into a settled answer, also for a decline arriving in time; `waitMs` gives up and returns PENDING when nothing arrives; `waitMs` is ignored for a synchronous provider; a replay does not wait again |
| `core/WebhookSignerTest` | 6 | the signature matches a reference HMAC-SHA256 and is lower-case hex; a tampered body or signature is rejected; signatures of other lengths are handled without throwing; the contract is lower-case hex only; different secrets sign differently and a blank secret is refused |
| `core/WebhookTest` | 12 | a bad or missing signature is rejected and changes nothing; an unknown provider is 404 before any signature check; a duplicate event id is answered, not applied twice; event ids are remembered per provider; another provider's callback is ignored (`provider_mismatch`); a second confirmation is ignored; a late failure for a SUCCEEDED payment is ignored as an illegal transition; decline and failure events set status and failure code; malformed bodies are `invalid_webhook`; an unknown payment is 404 and its event id is not remembered; a webhook after reconciliation is ignored; concurrent deliveries of one event apply exactly once |
| `core/RefundTest` | 12 | partial then remainder ends REFUNDED and further refunds are rejected; a full refund in one step; refunding more than captured is rejected without calling the provider; only SUCCEEDED or PARTIALLY_REFUNDED payments can be refunded; input validation order; a replay refunds once; reusing a refund key for another request is 422; a provider decline is 422, records nothing and frees the key; an unavailable provider is 502, abandons the claim and the retry reuses the refund reference; refunds of one payment are serialized so the total never exceeds the capture; a refund publishes the state change and the completion event |
| `core/ObserverAndResetTest` | 5 | a card payment publishes created and two state changes in order; exactly one receipt even with duplicate and repeated confirmations; webhook events are counted by kind; a failing listener never breaks the payment while the others still observe; reset forgets payments, event ids, sequences, refund numbers and idempotency keys |
| `core/MethodHandlersTest` | 6 | the card grammar accepts the six keywords with three digits; the wallet grammar the five keywords; the UPI grammar the four keywords with the handle; masks keep only the last three characters; masking an invalid instrument is refused instead of leaking it; each method's handler does not accept the others' instruments |
| `core/StrictJsonTest` | 3 | parses a flat object of strings (whitespace and escapes); rejects everything that is not exactly that shape; rejects null and invalid UTF-8 |

### 5.3 Ports and providers group: 115 declared tests in 20 classes

| Class | Tests | What it proves |
|---|---|---|
| `port/ProviderChargeTest` | 4 | the Builder builds a valid charge; every missing field and a non-positive amount are rejected; `toString` never shows the instrument |
| `port/ProviderResultTest` | 3 | factories set outcome and fields; null strings become empty; the outcome is required |
| `provider/ProviderContractTest` (abstract) | 14 | the contract every adapter must satisfy: capabilities; an approved charge ends APPROVED (or ACCEPTED_PENDING) and APPROVED after confirmation; a decline moves no money; a DOWN vendor is NOT_PROCESSED because nothing happened, and cannot answer a status query (UNKNOWN, not no-record); a vendor slower than the guard is UNKNOWN within the bound and records nothing; the timeout keyword is UNKNOWN and records nothing; the late keyword is UNKNOWN but the vendor holds the charge; a status query answers from the vendor ledger; a charged reference can be refunded; a refund is idempotent by refund reference; a refund of an unknown reference is declined `UNKNOWN_CHARGE`; the same merchant reference charged twice follows the vendor's idempotency; a method the adapter does not serve is NOT_PROCESSED. Not run alone: executed by the four subclasses below |
| `provider/CardCoAdapterContractTest` | 1 (+14 inherited) | the decline code is the vendor's reason and the fee is 2 percent |
| `provider/UpiNetAdapterContractTest` | 2 (+14 inherited, 2 skipped) | the confirmation reaches the emitter after the charge was accepted; a lost callback leaves the charge PENDING while the vendor ledger holds the money |
| `provider/WalletlyAdapterContractTest` | 1 (+14 inherited) | the decline code is the vendor reason `insufficient_balance` and the fee is 1 percent |
| `provider/ZenPayAdapterContractTest` | 1 (+14 inherited) | the fee is a flat 1000 minor units whatever the amount |
| `provider/ProviderFactoryTest` | 10 | only the enabled providers are built, ascending by name; every blueprint is listed ascending; an unknown name fails and the message names the available ones; a name listed twice is built once; every built provider is metered and guarded by the configured timeout; duplicate blueprint names, and a blueprint whose provider has another name, are rejected; after `close` a call is NOT_PROCESSED because the guard executor is gone; a timeout below 1 ms is rejected |
| `provider/ProviderRegistryTest` | 5 | `all` is ascending whatever the input order; `find` answers by exact name or empty; `supporting` lists the capable providers ascending; duplicate names are rejected; the lists are unmodifiable |
| `provider/ExtensibilityTest` | 2 | a test-only blueprint is discovered and built by the unchanged factory; a payment is routed through the switchable routing to the new provider without changing the core (Open/Closed proven in code) |
| `provider/decorator/TimeoutGuardProviderTest` | 7 | a fast call passes through unchanged and name and capabilities are delegated; a hanging charge becomes UNKNOWN `PROVIDER_TIMEOUT` near the bound; the timeout interrupts the vendor thread; refund and status query are guarded too; a bug in the delegate is rethrown, not turned into a result; a closed executor gives NOT_PROCESSED; a caller's interrupt is restored and answers UNKNOWN `INTERRUPTED` |
| `provider/decorator/MeteredProviderTest` | 4 | every call and its outcome are counted; result and name are delegated unchanged; an exception is counted as UNKNOWN and rethrown; every provider has its own counters |
| `provider/decorator/ProviderMetricsTest` | 5 | the snapshot has all nine counters in the documented order and providers ascending; an unknown operation counts only the call and its outcome; `reset` clears every counter; concurrent records are all counted; a reader never sees more calls than outcomes |
| `provider/fee/FeePolicyTest` | 6 | 2 percent of O1 is 1998; 1 percent of O1 is 999; percent fees round down; a flat fee ignores the amount; invalid parameters are rejected; descriptions are readable |
| `provider/routing/RoutingStrategiesTest` | 14 | BY_METHOD picks the first capable provider by name even when another is cheaper and routes every method to its provider; FAILOVER lists every capable provider ascending; LOWEST_FEE picks zenpay for O1 when it is enabled, stays with cardco when it is not, depends on the amount, and breaks ties by name; a hint wins in every mode and is alone; an unknown hint and a method nobody serves give no candidates; the switchable routing starts in its initial mode, switches at runtime, rejects null; the mode parses exact upper-case names only; switching while routing never yields a mixed or failing answer |
| `provider/vendor/CardCoClientTest` | 9 | OK approves and records the charge; a decline answers 51 (insufficient funds) and charges nothing; ERROR throws before recording; the same reference is deduplicated; TIMEOUT sleeps, records nothing and aborts on interrupt; LATE records before sleeping so a later query finds it; SLOW approves after about 300 ms; refund is idempotent by refund id and unknown charges are declined; a malformed token is refused as invalid card and not recorded |
| `provider/vendor/UpiNetGatewayTest` | 10 | collect answers accepted and the status is PENDING until confirmation; OK is recorded then emitted on the daemon scheduler thread; FAIL confirms declined and charges nothing; SLOW confirms after about 1.5 s; NEVER records the success but never emits the callback; a duplicate collect is accepted without a second confirmation or charge; reversal is idempotent by refund reference; `reset` cancels confirmations scheduled before it; a malformed address is rejected and nothing is scheduled; event ids count up per vendor in confirmation order |
| `provider/vendor/WalletlyApiTest` | 6 | OK debits and a low balance is refused; ERROR throws before recording; Walletly is NOT idempotent, so a call twice charges twice; TIMEOUT records nothing; LATE records the debit before sleeping; refund is idempotent by refund reference |
| `provider/vendor/ZenPayClientTest` | 5 | OK is paid and a decline is rejected; ERROR throws before recording; the same order number is deduplicated; TIMEOUT records nothing and LATE records first; refund is idempotent by refund number |
| `provider/vendor/VendorSimulatorsTest` | 6 | snapshots are ascending by vendor name and start idle; DOWN makes every vendor throw its own exception type; SLOW delays every call by the configured time; an unknown vendor or a negative delay is rejected; `resetAll` clears ledgers and modes; `close` stops the scheduler and is idempotent |

Provider group check: 4 + 3 + 14 + 1 + 2 + 1 + 1 + 10 + 5 + 2 + 7 + 4 + 5 + 6 + 14 + 9 + 10 + 6 + 5 + 6 = 115 (20 classes in the table, including the abstract `ProviderContractTest`).

### 5.4 Legacy and lab group: 54 tests in 7 classes

| Class | Tests | What it proves |
|---|---|---|
| `legacy/LegacyPaymentProcessorTest` | 24 | the coupled baseline behaves like the original on the happy paths (card, wallet, blocking UPI poll within its bound), and its **defects are asserted as the lesson**: no failover on an outage; 20 requests with one key charge 20 times (concurrent duplicates all charged with distinct ids); a timeout is FAILED and the customer's retry charges again; no order guard, so two payments for one order both succeed; no order amount check; over-refund across calls is possible; partial refunds accumulate with overwritten status strings; refund validation is per call only; refunding a DECLINED payment is stopped only by the vendor; webhooks, reconciliation and events are stubs; ids restart after reset; lookups validate ids; the constructor rejects a non-positive timeout |
| `legacy/LegacyParityTest` | 2 | the legacy engine and an independent expectation fake agree on all nine happy-path cases; the engines must differ on idempotency and the legacy one shows it |
| `lab/ArgsTest` | 5 | defaults apply when absent; values and flags are parsed; out-of-range, non-numeric and misshapen values are usage errors; an unknown option is a usage error and does not echo the value; a missing value and duplicate options are usage errors |
| `lab/ChangeCostCommandTest` | 3 | the `changecost` command counts files, lines, branches, mentions and vendor imports exactly; missing package folders count as zero and a missing source root is a usage error; the counting helpers follow the documented rules |
| `lab/CliDispatchTest` | 6 | no arguments or an unknown command is a usage error with usage on stderr; `help` prints the four commands and returns 0; out-of-range and missing options exit with 2; a non-loopback base is refused by every network command; loopback parsing accepts only the two hosts and rejects tricks |
| `lab/CliGatewayTest` | 11 | `duplicates` classifies same-key and different-key bursts and counts distinct ids only from 2xx; classifies every specified status; against a closed port exits 3 with clean stdout; `timeline` polls until final, stops at once on UNKNOWN or an error status, gives up at the timeout while PENDING; `webhook` signs with the first line of the secret file, can send a different well-formed bad signature, treats usage errors as exit 2 without echoing the secret, and refuses a non-loopback host before any socket is opened |
| `lab/JsonTest` | 3 | reads only top-level properties; decodes escapes and never mistakes a string value for a key; `quote` escapes quotes, backslashes and control characters |

### 5.5 API, configuration and architecture group: 84 tests in 12 classes

| Class | Tests | What it proves |
|---|---|---|
| `ArchitectureRulesTest` | 7 | the dependency rules (section 9) |
| `api/PaymentApiTest` (Spring) | 14 | the contract over HTTP: card 201 with shape and headers; a decline is still 201 with the outcome in the status; UPI is 202 then confirmed by the asynchronous webhook; UPI with `waitMs` answers 201 when the confirmation arrives in time; wallet; same key and body is a replay with one charge; same key with another body is 422 and a second payment of a paid order is 409; a provider timeout is the explicit UNKNOWN state; invalid payments get the contract codes; a provider hint routes to that provider; read endpoints list payments and events in order and reject bad ids and unknown resources; `providers` lists only the enabled ones ascending; an unknown path or wrong method uses the contract error body |
| `api/RefundApiTest` (Spring) | 5 | partial then full refund ends REFUNDED and a replay charges nothing twice; invalid amounts and bodies are rejected; unknown or bad payments and wrong states are rejected; the same refund key with another amount is 422; a vendor outage is 502 and the same key may be retried |
| `api/WebhookApiTest` (Spring) | 8 | a signed success is applied and a repeated event id is a duplicate; a late contradicting event is ignored and the status stays; another provider's webhook is ignored as `provider_mismatch`; a missing or wrong signature is 401 and changes nothing; an unknown provider is 404 and an invalid body 400; a signed event for an unknown payment is 404; the media type must be JSON; the lab statistics count the webhook outcomes |
| `api/AdminApiTest` (Spring) | 6 | a missing or wrong token is 401; an empty queue gives an empty report with the contract shape; a lost callback and a provider timeout are resolved by reconciliation and the ledgers agree; a timeout without a vendor charge is resolved as failed; the body is ignored and a missing Content-Length is tolerated |
| `api/InputHardeningTest` (Spring) | 11 | an invalid idempotency key is 400; an invalid `waitMs` is 400 and the boundaries are accepted; syntax errors, an empty body, duplicate keys and trailing tokens are `malformed_json`; wrong shapes, unknown properties and wrong types are `invalid_request`; only `application/json` with UTF-8 is accepted; a missing Content-Length is 411 before any other check; an oversize body is 413 before any token or JSON check; the request id is echoed when valid and replaced when not; every API and webhook response is `no-store`; a card-number-like instrument is rejected and never echoed; no error body leaks internals |
| `api/LabApiTest` (Spring) | 10 | `/lab/stats` has the documented shape and reflects one payment; the flat format is sorted path-value lines and the format parameter is validated; request counters count API traffic only and publish the total last; `/lab/reset` forgets payments, keys and vendor state; `/lab/config` shows effective settings without secrets; the routing mode switches at runtime and bad requests are rejected; vendors list ledgers and modes and can be steered; vendor mode requests are validated; the faulty listener is counted but never breaks a payment; the pattern catalogue lists eleven groups and every class exists |
| `api/LabDisabledTest` (own context, lab off) | 3 | every method on `/lab/**` is 404 `not_found` when lab mode is off; the API keeps working and only health is exposed; without an admin token reconcile is 503 and nothing else changes |
| `api/LegacyEngineTest` (own context, legacy engine) | 4 | the lab reports the legacy engine; the happy-path table gives the same shapes and status classes; the baseline has no idempotency and treats a timeout as a failure; what the baseline lacks is answered in the same shapes |
| `config/StartupChecksTest` (own contexts via `StandaloneApp`) | 9 | a blank or short webhook secret is refused without echoing it; a short admin token is refused but a blank one is allowed; the legacy engine needs lab mode and unknown engines are refused; an unknown routing value is refused; a non-loopback `server.address` is refused; unknown, empty or repeated providers are refused; values out of range are refused; valid configurations start and the engine switch picks the right facade; the packaged defaults are loopback, single instance, lab off |
| `config/ServiceStatsTest` | 4 | the request total is published last, so a reader never sees a half-updated request; webhook counters derive from the result and rejections are counted separately; `reset` clears the counters and keeps the live in-flight gauge; the flat format is sorted path-value with lists joined and nulls empty |
| `config/PatternCatalogTest` | 3 | the eleven groups are listed in order with well-formed unique class names; every listed class exists and the existence check is real; `describe` produces the JSON-ready document |

Group check: 7 + 14 + 5 + 8 + 6 + 11 + 10 + 3 + 4 + 9 + 4 + 3 = 84.

Total of the five group checks: 85 + 99 + 115 + 54 + 84 = 437.

## 6. The skipped=2 note

`ProviderContractTest` is one abstract class that states what every provider adapter must do. Each adapter has a concrete subclass that supplies its vendor name, a good instrument and its own tokens. Two of the 14 inherited tests only make sense for a vendor that has a `timeout` and a `late` keyword:

- `theTimeoutKeywordIsUnknownAndRecordsNothing` calls `assumeTrue(timeoutInstrument().isPresent(), "this vendor has no timeout keyword")`.
- `theLateKeywordIsUnknownButTheVendorHoldsTheCharge` calls `assumeTrue(lateInstrument().isPresent(), "this vendor has no late keyword")`.

CardCo, Walletly and ZenPay have both keywords; UpiNet does not (its asynchrony is modelled by `slow`, `never` and `fail`, tested in `UpiNetGatewayTest`). So the two UpiNet executions of these tests are reported as **skipped** (PREDICTED `skipped=2`). JUnit reports a failed assumption as skipped, not as a failure.

How to read it:

- `skipped=2` in the `test.sh` summary is the expected value and is NOT a defect. Any other skipped count, or any skipped test outside `UpiNetAdapterContractTest`, is unexpected and must be investigated.
- Skipped is never counted as passed. The 479 PREDICTED executions include the 2 skipped; PREDICTED passed is 477.
- Nothing in the scenarios uses the SKIPPED convention; this is the only intentional skip in the project (17 section 8 item 21).
- The skip does not weaken the UPI coverage: `UpiNetAdapterContractTest` (2 own tests) and `UpiNetGatewayTest` (10) cover the confirmation, the lost callback, the `never` and `slow` keywords and the duplicate collect.

## 7. Helper classes (not test classes)

16 helper classes and 1 abstract base class live in `src/test/java`. None of them contains a `@Test` method. Lines are the recounted file lengths.

| Class | Lines | Package | Purpose |
|---|---|---|---|
| `AbstractPayPlayTest` | 230 | `support` | the shared `@SpringBootTest` (refactored engine, lab on, loopback, random port, default providers) with the `P_*` property constants, random per-JVM secrets, the `@BeforeEach` reset, `port()`, `baseUrl()`, payment, refund and signing helpers. A class that needs other properties declares its own `@SpringBootTest` and `@DirtiesContext(AFTER_CLASS)` (`LabDisabledTest`, `LegacyEngineTest`) |
| `HttpSupport` | 97 | `support` | blocking `java.net.http` client, loopback only, 30 s default call timeout, 5 s connect timeout; checked exceptions converted to unchecked |
| `RawHttp` | 85 | `support` | raw `Socket` for what `java.net.http` refuses: no Content-Length, chunked bodies, `Connection: close`; every read bounded (5 s in the callers) |
| `Json` | 54 | `support` | Jackson 3 (`tools.jackson.*`) helpers; text is read through `convertValue(node, String.class)` so the tests do not depend on accessor names that changed between Jackson 2 and 3 |
| `Asserts` | 45 | `support` | shared assertions: the one error-body shape, and the `INTERNALS` fragments (`org.`, `java.`, `Exception`, a tab-prefixed `at`, `SQL`, `stackTrace`) that must never appear in an error body |
| `StandaloneApp` | 68 | `support` | starts an extra application context for refused startups, an empty admin token and the packaged defaults; every override is a `--key=value` command-line argument because `SpringApplicationBuilder.properties(...)` only sets default properties (lowest precedence) |
| `Waits` | 41 | `support` | bounded polling every 25 ms, fails with `condition not reached within N ms`; also `elapsedMs(startNanos)` |
| `PayFixture` | 130 | `core` | wires a real `PaymentService`, bus, listeners and registry around fake providers; each class builds its own |
| `FakeProvider` | 198 | `core` | scripted outcome queues per operation, call counters, an optional blocking latch and delay; thread safe |
| `FakeRouting` | 50 | `core` | a routing Strategy for the core tests: first candidate only, or all; a hint routes to the hinted provider alone |
| `MutableClock` | 32 | `core` | a `Clock` the test moves (starts at 2026-01-05T10:00:00Z), so reconciliation ages need no sleeping |
| `Waits` | 27 | `core` | bounded polling every 5 ms; returns the last evaluation (a second helper with the same name in another package) |
| `FakeProvider` | 55 | `provider` | always approves and counts calls (a simpler fake than the scripted one in `core`, for the routing, registry and decorator tests) |
| `CapturingEmitter` | 41 | `provider` | a fake `WebhookEmitter` recording bodies and whether the call came from a daemon thread |
| `ProviderTestSupport` | 109 | `provider` | bounded polling (10 ms), a charge factory, a vendor snapshot lookup, and a harness that runs a blocking vendor call on its own thread |
| `LabTestSupport` | 54 | `lab` | runs `Cli.run` with captured streams and parses `key=value` output, keeping the FIRST value of a key like the shell helper `kv` |
| `StubGateway` | 81 | `lab` | a tiny JDK `HttpServer` on 127.0.0.1 port 0 playing the gateway for the Cli tests; records requests and answers by a rule written by the test (16-thread pool) |

Observations: there are two helpers named `Waits` and two named `FakeProvider` (different packages: the `core` ones are package-private, the `provider` and `support` ones public); this is deliberate (each test layer owns its helpers) but a reader searching by name finds more than one. No helper reads a secret from disk.

## 8. Timing-sensitive tests and their bounds

Almost all waits are bounded polls that end as soon as the condition holds. The tests below measure time or sleep on purpose, because the delay is the behaviour (a slow vendor, a guard timeout, a wait). The bounds are generous upper limits and conservative lower limits; none was measured (PREDICTED to hold on a normal laptop, UNVERIFIED).

| Test | Bound asserted | Kind | Why the bound is safe, and what a failure means |
|---|---|---|---|
| `PaymentApiTest.aProviderTimeoutIsTheExplicitUnknownState` | elapsed < 2500 ms | upper | the late card answer takes 1500 ms but the guard budget is 800 ms: the gateway must answer before the vendor does. A failure on a loaded machine means the machine was slow; a failure that repeats means the guard is not cutting the call |
| `AsyncConfirmationTest.aReplayDoesNotWaitAgain` | elapsed < 4000 ms | upper | a replay must not use the 5000 ms `waitMs` again; 4000 ms leaves a 1 s margin below the wait it must not repeat |
| `ProviderContractTest.aVendorSlowerThanTheGuardIsUnknownWithinTheBoundAndNothingIsRecorded` (x4) | elapsed < 2500 ms | upper | vendor SLOW 3000 ms, guard shorter; the answer must come near the guard bound, not after the vendor |
| `ProviderFactoryTest.everyBuiltProviderIsGuardedByTheConfiguredTimeout` | elapsed < 2500 ms | upper | cardco SLOW 3000 ms; proves the factory wraps every provider with the configured guard |
| `TimeoutGuardProviderTest.aHangingChargeIsUnknownProviderTimeoutNearTheBound` | 150 ms <= elapsed < 3000 ms | both | lower: the guard must really wait for its bound (the test builds the guard with 200 ms); upper: the vendor sleeps 10 s and is cut short by the interrupt |
| `CardCoClientTest.slowApprovesAfterAboutThreeHundredMilliseconds` | elapsed >= 290 ms | lower only | an upper bound would be flaky; the sleep can only be longer |
| `UpiNetGatewayTest.slowConfirmsAfterAboutAnAndAHalfSeconds` | elapsed >= 1000 ms | lower only | the confirmation must not arrive early |
| `VendorSimulatorsTest.slowModeDelaysEveryCallByTheConfiguredTime` | elapsed >= 240 ms | lower only | the configured delay is 250 ms |
| `CliGatewayTest.timelineGivesUpAtTheTimeoutWhileStillPending` | `elapsed_ms` >= 700 and polls >= 2 | lower only | `--timeout-ms 800`; the loop ends only when its deadline has passed, so the elapsed time cannot be much below the limit; a cold HTTP client may be slow on the first request |
| `LegacyPaymentProcessorTest.upiBlockingPollSucceedsWithinItsBoundForAFastConfirmation` | elapsed < 2900 ms | upper | the blocking poll (about 200 ms) never passes its 2500 ms bound |
| `LegacyPaymentProcessorTest.upiSlowConfirmationStillFitsTheBoundButBlocksForAboutASecondAndAHalf` | 1000 ms <= elapsed < 2900 ms | both | the legacy request thread is blocked for the slow confirmation (this is the defect shown) |
| `LegacyPaymentProcessorTest.timeoutIsFailedAndTheCustomersRetryChargesAgain` | elapsed < 1400 ms | upper | the wait is bounded by its own 300 ms timeout |
| `ReconciliationTest` (age tests) | 999 ms, then +1 ms | deterministic | a `MutableClock` is moved, nothing sleeps: the boundary is exact |

Other time handling:

- `Waits.until(limitMs, ...)` bounds in the shared helpers: 2000 ms for "no request in flight" before each Spring test, 3000 ms for counters and webhook outcomes (`LabApiTest`, `PaymentApiTest`), and a caller-given limit for payment status (`awaitStatus`). A failure message states the bound and the last observed value.
- Client timeouts: `HttpSupport` 30 s per call and 5 s connect; `RawHttp` 5 s per read.
- JUnit `@Timeout` annotations: 58 in 32 classes (counted by text search). By indentation, 14 are class-level (8 of 120 s, 5 of 30 s, 1 of 180 s) and 44 method-level (22 of 60 s, 10 of 20 s, 7 of 30 s, 5 of 10 s). They turn a hang into a failure and are not performance claims.
- Concurrency tests use a start latch, so threads begin together without sleeping; the sizes are 32 threads (`IdempotencyRegistryTest`, `IdempotencyTest`), 20 (`PaymentRefundTest`), 16 (`PaymentTest`), 8 (`PaymentEventBusTest`), and a fixed `n` in `OrderGuardTest`, `RefundTest`, `WebhookTest` and `LegacyPaymentProcessorTest`.

**If a timing test fails.** Run it alone first (`bash scripts/test.sh --class PaymentApiTest`), then twice more. Only a failure that repeats on an idle machine counts as a finding; a single failure on a busy machine is noise, to be recorded in the evidence log with the machine load. Never raise a bound to make a test pass without understanding why it failed.

## 9. What `ArchitectureRulesTest` enforces

`ArchitectureRulesTest` is plain JUnit (no Spring). It walks `src/main/java/com/senior/payplay` with a relative path, so **the working directory must be `week-05`**; `bash scripts/test.sh` guarantees it, a bare `mvn test` run from a parent folder does not. For every `.java` file it records the package and every project reference found by one regular expression, `com.senior.payplay.<package>.<Class or *>`, which catches imports, static imports, wildcard imports and fully qualified names in code. Lines that are comments (`//`, `/* ... */` blocks and lines starting with `*`) are skipped. A violation message is `File.java:line refers to package`.

| Test | Rule | Principle it makes executable |
|---|---|---|
| `theSourceTreeIsPresentAndEveryCheckedPackageHasFiles` | the tree exists, at least 30 source files are found, each of `domain`, `domain.state`, `core`, `port`, `provider.vendor`, `api`, `provider`, `config` has at least one file, and at least one cross-package reference is recognised | guards against a vacuous pass (a wrong folder or a broken scanner would otherwise make every rule green) |
| `domainAndDomainStateImportNothingFromOtherProjectPackages` | files in `domain` and `domain.state` may refer only to `domain` and `domain.state` | the domain depends on nothing (Dependency Inversion, the dependency rule) |
| `coreDoesNotKnowVendorsLegacyTheWebLayerConfigurationOrTheLab` | files in `core` and its subpackages (`core.method`, `core.view`) must not refer to `provider.vendor`, `legacy`, `api`, `config` or `lab` | the orchestration depends on ports, never on a concrete vendor or the web layer (Dependency Inversion, Protected Variations) |
| `portImportsOnlyDomainAndTheFeePolicies` | files in `port` may refer only to `port`, `domain` and `provider.fee` | the ports are the narrow seam (Interface Segregation) |
| `vendorSimulatorsKnowNeitherCoreNorTheWebLayerNorLegacy` | files in `provider.vendor` (and below) must not refer to `core`, `api` or `legacy` | the adaptees do not depend on the engine that uses them (Adapter) |
| `theWebLayerDoesNotReachIntoVendorsOrLegacy` | files in `api` (and below) must not refer to `provider.vendor` or `legacy` | the web layer talks to the `PaymentFacade` seam only (GRASP Controller) |
| `theReferenceExtractorSeesImportsAndQualifiedNamesAndSkipsComments` | the extractor itself: a sample text yields the vendor, domain static, port wildcard and lab fully qualified references (in that order: `provider.vendor`, `domain`, `port`, `lab`) and ignores references in Javadoc, block comments and line comments | tests the test (a scanner that silently missed a form would let a violation through) |

What the rules do NOT cover (read the source to confirm): the `observer`, `idempotency`, `lab`, `legacy` and `config` packages as importers are unrestricted, so for example `observer` could import `core` without a failure; `provider` (outside `provider.vendor`) may import vendors by design; the check is textual, so a reference built by string concatenation or reflection is invisible, and a package name inside a string literal would count as a reference (a possible false positive); it does not check cycles between packages other than the five rules, nor class-level rules (no `public` fields, naming), and it does not read `pom.xml`. The count of 154 main Java files was taken by listing the folder, not by this test.

`ArchitectureRulesTest` is the executable half of the decision recorded in the architecture decision record on dependency inversion; the scenario that exercises it from the command line is S05-11 (its assertion that the architecture test runs is "at least 1" in the script while the class declares 7 tests; this document is the source for the exact number). See [09-SCENARIOS.md](09-SCENARIOS.md).

## 10. What is not tested

| Not tested | Why, and where it is covered instead |
|---|---|
| anything against a real payment vendor, a network or TLS | the vendors are in-process simulators; no real card data, no secret in the repository ([12-SECURITY.md](12-SECURITY.md)) |
| durability and restart recovery | all state is in memory by design; a restart loses everything (a stated limitation; `seed.sh` and `POST /lab/reset` restore the fixture) |
| more than one instance | single instance; no shared store, no distributed idempotency |
| throughput, latency percentiles, soak runs | not a benchmark harness; timings are REPORT ONLY; the blank measurement tables are in [11-PERFORMANCE.md](11-PERFORMANCE.md) |
| the shell scripts (`start.sh`, `stop.sh`, `health.sh`, `seed.sh`, `reset.sh`, `run-scenario.sh`, `lib.sh` helpers) | exercised only by the scenarios and by the checks in [17-VERIFICATION.md](17-VERIFICATION.md) (verify on the Mac); bash 3.2 compatibility on macOS is a prediction (C-09) |
| the packaged fat jar | the Spring tests run from classes; reflection or resource problems in the jar would appear only when `scripts/start.sh` runs it (C-20, S05-11) |
| the secret and token files, the `curl -K -` hand-over and file permissions | created by `start.sh`; checked by S05-12 and by C-11, C-12, not by a unit test |
| that no secret appears in the application log | S05-12 searches the log (4 secret searches); no unit test reads the log |
| the Host header and DNS-rebinding style access to the lab endpoints | lab endpoints are guarded by loopback binding and by being off by default, not by a token (17 section 8 item 12) |
| code coverage | no coverage tool is configured in `pom.xml`; no percentage is claimed |
| mutation, property-based, fuzz or contract tests against a published schema | not built; the validation tables are example based |
| time-zone, clock-skew and locale behaviour | all times are UTC `Instant`s; no locale-dependent formatting is asserted |
| Windows or Linux specifics | the target is the user's Mac; the tests have no OS-specific code but were not run anywhere |
| unusual JVM options and memory limits (`PAYPLAY_HEAP`) | only the default heap is relevant to the lab |
| every Boot 4, Spring 7, Tomcat 11 and Jackson 3 behaviour the tests assume | UNVERIFIED until run: C-01, C-02, C-03 and 17 section 8 items 21, 26 |

## 11. Results to fill in on the Mac

Leave blank until a real run. Copy the summary line exactly as printed.

| Item | PREDICTED | Actual (paste) |
|---|---|---|
| `tests_run` | 479 | |
| `failures` | 0 | |
| `errors` | 0 | |
| `skipped` | 2 (all in `UpiNetAdapterContractTest`) | |
| `maven_exit_status` | 0 | |
| wall-clock time of `bash scripts/test.sh` | ESTIMATE only: one to a few minutes after dependencies are cached; ILLUSTRATIVE, not a measurement | |
| `ArchitectureRulesTest` alone | 7 run, 0 failed | |
| `*AdapterContractTest` alone | 61 run, 2 skipped | |
| Java version, Maven version, macOS version, hardware | n/a | |

If the numbers differ from the prediction, do not edit this document to match. Record the actual numbers in the evidence log of [17-VERIFICATION.md](17-VERIFICATION.md) and decide whether the prediction (this document) or the code is wrong.
