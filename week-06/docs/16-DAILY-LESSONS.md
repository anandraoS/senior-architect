# 16 - Daily Lessons (Week 06, PocketBank Architecture Lab)

Status: GENERATED / NOT EXECUTED. Every command below was written but never run. Every output is a PREDICTION from reading the code, labelled PREDICTED, ESTIMATE or
UNVERIFIED; where a command depends on macOS, Docker, PostgreSQL, curl, Maven resolution, ArchUnit 1.4.1 or Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 behaviour it is
marked "verify on the Mac". Measurement tables are blank. Learning mastery is a separate status from generation (see [../../00-foundation/PROGRESS.md](../../00-foundation/PROGRESS.md));
nothing here is complete until you have done the work. The 24 known items (23 OPEN, 1 FIXED) are in [17-VERIFICATION.md](17-VERIFICATION.md) section 8; they are cited as
"17 section 8 item N". No day claims that one architecture is better, faster or simpler: each states a criterion and a PREDICTED direction, and the lab shows no throughput or latency
difference between the four variants.

Six sessions of about 90 minutes plus one optional revision day. Every day has the same six blocks:

| Block | Minutes (ESTIMATE) | Purpose |
|---|---|---|
| Goal | 2 | One sentence: what you can do at the end that you could not at the start |
| Read | 20 | Specific reading (concept guide sections, ADRs, the real classes), then say the idea aloud with the kid-friendly picture |
| Do | 40 | Real scripts and commands of this repository, each marked "verify on the Mac" |
| Think | 15 | Questions to answer on paper before reading the explanation |
| Expected (PREDICTED) | 3 | What you should see and when the prediction would be wrong |
| Self-check | 10 | Questions to answer without notes; if you cannot, repeat the Read block |

## How to use this file

1. Working directory is `week-06` for every command unless stated. The parent folder name (`senior -architect`) contains a space: quote any path you type that includes it.
2. Setup is not counted in the session. Before Day 1 follow [02-SETUP.md](02-SETUP.md): Java 21 on the `PATH` (never export `JAVA_HOME` for this project), Maven 3.9.x, curl, Docker with the Compose v2
   plugin (only for the database), and a first successful `bash scripts/build.sh all`. The first Maven build downloads Spring and ArchUnit and can take longer than a session block (verify on the Mac).
   Check C-01 (Spring Boot 4.0.0 and its starters resolve), C-02 (ArchUnit 1.4.1) and C-03 (the shared contract sources compile into each variant) before you trust any prediction below; known defect 13
   (17 section 8 item 13) says Boot 4.0.0 could not be resolved on the generation machine.
3. `layered` needs PostgreSQL (it has no memory adapter by design, ADR-003). Start the database with `bash scripts/db-up.sh` at the beginning of Day 1 and keep it up until Day 5; `bash scripts/db-down.sh` ends the
   lab. The password is generated into `.run/db-password` and handed to the JVM only through the environment variable `PB_DB_PASSWORD` by `start.sh`; never print it and never type it on a command line.
4. Clean, hexagonal and onion default to `memory`: Days 2 to 4 need no database for those three. Start every session with the variant of the day plus `--lab` (lab mode is needed for resets and failure
   injection); end every day with `bash scripts/stop.sh all`.
5. The four applications may run at the same time (ports 20601 to 20604). The lessons run one or two at a time to keep the output readable.
6. Keep a notebook. At the end of each session write three lines: what I predicted, what happened (or "not run"), what I would check next. Replace every number printed here by your own observation, or write
   "not run". Never write a result you did not see.
7. Core work fits the session. The full scripted scenarios (`bash scripts/run-scenario.sh S06-NN`) start and stop the variants themselves and are listed as optional extended exercises; their durations are
   ESTIMATES from the scenario headers. `run-scenario.sh all` never starts the database and counts a precondition failure as FAIL (17 section 8 item 21), so run scenarios one at a time after `db-up.sh`.
8. Never edit the shared sources to "make a lesson pass". The experiments that modify a file (Day 6) are done on a throwaway edit that you revert and never commit.

Helpers used on several days (copy into your terminal, not into a file; verify on the Mac that they behave as written; the names start with `pb_` so they do not shadow shell commands):

```bash
# working directory: week-06
pb_port() { case "$1" in layered) echo 20601;; clean) echo 20602;; hexagonal) echo 20603;; onion) echo 20604;; esac; }
pb_url()  { echo "http://127.0.0.1:$(pb_port "$1")"; }
# pb_xfer VARIANT KEY FROM TO AMOUNT -> status line, replay header (if any), body
pb_xfer() { curl -sS -i -H "Idempotency-Key: $2" -H 'Content-Type: application/json' \
              --data-raw "{\"fromAccount\":\"$3\",\"toAccount\":\"$4\",\"amountMinor\":$5}" "$(pb_url "$1")/api/v1/transfers" \
            | sed -n '1p;/^[Ii]dempotent-Replay/p;$p'; echo; }
pb_get()      { curl -sS "$(pb_url "$1")$2"; echo; }                       # pb_get clean /api/v1/accounts
pb_accounts() { pb_get "$1" /api/v1/accounts; }
pb_audit()    { pb_get "$1" /api/v1/audit/summary; }
pb_info()     { pb_get "$1" /lab/info; }
pb_fail()     { curl -sS -X POST "$(pb_url "$1")/lab/failure?at=$2"; echo; }  # NONE | AFTER_DEBIT | AFTER_CREDIT
pb_reset()    { curl -sS -X POST "$(pb_url "$1")/lab/reset"; echo; }          # {"status":"reset","accounts":2}
```

Fixture and fixed facts: `ACC-A` "Asha Rao" and `ACC-B` "Bala Iyer", 100000 minor units each (INR 1,000.00), total 200000; the standard transfer is 10000 (INR 100.00) giving 90000 and 110000; an idempotency
key matches `^[A-Za-z0-9._-]{8,64}$` (use a NEW key for each new intention or reset first); ids look like `TRF-000001`. Everything is fictional.

Reading references that exist outside this repository (look them up; they are standard): Robert C. Martin, "The Clean Architecture" (the blog post and the book chapter on the dependency rule); Alistair Cockburn,
"Hexagonal architecture" (ports and adapters); Jeffrey Palermo, "The Onion Architecture"; Martin Fowler, "Patterns of Enterprise Application Architecture" (Repository, Unit of Work, Service Layer);
Neal Ford, Rebecca Parsons and Patrick Kua, "Building Evolutionary Architectures" (fitness functions); the ArchUnit user guide (layered and onion architecture checks); the Spring Framework reference on
declarative transaction management and proxies; the PostgreSQL manual on `SELECT ... FOR UPDATE` and on sequences.

## Scenario integration map

The twelve labs S06-01 to S06-12 are spread over the six days. Each day has a core part that fits the session (short commands) and an optional full scenario. Durations are ESTIMATES from the scenario headers for a
first run on the Mac including JVM starts. A scenario passing means its scripted assertions held on that run on that machine; it is not a performance claim.

| Scenario | Topic | Day | Core part (inside the session) | Optional full scenario | Assertions | Estimated full run |
|---|---|---|---|---|---|---|
| S06-01 | Standard transfer on all four | 1 | layered by hand, then clean, hexagonal, onion on later days | `bash scripts/run-scenario.sh S06-01` | 58 | 1 to 2 minutes |
| S06-03 | Idempotency parity | 1 | replay and reuse on layered | `bash scripts/run-scenario.sh S06-03` | 55 | 1 to 2 minutes |
| S06-09 | Domain without Spring (plain tests, Compare) | 2, 3, 4 | the `*PlainTest` run of the variant of the day | `bash scripts/run-scenario.sh S06-09` | 25 | 2 to 6 minutes |
| S06-04 | Validation and error parity | 2 | five bad requests by hand on clean | `bash scripts/run-scenario.sh S06-04` | 419 | 1 to 3 minutes |
| S06-11 | Startup refusal, lab gating, loopback | 4 | lab disabled gives 404; unknown persistence refused | `bash scripts/run-scenario.sh S06-11` | 40 | 2 to 5 minutes |
| S06-02 | Rollback on injected failure | 5 | AFTER_DEBIT and AFTER_CREDIT by hand | `bash scripts/run-scenario.sh S06-02` | 88 | 1 to 2 minutes |
| S06-05 | Real PostgreSQL rollback and restart | 5 | clean on jdbc by hand | `bash scripts/run-scenario.sh S06-05` | 72 | 2 to 4 minutes |
| S06-06 | Persistence swap; layered refuses memory | 5 | restart clean on the other store | `bash scripts/run-scenario.sh S06-06` | 15 | 2 to 4 minutes |
| S06-07 | Twenty parallel opposite transfers | 5 | read the script, run it as the extended exercise | `bash scripts/run-scenario.sh S06-07` | 56 | 2 to 4 minutes |
| S06-10 | Transaction placement report | 5 | `pb_info` of each variant, Compare listing | `bash scripts/run-scenario.sh S06-10` | 30 | 1 to 2 minutes |
| S06-08 | Architecture rules and probes | 6 | `Architecture*Test` for all four | `bash scripts/run-scenario.sh S06-08` | 40 | 3 to 8 minutes |
| S06-12 | Full unit suite offline | 6 (Revision day) | `test.sh all` | `bash scripts/run-scenario.sh S06-12` | 17 | 3 to 8 minutes |

Assertion counts follow the scenario headers; recount from the files (the total is 915). A scenario that finds its precondition missing exits 2 and asserts nothing. Question numbers and topics refer to
[13-QUESTIONS.md](13-QUESTIONS.md); decision numbers to [adr/README.md](adr/README.md) and [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md). The long explanations live in
[04-CONCEPTS.md](04-CONCEPTS.md) and the cheat sheets in [05-NOTES.md](05-NOTES.md).

## Day 1

### Goal

Meet the contract and the layered variant: run the standard transfer against `layered`, see the replay, the key reuse and a rollback, then find in the code where the business rules, the transaction and the Spring
dependencies sit. Theme: the shared contract and the layered variant. Scenarios S06-01 and S06-03 (layered part).

### Read

1. Picture: a school building where the front desk calls the teachers' room which calls the library (layered), and the lift never goes up. Read [04-CONCEPTS.md](04-CONCEPTS.md) sections "The four variants on one
   page", "Layers: a building with floors", "The dependency rule: arrows point inward, never outward" and "Idempotency: the cloakroom ticket".
2. Read [adr/ADR-001-four-independent-builds-and-shared-contract-sources.md](adr/ADR-001-four-independent-builds-and-shared-contract-sources.md) (why four builds and one contract) and
   [adr/ADR-003-layered-variant-and-its-honest-weaknesses.md](adr/ADR-003-layered-variant-and-its-honest-weaknesses.md).
3. Open `variants/layered/src/main/java/com/senior/pocketbank/service/TransferService.java` and read the class comment, then `transfer`. Mark: the annotation, the three repository fields (concrete classes), the two
   `faultPoint.reach` calls, the second `findByKey` after the locks. Then open `variants/layered/src/test/java/com/senior/pocketbank/ArchitectureRules.java` and read the class comment.
4. Say aloud: why does the HTTP contract of [03-ARCHITECTURE.md](03-ARCHITECTURE.md) have to be identical in four variants, and what would a lab without a shared contract suite prove?

### Do

Build and start (the database first, because layered needs it; verify on the Mac, checks C-04, C-10):

```bash
# working directory: week-06
bash scripts/build.sh all
bash scripts/db-up.sh
bash scripts/start.sh --variant layered --lab
bash scripts/health.sh layered
```

The helpers from "How to use this file" must be defined in your terminal. Then the three transfers of the story:

```bash
pb_info layered
pb_accounts layered
pb_xfer layered day1-key-0001 ACC-A ACC-B 10000      # the standard transfer
pb_xfer layered day1-key-0001 ACC-A ACC-B 10000      # the replay
pb_xfer layered day1-key-0001 ACC-A ACC-B 5000       # same key, another request
pb_accounts layered
pb_audit layered
```

Now the rollback (the lab arms a failure after the debit):

```bash
pb_reset layered
pb_fail layered AFTER_DEBIT
pb_xfer layered day1-key-0002 ACC-A ACC-B 10000
pb_accounts layered
pb_get layered /api/v1/transfers/TRF-000001
pb_fail layered NONE
pb_xfer layered day1-key-0002 ACC-A ACC-B 10000      # the retry with the SAME key
pb_accounts layered
```

Layered refuses the memory adapter, on purpose:

```bash
bash scripts/start.sh --variant layered --persistence memory
echo "exit status: $?"
```

Count the Spring imports in the service layer and look at the transaction sites (the Compare tool lists all four variants; look only at layered for now):

```bash
grep -c "^import org.springframework" variants/layered/src/main/java/com/senior/pocketbank/service/*.java
bash scripts/compare.sh --format table
```

Optional extended (about 5 to 10 minutes): `bash scripts/test.sh layered --with-db -- -Dtest=VariantContractTest` runs the 48-test shared suite against layered with the database (the flag hands
`.run/db-password` to Maven as an environment variable); and `bash scripts/run-scenario.sh S06-03`.

### Think

1. In `TransferService.transfer`, which line would you delete to make the replay fail under concurrency, and which test or scenario would notice? (Hint: the second `findByKey`.)
2. Where in the layered variant does the retry on the idempotency race live, and why is it not in the service? (Hint: the proxy and `replayAfterRace`.)
3. If you wanted to run the transfer rules without PostgreSQL, which part of `TransferService` could you call, and which part could you not?
4. Name two things the layered rules (`ArchitectureRules`) forbid and one thing they do NOT forbid that the other three variants do.
5. Predict the status and `error` code of the second and third `pb_xfer` of the story before you run them.

### Expected (PREDICTED)

- `pb_info layered` prints `"variant":"layered"`, `"persistence":"jdbc"`, `"transactionPlacement":"declarative @Transactional on the service layer"`, `"failureAt":"NONE"` and `"labEnabled":true`.
- The first transfer answers `HTTP/1.1 201` and a body starting `{"transferId":"TRF-000001","fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":10000,"status":"COMPLETED","fromBalanceMinor":90000,"toBalanceMinor":110000,"createdAt":`;
  the replay answers 200 with a line `Idempotent-Replay: true` and the same body; the reuse answers 422 with `"error":"idempotency_key_reused"`; the accounts show 90000 and 110000; the audit shows `"balanced":true` with
  `"transfers":1` and `"ledgerEntries":2`.
- After the lab reset and the armed failure the transfer answers 500 `transfer_failed`, both accounts are 100000, `GET /api/v1/transfers/TRF-000001` answers 404, and after `NONE` the retry with the same key answers 201.
  The id of that retry is not asserted by the contract (it may be `TRF-000002` on jdbc: 17 section 8 item 18).
- The memory start is refused with a message that mentions persistence and the layered limitation, and exit status 1.
- `grep -c` prints a positive count for at least `TransferService.java`; the sum over the files is the idea behind the PREDICTED `inner_spring_imports` of 10 for layered (the inner files also include `model`, which should add 0).
- Wrong if: the replay answers 201 (the key was not stored with the transfer), the failure leaves a balance changed (the exception was swallowed), or `start.sh` starts layered on memory (the refusal is broken, check C-16).

### Self-check

1. What are the four layers of the variant and which direction may calls go?
2. What does the idempotency fingerprint contain, and which status does a key reuse give?
3. Where is the transaction opened in layered, and what is the Compare key that shows it?
4. Why is the layered service hard to test without PostgreSQL, in one sentence with a class name?
5. Which three facts must be identical in all four variants and which one is allowed to differ? (Status, error code, field order: identical; message text: variant-specific.)

---

## Day 2

### Goal

Meet clean architecture: run the same story against `clean`, then prove with a plain test run and an import listing that the use case and the entities know no Spring, no JDBC and no HTTP; and see what the presenter
does. Theme: clean architecture, entities, use cases, adapters. Scenarios S06-09 (clean part) and S06-04 (a few requests by hand).

### Read

1. Picture: a castle with a moat; the recipe book in the middle has never heard of the delivery rider. Read [04-CONCEPTS.md](04-CONCEPTS.md) sections "Entities, use cases, adapters: who is the king, who is the
   manager, who is the postman", "Repository: the librarian", "Output boundary versus a return value" and the vocabulary table.
2. Read [adr/ADR-004-clean-architecture-variant.md](adr/ADR-004-clean-architecture-variant.md).
3. Open, in this order: `variants/clean/src/main/java/com/senior/pocketbank/entity/TransferRules.java`, `usecase/TransferMoneyInteractor.java`, `usecase/TransferMoney.java`, `usecase/TransferOutputBoundary.java`,
   `adapter/web/TransferPresenter.java`, `framework/config/WiringConfig.java`. Mark every import and say which ring it points at.
4. Say aloud: why does `TransferMoney.execute` return `void` and take the output boundary per call (17 section 8 item 16)? What would you lose and gain with a returned `TransferResponse`?

### Do

Start clean (memory by default; no database needed) and run the same story with new keys:

```bash
# working directory: week-06
bash scripts/start.sh --variant clean --lab
pb_info clean
pb_xfer clean day2-key-0001 ACC-A ACC-B 10000
pb_xfer clean day2-key-0001 ACC-A ACC-B 10000
pb_xfer clean day2-key-0001 ACC-A ACC-B 5000
pb_audit clean
```

Five bad requests (compare the status and the `error` code with what you predicted from [05-NOTES.md](05-NOTES.md) section 2.1):

```bash
pb_xfer clean day2-key-0002 ACC-A ACC-A 100          # same account
pb_xfer clean day2-key-0003 ACC-A ACC-B 0            # amount below 1
pb_xfer clean day2-key-0004 ACC-A ACC-Z 100          # unknown account
pb_xfer clean day2-key-0005 ACC-B ACC-A 500000       # within 1..100000000 but more than the balance of ACC-B
pb_xfer clean short ACC-A ACC-B 100                  # key shorter than 8 characters
```

The imports of the use case, and the plain test run (offline; the test run removes any ambient `PB_DB_PASSWORD`; verify on the Mac, check C-14):

```bash
grep -n "^import" variants/clean/src/main/java/com/senior/pocketbank/usecase/TransferMoneyInteractor.java
grep -rln "org.springframework" variants/clean/src/main/java/com/senior/pocketbank/entity variants/clean/src/main/java/com/senior/pocketbank/usecase
bash scripts/test.sh clean -- -Dtest='*PlainTest'
```

Read the fakes that make the plain tests possible: `variants/clean/src/test/java/com/senior/pocketbank/usecase/FakeBank.java`, `RecordingTransferOutput.java`, `ScriptedFaultPoint.java`, then the first three tests of
`TransferMoneyInteractorPlainTest`. Optional extended (about 5 minutes): `bash scripts/run-scenario.sh S06-04` (the scenario starts and stops the variants itself, and needs the database because of layered).

### Think

1. Which single class would change if the maximum transfer became INR 50,000.00, and which tests would you edit first? (See I1 in [04-CONCEPTS.md](04-CONCEPTS.md).)
2. `TransferMoneyInteractor` locks the accounts BEFORE it looks up the idempotency key; layered looks up first. Which behaviour is the same and which concern (a drained balance under a duplicate) is the reason? (See 3.1.)
3. What does the interactor do with an exception thrown inside `transactions.execute(...)`, and who builds the 500 body? Why does the body never show an exception class?
4. The output boundary lives in `usecase`, the presenter in `adapter.web`. What would ArchUnit rule R2 say if you moved `TransferOutputBoundary` into `adapter.web`?
5. Predict the five answers above before you run them.

### Expected (PREDICTED)

- `pb_info clean` shows `"variant":"clean"`, `"persistence":"memory"` and `"transactionPlacement":"use case calls the TransactionBoundary port (owned by the use-case ring)"`.
- The story answers as on Day 1: 201, 200 with `Idempotent-Replay: true`, 422 `idempotency_key_reused`; audit balanced with one transfer and two ledger entries.
- The five bad requests: 422 `same_account`; 422 `invalid_amount`; 404 `account_not_found`; 422 `insufficient_funds` (ACC-B holds 110000 after the first transfer, so 500000 exceeds it); 400 `invalid_idempotency_key`.
  Every body has exactly the three fields `status`, `error`, `message` in that order.
- The import listing of the interactor shows only `java.time`, `java.util` and `com.senior.pocketbank.entity` classes; the second `grep` prints nothing; the plain test run prints a `variant=clean tests_run=` line (PREDICTED about 100
  from the reviewers' recount of the `*PlainTest` classes; your number replaces it) with `failures=0 errors=0`.
- Wrong if: the `grep` finds Spring in `usecase` (a leak; R2 and R6 should be red), or `tests_run=0` (the filter matched nothing: check the class names).

### Self-check

1. Name the four rings of clean architecture and one class of this project in each.
2. Which interface does the presenter implement, and which ring owns it?
3. Who owns the transaction scope in clean, and which class implements the scope for jdbc and which for memory?
4. Why can the plain tests of clean run with no Spring jar on their classpath?
5. What is the cost of this design in files? (PREDICTED 40 inner files for clean; the number you measure on Day 6 replaces it.)

---

## Day 3

### Goal

Meet hexagonal architecture: find the input ports, the output ports and the adapters of the transfer, show that the core has no transaction concept and that a decorator in the composition root adds it, and run the
decorator tests with a counting executor. Theme: ports and adapters. Scenario S06-09 (hexagonal part) and S06-10 (the hexagonal row).

### Read

1. Picture: a computer case with USB sockets; the case owns the socket shape, every device brings a plug. Read [04-CONCEPTS.md](04-CONCEPTS.md) sections "Ports and adapters: a computer with sockets", "Inversion of
   control, dependency injection, dependency inversion: three different things", "The composition root: where the wiring lives" and the hexagonal rows of "Transaction boundaries: four places for the same promise".
2. Read [adr/ADR-005-hexagonal-variant-ports-and-adapters.md](adr/ADR-005-hexagonal-variant-ports-and-adapters.md) and the hexagonal part of [adr/ADR-007-transaction-placement-per-variant.md](adr/ADR-007-transaction-placement-per-variant.md).
3. Open, in this order: `variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/in/TransferMoneyUseCase.java`, `application/port/out/LoadAccountsPort.java` (and the other four output ports),
   `application/service/TransferMoneyService.java`, `bootstrap/TransactionalTransferUseCase.java`, `bootstrap/UseCaseConfig.java`, `bootstrap/TransactionExecutor.java`. Note where `TransactionExecutor` is declared and why that
   matters (it is in `bootstrap`, outside the core).
4. Read the hexagonal `ArchitectureRules`, rules R4 and R5 first. Say aloud: what is the difference between R4 (adapter.in) and R5 (adapter.out)?

### Do

```bash
# working directory: week-06
bash scripts/start.sh --variant hexagonal --lab
pb_info hexagonal
pb_xfer hexagonal day3-key-0001 ACC-A ACC-B 10000
pb_xfer hexagonal day3-key-0001 ACC-A ACC-B 10000
pb_accounts hexagonal
pb_audit hexagonal
```

Prove from the source that neither the domain nor the application imports Spring, JDBC or any transaction type (verify on the Mac; both commands should print nothing):

```bash
grep -rln "org.springframework\|java.sql\|jakarta" variants/hexagonal/src/main/java/com/senior/pocketbank/domain variants/hexagonal/src/main/java/com/senior/pocketbank/application
grep -rn "^import.*[Tt]ransaction" variants/hexagonal/src/main/java/com/senior/pocketbank/domain variants/hexagonal/src/main/java/com/senior/pocketbank/application
grep -rln "TransactionTemplate" variants/hexagonal/src/main/java
```

The third command should list exactly one file (the first two print nothing according to the source reading; if one prints a file, open it before you judge, because a comment may match the first pattern). Now the decorator and service tests, offline (verify on the Mac, C-14):

```bash
bash scripts/test.sh hexagonal -- -Dtest=TransactionalDecoratorPlainTest
bash scripts/test.sh hexagonal -- -Dtest='*PlainTest'
```

Read `variants/hexagonal/src/test/java/com/senior/pocketbank/application/FakePorts.java` and the first three tests of `TransferMoneyServicePlainTest`, then `TransactionalDecoratorPlainTest.anIdempotencyRaceIsRetriedOnceInANewTransaction`.
Finally read `UseCaseConfig.transferMoneyUseCase` and answer: how many beans of type `TransferMoneyUseCase` exist, and which one can a controller receive?

### Think

1. The application service has no transaction code and no annotation. Where does atomicity come from, and which class would you check first if a half-applied transfer ever appeared?
2. `TransactionExecutor` is declared in `bootstrap`, not in `application.port.out`. What would change in the dependency picture if it were declared in `port.out`, and who would then need to import it?
3. Rule R4 forbids `adapter.in` from `application.service`. Which line in `TransferController` would break the rule, and what would a probe for it look like? (Read `WebUsesService` in the probe package.)
4. Why does the hexagonal service write the transfer row BEFORE the balances? (Read the comment in `TransferMoneyService`.)
5. Predict which of the three `grep` commands print something, and what the decorator test names tell you about the retry policy (once, not twice).

### Expected (PREDICTED)

- `pb_info hexagonal` shows `"variant":"hexagonal"`, `"persistence":"memory"`, `"transactionPlacement":"decorator on the input port, applied in the composition root"`.
- The story answers as on Day 1 and Day 2 (201, then 200 with the replay header); the audit is balanced.
- The first two `grep` commands print nothing; the third prints `variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/SpringTransactionExecutor.java`.
  (Wrong if a Javadoc or a stray import of `TransactionTemplate` appears elsewhere; then read the file before judging.)
- `TransactionalDecoratorPlainTest` runs 8 tests (declared count from the file), PREDICTED to pass; `*PlainTest` prints a `tests_run` near the reviewers' recount of 75 (yours replaces it).
- One bean of type `TransferMoneyUseCase`, the decorated one; the plain `TransferMoneyService` is created inline and is not a bean.

### Self-check

1. Which interface is the input port of the transfer and which classes implement it (plain and decorated)?
2. Name the five output ports and the adapters that implement them for memory and for jdbc (the fault port has one implementation).
3. What does the decorator do on an `IdempotencyRaceException`, and what does it do on a business failure?
4. Why is the hexagonal core described as "without a transaction concept", and what is the price (one extra class, one more bean)?
5. What does ArchUnit rule R9 protect?

---

## Day 4

### Goal

Meet onion architecture: place every class of the transfer in the four rings, see that the domain ring OWNS the `UnitOfWork` and the `FaultPoint`, find where the key format and the error translation live, and see the lab gating and
startup refusals. Theme: onion rings. Scenarios S06-09 (onion part) and S06-11 (core part).

### Read

1. Picture: an onion with the heart in the middle; you can peel the outside without touching the heart. Read [04-CONCEPTS.md](04-CONCEPTS.md) sections "Onion rings: peel from the outside", "Unit of work: one shopping
   basket, one checkout" and "Swapping persistence by property".
2. Read [adr/ADR-006-onion-variant.md](adr/ADR-006-onion-variant.md) and [adr/ADR-011-fault-point-seam-for-failure-injection.md](adr/ADR-011-fault-point-seam-for-failure-injection.md).
3. Open: `variants/onion/src/main/java/com/senior/pocketbank/core/model/Account.java`, `core/service/TransferDomainService.java`, `core/repository/UnitOfWork.java`, `core/repository/FaultPoint.java`,
   `application/TransferApplicationService.java`, `infrastructure/config/SpringUnitOfWork.java`, `infrastructure/config/AppConfig.java`. Then the onion `ArchitectureRules.onionRings`.
4. Say aloud: what is the job of the domain-services ring here, and would you miss it if you deleted `core.service`? (Honest answer needs the file count: PREDICTED 38 inner files for onion against 25 for hexagonal.)

### Do

```bash
# working directory: week-06
bash scripts/start.sh --variant onion --lab
pb_info onion
pb_xfer onion day4-key-0001 ACC-A ACC-B 10000
pb_xfer onion day4-key-0001 ACC-A ACC-B 10000
pb_xfer onion day4-key-0001 ACC-A ACC-B 5000
pb_accounts onion
pb_audit onion
```

Lab gating and refusals (S06-11 core; verify on the Mac): restart onion WITHOUT `--lab`, ask for the lab info, then restart with `--lab`:

```bash
bash scripts/start.sh --variant onion
curl -sS -i "$(pb_url onion)/lab/info"
bash scripts/start.sh --variant onion --lab
bash scripts/start.sh --variant onion --persistence bogus
echo "exit status: $?"
```

The last command is refused by `start.sh` itself, which validates the option before anything is started; the application's own startup checks are exercised by scenario S06-11 and by the onion `StartupChecksTest` (5 declared tests):

```bash
bash scripts/test.sh onion -- -Dtest='*PlainTest'
bash scripts/test.sh onion -- -Dtest=StartupChecksTest
```

Exercise on paper (15 minutes of the Do block): fill the mapping of the transfer between clean and onion, then check yourself against the table in "Entities, use cases, adapters" of [04-CONCEPTS.md](04-CONCEPTS.md):

| Role | clean class | onion class |
|---|---|---|
| business rule: funds, amount, same account | ? | ? |
| order of steps of the use case | ? | ? |
| interface to storage | ? | ? |
| transaction scope interface | ? | ? |
| where the key format is checked | ? | ? |
| class that implements the transaction for jdbc | ? | ? |

### Think

1. The key format (`KEY_PATTERN`) lives in `TransferApplicationService`, not in `TransferDomainService`. Is that a rule about money or about the request? Would you move it, and what test would you change?
2. `TransferApplicationService.transfer` catches `DomainException` and calls `translate`. Why is that the ONE place where a domain violation becomes an application error?
3. `UnitOfWork` declares `inTransaction` and `inReadOnlyTransaction` with different names. Why not an overload? (Read the Javadoc.)
4. The jdbc repository classes carry `@ConditionalOnProperty` and register themselves; `AppConfig` sees only interfaces. What does that buy the ArchUnit `config` adapter?
5. Predict the status of `/lab/info` without `--lab` and the body's `error` code.

### Expected (PREDICTED)

- `pb_info onion` shows `"variant":"onion"`, `"persistence":"memory"`, `"transactionPlacement":"application service uses the UnitOfWork interface owned by the domain ring"`.
- The story answers 201, 200 (replay header), 422 `idempotency_key_reused`; balances 90000 and 110000; the audit is balanced.
- Without `--lab` the lab info answers `HTTP/1.1 404` with `{"status":404,"error":"not_found","message":"..."}`.
- `--persistence bogus` is refused with a usage message and a non-zero exit status (1); no process is started for it.
- The mapping table answers: rule `entity.TransferRules` / `core.service.TransferDomainService`; order `usecase.TransferMoneyInteractor` / `application.TransferApplicationService`; storage interface
  `usecase.AccountGateway` and friends / `core.repository.AccountRepository` and friends; scope interface `usecase.TransactionBoundary` / `core.repository.UnitOfWork`; key format `entity.TransferRules.checkIdempotencyKey`
  (via `Identifiers`) / `application.TransferApplicationService.requireValidKey`; jdbc implementation `framework.config.SpringTransactionBoundary` / `infrastructure.config.SpringUnitOfWork`.
- Wrong if: the lab info answers 200 without `--lab` (the gating is broken, a security finding), or `StartupChecksTest` reports a count other than 5 (recount; 17 section 8 and 10 Testing).

### Self-check

1. List the four rings of the onion variant and one class in each.
2. Which ring owns `UnitOfWork`, and which class implements it for jdbc and for memory?
3. What is the difference between a domain service and an application service in this code, in one sentence each?
4. Which ArchUnit API builds the ring rule, and why are the layers declared optional? (Probe runs import only a few classes.)
5. What does the onion variant cost compared with hexagonal, in the Compare key you would look at? (`inner_files`, PREDICTED 38 against 25.)

---

## Day 5

### Goal

Watch a transfer fail in the middle and leave no trace in memory and in PostgreSQL, compare where each variant draws the transaction boundary, swap persistence by property without touching an inner ring, and see the one
visible difference (transfer ids after a rollback). Theme: transactions, rollback and persistence swap. Scenarios S06-02, S06-05, S06-06, S06-07, S06-10.

### Read

1. Picture: tidying a room with a camera (snapshot, then restore). Read [04-CONCEPTS.md](04-CONCEPTS.md) sections "A transaction is all-or-nothing", "Transaction boundaries: four places for the same promise",
   "Unit of work", "Swapping persistence by property", "Lock order" and "Proxies, scopes and consistent reads".
2. Read [adr/ADR-007-transaction-placement-per-variant.md](adr/ADR-007-transaction-placement-per-variant.md) and
   [adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md](adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md).
3. Open `variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/memory/MemoryStore.java` (`inUnit`), `framework/config/SpringTransactionBoundary.java` and the jdbc `JdbcAccountGateway`
   (the `lockForUpdate` statement). Then the same trio for onion: `MemoryUnitOfWork`, `SpringUnitOfWork`, `JdbcAccountRepository`.
4. Say aloud: why is the idempotency key stored in the same transaction as the money, and what would a rollback of the money without the key do to the retry?

### Do

Part A, memory rollback in clean (no database needed for this part; verify on the Mac):

```bash
# working directory: week-06
bash scripts/start.sh --variant clean --lab
pb_fail clean AFTER_DEBIT
pb_xfer clean day5-key-0001 ACC-A ACC-B 10000
pb_accounts clean
pb_get clean /api/v1/transfers/TRF-000001
pb_audit clean
pb_fail clean AFTER_CREDIT
pb_xfer clean day5-key-0002 ACC-A ACC-B 10000
pb_accounts clean
pb_audit clean
pb_fail clean NONE
pb_xfer clean day5-key-0002 ACC-A ACC-B 10000      # the retry with the key of the failed AFTER_CREDIT request
pb_audit clean
```

Part B, the same on a real database (database up; the password is read by the script from `.run/db-password`; verify on the Mac, checks C-07, C-10, C-11):

```bash
bash scripts/start.sh --variant clean --persistence jdbc --lab
pb_reset clean
pb_fail clean AFTER_CREDIT
pb_xfer clean day5-key-0003 ACC-A ACC-B 10000
pb_accounts clean
pb_fail clean NONE
pb_xfer clean day5-key-0003 ACC-A ACC-B 10000
pb_audit clean
bash scripts/stop.sh clean
bash scripts/start.sh --variant clean --persistence jdbc --lab
pb_accounts clean                                  # data survived the restart
```

Part C, the four placements side by side (starts the other three; layered is jdbc):

```bash
bash scripts/start.sh --variant layered --lab
bash scripts/start.sh --variant hexagonal --lab
bash scripts/start.sh --variant onion --lab
for v in layered clean hexagonal onion; do echo "$v"; pb_info "$v" | grep -o '"transactionPlacement":"[^"]*"'; done
bash scripts/compare.sh | grep "transactional_sites"
```

Part D, persistence swap proof for the other two variants (restart each on jdbc and repeat one standard transfer and one rollback):

```bash
bash scripts/start.sh --variant hexagonal --persistence jdbc --lab
bash scripts/start.sh --variant onion --persistence jdbc --lab
pb_reset hexagonal
pb_reset onion
pb_fail hexagonal AFTER_DEBIT
pb_xfer hexagonal day5-key-0004 ACC-A ACC-B 10000
pb_accounts hexagonal
pb_fail hexagonal NONE
pb_fail onion AFTER_DEBIT
pb_xfer onion day5-key-0004 ACC-A ACC-B 10000
pb_accounts onion
pb_fail onion NONE
bash scripts/stop.sh all
```

Optional extended (each 1 to 4 minutes, one at a time, database up): `bash scripts/run-scenario.sh S06-02`, then `S06-05`, `S06-06`, `S06-10`, and read `scenarios/S06-07.sh` before running `S06-07` (twenty parallel requests).

### Think

1. After the AFTER_CREDIT failure, which five things must be undone (balances, transfer row, key, two ledger lines), and which one thing is NOT undone on jdbc? (The sequence.)
2. Predict the `transferId` of the retry in Part A and in Part B before you run them, and say which ring or adapter makes them differ.
3. In which of the four variants can you find the snapshot restore, and in which the database rollback, and who triggers each?
4. Which variant has the retry on a duplicate key in the web layer, and why can it not be elsewhere? (The proxy.)
5. If you wanted the audit to be REPEATABLE READ in clean (it is READ COMMITTED today, 17 section 8 item 19), which two classes would you change and which none?

### Expected (PREDICTED)

- Part A: the AFTER_DEBIT request answers 500 `transfer_failed`; both accounts show 100000; `GET /api/v1/transfers/TRF-000001` answers 404; the audit shows `transfers` 0 and `ledgerEntries` 0 and `balanced` true. Same after
  AFTER_CREDIT. After `NONE` the retry with `day5-key-0002` answers 201 with `TRF-000001` (memory restores its sequence) and the accounts show 90000 and 110000.
- Part B: the failed request answers 500 `transfer_failed` and nothing is persisted; the retry with `day5-key-0003` answers 201; the transfer id is `TRF-000002` (PREDICTED: the sequence value consumed by the rolled-back
  transaction is not given back; 17 section 8 item 18; UNVERIFIED until run); after the restart the accounts still show 90000 and 110000 (the data is in PostgreSQL, the schema script is idempotent).
- Part C prints four different texts: `declarative @Transactional on the service layer`, `use case calls the TransactionBoundary port (owned by the use-case ring)`, `decorator on the input port, applied in the composition root`,
  `application service uses the UnitOfWork interface owned by the domain ring`; the `transactional_sites` lines show `service/...` files for layered and a single outer-ring file for each of the others (clean
  `framework/config/SpringTransactionBoundary.java`, hexagonal `bootstrap/SpringTransactionExecutor.java`, onion `infrastructure/config/SpringUnitOfWork.java`).
- Part D: both rollbacks leave 100000 and 100000. Any `Idempotent-Replay` or 5xx other than the injected `transfer_failed` is a defect to record.
- Wrong if: a balance changed after a 500 (the exception was swallowed or the unit was too small), the retry answers 200 or 422 (the key survived), or two placement texts are equal (S06-10 asserts they differ).

### Self-check

1. State the four placements in one line each, with the class that opens the transaction.
2. What is undone on rollback in memory and in jdbc, and why do the ids differ?
3. Why does the lock order (ascending id, one statement for jdbc) make opposite transfers deadlock-free?
4. Which property swaps the adapters, which variant refuses `memory`, and which check ID is about it? (`pocketbank.persistence`, layered, C-16.)
5. Which two claims about this week would you refuse to make from this day's evidence alone? (That one placement is faster; that the lab's memory rollback equals a database rollback under concurrency.)

---

## Day 6

### Goal

Run the ArchUnit rules and their violation probes, break a rule on purpose to see which instrument notices, compare coupling and testability with the Compare tool, and write a one-page defence of an architecture
choice that names its criteria and its PREDICTED direction. Theme: ArchUnit rules and violation probes, comparing coupling and testability, defending a choice. Scenarios S06-08, S06-09, S06-10 (Compare part) and, as an
optional extended exercise, S06-12.

### Read

1. Picture: a pencil mark on the door frame, and a toy deliberately held up to it to prove the mark works. Read [04-CONCEPTS.md](04-CONCEPTS.md) sections "Architecture rules as tests: a first look at fitness
   functions", "Fitness functions: strengths and blind spots", "Contract tests: one exam, four students", "The testing pyramid, per style" and "The cost of architecture, and when NOT to use each style".
2. Read [adr/ADR-009-archunit-core-library-rules-and-violation-probes.md](adr/ADR-009-archunit-core-library-rules-and-violation-probes.md), [adr/ADR-010-shared-black-box-contract-suite.md](adr/ADR-010-shared-black-box-contract-suite.md),
   [adr/ADR-015-compare-tool-metrics-for-coupling-and-testability.md](adr/ADR-015-compare-tool-metrics-for-coupling-and-testability.md) and
   [adr/ADR-016-choosing-an-architecture-decision-framework.md](adr/ADR-016-choosing-an-architecture-decision-framework.md), then [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) (read it AFTER you wrote your own answer in the Do block).
3. Open `variants/clean/src/test/java/com/senior/pocketbank/ArchitectureRules.java` (R1 to R6), then
   `variants/clean/src/test/java/com/senior/pocketbank/ArchitectureViolationProbeTest.java` and the probe class it uses for R6, `usecase/probe/springuse/UsecaseUsesSpringProbe.java`. Then the onion
   `ArchitectureRules.onionRings` and, for the contrast, the layered `layeredDependenciesPointDownward`.
4. Say aloud: what can ArchUnit NOT see (reflection, wiring by name, SQL text, runtime proxies, unused imports: 17 section 8 items 7 and 17), and which other instrument covers part of that gap?

### Do

Part A, the rules and the probes for all four variants (offline; verify on the Mac, checks C-02, C-13):

```bash
# working directory: week-06
bash scripts/test.sh all -- -Dtest='Architecture*Test'
```

Part B, the shared contract, once per variant, memory adapters (no database; layered is skipped because it needs one; verify on the Mac, C-05):

```bash
bash scripts/test.sh clean -- -Dtest=VariantContractTest
bash scripts/test.sh hexagonal -- -Dtest=VariantContractTest
bash scripts/test.sh onion -- -Dtest=VariantContractTest
```

Part C, break a rule on purpose (a throwaway edit: revert it by hand and never commit it). First an UNUSED import; second a real use:

```bash
# edit 1: add this line to the imports of
#   variants/clean/src/main/java/com/senior/pocketbank/usecase/TransferMoneyInteractor.java
#   import org.springframework.stereotype.Service;
bash scripts/test.sh clean -- -Dtest=ArchitectureTest
bash scripts/compare.sh --format flat | grep "variant.clean.inner_spring_imports"

# edit 2: add this annotation line directly above "public final class TransferMoneyInteractor"
#   @org.springframework.stereotype.Service
bash scripts/test.sh clean -- -Dtest=ArchitectureTest
bash scripts/test.sh clean -- -Dtest='*PlainTest'

# revert BOTH edits by hand, then confirm the file is back to normal
bash scripts/test.sh clean -- -Dtest=ArchitectureTest
```

Part D, compare coupling and testability. Run the tool, and copy the output into the BLANK table below (leave a cell blank if you did not run it):

```bash
bash scripts/compare.sh --format table
```

| Variant | main_files | inner_files | inner_spring_imports | transactional_sites | ports_or_interfaces | test_methods | tests_plain | tests_with_spring |
|---|---|---|---|---|---|---|---|---|
| layered | | | | | | | | |
| clean | | | | | | | | |
| hexagonal | | | | | | | | |
| onion | | | | | | | | |

Part E, defend a choice (20 minutes). On paper, WITHOUT reading [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) yet, answer the scenario: a four-person team builds a payments back office; about 25 business rules in year one; one
REST API; PostgreSQL only; high Spring experience; tests today run through the full application. Use this template:

1. My criteria, in priority order (for example: time to add the 26th rule, rules testable in milliseconds, onboarding time, storage change risk).
2. My choice, and the runner-up.
3. For each criterion, my PREDICTED direction and why (reference a number from your Compare table or a test name).
4. What would make me change my mind (a measurement I would take, with the threshold).
5. The cost I accept, in files and concepts.
6. One sentence that would be false if I claimed a speed advantage (there is none to claim).

Then read [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) and note where your reasoning differs.

Optional extended (3 to 8 minutes each): `bash scripts/run-scenario.sh S06-08`, `S06-09` (no database needed), `S06-12` (the full unit suite offline).

### Think

1. Part A prints one line per variant. Which class (`ArchitectureTest` or `ArchitectureViolationProbeTest`) would turn red first if someone weakened a rule so that it checks nothing, and which if someone added a forbidden import?
2. Part C edit 1 leaves `ArchitectureTest` green and raises a Compare number; edit 2 turns two rules red. Why does the same intention produce different readings in the two instruments?
3. Layered has no rule that forbids the service from importing Spring. Is that a defect of the rule set or the point of the variant? Say what you would add if you wanted layered to have an inner ring (a rule plus a refactoring).
4. `ContractSuite` compares only status and `error` code. Name one difference between two variants that it would NOT catch (17 section 8 item 20), and one thing a second shared suite could check.
5. Which of your criteria in Part E is measured by a Compare key, which by a test count, and which only by a team conversation?

### Expected (PREDICTED)

- Part A prints, per variant, a `tests_run` equal to the sum of the declared `ArchitectureTest` and `ArchitectureViolationProbeTest` methods (the reviewers' recount): layered 12 (7 + 5), clean 25 (10 + 15), hexagonal 26 (11 + 15),
  onion 11 (5 + 6), total 74, all with `failures=0 errors=0 skipped=0`. A different number means a recount is needed ([10 Testing](10-TESTING.md)); a failure on a probe means that a rule no longer catches its violation.
- Part B: `tests_run=48` for each of clean, hexagonal and onion (declared count of `ContractSuite`), no failures, assuming Boot 4 starts (C-01); the layered run needs the database and `--with-db` and is not part of this part.
- Part C edit 1: `ArchitectureTest` stays green (an unused import is not in the class file) and the Compare line prints `variant.clean.inner_spring_imports=1`. Edit 2: `ArchitectureTest` reports 2 failures, rules R2
  (`usecaseDependsOnlyOnEntityAndJava`) and R6 (`innerRingsHaveNoFrameworkImports`); the plain tests stay green (the annotation does nothing without a container). After the revert `ArchitectureTest` is green again with 0 for the Compare key.
- Part D: your own numbers; the reviewers' predictions to compare with are `inner_spring_imports` 10 / 0 / 0 / 0 and `inner_files` 26 / 40 / 25 / 38 in the order layered, clean, hexagonal, onion. Everything else is yours to fill.
  The numbers would contradict the prediction if layered showed 0 (the tool scanned the wrong folders) or if a clean variant showed above 0 (a leak: find the file with `grep`).
- Part E has no predicted answer; a defensible one states criteria and evidence, an indefensible one says "best practice".
- Wrong if: any Part A class is skipped (a skipped rule proves nothing), or `tests_run=0` (the filter matched no class).

### Self-check

1. Which three kinds of dependency can ArchUnit not see, and what instrument covers an unused import?
2. Why must a probe import both the violating class and the accessed production class (17 section 8 item 17)?
3. What does the shared contract suite prove, and what does it not?
4. Give one criterion for which layered is the PREDICTED better choice and one for which it is not, each with the reasoning and when the prediction would be wrong.
5. State, without notes, the four `transactionPlacement` texts and the four composition-root classes.

---

## Revision day (optional)

Goal: consolidate the six days into something you can teach and defend. Use the day for whatever your self-checks showed was weak. Suggested blocks (ESTIMATE 90 to 120 minutes; every command "verify on the Mac"):

1. Teach-back (20 minutes). Explain to an imaginary 12-year-old, in two minutes each, the four pictures (building, castle with a moat, computer with sockets, onion), the camera before tidying, the cloakroom ticket and the
   pencil mark on the door frame. Then draw from memory the four package maps of [05-NOTES.md](05-NOTES.md) section 2.2 and mark the arrows that ArchUnit forbids.
2. Scenarios in order (45 minutes, database up, one at a time, each starts and stops the variants itself). Write the exit status and the last line of each in the blank table. A scenario that exits 2 has asserted nothing.

```bash
# working directory: week-06
bash scripts/db-up.sh
bash scripts/run-scenario.sh S06-01
bash scripts/run-scenario.sh S06-02
bash scripts/run-scenario.sh S06-03
bash scripts/run-scenario.sh S06-10
bash scripts/run-scenario.sh S06-09
bash scripts/run-scenario.sh S06-08
bash scripts/stop.sh all
```

| Scenario | Exit status | Last line | Assertions passed / total (from the header) | Notes |
|---|---|---|---|---|
| S06-01 | | | | |
| S06-02 | | | | |
| S06-03 | | | | |
| S06-10 | | | | |
| S06-09 | | | | |
| S06-08 | | | | |

3. The full unit suite twice (30 minutes): first offline, then with the database (verify on the Mac; C-19):

```bash
bash scripts/test.sh all
bash scripts/db-up.sh
bash scripts/test.sh all --with-db
```

| Run | layered tests_run / skipped | clean | hexagonal | onion | total |
|---|---|---|---|---|---|
| offline | | | | | |
| with the database | | | | | |

   ESTIMATE from the count recounted from the files: the own tests total 497 and the contract suite adds 48 per variant that runs it, so 689 declared executions with the database and about 591 executed without, about 98 skipped (Reading B; Surefire may instead report 597 run with 6 skipped, see 10-TESTING; the layered contract run and the 50 database
   adapter tests are skipped); the printed skipped numbers are not predictable (17 section 8 item 15: a class-level skip may be reported as one container). If the database is up but `PB_DB_PASSWORD` is not handed over, or the
   reverse, the database classes fail at context start instead of skipping (the same item). Write the numbers you see, not the ones above.
4. The change-request drill (15 minutes, reading only, no edits): "a single transfer may not exceed INR 50,000.00". For each variant name the class that changes, the plain test you would edit first, and the shared
   contract test that must change (I1 in [04-CONCEPTS.md](04-CONCEPTS.md)). Then the second drill: "add a `file` persistence adapter" (N-I1 in [05-NOTES.md](05-NOTES.md)).
5. Question bank (20 minutes): answer five questions of [13-QUESTIONS.md](13-QUESTIONS.md) aloud, two about the dependency rule, one about transactions, one about idempotency, one about when NOT to use an architecture.
6. Cleanup: `bash scripts/stop.sh all` then `bash scripts/db-down.sh`. Add `--volumes` only if you want to delete the database volume (it deletes the lab data and, with `.run/`, forces a fresh init).

## Mastery rubric

Self-assessment, honest and evidence-based. Mastery is a status of YOU, not of the generated files; record the date and one line of evidence per row (a command output, a diagram you drew, a paragraph you wrote). A row is
"Working" only when you can do it with the notes open, "Mastered" when you can do it without them and explain the limits.

| # | Skill | Not yet | Working | Mastered | Evidence you keep |
|---|---|---|---|---|---|
| 1 | State the dependency rule and show it in code | cannot state it | states it, finds one import that obeys it | states it, shows which package owns each interface in clean, hexagonal and onion, and why layered has no inward rule | the Day 2 import listing and the Day 6 rule list |
| 2 | Place classes in rings and layers | confuses entity, use case, adapter | places most classes of one variant | places every class of the transfer in all four variants and maps clean to hexagonal to onion | the mapping table of Day 4 |
| 3 | Tell IoC, DI and DIP apart | uses them as synonyms | defines each | gives a counter-example for each (layered has DI without DIP) | a written paragraph |
| 4 | Explain the four transaction placements | names one | names all four with the class | explains the failure mode of each (proxy self-invocation, forgotten decorator, nesting, wrong read-only) and where the retry lives | Day 5 Part C output and notes |
| 5 | Demonstrate rollback and idempotency | cannot predict the response | predicts status and balances | predicts the id after a rollback in memory and jdbc and explains why they differ (17 section 8 item 18) | Day 5 Parts A and B |
| 6 | Swap persistence without touching an inner ring | cannot say what changes | names the beans that change | proves with a rule and a scenario that no inner class changed, and explains why layered refuses memory | Day 5 Part D and S06-06 |
| 7 | Run and read ArchUnit rules and probes | has not run them | runs them and reads a failure | explains each blind spot (static only, unused import, probe must import both ends) and writes a new rule with its probe | Day 6 Parts A and C |
| 8 | Use the shared contract suite as a safety net | does not know what it checks | knows it checks status and error code | knows what it cannot catch (17 section 8 items 6 and 20) and proposes one more check | notes on Day 6 Think 4 |
| 9 | Compare coupling and testability honestly | quotes a number as a verdict | quotes a number with its caveat (text count, indicative) | ties every number to a criterion and a PREDICTED direction, and states when the prediction fails | Day 6 Part D table |
| 10 | Say when NOT to use each architecture | says "always clean" | gives one reason per style | gives a reason, a measurable threshold and an alternative per style | the one-page defence of Day 6 Part E |
| 11 | Defend a choice under challenge | repeats fashion | states criteria | states criteria, evidence, cost accepted and the change-of-mind trigger; refuses to claim a speed difference | the defence compared with [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) |
| 12 | Keep the lab safe | puts a secret on a command line | uses the scripts | explains why the database password only travels through `PB_DB_PASSWORD`, why lab endpoints are loopback and flag only, and what remains unprotected (17 section 8 items 5 and 21) | a paragraph from [12-SECURITY.md](12-SECURITY.md) in your words |

Scoring guide: eight or more rows at Working and four at Mastered is a reasonable bar for moving to Week 07 (module boundaries inside one deployable); fewer means repeat the days that map to the weakest rows (rows 1 to 3 Days 1 to 4, rows 4 to 6 Day 5,
rows 7 to 11 Day 6). Update [../../00-foundation/PROGRESS.md](../../00-foundation/PROGRESS.md) only with a status you earned.
