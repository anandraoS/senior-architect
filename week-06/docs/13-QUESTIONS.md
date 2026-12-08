# 13 - Questions and answers

Status: GENERATED / NOT EXECUTED. These are study and interview questions with model answers, written from the design and the code of the PocketBank Architecture Lab (a fictional account-transfer service built four times: layered, clean, hexagonal and onion; all accounts, holders and money are invented). Nothing was compiled or run, so every figure in an answer is PREDICTED, ILLUSTRATIVE, ESTIMATE or ASSUMPTION, and a sentence like "the test proves" means "the test, once run, is written to prove". Behaviour that depends on Spring Boot 4, Spring 7, Tomcat 11, Jackson 3, PostgreSQL 16 or ArchUnit 1.4.1 is UNVERIFIED until the checks of [17-VERIFICATION.md](17-VERIFICATION.md) have run (verify on the Mac). No answer claims that one architecture is better, faster or simpler in general: the honest interview answer is always "it depends on the criterion, here is the criterion, and here is how I would check". Known defects are cited as "17 section 8 item N".

Related: [01-REQUIREMENTS.md](01-REQUIREMENTS.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [05-NOTES.md](05-NOTES.md), [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md), [09-SCENARIOS.md](09-SCENARIOS.md), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [15-LEADERSHIP.md](15-LEADERSHIP.md), [16-DAILY-LESSONS.md](16-DAILY-LESSONS.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [../../00-foundation/ARCHITECTURE_CATALOG.md](../../00-foundation/ARCHITECTURE_CATALOG.md), [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md), [adr/README.md](adr/README.md), [adr/ADR-001-four-independent-builds-and-shared-contract-sources.md](adr/ADR-001-four-independent-builds-and-shared-contract-sources.md), [adr/ADR-003-layered-variant-and-its-honest-weaknesses.md](adr/ADR-003-layered-variant-and-its-honest-weaknesses.md), [adr/ADR-004-clean-architecture-variant.md](adr/ADR-004-clean-architecture-variant.md), [adr/ADR-005-hexagonal-variant-ports-and-adapters.md](adr/ADR-005-hexagonal-variant-ports-and-adapters.md), [adr/ADR-006-onion-variant.md](adr/ADR-006-onion-variant.md), [adr/ADR-007-transaction-placement-per-variant.md](adr/ADR-007-transaction-placement-per-variant.md), [adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md](adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md), [adr/ADR-009-archunit-core-library-rules-and-violation-probes.md](adr/ADR-009-archunit-core-library-rules-and-violation-probes.md), [adr/ADR-010-shared-black-box-contract-suite.md](adr/ADR-010-shared-black-box-contract-suite.md), [adr/ADR-012-idempotency-fingerprint-and-replay.md](adr/ADR-012-idempotency-fingerprint-and-replay.md), [adr/ADR-015-compare-tool-metrics-for-coupling-and-testability.md](adr/ADR-015-compare-tool-metrics-for-coupling-and-testability.md), [adr/ADR-016-choosing-an-architecture-decision-framework.md](adr/ADR-016-choosing-an-architecture-decision-framework.md).

## 1. How to use this document

There are 62 questions in four tiers: B (basic: explain it to a new colleague), I (intermediate: choose and justify, read the code), A (advanced: analyse a race, a failure or a trade-off), ST (staff: design beyond this lab, defend a decision, lead the discussion). Each tier has three worked examples with numbers (after the questions of that tier). Each answer has: a kid-friendly analogy (to make the idea stick, never as the technical answer), the model answer, a follow-up or trap an interviewer may use, and the evidence in this repository (a real class, a test, a scenario, an ADR or a document). Topic families: ARC (architecture styles), DEP (the dependency rule and the composition root), PRT (ports and adapters), TX (transaction boundaries), TST (testing strategy), IDM (idempotency and the transfer rules), ARU (ArchUnit and fitness functions), EVO (evolution, migration, decisions). Every tier has questions of most families.

Cover the answer with your hand, say it aloud in two minutes, then compare. Rules for good answers: state numbers only with a label; separate what a style promises from what this implementation does; say which failure the design survives and which it does not (the defect list is the honest part); say what you would measure before deciding and what would make you wrong; never say "better" without naming the criterion (coupling, testability, change cost, start-up, speed). Class names are under `com.senior.pocketbank`; the variants are `variants/layered`, `variants/clean`, `variants/hexagonal` and `variants/onion` of `week-06`; scenario IDs S06-01 to S06-12 are in [09-SCENARIOS.md](09-SCENARIOS.md); "the contract suite" is `ContractSuite` (48 declared tests) run once per variant through `VariantContractTest`.

## 2. Index

| Q | Topic | Family | Tier | Evidence |
|---|---|---|---|---|
| Q-01 | One use case, four builds: why | ARC | B | `ContractSuite`, `variants/*`, ADR-001 |
| Q-02 | Layered architecture and its weak spot | ARC | B | `TransferService`, `AccountRepository`, Compare `inner_spring_imports` |
| Q-03 | Clean architecture in one picture | ARC | B | `TransferMoneyInteractor`, `entity`, `usecase` |
| Q-04 | Hexagonal: ports and adapters | PRT | B | `TransferMoneyUseCase`, `LoadAccountsPort`, `adapter.in.web` |
| Q-05 | Onion: rings around a model | ARC | B | `core.model`, `core.repository`, `TransferApplicationService` |
| Q-06 | The dependency rule in one sentence | DEP | B | clean `ArchitectureRules` R1 and R2 |
| Q-07 | Port and adapter, with an example | PRT | B | `AccountGateway`, `JdbcAccountGateway`, `MemoryAccountGateway` |
| Q-08 | What a transaction is, and where layered begins one | TX | B | `@Transactional` on `TransferService.transfer` |
| Q-09 | Rollback and the two failure points | TX | B | `FaultPoint`, `FailurePoint`, S06-02 |
| Q-10 | Why test the domain without Spring | TST | B | `TransferMoneyInteractorPlainTest`, S06-09 |
| Q-11 | What an idempotency key is | IDM | B | `IdempotencyHasher`, S06-03 |
| Q-12 | Replay against reuse: 200 against 422 | IDM | B | `keyReusedWithAnotherRequestAnswers422`, `Idempotent-Replay` |
| Q-13 | What ArchUnit is | ARU | B | `ArchitectureRules`, `ArchitectureTest` |
| Q-14 | What a violation probe proves | ARU | B | `ArchitectureViolationProbeTest`, `probe` packages |
| Q-15 | The shared black-box contract suite | TST | B | `ContractSuite`, `VariantContractTest`, ADR-010 |
| Q-16 | Is clean faster than layered | ARC | B | [11-PERFORMANCE.md](11-PERFORMANCE.md) section 4 |
| Q-17 | The four package maps side by side | ARC | I | package trees of the variants |
| Q-18 | Where each variant puts the transaction | TX | I | `/lab/info` texts, ADR-007 |
| Q-19 | Why layered cannot run on memory | TX | I | `StartupChecks`, ADR-003, S06-06 |
| Q-20 | The output boundary and the presenter | PRT | I | `TransferOutputBoundary`, `TransferPresenter`, item 16 |
| Q-21 | A decorator on the input port | TX | I | `TransactionalTransferUseCase`, `UseCaseConfig` |
| Q-22 | A unit of work owned by the domain ring | TX | I | `UnitOfWork`, `SpringUnitOfWork`, `MemoryUnitOfWork` |
| Q-23 | Driving against driven adapters | PRT | I | `adapter.in.web`, `adapter.out.persistence`, hexagonal rules R4 and R5 |
| Q-24 | Inversion is not injection | DEP | I | `AccountGateway` ownership, `WiringConfig` |
| Q-25 | The composition root | DEP | I | `WiringConfig`, `UseCaseConfig`, `AppConfig`, clean rule R5 |
| Q-26 | Swapping memory and jdbc by a property | PRT | I | `@ConditionalOnProperty`, C-15, S06-06 |
| Q-27 | What plain tests prove and what the contract proves | TST | I | `*PlainTest`, `VariantContractTest` |
| Q-28 | Fakes instead of mocks | TST | I | `FakeBank`, `FakePorts`, `FakeWorld` |
| Q-29 | The order of the checks | IDM | I | `checksRunInTheDocumentedOrder` |
| Q-30 | The second key lookup under the lock | IDM | I | `TransferMoneyService.earlierResult` |
| Q-31 | Ordered locks and the deadlock they prevent | TX | I | `lockForUpdate`, S06-07 |
| Q-32 | Reading an ArchUnit rule | ARU | I | `layeredArchitecture`, `onionArchitecture`, `noClasses` |
| Q-33 | Why probes import both ends | ARU | I | onion probes, item 17 |
| Q-34 | What the Compare tool reports | ARU | I | `tools/Compare.java`, ADR-015 |
| Q-35 | Is layered "bad" | ARC | A | ADR-003, item 1 |
| Q-36 | Anemic and rich models in the four variants | ARC | A | `model.TransferRecord`, `TransferPolicy`, `TransferRules`, `TransferDomainService` |
| Q-37 | Where validation belongs | DEP | A | `RequestBodies`, `TransferRules`, `TransferPolicy` |
| Q-38 | Declarative transactions and their traps | TX | A | `TransferController.executeWithRaceRecovery`, `replayAfterRace` |
| Q-39 | One key race, four recoveries | IDM | A | `DuplicateIdempotencyKeyException`, `IdempotencyRaceException` |
| Q-40 | Memory rollback against database rollback | TX | A | `MemoryStore`, items 2 and 18 |
| Q-41 | What a decorator transaction cannot do | TX | A | `TransactionalTransferUseCase`, `TransactionalAuditUseCase` |
| Q-42 | Isolation level and the audit that can flicker | TX | A | items 10 and 19, `AuditService` |
| Q-43 | Testing the unique-key race honestly | TST | A | item 15, memory race tests, `JdbcAdapterTest` |
| Q-44 | What ArchUnit cannot see | ARU | A | item 7 |
| Q-45 | Which fitness functions to add | ARU | A | `ArchitectureRules`, `ArchitectureTest` |
| Q-46 | Idempotency across restarts and instances | IDM | A | item 4, [12-SECURITY.md](12-SECURITY.md) section 4.2 |
| Q-47 | Mapping cost against coupling | DEP | A | `Views.transfer`, `TransferView`, [11-PERFORMANCE.md](11-PERFORMANCE.md) section 5.2 |
| Q-48 | The contract suite as a migration safety net | EVO | A | `ContractSuite`, ADR-010 |
| Q-49 | An honest benchmark of architectures | ARC | A | [11-PERFORMANCE.md](11-PERFORMANCE.md) section 9 |
| Q-50 | Strangling a layered service toward ports | EVO | A | [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) |
| Q-51 | Choosing a style for a new service | EVO | ST | ADR-016, Compare, [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) |
| Q-52 | Defending "we do not need clean architecture" | EVO | ST | item 1, ADR-003 |
| Q-53 | Styles against a modular monolith | ARC | ST | Week 07 pointer, [../../00-foundation/ARCHITECTURE_CATALOG.md](../../00-foundation/ARCHITECTURE_CATALOG.md) |
| Q-54 | The transaction in a world of outbox and services | TX | ST | ADR-007, Week 03 pointer |
| Q-55 | Designing the real idempotency API | IDM | ST | ADR-012, [12-SECURITY.md](12-SECURITY.md) section 8 |
| Q-56 | Securing this API: the first five changes | ARC | ST | [12-SECURITY.md](12-SECURITY.md) sections 4 and 8 |
| Q-57 | Governing architecture in CI | ARU | ST | ADR-009, S06-08 |
| Q-58 | Metrics that mislead | ARU | ST | `tools/Compare.java`, item 14 |
| Q-59 | Memory adapter in tests, database in production | TST | ST | `MemoryStore`, `JdbcAdapterTest`, C-15 |
| Q-60 | Speaking about results you have not measured | EVO | ST | [17-VERIFICATION.md](17-VERIFICATION.md) |
| Q-61 | The cost of reversing the decision | EVO | ST | [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) |
| Q-62 | An incident: every transfer answers 500 | TX | ST | `LabFaultPoint`, `/lab/failure`, [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) |

## Part B - Basic questions

### Q-01 Why build the same use case four times?

Analogy: four kitchens cook the same recipe for the same tasting panel. The panel cannot see the kitchens, only the plates, so any difference they find is about the dish, not the decor; the visitor who walks through the kitchens learns how each is organised.

Answer: the lesson is the comparison of coupling, testability and transaction placement, so everything else is held constant. The use case (move money between two accounts, with idempotent replay and a rollback on failure) is implemented as four independent Spring Boot applications on ports 20601 to 20604, behind ONE HTTP contract and ONE shared black-box test suite (`ContractSuite`, run through each variant's `VariantContractTest`). They share nothing but the contract test sources (ADR-001, ADR-010). Because the behaviour is identical, what remains different is structure: where the rules live, what depends on what, how the transaction is placed, and how easily the rules can be tested.

Follow-up and trap: "Which one is best?" Trap: answering with a ranking. The correct answer names a criterion (for instance: testability of the transfer rules without a database favours clean, hexagonal and onion; the fewest files favours layered) and admits that at this size the extra rings cost more than they give (17 section 8 item 1).

Evidence: `contract/src/test/java/com/senior/pocketbank/contract/ContractSuite.java`, `variants/layered|clean|hexagonal|onion`, ADR-001, ADR-010.

### Q-02 What is a layered architecture, and what is its weak spot here?

Analogy: a stack of trays in a canteen. Each tray rests on the one below; the top tray (web) hands things to the middle tray (service), which hands them to the bottom tray (repository). Nothing stops the middle tray from being glued to the bottom one.

Answer: layered code depends downward: `web` calls `service`, `service` calls `repository`, and the passive `model` is visible to all. In `variants/layered`, `TransferService` is annotated `@Service` and `@Transactional`, and it holds the transfer rules while using the CONCRETE classes `AccountRepository`, `TransferRepository` and `LedgerRepository` (no interfaces), which use `JdbcClient`. So the business layer imports Spring and sits on JDBC: it cannot even be constructed without a `JdbcClient`. The ArchUnit rules keep the arrows pointing down and keep `model` free of Spring, and nothing forbids the service layer from importing the framework. That absence is the finding: the Compare tool's `inner_spring_imports` is PREDICTED to be 10 for layered and 0 for the other three.

Follow-up and trap: "So layered is wrong?" See Q-35. Trap: calling layering itself the problem; the weakness is the missing inner circle, not the layers.

Evidence: `TransferService`, `AccountRepository`, `layered ArchitectureRules.layeredDependenciesPointDownward`, `modelMustNotDependOnSpring`, ADR-003, [04-CONCEPTS.md](04-CONCEPTS.md).

### Q-03 What is clean architecture, in one picture?

Analogy: an onion of rules for a school. The headmaster's rules (entities) are in the centre and never mention the canteen or the bus; the timetable (use cases) knows the rules; the doors and buses (adapters) know the timetable; the building contractor (framework) knows everything and nobody knows him.

Answer: concentric circles: `entity` (pure Java: `Account`, `TransferRules`, `RequestFingerprint`, the domain exceptions), `usecase` (`TransferMoney` input boundary, `TransferMoneyInteractor`, the gateway interfaces `AccountGateway`, `TransferGateway`, `LedgerGateway`, `TransactionBoundary`, the `FaultPoint` seam, and the output boundary `TransferOutputBoundary`), `adapter` (`adapter.web`, `adapter.persistence.jdbc`, `adapter.persistence.memory`) and `framework` (`WiringConfig`, `SpringTransactionBoundary`, `LabController`, `StartupChecks`). The dependency rule: source code dependencies point inward only. The interactor knows the entities and the gateway INTERFACES; the adapters implement those interfaces; the framework ring wires everything.

Follow-up and trap: "Where does the transaction live?" The interactor decides the scope through the `TransactionBoundary` port; the implementation lives in the outer ring (Q-18). Trap: drawing the circles but allowing the use case to import `JdbcClient`.

Evidence: `usecase/TransferMoneyInteractor.java`, clean `ArchitectureRules` R1 to R6, ADR-004.

### Q-04 What is hexagonal architecture (ports and adapters)?

Analogy: a laptop with sockets. The laptop (core) offers a few standard sockets (ports); anything that fits a socket (a mouse, a monitor, a memory stick) is an adapter, and the laptop does not care which brand plugs in.

Answer: the core (domain plus application services) is isolated. Driving adapters (the web controllers in `adapter.in.web`) call INPUT ports (`TransferMoneyUseCase`, `QueryAccountsUseCase`, `QueryTransferUseCase`, `AuditUseCase`); driven adapters (`adapter.out.persistence.jdbc`, `adapter.out.persistence.memory`, `adapter.out.fault`) implement OUTPUT ports (`LoadAccountsPort`, `SaveAccountsPort`, `TransferStorePort`, `LedgerPort`, `FaultPort`). `TransferMoneyService` is a plain class with no annotation; the composition root (`bootstrap`) creates it and wraps it in a transaction decorator.

Follow-up and trap: "Is a port just an interface?" It is an interface OWNED by the core and shaped by the core's needs, not by the technology. Trap: an output port that mirrors a table or a JDBC call.

Evidence: `application/port/in`, `application/port/out`, `application/service/TransferMoneyService.java`, hexagonal `ArchitectureRules` R4 and R5, ADR-005.

### Q-05 What is onion architecture, and how does it differ from clean?

Analogy: a peeled onion again, but this one has labelled skins: the core fruit (model), the thin skin around it that describes how fruit is kept (repository interfaces and domain services), the outer skins that run errands (application services), and the paper bag (infrastructure).

Answer: `core.model` (`Account`, `Transfer`, `LedgerEntry`, exceptions) in the centre; `core.repository` (interfaces `AccountRepository`, `TransferRepository`, `LedgerRepository`, `UnitOfWork`, `FaultPoint`) and `core.service` (`TransferDomainService`, `IdempotencyHasher`) around it; `application` (`TransferApplicationService`, DTO records, `ApplicationException`) next; `infrastructure.web`, `infrastructure.persistence.jdbc`, `infrastructure.persistence.memory`, `infrastructure.config` outermost. The distinguishing feature is that the repository interfaces and the `UnitOfWork` are part of the DOMAIN ring (the domain owns how it is stored and in what unit of work), while in clean they are use-case-ring gateways. The ArchUnit rule `Architectures.onionArchitecture()` states the rings directly.

Follow-up and trap: "Is it just clean with different names?" The dependency direction is the same; the emphasis and the placement of the repository and transaction contracts differ. Trap: listing differences that do not exist (both keep the framework outside).

Evidence: `core/repository/UnitOfWork.java`, `application/TransferApplicationService.java`, onion `ArchitectureRules.onionRings`, ADR-006.

### Q-06 State the dependency rule in one sentence and show where it is checked.

Analogy: water only flows downhill. Rules may know about nothing outside themselves; the outer rings may look inward, never the other way.

Answer: source code dependencies point inward only: an inner ring never imports a class of an outer ring. In clean it is rule R1 (entity depends only on `java..` and itself) and R2 (usecase depends only on entity, itself and `java..`), plus R6 (no Spring, Jakarta or `java.sql` in the two inner rings). Hexagonal states R1 to R3 for domain and application, onion states `innerRingsAreFrameworkFree` and `modelIsSelfContained`. Each rule is a method of `ArchitectureRules` that an `ArchitectureTest` runs against the production classes.

Follow-up and trap: "Can an inner ring use an outer ring at all?" Yes, through an interface it OWNS and an outer ring implements (Q-24). Trap: saying "inner never calls outer"; at run time it does, through the interface.

Evidence: clean `ArchitectureRules.entityDependsOnlyOnJava`, `usecaseDependsOnlyOnEntityAndJava`, `innerRingsHaveNoFrameworkImports`; `ArchitectureTest`.

### Q-07 What is a port and what is an adapter? Give the example from the code.

Analogy: a wall socket (port) and a plug (adapter). The socket shape is decided by the house; the plug is made by whoever sells the lamp.

Answer: a port is an interface that the inner code owns and calls; an adapter is a class in an outer ring that implements it. In clean, `AccountGateway` (in `usecase`) has two implementations: `JdbcAccountGateway` (SQL through `JdbcClient`, `SELECT ... WHERE id IN (:a, :b) ORDER BY id COLLATE "C" FOR UPDATE`) and `MemoryAccountGateway` (maps under the global lock). `TransferMoneyInteractor` calls `lockForUpdate` and never learns which one answered. The property `pocketbank.persistence` picks one at start.

Follow-up and trap: "Why two implementations of the same interface?" The memory adapter makes the lab runnable without a database and proves the interface is honest. Trap: an interface with one implementation and no second user is not yet evidence of a good port.

Evidence: `usecase/AccountGateway.java`, `adapter/persistence/jdbc/JdbcAccountGateway.java`, `adapter/persistence/memory/MemoryAccountGateway.java`, `WiringConfig`.

### Q-08 What is a transaction, and where does the layered variant begin one?

Analogy: a bank counter with a glass cage. You hand in two envelopes (debit and credit); the clerk either processes both or throws both away; nobody sees one done.

Answer: a transaction makes several changes all-or-nothing. In layered the boundary is the annotation `@Transactional` on `TransferService.transfer`: Spring wraps the service in a proxy that begins a transaction, runs the method, commits when it returns and rolls back when a `RuntimeException` leaves it. The `/lab/info` text says "declarative @Transactional on the service layer". The rule and the framework annotation sit in the same class.

Follow-up and trap: "What if the method calls another `@Transactional` method of the same class?" Self-invocation bypasses the proxy (Q-38). Trap: forgetting that a checked exception does not roll back by default.

Evidence: `service/TransferService.java`, layered `TransferServiceJdbcAdapterTest.transferServiceIsADeclarativeTransactionProxy`, ADR-007.

### Q-09 What is a rollback, and what are the two failure points?

Analogy: a game with an undo button. You can press it at any move; the board goes back to exactly how it was before your turn.

Answer: the lab can inject a failure inside a transfer through the framework-free `FaultPoint` seam: `AFTER_DEBIT` throws after the debit side was applied and before the credit side; `AFTER_CREDIT` throws after both sides and both ledger entries were applied, before the commit. The transfer answers 500 `transfer_failed` and NOTHING is persisted: balances, the transfer row, the ledger lines and the idempotency key are all rolled back, so a retry with the same key after `NONE` succeeds with 201. With jdbc the database rolls back; with the memory adapters the store restores a snapshot (Q-40).

Follow-up and trap: "Why a seam instead of a mock that throws?" The seam is production code that a lab bean implements in the outer ring, so the same code path runs in all four variants (ADR-011). Trap: believing the failure is simulated at the HTTP layer.

Evidence: `FaultPoint`, `FailurePoint`, `LabFaultPoint`, contract `failureAfterDebitRollsEverythingBack` and `failureAfterCreditRollsEverythingBack`, S06-02.

### Q-10 Why test the domain without Spring?

Analogy: testing a recipe by tasting the sauce in the pot instead of opening the whole restaurant, hiring waiters and waiting for guests.

Answer: a test that needs no container starts in milliseconds, has no moving parts, and fails only when the rule is wrong. In clean, `TransferMoneyInteractorPlainTest` drives the interactor with in-memory fakes (`FakeBank`, `RecordingTransferOutput`, `ScriptedFaultPoint`) and checks the whole order of checks, replay, reuse, rollback and the race handling (29 declared methods by this author's count) with no `org.springframework` import. Layered cannot do this for `TransferService`, because it cannot be built without a `JdbcClient`; its rules are reached through the contract suite and database tests (Q-27). Scenario S06-09 runs only the `*PlainTest` classes and reads the Compare tool's `tests_plain`.

Follow-up and trap: "Does that mean Spring tests are bad?" No: they test wiring and HTTP, which plain tests cannot. Trap: counting a test as plain when its class imports Spring.

Evidence: `TransferMoneyInteractorPlainTest`, `FakeBank`, S06-09, [11-PERFORMANCE.md](11-PERFORMANCE.md) section 6.

### Q-11 What is an idempotency key?

Analogy: a numbered ticket at a bakery. Hold up ticket 42 twice and you still get one loaf.

Answer: the client sends the header `Idempotency-Key` (`^[A-Za-z0-9._-]{8,64}$`) with each transfer. The first request with a key executes and stores the transfer with the SHA-256 fingerprint of its `from|to|amount`. A repeat with the same key and the same request is a replay: HTTP 200, the SAME stored body, header `Idempotent-Replay: true`, no money moved. It protects against double clicks, lost responses and client retries. The four variants implement it in four places (`IdempotencyHasher` in layered and onion, `RequestFingerprint` in clean, `TransferPolicy.requestHash` in hexagonal) and answer identically.

Follow-up and trap: "Is the key enough?" Not for security (Q-46): keys are global, unscoped and never expire (17 section 8 item 4). Trap: a key that is not tied to the request content; here a key reused with different content is refused.

Evidence: `IdempotencyHasher`, `RequestFingerprint`, contract `replayAnswers200WithTheStoredBodyAndMovesNoMoney`, S06-03, ADR-012.

### Q-12 What is the difference between a replay and a reuse?

Analogy: asking for ticket 42's loaf again (same order: here is the loaf you already got) against showing ticket 42 and asking for a cake (this ticket was for a loaf: no).

Answer: replay: same key AND same request fingerprint (same `fromAccount`, `toAccount`, `amountMinor`): 200 with the stored body and `Idempotent-Replay: true`, nothing moves. Reuse: same key but a DIFFERENT request (another amount, swapped accounts): 422 `idempotency_key_reused`, nothing moves. The fingerprint is computed from the values, not from the JSON text, so field order and white space do not matter. A request that failed validation or a business rule stored no key, so the key stays free.

Follow-up and trap: "What is the status of a replay of a transfer that would now fail for funds?" Still 200: the replay is decided before the funds check (`replayWinsOverInsufficientFundsOfTheLaterState`). Trap: answering 422 because the balance is now too low.

Evidence: contract `keyReusedWithAnotherRequestAnswers422`, `replayIsDecidedByTheRequestNotByItsText`, `replayWinsOverInsufficientFundsOfTheLaterState`, S06-03.

### Q-13 What is ArchUnit and how is it used here?

Analogy: a building inspector who reads the blueprints. They do not watch people walk through the house; they check that no door leads where the plan says it must not.

Answer: ArchUnit is a library that imports compiled classes and lets you assert rules on their static dependencies, as ordinary JUnit tests. Here only the core library `com.tngtech.archunit:archunit:1.4.1` is used (not `archunit-junit5`; the rules are called from plain JUnit). Each variant has an `ArchitectureRules` helper with the rules as static methods and an `ArchitectureTest` that runs them over the PRODUCTION classes (`ImportOption.DoNotIncludeTests`). The API names are UNVERIFIED until C-02 has run.

Follow-up and trap: "Is that a fitness function?" Yes: an automated check that the architecture still has the property you chose. Trap: believing it checks behaviour; it checks static class-file dependencies only (Q-44).

Evidence: `ArchitectureRules`, `ArchitectureTest`, ADR-009, S06-08.

### Q-14 What does a violation probe prove?

Analogy: a smoke alarm needs a test button. If you never press it you do not know it can ring.

Answer: a rule that never fails might be broken, or checking nothing. A probe is a deliberately violating class that lives ONLY in the test sources (for example `usecase/probe/adapterdep/UsecaseDependsOnAdapterProbe`), and `ArchitectureViolationProbeTest` imports it and asserts that the rule REPORTS a violation. So every rule is shown to be able to fail. Counts (review recount, none executed): hexagonal 15 probe tests, clean 15, onion 6, layered 5. The production tests exclude test classes, so the probes never fail the real rules.

Follow-up and trap: "What if the rule imports nothing?" ArchUnit behaviour on an empty selection is UNVERIFIED (C-02); the layered and onion rules use optional layers so a partial import does not fail for emptiness. Trap: a probe that does not import the class that is accessed (Q-33).

Evidence: `ArchitectureViolationProbeTest`, `variants/clean/src/test/java/com/senior/pocketbank/usecase/probe/`, S06-08.

### Q-15 What is the shared black-box contract suite, and why black-box?

Analogy: a driving test examiner who only sits in the passenger seat. They do not care what engine is under the bonnet; they check that the car stops, turns and obeys signs.

Answer: `ContractSuite` is a JUnit class that talks HTTP to a base URL and knows nothing of the application's classes. It declares 48 tests: the fixture, ids, the standard transfer, replay and reuse, the strict JSON cases, the order of checks, the error body shape, the 404 and 405 answers, the audit, the two rollbacks and the lab endpoints. Each variant has a `VariantContractTest` (`@SpringBootTest(webEnvironment = RANDOM_PORT)` with `pocketbank.persistence=memory` and `pocketbank.lab.enabled=true`) that extends it and supplies the URL and the expected variant name; layered runs it only when `PB_DB_PASSWORD` is set and a database answers. Black-box means a style cannot be rewarded for implementation detail: only behaviour counts.

Follow-up and trap: "What does it not test?" Message texts, the `Location` header of layered, other framework 4xx codes (17 section 8 items 6 and 20). Trap: saying all behaviour is identical because the suite passes.

Evidence: `contract/src/test/java/com/senior/pocketbank/contract/ContractSuite.java`, `VariantContractTest` in each variant, ADR-010.

### Q-16 Is clean architecture faster than layered?

Analogy: arranging your school bag differently does not change how far you walk to school. It changes how quickly you find your pencil.

Answer: nothing here supports a throughput claim and the project refuses to make one. The four variants share the lock order, the SQL shape, the strict JSON reader, the web stack and the data model, so the critical path of a transfer (HTTP and JSON in microseconds to a millisecond, about eight or nine statements on jdbc, a commit flush) is the same; the style only rearranges nanosecond-scale calls (interface hops, record copies, a decorator) on a millisecond-scale path. PREDICTED: the four variants show per-request times within noise of one another, and the persistence mode (memory against jdbc) shows a large difference. Where the styles differ is the feedback loop: plain tests of the transfer rules run in about the time Maven needs, layered's need a Spring context and a database. All of this is a prediction until [11-PERFORMANCE.md](11-PERFORMANCE.md) section 9 has run.

Follow-up and trap: "Then why choose one?" For change cost, coupling and test speed, named as criteria. Trap: inventing a percentage.

Evidence: [11-PERFORMANCE.md](11-PERFORMANCE.md) sections 4 to 6, `tools/Compare.java`.

### Worked example B1: a double click on Pay (basic)

ILLUSTRATIVE numbers from the fixture. `ACC-A` "Asha Rao" and `ACC-B` "Bala Iyer" each start with 100000 minor units (INR 1,000.00). The app sends `POST /api/v1/transfers` with `Idempotency-Key: pay-asha-0001` and `{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":10000}` (INR 100.00).

1. First click: the variant stores the transfer `TRF-000001`, the balances become 90000 and 110000, the answer is 201 with `status` COMPLETED, `fromBalanceMinor` 90000, `toBalanceMinor` 110000.
2. Second click, same key and body, 300 ms later: the key lookup finds `TRF-000001`, the fingerprints match, the answer is 200 with the SAME body and `Idempotent-Replay: true`. Balances stay 90000 and 110000; the audit shows 1 transfer and 2 ledger entries; the total is 200000.
3. A bug in the app sends the same key with amount 20000: 422 `idempotency_key_reused`, balances unchanged.

What to say: one key is one transfer; the replay returns the stored answer, not a recomputed one; a different request with the same key is refused.

### Worked example B2: an injected failure after the debit (basic)

Arm the failure: `POST /lab/failure?at=AFTER_DEBIT` answers 200 `{"failureAt":"AFTER_DEBIT"}`. Send the standard transfer with key `pay-asha-0002`.

1. Inside the unit: validation passes, the account rows are locked, `ACC-A` is updated to 90000 (the debit side applied), then `faultPoint.reach(AFTER_DEBIT)` throws.
2. The unit rolls back (database rollback, or snapshot restore on memory). The answer is 500 `transfer_failed`; the body shows no exception class.
3. `GET /accounts` shows 100000 and 100000, `GET /audit/summary` shows `transfers` 0, `ledgerEntries` 0, `balanced` true.
4. `POST /lab/failure?at=NONE`, retry with the SAME key `pay-asha-0002`: 201, balances 90000 and 110000. The failed attempt stored no key.

What to say: atomicity means the half-done debit never becomes visible, and a failed attempt must not burn the key.

### Worked example B3: reading the Compare table (basic)

The reviewers' PREDICTED values (UNVERIFIED until `bash scripts/compare.sh` has run): `inner_spring_imports` layered 10, clean 0, hexagonal 0, onion 0; `inner_files` layered 26, clean 40, hexagonal 25, onion 38.

1. Reading `inner_spring_imports`: layered's inner rings (`service` and `model`) are PREDICTED to import Spring in ten places (the tool reports the count, not the reason: start with `org.springframework.stereotype.Service` and `org.springframework.transaction.annotation.Transactional` in `TransferService` and look at the other service classes); the others have none, which their ArchUnit rules also enforce.
2. Reading `inner_files`: clean and onion have more inner files because they split the use case into more small types (boundaries, requests, responses, gateways); that is more to read, not more behaviour.
3. What the table does NOT say: which is better. A smaller `inner_files` is not "simpler" and `inner_spring_imports` 0 is not "faster"; they measure coupling and size, and the tool counts text and import lines only (17 section 8 item 14).

What to say: state the metric, state what it measures, state what it cannot measure.

## Part I - Intermediate questions

### Q-17 Compare the four package maps side by side.

Analogy: four houses with the same rooms but different floor plans. In one the kitchen opens straight into the garage; in another a hallway of doors separates every room.

Answer: all share the root package `com.senior.pocketbank` with `PocketBankApplication` as the only root class. Layered: `web`, `service`, `repository`, `model`, `config`. Clean: `entity`, `usecase`, `adapter.web`, `adapter.persistence.jdbc`, `adapter.persistence.memory`, `framework.config`. Hexagonal: `domain`, `application.port.in`, `application.port.out`, `application.service`, `adapter.in.web`, `adapter.out.persistence.jdbc`, `adapter.out.persistence.memory`, `adapter.out.fault`, `bootstrap`. Onion: `core.model`, `core.repository`, `core.service`, `application`, `infrastructure.web`, `infrastructure.persistence.jdbc`, `infrastructure.persistence.memory`, `infrastructure.config`. Main file counts by this author's `find` (the Compare tool's `main_files` is the one to cite once run): layered 46, clean 73, hexagonal 59, onion 69.

Follow-up and trap: "Where is the composition root in each?" Layered `config` (`AppConfig`, annotations do most of the wiring), clean `framework.config.WiringConfig`, hexagonal `bootstrap.UseCaseConfig` and `PersistenceConfig`, onion `infrastructure.config.AppConfig`. Trap: reading "more packages" as "better separated": packages separate only when a rule (ArchUnit) enforces the arrows between them.

Evidence: the four source trees, [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md), `tools/Compare.java`.

### Q-18 Where does each variant put the transaction?

Analogy: who holds the rope of the safety net. In one circus the trapeze artist's own act includes the net; in another the stage manager hangs it; in a third the ringmaster's office owns the key to the net; in the fourth the artist asks the house crew for a net.

Answer: the four exact `/lab/info` texts: layered "declarative @Transactional on the service layer" (a framework annotation inside the business layer); clean "use case calls the TransactionBoundary port (owned by the use-case ring)" (the interactor decides the scope, `SpringTransactionBoundary` in the framework ring does it); hexagonal "decorator on the input port, applied in the composition root" (`TransactionalTransferUseCase` wraps the plain `TransferMoneyService`; the core has no transaction port at all); onion "application service uses the UnitOfWork interface owned by the domain ring" (`TransferApplicationService` calls `unitOfWork.inTransaction`). The Compare tool's `transactional_sites` should show layered with the annotation in the service package (`<uses>:<file>;<file>`) and the others only in the outer ring (`SpringTransactionBoundary`, `SpringTransactionExecutor`, `SpringUnitOfWork`).

Follow-up and trap: "Which is best?" Each moves a different trade-off: the annotation is least code and ties the rule to the transaction manager; the port keeps the rule framework-free and lets the use case choose the scope; the decorator keeps the core ignorant of transactions entirely and hides retry policy in the root; the unit of work makes the scope a domain concept. Trap: calling the annotation "wrong": it is a legitimate choice that costs testability.

Evidence: `/lab/info` (S06-10), `TransferService`, `TransactionBoundary`, `TransactionalTransferUseCase`, `UnitOfWork`, ADR-007.

### Q-19 Why can layered not run on the memory adapter?

Analogy: a fridge built into the wall. It only works with the plumbing that was built for it; you cannot carry it to a picnic.

Answer: the layered service has no memory adapter by design (ADR-003): its rollback is the JDBC transaction that `@Transactional` opens through the datasource's transaction manager, and its repositories are concrete classes over `JdbcClient`. A memory store would need a different rollback mechanism (a snapshot) and an interface to swap behind, neither of which exists. So `StartupChecks` refuses `pocketbank.persistence=memory` with a clear message, `scripts/start.sh` refuses `--variant layered --persistence memory`, and the contract suite for layered runs only when `PB_DB_PASSWORD` is set and a database answers on 127.0.0.1:20605. Consequence: S06-01 to S06-07 and S06-10 need PostgreSQL because of layered (17 section 8 item 23).

Follow-up and trap: "Is that a bug?" It is the finding (item 3): the cost of having no inner circle. Trap: proposing to "just add a memory repository": that requires interfaces and moves the code toward the other variants, which is exactly the lesson.

Evidence: layered `StartupChecks` (`memoryPersistenceIsRefusedWithAClearMessage`), `scripts/start.sh`, S06-06, ADR-003, ADR-007.

### Q-20 What are the output boundary and the presenter in the clean variant?

Analogy: a waiter who does not carry the dish to the table but hands it to a runner who knows the table's language. The kitchen (use case) never learns whether the guest is French or Japanese.

Answer: `TransferMoney.execute(TransferRequest, TransferOutputBoundary)` returns void: the interactor reports the outcome by calling `presentSuccess`, `presentReplay` or `presentFailure` on the output boundary, an interface OWNED by the use-case ring. The web adapter's `TransferPresenter implements TransferOutputBoundary` turns each call into a `WebReply` (status, JSON body, replay flag) that the controller returns. The use case therefore never sees HTTP status codes, JSON or headers; the failure kinds are classified by the ring's own `FailureKind`, which the adapter maps to statuses (`ApiErrors`). The brief wording was `TransferResponse execute(TransferRequest)`; the code takes the boundary per call instead (17 section 8 item 16, ADR-004).

Follow-up and trap: "Why per call and not a field?" A presenter field would be shared across requests and not thread safe; a fresh presenter per request is safe. Trap: a presenter that contains business logic.

Evidence: `usecase/TransferOutputBoundary.java`, `adapter/web/TransferPresenter.java`, `TransferPresenterPlainTest`, `RecordingTransferOutput`, ADR-004.

### Q-21 What is a decorator on the input port, and what does it buy?

Analogy: a gift wrapper at the shop door. The gift inside (the use case) does not know it will be wrapped; the shop decides to wrap at the exit.

Answer: `TransactionalTransferUseCase implements TransferMoneyUseCase` holds the plain `TransferMoneyService` and a `TransactionExecutor`; its `transfer` runs `delegate.transfer(command)` inside `executor.inTransaction(...)`. `UseCaseConfig` (the composition root, `bootstrap`) builds the plain service and wraps it, so the controller calls the decorated port and cannot tell. The core has no annotation and no transaction port; `SpringTransactionExecutor` (a `TransactionTemplate`, 10-second timeout) or `MemoryTransactionExecutor` (snapshot) does the work. The decorator also owns one policy: when an adapter reports `IdempotencyRaceException`, the failed transaction is already rolled back, and the decorator runs the use case ONCE more in a new transaction, which finds the stored transfer. `TransactionalDecoratorPlainTest` proves this with a counting executor (the delegate runs inside exactly one transaction, a failure is rethrown and not retried, a race is retried once, a second race is not retried again).

Follow-up and trap: "What cannot a decorator do?" See Q-41. Trap: forgetting that the retry policy now lives outside the core and must be tested there.

Evidence: `bootstrap/TransactionalTransferUseCase.java`, `bootstrap/UseCaseConfig.java`, `TransactionalDecoratorPlainTest`, ADR-005, ADR-007.

### Q-22 What does it mean that the unit of work is owned by the domain ring?

Analogy: a restaurant's recipe card says "bake, then rest" because baking is part of the recipe. Whether the oven is gas or electric is the building's business.

Answer: in onion, `UnitOfWork` (`<T> T inTransaction(Supplier<T>)` plus a read-only variant) is declared in `core.repository`, the domain ring, next to the repository interfaces. `TransferApplicationService` calls `unitOfWork.inTransaction(() -> applyOrReplay(...))` around the whole use case; `SpringUnitOfWork` (a `TransactionTemplate`, in `infrastructure.config`) and `MemoryUnitOfWork` (in `infrastructure.persistence.memory`) implement it. The inner rings never see Spring. The point is conceptual: "this operation is atomic" is a statement about the domain, so the contract for it is part of the domain's vocabulary; the mechanism is not.

Follow-up and trap: "How is that different from clean's `TransactionBoundary`?" Mechanically almost the same; the difference is which ring owns the interface (domain in onion, use case in clean). Trap: pretending the difference changes behaviour.

Evidence: `core/repository/UnitOfWork.java`, `infrastructure/config/SpringUnitOfWork.java`, `MemoryUnitOfWorkAdapterTest` (`anExceptionRestoresAccountsTransfersLedgerAndSequence`, `nestedUnitsOfWorkAreRefusedAndLeaveTheStateConsistent`), ADR-006.

### Q-23 What is the difference between driving and driven adapters, and how is it enforced?

Analogy: the people who press the lift button (driving) and the lift motor that obeys (driven). Buttons call the lift; the lift never presses buttons.

Answer: driving (primary) adapters start the interaction and call an input port: `adapter.in.web` controllers. Driven (secondary) adapters are called by the core through an output port: `adapter.out.persistence.*`, `adapter.out.fault`. Hexagonal rule R4: `adapter.in` may not depend on `application.port.out`, `application.service`, `adapter.out` or `bootstrap`; R5: `adapter.out` depends only on `java..`, `javax..`, Spring libraries, `domain`, `application.port.out` and itself; R6a and R6b: jdbc and memory adapters do not know each other; R7 and R8: the fault adapter and the persistence adapters do not know each other or `bootstrap`; R9: only `bootstrap` depends on `bootstrap`. Probe tests prove each rule can fail (`r4WebToServiceIsReported`, `r6aJdbcToMemoryIsReported`, and so on).

Follow-up and trap: "Why may a controller not use `application.service`?" Because then it would be bound to one implementation instead of the port. Trap: a controller that imports the decorator class directly.

Evidence: hexagonal `ArchitectureRules.inputAdaptersUseOnlyInputPorts`, `outputAdaptersDependOnlyOnOutputPortsAndDomain`, `ArchitectureViolationProbeTest`, ADR-005.

### Q-24 Why is dependency inversion not the same as dependency injection?

Analogy: injection is who brings the plug to the wall; inversion is who designed the socket shape. You can inject a plug into a socket that was designed around the plug's maker, and nothing was inverted.

Answer: injection is a mechanism (a constructor receives its collaborators). Inversion is about OWNERSHIP of the abstraction: the high-level code (the use case) owns the interface and the low-level code (an adapter) implements it, so the source-code arrow points from the low-level class to the high-level one. In layered, Spring injects the concrete `AccountRepository` into `TransferService`: injection without inversion (the service depends on the repository's class, so it cannot be built without a `JdbcClient`). In clean, `AccountGateway` lives in `usecase` and `JdbcAccountGateway` in `adapter.persistence.jdbc` imports it: the arrow is inverted. The ArchUnit rule R2 (usecase depends only on entity, usecase and `java..`) makes the inversion checkable.

Follow-up and trap: "Does an interface next to its only implementation count?" No: if the interface sits in the adapter's package and mirrors its methods, nothing is inverted. Trap: saying "we use Spring so we have DIP".

Evidence: `TransferService` constructor (concrete repositories), `usecase/AccountGateway.java`, `JdbcAccountGateway`, clean `ArchitectureRules` R2.

### Q-25 What is the composition root and why does it break the rule on purpose?

Analogy: the electrician's cupboard. Every wire in the house meets there and the electrician knows all of them; the rest of the house knows nobody.

Answer: the composition root is the one place that knows both the inner rings and the concrete adapters and creates the objects: clean `WiringConfig` (`@Bean` methods creating `TransferMoneyInteractor` and the gateway set chosen by `@ConditionalOnProperty`), hexagonal `UseCaseConfig` and `PersistenceConfig`, onion `AppConfig`. It is in the outermost ring, and clean's rule R5 says nothing outside `framework` and the root application class may depend on `framework`, so the root knows everyone and nobody knows it. Those beans are `@DependsOn("startupChecks")` so a bad configuration is refused with a clear message before a lower-level error.

Follow-up and trap: "Where is it in layered?" Mostly nowhere: component scan and annotations (`@Service`, `@Repository`) do the wiring, and `AppConfig` holds a few beans. Trap: putting `new JdbcAccountGateway(...)` inside a use case "just once".

Evidence: `framework/config/WiringConfig.java`, `bootstrap/UseCaseConfig.java`, `infrastructure/config/AppConfig.java`, clean `ArchitectureRules.frameworkIsReferencedOnlyFromFrameworkAndRoot`.

### Q-26 How is persistence swapped by one property, and what proves nothing inside changed?

Analogy: the same phone, two chargers. You change the charger; the phone is untouched.

Answer: `pocketbank.persistence` is `memory` (default) or `jdbc`. In clean the wiring class has two nested `@Configuration` classes, `MemoryPersistence` and `JdbcPersistence`, each `@ConditionalOnProperty` on that property and each registering the five beans (`AccountGateway`, `TransferGateway`, `LedgerGateway`, `FixtureGateway`, `TransactionBoundary`); hexagonal and onion do the same with their ports and repositories. Neither `entity` nor `usecase` (or the matching inner rings of the other two) changes: the same `TransferMoneyInteractor` class runs on both. Evidence: the ArchUnit rules (the jdbc and memory adapters do not know each other, and the inner rings have no framework import) and the shared contract suite, which passes on memory and, for PostgreSQL, in S06-05 and S06-06 (check C-15, UNVERIFIED until run). Layered refuses `memory` (Q-19).

Follow-up and trap: "Do the two adapters behave identically?" Not in everything: a rolled-back transfer leaves a gap in jdbc ids (a sequence is not transactional) while the memory snapshot gives the number back (17 section 8 item 18), and the contract never asserts the next id after a rollback. Trap: claiming that the swap proves equivalence of all behaviour.

Evidence: `WiringConfig.MemoryPersistence`, `WiringConfig.JdbcPersistence`, S06-06, C-15, ADR-008.

### Q-27 What do the plain tests prove, and what does the contract suite prove?

Analogy: checking each wire with a meter (plain) against switching on the lights in the finished house (contract).

Answer: plain tests prove the RULES in isolation: order of checks, replay and reuse, rollback through fakes, boundary values, the race answers, the decorator's single transaction. They run with no Spring and no database. The contract suite proves BEHAVIOUR at the HTTP edge of a running application: status codes, error codes and bodies, field order, strict JSON, the lab endpoints, rollback of real balances, the audit. Neither alone is enough: the plain tests cannot see wiring mistakes (a missing bean, a wrong property), and the contract cannot say WHERE a rule is violated. Layered's plain set (57 methods in 8 classes by the recount) covers only helpers (hasher, readers, validators, `StartupChecks`, properties), because `TransferService` cannot be built without a `JdbcClient`; its transfer rules are tested through the contract and database tests (`TransferServiceJdbcAdapterTest`, 14 methods).

Follow-up and trap: "What about the memory adapter tests?" They test adapter behaviour (rollback, ordering, locks) without a database. Trap: calling the contract suite a unit test because it runs inside JUnit.

Evidence: `TransferMoneyInteractorPlainTest`, `TransferMoneyServicePlainTest`, `TransferApplicationServicePlainTest`, `VariantContractTest`, [10-TESTING.md](10-TESTING.md).

### Q-28 Why fakes and no mocks?

Analogy: a toy cash register that really adds up (fake) against an actor who says "total: five" because the script says so (mock).

Answer: no variant depends on Mockito (a grep of the four poms finds none). The plain tests use hand-written fakes that implement the same interfaces as the real adapters and keep real state: clean `FakeBank` (a complete in-memory bank that implements the four gateways and the `TransactionBoundary` over one state and restores a snapshot when the work throws, written independently of the production memory adapter on purpose), `RecordingTransferOutput` (records which presenter method was called), `ScriptedFaultPoint`; hexagonal `FakePorts`; onion `FakeWorld`. A fake can be asserted on its STATE (the ledger has one debit and one credit with balances after), where a mock asserts on calls and breaks when the implementation changes order. Fakes also double as executable documentation of the port: if the fake is hard to write, the port is too big.

Follow-up and trap: "Is a fake not just another thing to maintain?" Yes, and it is shared by every test of the ring; the memory adapters in the main sources serve the same purpose for the application. Trap: a fake that is more clever than the real adapter and hides a bug.

Evidence: `usecase/FakeBank.java`, `usecase/RecordingTransferOutput.java`, `application/FakePorts.java`, `support/FakeWorld.java`.

### Q-29 What is the order of checks, and why does the contract fix it?

Analogy: airport security: passport first, then the bag, then the gate. If every officer chose their own order, the same traveller would get different answers on different days.

Answer: for `POST /transfers`, identically in all variants: media type (415), JSON shape (400 `invalid_request`), header `Idempotency-Key` present (400 `idempotency_key_required`) then valid (400 `invalid_idempotency_key`), amount range (422 `invalid_amount`), same account (422 `same_account`), then INSIDE the transaction: the idempotency lookup (replay or reuse), the source account then the destination (404 `account_not_found`), funds (422 `insufficient_funds`), apply. A malformed body is judged BEFORE the header, so a request with both a bad key and a bad body answers `invalid_request`. A request with several faults must answer the same in all four, or a client could tell the architectures apart. Each variant puts the checks in a different place (layered: the controller checks the key, `TransferService.validate` the amount; clean: `TransferRules` in the entity ring; hexagonal: `TransferPolicy`; onion: `TransferDomainService` plus the application service's key check), and the contract and the plain tests (`checksRunInTheDocumentedOrder` in the contract, `checksRunInTheContractOrder` in the clean and hexagonal plain tests) hold them together.

Follow-up and trap: "Why is the idempotency lookup inside the transaction?" Q-30. Trap: validating the key after touching the database.

Evidence: contract `checksRunInTheDocumentedOrder`, `malformedBodyIsJudgedBeforeTheIdempotencyKey`, `TransferRules`, `TransferPolicy`, `TransferDomainService`.

### Q-30 Why look the key up a second time after taking the locks?

Analogy: two people queue for the last cake slice with the same ticket. The first takes it. The second, on reaching the counter, must check the ticket log again before saying "sold out", or they would complain about the missing cake instead of being handed the same slice receipt.

Answer: hexagonal `TransferMoneyService.transfer` calls `earlierResult(key, hash)`, then `loadAccounts.loadPairForUpdate`, then `earlierResult` AGAIN; layered, onion and clean do the same effect (clean locks first, so its single lookup is already under the locks). Reason: under READ COMMITTED, a duplicate that waited for the row locks may find, when it gets them, that a request with the same key committed meanwhile and even spent the whole balance. Without the second look the duplicate would fail with 422 `insufficient_funds`; with it, it is a replay (200). The unique key on `transfers.idempotency_key` remains the last arbiter (a same-key request with different accounts can still race), and each variant then recovers (Q-39). Review fix: hexagonal and onion gained this re-check (17 section 8 item 24).

Follow-up and trap: "Does the memory adapter need it?" It serialises everything under one global lock, so the situation cannot arise; the re-check protects the jdbc adapters and keeps all variants honest. Trap: thinking a unique constraint alone gives the right HTTP answer.

Evidence: `TransferMoneyService.earlierResult`, `sameKeyRaceWithADrainedBalanceIsAReplayNotInsufficientFunds`, onion `aKeyCommittedWhileTheRequestWaitedForTheLocksIsStillAnsweredAsAReplay`, S06-07, ADR-012.

### Q-31 How do ordered locks prevent a deadlock?

Analogy: two people each need the red pen and the blue pen. If both always pick up red first, one waits politely; if one grabs red and the other blue, each waits for the other for ever.

Answer: a transfer touches two account rows. Locking them in the order of the transfer's direction makes `A to B` lock A then B while `B to A` locks B then A, which can deadlock. Every adapter instead locks both rows in ASCENDING account id order: jdbc runs ONE statement `SELECT ... WHERE id IN (?, ?) ORDER BY id COLLATE "C" FOR UPDATE` (`COLLATE "C"` fixes byte order independent of the database locale); memory takes one global `ReentrantLock` around the whole unit. Opposite transfers then queue instead of deadlocking. The tests: `lockForUpdateReturnsTheRowsInAscendingIdOrderWhicheverWayTheArgumentsAreGiven` (layered, database), clean's `lockForUpdateReturnsTheLowerIdFirstWhateverTheArgumentOrder` and `oppositeTransfersCannotDeadlockAndKeepTheMoney`, the twenty-parallel-opposite-transfers tests of hexagonal and onion, and scenario S06-07 (20 parallel transfers, 56 assertions, all four variants on PostgreSQL).

Follow-up and trap: "What does it cost?" Full serialisation per account pair: in the fixture there is one pair, so every transfer queues ([11-PERFORMANCE.md](11-PERFORMANCE.md) section 5.4). Trap: locking with two separate `SELECT ... FOR UPDATE` statements, which re-opens the order problem if the arguments are in different order.

Evidence: `JdbcAccountGateway.lockForUpdate`, `MemoryStore.inUnit`, S06-07, ADR-008.

### Q-32 How do you read an ArchUnit rule?

Analogy: a sentence with a subject, a verb and a reason: "Teachers (subject) must not enter the pupils' changing room (verb phrase), because privacy (reason)."

Answer: three shapes appear. (1) `noClasses().that().resideInAPackage("..entity..").should().dependOnClassesThat().resideOutsideOfPackages(ROOT + ".entity..", "java..")` is a prohibition on the SUBJECT'S dependencies (clean R1); `.as(...)` names it and `.because(...)` states the reason, which appears in the failure message. (2) `classes().that().resideInAPackage("..domain..").should().onlyDependOnClassesThat().resideInAnyPackage("java..", "..domain..")` (hexagonal R1) is an allow-list. (3) the library rules: `Architectures.layeredArchitecture().consideringAllDependencies().optionalLayer("Web").definedBy(...).whereLayer("Web").mayNotBeAccessedByAnyLayer()...` (layered) and `Architectures.onionArchitecture().domainModels("..core.model..").domainServices("..core.repository..", "..core.service..").applicationServices("..application..").adapter("web", ...)...` (onion). Patterns are written fully qualified or with `..` carefully: `..web..` would also match `org.springframework.web`, which is why layered qualifies its packages. Plus a slice rule for cycles: `slices().matching("com.senior.pocketbank.(*)..").should().beFreeOfCycles()`. All API names are UNVERIFIED for 1.4.1 (C-02).

Follow-up and trap: "Which is stronger, allow-list or prohibition?" The allow-list catches a new, unforeseen dependency; the prohibition only the named one. Trap: a package pattern that accidentally matches a library.

Evidence: clean, hexagonal, layered and onion `ArchitectureRules`, ADR-009.

### Q-33 Why must a probe import both ends of the dependency?

Analogy: to catch a car running a red light, the camera must see both the car and the light. A camera that sees only the car cannot say it crossed a line.

Answer: rules that judge the ACCESSED side, `layeredArchitecture` and `onionArchitecture`, examine only the classes that were imported: if a probe class in `web` uses `AccountRepository` but the production `AccountRepository` is not part of the import, the rule has nothing on the other side to judge. So a probe must import the violating test class AND the accessed production class. The onion probes were fixed for this in the review round (17 section 8 items 17 and 24); behaviour of ArchUnit 1.4.1 on empty layers or an empty `that()` selection is UNVERIFIED (C-02). Plain `noClasses()...dependOnClassesThat()` rules need only the violating class, because the target is matched by name.

Follow-up and trap: "How would you notice a probe that imports too little?" The probe test would pass even though it never judged anything; an assertion that the failure message names the violating class closes the gap. Trap: a green probe test as proof of a working rule.

Evidence: onion `ArchitectureViolationProbeTest` (`onionRuleReportsTheModelUsingADomainService`), the `probe` packages, 17 section 8 item 17.

### Q-34 What does the Compare tool report, and what can it not tell you?

Analogy: a tape measure and a counter of doors. It tells you how long the house is and how many doors it has; it does not tell you whether you will like living in it.

Answer: `java tools/Compare.java --variants variants [--format flat|table]` scans each variant's `src/main/java` and `src/test/java` and prints, per variant: `main_files`, `main_lines`, `main_packages`, `inner_files`, `inner_spring_imports`, `inner_jdbc_imports`, `framework_imports_total`, `transactional_sites` (one token `<uses>:<file>;<file>` or `0:none`), `ports_or_interfaces`, `test_files`, `test_methods`, `tests_with_spring`, `tests_plain`. The inner rings are layered `service` and `model`, clean `entity` and `usecase`, hexagonal `domain` and `application`, onion `core` and `application`. It counts text and import lines after stripping comments, string literals and text blocks, so the numbers are indicative (17 section 8 item 14), never writes a file and never claims a verdict. It cannot tell you change cost, readability, runtime behaviour or whether a rule is right.

Follow-up and trap: "Which value would you quote first?" `inner_spring_imports` (coupling of the inner rings to the framework) and `tests_plain` (how much can be tested without Spring), with the caveat. Trap: ranking variants by line count.

Evidence: `tools/Compare.java`, `scripts/compare.sh`, S06-09, S06-10, ADR-015.

### Worked example I1: two requests, one key, one balance (intermediate)

ILLUSTRATIVE, jdbc, READ COMMITTED. `ACC-A` has 100000. Two requests arrive within a millisecond with key `drain-0001` and the body `{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":100000}` (the maximum single amount is 100000000, so this is valid and spends the whole balance).

1. R1 and R2 both look the key up: neither finds it. R1 takes the row locks (one ordered statement); R2 blocks on them.
2. R1 debits `ACC-A` to 0, credits `ACC-B` to 200000, stores `TRF-000001` and two ledger lines, commits, releases the locks.
3. R2 gets the locks and sees `ACC-A` = 0. WITHOUT the second lookup it would check funds: 0 is below 100000, so 422 `insufficient_funds`, a wrong answer for a duplicate of a request that succeeded.
4. WITH the second lookup (layered, hexagonal, onion; clean's lookup is already under the locks) R2 finds `drain-0001`, the fingerprints are equal, and it answers 200 with the stored body and `Idempotent-Replay: true`.
5. Result: one 201, one 200, balances 0 and 200000, audit `transfers` 1, `balanced` true. Scenario S06-07 burst 2 asserts the same with ten requests (one 201 and nine 200s).

What to say: the lookup before the lock is an optimisation and the lookup after the lock is the correctness; the unique constraint is the last line of defence.

### Worked example I2: opposite transfers and the lock order (intermediate)

ILLUSTRATIVE. T1 is `ACC-A` to `ACC-B` for 1000, T2 is `ACC-B` to `ACC-A` for 1000, started together.

1. Sender-first locking (not what the code does): T1 locks A, T2 locks B, T1 asks for B and waits, T2 asks for A and waits: a deadlock. PostgreSQL detects it after `deadlock_timeout` (the default is one second: ASSUMPTION, verify on the Mac) and aborts one transaction; that request would answer 500 `transfer_failed`.
2. Ascending-id locking (what every adapter does): both statements ask for A then B in one `ORDER BY id` statement, so the second transaction simply waits for A; no cycle can form. T1 commits (A 99000, B 101000), T2 runs (A 100000, B 100000).
3. Twenty such requests, ten each way: no 5xx, 20 transfers, 40 ledger entries, `balanced` true, both balances 100000 (S06-07 burst 1, 8 assertions per variant).
4. Memory: one global lock around the whole unit, so the order never matters.

What to say: ordering the resource acquisition removes the cycle; it does not remove the waiting.

### Worked example I3: where does a new rule go, and which tests run? (intermediate)

New requirement (ILLUSTRATIVE): reject amounts above 5000000 minor units (INR 50,000.00) with 422 `invalid_amount`.

1. Layered: `TransferService.MAX_AMOUNT_MINOR` and the static `validate` (plain-testable: `TransferValidationPlainTest`); the transaction annotation is untouched.
2. Clean: `TransferRules.checkAmount` in the entity ring (`TransferRulesPlainTest`); the interactor is untouched.
3. Hexagonal: `TransferPolicy.requireAmountInRange` in the domain (`TransferPolicyPlainTest`).
4. Onion: `TransferDomainService.validateRequest` in the core (`TransferDomainServicePlainTest`).
5. Every plain test of the changed rule runs in milliseconds; the contract tests `amountOutsideOneToHundredMillionAnswers422InvalidAmount` and `amountBoundariesAreInclusive` now FAIL for every variant, which is the point: the HTTP contract is the public promise and changing it is a decision, so the change starts in the contract, then in the four rules.
6. ArchUnit stays green in every variant because the change adds no dependency.

What to say: structure decides how many files a rule change touches and how fast the verdict arrives; the contract decides whether the change is allowed at all.

## Part A - Advanced questions

### Q-35 Is the layered variant "bad"? Give the honest critique.

Analogy: a straight road is not bad; it is bad if you built it through the river bed and now cannot drive on it when it floods.

Answer: layered is the default shape of most Spring code and is a reasonable choice when the domain is thin and the framework is a given. What this variant shows are its specific costs, each measurable here: the business class (`TransferService`) imports `org.springframework.stereotype.Service` and `org.springframework.transaction.annotation.Transactional` (Compare `inner_spring_imports` PREDICTED 10 against 0 elsewhere); it depends on the concrete repository classes over `JdbcClient`, so it cannot be built without a database client (its plain tests cover only helpers: 57 of 92 own tests, none of them the transfer rules); it has no memory adapter, so the main scenarios need PostgreSQL (item 23); the retry after a unique-key race lives in the WEB layer because only code outside the proxy can start a new transaction (Q-38). Its benefits are equally real: the fewest files (46 main files against 59 to 73, by this author's count) and the least ceremony. At this size the extra rings of the other three cost more than they give (item 1). The question to ask is not "which is cleaner" but "how much does the domain logic outlive the framework and how fast must it be tested".

Follow-up and trap: "When would you pick it?" A CRUD-heavy service with simple rules, a short life or a team that knows Spring well and whose domain logic is a handful of validations. Trap: defending it with "it is simpler" without counting what you lose, or attacking it with "it is not clean" without a criterion.

Evidence: ADR-003, `TransferService`, `layered ArchitectureRules.modelMustNotDependOnSpring` (the only inner rule it can enforce), item 1, item 3, item 23.

### Q-36 Anemic or rich model: what do the four variants really have?

Analogy: a cookbook that is only a list of ingredients (anemic) against one that also knows how to combine them (rich). A list is fine until three cooks combine them three ways.

Answer: layered's `model` holds passive records (`Account`, `TransferRecord`, `LedgerEntry`, `TransferCommand`) and the rules live in `TransferService` (the debit and credit arithmetic, the funds check). Clean puts the rules in the entity ring: `TransferRules.plan(from, to, amount)` returns a `Plan` of the two updated accounts, `TransferRules.checkAmount` and `checkDistinct`, `RequestFingerprint.of`. Hexagonal keeps them in the domain as `TransferPolicy` (static: `requireAmountInRange`, `requireFunds`, `debit`, `credit`, `requestHash`). Onion has `TransferDomainService` (`validateRequest`, `plan`, `transferOf`, `debitEntry`, `creditEntry`) as a domain service next to the model. None of them is a rich object-oriented model: money is a bare `long` (17 section 8 item 11), there is no currency type, and the rules are mostly functions over small records. The honest statement: the three inner-ring variants have a place for the rules that is free of the framework; they do not yet have much domain model.

Follow-up and trap: "Is a static `TransferPolicy` object-oriented?" It is a pure function library, which is exactly why it is easy to test; richness would come with value objects (`Money`) and invariants inside `Account`. Trap: claiming a rich domain model for a transfer that is three comparisons.

Evidence: `service/TransferService.java`, `entity/TransferRules.java`, `domain/TransferPolicy.java`, `core/service/TransferDomainService.java`, `AccountPlainTest`, `AccountModelPlainTest`, item 11.

### Q-37 Where does validation belong: the web adapter or the use case?

Analogy: the receptionist checks that the form is a form (right size, readable, signed), and the clerk checks that the request makes sense (enough money, valid account). Mixing the two means the clerk reads handwriting and the receptionist knows banking.

Answer: split by what the check is ABOUT. The web adapter judges SHAPE: media type, valid UTF-8, syntactically valid strict JSON, exactly three known properties, strings for the accounts, an integral `amountMinor` that fits a `long`, a body under the cap, the header present (`RequestBodies`, `StrictBodyReader`, `TransferRequestParser`, `BodyReader`). The inner rings judge MEANING: key format, amount range 1 to 100000000, distinct accounts, account existence, funds (`TransferRules`, `TransferPolicy`, `TransferDomainService`, `TransferService.validate`). The line matters because shape rules change with the transport (a gRPC adapter would not parse JSON) while meaning rules are the product. The contract fixes the order across both (Q-29). A subtle spot: the layered controller checks the key FORMAT as well (`checkKey` in `TransferController`), while clean leaves the format to the interactor; the difference is invisible at the HTTP edge and visible in where the plain tests can reach it.

Follow-up and trap: "Where does 'the amount is an integer' belong?" Shape, because a lenient JSON mapper would silently round `100.5`; but the RANGE is meaning. Trap: re-validating the same rule in both places "to be safe" and letting them drift.

Evidence: `adapter/web/RequestBodies.java`, `entity/TransferRules.java`, layered `TransferController.checkKey`, contract `amountOutsideOneToHundredMillionAnswers422InvalidAmount`, [12-SECURITY.md](12-SECURITY.md) section 4.4.

### Q-38 What are the traps of declarative `@Transactional`, as this code shows them?

Analogy: a lift that only works when you press the button outside the building. If you call out from inside the lift to another floor, nothing happens.

Answer: Spring applies `@Transactional` through a proxy around the bean: a call from OUTSIDE goes through it, a call from inside the same class does not (self-invocation). Three consequences are visible in `variants/layered`. (1) `TransferService.replayAfterRace` is its own `@Transactional(readOnly = true)` method and its Javadoc says it "must be called from outside this class, through the proxy": the failed transaction of `transfer` was aborted when the race exception left the proxy, and a new one can only start from outside. (2) Therefore the recovery lives in `TransferController.executeWithRaceRecovery`, in the WEB layer, where the other variants keep it inside the use case or its decorator (they own the transaction call explicitly). (3) Rollback is by `RuntimeException` by default (a checked exception would commit), which is why the model's exceptions are unchecked. Other classic traps not exercised here: a `private` or `final` method that the proxy cannot intercept, the annotation on an interface, and a method on a bean created with `new` (no proxy at all). `TransferServiceJdbcAdapterTest.transferServiceIsADeclarativeTransactionProxy` proves the bean is a proxy.

Follow-up and trap: "How would you test that a method really runs in a transaction?" Observe the effect (a failure rolls everything back: `aFailureAfterTheCreditRollsEverythingBackIncludingTheTransferRowAndTheLedger`), not the annotation. Trap: testing the annotation's presence with reflection, which passes even when the proxy is bypassed.

Evidence: `service/TransferService.java` (`replayAfterRace`), `web/TransferController.java` (`executeWithRaceRecovery`), `TransferServiceJdbcAdapterTest`, ADR-007.

### Q-39 One key race, four recoveries: compare them.

Analogy: four shops, one problem: two customers claim the same reservation number at the same second. Each shop has a different person who says "ah, you were already served".

Answer: all four use the same last arbiter, the unique key on `transfers.idempotency_key`, and the same outcome (the loser is answered as a replay if the request is identical or as 422 `idempotency_key_reused` if not, never as a 500). They differ in WHO recovers: layered, the repository raises `IdempotencyRaceException`, the proxy rolls back, and `TransferController.executeWithRaceRecovery` calls `replayAfterRace` in a new transaction; clean, a gateway raises `DuplicateIdempotencyKeyException` and `TransferMoneyInteractor.attempt` runs the whole unit once more through the `TransactionBoundary`; hexagonal, an adapter raises `IdempotencyRaceException` and the decorator `TransactionalTransferUseCase` runs the use case once more in a new transaction (a second race is not retried and propagates); onion, `DuplicateIdempotencyKeyException` and `TransferApplicationService.execute` reads the winner in a fresh unit of work (`replayAfterRace`). The placement follows the transaction placement of Q-18: the recovery needs a NEW transaction, so it lives wherever the transaction can be started.

Follow-up and trap: "Can the race happen in the two-account fixture?" Probably not through the unique constraint: both requests lock the same two rows, so the second lookup under the locks already finds the key. The constraint is reached only with disjoint account pairs and the same key, which the fixture cannot produce; layered's `JdbcAdapterTest.theSecondInsertWithTheSameIdempotencyKeyRaisesTheRaceException` and `TransferServiceJdbcAdapterTest.replayAfterRaceReturnsTheWinnersTransferAndRefusesAnotherRequest` exercise it directly (from reading the test names, UNVERIFIED). Trap: calling the path dead code; it is the guard for a system with more accounts.

Evidence: the four use-case classes, `UniqueViolations` (layered), `TransactionalDecoratorPlainTest.anIdempotencyRaceIsRetriedOnceInANewTransaction`, onion `loserOfAConcurrentSameKeyRaceIsAnsweredAsAReplay`, S06-07.

### Q-40 How does a memory rollback differ from a database rollback?

Analogy: undoing a drawing by photocopying the whole page before each stroke (memory) against an eraser that rubs out only what you drew (database). The copier is simple and wasteful, and it also takes back the page numbers.

Answer: a memory unit of work takes the global `ReentrantLock`, copies ALL state (`MemoryState.copy()`: accounts, transfers by id, key index, ledger list, sequence), runs the work, and on any `RuntimeException` or `Error` replaces the state reference with the snapshot. Semantics that differ from PostgreSQL: the sequence is part of the snapshot, so a rolled-back transfer gives its number back (the next success is `TRF-000001` again: clean's `retryOfTheSameKeyAfterTheRollbackSucceedsAndNumbersFromOne`, hexagonal's `theSequenceIsPartOfTheSnapshotSoTheNextIdIsTheOneNeverUsed`), whereas a PostgreSQL sequence is not transactional, so ids have gaps after a rollback (17 section 8 item 18); units cannot nest (`nestedUnitsOfWorkAreRefused...`); and the cost is O(state) per unit, paid by successful transfers too, with one global lock for reads and writes (item 2). The memory adapter proves the use case's rollback LOGIC; it does not prove the database's behaviour (isolation, lock waits, constraint races), which is why the jdbc tests and S06-05 exist.

Follow-up and trap: "Is a memory snapshot a transaction?" It provides atomicity and isolation by serialising everything; it has no durability and no concurrency. Trap: using it to claim the concurrency story is verified.

Evidence: `adapter/persistence/memory/MemoryStore.java`, `MemoryRollbackAdapterTest` (10 tests), `MemoryUnitOfWorkAdapterTest`, [11-PERFORMANCE.md](11-PERFORMANCE.md) section 5.3, ADR-008.

### Q-41 What can a transaction decorator not do that an explicit boundary can?

Analogy: wrapping a whole parcel in one bag against putting a bag around only the fragile item inside. The first is simple; you cannot later decide to bag just two of the five things.

Answer: `TransactionalTransferUseCase` wraps the entire `transfer` call, so the transaction scope is exactly "one use case call" and the core never chooses it. Consequences: the core cannot open two transactions in one use case, cannot commit part of its work before a later step, and cannot choose a read-only or stronger isolation level for a part (hexagonal solves reads with a second decorator, `TransactionalAuditUseCase`, which runs the audit in a read-only transaction); retry policy (the single retry on `IdempotencyRaceException`) sits in the composition root, away from the rules it protects, so it must be tested there (`TransactionalDecoratorPlainTest`). An explicit boundary (clean's `TransactionBoundary.execute(Supplier)`, onion's `UnitOfWork.inTransaction`) lets the use case wrap just the steps that need it: clean's `attempt` validates BEFORE the transaction (`validationFailuresDoNotEvenStartAUnitOfWork`) and onion's `execute` does the same. The decorator's strength is the opposite: the core is ignorant of transactions, so a test of the core has nothing to fake.

Follow-up and trap: "Which would you choose for a long workflow with a remote call in the middle?" Neither: the remote call must not run inside a database transaction; you need an outbox or a saga (Q-54). Trap: believing the decorator makes the use case "transaction-free" in a way that survives a requirement for two scopes.

Evidence: `bootstrap/TransactionalTransferUseCase.java`, `bootstrap/TransactionalAuditUseCase.java`, `TransactionalDecoratorPlainTest`, `TransferMoneyInteractorPlainTest.validationFailuresDoNotEvenStartAUnitOfWork`, ADR-007.

### Q-42 What do the isolation level and the audit endpoint have to do with each other?

Analogy: counting the money in two tills while a customer moves coins between them. If you count one till, then the other, you may count a coin twice or not at all, unless you freeze the shop or take a photograph first.

Answer: `GET /audit/summary` reads several things (totals, ledger count, transfer count, per-account sums) and says `balanced` only if they agree. Under PostgreSQL's default READ COMMITTED each statement sees its own snapshot, so a transfer committing between two of them could make `balanced` false for a moment. Layered, hexagonal and onion therefore read the audit in a read-only REPEATABLE READ transaction (a snapshot for the whole transaction; `@Transactional(readOnly = true, isolation = REPEATABLE_READ)` in `AuditService`, the read template of `SpringTransactionExecutor` and `SpringUnitOfWork`); memory reads under the global lock. Clean reads the audit inside one unit at READ COMMITTED on jdbc, so `balanced` can flicker there while a transfer commits (item 19). The transfer path itself uses READ COMMITTED with ordered row locks and no retry on serialisation failure (item 10); Week 03 owns the real isolation work.

Follow-up and trap: "Why is the audit not simply SERIALIZABLE?" A read-only REPEATABLE READ snapshot in PostgreSQL never fails with a serialisation error and is cheaper; SERIALIZABLE would need retries. Trap: assuming `balanced` is a constant-time truth: it is exact only while no transfer is running or the read is a snapshot.

Evidence: `service/AuditService.java`, `bootstrap/SpringTransactionExecutor.java`, `infrastructure/config/SpringUnitOfWork.java`, `GetAuditSummary`, hexagonal `theAuditSeesOnlyStatesBetweenTransfersWhileTransfersRun`, onion `anAuditRunningDuringTransfersAlwaysSeesBalancedBooks`, items 10 and 19.

### Q-43 How do you test the unique-key race honestly?

Analogy: testing a fire door by shutting it versus by setting a small, controlled fire. Shutting proves the hinge works; only the fire proves the door holds.

Answer: three levels, each with a limit. (1) Memory adapters serialise every unit under ONE lock, so the interleaving that causes a unique violation cannot happen there; the memory race tests (`concurrentRequestsWithOneKeyProduceOneTransferAndTheRestAreReplays`, `parallelRequestsWithTheSameKeyMoveMoneyExactlyOnce`, `parallelRequestsWithTheSameKeyCreateExactlyOneTransfer`) prove the use-case logic and the lock, not the database. (2) The jdbc adapter tests (layered `JdbcAdapterTest.theSecondInsertWithTheSameIdempotencyKeyRaisesTheRaceException` and `aDuplicateTransferIdIsNotMistakenForAnIdempotencyRace`; hexagonal `JdbcAdapterTest.parallelRequestsWithTheSameKeyCreateExactlyOneTransfer` is the threaded variant on PostgreSQL) call the repository directly with two inserts, which proves the unique-constraint mapping without needing two threads. (3) Scenario S06-07 fires ten parallel requests with one key on PostgreSQL through HTTP. Honest limits: the database tests are guarded only by `PB_DB_PASSWORD`; when it is set but no database answers they fail at context start instead of skipping, and surefire's skipped numbers are not predictable (17 section 8 item 15; a TCP-check `ExecutionCondition` would fix the first part). Nothing here was executed.

Follow-up and trap: "How would you make the race happen on purpose?" With disjoint account pairs and the same key, two threads released by a barrier; the fixture's two accounts cannot do it, so you add accounts in a test schema. Trap: counting a memory test as evidence about PostgreSQL.

Evidence: `JdbcAdapterTest`, `MemoryLockAdapterTest`, `MemoryConcurrencyAdapterTest`, hexagonal `MemoryAdapterTest`, S06-07, item 15.

### Q-44 What can ArchUnit not see?

Analogy: a guard who reads the floor plan but cannot hear conversations. He knows which doors exist, not what people say through them.

Answer: ArchUnit analyses static class-file dependencies: references to types, calls to methods, field and parameter types. It cannot see: reflection and `Class.forName`; Spring wiring by NAME (a bean named in a string); SQL text (a repository that selects from another variant's schema, or a table it should not touch); runtime proxies and AOP (whether a method really runs in a transaction); configuration values (a property pointing at the wrong schema); data flow (a secret copied into a log line through ordinary calls); and, for rules that judge the accessed side, classes that were not imported (Q-33). 17 section 8 item 7. Behaviour of ArchUnit 1.4.1 on empty layers or an empty selection is UNVERIFIED (C-02). So the architecture tests protect the dependency rule and nothing else; they are a necessary, cheap and easily bypassed check.

Follow-up and trap: "What would you add to cover the gap?" Behavioural tests (the contract suite), an integration test against the real schema, code review. Trap: treating a green architecture test as a security or correctness review.

Evidence: [12-SECURITY.md](12-SECURITY.md) section 4.15, `ArchitectureRules`, item 7, item 17.

### Q-45 Which fitness functions would you add next, and how would you keep them honest?

Analogy: smoke alarms for the rooms you worry about, each with its own test button.

Answer: candidates that follow from this code base, each with a probe: (1) inner rings must not call `Instant.now()` or `System.currentTimeMillis()` (the code injects a `Clock`, so a violation would make time untestable: a rule on `java.time.Instant` static calls needs a method-call predicate); (2) no class outside the composition root may instantiate an adapter (`new JdbcAccountGateway(...)`); (3) classes in `application.port.*` must be interfaces or records; (4) no field injection (`@Autowired` on fields) anywhere; (5) every `@Transactional` must sit in a named package (layered) or nowhere (the others): `transactional_sites` in the Compare tool already reports it, a rule would enforce it; (6) cycle rules between the second-level packages, not only the top level. For each: write the rule as a method of `ArchitectureRules`, write a TEST-ONLY probe class under a `probe/<rule>` package, add a probe test that imports the probe AND the accessed class and asserts the rule reports a violation, and keep production tests importing only main classes. Cost: each rule adds build time and a maintenance burden; delete a rule nobody can explain.

Follow-up and trap: "Who decides a new rule?" The team that owns the code, through an ADR (ADR-009 is the model). Trap: rules that encode taste (naming) and make every refactor a negotiation.

Evidence: `ArchitectureRules` of the four variants, `ArchitectureViolationProbeTest`, `variants/*/src/test/java/.../probe/`, ADR-009, S06-08.

### Q-46 What happens to idempotency across restarts and across instances?

Analogy: a bakery that writes ticket numbers on a whiteboard in the shop. If the shop closes and the board is wiped, ticket 42 is a stranger tomorrow; if there are two shops, each has its own board.

Answer: it depends on the persistence mode. With `jdbc` the key lives with the transfer row (`transfers.idempotency_key` unique, `request_hash`), so it survives a restart and works across instances that share the database; the unique constraint is the cross-instance arbiter. With `memory` the keys live in the JVM's maps and vanish on restart, and a second instance would not know them. In BOTH modes keys are never expired, bounded or scoped to a caller (17 section 8 item 4): the store grows for ever, and a key is a global handle. A production design stores keys durably with a unique constraint on (caller, key), an expiry longer than the longest client retry horizon, high-entropy keys, and a request fingerprint bound to the caller ([12-SECURITY.md](12-SECURITY.md) section 8, D-03). The trade-off of expiry: evicting a key early re-opens the duplicate-movement window for that request.

Follow-up and trap: "What does the key protect if the client crashes after sending?" The retry after restart reuses the same key only if the client persisted it before sending; generating a fresh key per attempt defeats the protection. Trap: calling the key "exactly-once": it gives at-most-once EXECUTION for one key, the client must still retry until it gets an answer.

Evidence: `schema.sql` (`idempotency_key text not null unique`), `MemoryState`, item 4, ADR-012, S06-05 (restart keeps the data).

### Q-47 Mapping cost against coupling: should the application DTO be the JSON shape?

Analogy: printing the kitchen's order slip and handing it to the guest as the bill. Fast, and every change in the kitchen's slip becomes a change in the guest's bill.

Answer: the variants differ here. Hexagonal and onion serialise the application's own `TransferView` record directly in the controller (`mapper.writeValueAsString(result.transfer())`), so the record's component ORDER and names are the wire contract: renaming a field in the application layer changes the API. Clean maps twice: `TransferRecord` to `TransferResponse` in the use case, then `Views.transfer` to a web view in the adapter, plus a `TransferPresenter` and a `WebReply`, so the use-case response can change without touching the JSON. Layered maps one step (`Responses.TransferView.from(record)`) but its model record already reaches the web layer. The mapping costs a few allocations per request (tens of bytes each, [11-PERFORMANCE.md](11-PERFORMANCE.md) section 5.2), invisible against HTTP and database time; its price is lines and files. The decision rule: if more than one client or transport will consume the use case, or the JSON must outlive internal changes, pay for the extra mapping; if the API is private and short-lived, sharing the record is a defensible saving. The contract suite (`everyErrorBodyHasExactlyStatusErrorMessageInOrder`, layered's `ApiErrorPlainTest` for the field order of its own error record) is what makes either choice safe to change.

Follow-up and trap: "Which Jackson setting makes the order stable?" The mapper is built with alphabetical sorting disabled so the record component order is used (Jackson 3 sorts by default per the `WebJson` comment; UNVERIFIED, C-01). Trap: assuming a record's order is the contract without a test.

Evidence: `adapter/web/Views.java`, `adapter/web/WebJson.java`, hexagonal `adapter/in/web/TransferController.java`, `application/port/in/TransferView.java`, `ApiErrorPlainTest`.

### Q-48 How does the contract suite act as a safety net during a migration?

Analogy: photographing a room from the doorway before moving the furniture. You may rearrange everything as long as the photograph still matches.

Answer: the contract is behaviour at the HTTP edge, independent of structure, so it is the one thing that must not change while the inside is refactored. In a migration (layered to ports and adapters, or one adapter set to another) you run the SAME `ContractSuite` against old and new: any difference of status, error code, field order or replay semantics is a regression by definition. That is exactly how this lab compares four implementations. The net has holes (Q-15): message texts, the `Location` header, other framework 4xx codes and several behaviours in item 20 are untested, so add a test before migrating something the contract does not cover, and keep a parallel run of old and new on real traffic where possible. In this lab the suite is compiled into each variant by a build-helper plugin (UNVERIFIED, C-03), a coupling point (item 8).

Follow-up and trap: "What if the contract itself is wrong?" Change it deliberately, in its own commit, before changing any variant (I3). Trap: editing the contract to make a migration pass.

Evidence: `ContractSuite`, `VariantContractTest`, ADR-010, item 8, item 20, [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md).

### Q-49 How would you benchmark architectures honestly?

Analogy: racing four cars when the track, the driver and the fuel are the same; otherwise you are timing the driver.

Answer: write the prediction first (the four variants within noise per persistence mode, memory far faster than jdbc, snapshot cost rising with history), hold everything else constant (one variant at a time, same heap, same machine state, same data after `bash scripts/reset.sh`), discard warm-up, repeat at least three times and compare MEDIANS, include the status histogram (a 5xx run is a failure, not a slow success), and name what the experiment cannot show (one laptop, a closed burst, no percentiles of a few dozen samples). Prefer an open model for rate tests (arrivals independent of completions) because a closed loop under-counts slowness (coordinated omission). Then trace any difference to configuration (pool, heap, logging) or to a small code difference (the statement counts, clean's lock-first replay, hexagonal's 10-second transaction timeout) BEFORE attributing it to a style. The plan with blank tables is [11-PERFORMANCE.md](11-PERFORMANCE.md) section 9 (P-01 to P-08).

Follow-up and trap: "What would convince you that one style is faster?" A repeated, explained difference larger than the run-to-run spread, with a mechanism on the critical path. Trap: quoting a single run.

Evidence: [11-PERFORMANCE.md](11-PERFORMANCE.md) sections 4, 9, 11 and 12, `scripts/test.sh`, S06-07.

### Q-50 How would you strangle a layered service toward ports and adapters?

Analogy: moving house one room at a time while living in it: you never stop being able to cook and sleep.

Answer: a sequence in which every step is shippable and the contract stays green. (1) Put the black-box contract suite around the running service (the lab has `ContractSuite`). (2) Extract an interface for each repository in the service package (the port), implemented by the existing class (no behaviour change). (3) Move the pure rules out of `TransferService` into a plain class (`validate` and the funds arithmetic are already static or pure) and test it without Spring. (4) Introduce a transaction boundary at one edge: replace the annotation with an explicit scope or a decorator in the configuration class, one use case at a time, keeping the old path until the new one is proven. (5) Add the ArchUnit rules progressively, starting with the rule that the inner packages do not import Spring, and use the Compare tool's `inner_spring_imports` as the progress number (10 toward 0). (6) Only then add a second adapter (memory) as the proof that the port is real. Cost and risk are in [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md); stop at any step if the benefit no longer justifies the cost.

Follow-up and trap: "What is the riskiest step?" Moving the transaction boundary, because a mistake changes atomicity silently; the rollback scenarios (S06-02, S06-05) and `failureAfterDebitRollsEverythingBack` exist to catch it. Trap: a big-bang rewrite with the contract suite written afterwards.

Evidence: `TransferService.validate` (already plain), `IdempotencyHasher`, the clean and hexagonal variants as the destination, S06-02, S06-09.

### Worked example A1: the id after a rollback, memory against jdbc (advanced)

ILLUSTRATIVE. Arm `AFTER_CREDIT`, send the standard transfer with key `ex-a1-0001`, then `POST /lab/failure?at=NONE` and retry the same key.

1. Memory (clean, hexagonal, onion): the unit snapshots the state (sequence 0), the transfer takes id number 1 internally, the failure fires after both sides and both ledger lines were applied, and the snapshot is restored: sequence 0 again. The retry succeeds as `TRF-000001`. Clean's `retryOfTheSameKeyAfterTheRollbackSucceedsAndNumbersFromOne` is written to prove this.
2. jdbc (all four): the transfer called `nextval('transfer_seq')` and got 1; the transaction rolled back, but a PostgreSQL sequence is not transactional, so 1 is consumed. The retry succeeds as `TRF-000002`; there is a gap at `TRF-000001`.
3. The contract suite never asserts the next id after a rollback, so both modes pass it (17 section 8 item 18).
4. Snapshot cost, same scenario: with N stored transfers the copy is about 4N + 2 elements; at N = 1000 that is 4002 elements, about 80 microseconds at an ASSUMED 20 ns each (ILLUSTRATIVE), paid by the failed and the successful transfer alike.

What to say: the memory adapter reproduces the use case's atomicity, not the database's sequences; a test that cares about ids must name the persistence mode.

### Worked example A2: how layered recovers from a lost key race (advanced)

ILLUSTRATIVE, and only reachable with disjoint account pairs (a 3-account setting; the two-account fixture serialises both requests on the same rows, so the second lookup under the locks already finds the key). R1 is key `K`, `ACC-A` to `ACC-B`; R2 is key `K`, `ACC-C` to `ACC-D`, started together.

1. Both look `K` up (none), lock their own disjoint pairs, look `K` up again under the locks (none), apply their changes and insert a transfer row. R1 inserts first.
2. R2's insert violates the unique constraint on `idempotency_key`. `TransferRepository` maps the violation (`UniqueViolations`) to `IdempotencyRaceException`, which is a `RuntimeException`, so it leaves the `@Transactional` proxy of `TransferService.transfer` and R2's transaction is rolled back: R2's two balance updates are undone.
3. `TransferController.executeWithRaceRecovery` catches the exception and calls `transfers.replayAfterRace(command)` through the proxy: a NEW read-only transaction reads the stored transfer `K` (R1's) and `resolveKnown` compares the request hash. R2's request differs from R1's (other accounts), so the answer is 422 `idempotency_key_reused`; had R2 been identical it would have been a 200 replay.
4. The same story in the other variants: the loser's unit is rolled back, a fresh unit reads the winner (Q-39).

What to say: the constraint decides who wins, the recovery decides what the loser is told, and the recovery needs a new transaction, which is why its placement follows the transaction placement.

### Worked example A3: write a fitness function and its probe (advanced)

ILLUSTRATIVE, for clean's rule R5: nothing outside `framework` and the root application class may depend on `framework`.

1. Rule: `noClasses().that().resideOutsideOfPackages("..framework..", ROOT).should().dependOnClassesThat().resideInAPackage("..framework..")` with `.as("R5: nothing outside framework and the root application depends on framework")` and `.because("the framework ring is the outermost circle and the composition root: it knows everyone, nobody knows it")` in `ArchitectureRules.frameworkIsReferencedOnlyFromFrameworkAndRoot`.
2. Production test: `ArchitectureTest` imports `com.senior.pocketbank` with `ImportOption.DoNotIncludeTests` and checks the rule: PREDICTED to pass.
3. Probe: a TEST-ONLY class `adapter/web/probe/frameworkdep/WebUsesFrameworkProbe` that references a class of the framework ring (so the web adapter "knows" the root). It sits under `src/test/java`, so the production import excludes it.
4. Probe test: in `ArchitectureViolationProbeTest`, import the probe class (and, to be safe for rules that judge the accessed side, the framework class too), evaluate the same rule object and assert that it reports a violation naming the probe class.
5. The two outcomes together: production green and probe red means the rule can fail and does not. Production green and probe green means the rule checks nothing and must be fixed.

What to say: a rule without a probe is a hope; a probe without the production test is a toy.

## Part ST - Staff questions

### Q-51 You must choose a style for a new service. How do you decide?

Analogy: choosing a vehicle. A bicycle, a van and a lorry are all correct for some journey; the mistake is deciding before you know what you carry or how far.

Answer: decide from five questions, in this order, and write the answer in an ADR. (1) How long will the domain rules live compared with the framework and database? Long-lived and complex rules justify an inner ring free of the framework; a thin CRUD service does not. (2) How many entry points and stores will it have (HTTP plus messages, SQL plus an external API)? More adapters make ports pay off. (3) How fast must the rules be tested, and by whom? A plain-test loop is a team-speed argument ([11-PERFORMANCE.md](11-PERFORMANCE.md) section 6). (4) What does the team already know? A style nobody can review is a liability. (5) How will you keep the rule true? Without an enforcement test (the ArchUnit rules), every style decays towards layered. Criterion, PREDICTED from the brief: for a use case this small the four variants differ in coupling, testability and size, and not in throughput; layered is smallest (46 main files against 59 to 73, by this author's count), the others buy a framework-free inner ring at a cost in files and mapping. The decision belongs to the criteria the team weighs, and this lab supplies the numbers to weigh, not the verdict.

Follow-up and trap: "Which would you start with in a startup?" The one the team can change cheapest, usually layered with a few discipline rules (no Spring in the model), moving the boundary when a second adapter or a long-lived rule set appears. Trap: choosing by fashion, or by the number of rings.

Evidence: [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), `tools/Compare.java`, ADR-001, ADR-003.

### Q-52 A colleague says "we do not need clean architecture". Defend, or concede.

Analogy: a colleague says we do not need fire doors because we have never had a fire. Both sentences may be true; the question is the price of the door and the price of the fire.

Answer: concede what is true, then ask for the criterion. True: for a service with three rules and one database the layered variant is the least code (item 1), `@Transactional` is idiomatic, and most of the extra files of clean and hexagonal are plumbing. Defend: what the extra rings buy is a specific, measurable set of things (inner rings with 0 Spring imports against PREDICTED 10, a rule test with no container, a second adapter that proves the port, a transaction that the core does not choose) and a specific price (more files, mappings, a composition root to read). So the argument is settled by the team's own facts: how often do the rules change, how slow is the feedback today, are there two stores or two transports coming, who maintains it in a year. If none of those apply, the colleague is right for now. Offer a reversible compromise: layered with ONE enforced rule (the model does not import Spring: `modelMustNotDependOnSpring`) and an ADR that names the trigger for moving (a second adapter, a rules module that two services need).

Follow-up and trap: "Where is the evidence that it pays?" In this lab: the plain tests of the rules (`TransferRulesPlainTest` and equivalents) that need no Spring and the memory adapter, not a throughput number. Trap: winning the argument by authority, or by claiming speed, which the lab never measured.

Evidence: `layered ArchitectureRules.modelMustNotDependOnSpring`, Compare keys `inner_spring_imports` and `tests_plain`, [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), ADR-003.

### Q-53 How do the four styles relate to a modular monolith?

Analogy: styles are how you arrange the furniture inside a room; a modular monolith decides how many rooms the house has and which doors may open between them.

Answer: they answer different questions and combine. A modular monolith divides the application into modules with explicit APIs and forbids reaching into another module's internals; the style (layered, clean, hexagonal, onion) says how the code INSIDE one module is arranged. This lab has one module (accounts and transfers) split by style, and its database layout shows the other axis: four schemas (`layered`, `clean`, `hexagonal`, `onion`) in one PostgreSQL so that four independent variants never share tables, which is a module boundary enforced in the database (the app role owns only its schema; see [12-SECURITY.md](12-SECURITY.md) section 4.8). A real system would add a second module (for example "notifications") that talks to accounts only through a published interface, with ArchUnit `slices()` rules over the module packages (the variants use `slices()` for cycles). The costly mistake is to put a style per module without a team convention; the other mistake is to use a hexagon as a substitute for modules and let every module call every port.

Follow-up and trap: "When do you split a module into a service?" When independent deployment, scaling or ownership is worth a network call and the loss of one transaction (Q-54). Trap: presenting microservices as the next rung on the same ladder; they trade one kind of coupling for another.

Evidence: `db/init` (four schemas), `ArchitectureRules` (`slices()` cycle rules), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), ADR-001.

### Q-54 What becomes of the transaction boundary with an outbox and several services?

Analogy: moving money between two banks by one cheque is no longer one action but a promise, a courier and a receipt. The single stamp you had inside one building does not reach the other bank.

Answer: inside this lab the unit is one local database transaction: debit, credit, transfer row and two ledger rows commit or roll back together (that is why the fault points are placed AFTER_DEBIT and AFTER_CREDIT). Once the transfer has to tell another service (a notification, a statement service), a remote call inside the transaction is the wrong answer: it holds row locks across a network call and cannot be rolled back. The standard shape is a transactional outbox: write an `outbox` row in the SAME local transaction, and a relay publishes it after commit with retries, consumers being idempotent (the same key discipline as Q-55). Where does this change the styles? Hexagonal's decorator still wraps the use case, the outbox write is one more output port implemented by a database adapter inside the same transaction; clean's `TransactionBoundary` and onion's `UnitOfWork` gain a gateway for the outbox; layered adds a repository. What does NOT change: the use case still sees one boundary. What changes is the guarantee: at-least-once delivery, eventual consistency, a need for ordering and de-duplication. Cross-service money movement across bank boundaries is a saga with compensations, a different course (Week 03 and later).

Follow-up and trap: "Why not a distributed transaction (two-phase commit)?" It couples availability and holds locks across participants; it is rarely available between independent organisations. Trap: publishing the event BEFORE the commit (a phantom event for a transfer that rolled back).

Evidence: `FaultPoint`, `TransferService.transfer`, `TransactionalTransferUseCase`, [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), ADR-007, ADR-008.

### Q-55 Design the idempotency API for a real money service.

Analogy: a numbered cheque book. Each cheque number can be cashed once; showing the same cheque again returns the same receipt, and a cheque number reused for a different amount is a fraud alert.

Answer: take what this lab does right and fix what it flags. Keep: a client-supplied `Idempotency-Key` header, a request fingerprint compared on reuse (SHA-256 of from, to and amount here), the same status and body on replay (200 with `Idempotent-Replay: true` here), 422 `idempotency_key_reused` for the same key with a different request, the unique constraint as the last arbiter, and the second lookup under the locks. Change (17 section 8 item 4 and [12-SECURITY.md](12-SECURITY.md) D-03): scope the key to the authenticated caller (a unique constraint on caller plus key, so another caller's key is simply unknown, not a leak); include ALL fields that define the request in the fingerprint, in a canonical form; store the first response so a replay is byte-identical even if code changed; add an expiry that exceeds the longest client retry horizon and a documented behaviour after expiry; define what happens to a key whose first attempt failed with a 5xx (retry allowed) or a validation 4xx (usually stored too, or not stored: choose and document); a concurrency story for an in-flight key (a second request while the first is running: wait or answer 409). The contract changes with it, so the first step is to change `ContractSuite` (I3), then the variants.

Follow-up and trap: "Should the server generate the key?" No: the point is that the CLIENT survives a lost response by resending the same key; a server-generated key cannot be known by a client that never got the response. Trap: a key with low entropy or one derived from the amount, which an attacker can guess.

Evidence: `TransferRules`/`TransferPolicy`/`IdempotencyHasher` (the fingerprint), `schema.sql` (unique key), `ContractSuite` (replay and reuse tests), [12-SECURITY.md](12-SECURITY.md) sections 4.2 and 8, items 4 and 20.

### Q-56 You may change five things to secure this API. Which, in what order?

Analogy: a house with no lock, a good garden fence and a strong safe in the cellar. First put a lock on the door; the safe matters less while the door is open.

Answer: in order, with the safest default first. (1) Authentication and per-caller authorisation (item 5): without it nothing else is meaningful; bind the account the caller may debit. (2) Scope idempotency keys to the caller (item 4), which closes replay of another caller's key. (3) Keep the lab endpoints out of every non-local build (`pocketbank.lab.enabled=false`, a separate profile or a separate artefact), and stop `/lab/reset` from being able to delete the ledger at all in the production role. (4) Make the ledger append-only in the database (item 12): revoke UPDATE and DELETE on the ledger table from the application role and add a trigger or a restricted role for the lab reset, and a hash chain if tamper evidence is wanted. (5) TLS at the edge, rate limits and a body timeout in front of the app. What stays: strict JSON, constant error messages, the loopback binding and StartupChecks as local protections; they are not a substitute for 1. Each change is a trade-off the course names in [12-SECURITY.md](12-SECURITY.md) section 8; the safest option is the default unless the user decides otherwise.

Follow-up and trap: "Which of the five is cheapest?" (3) and the SQL grants of (4) are small; (1) is the largest. Trap: starting with (5), which makes the dashboard look secure while the API accepts anyone's request.

Evidence: [12-SECURITY.md](12-SECURITY.md) sections 4.1, 4.2, 4.6, 4.10 and 12, `StartupChecks`, `LabController`, items 4, 5, 12.

### Q-57 How do you govern architecture in CI without becoming the architecture police?

Analogy: a speed camera that photographs every car versus a policeman who stops people he dislikes. The camera is only fair if everyone knows the limit and the limit is written down.

Answer: put the rule where the code lives and the reason next to the rule. Each rule in `ArchitectureRules` has `.as("R5 ...")` and `.because("...")`, so a failure prints WHY. Every rule has a violation probe (a test-only class that breaks it and a test that proves it is detected), which is the answer to "how do we know it can fail". Run them in the unit-test phase so the verdict arrives with the plain tests (fast: [11-PERFORMANCE.md](11-PERFORMANCE.md) section 6). Keep the rule set small and written down (ADR-009 explains why this lab has 15 hexagonal rules and 6 onion ones, and what they do not cover). Make exceptions explicit (a named allow-list with an owner and a date), and review the rule set itself as code. Do NOT gate the build on metrics that invite gaming (file counts, `tests_plain` numbers); use them for conversation. When a rule blocks a good change, change the rule in its own pull request with the argument, as with the contract (I3).

Follow-up and trap: "Who owns the rules?" The team that owns the code; an architect proposes, the team decides. Trap: rules without reasons, and exemptions without owners.

Evidence: `ArchitectureRules`, `ArchitectureTest`, `ArchitectureViolationProbeTest`, `scripts/test.sh`, S06-08, ADR-009, [10-TESTING.md](10-TESTING.md).

### Q-58 Which metrics would mislead you here?

Analogy: judging a school by the number of pages in its textbooks. The number is easy to count and tells you almost nothing about learning.

Answer: the Compare tool prints counts (main files, lines, packages, inner files, Spring and JDBC imports in the inner rings, framework imports in total, transactional sites, interfaces, test files and methods, plain against Spring tests). Each is evidence about structure, none is a quality score. Traps by key: `main_lines` rewards a variant for writing dense code and punishes explicit mapping; `ports_or_interfaces` counts interfaces, and an interface with one implementation and no second adapter is not yet a port; `test_methods` counts declared methods and says nothing about assertions (recounted from the files: layered 92, clean 161, hexagonal 132, onion 112); `tests_plain` counts tests without a Spring context, but a plain test can be a bad test (clean's `FakeBank` is simple, a mock-heavy plain test would be fragile); `inner_files` depends on where the definition draws the ring; and `transactional_sites` is a count of annotation uses, not of transaction scopes. Also misleading: a throughput number from one laptop burst, or a coverage percentage with no mutation or contract check. The honest use: read the metric AS a question ("why does layered have 10 Spring imports in service and model?") and answer with the code, not with the number.

Follow-up and trap: "Which single metric would you trust most?" `inner_spring_imports` for the dependency rule, because it is a direct count of the thing the rule forbids, and even then it is a floor: an inner class could reach the framework through a type that is not a Spring import. Trap: ranking the variants on a sum of the metrics.

Evidence: `tools/Compare.java`, B3, [10-TESTING.md](10-TESTING.md), [17-VERIFICATION.md](17-VERIFICATION.md) (PREDICTED Compare values), [11-PERFORMANCE.md](11-PERFORMANCE.md) section 7.

### Q-59 Memory adapter in tests and the database in production: what is lost?

Analogy: rehearsing a flight in a simulator. Excellent for procedures, silent about real turbulence, and it never fuels the aircraft.

Answer: clean, hexagonal and onion run in `memory` by default and with PostgreSQL on request, so the same use case is exercised against both. What the memory mode proves: the use-case logic, rollback semantics (snapshot restore), the order of checks, replay and conflict rules, and all of it fast and with no external process. What it cannot prove: SQL correctness, constraint races, row-lock ordering and deadlock avoidance (memory uses one global lock, so the two-account opposite-direction case is trivially safe), isolation behaviour (Q-42), the schema (a missing column is invisible), connection exhaustion, and sequence gaps (Q-40, A1). Policy that follows from the layout: every behaviour that depends on the store must have a test or a scenario against PostgreSQL (the `JdbcAdapterTest` classes, S06-05, S06-07); every pure rule must have a plain test; the contract suite runs against BOTH modes where the variant allows it. The cost: two adapters to keep equivalent, which a shared contract test is the only reliable way to ensure. Without PostgreSQL available, the lab says so: layered skips its contract run and the scenarios S06-01..07 and S06-10 need a database (item 23), and the status of the unrun tests is "NOT EXECUTED", not "passed".

Follow-up and trap: "Would you ship the memory adapter?" No, for real money; it is a test and demo double with no durability. Trap: believing a green memory run covers the production path.

Evidence: `MemoryStore`, `JdbcAdapterTest` (each variant), `SchemaScriptAdapterTest` (clean), `VariantContractTest`, item 23, [10-TESTING.md](10-TESTING.md).

### Q-60 How do you speak about results you have not measured?

Analogy: a weather forecaster says "70 percent chance of rain", not "it rained". The forecast is useful because it is labelled as one, and because it says what would make it wrong.

Answer: use the labels this course uses and always attach the reason. PREDICTED: a direction or value derived from reasoning, with the case that would invalidate it ("the four variants are within noise per persistence mode; this would be wrong if one variant holds a lock longer, uses a different pool size or logs more per request"). ESTIMATE: arithmetic from stated inputs (4N + 2 snapshot elements). ILLUSTRATIVE: a worked number to teach a mechanism, never a result. ASSUMPTION: an input you chose (Hikari pool 10, Tomcat 200 threads, default durability). UNVERIFIED: depends on a framework or tool behaviour not confirmed by running it (Spring Boot 4, ArchUnit 1.4.1). Never write "faster", "passes" or "verified" about an unexecuted thing; write "PREDICTED to pass" and name the command that will settle it, with the blank table that will receive the result. In an interview the same discipline sounds like: "I expect X because of Y, I would measure it with Z, and I would be surprised if W."

Follow-up and trap: "What if the interviewer wants a number?" Give the estimate with its inputs and say what dominates. Trap: a confident number with no inputs; the listener cannot tell it from a measurement, which is the failure this course exists to avoid.

Evidence: [17-VERIFICATION.md](17-VERIFICATION.md), [11-PERFORMANCE.md](11-PERFORMANCE.md) sections 1, 9 and 13, the `GENERATION / NOT EXECUTED` status line of every document.

### Q-61 What does it cost to reverse the decision later?

Analogy: changing the foundation is cheap before the walls go up and expensive after the roof. The cost grows with what has been built on the choice.

Answer: reversal cost follows the number of places that know the decision. Layered to inner-ring: the service and model must lose their Spring imports (10 import lines in this lab's service and model, and the transaction placement changes from annotations to an explicit scope or decorator): small at this size, large in a real service where `@Transactional` and `@Service` are everywhere. Hexagonal to layered: you would collapse ports into repositories and remove the decorator; code deletion is easy, but you lose the memory adapter that doubles as a test fake. Between the inner-ring styles the reversal is mostly renaming and moving packages, because the use case is a function over ports in all three (the four variants share one behaviour and one test suite). The cheap-to-reverse parts are code layout and rules; the expensive ones are the contract (clients), the schema, and the idempotency semantics, which are the same in all four. This is exactly why the contract suite and the schema are shared: they are the real commitments and the styles are the replaceable part.

Follow-up and trap: "What would make reversal impossible?" A framework type leaking into the contract or a shared database schema nobody owns. Trap: pricing reversal in files; price it in the number of teams and clients that must change.

Evidence: `ContractSuite`, `schema.sql` (per variant), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), items 1, 8.

### Q-62 An incident: every transfer answers 500. How do you find the cause?

Analogy: a car that will not start. Before you strip the engine, check that the fuel switch was not left off by whoever drove it last.

Answer: read the symptom first. Every error body has the three-field shape and `internal_error` is a deliberately vague 500 with a constant message, so the cause is in the server log, not in the response ([12-SECURITY.md](12-SECURITY.md) section 4.5). Ask in order: (1) Is it ALL transfers or some? All, including the first after a restart, points at configuration or injected state. (2) Is lab mode on (`GET /lab/info` answers 200 instead of 404)? If a failure point is ARMED (`AFTER_DEBIT` or `AFTER_CREDIT`), every transfer ends in a rollback and an `internal_error`; the injected failure stays armed until `POST /lab/failure?at=NONE` or `POST /lab/reset`. (3) Is the database reachable (jdbc mode: pool exhausted, wrong password in `PB_DB_PASSWORD`, schema missing)? Health and the log will say. (4) Did a deployment change the contract (a rename in a record that is serialised directly, Q-47)? The real incident process is [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md); the point here is that the armed seam is a plausible cause and also the reason the lab endpoints must never be reachable in a real environment.

Follow-up and trap: "How would you prevent it?" Lab endpoints disabled by default and absent from production builds, an alert on the 5xx ratio, and a startup log line that states the lab mode. Trap: restarting the process first: a restart clears an armed point (it is sticky until `NONE`, a reset or a restart) but also erases the evidence, and in memory mode it erases the data too.

Evidence: `FaultPoint`, `LabController`, `ApiExceptionHandler` (the `internal_error` branch, present in all four variants), ADR-011, S06-02, S06-06, S06-11, ST1 below.

### Worked example ST1: the lab was left on (staff)

ILLUSTRATIVE. A reviewer runs the hexagonal variant with `pocketbank.lab.enabled=true`, forgets that an earlier session ran `POST /lab/failure?at=AFTER_CREDIT`, and posts the standard transfer.

1. Observation: HTTP 500 `{"status":500,"error":"internal_error","message":"..."}` with a constant message; no stack trace in the body.
2. Hypothesis from the shape alone: the use case threw a non-domain exception (domain failures have their own codes such as `insufficient_funds`), so the transaction has already rolled back.
3. Check state: `GET /lab/info` answers 200 and lists the armed point (if lab mode were off the answer would be 404 `not_found`, which settles that the seam cannot be armed). `GET /audit/summary` is still `balanced` and unchanged, because the rollback undid the debit and the credit (`aFailureAfterTheCreditRollsEverythingBackIncludingTheTransferRowAndTheLedger` in layered is the same property).
4. Fix: `POST /lab/failure?at=NONE`, then retry the same key: the key was never stored (its transfer row rolled back), so the retry is a first execution and succeeds, with the id caveat of A1 (a gap on jdbc, none on memory).
5. Follow-up actions, ranked: make lab mode off by default in every packaged configuration; log the lab state at startup; never expose these endpoints beyond loopback ([12-SECURITY.md](12-SECURITY.md) section 4.6); consider an expiry on the armed state.

What to say: the shape of the response says WHICH class of failure; the lab endpoints say whether the failure was invited; the rollback property says nothing was lost.

### Worked example ST2: design review of "@Transactional on the onion domain service" (staff)

ILLUSTRATIVE. A pull request adds `@Transactional` to `TransferDomainService` in the onion variant "to save the `UnitOfWork` plumbing".

1. What breaks mechanically: the domain ring would import `org.springframework.transaction.annotation.Transactional`, so `innerRingsAreFrameworkFree` (and `modelIsSelfContained` if the model were touched) fails: the onion test reports the rule with its `because` text.
2. What breaks conceptually: the domain service is a bean only if a framework scan makes it one; today it is a plain class created by `AppConfig`, so the annotation would also need an annotation-driven bean, binding the core to the container, and it would put the transaction in a class with no repository calls (the application service coordinates them), so the proxy would wrap the wrong thing.
3. What it costs to refuse: the explicit unit-of-work call and the `UnitOfWork` interface (owned by the domain ring, implemented by `SpringUnitOfWork`); the lab already pays this and the memory adapter reuses the interface for snapshot rollback.
4. A fair counter-proposal: if the team does not want the plumbing, the honest alternative is the layered style, with its costs (Q-35), not a half-way onion whose rule test is switched off.
5. Process: the rule has a reason and a probe; to change it, change the rule and the ADR first, not the code behind it.

What to say: the annotation is not the problem; where it sits is, and the architecture test is the reviewer who never gets tired.

### Worked example ST3: the five-minute pitch to a review panel (staff)

ILLUSTRATIVE. The panel asks: "Four styles, one use case; what did you learn and what do you recommend?"

1. Minute 1, the frame: same HTTP contract, same schema semantics, one shared black-box contract suite of 48 tests; four independent apps (ports 20601 to 20604); layered needs PostgreSQL, the others run on memory or jdbc. Nothing here was executed: everything is PREDICTED.
2. Minute 2, what differs and can be counted: Spring imports in the inner rings (10 against 0), files (46, 73, 59, 69 main files), tests that need no container, and where the transaction is declared (annotation, port in the use-case ring, decorator in the composition root, interface in the domain ring).
3. Minute 3, what does not differ: behaviour and, PREDICTED, throughput. The real costs are small and named: indirection, mapping, memory snapshot O(state), ordered row locks, one connection per transfer ([11-PERFORMANCE.md](11-PERFORMANCE.md)).
4. Minute 4, what I would not trust: counts as scores (Q-58), memory tests as database evidence (Q-59), a green architecture test as a review (Q-44), and any number from one laptop.
5. Minute 5, recommendation and its conditions: choose by the five questions of Q-51; enforce the choice with rules plus probes; keep the contract and schema as the commitments; and list the open gaps first (no authentication, key scope, mutable ledger, no expiry: items 4, 5, 12 and the idempotency items).

What to say: I recommend a process, not a winner: write the criterion, predict, measure, and label what is still a prediction.

## Part C - Closing self-test

Cover the answers and say them aloud.

| Tier | Question | Pointer |
|---|---|---|
| Basic | Which layer may import which, and in which direction do arrows point? | Q-01 to Q-04 |
| Basic | What are the four statuses a transfer can produce and what does the replay header mean? | Q-10 to Q-14, B1 |
| Intermediate | Why must the lock order be ascending and what does it prevent? | Q-24, I2 |
| Intermediate | Where does the transaction begin in each variant? | Q-18, Q-38 to Q-41 |
| Advanced | What can a memory test not prove? | Q-40, Q-43, A1 |
| Advanced | Write a rule and its probe. | Q-45, A3 |
| Staff | Name the first five security changes and justify the order. | Q-56 |
| Staff | How do you talk about an unmeasured claim? | Q-60 |

Rules for yourself: every number you say needs a label; every comparison needs a criterion; every claim of "tested" needs the command that tests it and the place where the result is recorded; and anything in this document that says "reading" or UNVERIFIED stays unproven until the commands in [10-TESTING.md](10-TESTING.md) are run on the Mac.
