# ADR-012: Additive-only API evolution, checked by consumer-driven contract tests and a proto compatibility test

## Status

- Decision status: ACCEPTED for Week 04.
- Evidence status: GENERATED / NOT EXECUTED. Jackson 3 parsing in the checker, the strict unknown-property rejection on requests (property name and effect, C-03) and protobuf unknown-field behaviour as exercised by `ProtoCompatibilityTest` are UNVERIFIED until run. Limits: 17 section 8 items 12, 20 and 22 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-003](ADR-003-rest-json-primary-contract.md), [ADR-004](ADR-004-grpc-protobuf-second-protocol.md), [ADR-006](ADR-006-keyset-cursor-pagination.md), [ADR-007](ADR-007-uniform-error-model-and-input-validation.md).

## Context

### Business context

A partner system reads tracking and history today. The provider will add fields tomorrow (v1.1 added the courier id and the estimated delivery). If an addition can break the partner, the provider cannot ship without coordinating every consumer. The provider needs rules that make additions safe, and a test that fails when a rule is broken, before a partner does.

### Functional requirements

- Response side: adding a property is allowed and must not require a consumer change; renaming, retyping or removing a property a consumer relies on is a breaking change and needs `/api/v2` next to `/api/v1`.
- Consumer contracts list only the fields a consumer uses, with a type ([consumer-v1-tracking.json](../../contracts/consumer-v1-tracking.json), [consumer-v1-history.json](../../contracts/consumer-v1-history.json)); everything else in the response is tolerated.
- Proto side: never change or reuse a field number, only add numbers; removed fields are `reserved`; enum value 0 is UNSPECIFIED and values are only added ([parcel_tracking.proto](../../backend/grpc-contract/src/main/proto/parcelpath/v1/parcel_tracking.proto)).
- A breaking mutation (renaming `status` to `state`) must be detected by the checker, the lab tool (`contract --mutate`) and scenario S04-11.

### Non-functional requirements

- Fast checks: `ContractChecker` is plain Java on Jackson 3 (no Spring), so `bash scripts/test.sh --module core` runs them without starting a server.
- The same contract files are applied to a running MVC runtime and a running WebFlux runtime.

### Constraints

- The request side is strict: unknown properties in a POST body are rejected (typo detection), so request evolution is not additive for clients that send new fields to an old server (item 12).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Additive-only rules plus consumer contract files checked by a tolerant-reader checker, and a proto compatibility test (chosen) | Yes | Cheap, runs offline, and tests what consumers actually depend on. |
| B. Provider-only schema validation against the OpenAPI document | Yes | Catches drift between code and documentation; does not know which fields a consumer needs, so it cannot say that a removal is harmless. |
| C. A contract-testing platform (Pact and a broker) | Yes | The production-grade tool for many consumers; infrastructure and learning cost beyond a one-machine lab. |
| D. Version every change (`/v2` for each addition) | Yes | Safe, expensive: many versions to run; additive changes do not need it. |
| E. Closed schemas (`additionalProperties: false`) on the consumer side | Yes | Detects every difference, including harmless additions, which makes every addition a breaking change. |
| F. No automated check; rely on review | No | The failure shows up in a partner's production. |

Selection criteria, in order: (1) an addition cannot fail a consumer test, (2) a rename or removal always does, (3) runs offline in the unit test phase, (4) one rule set for JSON and protobuf.

## Decision

Option A.

- [ContractChecker](../../backend/core/src/main/java/com/senior/parcelpath/core/contract/ContractChecker.java): the contract is `{"name", "required": {"<path>": "<type>"}}` with types `string`, `integer`, `object`, `array`, `nullable-string` (the property must still be present). A dotted key descends into objects; `items[].seq` checks every array element (an empty array passes). JSON is parsed into plain Java values, so `1.0` is not an `integer` and `"45"` is not an `integer`. A missing, renamed or retyped field gives one failure text; a removed object is reported once (not once per child). Invalid JSON in either argument gives one failure and never throws.
- The v1 consumer contracts require `parcelId`, `status`, `origin`, `destination`, `eventCount`, `lastEvent` (with `seq`, `status`, `location`, `occurredAt`) for tracking, and `parcelId`, `items[]` (`seq`, `status`, `occurredAt`), `nextCursor` (nullable) and `limit` for history. The v1.1 additions (`courierId`, `estimatedDelivery`, `weightGrams`) are deliberately not required.
- `HttpContractSuite` (module `core`) checks the REST behaviour of the OpenAPI document against a running runtime; both runtime modules run it in their tests. It assumes a fresh fixture (`PP-000050` has 45 events) and fails after other writes unless `/lab/reset` or a restart came first (item 22).
- Proto v1.1 added `courier_id = 8` and `estimated_delivery = 9`; `ProtoCompatibilityTest` proves with the generated classes that a v1.0 payload parses with defaults for the new fields, that a v1.0 reader sees them only as unknown fields 8 and 9, that unknown field numbers and unknown enum numbers survive a re-serialisation, and that the field numbers match the documented table.
- Rule for a new field: add a component at the end of the record, fill it in `TrackingService`, add it to `openapi-v1.yaml`, add a new proto number, do not touch an existing consumer file, run `bash scripts/test.sh --module core` (the checker tests) and, for a proto change, `bash scripts/test.sh --module grpc-contract` (`ProtoCompatibilityTest` lives in that module, not in `core`), then S04-11 ([../../contracts/README.md](../../contracts/README.md)).

## Rejected alternatives and reasons

- B: complements A, does not replace it.
- C: the production answer for several independent consumers; recorded as the evolution.
- D: needless versions.
- E: turns every addition into a failure.
- F: unsafe.

## Consequences

### Positive

- Additions are free: `additiveFieldsAreTolerated` and `theV1ContractsDoNotRequireTheV11Additions` are PREDICTED to pass, and a rename is caught (`aBreakingRenameIsDetected`, `renamingStatusToStateIsDetected`).
- One vocabulary for JSON and protobuf: "never reuse a number or a name, only add".
- S04-11 runs `contract` against both runtimes and then with `--mutate`; the proto tolerance is proved by the unit test run, not by the scenario.

### Negative

- The strict request reader makes requests non-additive (item 12): a new client field sent to an old server is rejected with 400 `invalid_request`.
- A consumer contract is only as good as its author: a field the consumer reads but did not list is unprotected.
- `bash scripts/run-scenario.sh` cannot pass `--with-tests` to S04-11; run `bash scenarios/S04-11.sh --with-tests` directly (item 20).
- Semantic changes (a different meaning for the same field, a different timestamp format) are not caught by a type check.

## Risks and failure modes

- A change of the JSON order is harmless to a tolerant reader but visible to a byte-for-byte consumer; the order is the record component order (documented).
- Jackson 3 may treat a number such as `45` differently in `Object` binding (an `Integer`, `Long` or `BigInteger` is accepted by the checker; a `Double` is not): verify on the Mac (C-03).
- A checker bug that tolerates too much would hide a break; `ContractCheckerTest` (14 tests) covers nested, array and null cases.
- Skipping the contract run before a release defeats the purpose; wire `scripts/test.sh` into the release step in a real project.

## Operational burden

Low: one JSON file per consumer; a new consumer adds `consumer-v2-*.json` for itself and never edits the v1 files.

## Reversibility

HIGH for the tests; LOW for the rules once partners depend on them.

## Evidence and verification

- Tests (PREDICTED to pass, not run): `ContractCheckerTest` (14), `ContractSuiteTest` (6: `theConsumerV1TrackingContractHolds`, `theConsumerV1HistoryContractHolds`, `theLastPageOfTheHistoryAlsoSatisfiesTheContract`, `additiveFieldsAreTolerated`, `aBreakingRenameIsDetected`, `theHttpContractSuitePassesAgainstTheRunningApplication`), `ReactiveRestApiTest.theConsumerV1ContractsHoldForTrackingAndHistory`, `ProtoCompatibilityTest` (8).
- Scenario: S04-11 (default and reactive runtimes; `--mutate` detected).
- Pending check: C-03.

## Migration trigger

Reconsider if: a second consumer with a different field set appears (give it its own contract file; at that point adopt Pact or similar); request-side additions are needed (switch the reader to ignore unknown properties and rely on contract tests); a breaking change is unavoidable (publish `/api/v2`, keep v1 for a deprecation period, add a `Sunset` and migration note); semantic changes need guarding (add example-based tests).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-24 migration style: expand and contract), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md)
- [../04-CONCEPTS.md](../04-CONCEPTS.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../10-TESTING.md](../10-TESTING.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md)
- Known limitations: [17 section 8 item 12](../17-VERIFICATION.md), [item 20](../17-VERIFICATION.md), [item 22](../17-VERIFICATION.md)
