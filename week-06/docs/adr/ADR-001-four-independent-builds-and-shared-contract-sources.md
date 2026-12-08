# ADR-001: Four independent Maven builds that share only the contract test sources

## Status

- Decision status: ACCEPTED for Week 06.
- Evidence status: GENERATED / NOT EXECUTED. Nothing was resolved, compiled or run. The build-helper wiring is UNVERIFIED (C-03), Spring Boot 4.0.0 and its starters are UNVERIFIED (C-01). Limits: 17 section 8 items 8, 13, 15 and 21 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-003](ADR-003-layered-variant-and-its-honest-weaknesses.md), [ADR-004](ADR-004-clean-architecture-variant.md), [ADR-005](ADR-005-hexagonal-variant-ports-and-adapters.md), [ADR-006](ADR-006-onion-variant.md), [ADR-009](ADR-009-archunit-core-library-rules-and-violation-probes.md), [ADR-010](ADR-010-shared-black-box-contract-suite.md), [ADR-015](ADR-015-compare-tool-metrics-for-coupling-and-testability.md).

## Context

### Business context

PocketBank Architecture Lab implements ONE use case, "Asha Rao (`ACC-A`) transfers INR 100.00 to Bala Iyer (`ACC-B`)", four times: layered, clean, hexagonal and onion. The lesson is the comparison of coupling, testability and transaction placement. A comparison is only honest when the four implementations are really separate: if they shared a domain class, a controller or a utility package, the shared code would hide exactly the coupling the lab wants to measure (`tools/Compare.java` counts files, lines, imports and interfaces per variant, [ADR-015](ADR-015-compare-tool-metrics-for-coupling-and-testability.md)). At the same time the four must be provably the SAME application from the outside: one HTTP contract, one test suite.

### Functional requirements

- Four runnable Spring Boot applications on 127.0.0.1:20601 (layered), 20602 (clean), 20603 (hexagonal), 20604 (onion), all startable at the same time.
- Each variant builds alone (`mvn -f variants/<name>/pom.xml ...`), produces `variants/<name>/target/pocketbank-<name>.jar` and breaks nothing in the other three when it fails to build.
- One executable definition of the HTTP contract that runs against every variant without being copied (48 declared tests in `ContractSuite`).
- No variant main source file is shared with another variant (the comparison counts per-variant files).

### Non-functional requirements

- Reproducible with plain `mvn` and `java`, no wrapper, no installation into the local Maven repository by the lab itself.
- A reader must be able to diff two variants' build files and see only names and ports.
- Failure isolation: `scripts/build.sh` keeps going after a failed variant so one broken variant does not hide the state of the others.

### Constraints

- Maven, Java 21, Spring Boot 4.0.0 (pinned, UNVERIFIED, C-01); no Gradle, no Bazel.
- Generation and review happened without Maven access, so the build-helper plugin version 3.6.0 and the resolution of every dependency are unchecked.
- The contract suite must not import Spring (it is black-box over HTTP) so that it can live outside any variant.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Four standalone POMs, no shared parent in the repository; the shared contract test sources are added to each build as an extra TEST source root with `build-helper-maven-plugin` (chosen) | Yes | Builds are independent (own `pom.xml`, own `target/`, own jar). The contract exists once and is compiled four times. Cost: four near-identical POMs and a plugin that was not resolved here (C-03). The folder `contract/` becomes a coupling point (item 8). |
| B. One reactor: a parent POM with modules `layered`, `clean`, `hexagonal`, `onion` and `contract` (as a test-jar) | Yes | Standard Maven multi-module shape, de-duplicates the POMs. Rejected for this lab because it couples the builds (one failing module stops `mvn package` at the root unless `--fail-at-end` is remembered), and because "no parent POM shared, no module aggregation" is part of the independence the lab claims. Right choice once the variants stop being a comparison and become a product. |
| C. One Maven module with four package trees and four Spring profiles | Yes | Cheapest to build. One classpath means a layered class can import a clean class by accident, one `main_files` count mixes four designs, and ArchUnit rules scoped by package would have to coexist in one test run. Rejected: it destroys the isolation the comparison needs. |
| D. Copy the contract suite into every variant | Yes | Zero build tricks. Four copies drift: a fix in one variant's copy silently weakens the proof for the others, and "identical contract" is no longer demonstrable by construction. Rejected; right only when variants are owned by different teams that may legitimately diverge. |
| E. Publish the contract suite as a test-jar into the local repository (`mvn install`) and depend on it | Yes | A clean dependency, but the lab would write outside the project into `~/.m2` and the order of builds would matter (contract first). Rejected for this lab (nothing installs software or artifacts globally); right for a contract consumed by several repositories. |
| F. Contract as a separate Maven project that starts a variant and drives it (a fifth build) | Yes | Truly black-box and language-neutral, and easy to point at any URL. Needs a running server for every test run and a process-management layer; `VariantContractTest` already starts the real application on a random port inside the variant's own Surefire run, which gives the same black-box guarantee with one command. Deferred. |

Selection criteria, in order: (1) the four builds are independent, (2) the contract is defined once and run against all four, (3) no global side effects on the machine, (4) a reader can diff the builds, (5) least build machinery.

## Decision

Option A.

- Four directories `variants/layered`, `variants/clean`, `variants/hexagonal`, `variants/onion`, each with its own [pom.xml](../../variants/clean/pom.xml) (artifact `pocketbank-<variant>`, `finalName` `pocketbank-<variant>`, main class `com.senior.pocketbank.PocketBankApplication`, the same root package in every variant, different sub-packages). The POMs differ ONLY in comment text, artifact id, name, description and final name (a `diff` of the clean POM against the layered and onion POMs shows exactly those lines). The only parent is the external `spring-boot-starter-parent` 4.0.0; no POM of this repository is a parent of another.
- Dependencies are identical in all four: `spring-boot-starter-webmvc`, `-jdbc`, `-actuator`, PostgreSQL driver (runtime), `spring-boot-starter-test` and `com.tngtech.archunit:archunit:1.4.1` (core library only, test scope; [ADR-009](ADR-009-archunit-core-library-rules-and-violation-probes.md)). Surefire `forkCount` 1, `reuseForks` true.
- The shared proof: `build-helper-maven-plugin` 3.6.0, execution `add-shared-contract-tests`, phase `generate-test-sources`, goal `add-test-source`, source `${project.basedir}/../../contract/src/test/java`. Every variant therefore compiles `ContractSuite`, `ContractClient` and `Json` and runs them through its own `VariantContractTest` (`@SpringBootTest(webEnvironment = RANDOM_PORT)`, `pocketbank.lab.enabled=true`, `memory` for clean, hexagonal and onion; `jdbc` and an `@EnabledIfEnvironmentVariable(named = "PB_DB_PASSWORD")` guard for layered, [ADR-003](ADR-003-layered-variant-and-its-honest-weaknesses.md)).
- The scripts keep the builds independent: [scripts/build.sh](../../scripts/build.sh) runs `mvn -q -f variants/<v>/pom.xml -Dmaven.test.skip=true package` once per variant in a loop, records a failure and continues, then fails at the end naming the failed variants; [scripts/test.sh](../../scripts/test.sh) does the same with `mvn test` and adds up the Surefire reports.
- No main source is shared. `PocketBankApplication`, `ApiError`, `ApiExceptionHandler`, the strict JSON readers, `StartupChecks` and the schema script exist once per variant on purpose; the duplication is the price of an honest `main_files` and `main_lines` comparison.

Worked examples:

1. Break one build. A typo in `variants/onion/src/main/java/.../TransferApplicationService.java` makes `bash scripts/build.sh all` print `onion: Maven build FAILED`, still build and `touch` the other three jars, and exit 1 at the end with `build failed for: onion`. `bash scripts/start.sh --variant clean --lab` is unaffected.
2. Strengthen the proof. A new contract test `ContractSuite.someNewCase` is written once; the next `mvn test` in each of the four variants compiles and runs it, so the declared execution count rises by four (up to 4 x 48 = 192 declared executions today, ESTIMATE; the 48 layered executions are skipped without `PB_DB_PASSWORD`, so 144 run offline, PREDICTED).
3. Prove independence by reading. `diff variants/clean/pom.xml variants/hexagonal/pom.xml` shows names and ports only; if it ever shows a dependency, the lab has stopped being a fair comparison.

## Rejected alternatives and reasons

- B (reactor): deferred; becomes right when one variant is chosen and the others are retired, or when ring boundaries should become module boundaries (Week 07 covers module boundaries inside one deployable).
- C (one module): rejected because one classpath erases the isolation; right only for a lab about something else.
- D (copies): rejected because they drift; right for independently owned variants.
- E (installed test-jar): rejected because it needs a global side effect and an order of builds; right for a multi-repository contract.
- F (fifth build driving URLs): useful later, for example to run the same suite against a deployed container; not needed for a local lab.

## Consequences

### Positive

- Each variant is a self-contained deliverable: it builds with its own `mvn -f variants/<name>/pom.xml`, its jar runs alone, the comparison counts are clean.
- The contract exists once; "all four answer the same" is demonstrated by one class compiled four times, not by four copies that happen to agree ([ADR-010](ADR-010-shared-black-box-contract-suite.md)).
- A broken variant never blocks the other three (build.sh and test.sh loop and report).
- Ports and artifact names follow one rule (`20000 + week*100 + n`), so all four JVMs run side by side.

### Negative

- Identical dependencies mean the COMPILER enforces nothing about layering: a `usecase` class can import `org.springframework` because the jar is on the classpath. The dependency rule is enforced only by ArchUnit rules and the Compare tool ([ADR-009](ADR-009-archunit-core-library-rules-and-violation-probes.md)); per-ring Maven modules would make the compiler do it and are the natural next step (not built).
- The folder `contract/` is a coupling point (17 section 8 item 8): a change to `ContractSuite` affects every variant at once, and the plugin that wires it was not resolved (C-03).
- Four POMs to keep in sync by hand; there is no check in the repository that they stay identical apart from names (a review diff is the control).
- Boot 4.0.0 could not be resolved or verified on the generation machine (item 13): a wrong starter name fails all four builds the same way.
- `build.sh` uses `-Dmaven.test.skip=true`, so a broken test or contract source does not stop the jars from being built (item 21); only `test.sh` finds it.

## Risks and failure modes

- The build-helper plugin ignores the source root (wrong property, wrong phase): the variant tests compile but `VariantContractTest` cannot find `ContractSuite`, and the failure is a compile error in test sources, visible on the first `mvn test` (C-03).
- The shared suite uses Jackson 3 (`tools.jackson.databind`) and JUnit 5 only; if a variant's test classpath resolves a different Jackson major version the suite fails to compile in that variant only.
- A second variant is added by copying a POM and forgetting to change `finalName`: two jars with one name; the checks in `build.sh` for `target/pocketbank-<variant>.jar` would then find the wrong artifact.
- Skipped counts are not predictable when `PB_DB_PASSWORD` is set but no database answers on 127.0.0.1:20605 (item 15): layered contract and every `JdbcAdapterTest` fail at context start instead of skipping.

## Operational burden

Four target directories and four jars (sizes UNVERIFIED; a Boot fat jar of this kind is typically tens of MiB, ESTIMATE), up to four JVMs at once (`--heap 256m` per start, see [../07-CONFIGURATION.md](../07-CONFIGURATION.md)), one PostgreSQL container shared by four schemas ([ADR-008](ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md)). The first build needs internet access for Maven.

## Reversibility

HIGH. Moving to a reactor means adding one parent POM and a `modules` list; no Java file changes. Moving the contract to a published test-jar means changing one POM block per variant. Collapsing the four variants into one is a larger, deliberate loss of the comparison.

## Evidence and verification

- Tests (declared, PREDICTED to pass, none run): `VariantContractTest` in each variant (`variants/layered|clean|hexagonal|onion/src/test/java/com/senior/pocketbank/VariantContractTest.java`, each extends `ContractSuite`), `ContractSuite` (48 declared tests, for example `standardTransferCreatesWithExactBodyAndMovesMoney`, `labInfoDescribesTheVariantAndFollowsTheFailureSetting`, `twentyParallelOppositeTransfersKeepTheTotalAndBalance`). `labInfoDescribesTheVariantAndFollowsTheFailureSetting` also asserts that each variant reports its own name, which proves the four jars are the four variants.
- Scenarios: S06-01 (all four variants started side by side give 90000/110000), S06-12 (offline unit suite per variant, totals per variant), S06-08 and S06-09 (per-variant `mvn test -Dtest=...`).
- Checks: C-01 (Boot 4.0.0 and starters resolve in all four POMs), C-03 (build-helper adds `contract/`), C-04 (each variant builds with `build.sh all` and starts on its port), C-05 (the shared suite passes on every variant), C-19 (recounted test counts match the docs). All pending.
- Own declared `@Test` methods, recounted file by file by the author of this record (PREDICTED to pass, none run; [../10-TESTING.md](../10-TESTING.md) recounts them again): layered 92, clean 161, hexagonal 132, onion 112, total 497, plus the shared `ContractSuite` 48 declared once. The earlier review summary quoted hexagonal 122, onion 124 and total 499; those were arithmetic slips, since the per-class numbers add up to 132, 112 and 497, as recounted from the files (10-TESTING owns the per-class figures). Offline ESTIMATE: 497 + 4 x 48 = 689 declared, about 591 executed and about 98 skipped (Reading B; Surefire may instead report 597 run with 6 skipped, see 10-TESTING).

## Migration trigger

Reconsider if: one variant is chosen and the rest retired (collapse to one module, keep the contract suite); the dependency rule keeps being broken despite ArchUnit (split the chosen variant into ring modules so the compiler refuses the import); the contract is needed by another repository or a non-JVM team (publish it as a test-jar or as an OpenAPI plus consumer-driven contract tests); the POMs drift (introduce a parent POM, accepting that the builds are then coupled).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (layered, clean, hexagonal and onion styles), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-13 in-process structure, D-14 deployment unit), [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md)
- [../02-SETUP.md](../02-SETUP.md), [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../07-CONFIGURATION.md](../07-CONFIGURATION.md), [../08-RUNBOOK.md](../08-RUNBOOK.md), [../10-TESTING.md](../10-TESTING.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md)
- Source: [variants/clean/pom.xml](../../variants/clean/pom.xml), [contract/ContractSuite.java](../../contract/src/test/java/com/senior/pocketbank/contract/ContractSuite.java), [scripts/build.sh](../../scripts/build.sh), [scripts/test.sh](../../scripts/test.sh)
- Known limitations: [17 section 8 item 8](../17-VERIFICATION.md), [item 13](../17-VERIFICATION.md), [item 15](../17-VERIFICATION.md), [item 21](../17-VERIFICATION.md)
