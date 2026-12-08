# Week 05 PayPlay: Verification, Checks and Known Defects

> **STATUS BANNER: GENERATED / NOT EXECUTED.**
> Nothing in Week 05 has been compiled, started, tested or run: not by the generator, not by the six static reviewers, not by the authors of this document. The code was written and reviewed by reading only. Every outcome below is a PREDICTION. Every table that would hold a measurement is BLANK and stays blank until the owner fills it from a real run on the Mac. Commands that depend on macOS, the JDK, Maven or Spring Boot 4 are marked "verify on the Mac". No claim of success is made anywhere in this folder.
>
> Markers: `week-05/.executed` does NOT exist (it belongs to the owner, see section 7). `week-05/.static-review` is not created by this document (see section 7).

Related: [09-SCENARIOS.md](09-SCENARIOS.md) (the 12 scenarios), [10-TESTING.md](10-TESTING.md) (the 437 declared tests), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md), [08-RUNBOOK.md](08-RUNBOOK.md), [12-SECURITY.md](12-SECURITY.md), [../../00-foundation/AGENTS.md](../../00-foundation/AGENTS.md), [../../00-foundation/GENERATION_MANIFEST.md](../../00-foundation/GENERATION_MANIFEST.md).

Labels used in this document: PREDICTED (what the author expects, UNVERIFIED), ESTIMATE (a rough size), ILLUSTRATIVE (an example, not a measurement), ASSUMPTION (a premise), UNVERIFIED (not checked by running). "Result" lines and "Actual" columns are blank on purpose.

## Contents

1. What was generated
2. How the review was done
3. Execution order on the Mac
4. Checks C-01 to C-20
5. PREDICTED results (blank for actual)
6. Evidence log template
7. Sign-off rules and markers
8. Known defects and limitations (27 items, 26 OPEN, 1 FIXED)

## 1. What was generated

PayPlay is a simulated payment gateway on Java 21 and Spring Boot 4.0.0 (UNVERIFIED, check C-01), Spring MVC, Jackson 3, a Maven single module, port 20501 on 127.0.0.1, all state in memory, no database and no Docker. It exists to teach Strategy, Factory, Adapter, Template Method, Decorator, Observer, Builder and State together with SOLID, GRASP and Dependency Inversion, using duplicate payment, provider timeout and synchronous versus asynchronous confirmation as the failure stories.

### 1.1 Inventory (sizes read by listing the folder, not by building)

| Part | Files | Lines | Notes |
|---|---|---|---|
| main Java (`src/main/java/com/senior/payplay`) | 154 | 9397 | packages: domain 11, domain/state 11, idempotency 1, observer 8, core 13, core/method 6, core/view 9, port 9, provider 13, provider/vendor 24, provider/decorator 3, provider/routing 8, provider/fee 3, legacy 1, lab 9, api 16, config 8, root 1 |
| test Java (`src/test/java`) | 79 | 10001 | 62 test classes holding 437 `@Test` methods (one class abstract), 1 abstract Spring base class, 16 helper classes; details in [10-TESTING.md](10-TESTING.md) |
| scripts (`scripts/`) | 10 | 1632 | `lib.sh`, `build.sh`, `start.sh`, `stop.sh`, `health.sh`, `seed.sh`, `test.sh`, `run-scenario.sh`, `tool.sh`, `reset.sh` |
| scenarios (`scenarios/`) | 12 | 1661 | `S05-01.sh` .. `S05-12.sh`, 190 fixed assertions in total |
| build | `pom.xml` | 84 | Spring Boot parent 4.0.0 (pinned), `spring-boot-starter-webmvc`, `-actuator`, `-test`, surefire `forkCount` 1 and `reuseForks` true |
| configuration | `src/main/resources/application.properties`, `env.example` | n/a | `env.example` is stored without the leading dot and holds `PAYPLAY_HEAP` only; no secret |
| repository hygiene | `.gitignore`, `.gitattributes` | n/a | |

### 1.2 Documents

| File | Content |
|---|---|
| `README.md` | entry point |
| `GENERATION_BRIEF.md` | the authoring contract (design, 27 numbered defects, 20 check IDs) kept for reproducibility |
| `SCENARIO_COVERAGE.md` | requirement and scenario coverage, repo-wide scenario rules, scenario by pattern, principle, check and defect matrix |
| `docs/01-REQUIREMENTS.md` .. `docs/16-DAILY-LESSONS.md` | requirements, setup, architecture, concepts, notes, code walkthrough, configuration, runbook, scenarios, testing, performance, security, questions, cloud mapping, leadership, daily lessons |
| `docs/06a-SOURCE-LISTING-MAIN.md`, `06b-SOURCE-LISTING-TEST.md`, `06c-SOURCE-LISTING-SCRIPTS.md` | generated source listings (written by a tool, not by hand) |
| `docs/17-VERIFICATION.md` | this file |
| `docs/18-TECHNOLOGY-COMPARISONS.md` .. `docs/22-DECISION-DEFENSE.md` | comparisons, capacity planning, incidents and RCA, migration and evolution, decision defense |
| `docs/adr/README.md`, `ADR-001` .. `ADR-016` | 16 architecture decision records (exact names in the brief, section 7) |

Existence check, to run on the Mac (verify on the Mac; read-only):

```sh
cd week-05
ls docs/*.md | wc -l
ls docs/adr/*.md | wc -l
ls scripts/*.sh scenarios/*.sh | wc -l
find src/main/java -name '*.java' | wc -l
find src/test/java -name '*.java' | wc -l
```

PREDICTED: the first count is 25 or more (the 22 numbered documents plus the three source listings, plus any extra), the second is 17 (16 ADRs and `README.md`), the third is 22, the fourth 154, the fifth 79. If a count differs, a file is missing or was added; compare with the inventory above before judging.

### 1.3 The 12 scenarios

| ID | Title | Fixed assertions |
|---|---|---|
| S05-01 | Add a provider without changing the orchestration | 11 |
| S05-02 | Strategy: payment method handlers, routing and fee strategies | 18 |
| S05-03 | Duplicate payment produces one charge | 15 |
| S05-04 | Provider failure: fail fast, or fail over only when nothing was charged | 15 |
| S05-05 | Provider timeout: explicit unknown state and reconciliation | 20 |
| S05-06 | Coupled baseline versus refactor | 11 |
| S05-07 | Synchronous versus asynchronous confirmation | 16 |
| S05-08 | Invalid refunds are rejected | 15 |
| S05-09 | The state machine and webhook safety | 18 |
| S05-10 | Observer: listeners observe, never break the payment | 15 |
| S05-11 | Every pattern has code and a test | 17 |
| S05-12 | Input hardening and secrets | 19 |
| total | | 190 |

### 1.4 What generation did NOT do

- It did not compile the code, resolve a dependency, start a JVM, run a test or a scenario, or open a port.
- It did not install anything, create `.run/`, `target/` or any marker.
- It did not measure anything. The only numbers that are not predictions are counts obtained by reading files (file counts, line counts, `@Test` counts, assertion counts).

## 2. How the review was done

Because nothing could be executed, correctness was checked by **six independent static reviewers**. Each was a separate read-only pass over the generated tree (source, tests, scripts, scenarios, `pom.xml`, configuration) against the design contract in `GENERATION_BRIEF.md`. They were read-only: nothing was run, built or installed. The review rules the reviewers were given beyond this (for example whether they saw one another's findings) are not recorded in the inputs available to the authors of this document, so none is claimed here.

What static review can find: contradictions between files (a test that asserts something the code does not do), wrong status codes or error codes against the contract table, a scenario assertion that cannot be reached, a shell construct that is not bash 3.2 compatible, a missing import, an unbalanced brace, a dependency-rule violation, a message that exists twice.

What static review cannot find: whether Spring Boot 4.0.0 resolves, whether Jackson 3, Spring 7 or Tomcat 11 behave as assumed, whether timing bounds hold, whether a race exists that a latch test would expose, whether macOS tools behave as the scripts expect. That is the purpose of the checks in section 4 and of the unverified list that follows them.

What the reviewers fixed (consolidated in section 8, item 27, status FIXED):

| Area | Fix |
|---|---|
| `scenarios/S05-12.sh` | a duplicate Content-Type header made the 415 case unreachable; corrected |
| `scenarios/S05-07.sh` | the timeline timing is now measured as wall clock around the `pay` call and the end of `timeline`, not by the tool's own timer (which starts after JVM start) |
| `scenarios/S05-09.sh` | `webhooks.applied` is now polled instead of read once |
| `scenarios/S05-02.sh`, `S05-04.sh` | the EXIT trap now resets the lab state |
| `CliDispatchTest` | the help assertion corrected |
| `CliGatewayTest` | the timeline timeout is 800 ms (generous lower bound documented) |
| `LegacyPaymentProcessor` | the payment id is allocated after validation; the not_found message is aligned with `ApiErrors` |
| `PercentFee`, `VendorLedger`, the contract-test helper | `Locale.ROOT` for number formatting |
| provider tests | guard timeouts raised so a loaded machine does not break them |

Not recorded in the inputs available to the authors of this document: the split of findings by reviewer, the number of findings per reviewer and any finding that was rejected. That information is therefore NOT claimed here (UNVERIFIED). The list above is the one the brief records.

A further, separate pass happened while the documents were written: the document authors read the code to describe it. Where they found a place in which the documents and the brief or the scripts disagree, the document describes the code and the difference is listed in section 8.2 (not as numbered defects).

Independence limits, stated plainly (ASSUMPTION): the reviewers and the generator worked from the same brief, so a misreading of the brief that all of them share would not be caught. A review is evidence of internal consistency, not of correctness.

## 3. Execution order on the Mac

ASSUMPTION: a Mac with a JDK 21 on the path used by the scripts (`require_java21` checks it), Maven 3.9 or later, `curl`, `bash` (the stock 3.2 is the target), internet access for the first Maven run, and port 20501 free. Nothing here needs `sudo`. Do not run the scripts as another user. Work in a copy of the folder if you want the original to stay pristine.

Run the steps in order; stop at the first unexplained failure and record it in section 6 before continuing. Every command runs from `week-05` as `bash scripts/x.sh`.

| Step | Command | Verifies | Time ESTIMATE |
|---|---|---|---|
| 0 | `java -version`, `mvn -version`, `bash --version`, `curl --version` | tool versions for the evidence header | seconds |
| 1 | the existence check of section 1.2 | the tree is complete | seconds |
| 2 | `bash scripts/build.sh` | C-01 (dependencies resolve), compilation of main code | a few minutes the first time (downloads) |
| 3 | `bash scripts/test.sh` | C-02 to C-06, C-08, C-14, C-17 to C-19 (partly), all 437 declared tests | a few minutes |
| 4 | `bash scripts/test.sh --class ArchitectureRulesTest` | the dependency rules (7 tests) | under a minute after step 3 |
| 5 | `bash scripts/start.sh --lab`, then `bash scripts/health.sh` | the application starts; health exit 0; C-12 (secrets bound) | up to 60 s |
| 6 | C-09, C-10, C-11, C-15, C-16, C-20 (section 4) | tools, secrets handling, body limit, change-cost scan, reflection in the jar | minutes |
| 7 | the dependent scenarios in this order: `S05-12`, `S05-03`, `S05-08`, `S05-09`, `S05-10`, `S05-07`, `S05-11`, `S05-02`, `S05-04`, each as `bash scripts/run-scenario.sh S05-NN` | 12 scenarios, see [09-SCENARIOS.md](09-SCENARIOS.md) section 14 | minutes each |
| 8 | `bash scripts/stop.sh`, then the self-restarting scenarios `S05-01`, `S05-05`, `S05-06` (they start their own runtime and restore `--lab` at the end) | provider addition, timeout and reconciliation, legacy baseline | minutes each |
| 9 | `bash scripts/run-scenario.sh all` | the summary line `passed=N failed=M skipped=K total=12` | the sum of the above |
| 10 | repeat the timing-sensitive items three times: C-08, C-13 | stability of concurrency and timing assertions | minutes |
| 11 | `bash scripts/stop.sh`; optionally `bash scripts/reset.sh --yes` (stops the application and deletes `.run/`) | clean end state | seconds |
| 12 | fill sections 5 and 6, then section 7 | the record | owner's time |

Rules while running:

- Never print, paste or commit `.run/webhook-secret` or `.run/admin-token`. They are regenerated at every start. The checks below never put a secret on a command line; if you improvise, use `curl -K -` with a config on stdin and `--secret-file` for the lab tool.
- Scripts exit 2 for a missing precondition (for example "start the lab first"); `run-scenario.sh all` counts that as FAIL (17 section 8 item 22).
- A timing failure is only a finding if it repeats on an idle machine (see [10-TESTING.md](10-TESTING.md) section 8 for the bounds).
- If step 2 fails because Spring Boot 4.0.0 cannot be resolved, change the parent version in `pom.xml` to 4.0.3 and record it (17 section 8 item 26); that edit is the owner's decision and is not part of generation.

## 4. Checks C-01 to C-20

Each check names one thing the generator could not verify by reading. The IDs are the ones defined in `GENERATION_BRIEF.md` section 6; they are stable and are cited from the scenarios, [09-SCENARIOS.md](09-SCENARIOS.md), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md) and [10-TESTING.md](10-TESTING.md). For each check: what it is, the command, the PREDICTED outcome (UNVERIFIED), the evidence to paste into section 6, and what a failure points at. "Result" is left blank. Every command is run from `week-05` and is marked "verify on the Mac". Test counts in the PREDICTED lines are the recounted `@Test` numbers of the classes named (see [10-TESTING.md](10-TESTING.md)); `tests_run` equals the count unless an abstract contract class is involved.

Never paste the contents of `.run/webhook-secret` or `.run/admin-token` as evidence.

### C-01 Spring Boot 4.0.0 resolves and the starter names exist

- Concern: the pinned parent `spring-boot-starter-parent` 4.0.0 resolves, and the starters `spring-boot-starter-webmvc`, `spring-boot-starter-actuator` and `spring-boot-starter-test` exist under those names.
- Command (verify on the Mac): `bash scripts/build.sh`, then `ls -l target/payplay.jar target/classes/com/senior/payplay/lab/Cli.class`, then `mvn -q dependency:tree | grep 'spring-boot-starter'`.
- PREDICTED: `build.sh` exits 0 and both artefacts exist; the dependency tree lists the three starters at version 4.0.0.
- Evidence to paste: the last 10 lines of the build output, the `ls -l` output, the three starter lines from the tree.
- If it fails: a "could not find artifact" or "non-resolvable parent" error means 4.0.0 or a starter name is wrong; pin 4.0.3 (17 section 8 item 26) and repeat. Every later check depends on this one.
- Result: ______

### C-02 Jackson 3 strict reader

- Concern: duplicate-key detection, trailing-token rejection, unknown-property rejection and record serialization order behave as the contract assumes (the packages are `tools.jackson.*`).
- Command (verify on the Mac): `bash scripts/test.sh --class 'InputHardeningTest,PaymentApiTest,LabApiTest,StrictJsonTest'`; then the scenario `bash scripts/run-scenario.sh S05-12` (runtime running).
- PREDICTED: `tests_run=38 failures=0 errors=0 skipped=0` (11 + 14 + 10 + 3); S05-12 19 of 19 assertions pass.
- Evidence to paste: the summary line and the S05-12 result lines.
- If it fails: look at `syntaxErrorsEmptyBodyDuplicateKeysAndTrailingTokensAreMalformedJson`, `wrongShapesUnknownPropertiesAndWrongTypesAreInvalidRequest` and the response-shape tests; a Jackson 3 default (for example how duplicates or unknown properties are treated) differs from the assumption. Note that `StrictJson` in `core` is a hand-written reader for the flat bodies; the Jackson mapper serves the Spring MVC request and response handling; the lab tools use only JDK classes and their own small `Json` class.
- Result: ______

### C-03 `@ConfigurationProperties` binding of `payplay.*`

- Concern: relaxed names, nested records and the `${PAYPLAY_...:}` placeholders in `application.properties` bind as `StartupChecks` and the configuration classes assume.
- Command (verify on the Mac): `bash scripts/test.sh --class 'StartupChecksTest,LabApiTest'`; then with the runtime running, `curl -sS http://127.0.0.1:20501/lab/config` (lab mode on; the body shows effective settings and never a secret).
- PREDICTED: `tests_run=19 failures=0 errors=0 skipped=0` (9 + 10); `/lab/config` shows engine `refactored`, routing `BY_METHOD`, providers `cardco,upinet,walletly` and a guard timeout of 800 ms (the application default) unless `start.sh` was given other options.
- Evidence to paste: the summary line and the `/lab/config` body (check it holds no secret before pasting).
- If it fails: `StartupChecksTest` failures with an unexpected "refused" message mean a property did not bind; check the property prefix, the relaxed name and the placeholder default.
- Result: ______

### C-04 `javax.crypto.Mac` HmacSHA256 and constant-time comparison

- Concern: `HmacSHA256` produces the lower-case hex signature the contract expects and `MessageDigest.isEqual` compares signatures without throwing for other lengths.
- Command (verify on the Mac): `bash scripts/test.sh --class 'WebhookSignerTest,WebhookTest,WebhookApiTest'`; then `bash scripts/run-scenario.sh S05-09`.
- PREDICTED: `tests_run=26 failures=0 errors=0 skipped=0` (6 + 12 + 8); S05-09 18 of 18.
- Evidence to paste: the summary line and the S05-09 result lines.
- If it fails: `signMatchesTheReferenceHmacAndIsLowerCaseHex` or `verifyHandlesSignaturesOfOtherLengthsWithoutThrowing` failing points at the signer; a scenario failure with passing tests points at how the lab tool signs (`--secret-file`).
- Result: ______

### C-05 `Future.cancel(true)` on a virtual-thread executor interrupts the vendor's sleep

- Concern: the timeout guard cancels the future of a vendor call that runs on a virtual-thread-per-task executor, and the interrupt ends the simulator's sleep (the `timeout` and `late` behaviours depend on it).
- Command (verify on the Mac): `bash scripts/test.sh --class 'TimeoutGuardProviderTest,*AdapterContractTest'`; then `bash scripts/run-scenario.sh S05-05` (self-restarting).
- PREDICTED: `tests_run=68 failures=0 errors=0 skipped=2` (7 + 61; the 2 skips are the UpiNet ones, see [10-TESTING.md](10-TESTING.md) section 6); S05-05 20 of 20.
- Evidence to paste: the summary line and the S05-05 result lines.
- If it fails: `theTimeoutInterruptsTheVendorThread` failing means the sleep is not interrupted (abandoned vendor calls accumulate; compare 17 section 8 item 8); a contract test failing for one adapter points at that vendor simulator.
- Result: ______

### C-06 Async simulator: single scheduler thread orders confirmations and stops at shutdown

- Concern: the UPI simulator confirms in order from one daemon scheduler thread, `reset` cancels scheduled confirmations, and `close` stops the thread.
- Command (verify on the Mac): `bash scripts/test.sh --class 'UpiNetGatewayTest,VendorSimulatorsTest,AsyncConfirmationTest'`; then `bash scripts/run-scenario.sh S05-07`.
- PREDICTED: `tests_run=22 failures=0 errors=0 skipped=0` (10 + 6 + 6); S05-07 16 of 16.
- Evidence to paste: the summary line, the S05-07 result lines, and the REPORT ONLY elapsed times it prints.
- If it fails: `okConfirmationIsRecordedThenEmittedOnTheDaemonSchedulerThread`, `resetCancelsConfirmationsScheduledBeforeIt` and `closeStopsTheSchedulerAndIsIdempotent` are the discriminating tests.
- Result: ______

### C-07 JDK `HttpClient` (used by the lab `Cli`) and Content-Length

- Concern: the JDK client sends `Content-Length` for a POST with a body and does not for a POST without one; the body-limit filter answers 411 to a missing Content-Length, so a chunked or length-less request from the tool would be refused.
- Command (verify on the Mac): `bash scripts/test.sh --class CliGatewayTest`; then, with the runtime running, `bash scripts/run-scenario.sh S05-03` (the `duplicates` tool posts 20 bodies at once).
- PREDICTED: `tests_run=11 failures=0 errors=0 skipped=0`; S05-03 15 of 15 and no `other` responses in the `duplicates` output.
- Evidence to paste: the summary line, and the `duplicates` output lines (`created_201`, `replay_200`, `other`).
- If it fails: a count of `other` greater than 0 with status 411 means the client did not send a length; see C-15.
- Result: ______

### C-08 Concurrency tests are reliable on the Mac

- Concern: the latch-released tests (20 threads in the scenario, 8 to 32 threads in the tests) pass every time, not only most of the time.
- Command (verify on the Mac): run three times, `bash scripts/test.sh --class 'IdempotencyRegistryTest,IdempotencyTest,OrderGuardTest,RefundTest,WebhookTest,PaymentRefundTest,PaymentTest,PaymentEventBusTest'`; and `bash scripts/run-scenario.sh S05-03` three times.
- PREDICTED: each run `tests_run=82 failures=0 errors=0 skipped=0` (13 + 8 + 6 + 12 + 12 + 11 + 12 + 8); S05-03 15 of 15 each time.
- Evidence to paste: the three summary lines and the three scenario summaries.
- If it fails: a flaky result is a finding even if the next run is green. Record which class and which run; a failure of `thirtyTwoConcurrentRequestsWithTheSameKeyChargeOnce` or `concurrentRequestsWithDifferentKeysLetExactlyOnePaymentProceed` would be a real race in the claim or the order guard (17 section 8 items 7 and 19 are the known limits).
- Result: ______

### C-09 bash 3.2 and macOS tools

- Concern: the scripts and scenarios use only bash 3.2 syntax (no associative arrays, no `mapfile`, no `${var,,}`) and only macOS-available tool options.
- Command (verify on the Mac): `bash --version | head -1`, then `for f in scripts/*.sh scenarios/*.sh; do bash -n "$f" || echo "SYNTAX ERROR $f"; done`.
- PREDICTED: version 3.2.x on a stock macOS; no `SYNTAX ERROR` line. (A `bash -n` pass proves only syntax; behavioural problems appear when the scripts run.)
- Evidence to paste: the version line and the loop output (empty is the expected output).
- If it fails: the named file uses a construct bash 3.2 does not know; if `bash` is a newer Homebrew build, repeat with `/bin/bash` explicitly.
- Result: ______

### C-10 macOS curl `-K -` stdin config and `-w`

- Concern: the scenarios hand secrets to curl through a config on stdin (`-K -`) and read the status with `-w`; the macOS curl must accept both.
- Command (verify on the Mac), runtime running: `curl --version | head -1`, then `printf 'url = "http://127.0.0.1:20501/actuator/health"\n' | curl -sS -K - -w '\nhttp_status=%{http_code}\n'` (no secret involved).
- PREDICTED: a body containing `UP` and the line `http_status=200`.
- Evidence to paste: the curl version line and the two output lines.
- If it fails: an error about `-K -` or `-w` means the curl build differs; the scenarios that use admin token and signature headers (S05-05, S05-12) would then be unusable as written.
- Result: ______

### C-11 Secrets visible through `ps eww`

- Concern: the webhook secret and the admin token reach the JVM only as environment variables (never on a command line), so they are visible to the same OS user through `ps eww` and through the mode-600 files (17 section 8 item 14). The check confirms what is visible, without printing any value.
- Command (verify on the Mac), runtime running: `ps eww -p "$(cat .run/app.pid)" | tr ' ' '\n' | grep -c -E '^PAYPLAY_(WEBHOOK_SECRET|ADMIN_TOKEN)='` (prints a count, not the values); `ps -o command= -p "$(cat .run/app.pid)" | grep -c -F -f .run/webhook-secret`; the same with `.run/admin-token`; `stat -f '%Lp' .run .run/webhook-secret .run/admin-token`.
- PREDICTED: the first command prints 2 (both variables are in the environment, which is exactly the limit stated in item 14); the two `grep -c` commands print 0 (neither secret is on the command line; the pattern file keeps the value off the grep command line too); `stat` prints 700, 600, 600.
- Evidence to paste: the four numbers or modes. Never paste a secret value.
- If it fails: a `grep -c` greater than 0 means a secret is on a command line, which is a real finding (the scripts promise it never is); a first count of 0 means the variables are named differently or `ps eww` hides them on this macOS version (then the limit in item 14 is smaller than documented).
- Result: ______

### C-12 Relaxed binding of `PAYPLAY_WEBHOOK_SECRET` and `PAYPLAY_ADMIN_TOKEN`

- Concern: the environment variables bind to `payplay.webhook-secret` and `payplay.admin-token` through the `${PAYPLAY_...:}` placeholders, so the generated per-start secrets are really the ones in force.
- Command (verify on the Mac), runtime running: `bash scripts/run-scenario.sh S05-09` (a webhook signed with the secret read from `.run/webhook-secret` must be applied) and `bash scripts/run-scenario.sh S05-12` (the admin endpoint must answer 200 with the token from `.run/admin-token`; the secret and token must not appear in any response or in the application log); `bash scripts/test.sh --class StartupChecksTest` for the refusals.
- PREDICTED: S05-09 18 of 18, S05-12 19 of 19, `StartupChecksTest` 9 tests green.
- Evidence to paste: the scenario result lines (no secret in them).
- If it fails: a 401 on a correctly signed webhook or on the admin call means the secret in force is not the generated one (binding problem), or an old process still runs with the previous start's secret (`bash scripts/stop.sh`, start again).
- Result: ______

### C-13 Timing tolerances

- Concern: a provider timeout of 300 ms gives UNKNOWN within 2500 ms; the slow UPI confirmation arrives in about 1500 ms; the guard, the simulators and the waits stay inside the generous bounds of [10-TESTING.md](10-TESTING.md) section 8.
- Command (verify on the Mac): `bash scripts/run-scenario.sh S05-05` and `bash scripts/run-scenario.sh S05-07`, each three times; `bash scripts/test.sh --class 'PaymentApiTest,TimeoutGuardProviderTest,*AdapterContractTest,ProviderFactoryTest,AsyncConfirmationTest,UpiNetGatewayTest,CardCoClientTest,VendorSimulatorsTest'`.
- PREDICTED: all scenario runs pass (S05-05 20 of 20, S05-07 16 of 16); the test run reports `tests_run=123 failures=0 errors=0 skipped=2` (14 + 7 + 61 + 10 + 6 + 10 + 9 + 6).
- Evidence to paste: the six scenario summaries, the summary line, and the elapsed times that S05-05 and S05-07 print (REPORT ONLY, no pass or fail depends on them).
- If it fails: repeat on an idle machine; only a repeating failure is a finding. A lower-bound failure (a delay shorter than configured) is more serious than an upper-bound one because it points at the simulator, not at machine load.
- Result: ______

### C-14 `local.server.port` and test discovery count

- Concern: every Spring test reads `local.server.port`; surefire finds all the classes (the count of discovered executions matches the prediction).
- Command (verify on the Mac): `bash scripts/test.sh`, then `ls target/surefire-reports/*.txt | wc -l`.
- PREDICTED: `tests_run=479 failures=0 errors=0 skipped=2 maven_exit_status=0` (437 declared, minus 14 abstract declarations, plus 4 x 14 inherited; derivation in [10-TESTING.md](10-TESTING.md) section 2); 61 report files (one per concrete test class; ESTIMATE).
- Evidence to paste: the summary line, `maven_exit_status`, the file count.
- If it fails: a lower `tests_run` with no failure means classes were not discovered (naming or a surefire include rule); an error mentioning `local.server.port is not set` means the web server did not start in the Spring test.
- Result: ______

### C-15 The body-limit filter and 411 for chunked requests

- Concern: the filter answers 411 to a request without `Content-Length` (chunked included) and 413 to a body over 4096 bytes, before any token or JSON check, and Tomcat does not handle the chunked request first.
- Command (verify on the Mac), runtime running: `bash scripts/test.sh --class InputHardeningTest`; `bash scripts/run-scenario.sh S05-12`; and by hand `printf 'POST /api/v1/payments HTTP/1.1\r\nHost: 127.0.0.1:20501\r\nTransfer-Encoding: chunked\r\n\r\n0\r\n\r\n' | nc -w 3 127.0.0.1 20501 | head -1`.
- PREDICTED: `tests_run=11 failures=0 errors=0 skipped=0`; S05-12 19 of 19; the first response line is `HTTP/1.1 411` (any 4xx other than 411 means Tomcat answered first).
- Evidence to paste: the summary line, the S05-12 result lines, the status line from `nc`.
- If it fails: `aMissingContentLengthIs411BeforeAnyOtherCheck` or `anOversizeBodyIs413BeforeAnyTokenOrJsonCheck` failing means the filter order or Tomcat's handling differs from the assumption; also see 17 section 8 item 15 (container-level rejections use Boot's body).
- Result: ______

### C-16 `changecost` source scan paths and token counting

- Concern: the static scan counts the right folders and tokens, so S05-01 and S05-06 can assert zero provider knowledge in the core.
- Command (verify on the Mac): `bash scripts/tool.sh changecost --root .` and `bash scripts/test.sh --class ChangeCostCommandTest`.
- PREDICTED: the output ends with `result=done`, shows `core_provider_mentions=0` and `core_vendor_imports=0`, and `legacy_provider_mentions` greater than 0; the test class reports 3 of 3 green. The line and branch counts are indicative, not a quality metric (REPORT ONLY).
- Evidence to paste: the `changecost` output lines.
- If it fails: a non-zero `core_provider_mentions` means a provider name appears in core source text (a comment counts too: the scan is textual); a scan that reads zero files means the `--root` path is wrong (the week folder, not `src`).
- Result: ______

### C-17 `@ConditionalOnProperty` engine switching and the lazy webhook emitter

- Concern: the engine property selects the refactored or the legacy facade without a bean cycle, and the in-process webhook emitter (a lazy dependency) does not create a circular reference.
- Command (verify on the Mac): `bash scripts/test.sh --class 'StartupChecksTest,LegacyEngineTest,PaymentApiTest,AsyncConfirmationTest'`; `bash scripts/run-scenario.sh S05-06`.
- PREDICTED: `tests_run=33 failures=0 errors=0 skipped=0` (9 + 4 + 14 + 6); S05-06 11 of 11.
- Evidence to paste: the summary line and the S05-06 result lines.
- If it fails: a context failure mentioning a circular reference or `BeanCurrentlyInCreationException` is this check; the UPI payments in `PaymentApiTest` (confirmation through the emitter) are the discriminating tests.
- Result: ______

### C-18 Surefire runs test classes sequentially in one forked JVM

- Concern: `forkCount` 1 and `reuseForks` true, so the classes share one JVM, one cached Spring context and one in-memory gateway, without interleaving.
- Command (verify on the Mac): start `bash scripts/test.sh`; in a second terminal, sample `pgrep -f surefire | wc -l` a few times while it runs.
- PREDICTED: at most one forked surefire JVM at any sample (plus Maven itself, which is not a forked test JVM; read the process names if the count is higher), and the run ends with `failures=0 errors=0`.
- Evidence to paste: the sampled counts and the process names from one `ps -o pid,command` line, with the long class path cut off.
- If it fails: several forked JVMs mean the surefire configuration was not applied (tests then share nothing and the reset in `AbstractPayPlayTest` is not enough for the classes that rely on shared counters); intermittent failures that disappear with `--class` runs suggest interleaving.
- Result: ______

### C-19 SHA-256 fingerprint determinism and the Spring MVC filter order

- Concern: the request fingerprint (used to tell a replay from key reuse) is deterministic, and the filters run in the order the contract needs (request id, no-store, stats, body limit).
- Command (verify on the Mac): `bash scripts/test.sh --class 'RequestValidationTest,InputHardeningTest,IdempotencyTest'`; `bash scripts/run-scenario.sh S05-12`; `bash scripts/run-scenario.sh S05-03`.
- PREDICTED: `tests_run=22 failures=0 errors=0 skipped=0` (3 + 11 + 8); S05-12 19 of 19; S05-03 15 of 15.
- Evidence to paste: the summary line and the two scenario summaries.
- If it fails: `fingerprintIsADeterministicSha256HexOfTheParts` failing points at the fingerprint; `theRequestIdIsEchoedWhenValidAndReplacedWhenNot` or the 411 and 413 tests failing point at filter order.
- Result: ______

### C-20 `GET /lab/patterns` reflection inside the Spring Boot fat jar

- Concern: `Class.forName` over the classes named in the pattern catalogue works inside the executable jar (`target/payplay.jar`), so every listed class reports `exists` true.
- Command (verify on the Mac), runtime started by `bash scripts/start.sh --lab` (it runs the jar): `bash scripts/run-scenario.sh S05-11`; then `curl -sS http://127.0.0.1:20501/lab/patterns | grep -o '"exists":[a-z]*' | sort | uniq -c`.
- PREDICTED: S05-11 17 of 17; the `uniq -c` output lists only `"exists":true` (the exact JSON spacing is UNVERIFIED; if the pattern does not match, read the body directly). `PatternCatalogTest` (3) and the catalogue test in `LabApiTest` already check this from classes, not from the jar.
- Evidence to paste: the S05-11 result lines and the `uniq -c` output.
- If it fails: any `"exists":false` means a class listed in the catalogue is not loadable from the jar (class-loader or nested-jar problem) or the catalogue drifted from the code.
- Result: ______

## 5. PREDICTED results (blank for actual)

Leave the "Actual" columns empty until the run. A prediction that turns out wrong is a lesson; do not edit the prediction column afterwards.

### 5.1 Checks

| Check | PREDICTED | Actual | Date |
|---|---|---|---|
| C-01 | build exit 0; jar and `Cli.class` present; three starters at 4.0.0 | | |
| C-02 | 38 tests green; S05-12 19 of 19 | | |
| C-03 | 19 tests green; `/lab/config` shows the defaults | | |
| C-04 | 26 tests green; S05-09 18 of 18 | | |
| C-05 | 68 run, 2 skipped, 0 failed; S05-05 20 of 20 | | |
| C-06 | 22 tests green; S05-07 16 of 16 | | |
| C-07 | 11 tests green; S05-03 15 of 15; no `other` | | |
| C-08 | 82 tests green three times; S05-03 green three times | | |
| C-09 | bash 3.2.x; no syntax error | | |
| C-10 | `UP` and `http_status=200` | | |
| C-11 | 2, 0, 0; modes 700, 600, 600 | | |
| C-12 | S05-09 and S05-12 green; 9 startup tests green | | |
| C-13 | 123 run, 2 skipped, 0 failed; S05-05 and S05-07 green three times | | |
| C-14 | `tests_run=479`, 0, 0, `skipped=2`; 61 report files | | |
| C-15 | 11 tests green; first line `HTTP/1.1 411`; S05-12 19 of 19 | | |
| C-16 | core mentions 0 and vendor imports 0; legacy mentions above 0; 3 tests green | | |
| C-17 | 33 tests green; S05-06 11 of 11 | | |
| C-18 | at most one forked test JVM; 0 failures | | |
| C-19 | 22 tests green; S05-12 and S05-03 green | | |
| C-20 | S05-11 17 of 17; no `"exists":false` | | |

### 5.2 Test run

| Item | PREDICTED | Actual |
|---|---|---|
| `tests_run` | 479 | |
| `failures` | 0 | |
| `errors` | 0 | |
| `skipped` | 2 (UpiNet contract) | |
| `maven_exit_status` | 0 | |
| `ArchitectureRulesTest` | 7 of 7 | |

### 5.3 Scenarios

| Scenario | Assertions | PREDICTED | Actual passed | Actual failed | REPORT ONLY (timings) |
|---|---|---|---|---|---|
| S05-01 | 11 | 11 pass | | | |
| S05-02 | 18 | 18 pass | | | |
| S05-03 | 15 | 15 pass | | | |
| S05-04 | 15 | 15 pass | | | |
| S05-05 | 20 | 20 pass | | | |
| S05-06 | 11 | 11 pass | | | |
| S05-07 | 16 | 16 pass | | | |
| S05-08 | 15 | 15 pass | | | |
| S05-09 | 18 | 18 pass | | | |
| S05-10 | 15 | 15 pass | | | |
| S05-11 | 17 | 17 pass | | | |
| S05-12 | 19 | 19 pass | | | |
| total | 190 | 190 pass | | | |
| `run-scenario.sh all` | n/a | `passed=12 failed=0 skipped=0 total=12` | | | |

## 6. Evidence log template

Copy this block once per session and once per failure. It is a template: everything below is empty on purpose. Paste text, not screenshots. Never paste a secret (`.run/webhook-secret`, `.run/admin-token`) or a full `.run/logs/app.log`; paste only the lines that matter and check them for secrets first.

### 6.1 Session header

| Field | Value |
|---|---|
| date and time (with time zone) | |
| person running the checks | |
| machine (model, chip, RAM) | |
| macOS version (`sw_vers`) | |
| JDK (`java -version`, vendor and build) | |
| Maven (`mvn -version`) | |
| bash (`bash --version \| head -1`) | |
| curl (`curl --version \| head -1`) | |
| other load on the machine during the run (browser, IDE, builds) | |
| port 20501 free before start (`lsof -nP -iTCP:20501 -sTCP:LISTEN`; PREDICTED: no output) | |
| folder state (a copy or the original; any edit made, for example the 4.0.3 pin of item 26) | |

### 6.2 One entry per check or scenario

| Field | Value |
|---|---|
| ID (C-nn or S05-nn or a test class) | |
| command exactly as typed | |
| PREDICTED (copy from section 5) | |
| actual outcome (PASS, FAIL, BLOCKED, SKIPPED) | |
| the relevant output lines (secrets removed) | |
| repeat count and results of the repeats (for C-08, C-13) | |
| REPORT ONLY timings, if any | |
| prediction wrong? why? | |

### 6.3 One entry per failure

| Field | Value |
|---|---|
| failing assertion line or test name | |
| exit status and the last lines of the output | |
| last lines of `.run/logs/app.log` (secrets removed) | |
| matching check ID (see the troubleshooting list in [09-SCENARIOS.md](09-SCENARIOS.md) section 14 for failures that are not design findings) | |
| classification: design finding, environment, timing, tool behaviour, documentation error | |
| related item in section 8 (a new number is appended, an existing number is never reused) | |
| fix proposed and by whom; re-run result | |

### 6.4 Deviations and decisions

| Date | Deviation from this document (for example a command changed, a bound raised) | Reason | Decided by |
|---|---|---|---|
| | | | |

## 7. Sign-off rules and markers

Markers (see [../../00-foundation/AGENTS.md](../../00-foundation/AGENTS.md) and [../../00-foundation/GENERATION_MANIFEST.md](../../00-foundation/GENERATION_MANIFEST.md)):

- `week-05/.executed` is the **owner's** marker. It is NEVER created by generation, by a reviewer, by a document author or by any tool. The owner creates it by hand, and only after the checks, tests and scenarios the owner claims have really passed on the Mac and the evidence is recorded in sections 5 and 6. Its absence is the truth today.
- `week-05/.static-review` means the tree was **statically reviewed only**: an independent, read-only review found no unresolved blocker. It does NOT mean anything was compiled or run, and it must never be read as "tested". It is not created from this document; the repository owner decides when it exists.
- A manifest or catalogue that prints a status uses these markers: neither marker present is "generated", `.static-review` alone is "statically reviewed", `.executed` is "executed". Execution, measured performance and learning mastery are separate statuses; `.executed` says nothing about performance numbers.

Rules for the person signing off:

1. Do not create `.executed` unless every check C-01 to C-20 is recorded PASS, or is recorded FAIL or BLOCKED with the reason and the owner has accepted that state in writing in section 6.4.
2. A SKIPPED scenario is never PASS. `skipped=2` in the test summary is the expected UpiNet skip (see [10-TESTING.md](10-TESTING.md) section 6) and is not a failure; any other skip is investigated.
3. A scenario that exits 2 (precondition missing) counts as FAIL in `run-scenario.sh all` (item 22 in section 8): rerun it individually with its precondition satisfied before recording a result.
4. A FIXED item in section 8 whose check failed goes back to OPEN, with the evidence.
5. Keep the original predictions next to the observations. Do not rewrite a prediction.
6. Update, after the run: the Result lines in section 4, the tables of section 5, the Status column of section 8, the status line of [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md) and the root [../../00-foundation/SCENARIO_COVERAGE.md](../../00-foundation/SCENARIO_COVERAGE.md).
7. No measurement from this laptop is a production number. Timings are REPORT ONLY.

| Role | Name | Date | Signature of results (initials) |
|---|---|---|---|
| Person who ran the checks | | | |
| Person who reviewed the results | | | |

Sign-off statement to complete after the run (leave blank until then): "C-01 .. C-20 recorded: ___ PASS, ___ FAIL, ___ BLOCKED; scenarios S05-01 .. S05-12 recorded: ___ PASS, ___ FAIL, ___ SKIPPED; tests: ___ run, ___ failed, ___ skipped; section 8 items changed: ____________________."

## 8. Known defects and limitations

27 numbered items: 26 OPEN and 1 FIXED. The numbers are stable: they are cited elsewhere as "17 section 8 item N" and must never be renumbered or reused; new items are only appended. The list below reproduces the list in `GENERATION_BRIEF.md` section 9 with the same numbers and statuses. Status values: OPEN (known, accepted for a teaching lab, not fixed), FIXED (found by static review and corrected; to be confirmed by running).

### 8.1 The list (items 1 to 27)

| # | Where | Finding | Status |
|---|---|---|---|
| 1 | whole project | State is in memory: a restart forgets payments, idempotency keys and event ids (ADR-001); no durability, no multi-instance idempotency | OPEN |
| 2 | providers | The vendors are in-process simulators with invented APIs: no network, no TLS, no vendor authentication, no real timeouts at the socket level; behaviours are keyed by fake instrument strings | OPEN |
| 3 | webhooks | One shared HMAC secret for all providers, no timestamp or replay window; replay defence is only the remembered event id, and that store is unbounded | OPEN |
| 4 | reconciliation | Reconciliation runs only when called (admin endpoint); there is no schedule, no backoff and no alert | OPEN |
| 5 | payment scope | One currency (INR), one capture per payment (no authorisation then capture, no chargebacks, no multi-currency, no fraud checks, no 3-D Secure) | OPEN |
| 6 | legacy engine | The legacy baseline is defective on purpose (no idempotency, timeout treated as failure, over-refund possible, blocking UPI poll); its defects are the lesson, not bugs to fix | OPEN |
| 7 | idempotency | The registry has no expiry and no size bound; keys live until restart | OPEN |
| 8 | timeouts | The timeout guard uses a virtual-thread-per-task executor with no bulkhead, so a slow provider can accumulate abandoned vendor calls (cancelled by interrupt, but not limited in number) | OPEN |
| 9 | refunds | Refunds are synchronous and only against an approved charge; a provider timeout on a refund is reported 502 and the refund is not recorded, so a refund that actually happened at the vendor is invisible until it is retried (the vendor dedupes by refundRef) | OPEN |
| 10 | admin | The reconciliation endpoint uses one shared token with a constant-time compare, no rotation, no per-operator identity, no rate limit | OPEN |
| 11 | observer | The event bus is synchronous: a slow listener slows the payment request; only failures (exceptions) are isolated | OPEN |
| 12 | lab endpoints | `/lab/**` has no token, only loopback and the lab flag; DNS rebinding is not mitigated and the lab POST endpoints can be triggered by a page the user visits while lab mode is on | OPEN |
| 13 | pattern showcase | The pattern density is for teaching: in a small real gateway several patterns (Builder, Template Method, a separate Factory) would be over-engineering; ADRs 003-010 say where each earns its place | OPEN |
| 14 | secrets | The webhook secret and the admin token are visible to the same OS user through `ps eww` (environment of the JVM) and `.run/` files mode 600; acceptable for a local lab only | OPEN |
| 15 | web layer | Container-level rejections (invalid request line, bad percent-encoding) use Boot's error body, not the contract body, and the MVC handler adds the extra codes `not_acceptable` and `request_error` | OPEN |
| 16 | reconciliation | `Reconciler.ledgerMismatches` reports a SUCCEEDED payment as a mismatch whenever the vendor answers anything but APPROVED, including UNKNOWN (vendor DOWN or SLOW), so a degraded vendor can produce a false mismatch line; no scenario depends on it | OPEN |
| 17 | reconciliation | A payment decided by a webhook between the status read and the resolve is counted in `stillUnknown` instead of `resolved` (cosmetic); a `provider_closed` answer from a shut-down guard executor would resolve a payment to FAILED `not_found_at_provider` (shutdown only) | OPEN |
| 18 | refunds | The per-payment refund lock is held across the provider refund call (brief-mandated, so two refunds of one payment queue); the charge path holds no lock across a provider call | OPEN |
| 19 | lab reset | `PaymentStore.clear()` and `PaymentService.reset()` are not atomic against in-flight requests; lab use only | OPEN |
| 20 | messages | The three refund error texts (`invalid_refund_amount`, `invalid_refund_state`, `refund_exceeds_captured`) exist twice, in `core/Errors` and as `Payment.MSG_*` in `domain/Payment`; identical today, violates "one message, one place" | OPEN |
| 21 | tests | `UpiNetAdapterContractTest` skips 2 of its 14 inherited contract tests with `assumeTrue` (the `timeout` and `late` keywords do not exist for UPI), so `test.sh` reports skipped=2; the 14 contract tests run 4 times, so the declared 115 provider tests execute as 157 | OPEN |
| 22 | scripts | `lib.sh need_cmd` exits 1 for a missing tool while the scenario convention says precondition missing is exit 2; `run-scenario.sh all` counts both as FAIL | OPEN |
| 23 | legacy engine | In-process UPI confirmations still call `facade.webhook` under the legacy engine, which answers 404 not_found and increments `webhooks.rejected` (cosmetic, lab only) | OPEN |
| 24 | web layer | `PaymentController` shape-checks the body (`invalid_request`) before the Idempotency-Key check, so a request with both a bad key and a bad body answers `invalid_request`; consistent with S05-12 | OPEN |
| 25 | provider | `ProviderFactory` leaks its executor if its constructor throws after the field initializer (failing-constructor tests only); `ProviderMetrics.reset()` can lose in-flight increments; packages `provider` and `provider.vendor` form a cycle that `ArchitectureRulesTest` allows | OPEN |
| 26 | build | Spring Boot 4.0.0 (pinned) was not available locally for verification (only 4.0.3 and 4.1.0 jars were present for library-name checks); if 4.0.0 does not resolve, pin 4.0.3 (check C-01) | OPEN |
| 27 | review fix | Static review fixes applied: S05-12 duplicate Content-Type header (415 case unreachable), S05-07 timeline timing measured as wall clock, S05-09 `webhooks.applied` polled, S05-02/04 EXIT trap resets lab state, `CliDispatchTest` help assertion, `CliGatewayTest` timeline timeout 800 ms, legacy payment id allocated after validation, legacy not_found message aligned with `ApiErrors`, `Locale.ROOT` in `PercentFee`/`VendorLedger`/contract-test helper, guard timeouts in provider tests raised | FIXED |

Count: items 1 to 26 are OPEN (26), item 27 is FIXED (1); total 27.

### 8.2 Observations from the documentation pass (not numbered defects)

These were found while the documents of this folder were written, by comparing the documents with the code and the brief. They are NOT part of the 27 items (the list above is reproduced exactly); the repository owner decides whether to append them as items 28 and later. In every case the documents describe the code as it is.

| Ref | Where | Observation |
|---|---|---|
| O-1 | `scenarios/S05-11.sh` against `src/test/java/com/senior/payplay/ArchitectureRulesTest.java` | the scenario asserts `tests_run` at least 1 (the brief's wording) while the class declares 7 tests, so the scenario would also pass if six tests were deleted; the exact number is in [10-TESTING.md](10-TESTING.md) |
| O-2 | `scenarios/S05-04.sh`, `S05-10.sh` | the brief words some assertions as "the audit trail has ..." (events such as `payment.failover`); the scenarios read the event bus counters instead, because the audit trail has no HTTP endpoint; the trail content is proved by `ListenersTest` and `ObserverAndResetTest` ([09-SCENARIOS.md](09-SCENARIOS.md) describes the difference) |
| O-3 | `ArchitectureRulesTest.java` (lines 96 to 99 for the scan, 139 to 175 for the rules) | only five dependency rules are enforced; `observer`, `idempotency`, `lab`, `legacy` and `config` are unrestricted as importers; the scan is textual, so a package name inside a string literal counts as a reference and a reference built by concatenation or reflection is invisible; the `provider` and `provider.vendor` cycle is allowed (item 25) |
| O-4 | `pom.xml` surefire configuration, `UpiNetAdapterContractTest` | item 21 gives the provider-group executions (157); the PREDICTED `test.sh` total derived from it is 479 executions with 2 skipped (437 - 14 + 56), not 437; the number that counts is the one printed by the run |
| O-5 | `src/test/java` helper names | there are two helpers named `Waits` (`support`, `core`) and two named `FakeProvider` (`core`, `provider`); deliberate per layer, but a search by name finds more than one |
| O-6 | documents against the manifest | the root manifest and catalogue are maintained outside `week-05`; this folder does not update them ([../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md) section "Spec section 7A.E: completion gates") |
| O-7 | merchant API (`api/PaymentController`) | no authentication on pay, refund and read; payment ids are sequential; safe only on the loopback bind (see [12-SECURITY.md](12-SECURITY.md)) |
| O-8 | `observer/AuditTrailListener`, `core/PaymentStore` | the audit trail, the payment list (no pagination), `orderLocks` and `refundLocks` grow without bound until a lab reset; the trail copies its list on every append, so a callback storm costs quadratic time per payment |
| O-9 | `core/Reconciler` | `ledgerMismatches` asks the provider about every settled payment on every run, one after another (O(history), long when a vendor is slow) and compares only whether money moved (not amounts, refunds or fees); at the default `min-age-ms` of 0 a vendor answer "no record" fails a payment at once, which a real vendor that is still processing could make wrong |
| O-10 | `core/WebhookProcessor` | the event id is remembered before the provider-mismatch and already-applied checks, so an `ignored` event burns its id and a retry answers `duplicate`; an unexpected runtime exception after that point would burn it without applying; the webhook carries no amount, so a signed event is trusted for the state change; an unknown provider is answered 404 before the signature check |
| O-11 | `domain/PaymentRequest` (Builder), amount range | the Builder has no production caller (only `PaymentRequestTest` and `PatternCatalog`); the pay path uses `PayCommand` and `core/RequestValidation`, and `ProviderCharge.builder()` is the Builder that really runs; the amount range 1..10000000 exists in three places (`PaymentRequest`, `RequestValidation`, the legacy engine) with no test tying them together |
| O-12 | `core/PaymentService`, `core/Reconciler`, `ArchitectureRulesTest` | dependency inversion is partial: both take the full `PaymentProvider` instead of `ChargePort`/`StatusPort`, `core` imports the concrete `provider.ProviderRegistry`, and no rule forbids `api` importing `config` |
| O-13 | `provider/decorator/ProviderMetrics`, `observer/PaymentEventBus`, `core/PaymentService` | `ProviderMetrics.record` discards the duration (no latency metric); `PaymentEventBus.publish` isolates only `RuntimeException`, an `Error` reaches the publisher; listeners run before `idempotency.complete`, so a slow listener delays a waiting duplicate; payment ids restart at 1 after a restart; `PaymentView.fee` keeps the first candidate's fee after a failover |
| O-14 | `scripts/`, `lab/` | `/lab/reset` keeps `requests.*` (only `/lab/stats/reset` clears them); `health.sh` prints the routing recorded in `.run/routing`, which a raw `curl POST /lab/config` does not update; `run-scenario.sh all` leaves the app stopped; `start.sh validate_providers` hard-codes the four provider names; `changecost` counts tokens by substring, so its numbers are indicative; `StartupChecks.isLoopback` accepts any `127.x.x.x`-shaped string |

### 8.3 Cross-reference: items to checks, scenarios and documents

| Items | Related checks | Related scenarios | Where described |
|---|---|---|---|
| 1, 7, 19 | C-08, C-14 | S05-03 | ADR-001, ADR-011, [10-TESTING.md](10-TESTING.md) |
| 2, 8, 21 | C-05, C-13, C-14 | S05-04, S05-05 | ADR-005, ADR-006, [10-TESTING.md](10-TESTING.md) section 6 |
| 3, 14 | C-04, C-11, C-12 | S05-09, S05-12 | ADR-014, ADR-016, [12-SECURITY.md](12-SECURITY.md) |
| 4, 16, 17 | C-13 | S05-05, S05-07 | ADR-012 |
| 5 | none | none | ADR-002 |
| 6, 23 | C-17 | S05-06 | ADR-015 |
| 9, 18 | C-08 | S05-08 | ADR-007, ADR-011 |
| 10 | C-12 | S05-05, S05-12 | ADR-012, ADR-016 |
| 11 | C-06 | S05-10 | ADR-008 |
| 12 | C-10, C-15 | S05-12 | ADR-016, [12-SECURITY.md](12-SECURITY.md) |
| 13, 25 | C-20 | S05-11 | ADR-003 to ADR-010 |
| 15, 24 | C-15, C-19 | S05-12 | [12-SECURITY.md](12-SECURITY.md) |
| 20 | none | none | `core/Errors`, `domain/Payment` |
| 22 | C-09 | `run-scenario.sh all` | [09-SCENARIOS.md](09-SCENARIOS.md) section 14 |
| 26 | C-01 | all | `pom.xml` |
| 27 | C-09, C-13 | S05-02, S05-04, S05-07, S05-09, S05-12 | section 2 of this document |
