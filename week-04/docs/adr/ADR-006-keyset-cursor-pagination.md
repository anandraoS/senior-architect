# ADR-006: Keyset (cursor) pagination with canonical opaque cursors

## Status

- Decision status: ACCEPTED for Week 04.
- Evidence status: GENERATED / NOT EXECUTED. All cursor and pagination tests are PREDICTED to pass, not run. Limit: 17 section 8 item 10 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-002](ADR-002-in-memory-store-no-database.md), [ADR-003](ADR-003-rest-json-primary-contract.md), [ADR-007](ADR-007-uniform-error-model-and-input-validation.md), [ADR-014](ADR-014-idempotent-courier-events-by-event-id.md).

## Context

### Business context

A parcel history can grow while a client reads it (couriers post events), and a partner may walk all 100 parcels while new events arrive. A client that pages with an offset and receives a page twice or misses an item would show a customer a wrong history. The design must stay correct under appends and cheap for the server.

### Functional requirements

- `GET /api/v1/parcels/{id}/history?limit&cursor`: oldest event first, `nextCursor` null on the last page, `limit` echoes the effective limit (default 20, maximum 100).
- `GET /api/v1/parcels?status&limit&cursor`: ascending id order, optional status filter, same limits.
- `PP-000050` has 45 events: with `limit=20` the pages are 20, 20 and 5; `GET /api/v1/parcels?limit=100` returns all 100 parcels in one page; `limit=20` gives five pages; `status=IN_TRANSIT` filters to 40.
- A bad cursor is 400 `invalid_cursor`; an empty `limit=` means the default 20 (not an error).

### Non-functional requirements

- Stable under appends: an event posted between two page requests is neither duplicated nor skipped.
- Cost independent of the page position (no skip scan).
- A tampered cursor must never crash or leak (strict decode, bounded length).

### Constraints

- No total count and no random page access (17 section 8 item 10): only "next".

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Keyset cursor naming the last delivered item: `h1:<seq>` for history, `l1:<parcelId>` for the list, base64url without padding (chosen) | Yes | Stable for appends, O(page) work, simple. |
| B. Offset and limit (`?offset=40`) | Yes | Easiest to explain and supports jumps; items shift when data is appended or removed, and large offsets are costly in a database. |
| C. Page number and page size | Yes | Same flaws as B in friendlier clothing. |
| D. Signed (HMAC) cursor | Yes | Prevents hand-built cursors and tampering; needs a key and rotation; the cursor carries no secret here, so the benefit is small. |
| E. Server-held cursor (a snapshot id stored on the server) | Yes | Consistent snapshot across pages; needs state with a lifetime, which the stateless lab avoids. |
| F. Time-based paging (`since=<timestamp>`) | Yes | Natural for event feeds; equal timestamps can split a page unless combined with a tie-breaker. |

Selection criteria, in order: (1) correct under appends, (2) stateless server, (3) cost independent of position, (4) the contract is small and testable.

## Decision

Option A.

- [Cursor](../../backend/core/src/main/java/com/senior/parcelpath/core/domain/Cursor.java): `encodeSeq(lastSeq)` writes `h1:<seq>`, `encodeId(lastId)` writes `l1:<id>`, both through `Base64.getUrlEncoder().withoutPadding()`. Decoding is strict: length 1..128, URL-safe decode, then the text must re-encode to exactly the same cursor (rejects padding, stray characters, non-zero trailing bits, invalid UTF-8), the prefix must match, a history sequence is 1 to 9 digits without leading zeros and at least 1, a list id must match `^PP-[0-9]{6}$`. Everything else is `invalid_cursor` (400).
- [TrackingService.history](../../backend/core/src/main/java/com/senior/parcelpath/core/service/TrackingService.java): `from = decodeSeq(cursor)` (0 for no cursor), `slice(from, limit)` copies events with seq greater than `from` under the parcel lock; `nextCursor` is set only when events remain after the slice (a last page that is exactly full has no cursor), and encodes the last delivered `seq`. A cursor at or beyond the end gives an empty page. `list()` starts at array position `index(cursorId)` and uses a lookahead (`items.size() == limit` with one more match) to decide `more`.
- Validation order: id, limit, cursor, then 404 (id valid and limit valid before the cursor is decoded).
- The page size is validated by `RequestValidation.limit` (null or blank to 20, `[0-9]{1,18}`, 1..100) and the gRPC mapping treats `limit` 0 as the default.
- The cursor is opaque by convention, not signed, not secret (item 10 and the `Cursor` Javadoc); a client could build `h1:5` by hand and jump, which does not give access to anything it could not already read.

## Rejected alternatives and reasons

- B and C: shift under appends; the history of a live parcel is exactly such data.
- D: no secret to protect; revisit if cursors ever encode filters or permissions.
- E: needs state and expiry handling.
- F: needs a tie-breaker; `seq` already is one.

## Consequences

### Positive

- Appends never disturb earlier pages: for history, new events get higher `seq`, so a cursor `h1:20` always means "after event 20" (`aCourierEventAppendedBetweenPagesChangesNeitherEarlierItemsNorCreatesDuplicates`).
- Each page is O(limit) after an O(1) positional start; no total scan for history.
- Illustrative arithmetic (ILLUSTRATIVE): walking 45 events with limit 20 costs three requests and 45 event copies; with an offset-based design a single append between page 1 and 2 would repeat event 20 or skip one depending on the ordering.

### Negative

- No total count, no jump to page N, no backwards navigation (item 10).
- The list cursor assumes ids are never deleted: in a database the "after id" predicate stays correct, but a position-based lookup in memory relies on the array index equal to the id number. A future delete would need a tombstone or a different structure.
- `list()` with a filter scans from the cursor position forward; in memory this is cheap, in a database it needs an index on `(status, id)`.
- A hand-built cursor is accepted if canonical; there is no integrity protection.

## Risks and failure modes

- Clients build or parse cursors (they are told not to); a later format `h2:` needs a new prefix and a migration (the prefix is the versioning hook).
- `reset()` between pages can make a cursor refer to different content; acceptable for the lab (ADR-002).
- A very large `limit` multiplies response size; the maximum 100 bounds it.

## Operational burden

None beyond the 400 `invalid_cursor` rate as a signal of a misbehaving client.

## Reversibility

MEDIUM: the encoding is internal, but clients may have stored cursors; the `h1:`/`l1:` prefixes allow a compatible second format.

## Evidence and verification

- Tests (PREDICTED to pass, not run): `CursorTest` (8: round trips, `encodingIsBase64UrlWithoutPaddingOfTheDocumentedText`, `tamperedSeqCursorsAreRejected`, `wrongPrefixIsRejected`, `nullEmptyAndOversizeCursorsAreRejected`), `TrackingServiceTest` (`historyPagesAreTwentyTwentyAndFive`, `historyOfExactlyOnePageHasNoNextCursor`, `anEventAppendedBetweenPagesIsNeitherDuplicatedNorSkipped`, `listNextCursorIsNullWhenTheFilteredRemainderFitsExactly`), `PaginationApiTest` (5), `ValidationTest.anInvalidHistoryCursorIs400` and `anInvalidListCursorIs400`, `ProtocolParityTest.everyPageOfTheLongHistoryMatchesWithTheSameCursors`.
- Scenario: S04-03 (three pages 20, 20, 5; concatenated seq 1..45; final cursor null; tampered cursor 400; an event appended between pages).

## Migration trigger

Reconsider if: ids can be deleted (change the list structure and keep the cursor contract); clients need page jumps or totals (add a separate count endpoint, not offsets); cursors need to carry filters (sign them); a backing database arrives (back the cursor with a composite index).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-01 access patterns)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../13-QUESTIONS.md](../13-QUESTIONS.md)
- Known limitation: [17 section 8 item 10](../17-VERIFICATION.md)
