# 03 - Architecture (Week 05, PayPlay)

Status: GENERATED / NOT EXECUTED. The diagrams describe the architecture read from the generated code and tests; nothing was compiled, started, tested or measured.
All numbers are ILLUSTRATIVE, ASSUMPTION or PREDICTED. Framework behaviour that was never observed (Spring Boot 4, Spring 7, Tomcat 11, Jackson 3, the
JDK `HttpClient`, JDK virtual threads) is marked UNVERIFIED or "verify on the Mac" with a check ID from [17 Verification](17-VERIFICATION.md).
Every component named "SIMULATED" stands for a system that would be separate in production. Where the code and the design brief disagree, this document
describes the code and says so.

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [04 Concepts](04-CONCEPTS.md) | [06 Code walkthrough](06-CODE-WALKTHROUGH.md) |
[07 Configuration](07-CONFIGURATION.md) | [09 Scenarios](09-SCENARIOS.md) | [10 Testing](10-TESTING.md) | [12 Security](12-SECURITY.md) |
[14 Cloud mapping](14-CLOUD-MAPPING.md) | [18 Technology comparisons](18-TECHNOLOGY-COMPARISONS.md) | [21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md) |
[ADR index](adr/README.md) | foundation: [ARCHITECTURE_CATALOG](../../00-foundation/ARCHITECTURE_CATALOG.md), [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md),
[CLOUD_EQUIVALENCE](../../00-foundation/CLOUD_EQUIVALENCE.md), [TECHNOLOGY_DECISION_MATRIX](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md)

Contents: 1 Drivers, 2 C4 context, 3 C4 containers, 4 C4 components and package map, 5 Dependency direction and `ArchitectureRulesTest`, 6 Ports, adapters and
the decorator chain, 7 Request flow of a payment, 8 The payment state machine, 9 Sequence: failover, 10 Sequence: UNKNOWN then reconcile, 11 Sequence: UPI async
confirmation (webhook and `waitMs`), 12 Refund flow, 13 Webhook decision table, 14 Idempotency and concurrency model, 15 Pattern-to-class mapping, 16 SOLID and
GRASP mapping, 17 Legacy versus refactored engine, 18 Composition root and bean cycle, 19 In-memory model, 20 Failure modes, 21 Alternatives and trade-offs,
22 Where each architecture question is answered.

---

## 1. Architectural drivers

| Driver | Consequence for the design |
|---|---|
| A new provider must not touch the orchestration | `ProviderBlueprint` per provider found by component scan, `ProviderFactory` builds by name, `PaymentService` knows only ports (ADR-004, ADR-005, ADR-010) |
| A duplicate request must never charge twice | Idempotency key plus request fingerprint, an order-level duplicate guard under a per-order lock, one `merchantRef` per payment (ADR-011) |
| A provider that does not answer is not a provider that failed | An explicit UNKNOWN state, no blind retry, reconciliation against the provider's own ledger (ADR-012) |
| Failing over must never double charge | Failover only on `NOT_PROCESSED`, never after `UNKNOWN`; the retry and circuit-breaker patterns are deliberately not built (ADR-013) |
| An asynchronous provider must not dictate the client contract | `ACCEPTED_PENDING`, a signed webhook, and an optional bounded synchronous wait `waitMs` 0..5000 (ADR-014) |
| Lifecycle rules must be checkable | A State pattern with one class per status and an exhaustive 8 x 10 table test (ADR-007) |
| Observers must never break a payment | A synchronous event bus that catches and counts listener exceptions (ADR-008) |
| The design must be demonstrable against a bad one | A coupled legacy engine behind the same facade, lab only, defective on purpose (ADR-015) |
| Safe by default, flawed on request | Loopback only, strict JSON, secrets only through environment and mode-600 files, `/lab/**` answers 404 unless lab mode (ADR-016) |
| Nothing may need Docker or a database | In-memory state, in-process vendor simulators, one JVM on 127.0.0.1:20501 (ADR-001) |
| Money must be exact | `long` minor units, INR only, integer fee arithmetic rounded down (ADR-002) |

Quality attribute ranking for this week: correctness (no duplicate or lost charge), then explicit uncertainty (UNKNOWN is a first-class answer), then
changeability (add a provider, add a method, change a rule in one place), then speed.

---

## 2. C4 level 1: system context

```mermaid
flowchart TB
    SHOP["Shopper (SIMULATED by curl and lab scripts)"]
    MER["Merchant back office (SIMULATED by curl: refunds, reconciliation)"]
    OP["Lab operator (you) with scripts, scenarios and the lab Cli"]
    PP["PayPlay payment gateway: REST API, webhook endpoint, in-memory payments"]
    V1["CardCo card processor (SIMULATED in-process)"]
    V2["UpiNet UPI collect gateway (SIMULATED in-process, asynchronous)"]
    V3["Walletly wallet API (SIMULATED in-process, NOT idempotent)"]
    V4["ZenPay card processor (SIMULATED in-process, optional)"]
    SHOP -->|"POST /api/v1/payments with Idempotency-Key, GET status"| PP
    MER -->|"POST /api/v1/payments/{id}/refunds, POST /api/v1/admin/reconcile with X-Admin-Token"| PP
    OP -->|"start, stop, seed, inject vendor modes, read /lab/stats"| PP
    PP -->|"charge, refund, status query (vendor-specific vocabulary)"| V1
    PP --> V2
    PP --> V3
    PP --> V4
    V2 -.->|"asynchronous confirmation, signed with HMAC-SHA256, POST /webhooks/upinet semantics"| PP
```

There is no external system: the shopper, the merchant, the four vendors and the webhook sender are all local stand-ins, every address is `127.0.0.1`,
and no network, TLS or DNS is exercised (known defect 2, 17 section 8 item 2). The vendors are plain Java objects in the same JVM; the "network" between the
gateway and a vendor is a method call, the "timeout" is a `Future.get` with a deadline, the "webhook" is a call to the facade with a signed body. A real deployment
adds HTTPS clients, vendor credentials, a durable store and a queue, see [14 Cloud mapping](14-CLOUD-MAPPING.md).

---

## 3. C4 level 2: containers

```mermaid
flowchart LR
    subgraph clients["Clients (SIMULATED)"]
        CURL["curl, used by scripts and scenarios"]
        CLI["lab Cli: duplicates, webhook, timeline, changecost (JDK only, loopback guard)"]
    end
    subgraph jvm["One PayPlay JVM: java -jar target/payplay.jar, 127.0.0.1:20501, Tomcat embedded"]
        WEB["api: filters, controllers, exception handler"]
        ENG["engine behind PaymentFacade: PaymentService (refactored, default) or LegacyPaymentProcessor (lab only)"]
        PROV["provider layer: registry, factory, adapters, decorators, routing, fees"]
        VEND["provider.vendor: four in-process vendor simulators plus one scheduler thread"]
        OBS["observer: event bus and four listeners"]
        CFG["config: composition root, properties, startup checks, in-process webhook emitter, lab reset"]
    end
    RUN[(".run/: app.pid, port, lab, engine, routing, providers, webhook-secret, admin-token, logs, results")]
    SCRIPTS["scripts/*.sh and scenarios/*.sh"]
    CURL --> WEB
    CLI --> WEB
    WEB --> ENG
    ENG --> PROV
    PROV --> VEND
    ENG --> OBS
    VEND -.->|"WebhookEmitter (interface), called from the scheduler thread"| CFG
    CFG -.->|"signs the body, calls PaymentFacade.webhook"| ENG
    SCRIPTS -->|"java -jar, java -cp target/classes, curl"| jvm
    SCRIPTS --> RUN
```

| Container | Process | Port | Technology | Owns |
|---|---|---|---|---|
| PayPlay application | `java -jar target/payplay.jar` (Spring Boot repackaged) | 20501 on 127.0.0.1 | Java 21, Spring Boot 4.0.0 (UNVERIFIED, C-01), Spring MVC on embedded Tomcat, Jackson 3 | Payments, idempotency entries, event ids, vendor ledgers, counters; all in heap |
| Lab `Cli` | `java -cp target/classes com.senior.payplay.lab.Cli <command>` | none (client) | JDK `HttpClient`, `javax.crypto.Mac`, no Jackson, no Spring | `duplicates`, `webhook`, `timeline`, `changecost` |
| `scripts/` and `scenarios/` | bash 3.2 compatible, curl | none | bash, curl (secrets only through `-K -` stdin config) | Start and stop, secrets in `.run/` mode 600, twelve scenarios S05-01..S05-12 |

State lives only in the heap of the running JVM (ADR-001). A restart forgets payments, idempotency keys and webhook event ids and re-creates the fixture
(orders O1 = 99900, O2 = 250000, O3 = 4950 minor units of INR). One instance at a time: there is no shared store, so two instances would not share idempotency.

---

## 4. C4 level 3: components and the package map

All packages are below `com.senior.payplay` (154 main Java files, 9397 lines, counted with `wc -l`; files per package in the table).

| Package | Files / lines | Content | Pattern or principle shown |
|---|---|---|---|
| (root) | 1 / 27 | `PayPlayApplication` | Indirection: only starts the container |
| `domain` | 11 / 515 | `PaymentMethod`, `PaymentStatus`, `PaymentTrigger`, `Payment` (aggregate), `PaymentEvent`, `Refund`, `Order`, `OrderCatalog`, `PaymentRequest` (Builder), `PayPlayException`, `IllegalTransitionException` | Information Expert, Creator, High Cohesion, Builder |
| `domain.state` | 11 / 302 | `PaymentState`, `AbstractPaymentState`, `PaymentStates`, `CreatedState`, `PendingState`, `UnknownState`, `SucceededState`, `PartiallyRefundedState`, `DeclinedState`, `FailedState`, `RefundedState` | State, Polymorphism, Flyweight-like registry |
| `idempotency` | 1 / 157 | `IdempotencyRegistry` with the nested `Claim` | Pure Fabrication |
| `observer` | 8 / 338 | `PaymentListener`, `PaymentDomainEvent`, `PaymentEventBus`, `AuditTrailListener`, `ReceiptListener`, `Receipt`, `CounterListener`, `FaultyListener` | Observer |
| `port` | 9 / 254 | `ChargePort`, `RefundPort`, `StatusPort`, `PaymentProvider`, `ProviderCapabilities`, `ProviderCharge` (Builder), `ProviderRefund`, `ProviderResult`, `ProviderCodes` | Interface Segregation, Dependency Inversion, Protected Variations |
| `provider` | 13 / 769 | `ProviderBlueprint`, `ProviderFactory`, `ProviderRegistry`, `AbstractProviderAdapter`, `CardCoAdapter`, `UpiNetAdapter`, `WalletlyAdapter`, `ZenPayAdapter`, four `*Blueprint`, `WebhookEmitter` | Factory, Adapter, Template Method, Open/Closed, Liskov |
| `provider.vendor` | 24 / 983 | `VendorSimulators`, `CardCoClient`, `UpiNetGateway`, `WalletlyApi`, `ZenPayClient`, `VendorLedger`, `VendorControl`, `VendorSupport`, `VendorMode`, `VendorSnapshot`, vendor request, response and exception types (each vendor has its OWN shapes) | The adaptees (deliberately incompatible APIs) |
| `provider.decorator` | 3 / 266 | `TimeoutGuardProvider`, `MeteredProvider`, `ProviderMetrics` | Decorator |
| `provider.routing` | 8 / 211 | `RoutingMode`, `RoutingRequest`, `RoutingStrategy`, `ByMethodRouting`, `FailoverRouting`, `LowestFeeRouting`, `SwitchableRouting`, `RoutingSupport` | Strategy |
| `provider.fee` | 3 / 61 | `FeePolicy`, `FlatFee`, `PercentFee` | Strategy |
| `core` | 13 / 1418 | `PaymentFacade`, `PaymentService`, `Transitions`, `WebhookProcessor`, `Reconciler`, `PaymentStore`, `WebhookSigner`, `RequestValidation`, `Errors`, `StrictJson`, `ViewMapper`, `PayCommand`, `RefundCommand` | GRASP Controller, Facade, Dependency Inversion, SRP |
| `core.method` | 6 / 178 | `MethodHandler`, `RegexMethodHandler`, `CardHandler`, `UpiHandler`, `WalletHandler`, `MethodHandlers` | Strategy, Template Method in miniature |
| `core.view` | 9 / 67 | records `PaymentView`, `PayResult`, `RefundView`, `RefundResult`, `PaymentEventView`, `WebhookResult`, `ReconcileItem`, `ReconcileReport`, `ProviderView` | Read models |
| `legacy` | 1 / 414 | `LegacyPaymentProcessor` | The anti-example |
| `lab` | 9 / 1184 | `Cli`, `Args`, `Http`, `Json`, `Loopback`, `DuplicatesCommand`, `WebhookCommand`, `TimelineCommand`, `ChangeCostCommand` | Command dispatcher (tooling) |
| `api` | 16 / 1342 | `PaymentController`, `ProviderController`, `AdminController`, `WebhookController`, `LabController`, `LabDisabledController`, `RequestIdFilter`, `NoStoreFilter`, `RequestStatsFilter`, `BodyLimitFilter`, `BodyReader`, `ApiExceptionHandler`, `ApiErrors`, `ErrorBody`, `Limits`, `Responses` | Thin Controller |
| `config` | 8 / 911 | `ServiceBeans`, `PayPlayProperties`, `StartupChecks`, `InProcessWebhookEmitter`, `LabResetService`, `LabVendors`, `PatternCatalog`, `ServiceStats` | Indirection, composition root, Pure Fabrication |

Differences from the design brief, found by reading the files: the core has more collaborators than the brief lists (`Transitions`, `WebhookProcessor`,
`Reconciler`, `PaymentStore`, `Errors`, `StrictJson`, `ViewMapper`), `ProviderCodes` exists in `port`, there is a fourth filter `NoStoreFilter`, `LabVendors` and
`PatternCatalog` live in `config`, and the vendor package has the helpers `VendorLedger`, `VendorControl` and `VendorSupport`.

### 4.1 Component diagram

```mermaid
flowchart TB
    subgraph web["api (thin Controller, filters, error mapping)"]
        F["RequestIdFilter, NoStoreFilter, RequestStatsFilter, BodyLimitFilter"]
        PC["PaymentController, ProviderController, AdminController, WebhookController, LabController or LabDisabledController"]
        BR["BodyReader (strict JSON), ApiExceptionHandler, ApiErrors"]
    end
    subgraph core["core (orchestration, no vendor, no web)"]
        FAC["PaymentFacade (interface)"]
        PS["PaymentService"]
        TR["Transitions"]
        WP["WebhookProcessor"]
        RC["Reconciler"]
        ST["PaymentStore (payments, id sequences, per-order and per-payment locks)"]
        MH["core.method: MethodHandlers, CardHandler, UpiHandler, WalletHandler"]
        VAL["RequestValidation, Errors, WebhookSigner, StrictJson, ViewMapper"]
    end
    subgraph dom["domain and domain.state (no foreign imports)"]
        PAY["Payment aggregate, PaymentRequest builder, OrderCatalog"]
        STA["PaymentState and the eight state classes"]
    end
    IDEM["idempotency: IdempotencyRegistry"]
    OBS["observer: PaymentEventBus, AuditTrailListener, ReceiptListener, CounterListener, FaultyListener"]
    subgraph ports["port (the abstraction the core depends on)"]
        PP["PaymentProvider = ChargePort + RefundPort + StatusPort"]
        PR["ProviderResult, ProviderCharge, ProviderCapabilities, ProviderCodes"]
    end
    subgraph prov["provider (Factory, Adapter, Template Method, Decorator, Strategy)"]
        REG["ProviderRegistry"]
        FACT["ProviderFactory and the four *Blueprint classes"]
        AD["AbstractProviderAdapter and four adapters"]
        DEC["TimeoutGuardProvider, MeteredProvider, ProviderMetrics"]
        RT["RoutingStrategy: ByMethod, Failover, LowestFee, SwitchableRouting"]
        FEE["FeePolicy: FlatFee, PercentFee"]
    end
    VEND["provider.vendor: CardCoClient, UpiNetGateway, WalletlyApi, ZenPayClient, VendorSimulators (SIMULATED vendors)"]
    LEG["legacy: LegacyPaymentProcessor (lab only)"]
    CFG["config: ServiceBeans (composition root), StartupChecks, InProcessWebhookEmitter, LabResetService"]
    PC --> FAC
    FAC -.->|"implemented by"| PS
    FAC -.->|"implemented by (lab)"| LEG
    PS --> TR
    PS --> WP
    PS --> RC
    PS --> ST
    PS --> MH
    PS --> VAL
    PS --> IDEM
    PS --> REG
    PS --> RT
    TR --> OBS
    TR --> PAY
    PAY --> STA
    REG --> PP
    RT --> PP
    AD -.->|"implements"| PP
    DEC -.->|"implements and wraps"| PP
    AD --> VEND
    FACT --> AD
    FACT --> DEC
    LEG --> VEND
    VEND -.->|"WebhookEmitter"| CFG
    CFG --> FACT
    CFG --> PS
    CFG --> LEG
```

Reading the diagram: the arrows that cross from `core` towards the right stop at `port`. Nothing in `core` has an arrow to `provider.vendor`; that absence is what
`ArchitectureRulesTest` asserts (section 5). The only arrow from `provider.vendor` back to the application is the `WebhookEmitter` interface, implemented in `config`.
`provider.vendor` is deliberately the only package that knows the vendors' vocabularies (`00` and `51`, `ACCEPTED`, `WalletDebitResult`, `PAID`).

---

## 5. Dependency direction and `ArchitectureRulesTest`

Dependency Inversion is not left to discipline: `ArchitectureRulesTest` (plain JUnit, 7 tests, no ArchUnit) reads every `.java` file under `src/main/java/com/senior/payplay`
with `java.nio`, extracts every reference of the form `com.senior.payplay.<package>.<Type or *>` (an `import` line or a fully qualified name in code; comment lines are
skipped, so Javadoc cannot trip a rule and a qualified name cannot hide a violation) and asserts these rules:

| Rule (test method) | Package that must not refer to | Forbidden targets |
|---|---|---|
| `domainAndDomainStateImportNothingFromOtherProjectPackages` | `domain`, `domain.state` | every project package except `domain` and `domain.state` |
| `coreDoesNotKnowVendorsLegacyTheWebLayerConfigurationOrTheLab` | `core` and its sub-packages | `provider.vendor`, `legacy`, `api`, `config`, `lab` |
| `portImportsOnlyDomainAndTheFeePolicies` | `port` | everything except `port`, `domain`, `provider.fee` |
| `vendorSimulatorsKnowNeitherCoreNorTheWebLayerNorLegacy` | `provider.vendor` | `core`, `api`, `legacy` |
| `theWebLayerDoesNotReachIntoVendorsOrLegacy` | `api` and its sub-packages | `provider.vendor`, `legacy` |
| `theSourceTreeIsPresentAndEveryCheckedPackageHasFiles` | (guard) | the tree must exist, at least 30 files, every checked package has files, at least one reference was recognised, so no rule passes vacuously |
| `theReferenceExtractorSeesImportsAndQualifiedNamesAndSkipsComments` | (guard) | the extractor itself is tested on a text with imports, a static import, a wildcard, a qualified name and three kinds of comment |

```mermaid
flowchart BT
    domain["domain, domain.state"]
    port["port"]
    fee["provider.fee"]
    obs["observer"]
    idem["idempotency"]
    prov["provider (registry, factory, adapters, blueprints)"]
    deco["provider.decorator"]
    rout["provider.routing"]
    vend["provider.vendor (SIMULATED vendors)"]
    core["core (orchestration)"]
    leg["legacy (lab only)"]
    api["api (web layer)"]
    cfg["config (composition root)"]
    lab["lab (Cli, JDK only)"]
    port --> domain
    port --> fee
    obs --> domain
    idem --> domain
    core --> domain
    core --> port
    core --> obs
    core --> idem
    core --> prov
    core --> rout
    prov --> port
    deco --> port
    rout --> port
    rout --> prov
    prov --> deco
    prov -.->|"cycle allowed by the rules (defect 25)"| vend
    vend -.->|"WebhookEmitter only"| prov
    leg --> core
    leg --> vend
    api --> core
    api --> cfg
    cfg --> core
    cfg --> prov
    cfg --> rout
    cfg --> vend
    cfg --> leg
    cfg --> obs
    cfg --> idem
```

Honest limits of the rules, so that nobody over-reads the test:

- Rules are about packages, not about types. `core` depends on the concrete class `provider.ProviderRegistry` and on `provider.routing.RoutingStrategy`, not only on `port`:
  the abstraction the orchestration really iterates is `port.PaymentProvider`, but its lookup object is a concrete class. The test does not forbid that and it is a deliberate
  simplification (a small interface in `core` would remove it).
- `provider` and `provider.vendor` refer to each other (the blueprints and adapters import the vendor clients; `VendorSimulators` and `UpiNetGateway` import
  `provider.WebhookEmitter`). No rule forbids that cycle (17 section 8 item 25).
- `legacy` may import `core` (it implements `PaymentFacade`, uses `Errors` and the view records) and `provider.vendor` (that is the point of the anti-example). `api` reaches `config`
  (`ServiceStats`, `PayPlayProperties`); no rule forbids that.
- `api` may not import `provider.vendor` or `legacy`, so a controller can never call a vendor or pick an engine; the engine is injected as `PaymentFacade` by `config.ServiceBeans`.
- Check the claim yourself: a text search of `core` for the words cardco, upinet, walletly and zenpay and for `import com.senior.payplay.provider.vendor` found no match when the
  files were read for this document; `bash scripts/tool.sh changecost --root .` prints the same measure as `core_provider_mentions` and `core_vendor_imports`
  (PREDICTED 0 and 0; not executed).

---

## 6. Ports, adapters and the decorator chain

The core sees one abstraction, composed from three narrow ports (Interface Segregation) so that a client needing only reconciliation could depend on `StatusPort` alone:

```mermaid
classDiagram
    class ChargePort {
        <<interface>>
        +charge(ProviderCharge) ProviderResult
    }
    class RefundPort {
        <<interface>>
        +refund(ProviderRefund) ProviderResult
    }
    class StatusPort {
        <<interface>>
        +queryStatus(String merchantRef) ProviderResult
    }
    class PaymentProvider {
        <<interface>>
        +name() String
        +capabilities() ProviderCapabilities
    }
    class AbstractProviderAdapter {
        <<abstract, Template Method>>
        +charge(c) final
        +refund(r) final
        +queryStatus(ref) final
        #validate(c)
        #toVendorRequest(c)
        #callVendor(q)
        #translate(c, r)
        #afterTranslate(c, t)
        #executeRefund(r)
        #executeQuery(ref)
        #isConnectionFailure(e)
    }
    class CardCoAdapter
    class UpiNetAdapter
    class WalletlyAdapter
    class ZenPayAdapter
    class TimeoutGuardProvider {
        <<Decorator>>
    }
    class MeteredProvider {
        <<Decorator>>
    }
    PaymentProvider --|> ChargePort
    PaymentProvider --|> RefundPort
    PaymentProvider --|> StatusPort
    AbstractProviderAdapter ..|> PaymentProvider
    CardCoAdapter --|> AbstractProviderAdapter
    UpiNetAdapter --|> AbstractProviderAdapter
    WalletlyAdapter --|> AbstractProviderAdapter
    ZenPayAdapter --|> AbstractProviderAdapter
    TimeoutGuardProvider ..|> PaymentProvider
    MeteredProvider ..|> PaymentProvider
    MeteredProvider o-- TimeoutGuardProvider : wraps
    TimeoutGuardProvider o-- AbstractProviderAdapter : wraps
```

The object that `PaymentService` actually calls is `Metered(TimeoutGuard(adapter))`, assembled by `ProviderFactory.build` from the blueprint's bare adapter:

```mermaid
flowchart LR
    CORE["PaymentService charge loop"] --> M["MeteredProvider: counts calls and outcomes in ProviderMetrics"]
    M --> G["TimeoutGuardProvider: virtual-thread executor, Future.get(timeoutMs), cancel(true) on timeout"]
    G --> A["Adapter: validate, toVendorRequest, callVendor, translate, afterTranslate"]
    A --> V["Vendor client (SIMULATED): own request, response and exception types"]
```

Vocabulary translation done by each adapter (the vendor shapes never leave `provider`):

| Provider | Vendor call | Vendor answer | Translated to |
|---|---|---|---|
| `cardco` (`CardCoAdapter`) | `authorizeAndCapture(CardCoRequest)` | code `00` / `51` / `14` / `91` | APPROVED / DECLINED (reason `insufficient_funds`) / DECLINED `invalid_instrument` / UNKNOWN `provider_timeout` |
| `cardco` | `lookup(ref)` | `00` / `51` / `25` | APPROVED / DECLINED / NOT_PROCESSED `no_record` |
| `upinet` (`UpiNetAdapter`) | `collect(UpiCollectRequest)` | `ACCEPTED` / `REJECTED` | ACCEPTED_PENDING / DECLINED `invalid_instrument` |
| `upinet` | `status(ref)` | `PENDING` / `SUCCESS` / `FAILED` / `UNKNOWN_REF` | ACCEPTED_PENDING / APPROVED / DECLINED `declined_by_payer` / NOT_PROCESSED `no_record` |
| `walletly` (`WalletlyAdapter`) | `debit(WalletDebit)` | `WalletDebitResult(ok, txnId, errorCode)` | APPROVED / DECLINED `insufficient_balance` / UNKNOWN `provider_timeout` (code `timeout`) / DECLINED `invalid_instrument` |
| `walletly` | `txnState(ref)` | `DEBITED` / `REFUSED` / `NONE` | APPROVED / DECLINED `refused` / NOT_PROCESSED `no_record` |
| `zenpay` (`ZenPayAdapter`) | `pay(ZenPayOrder)` | `ZenPayResult` status `PAID` / `REJECTED` / `TIMEOUT` | APPROVED / DECLINED / UNKNOWN `provider_timeout` |
| any | vendor "down" exception (`CardCoUnavailableException`, `UpiNetUnreachableException`, `WalletlyDownException`, `ZenPayConnectionException`) | thrown | charge and refund: NOT_PROCESSED `provider_down`; status query: UNKNOWN `provider_down` |
| any | any other `RuntimeException` | thrown | UNKNOWN `provider_error` |

Why the status query answers UNKNOWN (not NOT_PROCESSED) when the vendor is down: "no record" and "could not ask" are different facts. Treating an unreachable vendor as "nothing was
charged" would let reconciliation mark a possibly charged payment FAILED. Reconciliation therefore leaves such a payment unchanged.

---

## 7. Request flow of a payment, from controller to vendor and back

### 7.1 The web layer in front of the engine

| Order | Component | Does | Rejection |
|---|---|---|---|
| 1 | `RequestIdFilter` (order HIGHEST+10) | Echoes a valid `X-Request-Id` (1-64 of `[A-Za-z0-9_-]`) else a UUID; stores it as a request attribute | none |
| 2 | `NoStoreFilter` (HIGHEST+15) | `Cache-Control: no-store` on every `/api/v1` and `/webhooks` response, errors included | none |
| 3 | `RequestStatsFilter` (HIGHEST+20) | in-flight gauge, status counts for `/api/v1/**` and `/webhooks/**` (not `/lab`, not `/actuator`) | none |
| 4 | `BodyLimitFilter` (HIGHEST+30) | POST under `/api/v1/` and `/webhooks/`: no `Content-Length` gives 411 `length_required` (tolerated only for a body-less `POST /api/v1/admin/reconcile`); declared length above 4096 gives 413 `payload_too_large`; decided from the header alone, before any token or JSON check | 411, 413, 400 `invalid_request` for a non-numeric length |
| 5 | `PaymentController.pay` | `BodyReader.requireJson` (415 `unsupported_media_type`), `readBytes` (re-checks 4096 bytes), `readObject` (strict: 400 `malformed_json` for syntax, duplicate key or invalid UTF-8; 400 `invalid_request` for unknown property, missing property, wrong type), then `checkKey` (400 `invalid_idempotency_key`), then `parseWait` (400 `invalid_wait`) | see left |
| 6 | `PaymentFacade.pay(PayCommand)` | the engine; a `PayPlayException` anywhere is turned into the error body by `ApiExceptionHandler` | engine codes |
| 7 | `PaymentController` | maps the `PayResult` to 201 (final), 202 (CREATED, PENDING, UNKNOWN), or 200 with `Idempotent-Replay: true`; `Location: /api/v1/payments/{id}` on 201 and 202 | none |

The body shape is checked before the `Idempotency-Key` (a request with a bad key and a bad body answers `invalid_request`; 17 section 8 item 24).

### 7.2 The engine: `PaymentService.pay` in the order of checks of brief 3.1

| Step | Code | What | Failure (status, `error`) | Side effects before it |
|---|---|---|---|---|
| 1 | `RequestValidation.requireKey`, `requireWait` | key regex `^[A-Za-z0-9._-]{8,64}$`, waitMs 0..5000 (second line of defence behind the controller) | 400 `invalid_idempotency_key`, 400 `invalid_wait` | none |
| 2 | `validate` | required fields; order exists; currency `INR`; amount 1..10000000; amount equals the order total; method known; instrument grammar (`MethodHandler.validate`); provider hint registered and capable; routing gives at least one candidate; fee of the first candidate; SHA-256 fingerprint | 400 `invalid_request`, 404 `unknown_order`, 400 `invalid_currency`, 400 `invalid_request`, 422 `amount_mismatch`, 400 `unsupported_method`, 400 `invalid_instrument`, 400 `unsupported_provider`, 422 `provider_not_capable`, 422 `no_provider_for_method` | none |
| 3 | `idempotency.claim("pay", key, fingerprint)` | atomic `putIfAbsent`; a duplicate waits for the first request's payment id | 422 `idempotency_key_reused` (same key, other fingerprint), 503 `request_in_progress` (wait over), 409 `idempotency_abandoned` | a claim exists |
| 4 | `createUnderOrderGuard` | under `synchronized (store.orderLock(orderId))`: `guardOrder`, then `new Payment(...)`, `store.add` | 409 `order_already_paid`, 409 `payment_in_progress` | the claim is abandoned in `finally` |
| 5 | `transitions.publish("payment.created", ...)` | event on the bus; lock already released | none | a CREATED payment exists |
| 6 | `charge` | candidate loop outside any lock: `assignProvider`, `SENT` on the first candidate, `candidate.charge(request)`, `NOT_PROCESSED` with a next candidate publishes `payment.failover`, otherwise `applyOutcome` | a bug (a `RuntimeException` escaping) is caught: payment FAILED `internal_error`, 500 `internal_error` | provider called |
| 7 | `idempotency.complete("pay", key, paymentId)` | releases the waiting duplicates; `settled = true` | none | waiters see the id |
| 8 | `awaitConfirmation(payment, waitMs)` | only when `waitMs > 0` and the status is PENDING: `payment.awaitSettled(waitMs)` on the payment monitor | none (a timeout simply returns the still PENDING view) | none |

`applyOutcome` maps the final provider answer to a trigger with `tryApply`, which returns null instead of throwing when a webhook already decided the payment:

| Provider outcome | Trigger | New status | `failureCode` |
|---|---|---|---|
| APPROVED | `PROVIDER_SUCCESS` | SUCCEEDED | (none) |
| DECLINED | `PROVIDER_DECLINE` | DECLINED | the result code, for example `insufficient_funds` |
| NOT_PROCESSED (last candidate) | `PROVIDER_FAILURE` | FAILED | the result code, for example `provider_down` |
| UNKNOWN | `PROVIDER_TIMEOUT` | UNKNOWN | (none) |
| ACCEPTED_PENDING | (none) | stays PENDING | (none) |

```mermaid
sequenceDiagram
    autonumber
    participant C as Client (curl, SIMULATED)
    participant F as Filters (id, no-store, stats, body limit)
    participant PC as PaymentController
    participant PS as PaymentService
    participant IR as IdempotencyRegistry
    participant ST as PaymentStore
    participant RT as SwitchableRouting
    participant P as Metered(TimeoutGuard(CardCoAdapter))
    participant V as CardCoClient (SIMULATED)
    participant BUS as PaymentEventBus
    C->>F: POST /api/v1/payments (Idempotency-Key, JSON body)
    F->>PC: id set, size and length accepted
    PC->>PC: media type, strict JSON, key, waitMs
    PC->>PS: pay(PayCommand)
    PS->>PS: validate (order, currency, amount, method, instrument, hint, routing)
    PS->>RT: route(RoutingRequest)
    RT-->>PS: candidates [cardco]
    PS->>IR: claim("pay", key, fingerprint)
    IR-->>PS: fresh
    PS->>ST: orderLock(O1), guardOrder, add(Payment PAY-000001 CREATED)
    PS->>BUS: payment.created
    PS->>P: charge(ProviderCharge merchantRef=PAY-000001)
    P->>V: authorizeAndCapture(CardCoRequest) on a virtual thread
    V-->>P: code 00
    P-->>PS: APPROVED
    PS->>BUS: payment.state_changed CREATED->PENDING via SENT
    PS->>BUS: payment.state_changed PENDING->SUCCEEDED via PROVIDER_SUCCESS
    PS->>IR: complete("pay", key, PAY-000001)
    PS-->>PC: PayResult(created=true, replayed=false)
    PC-->>C: 201 SUCCEEDED, Location, Cache-Control no-store, X-Request-Id
```

In the happy path the order of events on the bus is `payment.created`, then `payment.state_changed` (CREATED->PENDING via SENT), then `payment.state_changed`
(PENDING->SUCCEEDED via PROVIDER_SUCCESS); the same bus subscribers also see, in this order, the audit trail, the receipt listener (one receipt `RCT-000001`), the counter
listener and the faulty listener (disabled by default).

---

## 8. The payment state machine (State pattern)

The table is the contract of brief 3.2. It is implemented by eight stateless singleton classes (`CreatedState` .. `RefundedState`) that each declare only their own `targetOf(trigger)`
in a `switch`; `AbstractPaymentState` derives `accepts` and `next` once, so a state can never accept a trigger without a target. `Payment.apply` calls `state.next(t)` first
(which throws `IllegalTransitionException`, 409 `illegal_transition`, before any mutation), then swaps the state, stamps `updatedAt`, appends a `PaymentEvent` with the next `seq`
(from 1) and calls `notifyAll()` so `awaitSettled` waiters wake.

```mermaid
stateDiagram-v2
    [*] --> CREATED
    CREATED --> PENDING : SENT
    CREATED --> FAILED : PROVIDER_FAILURE
    PENDING --> SUCCEEDED : PROVIDER_SUCCESS or RECONCILED_SUCCESS
    PENDING --> DECLINED : PROVIDER_DECLINE or RECONCILED_DECLINE
    PENDING --> FAILED : PROVIDER_FAILURE or RECONCILED_FAILURE
    PENDING --> UNKNOWN : PROVIDER_TIMEOUT
    UNKNOWN --> SUCCEEDED : PROVIDER_SUCCESS or RECONCILED_SUCCESS
    UNKNOWN --> DECLINED : PROVIDER_DECLINE or RECONCILED_DECLINE
    UNKNOWN --> FAILED : PROVIDER_FAILURE or RECONCILED_FAILURE
    SUCCEEDED --> PARTIALLY_REFUNDED : REFUND_PARTIAL
    SUCCEEDED --> REFUNDED : REFUND_FULL
    PARTIALLY_REFUNDED --> PARTIALLY_REFUNDED : REFUND_PARTIAL
    PARTIALLY_REFUNDED --> REFUNDED : REFUND_FULL
    DECLINED --> [*]
    FAILED --> [*]
    REFUNDED --> [*]
```

The transition table, exactly as `PaymentStateTableTest` types it (19 accepted cells of 80; every other cell throws `IllegalTransitionException`):

| From \ Trigger | SENT | PROVIDER_SUCCESS | PROVIDER_DECLINE | PROVIDER_FAILURE | PROVIDER_TIMEOUT | RECONCILED_SUCCESS | RECONCILED_DECLINE | RECONCILED_FAILURE | REFUND_PARTIAL | REFUND_FULL |
|---|---|---|---|---|---|---|---|---|---|---|
| CREATED | PENDING | - | - | FAILED | - | - | - | - | - | - |
| PENDING | - | SUCCEEDED | DECLINED | FAILED | UNKNOWN | SUCCEEDED | DECLINED | FAILED | - | - |
| UNKNOWN | - | SUCCEEDED | DECLINED | FAILED | - | SUCCEEDED | DECLINED | FAILED | - | - |
| SUCCEEDED | - | - | - | - | - | - | - | - | PARTIALLY_REFUNDED | REFUNDED |
| PARTIALLY_REFUNDED | - | - | - | - | - | - | - | - | PARTIALLY_REFUNDED | REFUNDED |
| DECLINED | - | - | - | - | - | - | - | - | - | - |
| FAILED | - | - | - | - | - | - | - | - | - | - |
| REFUNDED | - | - | - | - | - | - | - | - | - | - |

Count: CREATED 2 + PENDING 7 + UNKNOWN 6 + SUCCEEDED 2 + PARTIALLY_REFUNDED 2 = 19. Two properties worth defending: UNKNOWN does not accept `PROVIDER_TIMEOUT` (a second
timeout adds no knowledge), and the three terminal states accept nothing, so a late webhook can never rewrite history.

Who fires each trigger in the running code:

| Trigger | Fired by | Condition |
|---|---|---|
| `SENT` | `PaymentService.charge` | first candidate only, right before the first provider call |
| `PROVIDER_SUCCESS` | `applyOutcome` (APPROVED) or `WebhookProcessor` (`payment.succeeded`) | |
| `PROVIDER_DECLINE` | `applyOutcome` (DECLINED) or `WebhookProcessor` (`payment.declined`) | `failureCode` = result code, or `provider_declined` from a webhook |
| `PROVIDER_FAILURE` | `applyOutcome` (NOT_PROCESSED on the last candidate), `failInternally`, `WebhookProcessor` (`payment.failed`, `failureCode` `provider_failed`) | `failInternally` is the only way CREATED reaches FAILED (a bug before `SENT`) |
| `PROVIDER_TIMEOUT` | `applyOutcome` (UNKNOWN) | from PENDING only |
| `RECONCILED_SUCCESS`, `RECONCILED_DECLINE`, `RECONCILED_FAILURE` | `Reconciler.resolve` | the vendor answered APPROVED, DECLINED, or NOT_PROCESSED (no record); the failure code is `not_found_at_provider` for the last |
| `REFUND_PARTIAL`, `REFUND_FULL` | `Payment.addRefund` (called by `PaymentService.refundLocked`) | `REFUND_FULL` when the refunded total equals the captured amount |

`PaymentStatus.terminal()` is DECLINED, FAILED, REFUNDED. `PaymentStatus.settled()` is everything except CREATED, PENDING and UNKNOWN: UNKNOWN is deliberately not settled,
so `awaitSettled` keeps waiting on it and the order guard keeps blocking a second payment of the order.

---

## 9. Sequence: failover (only when the provider certainly did nothing)

Setup (scenario S05-04, PREDICTED): `zenpay` enabled (`bash scripts/start.sh --lab --providers cardco,upinet,walletly,zenpay`), routing `FAILOVER`, vendor `cardco` in mode DOWN.
`FailoverRouting` returns every capable provider ascending by name: CARD gives `[cardco, zenpay]`.

```mermaid
sequenceDiagram
    autonumber
    participant PS as PaymentService.charge
    participant CC as Metered(Guard(CardCoAdapter))
    participant CV as CardCoClient (DOWN, SIMULATED)
    participant ZP as Metered(Guard(ZenPayAdapter))
    participant ZV as ZenPayClient (SIMULATED)
    participant BUS as PaymentEventBus
    PS->>PS: i=0 assignProvider(cardco), apply SENT (CREATED to PENDING)
    PS->>CC: charge(PAY-000001)
    CC->>CV: authorizeAndCapture
    CV--xCC: CardCoUnavailableException (connection refused)
    Note over CC: the adapter recognises the vendor's own down exception
    CC-->>PS: NOT_PROCESSED provider_down
    PS->>BUS: payment.failover cardco->zenpay after provider_down
    PS->>PS: i=1 assignProvider(zenpay), no second SENT
    PS->>ZP: charge(PAY-000001)
    ZP->>ZV: pay(ZenPayOrder)
    ZV-->>ZP: PAID
    ZP-->>PS: APPROVED
    PS->>BUS: payment.state_changed PENDING->SUCCEEDED via PROVIDER_SUCCESS
```

Rules encoded in `PaymentService.charge`, in this exact statement: `if (result.outcome() == ProviderResult.Outcome.NOT_PROCESSED && hasNext)`. Consequences:

- DECLINED never fails over (a business no is final). UNKNOWN never fails over: the first provider may have charged, a second charge would be a double charge (ADR-013).
- With a single candidate or on the last candidate, NOT_PROCESSED becomes `PROVIDER_FAILURE` and the payment ends FAILED with `failureCode` `provider_down`.
- The payment records the provider that handled the last attempt (`provider` = `zenpay`), but `fee` stays the first candidate's `feeFor(amount)` (1998 for `cardco` at 99900, not
  1000): a documented simplification, `PaymentView.fee` is computed once at creation.
- `merchantRef` is the payment id for every candidate. That is safe here only because the first provider certainly did nothing.

---

## 10. Sequence: UNKNOWN, then reconcile

Setup (scenario S05-05, PREDICTED): default configuration with `--timeout-ms 300` (or the default 800 ms), instrument `tok_card_late_001`. CardCo's `late` keyword RECORDS the
approved charge first and answers after 1500 ms, so the guard times out while the vendor already holds a charge.

```mermaid
sequenceDiagram
    autonumber
    participant C as Client
    participant PS as PaymentService
    participant G as TimeoutGuardProvider
    participant V as CardCoClient (late, SIMULATED)
    participant R as Reconciler
    C->>PS: POST /payments (key A, tok_card_late_001)
    PS->>G: charge(PAY-000001)
    G->>V: authorizeAndCapture on a virtual thread
    V->>V: ledger.recordChargeOnce (the charge now exists at the vendor)
    V->>V: sleep 1500 ms
    G->>G: Future.get(timeout) throws TimeoutException
    G->>V: future.cancel(true), the vendor's sleep is interrupted
    G-->>PS: UNKNOWN provider_timeout
    PS->>PS: apply PROVIDER_TIMEOUT (PENDING to UNKNOWN), no failover
    PS-->>C: 202 UNKNOWN (Location /api/v1/payments/PAY-000001)
    C->>PS: POST /payments (key A again)
    PS-->>C: 200 UNKNOWN, Idempotent-Replay true, vendor charges still 1
    C->>PS: POST /payments (key B, same order)
    PS-->>C: 409 payment_in_progress (the order guard sees UNKNOWN)
    C->>R: POST /api/v1/admin/reconcile with X-Admin-Token
    R->>G: queryStatus(PAY-000001)
    G->>V: lookup(PAY-000001)
    V-->>G: code 00 (the recorded charge)
    G-->>R: APPROVED
    R->>PS: apply RECONCILED_SUCCESS (UNKNOWN to SUCCEEDED), publish reconcile.resolved
    R-->>C: 200 ReconcileReport examined 1, resolved 1, ledgerMismatches empty
```

The other UNKNOWN shape is `tok_card_timeout_001`: the vendor sleeps 5000 ms and records nothing (an interrupt aborts it). The guard still answers UNKNOWN, but reconciliation finds
no record (`lookup` code `25` becomes NOT_PROCESSED `no_record`) and applies `RECONCILED_FAILURE`: the payment ends FAILED with `failureCode` `not_found_at_provider`, vendor charges 0.
Both shapes look the same to the client until reconciliation runs, which is the point: UNKNOWN is information, not an error.

Reconciliation algorithm (`Reconciler.run`): examine payments in status PENDING or UNKNOWN whose age is at least `payplay.reconcile.min-age-ms` (default 0); ask the provider
(`queryStatus(paymentId)`; any exception or null becomes UNKNOWN); APPROVED, DECLINED, NOT_PROCESSED resolve with a `tryApply` (a payment decided meanwhile by a webhook is left alone and
counted in `stillUnknown`; known defect 17); ACCEPTED_PENDING and UNKNOWN leave it unchanged. After that, `ledgerMismatches` compares every payment that has a provider and a decided
status with the vendor's own answer and reports `paymentId=PAY-000001 gateway=FAILED vendor=APPROVED` lines. Reconciliation runs only when called (known defect 4) and one status query
per decided payment is made on each call (a degraded vendor can therefore produce false mismatch lines, 17 section 8 item 16).

---

## 11. Sequence: UPI asynchronous confirmation, the webhook and `waitMs`

UpiNet answers `ACCEPTED` at once and confirms later. The gateway turns that into a payment that stays PENDING until a signed callback (or reconciliation) decides it, and offers an
optional bounded synchronous wait for clients that prefer one answer.

```mermaid
sequenceDiagram
    autonumber
    participant C as Client
    participant PS as PaymentService
    participant UA as Metered(Guard(UpiNetAdapter))
    participant UG as UpiNetGateway (SIMULATED)
    participant SCH as upinet scheduler thread (one daemon thread)
    participant EM as InProcessWebhookEmitter
    participant WP as WebhookProcessor
    participant P as Payment
    C->>PS: POST /payments?waitMs=3000 (method UPI, ok001@payplay)
    PS->>P: apply SENT (CREATED to PENDING)
    PS->>UA: charge(PAY-000001)
    UA->>UG: collect(UpiCollectRequest)
    UG->>SCH: schedule confirm after 200 ms (1500 ms for slow)
    UG-->>UA: ACCEPTED
    UA-->>PS: ACCEPTED_PENDING
    Note over PS: applyOutcome does nothing, the payment stays PENDING
    PS->>PS: complete the idempotency claim
    PS->>P: awaitSettled(3000) waits on the payment monitor
    SCH->>UG: confirm: ledger.recordChargeOnce, pending.remove
    SCH->>EM: emit("upinet", {"eventId":"evt-1-PAY-000001","merchantRef":"PAY-000001","event":"payment.succeeded"})
    EM->>EM: sign body (HMAC-SHA256, lower-case hex)
    EM->>WP: PaymentFacade.webhook(provider, signature, bytes)
    WP->>WP: verify signature, strict parse, find payment, seen-event check, provider check
    WP->>P: apply PROVIDER_SUCCESS (PENDING to SUCCEEDED), notifyAll
    P-->>PS: awaitSettled returns true
    PS-->>C: 201 SUCCEEDED (about 200 ms PREDICTED, never measured)
```

Variants (all PREDICTED, see [09 Scenarios](09-SCENARIOS.md) S05-07):

| Case | Gateway behaviour | Client sees |
|---|---|---|
| `ok001@payplay`, `waitMs` absent | no wait | 202 PENDING at once; a later `GET` shows SUCCEEDED after about 200 ms |
| `slow001@payplay`, `waitMs=3000` | waits about 1500 ms | 201 SUCCEEDED |
| `slow001@payplay`, `waitMs=300` | the wait ends before the confirmation | 202 PENDING, SUCCEEDED later |
| `fail001@payplay` | confirmation is `payment.declined` | ends DECLINED, `failureCode` `provider_declined` |
| `never001@payplay` | the vendor records the success and never emits (a lost callback) | PENDING until `POST /api/v1/admin/reconcile`, which resolves it SUCCEEDED (`queryStatus` answers APPROVED) |

Cost of the synchronous face: `waitMs` holds one request thread for up to 5000 ms per waiting request (Tomcat platform thread by default). It is a bounded wait, not a free one; the
alternative is to answer 202 and let the client poll or receive a callback. The idempotency claim is completed before the wait, so a duplicate of a waiting request is answered as a
replay at once with the current state (PENDING), not queued behind the first. The webhook path is exactly the same code whether the callback comes from the in-process emitter or from an
HTTP `POST /webhooks/upinet` (`WebhookController` passes the raw bytes; the HMAC must be computed over the bytes as sent). Under the legacy engine the in-process emitter still calls
`facade.webhook`, which answers 404 `not_found` and increments `webhooks.rejected` (17 section 8 item 23).

---

## 12. Refund flow

```mermaid
sequenceDiagram
    autonumber
    participant C as Merchant (curl)
    participant PC as PaymentController
    participant PS as PaymentService
    participant IR as IdempotencyRegistry
    participant ST as PaymentStore
    participant P as Payment
    participant PR as Metered(Guard(adapter))
    participant BUS as PaymentEventBus
    C->>PC: POST /api/v1/payments/PAY-000001/refunds (Idempotency-Key, amount, reason)
    PC->>PS: refund(RefundCommand)
    PS->>PS: key, payment id and existence, amount at least 1, reason 1..100
    PS->>IR: claim("refund", key, fingerprint of paymentId, amount, reason)
    IR-->>PS: fresh
    PS->>ST: refundLock(PAY-000001).lock() (held across the provider call)
    PS->>P: status SUCCEEDED or PARTIALLY_REFUNDED? amount at most refundable?
    PS->>ST: refundIdFor(key, fingerprint) gives RFD-000001 (stable for a retry)
    PS->>PR: refund(ProviderRefund merchantRef=PAY-000001, refundRef=RFD-000001, amount)
    PR-->>PS: APPROVED
    PS->>P: addRefund under the payment monitor (REFUND_PARTIAL or REFUND_FULL)
    PS->>BUS: payment.state_changed, then refund.completed
    PS->>IR: complete("refund", key, RFD-000001)
    PS->>ST: unlock
    PS-->>C: 201 RefundView (200 plus Idempotent-Replay true for a replay)
```

Refund rules in the order the code applies them: (1) key regex 400; payment id regex 400 `invalid_payment_id`; payment exists 404 `payment_not_found`; amount integer at least 1, 400
`invalid_refund_amount`; reason 1..100 characters, 400 `invalid_request`; (2) claim: replay 200 / 422 `idempotency_key_reused`; (3) under the per-payment refund lock: status must be SUCCEEDED or
PARTIALLY_REFUNDED (409 `invalid_refund_state`), amount not above `refundable()` (422 `refund_exceeds_captured`); (4) the provider call: DECLINED gives 422 `refund_declined`, any
outcome other than APPROVED gives 502 `provider_unavailable` with nothing recorded and the claim abandoned, so the client may retry with the same key and the same `refundRef` (vendors
deduplicate refunds by `refundRef`). `Payment.addRefund` re-checks the same three rules under the payment monitor, so even a caller that bypassed the service could never over-refund.
Known limits: the refund lock is held across the provider call (two refunds of one payment queue; 17 section 8 item 18), a timeout on a refund hides a refund that happened at the vendor until
the retry (item 9), and the three refund error texts exist twice, in `core.Errors` and as `Payment.MSG_*` (item 20).

---

## 13. Webhook decision table (`WebhookProcessor.process`)

The controller passes the raw bytes and the `X-Provider-Signature` header unparsed. The engine decides in this order:

| Step | Test | Result | Event published |
|---|---|---|---|
| 1 | provider name not registered (not enabled) | 404 `unknown_provider` | none |
| 2 | signature missing, empty, or `WebhookSigner.verify` false (HMAC-SHA256 of the raw body, lower-case hex, `MessageDigest.isEqual`) | 401 `webhook_signature_invalid` | none |
| 3 | body is not exactly a JSON object with the three string properties `eventId`, `merchantRef`, `event` (strict parser: invalid UTF-8, duplicate keys, nesting, non-string values, trailing content, extra property all refused); `event` is not one of `payment.succeeded`, `payment.declined`, `payment.failed`; ids do not match their regexes | 400 `invalid_webhook` | none |
| 4 | `merchantRef` is not a known payment | 404 `payment_not_found` (the event id is NOT remembered) | none |
| 5 | `eventId` already in this provider's seen set (`Set.add` is atomic) | 200 `duplicate` | `webhook.duplicate` |
| 6 | the payment's provider differs from the path | 200 `ignored`, reason `provider_mismatch` | `webhook.ignored` |
| 7 | the payment is already in the target status | 200 `ignored`, reason `already_applied` | `webhook.ignored` |
| 8 | apply `PROVIDER_SUCCESS`, `PROVIDER_DECLINE` or `PROVIDER_FAILURE`; the state refuses it (`IllegalTransitionException`) | 200 `ignored`, reason `already_applied` if a race made the status equal the target, else `illegal_transition` | `webhook.ignored` |
| 9 | applied | 200 `applied` with the new status | `webhook.applied`, plus `payment.state_changed` |

A provider must receive 2xx for everything authentic but not applicable, otherwise it would retry for ever; the audit event records why nothing happened. `WebhookController` feeds the
lab counters: `applied`, `duplicate`, `ignored` from the result, `rejected` from a 400, 401 or 404. Reading the code shows one detail the brief does not state: the event id is remembered
(step 5's `seen.add`) before steps 6 to 8, so an event that ends `ignored` also burns its id and a retry of it answers `duplicate`, not `ignored`. Replay defence rests on the event id only,
the store is unbounded and there is no timestamp window (known defect 3).

---

## 14. Idempotency and concurrency model

The duplicate-payment guarantee is the product of four independent mechanisms; removing any one of them breaks a named test or scenario.

| Mechanism | Where | What it prevents | Proved by (PREDICTED to pass, not executed) |
|---|---|---|---|
| Idempotency claim | `IdempotencyRegistry.claim` (`ConcurrentHashMap.putIfAbsent`, scope `pay` or `refund`) | the same client key creating two payments; ten concurrent identical requests give one payment and nine replays | `IdempotencyRegistryTest`, `IdempotencyTest`, scenario S05-03 |
| Request fingerprint | SHA-256 hex of `orderId\|amount\|currency\|method\|instrument\|providerHint` | the same key reused for a different request (422 `idempotency_key_reused`) | `IdempotencyTest`, `RequestValidationTest` |
| Order guard under a per-order monitor | `PaymentService.createUnderOrderGuard` | two different keys paying the same order at once: another SUCCEEDED, PARTIALLY_REFUNDED or REFUNDED payment gives 409 `order_already_paid`; another PENDING, UNKNOWN or CREATED one gives 409 `payment_in_progress`; a DECLINED or FAILED one does not block | `OrderGuardTest`, scenario S05-03 |
| One `merchantRef` per payment | `ProviderCharge.merchantRef` = payment id | a vendor that deduplicates by reference (CardCo, UpiNet, ZenPay) cannot create a second charge; Walletly does NOT deduplicate, so for it the three mechanisms above are the only protection | `CardCoClientTest`, `WalletlyApiTest`, `ProviderContractTest` family |

Failure handling: errors are never stored. When creation fails before a resource exists the claim is abandoned in a `finally` (`settled` flag): the entry is removed so the same key may be
retried, and waiting duplicates are released with 409 `idempotency_abandoned`. A refund that ended 502 abandons its claim the same way.

Locks, what each protects and what is deliberately NOT held:

| Lock | Scope | Held while | Never held while |
|---|---|---|---|
| `IdempotencyRegistry.Entry` monitor | one key | `complete` or `abandon` (a few instructions) | waiting for a resource id |
| `store.orderLock(orderId)` (a plain `Object` monitor) | one order | `guardOrder` plus creating and storing the `Payment` | any provider call, any listener call (the `payment.created` event is published after the block ends) |
| `Payment` instance monitor | one payment | `apply`, `addRefund`, `awaitSettled` (released while waiting), view mapping | any provider or listener call (the class calls no foreign code under its monitor) |
| `store.refundLock(paymentId)` (`ReentrantLock`) | one payment's refunds | the status check, the provider refund call and recording the refund | the charge path |
| `LabResetService` monitor | the whole lab reset | `resetAll` | requests (a reset is not atomic against in-flight requests; 17 section 8 item 19) |

Lock order is always order lock then payment monitor (`guardOrder` reads other payments' status) or refund lock then payment monitor; `Payment` never calls out, so no cycle exists. Lock-free
reads: `SwitchableRouting.mode` is one `volatile` reference read once per decision; `PaymentEventBus` iterates a `CopyOnWriteArrayList` snapshot; the seen-event-id sets are concurrent key sets.
The charge path holds no lock across the provider call, so a slow provider cannot block unrelated payments or even another payment of the same order (it only blocks the guard of that order
for the `CREATED`/`PENDING` payment, which is the intended `payment_in_progress`).

---

## 15. Pattern-to-class mapping (real classes, with the test that exercises each)

| Pattern | Classes (all exist; `GET /lab/patterns` lists them with `"exists":true` via `Class.forName`) | Where the pattern earns its place | Tests |
|---|---|---|---|
| Strategy: payment method | `core.method.MethodHandler` (interface), `CardHandler`, `UpiHandler`, `WalletHandler`, `MethodHandlers` (registry) | grammar and masking of an instrument differ per method; `PaymentService.validate` calls `methods.of(method).validate(...)` and never switches on the method | `MethodHandlersTest`, `PaymentValidationTest` |
| Strategy: routing | `provider.routing.RoutingStrategy`, `ByMethodRouting`, `FailoverRouting`, `LowestFeeRouting`, `SwitchableRouting` (strategy of strategies, runtime switchable through the volatile `RoutingMode`) | which provider, in which order; a hint always wins (`RoutingSupport.hinted`) | `RoutingStrategiesTest`, scenario S05-02 |
| Strategy: fee | `provider.fee.FeePolicy`, `FlatFee(long minor)`, `PercentFee(int basisPoints)` | pricing owned by the provider capability, read by routing and by `PaymentService.validate` | `FeePolicyTest` |
| Factory | `provider.ProviderBlueprint` (one recipe per provider, `@Component`), `ProviderFactory.build(List<String>)`, `ProviderRegistry`; also `domain.state.PaymentStates.of(status)` (a lookup of singletons) and `core.method.MethodHandlers.of` | a provider is enabled by NAME in `payplay.providers.enabled`; unknown name refused with `IllegalArgumentException` at start; adding `zenpay` changed no existing production class | `ProviderFactoryTest`, `ProviderRegistryTest`, `ExtensibilityTest`, scenario S05-01 |
| Adapter | `port.PaymentProvider` (target), `provider.CardCoAdapter`, `UpiNetAdapter`, `WalletlyAdapter`, `ZenPayAdapter` (adapters) over `provider.vendor.CardCoClient`, `UpiNetGateway`, `WalletlyApi`, `ZenPayClient` (adaptees with incompatible vocabularies) | four vendors, four shapes (`00`/`51`, `ACCEPTED`, `WalletDebitResult`, `PAID`), one port | `CardCoAdapterContractTest`, `UpiNetAdapterContractTest`, `WalletlyAdapterContractTest`, `ZenPayAdapterContractTest` |
| Template Method | `provider.AbstractProviderAdapter` (`final charge`: `validate`, `toVendorRequest`, `callVendor`, `translate`, `afterTranslate`; `final refund` and `queryStatus` with the hooks `executeRefund`, `executeQuery`; shared failure translation `failure`); in miniature `core.method.RegexMethodHandler` (`final validate`, hook `mask`) | no adapter can skip a step or translate "down" differently (Liskov by construction) | `ProviderContractTest` (the 14 inherited contract tests run once per adapter) |
| Decorator | `provider.decorator.TimeoutGuardProvider` (bounded call, `UNKNOWN provider_timeout`), `MeteredProvider` (counters), assembled as `Metered(TimeoutGuard(adapter))` by `ProviderFactory.build` | cross-cutting concerns without touching an adapter or the core; each is a `PaymentProvider` | `TimeoutGuardProviderTest`, `MeteredProviderTest`, `ProviderMetricsTest` |
| Observer | `observer.PaymentListener`, `PaymentDomainEvent`, `PaymentEventBus` (subject), `AuditTrailListener`, `ReceiptListener`, `CounterListener`, `FaultyListener`; publisher side `core.Transitions` | audit, receipt and counters react to facts; a throwing listener is caught and counted, never propagated | `PaymentEventBusTest`, `ListenersTest`, `PaymentDomainEventTest`, `ObserverAndResetTest`, scenario S05-10 |
| Builder | `domain.PaymentRequest.Builder` (validating `build()`), `port.ProviderCharge.Builder` | six loosely typed fields; an invalid request or charge cannot exist; `ProviderCharge.toString` masks the instrument | `PaymentRequestTest`, `ProviderChargeTest` |
| State | `domain.state.PaymentState`, `AbstractPaymentState`, `PaymentStates`, eight state classes; context `domain.Payment` | the lifecycle rules, exhaustively testable; no central switch over statuses | `PaymentStateTableTest` (80 cells), `PaymentTest` |
| Dependency Inversion | `port.ChargePort`, `RefundPort`, `StatusPort`, `PaymentProvider`, `core.PaymentFacade`, `provider.WebhookEmitter`; enforced by `ArchitectureRulesTest` | the core depends on abstractions it owns the shape of; vendors depend on nothing of the gateway except the emitter interface | `ArchitectureRulesTest` (7 tests) |
| Facade / GRASP Controller | `core.PaymentFacade` implemented by `PaymentService` and `LegacyPaymentProcessor`; `api.PaymentController` | one seam for the web layer, two engines behind it | `PaymentApiTest`, `LegacyEngineTest`, `LegacyParityTest` |
| Pure Fabrication | `idempotency.IdempotencyRegistry`, `core.PaymentStore`, `config.LabResetService`, `config.PatternCatalog` | technical needs with no business concept behind them | `IdempotencyRegistryTest`, `ObserverAndResetTest`, `PatternCatalogTest` |
| Flyweight-like registry | `domain.state.PaymentStates` (eight shared stateless instances) | no per-payment state object allocation | `PaymentStateTableTest` |

Pattern density is for teaching (known defect 13): in a small real gateway Builder, Template Method and a separate factory would be over-engineering; ADR-003 to ADR-010 say where each earns
its place and where it does not.

---

## 16. SOLID and GRASP mapped to real classes

### 16.1 SOLID

| Principle | Where it holds (class and mechanism) | Honest limit |
|---|---|---|
| Single Responsibility | `PaymentService` orchestrates only; webhooks live in `WebhookProcessor`, reconciliation in `Reconciler`, state announcement in `Transitions`, storage and locks in `PaymentStore`, signing in `WebhookSigner`, boundary checks in `RequestValidation`, message texts in `Errors`, shape mapping in `ViewMapper` | `PaymentService` is still 435 lines because it owns both the charge path and the refund path |
| Open/Closed | A new provider is one `*Adapter`, one `*Blueprint` (`@Component`) and one vendor client; `ZenPayAdapter` and `ZenPayBlueprint` were added without changing `PaymentService`, `ProviderFactory`, `ProviderRegistry` or any routing class (scenario S05-01, `ExtensibilityTest`) | A new payment method also touches the `PaymentMethod` enum and one `register` line in `MethodHandlers`; a new routing mode touches `RoutingMode` and the map in `SwitchableRouting` |
| Liskov Substitution | Every `PaymentProvider` (adapter or decorator) behaves the same towards the core: `AbstractProviderAdapter.charge` is `final`, so no adapter can translate failures differently; `ProviderContractTest` runs the same 14 expectations against each of the four adapters | `UpiNetAdapterContractTest` skips 2 inherited tests (`timeout` and `late` keywords do not exist for UPI; 17 section 8 item 21) |
| Interface Segregation | `ChargePort`, `RefundPort`, `StatusPort` are one method each; `PaymentProvider` composes them; `WebhookEmitter` is one method; `RoutingStrategy`, `FeePolicy`, `PaymentListener`, `MethodHandler` are narrow | `PaymentService` still depends on the composed `PaymentProvider` for all three operations |
| Dependency Inversion | `PaymentService` imports `port`, `domain`, `observer`, `idempotency`, `provider.ProviderRegistry` and `provider.routing` types only; `ArchitectureRulesTest` forbids `provider.vendor`, `legacy`, `api`, `config`, `lab` in `core`; `config.ServiceBeans` is the composition root | `core` knows the concrete `ProviderRegistry` class (section 5) |

### 16.2 GRASP

| Pattern of responsibility | Where | Why that class |
|---|---|---|
| Information Expert | `Payment.refundable()` and `Payment.addRefund` (own the amount and the refunded total), `PaymentState.targetOf` (each state knows its transitions), `OrderCatalog` (the only class that knows which orders exist), `ProviderCapabilities` (a provider declares its methods, asynchrony and fee), `MethodHandler` (owns the instrument grammar and the mask) | the data lives there, so the rule lives there |
| Creator | `PaymentService.createUnderOrderGuard` creates the `Payment` (it holds the order, the method handler, the id sequence and the clock); `ProviderFactory` creates decorated providers; `PaymentRequest.builder()` and `ProviderCharge.builder()` create values | the creator has the initialising data |
| Controller | `PaymentFacade` and `PaymentService` handle each use case entry (`pay`, `refund`, `webhook`, `reconcile`); `api.PaymentController` is the web-layer controller that only parses, delegates and maps | the web layer must not hold business rules |
| Low Coupling | controllers know only `PaymentFacade`; the vendors know only `WebhookEmitter`; `port` knows only `domain` and `provider.fee` | measured crudely by `changecost` |
| High Cohesion | `domain.state` holds only lifecycle; `observer` holds only reactions; `idempotency` one class | each package answers one question |
| Polymorphism | `PaymentState`, `RoutingStrategy`, `FeePolicy`, `MethodHandler`, `PaymentProvider`, `PaymentListener` replace `if` and `switch` on type | no `if (method.equals("CARD"))` in `core` (the legacy engine has them) |
| Pure Fabrication | `IdempotencyRegistry`, `PaymentStore`, `LabResetService`, `PatternCatalog` | technical needs without a business concept |
| Indirection | `PaymentFacade` between web and engine, `WebhookEmitter` between vendor and engine, `SwitchableRouting` between core and the three strategies, `ServiceBeans` between everything and the container | lets one side change without the other |
| Protected Variations | `ProviderResult` and `ProviderCodes` shield the core from vendor codes and exceptions; `PayPlayException` is the single business exception the web layer translates; `PaymentStatus` names are the wire vocabulary | the points where change is expected are wrapped |

`PatternCatalog` lists these groups (SOLID and GRASP included) with class names for `GET /lab/patterns`; `PatternCatalogTest` and scenario S05-11 check that every listed class exists.

---

## 17. Legacy versus refactored engine

`LegacyPaymentProcessor implements PaymentFacade` (414 lines, one class) is the first version a hurried team would write: a nested `if (method.equals("CARD")) ... else if ("WALLET") ... else` with direct
calls on `VendorSimulators`, inline fee arithmetic (`amount * 200 / 10000`), inline status strings and inline regexes. It is selected by `payplay.engine=legacy` and refused at startup
without `payplay.lab.enabled=true` (`StartupChecks`). Because it implements the same facade, the same HTTP tests and scenarios drive both engines (`LegacyEngineTest`, `LegacyParityTest`, scenario S05-06).

```mermaid
flowchart LR
    subgraph legacy["legacy engine (coupled, lab only)"]
        L1["PaymentController"] --> L2["LegacyPaymentProcessor.pay: one method"]
        L2 --> L3["if CARD: CardCoClient directly"]
        L2 --> L4["else if WALLET: WalletlyApi directly"]
        L2 --> L5["else UPI: UpiNetGateway, polls status every 50 ms for up to 2500 ms on the request thread"]
    end
    subgraph refactored["refactored engine (default)"]
        R1["PaymentController"] --> R2["PaymentFacade"]
        R2 --> R3["PaymentService (orchestration)"]
        R3 --> R4["MethodHandlers, RoutingStrategy, IdempotencyRegistry, Payment state machine"]
        R3 --> R5["PaymentProvider port"]
        R5 --> R6["Metered(TimeoutGuard(Adapter))"]
        R6 --> R7["vendor client"]
    end
```

Behaviour that differs on purpose (each is a deliberate defect of the baseline, 17 section 8 item 6, never to be fixed):

| Concern | Refactored engine | Legacy engine |
|---|---|---|
| Duplicate request | one payment, one charge, replay 200 (`IdempotencyRegistry` plus order guard) | key ignored, a fresh merchantRef `LEG-<n>` per request: N requests charge N times |
| Order amount and double payment | amount must equal the order total (422 `amount_mismatch`), order guard (409) | no check: two payments of one order can both succeed |
| Provider timeout | UNKNOWN (202), reconciliation finds the truth | FAILED: the customer retries and is charged again (`late`: vendor `charges` 2 for 2 merchant references) |
| State handling | State pattern, 19 legal transitions of 80, history in `events` | a `String status` that is overwritten, `events` always empty |
| Refund | cumulative check under `Payment.addRefund`, per-payment lock | per-call check `0 < amount <= original`, cumulative over-refund possible, check-then-act race |
| UPI | `ACCEPTED_PENDING`, signed webhook, optional bounded `waitMs` | blocks the request thread polling the vendor, then stays PENDING for ever |
| Webhook and reconcile | implemented | `webhook` is 404 `not_found`, `reconcile` returns an empty report |
| Provider list and routing | `ProviderRegistry` from configuration, three routing strategies, hint | a fixed literal of three providers, no routing, no hint, no failover |
| Validation rules | `RequestValidation` and `MethodHandler` shared | the same regexes copied inline (a rule change needs two edits) |
| Payment id | allocated after validation and the idempotency claim, inside the order guard | allocated only after validation and after the vendor call (fixed by review, so a rejected request burns no number) |

What a change costs in each engine (reading the code, not measured):

| Change | Refactored engine | Legacy engine |
|---|---|---|
| Add provider ZenPay for cards | `ZenPayAdapter`, `ZenPayBlueprint`, `ZenPayClient` and its types (new files), one name in `payplay.providers.enabled`; zero edits in `core`; routing picks it up through `ProviderRegistry.supporting` | a new branch or a conflict inside the CARD branch of `pay`, the CARD branch of `refund`, the fixed list in `providers()`, a new fee line; there is no routing to choose between two card providers |
| Change a fee rule | one `FeePolicy` instance in one adapter's `ProviderCapabilities` | the inline arithmetic in `pay` plus the description text in `providers()` |
| Change the timeout handling | `TimeoutGuardProvider` (one class, all providers, all three operations) | the `Future` and `catch (TimeoutException ...)` block is copied in the CARD and the WALLET branch |
| Add an `UNKNOWN` outcome | already modelled | needs a new status string, a changed refund rule, a reconciliation, none of which exist |

The `changecost` command prints the crude text-scan measure of this table (`core_files`, `core_lines`, `core_branches`, `core_provider_mentions`, `core_vendor_imports`, the same for `legacy`, and
`provider_files`, `provider_lines`). Reading the files for this document: the word search over `core` finds no vendor name and no vendor import; `LegacyPaymentProcessor` has 10 lines that
import a vendor type and 27 lines that mention a provider name (line counts from a text search, not the tool's occurrence counts). The tool's own output is PREDICTED, never executed:

| Measure | `core` | `legacy` | `provider` | Status |
|---|---|---|---|---|
| files | PREDICTED 13 plus sub-packages, tool counts every `.java` below `core` | 1 | tool value | BLANK until run |
| `branches` (`if (`, `else if`, `switch (`, `case `, `?`) | BLANK | BLANK | BLANK | measure on the Mac |
| `provider_mentions` | PREDICTED 0 | PREDICTED above 0 | PREDICTED above 0 | BLANK until run |
| `vendor_imports` | PREDICTED 0 | PREDICTED above 0 | PREDICTED above 0 | BLANK until run |

The numbers are an indication of coupling, not a quality metric: comments and string literals are counted, `case ` inside prose counts, a `?` in Javadoc counts. Comparing the same tool on two
designs is what carries meaning. See [21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md) for the path from the baseline to the refactor and [ADR index](adr/README.md) for ADR-015.

---

## 18. Composition root and the bean cycle

`config.ServiceBeans` builds every collaborator from the settings, so `core` only ever sees interfaces and plain values. Bean names are part of the contract (tests and `LabController` look
them up): `clock`, `orderCatalog`, `auditTrailListener`, `receiptListener`, `counterListener`, `faultyListener`, `paymentEventBus` (subscription order: audit, receipt, counter, faulty),
`idempotencyRegistry`, `webhookSigner`, `providerMetrics`, `providerFactory`, `providerRegistry`, `switchableRouting`, `paymentFacade`, `webhookEmitter`, `payPlayJsonMapper`.

```mermaid
flowchart TB
    SC["StartupChecks (InitializingBean): secrets, engine, routing, providers, ranges, loopback"]
    PROPS["PayPlayProperties (@ConfigurationProperties payplay)"]
    BP["ProviderBlueprint beans (component scan: four)"]
    VS["VendorSimulators (@Component, needs WebhookEmitter)"]
    EM["webhookEmitter: InProcessWebhookEmitter (ObjectProvider of PaymentFacade and WebhookSigner, resolved at emit time)"]
    PF["providerFactory (virtual-thread executor, timeout)"]
    PRG["providerRegistry = factory.build(enabled names)"]
    SR["switchableRouting"]
    FAC["paymentFacade: PaymentService, or LegacyPaymentProcessor when payplay.engine is legacy"]
    SC -.->|"@DependsOn startupChecks"| PF
    SC -.-> SR
    SC -.-> FAC
    BP --> VS
    VS --> EM
    PF --> BP
    PRG --> PF
    SR --> PRG
    FAC --> PRG
    FAC --> SR
    EM -.->|"lazy: ObjectProvider.getObject() at emit time"| FAC
```

The cycle that would exist with eager injection is `VendorSimulators -> WebhookEmitter -> PaymentFacade -> ProviderRegistry -> ProviderBlueprint -> VendorSimulators`. It is broken in one place:
`InProcessWebhookEmitter` holds `ObjectProvider<PaymentFacade>` and `ObjectProvider<WebhookSigner>` and resolves them only when a confirmation is emitted (check C-17, UNVERIFIED). The same lazy
resolution keeps the startup checks ahead of every bean that reads the secret.

Engine selection differs from the wording of check C-17 and of the brief ("`@ConditionalOnProperty` engine switching"): the engine is chosen by an ordinary `if ("legacy".equals(props.engine()))`
inside the `paymentFacade` bean method, which returns `LegacyPaymentProcessor` or `PaymentService`. `@ConditionalOnProperty` is used for the lab controllers (`LabController` when
`payplay.lab.enabled=true`, `LabDisabledController` when false or absent). Only the refactored engine gets the receipt lookup (`receiptListener.setPaymentLookup(service::findPayment)`).

---

## 19. In-memory model (no schema, and why)

There is no database (ADR-001): the lab runs in one JVM on one laptop, restarts must give a clean fixture, and the point of the week is the object design, not persistence. Everything below lives in
heap and disappears with the process.

```mermaid
classDiagram
    class Order {
        +String orderId
        +long amount
        +String currency
    }
    class Payment {
        +String id
        +String idempotencyKey
        +String fingerprint
        +long amount
        +PaymentMethod method
        +String instrumentMask
        +long fee
        -PaymentState state
        -String provider
        -String failureCode
        -long refundedAmount
    }
    class PaymentEvent {
        +int seq
        +PaymentStatus from
        +PaymentStatus to
        +PaymentTrigger trigger
        +String detail
        +Instant at
    }
    class Refund {
        +String refundId
        +String idempotencyKey
        +long amount
        +String reason
    }
    Order "1" --> "0..*" Payment : paid by
    Payment "1" *-- "1..*" PaymentEvent : history
    Payment "1" *-- "0..*" Refund : refunds
```

| Structure | Owner | Key | Lifetime and bound |
|---|---|---|---|
| payments by id and by order | `PaymentStore` | `PAY-000001` and `O1` | until restart or lab reset; unbounded |
| id sequences | `PaymentStore` | payment and refund `AtomicInteger`, restart at 1 on reset | until reset |
| refund id by key plus fingerprint | `PaymentStore.refundRefs` | `key\|fingerprint` | a retry after 502 reuses the same `RFD-` id |
| idempotency entries | `IdempotencyRegistry` | `(scope, key)` | no expiry, no size bound (known defect 7) |
| seen webhook event ids | `WebhookProcessor` | provider name then `eventId` | unbounded (known defect 3) |
| audit trail, receipts, counters | `AuditTrailListener`, `ReceiptListener`, `CounterListener` | payment id, type | until clear; unbounded |
| vendor ledgers | each vendor's `VendorLedger` | merchant reference | until `resetAll` |
| provider metrics, request counters | `ProviderMetrics`, `ServiceStats` | provider and operation, status | until reset |

---

## 20. Failure modes

| Failure | Detected by | Gateway behaviour | Client sees | Test or scenario (PREDICTED) |
|---|---|---|---|---|
| Vendor refuses connections (`DOWN`) | the adapter recognises the vendor's own exception | NOT_PROCESSED `provider_down`; fail over only when another candidate exists | FAILED with `failureCode` `provider_down`, or SUCCEEDED on the next provider under FAILOVER | S05-04, `FailoverTest` |
| Vendor answers after the budget (`late`) | `TimeoutGuardProvider` | UNKNOWN, no failover, vendor already charged | 202 UNKNOWN, later SUCCEEDED by reconciliation | S05-05, `ReconciliationTest` |
| Vendor never answers (`timeout`) | `TimeoutGuardProvider` | UNKNOWN, vendor recorded nothing | 202 UNKNOWN, later FAILED `not_found_at_provider` | S05-05 |
| Vendor slow (mode `SLOW`, `delayMs`) | `TimeoutGuardProvider` when above the budget | UNKNOWN when `delayMs` exceeds `payplay.provider.timeout-ms` | 202 UNKNOWN | `VendorSimulatorsTest`, `TimeoutGuardProviderTest` |
| Lost callback (`never001@payplay`) | nothing automatic | payment stays PENDING | 202 PENDING until `POST /api/v1/admin/reconcile` | S05-07, `AdminApiTest` |
| Duplicate callback | `seen.add(eventId)` | 200 `duplicate`, no second change | provider stops retrying | S05-09, `WebhookTest` |
| Forged callback | `WebhookSigner.verify` | 401, nothing changes, `webhooks.rejected` grows | 401 `webhook_signature_invalid` | S05-09, S05-12, `WebhookApiTest` |
| Late contradictory callback | the state machine | 200 `ignored` `illegal_transition` | status unchanged | S05-09 |
| A listener throws | `PaymentEventBus.publish` catch | counted in `listenerFailures`, other listeners still run | payment unaffected | S05-10, `PaymentEventBusTest` |
| A listener is slow | not detected (known defect 11) | the payment request waits | slower response | not tested |
| A bug escapes a provider | `PaymentService.pay` catch | payment FAILED `internal_error` | 500 `internal_error` | `IdempotencyTest` (the claim is released after an internal error) |
| Duplicate request while the first runs | `IdempotencyRegistry.Claim.awaitResourceId` | waits up to `payplay.idempotency.wait-ms` | 200 replay, or 503 `request_in_progress` after the wait | `IdempotencyTest` |
| Guard executor already shut down | `RejectedExecutionException` in the guard | NOT_PROCESSED `provider_closed` (shutdown only; a reconciliation would read it as no record, 17 section 8 item 17) | FAILED `provider_closed`, shutdown only | `TimeoutGuardProviderTest`, `ProviderFactoryTest` |
| JVM restart | not detected | payments, keys and event ids are gone | clients see 404 for old ids | by design (known defect 1) |
| Vendor down during reconciliation | `AbstractProviderAdapter.failure(readOnly)` | UNKNOWN `provider_down`: payment left unchanged | `stillUnknown` grows | `ReconciliationTest` |

---

## 21. Alternatives and trade-offs

| Decision | Chosen | Alternative | Why this one, and what it costs |
|---|---|---|---|
| Idempotency store | in-memory `ConcurrentHashMap` | database unique constraint on `(key)` | no database in the lab; loses durability and multi-instance safety (known defects 1 and 7); production would insert the key in the same transaction as the payment |
| Observer delivery | synchronous, failures isolated | asynchronous queue or transactional outbox | deterministic tests and ordered events; a slow listener slows the payment (known defect 11) |
| Provider timeout | a guard decorator with an explicit UNKNOWN | retry, circuit breaker, bulkhead | a blind retry of a charge can double charge (ADR-013); retries and breakers belong to Week 12 and are deliberately not built; no bulkhead means abandoned vendor calls are not limited in number (known defect 8) |
| Async confirmation | webhook plus optional bounded `waitMs`, reconciliation as the safety net | client polling only, long poll, server-sent events | one synchronous answer for simple clients at the cost of a held request thread; polling remains available |
| Failover | only on NOT_PROCESSED | failover on any error | prevents double charge; accepts that an UNKNOWN payment waits for reconciliation |
| State rules | one class per state plus an 80-cell table test | an `enum` with a `switch` | State classes scale to per-state behaviour; for eight states and one `accepts` question an enum map would be simpler (the over-engineering trade-off of known defect 13) |
| Architecture rules | a plain JUnit text scan | ArchUnit | no extra library; package-level only, and the text scan cannot see inheritance or reflection |
| Provider assembly | Spring `@Component` blueprints plus a factory | `ServiceLoader`, or a hand-written `switch` on the name | adding a provider needs no edit of an existing class; the factory must trust the blueprint name equals the provider name (checked in `build`) |
| Web error mapping | one `PayPlayException` plus `ApiExceptionHandler` | a hierarchy of exceptions | one code, one status, one message place; the domain carries an HTTP status number (protected-variations trade-off) |
| Time and ids | injected `Clock`, sequences in `PaymentStore` | `Instant.now()`, UUIDs | deterministic tests and readable ids; ids are guessable, which is fine only because the API is loopback |

Scaling evolution (design text, ILLUSTRATIVE, not implemented): a durable payments table and idempotency table with a unique key, a job that runs reconciliation on a schedule with back-off
and an alert, per-provider bulkheads and a circuit breaker, an outbox for events, a message queue between the vendor callback receiver and the engine, HTTPS clients with per-vendor credentials,
and a shared webhook secret per provider with a timestamp window. See [21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md) and [14 Cloud mapping](14-CLOUD-MAPPING.md).

---

## 22. Where each architecture question is answered

| Question | Where |
|---|---|
| Which class does what, method by method | [06 Code walkthrough](06-CODE-WALKTHROUGH.md) |
| What does each pattern teach, with analogies | [04 Concepts](04-CONCEPTS.md) |
| Which property changes which behaviour | [07 Configuration](07-CONFIGURATION.md) |
| How do I prove the idempotency, failover and reconciliation claims | [09 Scenarios](09-SCENARIOS.md) S05-03, S05-04, S05-05 and [10 Testing](10-TESTING.md) |
| What is attackable and what is mitigated | [12 Security](12-SECURITY.md) |
| What would this be on a real cloud | [14 Cloud mapping](14-CLOUD-MAPPING.md) |
| Why this decision and not another | [ADR index](adr/README.md) (ADR-001 to ADR-016) and [22 Decision defense](22-DECISION-DEFENSE.md) |
| What is unverified, and the numbered known defects | [17 Verification](17-VERIFICATION.md) section 8 and check IDs C-01 to C-20 |
