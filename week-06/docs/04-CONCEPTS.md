# 04 - Concepts (Week 06, PocketBank Architecture Lab study guide)

Status: GENERATED / NOT EXECUTED. This is a study guide. Nothing below was compiled, started, tested or measured. Every number is hand-derived from the
code or the brief, or it is labelled PREDICTED, ILLUSTRATIVE, ESTIMATE or UNVERIFIED. Anything that depends on Spring Boot 4 / Spring 7 / Tomcat 11 /
Jackson 3, ArchUnit 1.4.1, PostgreSQL, Docker or a macOS tool is marked "verify on the Mac" with a check ID from [17 Verification](17-VERIFICATION.md).
Where a test class is named it is PREDICTED to pass, with the reasoning, and the document says when the prediction would be wrong. No sentence in this
guide says that one architecture is better, faster or simpler than another without stating the criterion; no sentence claims a throughput or latency
difference between the four variants (they share the same lock order and the same SQL shape; any such number is BLANK until measured).

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [03 Architecture](03-ARCHITECTURE.md) | [05 Notes](05-NOTES.md) |
[06 Code walkthrough](06-CODE-WALKTHROUGH.md) | [09 Scenarios](09-SCENARIOS.md) | [10 Testing](10-TESTING.md) | [13 Questions](13-QUESTIONS.md) |
[16 Daily lessons](16-DAILY-LESSONS.md) | [21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md) | [22 Decision defence](22-DECISION-DEFENSE.md) |
[ADR index](adr/README.md) | [Architecture catalog](../../00-foundation/ARCHITECTURE_CATALOG.md)

## How to use this guide

Each concept has up to five layers. Read them in order the first time; later jump to the layer you need.

| Layer | Purpose |
|---|---|
| In a kid's words | An everyday picture so the idea sticks before the vocabulary arrives |
| The pain | What goes wrong without the idea, shown in the code of the variant that lacks it (usually `layered`) |
| Precisely | The accurate technical statement, with the terms an interviewer expects |
| In PocketBank | The exact classes of the four variants, with the test or scenario that exercises them |
| When NOT to use it | The honest limit: where the idea becomes over-engineering (known defect 1, [17 Verification](17-VERIFICATION.md) section 8 item 1) |

The guide has three tiers. Each tier ends with worked examples (at least two per tier, here four or five each) that you can redo by hand. A
hand-derived example is labelled ILLUSTRATIVE; an example that needs the running system names the script to run on the Mac, and every measurement table
is left BLANK for you to fill in.

| Tier | You can already | Concepts | Worked examples |
|---|---|---|---|
| Beginner | Read a Java class and call a URL with `curl` | Layers, the dependency rule, entities vs use cases vs adapters, ports and adapters, the repository, a transaction as all-or-nothing, idempotency as a ticket | B1 to B4 |
| Intermediate | Read a Spring service | Onion rings, inversion of control vs dependency inversion, the four transaction placements, unit of work, the composition root, output boundary vs return value, persistence swap | I1 to I5 |
| Advanced | Reason about threads, proxies and failure | Idempotency under concurrency, fitness functions and their blind spots, contract tests, the testing pyramid per style, lock order, proxy pitfalls, the cost of architecture and when NOT to use each style | A1 to A5 |

The story to keep in mind: Asha Rao (`ACC-A`) sends INR 100.00 (10000 minor units) to Bala Iyer (`ACC-B`). Both accounts start at 100000. After the
transfer they hold 90000 and 110000, the total stays 200000, and if the system fails halfway (the lab injects a failure `AFTER_DEBIT` or `AFTER_CREDIT`)
both accounts must still show 100000. The SAME use case is built four times: `layered`, `clean`, `hexagonal`, `onion`. They answer the same HTTP contract
(`/api/v1/...`), proved by one shared black-box suite (`ContractSuite`, 48 declared tests, run once per variant). The week asks one question: what
does each way of drawing the boundaries cost and buy, in coupling, testability and the place of the transaction, when the behaviour is identical?

All accounts, holders and amounts are fictional. Ports (all 127.0.0.1): 20601 layered, 20602 clean, 20603 hexagonal, 20604 onion, 20605 PostgreSQL 16.
`layered` runs only on `jdbc` (so it needs PostgreSQL); `clean`, `hexagonal` and `onion` run on `memory` (default) or `jdbc`.

## The four variants on one page

| | layered | clean | hexagonal | onion |
|---|---|---|---|---|
| Picture | A building: each floor talks to the floor below | Rings of a target: the bull's-eye knows nothing of the rings | A computer case with sockets (ports) on every side | An onion: peel from the outside, the core never changes |
| Packages (root `com.senior.pocketbank`) | `web`, `service`, `repository`, `model`, `config` | `entity`, `usecase`, `adapter.web`, `adapter.persistence.jdbc`, `adapter.persistence.memory`, `framework.config` | `domain`, `application.port.in`, `application.port.out`, `application.service`, `adapter.in.web`, `adapter.out.persistence.jdbc`, `adapter.out.persistence.memory`, `adapter.out.fault`, `bootstrap` | `core.model`, `core.repository`, `core.service`, `application`, `infrastructure.web`, `infrastructure.persistence.jdbc`, `infrastructure.persistence.memory`, `infrastructure.config` |
| The transfer rules live in | `service.TransferService` (and the static `validate`) | `entity.TransferRules` (what a rule means) + `usecase.TransferMoneyInteractor` (when) | `domain.TransferPolicy` (what) + `application.service.TransferMoneyService` (when) | `core.service.TransferDomainService` (what) + `application.TransferApplicationService` (when) |
| Persistence seen by the rules as | concrete classes `AccountRepository`, `TransferRepository`, `LedgerRepository` (no interfaces) | interfaces `AccountGateway`, `TransferGateway`, `LedgerGateway` in `usecase` | interfaces `LoadAccountsPort`, `SaveAccountsPort`, `TransferStorePort`, `LedgerPort` in `application.port.out` | interfaces `AccountRepository`, `TransferRepository`, `LedgerRepository` in `core.repository` |
| Transaction placement (exact `/lab/info` text) | `declarative @Transactional on the service layer` | `use case calls the TransactionBoundary port (owned by the use-case ring)` | `decorator on the input port, applied in the composition root` | `application service uses the UnitOfWork interface owned by the domain ring` |
| The only class that opens a transaction | `TransferService` (annotation) | `framework.config.SpringTransactionBoundary` (`TransactionTemplate`); memory: `adapter.persistence.memory.MemoryTransactionBoundary` | `bootstrap.SpringTransactionExecutor` (`TransactionTemplate`) used by `bootstrap.TransactionalTransferUseCase`; memory: `bootstrap.MemoryTransactionExecutor` | `infrastructure.config.SpringUnitOfWork` (`TransactionTemplate`); memory: `infrastructure.persistence.memory.MemoryUnitOfWork` |
| Failure seam implemented by | `config.LabFaultPoint` | `framework.config.LabFaultPoint` | `adapter.out.fault.LabFaultAdapter` | `infrastructure.config.LabFaultPoint` |
| PREDICTED `inner_spring_imports` (Compare) | 10 | 0 | 0 | 0 |

The last row is the measured form of the lesson; it is PREDICTED by the reviewers and BLANK until you run `bash scripts/compare.sh` (check C-17).

---

# Tier 1: Beginner

## 1.1 Layers: a building with floors

**In a kid's words.** A school building. The front desk (web) talks to the teachers' room (service); the teachers talk to the school library (repository)
where the books (data) are kept. Nobody in the library phones the front desk to ask what to do. Messages go down by the lift and answers come back up.

**The pain.** Without any structure, a controller would read the table, apply the rules and format the answer in one method, and every change would touch
everything. A layered split is the cheapest cure: three or four packages and a rule about the direction of calls.

**Precisely.** A layered (n-tier) architecture groups code by technical role and allows dependencies only downward: presentation, business logic, data
access. Strict layering allows only the next layer down; relaxed layering allows any lower layer. The model (data carried between layers) is usually
visible to all of them. What the style does NOT say is what the business layer may import: nothing forbids the service layer from using the framework or
the concrete data classes. That absence is the finding of the week.

**In PocketBank.** `variants/layered`. `web` (`TransferController`, `AccountController`, `AuditController`, `ApiExceptionHandler`) calls `service`
(`TransferService`, `AccountService`, `AuditService`) which calls `repository` (`AccountRepository`, `TransferRepository`, `LedgerRepository`, all
`@Repository` classes over `JdbcClient`). `model` holds passive records (`Account`, `TransferRecord`, `LedgerEntry`) and the exceptions
(`InsufficientFundsException` and the others, all under `PocketBankException`). `config` holds `PocketBankProperties`, `LabFaultPoint`, `AppConfig`. The rules
are in the test helper `ArchitectureRules` (five rules; see 2.1). The comparison metric is PREDICTED `inner_spring_imports` 10 for layered because
`service` imports `org.springframework.stereotype.Service`, `org.springframework.transaction.annotation.Transactional` and more.

**When NOT to use it.** When the business rules are rich and must be tested without a database or framework (the service cannot be created without a
`JdbcClient` behind its repositories), or when several delivery mechanisms (HTTP, messages, batch) must share the rules. For a CRUD screen with thin rules,
layered is the cheapest honest choice (known defect 1: at this size the extra rings cost more than they give).

## 1.2 The dependency rule: arrows point inward, never outward

**In a kid's words.** A castle with a moat. The king (the money rules) lives in the middle and has never heard of the drawbridge, the gate guards or
the delivery carts. The gate guards know the king by name. If the king ever needed to know the gate guard's name, you could never move the castle.

**The pain.** In `layered`, `TransferService` names `AccountRepository` (a concrete class) and the repository names `JdbcClient`. To test the transfer
rules you need a database. To change the database you edit the service. The business rule "a transfer needs funds" and the technical fact "rows are
locked with `SELECT ... FOR UPDATE`" are reachable from one another in a single hop.

**Precisely.** The dependency rule (Robert C. Martin's wording for Clean Architecture): source code dependencies point only inwards, towards the higher-level
policy. An inner ring declares what it needs as an interface; an outer ring implements it. Nothing in an inner ring mentions a name that is declared in an
outer ring: no class, no function, no annotation, no data format. The same idea has other names: ports and adapters (hexagonal), onion architecture,
dependency inversion (SOLID `D`). It is a rule about SOURCE dependencies (imports and references in class files), not about the direction of the runtime
calls: at run time the controller calls the use case and the use case calls the repository, and the repository call goes OUT of the inner ring through an
interface that the inner ring owns.

**In PocketBank.** Three variants make the rule mechanical:

| Variant | Inner side | Outer side | The rule as a test |
|---|---|---|---|
| clean | `entity`, `usecase` | `adapter.*`, `framework.config` | `ArchitectureRules` R1 (entity only `java..` and itself), R2 (usecase only entity, itself, `java..`), R6 (no `org.springframework`, `jakarta`, `java.sql`, `javax.sql` in the two inner rings) |
| hexagonal | `domain`, `application` | `adapter.in`, `adapter.out`, `bootstrap` | R1 (domain only `java..` and itself), R2 (application only domain, itself, `java..`), R3 (no Spring, jakarta, SQL in domain and application) |
| onion | `core.model`, `core.repository`, `core.service`, `application` | `infrastructure.*` | `onionRings()` (ArchUnit `onionArchitecture`), `innerRingsAreFrameworkFree`, `modelIsSelfContained` |

Layered has the downward rule (`layeredDependenciesPointDownward`) but no inward-only rule; its `model` is kept free of Spring by one rule
(`modelMustNotDependOnSpring`) and nothing else.

**When NOT to use it.** When the "inner ring" has nothing to protect. A ring with one method that forwards to the next adds names and files without
adding independence. Count first: PREDICTED `inner_files` is 26 for layered, 40 for clean, 25 for hexagonal, 38 for onion (reviewer recount; run the
Compare tool and replace it). More files are the price of more independence, not a defect, but pay it only for rules that change independently of the
technology.

## 1.3 Entities, use cases, adapters: who is the king, who is the manager, who is the postman

**In a kid's words.** A pizza restaurant. The recipe book (entities) says what a margherita IS. The head cook (use case) decides the order of work for
tonight: take the order, check the dough, bake, hand over. The waiters, the delivery rider and the cash till (adapters) deal with the outside world and
change often; the recipe does not change when you switch the delivery company.

**The pain.** In `layered`, `TransferService.transfer` mixes three kinds of knowledge in 40 lines: what a valid amount is (`validate`), the order of steps
of this particular request (idempotency lookup, lock, funds check), and storage calls (`accounts.lockForUpdate`, `transfers.insert`). You cannot reuse
the rule "funds must cover the amount" for a batch import without taking the HTTP-shaped use case along.

**Precisely.** Entities hold enterprise-wide business rules that would exist even without software (a debit must not exceed the balance). Use cases
(interactors, application services) hold application-specific rules: the sequence of steps for one user goal. Interface adapters convert between the
use case's shapes and the outside world's (HTTP JSON, SQL rows). Frameworks and drivers are the outermost glue (Spring, the JDBC driver, Tomcat). Different
books give the rings different names; the vocabulary table is the reason this section exists.

| Idea | Clean (Martin) | Hexagonal (Cockburn) | Onion (Palermo) | Class in PocketBank (clean / hexagonal / onion) |
|---|---|---|---|---|
| What a rule means | Entity | Domain | Domain model + domain service | `entity.TransferRules` / `domain.TransferPolicy` / `core.service.TransferDomainService` |
| The data with identity | Entity | Domain | Domain model | `entity.Account` / `domain.Account` / `core.model.Account` |
| One user goal, step by step | Use case interactor | Application service behind an input port | Application service | `usecase.TransferMoneyInteractor` / `application.service.TransferMoneyService` / `application.TransferApplicationService` |
| The door IN | Input boundary | Input (driving) port | (none named; the application service class itself) | `usecase.TransferMoney` / `application.port.in.TransferMoneyUseCase` / `application.TransferApplicationService` |
| The door OUT to storage | Gateway interface in the use-case ring | Output (driven) port | Repository interface in the domain-services ring | `usecase.AccountGateway` ... / `application.port.out.LoadAccountsPort` ... / `core.repository.AccountRepository` ... |
| HTTP to use case | Controller + presenter | Driving adapter | Infrastructure web | `adapter.web.TransferController` + `TransferPresenter` / `adapter.in.web.TransferController` / `infrastructure.web.TransferController` |
| Use case to PostgreSQL | Gateway implementation | Driven adapter | Infrastructure persistence | `adapter.persistence.jdbc.JdbcAccountGateway` / `adapter.out.persistence.jdbc.JdbcAccountAdapter` / `infrastructure.persistence.jdbc.JdbcAccountRepository` |
| Where beans are created | Framework ring | Bootstrap (composition root) | Infrastructure config | `framework.config.WiringConfig` / `bootstrap.UseCaseConfig` + `PersistenceConfig` / `infrastructure.config.AppConfig` |

**In PocketBank.** Look at the two halves of the transfer in clean. `entity.TransferRules.plan(from, to, amount)` is a pure function that returns the two
accounts after the transfer, or throws `InsufficientFundsException`; it has no storage, clock or framework. `usecase.TransferMoneyInteractor.applyOnce` decides
the ORDER: lock, idempotency lookup, pick accounts, plan, save, `faults.reach(AFTER_DEBIT)`, save, record, ledger, `faults.reach(AFTER_CREDIT)`. Plain tests
exist for both: `TransferRulesPlainTest` (entity) and `TransferMoneyInteractorPlainTest` (use case, with the in-memory fake `FakeBank`, the recording output
`RecordingTransferOutput` and `ScriptedFaultPoint`).

**When NOT to use it.** When you cannot name a second use case or a second delivery mechanism, "entity" and "use case" are two words for one method. The
split pays off when the rule (entity) is used by several use cases, or when the order of steps (use case) changes while the rule does not.

## 1.4 Ports and adapters: a computer with sockets

**In a kid's words.** A laptop has USB sockets. The laptop does not know whether you plug in a mouse, a printer or a torch; it only knows "USB". The
socket belongs to the laptop; the plug on the mouse is made to fit it. If the laptop had to know every mouse brand, nobody could ever plug in a new one.

**The pain.** In `layered`, `TransferService` has a constructor `TransferService(AccountRepository, TransferRepository, LedgerRepository, FaultPoint, Clock)`.
Three of those are concrete classes that need `JdbcClient`. There is no way to give the service "a different kind of storage" without editing it, and
that is exactly why `layered` has no memory adapter (known defect 3, [ADR-003](adr/ADR-003-layered-variant-and-its-honest-weaknesses.md)).

**Precisely.** A port is an interface owned by the application core that states a need or an offer in the core's own language. A driving (primary,
input) port is what the outside calls to use the core (`TransferMoneyUseCase.transfer`). A driven (secondary, output) port is what the core calls to
reach the outside (`LoadAccountsPort.loadPairForUpdate`). An adapter is the code on the far side that translates: the web controller adapts HTTP into a
`Command`; the JDBC class adapts `SELECT ... FOR UPDATE` into a `Map<String, Account>`. Dependencies always point at the port, so a second adapter for the
same port (memory next to jdbc) is a new class, not an edit.

**In PocketBank.** The cleanest picture is `variants/hexagonal`:

```mermaid
flowchart LR
    subgraph DRIVING["Driving side (simulated clients)"]
        HTTP["HTTP client"]
    end
    subgraph HEX["Hexagon: domain + application"]
        IN["port.in: TransferMoneyUseCase"]
        SVC["application.service: TransferMoneyService"]
        DOM["domain: TransferPolicy, Account, Transfer"]
        OUT["port.out: LoadAccountsPort, SaveAccountsPort, TransferStorePort, LedgerPort, FaultPort"]
    end
    subgraph DRIVEN["Driven side (simulated infrastructure)"]
        JDBC["adapter.out.persistence.jdbc (PostgreSQL 16 on 127.0.0.1:20605)"]
        MEM["adapter.out.persistence.memory (maps + snapshot)"]
        FAULT["adapter.out.fault: LabFaultAdapter"]
    end
    HTTP --> WEB["adapter.in.web: TransferController"]
    WEB --> IN
    IN -.implemented by.-> SVC
    SVC --> DOM
    SVC --> OUT
    OUT -.implemented by.-> JDBC
    OUT -.implemented by.-> MEM
    OUT -.implemented by.-> FAULT
```

The web adapter imports only `application.port.in` (rule R4); the persistence adapters import only `application.port.out` and `domain` (rule R5). The two
persistence adapters never import each other (R6a, R6b), so the property `pocketbank.persistence=memory|jdbc` selects one without an edit anywhere in the
hexagon (check C-15). `clean` and `onion` have the same shape under other names (the vocabulary table in 1.3).

**When NOT to use it.** A port with exactly one adapter and no plan for a second, where the "test fake" is the only other implementation, is the
smallest case where it still pays (fast tests). A port per method of a library you will never replace is ceremony. `FaultPort` is a fair example of
a small port that earns its keep: it lets the lab break a transfer in the middle without a single `if (lab)` in the business code ([ADR-011](adr/ADR-011-fault-point-seam-for-failure-injection.md)).

## 1.5 Repository: the librarian

**In a kid's words.** You ask the librarian for "the book about dinosaurs". You do not walk the shelves, and you do not care whether the library uses
cards or a computer. When you return the book, the librarian puts it back.

**The pain.** If the service writes SQL, a rule change and a column rename travel together. In `layered` the `AccountRepository` hides the SQL (the lock
statement `WHERE id IN (:a, :b) ORDER BY id COLLATE "C" FOR UPDATE` lives only there), but the service still depends on the CLASS, so the librarian cannot be
replaced by a different librarian.

**Precisely.** A repository presents a collection-like interface for aggregates ("find by id", "save") and hides the storage. In the architectures of
this week the INTERFACE belongs to the inner ring (clean `AccountGateway`, hexagonal `LoadAccountsPort` and `SaveAccountsPort`, onion `AccountRepository`
in `core.repository`) and the implementations belong to the outer ring. Note the honest wrinkle: a repository interface that includes
`lockForUpdate(String a, String b)` (clean, onion) or `loadPairForUpdate` (hexagonal) leaks the idea of pessimistic locking into the inner ring. The lock
order (ascending id) is a rule of the ADAPTERS ([ADR-008](adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md)); the inner ring only asks for "the pair, locked".

**In PocketBank.** Four spellings of one idea: `repository.AccountRepository` (layered, concrete), `usecase.AccountGateway` (clean), `application.port.out.LoadAccountsPort`
plus `SaveAccountsPort` (hexagonal, split into read and write), `core.repository.AccountRepository` (onion, interface). The memory implementations
(`MemoryAccountGateway`, `MemoryAccountAdapter`, `MemoryAccountRepository`) share one `MemoryStore` per variant; the jdbc ones share one `JdbcClient`.

**When NOT to use it.** A repository per table "because DDD says so" without aggregates is a thin wrapper over `JdbcClient`; at that point use the
client directly in the adapter. Here the repository earns its place because three persistence concerns (accounts, transfers, ledger) change under one
transaction and the memory adapter must reproduce the same semantics.

## 1.6 A transaction is all-or-nothing

**In a kid's words.** Tidying a room with a camera. Before you start you take a photo. If something breaks halfway you put everything back exactly as in
the photo. Either the whole room is tidy or it looks as it did before; it is never half-tidy.

**The pain.** A transfer is two balance changes, one transfer row and two ledger lines. A crash after the debit and before the credit would destroy INR
100.00. The lab makes this concrete: `POST /lab/failure?at=AFTER_DEBIT` arms a failure point that is reached after the debit was written and before the credit. The armed point is sticky: it fails every transfer until `POST /lab/failure?at=NONE`, a lab reset or a restart (replays and validation errors are answered before the point is reached).

**Precisely.** A transaction groups operations so that either all take effect (commit) or none (rollback). In PostgreSQL it is a database mechanism: the
connection starts a transaction, row locks last until commit or rollback, and rollback discards every write of that transaction. In the `memory`
adapter the same promise is kept by snapshot and restore. The boundary is the code that says "from here to there is one unit"; WHERE that code lives is the
architectural decision of 2.4.

**In PocketBank.** Inject a failure and look at the visible outcome, which is identical in all four variants (scenario S06-02, 88 assertions): HTTP 500 with the body
`{"status":500,"error":"transfer_failed","message":"..."}`, both balances still 100000, `GET /api/v1/transfers/TRF-000001` answers 404, audit `transfers` and
`ledgerEntries` are 0, and a retry with the SAME key after `POST /lab/failure?at=NONE` answers 201. The key was rolled back together with the transfer.
Memory rollback is tested in plain JUnit (clean `MemoryRollbackAdapterTest`, hexagonal `MemoryAdapterTest`, onion `MemoryUnitOfWorkAdapterTest`); real
database rollback needs PostgreSQL (check C-07, scenario S06-05).

**When NOT to use it.** Not a style question: money needs it. What to avoid is a transaction around slow work (an HTTP call to another system), which holds
row locks for the whole call. Here the unit contains only database or memory steps.

## 1.7 Idempotency: the cloakroom ticket

**In a kid's words.** You hand in your coat and get ticket 17. If you show ticket 17 again you get the SAME coat back, not a second coat. If you show
ticket 17 and describe a different coat, the clerk says "that is not the coat on this ticket".

**The pain.** A mobile app that times out re-sends the request. Without a key, Asha pays Bala twice.

**Precisely.** An idempotent operation has the same effect when repeated. For `POST` the client sends an `Idempotency-Key` (format
`^[A-Za-z0-9._-]{8,64}$`); the server stores the key with a fingerprint of the request (lower-case hex SHA-256 of `from|to|amount`). Same key and same
fingerprint: answer 200 with the SAME stored body and the header `Idempotent-Replay: true`, move no money. Same key, different fingerprint: 422
`idempotency_key_reused`. A new key: do the transfer, 201. The key is stored in the SAME transaction as the money movement, so a rolled-back transfer
also forgets its key.

**In PocketBank.** The fingerprint code is `service.IdempotencyHasher` (layered, onion `core.service.IdempotencyHasher`), `entity.RequestFingerprint` (clean),
`TransferPolicy.requestHash` (hexagonal). The decision is made inside the transaction: the interactor or service looks the key up, and the unique
constraint on `transfers.idempotency_key` is the last line of defence. Scenario S06-03 proves parity across the four variants.

**When NOT to use it.** Idempotency keys have a cost (storage; known defect 4: no expiry, no size bound, no scoping by caller). For a `GET`, which is already
safe to repeat, a key is pure overhead.

## Beginner worked examples

### B1. Trace the standard transfer through the layers of each variant (ILLUSTRATIVE, by hand)

Request: `POST /api/v1/transfers`, header `Idempotency-Key: demo-key-0001`, body `{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":10000}`.
Write the call chain from the controller to the storage for each variant, then check yourself against this table.

| Step | layered | clean | hexagonal | onion |
|---|---|---|---|---|
| 1. HTTP in | `web.TransferController.create` | `adapter.web.TransferController.create` | `adapter.in.web.TransferController` | `infrastructure.web.TransferController` |
| 2. enters the core | `service.TransferService.transfer` (through a Spring proxy) | `usecase.TransferMoneyInteractor.execute(request, presenter)` | `bootstrap.TransactionalTransferUseCase.transfer` then `application.service.TransferMoneyService.transfer` | `application.TransferApplicationService.transfer` |
| 3. transaction opens | the proxy, because of `@Transactional` | `transactions.execute(...)` inside the interactor | `executor.inTransaction(...)` inside the decorator | `unitOfWork.inTransaction(...)` inside the application service |
| 4. rules and storage | service calls `AccountRepository.lockForUpdate`, `updateBalance`, `TransferRepository.insert`, `LedgerRepository.insert` | interactor calls `AccountGateway.lockForUpdate`, `save`, `TransferGateway.insert`, `LedgerGateway.append`; the rules are `TransferRules.plan` | service calls `LoadAccountsPort.loadPairForUpdate`, `TransferPolicy.debit/credit`, `SaveAccountsPort.saveAccount`, `LedgerPort.append` | app service calls `AccountRepository.lockForTransfer`, `TransferDomainService.plan`, `save`, `LedgerRepository.append` |
| 5. result leaves | returns `TransferResult`; controller builds the 201 | calls `output.presentSuccess(response)`; presenter builds the 201 | returns `Result`; controller builds the 201 | returns `TransferResult`; controller builds the 201 |

Expected body fields in order: `transferId`, `fromAccount`, `toAccount`, `amountMinor`, `status` ("COMPLETED"), `fromBalanceMinor` (90000),
`toBalanceMinor` (110000), `createdAt` (UTC, seconds, `Z`). `transferId` is `TRF-000001` on a fresh variant (PREDICTED).

### B2. Sort the classes into rings (ILLUSTRATIVE exercise with an answer key)

Put each class in a ring of the clean variant: `Account`, `TransferMoneyInteractor`, `JdbcTransferGateway`, `TransferPresenter`, `LedgerEntry`,
`SpringTransactionBoundary`, `TransferOutputBoundary`, `WiringConfig`, `TransferRules`, `MemoryStore`.

Answer: entity ring: `Account`, `LedgerEntry`, `TransferRules`. Use-case ring: `TransferMoneyInteractor`, `TransferOutputBoundary` (an interface the use case
owns). Interface adapters: `JdbcTransferGateway` (`adapter.persistence.jdbc`), `TransferPresenter` (`adapter.web`), `MemoryStore` (`adapter.persistence.memory`).
Framework ring: `SpringTransactionBoundary`, `WiringConfig`. The tricky one is `TransferOutputBoundary`: the INTERFACE is inside the use-case ring
(`usecase`), the IMPLEMENTATION (`TransferPresenter`) is outside. That asymmetry is the whole trick of dependency inversion.

### B3. Which way does the arrow point? (ILLUSTRATIVE, check by reading imports)

Open `usecase/TransferMoneyInteractor.java` (clean) and list every import. Expected: `java.time.*`, `java.util.*`, and `com.senior.pocketbank.entity.*`; nothing from
`adapter`, `framework`, `org.springframework` (rule R2 and R6). Now open `service/TransferService.java` (layered): you find `org.springframework.stereotype.Service`,
`org.springframework.transaction.annotation.Transactional` and `com.senior.pocketbank.repository.AccountRepository`. The first file's imports all point
inward; the second file's imports point at the framework and at the layer below. Write down in one sentence why the first file can be compiled with
no Spring jar on the classpath (the plain tests of the clean variant do exactly that: no `org.springframework` import in any `*PlainTest`, check C-14).

### B4. Replay a request by hand (ILLUSTRATIVE; run on the Mac to see it)

Predict the three answers before you run anything, with a variant of your choice started with `--lab` (see [16 Daily lessons](16-DAILY-LESSONS.md) Day 2 for the helper functions):

1. First request with key `demo-key-0001`, amount 10000: PREDICTED 201, balances 90000 and 110000.
2. The same key and the same body again: PREDICTED 200, header `Idempotent-Replay: true`, the SAME body (same `transferId` and `createdAt`), balances still 90000 and 110000.
3. The same key with `amountMinor` 5000: PREDICTED 422 `idempotency_key_reused`, balances unchanged.

The prediction would be wrong if the variant did the amount check before the idempotency lookup AND the amount were invalid; for a valid amount the order
is irrelevant. For order-of-checks details read the brief's HTTP contract ("media type, JSON shape, header, amount, same account, then inside the
transaction the idempotency lookup").

---

# Tier 2: Intermediate

## 2.1 Onion rings: peel from the outside

**In a kid's words.** An onion has layers, and you can peel the outer ones without touching the middle. The little heart of the onion (the domain model)
is never exposed; each ring only touches the ring just inside it.

**The pain.** Hexagonal and clean architecture tell you the direction; onion architecture adds a vocabulary for the layers between the centre and the
outside, which helps when the domain needs more than "entity" and "use case": domain model, domain services (rules that span entities), application
services (orchestration), infrastructure (UI, database, tests, the world).

**Precisely.** Jeffrey Palermo's onion architecture: the domain model is the centre and depends on nothing; around it the domain services (including
repository interfaces); around that the application services; the outermost ring holds user interface, infrastructure and tests. All coupling is
towards the centre. Compared with clean architecture the idea is the same; what differs is the naming and the fact that the repository INTERFACE is a
domain-ring concept (it lives next to the model), while clean puts the gateway interface in the use-case ring.

**In PocketBank.** `variants/onion`:

```mermaid
flowchart TB
    subgraph INFRA["infrastructure (outermost; simulated web, database and config)"]
        W["infrastructure.web: controllers, ApiExceptionHandler"]
        J["infrastructure.persistence.jdbc"]
        M["infrastructure.persistence.memory"]
        C["infrastructure.config: AppConfig, SpringUnitOfWork, LabFaultPoint"]
    end
    subgraph APP["application (application services)"]
        A["TransferApplicationService, AccountApplicationService, AuditApplicationService"]
    end
    subgraph DS["domain services ring"]
        R["core.repository: AccountRepository, TransferRepository, LedgerRepository, UnitOfWork, FaultPoint"]
        S["core.service: TransferDomainService, IdempotencyHasher"]
    end
    subgraph DM["domain model (centre)"]
        D["core.model: Account, Transfer, LedgerEntry, DomainException family"]
    end
    W --> A
    J --> R
    M --> R
    C --> A
    A --> S
    A --> R
    S --> D
    R --> D
```

The ArchUnit rule is `Architectures.onionArchitecture()` with `domainModels("..core.model..")`, `domainServices("..core.repository..", "..core.service..")`,
`applicationServices("..application..")` and four adapters (`web`, `jdbc`, `memory`, `config`), plus two framework-free rules and a cycle rule. Observe three details
that are easy to miss: `TransferDomainService` holds WHAT is allowed (amount range, same account, funds, the debit and credit, the two ledger entries) and
knows no storage; the key format (`KEY_PATTERN`) is checked in the APPLICATION service because it is a rule about the request, not about money;
the repository interfaces include `UnitOfWork` and `FaultPoint`, so the domain ring OWNS the transaction boundary and the failure seam, and the outer
ring only implements them.

**When NOT to use it.** If you cannot say what a "domain service" is in your problem (here: `TransferDomainService` is the only one), the ring collapses into
the application layer and you are paying for an empty ring (compare the PREDICTED `inner_files` 38 against hexagonal's 25 for the same behaviour: more rings, more files).

## 2.2 Inversion of control, dependency injection, dependency inversion: three different things

**In a kid's words.** Inversion of control is the restaurant: you do not go into the kitchen to cook, you sit and the waiter brings the dish ("do not
call us, we will call you"). Dependency injection is how the waiter gets the plates: someone hands them over instead of the waiter fetching them. Dependency
inversion is who owns the plug standard: the WALL socket defines the shape and every lamp must fit it, instead of the lamp factory defining the shape and
every wall adapting.

**The pain.** Many teams say "we use Spring, so we do dependency inversion". Spring gives you the first two. In `layered`, `TransferController` receives a
`TransferService` through its constructor (injection, control inverted: Spring creates and wires it), yet `TransferService` still depends on the concrete
`AccountRepository`: the source dependency points at the detail. All three words apply to different things.

**Precisely.**

| Term | What it is | Who provides it | Where you can see it in PocketBank |
|---|---|---|---|
| Inversion of control (IoC) | The framework (container, servlet engine) calls your code and controls its lifecycle | Spring | every `@RestController`; `@Configuration` classes; Tomcat calling the controller |
| Dependency injection (DI) | A technique: an object receives its collaborators instead of creating them | Spring or a plain constructor call | `new TransferMoneyInteractor(accounts, transfers, ledger, transactions, faults, clock)` in `WiringConfig.transferMoney`; the same constructor called in a plain test with fakes |
| Dependency inversion principle (DIP) | A design rule (SOLID `D`): high-level policy must not depend on low-level detail; both depend on an abstraction, and the ABSTRACTION is owned by the high-level side | You, by where you put the interface | `usecase.AccountGateway` lives in `usecase`, implemented in `adapter.persistence.jdbc`; the source arrow points inward |

You can have DI without DIP (layered), and DIP without a container (a plain test builds the interactor by hand with fakes). The test of DIP is not "is there
an interface" but "which package declares it": an interface declared in the adapter package next to its implementation is just a header file.
ArchUnit checks the second form: R2 of clean fails if `usecase` references anything in `adapter`.

**In PocketBank.** The three variants that invert the dependency declare the interface on the inner side: clean `usecase.TransactionBoundary`, hexagonal
`application.port.out.*Port` (the transaction executor, by contrast, is declared in `bootstrap`, OUTSIDE the core, because the core does not use it:
that is why the transaction is a decorator there), onion `core.repository.UnitOfWork`.

**When NOT to use it.** When there is a single implementation, no plan for a second, and the dependency is a stable library (the JDK, a logging facade).
Inverting the dependency on `java.time.Clock` is not needed; the interface already is the abstraction. Inverting `JdbcClient` into your own interface
is justified here only because the memory adapter and the fakes need the same seam.

## 2.3 The composition root: where the wiring lives

**In a kid's words.** The stage manager before the show: puts every actor in the right place, gives each their props, then leaves the stage. The actors
never go looking for their props.

**The pain.** If an inner class creates its own collaborator (`new JdbcAccountGateway(...)` inside the interactor), the inner ring has just imported an
outer class and the dependency rule is broken. Someone must know both sides, and that one class should be as far out as possible.

**Precisely.** The composition root is the single place that creates the object graph: it reads the configuration, chooses the implementations and passes
them to constructors. In Spring terms: `@Configuration` classes with `@Bean` methods. Rule: nothing else may depend on the composition root (the ArchUnit rule
"nothing outside `framework` / `bootstrap` depends on it": clean R5, hexagonal R9).

**In PocketBank.**

| Variant | Composition root | How the implementation is chosen | Notes |
|---|---|---|---|
| layered | `config.AppConfig` plus component scanning (`@Service`, `@Repository`) | the repositories are concrete and always JDBC | `StartupChecks` refuses `memory` |
| clean | `framework.config.WiringConfig` with nested `MemoryPersistence` and `JdbcPersistence` configurations | `@ConditionalOnProperty(name="pocketbank.persistence", havingValue="memory", matchIfMissing=true)` or `"jdbc"` | interactors are plain `new` calls inside `@Bean` methods |
| hexagonal | `bootstrap.UseCaseConfig` (services, decorators) + `bootstrap.PersistenceConfig` | the adapters are created conditionally in `PersistenceConfig` | the application services carry no annotation, so scanning cannot find them: only `UseCaseConfig` knows which class implements which input port |
| onion | `infrastructure.config.AppConfig` | the jdbc and memory repository classes register themselves with `@ConditionalOnProperty`, so `AppConfig` sees only the interfaces | this is why the ArchUnit `config` adapter does not need to import jdbc or memory classes (see the Javadoc of `ArchitectureRules.onionRings`) |

Both the clean and the hexagonal wiring use `@DependsOn("startupChecks")` so an unknown persistence value or a missing password produces one clear
message before a lower-level bean error ([ADR-014](adr/ADR-014-lab-endpoints-loopback-and-db-secret-handling.md)).

**When NOT to use it.** A hand-written composition root is overhead in a one-class application; component scanning is fine there. It pays when you must
keep annotations out of the inner rings (hexagonal, clean, onion) or choose implementations by configuration.

## 2.4 Transaction boundaries: four places for the same promise

**In a kid's words.** Who holds the "undo" button? In one restaurant the waiter does (layered: the annotation on the service). In another the head cook
calls the manager's phone, a phone number the cook knows (clean: the use case calls a `TransactionBoundary` port). In another a security door is built
around the kitchen by the building company (hexagonal: a decorator wraps the use case from outside). In the fourth the cook is handed a "shopping
basket" that the recipe book defines (onion: the application service uses the `UnitOfWork` that the domain ring owns).

**The pain.** A transaction is a cross-cutting concern: it must cover exactly the steps that must succeed together, no more. If it is too small (only the
debit), money disappears; too large (including a remote call), locks are held for seconds. The architecture decides how visible the boundary is in the
code and which ring knows the word "transaction".

**Precisely.**

| Placement | Mechanism | Inner ring sees | Visible in code as | Typical failure mode |
|---|---|---|---|---|
| Declarative annotation (layered) | `@Transactional` + Spring AOP proxy | the framework (annotation in the service) | one annotation; the boundary is invisible at the call site | self-invocation (a method called through `this` bypasses the proxy); checked exceptions do not roll back by default; the proxy hides what the boundary is |
| Port owned by the use-case ring (clean) | `TransactionBoundary.execute(Supplier<T>)` | an interface it owns | an explicit lambda: `transactions.execute(() -> applyOnce(request))` | forgetting to wrap a step; nesting (memory adapter refuses nested units) |
| Decorator in the composition root (hexagonal) | `TransactionalTransferUseCase` wraps `TransferMoneyUseCase`, using `TransactionExecutor` | nothing: the core has no transaction concept | the decorator class and the `@Bean` that applies it | someone injects the PLAIN service into a controller and skips the decorator (the inputs only get the decorated bean because `UseCaseConfig` exposes only it) |
| Unit of work owned by the domain ring (onion) | `UnitOfWork.inTransaction(Supplier<T>)` and `inReadOnlyTransaction` | an interface the domain ring owns | an explicit lambda in the application service | same as clean; the application service must remember the read-only variant for reads (the audit) |

The exceptions behave the same way in all four: a `RuntimeException` (or `Error`) thrown inside the unit rolls it back and propagates unchanged. This is why a
`TransferFailedException` or the injected `InjectedFailureException` can be mapped ONCE in the web layer to `500 transfer_failed` after the rollback. In
the memory adapter the "rollback" is `state = snapshot` inside `MemoryStore.inUnit`; in jdbc it is `TransactionTemplate.execute`, which rolls back on any runtime
exception ([ADR-007](adr/ADR-007-transaction-placement-per-variant.md)).

**In PocketBank.** The Compare tool's key `transactional_sites` lists the files that use `@Transactional` or `TransactionTemplate` (format
`<uses>:<file>;<file>` or `0:none`). PREDICTED: layered lists the service package (`service/TransferService.java`, `service/AccountService.java`,
`service/AuditService.java`); clean lists only `framework/config/SpringTransactionBoundary.java`; hexagonal `bootstrap/SpringTransactionExecutor.java`; onion
`infrastructure/config/SpringUnitOfWork.java`. Scenario S06-10 asserts that the four `/lab/info` texts are all different and that the listed sites match.

**When NOT to use it.** The explicit forms (clean, onion) cost a lambda at each call and a port; the annotation is the cheapest and the most idiomatic in
Spring, and a fine choice when the service layer is allowed to know Spring (layered). Choose the decorator when you want the core to have no transaction
concept at all and want the policy (timeouts, read-only) changed in one place.

## 2.5 Unit of work: one shopping basket, one checkout

**In a kid's words.** You fill a basket in a shop. Nothing is yours until you pay once at the till. If the till refuses the card, every item goes back on the
shelf; you never leave with half a basket.

**The pain.** The transfer changes accounts, a transfer row and the ledger through three repositories. If each repository committed on its own, a failure
between them would leave a half-written transfer. Something must collect "all the changes of this use case" and commit them together.

**Precisely.** Martin Fowler's Unit of Work keeps track of what a business transaction changed and coordinates writing it out and resolving concurrency
problems. In this lab it is the SIMPLER form: a scope with a lambda, `inTransaction(Supplier<T> work)`. Contract (see the Javadoc of
`core.repository.UnitOfWork`): the work runs once; if it throws, everything written through the repositories is undone and the SAME exception is rethrown;
units are not nested; the read-only form sees one consistent state (the audit uses it so that a concurrent transfer cannot make the books look unbalanced).

**In PocketBank.** The same contract is spelt four ways: `TransactionBoundary.execute` (clean, one method), `TransactionExecutor.inTransaction` and
`inReadOnlyTransaction` (hexagonal, declared in `bootstrap`), `UnitOfWork.inTransaction` and `inReadOnlyTransaction` (onion), `@Transactional` and
`@Transactional(readOnly = true, isolation = REPEATABLE_READ)` on `AuditService.summary` (layered). Two implementations per variant keep the promise:

| Adapter | How it undoes work | Cost (known defect 2) |
|---|---|---|
| jdbc (all four) | the database transaction (`TransactionTemplate` or the annotation); row locks `SELECT ... WHERE id IN (?, ?) ORDER BY id COLLATE "C" FOR UPDATE` end at commit or rollback | one connection per unit; sequence gaps after a rollback (known defect 18: a PostgreSQL sequence is not transactional) |
| memory (clean, hexagonal, onion) | `MemoryStore.inUnit`: take one global `ReentrantLock`, `state.copy()` a snapshot, run, on any `RuntimeException` or `Error` set `state = snapshot` and rethrow | O(state) copy per unit; nested units refused with `IllegalStateException("nested units of work are not supported")`; the sequence is part of the snapshot, so ids after a rollback DIFFER from jdbc |

**When NOT to use it.** A unit of work as a lambda is not an ORM-style change tracker. If your persistence needs identity maps and dirty checking
(JPA), use the framework's one. For a single statement per use case (the queries `GetAccounts`, `QueryTransferService`) no unit is needed, and the code
does not use one.

## 2.6 Output boundary versus a return value: how the answer leaves the use case

**In a kid's words.** When the cook finishes, she can put the dish on the counter and ring a bell (return a value), or hand it to a specific waiter who
decides how to serve it (presenter). The second is more work but the cook never learns whether the diner gets a plate or a doggy bag.

**The pain.** If the use case returns an HTTP-shaped object, it knows about HTTP. If it throws exceptions for every business outcome, the controller must
know the whole exception family and map them. Clean Architecture's answer is a presenter behind an output boundary.

**Precisely.** In clean architecture the use case calls an OUTPUT boundary (an interface it owns) and a presenter in the outer ring implements it; the
controller then reads what the presenter collected. Hexagonal and onion in this lab return a result record and throw exceptions that the web adapter maps
in one `ApiExceptionHandler`. Both are legitimate; the difference is where the mapping from "what happened" to "what to say" happens.

**In PocketBank.**
- clean: `usecase.TransferMoney.execute(TransferRequest, TransferOutputBoundary)` returns `void` (known defect 16: the brief's sketch was
  `TransferResponse execute(TransferRequest)`; the code documents the deviation in the interface Javadoc and [ADR-004](adr/ADR-004-clean-architecture-variant.md)). The interactor calls
  exactly one of `presentSuccess`, `presentReplay` or `presentFailure(new TransferFailure(FailureKind.of(e), e))`. `adapter.web.TransferPresenter` turns that into a
  `WebReply(status, json, replayFlag)`; one presenter instance serves one request, so it may hold state without a thread-safety concern.
- hexagonal: `TransferMoneyUseCase.transfer(Command)` returns `Result(TransferView transfer, boolean replayed)`; business failures are `DomainException` subclasses.
- onion: `TransferApplicationService.transfer(TransferCommand)` returns `TransferResult`; failures are `ApplicationException` (with `RuleViolationException`,
  `NotFoundException`, `InvalidInputException`, `TransferFailedException`) and the one `translate(DomainException)` method converts domain errors.
- layered: `TransferService.transfer` returns `TransferResult`; failures are `PocketBankException` subclasses from `model`; `TransferController` wraps unexpected
  exceptions as `TransferFailedException`.
The plain tests prove the clean form without HTTP: `TransferPresenterPlainTest` and `RecordingTransferOutput`-based interactor tests.

**When NOT to use it.** A presenter per response is the heaviest of the four ways. It pays when one use case feeds several delivery mechanisms (JSON API, CLI,
messages) with different outputs; with one HTTP adapter a returned record plus an exception handler is simpler, and the lab shows both.

## 2.7 Swapping persistence by property

**In a kid's words.** The same game console can read a cartridge or a memory card. The game does not change; you change what you plug in, and you tell the
console with one switch.

**The pain.** If the rules know SQL, "run the tests without a database" is impossible and "try another store" is a rewrite. The lab needs both: fast
memory for tests and a real PostgreSQL for the honest rollback.

**Precisely.** A persistence swap is the proof that the inner rings obey the dependency rule: if the only difference between two runs is a property value
and a set of adapter beans, no inner class referred to an adapter. Pre-conditions: the adapters implement the same interfaces with the same semantics
(ordered locks, rollback, idempotency, sequence from 1 after a reset), and the adapters do not import one another (rules clean R4c/R4d, hexagonal R6a/R6b).

**In PocketBank.** `pocketbank.persistence=jdbc|memory` selects the beans in `WiringConfig` (clean), `PersistenceConfig` (hexagonal) or the self-registering
repository classes (onion). `StartupChecks` (one per variant) refuses an unknown value and, for jdbc, a missing `PB_DB_PASSWORD`. Layered is the
deliberate exception: `bash scripts/start.sh --variant layered --persistence memory` is refused (its `@Transactional` service ties rollback to the
JDBC transaction manager; [ADR-003](adr/ADR-003-layered-variant-and-its-honest-weaknesses.md), check C-16). Scenario S06-06 starts clean, hexagonal and onion on `memory`,
then on `jdbc`, and expects identical contract results (check C-15).

**When NOT to use it.** A swappable adapter you never swap is a tax. The real benefit here is the memory adapter that makes the plain-ish adapter tests
run without Docker; if you only ever run PostgreSQL, a test container may be cheaper than maintaining a second implementation (known defect 2).

## 2.8 Architecture rules as tests: a first look at fitness functions

**In a kid's words.** A pencil mark on the door frame that says "no taller than this". Every morning someone measures. If a toy grows past the mark, the alarm
rings, and nobody has to remember the rule.

**The pain.** A diagram in a wiki is a promise nobody checks. The first time a developer imports the wrong class under deadline, the promise is gone, and
a review rarely spots an import line.

**Precisely.** An (architectural) fitness function is an automated check of an architectural characteristic (Ford, Parsons and Kua, "Building Evolutionary
Architectures"). Here: ArchUnit, the core library only (`com.tngtech.archunit:archunit:1.4.1`, UNVERIFIED, C-02), called from plain JUnit tests. The rules
are written once as static factories in `ArchitectureRules` and run twice: against the production classes in `ArchitectureTest` (should pass) and against
deliberately violating TEST-ONLY classes in `ArchitectureViolationProbeTest` (should FAIL, which proves the rule has teeth).

| Variant | Rules in `ArchitectureTest` (declared tests) | Probe tests (declared) | Rule highlights |
|---|---|---|---|
| layered | 7 (5 rules + 2 guards that classes were imported and probes are absent from the production import) | 5 | layered downward (web, service, repository; model and config at the edges); web must not use repository; repository and model must not use web; no cycles between layer packages; model free of `org.springframework` |
| clean | 10 (R1, R2, R3, R4a, R4b, R4c, R4d, R5, R6 + 1 guard) | 15 | entity and usecase rings pure; adapters inward only; web and persistence adapters independent; only `framework` and the root know `framework`; no Spring, jakarta or SQL in the two inner rings |
| hexagonal | 11 (R1..R10 with R6 split in a and b) | 15 | domain and application pure; adapter.in sees only port.in; adapter.out sees only port.out and domain; persistence, fault and web adapters independent; only `bootstrap` knows `bootstrap`; no top-level cycles |
| onion | 5 (4 rules + 1 guard that every ring is populated) | 6 | `onionArchitecture()` rings; inner rings framework-free; model self-contained; no ring cycles |

The counts are reviewer recounts of declared `@Test` methods, PREDICTED to pass, none executed ([10 Testing](10-TESTING.md) recounts). Scenario S06-08 runs both classes
for all four variants (40 assertions) and requires them green, not skipped and not empty.

**When NOT to use it.** A rule nobody reads is noise; a rule that is too tight blocks legitimate change. Write rules for the properties you would pay
to defend (inward-only, no framework in the core), not for every package. Section 3.2 lists what ArchUnit cannot see.

## Intermediate worked examples

### I1. Where does a new rule go? "A single transfer may not exceed INR 50,000.00" (ILLUSTRATIVE design exercise)

Decide which class changes in each variant, and which test you would write first.

| Variant | Class to change | First test | What must NOT change |
|---|---|---|---|
| layered | `service.TransferService` (the amount check in `validate`, constant `MAX_AMOUNT_MINOR`) | `TransferValidationPlainTest.amountBoundariesAreInclusive` (static, plain) | `web` and `repository` |
| clean | `entity.TransferRules.checkAmount` and its constant | `TransferRulesPlainTest` (pure function) | `usecase.TransferMoneyInteractor` (it only calls `checkAmount`), every adapter |
| hexagonal | `domain.TransferPolicy.requireAmountInRange` | `TransferPolicyPlainTest` | `TransferMoneyService`, adapters |
| onion | `core.service.TransferDomainService.validateRequest` | `TransferDomainServicePlainTest` | `TransferApplicationService`, infrastructure |

Notice that the contract does NOT change silently: the HTTP contract says amounts above 100000000 are `invalid_amount`; a lower ceiling changes the shared
`ContractSuite`, which is the reason the suite exists. The prediction "only one production class changes in clean, hexagonal and onion" is PREDICTED; it
would be wrong if you also copied the constant into a controller for early rejection (then two places must change).

### I2. Swap the persistence: what changes? (ILLUSTRATIVE, then verify on the Mac)

Start clean on memory, make the standard transfer, stop it, start it on jdbc (database up), make the same transfer. List every file that differs between
the two runs. PREDICTED answer: none in `entity` or `usecase`; the beans created by `WiringConfig` differ (`MemoryAccountGateway` and the others become
`JdbcAccountGateway` and the others; `MemoryTransactionBoundary` becomes `SpringTransactionBoundary`); the observable difference is that on jdbc the data survives a restart of
the variant (scenario S06-05) and on memory it does not. The prediction would be wrong if `/lab/info` showed a different `transactionPlacement` text: it must not, the placement is
the same decision for both persistences ([ADR-007](adr/ADR-007-transaction-placement-per-variant.md)).

### I3. Test the business rule without Spring (ILLUSTRATIVE, run offline)

The commands need only Java 21 and Maven (verify on the Mac, check C-14):

```bash
# working directory: week-06
bash scripts/test.sh clean -- -Dtest='*PlainTest'
bash scripts/test.sh hexagonal -- -Dtest='*PlainTest'
bash scripts/test.sh onion -- -Dtest='*PlainTest'
```

PREDICTED: green; the reviewers' recount of tests in `PlainTest` classes is 100 (clean), 75 (hexagonal) and 68 (onion), which `test.sh` prints as `tests_run`
(recount by [10 Testing](10-TESTING.md); onion's `StartupChecksTest` is not named `*PlainTest`, so it is not included by this filter). No `org.springframework` import appears in any of
those files. In layered the equivalent plain tests cover only the static pieces (`TransferValidationPlainTest`, `IdempotencyHasherPlainTest`, `StartupChecksPlainTest`,
`StrictBodyReaderPlainTest` and others), because `TransferService` cannot be built without a `JdbcClient`; its rules run in `TransferServiceJdbcAdapterTest` (needs PostgreSQL).

### I4. Read the transaction in each variant (ILLUSTRATIVE; S06-10 does this by script)

For each variant, open the file that opens the transaction and fill in: file, what it imports, what it calls. Answer key (PREDICTED from the source):

| Variant | File | Imports that matter | The call that is the boundary |
|---|---|---|---|
| layered | `service/TransferService.java` | `org.springframework.transaction.annotation.Transactional` | `@Transactional` on `transfer` |
| clean | `framework/config/SpringTransactionBoundary.java` | `org.springframework.transaction.support.TransactionTemplate` | `template.execute(status -> work.get())` |
| hexagonal | `bootstrap/SpringTransactionExecutor.java` | `TransactionTemplate`, `TransactionDefinition` | `write.execute(status -> work.get())` with a 10-second timeout |
| onion | `infrastructure/config/SpringUnitOfWork.java` | `TransactionTemplate`, `TransactionDefinition` | `writeTemplate.execute(status -> work.get())` |

Then `curl -sS http://127.0.0.1:20602/lab/info` (started with `--lab`) prints `transactionPlacement` of clean.

### I5. Who catches the idempotency race? (ILLUSTRATIVE, reading exercise)

When two requests with the same key race, the loser fails on the unique constraint (`IdempotencyRaceException` or `DuplicateIdempotencyKeyException`). In each
variant, find the code that re-reads the key and answers a replay. PREDICTED: layered `web.TransferController.executeWithRaceRecovery` (it must be OUTSIDE the proxy,
because after the exception leaves the `@Transactional` method the transaction is finished and a new one is needed); clean `TransferMoneyInteractor.attempt` (catch and
run `transactions.execute(...)` once more); hexagonal `bootstrap.TransactionalTransferUseCase.transfer` (the decorator retries once); onion
`TransferApplicationService.execute` (`replayAfterRace` in a fresh unit of work). The lesson: where the retry lives follows where the transaction lives.

---

# Tier 3: Advanced

## 3.1 Idempotency under concurrency: look, lock, look again

**In a kid's words.** Two people press the lift button at the same moment. The lift must come once. The clever trick: after you get the one key to the
lift's control box, look again whether someone else already pressed it before you start doing anything.

**The pain.** The first lookup of the key happens before the account locks. If a duplicate request holds the locks, finishes and commits while the second
request waits, the second request wakes up with stale knowledge: it may find the balance spent and answer `insufficient_funds` instead of "this is a replay".

**Precisely.** The unique constraint on `transfers.idempotency_key` is the last arbiter, but it produces an ugly failure. The better design re-checks the key AFTER
taking the account locks (ascending id order), when any competing same-key request has committed and its row is visible under READ COMMITTED. The
residue (same key, different account pairs, so different lock sets) is handled by catching the duplicate-key failure, rolling back and running the unit
once more, which then finds the stored transfer. A second race is not retried.

| Variant | Order inside the unit | Where the duplicate-key retry lives |
|---|---|---|
| layered | key lookup, lock both rows, key lookup again, funds, writes | `TransferController.executeWithRaceRecovery` calls `TransferService.replayAfterRace` (a NEW `@Transactional(readOnly = true)` call through the proxy) |
| clean | lock both rows FIRST, then key lookup, funds, writes | `TransferMoneyInteractor.attempt` catches `DuplicateIdempotencyKeyException`, runs `applyOnce` again |
| hexagonal | key lookup, `loadPairForUpdate`, key lookup again, funds, writes (transfer row first) | `TransactionalTransferUseCase.transfer` catches `IdempotencyRaceException` once |
| onion | key lookup, `lockForTransfer`, key lookup again, funds, writes | `TransferApplicationService.execute` catches `DuplicateIdempotencyKeyException`, runs `replayAfterRace` in a fresh unit |

Two things to notice. First, the write ORDER differs between variants (layered writes balances then the transfer row; hexagonal writes the transfer row first so a
duplicate fails before any balance was touched), yet the observable contract is identical, which is exactly what a transaction buys: inside the unit the
order is a private matter. Second, the review round fixed hexagonal and onion to re-check after the locks (17 section 8 item 24); the plain tests
`sameKeyRaceWithADrainedBalanceIsAReplayNotInsufficientFunds` (hexagonal), `aKeyCommittedWhileTheRequestWaitedForTheLocksIsStillAnsweredAsAReplay` (onion) and
`duplicateKeyRaceIsAnsweredAsAReplayNotAnError` (clean) pin that behaviour with fakes, with no database. They are PREDICTED to pass, none executed. In memory
mode one global lock makes the race impossible, so the lock-then-look order is only exercised honestly on jdbc (S06-07 and C-12).

**In PocketBank.** Known defect 4 (no expiry or scoping of keys) and defect 20 (with a failure armed a replay returns before the injection point) are the
residual limits. The contract suite never asserts the id after a rollback (defect 18).

**When NOT to use it.** If you do not have retries from clients or at-least-once delivery, the second lookup is dead weight. Money transfers and message consumers
do have them. Week 03 covers the real isolation work behind the same transfer.

## 3.2 Fitness functions: strengths and blind spots

**In a kid's words.** The door-frame mark catches a toy that is too TALL. It does not catch a toy that is too heavy, nor one that was never measured because it
was hidden in the cupboard. A good guard knows what the measuring tape cannot see.

**The pain.** A passing architecture test gives false comfort if it can pass for the wrong reason. Three blind spots are specific to this lab.

**Precisely.**

1. ArchUnit reads CLASS FILES, so only static dependencies that survive compilation count (known defect 7). An unused `import` line is dropped by `javac` and
   is invisible to it; reflection, wiring by name, SQL text in strings and runtime proxies are invisible too. The Compare tool counts import LINES in the text,
   so the two instruments see different things: an unused `import org.springframework...` in `usecase` makes `inner_spring_imports` rise and leaves ArchUnit green. To
   provoke a real ArchUnit failure you must USE the class, for example annotate the interactor with `@org.springframework.stereotype.Service`.
2. Rules that judge the ACCESSED side (`layeredArchitecture`, `onionArchitecture`) only see classes that were imported. A probe must therefore import BOTH the
   violating class and the accessed production class (known defect 17; the onion probes were fixed for this). A rule over an empty selection can pass vacuously: that is why
   layered and clean have a guard test "something was imported" and onion has `everyRingOfTheProductionCodeIsPopulated`. Behaviour of ArchUnit 1.4.1 on empty layers is UNVERIFIED (C-02).
3. Package patterns match by NAME, including libraries: `..web..` would also match `org.springframework.web`. The layered rules use fully qualified
   prefixes (`com.senior.pocketbank.web..`) for that reason.

A subtle teaching case sits in the clean probes: `r2AcceptsTheJavaSqlProbeBecauseOnlyR6CatchesIt`. R2 allows `java..`, and `java.sql` starts with `java.`, so the use-case rule
alone cannot catch JDBC; R6 exists for that. A rule set is a set: check which rule catches which violation, which is what the probes do.

The probes are test-only classes in `probe` subpackages next to the ring they pretend to violate (for example `src/test/java/com/senior/pocketbank/usecase/probe/adapterdep/` in clean, `.../domain/probe/` in hexagonal); the production rules import with
`ImportOption.DoNotIncludeTests`, so probes never contaminate the production check (the layered guard `guardProbeClassesAreNotInTheProductionImport` and clean's
`probesAreTestOnlyAndAbsentFromTheProductionImport` assert it).

**In PocketBank.** Violation probes include: clean `UsecaseDependsOnAdapterProbe`, `UsecaseUsesSpringProbe`, `UsecaseUsesJavaSqlProbe`, `EntityDependsOnUsecaseProbe`,
`EntityUsesJakartaProbe`, `WebDependsOnPersistenceProbe`, `JdbcDependsOnMemoryProbe`; hexagonal `DomainUsesApplication`, `ApplicationUsesAdapter`, `DomainUsesSql`,
`WebUsesService`, `JdbcUsesMemory`, `CycleDomainSide`; onion `ModelUsesServiceProbe`, `ServiceUsesApplicationProbe`, `ApplicationUsesInfrastructureProbe`,
`ApplicationUsesJdbcApiProbe`, `RepositoryUsesSpringProbe`; layered `WebUsesRepositoryProbe`, `RepositoryUsesWebProbe`, `ServiceUsesWebProbe`, `ModelUsesSpringProbe`,
`CycleServiceProbe`, `CycleRepositoryProbe` (names from the files; which probe each `ArchitectureViolationProbeTest` method uses is in the method bodies and in [10 Testing](10-TESTING.md)). See [ADR-009](adr/ADR-009-archunit-core-library-rules-and-violation-probes.md).

**When NOT to use it.** A fitness function that cannot fail is theatre; a fitness function you cannot afford to keep green gets deleted. Keep the set small,
tie each rule to a sentence of the form "because ...", as the `ArchitectureRules` factories do.

## 3.3 Contract tests: one exam, four students

**In a kid's words.** The same exam paper is given to four students who studied different books. The exam only checks the answers on the page; how the student
arrived at them is private. If all four hand in identical answers, the exam says nothing about who studied better, only that the answers agree.

**The pain.** Four implementations of one behaviour will drift unless something pins the behaviour from outside. Unit tests inside each variant cannot do that, because each
variant's tests are written in the vocabulary of its own architecture.

**Precisely.** A contract test checks a provider through its public interface against an agreed specification. Here the "specification" is the HTTP contract of the brief
(status codes, error codes, field order, the header `Idempotent-Replay`, the order of checks). `ContractSuite` in `contract/` is black-box: it talks HTTP through
`ContractClient`, has no Spring import, calls `POST /lab/reset` before every test and disarms any failure after every test, and compares only the status and the `error`
code for failures (message texts are variant-specific, known defect 6). Each variant supplies the server through a subclass `VariantContractTest`
(`@SpringBootTest(webEnvironment = RANDOM_PORT)`, `pocketbank.persistence=memory`, `pocketbank.lab.enabled=true`); layered runs it only when `PB_DB_PASSWORD` is set and a database
answers on 127.0.0.1:20605. The suite is compiled into every variant through `build-helper-maven-plugin` (UNVERIFIED, C-03), which makes the shared folder a coupling point
(known defect 8; [ADR-001](adr/ADR-001-four-independent-builds-and-shared-contract-sources.md), [ADR-010](adr/ADR-010-shared-black-box-contract-suite.md)).

What it does NOT prove: parity of things outside the contract (known defect 20: layered adds a `Location` header on 201; hexagonal maps other framework 4xx statuses to
`invalid_request`), performance, concurrency beyond the declared parallel test, or that the four implementations are architecturally equal. 48 declared tests run four times
is 192 test executions if every variant runs it (ESTIMATE; layered's run needs the database).

**In PocketBank.** Scenario S06-04 does the same from the shell for the error table, and S06-03 for idempotency, so a failure of a contract test can be reproduced with `curl`.

**When NOT to use it.** If you have one implementation, a contract test is just an integration test. Its special value appears when there are several providers of one
interface (here four, in real life: a legacy and a replacement service during a migration; see [21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md)).

## 3.4 The testing pyramid, per style

**In a kid's words.** A pyramid of building blocks: lots of small cheap blocks at the bottom (quick tests that check one thing), fewer medium blocks, and one or two big
blocks on top (slow tests that check everything together). A pyramid stands; an upside-down one wobbles.

**The pain.** Architecture decides how wide the bottom of the pyramid can be. If the only way to test a rule is to start a Spring context and a database, the pyramid
inverts: few fast tests, many slow ones.

**Precisely.** The reviewers' recount of declared own `@Test` methods (PREDICTED to pass, none executed; the exact recount is in [10 Testing](10-TESTING.md)):

| Layer of the pyramid | layered | clean | hexagonal | onion |
|---|---|---|---|---|
| Plain tests of the inner rings (no Spring, no I/O) | 57 in 8 `*PlainTest` classes, covering only static helpers, records, hashing, startup checks, request parsing | 100: entity, interactor with fakes, presenter, request bodies, startup checks, failure kinds | 75: policy, services with `FakePorts`, parser, fault adapter, decorator with a counting executor, startup checks | 68: model, domain service, application services with `FakeWorld`, web JSON, hasher |
| Adapter tests | `JdbcAdapterTest` 9 and `TransferServiceJdbcAdapterTest` 14 (need PostgreSQL) | memory adapter tests 23 and `SchemaScriptAdapterTest` 7; `JdbcAdapterTest` 6 (needs PostgreSQL) | `MemoryAdapterTest` 19; `JdbcAdapterTest` 12 (needs PostgreSQL) | memory adapter tests 19; `StartupChecksTest` 5; `JdbcAdapterTest` 9 (needs PostgreSQL) |
| Architecture tests | `ArchitectureTest` 7, probes 5 | 10, probes 15 | 11, probes 15 | 5, probes 6 |
| Black-box contract | `ContractSuite` 48 (database needed) | 48 on memory | 48 on memory | 48 on memory |
| Declared own total | 92 | 161 | 132 | 112 |

Shape reading (a PREDICTED direction, not a measurement): in layered the business rules sit at the top of the pyramid because the service cannot be built without a
database, so the rules are tested through `TransferServiceJdbcAdapterTest` and the contract suite. In the other three the same rules are tested at the bottom, in
milliseconds, with fakes, and the contract suite becomes confirmation rather than the only evidence. The prediction would be wrong if the plain tests used a Spring context
(no `org.springframework` import is allowed in them; S06-09 and Compare's `tests_plain` and `tests_with_spring` check it). Own total 92 + 161 + 132 + 112 = 497.

**When NOT to use it.** The pyramid says nothing about value: 161 tests in clean are not "better" than 92 in layered. The count is a consequence of how many
seams exist, not a score.

## 3.5 Lock order: two people, one door, a rule that never lets them meet in the corridor

**In a kid's words.** Two children each need the red crayon and the blue crayon. If one grabs red first and the other grabs blue first, both wait forever. The house rule
"always take red before blue" makes it impossible.

**The pain.** Asha sends to Bala while Bala sends to Asha. If each transaction locks "my account first, the other second", the two wait for each other: a deadlock.

**Precisely.** Lock in a global order (ascending account id). Opposite transfers then request the same first row, so one waits for the other instead of crossing. In jdbc the order is
enforced by ONE statement, `SELECT ... WHERE id IN (?, ?) ORDER BY id COLLATE "C" FOR UPDATE` (the `COLLATE "C"` makes the order byte order, independent of the session's locale);
in memory one global `ReentrantLock` serialises whole units. The order is a property of the ADAPTERS, shared by all four variants, which is why the lab can claim no performance
difference from architecture (brief section 8): same lock order, same SQL shape.

**In PocketBank.** Scenario S06-07 sends 20 parallel transfers (10 A to B, 10 B to A, amount 1000) to each variant over jdbc and expects no 5xx, `balanced` true and final balances
100000 each (check C-12, UNVERIFIED). The memory adapter tests have lock tests too (clean `MemoryLockAdapterTest`, onion `MemoryConcurrencyAdapterTest`). Week 03 is where isolation levels and
retry on serialization failure are worked through (known defect 10: the variants do not retry).

**When NOT to use it.** Row-level pessimistic locks are one choice; optimistic versioning or a single-writer design can be cheaper under low contention. Week 03 compares them.

## 3.6 Proxies, scopes and consistent reads: three traps that depend on where the boundary lives

**In a kid's words.** A security guard (the proxy) only checks people who walk through the front door. If you climb through the window from inside the building, nobody checks you.

**The pain and the precise statement.**

1. Self-invocation (layered). `@Transactional` works through a proxy. A call from outside goes through it; a call from another method of the same object does not. That is why
   `TransferService.replayAfterRace` is annotated separately and must be called "from outside this class, through the proxy" (its Javadoc says so), which forces the retry loop into the
   web layer in the layered variant. The test `transferServiceIsADeclarativeTransactionProxy` (`TransferServiceJdbcAdapterTest`, needs PostgreSQL) pins that the bean really is a proxy.
2. The decorator you forget (hexagonal). The decorator is only effective if the controller receives the decorated bean. `UseCaseConfig` creates the plain `TransferMoneyService`
   inline and exposes only the `TransactionalTransferUseCase` as a bean of type `TransferMoneyUseCase`, so a second, undecorated bean does not exist to be injected by mistake. Plain tests
   of the decorator use a counting executor: `TransactionalDecoratorPlainTest.theDelegateRunsInsideExactlyOneWriteTransaction`, `anIdempotencyRaceIsRetriedOnceInANewTransaction`,
   `aSecondRaceIsNotRetriedAgain`.
3. A consistent audit (all). `GET /audit/summary` sums balances, counts transfers and ledger entries; it is only exact if nothing commits in the middle. Layered, hexagonal and onion run it in a
   read-only REPEATABLE READ transaction (a snapshot in PostgreSQL; memory: under the global lock); clean reads inside one unit at READ COMMITTED on jdbc, so a transfer committing mid-read
   could make `balanced` flicker (known defect 19, OPEN). This is an honest architecture finding: an explicit boundary lets you pick the isolation per use case, and you can also forget to.

**When NOT to use it.** If you cannot explain, for each use case, which isolation it needs and why, do not tune it. Defaults (READ COMMITTED with ordered row locks) are the lab's baseline (known defect 10).

## 3.7 The cost of architecture, and when NOT to use each style

**In a kid's words.** A bigger house needs more cleaning. A castle is safer than a tent, but if you only camp for one night, the tent is the right answer.

**The pain.** At 40 files per use case a style can bury a three-method problem. The lab makes the cost visible with numbers you can recompute: `main_files`, `main_packages`,
`ports_or_interfaces`, `inner_files`, `inner_spring_imports`, `test_files`, `test_methods`, `tests_plain`. All are BLANK until you run `bash scripts/compare.sh --format table` (check C-17);
the only reviewer predictions are `inner_spring_imports` layered 10, clean 0, hexagonal 0, onion 0 and `inner_files` 26, 40, 25, 38. The tool counts by text and is indicative (known defect 14).

**Precisely.** Decide by criterion, not by fashion. For each criterion, a PREDICTED direction, the reasoning, and when it would be wrong:

| Criterion | PREDICTED direction | Reasoning | Wrong when |
|---|---|---|---|
| Fewest files for a thin CRUD feature | layered fewest | no ports, no output boundary, no second adapter | the layered code grows its own interfaces anyway |
| Business rules testable without a database or framework | clean, hexagonal, onion over layered | `inner_spring_imports` 0 and plain tests exist for the whole core | the "plain" tests in the inner rings quietly start a Spring context |
| Swap the storage technology | clean, hexagonal, onion over layered | the storage is behind an interface owned by the inner ring | the interface leaks storage ideas (locks, SQL types) into the core |
| A visible transaction boundary | clean, onion (explicit lambda) over layered (annotation) | the boundary is a call in the code | reviewers read annotations well enough that the visibility gain is moot |
| Several delivery mechanisms for the same rules | hexagonal, clean | named input ports, presenters | there is only ever one HTTP adapter |
| Cheapest onboarding of a team that knows Spring tutorials | layered | it is what the tutorials teach | the team has been burnt by untestable services before |

**When NOT to use each architecture (the honest paragraph per style).**

- Layered: do not use it when the business rules are the product, change faster than the technology, must be tested exhaustively and quickly, or must outlive the framework. The service
  here is 26 inner files with 10 predicted Spring imports, and its rules need a database to test.
- Clean: do not use it for a CRUD application or a prototype. Its cost is the highest in file count (40 predicted inner files), three kinds of boundary (input, output, gateway), a presenter per response, and
  ceremony that a small team will skip.
- Hexagonal: do not use it when there is one driving mechanism and one storage and no fakes are wanted; the ports are then renamed layers. The risk of the style is the "port per method" habit and
  the forgotten decorator.
- Onion: do not use it when you cannot give the domain-services ring a real job. It is the style with the most rings (four plus infrastructure) and the highest risk of a hollow ring.
- All four: do not use them to model a problem that is not understood yet. Known defect 1: at this size the structural differences are real, but the extra layers cost more than they give.

**In PocketBank.** Decision support: [ADR-016](adr/ADR-016-choosing-an-architecture-decision-framework.md), [22 Decision defence](22-DECISION-DEFENSE.md), [18 Technology comparisons](18-TECHNOLOGY-COMPARISONS.md).

**When NOT to use it.** The table above is a starting point; a criterion that is not yours is noise. State your own criteria first, then fill the table.

## 3.8 Evolution: the architecture you can still change

**In a kid's words.** You can move furniture in a house with big rooms. A house of tiny locked rooms is hard to change, but each room is safe.

**Precisely.** Week 07 moves to module boundaries inside one deployable (a modular monolith). The vocabulary of this week (ports, rings, composition root, fitness functions)
carries over: a module's public interface is its input port, an event or call to another module is an output port. See [21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md) for
moving from layered to clean step by step (strangler fig inside one codebase).

## Advanced worked examples

### A1. Replay the race by hand (ILLUSTRATIVE, jdbc, hexagonal)

Two requests, same key `race-key-0001`, same body (A to B, 10000), arrive at once. Write the timeline.

1. Request R1 and R2 each start a transaction (decorator). Both look up the key: none found.
2. R1 runs `loadPairForUpdate("ACC-A","ACC-B")` and gets both rows; R2 blocks on the same ascending-order statement.
3. R1 writes the transfer row, debits, credits, appends two ledger lines, commits.
4. R2 wakes up, receives the rows with R1's committed state (A at 90000), and now looks up the key again (the fix of 17 section 8 item 24): found, same fingerprint, so it answers a replay.
5. Observable result: R1 201, R2 200 with `Idempotent-Replay: true`, balances 90000 and 110000, one transfer, two ledger lines.

If the second lookup did not exist and `ACC-A` had held exactly 10000 before R1, R2 would see the drained balance 0 and answer `insufficient_funds` (422) instead of a replay: the
plain test `sameKeyRaceWithADrainedBalanceIsAReplayNotInsufficientFunds` models exactly that. Prediction wrong if the isolation were SERIALIZABLE (the second statement would fail with a serialization error rather than wait).

### A2. Rollback at AFTER_CREDIT: what exactly is undone? (ILLUSTRATIVE, compare jdbc and memory)

Arm `AFTER_CREDIT`, send the standard transfer with key `a2-key-0001`, then disarm and retry with the same key.

| Item | jdbc (PostgreSQL) | memory |
|---|---|---|
| Balances | the `UPDATE`s are discarded by the rollback | `state = snapshot` replaces the half-changed state |
| Transfer row and idempotency key | the `INSERT` is discarded (so the retry finds no key) | the transfers and the key index are part of the snapshot |
| Two ledger lines | discarded | part of the snapshot |
| Sequence | NOT restored: `nextval` already consumed (the retry gets `TRF-000002`, PREDICTED; known defect 18) | restored: the retry gets `TRF-000001` |

Predicted visible answer for the failure in both: 500 `transfer_failed`, no exception class in the body, balances 100000 and 100000. Predicted answer for the retry: 201 in both, balances 90000 and 110000.
The id of the retried transfer is NOT asserted by `ContractSuite` (defect 18). The prediction would be wrong if the retry answered 200: that means the key survived the rollback (the diagnostic text in the S06-02 header).

### A3. Defend a choice (ILLUSTRATIVE, write your own answer, then compare with [22 Decision defence](22-DECISION-DEFENSE.md))

Scenario: a four-person team builds a payments back office, 25 rules expected in year one, one REST API, PostgreSQL only, Spring experience high, tests currently run through the full app. State
(a) your criteria, (b) which style you pick, (c) the PREDICTED direction on each criterion, (d) what evidence would make you change your mind (for example `inner_spring_imports`, the number of rules testable in
milliseconds, the time to add the 26th rule), (e) the cost you accept. A defensible answer can be layered with ArchUnit rules and a plain-testable rule class, or hexagonal; an indefensible answer is "clean
architecture is best practice" without a criterion.

### A4. Read a Compare table before you run it (ILLUSTRATIVE)

Predict, for each variant, which cells will be zero and which will not, then run `bash scripts/compare.sh --format table` (verify on the Mac) and note every surprise.

| Key | Cell you may predict now | Reasoning |
|---|---|---|
| `inner_spring_imports` | layered 10; clean, hexagonal, onion 0 | reviewer prediction; ArchUnit R6 / R3 / `innerRingsAreFrameworkFree` enforce the zeros |
| `inner_jdbc_imports` | layered: unknown, UNVERIFIED (it may be 0 because the service uses the repositories, not `java.sql` or `org.springframework.jdbc` directly); the others 0 | the key counts `java.sql`, `javax.sql`, `jakarta`, `org.springframework.jdbc` imports in inner files |
| `transactional_sites` | layered `N:service/...`; others a single outer-ring file | S06-10 asserts the file names |
| `tests_with_spring` | at least the contract class and adapter tests in each variant | `VariantContractTest` imports Spring |
| `tests_plain` | the majority of test files in clean, hexagonal, onion | PlainTest classes have no Spring import |

Leave the measured values BLANK in your notes until you have run it. Prediction wrong if an inner file imports `jakarta.annotation` (for example `@PostConstruct`): the tool counts it under `inner_jdbc_imports`.

### A5. Sabotage experiment: make each instrument fail (ILLUSTRATIVE; do it on a scratch copy, never commit)

1. In clean `TransferMoneyInteractor`, add an UNUSED `import org.springframework.stereotype.Service;`. PREDICTED: `ArchitectureTest` stays green (the import is not in the class file); `inner_spring_imports` for clean becomes 1.
2. Now put `@org.springframework.stereotype.Service` on the class. PREDICTED: R2 (usecase depends only on entity, usecase, `java..`) and R6 (no Spring in the two inner rings) both fail; the plain tests of that class still pass (the annotation is inert without a container).
3. Move the change into hexagonal's `TransferMoneyService` the same way. PREDICTED: R2 (application) and R3 fail.
4. Revert every edit. The lesson: a green ArchUnit run and a zero in Compare are two different measurements of the same intent; neither is proof, together they cover each other's blind spots.

## Concept to class index

| Concept | layered | clean | hexagonal | onion |
|---|---|---|---|---|
| Entry point | `web.TransferController` | `adapter.web.TransferController` | `adapter.in.web.TransferController` | `infrastructure.web.TransferController` |
| The rules | `service.TransferService` | `entity.TransferRules` | `domain.TransferPolicy` | `core.service.TransferDomainService` |
| Orchestration | `service.TransferService.transfer` | `usecase.TransferMoneyInteractor` | `application.service.TransferMoneyService` | `application.TransferApplicationService` |
| Input contract | none (the class itself) | `usecase.TransferMoney` | `application.port.in.TransferMoneyUseCase` | none (the class itself) |
| Storage contract | none (concrete) | `AccountGateway`, `TransferGateway`, `LedgerGateway` | `LoadAccountsPort`, `SaveAccountsPort`, `TransferStorePort`, `LedgerPort` | `AccountRepository`, `TransferRepository`, `LedgerRepository` |
| Transaction | `@Transactional` on `TransferService` | `TransactionBoundary` / `SpringTransactionBoundary` | `TransactionalTransferUseCase` / `SpringTransactionExecutor` | `UnitOfWork` / `SpringUnitOfWork` |
| Fingerprint | `service.IdempotencyHasher` | `entity.RequestFingerprint` | `domain.TransferPolicy.requestHash` | `core.service.IdempotencyHasher` |
| Failure seam | `service.FaultPoint` / `config.LabFaultPoint` | `usecase.FaultPoint` / `framework.config.LabFaultPoint` | `application.port.out.FaultPort` / `adapter.out.fault.LabFaultAdapter` | `core.repository.FaultPoint` / `infrastructure.config.LabFaultPoint` |
| Memory adapter | none | `adapter.persistence.memory.MemoryStore` + gateways | `adapter.out.persistence.memory.MemoryStore` + adapters | `infrastructure.persistence.memory.MemoryStore` + repositories + `MemoryUnitOfWork` |
| Composition root | `config.AppConfig` + scanning | `framework.config.WiringConfig` | `bootstrap.UseCaseConfig`, `PersistenceConfig` | `infrastructure.config.AppConfig` |
| Architecture rules | `ArchitectureRules` (5) | `ArchitectureRules` (R1..R6, 9 factories) | `architecture.ArchitectureRules` (11) | `ArchitectureRules` (4) |

## Common misconceptions

1. "Using Spring means we do dependency inversion." No: Spring gives IoC and DI; DIP is about which package owns the interface (2.2).
2. "An interface in front of every class makes it hexagonal." No: the interface must be owned by the core and implemented outside; an interface next to its implementation is a header file.
3. "Clean, hexagonal and onion are three different things." They are three vocabularies for one rule, the dependency rule; what differs is the naming, the ring count and where the repository interface lives.
4. "A passing ArchUnit run means the architecture is intact." It means the static class-file dependencies covered by the rules and the imported classes are fine (3.2).
5. "More layers means more testable." Only if the inner rings are really free of the framework and tests use that freedom; layered with a service that needs a `JdbcClient` is not.
6. "The transaction belongs in the repository." If each repository commits, a failure between them leaves half a transfer; the boundary belongs around the whole use case (2.4).
7. "An idempotent POST just checks the key." It also compares the fingerprint, does the check inside the transaction, and re-checks after the locks (3.1).
8. "The architecture with the most tests is the best tested." The count follows the number of seams (3.4); the question is what the tests prove and how fast.
9. "One architecture will be faster." The lab claims nothing of the kind: same lock order, same SQL shape, any difference would come from configuration (brief section 8). Any number is BLANK until measured.

## What this guide does not demonstrate

Domain-driven design aggregates and bounded contexts, event sourcing or CQRS (Week 07 touches module boundaries; the catalogue lists them in [Architecture catalog](../../00-foundation/ARCHITECTURE_CATALOG.md)),
distributed transactions, authentication (known defect 5: none), schema migrations, observability beyond the actuator health endpoint, and any measurement of speed. Where the lab
simulates something (the failure seam, the memory database, the single PostgreSQL instance with four schemas, known defect 9) the text says so.
