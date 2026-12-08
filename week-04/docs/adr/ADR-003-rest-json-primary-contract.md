# ADR-003: REST with JSON as the primary public contract

## Status

- Decision status: ACCEPTED for Week 04.
- Evidence status: GENERATED / NOT EXECUTED. Jackson 3 behaviour (record serialisation, `null` inclusion, property order, strict unknown-property handling) and the container-level behaviour of Tomcat 11 and Spring 7 are UNVERIFIED (checks C-03, C-04, C-15). Limits: 17 section 8 items 2, 12, 16, 17, 18 and 23 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-004](ADR-004-grpc-protobuf-second-protocol.md), [ADR-006](ADR-006-keyset-cursor-pagination.md), [ADR-007](ADR-007-uniform-error-model-and-input-validation.md), [ADR-010](ADR-010-http2-and-connection-reuse-policy.md), [ADR-012](ADR-012-additive-only-evolution-with-consumer-contract-tests.md).

## Context

### Business context

Partner systems, support tools and a future browser page read tracking. REST over JSON is what every one of them can call with `curl`, a browser or a generated client, and the response of a tracking lookup is a cacheable-in-principle resource. gRPC (ADR-004) is the second protocol for typed internal clients; it must return the same values, so one protocol has to be the reference.

### Functional requirements

- Base path `/api/v1`: `GET parcels/{id}/tracking`, `GET parcels/{id}/history?limit&cursor`, `GET parcels?status&limit&cursor`, `POST parcels/{id}/events` (header `X-Courier-Token`), `GET parcels/{id}/eta` (header `X-Deadline-Ms`), plus `GET /actuator/health`.
- JSON property order is the record component order, nulls are written as `null` (a property is never dropped), timestamps are UTC ISO-8601 with seconds and `Z`.
- Reads answer `Cache-Control: no-store`; every answer carries `X-Request-Id` (an incoming id of 1-64 characters of `[A-Za-z0-9_-]` is echoed, otherwise a UUID is generated).
- Identical behaviour on 20401 (cleartext, HTTP/1.1 and h2c), 20403 (TLS) and 20404 (WebFlux).

### Non-functional requirements

- A machine-readable description: [../../contracts/openapi-v1.yaml](../../contracts/openapi-v1.yaml) (documentation and generator input), and two consumer contracts (ADR-012).
- Predictable cost per request: no hidden fan-out; only `eta` calls another service.

### Constraints

- Verbs and status codes are used plainly (200, 201 for a new event, 200 for an idempotent replay, 4xx for client errors, 5xx for server and dependency errors); no hypermedia.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. REST + JSON as the reference contract, gRPC as an additional protocol (chosen) | Yes | Lowest barrier, inspectable with `curl`, matches D-08 for public and partner-facing APIs. |
| B. gRPC as the primary contract | Yes | Typed, small payloads, built-in deadlines; browsers need a proxy and ad hoc debugging is harder; the partner persona would need protobuf tooling. |
| C. GraphQL | Yes | Flexible selection of fields; one parcel resource with five fields per consumer does not justify a schema layer, and cost per query is harder to bound. |
| D. REST with hypermedia (HAL, JSON:API) | Yes | Self-describing links; adds media types and link semantics that obscure the network lessons. |
| E. JSON-RPC over HTTP | Yes | Simple; loses resource-oriented caching semantics and uniform status codes. |

Selection criteria, in order: (1) any partner can call it with standard tools, (2) one reference for the same-result rule of ADR-004, (3) status codes carry the meaning, (4) the contract can be checked by a consumer test (ADR-012).

## Decision

Option A.

- Controllers: [TrackingController](../../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/TrackingController.java), [CourierEventController](../../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/CourierEventController.java), [EtaController](../../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/EtaController.java) and the reactive counterparts. Query parameters are taken as raw strings so the shared validation (ADR-007) reports a contract code instead of a framework conversion error.
- The event POST reads and parses the body itself with the strict mapper (duplicate keys, trailing tokens and unknown properties rejected; fields read by JSON type so a number is never coerced into a string); order of checks: body size (411/413, in `BodyLimitFilter`), token (503/401), id, media type (415), syntax (`malformed_json`), field types and rules, transition.
- Reads are `no-store` because tracking data changes. Conditional requests (ETag) are a possible later step, not implemented.
- The same behaviour is asserted twice: `HttpContractSuite` (module `core`) runs against both runtimes (`ContractSuiteTest`, `ReactiveRestApiTest.theSharedHttpContractSuitePasses`).

## Rejected alternatives and reasons

- B: right for internal typed calls (D-08); kept as ADR-004 instead of replacing the partner-friendly contract.
- C, D, E: more machinery than five resources need.

## Consequences

### Positive

- One contract, two transports of it: S04-01 compares them over all 100 parcels.
- `curl` works for every scenario (the scripts pass the courier token through `curl -K -`, never on a command line).
- Status codes are the first thing a client branches on; the `error` string is the stable code (ADR-007).

### Negative

- JSON is larger and slower to encode than protobuf for the same data; how much depends on the workload and must be measured (S04-09 asserts only that protobuf bytes are strictly smaller).
- Tracking and history are unauthenticated and ids are sequential, so every parcel can be enumerated (17 section 8 item 2); production would use unguessable tracking numbers and rate limits.
- The strict request reader rejects unknown properties, which makes request-side evolution non-additive for a client that sends new fields to an old server (item 12; ADR-012).
- MVC and WebFlux differ in a few corners: POST to an unknown path under `/api/v1` is 405 on MVC and 404 on reactive (item 17), message texts differ (item 18), the reactive reader also accepts UTF-16 and UTF-32 bodies (item 23), container-level rejections on MVC use Boot's body (item 16).

## Risks and failure modes

- Jackson 3 may serialise records or `null` differently from the assumption (C-03); `trackingPropertiesAreWrittenInRecordComponentOrder` and the contract suite would fail first.
- A client builds paths by hand and breaks when the version changes; additive-only rules (ADR-012) and `/api/v2` for breaking changes are the defence.
- `no-store` costs repeated reads; acceptable for a lab, revisit with ETag when load matters.

## Operational burden

Low: one contract file to keep equal with the code (`openapi-v1.yaml`); `bash scripts/run-scenario.sh S04-11` and `bash scripts/test.sh --module core` exercise the compatibility rules.

## Reversibility

LOW once partners depend on it (a published REST contract is a promise); HIGH inside the lab.

## Evidence and verification

- Tests (PREDICTED to pass, not run): `RestApiTest` (17, for example `trackingOfTheSpecialParcelHasFortyFiveEvents`, `aValidIncomingRequestIdIsEchoed`, `trackingAndHistoryAreNeverCached`), `ValidationTest` (11), `CourierEventApiTest` (23), `ReactiveRestApiTest` (10), `ContractSuiteTest` (6).
- Scenarios: S04-01 (REST and gRPC return the same result), S04-02 (twelve bad inputs), S04-11 (contract evolution).
- Pending checks: C-03, C-04, C-15.

## Migration trigger

Reconsider if: a partner needs push or streaming (add gRPC streaming or events, a later week); the payload size or encode cost shows up in a measured profile (offer protobuf to more consumers); enumeration becomes a real risk (unguessable ids, rate limiting, authentication: Week 09 and later); the strict reader blocks a client (switch to ignore-unknown with the contract tests as the safety net).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-08 REST or gRPC)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../12-SECURITY.md](../12-SECURITY.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md)
- Known limitations: [17 section 8 item 2](../17-VERIFICATION.md), [item 12](../17-VERIFICATION.md), [item 16](../17-VERIFICATION.md), [item 17](../17-VERIFICATION.md), [item 18](../17-VERIFICATION.md), [item 23](../17-VERIFICATION.md)
