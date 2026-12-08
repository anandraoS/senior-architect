# Week 07 OrderTown Modular Shop Lab: Verification, Checks and Known Defects

> **STATUS BANNER: GENERATED / NOT EXECUTED.**
> Nothing in Week 07 has been compiled, started, tested or run: not by the generator, not by the independent static reviewers, not by the authors of the documents. The code was written and reviewed by reading only. Every outcome below is a PREDICTION. Every table that would hold a measurement is BLANK and stays blank until the owner fills it from a real run on the Mac. Commands that depend on macOS, Maven resolution, ArchUnit 1.4.1, build-helper-maven-plugin 3.6.0 or Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3 behaviour are marked "verify on the Mac". No claim of success is made anywhere in this folder.
>
> Markers: `week-07/.executed` does NOT exist (it belongs to the owner, see section 7). `week-07/.static-review` is not created by this document (see section 7).

Related: [09-SCENARIOS.md](09-SCENARIOS.md) (the 12 scenarios, 713 fixed assertions), [10-TESTING.md](10-TESTING.md) (the 460 own declared tests and the two shared contract suites), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md), [08-RUNBOOK.md](08-RUNBOOK.md), [12-SECURITY.md](12-SECURITY.md), [../../00-foundation/AGENTS.md](../../00-foundation/AGENTS.md), [../../00-foundation/GENERATION_MANIFEST.md](../../00-foundation/GENERATION_MANIFEST.md), [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md).

Labels used in this document: PREDICTED (what the author expects, UNVERIFIED), ESTIMATE (a rough size), ILLUSTRATIVE (an example, not a measurement), ASSUMPTION (a premise), UNVERIFIED (not checked by running). "Result" lines and "Actual" columns are blank on purpose.

## Contents

1. What was generated
2. How the review was done
3. Execution order on the Mac
4. Checks C-01 to C-20
5. PREDICTED results (blank for actual)
6. Evidence log template
7. Sign-off rules and markers
8. Known defects and limitations (40 items, all OPEN) and the review-round summary

## 1. What was generated

OrderTown is a small online shop built TWICE from one HTTP contract, to compare a MODULAR MONOLITH (five modules with enforced boundaries, communication by explicit module APIs and domain events through an in-process bus) with a deliberately TIGHTLY COUPLED BASELINE (one synchronous call chain, shared repositories, cycles), plus a third process, `fulfilment-service`, into which the module `fulfilment` can be EXTRACTED behind the explicit interface `FulfilmentPort`. Stack: Java 21, Spring Boot 4.0.0 pinned (UNVERIFIED, check C-01), Spring MVC (`spring-boot-starter-webmvc`), `spring-boot-starter-actuator`, `spring-boot-starter-test`, Jackson 3 (`tools.jackson.*`), ArchUnit core library 1.4.1 (UNVERIFIED, check C-02; rules called from plain JUnit tests), `java.net.http.HttpClient` for the remote client, three independent Maven builds (no shared parent), no Mockito, no JPA, no Spring Data, no Spring Modulith (ADR-002). There is NO database, NO Docker, NO Compose and NO secret in this week: data ownership is shown by module-private in-memory stores (ADR-015). Ports, all `127.0.0.1`: 20701 modular app, 20702 baseline app, 20703 fulfilment service. It exists to show where a modular monolith puts its boundary (public root package versus `internal` package), how ArchUnit enforces it as a fitness function with violation probes, how events, idempotent consumers and a state machine keep the shop correct, and what extracting a module costs. It does not claim that the modular design is better, faster or simpler than the baseline: it states a PREDICTED direction, the criterion and when the prediction would be wrong.

### 1.1 Inventory (sizes read by listing the folder and counting lines, not by building)

| Part | Files | Lines | Notes |
|---|---|---|---|
| main Java, modular (`apps/modular/src/main/java`) | 70 | 5087 | root `OrderTownApplication`, `shared` (+ `shared.web`), `platform` (`bus`, `web`, `config`, `consistency`), five modules each with an API root package and `internal` (`internal.web`, and `internal.local`, `internal.remote` for fulfilment) |
| main Java, baseline | 37 | 2904 | packages `controller`, `service`, `repository`, `model`, `config` (technical layers, no module boundaries) |
| main Java, fulfilment service | 18 | 1331 | packages `api`, `domain`, `store`, `config` |
| test Java, modular | 47 | 6356 | 344 own `@Test` (32 `*PlainTest` classes, `HttpFulfilmentPortAdapterTest`, `ModuleBoundaryTest`, `ModuleBoundaryViolationProbeTest`, four Spring classes, `ArchitectureRules`, seven probe classes) |
| test Java, baseline | 16 | 1304 | 56 own `@Test` (12 `*PlainTest`, `BaselineContractTest`, `BaselineFlawTest`, `BaselineShapeTest`, `TangleFixture`) |
| test Java, fulfilment service | 9 | 1065 | 60 own `@Test` (5 `*PlainTest`, `LabModesTest`, `LabOffTest`, `ServiceContractTest`, `TestHttp`) |
| shared contract suites (`contract/src/test/java/.../contract`) | 4 | 1731 | `OrderTownContract` (60 `@Test`, run once in modular and once in baseline), `ShipmentContract` (20 `@Test`, run in the service), `ContractClient`, `Json`; compiled into the apps (check C-03) |
| resources | 3 | n/a | one `application.properties` per app |
| scripts (`scripts/`) | 10 | 1552 | `lib.sh`, `build.sh`, `start.sh`, `stop.sh`, `health.sh`, `test.sh`, `reset.sh`, `compare.sh`, `run-scenario.sh`, `tool.sh` (no database script exists) |
| scenarios (`scenarios/`) | 12 | 2295 | `S07-01.sh` .. `S07-12.sh`, 713 fixed assertions in total |
| tool | `tools/Coupling.java` | 683 | JDK only, single-file source program |
| build | three `apps/*/pom.xml` | 105 (modular), 104 (baseline), 97 (service) | Spring Boot parent 4.0.0 (pinned), the three starters, `archunit` 1.4.1 (test; modular and baseline), `build-helper-maven-plugin` 3.6.0, surefire `forkCount` 1 and `reuseForks` true |
| configuration | `env.example` | 14 | stored without the leading dot; holds only `OT_HEAP=256m` and no secret |
| repository hygiene | `.gitignore`, `.gitattributes` | n/a | |

Counts above are files and lines obtained by listing and counting on the generation machine; they are not build output. Test counts are `@Test` declarations read from the files (see [10-TESTING.md](10-TESTING.md)).

### 1.2 Documents

| File | Content |
|---|---|
| `README.md` | entry point |
| `GENERATION_BRIEF.md` | the authoring contract (design, 40 numbered defects, 20 check IDs) kept for reproducibility |
| `SCENARIO_COVERAGE.md` | the matrix of the spec's Week 07 scenarios and of every contract test group against scenarios, tests and checks |
| `docs/01-REQUIREMENTS.md` .. `docs/16-DAILY-LESSONS.md` | requirements, setup, architecture, concepts, notes, code walkthrough, configuration, runbook, scenarios, testing, performance, security, questions, cloud mapping, leadership, daily lessons |
| `docs/06a-SOURCE-LISTING-MAIN.md`, `06b-SOURCE-LISTING-TEST.md`, `06c-SOURCE-LISTING-SCRIPTS.md` | generated source listings (written by a tool, not by hand) |
| `docs/17-VERIFICATION.md` | this file |
| `docs/18-TECHNOLOGY-COMPARISONS.md` .. `docs/22-DECISION-DEFENSE.md` | comparisons, capacity planning, incidents and RCA, migration and evolution, decision defense |
| `docs/adr/README.md`, `ADR-001` .. `ADR-016` | 16 architecture decision records (exact names in the brief, section 9) |

Existence check, to run on the Mac (verify on the Mac; read-only):

```sh
cd week-07
ls docs/*.md | wc -l
ls docs/adr/*.md | wc -l
ls scripts/*.sh scenarios/*.sh | wc -l
find apps/modular/src/main/java apps/baseline/src/main/java apps/fulfilment-service/src/main/java -name '*.java' | wc -l
for a in modular baseline fulfilment-service; do find "apps/$a/src/test/java" -name '*.java' | wc -l; done
```

PREDICTED: the first count is 25 (the 22 numbered documents, `06-CODE-WALKTHROUGH.md` among them, plus the three generated source listings) or more if extras exist, the second is 17 (16 ADRs and `README.md`), the third is 22 (10 scripts and 12 scenarios), the fourth is 125 (70 + 37 + 18), and the test counts are 47, 16 and 9. If a count differs, a file is missing or was added; compare with the inventory above before judging.

### 1.3 The 12 scenarios

| ID | Title | Fixed assertions |
|---|---|---|
| S07-01 | The standard order gives the same result in the modular app and in the baseline | 50 |
| S07-02 | Invalid requests are refused the same way (39 cases on each app) and the lab guard holds | 294 |
| S07-03 | The inventory invariant: nothing reserved on a rejection, all or nothing, a race for the last unit has one winner | 54 |
| S07-04 | The order lifecycle: a shipped order cannot be cancelled, cancel twice, a cancel releases the stock | 52 |
| S07-05 | Module boundaries are enforced by tests; every violation probe is caught | 10 |
| S07-06 | A duplicate event does not duplicate the invoice, the shipment or the stock movement | 31 |
| S07-07 | A failing listener heals by redelivery in the modular app and leaves a stuck order in the baseline | 50 |
| S07-08 | A cancelled order ignores late events when the cancellation is seen first; the hazard of known defect 18 | 35 |
| S07-09 | Extracting fulfilment into a service changes nothing for the customer | 30 |
| S07-10 | A failing or slow service leaves the order INVOICED within a bound; redelivery ships it without a duplicate | 37 |
| S07-11 | Backward-compatible contract evolution: the tolerant reader | 17 |
| S07-12 | The Coupling tool measures the difference; startup refusals; lab off by default; the lab guard | 53 |
| total | | 713 |

### 1.4 What generation did NOT do

- It did not compile the code, resolve a dependency, start a JVM, run a test or a scenario, or open a port.
- It did not install anything, create `.run/`, `target/` or any marker.
- It did not measure anything. The only numbers that are not predictions are counts obtained by reading files (file counts, line counts, `@Test` counts, assertion counts).

## 2. How the review was done

Because nothing could be executed, correctness was checked by independent STATIC reviews. Each was a separate read-only pass over the generated tree (source, tests, scripts, scenarios, `pom.xml`s, configuration) against the design contract in `GENERATION_BRIEF.md`. They were read-only: nothing was run, built or installed. How many reviewers there were, the review rules they were given beyond this, the split of findings by reviewer and any finding that was rejected are not recorded in the inputs available to the authors of this document, so none of that is claimed here (UNVERIFIED).

What static review can find: contradictions between files (a test that asserts something the code does not do), wrong status codes or error codes against the contract table, a scenario assertion that cannot be reached, a shell construct that is not bash 3.2 compatible, a missing import, an unbalanced brace, a module-rule violation, an ArchUnit probe that cannot trigger its rule, an assertion that is true for the wrong reason.

What static review cannot find: whether Spring Boot 4.0.0 resolves, whether ArchUnit 1.4.1 accepts Java 21 class files and behaves as assumed on empty selections, whether Jackson 3 (`tools.jackson`), Spring 7 or Tomcat 11 behave as assumed (strict JSON reading, error mapping, `@LocalServerPort` and `@DynamicPropertySource` package names, the text of a startup refusal), whether Surefire counts inherited tests once per subclass, whether the JDK `HttpClient` timeouts fire as assumed, whether a race exists that a latch test would expose, whether macOS tools behave as the scripts expect. That is the purpose of the checks in section 4.

What the reviewers fixed (consolidated in section 8.3; the OPEN findings of the same round are items 19 to 26 of section 8.1):

| Area | Fix |
|---|---|
| modular `platform.config.StartupChecks` | it became a `BeanFactoryPostProcessor` (with `EnvironmentAware`): it reads `ordertown.fulfilment.mode`, the URL, both timeouts and `server.address` from the `Environment` BEFORE the first singleton exists. As a plain bean it would have been created after the billing and fulfilment beans, and with `ordertown.fulfilment.mode=bogus` the wiring of `FulfilmentSubscriber` would have failed first with a generic "no qualifying bean" error, so the refusal that names the property would never have been reached. The rules stay in the static method `check`, which is unit-tested without Spring |
| modular `fulfilment.internal.PortSelection` | a fourth bean method (`@ConditionalOnExpression`, active for every mode other than `in-process`, and not `remote`) throws `IllegalStateException` naming `ordertown.fulfilment.mode`, so an unknown mode yields a clear message and not a context without a `FulfilmentPort` |
| `BaselineShapeTest` | one asserted pair was wrong: `BillingService` does not import `OrderRepository` (a "must not depend" rule on that pair PASSES, so asserting that it is violated would fail); the test now asserts the pairs the baseline really has (`BillingService` to `OrderService` and to `OrderRecord`) and says why in a comment |
| `scenarios/S07-12.sh` header | the header text was corrected to match the script's assertion breakdown (9 + 12 + 13 + 19 = 53) and its cases; the exact earlier wording is not recorded in the inputs available (UNVERIFIED) |
| ArchUnit and Boot 4.0.0 | no fix is possible by reading: they stay UNVERIFIED and are checks C-02 and C-01 (items 7 and 9) |

Behaviour that the review round confirmed by reading the code and that the documents therefore describe from the code (all UNVERIFIED until run): the lab guard (flag first, then Host `127.0.0.1:<port>` or `localhost:<port>`, then the header `X-OrderTown-Lab: 1` on POST), the strict JSON reading with Jackson 3 (trailing tokens refused, duplicate keys refused, an integral quantity that fits an int), the remote client (connect timeout 500 ms, request timeout 2000 ms, tolerant reader, 64 KiB cap on the response body it accepts; the apps and the service themselves read request bodies up to 16 KiB), the baseline and the service using `InitializingBean` checks while the modular app uses the post-processor, and known defect 18 (out-of-order redelivery) pinned by `ModularBehaviourTest` and flagged by `/lab/consistency`.

A further, separate pass happened while the documents were written: the document authors read the code to describe it and recounted the tests and the assertions. Where documents and the brief or the instructions disagree, the document describes the code and the difference is listed in section 8.2 (not as numbered defects). In particular the own `@Test` counts agreed with the figures given to the authors (344, 56, 60, own total 460) but the stated total of executions with the contract suites, 580, is an arithmetic slip: the per-app figures 404 + 116 + 80 add up to 600. The corrected number is used everywhere.

Independence limits, stated plainly (ASSUMPTION): the reviewers and the generator worked from the same brief, so a misreading of the brief that all of them share would not be caught. A review is evidence of internal consistency, not of correctness.

## 3. Execution order on the Mac

ASSUMPTION: a Mac with a JDK 21 on the path used by the scripts (`require_java21` checks it), Maven 3.9 or later, `curl`, `bash` (the stock 3.2 is the target), `lsof`, internet access for the first Maven run, and ports 20701 to 20703 free. No Docker, no database, no `sudo`. Do not run the scripts as another user. Work in a copy of the folder if you want the original to stay pristine. The scripts target macOS and are not expected to work in Windows Git Bash (item 15). The path of the whole project contains a space in the author's tree: quote it.

Run the steps in order; stop at the first unexplained failure and record it in section 6 before continuing. Every command runs from `week-07` as `bash scripts/x.sh`.

| Step | Command | Verifies | Time ESTIMATE |
|---|---|---|---|
| 0 | `java -version`, `mvn -version`, `bash --version`, `curl --version`, `lsof -v` | tool versions for the evidence header | seconds |
| 1 | the existence check of section 1.2 | the tree is complete | seconds |
| 2 | `bash scripts/build.sh all` | C-01 (dependencies resolve), compilation of the main code of the three apps; `build.sh` skips test compilation (item 15) | a few minutes the first time (downloads) |
| 3 | `bash scripts/test.sh all` | C-02, C-03, C-05, C-08, C-17, C-18, C-19 (the surefire summary of section 5.2) | a few minutes |
| 4 | start the apps one by one: `bash scripts/start.sh --app modular --lab`, `bash scripts/start.sh --app baseline --lab`, `bash scripts/start.sh --app fulfilment --lab`; then `bash scripts/health.sh all` | C-04 | minutes |
| 5 | the checks that need running apps: C-16 (bind address) and the manual samples of [08-RUNBOOK.md](08-RUNBOOK.md) | loopback only | minutes |
| 6 | `bash scripts/stop.sh all`, then the scenarios in numeric order, each as `bash scripts/run-scenario.sh S07-NN`; S07-05 needs Maven only, S07-01 .. S07-04 and S07-07 need the modular and baseline jars, S07-06 and S07-08 the modular jar, S07-09 .. S07-11 the modular and service jars, S07-12 the modular and baseline jars. Each scenario starts and stops the apps it needs itself | 12 scenarios, see [09-SCENARIOS.md](09-SCENARIOS.md) | minutes each |
| 7 | `bash scripts/run-scenario.sh all` | the summary line `passed=N failed=M skipped=K total=12 assertions=A assertion_failures=B` (PREDICTED `passed=12 failed=0 skipped=0 total=12 assertions=713 assertion_failures=0`; it never builds or starts anything on its own account, item 15) | the sum of the above |
| 8 | `bash scripts/compare.sh --format table` | C-15 | seconds |
| 9 | repeat the timing- and concurrency-sensitive items three times: C-07 (the two parallel contract tests, S07-03) and C-13 (S07-10) | stability of the concurrency and timeout assertions | minutes |
| 10 | `bash scripts/stop.sh all` | clean end state | seconds |
| 11 | fill sections 5 and 6, then section 7 | the record | owner's time |

Rules while running:

- There is no secret anywhere in Week 07. Do not add one to `env.example`, a script or a log; the scripts read only `OT_HEAP` from `.env`.
- Scripts exit 2 for a missing precondition (for example a missing jar); `run-scenario.sh all` counts that as FAIL (item 15).
- A timing or concurrency failure is only a finding if it repeats on an idle machine.
- If step 2 fails because Spring Boot 4.0.0 cannot be resolved, change the parent version in the three `pom.xml` files to a version that resolves and record it (item 9); that edit is the owner's decision and is not part of generation.
- Stop all apps before running Maven tests only if you also want to free memory: the Spring tests use random ports and do not collide with 20701 .. 20703.

## 4. Checks C-01 to C-20

Each check has an ID that the rest of Week 07 uses (README, the other documents, `SCENARIO_COVERAGE.md`). The "Result" column is BLANK: write PASS, FAIL or SKIPPED with the date and a pointer into the evidence log of section 6, only after running the check. "PREDICTED" is what the author expects if the code behaves as read, not an outcome. All commands run from `week-07` unless another directory is stated, and every one is "verify on the Mac".

### 4.1 The checks

| ID | What is checked | How to verify | PREDICTED when it holds | Result |
|---|---|---|---|---|
| C-01 | Spring Boot 4.0.0 and the starters `spring-boot-starter-webmvc`, `-actuator`, `-test` resolve in the three poms | `bash scripts/build.sh all` (needs internet the first time). Look for "Could not find artifact" or "Non-resolvable parent POM" in the output | three jars exist under `apps/*/target/`; no resolution error. If it fails, see item 9 and section 3 step 2 | |
| C-02 | ArchUnit 1.4.1 resolves; the API names used (`ClassFileImporter`, `ImportOption.DoNotIncludeTests`, `slices`, `noClasses`, `classes`) exist; it reads Java 21 class files; its behaviour on empty selections is as assumed | `bash scripts/test.sh modular --tests 'ModuleBoundaryTest,ModuleBoundaryViolationProbeTest'` and `bash scripts/test.sh baseline --tests BaselineShapeTest`. A compile error names the missing method; "Unsupported class file major version" names a version problem; a rule that fails with "failed to check any classes" is the empty-selection behaviour (item 7) | `app=modular tests_run=40 failures=0 errors=0 skipped=0` (27 + 13) and `app=baseline tests_run=8 failures=0 errors=0 skipped=0` | |
| C-03 | `build-helper-maven-plugin` 3.6.0 adds the shared `contract/src/test/java` folder as a test source root of each app | `bash scripts/test.sh all --tests 'ModularContractTest,BaselineContractTest,ServiceContractTest'`, then `ls apps/modular/target/test-classes/com/senior/ordertown/contract` (the compiled `OrderTownContract` classes, folder name as in the source tree) | contract tests run: modular 60, baseline 60, fulfilment 20 (the abstract suites run through their three subclasses) | |
| C-04 | each app builds (`build.sh all`) and starts on its fixed port | `bash scripts/build.sh all`; then `bash scripts/start.sh --app modular --lab`, `--app baseline --lab`, `--app fulfilment --lab`; then `bash scripts/health.sh all`; `bash scripts/stop.sh all` | three lines `app=NAME port=P status=UP mode=... lab=true`, exit status 0; ports 20701, 20702, 20703 | |
| C-05 | the shared order contract passes on the modular app and on the baseline | `bash scripts/test.sh modular --tests ModularContractTest` and `bash scripts/test.sh baseline --tests BaselineContractTest` | `tests_run=60` each, 0 failures, 0 errors, 0 skipped. The two apps agree on every contract assertion (not on the id that follows a rejection, items 16 and 19, which no contract test asserts) | |
| C-06 | the standard order (2 x P1 for C-100) gives the pinned numbers: total 50000, tax 9000, invoice INV-000001 59000, shipment SHP-000001 / TRK-000001, final SHIPPED, stock on hand 3 reserved 0 available 3 | `bash scripts/run-scenario.sh S07-01` (it starts and stops the modular and baseline apps itself); the contract suite checks the same numbers (C-05) | `result=PASS`, 50 assertions, 0 failed | |
| C-07 | the order lifecycle and the inventory invariant: all or nothing on a rejection, nothing left reserved, a race for the last unit has exactly one winner, a shipped order cannot be cancelled, a cancel releases the stock | `bash scripts/run-scenario.sh S07-03` and `bash scripts/run-scenario.sh S07-04`; repeat S07-03 three times (section 3 step 9); the two parallel tests of the contract suite run under C-05 | S07-03 54 assertions, S07-04 52, 0 failed, same result on every repetition | |
| C-08 | the module rules pass on the production code and every violation probe is caught by the rule it targets | `bash scripts/test.sh modular --tests 'ModuleBoundaryTest,ModuleBoundaryViolationProbeTest'`; `bash scripts/run-scenario.sh S07-05` (needs Maven, no running app) | 27 rule tests and 13 probe tests pass; S07-05 has 10 assertions and passes. Seven probe classes exist (`BillingTouchesOrderingInternal`, `CatalogDependsOnOrdering`, `FulfilmentDependsOnBilling`, `InventoryDependsOnPlatform`, `OrderingApiLeaksInternal`, `OrderingUsesHttpClient`, `SharedKernelUsesSpring`) | |
| C-09 | a duplicate event does not duplicate the invoice, the shipment or the stock movement | `bash scripts/run-scenario.sh S07-06`; the idempotency unit tests run under C-17 | 31 assertions, 0 failed; after the redelivery the counts are still one invoice, one shipment, stock 3 | |
| C-10 | a failing listener, redelivery and eventual consistency: the modular app heals by redelivery, the baseline leaves a stuck order | `bash scripts/run-scenario.sh S07-07` | 50 assertions, 0 failed; the modular order goes CONFIRMED to SHIPPED after `/lab/redeliver-failed`, the baseline answers 500 `order_failed` and has no events | |
| C-11 | a cancelled order ignores late events when the cancellation is seen first; the hazard of known defect 18 is shown, not hidden | `bash scripts/run-scenario.sh S07-08`. Part B documents the hazard of item 18 and is expected to show the inconsistency that `/lab/consistency` reports | 35 assertions, 0 failed (Part B asserts the hazard, it does not fix it) | |
| C-12 | remote fulfilment gives the same customer result as in-process | `bash scripts/run-scenario.sh S07-09`; `bash scripts/test.sh modular --tests ModularRemoteModeTest` (Spring test with a fake service in the same JVM) | S07-09 30 assertions, 0 failed; `ModularRemoteModeTest` passes | |
| C-13 | remote failure gives a bounded wait, the order stays INVOICED, and a redelivery ships it without a duplicate shipment | `bash scripts/run-scenario.sh S07-10`; repeat three times (section 3 step 9). Timing is the risk: run on an idle machine | 37 assertions, 0 failed; the failed call returns within the 2000 ms request bound plus slack (ASSUMPTION about the slack, see the scenario text in [09-SCENARIOS.md](09-SCENARIOS.md)) | |
| C-14 | backward-compatible contract evolution: the tolerant reader | `bash scripts/run-scenario.sh S07-11`; `bash scripts/test.sh modular --tests HttpFulfilmentPortAdapterTest` | S07-11 17 assertions, 0 failed; `HttpFulfilmentPortAdapterTest` `tests_run=20` | |
| C-15 | the Coupling tool runs on JDK 21 and its output is plausible | `bash scripts/compare.sh --format table` and `bash scripts/run-scenario.sh S07-12`. Read the numbers: the baseline should show more `area_cycles` and more `cross_area_internal_refs` than the modular app, and the modular app none (PREDICTED direction only, derived from how the baseline is built; the tool counts main sources and its numbers are indicative, item 14) | the tool prints both columns without error; S07-12 53 assertions, 0 failed. No statement about speed, size or quality follows from the table | |
| C-16 | the lab guard and the loopback rules hold: flag first (404 `not_found`), Host check (403 `forbidden_host`), POST header `X-OrderTown-Lab: 1` (400 `lab_header_required`); each app binds `127.0.0.1` only; a non-loopback remote URL refuses to start | `bash scripts/run-scenario.sh S07-02` (guard cases) and `S07-12` (startup refusals, lab off by default); with the apps started in section 3 step 4 run `lsof -nP -iTCP:20701 -iTCP:20702 -iTCP:20703 -sTCP:LISTEN` | every listening socket shows `127.0.0.1:<port>`, none shows `*:<port>`; S07-02 294 assertions, S07-12 53, 0 failed | |
| C-17 | the plain tests run without Spring (no application context, no network) | `bash scripts/test.sh modular --tests '*PlainTest'`, then `baseline` and `fulfilment` the same way; the run needs no free port | `tests_run=245`, `40`, `48` (total 333) with 0 failures, 0 errors, 0 skipped; the run is fast because no context starts (ESTIMATE: seconds, not measured) | |
| C-18 | the baseline flaw is real and pinned | `bash scripts/test.sh baseline --tests 'BaselineFlawTest,BaselineShapeTest'` | the flaw tests pass because they assert the BAD behaviour; `BaselineShapeTest` `tests_run=8` asserts the tangle (cycles, shared repositories) exists. A FAIL here means the baseline stopped being tangled, which would invalidate the comparison | |
| C-19 | the recounted test counts and the skipped counts match the documents | the recount commands of [10-TESTING.md](10-TESTING.md); then `bash scripts/test.sh all` | `tests_run` 404 / 116 / 80, total 600, `skipped=0`. Compare the 460 own declared tests and the two contract suites 60 + 60 + 20 (executions: 404 = 344 + 60, 116 = 56 + 60, 80 = 60 + 20) | |
| C-20 | documentation spot check: the pattern-to-class tables name real classes | pick at least five rows from [04-CONCEPTS.md](04-CONCEPTS.md), [05-NOTES.md](05-NOTES.md) and [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md) and run `find apps -name 'ClassName.java'` for each; also open three links of this folder at random | every named class and path exists; a name that does not exist is a documentation defect to record in section 6 | |

### 4.2 Commands that need more than one line

C-01 and C-04, build and start, one app at a time:

```sh
cd week-07
bash scripts/build.sh all
bash scripts/start.sh --app modular --lab
bash scripts/start.sh --app baseline --lab
bash scripts/start.sh --app fulfilment --lab
bash scripts/health.sh all
bash scripts/stop.sh all
```

PREDICTED: `build.sh` ends without an error and prints the three jar paths; each `start.sh` prints `started app=<n> mode=<m> lab=true url=http://127.0.0.1:<port>`; `health.sh all` prints three lines with `status=UP` and exits 0. The lab flag is on only for this check: leave it off for everything else (item 5).

C-16, the guard by hand (the scenarios do the same with assertions). The modular app must be running with `--lab`:

```sh
cd week-07
curl -s -o /dev/null -w '%{http_code}\n' http://127.0.0.1:20701/lab/events
curl -s -o /dev/null -w '%{http_code}\n' -H 'Host: evil.example:20701' http://127.0.0.1:20701/lab/events
curl -s -o /dev/null -w '%{http_code}\n' -X POST http://127.0.0.1:20701/lab/reset
curl -s -o /dev/null -w '%{http_code}\n' -X POST -H 'X-OrderTown-Lab: 1' http://127.0.0.1:20701/lab/reset
```

PREDICTED: 200, 403, 400, 200 in that order (a GET needs no header; a wrong Host is refused first; a POST without the header is refused; a POST with the header is accepted). With the lab flag OFF every one of the four answers 404 `not_found`. If your shell sets a proxy, add `--noproxy '*'` to each `curl` (an assumption about the environment, not a code issue). The lab endpoints change state and exist only for this exercise; there is no secret involved.

C-16, the loopback start refusal (the application must exit, `start.sh` must exit 1, and `.run/modular.log` must name `ordertown.fulfilment.url`):

```sh
cd week-07
bash scripts/start.sh --app modular --fulfilment-mode remote --fulfilment-url http://example.org:20703
echo "exit status: $?"
bash scripts/stop.sh all
```

PREDICTED: exit status 1 and a log line from `StartupChecks` naming the property. Use a reserved name that does not resolve to your own machine; nothing is sent to it because the application refuses before it creates the client. `start.sh` itself refuses a mode other than `in-process` or `remote` before it starts anything, so an unknown mode cannot be tried through the script; the application-side refusal that names `ordertown.fulfilment.mode` (the fix of section 2) is covered by `StartupChecksPlainTest` and `PortSelectionPlainTest` and, if you want to see it live, by `java -jar apps/modular/target/ordertown-modular.jar --ordertown.fulfilment.mode=bogus --server.address=127.0.0.1 --server.port=20701` (PREDICTED: the JVM exits with a message naming the property; verify on the Mac; stop any app on port 20701 first).

C-19, the recount through the Coupling tool (cross-check of the `@Test` annotations, main code is not involved):

```sh
cd week-07
bash scripts/compare.sh --format flat | grep -E 'test_methods|tests_plain|tests_with_spring|test_files'
```

PREDICTED: `test_methods` 344 for the modular app and 56 for the baseline (own tests only; the contract folder is outside `src/test/java` of the app and is not counted by the tool).

### 4.3 What a FAIL means

| Check | If it fails, first look at |
|---|---|
| C-01, C-02, C-03 | the Maven output (a version that does not exist, a plugin that cannot be resolved, a Java 21 class-file problem); these three are about the environment, not about the design. Record the exact message in section 6 and decide with the owner (items 7, 8 and 9) |
| C-04 | `.run/<app>.log` (a port in use, a refusal from `StartupChecks`, a missing jar) |
| C-05, C-06, C-07 | the first failing assertion and the contract table in `GENERATION_BRIEF.md` section 3; a mismatch between the two apps is the interesting result, report it, do not edit the test to match |
| C-08 | if a PRODUCTION rule fails, a class crosses a boundary: read the violation text; if a PROBE fails to be caught, the rule is weaker than believed (item 7) |
| C-09 to C-14 | the scenario's own failure message and its section "when it fails" in [09-SCENARIOS.md](09-SCENARIOS.md); C-13 is timing sensitive, repeat on an idle machine before calling it a defect |
| C-15 | whether the tool ran at all (JDK 21 source launcher) before judging the numbers |
| C-16 | the exact status code and error code; a socket on `*` is a defect |
| C-17 | a plain test that starts Spring or a port is a classification mistake: rename or move it, then update [10-TESTING.md](10-TESTING.md) |
| C-18 | the baseline stopped being tangled: the comparison of the lab is void until it is restored |
| C-19, C-20 | the document is out of date: correct the document, not the expected number, and say so |

## 5. PREDICTED results (blank for actual)

Nothing was run. The predicted column comes from reading the code, the scripts and the scenarios. The Actual column is BLANK. If an actual value differs from the prediction, that difference is the finding: write it down, do not adjust the prediction.

### 5.1 Scenarios

| Scenario | PREDICTED result | PREDICTED assertions | Actual result | Actual assertions |
|---|---|---|---|---|
| S07-01 | PASS | 50 | | |
| S07-02 | PASS | 294 | | |
| S07-03 | PASS | 54 | | |
| S07-04 | PASS | 52 | | |
| S07-05 | PASS | 10 | | |
| S07-06 | PASS | 31 | | |
| S07-07 | PASS | 50 | | |
| S07-08 | PASS | 35 | | |
| S07-09 | PASS | 30 | | |
| S07-10 | PASS | 37 | | |
| S07-11 | PASS | 17 | | |
| S07-12 | PASS | 53 | | |
| `run-scenario.sh all` | `passed=12 failed=0 skipped=0 total=12 assertions=713 assertion_failures=0` | 713 | | |

PREDICTED, not promised: a first run on a new machine is likely to fail somewhere in C-01 to C-03 (dependency resolution and plugin behaviour are the least verified parts) before any scenario starts. That is the reason for the order in section 3. The prediction that all 12 pass assumes that those three checks pass and that the Spring 7, Tomcat 11 and Jackson 3 behaviours are as read in the code.

### 5.2 Test runs

| Command | PREDICTED summary line | Actual |
|---|---|---|
| `bash scripts/test.sh modular` | `app=modular tests_run=404 failures=0 errors=0 skipped=0` | |
| `bash scripts/test.sh baseline` | `app=baseline tests_run=116 failures=0 errors=0 skipped=0` | |
| `bash scripts/test.sh fulfilment` | `app=fulfilment tests_run=80 failures=0 errors=0 skipped=0` | |
| `bash scripts/test.sh all` | `total tests_run=600 failures=0 errors=0 skipped=0` | |
| `bash scripts/test.sh modular --tests '*PlainTest'` | `tests_run=245` | |
| `bash scripts/test.sh baseline --tests '*PlainTest'` | `tests_run=40` | |
| `bash scripts/test.sh fulfilment --tests '*PlainTest'` | `tests_run=48` | |

The 600 counts every contract method once per app that runs it (60 in the modular app, 60 in the baseline, 20 in the service) on top of the 460 own tests. If Surefire reports the inherited methods differently the totals change; the own counts do not (check C-19).

### 5.3 Coupling tool

BLANK on purpose. [10-TESTING.md](10-TESTING.md) and [09-SCENARIOS.md](09-SCENARIOS.md) give the keys. No number is predicted here because the tool measures this very code and a guessed number would be a made-up measurement. Paste the output of `bash scripts/compare.sh --format flat` into section 6 and state the date.

### 5.4 Million-user lab

Not applicable to Week 07 (it is not a listed week). The remote fulfilment mode adds a network call per shipment, so the PREDICTED direction is a longer path per order than in-process, with reasoning and no number; there is no throughput or latency claim between the modular app and the baseline anywhere. Any measurement table belongs to a later week and stays BLANK here.

## 6. Evidence log template

Fill this in during a real run on the Mac. Everything here is BLANK. Keep the raw output (terminal text, `.run/*.log`, Surefire summary) next to the filled copy; do not paste anything that holds a secret (Week 07 has none, and a log line that looks like one is a finding).

### 6.1 Run header

| Field | Value |
|---|---|
| Date and time of the run | |
| Machine (model, chip, RAM) | |
| macOS version | |
| `java -version` (must be 21) | |
| `mvn -version` | |
| `bash --version` (3.2 is the target) | |
| `curl --version`, `lsof -v` | |
| Maven repository state (cold download or warm) | |
| Network available during the first build | |
| Folder used (original or copy) | |
| Anything else running on ports 20701 to 20703 | |

### 6.2 Check results

| ID | Result (PASS, FAIL, SKIPPED) | Date | Evidence (file or pasted line) | Note |
|---|---|---|---|---|
| C-01 | | | | |
| C-02 | | | | |
| C-03 | | | | |
| C-04 | | | | |
| C-05 | | | | |
| C-06 | | | | |
| C-07 | | | | |
| C-08 | | | | |
| C-09 | | | | |
| C-10 | | | | |
| C-11 | | | | |
| C-12 | | | | |
| C-13 | | | | |
| C-14 | | | | |
| C-15 | | | | |
| C-16 | | | | |
| C-17 | | | | |
| C-18 | | | | |
| C-19 | | | | |
| C-20 | | | | |

### 6.3 Differences between prediction and actual

| Where (check, scenario or test) | PREDICTED | Actual | Probable cause | Decision (fix code, fix document, accept) |
|---|---|---|---|---|
| | | | | |

### 6.4 Repetitions of the timing- and concurrency-sensitive items

| Item | Run 1 | Run 2 | Run 3 | Machine idle (yes or no) |
|---|---|---|---|---|
| S07-03 (race for the last unit) | | | | |
| S07-10 (remote failure bound, elapsed ms of the failed order) | | | | |
| the two parallel contract tests (C-05) | | | | |

Write the elapsed milliseconds you actually saw, not a rounded success. A value close to the bound is a finding even when the assertion passes.

### 6.5 Coupling tool output (BLANK)

| Key | Modular | Baseline |
|---|---|---|
| `classes` | | |
| `area_edges` | | |
| `area_cycles` | | |
| `cross_area_internal_refs` | | |
| `test_methods` | | |
| `tests_plain` | | |
| `tests_with_spring` | | |

The keys are the ones the tool prints with `--format flat`. The numbers are indicative (item 14). A table of these numbers is the only place where "less coupled" is allowed to appear, and only as the measured count of the stated metric, never as "better".

## 7. Sign-off rules and markers

1. Nothing is "verified" until a human has run the check and written the result in section 6. A reviewer's reading is not a run, a green IDE is not a run of these scripts, and a PREDICTED value copied into a result column is a falsification.
2. A check is PASS only with evidence (the output line). A check that could not be run is SKIPPED with the reason, not PASS.
3. A FAIL is a finding, not an embarrassment. Record it in section 6.3, decide with the owner whether to fix the code, the test, the scenario or the document, and re-run the check. Never weaken an assertion to make a check pass without writing the reason next to the change.
4. Changing a PREDICTED column after the fact is forbidden. Add the actual value beside it.
5. The three checks C-01, C-02 and C-03 are environment checks; until they pass, no other result of this week means anything.
6. Security rules for the run: loopback only (C-16), lab flag off except while a check needs it, no secret anywhere, and never run the lab on a shared or public network.
7. Markers. `week-07/.executed` is created by the OWNER (and only the owner) after a real run, as a plain text file naming the date, the machine and the checks that passed. It does not exist now, and this document does not create it. `week-07/.static-review` is a marker of the generation process; this document does not create or change it. A marker file is a claim: do not create `.executed` for a partial run.
8. When the owner has a full run, the first line of this file may change from "GENERATED / NOT EXECUTED" to the owner's own wording, with the date and a link to the evidence. The authors of this document do not make that change.

## 8. Known defects and limitations

### 8.1 The numbered list (40 items, all OPEN)

The numbers are stable: new items are only appended. Status OPEN means "known, not fixed in Week 07" and is mostly deliberate (a lab simplification) or a limit of a tool; items 19 to 40 were found by the independent static reviews and by the documentation authors' reading of the code, and were left open on purpose, with a test, a document or a scenario that states them (items 27 to 40 are PREDICTED from reading and have no dedicated test). Items 7, 8 and 9 stay UNVERIFIED until C-02, C-03 and C-01 are run.

| # | Where | Finding | Status |
|---|---|---|---|
| 1 | whole project | The shop is tiny: five modules with a few classes each cost more structure than they save at this size; the lab shows the shape of a modular monolith, not that it is always better than a simple layered app | OPEN |
| 2 | persistence | All state is in-memory and volatile; there is no database, so "each module owns its data" is shown by module-private stores and not by schemas or transactions; a restart loses everything | OPEN |
| 3 | events | The event bus is in-process and synchronous: delivery is at-least-once only through the lab redelivery, there is no outbox, no persistence of undelivered events, and a crash between a state change and the publish loses the event | OPEN |
| 4 | consistency | The order, the invoice and the shipment are eventually consistent: a client can read `CONFIRMED` after a 201 when a downstream listener failed; stock is released only by events, so a failed `inventory` listener leaves stock reserved | OPEN |
| 5 | security | No authentication or authorisation on any endpoint; the lab guard (Host and custom header, loopback, flag) raises the bar against browser attacks but is not authentication | OPEN |
| 6 | architecture tests | ArchUnit checks static class-file dependencies only: reflection, Spring wiring by name, event payloads by string, and runtime proxies are invisible to it (the event types in the shared kernel are an allowed dependency of everyone) | OPEN |
| 7 | architecture tests | ArchUnit rules that judge the accessed side only see imported classes: a probe must import the production classes and the probe package; behaviour of ArchUnit 1.4.1 on empty selections is UNVERIFIED (C-02) | OPEN |
| 8 | build | The shared contract sources are compiled into each app through a build-helper plugin (UNVERIFIED, C-03): the builds are independent but the shared source folder is a coupling point | OPEN |
| 9 | build | Spring Boot 4.0.0 (pinned) could not be resolved or verified on the generation machine; Spring Modulith is not used because Modulith 2.x for Boot 4 could not be checked | OPEN |
| 10 | remote client | `HttpFulfilmentPort` has fixed bounded timeouts and no retry, no circuit breaker, no connection pool tuning; a retry happens only through lab redelivery | OPEN |
| 11 | extraction | The fulfilment service duplicates the shipment rules instead of sharing code (deliberate); drift is caught only by the shared contract tests and scenario S07-09 | OPEN |
| 12 | contract | `ShipmentContract` covers the service over HTTP; the in-process `LocalFulfilmentPort` is covered by its own plain tests, not by the same suite, so parity between the two implementations rests on S07-09 | OPEN |
| 13 | baseline | The baseline is deliberately flawed; its flaw tests pin behaviour that must never be copied; `BaselineShapeTest` asserts the tangle exists | OPEN |
| 14 | tools | The Coupling tool assigns areas by package or by class-name keywords and counts imports and word matches (after stripping comments and strings), so its numbers are indicative; a class named without a keyword is area `other` in the baseline | OPEN |
| 15 | scripts | The scripts target macOS (`ps -p`, `lsof`, `/dev/tcp`) and are not expected to work under Windows Git Bash; `build.sh` skips test compilation (`-Dmaven.test.skip=true`) so a broken test source cannot block the lab jars; `run-scenario.sh all` never starts anything itself | OPEN |
| 16 | ids | A rejected order (insufficient stock) may burn an order id; ids restart only on a lab reset; no contract test asserts the next id after a rejection | OPEN |
| 17 | concurrency | The in-process bus drains under one bus-wide lock and the inventory uses one lock: correct and simple, but every order is serialised; fine for a lab, wrong for load | OPEN |
| 18 | events | Redelivery is not causally ordered: `redeliver-failed` (and a manual redelivery) replays in event order PER SUBSCRIBER, so a subscriber that missed both `OrderConfirmed` and a later `OrderCancelled` handles the confirmation first and acts on a cancelled order (billing issues an invoice for a `CANCELLED` order). The consistency report detects it; a real system needs event versions or a per-order sequence check, an outbox with ordered delivery, or a compensating void | OPEN |
| 19 | ids | The modular app burns an order id when an order is rejected after the id was taken; the baseline does not: the two apps agree on every contract assertion but not on the id that follows a rejection (extends item 16) | OPEN |
| 20 | consistency | In `OrderService.place` a short window exists between the stock reservation and the storing of the order; `/lab/consistency` does not exclude that window, so a report taken during a concurrent order can show a transient mismatch | OPEN |
| 21 | fulfilment service | In `FAIL` mode the failure is applied inside the controller methods, so a request with a wrong HTTP method answers 405 and not the 503 of the other FAIL answers; no contract test covers it | OPEN |
| 22 | remote client | The remote client `HttpFulfilmentPort` caps the RESPONSE body at 64 KiB counted in characters after the body was read as a string (it bounds what is parsed, not what is read), and its request timeout bounds only the wait for the response headers, not a slow body; the REQUEST readers of the three apps are bounded at 16 KiB (`MAX_BODY_BYTES`, at most 16 KiB plus one byte are read) | OPEN |
| 23 | events | `BillingSubscriber` marks the event as processed before it publishes `InvoiceIssued`; a failure between the two leaves the invoice stored, the follow-up event unpublished, and a redelivery of the same event a no-op | OPEN |
| 24 | extraction | The in-process port is idempotent by `orderId` alone, while the extracted service answers 409 for a repeated `orderId` with different lines; the two implementations differ on that input and only S07-09 compares the common cases | OPEN |
| 25 | shared kernel | `shared.web.ApiJson` carries more helper methods than the pinned list in the brief (byte-array parsing, required array, field whitelist, body size limit, JSON media type check); they are framework code inside the otherwise framework-free shared kernel and exempted by rule MR4 | OPEN |
| 26 | errors | Protocol-level errors that never reach a controller (for example a malformed percent-encoding rejected by Tomcat) and a direct `GET /error` are answered by Boot's error controller in Boot's JSON shape, not in the three-field contract body; a 406 is mapped to status 406 with code `invalid_request`, which the contract does not define | OPEN |
| 27 | concurrency | `OrderService.cancel` decides the transition under the order store lock only and takes the bus lock only when it publishes: a concurrent cancel that guesses the sequential order id can win while the first request's event cascade runs, so billing and fulfilment may create an invoice and a shipment before they hear `OrderCancelled`; the consistency report flags the result (same shape as item 18, on a normal request); PREDICTED by reading, untested | OPEN |
| 28 | remote client | In `remote` mode `HttpFulfilmentPort.ship` runs inside the subscriber, i.e. under the bus-wide lock, so a slow or failing service delays every other order, cancel and consistency report for up to about 2.5 s per stuck delivery (ESTIMATE: 500 ms connect + 2000 ms request); a timeout is an unknown outcome (the service may still create the shipment), made safe only by the idempotent port; extends items 10 and 17; no scenario times a second concurrent order | OPEN |
| 29 | remote client | The client checks only that `shipmentId`, `orderId`, `carrier`, `trackingCode` and `status` are non-blank strings, not their values: a response with `status` other than `SHIPPED` would be recorded and followed by `OrderShipped` | OPEN |
| 30 | lab | `POST /lab/reset` on the modular app does not reset the extracted service (`LocalShipmentLedger` is not a bean in `remote` mode): after a one-sided reset a new ORD-000001 with other lines gets 409 `shipment_conflict` from the service, which the client treats as unavailable, so the order sticks at `INVOICED`; use `bash scripts/reset.sh all` | OPEN |
| 31 | events | `EventLog` keeps at most 1000 envelopes and drops the oldest: a FAILED delivery of a dropped event can no longer be redelivered and no counter records the loss (about 334 orders at 3 events each reach the cap, ESTIMATE) | OPEN |
| 32 | events | Failed deliveries are recorded by exception class name only and are never logged (the only logger in the modular main code is in `ApiExceptionHandler`): a remote service that is down, slow or answering a changed contract looks the same in `/lab/events` | OPEN |
| 33 | events | The bus catches `RuntimeException` only: a Java `Error` thrown by a subscriber escapes, and the queue of undelivered events is cleared when the drain loop is left; PREDICTED by reading, untested | OPEN |
| 34 | events | The processed-event-id sets in `OrderSubscriber`, `InventorySubscriber`, `InMemoryInvoiceStore` and `InMemoryShipmentStore` have no eviction; ids are marked processed before the effect in billing and in the fulfilment remember and cancel steps and after the effect elsewhere (item 23 is the billing case); `duplicateEventsIgnored` counts ignored deliveries, not distinct events, and mixes true duplicates with late or invalid events | OPEN |
| 35 | architecture tests | Only 10 of the 21 rule factories of `ArchitectureRules` have a violation probe: MR8 and one MR3 factory have none, MR1 and MR5 are probed for `ordering` only, MR3 is not probed for the shared kernel, and no rule forbids Spring annotations on API types (MR8 covers only `@RestController`); a lock-order rule (bus lock before module monitor) is protected by no test | OPEN |
| 36 | scripts | `scenarios/S07-05.sh` asserts minima (at least 8 and 7 test runs), not the declared 27 and 13, so deleting many tests would not fail it (only check C-19 compares exact counts); `scripts/test.sh APP --tests '*PlainTest'` skips the non-Spring tests that are not named `*PlainTest` (`ModuleBoundaryTest` 27, `ModuleBoundaryViolationProbeTest` 13, `HttpFulfilmentPortAdapterTest` 20, `BaselineShapeTest` 8) | OPEN |
| 37 | api | `POST /api/v1/orders` has no idempotency key (a client retry after an unknown outcome creates a second order); only `/lab/**` has the Host and header guard, so a DNS-rebinding page could reach the business endpoints, and `POST /api/v1/orders/{id}/cancel` (no body, no custom header) is a CSRF-simple request that a cross-site page could send (extends item 5) | OPEN |
| 38 | lab guard, startup | The three apps carry independent copies of the lab guard and of the startup checks that agree on status and `error` of each refusal but differ in detail (the baseline trims the header value, lower-cases Host and reads the flag once at filter creation; path normalisation is most thorough in the modular app; the guard requires the header only for `POST`; the modular check is a `BeanFactoryPostProcessor`, the others `InitializingBean`); kept aligned only by tests and S07-02/S07-12 | OPEN |
| 39 | remote client | There is no authenticity check of the fulfilment service: a local process that listens on port 20703 first would be trusted by `HttpFulfilmentPort` (port squatting); loopback-only narrows the exposure to local processes and does not remove it | OPEN |
| 40 | errors | The modular unknown-property error message echoes attacker-supplied text (a property name from the request body) back in the `message` field; the body is JSON with `Content-Type: application/json` and no markup is interpreted, and the echo is bounded only by the 16 KiB request cap | OPEN |

Sizes behind item 22 (read from the code, UNVERIFIED until run): the modular `ApiJson.MAX_BODY_BYTES`, the baseline `JsonSupport.MAX_BODY_BYTES` and the fulfilment service `StrictBodyReader.MAX_BODY_BYTES` are each 16 KiB and bound a REQUEST body (the readers take at most 16 KiB plus one byte). Only the remote client `HttpFulfilmentPort` has a 64 KiB cap (`MAX_BODY_CHARS`, counted in characters of the RESPONSE body after it was read as a string), so item 22 applies to the client half; the service half of the item is limited to the point that the request timeout of the client bounds only the wait for the response headers.

Where each item is tested or shown (a pointer, not a claim that it passes): items 3, 4, 7, 17, 18, 20 and 23 in [09-SCENARIOS.md](09-SCENARIOS.md) (S07-06 to S07-08) and in `ModularBehaviourTest`; items 6 and 7 in `ModuleBoundaryTest` and the probes ([10-TESTING.md](10-TESTING.md)); items 10, 11, 12, 21, 22 and 24 in S07-09, S07-10 and the service tests; items 13 in `BaselineFlawTest` and `BaselineShapeTest`; items 5 and 26 in S07-02 and S07-12; item 14 in S07-12 and the Coupling tool; items 16 and 19 in `OrderServicePlainTest`.

### 8.2 Observations and differences that are NOT numbered defects

These were found while the documents were written (by reading, nothing was run). They are not part of the brief's list of 26 and do not change its numbering. If the owner wants any of them tracked, they would be appended as items 27 onward by the owner or the next generation round, never inserted.

| Observation | Where | Why it matters | Status |
|---|---|---|---|
| The total of test executions with the contract suites is 600, not 580. The per-app figures given as input (404, 116, 80) add up to 600; the 580 was an arithmetic slip. The own declared counts (344, 56, 60, total 460) agree with the recount; the two contract suites sit once under `contract/` (60 + 20 = 80, so 540 distinct declared `@Test`) and are executed 60 + 60 + 20 = 140 times | [10-TESTING.md](10-TESTING.md) section 2 | the corrected number is used in every document; a document that still says 580 is wrong (check C-19) | noted |
| `ModuleBoundaryTest` has 27 test methods and `ModuleBoundaryViolationProbeTest` 13, but S07-05 asserts only a floor of 8 and 7 | [09-SCENARIOS.md](09-SCENARIOS.md) S07-05 | the scenario would still pass if many tests were deleted; the exact counts are only compared by check C-19 | noted |
| Rule MR8 (controllers live in `internal.web` or `platform.web`) has no violation probe; only a guard that its selection is non-empty | [10-TESTING.md](10-TESTING.md) section 8 | it is the one rule not proven to bite; a probe could be added | noted |
| Every number in the Coupling tool and in the S07-12 table is a measurement of this very code and is BLANK here; the PREDICTED direction is the only claim | section 5.3 | no "better" or "faster" is claimed | noted |
| The timing bounds of S07-10 (and the guard timeouts of some tests) are ASSUMPTIONS about a normal idle Mac | S07-10 | a loaded machine may fail a correct build; repeat three times (section 3 step 9) | noted |
| `OrderTownContract` compiles into the fulfilment service's test classes although only `ShipmentContract` runs there (ASSUMPTION: its imports resolve on the same starters) | [10-TESTING.md](10-TESTING.md) section 4 | a compile problem would show in C-03 | noted |
| The expected counts of the Surefire summary assume the standard behaviour that an abstract test class is run once per concrete subclass | [10-TESTING.md](10-TESTING.md) section 2 | if the behaviour differs, only the with-contract totals move | noted, UNVERIFIED |
| The project path of the author's tree contains a space | section 3 | quote the path in the shell | noted |

### 8.3 Review-round summary: what the independent static reviews fixed

These fixes are already in the generated files. They are listed so that a reader knows which risks were removed by reading and which remain. Nothing was executed to confirm any of them.

| # | Area | What was wrong (found by reading) | What was done | Where to look |
|---|---|---|---|---|
| R1 | modular `platform.config.StartupChecks` | As a plain bean it would be created after other beans, so an invalid `ordertown.fulfilment.mode` would fail first with a generic "no qualifying bean for FulfilmentPort" error and the refusal naming the property would never be reached | Made it a `BeanFactoryPostProcessor` (with `EnvironmentAware`) that validates mode, URL, both timeouts and `server.address` from the `Environment` before the first singleton exists; the rules stay in the static method `check`, unit-tested without Spring | `StartupChecksPlainTest`; S07-12 (refusals); C-16 |
| R2 | modular `fulfilment.internal.PortSelection` | An unknown mode value could yield a context with no `FulfilmentPort` bean | Added a fourth bean method active for every mode other than `in-process` and `remote`, which throws `IllegalStateException` naming `ordertown.fulfilment.mode` | `PortSelectionPlainTest` |
| R3 | `BaselineShapeTest` | An edge assertion was wrong: `BillingService` does not import `OrderRepository`, so a "must not depend" rule on that pair passes and asserting a violation would fail | The test now asserts the pairs the baseline really has (`BillingService` to `OrderService` and to `OrderRecord`) and a comment says why | `BaselineShapeTest` (8 tests); C-18 |
| R4 | `scenarios/S07-12.sh` | The header text did not match the script's assertion breakdown and cases | Header corrected to the breakdown 9 + 12 + 13 + 19 = 53 | `scenarios/S07-12.sh`; [09-SCENARIOS.md](09-SCENARIOS.md) |
| R5 | ArchUnit 1.4.1 | Whether the library resolves, runs on Java 21 class files and behaves as assumed on empty selections cannot be settled by reading | Not fixable here: kept as UNVERIFIED, check C-02, item 7; guard tests make an empty selection fail loudly instead of passing silently | C-02, C-08; item 7 |
| R6 | Spring Boot 4.0.0 | Whether the pinned version and its starters resolve, and the Spring 7, Tomcat 11 and Jackson 3 behaviours the code relies on, cannot be settled by reading | Not fixable here: kept as UNVERIFIED, check C-01, item 9 | C-01; item 9 |

Open points a reader should carry forward: the review rounds reduce the chance of a defect, they do not prove its absence; the first real run is expected to find something (PREDICTED, as for every generated week); items 18 and 23 are real design limits that a production system would have to close with an outbox and ordered delivery; and the "modular versus baseline" comparison remains a comparison of structure and measured coupling counts, not of speed, cost or quality.
