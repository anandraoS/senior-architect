# ADR-013: One error body, strict hand-read JSON, and error mapping at the edge of every variant

## Status

- Decision status: ACCEPTED for Week 06.
- Evidence status: GENERATED / NOT EXECUTED. The tests named below are PREDICTED to pass, not run. Jackson 3 feature names, Spring 7 behaviour for unmapped paths and wrong methods, and Tomcat 11 handling of odd requests are UNVERIFIED (checks C-01 and C-09; verify on the Mac). Limits: 17 section 8 items 6, 20 and 22 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-002](ADR-002-money-as-long-minor-units-inr-only.md), [ADR-004](ADR-004-clean-architecture-variant.md), [ADR-005](ADR-005-hexagonal-variant-ports-and-adapters.md), [ADR-006](ADR-006-onion-variant.md), [ADR-010](ADR-010-shared-black-box-contract-suite.md), [ADR-011](ADR-011-fault-point-seam-for-failure-injection.md), [ADR-012](ADR-012-idempotency-fingerprint-and-replay.md).

## Context

### Business context

The four applications are compared by what is different INSIDE them, so from OUTSIDE they must be indistinguishable. The most visible part of an HTTP API is its failures: which status, which code, which body. If layered answers 422 and hexagonal 400 for the same mistake, a client (and the contract suite) would learn about the framework instead of the architecture. For money, the way a request is read matters as much: a body that silently ignores an unknown field, accepts `100.5` for an amount in minor units or takes the second of two `amountMinor` values is a source of wrong transfers.

### Functional requirements (brief section 3)

- Error body for EVERY failure: `{"status":422,"error":"insufficient_funds","message":"..."}`, exactly these three fields, in this order; `status` equals the HTTP status.
- Codes and statuses: 400 `invalid_request`, `idempotency_key_required`, `invalid_idempotency_key`, `invalid_account_id`; 404 `account_not_found`, `transfer_not_found`, `not_found`; 405 `method_not_allowed`; 415 `unsupported_media_type`; 422 `invalid_amount`, `same_account`, `insufficient_funds`, `idempotency_key_reused`; 500 `transfer_failed` (any unexpected exception on a transfer, after a full rollback). The body never shows an exception class or a stack.
- Request bodies must be `application/json` in UTF-8 (a different charset is also 415). Reading is strict: malformed JSON, trailing tokens, unknown properties, duplicate properties, wrong types, a missing field, an empty or non-object body, and an `amountMinor` that is not an integer fitting a `long` (a fraction, an exponent, a string, a value beyond the `long` range) all answer 400 `invalid_request`.
- Order of checks for `POST /transfers` (identical everywhere): media type, JSON shape, header present then valid, amount range, same account, then inside the transaction the idempotency lookup, account existence (from, then to), funds, apply. A malformed body is judged BEFORE the header.
- Field order of every success body is the order of the contract (`transferId, fromAccount, toAccount, amountMinor, status, fromBalanceMinor, toBalanceMinor, createdAt`).
- Message texts may differ between variants; only the code and the status are contractual (17 section 8 item 6).

### Non-functional requirements

- A parser message may quote the body, so it is never returned.
- The way an inner ring signals a failure must not contain an HTTP status (ADR-009 keeps `org.springframework` and `jakarta` out of the inner rings, and a status code is a web concern).

### Constraints

- Four independent builds (ADR-001): nothing is shared, so each variant has its own error type, mapper factory and reader.
- Spring Boot 4 / Spring 7 / Jackson 3 (`tools.jackson.*`) behaviour is unverified here. In Jackson 3 properties are sorted alphabetically by default (stated in the source comments, UNVERIFIED), so the field order must be set explicitly.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. The adapter reads the body itself (bytes, UTF-8 decode, `readTree`, field-set and type checks), uses one strict mapper, and translates the variant's failure type into the one error body at the edge (chosen) | Yes | Strictness does not depend on a framework default; every rule is a method that a plain JUnit test can call. More code than annotations. |
| B. `@RequestBody` with a record, Jackson defaults, Bean Validation annotations | Yes | Least code, idiomatic. Defaults differ by Jackson version (coercion of `"10000"` or `100.5` to a long, unknown properties, duplicates), error messages and statuses come from the framework, and validation annotations would put `jakarta.validation` into the types the inner ring shares. |
| C. RFC 9457 `application/problem+json` (`ProblemDetail`) | Yes | The standard for HTTP APIs and what a real API should consider. Rejected for the lab: it changes the body shape, Boot's default handling is switched off here (`spring.mvc.problemdetails.enabled=false`), and a three-field body is easier to compare byte for byte. |
| D. A shared error library (one jar of error codes and a handler) | No | Violates independent builds (ADR-001); would also hide that each architecture places the mapping differently. |
| E. Lenient reading (ignore unknown properties, coerce types) | Yes | Postel's law is a poor fit for money: a typo in a field name must not become a default value. |
| F. Map exceptions in the inner ring (the use case returns an HTTP status) | No | Puts a web concept into the ring the dependency rule protects. |

Selection criteria, in order: (1) identical external behaviour, (2) strict reading of money requests, (3) no HTTP concept in an inner ring, (4) every rule testable without Spring, (5) the mapping is easy to find.

## Decision

Option A. Each variant has a strict body reader, a strict mapper factory and an error mapping at the web edge.

| Variant | Body reader | Mapper factory | Failure type that reaches the edge | Mapping | Unexpected failure on a transfer becomes `transfer_failed` in |
|---|---|---|---|---|---|
| layered | `web.StrictBodyReader` (`@Component`), `web.TransferRequest` | `config.AppConfig` | `PocketBankException` subtypes from `model`, `ApiException` from the web layer | `web.ApiExceptionHandler` (`@RestControllerAdvice`) with `web.ApiError` | `TransferController.guarded` wraps into `TransferFailedException` |
| clean | `adapter.web.RequestBodies` (static, no servlet or Spring type) | `adapter.web.WebJson.newMapper()` | the use case does not throw to the web: it calls `TransferOutputBoundary.presentFailure(TransferFailure(FailureKind, cause))` | `TransferPresenter` and `ApiErrors.forKind(FailureKind)`; `ApiExceptionHandler` for read endpoints and framework errors | `TransferMoneyInteractor.execute` catches `RuntimeException`, `FailureKind.of(e)` |
| hexagonal | `adapter.in.web.TransferRequestParser` (read in `TransferController`) | `adapter.in.web.StrictJsonMapper.create()` | the sealed `domain.DomainException` hierarchy (no status code in the domain) | `ApiExceptionHandler.map`: an exhaustive `switch` over the sealed types | the handler itself, by checking `POST /api/v1/transfers` on the request URI |
| onion | `infrastructure.web.BodyReader` | `infrastructure.web.WebMapperConfig` | `ApplicationException` hierarchy built by the application service (`translate(DomainException)`) | `ApiExceptionHandler` | `TransferApplicationService.transfer` wraps into `TransferFailedException` |

Every reader does the same steps: require `application/json` with no charset or UTF-8 (415); read at most a fixed number of bytes (layered and clean 16 KiB, hexagonal and onion 4096 bytes; an oversized body is 400 `invalid_request`); decode strictly as UTF-8; blank is `invalid_request`; `readTree` with a mapper that has `FAIL_ON_TRAILING_TOKENS`, `STRICT_DUPLICATE_DETECTION` and alphabetical sorting disabled (layered, hexagonal and onion also enable `FAIL_ON_UNKNOWN_PROPERTIES`); the tree must be an object with exactly the three known properties, strings for the accounts, and for `amountMinor` an integral number that fits a `long`. Parser messages are discarded. The values (key format, amount range, existence) are the use case's business and are judged later, in the documented order.

Two details that look like inconsistencies and are not:

- Ill-formed ids answer differently by endpoint, on purpose: `GET /accounts/{id}` with `bad_id` is 400 `invalid_account_id`; `POST /transfers` with `from` `bad_id` is 404 `account_not_found` (the transfer cannot name an account that cannot exist); `GET /transfers/{id}` with a malformed id is 404 `transfer_not_found`.
- Unknown path and wrong method answer in the contract body because Boot's problem details and static resources are switched off (`spring.mvc.problemdetails.enabled=false`, `spring.web.resources.add-mappings=false`) and the exception handler extends `ResponseEntityExceptionHandler`, so 404 `not_found`, 405 `method_not_allowed` and 415 `unsupported_media_type` come out in the three-field body. `/lab/**` with lab mode off is 404 `not_found` by a guard controller (ADR-014).

### Worked examples

1. Money must not be guessed. `POST /transfers` with `"amountMinor":"10000"` (a string), `100.5`, `1e3` or `99999999999999999999` answers 400 `invalid_request` and moves nothing. `wrongTypedValuesAnswer400InvalidRequest` tries eleven wrong-typed bodies; the same cases appear in `StrictBodyReaderPlainTest.amountsThatAreNotIntegersFittingALongAreInvalid` (layered), `RequestBodiesPlainTest.amountMustBeAnIntegralNumberThatFitsALong` (clean), `TransferRequestParserPlainTest.amountsThatAreNotIntegersFittingALongAreRejected` (hexagonal) and `WebJsonPlainTest.amountMustBeAnIntegralNumberThatFitsALong` (onion), with no Spring context.
2. The same mistake, one answer. Amount 0 with ACC-A to ACC-A answers 422 `invalid_amount`, not `same_account`, because the amount is judged first (`checksRunInTheDocumentedOrder`); a bad key with a bad body answers `invalid_request` (`malformedBodyIsJudgedBeforeTheIdempotencyKey`).
3. A real failure looks like a failure. With `AFTER_DEBIT` armed the client gets 500 `transfer_failed` and the message "the transfer could not be completed; nothing was changed" (hexagonal text); the log, not the body, gets the cause. `assertRollbackAt` checks that the body contains neither `Exception` nor `at com.`.

## Rejected alternatives and reasons

- B (framework binding): shorter, but the strictness would be whatever Jackson 3 and Spring 7 default to, and nobody has verified those defaults here.
- C (problem+json): the better public API, a poorer lab; see the migration trigger.
- D (shared library): contradicts ADR-001. E (lenient): wrong for money. F (status in the inner ring): breaks the dependency rule.

## Consequences

### Positive

- Every failure has one shape, tested by `everyErrorBodyHasExactlyStatusErrorMessageInOrder` (ten error situations, each checked for exactly three fields in the raw order and `status` equal to the HTTP status).
- The reading rules are plain methods: four independent unit-test families (`StrictBodyReaderPlainTest` 14, `RequestBodiesPlainTest` 16, `TransferRequestParserPlainTest` 15, `WebJsonPlainTest` 11) need no Spring context.
- The domain and the inner rings know no status code; the mapping is one readable place per variant (hexagonal: an exhaustive switch over a sealed hierarchy, so a new domain error that is not mapped does not compile).

### Negative

- Four copies of the reader, the mapper factory and the mapping (ADR-001). They already drifted in details the contract does not test (17 section 8 item 20): layered adds a `Location` header on 201; hexagonal answers `invalid_request` for other framework 4xx statuses (406, 413) where layered, clean and onion answer `not_acceptable` or `request_error`; the body size limit is 16 KiB in layered and clean and 4096 bytes in hexagonal and onion (not in the contract, reported); the unexpected-failure rule is a URI check in hexagonal and a catch in the controller, interactor or application service elsewhere.
- Hand-reading is more code and more risk than annotations; the three-field body is not RFC 9457.
- Message texts differ (item 6), so a client must not parse them.
- Some malformed requests may never reach the application: Tomcat 11 can reject a header value (spaces, 65 characters) before Spring sees it, so S06-04 may see a status other than the documented one for those rows (17 section 8 item 22). UNVERIFIED.

## Risks and failure modes

- A Jackson 3 feature name or default differs from the source comments (`STRICT_DUPLICATE_DETECTION` on `StreamReadFeature`, `FAIL_ON_TRAILING_TOKENS`, `SORT_PROPERTIES_ALPHABETICALLY`): the build fails to compile (loud) or a strictness test fails on one variant (C-01, C-09).
- A new domain error that nobody maps: hexagonal fails to compile; layered, clean and onion would reach their generic fallback, whose exact code I did not verify (the hexagonal fallback is 500 `internal_error` outside `POST /transfers`). The contract suite would catch it only if a test provoked it.
- The handler leaks a message: `ApiError.toJson` escapes the message (`errorMessageIsEscapedAsJson`); parser exceptions are never forwarded; the log may contain the cause (acceptable on loopback, not elsewhere).
- Field order: if Jackson sorts properties again the contract tests that compare the raw text fail (`assertRawOrder`).

## Operational burden

None at run time beyond the log lines (the server log holds causes; the body does not). Keep the four readers in step when the contract changes: the contract suite is the alarm.

## Reversibility

HIGH. Replacing the hand reader by annotations or the error body by problem+json changes the web adapter of one variant at a time and the contract suite once. The inner rings do not change, which is the point.

## Evidence and verification

- Tests (PREDICTED to pass, not run): layered `StrictBodyReaderPlainTest`, `ApiErrorPlainTest` (`errorBodyHasExactlyStatusErrorMessageInThatOrder`, `errorMessageIsEscapedAsJson`, `transferFieldOrderAndTimestampFormat`); clean `RequestBodiesPlainTest` (`bodyOverTheLimitIsInvalidAndAtTheLimitIsRead`, `otherMediaTypesAndCharsetsAreUnsupported`), `TransferPresenterPlainTest` (`everyFailureKindIsTranslatedToTheContractStatusAndCode`, `transferFailedNeverRevealsTheCause`), `FailureKindPlainTest`; hexagonal `TransferRequestParserPlainTest` (`duplicatePropertiesAreRejected`, `trailingTokensAreRejected`, `otherMediaTypesAndCharsetsAreRefusedWith415`); onion `WebJsonPlainTest` (`errorBodyListsStatusErrorMessageInThatOrder`, `applicationErrorsMapToTheContractStatuses`); contract suite `malformedJsonAnswers400InvalidRequest`, `trailingTokenAnswers400InvalidRequest`, `unknownPropertyAnswers400InvalidRequest`, `duplicatePropertyAnswers400InvalidRequest`, `wrongTypedValuesAnswer400InvalidRequest`, `missingFieldAnswers400InvalidRequest`, `emptyAndNonObjectBodiesAnswer400InvalidRequest`, `nonJsonMediaTypeAnswers415`, `unknownPathAnswers404NotFound`, `wrongMethodAnswers405MethodNotAllowed`.
- Scenarios: S06-04 (validation and error parity across running variants; a table of invalid requests), S06-02 (the 500 body after rollback).
- Checks: C-01 (Boot 4 and the Jackson 3 packages resolve), C-09 (error-body parity across variants).

## Migration trigger

Reconsider if: the API gets external clients (adopt RFC 9457 problem+json and version the error shape); the readers drift more than the contract can see (extend the contract with the 4096/16 KiB limit, the `Location` header and the other 4xx rows); a fifth variant needs a fifth reader (extract a tested reader into a shared test-scoped fixture or a small library, giving up independence); Jackson 3 is shown to give strict behaviour by configuration alone (reduce the hand parsing).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../10-TESTING.md](../10-TESTING.md), [../12-SECURITY.md](../12-SECURITY.md)
- Source: [layered StrictBodyReader](../../variants/layered/src/main/java/com/senior/pocketbank/web/StrictBodyReader.java), [clean RequestBodies](../../variants/clean/src/main/java/com/senior/pocketbank/adapter/web/RequestBodies.java), [clean TransferPresenter](../../variants/clean/src/main/java/com/senior/pocketbank/adapter/web/TransferPresenter.java), [hexagonal ApiExceptionHandler](../../variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/in/web/ApiExceptionHandler.java), [hexagonal StrictJsonMapper](../../variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/in/web/StrictJsonMapper.java), [onion BodyReader](../../variants/onion/src/main/java/com/senior/pocketbank/infrastructure/web/BodyReader.java), [scenario S06-04](../../scenarios/S06-04.sh)
- Known limitations: [17 section 8 item 6](../17-VERIFICATION.md), [item 20](../17-VERIFICATION.md), [item 22](../17-VERIFICATION.md)
