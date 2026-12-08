# 20 - Incidents and RCA (Week 06, PocketBank Architecture Lab)

Status: GENERATED / NOT EXECUTED. The runbooks below were written from the code, the scripts, the scenarios and the tests; none was exercised on a running system. The eight incident narratives are FICTIONAL, blameless teaching stories, not records of real events: every name, clock time, count and duration in them is invented and labelled ILLUSTRATIVE. Predicted symptoms are PREDICTIONS. Commands that depend on macOS, Docker, PostgreSQL, Maven resolution, ArchUnit 1.4.1, the JDK or Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 behaviour are marked "verify on the Mac". Defects are cited as "17 section 8 item N". The working directory for every command is `week-06`. The bank, the accounts (`ACC-A` Asha Rao, `ACC-B` Bala Iyer, 100000 minor units each), the transfers and the people are fictional and simulated; no secret appears here: the database password lives in `.run/db-password` and only reaches a JVM through the environment variable `PB_DB_PASSWORD`, set by the scripts, never on a command line.

Related: [09-SCENARIOS.md](09-SCENARIOS.md) (the scripted forms of the incidents), [08-RUNBOOK.md](08-RUNBOOK.md) (start, stop, reset), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [17-VERIFICATION.md](17-VERIFICATION.md), [15-LEADERSHIP.md](15-LEADERSHIP.md) (fitness functions, review exercises and incident communication), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [04-CONCEPTS.md](04-CONCEPTS.md), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), and the decisions [adr/ADR-007-transaction-placement-per-variant.md](adr/ADR-007-transaction-placement-per-variant.md), [adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md](adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md), [adr/ADR-009-archunit-core-library-rules-and-violation-probes.md](adr/ADR-009-archunit-core-library-rules-and-violation-probes.md), [adr/ADR-012-idempotency-fingerprint-and-replay.md](adr/ADR-012-idempotency-fingerprint-and-replay.md), [adr/ADR-014-lab-endpoints-loopback-and-db-secret-handling.md](adr/ADR-014-lab-endpoints-loopback-and-db-secret-handling.md).

Which scenario or test reproduces which incident (the last column says honestly how much of the incident the scenario shows):

| Incident | Narrative | Scenario | Tests that prove the mechanism | How much is reproduced |
|---|---|---|---|---|
| INC-01 | A repository call slips into a controller (layered) | S06-08 | `ArchitectureViolationProbeTest.webToRepositoryRuleFailsWhenWebUsesARepository` and `layeredRuleFailsWhenServiceUsesWeb` (layered); the web-to-persistence probes of clean (`r4a...`) and hexagonal (`r4WebToPersistenceAdapterIsReported`) | the rule and its probe completely; the data damage and its detection by the audit are PREDICTED, not scripted |
| INC-02 | A domain class gets a Spring import | S06-08, S06-09 | `r3CoreHasNoFrameworkJakartaOrSqlImports` and `r1DomainDependsOnlyOnJava` (hexagonal), `r6FailsForSpringInTheUseCaseRing` (clean), `frameworkFreeRuleReportsSpringInTheDomainServiceRing` (onion), plus the Compare key `inner_spring_imports` | the detection completely; the later "reuse in a batch job" cost is PREDICTED |
| INC-03 | A transaction is opened in the wrong ring and the rollback fails | S06-05 (jdbc), S06-02 (shows the memory side is blind), S06-10 | contract tests `failureAfterDebitRollsEverythingBack` and `failureAfterCreditRollsEverythingBack` on jdbc; hexagonal `TransactionalDecoratorPlainTest`; `MemoryAdapterTest` (rollback on memory) | the symptom is reproducible by anyone who makes the faulty change; the lab ships the correct code, so the incident itself is NOT shipped |
| INC-04 | A persistence adapter swap changes behaviour (ids after a rollback, lock order) | S06-06, S06-07 | `MemoryRollbackAdapterTest.failedUnitGivesTheSequenceNumberBack`, hexagonal `MemoryAdapterTest.theSequenceIsPartOfTheSnapshotSoTheNextIdIsTheOneNeverUsed`; jdbc `JdbcAdapterTest` | the divergence is documented (17 section 8 item 18); the contract and S06-06 do NOT assert the next id after a rollback |
| INC-05 | A same-key race: a duplicate request answered `insufficient_funds` instead of replay | S06-03, S06-07 burst 2 | `sameKeyRaceWithADrainedBalanceIsAReplayNotInsufficientFunds` (hexagonal), `aKeyCommittedWhileTheRequestWaitedForTheLocksIsStillAnsweredAsAReplay` (onion), `replayWinsOverInsufficientFundsOfTheLaterState` (clean and the contract suite) | the plain-test side completely; against a real database the DRAINED-balance race is NOT scripted (burst 2 uses amount 1000) |
| INC-06 | An ArchUnit rule silently checks nothing | S06-08 | the guard tests (`guardProductionClassesAreImported`, `somethingWasImported`, `everyRingOfTheProductionCodeIsPopulated`) and every `ArchitectureViolationProbeTest` | the defences completely; a rule with a typo is NOT shipped |
| INC-07 | The database-backed tests are skipped and the build is green | S06-12 | `VariantContractTest` of layered with `@EnabledIfEnvironmentVariable(named = "PB_DB_PASSWORD")`, every `JdbcAdapterTest` | the skip mechanism; the unpredictable skipped count (17 section 8 item 15) |
| INC-08 | The lab flag reaches a shared environment | S06-11 | the `StartupChecks` tests (`StartupChecksPlainTest` in layered, clean and hexagonal, `StartupChecksTest` in onion) for the persistence, password and loopback refusals; there is no Java test of the lab-off 404 (the contract suite runs with the flag on) | the gating for clean, hexagonal and onion; S06-11 does NOT cover the lab-off check of layered (it needs a database); the exposure is PREDICTED |

## 1. Observability inventory (what a responder actually has)

| Source | How to read it | What it tells you | Limits |
|---|---|---|---|
| HTTP status and body | `curl -sS -i URL`; every failure body is `{"status":N,"error":"code","message":"text"}` with exactly these three fields | the error CODE separates causes: `invalid_request`, `invalid_account_id`, `idempotency_key_required`, `invalid_idempotency_key`, `invalid_amount`, `same_account`, `account_not_found`, `insufficient_funds`, `idempotency_key_reused`, `transfer_failed` (500), `transfer_not_found`, `not_found`, `method_not_allowed`, `unsupported_media_type` | message texts differ between variants on purpose and are not contract (17 section 8 item 6); a 500 body never shows an exception class or a stack |
| `GET /api/v1/audit/summary` | `curl -sS "$B/api/v1/audit/summary"` | `{"accounts":2,"totalMinor":200000,"openingTotalMinor":200000,"balanced":true,"transfers":N,"ledgerEntries":2N}`; `balanced` is false when the total changed, the ledger does not have two lines per transfer, or any account fails `opening + credits - debits == balance` | exact only while no transfer is running; clean reads at READ COMMITTED and may flicker (17 section 8 item 19) |
| `GET /api/v1/accounts/{id}` and `/ledger` | the balance and the ledger lines, oldest first | the per-account view of the same invariant | per account only |
| `GET /api/v1/transfers/{id}` | one stored transfer (ids `TRF-` plus six digits) | whether a transfer exists | an unknown or ill-formed id both answer 404 `transfer_not_found` |
| `GET /lab/info` (lab mode only) | `curl -sS "$B/lab/info"` | `variant`, `persistence`, `transactionPlacement`, `failureAt`, `labEnabled`; with lab off the answer is 404 `not_found` | no token on lab endpoints (17 section 8 item 5) |
| `bash scripts/compare.sh --format flat` | one `variant.<name>.<key>=<value>` line per metric | `inner_spring_imports`, `inner_jdbc_imports`, `transactional_sites` (`<uses>:<file>;<file>` or `0:none`), `tests_plain`, `tests_with_spring` | counts by text after stripping comments, string literals and text blocks; indicative (17 section 8 item 14) |
| `bash scripts/test.sh V` | `variant=V tests_run=N failures=N errors=N skipped=N` per variant and a total line | the unit result and the skipped count | the skipped numbers are not predictable when `PB_DB_PASSWORD` is set (17 section 8 item 15) |
| `bash scripts/run-scenario.sh S06-NN` | exit 0 pass, 1 fail, 2 precondition missing; `all` counts 2 as FAIL and never starts a variant or the database | the scripted check | needs the Mac and, for most, PostgreSQL |
| `bash scripts/health.sh` and `GET /actuator/health` | exit codes; `{"status":"UP"}` | liveness | health is liveness only |
| Application log | `.run/<variant>.log` | start-up refusals (`StartupChecks` messages name the variable, never a value), unexpected exceptions behind a 500 | the response never carries the stack; the log does, so treat logs as sensitive |
| Thread dump | `jcmd "$(cat .run/<variant>.pid)" Thread.print` (verify on the Mac) | threads waiting on a row lock or on the global memory lock | a dump holds class and method names, not the environment |
| JFR recording and heap dump | `jcmd <pid> JFR.start`, `GC.heap_dump` | allocation, GC, objects | A JFR recording and a heap dump MAY CONTAIN THE ENVIRONMENT of the JVM and objects in memory, including `PB_DB_PASSWORD`. Never attach one to a ticket; keep it in a private folder and delete it afterwards |

Helpers for the commands below (paste once; working directory `week-06`; verify on the Mac; the port is 20601 layered, 20602 clean, 20603 hexagonal, 20604 onion):

```bash
B=http://127.0.0.1:20603
audit()    { curl -sS "$B/api/v1/audit/summary"; }
account()  { curl -sS "$B/api/v1/accounts/$1"; }
info()     { curl -sS "$B/lab/info"; }
transfer() {  # usage: transfer KEY FROM TO AMOUNT
  curl -sS -i -X POST "$B/api/v1/transfers" -H "Content-Type: application/json" -H "Idempotency-Key: $1" \
    --data "{\"fromAccount\":\"$2\",\"toAccount\":\"$3\",\"amountMinor\":$4}"
}
```

## 2. Universal triage

First five minutes, in this order (each step is one command):

```bash
# working directory: week-06
bash scripts/health.sh                            # 1. is it up
audit                                             # 2. is the money conserved: balanced true?
account ACC-A; account ACC-B                      # 3. the two fixture balances (standard transfer: 90000 and 110000)
bash scripts/compare.sh --format flat | grep -E 'inner_spring_imports|transactional_sites'   # 4. did the structure drift
tail -n 100 ".run/hexagonal.log"                  # 5. start-up refusals, unexpected exceptions (replace the variant name)
```

```mermaid
flowchart TD
    S["Symptom: a customer, the audit job, a failing build or a review"] --> H{"health.sh: up?"}
    H -- "no" --> R8["start-up and environment: 08-RUNBOOK"]
    H -- "yes" --> T{"What is wrong?"}
    T -- "audit balanced is false" --> A{"after an injected or real failure?"}
    A -- "yes, jdbc only" --> INC3["INC-03 transaction in the wrong ring"]
    A -- "no, an unexplained adjustment" --> INC1["INC-01 write that bypassed the service"]
    T -- "same request gives different ids or order on memory and jdbc" --> INC4["INC-04 adapter swap"]
    T -- "a duplicate answered insufficient_funds" --> INC5["INC-05 same-key race"]
    T -- "architecture build red or suddenly green" --> B{"inner_spring_imports above 0?"}
    B -- "yes" --> INC2["INC-02 Spring import in the core"]
    B -- "no, rules pass but a violation exists" --> INC6["INC-06 rule checks nothing"]
    T -- "build green but database tests absent" --> INC7["INC-07 skipped tests"]
    T -- "/lab/reset reachable outside the lab" --> INC8["INC-08 lab flag"]
```

Rules: (1) do not reset first: `POST /lab/reset` deletes all transfers, ledger lines and idempotency keys; capture the audit output, the ledger of both accounts and the logs before anything changes; (2) change one thing at a time; (3) record the timeline as you go; (4) never paste a secret, a JFR file or a heap dump into a ticket; (5) never "fix" a failing architecture test by loosening the rule; (6) never repair a balance with a database UPDATE; the repair is a compensating transfer through the API so that the ledger stays whole (see INC-01); (7) never retry a request whose outcome is unknown with a NEW idempotency key: reuse the key.

## 3. Incident narratives and runbooks

Each incident has: the story (ILLUSTRATIVE), a timeline (ILLUSTRATIVE clock times), detection, root cause, mitigation, fix, prevention, and the scenario or test that reproduces it.

### INC-01 A repository call slips into a controller (layered; rule and probe reproduced by S06-08)

Story (ILLUSTRATIVE). A fictional team runs the layered PocketBank. Support asks for a way to correct a balance after a failed manual adjustment. A developer, in a hurry, adds an endpoint to `AccountController` that takes the `AccountRepository` as a method argument and calls `updateBalance` directly, "because the service layer has no method for it". The pull request is reviewed in four minutes; the architecture stage of the pipeline is a report, not a gate. The endpoint bypasses everything the service layer gives a transfer: the transaction (each statement commits on its own), the funds check, the ledger entry and the idempotency key.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| Mon 10:12 | The endpoint is merged; the architecture report shows one new web-to-repository dependency, nobody reads it |
| Mon 15:40 | Support uses the endpoint to credit `ACC-A` by 5000 minor units after a customer call |
| Tue 02:00 | The nightly audit job calls `GET /api/v1/audit/summary`: `totalMinor` 205000 against `openingTotalMinor` 200000, `balanced` false; the job pages the on-call engineer |
| Tue 02:20 | The on-call engineer reads the ledger of `ACC-A`: no line for the extra 5000; `opening + credits - debits` is 100000 but the balance is 105000 |
| Tue 03:10 | Cause found: the new endpoint; it is switched off by a configuration change |
| Tue 09:30 | Review of the structure: the layered rule `webMustNotDependOnRepository` is promoted from report to gate |

Detection (commands; verify on the Mac; the mechanism, not the data, is reproducible).

```bash
# working directory: week-06
B=http://127.0.0.1:20601
curl -sS "$B/api/v1/audit/summary"            # PREDICTED symptom: "balanced":false and totalMinor differs from openingTotalMinor
curl -sS "$B/api/v1/accounts/ACC-A/ledger"    # PREDICTED: no ledger line for the adjustment
bash scripts/run-scenario.sh S06-08           # the layered probe for web -> repository must be reported by the rule
```

Root cause. Two causes: (1) the layered rule that forbids `web` to depend on `repository` existed (`webMustNotDependOnRepository`, `layeredDependenciesPointDownward`) but was not a merge gate; (2) the service layer lacked a legitimate way to do what support needed (a business operation to adjust a balance with a ledger line), so the shortcut was tempting. The mechanism that makes the damage invisible until later is that the repository is a concrete class with no transaction of its own: a write from a controller is simply committed.

Mitigation. Switch the endpoint off; compute the discrepancy from the audit summary and the ledger; repair with an auditable compensating operation through a service method that writes a ledger line, never with a raw database UPDATE (rule 6 of the triage).

Fix. Add the business operation to the service layer with a transaction and a ledger entry; delete the controller shortcut; make `ArchitectureTest.webDoesNotDependOnRepository` and `layersDependDownwardOnly` required checks.

Prevention. Gate FF-01 and FF-02 of [15-LEADERSHIP.md](15-LEADERSHIP.md); review checklist item 1 and exercise E1; keep the audit job (it found the damage). In the clean and hexagonal variants the same slip is `adapter.web` using `adapter.persistence` (clean R4a) or `adapter.in` using `adapter.out` (hexagonal R4), and the inner-ring variants add a second barrier: the controller can only see an input port or a use-case interface, so there is no repository to call.

Reproduced by. S06-08 runs `ArchitectureViolationProbeTest` per variant; in layered the probe class `WebUsesRepositoryProbe` is a test-only class in the `web.probe` package that uses `AccountRepository`. The data damage and the audit detection are PREDICTED.

### INC-02 A domain class gets a Spring import (clean, hexagonal and onion; detection reproduced by S06-08 and S06-09)

Story (ILLUSTRATIVE). The hexagonal team wants the maximum transfer amount to be configurable per environment. A developer annotates `TransferPolicy` (in `domain`) with `@Component` and injects `Environment` through its constructor. The unit tests still pass, because the Spring jars are on the test classpath. The architecture stage is green in the developer's branch because it is not run locally. Three months later the reconciliation team wants to reuse the policy in a plain Java batch tool; the class cannot be constructed without a Spring environment.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| Week 1 | The change is merged; the architecture stage is a report (as in INC-01) |
| Week 2 | `bash scripts/compare.sh --format flat` would show `variant.hexagonal.inner_spring_imports` above 0 (PREDICTED), but nobody runs it |
| Week 12 | The batch tool needs the policy; it fails to build because the policy's constructor needs `Environment` |
| Week 12 | The team estimates three days to take the dependency out and discovers that two other domain classes follow the same pattern |

Detection (commands; verify on the Mac).

```bash
# working directory: week-06
bash scripts/compare.sh --format flat | grep -E 'hexagonal\.(inner_spring_imports|inner_jdbc_imports|tests_with_spring)'   # PREDICTED healthy: 0, 0
bash scripts/run-scenario.sh S06-09      # asserts inner_spring_imports is 0 for clean, hexagonal and onion and above 0 for layered
mvn -f variants/hexagonal/pom.xml test -Dtest='ArchitectureTest'    # rules R1 and R3 report the class (needs Maven resolution, C-01 to C-03)
```

Root cause. A framework annotation and a framework type entered the innermost ring; the rules R1 (`domain` depends only on `java..` and itself) and R3 (no `org.springframework`, `jakarta`, `java.sql`, `javax.sql` in `domain` or `application`) exist but were not gates. The unit tests could not catch it: they pass with Spring on the classpath. Compare's `inner_spring_imports` is the second line of defence.

Mitigation. Revert the annotation; read the value in the composition root (`UseCaseConfig` or `PocketBankProperties`) and pass it to the policy as a plain constructor argument or a method parameter.

Fix. The same, plus a plain unit test that constructs the class with `new` and no Spring.

Prevention. Gate FF-01, FF-03 and FF-04; convention "core classes carry no framework annotation" ([15-LEADERSHIP.md](15-LEADERSHIP.md) section 5); watch `tests_with_spring` for the plain tests. The layered variant cannot have this incident because its `service` layer is Spring by design (10 Spring imports, PREDICTED): there is no inner ring to protect, which is the point of ADR-003.

Reproduced by. The probes: hexagonal `DomainUsesSql`, `ApplicationUsesSpring`; clean `UsecaseUsesSpringProbe`, `EntityUsesJakartaProbe`, `UsecaseUsesJavaSqlProbe`; onion `ServiceUsesApplicationProbe`, `ApplicationUsesJdbcApiProbe`, `RepositoryUsesSpringProbe`. S06-09 asserts the Compare numbers.

### INC-03 A transaction is opened in the wrong ring and the rollback fails (hexagonal over jdbc; reproduced by S06-05)

Story (ILLUSTRATIVE). The hexagonal team notices that `JdbcAccountAdapter.saveAccount` waits for a row lock longer than expected under load and decides to "shorten the transaction": the developer gives the adapter its own `TransactionTemplate` with `PROPAGATION_REQUIRES_NEW`, so each balance update commits at once and releases the lock. No ArchUnit rule objects: adapters of the output side may depend on `org.springframework..` (R5). The in-memory unit of work still wraps everything, so every memory-based test and S06-02 on memory stay green.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| Wed 11:00 | The change is merged; the unit suite and the contract on memory are green |
| Wed 11:30 | The PostgreSQL stage is nightly, not per commit |
| Thu 01:15 | Nightly S06-05 fails for hexagonal: after `AFTER_DEBIT` the transfer answers 500 `transfer_failed` as expected, but `ACC-A` is 90000, not 100000 |
| Thu 01:16 | `audit` says `{"accounts":2,"totalMinor":190000,"openingTotalMinor":200000,"balanced":false,"transfers":0,"ledgerEntries":0}` (PREDICTED) |
| Thu 08:30 | The cause is found by running `compare.sh`: `transactional_sites` for hexagonal now lists a second file |
| Thu 09:00 | The change is reverted |

Detection (commands; verify on the Mac; PostgreSQL required).

```bash
# working directory: week-06
bash scripts/db-up.sh
bash scripts/run-scenario.sh S06-05          # real database: rollback at AFTER_DEBIT and AFTER_CREDIT for all four variants
bash scripts/run-scenario.sh S06-10          # the Compare listing of transaction sites versus the expected file per variant
bash scripts/compare.sh --format flat | grep hexagonal.transactional_sites   # PREDICTED healthy: one file under bootstrap/
```

Root cause. The transaction boundary was owned by two rings: the decorator in `bootstrap` (outside the core, ADR-007) and, after the change, a second mechanism inside a driven adapter. A `REQUIRES_NEW` step commits independently, so the outer rollback cannot undo it. The failure is invisible on `memory` because the memory unit snapshots and restores everything regardless of how the adapter behaves, which is also why a green memory run says nothing about a transaction placed in the wrong ring.

Mitigation. Roll back the deploy; the affected environment needs a compensating transfer through the API for each affected balance (INC-01 rules); stop nightly runs from being the only database check.

Fix. Remove the adapter's own template; if lock waits are a real problem, shorten the unit by doing fewer things inside it or by changing the data model, not by committing half a transfer.

Prevention. Gate FF-05 (`transactional_sites` lists only the file ADR-007 names: `bootstrap/SpringTransactionExecutor.java` for hexagonal, `framework/config/SpringTransactionBoundary.java` for clean, `infrastructure/config/SpringUnitOfWork.java` for onion, the service files for layered); run S06-05 on merge, not only nightly; review exercise E4 of [15-LEADERSHIP.md](15-LEADERSHIP.md). A related variant of the same incident: annotating the plain `TransferMoneyService` with `@Transactional`: the class is created with `new` in `UseCaseConfig`, so no proxy exists and the annotation does nothing; with jdbc an `AFTER_DEBIT` failure then leaves the debit committed (each statement commits alone). Here ArchUnit R2 and R3 do catch it (a Spring import in `application`).

Reproduced by. The symptom is what S06-05 asserts (balances, transfer 404, audit balanced) and what the contract tests assert; the lab ships the correct code, so you need to make the faulty change yourself (on a copy, never on the shipped files) to see it. NOT shipped.

### INC-04 A persistence adapter swap changes behaviour (clean, hexagonal, onion: memory in CI, jdbc in production; documented by 17 section 8 item 18)

Story (ILLUSTRATIVE). The clean team runs its pipeline on `pocketbank.persistence=memory` because it is fast, and production on `jdbc`. A statement-export job reads transfers by id and treats a missing `TRF-` number between 1 and the highest as lost data. In CI the ids are always consecutive: the memory adapter restores its sequence when a unit of work fails (the counter is part of the snapshot). In production a transfer that fails after the database sequence was read leaves a gap (a PostgreSQL sequence is not transactional). The first production failure after a deploy makes the export job page the on-call engineer for "missing transfer TRF-000002", which never existed.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| Day 0 | The export job is written against the memory behaviour; every test is green |
| Day 9 14:05 | A transfer fails inside the database transaction (pool timeout); the sequence value it took is lost |
| Day 9 14:30 | The next transfer is `TRF-000042` while the highest committed was `TRF-000040` |
| Day 9 23:00 | The export job raises "missing TRF-000041"; the on-call engineer suspects data loss |
| Day 10 09:00 | The audit summary says `balanced` true and `ledgerEntries` equals twice `transfers`: nothing is lost; the id was only consumed |

Detection (commands; verify on the Mac; PostgreSQL required for the second half). The probe below shows the divergence without touching shipped files. The reading of the code PREDICTS different gap behaviour per variant even on jdbc, because the sequence is read at a different moment: layered and clean read `nextval` AFTER both balance updates and after the `AFTER_DEBIT` injection point, so an `AFTER_DEBIT` failure consumes no number there; hexagonal and onion read it BEFORE the balance updates, so both injection points consume a number; all four consume a number at `AFTER_CREDIT`.

```bash
# working directory: week-06
bash scripts/start.sh --variant hexagonal --persistence memory --lab
B=http://127.0.0.1:20603
curl -sS -X POST "$B/lab/reset"
curl -sS -X POST "$B/lab/failure?at=AFTER_CREDIT"
curl -sS -X POST "$B/api/v1/transfers" -H "Content-Type: application/json" -H "Idempotency-Key: gap-probe-0001" --data '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":10000}'
curl -sS -X POST "$B/lab/failure?at=NONE"
curl -sS -X POST "$B/api/v1/transfers" -H "Content-Type: application/json" -H "Idempotency-Key: gap-probe-0001" --data '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":10000}'   # PREDICTED transferId on memory: TRF-000001
bash scripts/stop.sh hexagonal
bash scripts/db-up.sh
bash scripts/start.sh --variant hexagonal --persistence jdbc --lab
# repeat the same five requests: PREDICTED transferId on jdbc after the rolled-back AFTER_CREDIT attempt: TRF-000002 (a gap)
bash scripts/stop.sh hexagonal
```

Root cause. The two adapters implement the same port with different semantics for one detail the contract never states: a rolled-back unit gives its number back on memory and does not on jdbc. The consumer relied on an unstated property of the test adapter. The contract suite never asserts the next id after a rollback (17 section 8 item 18), and S06-06's signature compares only the first id.

Mitigation. Tell the export job that gaps are legal; verify conservation with the audit endpoint rather than with id arithmetic.

Fix. Document ids as unique and increasing but not gap-free in the API description; or make the memory adapter mimic the database (do not restore the sequence), so that tests exercise the same behaviour; or, if gap-free ids are a real requirement, a different numbering design (a counter row updated inside the transfer transaction) with its own lock cost.

Prevention. Run the same contract on both adapters (S06-06 does for the signature); add an adapter-parity test that records the next id after a rollback on both and states the expectation explicitly; treat "memory in CI, jdbc in production" as a risk that needs a nightly jdbc stage (FF-08). A second variant of the same incident: the memory adapter's global lock serialises every unit, so a lock-order bug in a jdbc adapter (two single-row `SELECT ... FOR UPDATE` statements in argument order instead of one ordered statement) deadlocks under opposite transfers only on jdbc; S06-07 burst 1 on jdbc is the check, and the memory run cannot show it (ADR-008).

Reproduced by. `MemoryRollbackAdapterTest.failedUnitGivesTheSequenceNumberBack` and hexagonal `MemoryAdapterTest.theSequenceIsPartOfTheSnapshotSoTheNextIdIsTheOneNeverUsed` state the memory side; the jdbc side is described in the jdbc adapter comments and is NOT asserted by any test (the contract suite does not look at it). The divergence is a documented OPEN item, not a defect that a test finds.

### INC-05 A same-key race: a duplicate request is answered `insufficient_funds` instead of a replay (hexagonal and onion before the review fix; FIXED in the files, 17 section 8 item 24)

Story (ILLUSTRATIVE). A mobile client sends `POST /api/v1/transfers` for the whole balance of `ACC-A` (100000, which the contract allows: a transfer of exactly the balance succeeds) with `Idempotency-Key: k-2026-0001`. The gateway times out after two seconds and the client retries with the same key, 5 ms before the first request commits. Before the review round, the hexagonal and onion services looked the key up ONCE, before taking the account locks. The retry found no key, queued on the row lock, and when the first request committed it received the locked rows in their new state (`ACC-A` now 0) and failed the funds check: 422 `insufficient_funds`. The client showed "insufficient funds" for a transfer that had in fact succeeded.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| 12:00:00.000 | Request R1 (key K, 100000) takes the locks |
| 12:00:02.000 | The gateway gives up on R1 and the client retries (R2, same key K) |
| 12:00:02.005 | R1 commits; R2, which looked the key up before the lock, now holds the locks on the new balances |
| 12:00:02.006 | R2 answers 422 `insufficient_funds` (pre-fix); the money has moved and the client shows an error |
| 12:05 | Support sees a customer with an "insufficient funds" screen and a lower balance |

Detection (commands; verify on the Mac).

```bash
# working directory: week-06
bash scripts/run-scenario.sh S06-03          # sequential replay and reuse: passes pre-fix and post-fix, so it does NOT find this
bash scripts/run-scenario.sh S06-07          # burst 2: ten parallel same-key requests of 1000; PREDICTED to replay even pre-fix (unique-key recovery), because the balance is not drained
mvn -f variants/hexagonal/pom.xml test -Dtest='TransferMoneyServicePlainTest'   # sameKeyRaceWithADrainedBalanceIsAReplayNotInsufficientFunds
mvn -f variants/onion/pom.xml test -Dtest='TransferApplicationServicePlainTest' # aKeyCommittedWhileTheRequestWaitedForTheLocksIsStillAnsweredAsAReplay
```

Root cause. The idempotency lookup happened before the lock only. Under READ COMMITTED a request that waits for a row lock sees the committed effects of the request that held it, and the key row too, but only if the lookup is repeated after the lock. Layered and clean already did that; hexagonal and onion did not; a review found it and the fix repeats the lookup after the locks in both (17 section 8 item 24). The unique constraint on `transfers.idempotency_key` stays as the last line of defence for a same-key request on a different account pair: the loser's transaction rolls back, and the controller (layered), the use case (clean), the decorator (hexagonal) or the application service (onion) re-reads the winner in a NEW unit and answers a replay (same request) or `idempotency_key_reused` (different request).

Mitigation. Tell clients that a 422 `insufficient_funds` after a timeout of a previous attempt with the same key is not final: read the account and the transfer by id, or retry once more with the same key (now answered as a replay).

Fix. The second lookup after the account locks, in every variant (done in the files, not run). Layered: `TransferService.transfer` looks up `findByKey` again after `lockForUpdate`; clean: `applyOnce` locks first, then looks up; hexagonal: `earlierResult` is called before and after `loadPairForUpdate`; onion: `applyOrReplay` repeats `findByIdempotencyKey` after `lockForTransfer`.

Prevention. The plain tests with a scripted fake (the fake commits the key while the request is waiting); a database scenario with a DRAINED balance and parallel same-key requests (not in the lab: S06-07 burst 2 uses amount 1000 against a balance of 100000, which would not reveal the pre-fix defect); a contract note that a replay always wins over a funds check of the later state (the contract suite tests the sequential form, `replayWinsOverInsufficientFundsOfTheLaterState`).

Reproduced by. Only the plain tests above, which prove the post-fix behaviour with fakes. The lab ships the post-fix code. The drained-balance race against a real database is NOT scripted: a candidate scenario for a later round.

### INC-06 An ArchUnit rule silently checks nothing (all variants; defences reproduced by S06-08)

Story (ILLUSTRATIVE). A team adds a rule to forbid the `service` package of a layered codebase from depending on `web`. The package pattern is written `com.senior.pocketbank.servce..` (a typo). The selection of classes is empty, so the rule has nothing to judge and the test is green. For six months everybody believes the service layer is protected; during a refactor a service starts using a web request type and nothing fails. Whether ArchUnit 1.4.1 fails an empty selection by default is UNVERIFIED (C-02): the lab does not rely on it.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| Month 0 | The rule is added without a probe; the review sees a green test and approves |
| Month 3 | A package rename (`web` to `api`) leaves other patterns stale as well |
| Month 6 | An engineer writing a probe for an exercise (to show a colleague how rules fail) sees that the rule does not report the probe |
| Month 6 | An audit of all rules finds two more with empty selections |

Detection (commands; verify on the Mac).

```bash
# working directory: week-06
bash scripts/run-scenario.sh S06-08                                    # ArchitectureTest and ArchitectureViolationProbeTest per variant, with minimum counts asserted
mvn -f variants/layered/pom.xml test -Dtest='Architecture*Test'        # a rule with no probe is not proven; a probe that does not fail its rule goes red
```

A manual mutation check, safe because it uses a scratch copy: copy one variant into a NEW EMPTY directory outside `week-06`, add a class that violates the rule under test (a test-only probe is the cleanest), run the architecture tests there, and expect a failure. If nothing fails, the rule checks nothing (or the probe imports too little: see the variant below). Never perform the mutation in the shipped files.

Root cause. A rule defined by a package pattern is only as good as the pattern, and an empty selection looks exactly like a clean codebase. The review process accepted a green test as evidence. Contributing causes: no probe for the new rule; no guard that the selection is non-empty; optional layers (the lab's layered and onion rules use them so probes can import a few classes) that also pass on an empty layer.

Mitigation. Fix the pattern; add the probe; run the audit of all rules.

Fix. Each rule has a probe that violates it (the lab's pairing of `ArchitectureRules` with `ArchitectureViolationProbeTest`), and a guard test asserts the production import is not empty and, for onion, that every ring is populated (`everyRingOfTheProductionCodeIsPopulated`). Layered has `guardProductionClassesAreImported` and `guardProbeClassesAreNotInTheProductionImport`, clean `somethingWasImported` and `probesAreTestOnlyAndAbsentFromTheProductionImport`. Observation: hexagonal's `ArchitectureTest` has no explicit non-empty guard; its probes (15 tests) are what would expose a stale package pattern.

Prevention. FF-13 of [15-LEADERSHIP.md](15-LEADERSHIP.md): a rule without a probe is rejected in review; S06-08 asserts conservative MINIMUM counts of tests run per class (17 section 8 item 22), so a probe class that is deleted or `@Disabled` to make a build green lowers the count and fails the scenario, if the minimum is tight enough. A variant of the same incident (17 section 8 item 17): a probe for `layeredArchitecture` or `onionArchitecture` imports only the violating class and not the accessed production class; those rules judge the accessed side, find nothing and do not throw, so the probe test goes red even though the rule is fine; the lab's layered probe imports `ServiceUsesWebProbe` together with the production `ApiError`.

Reproduced by. The defences completely (guards, probes, S06-08). A rule with a typo is not shipped; to see it, make the typo in a scratch copy.

### INC-07 The database-backed tests are skipped and the build is green (layered and every jdbc adapter test; documented by 17 section 8 items 15 and 23)

Story (ILLUSTRATIVE). A pipeline runs `bash scripts/test.sh all` with no database. By design the script unsets `PB_DB_PASSWORD`, so the layered contract run (`VariantContractTest` is guarded by `@EnabledIfEnvironmentVariable(named = "PB_DB_PASSWORD", matches = ".+")`), the layered service tests and every `JdbcAdapterTest` are skipped. The result is green. A developer changes the layered controller so that the `Location` header is dropped and the field order of the 201 body changes; the only suite that checks the layered contract is the skipped one, and nobody notices for two weeks.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| Day 0 | The controller change is merged; the offline suite is green |
| Day 3 | A mobile client developer reports that the field order of the 201 body changed for the layered deployment only |
| Day 3 | The offline run is re-read: its skipped count is high (PREDICTED about 98 declared tests skipped, 71 of them layered, but the real surefire figure is not predictable) |
| Day 4 | `bash scripts/test.sh layered --with-db` fails the contract test on field order |

Detection (commands; verify on the Mac).

```bash
# working directory: week-06
bash scripts/test.sh all                       # offline: look at skipped= per variant, not only at failures=
bash scripts/db-up.sh
bash scripts/test.sh layered --with-db         # the database enabled: the layered contract and service tests run
bash scripts/run-scenario.sh S06-12            # asserts per variant that tests_run is at least a documented minimum and reports the skipped count
```

Root cause. The only executable definition of the HTTP contract for layered needs a database, and the skip is silent by design: the project chose not to give layered a memory adapter (ADR-003), so its contract can only run on PostgreSQL. A green offline build therefore means "the plain tests and the rules passed", not "the contract holds". The skip guard is only an environment variable: when the variable is set but no database answers, the tests fail at context start instead of skipping, and surefire's count for a class-level skip is not predictable (17 section 8 item 15; a TCP-check `ExecutionCondition` would fix the first part).

Mitigation. Run the database stage on merge; treat a skipped count above a recorded baseline as a failure.

Fix. Make the offline report say which suites did not run; add a TCP-check condition (not implemented); keep the nightly database stage as a gate for merges that touch a controller, a mapper or an adapter.

Prevention. FF-08 of [15-LEADERSHIP.md](15-LEADERSHIP.md) at merge level; record the skipped count in the run header; an honest sentence in every status report: "layered contract: not run offline".

Reproduced by. S06-12 shows the totals and the skipped counts per variant; the skip mechanism itself is in the test sources. The two-week blind spot is PREDICTED.

### INC-08 The lab flag reaches a shared environment (all variants; gating reproduced by S06-11)

Story (ILLUSTRATIVE). A team copies the properties of the contract test (`pocketbank.lab.enabled=true`) into a staging profile so that its smoke test can reset the data. A colleague points a browser-based API explorer at the staging host; the explorer lists `/lab/reset`; a click deletes the staging transfers and ledger lines and restarts the id sequence. The lab endpoints have no token (17 section 8 item 5): their protection was loopback binding and a flag that defaults to false, and the staging host is not loopback.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| Week 1 | The flag is copied into the staging profile |
| Week 3 15:20 | A staging reset by a colleague; the QA team loses a test data set |
| Week 3 15:40 | The audit summary shows `transfers` 0; `/lab/info` answers 200 with `labEnabled` true |
| Week 3 16:30 | The flag is removed; the lab controller is dropped from the staging build |

Detection (commands; verify on the Mac).

```bash
# working directory: week-06
bash scripts/run-scenario.sh S06-11            # with the flag off every /lab/** path answers 404 not_found; the bind address is loopback; startup refusals
curl -sS -i http://127.0.0.1:20602/lab/info    # with lab off: PREDICTED 404 and {"status":404,"error":"not_found","message":"..."}
```

Root cause. A test-only capability was controlled by a configuration flag that is easy to copy, and the capability itself was unauthenticated. The loopback bind (`StartupChecks` accepts only loopback addresses, `onlyLoopbackAddressesAreAccepted` in the onion tests) would have refused a non-loopback bind at start, but the staging environment overrode the bind address in the same change (the same person, the same pull request): both defences were defeated by one edit.

Mitigation. Remove the flag; restore the data from a backup (there is none in the lab: the data is fixture data); communicate to the team that `/lab/reset` exists for a reason.

Fix. For a deployable, remove the lab controller and the fault implementation from the build; keep the seam interface (ADR-011, ADR-014). Add authentication before any shared deployment.

Prevention. Gate S06-11 (flag off gives 404, loopback only); a deploy check that fails when `pocketbank.lab.enabled` is true outside a lab profile; secret and config scanning; the checklist item 2 of [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md) section "Migration checklist".

Reproduced by. S06-11 proves the gating for clean, hexagonal and onion (404 without the flag, loopback bind, startup refusals; the lab-off case of layered is not covered because layered starts only with a database); the exposure and the click are PREDICTED.

## 4. Blameless postmortem template (use for every incident above and for your own)

| Section | Content |
|---|---|
| Summary | one paragraph, customer words first |
| Impact | counts and amounts, each labelled (ILLUSTRATIVE, measured, estimated) |
| Timeline | UTC times, what was known at each point, not what we know now |
| Detection | how it was found and how it could have been found sooner |
| Root cause | the mechanism, then the contributing causes (process, tests, rules) |
| Mitigation and fix | what stopped the harm, what removes the cause |
| Prevention | a test, a rule, a gate or a scenario; never "be more careful" |
| What went well | defences that worked (a guard, an audit) |
| Open questions | what we could not determine |
| Evidence | the check IDs (C-01 to C-20) or scenario that proves the prevention, and whether it has run |

## 5. Which prevention catches which incident (summary)

| Incident | Static rule (ArchUnit) | Compare metric | Plain test | Contract on memory | Contract and scenarios on jdbc | Audit endpoint |
|---|---|---|---|---|---|---|
| INC-01 repository in controller | yes (web to repository) | no | no | no | no | yes, after the fact |
| INC-02 Spring in the core | yes (R1, R3, R6) | yes (`inner_spring_imports`) | no (Spring jars are on the test classpath) | no | no | no |
| INC-03 transaction in the wrong ring | only if Spring is forbidden in that ring (not in adapters) | yes (`transactional_sites`) | decorator tests with a counting executor | no (memory is blind) | yes (S06-05, contract rollback tests) | yes |
| INC-04 adapter swap | no | no | no | no (hides it) | only if a test states the expectation | no |
| INC-05 same-key race | no | no | yes (scripted fakes) | partly (sequential replay) | partly (S06-07 burst 2 without a drained balance) | no |
| INC-06 rule checks nothing | the probes are the defence | no | no | no | no | no |
| INC-07 skipped tests | no | `tests_*` counts only | no | no | the skipped suite is the gap | no |
| INC-08 lab flag exposed | no | no | startup checks (persistence, password, loopback) | no (the suite runs with the flag on) | S06-11 (clean, hexagonal, onion; layered lab-off not covered) | no |

Reading: no single control catches everything. The architecture rules catch dependency violations, the Compare tool catches drift in counts, the plain tests catch rule bugs, the contract suite catches API drift, the database scenarios catch what a real store does, and the audit catches money that stopped adding up. The incidents where every column is "no" or "partly" (INC-04, INC-05 against a real database) are the gaps a later round should close.
