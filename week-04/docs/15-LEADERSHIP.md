# 15 - Technical Leadership (Week 04, ParcelPath)

Status: GENERATED / NOT EXECUTED. Nothing described here was run. Numbers are labelled PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION or UNVERIFIED. Measurement tables stay blank. This document never says that REST, gRPC, platform threads, virtual threads or WebFlux is faster: a performance claim is made only after a measurement, and none exists. The 35 known items (12 FIXED, 23 OPEN) are in [17-VERIFICATION.md](17-VERIFICATION.md) section 8 and are cited as "17 section 8 item N". The people and companies below are fictional.

Week 04 is the week of the contract: how two protocols, a deadline header, a cursor and an error model become promises that other teams build on. Leading here means making those promises deliberately, writing them down, checking them mechanically and keeping them for years. This file gives you the governance, the standards, the review templates and the dialogues. Related files: [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [08-RUNBOOK.md](08-RUNBOOK.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [adr/README.md](adr/README.md) and the decision matrix in [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md).

## 1. The cast and what each person needs

| Person (fictional) | Role | Needs from the tracking API | Fears | What you give them |
|---|---|---|---|---|
| Maya Okafor | Product manager, customer tracking page | Fast tracking, an ETA that is honest | A blank ETA box on launch day | A fallback behaviour (ETA unavailable, tracking still shown) and the words to explain it |
| Tomas Reyes | Mobile lead, consumes tracking and history | Stable fields, cursors that never break | A field renamed the week before a store release | Additive-only policy, contract tests, a deprecation calendar |
| Priya Raman | Partner integration manager | A clear contract for retail partners | A partner stuck on an old shape | Versioned URL, sunset process, usage numbers |
| Jonas Weber | Courier platform owner (the dependency) | Not to be hammered by retries | Retry storms against his scanners | Bounded concurrency, no retry without budget, a stats endpoint |
| Aisha Karim | SRE on call | Short runbook, honest dashboards | A 3 a.m. page without a first command | [08-RUNBOOK.md](08-RUNBOOK.md), stable error codes, `lab/stats` style counters |
| Daniel Osei | Security reviewer | Authentication on writes, no leaks, TLS | A stack trace in a response | Token on writes, uniform errors, TLS option, honest list of gaps |
| Lena Fischer | Finance partner | Cost of another protocol or runtime | Two stacks to run for one benefit | Cost lines per option, labelled ESTIMATE |
| Ravi Kulkarni | Junior engineer on your team | A reason behind every rule | Being told "because I said so" | The ADR text and a review checklist |

Every rule below answers one of these fears. If a rule answers none, delete it.

## 2. What the contract is (and what it is not)

The ParcelPath contract is five things. Anything else is an implementation detail that you may change without telling anyone.

| Part | Where it lives | Checked by | Owner |
|---|---|---|---|
| REST shapes, status codes, error codes | `../contracts/openapi-v1.yaml` (see also [../contracts/README.md](../contracts/README.md)) | Contract tool (consumer files), review | API owner (you) |
| gRPC messages and RPCs | The proto file in the `grpc-contract` module | `ProtoCompatibilityTest` (8 tests), review | API owner |
| Consumer expectations | `contracts/consumer-v1-tracking.json`, `consumer-v1-history.json` | `bash scripts/run-scenario.sh S04-11`, `ContractCheckerTest` (14 tests) | Each consumer team proposes, API owner merges |
| Behaviour rules: cursor meaning, idempotency by event id, transition rules, deadline header | ADR-006, ADR-008, ADR-014 in [adr/README.md](adr/README.md) | Scenarios S04-03, S04-04, S04-05, S04-06 | API owner |
| Operational promises: ports, timeouts, limits | [07-CONFIGURATION.md](07-CONFIGURATION.md) | Review and the runbook | Service owner |

Not part of the contract (say this out loud to consumers so nobody builds on it): the text of `message` in an error body (item 18), property order inside JSON, the exact value of `X-Request-Id` when the client sent none, the page size of a list when `limit` is absent beyond the documented default of 20, and anything under `/lab/` (it exists only when lab mode is on and is for study).

Two rules make the contract enforceable:

1. A rule that is not checked by a machine is a hope. Each row of the table above names the check. If you add a promise, add its check in the same change.
2. A contract that cannot fail is worthless. S04-11 runs the consumer files and then runs them again with `--mutate`, which renames the top-level `status` and must be detected (PREDICTED `mutation_detected=true`; verify on the Mac).

## 3. API contract governance

### 3.1 Roles

- API owner: decides what enters the contract, signs every change to the OpenAPI, the proto and the consumer files. One named person, one named deputy.
- Consumer representative: one per consuming team; may propose consumer-contract files and must be told about every deprecation.
- Reviewer: any engineer who did not write the change; checks it against the checklist of section 3.4.
- Release owner: confirms the contract checks ran in the build that is released.

### 3.2 The change process, in six steps

1. Proposal: a short note with the change, the motivation, the consumers affected, the classification (section 3.3) and the rollback plan.
2. Classification: additive, risky or breaking. Breaking changes follow the versioning policy of section 4 and need the API owner and at least one consumer representative.
3. Contract first: edit the OpenAPI or the proto, and the consumer file if a consumer starts depending on the new field.
4. Implementation behind the contract, with a test that proves the new behaviour.
5. Mechanical checks: contract tool on both runtimes, proto compatibility test, the scenarios that touch the area (S04-01 parity if a field changes, S04-02 if validation changes).
6. Release note listing every contract change in one line each, sent to the consumer representatives.

### 3.3 Classifying a change (ParcelPath examples)

| Change | Class | Why | What to do |
|---|---|---|---|
| Add `courierId` to the tracking response | Additive | Tolerant readers ignore it; the consumer files do not list it (that is why `courierId`, `estimatedDelivery` and `weightGrams` are v1.1 additions) | Document it, add to proto as field 8, no version bump |
| Add proto field 10 | Additive | New number, old readers keep it as an unknown field | Never reuse a number; reserve removed ones |
| Rename `status` to `state` | Breaking | A consumer reads `status` (S04-11 mutation proves the tool sees this) | New major version, not an edit |
| Change `eventCount` from integer to string | Breaking | Type change; consumer decoders fail | New field name or new version |
| Add the enum value `RETURNED` | Risky | Tolerant clients cope (proto reads it as UNRECOGNIZED, JSON clients may reject unknown strings) | Announce first, ship after consumers confirm |
| Lower `limit` maximum from 100 to 50 | Breaking | Clients that ask for 100 now get 400 `invalid_limit` | Treat as breaking, deprecation window |
| Raise `limit` maximum | Additive for responses, risky for load | More work per request | Capacity review ([19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md)) |
| Add a required request property to `POST /events` | Breaking | The strict reader rejects old bodies that lack it, and unknown properties are rejected as well (item 12) | New version or make it optional with a default |
| Add an optional request property | Breaking for old servers, additive for clients | Because the reader is strict, a client sending it to an older server gets 400 | Roll the server first, then the clients |
| Change the cursor encoding (`h1:` to `h2:`) | Additive if old cursors stay valid | Cursors are opaque but long-lived in client memory | Accept both prefixes for a window |
| Change the text of an error `message` | Not a contract change | Documented as not part of the contract (item 18) | Free to change |
| Add a new error code to an existing endpoint | Risky | Clients with an exhaustive switch fail | Announce; document the default branch rule |
| Change `Cache-Control: no-store` | Behavioural | Intermediaries may now cache tracking data | Treat as a security and correctness review item |

A short rule of thumb: never remove, never rename, never change a type, never tighten, never reuse a number. Everything else is additive, and a risky addition needs a conversation before release.

### 3.4 Review checklist for a contract change

1. Does the OpenAPI or proto change match the code (field names, nullability, status codes)?
2. Does it pass the consumer contract tool on the MVC runtime and on the reactive runtime? A difference between the runtimes is a defect, not a footnote.
3. Is every new error code in the uniform error model (ADR-007) and mapped on gRPC?
4. Does a new input have a bound (length, range, pattern) and a test for the boundary and for the value just outside it?
5. Does a new write path require the token, check size and media type before parsing, and avoid revealing state to an unauthenticated caller (the order of checks in item 33)?
6. Does a new list use a keyset cursor and a documented maximum page size?
7. Does the change preserve the same-result rule between REST and gRPC (S04-01)?
8. Is there a rollback that does not need the consumers to do anything?
9. Is the release note one line per contract change?

### 3.5 Who may break the contract

Nobody, silently. A deliberate break needs a new major version (section 4). The only exception is a security fix where leaving the old behaviour causes harm; then the API owner informs every consumer representative before the change and records the exception in an ADR.

## 4. Versioning policy

### 4.1 The rules

1. The major version is in the URL: `/api/v1`. A breaking change creates `/api/v2` beside it. The same applies to the proto package (`parcelpath.v1`, later `parcelpath.v2`).
2. Within a major version only additive changes ship. There are no minor version numbers in the URL; additions are described in the changelog with the label "v1.1", "v1.2" for communication only.
3. Fields are never reused. A removed proto field number and name are listed under `reserved`.
4. A deprecated field is marked in the OpenAPI (`deprecated: true`) and in the proto (`[deprecated = true]`), stays populated and stays tested until the sunset date.
5. A sunset date is at least 6 months after the announcement (ASSUMPTION for a partner API with slow release cycles; for internal consumers 3 months may be enough). A shorter window needs the consumers' written agreement.
6. Usage is measured per consumer before removal. Removal needs usage at zero or the sunset date passed and a last reminder at T-7 days.
7. Two majors run at the same time at most. A third major is not started until the oldest is removed.

### 4.2 Why URL versioning and not a header

URL versioning is visible in logs, in curl history and in a partner's firewall rules; a header version is invisible in all three and easy to forget. The costs are real: a new URL tree to document and route, and a consumer who must change an address, not just a header. A header or media-type version would suit a case where many versions must be selected per request; this API has one version and will keep that simplicity until a trigger from [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) is met. See ADR-012 in [adr/README.md](adr/README.md).

### 4.3 The strict request reader and versioning

The request side of `POST /events` rejects unknown properties (400 `invalid_request`, item 12). That choice finds typos in courier firmware and breaks the symmetry of additive evolution: adding a request property is not safe for older servers. Policy consequence: request evolution follows a fixed order, server first, then clients, and a new optional request property needs a release note to the courier platform owner a full release before the clients use it. If more than two request-side additions happen per quarter (ILLUSTRATIVE trigger), review the choice and consider ignoring and logging unknown properties instead.

### 4.4 Deprecation calendar template

| Date | Action | Owner | Evidence |
|---|---|---|---|
| T-180 | Announce the deprecation with the replacement and the sunset date | API owner | Mail archive, changelog |
| T-120 | First usage report to each consumer representative | API owner | Report per consumer |
| T-90 | Second notice to consumers still using it | API owner | Mail |
| T-30 | Third notice; confirm migration plans | Consumer representatives | Meeting note |
| T-7 | Last reminder; prepare the rollback switch | Release owner | Checklist |
| T0 | Remove or return 410 (decision recorded) | API owner | ADR update |

## 5. Deadline and timeout standards across teams

### 5.1 The standard (what every team agrees to)

1. Every caller sets a deadline. This API reads `X-Deadline-Ms` as a whole number from 1 to 5000, defaults to 1000 when absent and answers 400 `invalid_deadline` otherwise. gRPC callers use the native deadline with the same default of 1000 ms and cap of 5000 ms.
2. The budget shrinks at every hop. This service keeps back 50 ms for writing its own answer, so the dependency call gets `max(1, remaining - 50)` ms; the connection to the courier has its own 200 ms limit. The handler thread waits a further 25 ms beyond the courier timeout before giving up (`CourierClient.awaitEta`; UNVERIFIED detail, read the code before quoting it).
3. Timeouts are ordered: the outer caller's timeout is longer than the gateway's, which is longer than the service budget, which is longer than the dependency's timeout. If an outer timeout is shorter than an inner one, the outer caller gives up and the inner work continues for nothing.
4. Slow is 504, broken is 502. A timeout is `deadline_exceeded` (504); a refused connection, a non-2xx or a malformed answer from the dependency is `courier_unavailable` (502). Dashboards and alerts separate them.
5. No retry without a budget. A retry must fit in the remaining deadline, must apply only to idempotent calls (every GET here; `POST /events` is idempotent only by its `eventId`), must happen at one layer only, and must use jitter.
6. Cancellation propagates. gRPC does so natively and the reactive runtime does so too; the MVC REST path does not notice a departed client (item 7, OPEN). Until that is fixed the deadline bounds the waste.
7. A dependency call has a bound everywhere. The unbounded courier client exists only as a lab baseline behind `--lab --unbounded-courier`; startup refuses it without lab mode.

### 5.2 Standard timeout table to publish (ILLUSTRATIVE values, to be replaced by your own measurements)

| Layer | Setting | Value here | Rule |
|---|---|---|---|
| Browser or mobile app | Request timeout | ASSUMPTION 8 s | Longer than everything below |
| Gateway or load balancer | Idle and request timeout | ASSUMPTION 60 s idle, 6 s request | Idle longer than the service's keep-alive only if the proxy closes first (see section 5.4) |
| Service | Budget from `X-Deadline-Ms` | 1000 ms default, 5000 ms maximum | Never above the gateway request timeout |
| Courier call | `max(1, budget - 50)` | 950 ms at the default | Never above the service budget |
| Connect | Courier connect timeout | 200 ms | Short: a dead host should fail fast |
| Tomcat keep-alive | `keep-alive-timeout` | 5 s | Shorter than the proxy idle timeout if the service should close first |
| Tomcat connection | `connection-timeout` | 10 s | Bounds a silent client |

### 5.3 Worked example: choosing the budget of a new screen

Maya wants an "arrives in about N minutes" label on the tracking page. The page can wait 1.2 s for it before it feels broken (ASSUMPTION). The page calls the gateway, which calls this service.

1. The page timeout is 1.2 s, so the gateway request timeout must be at most 1.1 s and the header the gateway sends is `X-Deadline-Ms: 1000`.
2. The service gives the courier 950 ms and answers at about 1000 ms at worst.
3. If the courier is slower, the page gets a 504 and shows "ETA unavailable" with the tracking data (Maya's wording).
4. The courier's own typical latency is not known (UNVERIFIED); measure p99 before choosing 1000. If p99 is 700 ms, a 1000 ms budget would turn about 1 percent of calls into a fallback; decide whether Maya accepts that.

### 5.4 Idle timeouts across hops

A connection that one side considers open and the other has closed fails on the next request with a reset. Rule: the side that closes first must be the one that can retry safely. In practice the server keep-alive (5 s here) should be shorter than the idle timeout of the proxy in front of it, and the client pool's idle timeout shorter than the server's. Write the three numbers in a table before launch and review them whenever one changes. Day 3 of [16-DAILY-LESSONS.md](16-DAILY-LESSONS.md) practises the arithmetic.

### 5.5 Review questions for a team that wants a different number

1. Which user-visible behaviour does the new timeout protect?
2. What happens to the work in flight when the caller gives up?
3. What is the retry policy and does it fit inside the budget?
4. What is the p99 of the dependency and where does that number come from (a measurement date, a dashboard)?
5. Which outer timeout must change as a consequence?

## 6. Protocol choice reviews

The choice REST or gRPC is a decision with a template, not a preference. The decision matrix row is D-08 in [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md); the thread model is D-07.

### 6.1 The review template

| Question | REST and JSON | gRPC and Protobuf |
|---|---|---|
| Who are the consumers? | Browsers, partners, curl, any language | Services you control or partners who can generate stubs |
| Is browser access direct? | Yes | Not without a proxy layer |
| Is a typed schema enforced at build time? | Optional (OpenAPI, tests) | Yes, by the proto compiler |
| Deadlines and cancellation | By convention (`X-Deadline-Ms`) | Native |
| Streaming | Awkward | Native (not used here) |
| Debugging with curl | Easy | Needs a tool (`grpcurl` or the repository's helper) |
| Evolution rules | Social and tested | Mechanical (field numbers) plus tests |
| Payload size and CPU | UNVERIFIED for your payloads | UNVERIFIED for your payloads; Protobuf is expected to be smaller, which must be measured, see [11-PERFORMANCE.md](11-PERFORMANCE.md) |
| Operational tooling | Everywhere | Needs HTTP/2-aware proxies |
| Security surface | Known tools, easy to inspect | Fewer people can read the traffic; TLS is not enabled on the gRPC port in this lab (item 5) |

Never put a number in the cells marked UNVERIFIED before a measurement exists.

### 6.2 Decision record

Every protocol decision is written as an ADR with: context, options considered, decision, consequences, reversal trigger. ADR-003 (REST first) and ADR-004 (gRPC second) are the pair here. Reversal trigger example (ILLUSTRATIVE): "if more than half of consumers are internal services in languages with mature gRPC stubs and a measurement on real payloads shows a benefit worth the second contract to maintain, make gRPC primary".

### 6.3 Worked review: a partner asks for gRPC

Priya reports that a partner (fictional "Northwind Retail") wants gRPC "because it is faster". How you handle it:

1. Ask what the partner measured. If nothing, say that no result exists in this repository either, and offer the lab (`serbench`, `grpcbench`, `connbench`) as a shared way to measure on their payload.
2. Ask what the partner's platform supports: stubs, HTTP/2 through their proxies, TLS termination. gRPC through a middlebox that only understands HTTP/1.1 fails in ways that are hard to diagnose.
3. Offer what is already there: the gRPC port exists for `GetTracking`, `ListHistory` and `GetEta`, with the same results as REST (S04-01), but no TLS (item 5), so the answer today is "not for production traffic".
4. State the cost to maintain the second contract: two schemas kept in sync, two error mappings, two sets of tests (parity scenario), one more port in the runbook.
5. Decision: proceed only with a written plan for TLS, an owner for the proto file and a reversal trigger. Record it as an ADR amendment.

### 6.4 Anti-patterns to challenge in a review

- Choosing a protocol from a conference talk rather than a consumer need.
- Running both protocols with different business rules (the same-result rule prevents this; S04-01 proves it).
- Exposing the internal proto to the public without a versioned package.
- Treating "faster" as a property of the protocol instead of the workload, the network, the payload and the code.
- Adding a runtime (WebFlux) for the sake of the technology: the criteria are in ADR-015 and [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md).

## 7. Runbook ownership

### 7.1 Principles

1. Every alert has a runbook entry and every entry has an owner by role, with a named person on the rota. An entry with no owner is deleted or assigned within a week.
2. The first command is always in the entry. "Check the logs" is not a first command; `bash scripts/health.sh` and `curl http://127.0.0.1:20401/lab/stats?format=flat` style commands are (lab context; production would use the real dashboards).
3. The author of a change that adds a failure mode updates the runbook in the same change.
4. After every incident the runbook is reviewed in the retrospective; each entry carries the date of its last review.
5. Practice: each entry is exercised once per quarter in a game day (ESTIMATE of a sensible cadence).

### 7.2 Ownership table

| Failure mode | Symptom | Owner (role) | First command (lab form) | Where documented |
|---|---|---|---|---|
| Courier down | ETA answers 502 `courier_unavailable`; tracking and history unaffected | Service on-call, then the courier platform owner | `bash scripts/courier.sh status` | [08-RUNBOOK.md](08-RUNBOOK.md), S04-12 |
| ETA 504 spike | `deadline_exceeded` count rises | Service on-call | `bash scripts/courier.sh stats` and the `courier.timeouts` counter | [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), S04-05 |
| Thread exhaustion | Tracking slow while ETA is slow | Service on-call | `lab/stats` threads and `requests.maxInFlight` | [08-RUNBOOK.md](08-RUNBOOK.md), S04-10 |
| TLS certificate expiry | Clients fail with certificate errors | Security owner | `bash scripts/tls-setup.sh --force` then restart (lab) | [12-SECURITY.md](12-SECURITY.md), S04-08 |
| Contract break detected | Consumer pipeline red | API owner | `bash scripts/run-scenario.sh S04-11` | [17-VERIFICATION.md](17-VERIFICATION.md) |
| Lost courier events after restart | Missing scans | Service owner | Explain the in-memory design (item 1) and replay from the scanners | [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) |
| Connection errors from one client | Resets, refused connections | Network owner with the client team | Count connections (the distinct-port counter is only a proxy, item 8) | [08-RUNBOOK.md](08-RUNBOOK.md), S04-07 |

### 7.3 Escalation ladder (template)

1. On-call acknowledges within 5 minutes (ASSUMPTION) and posts "investigating" in the incident channel.
2. If the cause is a dependency, call the dependency's owner on their rota, not a general channel.
3. After 30 minutes without a mitigation, the incident lead is named; the on-call stops diagnosing alone.
4. Customer-facing wording is decided by the product owner; engineering supplies facts (section 12).
5. A written timeline starts at the first alert, not at the end.

### 7.4 Ownership boundaries that cause trouble

| Boundary | The trap | The rule |
|---|---|---|
| Courier simulator versus real courier service | A lab behaviour mistaken for a production fact | The simulator is a study tool; its delays and aborts are produced on request |
| Gateway versus service timeouts | Nobody owns the ordering | The API owner publishes the timeout table of section 5.2; changes need review from both sides |
| Consumer team versus API owner | A consumer builds on an undocumented field | Section 2 lists what is not part of the contract |
| Platform team versus feature team | TLS and certificates drift | One owner for certificates with a calendar entry |

## 8. Communicating trade-offs

### 8.1 A template that works

State, in this order: the decision, what it buys, what it costs, what you do not know, what would change your mind. Each cost has a number or the word UNVERIFIED. Each unknown has an owner and a date.

| Part | Example for the ETA fallback |
|---|---|
| Decision | When the courier is slow or down, ETA answers an error and the rest of the page keeps working |
| Buys | One slow dependency cannot take tracking down (PREDICTED from the design; S04-05 and S04-12 test it) |
| Costs | The page shows "ETA unavailable" for a while; no stale cached ETA is shown (nothing is cached here) |
| Unknown | How often the courier is slow in production (UNVERIFIED); who measures it, by when |
| Changes my mind | If more than 2 percent of ETA calls fall back for a week (ILLUSTRATIVE), add a cache with a time limit |

### 8.2 Dialogue with the product manager (deadline)

Maya: "Can we make the ETA wait up to 5 seconds so it nearly always shows?"
You: "We can. The cost is that the whole tracking page may feel stuck for 5 seconds when the courier is slow, and while we wait, we hold a server thread. With 200 threads and 3 seconds per call that is a ceiling near 67 ETA requests per second (ILLUSTRATIVE arithmetic from Little's law). I suggest 1 second and a fallback message. Which would you prefer for the launch: a fast page that sometimes lacks an ETA, or a complete page that sometimes takes 5 seconds?"
Maya: "Fast. But what does 'sometimes' mean?"
You: "We do not know yet. I will measure the courier's p99 for a week and report it. If it is above the budget more than 2 percent of the time we will discuss a cache."

### 8.3 Dialogue with a mobile lead (breaking change)

Tomas: "Can you rename `status` to `state`? It matches the other services."
You: "A rename breaks every installed app version, and old versions stay in use for months. I can add `state` next to `status`, keep both populated and mark `status` deprecated with a date. Your app switches in its next release; we remove `status` only when usage is zero. Would you accept that?"
Tomas: "Fine, but I need the date in writing."
You: "Release note plus the calendar of section 4.4, sent today."

### 8.4 Dialogue with security (the gRPC port)

Daniel: "gRPC is plaintext. Why is that acceptable?"
You: "It is not acceptable beyond the loopback lab. It is bound to 127.0.0.1 and exists to compare protocols (item 5, OPEN). Before any real traffic it needs TLS, authentication on the write-capable paths if any appear, and its own review. If you want it gone from the default build, I can disable it with a switch; the cost is that parity and gRPC deadline scenarios cannot run."
Daniel: "Add the TLS plan to the ADR as a precondition."
You: "Done; it becomes a gate in the release checklist."

### 8.5 Dialogue with a partner (sunset)

Priya: "Northwind says they cannot move off v1 for a year."
You: "I can keep v1 for the agreed period, no longer than the window we published. I can offer help: a migration guide and a sandbox on v2. If they cannot make the date, we need an agreement about who pays for keeping v1 running, because it blocks the third major version. Can you bring that to their account manager?"

### 8.6 Dialogue with SRE (alert design)

Aisha: "I need an alert for the ETA."
You: "Alert on user impact, not on a single counter: the ratio of 504 plus 502 over all ETA calls above 5 percent for 5 minutes (ILLUSTRATIVE thresholds). Page when both the ratio and the volume are high; ticket otherwise. Each alert links to the runbook entry of section 7.2, and the first command is already there."

### 8.7 Dialogue with finance (second runtime)

Lena: "What does the reactive runtime cost us?"
You: "Compute is the small part. The cost is a second code path to test and operate: 49 tests, a different error-text style (item 18), a different cancellation behaviour. I will give you a line by line estimate, all labelled ESTIMATE. Today there is no measurement showing it needs fewer machines, and I will not claim it; the lab measures it for our workload first."

### 8.8 Communicating uncertainty

Never write "it works". Write "the design predicts X; the check that would show it is Y; it has not been run" (the way every document in this week is written). When someone asks "is it safe?" answer with the list of what you checked and the list of what you did not, then your recommendation.

## 9. Delegation and work packages

Work packages for a three-person team over a sprint (ESTIMATES in person-days, ILLUSTRATIVE, never a commitment):

| Package | Output | Needs | Estimate | Done when |
|---|---|---|---|---|
| WP-1 Contract review | Updated OpenAPI and proto with a changelog entry | API owner | 1 to 2 | Contract tool and compatibility test green on both runtimes |
| WP-2 Deadline standard | Timeout table adopted by the gateway and the clients | API owner, gateway team, mobile lead | 2 to 3 | Table signed by each owner |
| WP-3 Protocol review | ADR amendment with decision and trigger | Architect | 1 | ADR merged |
| WP-4 Runbook | Entries for the seven failure modes of section 7.2 | SRE | 2 | A game day exercised three of them |
| WP-5 Measurements | Filled tables of [11-PERFORMANCE.md](11-PERFORMANCE.md) on real hardware | Engineer | 2 | Tables hold numbers with date, machine and JDK, or say "not run" |
| WP-6 Gap reduction | Fix for one OPEN item chosen by risk | Engineer | 2 to 5 | Item moves to FIXED with a test and a change to [17-VERIFICATION.md](17-VERIFICATION.md) |

Delegation rules:

1. Delegate the outcome and the check, not the steps. "The contract tool is green on both runtimes" is a clear outcome.
2. Give the context: the ADR, the checklist, the person who knows the history.
3. Agree the review point in advance, usually after the first failing test.
4. Keep the decision for yourself when it changes a contract; delegate the implementation.
5. Say thank you in public and give corrections in private.

RACI (R responsible, A accountable, C consulted, I informed):

| Activity | API owner | Engineer | Consumer rep | SRE | Security |
|---|---|---|---|---|---|
| Contract change | A | R | C | I | C |
| Version sunset | A | R | C | I | I |
| Timeout standard | A | C | C | R | C |
| Runbook entry | C | R | I | A | I |
| Certificate rotation | I | C | I | R | A |
| Incident communication | C | C | I | R | I |

## 10. Risk register for the contract

| ID | Risk | Likelihood | Impact | Mitigation | Trigger to escalate |
|---|---|---|---|---|---|
| R1 | A consumer depends on an undocumented field | Medium (ASSUMPTION) | Medium | Section 2 list; contract files per consumer | A consumer file proposes a field not in the OpenAPI |
| R2 | Retry storm against the courier | Medium | High | No retries in this service; standard of section 5.1 | Courier owner reports a rise in calls |
| R3 | Timeout ordering broken by a gateway change | Medium | High | Timeout table with owners | Any gateway timeout edit |
| R4 | In-memory state lost at restart (item 1) | Certain by design | Medium to high in production | Documented; replay from scanners; persistence plan in [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) | The system leaves the lab |
| R5 | gRPC exposed without TLS (item 5) | Low in the lab | High | Loopback bind; release gate | Any non-loopback bind request |
| R6 | MVC does not notice departed clients (item 7) | Certain | Medium | Deadline bounds waste; reactive and gRPC propagate | Load tests show waste above ESTIMATE |
| R7 | Measurements misread as proof (item 9) | High | Medium | Report-only labels; blank tables | A performance claim in a review without a table |
| R8 | Contract tool covers only listed consumers | Medium | Medium | Consumer onboarding checklist | A new consumer appears without a file |
| R9 | Documents drift from code | High over time | Medium | Counts and checks in [17-VERIFICATION.md](17-VERIFICATION.md) section 2 | Any count differs |
| R10 | A dependency version assumed in the build is wrong (UNVERIFIED versions) | Medium | Low to medium | First build on the Mac, correct the pom | Build failure |

## 11. Estimation for contract work

Estimates here are ranges with a label. A change that touches the contract has four parts: the contract edit (small), the code (varies), the checks (small if the tool exists) and the communication (never zero).

| Work | Optimistic | Likely | Pessimistic | Notes |
|---|---|---|---|---|
| Add an optional response field to both protocols | 0.5 day | 1 day | 2 days | Proto field, OpenAPI, parity scenario run |
| Add a new endpoint | 1 day | 2 days | 4 days | Validation, errors, tests, docs, contract file |
| Introduce `/api/v2` for one resource | 3 days | 5 days | 10 days | Routing, docs, usage metric, sunset plan |
| Add TLS to the gRPC port | 2 days | 4 days | 8 days | Certificates, client tools, scenario (item 5) |
| Persist events (a database) | 5 days | 10 days | 20 days | Unique key on event id, migration, tests ([21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md)) |

ILLUSTRATIVE ranges; replace them with your own team's history. Rules: never give one number; always list what is excluded (communication, migration of consumers); re-estimate when a spike answers an unknown.

## 12. Code review for contract and deadline changes

### 12.1 Checklist

1. Is any public name, type or status code changed or removed?
2. Does every new input have bounds and a rejecting test?
3. Does every call out of the process have a timeout derived from the budget?
4. Is any retry present, and does it fit in the budget?
5. Is any exception text or class name able to reach a response body?
6. Does the new code run on a virtual thread or an event loop, and does it block where it must not?
7. Is a counter added for each new failure path, so the runbook can name the first command?
8. Are there tests for the success path, the boundary and the hostile case?

### 12.2 Exercises (find the defect in each fragment; the answers follow)

Fragment A (a timeout that ignores the budget):

```java
// Fragment A
HttpRequest req = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(3)).build();
```

Fragment B (a retry with no limit):

```java
// Fragment B
for (int attempt = 0; ; attempt++) {
    try { return client.send(req, BodyHandlers.ofString()); }
    catch (IOException e) { Thread.sleep(100); }
}
```

Fragment C (an error that leaks):

```java
// Fragment C
return ResponseEntity.status(500).body(Map.of("error", e.toString()));
```

Fragment D (a cursor that is a page number):

```java
// Fragment D
int offset = Integer.parseInt(request.getParameter("page")) * limit;
```

Fragment E (a rename in a response record):

```java
// Fragment E
record TrackingView(String parcelId, String state, int eventCount) { }   // was: String status
```

Answers:

- A: the 3 s timeout ignores the caller's budget; with `X-Deadline-Ms: 500` the call outlives the request. The timeout must be `max(1, remaining - 50)`.
- B: no attempt limit, no budget, no jitter, and the retry applies to a call that may not be idempotent; this builds a retry storm. Use at most one retry inside the remaining budget, with jitter, only for idempotent calls.
- C: `e.toString()` can leak a class name or a message with internal detail. The uniform model returns a stable code and a fixed message, and logs the exception with the request id.
- D: offset paging skips or repeats rows when data is appended or inserted; it also costs more at depth. Use a keyset cursor (ADR-006).
- E: a rename is a breaking change for every consumer that reads `status`; add `state` and keep `status` populated until the sunset. S04-11 would detect the missing key.

## 13. Incident communication

### 13.1 Structure of a status message

1. What users see, in their words.
2. Since when (UTC time).
3. What is affected and what is not.
4. What we are doing and the next update time.
5. No cause until it is known, and never a guess presented as fact.

### 13.2 Example for a courier outage (fictional)

"14:05 UTC: Delivery time estimates are not showing. Tracking and parcel history work normally. We are working with our courier systems team. Next update at 14:35 UTC."

### 13.3 Example internal update

"14:10 UTC: ETA calls return 502 `courier_unavailable` (about 100 percent of ETA calls, ILLUSTRATIVE). Tracking 200s unaffected. Courier simulator or service refusing connections. No application restart needed after the dependency returns (S04-12 shows recovery without restart in the lab). Next step: courier owner checks the scanner gateway. Next update 14:40."

### 13.4 After the incident

Write the retrospective within five working days: timeline, impact, causes (several), what worked, what did not, actions with owners and dates. Update the runbook entry and, if the contract was involved, the contract checklist. [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) has the format and worked examples.

## 14. Mentoring prompts

Use these in one-to-one sessions with engineers on the team; ask, then listen.

1. A consumer asks you to add a field for them only. How do you decide whether it belongs in the contract?
2. You see a timeout of 30 seconds in a pull request. Which three questions do you ask?
3. Explain to a new colleague why `PP-000000` returns 404 and `PP-12` returns 400.
4. When would you accept a retry in this service, and when would you refuse it?
5. How would you show a skeptical colleague that gRPC is or is not worth a second contract, without quoting anyone's benchmark?
6. A test passes only when run alone. What do you suspect first, and why? (Hint: shared in-memory state; the lab reset and the isolated fixtures exist for this reason.)
7. Which of the 23 OPEN items would you fix first and what is the evidence behind your order?
8. What is the difference between "not run" and "failed"? Why does this repository keep the two apart?
9. Write the first three lines of the incident message for a 504 spike.
10. What question would you ask the courier owner before raising the ETA budget to 3 seconds?

Coaching notes: praise the habit of writing a prediction before a measurement; question any sentence that has a number and no label; never accept "it should work" without the check that proves it.

## 15. Team working agreement (template)

1. Contract changes follow section 3.2; no exceptions without the API owner.
2. Every PR that changes behaviour states which scenario or test proves it and whether it ran.
3. Numbers in documents carry a label: PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION, UNVERIFIED or MEASURED with date and machine.
4. A defect found but not fixed is added to the known-items list with a number and status (OPEN or FIXED); a fixed item stays listed.
5. No secrets in code, logs, tests or examples; tokens and passwords are generated per run and never printed.
6. Retrospectives are blameless and produce actions with owners and dates.
7. The runbook is part of the definition of done for any change that adds a failure mode.
8. A review that finds a problem says what is wrong, why it matters and one way to fix it.
9. Two people understand every contract file and every timeout setting; the second person is named.

## 16. How to use this file in the week

- Day 4 of [16-DAILY-LESSONS.md](16-DAILY-LESSONS.md) uses sections 5 and 12 (deadlines, the review exercises).
- Day 6 uses sections 3, 4 and 8 (contract evolution and communicating the honest gaps) and the five-minute defence template with [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md).
- The questions in [13-QUESTIONS.md](13-QUESTIONS.md) on API evolution and resilience map to sections 3 to 5; the cloud equivalents of the gateway and service-mesh points are in [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md).
- A five-minute defence has five parts: the decision, the best alternative, the evidence, the cost and the reversal trigger. Time yourself; read it aloud; replace every unlabelled number.

### One-line defences (practice aloud)

| Decision | One-line defence | Reversal trigger (ILLUSTRATIVE) |
|---|---|---|
| REST primary, gRPC second (ADR-003, ADR-004) | Every consumer can call REST today; gRPC adds typed deadlines for internal use | Most consumers are internal and a measurement on real payloads justifies it |
| Additive-only evolution with contract tests (ADR-012) | Old clients keep working and a machine checks it | More than two request-side additions per quarter, or a need for removal |
| Deadline header with a budget (ADR-008) | A caller states how long it can wait and every hop respects it | A gateway standard replaces the header |
| Keyset cursors (ADR-006) | Stable pages while data is appended | A consumer needs random page access that justifies a different design |
| No retries in the service (ADR-008, retries deferred) | Retries multiply load on a failing dependency | A retry budget mechanism is added at one layer |
| Idempotent events by id (ADR-014) | Scanners on bad networks send duplicates | A durable store takes over deduplication |
| Local TLS with a self-signed keystore (ADR-011) | Practise verification honestly without external services | Real certificates from a managed authority |

Each of these is a promise that you will either keep or renegotiate in public. That is what leading a contract means.
