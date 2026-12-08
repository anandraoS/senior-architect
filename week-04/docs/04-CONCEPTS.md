# 04 - Concepts (Week 04, ParcelPath study guide)

Status: GENERATED / NOT EXECUTED. This is a study guide. Every number below is hand-computed or ILLUSTRATIVE; nothing was measured.
Anything that depends on how Spring Boot 4, Spring 7, Tomcat 11, Jackson 3, grpc-java or a macOS tool behaves is marked
UNVERIFIED or "verify on the Mac" with a check ID from [17 Verification](17-VERIFICATION.md). No benchmark result is claimed: where a
comparison is discussed you get a PREDICTED direction, the reasoning, and when the prediction would be wrong.

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [03 Architecture](03-ARCHITECTURE.md) |
[05 Notes](05-NOTES.md) | [06 Code walkthrough](06-CODE-WALKTHROUGH.md) | [09 Scenarios](09-SCENARIOS.md) |
[11 Performance](11-PERFORMANCE.md) | [12 Security](12-SECURITY.md) | [13 Questions](13-QUESTIONS.md) |
[18 Technology comparisons](18-TECHNOLOGY-COMPARISONS.md) | [ADR index](adr/README.md)

## How to use this guide

Each concept has three layers. Read them in order the first time; later, jump to the layer you need.

| Layer | Purpose |
|---|---|
| In a kid's words | An everyday picture so the idea sticks before the vocabulary arrives |
| Precisely | The accurate technical statement, with the terms an interviewer expects |
| In ParcelPath | The exact place in this repository where the idea is visible, with the scenario or test that exercises it |

The guide has three tiers. Each tier ends with worked examples (at least two per tier) that you can redo by hand. A hand-computed
example is labelled ILLUSTRATIVE; an example that needs a running system tells you which script to run on the Mac, and its
measurement table is left BLANK for you to fill in.

| Tier | You can already | Concepts | Worked examples |
|---|---|---|---|
| Beginner | Call a URL with `curl` | Request and response, REST resources, status codes, JSON, what a port is, what a connection is, a first look at gRPC | B1 to B4 |
| Intermediate | Read a controller | HTTP/1.1 keep-alive, HTTP/2 and h2c, connection pooling, TLS and ALPN, protobuf wire format, keyset pagination, idempotency, error models | I1 to I5 |
| Advanced | Read a thread dump | Deadlines, budgets, timeouts and cancellation, thread models, Little's law, schema evolution, observability and honest benchmarks | A1 to A5 |

The story to keep in mind: a parcel-tracking API where customers read tracking over REST or gRPC, couriers post scan events, and the
estimate comes from a slow courier planning service. The week asks one question: how do you keep a fast service fast when the
network, the protocol and a slow neighbour all change the picture?

---

# Tier 1: Beginner

## 1.1 Request and response

**In a kid's words.** You ask the librarian for a book (the request); she hands one back or says "we do not have that" (the response).
You always speak first, she always answers.

**Precisely.** HTTP is a request-response protocol. A request has a method (GET, POST), a target (path and query), headers and an
optional body. A response has a status code, headers and an optional body. The server does not send anything unasked on a plain
HTTP/1.1 connection.

**In ParcelPath.** `GET /api/v1/parcels/PP-000050/tracking` returns a JSON document. `POST /api/v1/parcels/PP-000030/events` sends a
body. The request id header `X-Request-Id` is echoed back so you can find one request in the logs (FR for request ids in
[01 Requirements](01-REQUIREMENTS.md)).

## 1.2 Resources and REST

**In a kid's words.** Every parcel has its own address on the street. To look at parcel 50 you go to parcel 50's door; to see its
diary you go to the door marked "history".

**Precisely.** REST models the system as resources named by URLs, manipulated with a small fixed set of verbs, with
representations (here JSON) transferred. GET is safe and idempotent; POST creates or acts and is not idempotent by default.
REST is a style, not a standard: "which status code for which problem" is a team decision written down in a contract.

**In ParcelPath.** Resources: `/api/v1/parcels/{id}/tracking`, `/history`, `/eta`, `/events` (POST), and the list `/api/v1/parcels`.
The contract is the OpenAPI file in `contracts/` (ADR-012); the `ErrorBody.error` enum there has 21 codes.

## 1.3 Status codes: the shared vocabulary

**In a kid's words.** Traffic lights: green means go, yellow means try something else, red means stop, and a flashing light means
the road itself is broken.

**Precisely.** 2xx success, 3xx redirection, 4xx the caller made a mistake, 5xx the server (or something behind it) failed. The
difference between 502 (the thing behind me answered badly or not at all) and 504 (the thing behind me did not answer in time) matters
because the first says "do not retry blindly, the neighbour is broken" and the second says "it may recover, but your time ran out".

| Code | ParcelPath meaning | Example |
|---|---|---|
| 200 | Read ok, or an event replayed | tracking of `PP-000050`; the same event posted twice |
| 201 | A new event stored | first post of `eventId` `evt-0001` (an `eventId` has 8 to 64 characters) |
| 400 | The request is malformed or breaks a rule | limit 0 on the list, bad id, bad cursor |
| 401 | Wrong courier token | `X-Courier-Token` differs from the server's |
| 404 | Unknown parcel (well-formed id) or unknown path | `PP-000000` |
| 409 | Valid request, conflicts with state | moving DELIVERED to IN_TRANSIT; reusing an `eventId` with other content |
| 411, 413, 415 | Body rules | no Content-Length; over 16384 bytes; not `application/json` |
| 502 | The courier planner broke | simulator stopped, or an answer of the wrong shape |
| 503 | The server is not configured for this | courier token unset on the server |
| 504 | The courier planner was too slow for the budget | `X-Deadline-Ms: 500`, courier delay 3000 ms |

## 1.4 JSON and why strict readers matter

**In a kid's words.** A form has boxes. If someone writes extra things in the margin, you can ignore them or you can send the form back.
A strict clerk sends it back, which catches typos like `statuss`.

**Precisely.** JSON is a text format for objects, arrays, strings, numbers, booleans and null. A server can be tolerant (ignore unknown
fields) or strict (reject them). Being strict about what you accept and tolerant about what you read from others is a common stance:
here the courier endpoint rejects unknown properties and wrong types, while the contract checker that reads server responses ignores
fields it does not know (so adding a field is not a breaking change).

**In ParcelPath.** `CourierEventController` parses with a strict reader: malformed JSON gives 400 `malformed_json`, an unknown
property or wrong type gives 400 `invalid_request`. Jackson 3 behaviour is UNVERIFIED until the tests run (check C-03).

## 1.5 Ports, sockets and connections

**In a kid's words.** A building (the computer) has many numbered doors (ports). A phone call (a connection) takes time to set up, but
once connected you can talk for a while without dialling again.

**Precisely.** A TCP connection is identified by source address and port plus destination address and port. Setting it up costs a
round trip (the three-way handshake). A server listens on a port; the client picks a temporary source port. Loopback (`127.0.0.1`)
is the machine talking to itself: it has almost no network latency, which is both convenient and a trap, because real networks
add round trips that make connection setup far more expensive than you will see locally.

**In ParcelPath.** Five ports on loopback: 20401 REST, 20402 gRPC plaintext, 20403 REST TLS (only with `--tls`), 20404 WebFlux, 20405
the courier simulator. Binding to `127.0.0.1` only is a secure default (INV-LOOPBACK).

## 1.6 A first look at gRPC

**In a kid's words.** REST is like writing letters with a postcard format everyone can read. gRPC is like a phone line with an agreed
shorthand: it is faster to say, but you both need the same phrase book.

**Precisely.** gRPC is a remote procedure call framework: you define services and messages in a `.proto` file; code generators
produce client stubs and server skeletons; messages are encoded as protobuf (compact binary); calls ride on HTTP/2; each call
ends with a status code and optional trailers; the caller can attach a deadline. It trades human readability for compactness,
strong typing and built-in deadlines and streaming.

**In ParcelPath.** `parcelpath.v1.ParcelTracking` has `GetTracking`, `ListHistory`, `GetEta`. The same `TrackingService` answers it and REST
(ADR-003); the `lab-tools` command `grpc-call` is a tiny client so you do not need `grpcurl` (optional, verify on the Mac).

## 1.7 REST versus gRPC in one table

| Question | REST (JSON over HTTP) | gRPC (protobuf over HTTP/2) | PREDICTED effect in this lab (not measured) |
|---|---|---|---|
| Who reads it | Anyone with curl and a browser | Needs a generated client or a tool | Debugging is easier on REST |
| Payload size | Larger (names repeat in every message) | Smaller (field numbers) | gRPC bytes smaller for a history page; hand-computed example I3 |
| Type safety | By convention and OpenAPI | By the compiler | gRPC catches a renamed field at build time |
| Deadlines | A header you invent (`X-Deadline-Ms`) | Part of the protocol | gRPC propagates them for free |
| Streaming | Awkward | First class (not used this week) | Not exercised |
| Caching and proxies | Mature (HTTP caches, CDNs) | Weaker | Not exercised |
| Browser clients | Direct | Needs a gateway (gRPC-Web) | Not exercised |

The honest rule: neither is "faster" in general. The comparison tools in this repository (`serbench`, `grpcbench`, `connbench`) are
REPORT ONLY and their result tables are BLANK until you run them (S04-09, S04-07).

## 1.8 Why the courier is the interesting part

**In a kid's words.** Imagine you must give a customer an arrival time, but you have to phone a courier dispatcher who sometimes takes
ages. How long are you willing to stay on hold?

**Precisely.** A call to a slow dependency makes the caller slow. If you do not bound the wait, a slow neighbour consumes your threads
and takes your fast endpoints down with it. The remedy has three parts: decide how long you can wait (a budget), stop waiting when
it ends (a timeout), and say clearly what happened (504 or 502).

**In ParcelPath.** `GET /eta` calls courier-sim. Tracking and history never call it, so they should stay fast even when ETA is slow
(S04-05 asserts that on the bounded path).

## Beginner worked examples

### B1. Read a tracking response and name every part (ILLUSTRATIVE)

Request (from the quick start, working directory week-04, after `start.sh` and `seed.sh`; marked "verify on the Mac"):

```bash
curl -sS -i http://127.0.0.1:20401/api/v1/parcels/PP-000050/tracking
```

Reading a response of the expected shape:

| Part | What you should see | What it tells you |
|---|---|---|
| Status line | `HTTP/1.1 200` | Found |
| `Content-Type` | `application/json` | The body is JSON |
| `X-Request-Id` | a UUID or the id you sent | The handle for this request in the logs |
| `Cache-Control` | `no-store` | Tracking data must not be cached by intermediaries (ASSUMPTION about why: it changes with every event) |
| Body | `parcelId`, `status`, `eventCount`, `lastEvent`, ... | The parcel's current state |

Exercise: send `PP-000000`. You should get 404 `parcel_not_found`, not 400, because the id matches the pattern `^PP-[0-9]{6}$`. Send
`PP-50`: 400 `invalid_parcel_id`. The difference between "malformed" and "well-formed but absent" is the first thing a client must
be able to tell apart.

### B2. Pick the status code (ILLUSTRATIVE)

For each situation decide the code before checking the table in 1.3.

| Situation | Your answer | Correct code and reason |
|---|---|---|
| A courier posts an event for `PP-000100` (DELIVERED) with status IN_TRANSIT | | 409 `invalid_transition`: valid request, conflicts with state |
| A request has `X-Courier-Token` of the wrong value | | 401 `unauthorized` |
| The same `eventId` is posted twice with the same content | | 200 `replayed:true`, not an error |
| The courier simulator is stopped and someone calls ETA | | 502 `courier_unavailable` |
| The courier takes 3 s and the client allowed 500 ms | | 504 `deadline_exceeded` |
| `limit=0` on the history endpoint | | 400 `invalid_limit` |
| `limit=0` on the gRPC `ListHistory` | | Accepted: 0 means "use the default 20" in the proto contract (a documented difference) |

The last row is a deliberate contract difference, not a bug: proto3 cannot tell "absent" from 0, so 0 means default (ADR-004).

### B3. Hand-draw the three-way handshake cost (ILLUSTRATIVE, ASSUMPTION: 20 ms round trip)

Fetching one small document over a brand-new connection costs one round trip to connect plus one for the request:

| Step | Round trips | Time at 20 ms RTT |
|---|---|---|
| TCP handshake | 1 | 20 ms |
| Request and response | 1 | 20 ms |
| Total, new connection | 2 | 40 ms |
| Total, reused connection | 1 | 20 ms |

On loopback the round trip is a few microseconds, so reuse barely shows locally. That is why the lab reports connection counts and not
only times: the count tells you what would hurt on a real network (S04-07).

### B4. Why a stopped courier must not stop tracking (ILLUSTRATIVE)

Stop only the simulator and call three endpoints:

| Call | PREDICTED result | Reason |
|---|---|---|
| tracking of `PP-000050` | 200 | Never calls the courier |
| history of `PP-000050` | 200 | Never calls the courier |
| ETA of `PP-000050` | 502 `courier_unavailable` (connection refused) | The only endpoint that depends on the courier |

This is "partial availability": the failure of one dependency removes only the features that need it. S04-12 shows recovery with no
restart once the simulator returns.

---

# Tier 2: Intermediate

## 2.1 HTTP/1.1 keep-alive

**In a kid's words.** Instead of hanging up after every sentence, you stay on the call and say the next thing when you are ready.
But the person on the other end only answers one thing at a time, in order.

**Precisely.** HTTP/1.1 connections are persistent by default. A client may reuse one for many requests but, without pipelining
(which practically no one uses), one at a time per connection. To do several requests in parallel a client opens several connections.
Servers limit idle time and requests per connection and close afterwards. Head-of-line blocking: a slow response holds the connection.

**In ParcelPath.** Tomcat settings: `keep-alive-timeout=5s`, `max-keep-alive-requests=100`, `connection-timeout=10s`. The `connbench`
mode `h1-keepalive` uses one shared client; `h1-new` sends `Connection: close` so every request opens a connection.

## 2.2 HTTP/2 and h2c

**In a kid's words.** One phone line, but now you can hold several conversations on it at once, each tagged with a number, so a slow
answer to one does not block the others.

**Precisely.** HTTP/2 multiplexes many streams over one TCP connection, with binary framing, header compression (HPACK) and flow control.
It removes HTTP-level head-of-line blocking but not TCP-level blocking (a lost packet stalls every stream; HTTP/3 over QUIC
addresses that). Browsers use HTTP/2 only over TLS. "h2c" is HTTP/2 over cleartext, started by an upgrade or by prior knowledge;
it is used between services and in labs, rarely on the public internet.

**In ParcelPath.** Port 20401 serves HTTP/1.1 and h2c (`server.http2.enabled`, UNVERIFIED in Boot 4, check C-04). The gRPC port speaks
HTTP/2 by definition. Port 20403 offers HTTP/2 through ALPN. Mode `h2c` in `connbench` multiplexes many streams over one connection.

## 2.3 Connection pooling and reuse

**In a kid's words.** A taxi rank: cabs wait with engines on, so you get one at once. If every passenger needed a new cab built, nobody
would travel.

**Precisely.** A client pool keeps connections open and hands them out. Pool sizing, idle timeouts and acquire timeouts are policy
decisions: too small and callers queue, too large and you exhaust the server, an idle timeout longer than the server's causes
"connection reset" on reuse of a connection the server already closed. A pool must also decide what to do when it is full (queue,
fail fast). Connection setup includes DNS, TCP, TLS; each can be skipped by reuse.

**In ParcelPath.** The courier client is one shared JDK `HttpClient` (it manages its own pool), built once, not per request. The reactive
runtime has a dedicated pool: 512 connections, 1024 pending acquires, 10 s acquire timeout, 10 s idle (ADR-009, ADR-015). Creating
a client per request is the classic anti-pattern the shared client avoids.

## 2.4 TLS and ALPN

**In a kid's words.** Before you tell secrets on the phone, you check the person is who they say (a badge checked against a trusted list)
and you agree on a secret code only the two of you know.

**Precisely.** TLS provides confidentiality, integrity and server authentication. The handshake: the client says which versions and
protocols it supports (including SNI, the name wanted, and ALPN, the application protocols offered); the server picks a version and
protocol and sends a certificate; the client verifies the chain, the name and the validity; both derive session keys. TLS 1.3
needs one round trip for a fresh handshake, TLS 1.2 two (PREDICTED from the protocols, not measured here); resumption can shorten both.
ALPN lets the two sides agree on `h2` or `http/1.1` inside the handshake without an extra round trip.

**In ParcelPath.** `tls-setup.sh` makes a self-signed PKCS12 keystore (`CN=localhost`, SAN `dns:localhost,ip:127.0.0.1`, 30 days) and a PEM for
the client to trust. The password is generated per run and kept in a file with mode 600; it never appears on a command line. `curl
--cacert` is used, never `curl -k`. The connector accepts TLS 1.3 and 1.2 and offers h2 (UNVERIFIED Tomcat 11 API, check C-05).

## 2.5 Protobuf wire format and field numbers

**In a kid's words.** A packing slip with numbered slots: "slot 1: a name, slot 2: a number". You do not write the word "name" on the slip
every time, because both sides know slot 1 is the name.

**Precisely.** A protobuf message is a sequence of fields, each encoded as a tag (field number shifted left 3 bits, OR the wire type) followed by
the value. Wire type 0 is a varint (integers, enums, bools), 2 is length-delimited (strings, bytes, embedded messages, packed
repeated), 1 is fixed 64-bit, 5 is fixed 32-bit. A varint stores 7 bits per byte, least significant group first, the high bit
meaning "more bytes follow". Unknown fields are skipped (and in proto3 retained by recent versions), which is what makes
adding fields safe. Field numbers, not names, are the contract: renaming a field is harmless on the wire; renumbering is breaking.

**In ParcelPath.** `parcel_tracking.proto` package `parcelpath.v1`. The additive v1.1 fields are `courier_id = 8` and `estimated_delivery = 9` on
the tracking message (ADR-012, S04-11). Field numbers 1 to 15 take one tag byte, so the most used fields should carry the low numbers.

## 2.6 Keyset (cursor) pagination

**In a kid's words.** Instead of "give me page 3", you say "I stopped reading at the bookmark; give me the next ten after it". If new pages
are added in front, your bookmark still points to the right place.

**Precisely.** Offset pagination (`LIMIT 20 OFFSET 40`) skips rows, so under concurrent inserts the same row can appear twice or a row can be
missed, and the cost grows with the offset. Keyset pagination remembers the last key seen and asks for "after this key"; the database
can use an index, the result is stable, and the cursor is opaque to the client. Costs: no random access to page N, and the sort key
must be unique and stable.

**In ParcelPath.** History cursors are the base64url (no padding) text of `h1:<seq>`; list cursors `l1:<id>`. A cursor must decode strictly: wrong
alphabet, padding, a leading zero, a negative or overlong number, or another cursor kind is 400 `invalid_cursor` (S04-03). The page size
default is 20; `PP-000050` has 45 events, so pages of 20, 20 and 5.

## 2.7 Idempotency

**In a kid's words.** Pressing a lift button twice does not call two lifts. If a courier's scanner sends "delivered" again because the Wi-Fi blinked,
the system must not record two deliveries.

**Precisely.** An operation is idempotent if doing it several times has the same effect as doing it once. GET, PUT and DELETE are
idempotent by definition; POST is not, so clients add an idempotency key. The server stores the key with the outcome; a repeat
with the same key and same content returns the original result (without a second effect), and a repeat with the same key but different
content is a conflict. This makes retries safe, which is what makes timeouts survivable.

**In ParcelPath.** The `eventId` is the key: 201 for new, 200 with `replayed:true` for the identical repeat, 409 `event_id_reused` for a
different body with the same id (S04-04). The check and the append happen under the per-parcel lock, so two concurrent identical posts
produce one event (INV-ONCE).

## 2.8 One error model, two protocols

**In a kid's words.** Whatever language a customer speaks, the help desk gives the same reason in a standard form so nobody has to guess.

**Precisely.** A uniform error body (`status`, `error`, `message`) with machine-readable `error` codes lets clients branch on code, not on text. For
gRPC the equivalent is the status code plus a trailer carrying the application code, so a client can still branch on `error-code`.

**In ParcelPath.** 21 REST error codes. For gRPC: `invalid_*` gives INVALID_ARGUMENT, `parcel_not_found` gives NOT_FOUND, `already_delivered`
gives FAILED_PRECONDITION, `deadline_exceeded` gives DEADLINE_EXCEEDED, `courier_unavailable` gives UNAVAILABLE; the trailer `error-code` carries the REST code
(ADR-003, ADR-004; S04-01 parity).

## 2.9 Contracts and consumers

**In a kid's words.** Two neighbours agree: "you will always put the milk in the left box". If you change the box, tell them first, or better, never
remove a box, only add new ones.

**Precisely.** A contract (OpenAPI, proto) states what a provider promises. Consumer-driven contracts record what each consumer actually uses; the
provider must keep those passing. A tolerant reader ignores unknown fields and only requires the fields it uses.

**In ParcelPath.** `contracts/consumer-v1-*.json` list the fields the v1 partner reads from two resources (tracking and history); `ContractChecker` checks a live response against them;
the `contract` command runs the same check against any runtime (S04-11).

## Intermediate worked examples

### I1. Count the bytes of one field in protobuf and in JSON (ILLUSTRATIVE, hand-computed)

Field `parcel_id = "PP-000050"` (9 characters), field number 1, wire type 2:

| Encoding | Bytes | Breakdown |
|---|---|---|
| Protobuf | `0A 09 50 50 2D 30 30 30 30 35 30` = 11 bytes | tag `0x0A` (field 1 shifted left 3, OR wire type 2), length `0x09`, then 9 ASCII bytes |
| JSON | `{"parcelId":"PP-000050"}` = 24 bytes | quotes, key name, colon, braces |

The tag is `(1 << 3) | 2 = 0x0A`. Field 2 as a varint would be `(2 << 3) | 0 = 0x10`; field 3 length-delimited `(3 << 3) | 2 = 0x1A`; field 4
length-delimited `0x22`; field 5 length-delimited `0x2A`. The JSON overhead is the repeated key text; the gap grows with the number of messages
in a page, not with the length of values.

### I2. Encode a varint by hand (ILLUSTRATIVE, hand-computed)

Encode 300:

1. 300 in binary is `1 0010 1100`.
2. Split into groups of 7 bits from the low end: `010 1100` (low) then `000 0010` (high).
3. Output the low group first with the continuation bit set: `1010 1100` = `0xAC`; then the high group with the bit clear: `0000 0010` = `0x02`.
4. Result: `AC 02` (two bytes). Values 0 to 127 take one byte.

Decode `AC 02`: `0xAC & 0x7F = 0x2C = 44`; `0x02 << 7 = 256`; `44 + 256 = 300`. This is why field numbers above 15 cost an extra
tag byte, and why large sequence numbers cost more than small ones.

### I3. Size of one tracking event, protobuf versus JSON (ILLUSTRATIVE, hand-computed, ASSUMPTION about the field set)

For an event with `seq = 2` (varint), `status = IN_TRANSIT` (enum 2), `location = "HUB-04"`, `note = "scanned"`, a timestamp, and (an ASSUMPTION of this
example: the proto `TrackingEvent` itself has no event id) one extra id string, a hand calculation gives roughly 50 bytes of protobuf against roughly 125 bytes of JSON.
For the real proto fields only, the same hand count gives about 43 bytes against about 104. The
absolute numbers depend on the exact field set and on the timestamp format (a protobuf `Timestamp` embedded message versus a 20-character
ISO string). Treat the ratio (roughly two to one here) as illustrative. `serbench` measures this with real encoders and reports the
size and the time separately (S04-09); its table in [11 Performance](11-PERFORMANCE.md) is BLANK until you run it.

PREDICTED direction: the protobuf payload is smaller. The prediction would be wrong for payloads dominated by long strings (names are a
small fraction), or when compression is on (gzip removes most of the repeated keys in JSON).

### I4. Keyset versus offset under a concurrent insert (ILLUSTRATIVE, hand-computed)

A parcel has events with `seq` 1 to 45. A reader fetches page 1 (limit 20), then an event is appended (seq 46), then the reader fetches page 2.

| Approach | Page 1 | Event appended | Page 2 request | Result |
|---|---|---|---|---|
| Offset, ascending order | seq 1..20 | seq 46 at the end | offset 20, limit 20 | seq 21..40, no duplicate or gap (appends at the end are harmless in ascending order) |
| Offset, newest first (descending) | seq 45..26 | seq 46 at the front | offset 20, limit 20 | seq 26..7: seq 26 appears again (a duplicate) because every row shifted by one |
| Keyset, newest first | seq 45..26, cursor says "after 26" | seq 46 at the front | after seq 26, limit 20 | seq 25..6, no duplicate, no gap |

ParcelPath history is ascending by `seq`, so the first row of the table applies, which is why this lab shows keyset in a harmless case and
explains the harmful one. The cursor for "after seq 20" is `h1:20`; base64url of its ASCII bytes without padding is `aDE6MjA`, and for `h1:40` it
is `aDE6NDA` (hand-computed). A client must treat these as opaque and never construct them.

### I5. A retry that is safe, and one that is not (ILLUSTRATIVE)

A courier scanner posts `eventId=evt-0077`, the connection drops, and it does not know whether the server stored it.

| Retry | Server state before | Response | Why |
|---|---|---|---|
| Same `eventId`, same body | event stored | 200 `replayed:true` | Idempotent: the retry is acknowledged and nothing is appended |
| Same `eventId`, same body | not stored | 201 | The first request never arrived; this is the first store |
| Same `eventId`, different location | event stored | 409 `event_id_reused` | A reused key with other content is a client bug; do not guess |
| New `eventId`, same body | event stored | 201 and a second event, or 409 `invalid_transition` | The key is the only thing that deduplicates; a fresh key defeats it |

The last row is why a client must generate the key once per logical action and reuse it across retries.

---

# Tier 3: Advanced

## 3.1 Deadlines, budgets and timeouts

**In a kid's words.** A school trip has a bus leaving at 3 pm. Every stop on the way gets only the minutes that are left, and the last stop gets
a few minutes kept in reserve so nobody misses the bus.

**Precisely.** A timeout is a local limit on one operation. A deadline is an absolute point in time by which the whole request must finish, and a
budget is the time remaining. Propagating the remaining budget downward means every hop stops when the caller would no longer
wait, which avoids doing work whose answer will be thrown away. Per-hop fixed timeouts can add up to more than the caller allows;
a budget cannot. Keep a reserve for the work after the call returns (serialising, writing).

**In ParcelPath.** `X-Deadline-Ms` accepts digits only, 1 to 5000, default 1000; the courier timeout is `max(1, remaining - 50)` ms; the MVC
handler waits at most courierTimeout + 25 ms; connect timeout 200 ms; the simulator receives the remaining budget in `X-Deadline-Ms` and only
records it. gRPC takes its budget from the call deadline: `max(1, min(5000, remaining))`, and 1000 when none.

## 3.2 Cancellation: who stops the work?

**In a kid's words.** If you hang up the phone, does the person you asked to look something up keep looking? Good systems stop; careless ones keep
working for nobody.

**Precisely.** Cancellation propagates intent to stop. It needs three things: the caller must signal (close, cancel, deadline), each layer must
notice the signal, and the work must be interruptible or at least abandonable. With blocking servlets the thread is sleeping in a
`get()` and does not observe the socket close, so work continues; with gRPC the call context fires a listener; with reactive streams a
cancel signal travels up the pipeline.

**In ParcelPath.** gRPC: a context listener cancels the in-flight HTTP request to the courier. WebFlux: `doOnCancel` counts it and the stats record
status 499. MVC REST: no propagation (known defect 7), and the bound is the budget. Observed through the simulator `aborted` counter after
a later write fails (S04-06). With a client deadline on gRPC the courier call normally ends as a timeout about 50 ms before the gRPC deadline, so
`courier.timeouts` rises rather than `courier.cancelled`; an explicit client cancel is the case that raises `cancelled`.

## 3.3 Thread models

**In a kid's words.** Three restaurants. One has a waiter per table who stands waiting at the kitchen window (platform threads). One has
a very large staff of cheap helpers who sit down while waiting (virtual threads). One has a few waiters who take an order, leave a note, and
come back when the kitchen rings a bell (reactive).

**Precisely.** Thread-per-request is simple and debuggable but each blocked request holds an operating-system thread (about a megabyte of stack
reserved, scheduling cost); capacity is the pool size divided by the time a request holds a thread. Virtual threads (Java 21) are
scheduled by the JVM; blocking I/O parks the virtual thread and frees its carrier, so many more waiting requests fit, but CPU work is still
bound by cores, `synchronized` blocks may pin the carrier in Java 21, and a downstream dependency still has its own limits. The event-loop
(reactive) model uses a few threads that must never block; capacity for waiting is limited by memory and connection pools, at the cost of
a harder programming and debugging model.

**In ParcelPath.** `mvc-platform` (Tomcat threads, default 200), `mvc-virtual` (`spring.threads.virtual.enabled=true` plus a virtual-thread executor for
gRPC), `reactive` (Reactor Netty event loops, `WebClient`). S04-10 caps Tomcat at 20 threads and sends 60 simultaneous ETA calls with a 500 ms courier
delay; it asserts all return 200 and records thread-name counts; durations are REPORT ONLY (ADR-001, ADR-015).

## 3.4 Little's law and capacity

**In a kid's words.** If each customer spends 5 minutes at the counter and a customer arrives every minute, about 5 customers are always standing
there. With 3 counters, a queue grows.

**Precisely.** In a stable system, the mean number of items in the system `L` equals the arrival rate `lambda` times the mean time each spends there `W`.
For a pool of `N` workers each held for `W` seconds, the maximum sustainable throughput is `N / W`. It applies to any boundary: thread pool, connection pool,
queue. It says nothing about distribution; tail latency under burst needs queueing theory or measurement.

**In ParcelPath.** [03 Architecture](03-ARCHITECTURE.md) section 18 applies it to ETA. [19 Capacity planning](19-CAPACITY-PLANNING.md) links it to the foundation `CAPACITY_MODEL`.

## 3.5 Schema evolution

**In a kid's words.** A recipe card gets a new line: "optional: sprinkle of salt". Old cooks who ignore the new line still bake fine; new cooks
who use it also fine. But if you rip out the flour line, old cooks fail.

**Precisely.** Compatibility has two directions: backward (new reader, old data) and forward (old reader, new data). Safe changes in a wire contract: add an
optional field with a new number or name, never reuse a number or a name with a different meaning, never change a type, never make an optional field required; reserve
removed numbers. In JSON the tolerant reader gives the same effect. Enums: adding a value breaks old strict readers, so be explicit about unknown enum handling.

**In ParcelPath.** v1.1 adds `courierId`, `estimatedDelivery` and `weightGrams` (REST) and field numbers 8 and 9 (proto). The two v1 consumer files list only the original
fields, so `ContractChecker` passes them against v1.1 responses (S04-11); no file lists the added fields, and a consumer that needs them would get its own
`consumer-v2-*.json` (see `contracts/README.md`). The OpenAPI file documents the additions.

## 3.6 Observability and honest benchmarks

**In a kid's words.** To know if a shop is busy you count customers at the door; you do not guess from how loud it sounds.

**Precisely.** A counter you cannot trust is worse than none. Record at the point of the event, state what is and is not counted, keep totals consistent with the parts, and
reset between experiments. A benchmark answers only the question it was built for on the machine where it ran: warm-up, noise, coordinated omission
(a slow response delays the next send, hiding delay), and sharing the machine between client and server all distort numbers. Report ranges and conditions, not a single
number, and state when your prediction would be wrong.

**In ParcelPath.** `/lab/stats` with the counters listed in [03 Architecture](03-ARCHITECTURE.md) section 19; `/lab/stats/reset` before every
experiment; the tools are plain timed loops (known defect 9), so tables are BLANK and verdicts are REPORT ONLY.

## 3.7 Failing safe

**In a kid's words.** A fuse trips on purpose so the whole house does not burn. A good service gives up early and says so.

**Precisely.** Bound every wait, shed load before collapse, fail fast, make failures visible, make retries safe, isolate resources (bulkheads) and avoid
shared pools between critical and non-critical work. The unbounded baseline in the lab is the counter-example: no timeout, a thread per slow call.

**In ParcelPath.** `parcelpath.lab.unbounded-courier=true` exists only with lab mode and refuses to start otherwise (ADR-013). S04-05 contrasts bounded and unbounded runs on
fast endpoints.

## Advanced worked examples

### A1. Compute the deadline budget for three clients (ILLUSTRATIVE, hand-computed)

Take the handler start as time zero and ignore overhead.

| Client budget | Courier timeout `max(1, B - 50)` | Handler wait (+25) | Courier delay | Expected outcome |
|---|---|---|---|---|
| 500 ms | 450 ms | up to 475 ms | 300 ms | 200 at about 300 ms |
| 500 ms | 450 ms | up to 475 ms | 3000 ms | 504 at about 450 ms |
| 40 ms | `max(1, -10)` = 1 ms | up to 26 ms | 300 ms | 504 at about 1 to 26 ms |
| 5000 ms | 4950 ms | up to 4975 ms | 3000 ms | 200 at about 3000 ms |

Why subtract 50 ms: the reserve covers writing the response so the client still receives a 504 inside its own deadline rather than a socket timeout.
Why add 25 ms to the handler wait: so the HTTP client's own timeout normally fires first and the outcome is a clean timeout classification instead of a race. Both numbers are ASSUMPTIONS of this lab, not universal constants.

### A2. Little's law on the worker pool (ILLUSTRATIVE, hand-computed)

Setup: 20 Tomcat threads (S04-10), courier delay 0.5 s, all calls are ETA.

1. Ceiling `N / W = 20 / 0.5 = 40` requests per second.
2. A burst of 60 simultaneous calls: the first 20 run at once (about 0.5 s), the next 20 wait for a free worker (done at about 1.0 s), the last 20 at about 1.5 s: three waves.
3. With virtual threads or reactive, no worker is held while waiting, so all 60 wait together and finish in about 0.5 s plus overhead (PREDICTED).

| Runtime | PREDICTED duration of the 60-call burst | Wrong if |
|---|---|---|
| `mvc-platform`, 20 threads | about 1.5 s plus overhead | The client tool or the simulator limits concurrency below 20 |
| `mvc-virtual` | about 0.5 s plus overhead | The HTTP client's executor or the simulator serialises calls |
| `reactive` | about 0.5 s plus overhead | A blocking call sits on an event loop |

Measured columns: BLANK. Fill them from the `slowload` output of S04-10 on the Mac; the asserted facts are only "all 60 return 200" and the thread-name counts.

### A3. Which keep-alive limit will bite? (ILLUSTRATIVE, PREDICTED, UNVERIFIED)

`max-keep-alive-requests=100`, and `keep-alive-timeout=5s`. A client sends 110 sequential requests with one shared client at 10 ms intervals.

| Limit | Effect | Predicted `distinctRemotePorts` |
|---|---|---|
| `max-keep-alive-requests=100` | The server closes the connection after the 100th request; the client opens a second connection for the remaining 10 | at least 2 |
| `keep-alive-timeout=5s` | Not reached at a 10 ms interval | no effect |

If instead the client pauses 6 s between request batches, the idle timeout closes the connection and the next request opens a new one. The scenario
asserts only "at least 1" for keep-alive and "at least ten times the keep-alive count" for `h1-new`, because the exact number depends on Tomcat 11 details (check C-14) and port reuse makes
`distinctRemotePorts` a proxy, not a connection count (known defect 8).

### A4. Add a field without breaking anyone (ILLUSTRATIVE)

Add `estimated_delivery = 9` to the proto tracking message.

| Reader | Data | What happens |
|---|---|---|
| Old reader (knows fields 1 to 7) | New data with field 9 | Skips field 9 as unknown; works (forward compatibility) |
| New reader | Old data without field 9 | Field 9 has its default (empty); works (backward compatibility) |
| New reader that treats empty as an error | Old data | Breaks: the new reader must tolerate absence |

Rules that follow: new numbers only, never reuse 8 or 9 for another meaning, reserve removed numbers, and add optional fields only. For REST JSON the same
holds through the tolerant reader: the old consumer file lists only old fields and still passes. Breaking changes (renaming `status`, changing `eventCount` from integer to string) belong in a new
major version path `/api/v2` and are out of scope this week (see [21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md)).

### A5. Design the measurement before you run it (ILLUSTRATIVE)

Question: does a persistent connection reduce time per request on loopback?

| Step | Decision |
|---|---|
| Hypothesis (PREDICTED) | `h1-keepalive` is faster than `h1-new`; the gap is small on loopback because the round trip is microseconds |
| Controls | Same runtime, same endpoint, same count; call `/lab/stats/reset` before each mode; warm up with a few requests first |
| Measure | Time per request distribution, plus `distinctRemotePorts` per mode |
| Report | Median and the spread across at least several runs; machine, date, runtime mode; leave the table blank until measured |
| Wrong if | The tool, not the server, dominates; a laptop on battery throttles during the second mode; port reuse hides connections |
| Not to claim | That keep-alive "is faster" in production: networks add round trips that loopback does not |

The same template applies to REST versus gRPC (S04-09) and to the three runtimes (S04-10): state a direction, state the reasoning, state when it fails, and leave the numbers to the run.

---

# Cross-cutting glossary

| Term | Meaning in this guide |
|---|---|
| ALPN | TLS extension where client and server agree on `h2` or `http/1.1` during the handshake |
| Backpressure | A slow consumer signalling a fast producer to slow down; limited here to queue limits and pool limits |
| Bulkhead | Separate resource pools so one failing dependency cannot starve others |
| Carrier thread | The platform thread a virtual thread runs on |
| Cursor | Opaque bookmark for keyset pagination |
| Deadline | The absolute time by which a request must finish |
| h2c | HTTP/2 over cleartext TCP |
| Head-of-line blocking | A slow item delaying those queued behind it on the same channel |
| Idempotency key | Client-chosen identifier that makes a repeated POST safe (`eventId`) |
| Little's law | `L = lambda x W` |
| Multiplexing | Many logical streams over one connection |
| SNI | TLS extension carrying the host name requested |
| Tolerant reader | A consumer that ignores what it does not need |
| Varint | Variable-length integer, 7 bits per byte |
| Wire type | The 3 low bits of a protobuf tag, telling how to read the value |

# Self-test questions

Answer without looking, then check the layer named.

1. Why is `PP-000000` a 404 and `PP-0` a 400? (1.1, B1)
2. Which of 502 and 504 should trigger a quick retry by a client, and why is neither safe without an idempotency key for POST? (1.3, 2.7)
3. Encode the number 300 as a varint. Then say which field numbers fit in a one-byte tag. (I2, 2.5)
4. In the offset-versus-keyset table, which ordering produced a duplicate, and what did the keyset cursor store? (I4)
5. A budget of 40 ms: what is the courier timeout, and why is it never zero? (A1)
6. What does `max-keep-alive-requests=100` predict for 110 sequential requests, and what makes the prediction uncertain? (A3)
7. Why does an explicit gRPC cancel raise `courier.cancelled` while a gRPC deadline normally raises `courier.timeouts`? (3.2)
8. Why can virtual threads not make a slow courier faster? (3.3, A2)
9. Name three safe and three unsafe contract changes. (3.5, A4)
10. Why does the guide leave every measurement table blank? (3.6, A5)

Model answers are in [13 Questions](13-QUESTIONS.md) for the interview versions; the reasoning here is deliberately short so that you rebuild it yourself.

# Where to go next

| If you want | Read |
|---|---|
| The diagrams for every flow | [03 Architecture](03-ARCHITECTURE.md) |
| The code behind each idea | [06 Code walkthrough](06-CODE-WALKTHROUGH.md) |
| To run the experiments | [09 Scenarios](09-SCENARIOS.md) and the scripts in [02 Setup](02-SETUP.md) |
| The decisions and trade-offs | [ADR index](adr/README.md) and [18 Technology comparisons](18-TECHNOLOGY-COMPARISONS.md) |
| The honest list of what is unverified | [17 Verification](17-VERIFICATION.md) |
