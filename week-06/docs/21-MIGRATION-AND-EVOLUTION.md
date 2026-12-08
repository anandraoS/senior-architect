# 21 - Migration and evolution (Week 06, PocketBank Architecture Lab)

Status: GENERATED / NOT EXECUTED. Nothing described here was run. No migration was performed: the four variants are four independent greenfield builds of the same use case, and this document describes how a team would move a layered application toward ports and adapters (and from there toward modules, a durable ledger and an outbox) using the variants as the "before" and "after" pictures. Durations and costs are ILLUSTRATIVE person-days (ASSUMPTION: one engineer who knows the code), counts are PREDICTED or COUNTED BY READING, every command is marked "verify on the Mac" and every statement about ArchUnit 1.4.1, Spring Boot 4, Spring Modulith or a database feature is UNVERIFIED. No claim is made that the target is faster; the migration is justified by testability, coupling and the cost of change, never by throughput (brief section 8). Known defects are cited as "17 section 8 item N". Everything is fictional and simulated.

Related: [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md), [08-RUNBOOK.md](08-RUNBOOK.md), [09-SCENARIOS.md](09-SCENARIOS.md), [10-TESTING.md](10-TESTING.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [15-LEADERSHIP.md](15-LEADERSHIP.md) (staged adoption of rules, work packages WP-1 to WP-8), [17-VERIFICATION.md](17-VERIFICATION.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [adr/ADR-003-layered-variant-and-its-honest-weaknesses.md](adr/ADR-003-layered-variant-and-its-honest-weaknesses.md), [adr/ADR-005-hexagonal-variant-ports-and-adapters.md](adr/ADR-005-hexagonal-variant-ports-and-adapters.md), [adr/ADR-007-transaction-placement-per-variant.md](adr/ADR-007-transaction-placement-per-variant.md), [adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md](adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md), [adr/ADR-009-archunit-core-library-rules-and-violation-probes.md](adr/ADR-009-archunit-core-library-rules-and-violation-probes.md), [adr/ADR-010-shared-black-box-contract-suite.md](adr/ADR-010-shared-black-box-contract-suite.md), [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (decisions D-13, D-14, D-24 migration style), [../../00-foundation/ROADMAP.md](../../00-foundation/ROADMAP.md).

## 1. Triggers: when to change the architecture

Do not migrate because a style is fashionable. Migrate when a measured signal crosses a threshold the team agreed in advance. The thresholds below are ILLUSTRATIVE placeholders; replace them with your own.

| Trigger | Signal (where it is read) | Illustrative threshold | Response |
|---|---|---|---|
| Rules cannot be tested without a database | the share of rule tests that need `PB_DB_PASSWORD`; the test-cycle time of a rule change ([19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) section "Cost of a change") | rule-change cycle above 60 s, or more than half the rule tests need a database | extract the use case (step 2) |
| Controllers or other edges reach data directly | the layered probe's rule `webMustNotDependOnRepository` red, or a PR that adds a web-to-repository dependency | any new violation | architecture tests first (step 1), then the ports |
| A second store or test double is needed | a requirement for an in-memory mode, a second database, an external ledger | the first concrete requirement | introduce the output ports (step 3) and an adapter |
| Business rules change faster than infrastructure | rule changes per week against store changes per week | above 3 to 1 for two quarters | rings are worth their file cost |
| Framework upgrades hurt | the number of business classes that import `org.springframework` (`inner_spring_imports` for the business package) | more than 10, or growing | step 2 and step 4 |
| Transactions sit in two places | `transactional_sites` lists more than the agreed files | two or more owners | step 5 |
| The service is ready to be cut by capability | one use-case class edited by many teams; a set of classes that change together | merge conflicts per week above a threshold | modules (section 5) |
| Ledger obligations appear | audit, regulator or finance asks for immutability, replay or events | the first written requirement | durable ledger and outbox (section 6) |

Counter-triggers (do NOT migrate): a CRUD service with trivial rules and one database for its life; a prototype that will be thrown away; a team without agreed conventions for the target style (the vocabulary of clean and onion overlap, and a mixed codebase is worse than either: [15-LEADERSHIP.md](15-LEADERSHIP.md)); a time when no one can own the architecture tests. Item 1 of 17 section 8 says it plainly: at this size the extra layers cost more than they give.

## 2. Strangler-style migration from layered to ports and adapters

Foundation decision D-24 in [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md): a strangler fig keeps the system running while ownership of behaviour moves piece by piece behind a seam, and rollback is by routing. Inside one process the "routing" is a seam in the composition root and a property, not a proxy in front of two deployments; and for a transfer, which moves money, there is NO shadow mode that writes twice (see section 2.9).

### 2.1 The current state (the layered variant, what exists)

| Aspect | Layered today (read from the code) |
|---|---|
| Packages | `web`, `service`, `repository`, `model`, `config` |
| Business logic | `service.TransferService.transfer` (193 lines in the class), `@Service` and `@Transactional`; `AccountService`, `AuditService` also annotated |
| Data access | concrete `@Repository` classes `AccountRepository`, `TransferRepository`, `LedgerRepository` over `JdbcClient`; no interfaces |
| Transaction | declarative on the service; the same-key race recovery sits in `web.TransferController` because it must start a new transaction from outside the proxy |
| Seams | `service.FaultPoint` is the only interface; `config.LabFaultPoint` implements it |
| Persistence modes | jdbc only; `memory` is refused at start |
| Spring in the service layer | 10 imports (PREDICTED by the Compare tool, counted by reading: `AccountService` 2, `AuditService` 3, `StartupChecks` 3, `TransferService` 2) |
| Tests | 92 own declared tests, 23 of them database-backed, plus the contract suite that needs the database for this variant |

### 2.2 The target (the hexagonal variant) and the alternatives

The target below is the hexagonal variant because its steps map one-to-one onto the layered classes. Clean and onion are reached by the same steps with different names and a different owner of the transaction boundary (section 2.8). The tool for comparing before and after is the Compare tool (`bash scripts/compare.sh --format flat`): `inner_files`, `inner_spring_imports`, `transactional_sites`, `ports_or_interfaces`, `tests_plain`, `tests_with_spring`.

Class map, layered to hexagonal (all names exist in the files; check with the links in [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md)):

| Layered | Hexagonal | What changes |
|---|---|---|
| `web.TransferController` | `adapter.in.web.TransferController` | calls the input port only; the race recovery leaves the controller |
| `service.TransferService.transfer` | `application.service.TransferMoneyService` (plain class) behind `application.port.in.TransferMoneyUseCase`, wrapped by `bootstrap.TransactionalTransferUseCase` | annotations removed; the transaction becomes a decorator; recovery moves into the decorator |
| `service.TransferService.validate` (static) and the checks in `transfer` | `domain.TransferPolicy` (`requireAmountInRange`, `requireDistinctAccounts`, `requireFunds`, `debit`, `credit`, `requestHash`) | pure functions, plain tests |
| `service.IdempotencyHasher` | `TransferPolicy.requestHash` (clean: `entity.RequestFingerprint`; onion: `core.service.IdempotencyHasher`) | moves into the innermost ring |
| `repository.AccountRepository` | `application.port.out.LoadAccountsPort` and `SaveAccountsPort`, implemented by `adapter.out.persistence.jdbc.JdbcAccountAdapter` | extract interface, move class |
| `repository.TransferRepository` | `application.port.out.TransferStorePort`, `JdbcTransferStoreAdapter` | the same |
| `repository.LedgerRepository` | `application.port.out.LedgerPort`, `JdbcLedgerAdapter` | the same |
| `service.FaultPoint`, `FailurePoint` | `application.port.out.FaultPort`, `FailurePoint`; `adapter.out.fault.LabFaultAdapter` | the seam is already almost a port |
| `model.*` (records, exceptions) | `domain.*` (`Account`, `Transfer`, `LedgerEntry`, `DomainException`) | the model is already Spring free (rule: `modelMustNotDependOnSpring`) |
| `config.AppConfig` | `bootstrap.UseCaseConfig`, `bootstrap.PersistenceConfig` | the composition root creates the plain services with `new` |
| `service.StartupChecks` (Spring `InitializingBean`) | `bootstrap.StartupChecks` | leaves the business package |
| `repository.SchemaInitializer` | `adapter.out.persistence.jdbc.SchemaInitializer` | moves with the adapter |
| `web.LabController` | `bootstrap.LabController` | lab driving adapter |

### 2.3 The steps at a glance

```mermaid
flowchart TD
  S0["Step 0: safety net: contract suite, rollback scenarios, Compare baseline"] --> S1["Step 1: architecture tests first, frozen baseline, probes"]
  S1 --> S2["Step 2: extract the use case: input port and pure domain policy"]
  S2 --> S3["Step 3: introduce output ports in front of the repositories"]
  S3 --> S4["Step 4: new plain application service on the ports (the new branch)"]
  S4 --> S5["Step 5: move the transaction boundary to the composition root"]
  S5 --> S6["Step 6: move repositories into adapters, add the memory adapter"]
  S6 --> S7["Step 7: tighten the rules, empty the baseline"]
  S7 --> S8["Step 8: delete the old classes, end the strangler"]
  S2 -. "stop here if the goal is testing the rules without a database" .-> E1["Stop 1"]
  S3 -. "stop here if the goal is a store seam only" .-> E2["Stop 2"]
  S6 -. "stop here if the goal is swapping the store" .-> E3["Stop 3"]
```

| Step | Input | Change | Validation | Rollback | Duration (ILLUSTRATIVE person-days) |
|---|---|---|---|---|---|
| 0 | the running layered service | none in the code; add the contract suite and the rollback scenarios against it; record the baseline | contract suite green on jdbc; S06-02, S06-05, S06-07 green; Compare output saved | n/a | 2 to 3 |
| 1 | step 0 | architecture rules with a frozen baseline, probes per rule | `ArchitectureTest` green with the baseline; each probe red on its rule (S06-08 style) | delete the tests | 3 to 5 |
| 2 | step 1 | input port interface, command and result records, pure `TransferPolicy`, plain tests | plain tests green; contract unchanged | revert the commit | 3 to 5 |
| 3 | step 2 | extract output port interfaces from the repositories; repositories implement them | compile; contract unchanged; `ports_or_interfaces` rises | revert | 2 to 4 |
| 4 | step 3 | a plain application service using only ports and the policy, created in the composition root, selectable by a property | the same contract and scenarios pass with either implementation; plain tests with fakes | switch the property back | 3 to 5 |
| 5 | step 4 | remove `@Transactional` from the new path, add the decorator and executor in the composition root, move the race recovery into the decorator | S06-02, S06-05 on jdbc; `transactional_sites` lists the agreed files | switch the property back | 2 to 3 |
| 6 | step 5 | move classes into adapter packages; add a memory adapter with snapshot rollback | contract on memory and jdbc; S06-06 signature equal | revert the move | 4 to 7 |
| 7 | step 6 | add rules: no Spring in `domain` and `application`, adapters independent, no cycles; empty the baseline | `ArchitectureTest` green with an empty baseline; S06-09 style Compare check: `inner_spring_imports` 0 | relax a rule only by ADR | 1 to 2 |
| 8 | step 7 | delete `TransferService` and its tests once nothing calls it | full suite and scenarios | git revert | 1 |

Total ILLUSTRATIVE: 21 to 35 person-days for one use case and three tables, not counting review (add at least a third). Compare the lab's own numbers in [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md): this is a one-off cost against a per-change cost that was predicted to rise, not fall, at this size (17 section 8 item 1).

### 2.4 Step 0: the safety net (before any code moves)

What to build: the shared black-box contract (the lab's `ContractSuite`, 48 declared tests, talks only HTTP and resets state through the lab endpoint) and the scenario checks that need a real database (S06-02 and S06-05 rollback, S06-07 concurrency). In the lab these already exist for the layered variant; in a real codebase they are the first work package (WP-2 of [15-LEADERSHIP.md](15-LEADERSHIP.md)).

```bash
# working directory: week-06 (verify on the Mac; every step needs Maven resolution and Docker, C-01 to C-03, C-10)
bash scripts/build.sh layered
bash scripts/db-up.sh
bash scripts/test.sh layered --with-db                      # contract on jdbc plus the layered service tests
bash scripts/run-scenario.sh S06-05                         # real rollback
bash scripts/run-scenario.sh S06-07                         # opposite transfers and same-key burst
bash scripts/compare.sh --format flat > .run/baseline-compare.txt    # the "before" picture (.run is not committed)
```

Rule: no step starts while the safety net is red; a red net after a step means roll the step back, do not "fix the test".

### 2.5 Step 1: architecture tests first

Reason: a rule written before the move makes every later step safe, and a frozen baseline lets you adopt it without a big-bang cleanup ([15-LEADERSHIP.md](15-LEADERSHIP.md) section "Introducing architecture rules to a team that has none"). Start with the rules the layered variant already states (layers point downward, web does not use repository, no cycles, model free of Spring) and add one per step as the target ring appears. Each rule gets a probe class that violates it and a probe test, with the import including the accessed production class for the layered rule (17 section 8 item 17). Guard tests assert the import is not empty ([20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) INC-06).

```bash
# working directory: week-06 (verify on the Mac)
bash scripts/run-scenario.sh S06-08          # the lab's version: rules pass, probes fail as intended, counts asserted
```

### 2.6 Step 2: extract the use case

1. Define the input port as a Java interface with one method and records for command and result (hexagonal: `TransferMoneyUseCase` with `Command` and `Result`).
2. Move the pure rules into a static policy class in a new `domain` package: amount range, distinct accounts, the funds check, producing the debited and credited accounts, the request fingerprint. Layered already has two pure pieces to start from: `TransferService.validate` (static) and `IdempotencyHasher`.
3. Write plain tests for the policy first (in the lab: `TransferPolicyPlainTest`); they need no Spring and no database.
4. Make `TransferService` implement the port and delegate the pure checks to the policy, so the controller can already depend on the interface. At this point the old class still has its annotations and repositories.

Stop condition 1: if the goal was only "test the rules without a database", the policy plus plain tests may be enough; the use case itself stays a thin orchestrator in the service layer. Count the benefit with `tests_plain` and the rule-change cycle time.

### 2.7 Step 3: introduce output ports

Extract an interface from each concrete repository (`LoadAccountsPort` and `SaveAccountsPort` from `AccountRepository`, `TransferStorePort` from `TransferRepository`, `LedgerPort` from `LedgerRepository`) with exactly the methods the use case calls. Let the repositories implement them. Do not move packages yet: "extract interface" is a safe refactoring, the compiler guards it, and the Compare key `ports_or_interfaces` rises from 1 (layered) toward the hexagonal count. Keep the idempotency-race exception type in the port package, because the decorator will catch it later (hexagonal: `application.port.out.IdempotencyRaceException`).

Design rule for a port: it speaks in domain terms (accounts, transfers, ledger entries), not in rows, SQL or Spring types; the lock is expressed as "load the pair for update" (`loadPairForUpdate`), never as a SQL fragment; ordering of the two rows is the adapter's responsibility (ADR-008).
### 2.8 Step 4: the new application service beside the old one (the strangler seam)

Write the new plain service (hexagonal: `TransferMoneyService`) so that it depends only on the input and output ports and on the policy. It has no annotations and no Spring imports. Order of work inside `transfer`, which the contract fixes and the lab keeps identical in every variant:

1. validate amount and distinct accounts (policy);
2. compute the fingerprint (SHA-256 of `from|to|amount`);
3. look up the idempotency key; on a stored transfer answer a replay (200 with `Idempotent-Replay: true`) or a key reuse (422 `idempotency_key_reused`);
4. load both accounts for update through one port call that locks in ascending id order (adapter duty);
5. re-check the key after the lock (17 section 8 item 24: layered and clean already did this; hexagonal and onion were fixed to do it; without it a same-key duplicate waiting on the lock is answered `insufficient_funds`, see INC-05 in [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md));
6. apply the policy (funds, debit, credit), save both accounts, write the transfer, write the two ledger entries, consult the fault port after the debit and after the credit;
7. return the result.

The seam: in the composition root, create both implementations and choose with a property (for example `pocketbank.migration.use-case=legacy|ports`; this property does NOT exist in the lab and is a design proposal for a real migration). The controller depends on the input port in both cases. Both implementations run against the SAME tables, which is safe because both take the same row locks, so concurrent use of the old and the new path still serialises correctly.

Rules of the seam:

| Rule | Reason |
|---|---|
| One implementation handles a given request; never both | a transfer moves money; running both "in shadow" would write twice or lock twice |
| The switch is a process-wide property, not a per-request flag, until the new path has run the full contract | a per-request canary on money paths needs a decision on fingerprints and replay across paths first |
| Both paths share one idempotency table and one fingerprint function | a key stored by one path must replay on the other |
| The contract suite and the scenarios run against BOTH settings in the pipeline | the suite is the definition of "same behaviour" (ADR-010) |
| The old class is frozen: only security or correctness fixes, mirrored in both | otherwise the paths diverge (the lab's own example: the post-lock key re-check existed in two variants and was missing in two until the review fix, 17 section 8 item 24, INC-05) |

Validation for step 4: run the contract once per setting; run S06-02, S06-05 and S06-07 once per setting; compare the response bodies of the two settings in the contract (they are already asserted equal in the suite for the four variants; the `transfer` result fields and error codes are the contract).

```bash
# verify on the Mac (both settings need the property wired in the real project; the lab has no such property)
bash scripts/test.sh layered --with-db
# after wiring the proposed property, repeat with the other value and diff the results
```

### 2.9 Why there is no shadow mode for a transfer

A common strangler tactic is to run the new path "in shadow" and compare. For a read that is sound. For a transfer it is not, because the new path would have to write: the debit and credit, the transfer row and two ledger entries. Two options exist and both are weak:

| Option | Problem |
|---|---|
| Run the new path against a rolled-back transaction and compare the results | the rolled-back run still takes row locks; the extra lock time is PREDICTED to lengthen waits under contention, and it only compares what the old path did before commit |
| Run the new path against a copy of the database | the copy drifts; the comparison is of two different states |

Therefore the lab-style safety net replaces shadowing: the contract suite compares behaviour at the HTTP edge, the rollback scenarios compare the store state ("signature") after a failure, and the property switch gives a one-command rollback. For a read model (balance and audit queries) a real shadow comparison is reasonable, and the same seam can host it.

### 2.10 Step 5: move the transaction boundary

Today (layered): `@Transactional` on `TransferService.transfer`; the race is caught outside the proxy, in `web.TransferController.executeWithRaceRecovery`, which then calls `transfers.replayAfterRace(command)`, a method with its own transaction. That placement is why the controller holds business recovery (an observation that is not in 17 section 8; it is recorded in the defects section of [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md)).

Target (hexagonal): the plain service has no annotation; a decorator on the input port calls `executor.inTransaction(...)`; on `IdempotencyRaceException` it runs the use case once more in a fresh transaction, which finds the stored transfer and answers a replay or a key reuse. A second race is not retried (decorator Javadoc). The executor is a two-method seam implemented in the composition root with Spring's `TransactionTemplate` (`bootstrap.SpringTransactionExecutor`).

| Sub-step | Action | Validation |
|---|---|---|
| 5.1 | add `TransactionExecutor` (functional interface) and its Spring implementation in the composition root | compile; unit test of the decorator with a fake executor (plain test) |
| 5.2 | add the decorator, wire it in the config for the new path only | contract with the new path |
| 5.3 | move the race catch from the controller into the decorator for the new path; leave the old path as it was | S06-07 same-key burst on both settings; the contract's same-key tests |
| 5.4 | delete the controller's catch only when the old path is deleted | `transactional_sites`: from "service layer annotations" to the composition root files |
| 5.5 | add the plain test that proves the retry is exactly once (a fake executor that throws the race once, then twice) | plain tests |

Pitfalls (the first is INC-03 in [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md); the others follow the same pattern):

- A `@Transactional` method called from a class created with `new` is not proxied: the annotation is silently inert. The decorator pattern avoids the annotation entirely, so nothing silent is left. Predicted symptom if you get it wrong anyway: the S06-05 rollback scenario fails with a half-done debit.
- Putting the retry INSIDE the first transaction (a catch in the use case) does not work: after a unique violation the transaction is aborted; the retry must start a new one. That is why the decorator, not the service, owns the retry.
- Keeping `@Transactional` on the adapter methods in addition to the decorator hides which layer owns the boundary and makes the count `transactional_sites` ambiguous. Pick one owner (ADR-007).

The alternatives named in the other variants: clean puts a `TransactionBoundary` port in the use-case ring and implements it in the framework ring (`framework.config.SpringTransactionBoundary`); onion defines a `UnitOfWork` interface in the domain ring and implements it in infrastructure (`SpringUnitOfWork`, `MemoryUnitOfWork`). The steps are the same; only the interface owner and the name differ. Choose by who should know "a transaction exists": the use case (clean), the domain (onion) or nobody inside (hexagonal decorator). ADR-007 gives the reasons and the costs.

### 2.11 Step 6: move the repositories into adapters, add the memory adapter

1. Move each repository into an adapter package (`adapter.out.persistence.jdbc`), rename with the "Adapter" suffix, keep the SQL byte for byte. Moving is mechanical; the compiler and the contract check it.
2. Keep the lock statement exactly as is: `SELECT ... WHERE id IN (?, ?) ORDER BY id FOR UPDATE` (all four variants add `COLLATE "C"` so that the SQL order equals the byte order; a migration must keep that clause in the moved copy and test it, S06-07 opposite-direction transfers). The point of the ordering is that two opposite transfers take the same rows in the same order and cannot deadlock (ADR-008).
3. Add a memory adapter as the first consumer of the new seam: one global `ReentrantLock`, a snapshot of the maps taken before the transaction body, and restoration on any exception (the lab's `MemoryStore` or `MemoryUnitOfWork`). Cost: O(state) per transfer, which is a teaching device, not a design to ship (17 section 8 item 2 and [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) section "Memory snapshot cost").
4. Run the same contract suite against `memory` and `jdbc`. The scenario S06-06 compares the rollback signature between modes. Sequence numbers are the known difference: memory restores the counter on rollback and jdbc does not, so the next id after a rolled-back transfer differs; the contract deliberately does not assert the next id (17 section 8 item 18 and INC-04 of [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md)).

Why a second adapter is the real test of a port: if the memory adapter can pass the contract without the use case changing, the port is the right shape. If the use case has to know "we are in memory" (for instance to skip a lock), the port leaks, and the right response is to fix the port, not to add a flag.

### 2.12 Step 7: tighten the rules and empty the baseline

Add the rules that the finished target makes true, one at a time, each with a probe and a guard:

| Rule (hexagonal names) | Probe location convention (a sub-package beside each ring, see the defects section of [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md)) |
|---|---|
| `domain` depends on nothing outside itself and the JDK | `core/model/probe` style |
| `application` must not depend on Spring or on any adapter | beside `application` |
| adapters must not depend on each other | `adapter/in/web/probe` |
| input adapters must reach the core only through input ports | the same probe sub-package |
| no cycles between top-level packages | one probe with a cycle |
| `bootstrap` is the only place that may see everything | a probe in an adapter that imports `bootstrap` |

Rules judging the accessed side need both ends in the class import (17 section 8 item 17), and each rule needs a guard that the selection is non-empty. A lab observation: the hexagonal variant has no dedicated non-empty guard test of its own beyond the probes (see the defects section of [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md)); a real migration should add one for every rule. Empty the baseline: when the frozen list of known violations is empty, delete the baseline file and make any new violation a build failure ([15-LEADERSHIP.md](15-LEADERSHIP.md) stage 4 and 5).

### 2.13 Step 8: end the strangler

Delete the old service and its tests only when: nothing references it (compile), the contract and scenarios have run green on the new path for an agreed period in the pipeline (ASSUMPTION: two weeks of runs), the property has been "ports" in every environment for that period, and the Compare picture shows the expected movement (`inner_spring_imports` for the business package at 0, `transactional_sites` at the agreed composition-root files, `ports_or_interfaces` up, `tests_plain` up). Remove the property in the same commit. A migration with a permanent switch is a fork, not a migration.

### 2.14 The Compare picture before and after (counts from the lab, read by hand, UNVERIFIED until `scripts/compare.sh` runs)

| Key | Layered (before) | Hexagonal (after) | Meaning |
|---|---|---|---|
| main_files | see the tool output | see the tool output | the cost of the extra seams |
| inner_spring_imports | 10 in the service package (counted by reading) | 0 expected for `domain` and `application` | the point of the move |
| transactional_sites | the service classes carrying the annotation | the composition-root files only | one owner |
| ports_or_interfaces | 1 (`FaultPoint`) plus the nested interface count the tool finds | higher | seams for tests and stores |
| tests_plain | the layered plain tests | more | rules testable without Spring |

The measurement table for a real migration stays blank until measured:

| Measure | Before | After | Source |
|---|---|---|---|
| Rule-change test cycle (seconds) | | | stopwatch, three runs, median |
| Files changed by one new rule | | | `git diff --stat` |
| Business classes importing the framework | | | Compare tool |
| Time to onboard one engineer to the first change (hours) | | | onboarding log |
| Escaped defects in the transfer path per quarter | | | issue tracker |

## 3. Compatibility rules during the migration

| Surface | Rule | Check |
|---|---|---|
| HTTP contract | unchanged: paths, status codes, error codes, the `Idempotent-Replay` header, the lab endpoints gated by `pocketbank.lab.enabled` | the contract suite (ADR-010) |
| Database schema | unchanged in steps 0 to 8; no migration of tables is part of the move | the schema script is plain-tested (`SchemaScriptPlainTest` in the layered variant) and S06-05 reads the real tables |
| Idempotency data | the same fingerprint (SHA-256 of `from|to|amount`) so keys stored before the move replay after it | the contract's key reuse and replay tests (S06-03) |
| Lock order | ascending account id | S06-07 |
| Error mapping | the same status and `error` code for the same cause (for example `insufficient_funds` 422, `idempotency_key_reused` 422, `account_not_found`, `same_account`, `invalid_amount`; the body is exactly status, error, message) | the contract suite and ADR-013 ([adr/ADR-013-error-mapping-parity-and-strict-json.md](adr/ADR-013-error-mapping-parity-and-strict-json.md)) |
| Configuration | existing properties keep their names; new properties default to the safest value | `PocketBankProperties` plain tests |
| Secrets | the database password only through `PB_DB_PASSWORD` (generated into `.run/db-password`), never in a file you commit | scripts; C-17 style checks |
| Lab endpoints | absent unless `pocketbank.lab.enabled=true`; the production profile keeps them off | StartupChecks plain tests; S06-11 (not for layered lab-off, and no Java test covers the lab-off 404); INC-08 of the incident file |

## 4. Clean and onion as the target instead of hexagonal

The step order does not change; the names and the owner of the transaction interface do.

| Step | Clean target | Onion target |
|---|---|---|
| 2 input port | `usecase.TransferMoney` (implemented by `usecase.TransferMoneyInteractor`) with `execute(TransferRequest, TransferOutputBoundary)`; the result leaves through the output boundary (a presenter, `adapter.web.TransferPresenter`), not a return value (17 section 8 item 16) | `application.TransferApplicationService` is a concrete application service; the lab has no separate input interface for it (read from the file list; see [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md)) |
| 2 pure rules | `entity.TransferRules`, `entity.RequestFingerprint` and the entities in `entity` | `core.service.TransferDomainService`, `core.service.IdempotencyHasher` and the model in `core.model` |
| 3 output ports | gateway interfaces in the use-case ring, in the package `usecase` itself (`AccountGateway`, `TransferGateway`, `LedgerGateway`, `FixtureGateway`) | repository interfaces in the domain ring (`core.repository`) |
| 5 transaction | `usecase.TransactionBoundary` owned by the use-case ring, implemented in `framework.config.SpringTransactionBoundary` (jdbc) and `adapter.persistence.memory.MemoryTransactionBoundary` (memory) | `core.repository.UnitOfWork` owned by the domain ring, implemented by `infrastructure.config.SpringUnitOfWork` (jdbc) and `infrastructure.persistence.memory.MemoryUnitOfWork` (memory) |
| 6 adapters | `adapter.persistence.jdbc` and `adapter.persistence.memory` (class suffix `Gateway`) | `infrastructure.persistence.jdbc` and `infrastructure.persistence.memory` (class suffix `Repository`) |
| 7 rules | the dependency rule: source dependencies point inward, checked with layer rules | `onionArchitecture()` in ArchUnit, with the guard that the optional layers exist |

Choosing between the three is a team-vocabulary decision more than a technical one ([18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) CMP-01, decision flow in [15-LEADERSHIP.md](15-LEADERSHIP.md)). The one real difference for a migration is where "a transaction exists" is known: clean and onion put an interface in an inner ring, so an inner class can ask for a transaction boundary; hexagonal puts it nowhere inside, so the core cannot. If your use case needs two units of work in one request (for example the transfer and an outbox write, see section 7), the decorator form needs a second decorator or a richer executor, while the boundary-in-the-ring forms can ask for it directly. This is a reasoned expectation, not a measurement.

## 5. When to stop

Each step above is a valid resting place. Stopping early is a decision, and the table gives the conditions.

| Stop after | You have | You still do not have | Stop if |
|---|---|---|---|
| Step 1 | rules that stop the damage; a baseline that can only shrink | testability of the core | the pain is only layer violations and the team is small |
| Step 2 | a pure policy with plain tests; an input port | a store seam | the pain is slow or flaky rule tests and the store never changes |
| Step 3 | interfaces for the stores | the transaction decoupled from Spring | you need a fake in a few tests only |
| Step 5 | the transaction owned in one place | a second adapter | the transaction placement was the incident |
| Step 6 | a store you can swap; fast contract runs on memory | strict rules | a second store is a real requirement |
| Step 8 | the full target | nothing from the list | the benefit is measured (the table in 2.14) |

Signals that you went too far (the lab's own finding, 17 section 8 item 1): the new classes outnumber the business rules; most commits touch a port, an adapter and a mapper to change one rule; an interface exists with exactly one implementation and no test double; engineers cannot say which ring a class belongs to; the Compare numbers show framework-free business code but onboarding time has risen. Per the ILLUSTRATIVE model in [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), the per-change cost of the ring styles was PREDICTED higher than layered at this size, with a break-even only after a large number of rule or store changes; the migration pays when the rate of those changes is high, not before.

## 6. The path to modules (Week 07)

Week 07 (OrderTown, a modular monolith with bounded contexts and Spring Modulith where compatible, see [../../00-foundation/ROADMAP.md](../../00-foundation/ROADMAP.md)) takes the next step: cut the application by capability rather than by technical layer. Ports and adapters inside one capability are a good first move toward it, because they are the seams a module boundary needs. The path from the PocketBank code:

| Stage | Action | Evidence of success | What Week 07 adds (UNVERIFIED, not in this repository) |
|---|---|---|---|
| M0 | The transfer use case is one capability inside one application. Package by ring: `domain`, `application`, `adapter`, `bootstrap` | the hexagonal target of section 2 | n/a |
| M1 | Identify capabilities: accounts, transfers, ledger, audit. Draw who calls whom (today: transfers call accounts and the ledger; audit reads all) | a dependency table with no cycles | bounded context map |
| M2 | Package by capability first (`account`, `transfer`, `ledger`, `audit`), rings inside each | rules: capability A may use capability B only through B's published interface | module rules enforced by Modulith verification (UNVERIFIED, Boot 4 compatibility to be confirmed) |
| M3 | Replace shared tables with owned tables: transfers must not write the accounts table directly | S06-05 and S06-07 still green; a rule that SQL for a table appears only in its owner's adapter (not checkable by ArchUnit: 17 section 8 item 7, SQL text is invisible, so review plus a grep-based check is needed) | separate schemas per module |
| M4 | Replace direct calls across capabilities with events where the business accepts it | the ledger write can be a reaction instead of a call | domain events |
| M5 | Extract one module into a service only with a written reason | contract tests on the new boundary; operational overhead listed | the extraction exercise |

Cautions specific to this code:

1. Debit, credit, transfer row, ledger rows and idempotency record are ONE transaction today. Splitting them across modules turns an atomic unit into a coordination problem. Do not split the transfer write set; keep it inside one module and make the others react. A stage that puts the account update and the ledger insert in different transactions needs a compensation design and an outbox (section 7), not a quick change.
2. The row-lock ordering lives in the account adapter. If accounts become their own module, the transfer module must call a "lock pair in order" operation, never lock one row at a time ([20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) reasoning about opposite transfers; S06-07).
3. The audit summary reads all balances and the ledger in one read-only repeatable-read transaction (17 section 8 item 19). Once the data is owned by different modules, an exact `balanced` check across them needs a consistency design or must be downgraded to an eventually consistent report.
4. Module rules are static, like the ring rules: Spring wiring by name and reflection stay invisible (17 section 8 item 7).

## 7. The path to a durable ledger and an outbox

17 section 8 item 12 says it directly: the ledger is not protected against updates at database level in this week, and `balanced` detects tampering only after the fact. Week 03 holds the immutability trigger idea. The sequence below makes the ledger durable and publishes events, using only the seams already in the target of section 2. All of it is a design proposal: nothing here exists in the repository, nothing was executed, and every database statement is UNVERIFIED and must be checked on a real PostgreSQL 16.

### 7.1 Stage L1: make the ledger append-only in the database

| Item | Proposal | Validation (a new scenario, NOT in the lab) |
|---|---|---|
| Rule | no UPDATE or DELETE on the ledger table for the application role | an attempted update through the role fails with a permission or trigger error |
| Mechanism A (safest default) | revoke UPDATE and DELETE on the ledger table from the application role `pocketbank_app` and keep a separate owner role for migrations | a `psql` check with the application role |
| Mechanism B | a trigger that raises on UPDATE and DELETE (also stops the owner by mistake, but can be dropped by the owner) | the same check with the owner role |
| Tamper detection | keep the `balanced` audit as a second line | S06-01 audit balanced |
| Port impact | none: the `LedgerPort` has only an append method; if it has an update method, delete it first | compile |

Tradeoff: option A is safer against application bugs and injection but not against the owner; option B adds a safety net against the owner's accidents but can be dropped by the owner. The safest default for a first step is A plus the audit, and add B if the threat model includes the owner role. Neither protects against a database administrator, which needs backups and an external hash chain (stage L4).

### 7.2 Stage L2: corrections instead of edits

An append-only ledger has no fix-in-place. A wrong entry is corrected by a reversing entry plus a new entry. This changes the domain model (entry kinds, a reference to the corrected entry) and the contract (an optional correction endpoint, authorised: 17 section 8 item 5 says there is no authentication at all in the lab, so a correction API must not exist before an authorisation story does). Keep corrections off the public API in the first release.

### 7.3 Stage L3: the outbox in the same transaction

Problem: after the transfer commits, other systems (notifications, a statement service) need to know. Publishing to a broker inside the transfer transaction is a dual write: the commit and the publish can disagree. The outbox pattern writes an event row in the SAME database transaction as the transfer, and a relay publishes it afterwards.

```mermaid
sequenceDiagram
  participant C as "Client"
  participant D as "TransactionalTransferUseCase"
  participant S as "TransferMoneyService"
  participant DB as "PostgreSQL"
  participant R as "Outbox relay"
  participant B as "Broker (not in this repository)"
  C->>D: "POST /transfers"
  D->>S: "transfer(command) inside one transaction"
  S->>DB: "lock pair, update accounts, insert transfer, ledger, outbox row"
  D->>DB: "commit"
  D-->>C: "201"
  R->>DB: "read unpublished rows (SKIP LOCKED)"
  R->>B: "publish event with the event id"
  R->>DB: "mark published"
  Note over R,B: "Delivery is at least once; the consumer must be idempotent"
```

| Design point | Proposal |
|---|---|
| New output port | `OutboxPort.append(event)`, implemented in the jdbc adapter with the same connection as the transfer, so the same transaction; the memory adapter appends to a list inside its snapshot |
| Transaction | no change in the decorator: the outbox write is inside `delegate.transfer`, so it commits or rolls back with the money; the S06-02 rollback signature must now include "no outbox row" |
| Event identity | the event id is derived from the transfer id plus the event type, so a relay retry cannot create a second logical event; consumers dedupe on it |
| Relay | a separate process or a scheduled job; reads rows in order with row locks that skip locked rows so that two relays do not take the same row (UNVERIFIED on the Mac) |
| Delivery | at least once; ordering per account only if the relay publishes per key in order |
| Failure | a stuck relay shows as a growing unpublished count and an age of the oldest unpublished row; alert on both |
| Retention | published rows are archived or deleted by a job; the table must not grow without bound (the same weakness as 17 section 8 item 4 for idempotency keys) |
| Privacy | the payload contains ids and amounts only; no free text, no credentials |

Interaction with the variants: in hexagonal the extra port is a one-line addition in the application service and the config; in layered it is another repository injected into `TransferService`; in clean and onion it is a gateway or a repository interface in the inner ring. A rule to add in the same change: the application ring must not import the broker client (probe it, [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) INC-02 pattern).

### 7.4 Stage L4: replay, reconciliation and external proof

| Capability | Description | Note |
|---|---|---|
| Replay | rebuild balances from the ledger and compare with the stored balances | the audit `balanced` check is the first step; a full replay needs a sequence order per account |
| Reconciliation | compare the ledger total with an external statement (fictional in the lab) | a scheduled job and a report, never an automatic fix |
| Hash chain | each entry stores the hash of the previous entry for its account | protects against edits by someone with database rights, at the cost of serialising appends per account (PREDICTED effect on contention; measure before adopting) |
| Event sourcing | the ledger becomes the source of truth and balances become projections | Week 08 (CoinLedger) is the place to study the cost: projection lag, replay time, schema evolution |

Do not go to event sourcing from here by default. An append-only ledger plus an outbox gives most of the audit value with the transaction model unchanged. Event sourcing changes the read path, the consistency model and the tests ([../../00-foundation/ROADMAP.md](../../00-foundation/ROADMAP.md) Week 08 row).

### 7.5 Consumer side

| Rule | Reason |
|---|---|
| Consumers dedupe on the event id | the relay is at least once |
| Consumers tolerate reordering across accounts | only per key order is possible |
| A poison event goes to a parking area with an alert, not into an endless retry | a stuck consumer must not block the stream |
| Consumers have their own contract tests against a fixture event | the same idea as ADR-010, applied to events |

## 8. A drill built only from existing scripts (verify on the Mac)

The lab has no migration code, but the safety net of step 0 can be rehearsed against any variant to see what "unchanged behaviour" means. Nothing below was run.

```bash
# working directory: week-06 (verify on the Mac; needs Maven resolution, Docker, PostgreSQL 16; C-01 to C-03, C-10)
bash scripts/build.sh all
bash scripts/db-up.sh
bash scripts/test.sh all --with-db
bash scripts/run-scenario.sh S06-02
bash scripts/run-scenario.sh S06-05
bash scripts/run-scenario.sh S06-07
bash scripts/run-scenario.sh S06-08
bash scripts/run-scenario.sh S06-09
bash scripts/run-scenario.sh S06-10
bash scripts/compare.sh --format flat
```

Exercises on paper (answers in the prose above):

| # | Question | Where to look |
|---|---|---|
| X1 | Which layered class is the easiest first extraction, and why? | the pure `validate` and `IdempotencyHasher` in section 2.6 |
| X2 | Why can the old and the new use case coexist against the same tables? | section 2.8, the lock order |
| X3 | Why is there no shadow mode for a transfer? | section 2.9 |
| X4 | Why does the retry live in the decorator and not in the service? | section 2.10 |
| X5 | The memory adapter passes the contract but the next transfer id differs after a rollback. Is that a bug? | section 2.11 and 17 section 8 item 18 |
| X6 | What breaks if the account update and the ledger insert become two modules? | section 6 caution 1 |
| X7 | Name two stop conditions and the measure for each | section 5 |

## 9. Risks of the migration

| ID | Risk | Likelihood | Impact | Mitigation | Trigger to roll back |
|---|---|---|---|---|---|
| MR-1 | The new path changes error mapping | medium | medium | contract suite on both settings; ADR-013 | any contract failure |
| MR-2 | The new path loses the post-lock key re-check | medium | high (wrong error, INC-05 pattern) | plain test for the drained-balance replay; keep the re-check in the port-level test | the test is red |
| MR-3 | Lock order changes (collation or order clause) | low | high (deadlock risk, S06-07) | keep the SQL byte for byte; S06-07 on a real database | any 5xx in S06-07 |
| MR-4 | A transaction is lost (annotation on a `new`-created object) | medium | high | S06-05 real rollback; no annotations on the new path | partial debit in the signature |
| MR-5 | The team stops half-way and keeps both paths | high | medium | a date to delete the old class, a ticket owner, the property removed in the same commit | the date passes |
| MR-6 | Rules are weakened to get a green build | medium | medium | rule changes need an ADR; a guard test per rule | a rule file change without an ADR |
| MR-7 | Benefits are claimed without measurement | high | low | the blank table in 2.14 filled in at the end | no numbers at the review |
| MR-8 | Memory adapter gets used as production | low | high (volatile, O(state), 17 section 8 item 2) | startup refusal outside the lab; StartupChecks | a production profile with `memory` |
| MR-9 | Outbox events are lost or duplicated | medium | high | same-transaction write; consumer dedupe; alerts on lag | unpublished age above the agreed bound |
| MR-10 | Secrets leak into scripts during the work | low | high | `PB_DB_PASSWORD` only, never committed; `.run/db-password` is generated | any hit from a secret scan |

## 10. Reversal conditions

| If | Then | Cost (ILLUSTRATIVE) |
|---|---|---|
| after step 4 the contract shows any difference between paths | stop, fix the new path or revert the wiring | days |
| after step 6 the rule-change cycle is not shorter and onboarding time rose | stop at the previous resting place, leave the ports that already pay | a week |
| a second store never materialised after a year | merge the single-implementation interfaces back (inline the port) | days |
| the team cannot keep the rules green | revert to the baseline rules, keep the tests | a day |
| the outbox relay costs more operations than the events are worth | remove the relay, keep the append-only ledger | days |

## 11. What this document does not claim

- No migration was executed. The steps are derived from reading the four variants.
- The property `pocketbank.migration.use-case` and every outbox or ledger object in sections 2.8 and 7 are proposals; they do not exist in the repository.
- No time, throughput or latency difference between the styles is claimed. Durations are ILLUSTRATIVE person-days.
- Statements about Spring Modulith, Boot 4, ArchUnit 1.4.1 behaviour and PostgreSQL features (locking clauses, triggers, privileges) are UNVERIFIED; verify on the Mac or in the real environment.
- Counts of Spring imports and interfaces come from reading and text search; the Compare tool counts by text (17 section 8 item 14).

## 12. One-minute summary

Write the contract and the rollback checks first, then the architecture rules with a baseline that can only shrink. Extract the pure policy, then the ports, then a plain service beside the old one behind a property, then move the transaction to the composition root and the race retry into the decorator, then move the repositories into adapters and add the memory adapter, then tighten the rules and delete the old class. Never shadow-write money. Stop at the first resting place that removes your actual pain. Toward modules, keep the transfer write set in one module; toward a durable ledger, revoke updates, write the outbox in the same transaction and make consumers idempotent. Everything here is a plan, not a result.

