# 15 - Technical leadership (Week 06, PocketBank Architecture Lab)

Status: GENERATED / NOT EXECUTED. Nothing described here was run. Numbers are labelled PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION or UNVERIFIED. Measurement tables stay blank. This document never claims that one architecture "is better" without a stated criterion and a measurement that does not exist yet. The 24 known items (23 OPEN, 1 FIXED) are in [17-VERIFICATION.md](17-VERIFICATION.md) section 8 and are cited as "17 section 8 item N". The people and the bank below are fictional, and so are the accounts, balances and transfers.

Week 06 is the week of structure: how a team decides where code may live, who may import whom, and where the transaction boundary sits, and how that decision survives the next ten pull requests and the next three new hires. Leading here means turning "the domain must not know Spring" and "a controller must not read tables" into rules that a machine checks on every build, that a product manager can understand as "changes stay cheap", and that a new engineer can learn from a failing test message rather than from a reprimand. This file gives you the governance, the fitness functions, the conventions, the risk register, the work packages, the review templates and the dialogues. Related files: [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [08-RUNBOOK.md](08-RUNBOOK.md), [13-QUESTIONS.md](13-QUESTIONS.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [adr/README.md](adr/README.md), [adr/ADR-009-archunit-core-library-rules-and-violation-probes.md](adr/ADR-009-archunit-core-library-rules-and-violation-probes.md), [adr/ADR-015-compare-tool-metrics-for-coupling-and-testability.md](adr/ADR-015-compare-tool-metrics-for-coupling-and-testability.md), [adr/ADR-016-choosing-an-architecture-decision-framework.md](adr/ADR-016-choosing-an-architecture-decision-framework.md) and the decision matrix in [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (decisions D-13 in-process structure, D-14 deployment unit, D-24 migration style).

## 1. The cast and what each person needs

| Person (fictional) | Role | Needs from the architecture | Fears | What you give them |
|---|---|---|---|---|
| Meera Kapoor | Product manager, payments | Features ship without breaking transfers; a date she can believe | A "refactor quarter" with no visible output | The cost-of-change argument in one sentence, and the migration steps of [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), each of which ships |
| Rohan Desai | Staff engineer, the team's second pair of eyes | Rules that are specific enough to argue about | Rules that exist only in a wiki | ArchUnit rules with a `because(...)` text and a probe that proves each rule can fail |
| Sunita Rao | Compliance and audit liaison | A transfer that cannot be half-applied; a ledger that balances | A rollback that silently does not happen | The rollback scenarios S06-02 and S06-05, the `balanced` audit, and the honest gaps (ledger immutability is a Week 03 topic, 17 section 8 item 12) |
| Arjun Pillai | SRE on call | A short runbook, honest health and stable error codes | A 500 with no first command | [08-RUNBOOK.md](08-RUNBOOK.md), the error codes, `/lab/info` as the model of a "what am I running" endpoint |
| Divya Menon | Security reviewer | No secret on a command line, no lab surface in production | `/lab/reset` reachable in a shared environment | [12-SECURITY.md](12-SECURITY.md) and the honest gap list (17 section 8 item 5) |
| Kabir Shaikh | Engineer who joined last week | A reason behind every rule and a safe place to practise | Breaking something and being told "read the ADR" | The failing-test messages (rule text plus `because`), the exercises of section 10, a mentoring path (section 12) |
| Leela Joseph | Engineering manager | A team that can change the code with confidence and without a hero | A rule nobody follows, or a rule that blocks every pull request | The staged adoption of section 3 and the fitness functions of section 4 |

Every rule below answers one of these fears. If a rule answers none, delete it.

## 2. What is a rule, what is a convention, what is a judgment

Architecture decisions are of three kinds, and mixing them is how teams end up with either a gate that blocks everything or a wiki that blocks nothing.

| Kind | Definition | Example in this lab | Who enforces | Where it lives |
|---|---|---|---|---|
| Rule (mechanical) | Violation can be found by a program with no false negatives on the shapes it names | "no class in `entity` or `usecase` imports `org.springframework`, `jakarta`, `java.sql`" (clean R6); "no controller depends on a persistence adapter" (clean R4a) | the build | an `ArchitectureRules` factory method plus a probe test |
| Convention (checked by review or by a cheap script) | A shared habit that a machine can only approximate | "tests that must run without Spring end in `PlainTest`"; "probe classes are test-only and live in a `probe` sub-package beside the ring they violate (for example `entity/probe/usecasedep`, `core/model/probe`, `adapter/in/web/probe`), not under main"; "the ADR number is in the commit message" | reviewers, `Compare` (counts) | this file and the PR template |
| Judgment | Needs context and a person | "is this class a use case or a controller helper?"; "is a transfer id gap acceptable?"; "do we need a new port?" | the owner of the area, with an ADR for anything that changes a rule | an ADR, then a rule if it can be made mechanical |

Rule of thumb: promote a judgment to a convention after the second time you explain it in review, and a convention to a rule after the second time somebody violates it. Never promote a rule you cannot prove can fail: that is exactly what the violation probes are for (ADR-009).

## 3. Introducing architecture rules to a team that has none

Situation (ILLUSTRATIVE): a team of six owns a layered transfer service. It has 0 architecture tests. Controllers sometimes call repositories "for a quick read", and a few `@Component` annotations have appeared on classes that were meant to be plain rules. The team lead wants the clean or hexagonal shape over time without a freeze.

### 3.1 The staged adoption (each stage ships, each stage can be stopped)

| Stage | What changes | Gate | Duration (ILLUSTRATIVE) | Exit condition |
|---|---|---|---|---|
| 0. Observe | Run the Compare tool in CI on every merge and store its flat output as a build artefact; do not fail anything | none | 1 sprint | the team can read `inner_spring_imports`, `framework_imports_total` and `transactional_sites` for its own code |
| 1. Write the rules as tests, accept today's violations | Add `ArchitectureRules` factory methods and an `ArchitectureTest`; rules that fail today are written with an explicit frozen baseline (a list of known violating classes) instead of being deleted | the test fails only on NEW violations | 1 to 2 sprints | the baseline list is checked in and reviewed |
| 2. Prove each rule can fail | Add a probe class and a probe test per rule, exactly as the lab does (`ArchitectureViolationProbeTest`) | a rule without a probe is rejected in review | 1 sprint | each rule has a probe that fails it |
| 3. Ratchet | Fix violations in the order of the migration plan ([21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md)); each fix removes a line from the baseline | the baseline may only shrink | several sprints | baseline empty |
| 4. Make the rules the gate | Pipeline stage "architecture" is required for merge | blocks the merge | immediate | a change to a rule needs an ADR and a second reviewer |
| 5. Add inner-ring rules | Add "no Spring in the inner rings" only after an inner ring exists | blocks the merge | with the extraction | `inner_spring_imports` is 0 and stays 0 |

Why stage 1 uses a baseline and the lab does not: the lab's rules pass on freshly generated code (PREDICTED, never run), so it needs no baseline. A real codebase does, otherwise the first run is 400 failures and the rule is switched off by lunchtime.

Honest limit: ArchUnit checks static class-file dependencies only. Reflection, Spring wiring by name, SQL text and runtime proxies are invisible to it (17 section 8 item 7). A convention or a contract test must cover what the rule cannot see; for example the contract suite is what proves that a transfer rolls back, not any import rule.

### 3.2 Rules for the rules

1. Every rule has a human-readable `as(...)` title and a `because(...)` reason. A failing build that says only "no classes should depend on..." teaches nothing; with a reason it teaches the principle (see the helpers in the four `ArchitectureRules` files).
2. Every rule has a probe: a test-only class that violates it, imported together with the accessed production class where the rule judges the accessed side (`layeredArchitecture`, `onionArchitecture`, 17 section 8 item 17).
3. Probes live in test sources and are excluded from the production import by `ImportOption.DoNotIncludeTests` (a probe must never be mistaken for production code, and a production rule must never fail because of a probe).
4. Every rule has a guard test that asserts the import is not empty: `ArchitectureTest.guardProductionClassesAreImported` (layered), `somethingWasImported` (clean) and `everyRingOfTheProductionCodeIsPopulated` (onion) exist because an optional-layer rule passes on an empty import.
5. A change to a rule is a change to the architecture: it needs an ADR (new number, status, reasons) and is reviewed by someone who did not write it.
6. Disabling a rule to make a build green is forbidden; an exception is an explicit entry in the baseline with an owner, a ticket and an expiry date.

### 3.3 Who owns what

| Artefact | Owner role | Reviewer |
|---|---|---|
| `ArchitectureRules` (rules) | tech lead | a second engineer and, for security-relevant rules, the security reviewer |
| Probes | the author of the rule | the tech lead |
| Contract suite `ContractSuite` | the API owner | consumers of the API |
| Compare tool thresholds in CI | tech lead | engineering manager |
| ADRs | the author of the decision | anyone affected |
| Baseline of known violations | the team | reviewed monthly |

## 4. Fitness functions in CI

A fitness function is an automated check of an architectural characteristic. This lab already contains the ingredients; the table names each as a fitness function, says what it protects, when it runs and what a failure means. Nothing below was run; the "Predicted state" column is the expected state of freshly generated code.

| ID | Fitness function | Protects | Run (ILLUSTRATIVE stage) | Failure means | Predicted state |
|---|---|---|---|---|---|
| FF-01 | `ArchitectureTest` of the chosen variant | dependency direction between rings or layers | every commit (unit stage) | a forbidden import was added | passes (never run) |
| FF-02 | `ArchitectureViolationProbeTest` | the rules themselves can fail | every commit | a rule no longer detects its probe: the rule silently weakened or the probe stopped importing the accessed class | passes (never run) |
| FF-03 | Compare `inner_spring_imports` equals 0 (clean, hexagonal, onion) | the inner rings are framework free | every commit, report | a Spring import crossed into the core | 0 predicted for clean, hexagonal, onion; 10 for layered (a documented finding) |
| FF-04 | Compare `inner_jdbc_imports` equals 0 for the three inner-ring variants | no `java.sql`, `javax.sql`, `jakarta` or Spring JDBC in the core | every commit | a persistence type leaked inward | 0 predicted (UNVERIFIED) |
| FF-05 | Compare `transactional_sites` lists only the expected outer-ring file(s) | transaction placement per ADR-007 | every commit, report | a second place now opens transactions (wrong ring, section 10 exercise E4) | format `<uses>:<file>;<file>` or `0:none` |
| FF-06 | `*PlainTest` classes run without Spring on the classpath of those tests | the core is testable alone | every commit | a plain test gained a Spring import (`tests_with_spring` rises, `tests_plain` falls) | predicted by `Compare` |
| FF-07 | `ContractSuite` through `VariantContractTest` (memory) | the HTTP contract | every commit | a status code, field order or error code changed | 48 declared tests, PREDICTED to pass |
| FF-08 | The same contract on `jdbc` (needs PostgreSQL) | the adapter swap changes nothing for the caller | nightly or on merge | a jdbc adapter diverged from memory (rollback, ordering, ids) | PREDICTED to pass; skipped when `PB_DB_PASSWORD` is unset (17 section 8 item 15) |
| FF-09 | S06-02 and S06-05 (rollback on both failure points) | atomicity | nightly | a transaction boundary moved or broke | PREDICTED to pass |
| FF-10 | S06-07 (parallel opposite and same-key transfers) | no deadlock, no lost update, same key creates one transfer | nightly | the lock order or the re-read after a unique violation broke | PREDICTED to pass |
| FF-11 | Unit suite time budget (section 4.2) | feedback speed | every commit | tests got slow: a DB test crept into the default run | no number measured |
| FF-12 | Class count growth per feature (section 4.3) | complexity creep | monthly report | a feature costs more files than the agreed budget | counts available from Compare, no budget set |
| FF-13 | Rule coverage: every rule has a probe | no rule without proof | every commit (a convention, checked by a short script or by review) | someone added a rule without a probe | none implemented in the lab |

### 4.1 A pipeline shape (ILLUSTRATIVE, not built, commands marked verify on the Mac)

```mermaid
flowchart LR
  A["Commit"] --> B["Compile main and test (Maven)"]
  B --> C["Plain tests: no Spring, no DB (FF-06)"]
  C --> D["Architecture tests and probes (FF-01, FF-02)"]
  D --> E["Compare report (FF-03 to FF-05, FF-12)"]
  E --> F["Contract on memory (FF-07)"]
  F --> G{"Merge to main?"}
  G -- "yes" --> H["Contract on PostgreSQL (FF-08)"]
  H --> I["Scenarios S06-02, S06-05, S06-07 (FF-09, FF-10)"]
  I --> J["Deploy to staging"]
  G -- "no" --> K["Report on the pull request"]
```

Commands that correspond to the stages, taken from the lab (working directory `week-06`; verify on the Mac; every command needs Java 21 and Maven, the database stages need `bash scripts/db-up.sh` first; no secret is placed on a command line, the scripts read `.run/db-password` and pass it through the environment):

```bash
# working directory: week-06
bash scripts/test.sh clean                 # offline unit suite of one variant (PB_DB_PASSWORD unset: DB tests skip)
bash scripts/run-scenario.sh S06-08        # architecture rules and probes per variant, asserts counts
bash scripts/run-scenario.sh S06-09        # plain tests plus Compare: inner_spring_imports
bash scripts/compare.sh --format flat      # the metrics as key=value lines
bash scripts/test.sh clean --with-db       # also the jdbc adapter tests (database must be up)
```

### 4.2 The test-time budget (ILLUSTRATIVE, ASSUMPTION)

A fitness function is only as useful as it is fast. Suppose the team agrees on a budget for the default pull-request stage. The numbers below are invented to show the method.

| Stage | Budget (ILLUSTRATIVE) | What is in it | What breaks it |
|---|---|---|---|
| Plain tests | 20 s | the inner rings tested with fakes, no Spring context | a plain test that starts a context |
| Architecture tests and probes | 15 s | class-file import plus 5 to 15 rule checks per variant | importing the whole classpath instead of one package |
| Contract on memory | 60 s | one Spring context on a random port, 48 declared tests | a test that sleeps |
| Contract and adapters on PostgreSQL | 4 min, merge stage only | a database and four schemas | running it on every commit |

If the plain stage exceeds its budget the first suspect is a test that has started to use Spring: `tests_with_spring` in the Compare output is the early warning.

### 4.3 Class-count growth as a fitness function (ILLUSTRATIVE)

Counted by reading (indicative; the Compare tool will report `main_files`): layered 46 main files, clean 73, hexagonal 59, onion 69 for the same use cases. The extra files are the price of the inner rings (ports, gateways, boundaries, presenters and mappers). A team that adopts a ring-based style should watch the ratio of "files added per feature" and agree a budget; the lab offers no verdict on what it should be. Item 1 of 17 section 8 says the point plainly: at this size the extra layers cost more than they give.

## 5. Conventions the team writes down (templates, adapt per variant)

| Area | Convention | Why | Checked by |
|---|---|---|---|
| Package placement | One package per ring or layer, named exactly as the variant's package map ([03-ARCHITECTURE.md](03-ARCHITECTURE.md)); a new class goes in the innermost ring that can hold it | the rule patterns are package patterns; a class in the wrong package escapes or trips the wrong rule | ArchUnit rules; review |
| Transactions | The ONLY classes allowed to mention `@Transactional` or `TransactionTemplate` are the ones named by ADR-007 for the variant: layered the service layer; clean `SpringTransactionBoundary`; hexagonal `SpringTransactionExecutor` (and the decorator in `bootstrap`); onion `SpringUnitOfWork` | one place to read and one place to be wrong | Compare `transactional_sites`; S06-10 |
| Framework in the core | Clean `entity`/`usecase`, hexagonal `domain`/`application`, onion `core`/`application`: no `org.springframework`, `jakarta`, `java.sql`, `javax.sql` | the point of the inner rings | FF-01, FF-03, FF-04 |
| Wiring | Core services have no annotations; they are created in the composition root (`framework.config`, `bootstrap`, `infrastructure.config`) | the core can be built with `new` in a test | review; plain tests |
| Naming | Tests that need no Spring end in `PlainTest`; tests that need a database end in `AdapterTest` and are skipped without `PB_DB_PASSWORD`; probes sit in a `probe` sub-package | `-Dtest='*PlainTest'` selects the fast set (S06-09) | `Compare` (`tests_plain`, `tests_with_spring`) |
| Error mapping | Domain exceptions carry no HTTP status; one translator in the outer ring maps them (contract: only status and `error` code are compared) | the core stays reusable | contract suite |
| Persistence adapters | An adapter implements ports of the ring it serves and nothing else; jdbc and memory never import each other (clean R4c/R4d, hexagonal R6a/R6b) | swap by property without a change in the inner rings (ADR-008) | ArchUnit; S06-06 |
| Locks | Two accounts are always locked in ascending id order | no deadlock (ADR-008) | S06-07 |
| Secrets | `PB_DB_PASSWORD` only through the environment; never on a command line, in a URL, in a log, in `env.example` | C-18 | review; secret scanning |
| ADRs | A decision that changes a rule, a ring or a transaction owner gets an ADR before the code merges | institutional memory | review |

## 6. Choosing the style for a team (a decision flow, not a verdict)

The foundation decision D-13 in [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) says: layered for small CRUD systems with stable infrastructure; clean for use-case-driven applications with a long life; hexagonal when several adapters or strict test isolation are needed; onion when the team already thinks in domain-centric layers and has agreed conventions. [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) states the criteria and the PREDICTED verdicts; [adr/ADR-016-choosing-an-architecture-decision-framework.md](adr/ADR-016-choosing-an-architecture-decision-framework.md) records the framework. The flow below is how a lead can walk a team through it in a one-hour meeting.

```mermaid
flowchart TD
  S["New service or a service that hurts"] --> Q1{"Do the business rules change more often than the infrastructure?"}
  Q1 -- "no, mostly CRUD" --> L["Start layered; add the model-free-of-Spring and no-cycles rules; revisit at the first rule that needs a test without a database"]
  Q1 -- "yes" --> Q2{"Must the rules be tested in milliseconds with no framework?"}
  Q2 -- "no" --> L
  Q2 -- "yes" --> Q3{"More than one persistence or delivery technology, now or soon?"}
  Q3 -- "yes" --> H["Hexagonal: ports in and out, adapters per technology, decorator or executor for the transaction"]
  Q3 -- "no" --> Q4{"Does the team already use ring vocabulary and agreed conventions?"}
  Q4 -- "use cases and boundaries" --> C["Clean: use case owns the transaction scope through a boundary it declares"]
  Q4 -- "domain model first" --> O["Onion: domain ring owns the unit-of-work interface"]
  H --> M["Then decide module boundaries (Week 07) before microservices (D-14)"]
  C --> M
  O --> M
  L --> M
```

Questions to ask in the meeting, with the lab's answers:

| Question | Where the lab answers it |
|---|---|
| Can the transfer rules run in a test with no Spring and no database? | layered: no for `TransferService` (needs a `JdbcClient`); clean, hexagonal, onion: yes (plain tests with fakes) (ADR-003 to ADR-006) |
| Where is the transaction decided? | the four texts of `/lab/info` and ADR-007 |
| What does it cost in files? | 46, 73, 59, 69 main files (counted by reading, indicative) for the same use cases |
| What does it do to throughput? | nothing is claimed: no measurement exists and the variants share lock order and SQL (brief section 8) |
| What stops the rule from rotting? | the ArchUnit rules, the probes, the Compare metrics (ADR-009, ADR-015) |

## 7. Communicating trade-offs

### 7.1 A template that works

"We chose X because of criterion C. It costs Y. It would be wrong if Z, and we will know because M." Every defence in [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) follows that shape.

### 7.2 Dialogue with the product manager (why a refactor with no new feature)

Meera: "Why are we spending a sprint moving the transfer rules into a use case? Nothing changes for customers."
You: "Nothing changes for customers, which is the proof it worked: the contract suite has 48 declared checks and they must stay green. What changes is the cost of the next change. Today, to test one rule we start a database. After the step, we test it in milliseconds, so the next rule change is cheaper and safer. I will ship it in four steps and each step is releasable; if the first step shows no gain we stop."
Meera: "How will I know it helped?"
You: "Two numbers: how many tests need Spring (it should fall), and how long the default test run takes. I have not measured either yet, so I will record a baseline first."

### 7.3 Dialogue with compliance (is the transfer atomic?)

Sunita: "A balance must never change without its ledger line."
You: "The debit, the credit, the transfer row and both ledger lines run in one database transaction. A scenario injects a failure after the debit and after the credit and checks that nothing is left (S06-02 on memory and S06-05 on real PostgreSQL). The audit endpoint also checks that ledger entries equal twice the transfers. What I cannot show yet: the ledger is not protected against an UPDATE by someone with database rights (17 section 8 item 12). That is a Week 03 control we have not added here."

### 7.4 Dialogue with security (the lab endpoints)

Divya: "Why does `/lab/reset` exist?"
You: "To make the tests deterministic. It answers 404 unless `pocketbank.lab.enabled=true`, and the application binds to loopback. It has no token (17 section 8 item 5), so it must never be deployed to a shared environment. The checklist for a real build removes the controller from the deployable."

### 7.5 Dialogue with SRE (what tells me which variant is running)

Arjun: "At 3 a.m. I need to know what I am looking at."
You: "`GET /lab/info` states variant, persistence, transaction placement and the armed failure point. In production we keep the idea (a version and configuration endpoint behind authentication) and drop the failure part."

### 7.6 Dialogue with a new engineer (why four copies of the same use case)

Kabir: "Why is there a layered, a clean, a hexagonal and an onion version of one transfer?"
You: "So you can compare the same behaviour in four shapes. Open the four main use-case files side by side: `TransferService`, `TransferMoneyInteractor`, `TransferMoneyService` and `TransferApplicationService`. Count where each one gets its transaction and what you would need to build it in a test. Then read the four ArchUnit rule files. The lesson is not that one wins; it is that you can say, for each, what it makes cheap and what it makes expensive."

### 7.7 Dialogue with the CTO (we have 120 microservices, why does the in-process structure matter?)

CTO: "Each service is small. Why talk about rings?"
You: "A small service still has a core and an edge. The rings decide whether the core can be tested without the framework and whether a database change touches the rules. At service size the rings cost files (item 1 of 17 section 8 says so). I would pick the shape per service by how often the rules change, and enforce it with the same tests, not with a service template nobody can read."

### 7.8 Communicating uncertainty

Say what you ran and what you did not. Nothing in Week 06 was run: use "predicted" for the green builds, give the check ID (C-01 to C-20, defined in [17-VERIFICATION.md](17-VERIFICATION.md)) that will settle it, and never present an ArchUnit API name as verified (C-02).

## 8. Delegation and estimation

### 8.1 Work packages for a team of four (ILLUSTRATIVE, each with an owner role, an input, an output and an acceptance check)

| Package | Owner role | Input | Output | Acceptance check |
|---|---|---|---|---|
| WP-1 architecture tests first | Staff engineer | the current layered code | `ArchitectureRules`, `ArchitectureTest`, probes, a frozen baseline | all rules pass on today's code with the baseline; each probe fails its rule |
| WP-2 contract suite | API owner | the HTTP contract of the service | a black-box suite that talks only HTTP and resets state | the suite passes against the unchanged service (FF-07) |
| WP-3 extract the use case | Backend engineer | `TransferService` | a plain `TransferMoney`-style class with gateway interfaces and a transaction boundary | plain tests green with fakes; WP-2 and WP-1 still green; `inner_spring_imports` for the extracted package 0 |
| WP-4 move the transaction boundary | Backend engineer | the declarative annotation | a boundary interface in the inner ring and a template-based implementation in the outer ring | rollback scenarios S06-02 and S06-05 green; `transactional_sites` lists one outer-ring file |
| WP-5 second persistence adapter | Backend engineer | the gateway interfaces | a memory adapter with snapshot rollback | contract suite green on both adapters; S06-06 signature equal |
| WP-6 pipeline gates | Platform engineer | the fitness-function table of section 4 | stages and reports, merge protection | a deliberate violating pull request fails the stage |
| WP-7 module boundaries | Tech lead | the extracted core | package and module rules (Week 07) | no cycle, no cross-module internal import |
| WP-8 durable ledger and outbox | Backend engineer with compliance | the ledger tables | immutability trigger, outbox table, relay | no lost event after a kill between commit and publish (design in [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md)) |

Delegation rules: give an owner the outcome and the acceptance check, not the implementation; keep the transfer rules, the transaction boundary and the lock order under the domain owner's review; do not run WP-3 and WP-4 in parallel by different people without agreeing the boundary interface first; WP-1 and WP-2 come before any code moves (they are the safety net).

### 8.2 Estimation (ILLUSTRATIVE person-days; ASSUMPTION: one engineer who knows the code, no external dependencies)

| Work | Estimate | Main uncertainty |
|---|---|---|
| WP-1 architecture tests and probes for one codebase of about 50 classes | 3 to 5 days | baseline size; the rule vocabulary the team needs |
| WP-2 contract suite for 8 endpoints | 4 to 6 days | strict JSON edge cases and the reset mechanism |
| WP-3 extract one use case | 3 to 5 days | hidden Spring dependencies in the service |
| WP-4 move the transaction boundary | 2 to 3 days | exception translation and the idempotency race path |
| WP-5 a second persistence adapter | 4 to 7 days | snapshot rollback and locking semantics |
| WP-6 pipeline gates | 2 to 4 days | CI platform |
| WP-7 module boundaries | 5 to 10 days | shared data |
| WP-8 durable ledger and outbox | 8 to 12 days | the relay and consumer idempotency |

Add a review and test allowance of at least a third. These numbers are not measurements and not benchmarks; replace them with your team's history.

## 9. Risk register

| ID | Risk | Likelihood (ESTIMATE) | Impact | Mitigation | Evidence in this repository |
|---|---|---|---|---|---|
| R-01 | A rule silently checks nothing (typo in a package name, an empty import, an optional layer) | Medium | High: false confidence | guard tests, a probe per rule, review of every rule change | the guard tests; [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md); 17 section 8 item 17 |
| R-02 | A probe imports only the violating class, so a rule that judges the accessed side passes | Medium | Medium | probes import both ends (onion probes were fixed for this) | 17 section 8 items 17 and 24 |
| R-03 | The transaction ends up in two rings | Medium | High: rollback does not cover the whole transfer | one owner per variant, Compare `transactional_sites`, S06-10 | ADR-007; S06-02 and S06-05 |
| R-04 | A persistence adapter diverges from the other (ordering, ids, rollback) | Medium | Medium to High | the same contract on both adapters, S06-06 | 17 section 8 items 18 and 19; ADR-008 |
| R-05 | The layered variant is copied for a domain with rich rules because it is quicker | Medium | Medium: cost of change later | the testability finding written in ADR-003; the staged migration | 17 section 8 items 1 and 3 |
| R-06 | Ceremony: ports and gateways with one implementation | Medium | Low to Medium (cost of change) | an interface needs two implementations or a test fake to earn its place; section 11 | 17 section 8 item 1 |
| R-07 | ArchUnit 1.4.1 or the build-helper plugin do not behave as the generated code expects | Medium until C-02, C-03 run | Medium (nothing builds) | run the checks before relying on any rule | 17 section 8 items 8 and 13; C-02, C-03 |
| R-08 | The database-backed tests fail instead of skipping when `PB_DB_PASSWORD` is set but no database answers | Medium | Low (noise) | a TCP-check condition (not implemented) | 17 section 8 item 15 |
| R-09 | No authentication: the lab surface or the API reaches a shared network | Low locally, High if deployed | High | loopback, flag off by default; add authentication before any deployment | 17 section 8 item 5 |
| R-10 | Idempotency keys never expire or scope | Certain in the lab | Medium in production | policy, TTL, scoping by caller | 17 section 8 item 4 |
| R-11 | Audit summary flickers under concurrent transfers in the clean variant | Low | Low | read audit in a snapshot transaction | 17 section 8 item 19 |
| R-12 | Readers take a prediction as a result | Medium | Medium | status line on every document; measurement tables blank | all documents |

## 10. Code review for architecture-sensitive changes

### 10.1 Checklist

1. Which ring or layer does each new class live in, and does a rule already cover that package?
2. Does any inner-ring class import a framework, `jakarta` or `java.sql` type (FF-03, FF-04)?
3. Does the change add, move or remove a place that opens a transaction (`transactional_sites`)? If yes, is there an ADR?
4. Does a new adapter implement a port of the inner ring and nothing more? Does it import another adapter?
5. Does a new rule come with a probe, and does the probe import both ends if the rule judges the accessed side?
6. Does the contract suite still pass on memory and, if an adapter changed, on jdbc?
7. Are new tests plain where they can be (no Spring import), and named `PlainTest`?
8. Does an error path return the contract error body (exactly `status`, `error`, `message`) and never an exception class?
9. Did anything weaken a rule (a new `resideOutsideOfPackages`, a wider allow-list)? Treat it as an architecture change.
10. Is a secret anywhere it should not be (command line, URL, log, `env.example`)?

### 10.2 Exercises (find the defect in each fragment; the answers follow)

E1. A pull request adds this to a layered controller "for a quick read":

```java
@GetMapping("/accounts/{id}/balance-only")
public long balance(@PathVariable String id, AccountRepository accounts) {
    return accounts.findById(id).orElseThrow().balanceMinor();
}
```

E2. A pull request adds a transaction annotation to the plain hexagonal service:

```java
@Transactional
public class TransferMoneyService implements TransferMoneyUseCase { /* unchanged */ }
```

E3. A new rule is added to the clean variant's rules:

```java
noClasses().that().resideInAPackage("..entitiy..")
    .should().dependOnClassesThat().resideInAnyPackage("org.springframework..")
```

E4. A pull request "avoids lock waits" in a jdbc adapter of the hexagonal variant:

```java
// inside JdbcAccountAdapter, a driven adapter
private final TransactionTemplate own = new TransactionTemplate(txManager);
public void saveAccount(Account a) {
    own.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    own.executeWithoutResult(s -> jdbc.sql("UPDATE accounts SET balance_minor = :b WHERE id = :i")
        .param("b", a.balanceMinor()).param("i", a.id()).update());
}
```

E5. A probe test for the onion rule `onionRings` is written like this:

```java
JavaClasses probe = new ClassFileImporter().importClasses(CoreServiceUsesApplicationProbe.class);
ArchRule rule = ArchitectureRules.onionRings();
assertThrows(AssertionError.class, () -> rule.check(probe));
```

Answers.

E1. The controller depends on a repository: the layered rule `webMustNotDependOnRepository` (and `layeredDependenciesPointDownward`) fails on the production import, and the probe `WebUsesRepositoryProbe` shows the same shape. It also skips the transaction and the business rules of the service layer. The review comment is the rule's own `because` text. The fix is a method on the service. Mechanical check: yes (an import rule). Scenario: S06-08.

E2. Two defects. First, a Spring import now sits in `application` (hexagonal rules R2 and R3 fail). Second, and worse in production: the class is created with `new` in `UseCaseConfig`, so Spring never proxies it and the annotation does nothing; with jdbc an `AFTER_DEBIT` failure would leave the debit committed because each statement auto-commits. The decorator and `SpringTransactionExecutor` exist precisely so the core carries no transaction code. Mechanical check: R2, R3 (static); the rollback itself is checked only by S06-02 and S06-05 on a real database.

E3. The package name is misspelled (`entitiy`), so the `that()` selection is empty and the rule has nothing to judge. Whether ArchUnit 1.4.1 fails an empty selection by default is UNVERIFIED (C-02); do not rely on it. The defence is the lab's pair: a guard test that the import is not empty, and a probe that proves the rule can fail. Note also that this rule is redundant with R6 of the lab (R6 uses `resideInAnyPackage("..entity..", "..usecase..")`).

E4. `REQUIRES_NEW` runs each balance update in its own committed transaction, so a failure after the debit rolls back the outer transaction but not the debit: money is lost from `ACC-A`, `balanced` becomes false. It passes on `memory` (the snapshot unit of work still wraps everything) and fails on jdbc: the classic "adapter swap changes behaviour". No ArchUnit rule catches it (hexagonal R5 allows `org.springframework..` in adapters). What catches it: S06-02 and S06-05 (jdbc), the contract suite on jdbc, and `transactional_sites` showing a second site (FF-05, S06-10). This is incident INC-03 in [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md).

E5. The probe imports only the violating class, not the accessed production class. Rules that judge the accessed side (`layeredArchitecture`, `onionArchitecture`) only see imported classes, so the rule PREDICTABLY finds no violation (the application class is not in the import), `rule.check` does not throw, and the probe test goes red even though the rule is fine: a false alarm that teaches the team to distrust the probes. Judge each probe the other way round too: a probe test that stays green must be green because the violating dependency was seen, which is why the probe must contain the dependency target. The fix in the lab: import both ends (17 section 8 items 17 and 24).

## 11. Incident communication for an architecture-caused incident

### 11.1 Structure of a status message

What happened (customer words), what is the impact (counts and amounts, labelled), what we did (one line), what we need from the reader, when the next update comes.

### 11.2 Example, internal update (fictional, ILLUSTRATIVE times)

"14:10 UTC. Transfers on the staging service are answering 500 `transfer_failed` after the 13:40 deploy. Impact: staging only; `balanced` is false on the audit summary. Cause under investigation: the failing scenario is the PostgreSQL rollback scenario S06-05, which suggests a transaction boundary changed. We rolled the staging environment back to the previous build at 14:05. Next update at 14:40."

### 11.3 After the incident

Blameless write-up using the template of [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md); every incident gets a prevention that is a test or a rule, not a reminder.

## 12. Mentoring prompts

1. "Open `TransferService` and `TransferMoneyInteractor`. List every import that is not `java.*`. What does the difference tell you about testing?"
2. "Why does hexagonal have no transaction port while clean has `TransactionBoundary` and onion has `UnitOfWork`? Where is each implemented?"
3. "Write a probe class for one rule. Which class must the probe test also import, and why?"
4. "Run the Compare tool on a variant you write yourself and explain `transactional_sites`."
5. "What would make you remove a port?" (answer: no second implementation, no test fake that needs it, no foreseeable swap.)
6. "Which of the four variants does the contract test treat differently?" (answer: layered runs it only with a database.)

## 13. Team working agreement (template)

1. A failing architecture test is fixed in the code, not in the rule, unless an ADR says otherwise.
2. A new rule ships with its probe and its guard.
3. Core classes carry no framework annotation.
4. Only the named classes open transactions.
5. Tests that can be plain are plain.
6. We say "predicted" until a check has run.
7. A secret never appears on a command line.
8. The contract suite is the definition of the API; message texts are free, codes and statuses are not.

## 14. How to use this file in the week

Read sections 2 to 4 on the day you read the ArchUnit rules; do the exercises of section 10 on the day you write a probe; use section 6 on the day you write the decision defence; keep section 9 next to [17-VERIFICATION.md](17-VERIFICATION.md) section 8.

### One-line defences (practice aloud)

- "Rules are checked by machines, conventions by reviewers, judgments by owners with an ADR."
- "A rule without a probe is a hope."
- "The transaction has exactly one owner per variant, and Compare lists it."
- "I promote a judgment to a convention after the second explanation and a convention to a rule after the second violation."
- "I predict green; the checks C-01 to C-20 decide."
