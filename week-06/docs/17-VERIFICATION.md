# Week 06 PocketBank Architecture Lab: Verification, Checks and Known Defects

> **STATUS BANNER: GENERATED / NOT EXECUTED.**
> Nothing in Week 06 has been compiled, started, tested or run: not by the generator, not by the six static reviewers, not by the authors of the documents. The code was written and reviewed by reading only. Every outcome below is a PREDICTION. Every table that would hold a measurement is BLANK and stays blank until the owner fills it from a real run on the Mac. Commands that depend on macOS, Docker, PostgreSQL 16, Maven resolution, ArchUnit 1.4.1 or Spring Boot 4 are marked "verify on the Mac". No claim of success is made anywhere in this folder.
>
> Markers: `week-06/.executed` does NOT exist (it belongs to the owner, see section 7). `week-06/.static-review` is not created by this document (see section 7).

Related: [09-SCENARIOS.md](09-SCENARIOS.md) (the 12 scenarios), [10-TESTING.md](10-TESTING.md) (the 497 own declared tests and the shared contract suite), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md), [08-RUNBOOK.md](08-RUNBOOK.md), [12-SECURITY.md](12-SECURITY.md), [../../00-foundation/AGENTS.md](../../00-foundation/AGENTS.md), [../../00-foundation/GENERATION_MANIFEST.md](../../00-foundation/GENERATION_MANIFEST.md), [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md).

Labels used in this document: PREDICTED (what the author expects, UNVERIFIED), ESTIMATE (a rough size), ILLUSTRATIVE (an example, not a measurement), ASSUMPTION (a premise), UNVERIFIED (not checked by running). "Result" lines and "Actual" columns are blank on purpose.

## Contents

1. What was generated
2. How the review was done
3. Execution order on the Mac
4. Checks C-01 to C-20
5. PREDICTED results (blank for actual)
6. Evidence log template
7. Sign-off rules and markers
8. Known defects and limitations (24 items, 23 OPEN, 1 FIXED)

## 1. What was generated

PocketBank is a small bank-transfer service built FOUR times from one use case, to compare layered, clean, hexagonal and onion architecture: Java 21, Spring Boot 4.0.0 pinned (UNVERIFIED, check C-01), Spring MVC, Jackson 3, `spring-boot-starter-jdbc` with the PostgreSQL driver, ArchUnit core library 1.4.1 (UNVERIFIED, check C-02), four independent Maven builds (no shared parent), PostgreSQL 16 in Docker Compose. Ports on 127.0.0.1: layered 20601, clean 20602, hexagonal 20603, onion 20604, PostgreSQL 20605 (Compose project `pocketbank-w06`). It exists to show where each style puts the dependency rule, the transaction boundary, the persistence adapter and the tests, with a shared black-box contract suite, ArchUnit rules with violation probes and a Compare tool, using idempotent transfer, rollback on an injected failure and persistence swap as the stories. It does not claim that one style is better or faster.

### 1.1 Inventory (sizes read by listing the folder, not by building)

| Part | Files | Lines | Notes |
|---|---|---|---|
| main Java, layered (`variants/layered/src/main/java`) | 46 | 2429 | packages: root, `config`, `model`, `repository`, `service`, `web` (6) |
| main Java, clean | 73 | 3460 | packages: root, `entity`, `usecase`, `adapter/web`, `adapter/persistence/jdbc`, `adapter/persistence/memory`, `framework/config` (7) |
| main Java, hexagonal | 59 | 3153 | packages: root, `domain`, `application/port/in`, `application/port/out`, `application/service`, `adapter/in/web`, `adapter/out/persistence/jdbc`, `adapter/out/persistence/memory`, `adapter/out/fault`, `bootstrap` (10) |
| main Java, onion | 69 | 3279 | packages: root, `core/model`, `core/repository`, `core/service`, `application`, `infrastructure/web`, `infrastructure/persistence/jdbc`, `infrastructure/persistence/memory`, `infrastructure/config` (9) |
| test Java, layered / clean / hexagonal / onion | 20 / 33 / 31 / 22 | 1545 / 2619 / 2399 / 2330 | 497 own `@Test` methods (92 / 161 / 132 / 112), each variant's `VariantContractTest`, `ArchitectureRules`, probe classes and helpers; details in [10-TESTING.md](10-TESTING.md) |
| shared contract suite (`contract/src/test/java/.../contract`) | 3 | 957 | `ContractSuite` (48 `@Test`), `ContractClient`, `Json`; compiled into each variant (check C-03) |
| resources | 8 | n/a | per variant `application.properties` and `db/schema.sql`; `db/init/10-roles-and-schemas.sh` for the container |
| scripts (`scripts/`) | 12 | 1683 | `lib.sh`, `build.sh`, `start.sh`, `stop.sh`, `health.sh`, `test.sh`, `db-up.sh`, `db-down.sh`, `reset.sh`, `compare.sh`, `run-scenario.sh`, `tool.sh` |
| scenarios (`scenarios/`) | 12 | 1508 | `S06-01.sh` .. `S06-12.sh`, 915 fixed assertions in total |
| tool | `tools/Compare.java` | 458 | JDK only, single-file source program |
| build | four `variants/*/pom.xml` | 113 each | Spring Boot parent 4.0.0 (pinned), `spring-boot-starter-webmvc`, `-jdbc`, `-actuator`, `-test`, `postgresql` (runtime), `archunit` 1.4.1 (test), `build-helper-maven-plugin` 3.6.0, surefire `forkCount` 1 and `reuseForks` true |
| infrastructure | `compose.yaml`, `env.example` | 58, 16 | Compose publishes `127.0.0.1:20605:5432` only; `env.example` is stored without the leading dot and holds names, ports and no secret |
| repository hygiene | `.gitignore`, `.gitattributes` | n/a | |

Counts above are files and lines obtained by listing and `wc`-style reading on the generation machine; they are not build output. Interfaces in main (ESTIMATE of the Compare key `ports_or_interfaces`): layered 1, clean 8, hexagonal 11, onion 7.

### 1.2 Documents

| File | Content |
|---|---|
| `README.md` | entry point |
| `GENERATION_BRIEF.md` | the authoring contract (design, 24 numbered defects, 20 check IDs) kept for reproducibility |
| `SCENARIO_COVERAGE.md` | requirement and scenario coverage, repo-wide scenario rules, scenario by architecture property, check and defect matrix |
| `docs/01-REQUIREMENTS.md` .. `docs/16-DAILY-LESSONS.md` | requirements, setup, architecture, concepts, notes, code walkthrough, configuration, runbook, scenarios, testing, performance, security, questions, cloud mapping, leadership, daily lessons |
| `docs/06a-SOURCE-LISTING-MAIN.md`, `06b-SOURCE-LISTING-TEST.md`, `06c-SOURCE-LISTING-SCRIPTS.md` | generated source listings (written by a tool, not by hand) |
| `docs/17-VERIFICATION.md` | this file |
| `docs/18-TECHNOLOGY-COMPARISONS.md` .. `docs/22-DECISION-DEFENSE.md` | comparisons, capacity planning, incidents and RCA, migration and evolution, decision defense |
| `docs/adr/README.md`, `ADR-001` .. `ADR-016` | 16 architecture decision records (exact names in the brief, section 7) |

Existence check, to run on the Mac (verify on the Mac; read-only):

```sh
cd week-06
ls docs/*.md | wc -l
ls docs/adr/*.md | wc -l
ls scripts/*.sh scenarios/*.sh | wc -l
for v in layered clean hexagonal onion; do find "variants/$v/src/main/java" -name '*.java' | wc -l; done
for v in layered clean hexagonal onion; do find "variants/$v/src/test/java" -name '*.java' | wc -l; done
```

PREDICTED: the first count is 25 (the 22 numbered documents, `06-CODE-WALKTHROUGH.md` among them, plus the three generated source listings) or more if extras exist, the second is 17 (16 ADRs and `README.md`), the third is 24, the main counts are 46, 73, 59, 69 and the test counts 20, 33, 31, 22. If a count differs, a file is missing or was added; compare with the inventory above before judging.

### 1.3 The 12 scenarios

| ID | Title | Fixed assertions |
|---|---|---|
| S06-01 | The standard transfer gives the same result in all four architectures | 58 |
| S06-02 | A failure in the middle of a transfer leaves no trace | 88 |
| S06-03 | Idempotency behaves identically in all four architectures | 55 |
| S06-04 | Invalid requests are refused the same way in all four architectures (34 rows x 4) | 419 |
| S06-05 | A real PostgreSQL transaction rolls back, in all four architectures | 72 |
| S06-06 | Swapping memory for PostgreSQL changes nothing for the caller (and layered refuses memory) | 15 |
| S06-07 | Twenty parallel transfers, in opposite directions, never lose money or deadlock | 56 |
| S06-08 | The architecture rules hold, and each rule is proven to catch a violation | 40 |
| S06-09 | The business rules run without Spring in clean, hexagonal and onion, and not in layered | 25 |
| S06-10 | Where does the transaction live? Each architecture answers differently, and says so | 30 |
| S06-11 | Misconfiguration is refused at startup, lab endpoints are off by default, and the server listens on loopback only | 40 |
| S06-12 | The full unit suite of every variant runs offline and reports what it skipped | 17 |
| total | | 915 |

### 1.4 What generation did NOT do

- It did not compile the code, resolve a dependency, start a JVM, run a test or a scenario, start Docker or PostgreSQL, or open a port.
- It did not install anything, create `.run/`, `target/` or any marker.
- It did not measure anything. The only numbers that are not predictions are counts obtained by reading files (file counts, line counts, `@Test` counts, assertion counts).

## 2. How the review was done

Because nothing could be executed, correctness was checked by **six independent static reviewers**. Each was a separate read-only pass over the generated tree (source, tests, scripts, scenarios, `pom.xml`s, `compose.yaml`, configuration) against the design contract in `GENERATION_BRIEF.md`. They were read-only: nothing was run, built or installed. The review rules the reviewers were given beyond this (for example whether they saw one another's findings), the split of findings by reviewer, the number of findings per reviewer and any finding that was rejected are not recorded in the inputs available to the authors of this document, so none of that is claimed here (UNVERIFIED).

What static review can find: contradictions between files (a test that asserts something the code does not do), wrong status codes or error codes against the contract table, a scenario assertion that cannot be reached, a shell construct that is not bash 3.2 compatible, a missing import, an unbalanced brace, a dependency-rule violation, an ArchUnit probe that cannot trigger its rule, a message that exists twice.

What static review cannot find: whether Spring Boot 4.0.0 resolves, whether ArchUnit 1.4.1 accepts Java 21 class files and behaves as assumed on empty layers, whether Jackson 3, Spring 7 or Tomcat 11 behave as assumed, whether Surefire counts a class-level skip as one test or as many, whether the Compose file and the psql 15+ features of the init script work, whether a race exists that a latch test would expose, whether macOS tools behave as the scripts expect. That is the purpose of the checks in section 4 and of the unverified list that follows them.

What the reviewers fixed (consolidated in section 8, item 24, status FIXED; the OPEN findings of the same round are items 15 to 23):

| Area | Fix |
|---|---|
| onion ArchUnit probes | they now import the accessed production classes as well as the probe (a layered or onion rule judges the accessed side, item 17) |
| hexagonal and onion transfer services | the idempotency key is re-checked after the account locks are taken, as clean and layered already did: a same-key duplicate that waited on the lock is a replay, not `insufficient_funds` |
| onion startup | the unknown-persistence refusal is ordered before bean creation with `@DependsOn` |
| `tools/Compare.java` | the `transactional_sites` format is `<uses>:<file>;<file>` or `0:none`, and comments, string literals and text blocks are stripped before counting |
| `contract/.../Json.java` | `num` and `bool` return a sentinel instead of throwing |
| `scenarios/S06-10.sh`, `S06-11.sh` | corrections (the Compare listing format; the refusal and lab-off cases) |
| clean transfer ids | `Locale.ROOT` in the id formatting |
| hexagonal `MemoryAdapterTest` | the audit reader got a `Thread.yield()` so the unfair global lock cannot starve the writers (a flaky test) |
| layered | a dead property was removed |
| `ContractSuite` | the lifecycle methods (`resetToFixture`, `disarmFailure`) were made `protected` |

A further, separate pass happened while the documents were written: the document authors read the code to describe it and recounted the tests. Where documents and the brief or the scripts disagree, the document describes the code and the difference is listed in section 8.2 (not as numbered defects). In particular the reviewers' own `@Test` recount contained arithmetic slips: hexagonal was reported as 122 (the files hold 132), onion as 124 (the files hold 112) and the own total as 499 (the files hold 497); layered 92 and clean 161 were right. The corrected numbers are used everywhere.

Independence limits, stated plainly (ASSUMPTION): the reviewers and the generator worked from the same brief, so a misreading of the brief that all of them share would not be caught. A review is evidence of internal consistency, not of correctness.

## 3. Execution order on the Mac

ASSUMPTION: a Mac with a JDK 21 on the path used by the scripts (`require_java21` checks it), Maven 3.9 or later, `curl`, `bash` (the stock 3.2 is the target), Docker with the `docker compose` v2 plugin, `lsof`, internet access for the first Maven run and the first image pull, and ports 20601 to 20605 free. Nothing here needs `sudo`. Do not run the scripts as another user. Work in a copy of the folder if you want the original to stay pristine. The scripts target macOS and are not expected to work in Windows Git Bash (item 21).

Run the steps in order; stop at the first unexplained failure and record it in section 6 before continuing. Every command runs from `week-06` as `bash scripts/x.sh`.

| Step | Command | Verifies | Time ESTIMATE |
|---|---|---|---|
| 0 | `java -version`, `mvn -version`, `bash --version`, `curl --version`, `docker --version`, `docker compose version` | tool versions for the evidence header | seconds |
| 1 | the existence check of section 1.2 | the tree is complete | seconds |
| 2 | `bash scripts/db-up.sh` | C-10 (PostgreSQL 16 on 20605, role and four schemas); creates `.run/db-password` and `.run/db-admin-password` (mode 600, never print them) | a minute the first time (image pull) |
| 3 | `bash scripts/build.sh all` | C-01 (dependencies resolve), C-03 (shared sources are picked up, partly), compilation of main code of all four variants; `build.sh` skips test compilation (item 21) | a few minutes the first time (downloads) |
| 4 | `bash scripts/test.sh all` (offline) | C-02, C-03, C-13, C-14, C-19 (offline reading), the surefire summary of section 5.2 | a few minutes |
| 5 | `bash scripts/test.sh all --with-db` (with all variants stopped) | C-05 (layered over jdbc), C-11 (jdbc adapter tests), C-19 (with-database reading) | a few minutes |
| 6 | `bash scripts/stop.sh all`, then start the variants one by one: `bash scripts/start.sh --variant layered --lab`, `bash scripts/start.sh --variant clean --lab`, `bash scripts/start.sh --variant hexagonal --lab`, `bash scripts/start.sh --variant onion --lab`; then `bash scripts/health.sh all` | C-04 (each variant starts on its port); C-18 (secrets) | minutes |
| 7 | the checks that need running variants: C-15, C-16, C-17, C-18 (section 4) | persistence swap, layered refusal, Compare, secrets | minutes |
| 8 | `bash scripts/stop.sh all`, then the scenarios in numeric order, each as `bash scripts/run-scenario.sh S06-NN`: S06-01 .. S06-07 and S06-10 need the database from step 2; S06-08, S06-09 and S06-12 need Maven; S06-11 needs the jars, `java`, `curl` and `lsof` or `netstat`. Each scenario starts and stops the variants it needs itself | 12 scenarios, see [09-SCENARIOS.md](09-SCENARIOS.md) | minutes each |
| 9 | `bash scripts/run-scenario.sh all` | the summary line `passed=N failed=M skipped=K total=12` (PREDICTED `passed=12 failed=0 skipped=0 total=12` with the database up, `passed=4 failed=8 skipped=0 total=12` without it; it never starts the database or a variant, item 21) | the sum of the above |
| 10 | repeat the timing- and concurrency-sensitive items three times: C-12 and C-05 | stability of the concurrency assertions | minutes |
| 11 | `bash scripts/stop.sh all`; `bash scripts/db-down.sh` (keeps the data volume; `--volumes` removes it) | clean end state | seconds |
| 12 | fill sections 5 and 6, then section 7 | the record | owner's time |

Rules while running:

- Never print, paste or commit `.run/db-password` or `.run/db-admin-password`, and never put a password on a command line. The checks below never do; if you improvise, read secrets from a file (`grep -F -f .run/db-password ...` takes the pattern from the file) and never `echo` them. The password reaches the JVM and Compose only through `PB_DB_PASSWORD`.
- Scripts exit 2 for a missing precondition (for example "start the database first"); `run-scenario.sh all` counts that as FAIL (item 21).
- Do not run `--with-db` tests while a variant runs on jdbc: the tests reset the variant's schema (section 8.2 observation 8).
- A timing or concurrency failure is only a finding if it repeats on an idle machine.
- If step 3 fails because Spring Boot 4.0.0 cannot be resolved, change the parent version in the four `pom.xml` files to a version that resolves (the generation machine's local repository listed 4.0.3 and 4.1.0 and not 4.0.0, UNVERIFIED) and record it (item 13); that edit is the owner's decision and is not part of generation.

## 4. Checks C-01 to C-20

Each check names one thing the generator could not verify by reading. The IDs are the ones defined in `GENERATION_BRIEF.md` section 6; they are stable and are cited from the scenarios, [09-SCENARIOS.md](09-SCENARIOS.md), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md) and [10-TESTING.md](10-TESTING.md). For each check: what it is, the command, the PREDICTED outcome (UNVERIFIED), the evidence to paste into section 6, and what a failure points at. "Result" is left blank. Every command is run from `week-06` and is marked "verify on the Mac". Test counts in the PREDICTED lines are the recounted `@Test` numbers of [10-TESTING.md](10-TESTING.md); the 48 shared contract tests count once per variant that runs them. `tests_run` assumes JUnit reports every inherited method once per subclass (standard behaviour, verify on the Mac).

Never paste the contents of `.run/db-password` or `.run/db-admin-password` as evidence, and never `echo` them.

### C-01 Boot 4.0.0 and the starters resolve in all four poms

- Concern: the pinned parent `spring-boot-starter-parent` 4.0.0 resolves, and the starters `spring-boot-starter-webmvc`, `spring-boot-starter-jdbc`, `spring-boot-starter-actuator` and `spring-boot-starter-test` exist under those names in each of the four poms (item 13).
- Command (verify on the Mac): `bash scripts/build.sh all`, then `ls -l variants/*/target/pocketbank-*.jar`, then `for v in layered clean hexagonal onion; do mvn -q -f "variants/$v/pom.xml" dependency:tree | grep 'spring-boot-starter'; done`.
- PREDICTED: `build.sh` exits 0 (it skips test compilation, item 21); four jars exist (`pocketbank-layered.jar`, `pocketbank-clean.jar`, `pocketbank-hexagonal.jar`, `pocketbank-onion.jar`); the tree of each variant lists the four starters at version 4.0.0.
- Evidence to paste: the last 10 lines of the build output, the `ls -l` output, the starter lines of one variant.
- If it fails: a "could not find artifact" or "non-resolvable parent" error means 4.0.0 or a starter name is wrong; pin a version that resolves in all four poms (item 13) and repeat. Every later check depends on this one.
- Result: ______

### C-02 ArchUnit 1.4.1 resolves, its API names exist and it runs on Java 21 class files

- Concern: the library `com.tngtech.archunit:archunit` 1.4.1 resolves, the names used here exist (`ClassFileImporter`, `layeredArchitecture`, `onionArchitecture`, `slices`, `noClasses`, `ImportOption.DoNotIncludeTests`) and the importer reads Java 21 class files; behaviour on empty layers is the open point of item 17.
- Command (verify on the Mac): `for v in layered clean hexagonal onion; do mvn -q -f "variants/$v/pom.xml" dependency:tree | grep archunit; done`, then `bash scripts/test.sh all -- -Dtest='Architecture*Test'`.
- PREDICTED: each tree lists `archunit:1.4.1` with scope test; the run prints `tests_run=12` (layered), `25` (clean), `26` (hexagonal), `11` (onion), total `tests_run=74 failures=0 errors=0 skipped=0`.
- Evidence to paste: the four `archunit` lines and the summary lines of the run.
- If it fails: a compile error in an `ArchitectureRules` or probe file points at an API name; an exception from the importer on a class file points at ArchUnit and Java 21; a failing guard test (`guardProductionClassesAreImported`, `somethingWasImported`, `everyRingOfTheProductionCodeIsPopulated`) means an empty import or an empty layer (item 17).
- Result: ______

### C-03 `build-helper-maven-plugin` adds the shared contract sources to each variant

- Concern: the plugin version 3.6.0 resolves and its `add-test-source` execution compiles `contract/src/test/java` into each variant's test classes (item 8).
- Command (verify on the Mac): `bash scripts/test.sh clean -- -Dtest=VariantContractTest`, then `ls variants/clean/target/test-classes/com/senior/pocketbank/contract/`.
- PREDICTED: `variant=clean tests_run=48 failures=0 errors=0 skipped=0`; the folder lists at least `ContractSuite.class`, `ContractClient.class` and `Json.class`.
- Evidence to paste: the summary line and the `ls` output.
- If it fails: `tests_run=0` means the sources were not added (a wrong relative path `${project.basedir}/../../contract/src/test/java` or the plugin did not bind); a compile error in `ContractSuite` points at the Jackson 3 package `tools.jackson.databind` missing from the test classpath.
- Result: ______

### C-04 each variant builds and starts on its port

- Concern: the four jars start with the documented ports and settings and answer health.
- Command (verify on the Mac): `bash scripts/db-up.sh`, `bash scripts/build.sh all`, then `bash scripts/start.sh --variant layered --lab`, `bash scripts/start.sh --variant clean --lab`, `bash scripts/start.sh --variant hexagonal --lab`, `bash scripts/start.sh --variant onion --lab`, then `bash scripts/health.sh all`.
- PREDICTED: each start prints `started variant=<v> persistence=<p> lab=true url=http://127.0.0.1:<port>` with `persistence=jdbc` for layered and `memory` for the others and ports 20601 .. 20604; `health.sh all` prints `app=UP` for each of the four lines and `database=listening port=20605` and exits 0.
- Evidence to paste: the four `started` lines and the health output.
- If it fails: read `.run/<variant>.log` (it holds no secret); a refusal message names the property or the password (S06-11 checks the same refusals from outside); a missing jar means step 3 of section 3 was skipped.
- Result: ______

### C-05 the shared contract suite passes on every variant

- Concern: the 48 black-box tests pass on layered (jdbc), clean, hexagonal and onion (memory).
- Command (verify on the Mac): offline `bash scripts/test.sh all -- -Dtest=VariantContractTest`; with the database and all variants stopped `bash scripts/test.sh all --with-db -- -Dtest=VariantContractTest`.
- PREDICTED: with the database each variant reports `tests_run=48 failures=0 errors=0 skipped=0`, total `tests_run=192`. Offline, layered is skipped (class guard on `PB_DB_PASSWORD`): reading A total `tests_run=145 skipped=1`, reading B total `tests_run=192 skipped=48` (item 15).
- Evidence to paste: the four summary lines and the total of each run.
- If it fails: the first failing test name locates the divergence (for example `everyErrorBodyHasExactlyStatusErrorMessageInOrder` points at an error-body shape; `checksRunInTheDocumentedOrder` at the order of validation; `twentyParallelOppositeTransfersKeepTheTotalAndBalance` at C-12). The suite does not run clean, hexagonal or onion on jdbc (section 8.2 observation 2).
- Result: ______

### C-06 the standard transfer gives 90000 and 110000 everywhere

- Concern: ACC-A 100000 to 90000, ACC-B 100000 to 110000, total 200000, transfer `TRF-000001`, one DEBIT and one CREDIT, audit balanced, in all four variants.
- Command (verify on the Mac; database up): `bash scripts/run-scenario.sh S06-01`.
- PREDICTED: 58 of 58 assertions pass, last line `scenario_result=PASS assertions=58 failed=0`; the four signatures are identical: `201|COMPLETED|10000|90000|110000|TRF-000001`.
- Evidence to paste: the summary lines and the four signature lines.
- If it fails: a variant that differs from the other three has implemented the rule differently, or its start failed (read `.run/<variant>.log`).
- Result: ______

### C-07 rollback on `AFTER_DEBIT` and `AFTER_CREDIT` (memory snapshot and real PostgreSQL)

- Concern: an injected failure leaves balances, transfer rows and ledger untouched, and a retry with the same key succeeds, both with the memory snapshot rollback and with a real database rollback.
- Command (verify on the Mac; database up): `bash scripts/run-scenario.sh S06-02`, then `bash scripts/run-scenario.sh S06-05`.
- PREDICTED: S06-02 88 of 88 and S06-05 72 of 72 assertions pass; every injected failure answers 500 `transfer_failed`. The next transfer id after a jdbc rollback is not asserted (item 18).
- Evidence to paste: both summary lines.
- If it fails: read the failing line; a balance not restored points at a transaction boundary that does not cover the second write (compare the `transactionPlacement` of the variant, S06-10).
- Result: ______

### C-08 idempotency parity

- Concern: the replay (200, stored body, `Idempotent-Replay: true`, no money moved) and the reuse (422 `idempotency_key_reused`) are identical across variants; a duplicate that waited on the account lock is a replay, not `insufficient_funds` (item 24).
- Command (verify on the Mac; database up): `bash scripts/run-scenario.sh S06-03`.
- PREDICTED: 55 of 55 assertions pass.
- Evidence to paste: the summary line.
- If it fails: a replay that moved money or a reuse that was accepted points at the fingerprint or the order of checks in that variant's transfer service.
- Result: ______

### C-09 error-body parity across variants

- Concern: every invalid request in the S06-04 table answers the same status and error code in all four variants and the error body has exactly `status`, `error`, `message` in that order.
- Command (verify on the Mac; database up): `bash scripts/run-scenario.sh S06-04`.
- PREDICTED: 419 of 419 assertions pass (34 rows on four variants plus the shared checks). Message texts differ between variants on purpose (item 6).
- Evidence to paste: the summary line and, if a row fails, the row.
- If it fails: a row that fails on one variant only points at that variant's exception handler or body reader; raw header rows (spaces, 65 characters) may have been rejected by the HTTP stack before the application (item 22).
- Result: ______

### C-10 PostgreSQL 16 starts via Compose on 20605 and the init script creates the role and four schemas

- Concern: `compose.yaml` and `db/init/10-roles-and-schemas.sh` work: the container becomes healthy, role `pocketbank_app` can log in, schemas `pb_layered`, `pb_clean`, `pb_hexagonal`, `pb_onion` exist (the psql 15+ features `\getenv` and `\if`, the volume and the stdin behaviour are unexecuted, item 21).
- Command (verify on the Mac): `bash scripts/db-up.sh`, then `docker compose -p pocketbank-w06 ps`, then `bash scripts/health.sh all` (its `database=` line is a TCP check only).
- PREDICTED: `db-up.sh` exits 0 and its last line begins `database ready: 127.0.0.1:20605 database pocketbank`; `ps` lists one healthy service published as `127.0.0.1:20605->5432`; the files `.run/db-password` and `.run/db-admin-password` exist with mode 600 (`ls -l .run`).
- Evidence to paste: the `database ready` line, the `ps` output, the `ls -l .run` modes (never the contents).
- If it fails: a port already used by something else is refused by the script; a login failure after deleting `.run/` by hand while keeping the volume means the init script did not rerun (remedy: `bash scripts/db-down.sh --volumes`, then `db-up.sh`); `\getenv` needs psql 15 or later (the image ships 16).
- Result: ______

### C-11 jdbc adapters pass the contract on a real database in all four variants

- Concern: the PostgreSQL adapters behave as the contract and as the memory adapters promise, with a real rollback, real row locks and the real unique constraint.
- Command (verify on the Mac; database up, all variants stopped): `bash scripts/test.sh all --with-db -- -Dtest=JdbcAdapterTest`, then `bash scripts/test.sh layered --with-db -- -Dtest='TransferServiceJdbcAdapterTest,VariantContractTest'`, then `bash scripts/run-scenario.sh S06-05` and `bash scripts/run-scenario.sh S06-06`.
- PREDICTED: the first run reports `tests_run=36 failures=0 errors=0 skipped=0` (layered 9, clean 6, hexagonal 12, onion 9); the second `tests_run=62` (14 + 48); S06-05 72 of 72 and S06-06 15 of 15. The Maven contract run covers jdbc for layered only: for clean, hexagonal and onion the "contract on jdbc" is the mini-flow signature of S06-06 and the adapter tests, not the 48 tests (section 8.2 observation 2).
- Evidence to paste: the summary lines and the two scenario result lines.
- If it fails: a `Connection refused` or an authentication error means the database or `.run/db-password` is not as C-10 left it; an error at context start for every test of a class is the item 15 failure mode.
- Result: ______

### C-12 concurrency: 20 parallel opposite transfers, no deadlock, `balanced`

- Concern: locks are taken in ascending id order, so opposite transfers neither deadlock nor lose money, in the memory adapters and on PostgreSQL.
- Command (verify on the Mac; database up): `bash scripts/run-scenario.sh S06-07`; then `bash scripts/test.sh all --with-db -- -Dtest='VariantContractTest,Memory*AdapterTest'` (the `*` and `,` are allowed by `test.sh`).
- PREDICTED: S06-07 56 of 56 assertions pass (no 5xx, `balanced` true, both balances 100000 after ten transfers each way of 1000); the Maven run reports `total tests_run=253 failures=0 errors=0 skipped=0` (192 contract tests plus 61 memory adapter tests: clean 23 in three classes, hexagonal 19 in `MemoryAdapterTest`, onion 19 in three classes; ESTIMATE-level, it depends on the selector matching exactly those classes).
- Evidence to paste: the S06-07 summary line and the summary of the Maven run.
- If it fails: a 5xx under concurrency is a deadlock or a lock-order difference; `balanced=false` or a final balance other than 100000 means money was created or lost; run it three times (section 3 step 10) before concluding.
- Result: ______

### C-13 every ArchUnit rule passes and every violation probe fails as intended

- Concern: the 33 architecture tests pass on the production classes and the 41 probe tests prove that each rule reports its probe.
- Command (verify on the Mac): `bash scripts/run-scenario.sh S06-08`.
- PREDICTED: 40 of 40 assertions pass; per variant `ArchitectureTest` runs 7, 10, 11, 5 tests (layered, clean, hexagonal, onion; total 33) and `ArchitectureViolationProbeTest` 5, 15, 15, 6 (total 41). The onion cycle rule `ringsFormNoCycle` has no probe (section 8.2 observation 4).
- Evidence to paste: the summary line and the per-class counts.
- If it fails: a failing `ArchitectureTest` names a real violation (a dependency that breaks the dependency rule); a failing probe test means the rule did not report the probe (a vacuous rule, an import that misses the accessed class, item 17) or ArchUnit's message differs from the assumption.
- Result: ______

### C-14 inner-ring tests run without Spring

- Concern: the `*PlainTest` classes need no Spring context, and Compare shows no Spring imports in the inner rings of clean, hexagonal and onion (layered's service ring carries Spring by design).
- Command (verify on the Mac): `bash scripts/test.sh all -- -Dtest='*PlainTest'`, then `bash scripts/compare.sh --format flat | grep -E 'inner_spring_imports|inner_jdbc_imports'`, then `bash scripts/run-scenario.sh S06-09`.
- PREDICTED: `tests_run` 57 (layered), 100 (clean), 75 (hexagonal), 68 (onion), total 300, failures 0; `inner_spring_imports` 10, 0, 0, 0 and `inner_jdbc_imports` 0 for all four (ESTIMATE: the layered figure is read from the import lines of its `service` and `model` packages); S06-09 25 of 25.
- Evidence to paste: the summary lines, the Compare lines, the S06-09 summary.
- If it fails: a non-zero Spring import in clean, hexagonal or onion is a finding about the inner ring (look at `ArchitectureTest` first); a plain test that fails to start a context means the class is not plain.
- Result: ______

### C-15 swapping `memory` and `jdbc` needs no change in any inner ring (clean, hexagonal, onion)

- Concern: the same inner ring runs over both adapters and gives the same mini-flow result; the choice is one property.
- Command (verify on the Mac; database up): `bash scripts/run-scenario.sh S06-06`.
- PREDICTED: 15 of 15 assertions pass; for clean, hexagonal and onion the signature `201:TRF-000001|200|422:idempotency_key_reused|422:insufficient_funds|500:transfer_failed|90000:110000|true:1:2|1` is identical on `memory` and on `jdbc`.
- Evidence to paste: the summary line and the signature lines.
- If it fails: a signature that differs between the two adapters is an adapter difference (ordering, rollback of the sequence, an error mapped differently); the transfer id after a rolled-back transfer differs by design (item 18) but the signature does not depend on it.
- Result: ______

### C-16 layered refuses `memory` with a clear startup error

- Concern: layered, by design, has no memory adapter and says so at startup.
- Command (verify on the Mac): `bash scripts/start.sh --variant layered --persistence memory` (the exit status is the gate); `bash scripts/test.sh layered -- -Dtest=StartupChecksPlainTest`.
- PREDICTED: `start.sh` exits with status 1 and one message beginning "layered supports only --persistence jdbc" before any JVM starts (the script refuses it; the Java `StartupChecks` rule behind it is the unit-tested half); the unit run reports `tests_run=10 failures=0 errors=0 skipped=0`. S06-06 and S06-11 check the same refusal.
- Evidence to paste: the message, the exit status (`echo $?`), the summary line.
- If it fails: a layered variant that starts on `memory` has lost its `StartupChecks` rule (`memoryPersistenceIsRefusedWithAClearMessage`).
- Result: ______

### C-17 the Compare tool runs on JDK 21 and its output is plausible

- Concern: `tools/Compare.java` (a single-file source program, JDK only) runs, and its numbers are plausible against the files. It counts text, so the numbers are indicative (item 14).
- Command (verify on the Mac): `bash scripts/compare.sh --format table`, and `bash scripts/compare.sh --format flat | grep transactional_sites`.
- PREDICTED (ESTIMATE; the recount is by reading, the tool may differ by a few):

| Key | layered | clean | hexagonal | onion |
|---|---|---|---|---|
| `main_files` | 46 | 73 | 59 | 69 |
| `main_lines` (raw lines) | 2429 | 3460 | 3153 | 3279 |
| `main_packages` | 6 | 7 | 10 | 9 |
| `inner_files` | 26 | 40 | 25 | 38 |
| `inner_spring_imports` | 10 | 0 | 0 | 0 |
| `inner_jdbc_imports` | 0 | 0 | 0 | 0 |
| `transactional_sites` (code lines using `@Transactional` or `TransactionTemplate`, then files) | 8 | 2 | 4 | 4 |
| `ports_or_interfaces` | 1 | 8 | 11 | 7 |
| `test_files` | 20 | 33 | 31 | 22 |
| `test_methods` | 92 | 161 | 132 | 112 |
| `tests_with_spring` | 4 | 3 | 3 | 4 |
| `tests_plain` | 16 | 30 | 28 | 18 |

  `framework_imports_total` is not predicted here (blank until run). The `transactional_sites` token has the form `<uses>:<file>;<file>` with paths relative to `src/main/java`, or `0:none`; the PREDICTED files are layered `service/TransferService.java`, clean `framework/config/SpringTransactionBoundary.java`, hexagonal `bootstrap/SpringTransactionExecutor.java`, onion `infrastructure/config/SpringUnitOfWork.java`, and the clean, hexagonal and onion listings contain only outer-ring files. The inner rings are layered `service`+`model`, clean `entity`+`usecase`, hexagonal `domain`+`application`, onion `core`+`application`.
- Evidence to paste: the table output.
- If it fails: a Java launch error means the source-launcher mode or the JDK version (needs 21); a value far from the PREDICTED one means the ring definition or the stripping rules differ from the assumption (read `tools/Compare.java`).
- Result: ______

### C-18 secrets: the database password only in the environment and `.run/db-password`

- Concern: the generated database password is never in argv, a URL, a log or a source file; the only places are `.run/db-password` (mode 600) and the environment `PB_DB_PASSWORD` of the processes that need it (ADR-014).
- Command (verify on the Mac; variants started by C-04 on jdbc, for example `bash scripts/start.sh --variant clean --persistence jdbc --lab`): `ls -l .run/db-password`; `ps -ww -o args= -p "$(cat .run/clean.pid)"`; `grep -rFl -f .run/db-password .run --exclude=db-password`; `grep -n 'password' variants/*/src/main/resources/application.properties`.
- PREDICTED: the file mode is `-rw-------`; the process arguments show `java -Xmx... -jar variants/clean/target/pocketbank-clean.jar --server.port=20602 --server.address=127.0.0.1 --pocketbank.persistence=jdbc --pocketbank.lab.enabled=true` and no password; the `grep -F -f` prints nothing (the pattern is read from the file, so no secret is on a command line); the properties files contain only the placeholder `${PB_DB_PASSWORD:}`.
- Evidence to paste: the `ls -l` line, the process arguments, the empty grep result (the exit status 1 is the expected one), the placeholder lines. Never paste the contents of `.run/`.
- If it fails: a match in a log file means a component printed the password (a refusal message, a connection string); the `StartupChecksPlainTest` classes assert that a refusal message never contains the password, but only for the message they build. The password is readable by the same OS user through the process environment and `docker inspect` (accepted for a local lab, ADR-014).
- Result: ______

### C-19 recounted test counts and skipped counts match the docs

- Concern: the declared counts of [10-TESTING.md](10-TESTING.md) match the files, and the surefire counts match one of the two predicted readings.
- Command (verify on the Mac): the grep recount of [10-TESTING.md](10-TESTING.md) section 11, then `bash scripts/test.sh all` (offline) and, with the variants stopped, `bash scripts/test.sh all --with-db`.
- PREDICTED: declared `@Test` counts 92, 161, 132, 112 (own total 497) and 48 in `ContractSuite`; offline reading A `total tests_run=597 failures=0 errors=0 skipped=6` or reading B `tests_run=689 failures=0 errors=0 skipped=98`; with the database `tests_run=689 skipped=0`. Per variant offline (A): layered 72 run 3 skipped, clean 204 and 1, hexagonal 169 and 1, onion 152 and 1; (B): layered 140 and 71, clean 209 and 6, hexagonal 180 and 12, onion 160 and 9.
- Evidence to paste: the five grep counts, the summary lines of both runs, and which reading (A or B) was observed together with the Surefire version.
- If it fails: a different declared count means a test class changed after the recount (update the documents, not the prediction column); a different offline reading than A or B points at an assumption about Surefire (item 15).
- Result: ______

### C-20 documentation spot check: architecture-to-class tables name real classes

- Concern: the class names in the architecture and code tables of the documents exist in the sources.
- Command (verify on the Mac; read-only): `for n in $(grep -ohE '`[A-Z][A-Za-z0-9]+`' docs/03-ARCHITECTURE.md docs/06-CODE-WALKTHROUGH.md | tr -d '`' | sort -u); do c=$(find variants contract tools -name "$n.java" | wc -l); [ "$c" -gt 0 ] || echo "no file named $n.java"; done`.
- PREDICTED: the output lists only words that are not project classes (HTTP verbs, JDK or library types such as `JdbcClient`, `ReentrantLock`, annotation names, Spring names); a project class name in the output is a documentation error.
- Evidence to paste: the full output, with a note for each non-project word.
- If it fails: fix the document (never the source) and record the correction in section 6.4.
- Result: ______

## 5. PREDICTED results (blank for actual)

Leave the "Actual" columns empty until the run. A prediction that turns out wrong is a lesson; do not edit the prediction column afterwards. Nothing in the PREDICTED columns is a measurement; no column compares the variants by speed.

### 5.1 Checks

| Check | PREDICTED | Actual | Date |
|---|---|---|---|
| C-01 | build exit 0; four jars; four starters at 4.0.0 in each tree | | |
| C-02 | `archunit` 1.4.1 in each tree; `Architecture*Test` 74 run (12, 25, 26, 11), 0 failed | | |
| C-03 | `tests_run=48` for `VariantContractTest` of clean; contract classes in `test-classes` | | |
| C-04 | four `started` lines; `health.sh all` four `app=UP`, `database=listening`, exit 0 | | |
| C-05 | with the database 192 run (48 x 4), 0 failed; offline A 145 run 1 skipped or B 192 run 48 skipped | | |
| C-06 | S06-01 58 of 58; signature `201\|COMPLETED\|10000\|90000\|110000\|TRF-000001` four times | | |
| C-07 | S06-02 88 of 88; S06-05 72 of 72 | | |
| C-08 | S06-03 55 of 55 | | |
| C-09 | S06-04 419 of 419 | | |
| C-10 | `database ready` line; one healthy service on `127.0.0.1:20605`; `.run` secret files mode 600 | | |
| C-11 | `JdbcAdapterTest` 36 run, 0 failed; layered `TransferServiceJdbcAdapterTest` and `VariantContractTest` 62 run; S06-05 72 of 72; S06-06 15 of 15 | | |
| C-12 | S06-07 56 of 56; Maven run 253 run, 0 failed; three repeats green | | |
| C-13 | S06-08 40 of 40; `ArchitectureTest` 33 and probe tests 41 | | |
| C-14 | `*PlainTest` 300 run (57, 100, 75, 68); `inner_spring_imports` 10, 0, 0, 0; S06-09 25 of 25 | | |
| C-15 | S06-06 15 of 15; identical memory and jdbc signatures for clean, hexagonal, onion | | |
| C-16 | `start.sh` exit 1 with "layered supports only --persistence jdbc"; `StartupChecksPlainTest` of layered 10 run | | |
| C-17 | the Compare table of section 5.4 within a few units of the PREDICTED values | | |
| C-18 | mode 600; no password in argv; empty `grep -F -f` result; placeholder only in the properties | | |
| C-19 | declared 92, 161, 132, 112, 48; offline A 597 and 6 or B 689 and 98; with database 689 and 0 | | |
| C-20 | only non-project words in the output | | |

### 5.2 Test run

| Item | PREDICTED | Actual |
|---|---|---|
| declared own `@Test` methods (layered, clean, hexagonal, onion, total) | 92, 161, 132, 112, 497 | |
| declared `ContractSuite` tests (run once per variant) | 48 | |
| offline `total tests_run` (reading A: a skipped class counts once) | 597 | |
| offline `total skipped` (reading A) | 6 | |
| offline `total tests_run` (reading B: every method of a skipped class counts) | 689 | |
| offline `total skipped` (reading B) | 98 | |
| offline per variant, reading A (run / skipped) | layered 72 / 3, clean 204 / 1, hexagonal 169 / 1, onion 152 / 1 | |
| offline per variant, reading B (run / skipped) | layered 140 / 71, clean 209 / 6, hexagonal 180 / 12, onion 160 / 9 | |
| with database `total tests_run` / `skipped` | 689 / 0 | |
| `failures`, `errors` (every run) | 0, 0 | |
| `maven_exit_status` (every variant) | 0 | |
| `Architecture*Test` per variant | 12, 25, 26, 11 (total 74) | |
| `*PlainTest` per variant | 57, 100, 75, 68 (total 300) | |
| observed Surefire version and observed skip reading | not predicted | |

### 5.3 Scenarios

| Scenario | Assertions | PREDICTED | Actual passed | Actual failed | REPORT ONLY (timings) |
|---|---|---|---|---|---|
| S06-01 | 58 | 58 pass | | | |
| S06-02 | 88 | 88 pass | | | |
| S06-03 | 55 | 55 pass | | | |
| S06-04 | 419 | 419 pass | | | |
| S06-05 | 72 | 72 pass | | | |
| S06-06 | 15 | 15 pass | | | |
| S06-07 | 56 | 56 pass | | | |
| S06-08 | 40 | 40 pass | | | |
| S06-09 | 25 | 25 pass | | | |
| S06-10 | 30 | 30 pass | | | |
| S06-11 | 40 | 40 pass | | | |
| S06-12 | 17 | 17 pass | | | |
| total | 915 | 915 pass | | | |
| `run-scenario.sh all`, database up | n/a | `passed=12 failed=0 skipped=0 total=12` | | | |
| `run-scenario.sh all`, no database | n/a | `passed=4 failed=8 skipped=0 total=12` (S06-08, S06-09, S06-11, S06-12 pass; the eight database scenarios exit 2) | | | |

### 5.4 Compare table (`bash scripts/compare.sh --format table`)

PREDICTED values are ESTIMATES read from the files; the tool counts text and import lines (item 14). Leave "Actual" blank until the run. This table reports structure, not a verdict: a larger count is not worse and a smaller count is not better; the criterion for any comparison is stated in [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md) (section "Spec section 7A.C") and in the notes document.

| Key | layered PREDICTED | layered Actual | clean PREDICTED | clean Actual | hexagonal PREDICTED | hexagonal Actual | onion PREDICTED | onion Actual |
|---|---|---|---|---|---|---|---|---|
| `main_files` | 46 | | 73 | | 59 | | 69 | |
| `main_lines` (raw) | 2429 | | 3460 | | 3153 | | 3279 | |
| `main_packages` | 6 | | 7 | | 10 | | 9 | |
| `inner_files` | 26 | | 40 | | 25 | | 38 | |
| `inner_spring_imports` | 10 | | 0 | | 0 | | 0 | |
| `inner_jdbc_imports` | 0 | | 0 | | 0 | | 0 | |
| `framework_imports_total` | not predicted | | not predicted | | not predicted | | not predicted | |
| `transactional_sites` (uses) | 8 | | 2 | | 4 | | 4 | |
| `transactional_sites` (files) | `service/TransferService.java` | | `framework/config/SpringTransactionBoundary.java` | | `bootstrap/SpringTransactionExecutor.java` | | `infrastructure/config/SpringUnitOfWork.java` | |
| `ports_or_interfaces` | 1 | | 8 | | 11 | | 7 | |
| `test_files` | 20 | | 33 | | 31 | | 22 | |
| `test_methods` | 92 | | 161 | | 132 | | 112 | |
| `tests_with_spring` | 4 | | 3 | | 3 | | 4 | |
| `tests_plain` | 16 | | 30 | | 28 | | 18 | |

`transactional_sites` is one token `<uses>:<file>;<file>` (or `0:none`): `<uses>` counts code lines using `@Transactional` or `TransactionTemplate` outside comments and string literals, then the files with paths relative to `src/main/java`. Each variant's PREDICTED listing has one file; if a run lists an inner-ring class, that is a finding (S06-10).

### 5.5 Placement and persistence report (from S06-10 and `GET /lab/info`)

| Variant | `transactionPlacement` PREDICTED (exact text) | Actual |
|---|---|---|
| layered | `declarative @Transactional on the service layer` | |
| clean | `use case calls the TransactionBoundary port (owned by the use-case ring)` | |
| hexagonal | `decorator on the input port, applied in the composition root` | |
| onion | `application service uses the UnitOfWork interface owned by the domain ring` | |

## 6. Evidence log template

Copy this block once per session and once per failure. It is a template: everything below is empty on purpose. Paste text, not screenshots. Never paste a secret (`.run/db-password`, `.run/db-admin-password`) or a whole `.run/<variant>.log`; paste only the lines that matter and check them for secrets first.

### 6.1 Session header

| Field | Value |
|---|---|
| date and time (with time zone) | |
| person running the checks | |
| machine (model, chip, RAM) | |
| macOS version (`sw_vers`) | |
| JDK (`java -version`, vendor and build) | |
| Maven (`mvn -version`) | |
| Docker and Compose (`docker --version`, `docker compose version`) | |
| PostgreSQL image (`docker compose -p pocketbank-w06 images`) | |
| bash (`bash --version \| head -1`) | |
| curl (`curl --version \| head -1`) | |
| Surefire version (from the Maven output) | |
| other load on the machine during the run (browser, IDE, builds) | |
| ports 20601 .. 20605 free before start (`lsof -nP -iTCP:20601-20605 -sTCP:LISTEN`; PREDICTED: no output) | |
| folder state (a copy or the original; any edit made, for example a Boot version pin of item 13) | |

### 6.2 One entry per check or scenario

| Field | Value |
|---|---|
| ID (C-nn or S06-nn or a test class) | |
| command exactly as typed | |
| PREDICTED (copy from section 5) | |
| actual outcome (PASS, FAIL, BLOCKED, SKIPPED) | |
| the relevant output lines (secrets removed) | |
| repeat count and results of the repeats (for C-05, C-12) | |
| REPORT ONLY timings, if any | |
| prediction wrong? why? | |

### 6.3 One entry per failure

| Field | Value |
|---|---|
| failing assertion line or test name | |
| exit status and the last lines of the output | |
| last lines of `.run/<variant>.log` (secrets removed) | |
| matching check ID (see the troubleshooting list in [09-SCENARIOS.md](09-SCENARIOS.md) heading "14. Running order, dependencies and summary" for failures that are not design findings) | |
| classification: design finding, environment, tool behaviour, documentation error | |
| related item in section 8 (a new number is appended, an existing number is never reused) | |
| fix proposed and by whom; re-run result | |

### 6.4 Deviations and decisions

| Date | Deviation from this document (for example a command changed, a version pinned) | Reason | Decided by |
|---|---|---|---|
| | | | |

## 7. Sign-off rules and markers

Markers (see [../../00-foundation/AGENTS.md](../../00-foundation/AGENTS.md) and [../../00-foundation/GENERATION_MANIFEST.md](../../00-foundation/GENERATION_MANIFEST.md)):

- `week-06/.executed` is the **user's** marker. It is NEVER created by generation, by a reviewer, by a document author or by any tool. The user creates it by hand, and only after the checks, tests and scenarios the user claims have really passed on the Mac and the evidence is recorded in sections 5 and 6. Its absence is the truth today.
- `week-06/.static-review` means the tree was **statically reviewed only**: an independent, read-only review found no unresolved blocker. It does NOT mean anything was compiled or run, and it must never be read as "tested". It is not created from this document; the repository owner decides when it exists.
- A manifest or catalogue that prints a status uses these markers: neither marker present is "generated", `.static-review` alone is "statically reviewed", `.executed` is "executed". Execution, measured performance and learning mastery are separate statuses; `.executed` says nothing about performance numbers.

Rules for the person signing off:

1. Do not create `.executed` unless every check C-01 to C-20 is recorded PASS, or is recorded FAIL or BLOCKED with the reason and the user has accepted that state in writing in section 6.4.
2. A SKIPPED scenario is never PASS, and a skipped TEST is not a pass of that test. The offline `skipped` count is expected to be positive (6 or 98 depending on the Surefire reading, section 5.2) and is not a failure; any skip beyond the six database classes is investigated.
3. A scenario that exits 2 (precondition missing) counts as FAIL in `run-scenario.sh all` (item 21): rerun it individually with its precondition satisfied (the database up, the jars built) before recording a result.
4. A FIXED item in section 8 whose check failed goes back to OPEN, with the evidence.
5. Keep the original predictions next to the observations. Do not rewrite a prediction. Recount differences go in section 8.2, not into the prediction column.
6. Update, after the run: the Result lines in section 4, the tables of section 5, the Status column of section 8, the status line of [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md) and the root [../../00-foundation/SCENARIO_COVERAGE.md](../../00-foundation/SCENARIO_COVERAGE.md).
7. No measurement from this laptop is a production number, and no measurement here ranks the architectures by speed. Timings are REPORT ONLY.
8. Never record a password, a token or the contents of `.run/` as evidence.

| Role | Name | Date | Signature of results (initials) |
|---|---|---|---|
| Person who ran the checks | | | |
| Person who reviewed the results | | | |

Sign-off statement to complete after the run (leave blank until then): "C-01 .. C-20 recorded: ___ PASS, ___ FAIL, ___ BLOCKED; scenarios S06-01 .. S06-12 recorded: ___ PASS, ___ FAIL, ___ SKIPPED; tests: ___ run, ___ failed, ___ skipped (Surefire skip reading ___); section 8 items changed: ____________________."

## 8. Known defects and limitations

24 numbered items: 23 OPEN and 1 FIXED. The numbers are stable: they are cited elsewhere as "17 section 8 item N" and must never be renumbered or reused; new items are only appended. The list below reproduces the list in `GENERATION_BRIEF.md` section 9 with the same numbers, wording and statuses. Status values: OPEN (known, accepted for a teaching lab, not fixed), FIXED (found by static review and corrected; to be confirmed by running).

### 8.1 The list (items 1 to 24)

| # | Where | Finding | Status |
|---|---|---|---|
| 1 | whole project | The four variants are small by design: the structural differences are real, but at this size the extra layers cost more than they give; the lab shows the shape of each style, not that one is best | OPEN |
| 2 | persistence | `memory` is volatile and single-process; its snapshot rollback copies all state under one global lock (O(state) per transfer), fine for a lab, wrong for load | OPEN |
| 3 | layered | The layered variant has no memory adapter and its service cannot run without a `JdbcClient`; its rules are only exercised against PostgreSQL or through the plain helpers (this is the finding, not a bug, ADR-003) | OPEN |
| 4 | idempotency | Idempotency keys and request hashes live with the transfer row/map: no expiry, no size bound, no scoping by caller | OPEN |
| 5 | security | No authentication or authorisation on the API: anyone who reaches 127.0.0.1 can move money between the fixture accounts; lab endpoints have no token (loopback and flag only) | OPEN |
| 6 | contract | Message texts differ between variants on purpose; only status and error code are contractual | OPEN |
| 7 | architecture tests | ArchUnit checks static class-file dependencies only: reflection, Spring wiring by name, SQL text, and runtime proxies are invisible to it | OPEN |
| 8 | build | The shared contract sources are compiled into each variant through a build-helper plugin (UNVERIFIED, C-03): the four builds are independent but the shared source folder is a coupling point | OPEN |
| 9 | DB | One PostgreSQL instance hosts four schemas; this is not four independent databases, and a schema-level mistake in one variant's SQL is possible (`currentSchema` URL parameter) | OPEN |
| 10 | transactions | Isolation level is PostgreSQL's default (READ COMMITTED) with row locks ordered by id; the variants do not retry serialization failures (Week 03 covers that) | OPEN |
| 11 | domain model | Money is a bare `long`; in clean, hexagonal and onion the model is richer than in layered but still thin (no currency, no value objects beyond what is needed) | OPEN |
| 12 | ledger | The ledger is not protected against updates at database level in this week (Week 03 has the immutability trigger); `balanced` detects tampering only after the fact | OPEN |
| 13 | build | Spring Boot 4.0.0 (pinned) could not be resolved or verified on the generation machine; only the library names were checked against local 4.0.3 jars if present (C-01) | OPEN |
| 14 | tools | The Compare tool counts by text and import lines (after stripping comments, string literals and text blocks), so its numbers are indicative; `main_lines` uses raw lines | OPEN |
| 15 | tests | The database-backed test classes (`VariantContractTest` of layered, every `JdbcAdapterTest`, layered `TransferServiceJdbcAdapterTest`) are guarded only by the environment variable `PB_DB_PASSWORD`: when it is set but no database answers on 127.0.0.1:20605 they fail at context start instead of skipping; surefire reports a class-level skip as one skipped container (or per method, depending on its version), so the skipped numbers of `test.sh` and S06-12 are not predictable (a TCP-check `ExecutionCondition` would fix the first part) | OPEN |
| 16 | clean variant | `TransferMoney.execute(TransferRequest, TransferOutputBoundary)` returns void and takes the presenter per call, instead of the brief 4.2 wording `TransferResponse execute(TransferRequest)`: the output boundary is the way the result leaves the use case (documented in the interface Javadoc and ADR-004) | OPEN |
| 17 | architecture tests | ArchUnit rules that judge the ACCESSED side (`layeredArchitecture`, `onionArchitecture`) only see imported classes: a probe must import both the violating class and the accessed production class (the onion probes were fixed for this); behaviour of ArchUnit 1.4.1 on empty layers or an empty `that()` selection is UNVERIFIED (C-02) | OPEN |
| 18 | jdbc | Transfer ids can have gaps after a rolled-back transfer on jdbc (a PostgreSQL sequence is not transactional) while the memory adapter restores its sequence from the snapshot, so ids after a rollback differ between persistence modes; the contract suite never asserts the next id after a rollback | OPEN |
| 19 | audit | `GET /audit/summary` is exact only while no transfer is running: layered, hexagonal and onion read it in a read-only REPEATABLE READ transaction (memory: under the global lock), clean reads inside one unit at READ COMMITTED on jdbc; a transfer committing mid-read could make `balanced` flicker in clean | OPEN |
| 20 | parity | Differences the contract does not test: layered adds a `Location` header on 201; hexagonal answers `invalid_request` for other framework 4xx statuses (406, 413) where layered, clean and onion answer `not_acceptable`/`request_error`; unexpected errors on POST /transfers are mapped by a URI check in hexagonal and in the controller or presenter elsewhere (same 500 `transfer_failed`); with a failure armed a replay returns before the injection point | OPEN |
| 21 | scripts | `build.sh` skips test compilation (`-Dmaven.test.skip=true`, not `-DskipTests`) so a broken test source cannot block the lab jars; `run-scenario.sh all` never starts a variant or the database and counts exit 2 as FAIL, so the DB scenarios fail without `db-up.sh`; the scripts target macOS (`ps -p`, `lsof`, `/dev/tcp`) and are not expected to work under Windows Git Bash; the psql 15+ features (`\getenv`, `\if`) of the init script and the Compose volume and stdin behaviour are unexecuted (C-10) | OPEN |
| 22 | scenarios | S06-11 only greps the startup output for the words "persistence" and "password" (the exit status is the real gate); S06-08, S06-09 and S06-12 assert conservative MINIMUM test counts, not exact counts; S06-04 sends raw header values (spaces, 65 characters) that an HTTP stack could reject before the application sees them | OPEN |
| 23 | layered | Layered needs PostgreSQL for the contract run and for S06-01..07 and S06-10 (it has no memory adapter by design, ADR-003), so the main scenarios are not runnable without `bash scripts/db-up.sh` | OPEN |
| 24 | review fix | Static review fixes applied: onion ArchUnit probes import the accessed production classes; hexagonal and onion re-check the idempotency key after taking the account locks (a same-key duplicate waiting on the lock is a replay, not `insufficient_funds`; clean and layered already did); onion unknown-persistence refusal ordered before bean creation with `@DependsOn`; Compare `transactional_sites` format and comment/string stripping; `Json.num`/`bool` sentinel instead of a thrown exception; S06-10 and S06-11 corrections; `Locale.ROOT` in the clean transfer-id formatting; flaky hexagonal audit test given a `Thread.yield()`; layered dead property removed; `ContractSuite` lifecycle methods made `protected`; hexagonal jdbc account lock given `COLLATE "C"` like the other three variants (found in the documentation round); S06-10 header corrected (layered lists the three service-package files) | FIXED |

Count: items 1 to 23 are OPEN (23 items) and item 24 is FIXED (1 item), 24 in all. Item 24 is FIXED by reading and is only confirmed when the checks of section 4 pass; a failing check C-02, C-05 or C-13 moves it back to OPEN.

### 8.2 Observations that are not numbered defects

These were found by the authors of the documents while recounting and describing the code. They are not added to the numbered list (the numbers are stable, and the brief records the list); they qualify it. Each says what the documents do about it. Source-file doubts are written as findings about the code, never fixed here.

1. **Recount differences.** The reviewers' own `@Test` recount gave hexagonal 122, onion 124 and an own total of 499. Reading the files gives hexagonal 132 (`TransferRequestParserPlainTest` 15, `FaultAdapterPlainTest` 4, `SchemaStatementsPlainTest` 4, `QueryServicesPlainTest` 12, `TransferMoneyServicePlainTest` 15, `StartupChecksPlainTest` 7, `TransactionalDecoratorPlainTest` 8, `TransferPolicyPlainTest` 10, `MemoryAdapterTest` 19, `JdbcAdapterTest` 12, `ArchitectureTest` 11, `ArchitectureViolationProbeTest` 15), onion 112 (68 plain, `StartupChecksTest` 5, memory adapter tests 19, `JdbcAdapterTest` 9, `ArchitectureTest` 5, `ArchitectureViolationProbeTest` 6) and an own total of 497 (92 + 161 + 132 + 112). Layered 92 and clean 161 agree. The earlier figures were arithmetic slips. Every document uses 132, 112 and 497. Check C-19 repeats the count on the Mac.
2. **The contract suite runs over jdbc only for layered.** `VariantContractTest` of clean, hexagonal and onion fixes `pocketbank.persistence=memory`; layered fixes jdbc and is skipped offline (it is guarded by `PB_DB_PASSWORD`, item 15). The PostgreSQL adapters of clean, hexagonal and onion are covered by `JdbcAdapterTest` and by the scenarios S06-05 (rollback), S06-06 (identical mini-flow signature on memory and jdbc) and S06-07 (concurrency), not by the 48 contract tests. The brief's check C-11 ("jdbc adapters pass the contract on a real database in all four variants") is therefore verified in two halves; running the 48 tests on those three variants over jdbc would need an owner's edit of the three `VariantContractTest` classes (a property change) and is not done here.
3. **Lab-off and loopback have a single check.** No unit test covers `/lab/**` answering 404 `not_found` when `pocketbank.lab.enabled` is not true, nor the loopback bind. S06-11 checks both from outside for clean, hexagonal and onion; layered starts only with jdbc, so its lab-off and loopback behaviour is checked by no script (its startup refusals are covered by S06-11 and by `StartupChecksPlainTest`). A lab-off gate exists in layered (`LabDisabledController`), but nothing runs it.
4. **The onion cycle rule has no violation probe.** `ArchitectureRules.noRingCycles` (test `ringsFormNoCycle`) is exercised on the production classes only; the six onion probe tests cover the ring rule (3), the framework-free rule (2) and the self-contained model rule (1). One rule is not proven to bite (extends item 17).
5. **S06-12 header wording.** `scenarios/S06-12.sh` line 20 says "about 30 shared contract tests plus about 45 own tests are declared per variant"; the files hold 48 shared tests and 92, 161, 132 and 112 own tests. The asserted floors (`tests_run` at least 15 for layered and 40 for each other variant, `skipped` at least 1 for layered and 0 for the others) are far below the PREDICTED executed counts (offline, declared tests that run: layered 69, clean 203, hexagonal 168, onion 151), so a lost test class would not fail the scenario (extends item 22). The exact PREDICTED numbers are in section 5.2 and in [10-TESTING.md](10-TESTING.md); check C-19 compares them.
6. **Header of `run-scenario.sh` understates the database scenarios.** `scripts/run-scenario.sh` lines 15 and 16 name S06-05, S06-06 (jdbc half) and S06-07 as the scenarios that need `bash scripts/db-up.sh`. In the scripts S06-01 to S06-07 and S06-10 all call `require_db` and exit 2 without it (eight scenarios), and S06-06 calls `require_db` for the whole scenario (`scenarios/S06-06.sh` line 43), not only for its jdbc half. This document and [09-SCENARIOS.md](09-SCENARIOS.md) follow the scripts (items 21 and 23; PREDICTED `passed=4 failed=8` without the database).
7. **Exact counts versus floors in S06-08 and S06-09.** `scenarios/S06-08.sh` and `S06-09.sh` assert at least the declared counts of the architecture and plain classes through `test.sh`; the exact PREDICTED numbers are 33 and 41 (architecture and probe tests) and 300 (plain tests); they are in [10-TESTING.md](10-TESTING.md). A removed test would be caught by check C-19, not by the scenarios (item 22).
8. **`test.sh --with-db` resets the schema of a running variant.** The database tests (`VariantContractTest` of layered, the jdbc adapter tests, `TransferServiceJdbcAdapterTest`) reset the rows of the variant's schema (the contract run through its own application's `POST /lab/reset`, the adapter tests through the adapter's reset), in the schemas `pb_layered`, `pb_clean`, `pb_hexagonal`, `pb_onion` that a running variant on jdbc uses. Running them while such a variant runs deletes its transfers and restores the fixture (ESTIMATE: the exact reset calls of each adapter test were not enumerated). Stop the variants first (`bash scripts/stop.sh all`); section 3 step 5 does.
9. **Which variants burn a transfer id on jdbc (extends item 18).** By reading the transfer code (UNVERIFIED until run): layered (`TransferService`) and clean (`TransferMoneyInteractor`) reach the `AFTER_DEBIT` fault point before they take the next id, so an `AFTER_DEBIT` rollback burns no id on jdbc in those two; hexagonal (`TransferMoneyService`) and onion (`TransferApplicationService`) take the id before the debit, so an `AFTER_DEBIT` rollback burns one id there; after `AFTER_CREDIT` all four have taken the id and burn one on jdbc. On memory no id is burned (the snapshot restores the sequence). No scenario or contract test asserts the next id after a rollback, so none of this is tested.
10. **Local Maven repository on the generation machine (supports item 13).** A listing of the `spring-boot-starter-parent` folder of the generation machine's local repository showed versions 3.x, 4.0.3 and 4.1.0 and no 4.0.0. Whether the jars of 4.0.3 or 4.1.0 are complete there was not checked. If 4.0.0 does not resolve on the Mac, the nearest candidate to pin is 4.0.3; this is the owner's decision.
11. **The brief and the code differ in two places the documents follow the code on.** `GENERATION_BRIEF.md` section 5 describes `build.sh` as `mvn ... -DskipTests package` and section 4.2 describes the clean use case as `TransferResponse execute(TransferRequest)`; the code uses `-Dmaven.test.skip=true` (item 21) and `execute(TransferRequest, TransferOutputBoundary)` returning void (item 16). The brief was not edited.
12. **Compare numbers are text counts.** The PREDICTED values of section 5.4 (for example `ports_or_interfaces` 1, 8, 11, 7 and `main_packages` 6, 7, 10, 9) are ESTIMATES derived by listing files and matching declarations; the tool's own rules (item 14) decide the real values and may differ by a few. A difference is a finding about the tool or the estimate, not about the variants.

