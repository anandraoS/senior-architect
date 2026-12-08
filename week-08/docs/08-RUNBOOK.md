# 08 - Runbook (Week 08, CoinLedger event-sourced loyalty wallet)

Status: GENERATED / NOT EXECUTED. This runbook was written from the scripts, the controllers and the services as they are in the repository; none of the commands was run and every output shown is PREDICTED (read from the code, never observed). Commands that depend on macOS, Maven resolution, Docker, the PostgreSQL driver or Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3 behaviour are to be verified on the Mac. No password, no password-looking example and no connection string with a password appears here: `CL_DB_PASSWORD` and `CL_DB_ADMIN_PASSWORD` are named, never given a value, and the scripts never put one on a command line.

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [02 Setup](02-SETUP.md) | [07 Configuration](07-CONFIGURATION.md) | [09 Scenarios](09-SCENARIOS.md) | [10 Testing](10-TESTING.md) | [12 Security](12-SECURITY.md) | [17 Verification](17-VERIFICATION.md) | [20 Incidents and RCA](20-INCIDENTS-AND-RCA.md) | [ADR-006](adr/ADR-006-pull-based-projector-with-checkpoint.md) | [ADR-008](adr/ADR-008-projection-rebuild-and-reconciliation.md) | [ADR-009](adr/ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md) | [ADR-014](adr/ADR-014-lab-guard-host-header-and-custom-header.md)

All commands run from `week-08` unless noted (the folder name above it contains a space: quote it when you `cd`). "Lab mode" means the app was started with `--lab`.

## 1. Bootstrap and start order

| Step | Command | PREDICTED result |
|---|---|---|
| 1 | `bash scripts/build.sh all` | two artefact lines, `build complete: eventsourced crud` |
| 2 | `bash scripts/start.sh --app eventsourced --lab` | `started app=eventsourced storage=memory lab=true url=http://127.0.0.1:20801` |
| 3 | `bash scripts/start.sh --app crud --lab` | `started app=crud storage=memory lab=true url=http://127.0.0.1:20802` |
| 4 | `bash scripts/health.sh` | two lines `status=UP`, then `HEALTHY`, exit 0 |

The two apps are independent: start either alone, in any order. `start.sh` refuses a second instance of the same app (a live pid file) and a port held by a foreign process; it does not stop anything (stop first, section 5). Options that change the event-sourced app, all optional:

```bash
bash scripts/start.sh --app eventsourced --lab --projection manual          # nothing projects until POST /lab/projection/step
bash scripts/start.sh --app eventsourced --lab --snapshot-every 3           # a snapshot at versions 3, 6, 9 ... (0 turns them off)
bash scripts/start.sh --app eventsourced --lab --heap 512m                  # -Xmx512m for this start only
```

### 1.1 With PostgreSQL (the database lab)

Start the database first, then the app in storage mode `jdbc`; stop in the reverse order.

| Step | Command | PREDICTED result |
|---|---|---|
| 1 | `bash scripts/db-up.sh` | the passwords are generated on the first run (`generated db-password (mode 600; never printed)`), the container becomes healthy, the login check passes: `database ready: 127.0.0.1:20805 database coinledger (container coinledger-w08-db, role coinledger_app, schema coinledger; secrets in .run/, never printed)` |
| 2 | `bash scripts/start.sh --app eventsourced --storage jdbc --lab` | `started app=eventsourced storage=jdbc lab=true url=http://127.0.0.1:20801`; the app creates its tables from the idempotent `coinledger-schema.sql` on startup |
| 3 | `curl -s http://127.0.0.1:20801/lab/info` | `"storage":"jdbc"` (see section 3 for the exact request) |
| 4 | use the app (sections 3, 7 and 9) | |
| 5 | `bash scripts/stop.sh eventsourced` | the app stops; the data stays in the database |
| 6 | `bash scripts/db-down.sh` | the container is removed, the volume `coinledger-w08-pgdata` is kept |

`start.sh --storage jdbc` exits 1 BEFORE building or starting when `.run/db-password` is missing, has an unexpected format, or port 20805 does not answer (exact texts: [07 Configuration](07-CONFIGURATION.md) section 5.2). The CRUD baseline never uses the database.

## 2. Readiness and health

`bash scripts/health.sh [eventsourced|crud|all]` prints one line per app and a verdict:

```text
app=eventsourced port=20801 status=UP storage=memory lab=true
app=crud port=20802 status=UP storage=memory lab=true
HEALTHY
```

Exit 0 means every STARTED app (one with a pid file or a live process) answered `{"status":"UP"}`; 1 means a started app does not (`UNHEALTHY: N started app(s) do not answer UP (logs: .run/<app>.log)`); 2 means nothing selected is running. An app that is not started shows `status=DOWN storage=none lab=none` and does not count against the verdict unless all are down (then exit 2).

Directly: `curl -s http://127.0.0.1:20801/actuator/health` answers `{"status":"UP"}` with nothing else (no details, only `health` is exposed).

IMPORTANT, health does NOT cover the database: the event-sourced app sets `management.health.db.enabled=false`, so `/actuator/health` stays UP when PostgreSQL is stopped or unreachable (PREDICTED; verify on the Mac). In jdbc mode "healthy" means "the JVM and the web layer answer", not "writes work". The three honest end-to-end readiness probes are: `GET /api/v1/members` (it reads the event store; a dead database answers 500 `internal_error`), `GET /lab/projection/status` (reads the checkpoint and the head position), and a lab-mode `GET /lab/info`. `start.sh` itself waits for the health endpoint for at most 60 seconds, and in jdbc mode the pool is created at startup, so an unreachable database is expected to fail the start with the last 30 log lines (verify on the Mac, C-03).

## 3. Sample requests (the story)

The story of the lab: member `M1` earns 100 (command `c-0001`), then redeems 30 (command `c-0002`). All requests go to `127.0.0.1`; a command body needs `Content-Type: application/json` or the answer is 415 `unsupported_media_type`.

```bash
# 1. earn 100
curl -s -i -X POST http://127.0.0.1:20801/api/v1/members/M1/earn -H 'Content-Type: application/json' -d '{"commandId":"c-0001","points":100}'
# 2. redeem 30
curl -s -i -X POST http://127.0.0.1:20801/api/v1/members/M1/redeem -H 'Content-Type: application/json' -d '{"commandId":"c-0002","points":30}'
# 3. the strongly consistent balance (snapshot plus tail events, never the read model)
curl -s http://127.0.0.1:20801/api/v1/members/M1/wallet
# 4. the eventually consistent balance and history (the read model, with the stale flag)
curl -s http://127.0.0.1:20801/api/v1/members/M1/balance
curl -s http://127.0.0.1:20801/api/v1/members/M1/history
# 5. time travel: the wallet as of version 1 (event-sourced app only)
curl -s "http://127.0.0.1:20801/api/v1/members/M1/wallet?asOfVersion=1"
curl -s http://127.0.0.1:20801/api/v1/members
```

PREDICTED answers (field order is the order shown; `recordedAt` is the clock of the machine, a UTC ISO-8601 string with `Z` and whole seconds):

| Request | PREDICTED answer |
|---|---|
| earn | `201` `{"memberId":"M1","eventId":"EV-000001","version":1,"type":"PointsEarned","points":100,"balance":100}` |
| redeem | `201` `{"memberId":"M1","eventId":"EV-000002","version":2,"type":"PointsRedeemed","points":30,"balance":70}` |
| wallet | `200` `{"memberId":"M1","balance":70,"version":2}` |
| balance (after the projector caught up) | `200` `{"memberId":"M1","balance":70,"asOfVersion":2,"headVersion":2,"stale":false}`; immediately after a write it may be `{"memberId":"M1","balance":100,"asOfVersion":1,"headVersion":2,"stale":true}` or even balance 0, `asOfVersion` 0, `stale` true: that is the CQRS contract, not a bug (poll until `stale` is false) |
| history | `200` `{"memberId":"M1","asOfVersion":2,"headVersion":2,"stale":false,"entries":[{"version":1,"eventId":"EV-000001","type":"PointsEarned","points":100,"reason":"UNSPECIFIED","recordedAt":"<UTC time>","balanceAfter":100},{"version":2,"eventId":"EV-000002","type":"PointsRedeemed","points":30,"reason":"UNSPECIFIED","recordedAt":"<UTC time>","balanceAfter":70}]}` |
| wallet as of version 1 | `200` `{"memberId":"M1","balance":100,"version":1}` (the CRUD baseline answers `501` `not_supported`) |
| members | `200` `{"members":["M1"]}` |
| the same earn sent again (same `commandId`, same points) | `200` with the SAME body as the first answer and the header `Idempotent-Replay: true`; nothing is appended (the CRUD baseline earns twice: balance 200, no header) |
| the same `commandId` with other points | `409` `{"status":409,"error":"command_conflict","message":"..."}` |
| `expectedVersion` that is not the current version, for example `{"commandId":"c-0003","points":10,"expectedVersion":5}` on a stream at version 2 | `409` `version_conflict` (the message names the current version); the right value `2` succeeds |

Error bodies always have exactly the three fields `status`, `error`, `message`, in that order. The order of checks for a command is: media type 415, JSON shape 400 `invalid_request`, points outside 1..1000000 422 `invalid_points`, redeem for a member without events 404 `member_not_found`, command replay (200) or `command_conflict` (409), `expectedVersion` mismatch 409 `version_conflict`, a redeem above the balance 422 `insufficient_points`. Without `expectedVersion` the event-sourced app re-reads and re-decides up to 3 attempts IN TOTAL when the store reports a concurrent append; with it, no retry happens and the conflict goes back to the client.

Wait for the read model in a script instead of sleeping blindly: poll `GET /balance` until `asOfVersion` reaches the version you wrote and `stale` is `false`, at most five seconds (`await_projection APP MEMBER VERSION` in `lib.sh` does this: 50 polls, 0.1 s apart).

## 4. Logs

| Log | Where | Contents |
|---|---|---|
| application log | `.run/eventsourced.log`, `.run/crud.log` (truncated at each start of that app) | Spring Boot startup, the stack of a `StartupChecks` refusal, unexpected exceptions with details (the client only sees 500 `internal_error`, the details go here; `ApiExceptionHandler` logs them) |
| scenario output | `.run/results/<ID>-<timestamp>.txt` and `.run/results/last-<ID>.txt` | PASS and FAIL lines and the final `scenario_result=...` line |
| test output | `.run/results/test-<app>-<timestamp>.txt` and `apps/<name>/target/surefire-reports/` | Maven output and the surefire reports |
| database log | `docker logs coinledger-w08-db` | PostgreSQL server log; the init script switches statement logging off for the session that sets the role's password, so it should not contain the password (verify on the Mac before you share any of it) |

```bash
tail -n 50 .run/eventsourced.log           # the last lines
tail -f .run/eventsourced.log              # follow (Ctrl-C to stop following; the app keeps running)
```

The projector worker does NOT log: a failing pass is counted inside the worker and swallowed, the loop keeps polling (17 section 8 item 20). A stuck projector therefore leaves NO line in the log until you provoke the failure by hand with `POST /lab/projection/step` (section 9.1). No request is logged by default, no secret is logged by the code (the properties record hides the password), and the JDBC URL contains none.

## 5. Stop, reset and what resets what

| Action | Command | Effect |
|---|---|---|
| Stop one or both apps | `bash scripts/stop.sh [eventsourced\|crud\|all]` | SIGTERM, up to 10 s of graceful shutdown (the projection worker is interrupted and joined for at most 2 s), then SIGKILL of that pid tree only; removes `.pid`, `.storage`, `.lab`; logs stay; idempotent; the database container is untouched |
| Reset the lab state of running apps | `bash scripts/reset.sh [eventsourced\|crud\|all]` | `POST /lab/reset` with the lab header; prints `app=<n> reset=ok`, `reset=skipped (not running)` or `reset=failed http=<code>`; needs `--lab` |
| Reset by hand | `curl -s -X POST -H 'X-CoinLedger-Lab: 1' http://127.0.0.1:20801/lab/reset` | `200` `{"status":"reset"}` |
| Stop the database, keep the data | `bash scripts/db-down.sh` | the container and its network are removed, the volume and the two password files stay |
| Stop the database and delete its data | `bash scripts/db-down.sh --volumes` | also removes the volume `coinledger-w08-pgdata`: all events of the lab are gone; the next `db-up.sh` runs the init script again |

What `POST /lab/reset` clears in the event-sourced app: the events (the global position restarts at 1, so the next event is `EV-000001` again; in jdbc mode the tables are truncated and the sequence restarted), the snapshots, the read model, the checkpoint, the projector counters, the held events and the snapshot failure counter; and the paused flag is false afterwards. It runs inside ONE projector critical section: the worker is paused first (with a bounded wait of at most 2 s for a running pass), the stores are cleared while the projector lock is held, then the worker resumes. It does NOT block concurrent commands: a command racing a reset may land on either side of it, so stop your load first (17 section 8 item 21). In the CRUD baseline it clears every member and restarts the `TX-` counter. Reset never touches a file, another app or a container.

A reset is explicit and opt-in; scenarios call it themselves (`lab_reset`). It is the right tool between experiments and the WRONG tool when you want evidence: it destroys the very events a diagnosis needs (section 11).

## 6. The database: `db-up.sh` and `db-down.sh` in practice

| Situation | What to do |
|---|---|
| first use | `bash scripts/db-up.sh` (generates the two password files, pulls `postgres:16`, runs the init script, proves the login) |
| container stopped, data wanted | `bash scripts/db-up.sh` again: idempotent, reuses the files and the volume |
| `db-up.sh` says the port is in use | something else holds 127.0.0.1:20805 (for example your own PostgreSQL): stop THAT program; the scripts never stop a foreign process |
| `db-up.sh` says the role could not log in or the schema is missing | stale volume with other passwords or a failed first start: `docker logs coinledger-w08-db` (check for secrets before sharing), then `bash scripts/db-down.sh --volumes` and `bash scripts/db-up.sh` |
| clean database wanted, same passwords | `bash scripts/reset.sh eventsourced` while the app runs in jdbc mode (truncates the tables), or `db-down.sh --volumes` then `db-up.sh` |
| new passwords wanted | `bash scripts/db-down.sh --volumes`, `rm -f .run/db-password .run/db-admin-password`, `bash scripts/db-up.sh` |
| app running while the database goes away | the app stays "healthy" (section 2) and every command or query that touches the store answers 500 `internal_error`; restart the database with `db-up.sh` and, if the pool does not recover by itself, restart the app (UNVERIFIED, C-15) |

Look into the database only through the container (no `psql` is needed on the Mac), and without typing a password: the client inside the container uses the environment that Compose gave it. For example the tables of the schema (PREDICTED output: `events`, `snapshots`, `wallet_view`, `history_view`, `projector_checkpoint`, plus the sequence):

```bash
# working directory: week-08. Read-only. Runs psql INSIDE the container against the compose service 'db'; PGPASSWORD is set inside the container from its own environment.
printf '%s\n' "SELECT table_name FROM information_schema.tables WHERE table_schema = 'coinledger' ORDER BY 1;" \
  | docker exec -i coinledger-w08-db sh -c 'PGPASSWORD="$CL_DB_PASSWORD" psql -h db -U coinledger_app -d coinledger -At -v ON_ERROR_STOP=1 -f -'
```

Verify on the Mac: `-h db` is the Compose service name and is what `db-up.sh` itself uses so that `pg_hba` asks for the password; if it does not resolve from `docker exec`, try `-h 127.0.0.1` (then `pg_hba` may not ask for the password: an expected difference, not a defect). Never write rows by hand: an event inserted behind the application's back breaks the aggregate version and the projector's assumptions.

## 7. The lab endpoints and their exact guard rules

### 7.1 Decision order (the order is part of the contract; `LabGuard.check`, run by `LabGuardFilter` before any controller)

| # | Check | Answer when it fails |
|---|---|---|
| 1 | Is the request path `/lab/**`? The test normalises path parameters (`;x=y`), percent-encoding, repeated slashes, dot segments and letter case, and an undecodable URI counts as a lab path, so a disguised path cannot slip past | not a lab path: the guard does not apply |
| 2 | Is `coinledger.lab.enabled` true? | `404` `not_found` for EVERY method and EVERY `/lab/**` path (also unknown ones and the hostile-Host case), BEFORE the Host check, so a probe cannot tell whether a lab exists |
| 3 | Is the `Host` header exactly `127.0.0.1:<port>` or (case-insensitively) `localhost:<port>`, with `<port>` the port of the connection (not a value from a header)? | `403` `forbidden_host` |
| 4 | For a POST: is the header `X-CoinLedger-Lab` present with the value `1`? | `400` `lab_header_required` |

A GET passes after step 3; a POST needs steps 3 and 4. POST bodies are empty: every parameter is a query parameter. Member ids must match `^M[0-9]{1,6}$` and event ids `^EV-[0-9]{6}$`, else `400` `invalid_request`. A wrong method on a lab path answers `405` `method_not_allowed`; an unknown path (flag on, guard passed) `404` `not_found`. There is no CORS configuration anywhere: a browser page on another origin cannot send the custom header without a preflight, and no endpoint answers a preflight (an `OPTIONS` carries no `Access-Control-Allow-*` header). This is a browser-attack speed bump (DNS rebinding, cross-origin POST), NOT authentication: any local process that sends the right Host and header is accepted (17 section 8 item 5, [12 Security](12-SECURITY.md), [ADR-014](adr/ADR-014-lab-guard-host-header-and-custom-header.md)).

In the commands below, `LAB` stands for `http://127.0.0.1:20801/lab`, and every POST carries the header `-H 'X-CoinLedger-Lab: 1'` (written `-X POST -H 'X-CoinLedger-Lab: 1'`). The `lib.sh` helper `api APP POST /lab/...` adds the header by itself.

### 7.2 Endpoint reference, event-sourced app (port 20801)

| Method and path | Parameters | PREDICTED success | Failures |
|---|---|---|---|
| `POST /lab/reset` | none | `200` `{"status":"reset"}` (section 5) | |
| `GET /lab/info` | none | `200` `{"application":"eventsourced","storage":"memory\|jdbc","projectionMode":"auto\|manual","projectionPaused":false,"snapshotEvery":5,"schemaVersion":2,"labEnabled":true}` | |
| `GET /lab/events` | optional `member` | `200` `{"events":[{"position","eventId","memberId","version","type","schemaVersion","commandId","recordedAt","payload":{...}}]}` oldest first, at most the last 1000; `payload` is the RAW stored JSON (a legacy row keeps `schemaVersion` 1 and its old field names) | 400 `invalid_request` (bad member) |
| `POST /lab/append-legacy` | `member`, `type` (`PointsEarned` or `PointsRedeemed`), `amount` 1..1000000 | `201` `{"eventId","version","schemaVersion":1}`: a schema v1 event at the member's next version through the normal append path (its commandId is `legacy-` plus the head position plus one) | 400 `invalid_request` (member, type, amount not an integer); 422 `invalid_points`; 422 `insufficient_points` (a legacy redeem above the balance is refused too) |
| `POST /lab/projection/pause` | none | `200` `{"paused":true}`: waits (at most 2 s) for a running pass, then no pass starts; the read model becomes visibly stale | |
| `POST /lab/projection/resume` | none | `200` `{"paused":false}` | |
| `POST /lab/projection/step` | optional `max` 1..1000 (default 1000) | `200` `{"applied":n,"heldOutOfOrder":m,"duplicatesIgnored":d,"checkpoint":p,"headPosition":h}`: one projector pass NOW, under the projector lock, in every mode, also while paused; the numbers are for this pass only | 400 `invalid_request` (`max` not 1..1000); an exception of the pass reaches the client as 500 `internal_error` and the log (section 9.1) |
| `GET /lab/projection/status` | none | `200` `{"mode","paused","checkpoint","headPosition","lagEvents","applied","duplicatesIgnored","outOfOrderHeld","heldNow","rebuilds"}` (counters since the last reset or start; `lagEvents` is `headPosition - checkpoint`, never below 0) | |
| `POST /lab/projection/inject` | `eventId` (`EV-000003`) | `200` `{"eventId","outcome":"APPLIED\|DUPLICATE_IGNORED\|HELD_OUT_OF_ORDER"}`: delivers that stored event to the projector directly, ignoring the checkpoint order; does NOT move the checkpoint | 400 `invalid_request`; 404 `event_not_found` |
| `POST /lab/projection/rebuild` | none | `200` `{"replayed":N,"members":M}`: under the projector lock clears the read model, the checkpoint and the held events, then replays the whole store in position order in batches of `coinledger.projection.batch`; counts as one rebuild | |
| `POST /lab/projection/corrupt` | `member`, `balance` (a signed integer of at most 18 digits) | `200` `{"memberId","balance"}`: overwrites the balance of the member's read-model wallet row (history untouched) | 400 `invalid_request`; 404 `member_not_found` (no wallet row yet) |
| `GET /lab/snapshot` | `member` | `200` `{"memberId","version","balance"}` | 400; 404 `snapshot_not_found` |
| `POST /lab/snapshot/take` | `member` | `200` the snapshot taken now at the current version, built from a FULL replay (so it replaces a corrupted one with a correct one) | 400; 404 `member_not_found` (no events) |
| `POST /lab/snapshot/corrupt` | `member`, `balance` | `200` the corrupted snapshot (version kept, balance replaced) | 400; 404 `snapshot_not_found` |
| `POST /lab/snapshot/delete` | `member` (an id or the word `all`) | `200` `{"deleted":n}` | 400 |
| `GET /lab/reconcile` | none | `200` `{"consistent":true,"members":[{"memberId","headVersion","replayBalance","projectionVersion","projectionBalance","lagging":false,"snapshotVersion":null,"snapshotBalance":null,"ok":true,"problems":[]}]}` ordered by member; `replayBalance` always comes from a FULL replay of the stream, never through a snapshot | |

How to read a reconcile row: `ok` false and a text in `problems` for any of: the projection is at the head version but its balance differs from `replayBalance`; the projection's history rows do not add up to its balance; the snapshot's balance differs from the replay balance AT the snapshot's version; the snapshot's version is above `headVersion`. A projection merely BEHIND the head is `lagging` true and is NOT a problem. `consistent` is true when every member is `ok`. The call replays every stream in full: O(total events), fine for a lab, wrong for load (17 section 8 item 13).

### 7.3 Endpoint reference, CRUD baseline (port 20802)

| Method and path | Parameters | PREDICTED success | Failures |
|---|---|---|---|
| `POST /lab/reset` | none | `200` `{"status":"reset"}`: every member cleared, the `TX-` counter restarts | |
| `GET /lab/info` | none | `200` `{"application":"crud","storage":"memory","projectionMode":"none","projectionPaused":false,"snapshotEvery":0,"schemaVersion":0,"labEnabled":true}` | |
| `POST /lab/edit-transaction` | `member`, `version`, `points` | `200` `{"memberId","version","points"}`: rewrites the points of that history row WITHOUT touching the balance (what "fix it in the database" does in a CRUD ledger) | 404 `member_not_found`; 404 `version_not_found`; 422 `invalid_points` |
| `GET /lab/consistency` | none | `200` `{"consistent":true,"violations":[]}`; a violation is added for a member whose balance differs from the signed sum of its history rows (this exposes the edit) | |

Every other `/lab/**` path on the baseline answers `404` `not_found`. The baseline has no projector, no snapshots, no events and no time travel.

### 7.4 What to use when

| You want to | Use |
|---|---|
| start an experiment from an empty world | `POST /lab/reset` (or `bash scripts/reset.sh`) |
| see what is really stored, including old schema versions | `GET /lab/events?member=M1` |
| see why `/balance` is stale | `GET /lab/projection/status` (lag, checkpoint, paused, held), then section 9.1 |
| freeze the read side and watch it fall behind | `POST /lab/projection/pause`, write, `GET /balance`, `POST /lab/projection/resume` |
| drive the projector one step at a time | start with `--projection manual` or pause, then `POST /lab/projection/step?max=1` |
| provoke a duplicate or an out-of-order delivery | `POST /lab/projection/inject?eventId=EV-00000N` |
| prove the events are the truth | `POST /lab/projection/corrupt`, `GET /lab/reconcile`, `POST /lab/projection/rebuild`, `GET /lab/reconcile` |
| prove a snapshot is an optimisation | `GET /lab/snapshot`, `POST /lab/snapshot/delete?member=all`, compare `/wallet` before and after |
| prove old events still read | `POST /lab/append-legacy`, then `/lab/events`, `/history`, a rebuild |

## 8. Running scenarios

```bash
bash scripts/run-scenario.sh list          # the 12 titles, one line each
bash scripts/run-scenario.sh S08-01        # one scenario
bash scripts/run-scenario.sh all           # S08-01 .. S08-12 in order, then a table
```

A single run uses what is ALREADY running unless the scenario starts its own apps (most do: they call `start_app`, which stops a running instance of that app first, always adds `--lab`, and stops it again in the `EXIT` trap). `all` stops both apps before every scenario and after the last, never builds and never starts anything on its own account, so build first (`bash scripts/build.sh all`) and, for S08-10, start the database first (`bash scripts/db-up.sh`). Scenario exit status: 0 pass (or skipped), 1 an assertion failed or an app did not start, 2 a precondition is missing (a tool, a jar, Java 21 through `require_java_major 21`, or for S08-10 the database); nothing is asserted on exit 2, and `all` counts it as FAIL.

| ID | Needs | Assertions (header) | One line |
|---|---|---|---|
| S08-01 | both jars | 38 | the story on both apps; time travel on the event-sourced one only |
| S08-02 | both jars | 284 | the same status and `error` for every invalid request on both apps; the lab guard |
| S08-03 | both jars | 26 | duplicate command ignored versus earning twice |
| S08-04 | both jars | 22 | stale `expectedVersion` rejected, parallel redeems keep the invariant |
| S08-05 | event-sourced jar | 43 | delayed projection visibly stale, then catches up (automatic and manual) |
| S08-06 | event-sourced jar | 31 | duplicate and out-of-order delivery at the projector |
| S08-07 | both jars | 31 | corrupt, reconcile, rebuild; the baseline's edit drift |
| S08-08 | event-sourced jar | 37 | snapshots: interval, deletion, corruption |
| S08-09 | event-sourced jar | 30 | legacy v1 events upcast on read, stored rows unchanged across a rebuild |
| S08-10 | event-sourced jar and the DATABASE | 51 | PostgreSQL parity, durability across a restart, unique constraints under parallel commands |
| S08-11 | both jars and the source folders | 23 | the comparison table, numbers read from both apps |
| S08-12 | both jars | 72 | startup refusals and the lab guard |

The assertion counts are those of the scenario headers (688 in total); none was run. Results: `.run/results/last-<id>.txt`. `all` ends with `passed=N failed=M skipped=K total=12 assertions=A assertion_failures=B`. The narrative of each scenario is in [09 Scenarios](09-SCENARIOS.md). A PASS means the scripted assertions held on that run on that machine; it is not a performance claim.

## 9. Operating procedures (read model, projector, snapshots)

The ranking principle of this system: the EVENTS are the truth; the read model (`wallet_view`, `history_view`), the checkpoint and the snapshots are derived and can always be thrown away and rebuilt from the events, but nothing can rebuild a lost or edited event. So every procedure below repairs a derived structure; none edits an event, and none is a reason to delete the event table. All commands need lab mode (section 7); `LAB` is `http://127.0.0.1:20801/lab`.

### 9.1 A stuck or lagging projector

Symptom: `GET /api/v1/members/M1/balance` keeps answering `"stale":true` (its `asOfVersion` is below `headVersion`) for much longer than a few poll intervals (the default poll is 100 ms; "a few" is an ESTIMATE, a handful of seconds at most on an idle lab). `/wallet` is still correct, because it never reads the read model.

```mermaid
flowchart TD
    A["Symptom: GET /balance stays stale true"] --> B["GET /lab/projection/status"]
    B --> C{"paused is true?"}
    C -->|"yes"| D["POST /lab/projection/resume, then re-check status"]
    C -->|"no"| E{"mode is manual?"}
    E -->|"yes"| F["POST /lab/projection/step until lagEvents is 0 (no worker thread exists in manual mode)"]
    E -->|"no"| G{"lagEvents above 0 and not shrinking?"}
    G -->|"yes"| H["POST /lab/projection/step?max=1 and read the answer and .run/eventsourced.log"]
    G -->|"no"| I{"lagEvents is 0 but stale stays true, or heldNow above 0?"}
    I -->|"yes"| J["POST /lab/projection/rebuild, then GET /lab/reconcile"]
    I -->|"no"| K["GET /lab/reconcile; compare /wallet with /balance"]
```

Step by step (PREDICTED answers; the numbers are an example for a lab with `M1` at version 2):

1. Read the state. `curl -s "$LAB/projection/status"` answers for example `{"mode":"auto","paused":false,"checkpoint":1,"headPosition":2,"lagEvents":1,"applied":1,"duplicatesIgnored":0,"outOfOrderHeld":0,"heldNow":0,"rebuilds":0}`. Run it three times a second apart: a `checkpoint` that does not move while `lagEvents` stays above 0 is the stuck signature.
2. `paused` is `true`: someone paused the worker (the lab, a scenario, you). `curl -s -X POST -H 'X-CoinLedger-Lab: 1' "$LAB/projection/resume"` answers `{"paused":false}`; the next poll catches up. A `POST /lab/reset` also leaves the worker resumed.
3. `mode` is `manual`: no worker thread exists on purpose (`--projection manual`); `pause` and `resume` only flip the reported flag. Project by hand: `curl -s -X POST -H 'X-CoinLedger-Lab: 1' "$LAB/projection/step"` answers `{"applied":1,"heldOutOfOrder":0,"duplicatesIgnored":0,"checkpoint":2,"headPosition":2}`; repeat until `checkpoint` equals `headPosition`. To go back to automatic projection, restart with `--projection auto` (in memory mode that empties the world, in jdbc mode the checkpoint is kept).
4. Mode `auto`, not paused, lag not shrinking: the worker's passes are failing, and the worker does NOT say so: it counts the failure, swallows it, sleeps and tries again, and the count is not exposed anywhere (17 section 8 item 20). Provoke the failure on YOUR thread: `curl -s -i -X POST -H 'X-CoinLedger-Lab: 1' "$LAB/projection/step?max=1"`. A `500` `internal_error` means the same exception that blocks the worker; its details are now in `.run/eventsourced.log`. Read them (they contain request and event data, no secret). Typical causes, PREDICTED from the code: an event the serde cannot read (`UnknownEventException`: an unknown type or a schema version above 2), a store failure (`StoreException`: in jdbc mode the database is unreachable or refused a statement), or the read model refusing a second row for the same member and version (its primary key is the last line of defence).
5. Why one bad event blocks everything: there is ONE checkpoint, in global position order, and a failing delivery stops the pass at that event (the checkpoint still covers the events delivered before it). The same event is read again on every pass, so every member behind it in position order is stuck too (head-of-line blocking). A `rebuild` replays the same event and fails at the same place. An event is immutable: do not edit or delete it. The cure is a CODE fix (for an unreadable schema, an upcaster for that version; see [ADR-010](adr/ADR-010-event-schema-evolution-with-upcasters.md) and [21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md)), then a restart; the worker continues from the checkpoint by itself.
6. `lagEvents` is 0 but `/balance` stays `stale:true`, or `heldNow` is above 0: the checkpoint is AHEAD of what the read model holds (for example an event was delivered out of order and is held, or the read model was damaged after the checkpoint passed). The poller will never revisit those events. Heal by the rebuild of section 9.3: `POST /lab/projection/rebuild` clears the read model, the checkpoint and the held events and replays everything; then `GET /lab/reconcile` must say `"consistent":true`.
7. The worker thread itself may be gone: the loop catches `RuntimeException` per pass but not an `Error` such as `OutOfMemoryError`, which would end the daemon thread, and the status has no thread-liveness field. Signature: `paused` false, mode `auto`, lag growing, and a manual `step` succeeds. Remedy: restart the app (`bash scripts/stop.sh eventsourced`, `bash scripts/start.sh --app eventsourced --lab`, plus `--storage jdbc` for the database lab; with a heap that is too small raise `--heap`). Memory mode loses all events: capture evidence first (section 11).
8. A rebuild or a step holds the projector lock for its whole run; a call to any `/lab/projection/*` endpoint or a `reset` meanwhile waits for it. Commands do NOT take that lock, so writes continue while the projector is busy; the only visible effect is more lag.

After any of these: `GET /api/v1/members/M1/balance` answers `"stale":false` with `asOfVersion` equal to `headVersion`, `GET /lab/projection/status` shows `lagEvents` 0 and `heldNow` 0, and `GET /lab/reconcile` shows `consistent` true.

### 9.2 A corrupted snapshot

A snapshot (member, version, balance) is an optimisation: `/wallet` and every command start from the snapshot plus the events after it. If the snapshot is wrong, the optimisation lies, and unlike the read model it lies on the WRITE side too: the balance a command is decided against and the `balance` it answers come from the snapshot plus the tail, so a redeem can be accepted or refused wrongly until the snapshot is healed. The read model (`/balance`, `/history`) is not affected: the projector computes the balance after an event from the previous projected balance and never uses a snapshot. Stop writing for that member until the snapshot is healed.

Detect (PREDICTED):

```bash
curl -s "http://127.0.0.1:20801/lab/snapshot?member=M1"
curl -s http://127.0.0.1:20801/lab/reconcile
```

`/lab/snapshot` shows the stored version and balance. `/lab/reconcile` flags the member `"ok":false` with a problem text when the snapshot's balance differs from the replay balance AT the snapshot's version (or the snapshot's version is above the head); the row also shows `snapshotVersion`, `snapshotBalance` and `replayBalance` side by side. A second view: `GET /api/v1/members/M1/wallet?asOfVersion=N` with `N` BELOW the snapshot's version replays from version 1 and ignores a snapshot that is newer than `N`, so it gives the true balance at `N`, while `/wallet` at the head may be wrong.

Heal, safest first:

1. Delete it: `curl -s -X POST -H 'X-CoinLedger-Lab: 1' "http://127.0.0.1:20801/lab/snapshot/delete?member=M1"` answers `{"deleted":1}` (`?member=all` deletes every snapshot). With no snapshot, the next load replays the whole stream, which is correct. The next automatic snapshot (at the next multiple of `coinledger.snapshot.every`) is then built from correct state.
2. Or replace it: `curl -s -X POST -H 'X-CoinLedger-Lab: 1' "http://127.0.0.1:20801/lab/snapshot/take?member=M1"` takes a snapshot now from a FULL replay (never from the old snapshot) and saves it over the bad one; the answer is the new `{"memberId","version","balance"}`.
3. Verify: `GET /lab/reconcile` shows `"consistent":true`, `GET /wallet` equals the `replayBalance` of the reconcile row.

Do NOT leave a corrupted snapshot in place and keep writing: the automatic snapshot at the next interval is built from the CURRENT state, which trusts the existing snapshot, so a snapshot corrupted through the lab (or by a bug) can be copied forward until reconciliation or a delete notices it (17 section 8 items 10 and 19). Reconciliation always replays in full, which is why it is the detector. If snapshots are suspect in general, switch them off for the next start (`--snapshot-every 0`) and delete all of them; correctness then costs only replay time.

### 9.3 A corrupted or damaged read model (rebuild)

Detect: `GET /lab/reconcile` flags a member whose projection is at the head version but whose balance differs from `replayBalance`, or whose history rows do not add up to the projection balance. Heal: `curl -s -X POST -H 'X-CoinLedger-Lab: 1' http://127.0.0.1:20801/lab/projection/rebuild` answers `{"replayed":2,"members":1}` for the story (every event, once; it counts as one rebuild; the `applied` counter also grows by the replayed events, so it is not a count of distinct events, 17 section 8 item 20). Then `GET /lab/reconcile` shows `"consistent":true` and `GET /balance` shows the true balance. While the worker is paused a rebuild still runs (it takes the projector lock itself) and leaves the worker paused: `POST /lab/projection/resume`. The history rows keep their `recordedAt` and `reason` (legacy events show `LEGACY`), because the replay reads the stored rows through the upcasters.

### 9.4 Duplicate, out-of-order and held events

`inject` is the only way to produce them in the lab. An already applied version answers `DUPLICATE_IGNORED` and bumps `duplicatesIgnored`; a version that skips ahead answers `HELD_OUT_OF_ORDER`, bumps `outOfOrderHeld` and sits in memory until its predecessors are applied, then drains automatically. Injected events do NOT move the checkpoint, so a later `step` or the worker re-reads them from the checkpoint and counts them again as `DUPLICATE_IGNORED` (known, the tests account for it). A held event lives in memory only: a restart forgets it and the poller re-reads it through the checkpoint, which is correct for the poller; `heldNow` above 0 with `lagEvents` 0 is healed by a rebuild (section 9.1 step 6; 17 section 8 item 12).

### 9.5 `version_conflict` under load, and a replay that "did nothing"

A command with the wrong `expectedVersion` answers `409` `version_conflict` and is not retried: re-read `GET /wallet` for the current `version` and send again. A command WITHOUT `expectedVersion` is retried by the server up to 3 attempts in total; if all three lose the race the answer is still `409` `version_conflict`, so a client under contention must retry itself (17 section 8 item 18 describes the staleness side). A command that you sent twice (same `commandId`, same type and points) answers `200` with `Idempotent-Replay: true` and appends nothing: that is the idempotency guard working, not an error. The key is kept for ever per member in the event store (no retention window, 17 section 8 item 14): the same `commandId` on another member is a different command.

### 9.6 Restart, jdbc mode

`bash scripts/stop.sh eventsourced` then `bash scripts/start.sh --app eventsourced --storage jdbc --lab`. PREDICTED (S08-10 asserts it): events, snapshots, read model and checkpoint are kept; after the restart `GET /lab/projection/status` shows the persisted `checkpoint`, `lagEvents` 0, and `applied` 0, `duplicatesIgnored` 0 (the counters are in memory); nothing is projected twice, the history has no duplicate row. If the app does not start, the last 30 log lines are printed by `start.sh`: a database message means the credentials or the database (section 6); an `IllegalStateException` naming a property means a refusal ([07 Configuration](07-CONFIGURATION.md) section 4). In memory mode a restart is a reset of everything.

## 10. Troubleshooting

### 10.1 Where is the write? A quick decision table

| You see | Meaning | Next step |
|---|---|---|
| a command answered 201 but `/balance` shows the old balance | normal: the read model is eventually consistent | poll until `stale` is false, or read `/wallet`; persistent staleness: section 9.1 |
| `/wallet` and `/balance` disagree and `stale` is false | the read model is damaged, or a snapshot is wrong | `GET /lab/reconcile`: a projection problem is healed by section 9.3, a snapshot problem by section 9.2 |
| `/balance` answers 200 with balance 0, `asOfVersion` 0, `stale` true for a member that has events | nothing projected yet for that member | wait one poll interval, or `step`; if it stays, section 9.1 |
| `/balance` answers 404 `member_not_found` | the member has NO events (an id that does not match `^M[0-9]{1,6}$` answers 404 on the queries too) | check the id; earn first |
| `409 command_conflict` | the `commandId` was already used for a different type or other points | use a new `commandId` for a new command |
| `409 version_conflict` | `expectedVersion` stale, or three racing attempts lost | re-read `/wallet`, resend |
| `422 insufficient_points` | the redeem is above the balance (also for a lab legacy redeem) | read `/wallet` |
| `404 version_not_found` on `/wallet?asOfVersion=N` | `N` is above the head version | read the head from `/wallet` |
| `400 invalid_request` on `asOfVersion` | not a non-negative integer (at most 18 digits are accepted; a 19-digit number is a 400 instead of a 404, 17 section 8 item 25) | send a smaller integer |
| `501 not_supported` on the CRUD baseline `/wallet?asOfVersion=N` | the baseline cannot answer a past balance (pinned flaw) | use the event-sourced app |
| event ids have a gap in jdbc mode | the position sequence is not rolled back with a failed transaction | harmless for the projector (17 section 8 item 3) |
| `500 internal_error` | an unexpected exception or a store failure; the body never shows a stack | `.run/eventsourced.log` has the details; in jdbc mode check the database (section 6) |
| every `/lab/**` call answers 404 | the app runs without `--lab`, or the flag has an unusual value such as `yes` (17 section 8 item 26) | restart with `bash scripts/start.sh --app NAME --lab` |
| a lab call answers 403 `forbidden_host` | wrong `Host` | call `127.0.0.1:<port>` directly |
| a lab POST answers 400 `lab_header_required` | missing or wrong `X-CoinLedger-Lab` header (the value must be `1`) | add the header |
| `curl: (52) Empty reply` or a connection reset right after a start | the app is still starting | `bash scripts/health.sh`, wait for `UP` |
| the app does not start and the log names a property | a `StartupChecks` refusal | [07 Configuration](07-CONFIGURATION.md) section 4 |

### 10.2 Script and environment problems

The setup problems (Java version, Maven resolution, Docker, ports, pid files) are in the table of [02 Setup](02-SETUP.md) section 10. The most common during operation:

| Symptom | Fix |
|---|---|
| `app eventsourced is already running (pid N): stop it first with: bash scripts/stop.sh eventsourced` | `bash scripts/stop.sh eventsourced`, then start again |
| `reset=failed http=404` | the app runs without `--lab`: stop and start with `--lab` |
| `health.sh` exit 2 `not running` | nothing started: `bash scripts/start.sh --app <name> --lab` |
| a scenario exits 2 | read the one line it printed and start or build what it names (an app with `--lab`, a jar, Java 21, the database) |
| the stop took a long time | `stop.sh` waits up to 10 s for a graceful end, then kills that pid tree; check `.run/<app>.log` afterwards |
| after `db-down.sh --volumes` the app in jdbc mode fails | the data and role are gone: `bash scripts/db-up.sh` first (it recreates role and schema), then start the app |

## 11. Collecting evidence before you reset

A reset, a rebuild, a snapshot delete and a restart in memory mode destroy or change exactly what a diagnosis needs. Capture first (read-only calls; the files hold ids, balances and statuses, no secret; the subshell sets the umask so the files are readable by you only):

```bash
# working directory: week-08; lab mode; writes under .run/results/
( umask 077; mkdir -p .run/results
  stamp="$(date +%Y%m%d-%H%M%S)"
  curl -s http://127.0.0.1:20801/lab/info                    > ".run/results/evidence-$stamp-info.json"
  curl -s http://127.0.0.1:20801/lab/projection/status       > ".run/results/evidence-$stamp-status.json"
  curl -s http://127.0.0.1:20801/lab/events                  > ".run/results/evidence-$stamp-events.json"
  curl -s http://127.0.0.1:20801/lab/reconcile               > ".run/results/evidence-$stamp-reconcile.json"
  tail -n 200 .run/eventsourced.log                          > ".run/results/evidence-$stamp-log.txt" )
```

The log may contain request paths and event data of your own experiments; look at it before you share it. Per member add `GET /lab/snapshot?member=M1`, `GET /api/v1/members/M1/wallet`, `/balance` and `/history`. In jdbc mode the events are also in PostgreSQL after a restart, so the evidence is not lost by stopping the app (it is lost by `db-down.sh --volumes` and by `POST /lab/reset`).

## 12. Operational limits and honest status

Everything in this runbook is GENERATED / NOT EXECUTED. What an operator must keep in mind, each with its item in [17 Verification](17-VERIFICATION.md) section 8:

| Limit | Item |
|---|---|
| the jdbc append is serialised by ONE advisory lock for all members (a throughput ceiling by design); position gaps after a rolled-back transaction are harmless | 3 |
| the projector is pull based: the read model lags by up to the poll interval plus processing time; no outbox or change-data-capture is built | 4 |
| no authentication anywhere; the lab guard is not authentication; any local process can write events | 5 |
| events are never deleted: a right-to-erasure request cannot be met by deleting rows (crypto-shredding or a redaction event is not built) | 6 |
| the database-gated tests and S08-10 are skipped or exit 2 without PostgreSQL; the jdbc runtime behaviour was only read, never executed | 9, 22 |
| a snapshot is validated only by the version check and by reconciliation; a corrupted one can be copied forward | 10, 19 |
| held events live in memory; a rebuild pauses projection | 12 |
| reconciliation replays every stream in full on every call | 13 |
| the dedupe key (member, commandId) is kept for ever | 14 |
| a worker pass that throws is counted and swallowed, and the failure count is not exposed; `rebuild()` increments `applied` | 20 |
| reset does not block concurrent commands | 21 |
| the passwords are visible to anyone who can run `docker inspect` on the container | 17 |
| a client that reads `/balance` right after a write may see the old balance by design | 18 |

Nothing here claims that the event-sourced app is faster, simpler or better than the CRUD baseline; it does MORE work per command (an append plus an asynchronous projection), a PREDICTED direction with a blank measurement table in [11 Performance](11-PERFORMANCE.md). The first honest data points of the runbook are the outputs of the first-run checklist in [02 Setup](02-SETUP.md) section 7 and of scenarios S08-05, S08-07, S08-08 and S08-10 on your own Mac.
