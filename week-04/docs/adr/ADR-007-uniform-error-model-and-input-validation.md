# ADR-007: One uniform error model and one shared input-validation core for REST and gRPC

## Status

- Decision status: ACCEPTED for Week 04.
- Evidence status: GENERATED / NOT EXECUTED. How Spring 7 and Tomcat 11 report container-level and framework-level failures, and the behaviour of Jackson 3 on malformed bodies, are UNVERIFIED (checks C-03, C-15). Limits: 17 section 8 items 16, 17, 18 and 23 (OPEN); items 29 and 33 are FIXED in the files by the static review, not run.
- Date: 2026-12-08 (generation date).
- Related: [ADR-003](ADR-003-rest-json-primary-contract.md), [ADR-004](ADR-004-grpc-protobuf-second-protocol.md), [ADR-006](ADR-006-keyset-cursor-pagination.md), [ADR-012](ADR-012-additive-only-evolution-with-consumer-contract-tests.md), [ADR-013](ADR-013-loopback-token-and-lab-endpoints.md).

## Context

### Business context

Partners write code against error responses. If the error shape changes with the failure source (a validation rule, a framework, a proxy) or with the protocol, clients must parse five formats. If error bodies carry stack traces or class names, they leak internals. And if each runtime and each protocol validates input on its own, the same bad value is accepted by one and rejected by another.

### Functional requirements

- Every REST error body is `{"status":N,"error":"code","message":"text"}` with a stable `error` code and a fixed English message without internals.
- The 21 contract error codes (the `error` string; the status is repeated in the body): 400 `invalid_parcel_id`, `invalid_limit`, `invalid_cursor`, `invalid_status`, `invalid_deadline`, `invalid_request`, `malformed_json`; 401 `unauthorized`; 404 `parcel_not_found`, `not_found`; 405 `method_not_allowed`; 409 `invalid_transition`, `event_id_reused`, `already_delivered`; 411 `length_required`; 413 `payload_too_large`; 415 `unsupported_media_type`; 500 `internal_error`; 502 `courier_unavailable`; 503 `courier_updates_disabled`; 504 `deadline_exceeded`. (`ErrorBody` is a plain record with string codes, not an enum; the MVC framework handler also maps 406 to `not_acceptable` and any other 4xx to `request_error`.)
- Order of checks on the event POST: body size (411, 413), token (503, 401), parcel id, media type, body syntax, field types, field rules, transition.
- gRPC uses the same codes mapped to status codes ([GrpcErrors](../../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/grpc/GrpcErrors.java)); the REST code string is in trailer `error-code`.

### Non-functional requirements

- An invalid id is 400 before 404 (a well-formed unknown id such as `PP-000000` matches `^PP-[0-9]{6}$` and answers 404 `parcel_not_found`).
- Input is untrusted: strict parsing, bounded sizes (body 16384 bytes, cursor 128 characters, note 200 characters, ids by regex), no echo of the offending input (the Jackson message may quote the body, so it is never returned or logged).

### Constraints

- Both runtimes must produce the same status and `error` code; the text of `message` may differ (17 section 8 item 18).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. A single `ParcelPathException(status, code, message)` thrown by shared core code, rendered by one handler per runtime into the contract body, mapped to gRPC by one class (chosen) | Yes | One place per rule, same behaviour across protocols and runtimes, simple client parsing. |
| B. RFC 9457 `application/problem+json` | Yes | A standard clients may already understand; adds `type`, `title`, `instance` conventions and a media type for no extra capability in a lab; a good production choice (migration trigger). |
| C. Framework default error bodies | Yes | Zero code; the shape differs per failure source and exposes `timestamp`, `path` and sometimes details. |
| D. Validation annotations (Bean Validation) per controller | Yes | Declarative; duplicates rules per runtime and per protocol and yields framework-shaped errors. |
| E. HTTP status only, no body | Yes | Smallest; clients cannot tell `invalid_cursor` from `invalid_limit`. |

Selection criteria, in order: (1) one rule, one implementation, (2) stable machine-readable codes, (3) no leakage, (4) both runtimes and both protocols agree.

## Decision

Option A.

- Validation lives in [RequestValidation](../../backend/core/src/main/java/com/senior/parcelpath/core/api/RequestValidation.java) (limit, status filter, deadline header, parcel id), [Cursor](../../backend/core/src/main/java/com/senior/parcelpath/core/domain/Cursor.java) and [TrackingService](../../backend/core/src/main/java/com/senior/parcelpath/core/service/TrackingService.java) (event rules). Numbers are `[0-9]{1,18}` only (no sign, no spaces); `limit` null or blank is the default 20; the deadline header must be 1..5000.
- Event rules: `eventId` `[A-Za-z0-9._-]{8,64}`; `status` an exact upper-case name (`invalid_status` for an unknown name, `invalid_transition` 409 for a valid name that may not follow, so CREATED can never be posted); `location` `[A-Za-z0-9 .,'-]{1,60}`; `note` at most 200 characters without control characters, null stored as an empty string.
- MVC: [ApiExceptionHandler](../../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/ApiExceptionHandler.java) extends `ResponseEntityExceptionHandler`; `ParcelPathException` keeps its status and code, framework statuses become `invalid_request`, `not_found`, `method_not_allowed`, `unsupported_media_type`, 5xx and anything unexpected become 500 `internal_error` with the fixed text `unexpected server error` and the details only in the server log with the request id. [BodyLimitFilter](../../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/BodyLimitFilter.java) writes 411, 413 and a non-numeric `Content-Length` (400) directly, before the token check, using the header alone so the server never buffers a large body first.
- Reactive: `ApiExceptionHandler.map` plus [GlobalErrorWebExceptionHandler](../../backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/api/GlobalErrorWebExceptionHandler.java), which also replaces Boot's default error handler so that no response has another shape; the same size checks live in the `RequestFilters` WebFilter.
- Token comparison is constant time (`MessageDigest.isEqual`); 503 `courier_updates_disabled` when no token is configured, 401 otherwise for a missing or wrong token.

## Rejected alternatives and reasons

- B: right for a public API that wants a standard; deferred (the `error` code would become `type`).
- C: leaks shape differences and details.
- D: duplicated rules; two runtimes and two protocols.
- E: not machine-actionable.

## Consequences

### Positive

- A client branches on the HTTP status and the `error` code only; S04-02 sends twelve bad inputs and asserts exact status and `error`, and the same ids on gRPC give INVALID_ARGUMENT or NOT_FOUND.
- No stack trace, class name or framework text in any body (`SecureDefaultsTest.errorBodiesOfNineForcedErrorPathsLeakNothing`, `ReactiveSecureDefaultsTest.errorBodiesNeverContainJavaOrFrameworkInternals`).
- Look-alike ids (trailing newline, spaces, non-ASCII digits) are rejected by one whole-string `matches()` of `PP-[0-9]{6}` (`ValidationTest.lookAlikeParcelIdsAreRejectedToo`).

### Negative

- Rejections made by Tomcat before the servlet (invalid request line, bad percent-encoding, bad UTF-8 in the path) go to Boot's `BasicErrorController`: Boot's JSON body and no `X-Request-Id` (17 section 8 item 16).
- A POST to an unknown path under `/api/v1` answers 405 on MVC (the resource handler allows GET and HEAD only) and 404 on reactive (item 17); the `message` of 401, 405, 413, 503 and unknown-property errors differs between runtimes (item 18); the reactive reader also accepts UTF-16 and UTF-32 bodies, MVC decodes strictly as UTF-8 (item 23).
- The strict unknown-property rule makes request-side evolution non-additive (item 12).
- The order "411 and 413 before the token check" lets an unauthenticated client receive 411 or 413 (documented in the OpenAPI examples; item 33 FIXED).

## Risks and failure modes

- A new endpoint that parses input outside `RequestValidation` creates a second rule; reviewers should grep for new `Pattern.compile` and `Integer.parseInt`.
- A framework upgrade changes which exception type a failure raises and a response silently falls back to the framework body; the contract suite checks the body shape for the known failure paths.
- A message that quotes input would become an injection vector in a client log; messages are fixed strings.
- Mapping several domain errors onto one gRPC status loses detail unless the `error-code` trailer is read.

## Operational burden

Low: `/lab/stats` shows `requests.byStatus` per status; a rising 400 count points at a client bug, a rising 500 count at a server bug.

## Reversibility

HIGH inside the lab (one record, two handlers, one mapper); LOW once partners parse the codes.

## Evidence and verification

- Tests (PREDICTED to pass, not run): `RequestValidationTest` (11), `ValidationTest` (11), `CourierEventApiTest` (23, for example `authorisationIsCheckedBeforeTheIdAndTheBody`, `aRequestWithoutContentLengthIs411`, `aBodyExactlyAtTheLimitIsNotTooLarge`), `ReactiveValidationTest` (14), `GrpcApiTest.anInvalidParcelIdIsInvalidArgument`, `ProtocolParityTest.theErrorsOfBothProtocolsAgree`, `TrackingServiceTest.validationOrderIsParcelThenEventIdThenStatusThenLocationThenNoteThenTransition`.
- Scenarios: S04-02 (twelve REST inputs and the gRPC equivalents, no stack trace in any body).
- Pending checks: C-03, C-15.

## Migration trigger

Reconsider if: a public audience expects RFC 9457 (add `application/problem+json` next to the current body); the container-level gap (item 16) matters (add an `ErrorController` for `/error`); partners need field-level errors (add an optional `details` array, additively); the 405-versus-404 difference (item 17) confuses a client (align MVC with a catch-all mapping).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-18 resilience controls)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../12-SECURITY.md](../12-SECURITY.md), [../10-TESTING.md](../10-TESTING.md)
- Known limitations: [17 section 8 item 12](../17-VERIFICATION.md), [item 16](../17-VERIFICATION.md), [item 17](../17-VERIFICATION.md), [item 18](../17-VERIFICATION.md), [item 23](../17-VERIFICATION.md), [item 29](../17-VERIFICATION.md), [item 33](../17-VERIFICATION.md)
