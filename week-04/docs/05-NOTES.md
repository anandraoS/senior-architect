# 05 - Study Notes (Week 04, ParcelPath)

Status: GENERATED / NOT EXECUTED. Nothing in this document was compiled, started, tested or measured. Every number is labelled PREDICTED
(derived from stated assumptions or from reading the code), ILLUSTRATIVE (a worked example), ASSUMPTION (an input you must defend and replace by
a measured value), ESTIMATE or UNVERIFIED. There are no measurements anywhere in this document; the measurement tables of
[11-PERFORMANCE.md](11-PERFORMANCE.md) are blank on purpose. Wherever a sentence depends on Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 /
grpc-java 1.71.0 / the macOS JDK 21 behaviour it is marked "verify on the Mac" and points at a check id (C-01 .. C-20, defined in
[17-VERIFICATION.md](17-VERIFICATION.md)). This document never says that REST is faster than gRPC, that virtual threads beat platform threads or that
WebFlux beats either: it states a PREDICTED direction, the reasoning, and when the prediction would be wrong.

These notes are for revision. They do not repeat the diagrams of [03-ARCHITECTURE.md](03-ARCHITECTURE.md), the long-form theory of
[04-CONCEPTS.md](04-CONCEPTS.md) or the file-by-file tour of [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md). They give you compact mental models
with kid-friendly analogies, the wire formats byte by byte, formulas you can recompute by hand, worked examples at three difficulty tiers
(beginner, intermediate, advanced; at least three of each), decision rules, a production checklist, anti-patterns, a failure-mode cheat sheet, a
revision summary and a glossary. The reusable capacity formulas live in [CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) (Little's law,
connection budget); this document applies them to a small parcel tracking API. Week 03 compared pool arithmetic with a database; this week the
scarce thing is a thread or a connection waiting on a slow neighbour over the network.

Contents: 1 Mental models, 2 Wire formats and headers, 3 Formulas, 4 Timeouts, deadlines and cancellation as one system, 5 Thread models,
6 Worked examples (6.1 beginner, 6.2 intermediate, 6.3 advanced), 7 Evolution and compatibility, 8 Decision rules, 9 Production checklist,
10 Anti-patterns, 11 Failure-mode cheat sheet, 12 What this week does not teach, 13 Revision summary, 14 Glossary.

Fixed facts used everywhere (read from the code): 100 parcels `PP-000001` .. `PP-000100` (regex `^PP-[0-9]{6}$`; `PP-000000` matches the regex and answers 404
`parcel_not_found`); statuses 1-30 CREATED, 31-70 IN_TRANSIT, 71-100 DELIVERED; 383 events (30 + 203 + 150); `PP-000050` has 45 events (pages of 20, 20 and 5);
courier ids `CR-01` .. `CR-05` (`^CR-[0-9]{2}$`); ports 20401 REST (HTTP/1.1 and h2c), 20402 gRPC plaintext, 20403 REST TLS (only with `--tls`), 20404 WebFlux
REST, 20405 courier simulator, all on 127.0.0.1. Everything is fictional and in memory; a restart re-creates the fixture.

---

## 1. Mental models

### 1.1 A client and a server are a customer and a counter

The client asks, the server answers, and the only thing they share is the conversation. In ParcelPath the partner system is the customer, the tracking
service is the counter clerk, and the courier-planning service (the simulator on 20405) is the back office that the clerk phones when a customer asks
"when will it arrive?". Tracking and history questions are answered from the clerk's own notebook (memory) and never phone the back office; only the ETA
question does. That one phone call is where almost every lesson of this week lives.

### 1.2 DNS is the phone book; 127.0.0.1 is "home"

DNS turns a name into an address. This lab never needs a resolver: every endpoint is `127.0.0.1` (or the name `localhost`, which the lab tools accept
as the only alternative host, `Loopback.isLoopbackHost`). The TLS certificate lists both `DNS:localhost` and `IP:127.0.0.1` as subject alternative names so
that host-name verification passes for either spelling. In production the phone-book lookup adds time before the first byte (a cached answer is free, a
cold one is a network round trip) and can fail on its own; here that cost is zero by construction, so a measured difference between two modes is never a
DNS effect.

### 1.3 TCP is a knock and a "who is there?" before any talking

Before a single HTTP byte moves, client and server exchange a SYN, a SYN-ACK and an ACK: one round trip. On loopback that round trip is microseconds, so
the lab can only show the shape of the cost (the number of connections, `connections.distinctRemotePorts`), not a realistic latency. The shape is the
lesson: a connection per request means one handshake per request, one socket on the server, and (with TLS) a second, heavier handshake.

### 1.4 TLS is a sealed envelope plus a passport check

TLS gives two things at once: nobody on the road can read or change the letter (encryption and integrity), and the client checks the passport of the
server (the certificate) before it hands over anything. The lab certificate is a passport the server printed itself (self-signed), so a client only
accepts it when you hand over the exact copy beforehand (`curl --cacert .run/tls/parcelpath-localhost.pem`, `PemTrust.contextFor`). The handshake is the
expensive part (public-key maths), the sealed conversation after it is cheap: that asymmetry is why connection reuse matters more with TLS than without.

### 1.5 HTTP/1.1 is a one-lane road, HTTP/2 is a motorway with lanes

HTTP/1.1 sends one request, waits for its whole answer, then sends the next on the same connection (keep-alive), or opens more connections for
parallelism. HTTP/2 puts many independent request and response streams on ONE connection, each with a stream number, so a slow answer does not block
a fast one behind it at the HTTP layer. "h2c" is HTTP/2 over plain TCP (no TLS), which Tomcat offers on 20401 through `server.http2.enabled=true`; with TLS
the choice is made inside the handshake by ALPN (the client lists `h2, http/1.1`, the server picks one). gRPC is HTTP/2 by definition, so the gRPC port 20402
always multiplexes.

### 1.6 REST with JSON is a handwritten letter; gRPC with Protobuf is a form with numbered boxes

A JSON body carries the field names in every message ("weightGrams":2050) and the numbers as text. A Protobuf message carries only box numbers and values
(tag 5, then the bytes of 2050): the names live in the shared form (the `.proto` file). The form makes the message smaller and cheaper to encode, and makes
both sides agree on types at compile time; the price is that a human cannot read the bytes and both sides need the form. How much faster or smaller
it is for a given payload is an empirical question (known defect 9: `serbench` is a simple timed loop, not JMH), so this week asserts only one thing about it
(S04-09: `protobuf_bytes` is strictly smaller than `json_bytes`) and reports every time.

### 1.7 A timeout is a kitchen timer; a deadline is the whole meal's closing time

A timeout answers "how long may THIS step take?". A deadline answers "by when must the WHOLE request be finished?". The client says "I need an answer within
500 ms" (`X-Deadline-Ms: 500`, or a gRPC deadline). Every hop then works with what is left, not with a fresh timer of its own, so the layers cannot add up to
more than the client was willing to wait. A timeout without a deadline is a kitchen timer that resets at every station.

### 1.8 The budget is a bag of sand that only drains

`DeadlineBudget` is a stopwatch started when the handler starts (monotonic `System.nanoTime`, not the wall clock). `remainingMs()` is what is left, rounded up
so that an unexpired budget never reports 0. The courier call gets `max(1, remaining - 50)` ms: 50 ms (`Limits.RESERVE_MS`) stay in the bag to write the answer. The
`max(1, ...)` exists because a zero or negative timeout is either rejected by the client (the JDK `HttpClient` throws `IllegalArgumentException`) or, in some clients, means "no timeout", the one outcome a deadline must never produce.

### 1.9 Cancellation is telling the kitchen to stop cooking

A timeout that only makes the clerk stop waiting leaves the back office cooking a meal nobody will eat. Cancellation passes the "stop" back: the courier
call is cancelled, its connection is closed, and the courier sees an aborted request. The simulator even counts it (`aborted`). Three runtimes, three behaviours
(brief 3.5): gRPC cancels through the call context; WebFlux cancels through the subscription; Spring MVC REST does NOT propagate a client disconnect (the handler
thread keeps waiting; known defect 7, shown on purpose by S04-06 and `RestDisconnectIsNotCancelledTest`). With a deadline the call normally ends as a courier TIMEOUT
about 50 ms before the gRPC context deadline, so `courier.cancelled` rises only after an explicit client cancel (17 section 8 item 35).

### 1.10 A thread per request is a waiter per table; virtual threads are cheap waiters; reactive is one waiter with a notepad

Platform threads: one waiter per table, 200 waiters at most (`server.tomcat.threads.max=200`). While a waiter stands at the kitchen door waiting for the courier,
that table is served by nobody else. Virtual threads: the restaurant hires a waiter for every table, because each is nearly free to hire; standing at a door costs
only a little memory, so 60 waiting tables do not run out of waiters. Reactive: one or a few waiters carry a notepad; when an order goes to the kitchen they write
"come back to table 7 when it is ready" and serve another table. Crucially none of the three makes the KITCHEN faster: the courier still needs 500 ms (S04-10 uses
500 ms). They change what waiting costs the front of house, not what the back office can deliver.

### 1.11 A keyset cursor is a bookmark; an offset is "go to page 3"

Offset pagination says "skip 40, give me 20": if two events arrive meanwhile, the page shifts and you see an event twice or miss one. A keyset cursor says
"continue after the event with seq 40" (`h1:40`, base64url-encoded): the position is tied to the item, not to a count. History uses the last `seq`
delivered, the parcel list the last parcel id delivered (`l1:PP-000020`). New events appended at the end cannot disturb a bookmark placed earlier. The cost is
that you cannot jump to "page 7" and there is no total count (known defect 10).

### 1.12 An event id is a cloakroom ticket

A courier's app may send the same scan twice (a retry after a timeout). The `eventId` is the ticket: the first presentation stores the event (201), a repeat of
the identical content returns the same stored event with `replayed:true` (200, nothing appended), and the same ticket with different content is refused (409
`event_id_reused`). The check and the append happen under one per-parcel lock, so two simultaneous copies cannot both be stored.

### 1.13 Adding a box to a form never breaks the old readers; renaming a box does

A tolerant reader takes the fields it needs and ignores the rest. The v1 partner reads `parcelId`, `status`, `origin`, `destination`, `eventCount` and
`lastEvent`; v1.1 added `courierId`, `estimatedDelivery` and `weightGrams`, which the partner never listed, so nothing breaks. Renaming `status` to `state` removes a
field the partner listed, and the consumer-driven contract (`ContractChecker`) reports it. In Protobuf the same rule is about box NUMBERS: never reuse or retype a
number; an old reader skips a number it does not know (fields 8 and 9 look like unknown fields to a v1.0 reader).

### 1.14 A strict reader is a bouncer who checks the spelling of every word

On the request side the service is deliberately strict: an unknown property, a duplicate key, trailing characters or a number where a string belongs is refused
(`invalid_request`, `malformed_json`). That catches typos early (`"locaton"`) and refuses smuggled fields. The trade-off (known defect 12, ADR-012): a client that
sends a NEW field to an OLD server is refused, so request-side evolution is not additive. The asymmetry "tolerant on responses, strict on requests" is a design
decision, not a contradiction.

### 1.15 When the supplier is closed, keep selling what is on the shelf

Tracking and history never call the courier, so a courier outage costs only the ETA endpoint: `eta` answers 502 `courier_unavailable` quickly (connection refused
is immediate), tracking and history keep answering 200 (S04-12). The lesson is failure isolation: a dependency that is needed by one endpoint must not make the
others unavailable, which requires that the slow call cannot hold an unbounded number of threads, connections or memory.

### 1.16 An unbounded client turns a slow neighbour into your outage

The flawed baseline (`--unbounded-courier`, lab only) gives the courier call no timeout and the handler no deadline. If the courier is slow, every ETA request keeps a
thread (and a connection) for as long as the courier takes. Little's law (section 3.1) says how many: arrival rate times the courier's time. When that number exceeds the
thread pool, tracking requests queue behind ETA requests too, although tracking never touches the courier. A bounded client makes the damage proportional to the budget.

---

## 2. Wire formats and headers

### 2.1 HTTP/1.1 on port 20401, byte by byte

A GET (the request line, the headers, an empty line; `Host` is mandatory in HTTP/1.1):

```
GET /api/v1/parcels/PP-000050/tracking HTTP/1.1
Host: 127.0.0.1:20401
Accept: application/json
X-Request-Id: demo-001

```

The answer (headers abbreviated to the ones this service sets or that matter here; the body is the JSON of section 6.1 example B1):

```
HTTP/1.1 200
Cache-Control: no-store
Content-Type: application/json
X-Request-Id: demo-001
Content-Length: 320

{"parcelId":"PP-000050", ... }
```

`Cache-Control: no-store` is on tracking, history, the parcel list and the ETA, because the data changes. `Content-Length: 320` is the body length in bytes (computed by hand in
section 6.2 example I3; the real header is written by Tomcat). Every response carries `X-Request-Id`: an incoming value of 1-64 characters from `[A-Za-z0-9_-]` is echoed,
anything else (a space, 65 characters) is replaced by a UUID, so a client cannot inject odd characters into logs or headers. The error body always has three keys:

```
HTTP/1.1 404
Content-Type: application/json
X-Request-Id: 5c3f...  (a generated UUID)

{"status":404,"error":"parcel_not_found","message":"No parcel with this id exists."}
```

A POST needs a `Content-Length` (a body without one, for example chunked, is 411 `length_required`) and a JSON media type (`application/json`, optional `charset=UTF-8`, nothing else):

```
POST /api/v1/parcels/PP-000030/events HTTP/1.1
Host: 127.0.0.1:20401
Content-Type: application/json
Content-Length: 96
X-Courier-Token: <the per-run token, never written in a document>

{"eventId":"evt-demo-0001","status":"IN_TRANSIT","location":"Aster Hub","note":"Scanned at hub"}
```

The token value is generated per start by `start.sh` into `.run/courier-token` and reaches curl only through `-K -` on standard input (`courier_token_config`), so it never sits on a
command line. Answers: 201 with `{"eventId":...,"event":{...},"replayed":false}` for a new event, 200 with `"replayed":true` for an identical repeat.

### 2.2 Chunked bodies and why the size check uses the header

`Transfer-Encoding: chunked` has no `Content-Length`: the length is unknown until the last chunk. `BodyLimitFilter` (MVC) and `RequestFilters` (WebFlux) look at the
`Content-Length` header only: absent gives 411, a number above 16384 gives 413, a non-number or negative gives 400 `invalid_request`. Deciding from the header means a client
cannot make the server read or parse a large body before the refusal. The controller still reads at most 16385 bytes (MVC `readNBytes(16384 + 1)`) so a client that lies about the
length cannot slip a bigger body past the filter (413 again). Because the filter runs before the controller, 411 and 413 beat the token check (the OpenAPI document records this order,
17 section 8 item 33).

### 2.3 HTTP/2 over cleartext (h2c) on the same port

Tomcat accepts both protocols on 20401. A client that wants HTTP/2 without TLS either starts with "prior knowledge" (sends the HTTP/2 connection preface directly) or asks to
upgrade in an ordinary HTTP/1.1 request:

```
GET /api/v1/parcels/PP-000001/tracking HTTP/1.1
Host: 127.0.0.1:20401
Connection: Upgrade, HTTP2-Settings
Upgrade: h2c
HTTP2-Settings: <base64url settings>

HTTP/1.1 101 Switching Protocols
Connection: Upgrade
Upgrade: h2c
```

From then on the connection carries binary frames: a `HEADERS` frame (compressed with HPACK, so a repeated header such as `Host` shrinks to a table index), optional `DATA` frames, each tagged
with a stream id (client-initiated streams are odd numbers: 1, 3, 5 ...). Many streams can be open at once on the one connection. The JDK `HttpClient` used by `connbench --mode h2c` asks
for HTTP/2 and falls back to HTTP/1.1 when the server does not switch (`http_version_seen` reports what was really used). Whether the h2c upgrade works on Tomcat 11 with Boot 4's property
is UNVERIFIED (check C-04); Tomcat's HTTP/2 limits (concurrent streams, header size) are left at their defaults (known defect 14).

### 2.4 TLS 1.3 / 1.2 and ALPN on port 20403

The additional connector (`TlsConnectorConfig`) enables `TLSv1.3+TLSv1.2` only. The handshake, simplified:

1. ClientHello: supported versions, cipher suites, SNI (`localhost`) and the ALPN list `h2, http/1.1`.
2. ServerHello: chosen version and suite, the ALPN answer (`h2` if the client listed it and the connector registered `Http2Protocol`), then the certificate (alias `parcelpath`, RSA 2048, CN=localhost, SAN `DNS:localhost,IP:127.0.0.1`).
3. The client verifies the chain (here: the single pinned PEM), the host name against the SAN, and the validity window (30 days).
4. Both derive session keys; from then on records are encrypted. After the handshake the application protocol is whatever ALPN chose: HTTP/2 or HTTP/1.1.

A client that cannot reach `h2` (a restricted client, an old curl) simply gets HTTP/1.1 on the same port. Plain HTTP sent to 20403 is not a valid TLS ClientHello and is refused or closed (S04-08). TLS
1.1 is refused during the handshake (`TlsTest`, and the optional `openssl s_client -tls1_1` step of S04-08). Whether Tomcat 11 offers `h2` through the programmatic additional connector is
UNVERIFIED (check C-05); the flag file is `.run/tls-enabled` and `.run/tls/` is only the keystore directory (17 section 8 item 24).

### 2.5 gRPC over HTTP/2: the request, the frame, the trailers

A unary call is one HTTP/2 request. The pseudo-headers and headers (the client library writes them; you do not):

```
:method       POST
:scheme       http
:path         /parcelpath.v1.ParcelTracking/GetTracking
:authority    127.0.0.1:20402
content-type  application/grpc
te            trailers
grpc-timeout  300m            (only when the client set a deadline; "m" = milliseconds)
```

The body is a length-prefixed message: 1 byte compression flag (0 = not compressed), 4 bytes big-endian message length, then the Protobuf bytes. For `TrackingRequest{parcel_id:"PP-000050"}`:

```
frame:    00  00 00 00 0b   0a 09 50 50 2d 30 30 30 30 35 30
          |   |             |  |  P  P  -  0  0  0  0  5  0
          |   |             |  length 9 ("PP-000050")
          |   |             tag 0x0a = (field 1 << 3) | wire type 2 (length-delimited)
          |   length 11 (the Protobuf message below)
          flag 0
```

That is 16 bytes of message on the wire (5 prefix + 11). The answer is a `HEADERS` frame (`:status 200`, `content-type application/grpc`), a `DATA` frame with the framed `TrackingReply`, and then
TRAILERS: `grpc-status: 0`. A failed call has no data message and carries the failure in the trailers: `grpc-status` (for example 3 INVALID_ARGUMENT, 5 NOT_FOUND, 4
DEADLINE_EXCEEDED, 1 CANCELLED), `grpc-message` (the fixed English text, no internals) and the custom ASCII trailer `error-code` with the REST code string (`invalid_cursor`,
`parcel_not_found`), so a client can tell `invalid_cursor` from `invalid_limit` although both are INVALID_ARGUMENT. The server accepts at most 65536 inbound bytes per message
(`parcelpath.grpc.max-inbound-message-bytes`); larger ones fail with RESOURCE_EXHAUSTED from grpc-java itself.

### 2.6 Protobuf encoding rules used by this week

Each field is written as a tag then a value. Tag = `(field number << 3) | wire type`. Wire type 0 is a varint (int32, enums), wire type 2 is length-delimited (strings, nested messages). A varint stores
7 bits per byte, least significant group first, with the top bit set on every byte except the last. Worked values from the `TrackingReply` of `PP-000050`:

| Field | Number | Tag byte | Value | Bytes |
|---|---|---|---|---|
| `status` = IN_TRANSIT (enum 2) | 2 | `10` | `02` | `10 02` |
| `weight_grams` = 2050 | 5 | `28` | 2050 = 0b1000_0000_0010 -> low 7 bits `0000010` with continuation = `82`, next 7 bits = 16 = `10` | `28 82 10` |
| `event_count` = 45 | 6 | `30` | `2d` | `30 2d` |
| `courier_id` = "CR-01" (v1.1) | 8 | `42` = (8<<3)\|2 | length 5, then `43 52 2d 30 31` | `42 05 43 52 2d 30 31` |
| `estimated_delivery` (v1.1) | 9 | `4a` = (9<<3)\|2 | length 20, then the 20 characters | 22 bytes in all |

Proto3 does not write a field that has its default value (0, empty string): `limit = 0` in `HistoryRequest` and `estimated_delivery = ""` cost no bytes, which is also why the contract says
"`limit` 0 means use the default 20" (proto3 cannot tell "unset" from 0) and why the REST `null` becomes the empty string. Enum number 0 is always `PARCEL_STATUS_UNSPECIFIED`.

### 2.7 The headers of this week in one table

| Header | Direction | Where | Rule |
|---|---|---|---|
| `X-Request-Id` | both | every REST response; forwarded to the courier | echoed when 1-64 of `[A-Za-z0-9_-]`, else a UUID |
| `X-Deadline-Ms` | request to tracking; tracking to courier | ETA | tracking: integer 1..5000 (default 1000), anything else 400 `invalid_deadline`; to the courier: `max(1, remaining)`; the simulator only records it |
| `X-Courier-Token` | request | POST events | compared in constant time (`MessageDigest.isEqual`); missing or wrong 401; no token configured 503 |
| `Content-Length` | request | POST under `/api/v1/` | required (411), at most 16384 (413) |
| `Content-Type` | request | POST events | `application/json`, charset only UTF-8, else 415 |
| `Cache-Control: no-store` | response | tracking, history, list, ETA | the data changes; never cache |
| `Allow` | response | 405 | kept from the framework on MVC and WebFlux |
| `grpc-timeout`, `grpc-status`, `grpc-message`, `error-code` | gRPC | 20402 | section 2.5 |

---

## 3. Formulas

### 3.1 Little's law for threads, connections and memory

L = lambda x W: the number of requests inside a stage equals the arrival rate times the time each spends there. Applied to the ETA endpoint, where W is dominated by the courier:

| lambda (ETA requests per second, ASSUMPTION) | W = courier time (ASSUMPTION) | L = requests in flight (PREDICTED) | Fits in 200 Tomcat threads? | Fits in 20 threads (S04-10)? |
|---|---|---|---|---|
| 10 | 0.05 s | 0.5 | yes | yes |
| 10 | 0.5 s | 5 | yes | yes |
| 100 | 0.5 s | 50 | yes | no (50 > 20): queueing starts |
| 100 | 3 s (slow courier, bounded to a 500 ms budget: W <= 0.5 s) | <= 50 | yes | no |
| 100 | 3 s, unbounded baseline | 300 | NO (300 > 200) | no |
| 1000 | 0.5 s | 500 | NO | no |

The unbounded rows are the point of the baseline: W is whatever the courier takes, so L is not under your control. A bounded budget caps W, hence caps L at lambda x budget. The throughput ceiling of a
pool of T threads each held for W seconds is T / W requests per second (200 / 0.5 = 400 per second; 20 / 0.5 = 40 per second, ILLUSTRATIVE); asking for more raises L (latency) but not throughput. The
same arithmetic applies to open sockets (each in-flight ETA holds one connection to the courier and one from the client) and to memory (each blocked platform thread holds its stack; a virtual thread holds
far less, which is the whole argument for them).

### 3.2 The deadline budget

```
budget            = X-Deadline-Ms          (1..5000, default 1000)       starts when the handler starts
courier timeout   = max(1, remaining - 50)                                the HTTP request timeout of the courier call
caller waits at most  courier timeout + 25 ms                              CourierClient.SAFETY_MS, so the client's own timeout normally fires first
courier receives  X-Deadline-Ms = max(1, remaining at call time)           recorded, never obeyed
```

| X-Deadline-Ms | remaining at the call (about) | courier timeout | longest caller wait | PREDICTED 504 time at a 3000 ms courier |
|---|---|---|---|---|
| 100 | 100 | max(1, 100-50) = 50 | 75 | about 100 ms |
| 300 | 300 | 250 | 275 | about 300 ms |
| 500 | 500 | 450 | 475 | about 500 ms (asserted at 1500 ms in S04-05) |
| 1000 (default) | 1000 | 950 | 975 | about 1000 ms |
| 5000 (maximum) | 5000 | 4950 | 4975 | about 5000 ms |
| 40 | 40 | max(1, -10) = 1 | 26 | about 40 ms (the floor of 1 ms still fails fast: a 1 ms timeout is a real timeout, not "none") |

The PREDICTED 504 arrives within budget plus about 150 ms (check C-20): the remaining 50 ms of reserve plus scheduling and serialisation. The timeline is not exact because the handler starts the budget before the
service lookup and before the HTTP request is built; those few microseconds are not subtracted from anything else. The reactive runtime applies the same `courierTimeoutMs(reserve)` with `Mono.timeout`.

For gRPC the budget comes from the call's deadline: `max(1, min(5000, remaining))`, or the server default 1000 ms when the client set none. A client deadline of 300 ms therefore gives a courier timeout of about 249 ms,
about 50 ms BEFORE the gRPC deadline fires (section 6.3 example A2).

### 3.3 Handshake amortisation

Let H be the cost of a connection setup (TCP, plus TLS when used) and r the cost of one request on an open connection. For n requests:

```
new connection per request:  n x (H + r)
one reused connection:        H + n x r          the setup is paid once
saving per request:           H x (n - 1) / n    which tends to H as n grows
```

H is an ASSUMPTION you must replace by a measured value: for TCP on loopback it is tiny; a TLS 1.3 handshake with an RSA-2048 server key is dominated by public-key maths (ASSUMPTION for illustration only: 1-3 ms for TLS on a laptop, so
110 handshakes cost 110-330 ms). The lab cannot measure realistic network round trips (loopback), so only the shape counts: `connections.distinctRemotePorts` is the proxy (about 110 for `h1-new`, 1-2 for keep-alive and
h2c, section 6.2 example I2). The keep-alive limits (`keep-alive-timeout=5s`, `max-keep-alive-requests=100`) mean an HTTP/1.1 connection that serves 110 requests is retired after 100 and replaced: the amortisation has a ceiling.

### 3.4 Payload size

Bytes on the wire = fixed overhead + sum over fields. For JSON the per-field cost is the quoted name, a colon, the value and a comma; for Protobuf it is one tag byte (fields 1-15), a length when needed, and the value. The `TrackingView` of
`PP-000050` is 320 bytes as JSON and 125 bytes as Protobuf by hand count (ILLUSTRATIVE; the real values come from `serbench`, section 6.2 example I3), a ratio of about 2.6 to 1. Three effects shrink that ratio:
(1) long values dominate (a 20-character timestamp costs the same in both formats), (2) gzip removes most of the repeated field names of JSON (reported as `json_gzip_bytes` and `protobuf_gzip_bytes`), (3) a list of 20 events repeats the names 20 times in
JSON, which gzip compresses well but Protobuf never wrote. PREDICTED direction: Protobuf is smaller; the size of the gap is workload dependent and must be measured. When the prediction would be wrong: payloads dominated by long strings,
or when both sides are gzipped.

### 3.5 Keyset pagination cost

History: the slice is `events.subList(afterSeq, afterSeq + limit)` under the parcel's lock, so a page costs O(limit) however deep the cursor (the sequence number IS the index, +1). The parcel list is a linear scan from the cursor position to fill the page:
O(position of the end of the page) for an unfiltered list and O(scan length) with a status filter. A SQL offset would cost O(offset + limit). Page count is `ceil(events / limit)`: 45 events at limit 20 is `ceil(2.25) = 3` pages (20, 20, 5); 100 parcels at 20 is 5 pages. `nextCursor`
is non-null only when more items remain, so a last page that is exactly full still has `nextCursor: null` (no empty trailing page, `PaginationApiTest`).

### 3.6 Percentiles, nearest rank

For n samples sorted ascending, the p-th percentile is the sample at 1-based rank `ceil(p x n / 100)`. With n = 100, p95 is the 95th smallest sample; with n = 60 (S04-10) p95 is rank `ceil(57) = 57`, and p99 is rank 60, the maximum. With few samples the high percentiles equal the
maximum, so p99 of 60 requests says nothing more than max. `Percentiles` computes `(percent x n) / 100.0` so that a whole-number rank is never pushed up by rounding noise.

### 3.7 Connection capacity of Tomcat

`max-connections=2000` open sockets, `threads.max=200` workers, `accept-count=100` the operating system backlog that only matters once `max-connections` is reached (Tomcat NIO behaviour per its documentation, UNVERIFIED, check C-14). A slow ETA holds a worker and a socket. Requests that wait for a worker sit on already accepted connections in Tomcat's executor queue; only beyond 2000 open connections plus the backlog does the operating
system refuse connections. In the unbounded baseline with `--tomcat-threads 20` the 21st concurrent ETA already waits for a worker, and no budget limits that wait. These limits are the admission control of the process; a bounded budget (section 3.2) makes sure they free up.

---

## 4. Timeouts, deadlines and cancellation as one system

### 4.1 The nesting rule

Every inner timeout must be shorter than the outer one that contains it, or the outer one fires first and the inner work is orphaned. The values in this project, outermost first:

| Layer | Value | Where | Why this order |
|---|---|---|---|
| Client's patience | the client's own timeout (`slowload --client-timeout-ms 8000`; curl `--max-time 30` in `http_call`) | the caller | must exceed the server's budget, or the client gives up first and the server finishes for nobody |
| Request budget | `X-Deadline-Ms` 1..5000, default 1000 | `DeadlineBudget` | the contract with the client |
| Caller wait inside the handler | courier timeout + 25 ms | `CourierClient.awaitEta` | slightly longer than the HTTP timeout, so the HTTP client's own timeout fires first and reports a clean `HttpTimeoutException` |
| Courier HTTP request timeout | `max(1, remaining - 50)` ms | `CourierClient.etaAsync` | leaves the 50 ms reserve |
| Courier connect timeout | 200 ms (`parcelpath.courier.connect-timeout-ms`) | JDK `HttpClient` / Netty channel option | a loopback connect that takes longer than 200 ms is already a failure |
| Courier simulator cap | 10000 ms (`delayMs` 0..10000) | simulator | the only bound of the unbounded baseline |
| Keep-alive idle | 5 s (`server.tomcat.keep-alive-timeout`) | Tomcat | an idle client cannot hold a socket forever |
| Connection timeout | 10 s (`server.tomcat.connection-timeout`) | Tomcat | bounds a slow request start |
| gRPC graceful stop | 2 s | `GrpcServerLifecycle` | then forced |

### 4.2 Timeout without cancellation leaks work; timeout with cancellation does not

When the deadline passes, three things can happen to the in-flight courier call: (a) nothing (the caller stops waiting, the call continues: MVC REST with a client that disconnects early, because the handler thread is
still in `future.get`; and with the deadline: the budget itself is honoured but a client disconnect is not seen), (b) the call is cancelled and its exchange closed (gRPC context listener, WebFlux subscription), (c) the call ends by its own timeout (every runtime, when the
budget is shorter than the courier's delay). In case (a) the courier keeps working and the simulator then writes a perfectly good answer to a client that is gone: `completed` rises, `aborted` stays 0 (S04-06 part 3). In cases (b) and (c) the HTTP exchange is closed and the simulator
detects the abort when it writes (the two-part write with a 2 ms pause makes the second write fail reliably; check C-11).

### 4.3 Who counts what

| Counter (`/lab/stats`) | Incremented by | Meaning |
|---|---|---|
| `courier.calls` | the start of every courier call | all calls |
| `courier.ok` | the first completion with a valid ETA | valid answer |
| `courier.timeouts` | the HTTP timeout, or the caller's wait ending first | budget spent |
| `courier.unavailable` | refused / reset / non-200 / bad shape | dependency broken |
| `courier.cancelled` | whoever cancels ON PURPOSE (gRPC context listener; WebFlux `doOnCancel`) | the caller went away |
| simulator `aborted` | the simulator, when the write or close raises IOException | the exchange was closed before the answer |

Each result is counted once: `result.completeExceptionally(...)` returns false when something else already completed the future, and only a true result increments the counter. The gRPC listener checks `!future.isDone() && future.cancel(true)` because
`CompletableFuture.cancel(true)` answers true for a future that is already cancelled (17 section 8 item 30).

### 4.4 Retries are a multiplier

This project does not retry (a failed ETA is reported to the client), so it has no retry storm. In a real caller, N attempts at a per-attempt timeout T multiply the load on a slow dependency by N and the worst-case latency to roughly N x T plus backoff. The safe rule: retry only idempotent calls
(GET tracking, GET ETA, POST event with its `eventId`), only on errors that mean "try again" (502, 503, 504), with jittered backoff, a retry budget, and never past the caller's remaining deadline.

---

## 5. Thread models

### 5.1 What actually differs

| Aspect | mvc-platform | mvc-virtual | reactive |
|---|---|---|---|
| Handler runs on | a Tomcat worker (`http-nio-...-exec-N`, max 200 by default; `--tomcat-threads` 1..500) | a virtual thread per request (`spring.threads.virtual.enabled=true`; check C-08) | a Reactor Netty event-loop thread (`reactor-http-*`) |
| The ETA handler while the courier is slow | BLOCKED in `future.get(...)`: holds the worker | BLOCKED in `future.get(...)` but parked: costs little, holds no worker | NOT blocked: a subscription waits; the event loop serves other requests |
| gRPC handler executor | grpc-java default cached platform-thread pool | `Executors.newVirtualThreadPerTaskExecutor()` owned by `GrpcServerLifecycle` | no gRPC |
| Courier client | JDK `HttpClient.sendAsync` (async API, but awaited by the blocking handler) | same | `WebClient` on Reactor Netty, dedicated pool (512 connections, 1024 pending, 10 s acquire, 10 s idle) |
| Client disconnect | NOT propagated (REST); gRPC cancel is propagated | same | propagated: the subscription is cancelled, so is the courier call |
| Capacity limit in S04-10 | `--tomcat-threads 20`: 20 concurrent ETA | none from threads; the courier is the limit | none from threads; CPU of the event loops |
| `distinctHandlerThreads` PREDICTED | up to 20 | up to about 60 (one per request), all virtual | a handful (about the CPU core count; asserted at most max(4, cores)) |

Two honest caveats. First, the MVC courier client is asynchronous, yet the handler awaits it with a blocking `get`: the async API buys cancellation and timeout control, not thread savings; the thread saving comes from either virtual threads (cheap blocking) or WebFlux (no blocking). Second,
none of the three adds capacity DOWNSTREAM: the courier simulator runs on a virtual-thread-per-task executor so that it is never the bottleneck, and its `maxInFlight` counter shows how many courier calls each runtime issued at once.

### 5.2 PREDICTED direction of S04-10, and when it would be wrong

PREDICTED (not measured): 60 ETA requests at concurrency 60 against a 500 ms courier with a 2000 ms budget. mvc-platform with 20 workers: three waves of about 500 ms, elapsed about 1.5 to 2 s, `maxInFlight` about 20. mvc-virtual and reactive: one wave, elapsed about 0.6 to 1 s, `maxInFlight` about 60. Every request is 200 in every runtime
because the budget starts when a handler starts, so requests waiting for a Tomcat worker do not spend it. The prediction would be wrong if: the laptop has fewer cores than the load generator needs (the load generator itself becomes the limit), the JIT or GC dominates a run this short, the courier simulator is the bottleneck (it should not be), or a Boot 4 property
does not take effect (C-08 for virtual threads, C-14 for Tomcat names). The assertions never depend on time; durations are REPORT ONLY.

### 5.3 Why `Mono.fromSupplier` runs the service on the event loop

`TrackingService` is CPU-only and in memory; its per-parcel `ReentrantLock` is held for microseconds, never across I/O. Calling it directly on the event loop is correct because it cannot block for long. The lesson generalises: on an event loop, never call anything that can wait on I/O or on a lock held across I/O. The one thing that
CAN wait here, the courier, is a nonblocking `WebClient` exchange.

---

## 6. Worked examples

### 6.1 Beginner

#### B1. Reading one tracking answer, field by field

Request: `GET /api/v1/parcels/PP-000050/tracking`. The fixture says: index i = 50, so status IN_TRANSIT (31..70), origin `CITIES[50 % 8 = 2]` = Southgate, destination `CITIES[53 % 8 = 5]` = Lakeside, weight `200 + (50 x 37) % 4800 = 200 + 1850` = 2050 g,
courier `CR-` + `(50 % 5) + 1` = `CR-01`, created `2026-01-01T00:00:00Z + 49 hours` = `2026-01-03T01:00:00Z`, estimated delivery +72 hours = `2026-01-06T01:00:00Z`, 45 events. The 45th event is at `createdAt + 44 x 30 minutes` = +22 hours = `2026-01-03T23:00:00Z`
at hub `HUBS[(50 + 44) % 12 = 10]` = Kestrel Hub. The answer (320 bytes, hand count):

```json
{"parcelId":"PP-000050","status":"IN_TRANSIT","origin":"Southgate","destination":"Lakeside","weightGrams":2050,"eventCount":45,"lastEvent":{"seq":45,"status":"IN_TRANSIT","location":"Kestrel Hub","note":"Scanned at hub","occurredAt":"2026-01-03T23:00:00Z"},"courierId":"CR-01","estimatedDelivery":"2026-01-06T01:00:00Z"}
```

The property order is the record component order (`TrackingView`), not alphabetical: Jackson 3 sorts alphabetically by default, so both runtimes switch `MapperFeature.SORT_PROPERTIES_ALPHABETICALLY` off. For a delivered parcel, `PP-000100`, `estimatedDelivery` is `null`
and the property stays in the body (a tolerant reader can rely on it being present). `PP-000001` is CREATED with one event (Eastmere to Highfield, 237 g, `CR-02`). `PP-000000` is syntactically valid and answers 404, while `PP-12` is not valid at all and answers 400 `invalid_parcel_id`: 400 means "your request is malformed", 404 means "well-formed, nothing there".

#### B2. Walking the history with a bookmark

`PP-000050` has 45 events. `GET .../history?limit=20` returns events 1..20 and `"nextCursor":"aDE6MjA"` because `base64url("h1:20")` is `aDE6MjA` (bytes `68 31 3a 32 30`; the first three bytes give `aDE6`, the last two `MjA`, no padding). The client sends that string back unchanged:
`GET .../history?limit=20&cursor=aDE6MjA` returns events 21..40 and `nextCursor` = `aDE6NDA` (`h1:40`). The third call returns events 41..45 (five items) and `"nextCursor":null`, which is the stop signal. The client must treat the cursor as opaque: it is not secret and not signed (a client could build one), but the format is allowed
to change. The parcel list works the same way with `l1:<id>`: the first page of `GET /api/v1/parcels?limit=20` ends at `PP-000020` and carries `bDE6UFAtMDAwMDIw` (`l1:PP-000020`, 12 bytes, exactly four base64 groups).

#### B3. The same event sent twice, then a different one under the same id

A courier app posts `{"eventId":"evt-demo-0001","status":"IN_TRANSIT","location":"Aster Hub","note":"Scanned at hub"}` for `PP-000030` (CREATED, one event). Answer 201: `replayed:false`, `event.seq` 2; the parcel becomes IN_TRANSIT with `eventCount` 2. The network drops the answer; the app
sends the identical body again: 200, `replayed:true`, the same `seq` 2, `eventCount` still 2. Later a bug sends the same `eventId` with `location` "Birch Depot": 409 `event_id_reused` and nothing changes. Finally, the app tries `CREATED`: the name is valid, so it is not `invalid_status`; it is 409 `invalid_transition` because nothing may move back
to CREATED (CREATED -> IN_TRANSIT only; IN_TRANSIT -> IN_TRANSIT or DELIVERED; DELIVERED -> nothing).

#### B4. Which error for which mistake (the twelve cases of S04-02)

| # | Mistake | Status | `error` |
|---|---|---|---|
| 1 | tracking number `PP-12` | 400 | `invalid_parcel_id` |
| 2 | `PP-000999` (well-formed, not in the fixture) | 404 | `parcel_not_found` |
| 3 | `history?limit=0` (must be 1..100) | 400 | `invalid_limit` |
| 4 | `history?cursor=not-a-cursor` | 400 | `invalid_cursor` |
| 5 | `parcels?status=LOST` | 400 | `invalid_status` |
| 6 | `X-Deadline-Ms: 0` | 400 | `invalid_deadline` |
| 7 | truncated JSON body | 400 | `malformed_json` |
| 8 | extra property `colour` | 400 | `invalid_request` |
| 9 | body of 16385 bytes | 413 | `payload_too_large` |
| 10 | chunked, no `Content-Length` | 411 | `length_required` |
| 11 | `Content-Type: text/plain` | 415 | `unsupported_media_type` |
| 12 | no `X-Courier-Token` | 401 | `unauthorized` |

A useful rule of thumb: 4xx tells the client to change its request, 5xx tells it the server (or a dependency) has a problem. The ETA endpoint adds two 5xx answers, 502 `courier_unavailable` (the dependency is broken) and 504 `deadline_exceeded` (the dependency is too slow for the budget). `limit=` with an EMPTY value is not an error: the core treats blank as absent (default 20; 17 section 8 item 34).

### 6.2 Intermediate

#### I1. The ETA budget with a slow courier, bounded and unbounded

Setup: courier delay 3000 ms (`start.sh --lab --courier-delay-ms 3000`), request `GET .../PP-000050/eta` with `X-Deadline-Ms: 500` (S04-05).

Bounded (the default): budget 500 ms. `courierFor` finds `CR-01`; the courier request gets header `X-Deadline-Ms: 500` (or 499, the remaining at that instant) and a request timeout of `max(1, 500 - 50) = 450 ms`. After 450 ms the JDK client raises `HttpTimeoutException`, the future completes with 504 `deadline_exceeded`, `courier.timeouts` becomes 1,
and the answer leaves at about 500 ms (PREDICTED within budget + 150 ms; the scenario asserts under 1500 ms to leave slack on a busy laptop). The caller would have waited at most 475 ms (450 + 25) had the HTTP timeout not fired first. Meanwhile `GET .../tracking` answers 200 in a few milliseconds, because the stuck ETA request holds one worker and tracking needs only another.

Unbounded (flawed baseline, `--lab --unbounded-courier`): no request timeout, `future.get()` with no limit. The deadline header is read and validated but ignored. The request returns 200 with `etaMinutes` 35 (`15 + (50 x 7) % 165` = `15 + 350 % 165` = `15 + 20`) only after the courier answered, about 3000 ms (asserted at least 2500 ms). The simulator's own 10 s cap is the only bound.

Reading: the budget turned "wait for the slowest thing" into "wait at most what the caller can afford", and told the client why (504) instead of leaving it to guess.

#### I2. Counting connections for 110 requests (S04-07 and connbench)

`connbench` sends 10 warm-up requests and then the measured ones (`--requests 100` in the scenario), so the server sees 110 requests per mode. The scenario resets the lab stats before each mode, so the warm-up counts.

| Mode | What the client does | PREDICTED `distinctRemotePorts` | Reasoning |
|---|---|---|---|
| `h1-new` | raw socket, `Connection: close`, a fresh TCP connection per request | about 110 | one new client port per request; can be lower if the OS reuses a source port after a close (known defect 8) |
| `h1-keepalive` | one shared JDK `HttpClient`, HTTP/1.1 | 2 | 110 requests on a connection that Tomcat retires after `max-keep-alive-requests=100`: the 101st request needs a new connection |
| `h2c` | one shared client asking for HTTP/2 | 1 or 2 | multiplexing on one connection; the 100-request limit may or may not apply to HTTP/2 (UNVERIFIED) |

The scenario asserts only that every request is 200, that keep-alive saw at least one port, and that `h1-new` opened at least ten times more connections than keep-alive (110 versus 2 passes with a wide margin). Timings are REPORT ONLY: on loopback the handshake is so cheap that the difference may be lost in noise,
and the TLS comparison of S04-08 (`tls-h1-new` versus `tls-h1` versus `tls-h2`) is where the amortisation argument of section 3.3 would show if it shows anywhere.

#### I3. Bytes: JSON 320 versus Protobuf 125 for the same tracking answer

JSON (section 6.1 B1) is 320 bytes by hand count: the 9 field names and 5 more inside `lastEvent` are written out as text in every message. Protobuf for the same `TrackingReply`: `parcel_id` 11, `status` 2, `origin` 11, `destination` 10, `weight_grams` 3, `event_count` 2, `last_event` 57 (`seq` 2 + `status` 2 + `location` 13 + `note` 16 + `occurred_at` 22 = 55, plus 2 for its own tag and length),
`courier_id` 7, `estimated_delivery` 22: total 125 bytes. Ratio about 2.6 to 1 (ILLUSTRATIVE, hand count; `serbench` prints `json_bytes` and `protobuf_bytes` for a 20-event history page, a different message). Where the saving comes from: field names (a 14-byte name like `estimatedDelivery` becomes the single tag byte `4a`),
punctuation (quotes, colons, commas, braces), and numbers as varints rather than decimal text. Where it does not: the four long strings (timestamps, locations) cost the same in both. With gzip, the repeated names of JSON compress away and the gap narrows (reported, not asserted). CPU: Protobuf's encoder is simpler than a JSON writer, but how much faster it is for this workload is not known until
`serbench` runs (known defect 9: not JMH, warm-up and GC apply).

#### I4. 60 ETA calls, 500 ms courier, three runtimes (Little's law applied)

All 60 requests start together (concurrency 60) with a 2000 ms budget; the courier needs 500 ms per call and can serve all 60 at once.

- mvc-platform, `--tomcat-threads 20`: only 20 handlers run; the other 40 wait on accepted connections for a free worker (Tomcat's executor queue, UNVERIFIED, check C-14). Each wave holds 20 workers for about 500 ms: waves at about 0, 500, 1000 ms; the last answers at about 1500 ms plus overhead. L = 20 (PREDICTED, `maxInFlight` about 20), W per request as seen by the client from 500 to 1500 ms. The budget is NOT spent while waiting, because it starts when the handler starts, so no 504: all 60 are 200.
- mvc-virtual: 60 virtual threads, all blocked in `future.get`, all 60 courier calls in flight together: one wave, about 500 ms plus overhead (PREDICTED about 0.6 to 1 s), `maxInFlight` about 60, `virtualHandlerThreads` at least 1.
- reactive: the event loops accept 60 requests, issue 60 nonblocking calls, and answer as the courier replies: one wave, `maxInFlight` about 60, a handful of `reactor-http-*` threads. The dedicated pool (512) means the 60 calls do not queue for a connection; with Reactor Netty's default pool (about `max(cores, 8) x 2` connections) they would, and each would spend budget waiting (17 section 8 item 28).

The comparison is NOT "which is fastest": all three give the courier the same 60 simultaneous calls in the second and third rows. The first row is slower because 20 is a deliberately low cap; with 200 threads the same 60 requests would need one wave there too. What the experiment shows is that the thread model decides
how the front of house copes with waiting, and that a small pool turns a downstream delay into queueing for everyone.

#### I5. Order of checks on POST events: why 401 beats 400

Same malformed request, different tokens (parcel `PP-000030`; order: body-size filter, token, parcel id, media type, body syntax, field types, field rules and transition):

| Request | Result | Why |
|---|---|---|
| no `Content-Length` (chunked) | 411 | the filter runs first and decides from the header |
| `Content-Length: 20000`, valid token | 413 | same filter |
| no token, `PP-12`, text/plain, malformed body | 401 | authorisation first: a stranger learns nothing about validation |
| valid token, `PP-12`, any body | 400 `invalid_parcel_id` | id before body |
| valid token, `PP-000999`, valid body | 404 | id is well-formed, nothing there |
| valid token, `text/plain` | 415 | media type before parsing |
| valid token, truncated JSON | 400 `malformed_json` | syntax |
| valid token, `{"eventId":1,...}` | 400 `invalid_request` | a number is not coerced into a string |
| valid token, status `LOST` | 400 `invalid_status` | a name that is not a status |
| valid token, `CREATED` | 409 `invalid_transition` | a status name that may never follow |

If NO token is configured at all (`PB_COURIER_TOKEN` empty), every POST (after the size filter) is 503 `courier_updates_disabled`: the endpoint fails closed, not open.

### 6.3 Advanced

#### A1. gRPC `GetEta` cancelled after 200 ms, courier delay 3000 ms (S04-06 part 2)

Timeline (PREDICTED, in milliseconds after the call starts; `grpc-call --cancel-after-ms 200`; without `--deadline-ms` the tool still sets a 30 s safety deadline, so the server DOES see a context deadline):

| t | Event |
|---|---|
| 0 | the tool opens the channel and waits for READY (at most 3 s) BEFORE it starts any timer; the call is sent |
| about 1 | `ParcelTrackingGrpcService.getEta` runs on a grpc executor thread; the context deadline is about 30 s away, so the budget is `max(1, min(5000, 30000))` = 5000 ms (the server maximum); courier timeout `max(1, 5000 - 50)` = 4950 |
| about 2 | `courier.etaAsync` sends the HTTP request (header `X-Deadline-Ms: 5000` or 4999); the handler registers a `Context.CancellationListener` and blocks in `awaitEta` (wait at most 4950 + 25) |
| 200 | the tool's scheduler calls `ClientCall.cancel`; grpc-java cancels the server-side context; the listener runs on that thread (`DIRECT` executor): `!future.isDone() && future.cancel(true)` is true, so `courier.cancelled` becomes 1 |
| about 201 | `future.cancel(true)` cancels the `sendAsync` future (wired by hand, section 6.3 A2 note), which closes the exchange to the courier; `awaitEta` sees `CancellationException`; `serve` records the gRPC code as CANCELLED (the context deadline is absent or unexpired) |
| 3000 | the courier's sleep ends; it writes the answer in two parts with a 2 ms pause between them; the first write is accepted by the local TCP stack, the second fails with an IOException; `aborted` becomes 1 |

The client sees `grpc_status=CANCELLED`. The assertions: CANCELLED, `courier.cancelled >= 1` and simulator `aborted >= 1` after a bounded poll (10 x 0.5 s). Had the budget been shorter than 200 ms the courier call would have ended as a TIMEOUT first; here the budget is 5000 ms, so the cancel at 200 ms arrives first. The 3000 ms courier delay means the abort is only noticed at about
t = 3000, which is why the scenario polls instead of reading once.

#### A2. gRPC deadline 300 ms: the call ends as a courier timeout, not as a cancellation (and why that matters for the counters)

`grpc-call --method GetEta --deadline-ms 300` against a 3000 ms courier. The server reads `Context.current().getDeadline()`: remaining about 299 ms, so the budget is `max(1, min(5000, 299))` = 299 and the courier timeout is `max(1, 299 - 50)` = 249 ms, with the caller waiting at most 274 ms. At about t = 250 the JDK client raises `HttpTimeoutException`,
the future completes with 504 `deadline_exceeded` and `courier.timeouts` increments; the exchange is closed by the HTTP client, so the simulator sees an abort when it writes at t = 3000; the handler maps 504 to DEADLINE_EXCEEDED and calls `onError` (the client may already have seen its own deadline at t = 300). At t = 300 grpc-java cancels the context, the listener runs, finds the future already
done and does nothing: `courier.cancelled` stays 0. Two consequences. First, a test or an operator who expects `courier.cancelled >= 1` after a DEADLINE is wrong; the counter means "an explicit cancel stopped a call" (17 section 8 item 35, found by the review: `GrpcDeadlineAndCancelTest` accepts `cancelled + timeouts >= 1`).
Second, both outcomes close the exchange, which is what protects the courier. The note on wiring: a future derived with `thenApply` would not propagate a cancel upstream, which is why `etaAsync` returns its own `CompletableFuture` and calls `exchange.cancel(true)` itself when the result is cancelled (check C-09).

#### A3. Why Spring MVC REST does not see the client leave, and WebFlux does

`abort --requests 3 --abort-after-ms 300 --deadline-ms 5000` opens three raw sockets, writes `GET .../eta` with `Connection: close`, waits 300 ms and closes each socket without reading. On MVC the servlet container read the request and handed it to a worker thread; that thread is parked inside `future.get` and the servlet API has no callback that interrupts a
blocked thread when the peer closes (the container notices the closed socket only when it next tries to read or write). The handler keeps waiting until the 3000 ms courier answers, writes its answer into a closed socket (an IOException the container swallows), and the courier meanwhile wrote its three answers successfully: simulator `aborted` stays 0 and `courier.cancelled` stays 0. The deadline is set to 5000 ms on
purpose: with the default 1000 ms the handler would time out at about 950 ms and close the courier exchange itself, and the simulator would count an abort that has nothing to do with the client leaving. On WebFlux the HTTP server layer owns a subscription to the handler's `Mono`; when the channel closes, Reactor Netty cancels the subscription, the cancel travels up the operator chain through `timeout` and `retrieve()`
to the WebClient exchange, which closes the connection to the courier; `doOnCancel` (downstream of `timeout`, so the timeout's own cancel never reaches it) counts it, and the request is recorded as status 499 in the stats. All of this is PREDICTED; C-12 is the check. The lesson: client-disconnect propagation is a property of the programming model, not of the framework brand. A blocking handler cannot be interrupted by the container;
that is a reason to bound every wait with a deadline, whatever else is done.

#### A4. The cursor trap: appending a letter is a VALID cursor, appending `*` is not

A tempting tampering test is "append `x` to the cursor". The page-1 cursor is `aDE6MjA` (`h1:20`). Appending `x` gives `aDE6MjAx`, which decodes to `h1:201`: a perfectly valid cursor that points past the end (an empty page). So S04-03 appends `*`, which is not in the base64url alphabet, and the decoder rejects it. Beyond the alphabet, `Cursor.decode` is strict in four more ways: it rejects empty or over-128-character
text, rejects text that is not the CANONICAL encoding of what it decodes to (it re-encodes the decoded string and compares, which rejects padding, stray trailing bits and invalid UTF-8), requires the prefix `h1:` for history and `l1:` for the list (so a LIST cursor on a history is 400 `invalid_cursor`, S04-03), and requires 1 to 9 plain digits with no leading zeros (`h1:020`, `h1:0`, `h1:-5` are all
rejected). The lesson: validate the whole decoded structure, not the encoding alone, and keep tests honest by choosing a tampering that is really invalid.

#### A5. A slow courier eats the pool: the unbounded baseline with numbers (ILLUSTRATIVE)

ASSUMPTION: the platform runtime with `--tomcat-threads 20`, the courier needs 3 s, and clients send 10 ETA requests per second plus a steady 50 tracking requests per second. Unbounded: L(ETA) = 10 x 3 = 30 > 20. After about 2 seconds all 20 workers hold an ETA request; every new request of either kind waits for a free worker in Tomcat's queue (UNVERIFIED, check C-14).
Tracking, which needs a worker for about a millisecond, now waits behind ETA requests that need 3 s: a few seconds into the incident tracking latency is in the seconds although tracking never calls the courier. Bounded with a 500 ms budget: L(ETA) = 10 x 0.5 = 5 workers (answers are 504, which is honest), 15 workers stay free for tracking. The fix has three
parts and none is "more threads": a deadline on the call (section 3.2), a cancel on abandonment (section 4.2), and admission control (the Tomcat queue limits, later a bulkhead or a rate limit). Virtual threads make the blocked ETA requests cheap, but the unbounded wait still holds a courier connection and an in-flight request per caller, so the courier is still crushed; WebFlux has the same issue with subscriptions.
That is why the million-user lab item 3 (bounded admission, deadlines, cancellation, protected capacity) appears here in miniature (brief section 8; the full model is in Week 15).

#### A6. TLS: what the handshake buys and what ALPN decides

ASSUMPTION for illustration only: a TLS 1.3 full handshake costs H_tls = 2 ms on the laptop, a request over an open connection r = 0.5 ms. S04-08 `tls-h1-new` pays `H + r` per request: 110 x 2.5 = 275 ms; `tls-h1` pays once: 2 + 110 x 0.5 = 57 ms; `tls-h2` pays once and could overlap requests (the lab sends them sequentially, so the multiplexing benefit does not show, only the single handshake does).
These numbers are made up to show the formula; the scenario REPORTS and never asserts. Session resumption (a later connection skipping the full handshake) would shrink the first row; the JDK `HttpClient` and the raw sockets of `tls-h1-new` do not promise it, and the lab does not test it. ALPN decides the protocol INSIDE the handshake: `curl --http2` offers `h2, http/1.1`; if the connector registered `Http2Protocol`, `%{http_version}` prints `2` (PREDICTED; asserted
as one of `2` or `1.1` because curl builds differ; C-05, C-07). Security reading: the certificate is self-signed, valid 30 days and trusted only through the pinned PEM, so `curl` without `--cacert` fails verification (exit 60 PREDICTED) and the lab tools accept exactly one certificate and nothing else (`PemTrust`, no system trust store). Never turn verification off to "make it work".

---

## 7. Evolution and compatibility

### 7.1 Additive-only rules, side by side

| Rule | REST / JSON | gRPC / Protobuf |
|---|---|---|
| Add a field | add a property at the END of the record; old consumers ignore it | add a NEW field number; old readers see an unknown field and skip it |
| Never | rename, retype or remove a listed property; change a value's meaning or a string's format | change a number or a type; reuse a number |
| Remove | version bump (`/api/v2`), keep v1 running | `reserved` the number and the name |
| Absent value | JSON `null` (the property stays) | the default (empty string, 0): the mapper writes `""` for a REST `null` |
| Enums | add values only, tolerant clients must handle an unknown value | add values only; value 0 is UNSPECIFIED; an unknown number parses as UNRECOGNIZED without an exception |
| Test | `ContractChecker` against `contracts/consumer-v1-*.json`; S04-11 `--mutate` | `ProtoCompatibilityTest` (v1.0 payload parses with defaults; fields 8 and 9 are unknown fields to a v1.0 reader; unknown fields survive re-serialisation) |

### 7.2 What the consumer contract checks

The checker takes only the fields the consumer lists, with types: `string`, `integer`, `object`, `array`, `nullable-string`. A dotted key descends (`lastEvent.seq`), `items[].seq` checks every element (an empty page passes), `1.0` is not an `integer`, `"45"` is not an `integer`, and a `nullable-string` property must be present even when null.
It returns one failure per broken field; a removed object is reported once, not once per child. The mutation `status` -> `state` on the tracking body leaves `lastEvent.status` intact, so exactly one failure appears for the tracking contract. A passing contract proves compatibility only for the fields it lists: a field nobody listed can change silently, which is why every real consumer owns a contract file.

### 7.3 Tolerant responses, strict requests

Responses are additive (clients must ignore unknown properties). Requests are strict (unknown properties rejected). The consequence: you can add a response field at any time, but you cannot add a request field without coordinating, because an old server refuses it (known defect 12, [ADR-012](adr/ADR-012-additive-only-evolution-with-consumer-contract-tests.md)). The mitigation is versioning of request shapes (a new endpoint or a version header) or a tolerant request reader when more clients exist than the team can coordinate.

---

## 8. Decision rules

### 8.1 REST or gRPC (PREDICTED direction, not a benchmark result)

| Situation | Lean towards | Reason | When this would be wrong |
|---|---|---|---|
| Public or partner API, browsers, curl-friendly debugging, caching proxies | REST + JSON | universal tooling, human-readable | a closed set of internal clients who all use generated stubs |
| Internal service-to-service, many small calls, strong typing wanted | gRPC | schema-first, HTTP/2 multiplexing, deadlines and cancellation built in | the environment cannot pass HTTP/2 or the team cannot operate it |
| Large payload dominated by long strings | either | the size gap is small | n/a: measure |
| Many small payloads with repeated field names | gRPC (PREDICTED smaller and cheaper to encode) | schema removes names | when gzip is on both sides, or the CPU is dominated elsewhere |
| Need streaming | gRPC | native | not needed in this week: only unary calls |
| Evolution across many independent consumers | either with additive rules | the discipline matters more than the format | the consumers do not run contract tests |

### 8.2 Thread model

| Situation | Lean towards | Reason |
|---|---|---|
| Blocking libraries, modest concurrency | platform threads | simplest, predictable |
| Blocking style with many concurrent waits on slow I/O | virtual threads | cheap waiting without rewriting to reactive style |
| Many concurrent connections and a genuinely nonblocking stack end to end | reactive | threads are never the limit |
| Anything | measure, with a bounded budget, and watch the DOWNSTREAM limit | none of the three adds downstream capacity |

### 8.3 Timeouts and deadlines

Always put a deadline on a remote call; derive inner timeouts from the remaining budget; make the connect timeout short; cancel abandoned work; return a distinct status for "too slow" (504) and "broken" (502); never retry non-idempotent calls without a key; keep the deadline smaller than the client's own timeout.

### 8.4 Pagination

Keyset for anything that grows or changes between requests; offset only for static, small data where "jump to page N" matters; always cap the page size (`MAX_LIMIT` 100); return no total unless it is cheap; document the cursor as opaque.

---

## 9. Production checklist

1. Every outbound call has a connect timeout, a total timeout derived from a deadline, and a cancel path; the budget travels as a header or a gRPC deadline.
2. Concurrency into a dependency is bounded (pool, bulkhead or semaphore); the queue in front of it is bounded; rejection is fast and explicit.
3. TLS everywhere outside loopback; certificates from a real authority and rotated; no self-signed trust anchor in production; verify host names; no trust-all.
4. Connection reuse is configured and measured: keep-alive timeouts shorter than any proxy's, HTTP/2 stream limits chosen deliberately.
5. Unguessable tracking numbers, authentication and rate limits on reads (here: sequential ids and unauthenticated reads are known defect 2).
6. Per-courier credentials with rotation and expiry (here: one shared token, known defect 3).
7. Error bodies carry a stable machine code and a fixed message; no stack traces, class names or framework versions leak; the request id is logged with the failure, never the body.
8. Request validation is strict and in a fixed, documented order; limits (size, media type, field rules) exist at the edge as well as in the service.
9. Idempotency keys on every non-idempotent write that a client may retry.
10. API evolution is additive; every consumer has a contract test; a breaking change gets a new version and a sunset date.
11. Dependencies' outages degrade one endpoint, not all (failure isolation), and the degraded answer is honest (502, 504).
12. Lab-only switches (`/lab/**`, the unbounded baseline) cannot be enabled by accident and refuse to start without the lab flag.
13. Secrets never on a command line, in a log or in a document; per-run generation; mode 600 files; environment variables only where unavoidable (here: visible to the same OS user through `ps eww`, known defect 11).

---

## 10. Anti-patterns

| Anti-pattern | What goes wrong | Where it is shown |
|---|---|---|
| A remote call with no timeout | one slow dependency exhausts threads, sockets and memory | `--unbounded-courier`, S04-05 part B |
| A timeout that only stops waiting | the dependency keeps working for nobody | MVC REST disconnect, S04-06 part 3 |
| A fixed timer at every hop | the layers sum to more than the client's patience | section 4.1 |
| A zero timeout meaning "none" | an expired budget becomes an infinite wait | `max(1, ...)` in `DeadlineBudget` |
| Offset pagination over changing data | duplicates and gaps | S04-03 with the interleaved append |
| Trusting a decoded cursor's encoding only | a "tampered" cursor that is actually valid | section 6.3 A4 |
| Retrying a POST with no idempotency key | the same scan stored twice | section 6.1 B3 |
| Disabling certificate verification "to make TLS work" | removes the whole point of TLS | section 6.3 A6; never do it |
| Reusing or retyping a proto field number | silent data corruption for old readers | section 7 |
| Renaming a JSON property | breaks every consumer that listed it | S04-11 `--mutate` |
| Putting the secret on a command line | visible to every local user through `ps` | `start.sh` environment only; `curl -K -` |
| Counting a cancel after a deadline | wrong conclusions about cancellation | section 6.3 A2 |
| Benchmarking with one run and claiming a winner | JIT, GC and clock noise decide | known defect 9; every timing here is REPORT ONLY |
| Letting an async API hide a blocking wait | you pay platform threads while believing you are async | section 5.1 caveat |
| Mixing health probes into the traffic counters | observing the service changes the numbers | `/lab/**` and `/actuator/**` are not counted |

---

## 11. Failure-mode cheat sheet

| Symptom | Likely cause | First check |
|---|---|---|
| `eta` answers 504 at about the budget | the courier is slower than the budget (as designed) | `courier.timeouts` in `/lab/stats`; `bash scripts/courier.sh stats` |
| `eta` answers 502 in a few ms | courier down or refused (connection refused is immediate), a non-200, or a body of the wrong shape | `bash scripts/health.sh`; `courier.unavailable`; `.run/logs/tracking.log` |
| `eta` returns only after seconds although `X-Deadline-Ms` is small | the unbounded baseline is on | `/lab/config` `courier.unbounded`; `runtime.unboundedCourier` in stats |
| tracking is slow while ETA calls are slow | the pool is exhausted by blocked ETA handlers | `requests.inFlight`, `requests.maxInFlight`; thread count; section 6.3 A5 |
| gRPC `CANCELLED` but `courier.cancelled` is 0 | the cancel came after the call already ended, or it was a deadline | section 6.3 A2 |
| simulator `aborted` stays 0 after a REST client abort | MVC does not propagate a disconnect (known defect 7) | S04-06 part 3 |
| 411 instead of the expected 4xx | no `Content-Length` (chunked client) | the filter runs before the controller |
| 401 instead of 400 or 415 | authorisation is checked first | section 6.2 I5 |
| 405 instead of 404 on MVC POST to an unknown path | the resource handler allows GET and HEAD only (17 section 8 item 17); reactive gives 404 | by design, documented |
| TLS client fails with `certificate verify failed` / curl exit 60 | the PEM was not passed, or it is from an older keystore (30-day validity, `--force` regenerates) | `bash scripts/tls-setup.sh`; compare fingerprints |
| `curl --http2` prints `1.1` | the connector did not offer `h2`, or curl lacks HTTP/2 | check C-05 and C-07 |
| `distinctRemotePorts` is lower than the number of requests in `h1-new` | the OS reused a source port | known defect 8 |
| `invalid_cursor` on a cursor you just received | it came from the other collection (history vs list), or it was edited | the prefix is `h1:` or `l1:` |
| startup refuses with a message naming `parcelpath.lab.unbounded-courier` | the lab flag is off | start with `--lab` |
| `courier_updates_disabled` (503) | no `PB_COURIER_TOKEN` in the JVM environment (not started by `start.sh`) | [07-CONFIGURATION.md](07-CONFIGURATION.md) |
| scenario exits 2 | a precondition is missing (no runtime, lab off, wrong mode) | the message above the exit; `bash scripts/start.sh --lab` |

---

## 12. What this week does not teach

- Real DNS, real network latency, packet loss or a congested link: everything is loopback.
- gRPC over TLS, mutual TLS, certificate rotation, revocation: not demonstrated (known defects 5 and 6); the TLS connector serves REST only.
- Streaming RPCs, gRPC reflection, load balancing of long-lived HTTP/2 connections, client-side retries and hedging.
- A database, durability, or concurrency across instances: state is in memory and a restart re-creates the fixture (known defect 1).
- Authentication of readers, per-courier identities and rate limiting (known defects 2 and 3).
- HTTP caching semantics beyond `Cache-Control: no-store`, conditional requests and ETags.
- A rigorous benchmark: `connbench`, `grpcbench` and `serbench` are simple timed loops, not JMH (known defect 9); no number here is a measurement.
- Production-grade WebSocket or server-sent events.

---

## 13. Revision summary

1. Tracking, history and list are CPU-only and in memory; only ETA phones the courier (20405).
2. Same results on REST and gRPC: one `TrackingService`, two thin adapters; `parity` compares all 100 parcels.
3. The deadline is a shrinking budget: courier timeout = `max(1, remaining - 50)` ms; the caller waits at most that plus 25 ms; the PREDICTED 504 arrives within budget plus 150 ms.
4. Timeout without cancellation leaks work: gRPC and WebFlux cancel, MVC REST does not (defect 7); after a deadline the call ends as a courier TIMEOUT, so `courier.cancelled` counts explicit cancels only.
5. An unbounded client turns a slow dependency into a thread, connection and memory exhaustion; Little's law says how many (L = lambda x W).
6. HTTP/2 multiplexes streams on one connection; TLS handshakes are costly and reuse amortises them; keep-alive here: 5 s idle, 100 requests per connection.
7. Protobuf is smaller mostly by schema and binary form (125 versus 320 bytes for one tracking answer, hand count); the speed gain is workload dependent and must be measured.
8. Platform, virtual and reactive change what WAITING costs, not what the dependency can deliver; the reactive client uses a dedicated pool of 512.
9. Keyset cursors are base64url of `h1:<seq>` and `l1:<id>`, validated by re-encoding; stable under appends; 45 events at limit 20 are pages of 20, 20, 5.
10. Events are idempotent by `eventId` under a per-parcel lock: 201, then 200 `replayed:true`, 409 `event_id_reused` for different content.
11. Order of checks on POST: body-size filter (411/413), token (503/401), id, media type, syntax, types, rules, transition.
12. Evolution is additive: new JSON properties at the end, new proto numbers; never rename or retype; consumer contracts catch the break (`--mutate`).
13. Responses are tolerant, requests are strict (known defect 12).
14. Secure defaults: loopback binding, lab off (404), token unset (503), unbounded baseline refused without lab, TLS refused without keystore, errors without internals.
15. Nothing here was executed: every number is PREDICTED, ILLUSTRATIVE, ASSUMPTION or UNVERIFIED.

---

## 14. Glossary

| Term | Meaning |
|---|---|
| ALPN | Application-Layer Protocol Negotiation: a TLS extension in which client and server agree on `h2` or `http/1.1` during the handshake |
| Budget | the time left for a request, shrinking as it crosses hops (`DeadlineBudget`) |
| Cancellation | telling an in-flight downstream call to stop and close its connection |
| Consumer-driven contract | a file listing only what one consumer depends on; the provider must keep passing it |
| Cursor | opaque bookmark of a keyset page: base64url of `h1:<seq>` or `l1:<id>` |
| Deadline | the point in time by which the whole request must finish; sent as `X-Deadline-Ms` or a gRPC deadline |
| h2c | HTTP/2 over cleartext TCP (no TLS) |
| HPACK | HTTP/2 header compression |
| Idempotent | repeating the call has the same effect as making it once (here: events by `eventId`) |
| Keep-alive | reusing one TCP connection for several HTTP/1.1 requests |
| Keyset pagination | paging by "after this key" rather than by offset |
| Little's law | L = lambda x W: items in a stage = arrival rate x time in the stage |
| Multiplexing | many independent streams on one connection (HTTP/2) |
| Protobuf | Protocol Buffers: schema-based binary serialisation |
| Reserve | the 50 ms kept back from the budget for answering (`Limits.RESERVE_MS`) |
| Tolerant reader | a reader that ignores fields it does not know |
| Unary call | a gRPC call with one request message and one reply message |
| Varint | variable-length integer encoding of Protobuf (7 bits per byte) |
| Virtual thread | a cheap JDK 21 thread scheduled by the JVM; blocking parks it instead of holding an operating-system thread |
| 499 | the pseudo status the WebFlux stats record for a request cancelled before a response (not an HTTP answer) |
