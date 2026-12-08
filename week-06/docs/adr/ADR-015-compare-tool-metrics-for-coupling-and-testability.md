# ADR-015: A small text-based Compare tool for coupling and testability, with indicative numbers and no verdict

## Status

- Decision status: ACCEPTED for Week 06.
- Evidence status: GENERATED / NOT EXECUTED. `tools/Compare.java` has never run; every number below is a PREDICTION or an ESTIMATE (a count made by reading and `grep`-style counting of the source during documentation, NOT by running the tool). The measured table is BLANK until the tool runs (check C-17, UNVERIFIED; verify on the Mac with JDK 21). Limits: 17 section 8 items 1 and 14 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-001](ADR-001-four-independent-builds-and-shared-contract-sources.md), [ADR-007](ADR-007-transaction-placement-per-variant.md), [ADR-009](ADR-009-archunit-core-library-rules-and-violation-probes.md), [ADR-010](ADR-010-shared-black-box-contract-suite.md), [ADR-016](ADR-016-choosing-an-architecture-decision-framework.md).

## Context

### Business context

The week asks "what does each architecture cost in coupling, testability and complexity?" without claiming a throughput difference (the four share the same lock order and SQL shape; a difference would come from configuration, not architecture, and any such number is BLANK until measured). Coupling and testability can be summarised by a few countable facts: how many classes sit in the inner rings, how many of their import lines name Spring, where the transaction mechanism appears in the code, how many tests can run without a framework. Counting is cheap and repeatable; interpreting is where the danger is, so the tool counts and the documents interpret, with limits.

### Functional requirements

- One command prints the same thirteen metrics for each variant: `java tools/Compare.java --variants variants [--format flat|table]`, run from `week-06`.
- Flat output is machine readable (one `key=value` line per metric) so scenarios can assert on it (S06-09, S06-10); table output is for people.
- It reads files only: it never writes, never claims a verdict.
- JDK only, a single source file, no build step.

### Non-functional requirements

- Deterministic order of variants and metrics; plain LF line endings so shell scripts never see a stray CR.
- Honest about method: it counts text after removing comments, string literals and text blocks, and the documents say so (17 section 8 item 14).

### Constraints

- A text scan, not a parser: a construct the small scanner does not know can distort a number.
- Inner-ring definitions are per variant and fixed in the tool (below). They are an author's choice, not a law.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. A single-file JDK program that counts import lines and a few text patterns (chosen) | Yes | Zero install, readable in one sitting, output shaped for scripts. Indicative only. |
| B. `jdeps` (class-file dependencies) or an ArchUnit-based metric | Yes | More accurate (sees field types, supertypes, generics), but `jdeps` output needs post-processing, and ArchUnit already gives pass/fail rules (ADR-009), not counts. Good candidate for a second, bytecode-based column. |
| C. Static analysis suites (SonarQube, Structure101, jQAssistant) | Yes | Rich, with trends; servers or licences, against "generate, do not install". |
| D. Coverage (JaCoCo) as the testability metric | Partly | Measures what tests execute, not how much of the design can be tested without a framework; and it would need the four builds to run. |
| E. Mutation testing (PIT) | Partly | The better test-quality metric; slow, needs a green build, out of scope for a static generation. |
| F. A hand-written comparison table in the documents only | Yes | Cannot be re-run; drifts from the code. Kept as the interpretation layer on top of A. |

Selection criteria, in order: (1) re-runnable and scriptable, (2) no install and no build, (3) the numbers speak to coupling and testability, (4) small enough to audit, (5) honest about its blind spots.

## Decision

Option A: [tools/Compare.java](../../tools/Compare.java) (run through `bash scripts/compare.sh [--format flat|table]` or `bash scripts/tool.sh ...`).

### Behaviour

- Arguments: `--variants DIR` (required), `--format flat|table` (default flat), `--help`. A variant is any sub-directory of DIR that contains a `src` directory; the order is layered, clean, hexagonal, onion, then other names alphabetically. A variant name the tool does not know gets no inner rings (its `inner_files` would be 0).
- It reads every `.java` file under `src/main/java` and `src/test/java`, strips line and block comments (also across lines), string and character literals and text blocks, and counts on the stripped lines.
- Exit status: 0 the comparison ran; 1 a source file could not be read (the tool also has this status; the brief lists 0 and 2); 2 usage error (unknown argument, missing value, not a directory, no variant found). Usage and error text go to standard error.
- Flat format: one line per metric, `variant.<name>.<key>=<value>`, keys in the fixed order below. Table format: one aligned text table with a header row `variant | main_files | ...`, one row per variant.

### The keys, their definitions and their blind spots

| Key | Definition (as the code counts it) | What it indicates | Blind spot |
|---|---|---|---|
| `main_files` | `.java` files under `src/main/java` | size of the solution | counts files, not effort |
| `main_lines` | RAW lines of those files (comments and blanks included) | size | the only metric that does not strip comments |
| `main_packages` | distinct `package` declarations in main | structural granularity | a package can be one class |
| `inner_files` | main files whose package is, or is below, `com.senior.pocketbank.<ring>` for the inner rings: layered `service`, `model`; clean `entity`, `usecase`; hexagonal `domain`, `application`; onion `core`, `application` | how much code sits inside | the choice of rings is the author's |
| `inner_spring_imports` | import lines starting `org.springframework.` in inner files | how much of the rules is written against Spring | imports only: a fully qualified name in code is not counted |
| `inner_jdbc_imports` | import lines starting `java.sql.`, `javax.sql.`, `jakarta.` or `org.springframework.jdbc.` in inner files | how much of the rules is written against JDBC or the servlet API | a Spring JDBC import is also counted in `inner_spring_imports`; layered shows 0 because its JDBC code is in `repository`, which is not an inner ring in the tool's definition, so the service-to-repository coupling is invisible to this metric |
| `framework_imports_total` | import lines starting `org.springframework.`, `jakarta.`, `tools.jackson.` or `com.fasterxml.jackson.` in all main files | overall framework footprint | it includes Jackson, so it is not "Spring only" |
| `transactional_sites` | ONE token `<uses>:<file>;<file>`, see below | where the transaction mechanism appears | substring match, see below |
| `ports_or_interfaces` | lines declaring an `interface` in main (nested ones too) | number of abstraction points | not all interfaces are ports (a functional interface counts) |
| `test_files` | `.java` files under `src/test/java` | size of the tests | includes helpers and the probe classes |
| `test_methods` | lines that start with `@Test` (not `@TestConfiguration`; `@ParameterizedTest` and the like are not counted) | declared test count | not the number of executions |
| `tests_with_spring` | test files with an `org.springframework` import | tests that need the framework | the violation probes import Spring ON PURPOSE and are counted; so is every `VariantContractTest` |
| `tests_plain` | `test_files` minus `tests_with_spring` | tests with no Spring import | a plain-looking file can still call a Spring-using helper |

### The `transactional_sites` token

Format: `<uses>:<file>;<file>`; no blanks; `0:none` when nothing is found. `<uses>` is the number of CODE lines (comments, string literals and text blocks removed, import lines skipped) that contain the substring `@Transactional` or `TransactionTemplate`; the files are the main files that contain at least one such line, as paths relative to `src/main/java` (so they start with `com/senior/pocketbank/...`), in sorted order, separated by `;`. The match is a substring match: `@TransactionalEventListener` or a class named `...TransactionTemplateFactory` would count too. The scenario S06-10 reads the value after `=`, treats `none` and `0:none` as zero, and counts files as the `;`-separated fields; it asserts that the listing names the expected file (`TransferService`, `SpringTransactionBoundary`, `SpringTransactionExecutor`, `SpringUnitOfWork`) and does not name a controller, repository or inner-ring class.

PREDICTED tokens (my reading of the main sources, NOT produced by the tool, UNVERIFIED):

| Variant | PREDICTED token | Meaning |
|---|---|---|
| layered | `8:com/senior/pocketbank/service/AccountService.java;com/senior/pocketbank/service/AuditService.java;com/senior/pocketbank/service/TransferService.java` | eight annotation lines (four in `AccountService`, one in `AuditService`, three in `TransferService`: `transfer`, `replayAfterRace`, `find`) across three files, all in the service layer |
| clean | `2:com/senior/pocketbank/framework/config/SpringTransactionBoundary.java` | a field and a `new TransactionTemplate(...)`, both in the outer ring |
| hexagonal | `4:com/senior/pocketbank/bootstrap/SpringTransactionExecutor.java` | a write template and a read template, composition root |
| onion | `4:com/senior/pocketbank/infrastructure/config/SpringUnitOfWork.java` | a write template and a read template, outer ring |

The header of S06-10 speaks of "one site in layered `TransferService`"; by this reading layered lists three service files and eight lines (reported, 17 section 8 does not yet list it).

### PREDICTED and ESTIMATED values

Two groups. The review round PREDICTED `inner_spring_imports` layered 10, clean 0, hexagonal 0, onion 0 and `inner_files` layered 26, clean 40, hexagonal 25, onion 38; my recount of the files agrees. The rest is an ESTIMATE made by counting files and import lines while writing this document. The MEASURED table is blank.

| Key | layered | clean | hexagonal | onion | Label |
|---|---|---|---|---|---|
| `inner_files` | 26 | 40 | 25 | 38 | PREDICTED (reviewers), recount agrees |
| `inner_spring_imports` | 10 | 0 | 0 | 0 | PREDICTED (reviewers), recount agrees |
| `inner_jdbc_imports` | 0 | 0 | 0 | 0 | ESTIMATE |
| `main_files` | 46 | 73 | 59 | 69 | ESTIMATE |
| `main_packages` | 6 | 7 | 10 | 9 | ESTIMATE |
| `main_lines` | about 2,430 | about 3,460 | about 3,150 | about 3,280 | ESTIMATE (raw lines, moves with every edit) |
| `framework_imports_total` | 84 | 74 | 85 | 106 | ESTIMATE |
| `ports_or_interfaces` | 1 | 8 | 11 | 7 | ESTIMATE |
| `test_files` | 20 | 33 | 31 | 22 | ESTIMATE |
| `test_methods` | 92 | 161 | 132 | 112 | ESTIMATE (recounted from the files; the earlier review round's 122 and 124 were arithmetic slips, the per-class counts add up to 132 and 112) |
| `tests_with_spring` | 4 | 3 | 3 | 4 | ESTIMATE (each includes one probe class that imports Spring on purpose) |
| `tests_plain` | 16 | 30 | 28 | 18 | ESTIMATE |

| Key | layered | clean | hexagonal | onion |
|---|---|---|---|---|
| MEASURED (blank until run on the Mac) | | | | |

### Worked examples

1. Reading `inner_spring_imports`. Layered 10 and the others 0 says one thing only: the business rules of layered are written in classes that import Spring (`@Service`, `@Transactional`, `Isolation`, `Environment`), and in the other three they are not. It does not say layered is worse: it has about half the files (ESTIMATE 46 against 59 to 73) and one interface. The criterion decides (ADR-016).
2. Reading `transactional_sites`. Layered: annotation lines in three service classes, one per transactional method, inside the business layer. The others: one file each in the outermost ring (`framework`, `bootstrap`, `infrastructure.config`), none in an interactor, application service or domain class. The same fact is enforced by ArchUnit (no `org.springframework` in the inner rings) and shown by the tool; two independent views of one rule.
3. A regression. A developer adds `@Transactional` to `TransferMoneyInteractor`. `ArchitectureTest.innerRingsHaveNoFrameworkImports` (R6) fails, `inner_spring_imports` for clean becomes 1, and `transactional_sites` lists the interactor, which S06-10 refuses (`NEG='Interactor'`). Three alarms for one mistake, by design.
4. A blind spot. The layered `TransferService` calls the concrete `AccountRepository`, which wraps `JdbcClient`. The JDBC import sits in the repository file, which is outside the tool's inner rings, so `inner_jdbc_imports` stays 0 for layered while the service is in fact welded to the data layer's concrete classes. Only a `JdbcClient` import inside a `service` or `model` file would be counted, and no ArchUnit rule of the layered variant forbids the service-to-repository dependency (ADR-003, ADR-009).

## Rejected alternatives and reasons

- B (`jdeps` or ArchUnit counts): more accurate, not scriptable with a single command and no install; keep as the upgrade path.
- C (suites): installs and servers. D and E: measure test quality, not design testability, and need running builds. F alone: not repeatable.

## Consequences

### Positive

- One command, thirteen numbers per variant, comparable across the four and re-runnable after every change.
- The numbers connect to rules: `inner_spring_imports` is the count version of ArchUnit R6, `transactional_sites` is the code version of the `transactionPlacement` text of `/lab/info`.
- No verdict, no throughput claim: the tool cannot say "better".

### Negative

- Text counting is approximate (17 section 8 item 14). `main_lines` is raw lines, the rest is stripped.
- Several metrics measure author choices (which rings are inner, how many interfaces exist) rather than quality: more files in clean and onion mean more mapping and ceremony, and also more places that can be tested alone. A reader can draw either conclusion from the same table; the document must name the criterion.
- The probes and `VariantContractTest` inflate `tests_with_spring`; a reader who forgets that overstates Spring in the tests.
- No test exercises the tool itself (a gap): a wrong strip of a text block would change numbers silently until someone reads the output.
- Layered's data-layer coupling (service to concrete repository to `JdbcClient`) is invisible by construction (see `inner_jdbc_imports`).

## Risks and failure modes

- The tool is run from another directory: `--variants variants` is relative; the tool reports "not a directory" with exit 2 rather than printing zeros.
- A numbers-as-targets trap: once `inner_spring_imports=0` is a goal, a team can reach it by moving the import into a helper in another package. ArchUnit's rules (ADR-009) cover direct dependencies; reviews cover the rest.
- A Java text scanner mistake on an unusual literal (nested quotes, a `/*` inside a string): the stripper handles strings, char literals, line and block comments and text blocks; an unknown construct can still distort a count.
- Misreading `transactional_sites` as "the number of transactions": it is the number of lines that mention the mechanism.

## Operational burden

None. It runs in the order of a second on four small source trees (ESTIMATE, UNVERIFIED), writes nothing, and needs only `java`. Run it after each change that moves code between rings and diff the flat output.

## Reversibility

HIGH. The tool is one file; scenarios S06-09 and S06-10 and the documents consume its keys, so a rename of a key is a breaking change for them (S06-10 states this in its diagnostic notes).

## Evidence and verification

- Tests: none for the tool itself (reported as a gap). The inputs it counts are tested elsewhere: `ArchitectureTest` and the plain-test families in each variant.
- Scenarios: S06-09 (plain tests per variant, then `inner_files` at least 1 for each variant and `inner_spring_imports` 0, 0, 0 and at least 1; 25 assertions), S06-10 (`transactional_sites` against `/lab/info` placement text; 30 assertions).
- Checks: C-17 (the tool runs on JDK 21 and its output is plausible), C-19 (recounted test counts), C-20 (tables name real classes).

## Migration trigger

Reconsider if: a decision starts to rest on these numbers (add a bytecode column from `jdeps` or ArchUnit and a self-test of the tool); the variants change enough that the inner-ring definitions need a rule file instead of constants; trend lines are wanted (emit JSON and store it per build); a mutation or coverage measurement becomes affordable (add it as a separate tool, not as a Compare key).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../10-TESTING.md](../10-TESTING.md), [../11-PERFORMANCE.md](../11-PERFORMANCE.md), [../17-VERIFICATION.md](../17-VERIFICATION.md)
- Source: [Compare.java](../../tools/Compare.java), [compare.sh](../../scripts/compare.sh), [scenario S06-09](../../scenarios/S06-09.sh), [scenario S06-10](../../scenarios/S06-10.sh)
- Known limitations: [17 section 8 item 1](../17-VERIFICATION.md), [item 14](../17-VERIFICATION.md)
