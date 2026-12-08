# 21 - Migration and Evolution

Status: GENERATED / NOT EXECUTED. Everything below is a plan, a set of rules or a rehearsal script derived from the code, the proto, the contracts and the scenarios; no migration described here was performed, and no command in this file was run. Numbers are ILLUSTRATIVE or ESTIMATE. Behaviour that depends on Spring Boot 4, Tomcat 11, Jackson 3, protobuf-java or macOS tooling is UNVERIFIED and marked "verify on the Mac". Defects are cited as "17 section 8 item N". The working directory for commands is `week-04`. All parcels, partners and couriers are fictional.

Related: [01-REQUIREMENTS.md](01-REQUIREMENTS.md) (exclusions), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [08-RUNBOOK.md](08-RUNBOOK.md), [09-SCENARIOS.md](09-SCENARIOS.md), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [15-LEADERSHIP.md](15-LEADERSHIP.md), [17-VERIFICATION.md](17-VERIFICATION.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [ADR-002](adr/ADR-002-in-memory-store-no-database.md), [ADR-003](adr/ADR-003-rest-json-primary-contract.md), [ADR-004](adr/ADR-004-grpc-protobuf-second-protocol.md), [ADR-006](adr/ADR-006-keyset-cursor-pagination.md), [ADR-007](adr/ADR-007-uniform-error-model-and-input-validation.md), [ADR-012](adr/ADR-012-additive-only-evolution-with-consumer-contract-tests.md), [ADR-014](adr/ADR-014-idempotent-courier-events-by-event-id.md), [../contracts/README.md](../contracts/README.md), [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md).

## 1. Purpose and the one rule

A published interface is a promise to people you cannot see. Week 04 gives ParcelPath three interfaces (REST/JSON, gRPC/Protobuf, and the lab and operational surface of scripts and ports) and one rule for changing them: ADDITIVE ONLY within a major version (ADR-012). Everything in this document is a consequence of that rule, plus the plan for the changes the rule cannot absorb.

| Change | Allowed within v1? | Mechanism |
|---|---|---|
| Add a response property | yes | tolerant readers ignore it; see section 4 |
| Add a proto field | yes, with a NEW number | section 5 |
| Add a new endpoint or RPC | yes | old clients never call it |
| Add an optional request header | yes | it must have a default that preserves old behaviour (`X-Deadline-Ms` absent means 1000 ms) |
| Add a new error code to an existing status | careful | clients that switch on codes need a default branch; announce it (section 12) |
| Rename, retype, remove a property or field | NO | needs `/api/v2` or a new proto package; section 7 |
| Change the meaning or format of an existing value | NO | same |
| Make an optional request property required, or tighten a limit | NO | breaking for existing callers |
| Reuse a proto field number | NEVER | silent data corruption; INC-05 in [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) |

## 2. What is part of the contract (inventory)

The hidden parts of a contract cause most breakage. Everything in this table is something a consumer can come to depend on.

| Surface | Contract element | Where it is written down | Guard today |
|---|---|---|---|
| REST resources | paths, methods, statuses | `contracts/openapi-v1.yaml` | `HttpContractSuite` (against a running runtime) |
| REST bodies | property names, types, nullability | OpenAPI schemas | `ContractChecker` with `consumer-v1-*.json` |
| REST requests | strict reader: unknown properties give 400 `invalid_request` (17 section 8 item 12) | OpenAPI, ADR-007 | `HttpContractSuite`, controller tests |
| Error model | `{"status","error","message"}`, 21 codes, the code is the stable part, the message is not | ADR-007 | tests per runtime; message texts differ MVC vs reactive (17 section 8 item 18) |
| Headers | `X-Deadline-Ms` (1..5000), `X-Request-Id`, `X-Courier-Token`, `Cache-Control: no-store` on tracking | OpenAPI, ADR-008, ADR-013 | tests |
| Pagination | opaque keyset cursors (`h1:<seq>`, `l1:<id>`), default limit 20, maximum 100 | ADR-006 | tests; the cursor format is NOT a contract (consumers must treat it as opaque) |
| Timestamps | UTC ISO-8601 with seconds and `Z` | contracts README rule 3 | `ContractChecker` types, unit tests |
| Ordering | history is ascending by `seq`; the list is ascending by parcel id | OpenAPI | tests |
| gRPC | package `parcelpath.v1`, messages, field numbers, enum numbers, three methods, the `error-code` trailer, 64 KiB inbound cap | `parcel_tracking.proto` | `ProtoCompatibilityTest` (8 tests) |
| Idempotency | event ingest by `eventId`: replay answers 200, a new event 201, a reused id with other content 409 `event_id_reused` | ADR-014 | tests |
| Operations | ports 20401 to 20405, script names and flags, `.run/` layout | README, 08 | `health.sh`, scenarios |

Three things are deliberately NOT promised: the order of JSON properties (the contracts README says a new record component at the end keeps the JSON order stable, which is a courtesy and not a guarantee; see the doubt in section 3.4), the text of messages, and the cursor format.

## 3. The worked example: v1 to v1.1 (the real change in this repository)

### 3.1 What changed

The release notes of the lab, written as a changelog would be:

| Surface | v1.0 | v1.1 (additive) | Evidence |
|---|---|---|---|
| REST `GET /api/v1/parcels/{id}/tracking` | partner fields: `parcelId`, `status`, `origin`, `destination`, `eventCount`, `lastEvent` (the set the v1 consumer contract lists) | new response properties `courierId`, `estimatedDelivery` (null once DELIVERED) and, according to the OpenAPI text and `TrackingView`, `weightGrams` | `contracts/openapi-v1.yaml` (`info.version: "1.1.0"`, "Added in v1.1 (additive)"), `TrackingView` javadoc |
| gRPC `TrackingReply` | fields 1..7 | `courier_id = 8`, `estimated_delivery = 9` | proto header comment, `ProtoCompatibilityTest` |
| Consumer contracts | `consumer-v1-tracking.json`, `consumer-v1-history.json` | UNCHANGED (they never listed the new properties) | contracts README rule 1 |
| Error codes, headers, cursors | unchanged | unchanged | n/a |

The proof that this was additive is two sentences long, and both are executable: (1) the unchanged v1 consumer contracts still pass against a v1.1 response (`ContractCheckerTest` builds a current response with the v1.1 additions and checks it against the old files); (2) a v1.0 protobuf payload parses with defaults for fields 8 and 9, and a v1.0 reader sees fields 8 and 9 as unknown fields without an error (`aV10PayloadParsesWithDefaultsForTheV11Fields`, `aV10ReaderSeesTheV11FieldsAsUnknownFieldsEightAndNine`). Both are UNVERIFIED until the tests run (17).

### 3.2 The recipe that the contracts README prescribes

1. Add the property to the record in `core/api` and fill it in `TrackingService`; a new component at the end of the record.
2. Add it to `openapi-v1.yaml` with an "Added in vX.Y" note and raise `info.version`.
3. Add it to the proto under a NEW number and to the gRPC mapper when the same-result rule applies (the gRPC and REST resources of the same name return the same values; an absent REST null becomes the empty string).
4. Do NOT edit an existing `consumer-v1-*.json`; create `consumer-v2-*.json` for a consumer that needs the new field.
5. Run `bash scripts/test.sh --module core` and scenario S04-11.

### 3.3 What a consumer sees (the tolerant reader in practice)

| Consumer | Reads | After v1.1 | Why |
|---|---|---|---|
| partner v1 (REST) | the 10 contract fields | unchanged behaviour | the checker and the consumer ignore unknown properties |
| partner v1 on gRPC compiled from the 1.0 proto | fields 1..7 | unchanged; fields 8 and 9 are kept as unknown fields and re-serialised if the message is forwarded | protobuf unknown-field retention (`anUnknownFieldNumberIsKeptAndSurvivesAReserialization`) |
| a new consumer | all fields | gets `courierId` and `estimatedDelivery` | it uses the new schema |
| a v1.1 client against a 1.0 server | all fields | `courier_id` and `estimated_delivery` read as empty strings | the default for a missing field; a client must treat the empty string as "absent", never as a value |
| a strict-reader consumer (fails on unknown properties) | n/a | BREAKS | this is the failure mode the tolerant-reader rule exists to prevent; document it in the partner guide (section 12) |

### 3.4 Doubts found while writing this section (not in brief section 9)

| Doubt | Detail | Consequence |
|---|---|---|
| D-21-1: `weightGrams` is called a v1.1 addition in the OpenAPI text and in `TrackingView`, but the proto header says v1.0 carried fields 1..7 of `TrackingReply`, and `weight_grams = 5` is among them | the REST addition and the proto numbering disagree about when the weight appeared | the example in this document treats `courierId` and `estimatedDelivery` as the certain v1.1 pair; `weightGrams` is flagged UNVERIFIED; a reader should not use it as a worked example of a late addition |
| D-21-2: the contracts README says a new record component at the end keeps the JSON order stable | `weight_grams` and `weightGrams` sit in the middle of the REST record (after `destination`), so the statement does not describe the actual order for that property | the order of properties must not be treated as a contract (section 2) |

## 4. Compatibility rules for REST

### 4.1 Responses (be liberal in what you accept, conservative in what you send)

| Rule | Rationale | Example |
|---|---|---|
| Add properties, never remove or rename | tolerant readers survive additions | `courierId` was added in v1.1 |
| Never change a type, including widening | JSON `1` and `1.0` are different types for a strict consumer (`1.0` is not an `integer` for `ContractChecker`) | `eventCount` stays an integer |
| A property that can be null is always PRESENT (as `null`), never omitted | omission and null are different to a strict consumer; `nextCursor` is present and null on the last page | `estimatedDelivery` is present and null for a DELIVERED parcel |
| Do not change the meaning of a value | consumers have encoded the old meaning | `status` values `CREATED`, `IN_TRANSIT`, `DELIVERED` |
| Adding a status value is NOT additive for consumers that switch on it | a new enum value reaches code that has no branch | treat as breaking unless the contract says "values may be added" (it does not say so today: the parcel status set is closed) |
| Timestamps keep one format | a parser change breaks every consumer | UTC, seconds, `Z` |
| A new error CODE under an existing status needs an announcement | clients that map codes to behaviour may fall into a default branch | section 12 |

### 4.2 Requests (stricter, and the trade-off is real)

The server rejects unknown request properties with 400 `invalid_request` (17 section 8 item 12). That catches typos, but it means request evolution is not additive in one direction: a NEW client that sends a NEW optional property to an OLD server is rejected. Two consequences for a rollout: (1) deploy the server that understands a new request property BEFORE any client that sends it; (2) a feature flag in the client (send the property only when the server version is known to accept it) is the safe pattern during a rolling update. Changing to ignore-unknown on the request side would make rollouts easier and typos silent; this is a design choice recorded as a trade-off, not a defect.

### 4.3 Headers and parameters

`X-Deadline-Ms` accepts 1..5000 with default 1000; lowering the maximum is a breaking change for any caller that sends a larger value (the server answers 400 `invalid_deadline`). Raising the maximum is additive. A new optional parameter must default to the old behaviour. `limit` on history has a default of 20 and a maximum of 100; shrinking the maximum breaks callers that ask for 100.

### 4.4 Cursors

Cursors are opaque by contract (`h1:<seq>` for history, `l1:<id>` for the list; the prefix is a version tag). The tag exists so that a future format can be recognised: a server may accept both `h1:` and `h2:` during a migration, and must keep answering an old cursor until it is out of the deprecation window. Never document the inside of a cursor to partners. A cursor must not be valid across a restart if the data changed (with the in-memory store the seq numbers are restored from the fixture, so a cursor issued before a restart can point at an event that no longer exists; the server answers a page from the next existing seq; verify the exact behaviour of an unknown seq with S04-03).

## 5. Protobuf field rules

The rules, as written in the proto header and enforced partly by `ProtoCompatibilityTest`:

| # | Rule | Why | Consequence of breaking it |
|---|---|---|---|
| P1 | Never change the NUMBER of an existing field | the number is the wire identity | old and new readers see different fields |
| P2 | Never change the TYPE of an existing field | the wire type is part of the encoding; compatible pairs exist (for example `int32`, `int64`, `uint32`, `uint64`, `bool` share varint) but changes between them truncate or reinterpret values | silent wrong values (INC-05) |
| P3 | Never reuse a number | an old payload or an old client still means the old thing | silent data corruption |
| P4 | Removed fields: `reserved 6;` and `reserved "event_count";` | forbids a future author from reusing the number or the name | a later "tidy-up" reintroduces INC-05 |
| P5 | Add fields with new numbers only | old readers keep them as unknown fields; new readers see the default from old writers | none, this is the safe path |
| P6 | Enum value 0 is always `..._UNSPECIFIED` | proto3 default for a missing value | an old payload would otherwise read as a real state |
| P7 | Enum values are only added, never renumbered | numbers are on the wire | wrong states |
| P8 | A reader must tolerate an unknown enum number | proto3 keeps the number (`UNRECOGNIZED` in Java) | an exception where a default branch was needed; `anUnknownEnumNumberParsesAsUnrecognizedWithoutAnException` |
| P9 | A default value is indistinguishable from "not set" for plain proto3 scalars | `courier_id` empty means unknown or absent | use `optional` (field presence) or a wrapper type when the difference matters, which is a NEW field, not a change |
| P10 | Do not rename a field lightly | the binary format ignores names, but JSON mapping, generated accessors (source compatibility) and logs use them | a rename is wire safe and source unsafe for consumers who regenerate |
| P11 | Never repurpose a message or an RPC name | clients bind by full method name | use a new RPC or a new package version |
| P12 | Adding a `oneof` member is additive; moving an existing field into a `oneof` is not | wire semantics of `oneof` (last one wins) | surprising merges |
| P13 | `repeated` scalars: do not switch packed and unpacked representation by hand | proto3 packs by default; parsers accept both | rarely an issue, avoid editorial changes |
| P14 | Document defaults that carry meaning | `limit` 0 means "use the default of 20" in `HistoryRequest` | a later change of the default is a behaviour change for old callers |

Worked example from this repository: `TrackingReply` v1.0 had fields 1..7 and v1.1 added `courier_id = 8` and `estimated_delivery = 9`. The ordinary rollout order is: (1) release the v1.1 server (old clients still work); (2) clients regenerate from the v1.1 proto when they want the fields; (3) nobody is forced. The reverse order (a v1.1 client against an old server) works too, with empty strings, as long as the client treats empty as absent.

What `ProtoCompatibilityTest` does and does not do: it pins field numbers and enum numbers of the CURRENT file to a table in the same repository, parses a hand-built v1.0 payload, checks unknown-field and unknown-enum behaviour, and checks the three service methods. It does NOT compare against the previously released proto, so an author who edits the file and the table in the same commit passes it (INC-05). The missing gate is a breaking-change detector against the last release, such as `buf breaking` against a tag, or `protolock`, or a plain-text descriptor diff in CI. Name the tool you adopt in an ADR; none is installed here, and none was evaluated (CONCEPTUAL).

A proto change checklist (copy into a pull request template):

```
[ ] New field has a new, never-used number (search the reserved list)
[ ] No existing number or type changed
[ ] Removed fields are reserved by number and name
[ ] Enum 0 still UNSPECIFIED; no value renumbered
[ ] Defaults documented where they carry meaning
[ ] REST resource of the same name updated, or the divergence written down
[ ] ProtoCompatibilityTest table updated by a reviewer from the consuming side
[ ] A breaking-change check against the last released proto passed (when the gate exists)
[ ] OpenAPI info.version and proto header version updated
[ ] Release note written (section 12)
```

## 6. Consumer-driven contract tests

### 6.1 How they work here

A consumer contract is a list of the fields ONE consumer depends on, with types (`consumer-v1-tracking.json`, `consumer-v1-history.json`; format in the contracts README). `ContractChecker.check(contract, actual)` returns one readable failure per missing or wrongly typed field; extra properties are ignored (tolerant reader). The same files are applied three ways: a unit test against a hand-built response (`ContractCheckerTest`), against a running MVC and a running WebFlux runtime (`HttpContractSuite` through `ContractSuiteTest` and `ReactiveRestApiTest`), and by the lab tool (`Cli contract --base URL --contracts contracts`, scenario S04-11), which also has a mutation mode that renames `status` to `state` to prove the checker can fail (`contract --mutate`, `mutation_detected=true` expected, PREDICTED).

### 6.2 Why "consumer-driven"

The provider's own schema describes what the provider CAN send; a consumer contract describes what a consumer USES. Changes that break nobody are then safe even if they violate a naive schema comparison, and changes that look harmless but break a consumer are caught. In a real organisation the consumer owns its contract file and sends it to the provider's repository (a pull request or a publish step); here the two files are authored in one repository for teaching.

### 6.3 Limits (honest)

| Limit | Detail |
|---|---|
| Shape, not meaning | a value that changes meaning with the same type passes |
| Only the cases that were sampled | the contract runs against `PP-000050`-style fixtures; a code path that returns a different shape for another parcel is not covered |
| No gRPC consumer contracts | the proto test pins numbers but there is no consumer file for gRPC clients |
| Fixture dependent | the HTTP suite assumes a fresh fixture (17 section 8 item 22) |
| Mutation test proves one rename | it proves detection of one class of break, not all |
| Tolerant on the provider side only | nothing checks that the consumer really is tolerant; add a consumer-side test that feeds a response with an extra property and an extra enum value |

### 6.4 Contract lifecycle

| Event | Action |
|---|---|
| New consumer onboards | it writes `consumer-<name>-vN-<resource>.json` with only what it reads; review it for needless fields |
| Consumer starts reading a new field | it ADDS the field to its own file in a new version of its file; the provider's CI then protects the field |
| Consumer stops reading a field | it removes the field from its file; the provider may later remove the field after the deprecation window |
| Provider wants to remove a field | search every contract file; any hit blocks the removal; contact the owner (section 12) |
| Provider wants to rename a field | add the new name beside the old one for the whole window, then remove the old one in the next major version |

## 7. REST versioning: when and how

Versioning in the path (`/api/v1/...`) is the simplest to route, cache, document and monitor; a header or media-type version is invisible in logs and in curl examples and is harder for partners to test. The cost of path versioning is two live surfaces during a migration. Within v1, additions are free. A new major version is justified only by a change the additive rules cannot express.

| Trigger for `/api/v2` | Example for ParcelPath |
|---|---|
| A property must be renamed, retyped or removed | `status` becomes an object `{code, since}` |
| A resource model changes | tracking events become a sub-resource with a different identity |
| The error model changes | a problem-details body replaces `{"status","error","message"}` |
| A semantic change of an existing value | the ETA becomes seconds instead of minutes |
| A security change that old clients cannot meet | per-courier credentials replace the shared token |

Procedure for introducing v2 (ESTIMATE of effort, not measured):

1. Write the v2 contract first (OpenAPI), review it with two consumers, and generate v2 consumer contract files.
2. Implement v2 in the same process beside v1, sharing the service layer. The domain model stays one model; v1 and v2 are two mapping layers (`TrackingView` v1 and a new v2 record). Never fork the service layer.
3. Keep v1 frozen except for security fixes; its consumer contracts remain in CI.
4. Announce the v1 deprecation date with the policy in section 12; add the `Deprecation` and `Sunset` response headers on v1 (the HTTP header names are standard drafts; UNVERIFIED in tooling support).
5. Measure v1 traffic per partner; do not turn v1 off while any partner still calls it above an agreed threshold.
6. Remove v1 routes, then the v1 mapping code, then archive the v1 contract files.

A cheaper alternative for small breaks is an opt-in flag (a new query parameter or header that selects the new shape), but every flag is a permanent combinatorial cost; prefer a real version.

## 8. Migrating a client from REST to gRPC

Reasons are in [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) (CMP-01); this section is the HOW. The two protocols return the same values (same-result rule), which is what makes a gradual migration possible. The parity tool compares them over all 100 fixture parcels: `lab parity --rest "$B" --grpc 127.0.0.1:20402 --parcels 100` (with the `lab` helper from [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), section 1).

### 8.1 Stages

| Stage | What happens | Exit criterion |
|---|---|---|
| 0 Decide | the benefit is stated (typed contract, deadlines, cancellation, payload size); the cost is stated (tooling, debugging, proxies, browsers) | an ADR; CMP-01 results of your own measurements, not this repository's PREDICTED observations |
| 1 Contract | the proto is the source of truth for gRPC clients; clients generate code from a tagged proto | the client builds from the tagged proto |
| 2 Shadow | the client keeps using REST and ALSO calls gRPC for the same parcel, compares, discards the gRPC answer | parity at 100 percent over an agreed window; differences explained |
| 3 Canary | a small share of calls (for example 5 percent, chosen by a stable hash of the parcel id so one parcel is not flapping between paths) uses gRPC as the real answer | error rate and latency of the canary no worse than REST by an agreed margin (measured, not assumed) |
| 4 Ramp | share increased in steps with a hold time at each step | each step's exit check passes |
| 5 Cutover | gRPC is the default; REST remains as the fallback | rollback path tested |
| 6 Retire | REST for that client is turned off only after the deprecation window | no traffic for the agreed period |

### 8.2 Differences a client team must handle

| Topic | REST | gRPC | Migration action |
|---|---|---|---|
| Deadline | `X-Deadline-Ms` header, 1..5000, default 1000, else 400 `invalid_deadline` | native deadline; the server uses `max(1, min(5000, remaining))`, default 1000 when none is set | set a deadline on every stub call (a stub without a deadline falls back to the server default, not to infinity) |
| Cancellation | the MVC runtime does not propagate a disconnect (17 section 8 item 7) | cancel reaches the server; the courier call is cancelled and counted in `courier.cancelled` | do not assume the REST behaviour; test with `grpc.sh --cancel-after-ms` |
| Errors | HTTP status and a JSON body with a code | gRPC status plus the REST code in the `error-code` trailer | map by trailer code first, status second |
| Absent values | JSON `null` | empty string, 0, or default | handle defaults; never treat 0 as "unknown" without checking the contract |
| Paging | `limit` and `cursor` query parameters, cursors opaque | `limit` 0 means 20; `cursor` empty for the first page | keep the cursor opaque in both |
| Idempotent writes | `POST` events with `eventId` | no RPC exists for events; courier event ingest is REST only | do not migrate the courier ingest path in this phase |
| Transport security | HTTPS on 20403 in the MVC runtimes | plaintext on 20402 only (17 section 8 item 5) | do NOT migrate clients across a network until gRPC TLS exists; loopback only |
| Message size | the server rejects a body over its limit with 413 `payload_too_large` | inbound cap 64 KiB | the same order of magnitude; verify large events |
| Observability | `curl`, browser, any proxy log | needs `grpc.sh` or a gRPC client; no reflection (17 section 8 item 5) | add tooling before the canary |
| Load balancing | per request on a layer 7 balancer | one long-lived HTTP/2 connection can pin all calls to one backend | use client-side balancing or an L7 balancer that understands HTTP/2 streams before ramping |
| Runtime support | both MVC runtimes | the reactive runtime has no gRPC (17 section 8 item 4) | a client migrating to gRPC cannot be moved onto the reactive runtime at the same time |

### 8.3 Rollback

Keep the REST path alive and the client flag-controlled. A rollback is a flag flip, not a deploy. Rehearse it before the ramp. The failure to avoid: removing the REST client code in the same release as the cutover.

## 9. Moving the platform from platform threads to virtual threads

The lab already contains both runtimes: `mvc-platform` (Tomcat with 200 platform threads, gRPC on an unbounded cached pool) and `mvc-virtual` (virtual-thread-per-task executor for gRPC and virtual threads for requests). The reactive runtime is a third path with a different programming model. The comparison and its PREDICTED behaviour are in [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) (CMP-03) and the sizing consequences in [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md). This section covers the migration.

### 9.1 Why it is a cheap change that needs expensive checks

Virtual threads change the thread bill, not the dependency's capacity. A blocked virtual thread costs memory (the stack is on the heap) rather than a platform thread; the limit on concurrent work moves from the thread pool (T) to the dependency, the heap and the connection counts. This is the lesson of S04-10, and the reason the migration needs new limits rather than only a switch.

### 9.2 Pre-flight checklist

| Check | Why |
|---|---|
| Java 21 or later in all environments | virtual threads are final in 21; the project requires Java 21 on PATH |
| Find `synchronized` blocks around blocking calls | on Java 21 a virtual thread that blocks inside `synchronized` pins its carrier; this is fixed for most cases in later JDKs (UNVERIFIED which release; check your JDK notes) |
| Find `ThreadLocal` use that assumes a small pool | virtual threads are numerous and short lived; per-thread caches become memory |
| Find native or JNI blocking and file I/O | these may pin or block the carrier |
| Review pool-based limits that were an accidental throttle | the 200-thread Tomcat pool was acting as a concurrency limit on the courier; with virtual threads nothing limits it (S04-10) |
| Add an explicit concurrency limit (semaphore or bulkhead) per dependency BEFORE the switch | the courier planner's capacity (cap 100 total in the plan, 19 section 7) must be enforced by code now |
| Check connection pool sizes | the number of simultaneous callers can jump; database pools (later) and HTTP pools must be sized for it |
| Verify metrics and thread dumps tooling | a dump of 100,000 virtual threads is large; use the JDK's JSON thread dump format (verify on the Mac) |
| Check `-Djdk.tracePinnedThreads` style diagnostics are available on your JDK | to find pinning in a load test (UNVERIFIED flag behaviour on the chosen JDK) |

### 9.3 Rollout plan

1. Run `mvc-virtual` in the lab with S04-10 and record your own numbers (this repository records none; the result tables are blank).
2. Deploy to one replica with the flag on (Boot property for virtual threads, as set by `start.sh --runtime mvc-virtual`; see 07 for the exact property name used in the lab) and compare to a platform replica under the same traffic.
3. Compare four signals: p99 of tracking, p99 of ETA, courier in-flight maximum (it will be higher: that is expected), heap and GC.
4. Enable the courier concurrency limit and repeat; the courier in-flight maximum must now stay at the limit.
5. Ramp replicas; keep the platform-thread build deployable for a rollback window.
6. Rollback: switch the property back and restart; no data or contract change is involved.

Decision rule (conditional, not a winner): choose virtual threads if the blocked-waiting profile dominates AND the dependency has a limit enforced in code AND the pre-flight list is clean AND your own measurement shows no regression; otherwise stay on platform threads. Choosing the reactive runtime instead is a rewrite of the call path (the reactive runtime already exists here as a variant) and is justified by non-blocking end-to-end needs, not by thread count alone (ADR-015).

### 9.4 What does not change

The REST and gRPC contracts, the deadline budget (`max(1, remaining - 50)` and the 25 ms wait margin), the error codes and the cancellation semantics of each protocol. A migration that changes any of these has stopped being a runtime migration.

## 10. Persistence for the in-memory store

State is in memory by design (ADR-002; 17 section 8 item 1): a restart returns the 100-parcel fixture and drops every accepted event; the heap bounds the store ([19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), section 10: about 6.1 hours to heap exhaustion at the assumed event rate and 250 bytes per event, ESTIMATE). Persistence is the first change that removes a lab simplification, and it is the biggest evolution in this document. This section is a plan; nothing here is implemented.

### 10.1 Triggers (any one is enough; numbers are ILLUSTRATIVE thresholds to be set by the team)

| Trigger | Meaning |
|---|---|
| A business event must survive a restart or deploy | accepted courier events are acknowledged to the courier with 201 or 200 |
| More than one replica must serve the same parcels | in-memory state cannot be shared (each replica has its own) |
| The data no longer fits comfortably in heap | the plan's heap budget is exceeded |
| Audit or retention requirements appear | history must be queryable beyond the process |
| Recovery objectives are defined | a recovery point objective above zero needs durable writes |

### 10.2 Design choices

| Option | Strengths | Weaknesses | When |
|---|---|---|---|
| Relational database (PostgreSQL class) | transactions, constraints, indexes (the status-filter scan becomes an index), mature tooling, simple mental model | write scaling needs care; connection pools to size (a new capacity item) | default for this domain (parcels, events, ordering per parcel) |
| Append-only log plus a read model | natural fit for events; replay; separate read scaling | more moving parts, eventual consistency in the read model | when event volume or fan-out dominates |
| Key-value or document store | easy horizontal scale | weaker cross-entity constraints and ad hoc queries | later, after access patterns are proven |
| Keep memory plus a write-ahead file | smallest change | one node, recovery logic you must write and test | a stop-gap only |

No winner is claimed without measurement; the default for the learning path is the relational option because the existing semantics map directly (see the matrix link in section 1 header).

### 10.3 Mapping the current semantics

| Current behaviour (ADR-002, ADR-014) | In a database |
|---|---|
| per-parcel `ReentrantLock` serialises writes for one parcel | row lock on the parcel (`SELECT ... FOR UPDATE`) or an optimistic version column with retry |
| event ingest idempotent by `eventId` | a unique constraint on `event_id`; an insert that conflicts becomes the 200 replay; a conflicting body with the same id stays 409 `event_id_reused` (compare payloads in the same transaction) |
| `seq` increments per parcel, dense | a per-parcel counter updated under the row lock; the unique key is `(parcel_id, seq)` |
| history keyset cursor `h1:<seq>` | `WHERE parcel_id = ? AND seq > ? ORDER BY seq LIMIT ?`, index on `(parcel_id, seq)` |
| list keyset cursor `l1:<id>` | `WHERE parcel_id > ? ORDER BY parcel_id`, index on the key, with a status filter index when needed |
| state transitions validated in code (`invalid_transition`, `already_delivered`) | keep the validation in the service; add a check constraint only as a backstop |
| fixture of 100 parcels, 383 events | a migration or a seed script for non-production only; production starts empty |
| `POST /lab/reset` | exists in lab mode only; it must NEVER truncate a real database; replace it with a test-only schema reset behind a separate profile |
| restart returns the fixture (S04-12 asserts the loss on purpose) | S04-12 is rewritten: after a restart the events are still there; keep the old behaviour in a profile named `memory` for the lab |

### 10.4 Migration steps (expand and contract)

1. Introduce a `ParcelRepository` interface in `core` with the current in-memory implementation behind it. Release. Behaviour unchanged; contracts unchanged.
2. Add the database implementation and a profile to select it. Both implementations run the same contract and service tests (a shared test suite is the equivalence proof).
3. Create the schema through a migration tool (Flyway or Liquibase class; not chosen here), applying the expand-and-contract rule: add tables and columns first, never drop in the same release.
4. Dual write: the service writes to memory (still the read source) and to the database; compare counts and checksums per parcel in a background check.
5. Backfill: copy existing data (for a real system); here the fixture is the only data.
6. Switch reads to the database behind a flag; keep dual writes for one release; the rollback is the flag.
7. Stop writing to memory. Remove the memory implementation from the production profile, keep it for lab and tests.
8. Re-size: [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) gains a connection-pool item (pool size from Little's law against database latency, not a guess), and the incident list gains database saturation (the same shape as INC-01 with the database as the slow dependency).

### 10.5 What persistence changes in the contract

Nothing, if done well: the REST and gRPC shapes stay the same. What changes is operational: durability (a 201 now means durable), latency (a write touches storage), failure modes (a new dependency that can be slow or down: a 503 or 504 with the existing code set, no new code unless a distinct condition is needed), and rolling deploys (state survives, so mixed-version replicas share one schema: see section 11).

### 10.6 Risks

| Risk | Mitigation |
|---|---|
| Behaviour drift between implementations | one shared test suite, run against both |
| Long migrations lock tables | additive migrations, small batches, off-peak runs |
| The database becomes the new unbounded dependency | timeouts derived from the same deadline budget, a pool limit, a bulkhead |
| Test data in production | the lab endpoints and the fixture are lab-only (ADR-013) |
| Secrets for the database | environment, a secret manager or a password file; never in the repository, never on a command line |

## 11. Rolling deploys, mixed versions and rollback

### 11.1 What is true today

With in-memory state, a rolling deploy is NOT possible without data loss: each replica has its own state and loses it on stop, and two replicas would show different parcels. Treat the lab as single instance. The sections below describe what must hold once persistence exists.

### 11.2 Mixed-version rules

| Rule | Reason |
|---|---|
| Expand before contract: a schema change adds what the NEW version needs before the new version runs; it removes what the OLD version needed only after no old version runs | both versions run at once during the roll |
| A new version must read data the old version wrote, and the old version must tolerate data the new version wrote | rollback and the mixed window |
| New request properties: server first, clients later (section 4.2) | strict request reader |
| New response properties: server first | tolerant readers |
| New proto fields: either order is fine (section 5) | unknown fields and defaults |
| Feature flags default off, switched on after the roll completes | no behaviour depends on which replica answered |
| Cursors issued by version N must be understood by N+1 and by N during the window | the `h1:` and `l1:` tags |
| Deadline defaults and maxima change in a separate release from other changes | lowering a maximum is breaking for callers (section 4.3) |

### 11.3 Connection and shutdown behaviour to plan around

| Item | Value in the lab | Planning note |
|---|---|---|
| HTTP keep-alive idle timeout | 5 s | clients must retry an idempotent request once if a pooled connection was closed under them; set the client idle timeout lower than the server's |
| Requests per connection | 100, then the server closes | normal; clients reconnect |
| gRPC shutdown | the server drains for about 2 s (check `GrpcServerLifecycle`; ESTIMATE from reading) | in-flight calls longer than the drain window are cut; the ETA can last up to the 5 s maximum budget, so a deploy can cut calls that were within their deadline |
| HTTP graceful shutdown | `server.shutdown` is not set in `application.properties`; the Boot 4 default is to be verified (20 section 8 item B-03) | set graceful shutdown with a timeout at least as long as the maximum deadline plus margin |
| Readiness | health is liveness only | add readiness (courier reachable is optional, database reachable is required) and fail readiness first during shutdown so the balancer stops sending traffic |
| Token | a new courier token is generated at every start (lab) | in production a rotation mechanism with overlap (two valid tokens during the roll) is needed (17 section 8 item 3) |
| TLS certificate | self-signed, 30 days, replaced together with the keystore password | rotation needs overlap of two trust anchors in clients (INC-04) |

### 11.4 Rollout strategies

| Strategy | Use | Risk |
|---|---|---|
| Rolling update | default for compatible changes | needs section 11.2 discipline |
| Blue-green | a risky change or a schema contract step; the old environment stays warm | double capacity, data synchronisation |
| Canary | behaviour changes that need measurement | needs per-version metrics; the lab has none |
| Feature flag | decouples deploy from release | flags rot; each needs an owner and a removal date |

### 11.5 Rollback rules

1. Every release has a rollback that was rehearsed, with the command written down.
2. A release that applied an expand migration can be rolled back by redeploying the old version; a release that applied a contract migration cannot, so contract steps go in their own later release.
3. A proto or REST breaking change cannot be rolled back after clients adopted it: this is why additions are the only safe change.
4. A rollback must not lose events (with persistence); until then a rollback of the lab loses them (S04-12).

## 12. Deprecation policy

A deprecation is a promise with a date. A suggested policy for ParcelPath (ESTIMATE of sensible values; the numbers are a proposal for the team to decide, not a measured fact):

| Step | Content | Timing (proposed) |
|---|---|---|
| Announce | release note, contract changelog, partner email, `Deprecation` header and a `Sunset` date on affected responses | at least 6 months before removal for a public partner API, 3 months for an internal one |
| Provide the replacement | the new field, endpoint, or version exists and is documented BEFORE the announcement | before announce |
| Measure | per-partner traffic on the deprecated element | continuously |
| Warn | direct contact with partners still calling it, at 90, 30 and 7 days | before removal |
| Brownout (optional) | a short planned period where the deprecated element fails, to flush out forgotten callers | one or two windows before removal, announced |
| Remove | in a MAJOR version or after the sunset date, with all consumer contract files that reference it gone | on the sunset date |
| Record | an ADR or changelog entry and the final traffic number | at removal |

Release note template (copy into the changelog; contents fictional):

```
Version: 1.1.0 (additive)
Added: tracking resource properties courierId, estimatedDelivery (null when DELIVERED); TrackingReply fields 8 and 9
Changed: none
Deprecated: none
Removed: none
Action for consumers: none required. Strict readers must tolerate unknown properties.
Contract files: consumer-v1-*.json unchanged and passing
Rollback: redeploy the previous version; no data change
```

Retry guidance, which doc 20 (INC-02) links here, belongs in the same note stream: a client timeout larger than the server deadline plus margin, backoff with jitter, a retry budget, no retries of 502 and 504 during an announced incident, idempotent retries only.

## 13. Triggers to evolve (when to leave the Week 04 design)

| Today | Trigger | Next step | Cost class |
|---|---|---|---|
| In-memory store | durability, replicas, heap limit | section 10 | large |
| One process pair on loopback | a second consumer outside the machine | TLS everywhere, auth per courier, a gateway (week-level topics; [12-SECURITY.md](12-SECURITY.md)) | large |
| Shared lab token | more than one courier organisation | per-courier credentials, rotation, expiry | medium |
| Self-signed certificate | any non-local client | a real CA, automated renewal, trust store distribution | medium |
| Unbounded gRPC executor | gRPC used beyond the lab | a bounded executor, per-method limits | small |
| Shared Tomcat pool for ETA and cheap endpoints | ETA slow in production | isolate the ETA (bulkhead, separate executor) | small |
| No circuit breaker | repeated INC-01 or INC-07 shape | breaker, half-open probes, fallback policy | medium |
| REST disconnect not propagated | abandoned work measured as significant | async handler or reactive path | medium |
| No gRPC TLS or reflection | gRPC leaves loopback | gRPC TLS, then reflection behind auth | medium |
| Proto test pins to a local table | a second consumer of the proto | a breaking-change gate against the last release | small |
| Message texts differ MVC vs reactive | clients parse messages | align texts or document that only codes are stable | small |
| `HttpContractSuite` needs a fresh fixture | the suite runs in shared environments | self-contained setup per test | small |

## 14. One executable drill: add an additive field end to end (rehearsal, not run)

Purpose: practice the whole evolution loop once, on a scratch branch, and observe that the old consumer contracts keep passing while a mutation is detected. This is the recipe of section 3.2 turned into steps. NOT EXECUTED: nothing below was run, and the exact output is PREDICTED. Do it on a scratch copy; never commit the drill change to the main line.

Setup (verify on the Mac): work in a copy of `week-04` or on a throwaway branch.

| Step | Action | Expected (PREDICTED) |
|---|---|---|
| 1 | Baseline: `bash scripts/test.sh --module core` | the contract tests pass |
| 2 | Add a response property `carrierNote` (a string) at the END of the `TrackingView` record and fill it in `TrackingService` with a fixed fictional text | compiles |
| 3 | Add it to the schema of `openapi-v1.yaml` with the note "Added in v1.2 (additive)" and raise `info.version` to `1.2.0` | the YAML stays valid |
| 4 | Add `string carrier_note = 10;` to `TrackingReply` and map it in the gRPC mapper | a NEW number (10), nothing renumbered |
| 5 | Run `bash scripts/test.sh --module core` and `bash scripts/test.sh --module grpc-contract` | the consumer contract tests STILL PASS without any edit of `consumer-v1-*.json`; `ProtoCompatibilityTest.trackingReplyFieldNumbersMatchTheDocumentedTable` FAILS until the documented table gets the new number (this is the intended review prompt, see section 5) |
| 6 | Update the table in the test with the new number, rerun | passes |
| 7 | `bash scripts/start.sh --lab`, then `lab contract --base "$B" --contracts contracts` | `failures=0` and `contract_ok=true` (the tool checks both consumer files and prints one `failure=` line per real failure; its exact output is in `ContractCommand`) |
| 8 | `lab parity --rest "$B" --grpc 127.0.0.1:20402 --parcels 100` | no mismatch in the compared fields; the new field is outside the compared set unless you extend parity |
| 9 | Break it on purpose: rename `status` to `state` in `TrackingView` and rerun step 7 and the unit tests | the checker reports the missing `status` field |
| 10 | `lab contract --base "$B" --contracts contracts --mutate` on the unmodified build | `mutation_detected=true` |
| 11 | Revert everything: `bash scripts/stop.sh`, then discard the scratch branch | the repository is back at v1.1 |

What you should be able to say afterwards: why no consumer file changed, why the proto number was new, which test prompted a human review, and which class of break the mutation test does not cover (section 6.3).

## 15. Exercises (tabletop)

1. A partner asks you to rename `eventCount` to `numberOfEvents`. Write the sequence of releases that satisfies the additive rule, ending with the removal. (Add the new name beside the old one, announce, measure, remove in v2.)
2. A developer proposes changing `weight_grams` from `int32` to `int64` "to be safe". Is it wire compatible? Is it source compatible? Should it be allowed? (Varint wire type shared, so the wire is compatible for small values; generated code changes from `int` to `long`, which breaks source compatibility; reject by the rule in P2 unless there is a real need and a version plan.)
3. You need to add an `Arrived` status. Why is it not additive for a consumer that switches on status, and how would you roll it out?
4. List the order of deployment for a new optional request property on `POST /events`. (Server first, then clients; strict reader.)
5. Estimate the rollback plan for the dual-write step of section 10.4. What do you do if the comparison shows mismatches?
6. A canary of gRPC clients shows p99 equal to REST. Which three other checks must pass before ramping? (Error mix, cancellation behaviour, load balancing across replicas.)
7. Your virtual-thread canary shows a higher courier in-flight maximum than the platform replica. Is that a regression? What do you check next? (Expected by design; check the dependency's limit and its error rate.)
8. Decide a deprecation period for a field used by one internal consumer and one external partner, and defend it.

## 16. Evolution register (what this document commits to)

| ID | Statement | Label |
|---|---|---|
| E-01 | v1.1 was additive: consumer contracts unchanged and passing, a v1.0 proto payload parses | UNVERIFIED until the tests run |
| E-02 | The proto test cannot detect a coordinated edit of the file and the table; a breaking-change gate against the last release is missing | from reading the test |
| E-03 | `weightGrams` timing is inconsistent between REST text and proto header | doubt D-21-1 |
| E-04 | A rolling deploy is impossible with in-memory state | design fact (ADR-002) |
| E-05 | gRPC must not leave loopback until TLS exists | 17 section 8 item 5 |
| E-06 | Virtual threads move the limit from the thread pool to the dependency; a code-level limit is needed first | S04-10 mechanism, UNVERIFIED numbers |
| E-07 | Persistence is a plan, not an implementation; no schema, tool or database was chosen or tested | CONCEPTUAL |
| E-08 | Deprecation periods are proposals | ESTIMATE |
| E-09 | `Deprecation` and `Sunset` header support in clients and proxies | UNVERIFIED |
