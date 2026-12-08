# ADR-004: gRPC with Protobuf as a second protocol that returns the same result as REST

## Status

- Decision status: ACCEPTED for Week 04.
- Evidence status: GENERATED / NOT EXECUTED. Stub generation, grpc-java 1.71.0 with protobuf-java 3.25.5, the deadline and cancellation callbacks of `io.grpc.Context` and the size claims are UNVERIFIED (checks C-02, C-10, C-18). Limits: 17 section 8 items 4, 5 and 9 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-003](ADR-003-rest-json-primary-contract.md), [ADR-005](ADR-005-grpc-java-and-protoc-maven-plugin-without-spring-grpc.md), [ADR-008](ADR-008-deadline-header-and-timeout-budget.md), [ADR-010](ADR-010-http2-and-connection-reuse-policy.md), [ADR-012](ADR-012-additive-only-evolution-with-consumer-contract-tests.md).

## Context

### Business context

Internal services that call the tracking API at high rates want a typed contract, a compact encoding, HTTP/2 multiplexing on one connection and deadlines that travel with the call. The week compares REST and gRPC honestly: the two protocols must return the same values for the same question, otherwise a benchmark would compare different things.

### Functional requirements

- Service `parcelpath.v1.ParcelTracking` with `GetTracking`, `ListHistory` and `GetEta` ([parcel_tracking.proto](../../backend/grpc-contract/src/main/proto/parcelpath/v1/parcel_tracking.proto)); plaintext on `127.0.0.1:20402`, tracking-mvc only (17 section 8 items 4 and 5).
- Same-result rule: `GetTracking` equals REST `tracking` and `ListHistory` equals REST `history` (items, `next_cursor`, effective limit); an absent REST `null` becomes an empty string; `limit` 0 means the default 20.
- REST code to gRPC status: `invalid_*` to INVALID_ARGUMENT, `parcel_not_found` and `not_found` to NOT_FOUND, `already_delivered` to FAILED_PRECONDITION, `deadline_exceeded` to DEADLINE_EXCEEDED, `courier_unavailable` to UNAVAILABLE, `internal_error` to INTERNAL; the REST code string travels in trailer `error-code`; oversize input is RESOURCE_EXHAUSTED from grpc-java (max inbound 65536 bytes).
- `GetEta` honours the client deadline and cancellation (ADR-008).

### Non-functional requirements

- Same business rules as REST: the service calls `TrackingService` and `RequestValidation` of `core`, so a rule has one implementation.
- No reflection service, no TLS on the gRPC port (item 5): the proto file is the contract for `grpcurl -proto` (C-18).

### Constraints

- The WebFlux runtime has no gRPC server (item 4); `grpc-call` and `grpcbench` need an MVC runtime.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. gRPC next to REST in the same process, same core, same rules (chosen) | Yes | Makes the REST-versus-gRPC comparison honest and cheap; deadlines and cancellation can be demonstrated. |
| B. REST only | Yes | Simpler; the week would lose deadline propagation and the serialisation comparison. |
| C. gRPC-Web or Connect | Yes | Browser-friendly; adds a proxy or another library and does not change the lesson. |
| D. Separate gRPC service calling the REST service | Yes | Realistic gateway pattern; doubles the hops and moves the comparison away from the protocol itself. |
| E. JSON over HTTP/2 only | Yes | Isolates the HTTP/2 effect; does not show schema-based encoding or built-in deadlines. |
| F. Thrift or Avro RPC | Yes | Comparable ideas; far smaller ecosystem for Java and Spring users. |

Selection criteria, in order: (1) same results as REST (S04-01), (2) a real deadline and cancellation mechanism (S04-06), (3) low added code, (4) a comparison the user can run on one machine.

## Decision

Option A.

- [ParcelTrackingGrpcService](../../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/grpc/ParcelTrackingGrpcService.java) wraps every call in `serve()`: gauges and thread sets in, the outcome counted by status code name (`grpc.byCode.OK`), `ParcelPathException` mapped by [GrpcErrors](../../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/grpc/GrpcErrors.java), unexpected exceptions logged and answered as INTERNAL without internals, a cancelled call given no reply.
- `GetEta` reads `Context.current().getDeadline()`: budget = clamp(remaining, 1, 5000) ms, or the server default 1000 ms when the client sent none; a `Context.CancellationListener` cancels the in-flight courier future (counted as `courier.cancelled`).
- [GrpcServerLifecycle](../../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/config/GrpcServerLifecycle.java) binds `127.0.0.1` only, `maxInboundMessageSize` 65536, graceful shutdown 2 s; in `mvc-virtual` the handlers use a virtual-thread-per-task executor, in `mvc-platform` grpc-java's default executor (an unbounded cached pool: the Tomcat limit does not apply to gRPC).
- The lab tools reproduce the REST shape from proto replies (`GrpcSupport.trackingBody`, `historyBody`) so that `parity` (and `grpc-call`'s one-line `body`) can be compared with the REST JSON of the same question.
- Proto rules (ADR-012): numbers never change or get reused, only additions; v1.1 added `courier_id = 8` and `estimated_delivery = 9`; enum value 0 is UNSPECIFIED.

## Rejected alternatives and reasons

- B: loses two of the seven week topics.
- C: a different problem (browser access).
- D: adds a hop; the comparison would measure the gateway.
- E: useful as a later experiment; h2c on REST is already available (ADR-010).
- F: ecosystem.

## Consequences

### Positive

- Protobuf is smaller mostly because field names and quotes are absent and integers use varints; the gain depends on the payload and must be measured. `serbench` prints JSON and protobuf bytes (plain and gzip) and S04-09 asserts only that protobuf is strictly smaller. PREDICTED direction, not a result: protobuf is smaller and cheaper to encode for a 20-event history page; the prediction would be wrong for tiny payloads or strings dominated by long text, and gzip narrows the size gap.
- One connection carries many calls (HTTP/2 multiplexing); `grpcbench --mode reuse` versus `new-channel` makes the connection cost visible (ADR-010).
- Deadline and cancellation are first-class: S04-06 predicts DEADLINE_EXCEEDED for a 300 ms deadline and CANCELLED for a client cancel, and `courier.cancelled` plus the simulator `aborted` counter for the cancel.

### Negative

- Plaintext only, no reflection, no mutual TLS (item 5); a tool needs the proto file.
- Debugging is harder than `curl`; the `grpc-call` tool prints a one-line JSON body in the REST shape.
- With a client deadline the courier call normally ends as a courier TIMEOUT about 50 ms before the context deadline (`courier.timeouts`), while an explicit client cancel is counted as `courier.cancelled`; both close the HTTP exchange so the simulator sees an abort (17 section 8 items 30 and 35).
- The benchmark tools are simple timed loops, not JMH (item 9).

## Risks and failure modes

- Unary calls on a shared plaintext channel hide the cost of connection setup unless `new-channel` is run; compare like with like.
- The cancel listener registered on the context also fires after normal completion; the code removes it in `finally` and skips an already finished future, otherwise `courier.cancelled` would double count.
- gRPC handlers in `mvc-platform` are not bounded by `server.tomcat.threads.max`: a slow courier plus many gRPC callers can create many threads (ASSUMPTION about grpc-java's default executor; verify on the Mac).
- A proto change that reuses a field number silently corrupts old clients; `ProtoCompatibilityTest` pins the numbers.

## Operational burden

`bash scripts/grpc.sh` wraps `grpc-call`; `/lab/stats` shows `grpc.calls` and `grpc.byCode`; `bash scripts/health.sh` checks the port with a TCP connect only (17 section 8 item 19).

## Reversibility

HIGH: the service is one class over `core`; `parcelpath.grpc.enabled=false` (`start.sh --grpc-off`) removes it at run time.

## Evidence and verification

- Tests (PREDICTED to pass, not run): `GrpcApiTest` (11), `GrpcDeadlineAndCancelTest` (4), `ProtocolParityTest` (4: all 100 parcels and every page of the long history), `ProtoCompatibilityTest` (8).
- Scenarios: S04-01, S04-06 (needs an MVC runtime), S04-09 (payload bytes strict, timings REPORT ONLY).
- Pending checks: C-02, C-10, C-18.

## Migration trigger

Reconsider if: a measurement shows no benefit for the real payloads (drop gRPC for that consumer); consumers need streaming (server-streaming history); TLS or mutual TLS becomes mandatory (item 5; see ADR-011); the WebFlux runtime must serve gRPC too (item 4).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-08 REST or gRPC), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../11-PERFORMANCE.md](../11-PERFORMANCE.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md)
- Known limitations: [17 section 8 item 4](../17-VERIFICATION.md), [item 5](../17-VERIFICATION.md), [item 9](../17-VERIFICATION.md), [item 19](../17-VERIFICATION.md), [item 30](../17-VERIFICATION.md), [item 35](../17-VERIFICATION.md)
