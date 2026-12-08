# 13 - Questions and answers

Status: GENERATED / NOT EXECUTED. These are study and interview questions with model answers, written from the design and the code of ParcelPath (a fictional parcel-tracking service). Nothing was compiled or run, so every figure in an answer is PREDICTED, ILLUSTRATIVE, ESTIMATE or ASSUMPTION, and a sentence like "the test proves" means "the test, once run, is written to prove". Behaviour that depends on Spring Boot 4, Spring 7, Tomcat 11, Jackson 3 or grpc-java is UNVERIFIED until the checks of [17-VERIFICATION.md](17-VERIFICATION.md) have run (verify on the Mac). No answer claims that REST or gRPC, platform or virtual threads, or WebFlux is better in general: the honest interview answer is always "it depends on the workload, and here is how I would measure it". Known defects are cited as "17 section 8 item N".

Related: [04-CONCEPTS.md](04-CONCEPTS.md), [05-NOTES.md](05-NOTES.md), [09-SCENARIOS.md](09-SCENARIOS.md), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [adr/README.md](adr/README.md).

## 1. How to use this document

Each question has a level: S (starter: explain it to a new colleague), T (intermediate: choose and justify), A (advanced: design, measure, defend). Each answer has: a kid-friendly analogy (to make the idea stick, never as the technical answer), the model answer, follow-up questions an interviewer may ask, trade-offs and traps, and the evidence in this repository (a test, a scenario, an ADR or a lab experiment). There are at least two questions per level and per topic family; cover the answer with your hand, say it aloud in two minutes, then compare.

Rules for good answers in this topic: state the numbers only with a label; separate what the protocol guarantees from what the implementation does; say what you would measure before you decide; say what would make you wrong.

## 2. Index

| Q | Topic | Level | Evidence |
|---|---|---|---|
| Q-01 | what ParcelPath exposes, REST resources | S | [01-REQUIREMENTS.md](01-REQUIREMENTS.md) |
| Q-02 | 400 versus 404 and why the order of checks matters | S | `ValidationTest`, ADR-007 |
| Q-03 | what a status code and an error body are for | S | `ErrorBody`, ADR-007 |
| Q-04 | what keep-alive is | S | `ConnectionReuseTest`, S04-07 |
| Q-05 | timeout versus deadline | S | `EtaTimeoutTest`, ADR-008 |
| Q-06 | why a cursor and not a page number | S | `PaginationApiTest`, S04-03, ADR-006 |
| Q-07 | why waiting blocks a thread | S | S04-10 |
| Q-08 | what TLS gives you | S | `TlsTest`, S04-08 |
| Q-09 | what idempotency is | S | `CourierEventApiTest`, ADR-014 |
| Q-10 | what Protobuf is and why field numbers | S | `ProtoCompatibilityTest`, ADR-004 |
| Q-11 | what a contract test is | S | `ContractSuiteTest`, ADR-012 |
| Q-12 | what binding to loopback protects | S | `SecureDefaultsTest`, [12-SECURITY.md](12-SECURITY.md) |
| Q-13 | REST versus gRPC: how to choose | T | ADR-003, ADR-004, S04-01 |
| Q-14 | HTTP/1.1, HTTP/2 and h2c | T | ADR-010, S04-07 |
| Q-15 | TLS handshake cost, reuse and ALPN | T | ADR-011, S04-08 |
| Q-16 | the deadline budget arithmetic | T | `DeadlineBudgetTest`, ADR-008 |
| Q-17 | a timeout without cancellation | T | item 7, `RestDisconnectIsNotCancelledTest`, S04-06 |
| Q-18 | Little's law | T | S04-10, [11-PERFORMANCE.md](11-PERFORMANCE.md) |
| Q-19 | keyset versus offset pagination | T | `TrackingServiceTest` 11, ADR-006 |
| Q-20 | additive evolution in JSON and Protobuf | T | `ProtoCompatibilityTest`, S04-11, ADR-012 |
| Q-21 | strict versus tolerant reader | T | item 12, `CourierEventApiTest` 7 |
| Q-22 | consumer-driven contract testing | T | `ContractCheckerTest`, S04-11 |
| Q-23 | error model across REST and gRPC | T | `ProtocolParityTest` 4, ADR-007 |
| Q-24 | platform, virtual and reactive threads | T | ADR-015, S04-10 |
| Q-25 | designing a fair REST versus gRPC measurement | A | [11-PERFORMANCE.md](11-PERFORMANCE.md) E-03, E-04 |
| Q-26 | closed model and coordinated omission | A | [11-PERFORMANCE.md](11-PERFORMANCE.md) section 5 |
| Q-27 | bulkheads, retries and cascading failure | A | S04-05, E-08 |
| Q-28 | TLS termination, h2c and gRPC behind a load balancer | A | [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md) |
| Q-29 | deadline propagation across several hops | A | ADR-008, [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md) |
| Q-30 | exactly-once effect under concurrency and across instances | A | `TrackingServiceTest` 37, 38, ADR-014 |
| Q-31 | a security review of this service | A | [12-SECURITY.md](12-SECURITY.md) |
| Q-32 | virtual threads: what they fix and what they do not | A | S04-10, ADR-015 |
| Q-33 | a breaking change rolled out safely | A | S04-11, ADR-012 |
| Q-34 | cursor design: signing, deletes, totals | A | `CursorTest`, item 10 |
| Q-35 | sizing the pool for a slow dependency | A | S04-10, [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) |
| Q-36 | how to treat results you have not measured | A | [17-VERIFICATION.md](17-VERIFICATION.md) |

## Part A - Starter questions (S)

### Q-01 What does ParcelPath expose, and why is it REST?

Analogy: a library desk. You ask the librarian for one book by its shelf number (tracking), for the list of loans of a book (history) or for the catalogue pages (list); the courier drops a new note into a book's file (event).

Answer: under `/api/v1`, `GET /parcels/{id}/tracking`, `GET /parcels/{id}/history?limit&cursor`, `GET /parcels?status&limit&cursor`, `GET /parcels/{id}/eta` (the only call that waits on another service) and `POST /parcels/{id}/events` (authenticated by the header `X-Courier-Token`). Nouns in the path, verbs in the HTTP method, state in the status code, JSON bodies. Three of these (tracking, history and eta) also exist as gRPC methods (`GetTracking`, `ListHistory`, `GetEta`); the list and the event POST do not. REST over JSON is the primary contract because every client and every tool can speak it (ADR-003).

Follow-ups: why is the ETA a GET and not a POST? (it has no side effect, so it is safe and cacheable in principle; the lab sends `Cache-Control: no-store`.) What is idempotent here? (GETs, and the event POST because of `eventId`.)

Trade-offs and traps: calling an API "REST" because it uses JSON over HTTP is a common trap; the interesting properties are uniform interface, statelessness and cacheability. Evidence: [01-REQUIREMENTS.md](01-REQUIREMENTS.md), `RestApiTest`.

### Q-02 Why is `PP-12` a 400 and `PP-000999` a 404, and why does the order matter?

Analogy: the post office sorts first by "is this even an address?" and only then asks "does anyone live there?".

Answer: 400 `invalid_parcel_id` means the request is malformed (the id does not match `^PP-[0-9]{6}$`); 404 `parcel_not_found` means a well-formed id that is not in the fixture (including `PP-000000`, which matches the regex). Validation runs before any lookup, so malformed input never reaches the store and a client can tell a typo from a missing parcel. For the event endpoint the order is fixed: body size, token, id, media type, JSON parse, field rules, transition; the token check comes before the body is parsed so an unauthenticated caller learns nothing about parcels (see Q-31).

Follow-ups: what about `PP-000001` followed by a newline? (400; `$` alone in a regex would accept it, the code does not.) Which check is first on the event endpoint? (the body-size filter, because it decides from the header alone.)

Trade-offs: a distinct 404 helps enumeration (item 2). Evidence: `ValidationTest` 1 to 3, `TrackingServiceTest` 33, `CourierEventApiTest` 3 and 4.

### Q-03 What are status codes and the error body for?

Analogy: a traffic light plus a sign. The colour tells every driver what to do; the sign gives the detail.

Answer: the status code is the machine-readable class (2xx success, 4xx the caller must change something, 5xx the server or a dependency failed); the body `{"status","error","message"}` adds a stable `error` code (21 of them, for example `invalid_cursor`, `deadline_exceeded`, `courier_unavailable`) and a human message. Clients should branch on status and `error`, never on the message: the texts of several errors differ between the MVC and WebFlux runtimes (17 section 8 item 18). The body never shows class names or stack traces (ADR-007).

Follow-ups: 502 versus 504? (the courier answered badly or failed: 502; the budget ran out: 504.) Why 409 for an illegal transition? (the request is valid but conflicts with current state.)

Evidence: `SecureDefaultsTest` 6, `ProtocolParityTest` 4, `EtaTimeoutTest` 2 to 5.

### Q-04 What is HTTP keep-alive and why does it matter?

Analogy: instead of hanging up after each sentence, you stay on the phone for the whole conversation.

Answer: with keep-alive one TCP connection (and one TLS session, if any) carries many requests; without it each request pays the connection set-up and tear-down. In the lab `ConnectionReuseTest` shows 40 requests of one client on at most 2 distinct client ports, and 20 `Connection: close` requests on at least 15 distinct ports (PREDICTED). `connbench --mode h1-new` and `--mode h1-keepalive` put a time next to it ([11-PERFORMANCE.md](11-PERFORMANCE.md) E-01); on loopback the gap is small, and on a real network with TLS it is larger.

Follow-ups: what limits a connection's life? (idle timeout and a maximum number of requests; Tomcat defaults, not tuned: item 14.) What is the cost of a new connection besides time? (an ephemeral port held in TIME_WAIT, about 546 new connections per second before exhaustion under an ASSUMPTION of 16384 ports and 30 s.)

Traps: a "port count" is only a proxy for connections (item 8).

### Q-05 What is the difference between a timeout and a deadline?

Analogy: a timeout is "I will wait 10 minutes for each friend"; a deadline is "dinner must start at 7, so the shopping, the cooking and the laying of the table must all fit before then".

Answer: a timeout bounds one operation; a deadline is an absolute point in time for the whole request, and each step gets what is left. ParcelPath takes `X-Deadline-Ms` (1 to 5000, default 1000) as the budget of one ETA request, starts a monotonic clock when the handler starts, and gives the courier call `max(1, remaining - 50)` ms, so the service still has 50 ms to answer 504 cleanly (ADR-008).

Follow-ups: why a monotonic clock? (wall-clock adjustments must not shorten or lengthen the budget.) What if the budget is already spent? (the call timeout is still 1 ms, never zero or negative.)

Evidence: `DeadlineBudgetTest`, `EtaTimeoutTest` 2 and 3, S04-05.

### Q-06 Why does the API use a cursor instead of page numbers?

Analogy: a bookmark stays at your sentence even if someone adds a page at the front; "page 3" would now show a different paragraph.

Answer: history and list pages give a `nextCursor` that encodes where the last item was (`h1:<seq>` for history, `l1:<id>` for the list, base64url, opaque to the client). The next page starts after that position, so an event appended between two requests neither shifts later pages nor causes a duplicate. There is no total count and no random page access (item 10). Limits: `limit` 1 to 100, default 20; `PP-000050` has 45 events, giving pages of 20, 20, 5.

Follow-ups: what does a client do with a bad cursor? (400 `invalid_cursor`.) What if an item is deleted? (the list cursor by id assumes ids are never deleted.)

Evidence: `PaginationApiTest` 3, `TrackingServiceTest` 11, S04-03.

### Q-07 Why does a slow courier block a thread?

Analogy: a waiter who must stand at the kitchen window until the dish is ready cannot serve other tables; a waiter who leaves a note and walks away can.

Answer: in the thread-per-request model a handler thread calls the courier and sleeps until the answer arrives. The thread is busy but doing nothing. With a pool of 20 threads and a 500 ms courier the maximum is 20 / 0.5 = 40 requests per second (ILLUSTRATIVE), however fast the CPU. Virtual threads and a non-blocking client make the waiting cheap, but the courier still gets every call.

Follow-ups: what does a deadline add? (a bound on how long the thread can be pinned.) What does WebFlux change? (the wait is a callback, not a parked thread.)

Evidence: S04-10, `ReactiveNonBlockingTest`, [11-PERFORMANCE.md](11-PERFORMANCE.md) E-06.

### Q-08 What does TLS give you?

Analogy: a sealed, tamper-evident envelope delivered by a courier who shows an ID badge.

Answer: confidentiality (nobody on the path reads the bytes), integrity (nobody changes them unnoticed) and server authentication (the certificate proves the name, if the client trusts the issuer). The lab certificate is self-signed, so the client must be given the PEM; a client with the default trust store rejects it, which `TlsTest` pins. TLS 1.3 and 1.2 only. It does not protect against a malicious server, a stolen key or a bug in the application, and the gRPC port is plaintext (item 5).

Follow-ups: why never `curl -k`? (it turns authentication off and so the guarantee disappears.) What is ALPN? (see Q-15.)

Evidence: `TlsTest`, S04-08, ADR-011.

### Q-09 What is idempotency, and how does `eventId` provide it?

Analogy: pressing the lift button twice does not call two lifts.

Answer: an operation is idempotent when repeating it has the same effect as doing it once. Couriers retry on network trouble, so `POST .../events` carries a client-chosen `eventId`: the first post appends the event (201, `replayed:false`); the same id with the same content is a replay (200, `replayed:true`, nothing appended); the same id with different content is 409 `event_id_reused`. A rejected attempt does not burn its id.

Follow-ups: scope of the id? (per parcel.) What about two concurrent posts? (see Q-30.)

Evidence: `TrackingServiceTest` 20 to 26, `CourierEventApiTest` 14 and 18, ADR-014.

### Q-10 What is Protobuf, and why does every field have a number?

Analogy: a form where every box has a number printed on it; you write "3: Berlin" instead of "destination city: Berlin", and a reader who does not know box 9 simply ignores it.

Answer: Protobuf is a schema-first binary encoding. The field number, not the name, goes on the wire, which makes messages small and makes renaming a field free but renumbering a break. Unknown numbers are kept or skipped by old readers, which is why adding `courier_id = 8` and `estimated_delivery = 9` in v1.1 is safe. The size difference to JSON comes mostly from this (about 2.4 KB versus about 1.13 KB for 20 events, ILLUSTRATIVE; `serbench` prints the real numbers).

Follow-ups: what must never change? (the number and wire type of an existing field.) What is the zero value trap? (proto3 cannot tell an unset integer from 0: `limit` 0 means the default 20.)

Evidence: `ProtoCompatibilityTest`, `GrpcApiTest` 6, ADR-004.

### Q-11 What is a contract test?

Analogy: the shape cut-out of a toy box: any toy that fits the hole is acceptable, whatever else it has on the back.

Answer: a test that checks that a response still satisfies what a named consumer relies on (here `contracts/consumer-v1-tracking.json` and `consumer-v1-history.json`: required fields and types), while ignoring extra fields. It lets a provider add fields freely and detects a removal, a rename or a type change before a consumer breaks.

Evidence: `ContractCheckerTest`, `ContractSuiteTest` 5 and 6, S04-11.

### Q-12 What does binding to 127.0.0.1 protect, and what does it not?

Analogy: a door that only opens from the inside of your own flat.

Answer: a listener on loopback cannot be reached from another machine; that is the main reason the lab can have an unauthenticated read API and lab endpoints. It does not stop other programs of the same user, other users on a shared machine who can open loopback, browsers that reach loopback (DNS rebinding, cross-site requests), or anyone who changes the binding property. Secure by default is the starting point, not the whole answer.

Evidence: `SecureDefaultsTest` 4 and 5, [12-SECURITY.md](12-SECURITY.md) sections 4.4 and 4.10.

## Part B - Intermediate questions (T)

### Q-13 REST versus gRPC: how do you choose?

Analogy: a postcard anyone can read (REST/JSON) versus a coded shorthand between two offices that have agreed on the code book (gRPC/Protobuf).

Answer: choose by the consumers and the call pattern, not by a benchmark headline. REST over JSON: public or browser-facing APIs, human debugging with curl, intermediaries that understand HTTP semantics (caches, gateways), loosely coupled consumers. gRPC: internal service-to-service calls with a shared schema, generated clients in many languages, streaming, strict deadlines and cancellation built in, compact messages. In this lab both expose the same three read operations and a parity test proves they return the same values for all 100 parcels; `serbench`, `grpcbench` and `connbench` measure size and cost but the numbers say nothing about a real client population (item 9).

Follow-ups: can a browser call gRPC? (not directly: it needs gRPC-Web or a gateway.) What does the contract-first style cost? (code generation, a build step, tooling.)

Trade-offs and traps: "gRPC is faster" is an unqualified claim; the gain is workload dependent and must be measured. Evidence: `ProtocolParityTest`, S04-01, S04-09, ADR-003, ADR-004.

### Q-14 Explain HTTP/1.1, HTTP/2 and h2c.

Analogy: HTTP/1.1 is a single checkout lane per connection (the next customer waits, so shops open several lanes); HTTP/2 is one lane where many customers' items are interleaved with labels, so nobody waits behind a slow one at the application level.

Answer: HTTP/1.1 sends one request at a time per connection (browsers and clients open several connections). HTTP/2 multiplexes many streams over one connection, compresses headers (HPACK) and uses a binary framing layer; gRPC is built on it. TCP head-of-line blocking still exists under packet loss. h2c is HTTP/2 over cleartext: the client either upgrades from HTTP/1.1 or uses prior knowledge; browsers do not do it, tools and some proxies do. In the lab Tomcat can serve h2c on 20401 and `connbench --mode h2c` prints `http_version_seen`; the JDK client may stay on HTTP/1.1, and `Http2CleartextTest` accepts either, so never report an h2c number without that line (item 14, check C-04).

Follow-ups: when does multiplexing help? (many concurrent calls to the same server; a single sequential client sees little gain; no tool in the lab sends parallel streams on one connection yet, pending X-01.) What are the limits to configure? (maximum concurrent streams, header sizes: at defaults, item 14.)

Evidence: ADR-010, S04-07.

### Q-15 What does a TLS handshake cost, and how do reuse and ALPN help?

Analogy: showing your ID and agreeing on a secret code at the door takes a minute; once you are in you do not repeat it for every sentence.

Answer: a full handshake costs round trips (one for TLS 1.3, two for 1.2) plus public-key operations and certificate verification, so doing it per request is wasteful. Reuse (keep-alive, HTTP/2, session resumption) amortises it. ALPN is a handshake extension in which the client lists protocols (`h2`, `http/1.1`) and the server picks one, so HTTP/2 over TLS needs no upgrade round trip. ASSUMPTION, ILLUSTRATIVE: about 1 ms of CPU per handshake on this machine class, so 100 handshakes add about 100 ms. On loopback there is no network round trip, so the real cost is understated. `connbench` has `tls-h1-new`, `tls-h1` and `tls-h2` modes (E-02).

Follow-ups: what is session resumption and how could it hide the cost in the benchmark? (the JDK may resume sessions, making "new connection" cheaper than a full handshake.) What changes with mutual TLS? (both sides present certificates: more cost, stronger identity.)

Evidence: `TlsTest` 7 and 8 (C-05 UNVERIFIED), S04-08, ADR-011.

### Q-16 Walk through the deadline budget arithmetic.

Analogy: a relay race with a fixed total time: each runner is told how much is left, and keeps a few seconds for the last stretch.

Answer: a client sends `X-Deadline-Ms: 300`. The MVC handler starts a monotonic clock. The courier call is given `max(1, remaining - 50)` ms, about 250 ms, with a 200 ms connect timeout; the handler waits `courierTimeoutMs + 25` for its own future. If the courier is slower, the call times out about 50 ms before the budget ends and the service answers 504 `deadline_exceeded` itself rather than letting the caller's timeout fire first. ILLUSTRATIVE: with a 1500 ms courier, `EtaTimeoutTest` asserts 504 in under 900 ms. The courier receives the remaining deadline in `X-Deadline-Ms` so a real dependency could continue the budget (the simulator ignores it, item 15). For gRPC the client deadline arrives as the call context deadline and the same arithmetic applies; in the usual case the courier call ends as a courier TIMEOUT about 50 ms before the context deadline, while an explicit client cancel is counted as a cancellation (items 30 and 35).

Follow-ups: why a 50 ms reserve? (to answer cleanly and to avoid racing the caller's own timeout.) What happens with an invalid header? (400 `invalid_deadline`, the courier is not called.)

Evidence: `DeadlineBudgetTest` 5 and 6, `ValidationTest` 9, `GrpcDeadlineAndCancelTest`.

### Q-17 What is wrong with a timeout that does not cancel?

Analogy: you tell the pizza shop "never mind" but they keep baking, and they also keep the oven and a rider busy.

Answer: when the caller gives up, work already started continues unless cancellation is propagated. In MVC REST a client disconnect is not propagated to the courier call: the handler thread waits until the courier answers or the budget ends (item 7). gRPC and WebFlux do cancel and the courier simulator then counts an abort. The cost is capacity: threads, connections and downstream load spent on answers nobody reads, which under overload feeds a retry storm. `RestDisconnectIsNotCancelledTest` pins the current behaviour and fails ON PURPOSE if it ever changes, so that the documentation is updated with it.

Follow-ups: how would you fix MVC? (async handlers with a cancellable future and servlet async listeners; verify with experiment E-07.) Is a timeout enough? (it bounds the damage per request but not the work already sent.)

Evidence: S04-06, `GrpcDeadlineAndCancelTest`, `ReactiveCancellationTest`, [11-PERFORMANCE.md](11-PERFORMANCE.md) E-07.

### Q-18 State Little's law and apply it.

Analogy: a queue at a cafe: if 2 customers arrive per minute and each stays 3 minutes, there are 6 customers inside on average.

Answer: L = lambda x W (items in the system = arrival rate x time in the system). Apply: ETA with a 500 ms courier and 20 handler threads: at most 20 / 0.5 = 40 requests per second can be served concurrently; at 100 requests per second the system needs L = 50 in flight but has 20, so a queue builds (ILLUSTRATIVE). A deadline bounds W and so bounds L; virtual threads raise the L the process can hold but not the capacity of the dependency.

Follow-ups: what is the assumption? (stable system, long-run averages, no distribution assumed.) How does it help size a pool? (threads = rate x time, plus headroom; see Q-35.)

Evidence: S04-10, [11-PERFORMANCE.md](11-PERFORMANCE.md) section 4.

### Q-19 Keyset versus offset pagination.

Analogy: "continue after this entry" versus "skip the first 40 entries" in a list that other people keep adding to.

Answer: offset (`page=3&size=20`) is easy and allows random access but is unstable when rows are inserted or deleted (duplicates or gaps) and costs more on large sets because the store must skip rows. Keyset (cursor holding the last key) is stable for appends and cheap, but has no random access and no cheap total. ParcelPath uses keyset for history (by sequence) and list (by id).

Follow-ups: how do you paginate by a non-unique sort column? (add a tie-breaker key to the cursor.) How would a total count be provided? (a separate, possibly approximate, call.)

Evidence: `TrackingServiceTest` 11, `PaginationApiTest` 3, S04-03, ADR-006.

### Q-20 How does additive evolution work in JSON and in Protobuf?

Analogy: adding a new shelf to a cupboard without moving the old ones; people who know only the old shelves still find their things.

Answer: JSON responses: adding a property is safe for tolerant readers; removing, renaming or retyping is breaking. Protobuf: add new fields with new numbers, never reuse or renumber, keep zero as the unspecified enum value, treat unknown fields and enum numbers as harmless. The lab added `courier_id` and `estimated_delivery` (numbers 8 and 9) in v1.1: `ProtoCompatibilityTest` shows an old reader parsing a new payload and a new reader parsing an old one with defaults. REST consumer contracts of v1 do not mention the additions and still pass.

Follow-ups: is it additive for requests? (not here: the strict reader rejects unknown request properties, item 12.) What about removing a field? (deprecate, stop reading, remove after all consumers moved.)

Evidence: `ProtoCompatibilityTest`, `ContractSuiteTest` 5, S04-11, ADR-012.

### Q-21 Strict reader or tolerant reader?

Analogy: a spell-checker that underlines a typo (strict) versus a friend who understands you anyway (tolerant).

Answer: the Robustness principle says be liberal in what you accept; the counterargument is that silent acceptance hides typos (`locatoin` ignored, a field never set). ParcelPath is tolerant on the response side (consumers ignore unknown properties) and strict on the request side (unknown properties give 400 `invalid_request`), a deliberate trade-off: typos are caught at the first call, at the price that a client sending a new field to an old server fails (item 12). Which to choose depends on whether the consumer population is controlled.

Evidence: `CourierEventApiTest` 7 to 10, `ReactiveValidationTest` 9.

### Q-22 Explain consumer-driven contract testing.

Analogy: customers write down what they actually use from a menu; the kitchen checks that list before it changes a dish.

Answer: each consumer states the parts of a response it depends on; the provider's build verifies that the real response satisfies every stated contract. Compared with a provider-owned schema it avoids over-promising (only used fields are frozen) and finds the specific consumer a change would break. In the lab the contracts are small JSON files with types; the checker reports the failing field and never throws; S04-11 mutates the response (renames `status` to `state`) to show detection. Limits: it covers only what consumers declared and is not a replacement for provider tests or versioning.

Follow-ups: where does it fit in CI? (provider build runs all consumer contracts; consumers publish them.) What about asynchronous messages? (the same idea with message schemas.)

Evidence: `ContractCheckerTest`, `ContractMutationTest`, `contracts/README.md`, ADR-012.

### Q-23 How are errors mapped between REST and gRPC?

Analogy: the same message told in two languages with the same meaning.

Answer: the REST status and `error` code are the source; gRPC maps 400 to INVALID_ARGUMENT, 404 to NOT_FOUND, 409 to FAILED_PRECONDITION (for example `already_delivered`), 502 to UNAVAILABLE, 504 to DEADLINE_EXCEEDED and an oversized message to RESOURCE_EXHAUSTED, and carries the REST `error` code in the `error-code` trailer so clients of both protocols can branch on the same string. `ProtocolParityTest` compares them for all parcels.

Follow-ups: why a trailer? (the status code is coarse; the code string is stable and specific.) Where do the two differ? (the 405 and 415 classes exist only in HTTP.)

Evidence: `GrpcApiTest`, `ProtocolParityTest` 4, ADR-007.

### Q-24 Platform threads, virtual threads and reactive: how do they differ?

Analogy: one waiter per table (platform), a very large number of very light waiters (virtual), or one waiter who works from a bell system and never stands waiting (reactive).

Answer: platform threads are operating-system threads: a few hundred are practical, each costs memory and scheduling. Virtual threads (JDK 21) are cheap JVM-scheduled threads that unmount while blocked, so thread-per-request code scales in waiting-heavy workloads without a rewrite. Reactive stacks (WebFlux, Reactor Netty) use a few event-loop threads and callbacks; they need non-blocking code end to end and change the programming model. For 60 simultaneous callers and a 500 ms courier, S04-10 PREDICTS about three waves on 20 platform threads, about one wave on virtual threads or WebFlux, and 60 courier calls in all three. For CPU-bound work they converge to the number of cores. Choose by workload and team skills, and measure.

Follow-ups: what can pin a virtual thread? (blocking inside `synchronized` or native calls on some JDKs; not tested here.) What does the WebFlux variant give up? (gRPC and TLS in this lab, item 4.)

Evidence: ADR-001, ADR-015, `VirtualThreadModeTest`, `ReactiveNonBlockingTest`, S04-10.

## Part C - Advanced questions (A)

### Q-25 Design a fair REST versus gRPC measurement.

Analogy: racing two runners fairly means the same track, the same shoes and several races, not one sprint on different days.

Answer: fix the question first ("per-call latency for a 20-event history page, one client, warm"). Control the confounders: same data and payload content; same transport conditions (both plaintext or both TLS); both clients warmed; the same connection policy (reused channel versus keep-alive); the same number of requests; separate runs for size (deterministic) and time (noisy); repeated runs with medians and spread; record JDK, machine, power state. Report both numbers with the confounders and no verdict. The lab's `serbench` measures encoding in isolation, `grpcbench` and `connbench` measure a sequential client; neither shows behaviour under many clients, with real latency or with a browser, and the clients are different libraries (grpc-java and the JDK `HttpClient`).

Follow-ups: what would change the answer? (large payloads, streaming, many small calls, lossy networks, compression, proxies.) What is missing from the lab? (open-loop load, parallel streams on one connection, JMH, a real network.)

Evidence: [11-PERFORMANCE.md](11-PERFORMANCE.md) E-03, E-04, section 6, item 9.

### Q-26 What is a closed model, and what is coordinated omission?

Analogy: counting how long customers wait by only asking those who managed to reach the counter; the ones stuck in the street are never counted.

Answer: in a closed model a fixed number of clients each send the next request after the previous returns, so when the server stalls, the clients stall and stop generating the load that would have exposed the stall. The latency of the requests that "should have been sent" during the stall is omitted, so percentiles look better than an open model with a fixed arrival rate would show. `slowload` is closed; use it to learn how many requests are in flight at a given concurrency, not to state "p99 at N req/s". Mitigations: an open-loop generator that schedules sends by the clock and measures from the intended send time, and always reporting the concurrency.

Follow-ups: how many samples support a p99? (about 1000 or more; with fewer, p99 is the maximum.) Why is a throughput of one sequential client not capacity? (it is 1 divided by mean latency by construction.)

Evidence: [11-PERFORMANCE.md](11-PERFORMANCE.md) section 5, pending X-04.

### Q-27 How do bulkheads, retries and timeouts prevent cascading failure?

Analogy: watertight compartments in a ship: a leak in one room must not sink the rest, and bailing with a hundred buckets at once makes the leak worse.

Answer: a slow dependency turns into queued requests, held threads and memory in every caller. Defences work together: a deadline per request (bounds W), a bulkhead (a limit on concurrent calls to that dependency, with its own pool or a semaphore) so the cheap endpoints keep their threads (E-08), load shedding with 429 or 503 when queues grow, a circuit breaker to stop hammering a failing dependency, and retries only with a budget, exponential backoff and jitter, and only for idempotent calls (the event POST is, because of `eventId`). The lab implements the deadline, a bounded courier client and the isolation observed in `EtaTimeoutTest` 10; it does not implement a bulkhead, a breaker or retries (decision D-05 of [12-SECURITY.md](12-SECURITY.md)).

Follow-ups: what does a retry do to a dependency that is slow? (multiplies load: retry amplification across layers.) What is the flawed baseline for? (S04-05 shows what the lack of a bound does.)

Evidence: S04-05, `UnboundedBaselineTest`, `EtaTimeoutTest` 10, ADR-008.

### Q-28 Where do TLS terminate, and what happens to h2c and gRPC behind a load balancer?

Analogy: a receptionist who opens the sealed envelopes at the front desk and passes plain notes inside the building, versus one who passes the sealed envelopes straight to the right office.

Answer: options: terminate TLS at the load balancer (re-encrypt or not to the backend), pass TLS through to the service, or terminate in a mesh sidecar with mutual TLS. HTTP/2 to clients requires ALPN on the front end; the backend leg can be HTTP/1.1 or HTTP/2 (often h2c inside a private network). gRPC needs HTTP/2 end to end, trailers and support for long-lived streams from every hop; a load balancer that supports gRPC must route per request, otherwise one long-lived connection pins all calls to one backend. Idle timeouts and maximum stream or request lengths of each hop must nest with the application deadline. Specific product behaviour (an AWS application load balancer with gRPC, an Azure gateway, Google Cloud Run's HTTP/2 end-to-end option) is ESTIMATE and UNVERIFIED here; see [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md).

Follow-ups: what do you lose by terminating TLS at the edge only? (encryption inside the private network unless re-encrypted.) How does the lab show it? (it cannot: it has one hop on loopback.)

Evidence: ADR-010, ADR-011, [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md).

### Q-29 How should deadlines propagate across several hops?

Analogy: a baton passed with a note "you have 3 minutes left" that every runner updates.

Answer: the originator sets an absolute budget; every hop subtracts its own time and its safety reserve and passes the remainder (here the `X-Deadline-Ms` header to the courier, and the gRPC deadline natively), refuses work whose budget is already spent, and uses the remaining budget as its own call timeout. Timeouts must nest: client timeout greater than gateway timeout greater than service budget greater than dependency timeout; otherwise an outer layer fires first and the inner work becomes orphaned (see Q-17). Mesh sidecars can add per-route timeouts and retries that multiply budgets, so retries must be inside the deadline. The lab models one hop; the simulator ignores the header, so a real propagation was never exercised.

Follow-ups: relative or absolute deadlines on the wire? (relative durations avoid clock skew; absolute deadlines need synchronised clocks.) What about retries? (each attempt consumes budget; do not retry when the remainder is smaller than the typical latency.)

Evidence: `EtaTimeoutTest` 8, `GrpcDeadlineAndCancelTest`, ADR-008, item 15.

### Q-30 Is the event POST exactly-once under concurrency, and across instances?

Analogy: two clerks stamping the same form at the same moment: there must be one stamp and one record, not two.

Answer: within one process: `TrackingService` makes append-by-id atomic, and `TrackingServiceTest` releases 16 threads on one `eventId` and asserts exactly one fresh append and 15 replays, plus 16 threads x 25 appends giving 400 unique contiguous sequence numbers (invariants, not interleavings). The HTTP path over that was not tested concurrently (pending P-07). Across instances: not at all, because state is in memory (item 1); a production design needs a durable store with a unique constraint on (parcel, eventId) or a transactional outbox, plus an ordering rule for the sequence number. "Exactly once" is really at-least-once delivery plus idempotent processing.

Follow-ups: what if two different events race for the same sequence number? (the store must serialise per parcel; a conditional write or optimistic version.) What does the client do on a timeout? (retry with the same id.)

Evidence: `TrackingServiceTest` 37 and 38, ADR-014, ADR-002.

### Q-31 Review this service for security: what are the top risks?

Analogy: checking the doors, the windows, the key under the mat and the spare keys.

Answer: ranked for a real deployment, with the lab's state: (1) no authentication on reads and sequential ids give enumeration (item 2); (2) one shared token, no identity or rotation (item 3); (3) plaintext gRPC and a self-signed lab certificate (items 5, 6); (4) lab endpoints without a token and no Host validation, so DNS rebinding or a cross-site POST can reach them while lab mode is on (item 13, plus the POST observation in section 4.10 of [12-SECURITY.md](12-SECURITY.md)); (5) secrets visible to the same OS user through the environment (item 11); (6) no rate limit or bulkhead, so a slow dependency can be used to exhaust threads (items 7, 15). Present controls: loopback binding, token compare with `MessageDigest.isEqual`, body limit before the token check, strict reader, uniform error body without internals, request-id validation, lab flag with startup refusal of the flawed baseline. When unsure about a security trade-off, give two or three options, mark the safest default and proceed with it (section 8 of the security document).

Follow-ups: how do you rank? (impact x likelihood x exposure; here exposure is loopback only.) What is the first thing to fix for production? (authentication and authorisation, then transport security.)

Evidence: [12-SECURITY.md](12-SECURITY.md), `SecureDefaultsTest`.

### Q-32 Virtual threads: what do they fix and what do they not?

Analogy: more seats in the cinema does not make the film shorter or the projector faster.

Answer: they remove the thread pool as the limit on concurrent waiting requests, so thread-per-request code handles many more in-flight calls. They do not add capacity to the dependency, a database connection pool, memory or CPU; they can pin a carrier thread in some blocking situations on some JDKs; thread-local-heavy code and unbounded task creation can still hurt; and observability of tens of thousands of threads changes. You still need timeouts, per-dependency limits and load shedding (S04-10 states that the courier receives every call). Spring Boot enables them with a property for the Tomcat executor (`--runtime mvc-virtual` in the lab; check C-08 verifies it works on Boot 4). The lab's gRPC server in virtual mode is not covered by any test (pending P-02).

Follow-ups: when would you still choose reactive? (back-pressure, streaming pipelines, very high connection counts with tiny CPU per request, existing reactive ecosystem.) How do you prove virtual threads are in use? (`virtualHandlerThreads` in `/lab/stats`.)

Evidence: `VirtualThreadModeTest`, S04-10, ADR-001, ADR-015.

### Q-33 A field must be renamed in a published API: how do you roll it out safely?

Analogy: building a new bridge beside the old one and closing the old one only when nobody drives on it.

Answer: expand and contract. Step 1 add the new field next to the old one (additive, v1.2), keep returning both; Step 2 update consumers one by one, track who still reads the old field (consumer contracts, logs); Step 3 stop returning the old field only when every contract no longer needs it, announce and version if external. Renaming in place is a breaking change: S04-11 mutates `status` to `state` and shows the contract checker failing and the lab tool reporting it. For Protobuf, add a new field number and deprecate the old one; never reuse a number. Requests are different: with a strict reader, an old server rejects the new field, so servers must be upgraded before clients start sending it (item 12).

Follow-ups: how long do you keep both? (until the last consumer contract is gone.) What about a changed meaning with the same name? (worse than a rename: no tool detects it; introduce a new name.)

Evidence: `ContractCheckerTest` 8, S04-11, ADR-012.

### Q-34 Design the cursor: should it be signed? What about deletes and totals?

Analogy: a numbered ticket in a queue versus a ticket with a hologram.

Answer: the cursor encodes only a position, so a client forging one gains nothing it could not get by asking for that position, which is why the lab does not sign it; strict decoding (canonical digits, prefix, bounded length) turns garbage into 400. Sign or encrypt a cursor when it carries anything the client must not alter (a filter, a tenant, a security scope) or must not read, and never rely on its opacity for authorisation. Deletes: a list cursor by id assumes ids never disappear; with deletes a cursor can point at a missing key and the query must use "greater than", not "equal", which the lab's list does, but a history with deletions needs tombstones or a version. Totals: expensive or inexact; offer "has more" instead, or a separate approximate count.

Follow-ups: how do you version the cursor format? (the `h1`, `l1` prefix.) How do you expire cursors? (embed a timestamp and sign it.)

Evidence: `CursorTest`, `ValidationTest` 6 and 7, ADR-006, item 10.

### Q-35 How do you size a pool for a slow dependency?

Analogy: how many cashiers you need depends on how long each customer takes and how fast they arrive, not on how fast a cashier can scan.

Answer: use Little's law with the dependency's latency: threads = arrival rate x time per request, then add headroom (for example 20 to 50 percent, ASSUMPTION) and cap by memory and by the dependency's own capacity. Example (ILLUSTRATIVE): 200 requests per second at 0.5 s needs L = 100 threads; the Tomcat default of 200 gives a ceiling of 400 req/s for that path; a pool of 20 gives 40. Measure the real latency distribution (use p95 rather than the mean for headroom), include other uses of the same pool, bound the call with a deadline and put a bulkhead so one slow dependency cannot take the shared pool. Re-check when the dependency's latency changes: a slower dependency silently lowers your capacity. Do not scale a pool to hide a slow dependency that has its own limit.

Follow-ups: how does this change with virtual threads? (the pool stops being the limit; the dependency and the connection pool become the limit.) Which number would you alarm on? (in-flight count and queue depth, not CPU.)

Evidence: S04-10, [11-PERFORMANCE.md](11-PERFORMANCE.md) section 4, [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md).

### Q-36 How should you speak about results you have not measured?

Analogy: a weather forecast says "probably rain", not "it rained", and says why.

Answer: separate the layers and label them. This laboratory was generated and read, not executed: every number is PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION or UNVERIFIED, and measurement tables are blank. State the prediction and its reasoning before measuring, the observation that would contradict it, and what you would check first (for example `http_version_seen` before any h2c time, `errors=0` before any latency, the thread flag before any thread-model result). After measuring, say "in this laboratory, on this machine, loopback only", give the spread over repeated runs and refuse to generalise to production or to a ranking of technologies. Cite the open defects that limit the claim (items 8, 9, 15). In an interview the answer "I would not claim that; here is how I would test it" is stronger than a confident number with no source.

Follow-ups: what is the first check to run on the Mac? (C-01 and C-02: do the dependencies resolve and the stubs generate.) What would change your mind about thread models? (an S04-10 run where platform and virtual elapsed times match, which would point to a configuration issue before it points to a theory.)

Evidence: [17-VERIFICATION.md](17-VERIFICATION.md), [11-PERFORMANCE.md](11-PERFORMANCE.md) sections 8 and 12.

## 3. Quick self-test (one line each, answers in the questions above)

1. Which check runs first on the event endpoint, and why? (Q-02)
2. What is the courier timeout for a 300 ms deadline? (Q-16)
3. How many requests per second can 20 threads and a 500 ms dependency serve? (Q-18)
4. What happens when an old Protobuf reader meets field 8? (Q-10, Q-20)
5. Why is an h2c number meaningless without `http_version_seen`? (Q-14)
6. Which defect says MVC does not cancel on disconnect? (Q-17, item 7)
7. Why does coordinated omission flatter a closed run? (Q-26)
8. Name two things virtual threads do not add. (Q-32)
9. Which fields of the result would you check before reading a latency? (Q-36)
10. What would you change first to put this service in production? (Q-31)
