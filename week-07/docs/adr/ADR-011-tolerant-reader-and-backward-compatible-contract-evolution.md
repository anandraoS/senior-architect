# ADR-011: The monolith reads the service as a tolerant reader, and the service evolves by adding fields at the end

## Status

- Decision status: ACCEPTED for Week 07.
- Evidence status: GENERATED / NOT EXECUTED. All tests, scenarios and checks named below are PREDICTED to pass, none was executed. Check C-14 (contract evolution) is open (UNVERIFIED); Jackson 3 method names (`isString`, `stringValue`, `FAIL_ON_TRAILING_TOKENS` in `tools.jackson`) depend on Spring Boot 4.0.0 and are UNVERIFIED (C-01): verify on the Mac.
- Date: 2026-12-08 (generation date).
- Limits: 17 section 8 items 8, 10, 11, 12 and 22 (all OPEN).
- Related: [ADR-010](ADR-010-fulfilment-extraction-behind-fulfilmentport.md), [ADR-012](ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md), [ADR-004](ADR-004-shared-kernel-and-the-published-language-of-events.md), [ADR-016](ADR-016-when-to-stay-modular-and-when-to-extract.md).

## Context

### Business context

The fulfilment team ships a new version of its service that tells customers how long delivery takes: every shipment object gains `"estimatedDeliveryDays":2`. If the monolith's client rejected unknown fields, every order would stop shipping the moment the service was deployed, and the two teams would have to deploy in lock step. That is a breaking change disguised as an addition, and it destroys the main reason to extract a service: independent release. The lab rehearses the opposite: the service adds a field, the monolith keeps shipping, and the customer-visible shipment view of the monolith stays at its six contract fields.

### Functional requirements (brief section 3.2 and 4.4)

- Service response, normal: `{"shipmentId","orderId","carrier":"SIMPOST","trackingCode","status":"SHIPPED"}` in that field order.
- Service in lab mode `EVOLVED` (sticky): the same object plus `"estimatedDeliveryDays":2` appended AFTER `status`, on create (201), on replay (200 with `Idempotent-Replay: true`) and on `GET /api/v1/shipments/{orderId}`.
- `HttpFulfilmentPort` is a TOLERANT READER: unknown JSON fields are ignored; the fields `shipmentId`, `orderId`, `carrier`, `trackingCode` and `status` are required; any malformed body, a missing field or a receipt for another order becomes `FulfilmentUnavailableException`.
- The monolith's own `GET /api/v1/shipments/{orderId}` body has exactly the six contract fields (`shipmentId`, `orderId`, `carrier`, `trackingCode`, `status`, `shippedAt`) and never `estimatedDeliveryDays`.

### Constraints

- The request direction is strict by contract: the service refuses unknown, duplicate and missing request properties (400 `invalid_request`), a body above 16 KiB, a non-integral quantity and a non-UTF-8 charset (`StrictBodyReader`). Postel's law is applied to what the monolith READS, not to what the service ACCEPTS.
- The service and the monolith share no code (17 section 8 item 11); the wire format is the only thing they share.

## Alternatives considered

| Option | Viable? | Assessment (criteria: (1) an additive change on the producer side breaks no consumer, (2) a breaking change is detected at once and visibly, (3) the monolith's published language does not change when the wire format does, (4) readable in one class) |
|---|---|---|
| A. Tree reader that ignores unknown fields and checks only the five required string fields (chosen) | Yes | Meets all four. Leaves value-domain checks (for example `status == SHIPPED`) to a later step, see Negative. |
| B. Strict reader: fail on unknown properties | Yes | Simple to explain and the right choice for the INBOUND side of an API you own (the service does it). On the client side it turns every addition into an outage. |
| C. Bind the response to a DTO class with `ignoreUnknown` annotations | Yes | Equivalent in effect; hides the required-field rule inside annotations and mapper defaults that differ between Jackson versions. The tree reader makes the rule explicit and testable. |
| D. Lenient reader: unknown fields ignored AND missing fields defaulted | No | A renamed `trackingCode` would produce a shipment with an empty tracking code, recorded and published as `OrderShipped`: a silent data bug instead of a visible failed delivery. |
| E. JSON Schema validation of the response | Yes | Heavier dependency and a second place for the rule; the five required fields do not justify it this week. |
| F. A new URL version (`/api/v2/shipments`) for every change | Yes, but premature | Right for a BREAKING change. For an addition it forces both teams to migrate for nothing. |
| G. Consumer-driven contract tests (a pact file owned by the monolith) | Not this week | The documented next step (see Migration trigger); here the contract is a shared source folder instead (17 section 8 items 8 and 12). |

## Decision

Option A on the consumer side, plus four producer rules written into the lab and tested.

### Consumer rules (`HttpFulfilmentPort.parse`)

1. Status 200 and 201 are accepted; every other status is `FulfilmentUnavailableException` (the message names the status, never the body).
2. The body is parsed with a `JsonMapper` that has `FAIL_ON_TRAILING_TOKENS` enabled: syntax is strict, semantics are tolerant. Trailing garbage after the object is refused; the response must be a JSON object.
3. `root.get(field)` for the five required fields; each must be a non-blank JSON string, otherwise "the fulfilment answer lacks the field X".
4. Every other property is simply never read (the reader uses a tree, so no unknown-property feature is involved).
5. The receipt's `orderId` must equal the order asked for.
6. A body above 64 KiB (counted in characters after it was buffered) is refused even when it is valid JSON (17 section 8 item 22).
7. `ShipmentService.record` copies only the known receipt fields into the module's own `ShipmentView` and takes `shippedAt` from the injected clock, so the added field cannot leak through the module boundary even by accident.

### Producer rules (the service and the lab mode)

1. Add fields only at the END of the object (`ShipmentController.toJson` builds a `LinkedHashMap`, appends `estimatedDeliveryDays` after `status` only in `EVOLVED`).
2. Never rename, retype or remove a field in the same version as an addition: expand first, migrate consumers, contract later (two-release deprecation).
3. The extra field appears on every representation of the same shipment (create, replay, GET), so a client cannot depend on which one it saw.
4. The evolution is a lab MODE (sticky until reset), not a code branch of the contract suite: `ShipmentContract` runs in `EVOLVED` mode and asserts that the five required fields still hold and the new field follows `status`.

### Worked examples

1. Additive change survived (S07-11). Service in `EVOLVED`: the monolith places the standard order; `HttpFulfilmentPort` receives `{"shipmentId":"SHP-000001","orderId":"ORD-000001","carrier":"SIMPOST","trackingCode":"TRK-000001","status":"SHIPPED","estimatedDeliveryDays":2}`, ignores the last field, records the receipt. The order is SHIPPED, the invoice 59000, the monolith's shipment body has six fields in contract order, and the service's own record of ORD-000001 still has `estimatedDeliveryDays` 2.
2. Breaking change caught (ILLUSTRATIVE, mirrors `everyRequiredFieldIsEnforced`). A future service renames `trackingCode` to `trackingNumber`. The client does not find `trackingCode` and throws `FulfilmentUnavailableException("the fulfilment answer lacks the field trackingCode")`. The delivery is recorded FAILED, the order stays INVOICED, redelivery fails the same way, `GET /lab/events` shows it. Nothing wrong is stored. Compare option D, which would have shipped an order with an empty tracking code.
3. Type drift (mirrors `aBlankOrNonTextualFieldIsRejected`). The service starts to send `"status":{"code":"SHIPPED"}`; a non-string `status` is refused the same way.

## Consequences

### Positive

- The additive change costs the consumer nothing: no redeploy, no coordination, and S07-11 can show it in one run.
- A breaking change is loud: it becomes a recorded FAILED delivery with a message that names the missing field, not a corrupted record.
- The module's published language (`ShipmentReceipt`, `ShipmentView`, the HTTP body of `GET /shipments`) is decoupled from the wire format; the only translation point is `ShipmentService.record`.
- The reader is a single class tested without Spring against a fake JDK `HttpServer` (`HttpFulfilmentPortAdapterTest`, 20 tests).

### Negative

- The reader checks the PRESENCE and type of the five fields, not their value domain: a response with `"status":"PENDING"` or another carrier would be accepted, recorded as a shipment and followed by `OrderShipped`. The contract suite pins the values on the service side; the client does not re-check them. This is a deliberate trade for tolerance but also a gap (reported with this ADR).
- Tolerance hides unused fields: nobody learns that the service started to send something the monolith should now use. The feedback loop is a human reading the contract, not the build.
- The 64 KiB cap is applied after the body is buffered, so it bounds what is parsed and kept, not what is read (17 section 8 item 22).
- The two sides share no code; drift in the five required fields is caught only by `ShipmentContract` (service side), the adapter tests (client side against a fake) and scenario S07-09/S07-11. A change that keeps both suites green but changes the real pair would still surface only at the first remote run (17 section 8 items 11 and 12).
- The producer is strict on input: adding a REQUEST field needs the service deployed first, which is the reverse of the freedom the response side enjoys.

## Validation

All items are PREDICTED to pass, none was run.

| Evidence | Where | Check ID |
|---|---|---|
| Client against a fake server: `anUnknownFieldIsTolerated`, `everyRequiredFieldIsEnforced`, `aBlankOrNonTextualFieldIsRejected`, `trailingGarbageAfterTheJsonObjectIsRejected`, `emptyBodyOrNonObjectBodyBecomesUnavailable`, `aBodyLargerThanTheCapIsRejectedEvenWhenItIsValidJson`, `aReceiptForAnotherOrderIsRejected`, `ok200ReplayIsAcceptedToo` | [HttpFulfilmentPortAdapterTest](../../apps/modular/src/test/java/com/senior/ordertown/fulfilment/internal/remote/HttpFulfilmentPortAdapterTest.java) | C-14, C-17 |
| Spring context with a fake service in modes EVOLVED and MALFORMED: `anEvolvedShipmentWithAnUnknownFieldIsReadTolerantlyAndTheFieldDoesNotLeak`, `aMalformedAnswerIsAFailedDeliveryAndNotACrash` | [ModularRemoteModeTest](../../apps/modular/src/test/java/com/senior/ordertown/ModularRemoteModeTest.java) | C-14 |
| Producer side: `evolvedModeAppendsEstimatedDeliveryDaysAfterStatusOnCreateReplayAndGet`, `evolvedIsOnlyAnAdditionAndSwitchingBackToNormalRemovesTheField` | [LabModesTest](../../apps/fulfilment-service/src/test/java/com/senior/fulfilment/LabModesTest.java) | C-14 |
| Shared contract in EVOLVED mode: `evolvedModeAddsEstimatedDeliveryDaysAfterStatusAndKeepsTheRequiredFields` | [ShipmentContract](../../contract/src/test/java/com/senior/ordertown/contract/ShipmentContract.java) | C-12, C-14 |
| Scenario S07-11, 17 assertions: NORMAL shape (3), EVOLVED shape (4), the monolith against the evolved service (10: SHIPPED, 59000, six-field shipment body, no leak, stock 3, consistent) | [S07-11](../../scenarios/S07-11.sh) | C-14 |

What would make the prediction wrong: an order stuck INVOICED with the service in `EVOLVED` mode (the client is a strict reader after all: read `.run/modular.log`), `estimatedDeliveryDays` inside the monolith's own shipment body (the view record leaked the wire format), or a field order in the service that is not the pinned one (a mapper that sorts alphabetically). The hypotheses are listed in the header of S07-11.

## Reversibility

HIGH. The reader is one class behind `FulfilmentPort`; a stricter or schema-based reader replaces `parse` without touching the subscriber. The producer rules are conventions that only matter once a second consumer exists.

## Migration trigger

Reconsider when a second consumer of the service appears (move to consumer-driven contract tests so that each consumer states which fields it reads, and the producer's pipeline fails when a field a consumer needs would change), when a breaking change is unavoidable (introduce `/api/v2` and run both versions for a deprecation period), or when value-domain drift (for example a new status) must be refused by the client (validate `status` and `carrier` against the contract's values and fail the delivery).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (contract tests, backward-compatible evolution), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../12-SECURITY.md](../12-SECURITY.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md)
- Source: [HttpFulfilmentPort](../../apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/remote/HttpFulfilmentPort.java), [ShipmentService](../../apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/ShipmentService.java), [service ShipmentController](../../apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/ShipmentController.java), [service StrictBodyReader](../../apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/StrictBodyReader.java), [service LabMode](../../apps/fulfilment-service/src/main/java/com/senior/fulfilment/config/LabMode.java)
- Known limitations: 17 section 8 [item 8](../17-VERIFICATION.md), [item 10](../17-VERIFICATION.md), [item 11](../17-VERIFICATION.md), [item 12](../17-VERIFICATION.md), [item 22](../17-VERIFICATION.md)
