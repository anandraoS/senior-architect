# Source listing C - scripts and scenarios

Status: GENERATED / NOT EXECUTED. Produced by `00-foundation/shared/tools/gen-source-listing.sh` from the files on disk; do not hand-edit.
Regenerate after any source change: `bash 00-foundation/shared/tools/gen-source-listing.sh week-03` (run from the repository root).

Every shell script, scenario script and scenario fixture.

Every file is shown completely. The sha256 lets you check that a copy of the file is identical to the one listed.

## Index

| # | File | Lines | sha256 |
|---|---|---|---|
| 1 | `scenarios/S03-01.sh` | 117 | `76a496a5afd6c33dc0b726eb0f9cffafa10005955121293dc2d32b55a5e5d725` |
| 2 | `scenarios/S03-02.sh` | 105 | `44863f4419b896d75ca0d7be9d9895a0e6225cec874f4b1cff6ed5cc3cfbe0ca` |
| 3 | `scenarios/S03-03.sh` | 181 | `93e9c47c33a9cb2db902f46b6779f884fbb828d2b9a566942ddb64f4ab63d64e` |
| 4 | `scenarios/S03-04.sh` | 106 | `627d1e1ce759970b5fd01be670900957c5c5e367667bfd0d8898c381d9b5f4ad` |
| 5 | `scenarios/S03-05.sh` | 125 | `7ee9c0a8797535ee044b4d836c74f745964e3f55a135cfbe1a42eb5c8f54ce38` |
| 6 | `scenarios/S03-06.sh` | 234 | `6e4c7029314764f5bac1feedc5e93df4906d8f298b1c51206d36beba2f511edd` |
| 7 | `scenarios/S03-07.sh` | 136 | `3ec9958718182278b294e6303513fae31308fc57860580894f591f57e55b0447` |
| 8 | `scenarios/S03-08.sh` | 101 | `ad388fcaa017d9f37f23381cb70047161585c179fed6d71cbb93afee245499b4` |
| 9 | `scenarios/S03-09.sh` | 114 | `b63da9c641e136faf43bf638a422367c2f1d56d62a34d220e4b40d338f9009e2` |
| 10 | `scenarios/S03-10.sh` | 261 | `521851652f26a6ad516871fbf23da5fbd402808002ee5f02b7b54bc813d1c068` |
| 11 | `scenarios/S03-11.sh` | 203 | `b4b048bd0441a9012288e3c3c66acdd13794184ada979e6e665b6c9b7cc8fc40` |
| 12 | `scenarios/S03-12.sh` | 194 | `9d7fefee89c83f8337e814d1fb9ce8dfd69dd0d40af5b3d0f79b44610de0df80` |
| 13 | `scripts/_mvn.sh` | 21 | `9db6d97f6944a3d2c341a328403758b942d58f32a2187365d4c249795bc10b12` |
| 14 | `scripts/db-up.sh` | 177 | `5c096ba6d2606b92c1a5a3285da058b2b10ea1accc1b9a5c9b6e7a5d4a760395` |
| 15 | `scripts/db.sh` | 240 | `c022a3aeebc61cd7b910ee99c4dd23de63ac16ad1c7782562d37f22cb0563abe` |
| 16 | `scripts/health.sh` | 38 | `d2e78566ed0f1b8a953cc2e948eee1ee244dc3473c178a51e7d71821d504d555` |
| 17 | `scripts/jfr.sh` | 98 | `980d5124a1a27223a5848fe0f623e3e4b8dfc9b5e96045b226c677a410ff36d0` |
| 18 | `scripts/lib.sh` | 867 | `b08400fd598b4d3f1214432207967a447fd7413344b425eab76ed3f68daf9927` |
| 19 | `scripts/load.sh` | 42 | `b11c5a3890e9f4f332e6efa2201626ef7d69993821a7893de2b246fb46124f8b` |
| 20 | `scripts/reset.sh` | 63 | `e974051c8c6ecfb23029330412c1de0c3b36c1feca995fb53f6ff311ec242bb4` |
| 21 | `scripts/run-scenario.sh` | 142 | `67f3156e312c1a4465549f7e032402aedb962c6a70f2989ad80b4bda01ef28cb` |
| 22 | `scripts/seed-plan-lab.sh` | 36 | `1fa5822c133a52362b76dd21818cff64d43be6578b0072c93e0b9a0cbc0a83bf` |
| 23 | `scripts/seed.sh` | 48 | `06a05ea0d27bd219e929956fb45c3794e209396e4a4a24e9ad2eb0ed10ac3f28` |
| 24 | `scripts/start.sh` | 247 | `110422a42296ef0bf1d515868d92c9dbb87740afd78f7031e89c1fb1536f8bae` |
| 25 | `scripts/stop.sh` | 82 | `bdb20ebbd7257fce78cfa9dd17442588daf01f082dd6e2746ec35a7d52a3c7f5` |
| 26 | `scripts/test.sh` | 65 | `22ff531a186708134748ec3a6c48d09825e9fbf3e8952af0bae5bfb2e1299b6e` |
| 27 | `scripts/thread-dump.sh` | 77 | `c8ec76553cb2e892ec9c8f6f6f160823bc2fa28348be1e6acc3a4880027a7daa` |

## `scenarios/S03-01.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S03-01
# Title            : Healthy transfer - INR 500.00 from Asha to Bala, ledger, idempotent replay, reconciliation
# Business impact  : The most basic promise of a bank: money leaves one account and arrives in the other, exactly once, with a
#                    ledger trail the auditor can read. A customer who taps "pay" twice (or whose phone retries after a dropped
#                    connection) must not be charged twice. If this scenario fails, nothing else in the week can be trusted.
# Prerequisites    : The application is already running in its default mode: bash scripts/start.sh   (lab mode is fine too).
#                    Java 21, Docker with the compose plugin, Maven (the first start builds), ports 20301 and 20302 free.
#                    If the application is not reachable the scenario prints how to start it and exits with status 2.
# Working directory: week-03   (run: bash scripts/run-scenario.sh S03-01   or   bash scenarios/S03-01.sh)
# Commands         : POST /admin/fixture/reset (through fixture_reset)   -> ACC-A 1000000, ACC-B 1000000 (minor units, paise)
#                    POST /transfers  Idempotency-Key K  {"from":"ACC-A","to":"ACC-B","amountMinor":50000}
#                    GET /accounts/ACC-A/ledger, GET /accounts/ACC-B/ledger, GET /audit/reconciliation
#                    POST /transfers  with the SAME key and body (the replay)
# Configuration key to change : none (default strategy pocketbank.transfer.strategy=CONDITIONAL_UPDATE).
# Assertions       : 25 fixed assertions (HTTP codes, JSON fields, balances, ledger direction counts, replay, reconciliation).
# Predicted outcome (PREDICTED, not measured): first call 201 replayed=false attempts=1, balances 950000 / 1050000 (INR 9,500.00 /
#                    10,500.00); ACC-A ledger holds one DEBIT of 50000, ACC-B ledger one CREDIT of 50000; the replay is 200 with
#                    replayed=true and the SAME transferId, balances unchanged, 2 ledger entries in total; reconciliation ok=true and
#                    the total stays 2000000 (INR 20,000.00).
# Diagnostic hypotheses: balances changed by the replay means the idempotency key is not unique-constrained (INV-ONCE); a missing
#                    CREDIT or DEBIT means the ledger insert is outside the transaction (INV-PAIRED); total <> 2000000 means one leg
#                    of the money movement was lost (INV-TOTAL). Evidence: the ledger bodies and the reconciliation body printed below.
# Fix              : n/a (this scenario verifies the intended behaviour; defects would be fixed in the engine behind TransferEngine).
# Rollback         : the scenario resets the fixture first; bash scripts/seed.sh resets it again at any time.
# Cleanup          : no application restart; background jobs (none here) are killed by the trap. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 10 seconds.
# Production adaptation: put the Idempotency-Key on every money-moving call, keep the key store durable and unique-constrained, and run the
#                    reconciliation as a scheduled job that pages on any drift.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd docker
refresh_urls
if ! wait_ready 10; then
  echo "S03-01 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh      then run this scenario again" >&2
  exit 2
fi
OUT="$(result_file S03-01)"
status=0
count_of() { printf '%s' "$1" | grep -o "$2" | wc -l | tr -d ' ' || true; }
{
  # The cleanup trap lives INSIDE this group (a pipeline runs it in a subshell where BG_PIDS is visible).
  BG_PIDS=""
  scenario_cleanup() { kill_background_jobs $BG_PIDS; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S03-01 healthy transfer: ACC-A to ACC-B, INR 500.00 = 50000 minor units =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  ACCOUNTS0="$(api_get "$BASE_URL/accounts")" || ACCOUNTS0=""
  echo "accounts before: $ACCOUNTS0"

  echo
  echo "-- step 1: the transfer --"
  KEY="$(idem_key s0301-pay 1)"
  transfer_as "$KEY" ACC-A ACC-B 50000
  T_CODE="$HTTP_CODE"; T_BODY="$HTTP_BODY"
  echo "transfer: HTTP $T_CODE $T_BODY"
  A_BAL="$(acct_balance ACC-A)" || true
  B_BAL="$(acct_balance ACC-B)" || true
  echo "balances after: ACC-A=$A_BAL ACC-B=$B_BAL"
  LEDGER_A="$(api_get "$BASE_URL/accounts/ACC-A/ledger?limit=20")" || LEDGER_A=""
  LEDGER_B="$(api_get "$BASE_URL/accounts/ACC-B/ledger?limit=20")" || LEDGER_B=""
  echo "ledger ACC-A: $LEDGER_A"
  echo "ledger ACC-B: $LEDGER_B"

  echo
  echo "-- step 2: the replay (same key, same body) --"
  transfer_as "$KEY" ACC-A ACC-B 50000
  R_CODE="$HTTP_CODE"; R_BODY="$HTTP_BODY"
  echo "replay: HTTP $R_CODE $R_BODY"
  A_BAL2="$(acct_balance ACC-A)" || true
  B_BAL2="$(acct_balance ACC-B)" || true
  echo "balances after the replay: ACC-A=$A_BAL2 ACC-B=$B_BAL2"

  echo
  echo "-- step 3: reconciliation --"
  RECON="$(api_get "$BASE_URL/audit/reconciliation")" || RECON=""
  echo "reconciliation: $RECON"
  RECON_OK="$(reconcile_ok)" || true
  TOTAL="$(total_balance)" || true
  echo "reconcile_ok=$RECON_OK total_balance=$TOTAL"

  echo
  echo "== Assertions =="
  assert_eq "fixture: both accounts open at 1000000" "2" "$(count_of "$ACCOUNTS0" '"balanceMinor":1000000')"
  assert_eq "transfer answers 201" "201" "$T_CODE"
  assert_eq "transfer: replayed is false" "false" "$(json_val "$T_BODY" replayed)"
  assert_eq "transfer: one attempt" "1" "$(json_num "$T_BODY" attempts)"
  assert_eq "transfer: amountMinor echoed" "50000" "$(json_num "$T_BODY" amountMinor)"
  assert_eq "transfer: fromBalanceMinor" "950000" "$(json_num "$T_BODY" fromBalanceMinor)"
  assert_eq "transfer: toBalanceMinor" "1050000" "$(json_num "$T_BODY" toBalanceMinor)"
  assert_contains "transfer: transferId is a UUID" "$T_BODY" '"transferId":"[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"'
  assert_eq "ACC-A balance is INR 9,500.00" "950000" "$A_BAL"
  assert_eq "ACC-B balance is INR 10,500.00" "1050000" "$B_BAL"
  assert_eq "ACC-A ledger: exactly one DEBIT" "1" "$(count_of "$LEDGER_A" '"direction":"DEBIT"')"
  assert_eq "ACC-A ledger: no CREDIT" "0" "$(count_of "$LEDGER_A" '"direction":"CREDIT"')"
  assert_eq "ACC-A ledger: DEBIT amount" "50000" "$(json_num "$LEDGER_A" amountMinor)"
  assert_eq "ACC-A ledger: balance after the debit" "950000" "$(json_num "$LEDGER_A" balanceAfterMinor)"
  assert_eq "ACC-B ledger: exactly one CREDIT" "1" "$(count_of "$LEDGER_B" '"direction":"CREDIT"')"
  assert_eq "ACC-B ledger: no DEBIT" "0" "$(count_of "$LEDGER_B" '"direction":"DEBIT"')"
  assert_eq "ACC-B ledger: balance after the credit" "1050000" "$(json_num "$LEDGER_B" balanceAfterMinor)"
  assert_eq "replay answers 200" "200" "$R_CODE"
  assert_eq "replay: replayed is true" "true" "$(json_val "$R_BODY" replayed)"
  assert_eq "replay: same transferId as the first call" "$(json_val "$T_BODY" transferId)" "$(json_val "$R_BODY" transferId)"
  assert_eq "replay moved no money: ACC-A" "950000" "$A_BAL2"
  assert_eq "replay moved no money: ACC-B" "1050000" "$B_BAL2"
  assert_eq "reconciliation ok" "true" "$RECON_OK"
  assert_eq "total balance is INR 20,000.00" "2000000" "$TOTAL"
  assert_eq "ledger holds exactly 2 entries (one pair)" "2" "$(json_num "$RECON" ledgerEntries)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S03-02.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S03-02
# Title            : 200 mixed transfers, 10 at a time, preserve the total (default strategy)
# Business impact  : On a busy evening thousands of customers pay each other at once, in both directions between the same pair of
#                    accounts. The bank must never create or destroy money: the sum of all balances stays INR 20,000.00, no balance goes
#                    negative, every transfer has its DEBIT and CREDIT, and the auditor's reconciliation says ok.
# Prerequisites    : The application is already running in its default mode: bash scripts/start.sh   (lab mode is fine too).
#                    Java 21 (TransferClient runs from target/classes; the first call may compile), Docker, Maven, ports 20301/20302 free.
#                    If the application is not reachable the scenario prints how to start it and exits with status 2.
#                    The SQL-invariant assertions (db_invariants) read the PostgreSQL tables, so they need the persistence adapter jdbc or jpa (not mongo).
# Working directory: week-03   (run: bash scripts/run-scenario.sh S03-02   or   bash scenarios/S03-02.sh)
# Commands         : warm-up transfers, then fixture_reset (ACC-A 1000000, ACC-B 1000000)
#                    TransferClient --transfers 200 --concurrency 10 --mode mixed --amount 50000 --expected-total 2000000
#                    (concurrency 10 = the Hikari pool size, so no request can fail with db_busy because of pool queueing; all requests
#                    still contend for the same two account rows, in both directions; 17 section 8 item 79, same fix as item 71)
#                    GET /accounts, GET /audit/reconciliation, bash scripts/db.sh invariants
# Configuration key to change : pocketbank.transfer.strategy (start.sh --strategy), Hikari pool size (start.sh --pool N),
#                    pocketbank.retry.max-attempts (start.sh --max-attempts N).
# Assertions       : 11 fixed assertions (client total_ok, total balance, tally of 200, at least one commit, reconciliation, SQL
#                    invariants (two), no negative balance, ledger entries = 2 x committed, no unpaired transfer).
# Predicted outcome (PREDICTED, not measured): every transfer is committed (A to B and B to A at 50000 each leave both accounts far from
#                    zero), try_again and insufficient are 0, total_ok=true, total 2000000, reconciliation ok, ledger entries = 2 x committed.
#                    The assertions accept some insufficient/try_again outcomes: they only require that committed + insufficient + try_again
#                    accounts for all 200 requests (nothing lost, nothing duplicated).
# Diagnostic hypotheses: total <> 2000000 means a lost update (non-atomic read-modify-write); reconcile ok=false with total ok means the
#                    ledger and the projection diverged (INV-LEDGER); a tally below 200 means db_busy/deadline/other answers (pool too
#                    small or a slow statement). Evidence: the client counters printed below and 'bash scripts/db.sh invariants'.
# Fix              : n/a (verifies the intended behaviour; the correct implementation is the conditional UPDATE with ordered locks).
# Rollback         : fixture_reset at the start; bash scripts/seed.sh resets it again.
# Cleanup          : no application restart; the trap kills leftover background jobs. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 20 seconds (more when the lab tools must be compiled first).
# Production adaptation: apply the same invariant checks continuously in production (sum of balances against the opening balances), and
#                    load-test with opposite-direction traffic, because that is where lock ordering mistakes show up.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd docker
refresh_urls
if ! wait_ready 10; then
  echo "S03-02 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh      then run this scenario again" >&2
  exit 2
fi
OUT="$(result_file S03-02)"
status=0
# kvn <text> <key>: the value as an unsigned integer, 0 when absent or not a number (safe inside $(( )) under set -e).
kvn() { local v; v="$(kv "$1" "$2")"; if is_uint "$v"; then printf '%s' "$v"; else printf '0'; fi; }
{
  BG_PIDS=""
  scenario_cleanup() { kill_background_jobs $BG_PIDS; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S03-02 200 mixed transfers (10 threads = pool size, A to B and B to A, 50000 minor units each) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  RUN_ID="$(date +%Y%m%d%H%M%S)"
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  # warm-up (class loading, first connections, JIT) BEFORE the concurrent burst; the reset below discards its effect.
  w=1
  while [ "$w" -le 5 ]; do
    transfer_as "$(idem_key s0302-warm "$w")" ACC-A ACC-B 100
    w=$((w + 1))
  done
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }

  echo
  echo "-- step 1: the concurrent burst --"
  CLIENT_OUT="$(run_client --base "$BASE_URL" --transfers 200 --concurrency 10 --mode mixed --accounts 2 --amount 50000 \
    --seed 302 --key-prefix "s0302-$RUN_ID" --expected-total 2000000)" || true
  echo "$CLIENT_OUT"

  echo
  echo "-- step 2: state after the burst --"
  ACCOUNTS="$(api_get "$BASE_URL/accounts")" || ACCOUNTS=""
  echo "accounts: $ACCOUNTS"
  RECON="$(api_get "$BASE_URL/audit/reconciliation")" || RECON=""
  echo "reconciliation: $RECON"
  RECON_OK="$(reconcile_ok)" || true
  TOTAL="$(total_balance)" || true
  echo "reconcile_ok=$RECON_OK total_balance=$TOTAL"
  INVS="$(db_invariants 2>/dev/null || true)"
  echo "$INVS"
  COMMITTED="$(kvn "$CLIENT_OUT" committed)"
  INSUFFICIENT="$(kvn "$CLIENT_OUT" insufficient)"
  TRY_AGAIN="$(kvn "$CLIENT_OUT" try_again)"
  ACCOUNTED=$((COMMITTED + INSUFFICIENT + TRY_AGAIN))
  echo "committed=$COMMITTED insufficient=$INSUFFICIENT try_again=$TRY_AGAIN accounted=$ACCOUNTED of 200"

  echo
  echo "== Assertions =="
  assert_eq "client: total_ok (total balance equals the expected 2000000)" "true" "$(kv "$CLIENT_OUT" total_ok)"
  assert_eq "client: total_balance_minor" "2000000" "$(kv "$CLIENT_OUT" total_balance_minor)"
  assert_eq "committed + insufficient + try_again accounts for all 200 requests" "200" "$ACCOUNTED"
  assert_ge "at least one transfer committed" 1 "$COMMITTED"
  assert_eq "GET /accounts total (sum of balances)" "2000000" "$TOTAL"
  assert_eq "reconciliation ok" "true" "$RECON_OK"
  assert_not_contains "no negative balance" "$ACCOUNTS" '"balanceMinor":-'
  assert_eq "ledger entries = 2 x committed (one DEBIT and one CREDIT each)" "$((COMMITTED * 2))" "$(json_num "$RECON" ledgerEntries)"
  assert_eq "no unpaired transfer (INV-PAIRED)" "0" "$(json_num "$RECON" unpairedTransfers)"
  assert_contains "SQL invariants: every *_ok check is true" "$INVS" '_ok=true'
  assert_not_contains "SQL invariants: no *_ok check is false" "$INVS" '_ok=false'
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S03-03.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S03-03
# Title            : Lost update baseline - read-modify-write at READ COMMITTED versus REPEATABLE READ, SERIALIZABLE and the corrected default
# Business impact  : "Read the balance, compute the new balance in the application, write it back" looks harmless and passes every
#                    single-user test. Under concurrency two transfers read the same balance and the second write silently overwrites
#                    the first: money appears or disappears and the ledger no longer explains the balances. This scenario shows the
#                    flaw (flawed baseline, lab only) and the three ways it ends correctly: stronger isolation plus retry, and the
#                    conditional UPDATE that is the default.
# Prerequisites    : Java 21, Docker, Maven, ports 20301/20302 free. The scenario RESTARTS the application in lab mode itself
#                    (bash scripts/stop.sh then start.sh --lab) and restarts it in the default mode at the end (also on failure or Ctrl-C).
# Working directory: week-03   (run: bash scripts/run-scenario.sh S03-03   or   bash scenarios/S03-03.sh)
# Commands         : restart_app --lab
#                    round 1..5: fixture_reset ; TransferClient --transfers 16 --concurrency 8 --mode mixed
#                                --lab-json '"strategy":"UNSAFE_READ_MODIFY_WRITE","gapMs":150'   (stops at the first broken reconciliation)
#                    then the same load with isolation REPEATABLE_READ, with SERIALIZABLE, and with the default strategy
#                    GET /audit/reconciliation, bash scripts/db.sh invariants
# Configuration key to change : the request fields strategy / isolation / gapMs of POST /lab/transfers (lab mode only; the defaults
#                    pocketbank.transfer.strategy and pocketbank.transfer.isolation refuse the unsafe strategy outside lab mode).
# Assertions       : 16 fixed assertions: the lab endpoint lists UNSAFE_READ_MODIFY_WRITE (1); for each of the three CORRECT runs
#                    (REPEATABLE_READ, SERIALIZABLE, default) total_ok, reconcile_ok and the SQL invariants (3 x 4 = 12, the default run
#                    also checks its tally and its ledger count: +2); and the restart of the default mode afterwards (+1).
#                    The unsafe READ COMMITTED run is NOT asserted: it is a printed finding (timing dependent), see below.
# Predicted outcome (PREDICTED, not measured): with 8 threads reading both balances, sleeping 150 ms and then writing absolute values, at
#                    least one pair of transfers overlaps in almost every round; the reconciliation reports ok=false (INV-LEDGER, and
#                    often INV-TOTAL) and the scenario prints "lost_update_baseline=reproduced". If five rounds all happen to stay
#                    consistent the line says "not reproduced" and a NOTE explains that the flaw is probabilistic (limitation 14). If the
#                    reconciliation endpoint was unavailable (failed request) in a round and no round showed ok=false, the line says
#                    "inconclusive": only a definite "ok":false (reconcile_state = false) ever counts as "reproduced".
#                    At REPEATABLE_READ and SERIALIZABLE PostgreSQL aborts the second writer with 40001, the service retries, and some
#                    requests may exhaust their attempts (503 try_again, money NOT moved): the run still ends consistent.
# Diagnostic hypotheses: a broken REPEATABLE_READ/SERIALIZABLE/default run means isolation did not reach PostgreSQL (check C-05), the
#                    40001 mapping failed (check C-06) or the default strategy is not one atomic conditional UPDATE. Evidence: the client
#                    counters, GET /audit/reconciliation, db.sh invariants.
# Fix              : use CONDITIONAL_UPDATE (default) or a stronger isolation level with retry; never write absolute values computed from
#                    an unlocked read.
# Rollback         : fixture_reset at the start of every round; bash scripts/seed.sh resets it again.
# Cleanup          : the trap restarts the application in default mode (restart_app) and kills background jobs. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): 2 to 4 minutes (two application restarts of about 20-60 seconds each, up to 5 unsafe rounds, three correct runs).
# Production adaptation: never ship a read-modify-write on money without a lock, a version check or a conditional UPDATE; add the
#                    reconciliation as a continuous check so a regression is caught the same day.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd docker
OUT="$(result_file S03-03)"
status=0
kvn() { local v; v="$(kv "$1" "$2")"; if is_uint "$v"; then printf '%s' "$v"; else printf '0'; fi; }
count_of() { printf '%s' "$1" | grep -o "$2" | wc -l | tr -d ' ' || true; }
setv() { eval "$1=\$2"; }
getv() { eval "printf '%s' \"\${$1:-}\""; }
{
  BG_PIDS=""
  RESTARTED=0
  scenario_cleanup() {
    kill_background_jobs $BG_PIDS
    # subshell: restart_app calls die (exit), which must not end this trap before the other cleanup is done
    if [ "$RESTARTED" = "1" ]; then ( restart_app ) >/dev/null 2>&1 || true; fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S03-03 lost update baseline (UNSAFE_READ_MODIFY_WRITE, lab mode) and the correct runs =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  RUN_ID="$(date +%Y%m%d%H%M%S)"
  RESTARTED=1
  restart_app --lab || { echo "restart_app --lab failed"; exit 1; }
  refresh_urls
  wait_ready 60 || { echo "application is not ready after the restart"; exit 1; }
  http_call "$BASE_URL/lab/persistence"
  LABP="$HTTP_BODY"
  echo "lab/persistence: HTTP $HTTP_CODE $LABP"
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  # warm-up with the CORRECT default strategy (this also compiles the lab tool before any timed window), then reset
  run_client --base "$BASE_URL" --transfers 6 --concurrency 3 --mode mixed --accounts 2 --amount 100 \
    --seed 1 --key-prefix "s0303-warm-$RUN_ID" >/dev/null || true

  echo
  echo "-- part A: UNSAFE_READ_MODIFY_WRITE at READ COMMITTED, gapMs 150 (up to 5 rounds, stop at the first broken reconciliation) --"
  REPRODUCED="not reproduced"
  ROUNDS_RUN=0
  UNAVAILABLE_ROUNDS=0
  round=1
  while [ "$round" -le 5 ]; do
    fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
    CO="$(run_client --base "$BASE_URL" --transfers 16 --concurrency 8 --mode mixed --accounts 2 --amount 50000 \
      --seed "$round" --key-prefix "s0303-u$round-$RUN_ID" --expected-total 2000000 \
      --lab-json '"strategy":"UNSAFE_READ_MODIFY_WRITE","gapMs":150')" || true
    # reconcile_state (true | false | unavailable): only a definite "ok":false counts as "reproduced"; a failed or empty answer
    # (HTTP 500, connection error) is "unavailable" and must never be reported as a reproduced lost update.
    RC="$(reconcile_state)" || true
    TB="$(total_balance)" || true
    ROUNDS_RUN="$round"
    echo "round $round: committed=$(kv "$CO" committed) try_again=$(kv "$CO" try_again) other=$(kv "$CO" other) total_ok=$(kv "$CO" total_ok) total_balance=$TB reconcile_state=$RC"
    if [ "$RC" = "false" ]; then
      REPRODUCED="reproduced"
      echo "broken reconciliation: $(api_get "$BASE_URL/audit/reconciliation" || true)"
      break
    fi
    if [ "$RC" != "true" ]; then
      UNAVAILABLE_ROUNDS=$((UNAVAILABLE_ROUNDS + 1))
      echo "NOTE: round $round: GET /audit/reconciliation was unavailable (failed request or no report), so this round proves nothing."
    fi
    round=$((round + 1))
  done
  if [ "$REPRODUCED" != "reproduced" ] && [ "$UNAVAILABLE_ROUNDS" -gt 0 ]; then
    REPRODUCED="inconclusive"
  fi
  echo "lost_update_baseline=$REPRODUCED after $ROUNDS_RUN round(s)"
  if [ "$REPRODUCED" = "inconclusive" ]; then
    echo "NOTE: the reconciliation endpoint was unavailable in $UNAVAILABLE_ROUNDS of $ROUNDS_RUN round(s) and no round showed ok=false: the baseline result is INCONCLUSIVE (not 'not reproduced'). Check the application log in .run/logs."
  elif [ "$REPRODUCED" != "reproduced" ]; then
    echo "NOTE: the lost update was not observed in 5 rounds. The flaw is timing dependent (limitation 14); it is a finding, not a failure."
  fi

  # run_correct <label> <extra lab-json fields, may be empty>: one correct run, results stored in variables <label>_*
  run_correct() {
    local label="$1" fields="$2" co invs recon
    fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
    if [ -n "$fields" ]; then
      co="$(run_client --base "$BASE_URL" --transfers 16 --concurrency 8 --mode mixed --accounts 2 --amount 50000 \
        --seed 7 --key-prefix "s0303-$label-$RUN_ID" --expected-total 2000000 --lab-json "$fields")" || true
    else
      co="$(run_client --base "$BASE_URL" --transfers 16 --concurrency 8 --mode mixed --accounts 2 --amount 50000 \
        --seed 7 --key-prefix "s0303-$label-$RUN_ID" --expected-total 2000000)" || true
    fi
    echo "$co"
    recon="$(api_get "$BASE_URL/audit/reconciliation")" || recon=""
    echo "reconciliation: $recon"
    invs="$(db_invariants 2>/dev/null || true)"
    echo "$invs"
    setv "${label}_TOTALOK" "$(kv "$co" total_ok)"
    setv "${label}_RECON" "$(reconcile_ok)" || true
    setv "${label}_SQLTRUE" "$(count_of "$invs" '_ok=true')"
    setv "${label}_SQLFALSE" "$(count_of "$invs" '_ok=false')"
    setv "${label}_COMMITTED" "$(kvn "$co" committed)"
    setv "${label}_ACCOUNTED" "$(( $(kvn "$co" committed) + $(kvn "$co" insufficient) + $(kvn "$co" try_again) ))"
    setv "${label}_LEDGER" "$(json_num "$recon" ledgerEntries)"
  }

  echo
  echo "-- part B: the same load, UNSAFE strategy at REPEATABLE_READ (PostgreSQL aborts the second writer with 40001; the service retries) --"
  run_correct RR '"strategy":"UNSAFE_READ_MODIFY_WRITE","isolation":"REPEATABLE_READ","gapMs":150'
  echo
  echo "-- part C: the same load, UNSAFE strategy at SERIALIZABLE --"
  run_correct SER '"strategy":"UNSAFE_READ_MODIFY_WRITE","isolation":"SERIALIZABLE","gapMs":150'
  echo
  echo "-- part D: the same load with the corrected default strategy (CONDITIONAL_UPDATE at READ COMMITTED) --"
  run_correct DEF ''

  echo
  echo "-- restoring the default application mode --"
  # subshell: restart_app calls die (exit) on failure; inside ( ) the failure becomes a non-zero status that reaches the else branch
  if ( restart_app ); then
    RESTARTED=0
    refresh_urls
    echo "default mode restored"
    RESTORED="ok"
  else
    echo "restart_app failed; start the application yourself: bash scripts/start.sh"
    RESTORED="failed"
  fi

  echo
  echo "== Finding (not an assertion) =="
  echo "lost_update_baseline=$REPRODUCED (UNSAFE_READ_MODIFY_WRITE, READ COMMITTED, gapMs 150, $ROUNDS_RUN round(s))"
  echo
  echo "== Assertions =="
  assert_contains "lab endpoint lists UNSAFE_READ_MODIFY_WRITE as supported" "$LABP" 'UNSAFE_READ_MODIFY_WRITE'
  for L in RR SER DEF; do
    assert_eq "[$L] client total_ok (sum of balances is 2000000)" "true" "$(getv "${L}_TOTALOK")"
    assert_eq "[$L] reconciliation ok" "true" "$(getv "${L}_RECON")"
    assert_ge "[$L] SQL invariants: at least one *_ok check reported true" 1 "$(getv "${L}_SQLTRUE")"
    assert_eq "[$L] SQL invariants: no *_ok check is false" "0" "$(getv "${L}_SQLFALSE")"
  done
  assert_eq "[DEF] committed + insufficient + try_again accounts for all 16 requests" "16" "$(getv DEF_ACCOUNTED)"
  assert_eq "[DEF] ledger entries = 2 x committed" "$(( $(getv DEF_COMMITTED) * 2 ))" "$(getv DEF_LEDGER)"
  assert_eq "default application mode restored" "ok" "$RESTORED"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S03-04.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S03-04
# Title            : Insufficient funds - 30 transfers of 50000 (10 at a time) from an account holding 100000
# Business impact  : Thirty payments arrive at the same instant against an account that can pay only two of them. The bank must pay
#                    exactly two, refuse the other 28 cleanly (422 insufficient_funds, nothing written) and never let the balance go
#                    below zero, even for a moment. Letting a third payment through is an overdraft the bank never agreed to.
# Prerequisites    : The application is already running in its default mode: bash scripts/start.sh   (lab mode is fine too).
#                    Java 21 (TransferClient), Docker, Maven, ports 20301/20302 free.
#                    If the application is not reachable the scenario prints how to start it and exits with status 2.
#                    The SQL-invariant assertions (db_invariants) read the PostgreSQL tables, so they need the persistence adapter jdbc or jpa (not mongo).
# Working directory: week-03   (run: bash scripts/run-scenario.sh S03-04   or   bash scenarios/S03-04.sh)
# Commands         : fixture_reset 100000 2   (ACC-A 100000, ACC-B 100000: INR 1,000.00 each)
#                    TransferClient --transfers 30 --concurrency 10 --mode same-direction --amount 50000 --expected-total 200000
#                    (concurrency 10 = the Hikari pool size, so no request can fail with db_busy because of pool queueing; the 30
#                    requests still contend for the same account row, 10 at a time, which is what the scenario is about)
#                    one more sequential transfer of 50000 (must be refused), GET /audit/reconciliation, bash scripts/db.sh invariants
# Configuration key to change : the conditional UPDATE (balance_minor >= :amount) in the engine; Hikari pool size (start.sh --pool N).
# Assertions       : 15 fixed assertions (committed = 2, insufficient = 28, balances, total, ledger entries, reconciliation,
#                    SQL invariants, the sequential refusal and its error body).
# Predicted outcome (PREDICTED, not measured): exactly 2 transfers commit (201), 28 get 422 insufficient_funds, ACC-A ends at 0 and ACC-B at
#                    200000, ledger entries = 4, reconciliation ok, the extra sequential transfer is also 422 and changes nothing.
#                    The balance can never be observed below zero because the funds check and the debit are ONE conditional statement.
# Diagnostic hypotheses: committed > 2 means the funds check is separate from the debit (check-then-act race); committed < 2 means a valid
#                    transfer was rejected (pool exhaustion shows up as db_busy in the client counters, not as insufficient).
# Fix              : n/a (verifies the intended behaviour; the defect would be a read followed by a write instead of the conditional UPDATE).
# Rollback         : bash scripts/seed.sh resets the fixture to the default balances.
# Cleanup          : no application restart; the trap kills leftover background jobs. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 15 seconds.
# Production adaptation: always make "enough money?" and "take the money" one atomic statement or hold a lock across both; map the refusal to a
#                    stable error code (insufficient_funds) so clients can show the right message and never retry it.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd docker
refresh_urls
if ! wait_ready 10; then
  echo "S03-04 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh      then run this scenario again" >&2
  exit 2
fi
OUT="$(result_file S03-04)"
status=0
kvn() { local v; v="$(kv "$1" "$2")"; if is_uint "$v"; then printf '%s' "$v"; else printf '0'; fi; }
{
  BG_PIDS=""
  scenario_cleanup() { kill_background_jobs $BG_PIDS; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S03-04 insufficient funds: 30 transfers of 50000 from ACC-A (balance 100000), 10 at a time =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  RUN_ID="$(date +%Y%m%d%H%M%S)"
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  # warm-up (tiny transfers), then the real fixture for this scenario
  w=1
  while [ "$w" -le 5 ]; do
    transfer_as "$(idem_key s0304-warm "$w")" ACC-A ACC-B 10
    w=$((w + 1))
  done
  fixture_reset 100000 2 >/dev/null || { echo "fixture reset (100000, 2 accounts) failed"; exit 1; }
  echo "ACC-A before: $(acct_balance ACC-A || true)   ACC-B before: $(acct_balance ACC-B || true)"

  echo
  echo "-- step 1: 30 transfers of 50000, all ACC-A to ACC-B, 10 at a time (concurrency = pool size 10, so a refusal can only be a business refusal, not a pool timeout) --"
  CLIENT_OUT="$(run_client --base "$BASE_URL" --transfers 30 --concurrency 10 --mode same-direction --accounts 2 --amount 50000 \
    --seed 304 --key-prefix "s0304-$RUN_ID" --expected-total 200000)" || true
  echo "$CLIENT_OUT"
  A_BAL="$(acct_balance ACC-A)" || true
  B_BAL="$(acct_balance ACC-B)" || true
  TOTAL="$(total_balance)" || true
  echo "ACC-A=$A_BAL ACC-B=$B_BAL total=$TOTAL"
  RECON1="$(api_get "$BASE_URL/audit/reconciliation")" || RECON1=""

  echo
  echo "-- step 2: one more sequential transfer (must be refused, nothing written) --"
  transfer_as "$(idem_key s0304-late 1)" ACC-A ACC-B 50000
  L_CODE="$HTTP_CODE"; L_BODY="$HTTP_BODY"
  echo "late transfer: HTTP $L_CODE $L_BODY"
  A_BAL2="$(acct_balance ACC-A)" || true
  RECON2="$(api_get "$BASE_URL/audit/reconciliation")" || RECON2=""
  RECON_OK="$(reconcile_ok)" || true
  echo "reconciliation: $RECON2"
  INVS="$(db_invariants 2>/dev/null || true)"
  echo "$INVS"

  echo
  echo "== Assertions =="
  assert_eq "exactly 2 transfers committed" "2" "$(kv "$CLIENT_OUT" committed)"
  assert_eq "28 transfers refused with insufficient funds (422)" "28" "$(kv "$CLIENT_OUT" insufficient)"
  assert_eq "no try_again answers" "0" "$(kvn "$CLIENT_OUT" try_again)"
  assert_eq "client: total_ok (sum of balances is 200000)" "true" "$(kv "$CLIENT_OUT" total_ok)"
  assert_eq "ACC-A ends at 0 (never below zero)" "0" "$A_BAL"
  assert_eq "ACC-B ends at 200000" "200000" "$B_BAL"
  assert_eq "total balance unchanged" "200000" "$TOTAL"
  assert_eq "ledger entries = 4 (two committed transfers, two entries each)" "4" "$(json_num "$RECON1" ledgerEntries)"
  assert_eq "late transfer answers 422" "422" "$L_CODE"
  assert_eq "late transfer error code" "insufficient_funds" "$(json_val "$L_BODY" error)"
  assert_eq "late transfer changed nothing: ACC-A still 0" "0" "$A_BAL2"
  assert_eq "refusals wrote nothing: ledger entries still 4" "4" "$(json_num "$RECON2" ledgerEntries)"
  assert_eq "reconciliation ok" "true" "$RECON_OK"
  assert_contains "SQL invariants: every *_ok check is true" "$INVS" '_ok=true'
  assert_not_contains "SQL invariants: no *_ok check is false" "$INVS" '_ok=false'
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S03-05.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S03-05
# Title            : Injected failure rolls back both legs - AFTER_DEBIT, AFTER_CREDIT, AFTER_LEDGER
# Business impact  : A crash half way through a transfer (after the debit but before the credit, after both balances but before the
#                    ledger rows) must leave NO trace: no money gone, no half-written ledger. Customers lose trust the first time
#                    money disappears into the gap between two writes. All legs must live in ONE transaction.
# Prerequisites    : The application is already running IN LAB MODE: bash scripts/start.sh --lab
#                    (the failAt option exists only on POST /lab/transfers). Java 21, Docker, Maven, ports 20301/20302 free.
#                    If the application is not reachable or lab mode is off, the scenario prints how to start it and exits with status 2.
#                    The SQL-invariant assertions (db_invariants) read the PostgreSQL tables, so they need the persistence adapter jdbc or jpa (not mongo).
# Working directory: week-03   (run: bash scripts/run-scenario.sh S03-05   or   bash scenarios/S03-05.sh)
# Commands         : fixture_reset ; stats_reset
#                    POST /lab/transfers with "failAt":"AFTER_DEBIT" | "AFTER_CREDIT" | "AFTER_LEDGER"   (one request each)
#                    after each: both balances and the ledger entry count ; then the same Idempotency-Key WITHOUT failAt
#                    GET /audit/reconciliation, GET /admin/stats (injectedFailures), bash scripts/db.sh invariants
# Configuration key to change : the request field failAt (lab mode only; pocketbank.lab.enabled=true via start.sh --lab).
# Assertions       : 25 fixed assertions (5 per failure point = 15, then the injected-failure counter, reconciliation after the failures,
#                    the retry of the first key (code, replayed flag, both balances), final reconciliation, total, SQL invariants (2)).
# Predicted outcome (PREDICTED, not measured): every injected failure answers 500 injected_failure, both balances stay at 1000000 and the
#                    ledger stays empty (0 entries), the reconciliation stays ok, the injectedFailures counter is 3. The transfer row is
#                    rolled back too, so the SAME Idempotency-Key used without failAt now commits (201, replayed=false) and the balances
#                    become 950000 / 1050000.
# Diagnostic hypotheses: a changed balance after a failure means the legs are not in one transaction (JDBC autocommit, or the JPA flush
#                    outside the transaction); ledger entries > 0 with unchanged balances means the ledger insert is outside it;
#                    a replayed=true answer for the retried key means the transfers row survived the rollback.
# Fix              : keep debit, credit, transfers row and both ledger rows inside one TransactionTemplate callback; roll back on any exception.
# Rollback         : bash scripts/seed.sh resets the fixture.
# Cleanup          : no application restart; the trap kills leftover background jobs. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 10 seconds.
# Production adaptation: add the same fault injection (feature flagged and never reachable from the public edge) to pre-production, and keep a
#                    reconciliation job: a failure path that was never tested is a failure path that will lose money.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd docker
refresh_urls
if ! wait_ready 10; then
  echo "S03-05 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it in lab mode with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
http_call "$BASE_URL/lab/persistence"
if [ "$HTTP_CODE" != "200" ]; then
  echo "S03-05 precondition failed: GET /lab/persistence answered HTTP $HTTP_CODE (lab mode is off)." >&2
  echo "  restart in lab mode with:  bash scripts/stop.sh ; bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
PERSISTENCE="$(json_val "$HTTP_BODY" persistence)"
OUT="$(result_file S03-05)"
status=0
{
  BG_PIDS=""
  scenario_cleanup() { kill_background_jobs $BG_PIDS; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S03-05 injected failure at AFTER_DEBIT, AFTER_CREDIT, AFTER_LEDGER (persistence=$PERSISTENCE) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  # warm-up: one ordinary lab transfer pays the first-request costs, then the fixture is reset again
  lab_transfer "$(idem_key s0305-warm 1)" ACC-A ACC-B 100 '"gapMs":0'
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  stats_reset || { echo "stats reset failed"; exit 1; }

  # one failure point per round; results are stored as variables F_<n>_*
  n=0
  FIRST_KEY=""
  for POINT in AFTER_DEBIT AFTER_CREDIT AFTER_LEDGER; do
    n=$((n + 1))
    KEY="$(idem_key s0305-fail "$n")"
    if [ -z "$FIRST_KEY" ]; then FIRST_KEY="$KEY"; fi
    echo
    echo "-- failure point $POINT --"
    lab_transfer "$KEY" ACC-A ACC-B 50000 "\"failAt\":\"$POINT\""
    eval "F_${n}_CODE=\$HTTP_CODE"
    eval "F_${n}_ERR=\$(json_val \"\$HTTP_BODY\" error)"
    echo "HTTP $HTTP_CODE $HTTP_BODY"
    eval "F_${n}_A=\$(acct_balance ACC-A || true)"
    eval "F_${n}_B=\$(acct_balance ACC-B || true)"
    RC_BODY="$(api_get "$BASE_URL/audit/reconciliation")" || RC_BODY=""
    eval "F_${n}_LEDGER=\$(json_num \"\$RC_BODY\" ledgerEntries)"
    eval "echo \"balances: ACC-A=\$F_${n}_A ACC-B=\$F_${n}_B ledger entries=\$F_${n}_LEDGER\""
  done
  RECON_AFTER_FAILURES="$(reconcile_ok)" || true
  INJECTED="$(stat injectedFailures)" || true
  echo "reconcile_ok after the three failures: $RECON_AFTER_FAILURES ; injectedFailures counter: $INJECTED"

  echo
  echo "-- retry of the first key WITHOUT failAt (the failed attempt must not have consumed the key) --"
  lab_transfer "$FIRST_KEY" ACC-A ACC-B 50000 '"gapMs":0'
  RETRY_CODE="$HTTP_CODE"; RETRY_BODY="$HTTP_BODY"
  echo "retry: HTTP $RETRY_CODE $RETRY_BODY"
  A_FINAL="$(acct_balance ACC-A)" || true
  B_FINAL="$(acct_balance ACC-B)" || true
  RECON_FINAL="$(reconcile_ok)" || true
  TOTAL="$(total_balance)" || true
  echo "ACC-A=$A_FINAL ACC-B=$B_FINAL reconcile_ok=$RECON_FINAL total=$TOTAL"
  INVS="$(db_invariants 2>/dev/null || true)"
  echo "$INVS"

  echo
  echo "== Assertions =="
  n=1
  for POINT in AFTER_DEBIT AFTER_CREDIT AFTER_LEDGER; do
    assert_eq "[$POINT] answers 500" "500" "$(eval "printf '%s' \"\${F_${n}_CODE:-}\"")"
    assert_eq "[$POINT] error code is injected_failure" "injected_failure" "$(eval "printf '%s' \"\${F_${n}_ERR:-}\"")"
    assert_eq "[$POINT] ACC-A balance unchanged" "1000000" "$(eval "printf '%s' \"\${F_${n}_A:-}\"")"
    assert_eq "[$POINT] ACC-B balance unchanged" "1000000" "$(eval "printf '%s' \"\${F_${n}_B:-}\"")"
    assert_eq "[$POINT] ledger still empty (0 entries)" "0" "$(eval "printf '%s' \"\${F_${n}_LEDGER:-}\"")"
    n=$((n + 1))
  done
  assert_eq "injectedFailures counter is 3" "3" "$INJECTED"
  assert_eq "reconciliation ok after the three failures" "true" "$RECON_AFTER_FAILURES"
  assert_eq "retry of the first key answers 201 (key not consumed)" "201" "$RETRY_CODE"
  assert_eq "retry: replayed is false (the money moved now, once)" "false" "$(json_val "$RETRY_BODY" replayed)"
  assert_eq "after the retry: ACC-A 950000" "950000" "$A_FINAL"
  assert_eq "after the retry: ACC-B 1050000" "1050000" "$B_FINAL"
  assert_eq "final reconciliation ok" "true" "$RECON_FINAL"
  assert_eq "total balance is 2000000" "2000000" "$TOTAL"
  assert_contains "SQL invariants: every *_ok check is true" "$INVS" '_ok=true'
  assert_not_contains "SQL invariants: no *_ok check is false" "$INVS" '_ok=false'
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S03-06.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S03-06
# Title            : Opposite lock order - deadlock detected and retried; the same pair with ordered locks never deadlocks
# Business impact  : Asha pays Bala while Bala pays Asha. If each transfer locks "its own" account first and then the other one, the
#                    two requests wait for each other forever; the database must break the tie by killing one (a deadlock victim).
#                    Customers see this as random failures under load. The fix is not "more retries" but a global lock order:
#                    always the smaller account id first.
# Prerequisites    : Java 21, Docker, Maven, ports 20301/20302 free. The scenario RESTARTS the application in lab mode itself
#                    (twice: --lab, then --lab --max-attempts 1) and restarts it in the default mode at the end (also on failure or Ctrl-C).
#                    The database runs with deadlock_timeout=500ms (compose.yaml), so a deadlock is detected about half a second after it forms.
# Working directory: week-03   (run: bash scripts/run-scenario.sh S03-06   or   bash scenarios/S03-06.sh)
# Commands         : restart_app --lab ; stats_reset ; fixture_reset
#                    part A: two concurrent POST /lab/transfers  A to B and B to A with "lockOrder":"REQUEST","gapMs":200 (curl in the background)
#                    part B: the same pair with "lockOrder":"ID","gapMs":200
#                    part C: restart_app --lab --max-attempts 1, the same pair as in part A, then the victim's key is retried
#                    GET /admin/stats (deadlocks, retries, exhausted), GET /audit/reconciliation
# Configuration key to change : request fields lockOrder and gapMs (lab only), pocketbank.retry.max-attempts (start.sh --max-attempts N),
#                    deadlock_timeout in compose.yaml.
# Assertions       : 17 fixed assertions plus conditional ones. Part A (7 fixed): both end 200/201 (2), balances back to 1000000 each (2),
#                    reconciliation (1), total (1), ledger entries 4 (1); plus 2 more when a deadlock was observed (retries >= 1, a victim made 2+
#                    attempts; 'deadlocks >= 1' only decides whether these run and is printed as a NOTE when it fails, not asserted again). Part B (7 fixed): both 200/201 (2), deadlocks == 0 (1), balances (2), reconciliation (1),
#                    ledger 4 (1). Part C (2 fixed: reconciliation, total) plus, when a deadlock was observed, 9 more (one answer is 503,
#                    its error is try_again, the other is 200/201, exhausted >= 1, the retry of the victim's key commits with
#                    replayed=false, final balances 1000000 each, ledger 4), otherwise only both 200/201 (2). One more assertion checks that the
#                    default mode was restored (1). The number of printed PASS lines therefore depends on timing: 19 (no deadlock in A or C) to 28
#                    (7 + 2 + 7 + 2 + 9 + 1) assertions.
# Predicted outcome (PREDICTED, not measured): part A forms a deadlock (T1 locks ACC-A, T2 locks ACC-B, each waits 200 ms and then wants the other
#                    row); PostgreSQL kills one transaction with SQLSTATE 40P01 after about 500 ms, the service retries it with backoff and both
#                    commit: deadlocks >= 1, both 200/201, balances unchanged because the two transfers cancel out. The outcome is TIMING
#                    DEPENDENT (it needs the two curl processes to start within the 200 ms gap): when no deadlock was seen a NOTE says so and
#                    the deadlock assertions are skipped. Part B (ID order): both transfers lock ACC-A first, the second simply waits,
#                    deadlocks is exactly 0 (deterministic by construction). Part C: with one attempt the victim's 40P01 is not retried, it
#                    answers 503 try_again with the money NOT moved; the same Idempotency-Key retried later commits once.
# Diagnostic hypotheses: deadlocks > 0 in part B means the ID ordering is not applied (the service locks in request order); a victim that
#                    answers 500 means 40P01 is not mapped to a retryable condition (check C-06); both transfers committed but balances
#                    differ from 1000000 means a lost update.
# Fix              : always acquire row locks in one global order (smaller id first) - LockOrder.ID, the default; bound the retries and keep the
#                    same Idempotency-Key across them.
# Rollback         : fixture_reset at the start of every part; bash scripts/seed.sh resets it again.
# Cleanup          : the trap kills the background curls and restarts the application in default mode (restart_app). Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): 2 to 4 minutes (three application starts of about 20-60 seconds each; the transfers themselves take about a second).
# Production adaptation: lock in a total order (id order), keep transactions short, retry on 40P01/40001 with jitter and a bound, and log
#                    deadlock victims (the PostgreSQL log line 'deadlock detected' names the processes and statements).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd docker
OUT="$(result_file S03-06)"
status=0
count_of() { printf '%s' "$1" | grep -o "$2" | wc -l | tr -d ' ' || true; }
{
  BG_PIDS=""
  RESTARTED=0
  scenario_cleanup() {
    kill_background_jobs $BG_PIDS
    # subshell: restart_app calls die (exit), which must not end this trap before the other cleanup is done
    if [ "$RESTARTED" = "1" ]; then ( restart_app ) >/dev/null 2>&1 || true; fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S03-06 opposite lock order: A to B and B to A at the same time (lab mode) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  RUN_ID="$(date +%Y%m%d%H%M%S)"
  mkdir -p .run/results

  # bg_lab <result file> <key> <from> <to> <amount> <extra json fields>: one lab transfer in the background; the file receives
  # three lines at the end: HTTP code, body, curl time. The pid is recorded in BG_PIDS for the cleanup trap.
  bg_lab() {
    local f="$1"
    : > "$f"
    ( lab_transfer "$2" "$3" "$4" "$5" "$6"; printf '%s\n%s\n%s\n' "$HTTP_CODE" "$HTTP_BODY" "$HTTP_TIME" > "$f" ) &
    BG_PIDS="$BG_PIDS $!"
  }
  # run_pair <tag> <extra json fields>: A to B (key K1) and B to A (key K2) concurrently; waits for both. Sets
  # K1 K2 P1_CODE P1_BODY P2_CODE P2_BODY.
  run_pair() {
    local tag="$1" fields="$2" f1 f2
    f1=".run/results/s0306-$RUN_ID-$tag-1.txt"
    f2=".run/results/s0306-$RUN_ID-$tag-2.txt"
    K1="$(idem_key "s0306-$tag-a" 1)"
    K2="$(idem_key "s0306-$tag-b" 1)"
    bg_lab "$f1" "$K1" ACC-A ACC-B 50000 "$fields"
    bg_lab "$f2" "$K2" ACC-B ACC-A 50000 "$fields"
    wait || true
    BG_PIDS=""
    P1_CODE="$(sed -n '1p' "$f1")"; P1_BODY="$(sed -n '2p' "$f1")"
    P2_CODE="$(sed -n '1p' "$f2")"; P2_BODY="$(sed -n '2p' "$f2")"
    echo "A to B (key $K1): HTTP $P1_CODE $P1_BODY"
    echo "B to A (key $K2): HTTP $P2_CODE $P2_BODY"
  }
  # uintval <text>: the text when it is an unsigned integer, else 0 (safe in arithmetic under set -e).
  uintval() { if is_uint "${1:-}"; then printf '%s' "$1"; else printf '0'; fi; }

  RESTARTED=1
  restart_app --lab || { echo "restart_app --lab failed"; exit 1; }
  refresh_urls
  wait_ready 60 || { echo "application is not ready after the restart"; exit 1; }
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  # warm-up with an uncontended lab transfer (class loading and first connections), then the real fixture
  lab_transfer "$(idem_key s0306-warm 1)" ACC-A ACC-B 100 '"gapMs":0'

  echo
  echo "-- part A: lockOrder REQUEST, gapMs 200 (from first, then to): the two transfers wait for each other --"
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  stats_reset || { echo "stats reset failed"; exit 1; }
  run_pair a '"lockOrder":"REQUEST","gapMs":200'
  A_P1="$P1_CODE"; A_P2="$P2_CODE"
  A_ATT1="$(json_num "$P1_BODY" attempts)"; A_ATT2="$(json_num "$P2_BODY" attempts)"
  A_DL="$(uintval "$(stat deadlocks || true)")"
  A_RETRIES="$(uintval "$(stat retries || true)")"
  A_BAL_A="$(acct_balance ACC-A)" || true
  A_BAL_B="$(acct_balance ACC-B)" || true
  A_RECON="$(reconcile_ok)" || true
  A_TOTAL="$(total_balance)" || true
  A_LEDGER="$(json_num "$(api_get "$BASE_URL/audit/reconciliation" || true)" ledgerEntries)"
  echo "deadlocks=$A_DL retries=$A_RETRIES attempts: T1=$A_ATT1 T2=$A_ATT2 balances: ACC-A=$A_BAL_A ACC-B=$A_BAL_B total=$A_TOTAL reconcile_ok=$A_RECON ledger=$A_LEDGER"
  if [ "$A_DL" -lt 1 ]; then
    echo "NOTE: no deadlock was observed in part A. The outcome is timing dependent (the two requests must overlap inside the 200 ms gap);"
    echo "NOTE: the deadlock assertions of part A are skipped, the invariants below are still asserted. Re-run the scenario to try again."
  fi

  echo
  echo "-- part B: lockOrder ID, gapMs 200 (smaller id first): the second transfer waits, no deadlock is possible --"
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  stats_reset || { echo "stats reset failed"; exit 1; }
  run_pair b '"lockOrder":"ID","gapMs":200'
  B_P1="$P1_CODE"; B_P2="$P2_CODE"
  B_DL="$(stat deadlocks || true)"
  B_BAL_A="$(acct_balance ACC-A)" || true
  B_BAL_B="$(acct_balance ACC-B)" || true
  B_RECON="$(reconcile_ok)" || true
  B_LEDGER="$(json_num "$(api_get "$BASE_URL/audit/reconciliation" || true)" ledgerEntries)"
  echo "deadlocks=$B_DL balances: ACC-A=$B_BAL_A ACC-B=$B_BAL_B reconcile_ok=$B_RECON ledger=$B_LEDGER"

  echo
  echo "-- part C: 'exhausted' variant: restart with --max-attempts 1, lockOrder REQUEST again, then retry the victim's key --"
  restart_app --lab --max-attempts 1 || { echo "restart_app --lab --max-attempts 1 failed"; exit 1; }
  refresh_urls
  wait_ready 60 || { echo "application is not ready after the restart"; exit 1; }
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  lab_transfer "$(idem_key s0306-warm 2)" ACC-A ACC-B 100 '"gapMs":0'
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  stats_reset || { echo "stats reset failed"; exit 1; }
  run_pair c '"lockOrder":"REQUEST","gapMs":200'
  C_P1="$P1_CODE"; C_P2="$P2_CODE"
  C_E1="$(json_val "$P1_BODY" error)"; C_E2="$(json_val "$P2_BODY" error)"
  C_DL="$(uintval "$(stat deadlocks || true)")"
  C_EXH="$(uintval "$(stat exhausted || true)")"
  C_N503="$(( $( [ "$C_P1" = "503" ] && echo 1 || echo 0 ) + $( [ "$C_P2" = "503" ] && echo 1 || echo 0 ) ))"
  echo "deadlocks=$C_DL exhausted=$C_EXH answers: A-to-B=$C_P1/$C_E1 B-to-A=$C_P2/$C_E2 (503 count=$C_N503)"
  C_RETRY_CODE=""; C_RETRY_BODY=""
  if [ "$C_DL" -ge 1 ]; then
    if [ "$C_P1" = "503" ]; then
      transfer_as "$K1" ACC-A ACC-B 50000
    else
      transfer_as "$K2" ACC-B ACC-A 50000
    fi
    C_RETRY_CODE="$HTTP_CODE"; C_RETRY_BODY="$HTTP_BODY"
    echo "retry of the victim's key: HTTP $C_RETRY_CODE $C_RETRY_BODY"
  else
    echo "NOTE: no deadlock was observed in part C. The outcome is timing dependent; only the weaker checks (both 200/201, invariants) are asserted."
  fi
  C_BAL_A="$(acct_balance ACC-A)" || true
  C_BAL_B="$(acct_balance ACC-B)" || true
  C_RECON="$(reconcile_ok)" || true
  C_TOTAL="$(total_balance)" || true
  C_LEDGER="$(json_num "$(api_get "$BASE_URL/audit/reconciliation" || true)" ledgerEntries)"
  echo "final: ACC-A=$C_BAL_A ACC-B=$C_BAL_B total=$C_TOTAL reconcile_ok=$C_RECON ledger=$C_LEDGER"

  echo
  echo "-- restoring the default application mode --"
  # subshell: restart_app calls die (exit) on failure; inside ( ) the failure becomes a non-zero status that reaches the else branch
  if ( restart_app ); then
    RESTARTED=0
    refresh_urls
    RESTORED="ok"
    echo "default mode restored"
  else
    RESTORED="failed"
    echo "restart_app failed; start the application yourself: bash scripts/start.sh"
  fi

  echo
  echo "== Assertions =="
  echo "-- part A (lockOrder REQUEST) --"
  assert_one_of "A: transfer A to B ends 200 or 201" "200 201" "$A_P1"
  assert_one_of "A: transfer B to A ends 200 or 201" "200 201" "$A_P2"
  assert_eq "A: ACC-A back to 1000000 (the two transfers cancel out)" "1000000" "$A_BAL_A"
  assert_eq "A: ACC-B back to 1000000" "1000000" "$A_BAL_B"
  assert_eq "A: reconciliation ok" "true" "$A_RECON"
  assert_eq "A: total balance 2000000" "2000000" "$A_TOTAL"
  assert_eq "A: ledger entries = 4 (both transfers committed)" "4" "$A_LEDGER"
  if [ "$A_DL" -ge 1 ]; then
    # The condition itself ('deadlocks >= 1') is the observation that selects this branch; asserting it again here would be a
    # tautology that inflates the PASS count, so only the CONSEQUENCES of the deadlock are asserted below.
    assert_ge "A: the retries counter is >= 1 (the victim was retried)" 1 "$A_RETRIES"
    assert_ge "A: one transfer needed at least 2 attempts" 2 "$(( $(uintval "$A_ATT1") > $(uintval "$A_ATT2") ? $(uintval "$A_ATT1") : $(uintval "$A_ATT2") ))"
  fi
  echo "-- part B (lockOrder ID) --"
  assert_one_of "B: transfer A to B ends 200 or 201" "200 201" "$B_P1"
  assert_one_of "B: transfer B to A ends 200 or 201" "200 201" "$B_P2"
  assert_eq "B: deadlocks counter is exactly 0" "0" "$B_DL"
  assert_eq "B: ACC-A back to 1000000" "1000000" "$B_BAL_A"
  assert_eq "B: ACC-B back to 1000000" "1000000" "$B_BAL_B"
  assert_eq "B: reconciliation ok" "true" "$B_RECON"
  assert_eq "B: ledger entries = 4" "4" "$B_LEDGER"
  echo "-- part C (max-attempts 1) --"
  if [ "$C_DL" -ge 1 ]; then
    assert_eq "C: exactly one of the two transfers answered 503" "1" "$C_N503"
    if [ "$C_P1" = "503" ]; then
      assert_eq "C: the victim's error code is try_again" "try_again" "$C_E1"
      assert_one_of "C: the other transfer ends 200 or 201" "200 201" "$C_P2"
    else
      assert_eq "C: the victim's error code is try_again" "try_again" "$C_E2"
      assert_one_of "C: the other transfer ends 200 or 201" "200 201" "$C_P1"
    fi
    assert_ge "C: the exhausted counter is >= 1" 1 "$C_EXH"
    assert_eq "C: retry of the victim's key commits (201)" "201" "$C_RETRY_CODE"
    assert_eq "C: retry is not a replay (the money did not move before)" "false" "$(json_val "$C_RETRY_BODY" replayed)"
    assert_eq "C: ACC-A back to 1000000 after both transfers" "1000000" "$C_BAL_A"
    assert_eq "C: ACC-B back to 1000000 after both transfers" "1000000" "$C_BAL_B"
    assert_eq "C: ledger entries = 4 after the retry" "4" "$C_LEDGER"
  else
    assert_one_of "C: transfer A to B ends 200 or 201 (no deadlock this time)" "200 201" "$C_P1"
    assert_one_of "C: transfer B to A ends 200 or 201 (no deadlock this time)" "200 201" "$C_P2"
  fi
  assert_eq "C: reconciliation ok" "true" "$C_RECON"
  assert_eq "C: total balance 2000000" "2000000" "$C_TOTAL"
  assert_eq "default application mode restored" "ok" "$RESTORED"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S03-07.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S03-07
# Title            : Locking strategies under low and high contention - CONDITIONAL_UPDATE, PESSIMISTIC, OPTIMISTIC
# Business impact  : "Which locking style should the transfer use?" has no answer without the workload. Many customers paying many
#                    different accounts (low contention) hardly collide; one merchant account receiving every payment (high
#                    contention, a hot row) serialises everybody on that row and, with optimistic locking, turns conflicts into a
#                    retry storm. This scenario shows the shape of the difference as COUNTERS; it never claims a performance number.
# Prerequisites    : The application is already running IN LAB MODE with the jdbc or jpa adapter: bash scripts/start.sh --lab
#                    (strategies are chosen per request through POST /lab/transfers). Java 21, Docker, Maven, ports 20301/20302 free.
#                    If the application is not reachable, lab mode is off or the adapter is mongo, the scenario prints how to start it and exits with status 2.
#                    The SQL-invariant assertions (db_invariants) read the PostgreSQL tables, so they need the persistence adapter jdbc or jpa (not mongo).
# Working directory: week-03   (run: bash scripts/run-scenario.sh S03-07   or   bash scenarios/S03-07.sh)
# Commands         : fixture_reset 1000000 10 (ten accounts, 10000000 in total), then for each strategy in CONDITIONAL_UPDATE, PESSIMISTIC, OPTIMISTIC
#                    and each profile (low = random-pairs over 10 accounts, high = hot-account):
#                    stats_reset ; fixture_reset 1000000 10 ;
#                    TransferClient --transfers 200 --concurrency 20 --mode random-pairs|hot-account --accounts 10 --amount 1000
#                    --expected-total 10000000 --lab-json '"strategy":"<S>"' ; GET /admin/stats counters ; bash scripts/db.sh invariants
# Configuration key to change : the request field strategy (and isolation) of POST /lab/transfers; pocketbank.retry.max-attempts
#                    (start.sh --max-attempts N) bounds the optimistic retry storm; Hikari pool size (start.sh --pool N).
# Assertions       : 20 fixed assertions: the lab endpoint lists PESSIMISTIC and OPTIMISTIC (2); for each of the 6 runs total_ok, reconcile_ok and
#                    the SQL invariants (3 x 6 = 18). They are INVARIANTS only, never counters or times (2 + 6 x 3 = 20).
# Predicted outcome (PREDICTED, not measured): every run ends with total_ok=true and reconcile_ok=true. Counters differ in SHAPE only:
#                    CONDITIONAL_UPDATE and PESSIMISTIC show 0 versionConflicts in both profiles; OPTIMISTIC shows few conflicts at low
#                    contention and many at high contention (a retry storm), and may exhaust attempts (503 try_again, money NOT moved).
#                    elapsed_ms is printed for orientation; it is a single laptop run and proves nothing about production.
# Diagnostic hypotheses: a false total_ok or reconcile_ok in ANY run is a real defect (a strategy that loses money under contention);
#                    a growing exhausted counter at high contention is the optimistic retry storm, not a bug.
# Fix              : for hot rows use CONDITIONAL_UPDATE or PESSIMISTIC (short lock), or remove the hot row (split balances, ledger-only append
#                    with an asynchronous balance projection, batching).
# Rollback         : fixture_reset before every run; bash scripts/seed.sh resets it again.
# Cleanup          : no application restart; the trap kills leftover background jobs. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): 1 to 3 minutes.
# Production adaptation: decide per access pattern: optimistic for rarely contended rows, a conditional UPDATE or a short pessimistic lock for hot
#                    rows; always bound the retries, use jitter, and watch the conflict counter as an alarm for a new hot spot.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd docker
refresh_urls
if ! wait_ready 10; then
  echo "S03-07 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it in lab mode with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
http_call "$BASE_URL/lab/persistence"
if [ "$HTTP_CODE" != "200" ]; then
  echo "S03-07 precondition failed: GET /lab/persistence answered HTTP $HTTP_CODE (lab mode is off)." >&2
  echo "  restart in lab mode with:  bash scripts/stop.sh ; bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
LABP="$HTTP_BODY"
PERSISTENCE="$(json_val "$LABP" persistence)"
case "$PERSISTENCE" in
  jdbc|jpa) ;;
  *)
    echo "S03-07 precondition failed: the adapter is '$PERSISTENCE'; this scenario needs jdbc or jpa (mongo has no PESSIMISTIC strategy)." >&2
    echo "  restart with:  bash scripts/stop.sh ; bash scripts/start.sh --lab --persistence jdbc" >&2
    exit 2
    ;;
esac
OUT="$(result_file S03-07)"
status=0
kvn() { local v; v="$(kv "$1" "$2")"; if is_uint "$v"; then printf '%s' "$v"; else printf '0'; fi; }
count_of() { printf '%s' "$1" | grep -o "$2" | wc -l | tr -d ' ' || true; }
setv() { eval "$1=\$2"; }
getv() { eval "printf '%s' \"\${$1:-}\""; }
{
  BG_PIDS=""
  scenario_cleanup() { kill_background_jobs $BG_PIDS; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S03-07 locking strategies under low and high contention (adapter=$PERSISTENCE, 10 accounts, 200 transfers, 20 threads) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced. REPORT ONLY: counters are not pass limits."
  RUN_ID="$(date +%Y%m%d%H%M%S)"
  echo "lab/persistence: $LABP"
  fixture_reset 1000000 10 >/dev/null || { echo "fixture reset failed"; exit 1; }
  # warm-up with the default strategy (compiles the lab tool and pays the first-request costs before any measured run)
  run_client --base "$BASE_URL" --transfers 50 --concurrency 10 --mode random-pairs --accounts 10 --amount 1000 \
    --seed 1 --key-prefix "s0307-warm-$RUN_ID" >/dev/null || true

  TABLE=""
  for STRAT in CONDITIONAL_UPDATE PESSIMISTIC OPTIMISTIC; do
    for PROFILE in low high; do
      if [ "$PROFILE" = "low" ]; then MODE="random-pairs"; else MODE="hot-account"; fi
      TAG="${STRAT}_${PROFILE}"
      # key prefix: COND / PESS / OPTI (unique 4-letter strategy prefixes) + l / h + run id = for example s0307-CONDl-20260101120000 (26 characters,
      # all from [A-Za-z0-9_-], far below 40); the long $TAG is deliberately NOT used because the client appends its own counter.
      echo
      echo "-- run $TAG: strategy $STRAT, contention $PROFILE (mode $MODE) --"
      fixture_reset 1000000 10 >/dev/null || { echo "fixture reset failed"; exit 1; }
      stats_reset || { echo "stats reset failed"; exit 1; }
      CO="$(run_client --base "$BASE_URL" --transfers 200 --concurrency 20 --mode "$MODE" --accounts 10 --amount 1000 \
        --seed 307 --key-prefix "s0307-${STRAT:0:4}${PROFILE:0:1}-$RUN_ID" --expected-total 10000000 \
        --lab-json "\"strategy\":\"$STRAT\"")" || true
      echo "$CO"
      INVS="$(db_invariants 2>/dev/null || true)"
      echo "$INVS"
      R_RETRIES="$(stat retries || true)"
      R_CONFLICTS="$(stat versionConflicts || true)"
      R_EXHAUSTED="$(stat exhausted || true)"
      R_DEADLOCKS="$(stat deadlocks || true)"
      setv "TOTALOK_$TAG" "$(kv "$CO" total_ok)"
      setv "RECON_$TAG" "$(reconcile_ok)" || true
      setv "SQLTRUE_$TAG" "$(count_of "$INVS" '_ok=true')"
      setv "SQLFALSE_$TAG" "$(count_of "$INVS" '_ok=false')"
      TABLE="$TABLE$(printf '%-18s %-5s %9s %8s %8s %9s %9s %10s %9s' "$STRAT" "$PROFILE" \
        "$(kv_or_zero "$CO" committed)" "$(kv_or_zero "$CO" insufficient)" "$(kv_or_zero "$CO" try_again)" \
        "${R_RETRIES:-?}" "${R_CONFLICTS:-?}" "${R_EXHAUSTED:-?}" "$(kv "$CO" elapsed_ms)")
"
    done
  done

  echo
  echo "== Report (REPORT ONLY, no performance claim: one laptop, one run, cold-ish JVM) =="
  printf '%-18s %-5s %9s %8s %8s %9s %9s %10s %9s\n' strategy load committed insuff try_again retries conflicts exhausted elapsed_ms
  printf '%s' "$TABLE"
  echo "retries and conflicts come from GET /admin/stats after each run (stats_reset before it); attempts_total/attempts_max are in the client output above."

  echo
  echo "== Assertions =="
  assert_contains "lab endpoint lists PESSIMISTIC as supported" "$LABP" 'PESSIMISTIC'
  assert_contains "lab endpoint lists OPTIMISTIC as supported" "$LABP" 'OPTIMISTIC'
  for STRAT in CONDITIONAL_UPDATE PESSIMISTIC OPTIMISTIC; do
    for PROFILE in low high; do
      TAG="${STRAT}_${PROFILE}"
      assert_eq "[$TAG] client total_ok (sum of balances is 10000000)" "true" "$(getv "TOTALOK_$TAG")"
      assert_eq "[$TAG] reconciliation ok" "true" "$(getv "RECON_$TAG")"
      assert_eq "[$TAG] SQL invariants: no *_ok check is false (and some are true)" "0:yes" \
        "$(getv "SQLFALSE_$TAG"):$( [ "$(getv "SQLTRUE_$TAG")" -ge 1 ] 2>/dev/null && echo yes || echo no )"
    done
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S03-08.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S03-08
# Title            : Isolation levels - non-repeatable read and write skew, observed through /lab/isolation-probe
# Business impact  : "The database is transactional" does not mean "nothing odd can happen". At READ COMMITTED a statement report can
#                    read the same balance twice and get two answers; at REPEATABLE READ (PostgreSQL snapshot isolation) two
#                    transactions that each check a shared rule ("the sum of the joint accounts must stay >= 0") and then each
#                    withdraw from a DIFFERENT row can both succeed and break the rule (write skew). Only SERIALIZABLE aborts one of
#                    them (SQLSTATE 40001) so the application can retry. Which level a money flow needs is a design decision.
# Prerequisites    : The application is already running IN LAB MODE with the jdbc adapter: bash scripts/start.sh --lab
#                    (the probe uses two threads and two pooled connections, so the pool must hold at least 3). Java 21, Docker, Maven,
#                    ports 20301/20302 free. If the application is not reachable, lab mode is off or the adapter is not jdbc, the
#                    scenario prints how to start it and exits with status 2.
# Working directory: week-03   (run: bash scripts/run-scenario.sh S03-08   or   bash scenarios/S03-08.sh)
# Commands         : fixture_reset ; four probes:
#                    GET /lab/isolation-probe?scenario=non-repeatable-read&isolation=READ_COMMITTED
#                    GET /lab/isolation-probe?scenario=non-repeatable-read&isolation=REPEATABLE_READ
#                    GET /lab/isolation-probe?scenario=write-skew&isolation=REPEATABLE_READ
#                    GET /lab/isolation-probe?scenario=write-skew&isolation=SERIALIZABLE
# Configuration key to change : the probe's isolation query parameter; the default pocketbank.transfer.isolation (start.sh --isolation, lab only).
# Assertions       : 10 fixed assertions: four HTTP 200 answers, four anomalyObserved values and two secondTransaction values.
# Predicted outcome (PREDICTED, not measured): non-repeatable-read at READ COMMITTED: anomalyObserved=true; at REPEATABLE_READ: false.
#                    write-skew at REPEATABLE_READ: anomalyObserved=true (final sum below 0) and the second transaction committed; at
#                    SERIALIZABLE: anomalyObserved=false and secondTransaction=aborted_40001. The probe orders its two transactions with
#                    barriers (never sleeps), so these outcomes are deterministic by construction, still labelled PREDICTED until verified.
# Diagnostic hypotheses: no anomaly at READ COMMITTED means the requested isolation did not reach PostgreSQL (check C-05: SHOW transaction_isolation
#                    inside the transaction); an anomaly at SERIALIZABLE means the level was downgraded or the probe's rule is not what PostgreSQL tracks.
# Fix              : n/a (a demonstration). In real code use SERIALIZABLE plus a bounded retry on 40001, or lock the rows the rule depends on.
# Rollback         : the probe resets its own lab_joint rows; fixture_reset restores the accounts at the end.
# Cleanup          : no application restart; the trap kills leftover background jobs. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 15 seconds.
# Production adaptation: write the business rule down as an invariant, pick the weakest isolation level that preserves it, and retry
#                    40001 with jitter; do not rely on READ COMMITTED for rules that span several rows.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd docker
refresh_urls
if ! wait_ready 10; then
  echo "S03-08 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it in lab mode with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
http_call "$BASE_URL/lab/persistence"
if [ "$HTTP_CODE" != "200" ]; then
  echo "S03-08 precondition failed: GET /lab/persistence answered HTTP $HTTP_CODE (lab mode is off)." >&2
  echo "  restart in lab mode with:  bash scripts/stop.sh ; bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
PERSISTENCE="$(json_val "$HTTP_BODY" persistence)"
if [ "$PERSISTENCE" != "jdbc" ]; then
  echo "S03-08 precondition failed: the adapter is '$PERSISTENCE'; the isolation probe is JDBC only." >&2
  echo "  restart with:  bash scripts/stop.sh ; bash scripts/start.sh --lab --persistence jdbc      then run this scenario again" >&2
  exit 2
fi
OUT="$(result_file S03-08)"
status=0
{
  BG_PIDS=""
  scenario_cleanup() { kill_background_jobs $BG_PIDS; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S03-08 isolation probes: non-repeatable read and write skew (adapter=$PERSISTENCE) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }

  # probe <scenario> <isolation> <variable prefix>: stores <prefix>_CODE, _ANOMALY, _SECOND.
  probe() {
    http_call "$BASE_URL/lab/isolation-probe?scenario=$1&isolation=$2"
    echo "probe $1 at $2: HTTP $HTTP_CODE $HTTP_BODY"
    eval "$3_CODE=\$HTTP_CODE"
    eval "$3_ANOMALY=\$(json_val \"\$HTTP_BODY\" anomalyObserved)"
    eval "$3_SECOND=\$(json_val \"\$HTTP_BODY\" secondTransaction)"
  }
  echo
  echo "-- probe 1: non-repeatable read at READ COMMITTED --"
  probe non-repeatable-read READ_COMMITTED NRR_RC
  echo "-- probe 2: non-repeatable read at REPEATABLE_READ --"
  probe non-repeatable-read REPEATABLE_READ NRR_RR
  echo "-- probe 3: write skew at REPEATABLE_READ --"
  probe write-skew REPEATABLE_READ WS_RR
  echo "-- probe 4: write skew at SERIALIZABLE --"
  probe write-skew SERIALIZABLE WS_SER
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }

  echo
  echo "== Assertions =="
  assert_eq "probe non-repeatable-read / READ_COMMITTED answers 200" "200" "$NRR_RC_CODE"
  assert_eq "non-repeatable read at READ_COMMITTED: anomaly observed" "true" "$NRR_RC_ANOMALY"
  assert_eq "probe non-repeatable-read / REPEATABLE_READ answers 200" "200" "$NRR_RR_CODE"
  assert_eq "non-repeatable read at REPEATABLE_READ: no anomaly" "false" "$NRR_RR_ANOMALY"
  assert_eq "probe write-skew / REPEATABLE_READ answers 200" "200" "$WS_RR_CODE"
  assert_eq "write skew at REPEATABLE_READ: anomaly observed (final sum below 0)" "true" "$WS_RR_ANOMALY"
  assert_eq "write skew at REPEATABLE_READ: the second transaction committed" "committed" "$WS_RR_SECOND"
  assert_eq "probe write-skew / SERIALIZABLE answers 200" "200" "$WS_SER_CODE"
  assert_eq "write skew at SERIALIZABLE: no anomaly" "false" "$WS_SER_ANOMALY"
  assert_eq "write skew at SERIALIZABLE: the second transaction aborted with 40001" "aborted_40001" "$WS_SER_SECOND"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S03-09.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S03-09
# Title            : Query plans - Seq Scan versus Index Scan for the statement query (EXPLAIN ANALYZE, BUFFERS)
# Business impact  : A customer opens "my last 20 transactions". Without an index on the account column PostgreSQL reads the whole table
#                    for every request, burns CPU and buffer cache, and holds a pooled connection longer, so fewer requests fit into the
#                    connection budget. The plan tells you before the incident: "Seq Scan" on a big table for a selective predicate is the
#                    warning sign. This scenario seeds two identical tables (100000 rows, 1000 accounts), one with the index.
# Prerequisites    : The application is already running IN LAB MODE with the jdbc or jpa adapter: bash scripts/start.sh --lab
#                    (for GET /lab/statement). Java 21, Docker, ports 20301/20302 free. If the application is not reachable, lab mode is off
#                    or the adapter is mongo, the scenario prints how to start it and exits with status 2.
# Working directory: week-03   (run: bash scripts/run-scenario.sh S03-09   or   bash scenarios/S03-09.sh)
# Commands         : bash scripts/seed-plan-lab.sh     (tables plan_entries_noidx and plan_entries_idx, ANALYZE)
#                    bash scripts/db.sh plan           (EXPLAIN (ANALYZE, BUFFERS) of the statement query on both tables; copied into the result file)
#                    GET /lab/statement?account=PL-0007&variant=unindexed&limit=20 and variant=indexed
# Configuration key to change : the index plan_entries_idx_account (db/lab/plan-lab.sql), the row count in the generator, the limit parameter.
# Assertions       : 8 fixed assertions (seed and plan commands succeeded, 'Seq Scan on plan_entries_noidx' present, the two /lab/statement
#                    answers are 200 with equal row counts of at least 1) plus ONE soft check on the indexed table that prints PASS when an
#                    index-based plan is found and a NOTE (no failure) otherwise, because the planner's choice is not guaranteed (check C-10).
# Predicted outcome (PREDICTED, not measured): the unindexed table is read with a Seq Scan (all rows filtered, cost grows with the table size); the
#                    indexed table normally uses an Index Scan or a Bitmap Heap Scan on plan_entries_idx_account and touches a handful of buffers.
#                    Both /lab/statement variants return the same row count (the same account, the same limit). The timings printed from the
#                    plan ('Execution Time') and from serverNanos are for orientation only, no claim.
# Diagnostic hypotheses: Seq Scan on the INDEXED table after ANALYZE means the planner judged the index not worth it (tiny table, stale statistics,
#                    or a different query shape); 404 plan_lab_not_seeded from /lab/statement means seed-plan-lab.sh did not create the tables
#                    in the application's schema. Evidence: the plan text printed below, the statement answers.
# Fix              : create the index that matches the predicate and the ORDER BY (account_id, id desc) and run ANALYZE.
# Rollback         : the lab tables are separate from the bank tables and are not touched by fixture_reset; bash scripts/seed-plan-lab.sh is idempotent.
# Cleanup          : no application restart; the trap kills leftover background jobs. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 20 seconds (seeding 200000 rows plus ANALYZE takes a few seconds).
# Production adaptation: review plans of the top queries on production-sized data, index for the predicate AND the sort, watch buffers (not only time),
#                    and re-check after data growth, because the planner's choice flips with table size and statistics.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd docker
refresh_urls
if ! wait_ready 10; then
  echo "S03-09 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it in lab mode with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
http_call "$BASE_URL/lab/persistence"
if [ "$HTTP_CODE" != "200" ]; then
  echo "S03-09 precondition failed: GET /lab/persistence answered HTTP $HTTP_CODE (lab mode is off)." >&2
  echo "  restart in lab mode with:  bash scripts/stop.sh ; bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
PERSISTENCE="$(json_val "$HTTP_BODY" persistence)"
if [ "$PERSISTENCE" = "mongo" ]; then
  echo "S03-09 precondition failed: the adapter is mongo; the plan lab lives in PostgreSQL (GET /lab/statement needs jdbc or jpa)." >&2
  echo "  restart with:  bash scripts/stop.sh ; bash scripts/start.sh --lab --persistence jdbc      then run this scenario again" >&2
  exit 2
fi
OUT="$(result_file S03-09)"
status=0
{
  BG_PIDS=""
  scenario_cleanup() { kill_background_jobs $BG_PIDS; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S03-09 query plans: statement query on an unindexed and an indexed table (adapter=$PERSISTENCE) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }

  echo
  echo "-- step 1: seed the plan lab (100000 rows in each table, index on the second table only) --"
  SEED_RC=0
  SEED_OUT="$(bash scripts/seed-plan-lab.sh 2>&1)" || SEED_RC=$?
  echo "$SEED_OUT"
  echo "seed-plan-lab.sh exit status: $SEED_RC"

  echo
  echo "-- step 2: EXPLAIN (ANALYZE, BUFFERS) output of 'bash scripts/db.sh plan' (recorded in this result file) --"
  PLAN_RC=0
  PLAN_OUT="$(bash scripts/db.sh plan 2>&1)" || PLAN_RC=$?
  echo "$PLAN_OUT"
  echo "db.sh plan exit status: $PLAN_RC"
  echo "-- timing and node lines extracted from the plan (orientation only) --"
  printf '%s\n' "$PLAN_OUT" | grep -E 'Seq Scan|Index Scan|Index Only Scan|Bitmap|Planning Time|Execution Time|Buffers:' || echo "(no plan lines recognised)"

  echo
  echo "-- step 3: the same statement through the application (GET /lab/statement) --"
  http_call "$BASE_URL/lab/statement?account=PL-0007&variant=unindexed&limit=20"
  U_CODE="$HTTP_CODE"; U_BODY="$HTTP_BODY"
  echo "unindexed (first call): HTTP $U_CODE $U_BODY"
  http_call "$BASE_URL/lab/statement?account=PL-0007&variant=indexed&limit=20"
  I_CODE="$HTTP_CODE"; I_BODY="$HTTP_BODY"
  echo "indexed   (first call): HTTP $I_CODE $I_BODY"
  http_call "$BASE_URL/lab/statement?account=PL-0007&variant=unindexed&limit=20"
  echo "unindexed (second call, warm cache): HTTP $HTTP_CODE serverNanos=$(json_num "$HTTP_BODY" serverNanos)"
  http_call "$BASE_URL/lab/statement?account=PL-0007&variant=indexed&limit=20"
  echo "indexed   (second call, warm cache): HTTP $HTTP_CODE serverNanos=$(json_num "$HTTP_BODY" serverNanos)"

  echo
  echo "== Assertions =="
  assert_eq "seed-plan-lab.sh succeeded" "0" "$SEED_RC"
  assert_eq "db.sh plan succeeded" "0" "$PLAN_RC"
  assert_contains "plan: Seq Scan on the unindexed table" "$PLAN_OUT" 'Seq Scan on plan_entries_noidx'
  assert_eq "GET /lab/statement (unindexed) answers 200" "200" "$U_CODE"
  assert_eq "GET /lab/statement (indexed) answers 200" "200" "$I_CODE"
  assert_ge "unindexed statement returns at least one row" 1 "$(json_num "$U_BODY" rows)"
  assert_ge "indexed statement returns at least one row" 1 "$(json_num "$I_BODY" rows)"
  assert_eq "both variants return the same row count" "$(json_num "$U_BODY" rows)" "$(json_num "$I_BODY" rows)"
  # soft check: the planner's choice for the indexed table is not guaranteed (C-10), so a miss is a NOTE, not a failure
  if grep -Eq 'Index (Only )?Scan using plan_entries_idx_account|Bitmap Index Scan on plan_entries_idx_account|Bitmap Heap Scan on plan_entries_idx' <<<"$PLAN_OUT"; then
    pass "plan (soft check): an index-based plan is used for the indexed table"
  else
    note "plan (soft check): no Index Scan or Bitmap plan recognised for plan_entries_idx; the planner's choice is UNVERIFIED (check C-10). Not a failure."
  fi
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S03-10.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S03-10
# Title            : Lock wait and timeouts - a slow transfer holds row locks, a second transfer waits; a tiny pool is saturated
# Business impact  : One slow transaction (a transfer that holds two row locks for two seconds) makes every other transfer touching the
#                    same accounts queue behind it, and while they queue they hold database connections. With a small pool the
#                    queue turns into "no connection available" answers. The bank must degrade by saying "busy, try again" (503) or
#                    "too slow" (504), never by losing or duplicating money. This scenario shows the lock wait, then the pool squeeze.
# Prerequisites    : Java 21, Docker, Maven, ports 20301/20302 free. The scenario RESTARTS the application itself (first --lab, then
#                    --lab --pool 3) and restarts it in the default mode at the end (also on failure or Ctrl-C).
# Working directory: week-03   (run: bash scripts/run-scenario.sh S03-10   or   bash scenarios/S03-10.sh)
# Commands         : part A: restart_app --lab ; fixture_reset ; POST /lab/transfers A to B with "gapMs":2000 (background; it takes the ACC-A row
#                    lock and keeps it for the gap) ; as soon as the pool reports a busy connection (polled, no fixed sleep) a second transfer A to
#                    B ; while they run: bash scripts/db.sh locks (polled with a deadline; evidence = the key lines waiting_sessions=N with N >= 1
#                    and blocking_pids=<pid list>) ; GET /audit/reconciliation
#                    part B: restart_app --lab --pool 3 ; fixture_reset ; 8 concurrent lab transfers A to B with "gapMs":1500 (background curls) ;
#                    GET /admin/stats (pool.max) ; GET /audit/reconciliation ; recovery: wait (polled) until pool.pending is 0, one normal
#                    transfer must answer 201 and pool.pending must be 0
#                    HONEST NOTE on 503/504: part B REPORTS how many requests answered 503 (db_busy / try_again) and 504; it does not force any of
#                    them. 504 deadline_exceeded appears only when a transaction/statement exceeds its timeout (transaction timeout 5 s,
#                    statement_timeout 5000 ms) and nothing here is designed to exceed 5 s, so a run with 0 x 504 is the normal outcome. The
#                    503 db_busy answers (pool connection-timeout 1000 ms) are the likely ones with a pool of 3.
#                    OUT OF SCOPE: filling a normal pool of 10 with slow requests; the pool of 3 reaches the same state with 8 requests.
# Configuration key to change : request field gapMs; spring.datasource.hikari.maximum-pool-size (start.sh --pool N) and connection-timeout (1000 ms);
#                    lock_timeout (3000 ms) and statement_timeout (5000 ms) via connection-init-sql; pocketbank.transaction-timeout-seconds (5).
# Assertions       : 17 fixed assertions. Part A: both transfers end 200/201 (2), ACC-A 900000 and ACC-B 1100000 (2), ledger entries 4 (1),
#                    reconciliation ok (1), total (1) = 7. Part B: pool max is 3 (1), at least one transfer committed (1), no answer outside
#                    200/201/503/504 (1), ACC-A equals 1000000 - 50000 x committed (1), ledger entries = 2 x committed (1), reconciliation (1),
#                    total (1) = 7. Part B recovery: a normal transfer answers 201 (1), pool.pending is 0 (1) = 2. Restart of the default mode (1).
#                    Counters of 503 db_busy / try_again / 504 and the lock evidence are REPORTED, not asserted (timing dependent):
#                    7 + 7 + 2 + 1 = 17.
# Predicted outcome (PREDICTED, not measured): part A: the second transfer waits on the ACC-A row lock for about 1.5 seconds (the first holds it for
#                    the 2000 ms gap), well below lock_timeout (3 s), then commits: both 200/201, balances 900000 / 1100000. 'db.sh locks' taken during
#                    the wait should end with waiting_sessions=1 and blocking_pids=<pid>; the scenario prints the snapshot and only NOTEs when it
#                    sees no such key line (timing dependent). Part B: of the 8 requests, three hold the only connections (and queue on the
#                    row lock), the others wait at most 1 s for a connection and answer 503 db_busy; later ones may hit the lock timeout (retried, then
#                    503 try_again) or the 5 s transaction timeout (504 deadline_exceeded). Whatever the mix, committed transfers move money exactly
#                    once and every refused request moved none.
# Diagnostic hypotheses: a 500 or a connection reset under saturation means a timeout is not mapped (checks C-06, C-20); balances that do not match
#                    the number of committed transfers mean a refused request still moved money (rollback problem); a part A answer of 503 means the
#                    lock wait exceeded lock_timeout.
# Fix              : keep transactions short (never sleep or call out inside one: gapMs exists only for this lab), bound waits with lock_timeout and
#                    connection-timeout, size the pool as a budget (pool size / transaction time = transfers per second), and shed load with 503.
# Rollback         : fixture_reset at the start of every part; bash scripts/seed.sh resets it again.
# Cleanup          : the trap kills the background curls and restarts the application in default mode (restart_app). Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): 2 to 4 minutes (two application starts, about 5 seconds of lock wait, about 15 seconds of pool squeeze).
# Production adaptation: put the same three limits (connection timeout, lock timeout, statement/transaction timeout) in production, alert on pool
#                    pending > 0, and watch pg_locks / pg_stat_activity for long transactions holding row locks.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd docker
OUT="$(result_file S03-10)"
status=0
{
  BG_PIDS=""
  RESTARTED=0
  scenario_cleanup() {
    kill_background_jobs $BG_PIDS
    # subshell: restart_app calls die (exit), which must not end this trap before the other cleanup is done
    if [ "$RESTARTED" = "1" ]; then ( restart_app ) >/dev/null 2>&1 || true; fi
  }
  # wait_pool_idle [max seconds]: polls GET /admin/stats until pool.pending is 0 (no request still waits for a connection), with a deadline.
  # Returns 0 when seen, 1 after the bound.
  wait_pool_idle() {
    local limit="${1:-10}" deadline stats pend
    deadline=$(( $(date +%s) + limit ))
    while [ "$(date +%s)" -lt "$deadline" ]; do
      stats="$(admin_get "$BASE_URL/admin/stats")"
      pend="$(json_num "$stats" pending)"
      if is_uint "$pend" && [ "$pend" -eq 0 ]; then return 0; fi
      sleep 0.5
    done
    return 1
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S03-10 lock wait and timeouts (lab mode; part B uses a pool of 3) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  RUN_ID="$(date +%Y%m%d%H%M%S)"
  mkdir -p .run/results

  # bg_lab <result file> <key> <from> <to> <amount> <extra json fields>: one lab transfer in the background; the file receives three
  # lines at the end: HTTP code, body, curl time in seconds. The pid is recorded in BG_PIDS for the cleanup trap.
  bg_lab() {
    local f="$1"
    : > "$f"
    ( lab_transfer "$2" "$3" "$4" "$5" "$6"; printf '%s\n%s\n%s\n' "$HTTP_CODE" "$HTTP_BODY" "$HTTP_TIME" > "$f" ) &
    BG_PIDS="$BG_PIDS $!"
  }

  RESTARTED=1
  restart_app --lab || { echo "restart_app --lab failed"; exit 1; }
  refresh_urls
  wait_ready 60 || { echo "application is not ready after the restart"; exit 1; }
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  # warm-up with an uncontended lab transfer, then the real fixture
  lab_transfer "$(idem_key s0310-warm 1)" ACC-A ACC-B 100 '"gapMs":0'

  echo
  echo "-- part A: a transfer holds the ACC-A row lock for 2000 ms, a second transfer on the same accounts waits --"
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  FA1=".run/results/s0310-$RUN_ID-a1.txt"
  FA2=".run/results/s0310-$RUN_ID-a2.txt"
  bg_lab "$FA1" "$(idem_key s0310-hold 1)" ACC-A ACC-B 50000 '"gapMs":2000'
  # Poll (no fixed sleep) until the pool reports a busy connection, i.e. the first transfer is inside its transaction; it keeps the
  # ACC-A row lock for the 2 s gap, so the second transfer started right after starts well inside the hold window (wait about 2 s).
  # Pool 'active' >= 1 does not prove the UPDATE already ran, only that the holder works; if it is not seen within 5 s a NOTE says so.
  if ! wait_load_running 5 0.1; then
    echo "NOTE: the pool never reported an active connection within 5 s after the holder was started (timing dependent); continuing."
  fi
  bg_lab "$FA2" "$(idem_key s0310-wait 1)" ACC-A ACC-B 50000 '"gapMs":0'
  LOCK_SEEN=0
  SNAP=""
  WAITING_SNAP=""
  deadline=$(( $(date +%s) + 8 ))
  while [ "$(date +%s)" -lt "$deadline" ]; do
    LK="$(bash scripts/db.sh locks 2>&1 || true)"
    # snapshots taken while the second transfer has not finished are the evidence. ONLY the key lines printed by 'db.sh locks' count:
    # 'waiting_sessions=N' with N >= 1 (a session whose pg_blocking_pids is not empty). The table header contains the words wait/
    # blocked_by/granted and 'waiting_sessions=0' contains 'waiting', so a free-text match would always be true.
    if [ ! -s "$FA2" ]; then
      SNAP="$LK"
      if printf '%s\n' "$LK" | grep -Eq '^waiting_sessions=[1-9]' && printf '%s\n' "$LK" | grep -Eq '^blocking_pids=[0-9]'; then
        LOCK_SEEN=1
        WAITING_SNAP="$LK"
        break
      fi
    else
      break
    fi
    sleep 0.2
  done
  wait || true
  BG_PIDS=""
  echo "--- db.sh locks snapshot ---"
  if [ "$LOCK_SEEN" = "1" ]; then
    echo "$WAITING_SNAP"
    echo "lock_wait_evidence=waiting_sessions>=1 and blocking_pids recognised in db.sh locks"
  else
    echo "$SNAP"
    echo "lock_wait_evidence=none recognised"
    echo "NOTE: no waiting_sessions>=1 key line was found in the db.sh locks output (timing dependent)."
    echo "NOTE: the balances and the elapsed time of the second transfer below are the evidence instead; this is not a failure."
  fi
  A1_CODE="$(sed -n '1p' "$FA1")"; A1_BODY="$(sed -n '2p' "$FA1")"; A1_TIME="$(sed -n '3p' "$FA1")"
  A2_CODE="$(sed -n '1p' "$FA2")"; A2_BODY="$(sed -n '2p' "$FA2")"; A2_TIME="$(sed -n '3p' "$FA2")"
  echo "holder  (gapMs 2000): HTTP $A1_CODE after ${A1_TIME}s $A1_BODY"
  echo "waiter  (gapMs 0)   : HTTP $A2_CODE after ${A2_TIME}s $A2_BODY"
  if is_num "$A2_TIME" && awk -v t="$A2_TIME" 'BEGIN { exit !(t + 0 < 1.0) }'; then
    echo "NOTE: the second transfer took under 1 s, so it probably did not queue behind the first one this time (timing dependent)."
  fi
  PA_BAL_A="$(acct_balance ACC-A)" || true
  PA_BAL_B="$(acct_balance ACC-B)" || true
  PA_RECON="$(reconcile_ok)" || true
  PA_TOTAL="$(total_balance)" || true
  PA_LEDGER="$(json_num "$(api_get "$BASE_URL/audit/reconciliation" || true)" ledgerEntries)"
  echo "after part A: ACC-A=$PA_BAL_A ACC-B=$PA_BAL_B total=$PA_TOTAL reconcile_ok=$PA_RECON ledger=$PA_LEDGER"

  echo
  echo "-- part B: pool of 3 connections, 8 concurrent transfers of 50000 A to B, each holding its transaction for 1500 ms --"
  restart_app --lab --pool 3 || { echo "restart_app --lab --pool 3 failed"; exit 1; }
  refresh_urls
  wait_ready 60 || { echo "application is not ready after the restart"; exit 1; }
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  lab_transfer "$(idem_key s0310-warm 2)" ACC-A ACC-B 100 '"gapMs":0'
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  stats_reset || { echo "stats reset failed"; exit 1; }
  STATS_B="$(admin_get "$BASE_URL/admin/stats")"
  echo "stats before the squeeze: $STATS_B"
  i=1
  while [ "$i" -le 8 ]; do
    bg_lab ".run/results/s0310-$RUN_ID-b$i.txt" "$(idem_key s0310-sat "$i")" ACC-A ACC-B 50000 '"gapMs":1500'
    i=$((i + 1))
  done
  wait || true
  BG_PIDS=""
  C201=0; C200=0; C503=0; C504=0; COTHER=0; N_DBBUSY=0; N_TRYAGAIN=0
  i=1
  while [ "$i" -le 8 ]; do
    f=".run/results/s0310-$RUN_ID-b$i.txt"
    code="$(sed -n '1p' "$f")"; body="$(sed -n '2p' "$f")"; tsec="$(sed -n '3p' "$f")"
    err="$(json_val "$body" error)"
    echo "request $i: HTTP ${code:-none} error=${err:-none} after ${tsec:-?}s"
    case "$code" in
      201) C201=$((C201 + 1)) ;;
      200) C200=$((C200 + 1)) ;;
      503) C503=$((C503 + 1)) ;;
      504) C504=$((C504 + 1)) ;;
      *) COTHER=$((COTHER + 1)) ;;
    esac
    if [ "$err" = "db_busy" ]; then N_DBBUSY=$((N_DBBUSY + 1)); fi
    if [ "$err" = "try_again" ]; then N_TRYAGAIN=$((N_TRYAGAIN + 1)); fi
    i=$((i + 1))
  done
  COMMITTED=$((C201 + C200))
  echo "summary: committed(201/200)=$COMMITTED 503=$C503 (db_busy=$N_DBBUSY try_again=$N_TRYAGAIN) 504=$C504 other=$COTHER"
  if [ "$((N_DBBUSY + N_TRYAGAIN))" -lt 1 ]; then
    echo "NOTE: no 503 db_busy or try_again was observed; the 8 requests were absorbed by the pool and the row lock this time (timing dependent)."
  fi
  STATS_AFTER="$(admin_get "$BASE_URL/admin/stats")"
  echo "stats after the squeeze: $STATS_AFTER"
  POOL_MAX="$(json_num "$STATS_B" max)"
  PB_BAL_A="$(acct_balance ACC-A)" || true
  PB_RECON="$(reconcile_ok)" || true
  PB_TOTAL="$(total_balance)" || true
  PB_LEDGER="$(json_num "$(api_get "$BASE_URL/audit/reconciliation" || true)" ledgerEntries)"
  echo "after part B: ACC-A=$PB_BAL_A total=$PB_TOTAL reconcile_ok=$PB_RECON ledger=$PB_LEDGER"
  EXPECT_A=$((1000000 - 50000 * COMMITTED))

  echo
  echo "-- part B recovery: after the squeeze one normal transfer must commit and the pool must be free of waiters --"
  # all 8 curls have returned (wait above), so every request is finished; poll (with a deadline) until pool.pending is 0
  if ! wait_pool_idle 15; then
    echo "NOTE: pool.pending did not reach 0 within 15 s after the squeeze."
  fi
  transfer_as "$(idem_key s0310-recover 1)" ACC-A ACC-B 1000
  REC_CODE="$HTTP_CODE"
  echo "recovery transfer: HTTP $REC_CODE $HTTP_BODY"
  STATS_REC="$(admin_get "$BASE_URL/admin/stats")"
  REC_PENDING="$(json_num "$STATS_REC" pending)"
  echo "stats after recovery: $STATS_REC"

  echo
  echo "-- restoring the default application mode --"
  # subshell: restart_app calls die (exit) on failure; inside ( ) the failure becomes a non-zero status that reaches the else branch
  if ( restart_app ); then
    RESTARTED=0
    refresh_urls
    RESTORED="ok"
    echo "default mode restored"
  else
    RESTORED="failed"
    echo "restart_app failed; start the application yourself: bash scripts/start.sh"
  fi

  echo
  echo "== Assertions =="
  echo "-- part A (lock wait) --"
  assert_one_of "A: the lock holder ends 200 or 201" "200 201" "$A1_CODE"
  assert_one_of "A: the waiting transfer ends 200 or 201 (the wait stayed below lock_timeout)" "200 201" "$A2_CODE"
  assert_eq "A: ACC-A = 900000 (two transfers of 50000)" "900000" "$PA_BAL_A"
  assert_eq "A: ACC-B = 1100000" "1100000" "$PA_BAL_B"
  assert_eq "A: ledger entries = 4" "4" "$PA_LEDGER"
  assert_eq "A: reconciliation ok" "true" "$PA_RECON"
  assert_eq "A: total balance 2000000" "2000000" "$PA_TOTAL"
  echo "-- part B (pool of 3) --"
  assert_eq "B: pool.max reported by /admin/stats is 3" "3" "$POOL_MAX"
  assert_ge "B: at least one transfer committed" 1 "$COMMITTED"
  assert_eq "B: no answer outside 200/201/503/504" "0" "$COTHER"
  assert_eq "B: ACC-A = 1000000 - 50000 x committed (refused requests moved no money)" "$EXPECT_A" "$PB_BAL_A"
  assert_eq "B: ledger entries = 2 x committed" "$((COMMITTED * 2))" "$PB_LEDGER"
  assert_eq "B: reconciliation ok" "true" "$PB_RECON"
  assert_eq "B: total balance 2000000" "2000000" "$PB_TOTAL"
  assert_eq "B recovery: a normal transfer after the squeeze answers 201" "201" "$REC_CODE"
  assert_eq "B recovery: pool.pending is 0 (no request still waits for a connection)" "0" "$REC_PENDING"
  assert_eq "default application mode restored" "ok" "$RESTORED"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S03-11.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S03-11
# Title            : JDBC versus JPA - the same contract, the same invariants, counters side by side (REPORT ONLY)
# Business impact  : The team debates "plain SQL or an ORM for the money path?". The business rule does not care: a transfer must be
#                    atomic, idempotent, refuse overdrafts, roll back on failure and keep the books balanced, whichever adapter runs.
#                    This scenario runs the SAME checks against both adapters and prints their counters next to each other, so the
#                    discussion is about evidence (and about what each adapter cannot do), not taste. No performance claim is made.
# Prerequisites    : Java 21, Docker, Maven, ports 20301/20302 free. The scenario RESTARTS the application twice in lab mode (--lab --persistence jdbc,
#                    then --lab --persistence jpa) and restarts it in the default mode (jdbc, no lab) at the end (also on failure or Ctrl-C).
# Working directory: week-03   (run: bash scripts/run-scenario.sh S03-11   or   bash scenarios/S03-11.sh)
# Commands         : for P in jdbc jpa: restart_app --lab --persistence $P, then the contract subset:
#                    healthy transfer (201), replay (200 replayed=true), insufficient funds (422), injected failure AFTER_LEDGER (500, rolled back),
#                    TransferClient --transfers 100 --concurrency 10 --mode mixed (default strategy), and the workloads
#                    OPTIMISTIC and PESSIMISTIC (random-pairs over 10 accounts, 100 transfers, 10 threads), bash scripts/db.sh invariants
# Configuration key to change : pocketbank.persistence (start.sh --persistence jdbc|jpa); the strategy per request (lab mode).
# Assertions       : 2 x 22 + 1 = 45 fixed assertions (22 per adapter, the same list for both, the labels carry the adapter name; the last
#                    one checks that the default mode was restored). All assert correctness and invariants, none a counter or a time.
# Predicted outcome (PREDICTED, not measured): both adapters pass the same contract subset and every invariant check; the counters differ in
#                    detail only (JPA flushes through Hibernate, @Version replaces the hand-written version predicate, PESSIMISTIC_WRITE replaces
#                    SELECT ... FOR UPDATE). UNSAFE_READ_MODIFY_WRITE is not offered by the JPA adapter (400 unsupported_option) and is not part of
#                    this scenario. Statement counts per adapter (pg_stat_statements or SQL logging) are NOT collected here: compare them by enabling
#                    SQL logging by hand (see docs), or read the counters below.
# Diagnostic hypotheses: a contract difference between adapters (for example a replay that is not a replay, or a refusal that writes a row) means
#                    one adapter does not honour the TransferEngine port contract; a broken invariant only on jpa usually points at a flush or
#                    transaction boundary problem (check C-12).
# Fix              : n/a (a comparison). A divergence is fixed in the adapter that deviates from the TransferEngine contract.
# Rollback         : fixture_reset before every sub-run; bash scripts/seed.sh resets it again.
# Cleanup          : the trap restarts the application in default mode (restart_app) and kills background jobs. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): 3 to 6 minutes (three application starts of about 20-60 seconds each plus six workloads).
# Production adaptation: put the business contract in a test suite that runs against every adapter, keep money-moving SQL reviewable (one class), and
#                    compare adapters on correctness first, throughput second, on production-like data.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd docker
OUT="$(result_file S03-11)"
status=0
kvn() { local v; v="$(kv "$1" "$2")"; if is_uint "$v"; then printf '%s' "$v"; else printf '0'; fi; }
count_of() { printf '%s' "$1" | grep -o "$2" | wc -l | tr -d ' ' || true; }
setv() { eval "$1=\$2"; }
getv() { eval "printf '%s' \"\${$1:-}\""; }
{
  BG_PIDS=""
  RESTARTED=0
  scenario_cleanup() {
    kill_background_jobs $BG_PIDS
    # subshell: restart_app calls die (exit), which must not end this trap before the other cleanup is done
    if [ "$RESTARTED" = "1" ]; then ( restart_app ) >/dev/null 2>&1 || true; fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S03-11 JDBC versus JPA: the same contract subset and workloads (lab mode) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  RUN_ID="$(date +%Y%m%d%H%M%S)"

  # run_adapter <jdbc|jpa>: restarts the application with that adapter and stores every result in variables <P>_*.
  run_adapter() {
    local P="$1" co invs recon w strat tag
    echo
    echo "================ adapter: $P ================"
    RESTARTED=1
    restart_app --lab --persistence "$P" || { echo "restart_app --lab --persistence $P failed"; exit 1; }
    refresh_urls
    wait_ready 60 || { echo "application is not ready after the restart ($P)"; exit 1; }
    http_call "$BASE_URL/lab/persistence"
    echo "lab/persistence: HTTP $HTTP_CODE $HTTP_BODY"
    setv "${P}_ACTIVE" "$(json_val "$HTTP_BODY" persistence)"
    fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
    # warm-up (class loading, first connections, Hibernate metadata), then the contract subset on a clean fixture
    w=1
    while [ "$w" -le 3 ]; do
      transfer_as "$(idem_key "s0311-$P-warm" "$w")" ACC-A ACC-B 100
      w=$((w + 1))
    done

    echo "-- [$P] healthy transfer and replay --"
    fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
    transfer_as "$(idem_key "s0311-$P-pay" 1)" ACC-A ACC-B 50000
    echo "transfer: HTTP $HTTP_CODE $HTTP_BODY"
    setv "${P}_HEALTH_CODE" "$HTTP_CODE"
    setv "${P}_HEALTH_REPLAYED" "$(json_val "$HTTP_BODY" replayed)"
    setv "${P}_HEALTH_A" "$(acct_balance ACC-A || true)"
    setv "${P}_HEALTH_B" "$(acct_balance ACC-B || true)"
    transfer_as "$(idem_key "s0311-$P-pay" 1)" ACC-A ACC-B 50000
    echo "replay: HTTP $HTTP_CODE $HTTP_BODY"
    setv "${P}_REPLAY_CODE" "$HTTP_CODE"
    setv "${P}_REPLAY_FLAG" "$(json_val "$HTTP_BODY" replayed)"
    setv "${P}_REPLAY_A" "$(acct_balance ACC-A || true)"

    echo "-- [$P] insufficient funds --"
    fixture_reset 100000 2 >/dev/null || { echo "fixture reset failed"; exit 1; }
    transfer_as "$(idem_key "s0311-$P-poor" 1)" ACC-A ACC-B 150000
    echo "overdraft attempt: HTTP $HTTP_CODE $HTTP_BODY"
    setv "${P}_INS_CODE" "$HTTP_CODE"
    setv "${P}_INS_ERR" "$(json_val "$HTTP_BODY" error)"
    setv "${P}_INS_A" "$(acct_balance ACC-A || true)"
    setv "${P}_INS_LEDGER" "$(json_num "$(api_get "$BASE_URL/audit/reconciliation" || true)" ledgerEntries)"

    echo "-- [$P] injected failure AFTER_LEDGER rolls back --"
    fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
    lab_transfer "$(idem_key "s0311-$P-fail" 1)" ACC-A ACC-B 50000 '"failAt":"AFTER_LEDGER"'
    echo "injected failure: HTTP $HTTP_CODE $HTTP_BODY"
    setv "${P}_INJ_CODE" "$HTTP_CODE"
    setv "${P}_INJ_ERR" "$(json_val "$HTTP_BODY" error)"
    setv "${P}_INJ_A" "$(acct_balance ACC-A || true)"
    setv "${P}_INJ_B" "$(acct_balance ACC-B || true)"
    setv "${P}_INJ_RECON" "$(reconcile_ok)" || true

    echo "-- [$P] 100 concurrent mixed transfers (default strategy) --"
    fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
    stats_reset || { echo "stats reset failed"; exit 1; }
    co="$(run_client --base "$BASE_URL" --transfers 100 --concurrency 10 --mode mixed --accounts 2 --amount 50000 \
      --seed 311 --key-prefix "s0311-$P-mx-$RUN_ID" --expected-total 2000000)" || true
    echo "$co"
    setv "${P}_MIX_TOTALOK" "$(kv "$co" total_ok)"
    setv "${P}_MIX_RECON" "$(reconcile_ok)" || true
    setv "${P}_MIX_ACCOUNTED" "$(( $(kvn "$co" committed) + $(kvn "$co" insufficient) + $(kvn "$co" try_again) ))"
    setv "${P}_MIX_COMMITTED" "$(kvn "$co" committed)"
    setv "${P}_MIX_ELAPSED" "$(kv "$co" elapsed_ms)"
    setv "${P}_MIX_RETRIES" "$(stat retries || true)"

    for strat in OPTIMISTIC PESSIMISTIC; do
      tag="$(printf '%s' "$strat" | cut -c1-3)"   # OPT / PES
      echo "-- [$P] workload $strat (random-pairs, 10 accounts, 100 transfers, 10 threads) --"
      fixture_reset 1000000 10 >/dev/null || { echo "fixture reset failed"; exit 1; }
      stats_reset || { echo "stats reset failed"; exit 1; }
      co="$(run_client --base "$BASE_URL" --transfers 100 --concurrency 10 --mode random-pairs --accounts 10 --amount 1000 \
        --seed 311 --key-prefix "s0311-$P-$tag-$RUN_ID" --expected-total 10000000 \
        --lab-json "\"strategy\":\"$strat\"")" || true
      echo "$co"
      setv "${P}_${tag}_TOTALOK" "$(kv "$co" total_ok)"
      setv "${P}_${tag}_RECON" "$(reconcile_ok)" || true
      setv "${P}_${tag}_COMMITTED" "$(kvn "$co" committed)"
      setv "${P}_${tag}_RETRIES" "$(stat retries || true)"
      setv "${P}_${tag}_CONFLICTS" "$(stat versionConflicts || true)"
      setv "${P}_${tag}_EXHAUSTED" "$(stat exhausted || true)"
      setv "${P}_${tag}_ELAPSED" "$(kv "$co" elapsed_ms)"
    done
    invs="$(db_invariants 2>/dev/null || true)"
    echo "$invs"
    setv "${P}_SQLTRUE" "$(count_of "$invs" '_ok=true')"
    setv "${P}_SQLFALSE" "$(count_of "$invs" '_ok=false')"
  }

  run_adapter jdbc
  run_adapter jpa

  echo
  echo "-- restoring the default application mode --"
  # subshell: restart_app calls die (exit) on failure; inside ( ) the failure becomes a non-zero status that reaches the else branch
  if ( restart_app ); then
    RESTARTED=0
    refresh_urls
    RESTORED="ok"
    echo "default mode restored"
  else
    RESTORED="failed"
    echo "restart_app failed; start the application yourself: bash scripts/start.sh"
  fi

  echo
  echo "== Report: side by side (REPORT ONLY, no performance claim: one laptop, one run each) =="
  printf '%-34s %12s %12s\n' "metric" "jdbc" "jpa"
  for m in MIX_COMMITTED MIX_ELAPSED MIX_RETRIES OPT_COMMITTED OPT_RETRIES OPT_CONFLICTS OPT_EXHAUSTED OPT_ELAPSED \
           PES_COMMITTED PES_RETRIES PES_CONFLICTS PES_EXHAUSTED PES_ELAPSED; do
    printf '%-34s %12s %12s\n' "$m" "$(getv "jdbc_$m")" "$(getv "jpa_$m")"
  done
  echo "MIX = 100 mixed transfers, 2 accounts, default strategy; OPT / PES = OPTIMISTIC / PESSIMISTIC over 10 random pairs. elapsed values are milliseconds."
  echo "Statement counts are not collected by this scenario (no pg_stat_statements assumption)."

  echo
  echo "== Assertions =="
  for P in jdbc jpa; do
    echo "-- adapter $P --"
    assert_eq "[$P] the active adapter is $P" "$P" "$(getv "${P}_ACTIVE")"
    assert_eq "[$P] healthy transfer answers 201" "201" "$(getv "${P}_HEALTH_CODE")"
    assert_eq "[$P] healthy transfer: replayed is false" "false" "$(getv "${P}_HEALTH_REPLAYED")"
    assert_eq "[$P] healthy transfer: ACC-A 950000" "950000" "$(getv "${P}_HEALTH_A")"
    assert_eq "[$P] healthy transfer: ACC-B 1050000" "1050000" "$(getv "${P}_HEALTH_B")"
    assert_eq "[$P] replay answers 200" "200" "$(getv "${P}_REPLAY_CODE")"
    assert_eq "[$P] replay: replayed is true" "true" "$(getv "${P}_REPLAY_FLAG")"
    assert_eq "[$P] replay moved no money (ACC-A still 950000)" "950000" "$(getv "${P}_REPLAY_A")"
    assert_eq "[$P] overdraft answers 422" "422" "$(getv "${P}_INS_CODE")"
    assert_eq "[$P] overdraft error code" "insufficient_funds" "$(getv "${P}_INS_ERR")"
    assert_eq "[$P] overdraft wrote nothing (ledger 0, ACC-A 100000)" "0:100000" "$(getv "${P}_INS_LEDGER"):$(getv "${P}_INS_A")"
    assert_eq "[$P] injected failure answers 500" "500" "$(getv "${P}_INJ_CODE")"
    assert_eq "[$P] injected failure error code" "injected_failure" "$(getv "${P}_INJ_ERR")"
    assert_eq "[$P] injected failure rolled back both balances" "1000000:1000000" "$(getv "${P}_INJ_A"):$(getv "${P}_INJ_B")"
    assert_eq "[$P] reconciliation ok after the injected failure" "true" "$(getv "${P}_INJ_RECON")"
    assert_eq "[$P] concurrent mixed: client total_ok" "true" "$(getv "${P}_MIX_TOTALOK")"
    assert_eq "[$P] concurrent mixed: reconciliation ok" "true" "$(getv "${P}_MIX_RECON")"
    assert_eq "[$P] concurrent mixed: committed + insufficient + try_again accounts for all 100" "100" "$(getv "${P}_MIX_ACCOUNTED")"
    assert_eq "[$P] OPTIMISTIC workload: total_ok and reconciliation ok" "true:true" "$(getv "${P}_OPT_TOTALOK"):$(getv "${P}_OPT_RECON")"
    assert_eq "[$P] PESSIMISTIC workload: total_ok and reconciliation ok" "true:true" "$(getv "${P}_PES_TOTALOK"):$(getv "${P}_PES_RECON")"
    assert_ge "[$P] SQL invariants: at least one *_ok check reported true" 1 "$(getv "${P}_SQLTRUE")"
    assert_eq "[$P] SQL invariants: no *_ok check is false" "0" "$(getv "${P}_SQLFALSE")"
  done
  assert_eq "default application mode restored" "ok" "$RESTORED"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S03-12.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S03-12
# Title            : PostgreSQL versus MongoDB replica-set variant - transactional invariants versus a deliberate partial failure
# Status           : UNVERIFIED. Everything below that touches MongoDB (image, keyfile, replica-set initialisation, driver, transaction
#                    behaviour, the transfer engine, the reconciliation) was generated and never executed (checks C-13, C-14; limitations
#                    16 and 17). No claim here that MongoDB lacks ACID: multi-document transactions work on a replica set.
# Business impact  : Some teams ask "could the ledger live in a document database?". A document store can keep the same invariants when the
#                    debit, the credit, the transfer and the two ledger documents are written in ONE multi-document transaction. Without the
#                    transaction (transactional=false: independent writes) a crash between the debit and the credit leaves money missing
#                    and only the reconciliation notices. This scenario shows both, deterministically.
# Prerequisites    : The MongoDB profile must be running: bash scripts/db-up.sh --mongo   (UNVERIFIED; generates the Mongo secrets under .run/ and
#                    waits for the replica set). If the container pocketbank-w03-mongo is not running, the scenario prints
#                    'SKIPPED: mongo profile not running', records that in its result file, prints NO PASS lines, prints the final line
#                    'scenario_result=SKIPPED assertions=0 failed=0' and exits with status 0 (run-scenario.sh all lists it as SKIPPED, not PASS).
#                    Otherwise: Java 21, Docker, Maven, ports 20301/20302/20303 free. The scenario RESTARTS the application with the mongo adapter
#                    in lab mode itself and restarts it with --persistence jdbc at the end (also on failure or Ctrl-C).
# Working directory: week-03   (run: bash scripts/run-scenario.sh S03-12   or   bash scenarios/S03-12.sh)
# Commands         : restart_app --lab --persistence mongo ; fixture_reset ;
#                    healthy transfer, replay, insufficient funds (all through POST /transfers),
#                    POST /lab/transfers with "failAt":"AFTER_DEBIT" (transactional default: nothing changes),
#                    POST /lab/transfers with "failAt":"AFTER_DEBIT","transactional":false (the debit stays: reconciliation NOT ok),
#                    TransferClient --transfers 100 --concurrency 10 --mode mixed (mongoTransient counter reported),
#                    restart_app --persistence jdbc
# Configuration key to change : pocketbank.persistence=mongo (start.sh --persistence mongo), pocketbank.mongo.uri / database (the password comes
#                    from the environment, never from the URI), request field transactional (lab only).
# Assertions       : 22 fixed assertions: persistence and non-transactional support (2), healthy transfer (4), replay (2), insufficient funds (3),
#                    transactional injected failure (4), non-transactional injected failure (4), concurrent run (2), restoring jdbc (1).
#                    The concurrent run asserts invariants only; the mongoTransient counter and the tally are REPORTED.
# Predicted outcome (UNVERIFIED, PREDICTED): the transactional failure answers 500 injected_failure and both balances stay at 1000000 (the
#                    transaction aborts, nothing becomes visible). The non-transactional failure also answers 500 injected_failure, but the debit
#                    is already written: ACC-A shows 950000, ACC-B 1000000, the total is 1950000 and the ledger is empty, so the reconciliation reports
#                    ok=false (INV-TOTAL and INV-LEDGER broken). That part is deterministic BY CONSTRUCTION (two independent writes, the failure is injected
#                    between them), but it is still unverified until the Mongo engine runs. The concurrent run shows WriteConflict retries
#                    (mongoTransient) on the two hot accounts; some requests may exhaust their attempts (503 try_again, money not moved).
# Diagnostic hypotheses: a failed app start usually means the replica set was not initialised or the keyfile/credentials are wrong (check the application log in
#                    .run/logs and 'bash scripts/db.sh mongo'); a transactional failure that leaves the debit means the session was not used for
#                    all writes; a non-transactional failure that leaves the books balanced means the injection point is after the credit.
# Fix              : keep every write of a transfer inside one ClientSession.withTransaction callback (readConcern snapshot, writeConcern majority), retry
#                    TransientTransactionError, and run the reconciliation as an audit job.
# Rollback         : the fixture reset at the end of the non-transactional part heals the books (it truncates and re-seeds); bash scripts/seed.sh does the same.
# Cleanup          : the trap restarts the application in default mode (jdbc) and kills background jobs. The MongoDB container keeps running: bash scripts/reset.sh --yes removes it.
# Expected runtime (ESTIMATE): 2 to 4 minutes (two application starts), or one second when the scenario is skipped.
# Production adaptation: a document database can hold a ledger only with multi-document transactions (replica set), a dedicated least-privilege role (not root),
#                    an immutable append-only ledger enforced by permissions, and the same reconciliation job; weigh that against what a relational schema gives for free.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd docker
OUT="$(result_file S03-12)"
status=0
{
  BG_PIDS=""
  RESTARTED=0
  scenario_cleanup() {
    kill_background_jobs $BG_PIDS
    # subshell: restart_app calls die (exit), which must not end this trap before the other cleanup is done
    if [ "$RESTARTED" = "1" ]; then ( restart_app ) >/dev/null 2>&1 || true; fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S03-12 PostgreSQL versus MongoDB replica-set variant (UNVERIFIED) =="
  MONGO_RUNNING="$(docker inspect --format '{{.State.Running}}' pocketbank-w03-mongo 2>/dev/null || true)"
  if [ "$MONGO_RUNNING" != "true" ]; then
    echo "SKIPPED: mongo profile not running"
    echo "S03-12 was skipped: the container pocketbank-w03-mongo is not running (state: ${MONGO_RUNNING:-absent}). No assertion was evaluated and no PASS line is printed."
    echo "To run it: bash scripts/db-up.sh --mongo   (UNVERIFIED), then bash scenarios/S03-12.sh"
    # machine-readable verdict: SKIPPED is neither PASS nor FAIL (scripts/run-scenario.sh all lists it as SKIPPED)
    echo "scenario_result=SKIPPED assertions=0 failed=0"
    exit 0
  fi
  echo "Expectations are PREDICTIONS and the whole MongoDB variant is UNVERIFIED; the measured values below are what this run produced."
  RUN_ID="$(date +%Y%m%d%H%M%S)"
  RESTARTED=1
  restart_app --lab --persistence mongo || { echo "restart_app --lab --persistence mongo failed (is the replica set initialised? see .run/logs and scripts/db.sh mongo)"; exit 1; }
  refresh_urls
  wait_ready 90 || { echo "application is not ready after the restart with the mongo adapter"; exit 1; }
  http_call "$BASE_URL/lab/persistence"
  LABP="$HTTP_BODY"
  echo "lab/persistence: HTTP $HTTP_CODE $LABP"
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  # warm-up (driver connections, first transaction), then a clean fixture
  w=1
  while [ "$w" -le 3 ]; do
    transfer_as "$(idem_key s0312-warm "$w")" ACC-A ACC-B 100
    w=$((w + 1))
  done

  echo
  echo "-- step 1: healthy transfer and replay --"
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  transfer_as "$(idem_key s0312-pay 1)" ACC-A ACC-B 50000
  H_CODE="$HTTP_CODE"; H_BODY="$HTTP_BODY"
  echo "transfer: HTTP $H_CODE $H_BODY"
  H_A="$(acct_balance ACC-A)" || true
  H_B="$(acct_balance ACC-B)" || true
  echo "balances: ACC-A=$H_A ACC-B=$H_B"
  transfer_as "$(idem_key s0312-pay 1)" ACC-A ACC-B 50000
  R_CODE="$HTTP_CODE"; R_BODY="$HTTP_BODY"
  echo "replay: HTTP $R_CODE $R_BODY"

  echo
  echo "-- step 2: insufficient funds --"
  fixture_reset 100000 2 >/dev/null || { echo "fixture reset failed"; exit 1; }
  transfer_as "$(idem_key s0312-poor 1)" ACC-A ACC-B 150000
  I_CODE="$HTTP_CODE"; I_BODY="$HTTP_BODY"
  echo "overdraft attempt: HTTP $I_CODE $I_BODY"
  I_A="$(acct_balance ACC-A)" || true
  I_RECON="$(reconcile_ok)" || true
  echo "ACC-A=$I_A reconcile_ok=$I_RECON"

  echo
  echo "-- step 3: injected failure AFTER_DEBIT, transactional default (nothing may change) --"
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  lab_transfer "$(idem_key s0312-tx 1)" ACC-A ACC-B 50000 '"failAt":"AFTER_DEBIT"'
  T_CODE="$HTTP_CODE"; T_BODY="$HTTP_BODY"
  echo "transactional failure: HTTP $T_CODE $T_BODY"
  T_A="$(acct_balance ACC-A)" || true
  T_B="$(acct_balance ACC-B)" || true
  T_RECON="$(reconcile_ok)" || true
  echo "ACC-A=$T_A ACC-B=$T_B reconcile_ok=$T_RECON"

  echo
  echo "-- step 4: injected failure AFTER_DEBIT with \"transactional\":false (the debit stays; the books are broken ON PURPOSE) --"
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  lab_transfer "$(idem_key s0312-nontx 1)" ACC-A ACC-B 50000 '"failAt":"AFTER_DEBIT","transactional":false'
  N_CODE="$HTTP_CODE"; N_BODY="$HTTP_BODY"
  echo "non-transactional failure: HTTP $N_CODE $N_BODY"
  N_A="$(acct_balance ACC-A)" || true
  N_B="$(acct_balance ACC-B)" || true
  # reconcile_state (true | false | unavailable): the assertion below needs a DEFINITE false; a failed request is 'unavailable' and fails it
  N_RECON="$(reconcile_state)" || true
  N_TOTAL="$(total_balance)" || true
  echo "reconciliation: $(api_get "$BASE_URL/audit/reconciliation" || true)"
  echo "ACC-A=$N_A ACC-B=$N_B total=$N_TOTAL reconcile_state=$N_RECON"
  if [ "$N_RECON" = "unavailable" ]; then
    echo "NOTE: GET /audit/reconciliation was unavailable (failed request or no report): the 'reconciliation is NOT ok' assertion below FAILS instead of being counted as reproduced."
  fi
  # heal the books for the next step (the reset truncates the ledger and re-seeds the accounts)
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }

  echo
  echo "-- step 5: 100 concurrent mixed transfers (transactional default) --"
  stats_reset || { echo "stats reset failed"; exit 1; }
  CLIENT_OUT="$(run_client --base "$BASE_URL" --transfers 100 --concurrency 10 --mode mixed --accounts 2 --amount 50000 \
    --seed 312 --key-prefix "s0312-mx-$RUN_ID" --expected-total 2000000)" || true
  echo "$CLIENT_OUT"
  C_RECON="$(reconcile_ok)" || true
  MONGO_TRANSIENT="$(stat mongoTransient || true)"
  EXHAUSTED="$(stat exhausted || true)"
  echo "reconcile_ok=$C_RECON mongoTransient=$MONGO_TRANSIENT exhausted=$EXHAUSTED"
  echo "REPORT: committed=$(kv_or_zero "$CLIENT_OUT" committed) insufficient=$(kv_or_zero "$CLIENT_OUT" insufficient) try_again=$(kv_or_zero "$CLIENT_OUT" try_again) attempts_total=$(kv "$CLIENT_OUT" attempts_total) elapsed_ms=$(kv "$CLIENT_OUT" elapsed_ms) (REPORT ONLY, no performance claim)"

  echo
  echo "-- restoring the default adapter (jdbc) --"
  # subshell: restart_app calls die (exit) on failure; inside ( ) the failure becomes a non-zero status that reaches the else branch
  if ( restart_app --persistence jdbc ); then
    RESTARTED=0
    refresh_urls
    RESTORED="ok"
    echo "jdbc adapter restored"
  else
    RESTORED="failed"
    echo "restart_app --persistence jdbc failed; start the application yourself: bash scripts/start.sh"
  fi

  echo
  echo "== Assertions (all UNVERIFIED until the Mongo variant has been executed) =="
  assert_eq "the active adapter is mongo" "mongo" "$(json_val "$LABP" persistence)"
  assert_eq "the mongo adapter supports non-transactional writes" "true" "$(json_val "$LABP" supportsNonTransactional)"
  assert_eq "healthy transfer answers 201" "201" "$H_CODE"
  assert_eq "healthy transfer: replayed is false" "false" "$(json_val "$H_BODY" replayed)"
  assert_eq "healthy transfer: ACC-A 950000" "950000" "$H_A"
  assert_eq "healthy transfer: ACC-B 1050000" "1050000" "$H_B"
  assert_eq "replay answers 200" "200" "$R_CODE"
  assert_eq "replay: replayed is true" "true" "$(json_val "$R_BODY" replayed)"
  assert_eq "overdraft answers 422" "422" "$I_CODE"
  assert_eq "overdraft error code" "insufficient_funds" "$(json_val "$I_BODY" error)"
  assert_eq "overdraft changed nothing (ACC-A 100000)" "100000" "$I_A"
  assert_eq "transactional injected failure answers 500" "500" "$T_CODE"
  assert_eq "transactional injected failure: error code" "injected_failure" "$(json_val "$T_BODY" error)"
  assert_eq "transactional injected failure: balances unchanged" "1000000:1000000" "$T_A:$T_B"
  assert_eq "transactional injected failure: reconciliation ok" "true" "$T_RECON"
  assert_eq "non-transactional injected failure answers 500" "500" "$N_CODE"
  assert_eq "non-transactional: the debit stayed (ACC-A 950000, ACC-B 1000000)" "950000:1000000" "$N_A:$N_B"
  assert_eq "non-transactional: reconciliation state is false, i.e. a definite NOT ok (INV-LEDGER / INV-TOTAL broken; unavailable fails)" "false" "$N_RECON"
  assert_ne "non-transactional: the total is no longer 2000000 (INV-TOTAL broken)" "2000000" "$N_TOTAL"
  assert_eq "concurrent run: reconciliation ok" "true" "$C_RECON"
  assert_eq "concurrent run: client total_ok" "true" "$(kv "$CLIENT_OUT" total_ok)"
  assert_eq "default adapter (jdbc) restored" "ok" "$RESTORED"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scripts/_mvn.sh`

`````bash
#!/usr/bin/env bash
# _mvn.sh - runs Maven inside the project folder, preferring a Maven Wrapper when one has been generated.
#
# Usage (from week-03):  bash scripts/_mvn.sh <maven arguments>
#   bash scripts/_mvn.sh -q -Dmaven.test.skip=true package     (also skips test COMPILATION; lib.sh uses exactly this)
#
# No wrapper is committed (binary wrapper files are never fabricated). Generate it once on the Mac, after checking
# 'mvn -v' prints Maven 3.9.x on Java 21:  mvn -N wrapper:wrapper -Dmaven=3.9.9   (see docs/02-SETUP.md).
set -euo pipefail
PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$PROJECT_DIR"
if [ -f "./mvnw" ]; then
  echo "[pocketbank] using the Maven Wrapper ./mvnw" >&2
  exec bash ./mvnw "$@"
fi
if ! command -v mvn >/dev/null 2>&1; then
  echo "[pocketbank] ERROR: Maven (mvn) was not found on PATH and there is no ./mvnw" >&2
  exit 1
fi
echo "[pocketbank] using installed Maven: $(command -v mvn)" >&2
exec mvn "$@"
`````

## `scripts/db-up.sh`

`````bash
#!/usr/bin/env bash
# db-up.sh - starts the PostgreSQL 16 container of this project (and, with --mongo, the MongoDB 7 replica-set container) and
# waits until it is healthy. Idempotent.
#
# Usage (from week-03):  bash scripts/db-up.sh [--mongo]
# What it does:
#   1. needs docker and the 'docker compose' v2 plugin
#   2. generates .run/db-admin-password and .run/db-app-password (32 random letters and digits, mode 600) ONLY when they
#      do not exist yet; they are reused until 'bash scripts/reset.sh --yes'
#   3. exports PB_DB_ADMIN_PASSWORD and PB_DB_PASSWORD for compose (environment only, never a command line)
#   4. docker compose -p pocketbank-w03 -f compose.yaml up -d db
#   5. waits at most 90 seconds for the container health check, then proves the application role can log in with its password
#      (psql to the compose service name 'db' inside the container: a non-loopback address, so pg_hba does not trust it)
#   --mongo (UNVERIFIED, checks C-13 and C-14): additionally
#   6. generates .run/mongo-root-password (32 letters and digits) and .run/mongo-keyfile-content (random base64, 64 characters),
#      both mode 600 and only when missing, and exports PB_MONGO_ROOT_PASSWORD and PB_MONGO_KEYFILE_CONTENT
#   7. docker compose -p pocketbank-w03 -f compose.yaml --profile mongo up -d
#   8. waits at most 150 seconds until the replica set rs0 reports PRIMARY (the helper db/mongo/init-replset.sh, run inside the
#      container, initiates the set once and exits 0 only for PRIMARY)
# It fails clearly when port 20302 (20303 with --mongo) is already used by something that is not this project's container.
#
# SECURITY: the container environment (and therefore 'docker inspect pocketbank-w03-db' and '-mongo') shows the passwords and the
# keyfile content to anyone who can run docker on this machine. Treat .run/ as sensitive. The init scripts only run on the FIRST
# start with an empty volume: if you delete .run/ by hand but keep the volume, the new passwords will not match and the login
# check fails - use reset.sh --yes instead.
set -euo pipefail
umask 077
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

# usage: prints the whole header block (line 2 up to the line before 'set -euo pipefail'), SECURITY paragraph included.
usage() { awk 'NR > 1 && /^set -euo pipefail/ { exit } NR > 1 { print }' "$0"; }

WITH_MONGO="false"
case "${1:-}" in
  '') ;;
  --mongo) WITH_MONGO="true" ;;
  -h|--help) usage; exit 0 ;;
  *) usage >&2; die "unknown option: $1" ;;
esac
[ $# -le 1 ] || die "at most one option is accepted"

need_docker
mkdir -p "$RUN_DIR"

# random_secret: 32 letters and digits. 'head' closes the pipe early, which kills 'tr' with SIGPIPE; under 'pipefail' that
# would abort the script, so the pipeline runs in a subshell with pipefail switched off.
random_secret() {
  ( set +o pipefail; LC_ALL=C tr -dc 'A-Za-z0-9' < /dev/urandom | head -c 32 )
}

# random_keyfile: 64 base64 characters (openssl rand -base64 48 gives exactly 64 plus a newline, removed here). Without openssl,
# 64 random letters and digits (a subset of the base64 alphabet, which is all mongod's keyfile format asks for, 6..1024 chars).
random_keyfile() {
  local s=""
  if command -v openssl >/dev/null 2>&1; then
    s="$(openssl rand -base64 48 | tr -d '\n\r ')"
  fi
  if [ "${#s}" -lt 32 ]; then
    s="$( ( set +o pipefail; LC_ALL=C tr -dc 'A-Za-z0-9' < /dev/urandom | head -c 64 ) )"
  fi
  printf '%s' "$s"
}

ensure_secret_file() { # file kind(password|keyfile)
  local f="$1" kind="$2" s
  if [ -s "$f" ]; then
    chmod 600 "$f"
    return 0
  fi
  if [ "$kind" = "keyfile" ]; then
    s="$(random_keyfile)"
    [ "${#s}" -ge 32 ] || die "could not generate a random keyfile (got ${#s} characters)"
  else
    s="$(random_secret)"
    [ "${#s}" -eq 32 ] || die "could not generate a random password (got ${#s} characters)"
  fi
  printf '%s' "$s" > "$f"
  chmod 600 "$f"
  log "generated $(basename "$f") (mode 600; never printed)"
}

# bounded <seconds> <command...>: runs the command in the background and abandons it after <seconds>, so a hung
# 'docker compose exec' can never block this script for ever. Output is discarded. Returns the command's status, or 1 on timeout.
bounded() {
  local limit="$1" pid i=0
  shift
  ( "$@" >/dev/null 2>&1 ) &
  pid=$!
  while kill -0 "$pid" 2>/dev/null; do
    if [ "$i" -ge "$limit" ]; then
      kill "$pid" 2>/dev/null || true
      wait "$pid" 2>/dev/null || true
      return 1
    fi
    i=$((i + 1))
    sleep 1
  done
  wait "$pid"
}

wait_healthy() { # container seconds -> returns 0 when healthy
  local c="$1" limit="$2" i=0 h=""
  while [ "$i" -lt "$limit" ]; do
    h="$(docker inspect --format '{{.State.Health.Status}}' "$c" 2>/dev/null || true)"
    if [ "$h" = "healthy" ]; then return 0; fi
    if [ "$(docker inspect --format '{{.State.Running}}' "$c" 2>/dev/null || true)" = "false" ]; then
      docker logs --tail 20 "$c" >&2 || true
      die "the container $c stopped during start-up (log above)"
    fi
    i=$((i + 1))
    sleep 1
  done
  docker logs --tail 20 "$c" >&2 || true
  die "the container $c did not become healthy within $limit seconds (last status: ${h:-none})"
}

ensure_secret_file "$RUN_DIR/db-admin-password" password
ensure_secret_file "$RUN_DIR/db-app-password" password
load_db_passwords

if [ "$WITH_MONGO" = "true" ]; then
  ensure_secret_file "$RUN_DIR/mongo-root-password" password
  ensure_secret_file "$RUN_DIR/mongo-keyfile-content" keyfile
  PB_MONGO_ROOT_PASSWORD="$(cat "$RUN_DIR/mongo-root-password")"
  PB_MONGO_KEYFILE_CONTENT="$(cat "$RUN_DIR/mongo-keyfile-content")"
  [ -n "$PB_MONGO_ROOT_PASSWORD" ] && [ -n "$PB_MONGO_KEYFILE_CONTENT" ] || die "empty mongo secret file in .run/"
  export PB_MONGO_ROOT_PASSWORD PB_MONGO_KEYFILE_CONTENT
fi

if [ "$(db_container_running)" != "true" ]; then
  if port_in_use "$DB_PORT"; then
    die "port $DB_PORT on 127.0.0.1 is already in use by something that is not the $DB_CONTAINER container. Free it (for example stop the other PostgreSQL) and retry."
  fi
fi
if [ "$WITH_MONGO" = "true" ] && [ "$(mongo_container_running)" != "true" ]; then
  if port_in_use "$MONGO_PORT"; then
    die "port $MONGO_PORT on 127.0.0.1 is already in use by something that is not the $MONGO_CONTAINER container. Free it and retry."
  fi
fi

log "starting the database: docker compose -p $COMPOSE_PROJECT up -d db"
dc up -d db >/dev/null || die "docker compose up failed (see the message above; is Docker Desktop running?)"
wait_healthy "$DB_CONTAINER" 90

# Password-verifying login check: dc_exec_psql connects to the compose service name (-h db), which inside the container resolves to
# the container's own non-loopback address. The image's default pg_hba trusts the unix socket AND 127.0.0.1, so a loopback login would
# succeed with any password and could not detect a stale volume; any other address uses SCRAM, so a wrong password fails here.
# (The password is set inside the container by the sh -c wrapper in lib.sh; nothing secret is on a command line.)
if ! bounded 30 dc_exec_psql -q -At -c 'SELECT 1'; then
  die "the database is healthy but the application role could not log in with .run/db-app-password (or the check timed out). Either the init script db/init/10-roles-and-schemas.sh failed on the first start (see: docker logs $DB_CONTAINER), or the volume is stale and was initialised with older passwords. Remedy: bash scripts/reset.sh --yes, then start again."
fi
log "database ready: 127.0.0.1:$DB_PORT database pocketbank (container $DB_CONTAINER, schemas pocketbank, pocketbank_test)"

if [ "$WITH_MONGO" = "true" ]; then
  log "UNVERIFIED: starting MongoDB 7 as a single-node replica set rs0 (docker compose --profile mongo up -d); first start can take a minute"
  dc --profile mongo up -d >/dev/null || die "docker compose --profile mongo up failed (see the message above)"
  # The helper db/mongo/init-replset.sh initiates the set when needed and exits 0 only for PRIMARY, so polling it IS the wait.
  i=0
  ok="false"
  while [ "$i" -lt 150 ]; do
    if [ "$(mongo_container_running)" = "false" ]; then
      docker logs --tail 20 "$MONGO_CONTAINER" >&2 || true
      die "the mongo container stopped during start-up (log above)"
    fi
    if [ "$(mongo_container_running)" = "true" ] && bounded 20 dc --profile mongo exec -T mongo sh /pb-mongo/init-replset.sh; then
      ok="true"
      break
    fi
    i=$((i + 5))
    sleep 5
  done
  if [ "$ok" != "true" ]; then
    docker logs --tail 30 "$MONGO_CONTAINER" >&2 || true
    die "the replica set rs0 did not report PRIMARY within 150 seconds (UNVERIFIED path; see the log above and docs/17-VERIFICATION.md check C-13)"
  fi
  log "UNVERIFIED: replica set rs0 reports PRIMARY: 127.0.0.1:$MONGO_PORT (container $MONGO_CONTAINER, user pb_mongo_admin, secrets in .run/)"
fi
`````

## `scripts/db.sh`

`````bash
#!/usr/bin/env bash
# db.sh - looks into the PocketBank databases through psql / mongosh INSIDE the project's own containers.
#
# Usage (from week-03):
#   bash scripts/db.sh psql [--schema NAME] [-- <psql arguments>]
#                                      psql as role pocketbank_app on database pocketbank; with no arguments and a terminal it is
#                                      interactive; SQL can also be piped in or given with -- -c '...'. The session search_path is
#                                      NAME (pocketbank | pocketbank_test; default pocketbank), so unqualified table names resolve there.
#   bash scripts/db.sh activity        pg_stat_activity of database pocketbank (pid, application, state, wait event, running time, first
#                                      80 characters of the query) plus the keys app_connections=N active_sessions=N waiting_sessions=N
#                                      (application sessions only: psql sessions, the helper of this script, are excluded)
#   bash scripts/db.sh invariants [SCHEMA]
#                                      checks INV-TOTAL, INV-LEDGER, INV-PAIRED and INV-NONNEG with SQL against SCHEMA (pocketbank |
#                                      pocketbank_test; default pocketbank), prints one PASS or FAIL line each plus the keys schema=,
#                                      inv_total_ok=, inv_ledger_ok=, inv_paired_ok=, inv_nonneg_ok=, and exits non-zero when one fails
#   bash scripts/db.sh plan [SCHEMA]   EXPLAIN (ANALYZE, BUFFERS) of  SELECT * FROM <table> WHERE account_id = 'PL-0007' ORDER BY id DESC
#                                      LIMIT 20  for plan_entries_noidx and plan_entries_idx (run scripts/seed-plan-lab.sh first)
#   bash scripts/db.sh locks           waiting sessions and the pids that block them, then pg_locks joined with pg_stat_activity
#                                      (database pocketbank, other sessions only), plus the keys waiting_sessions=N blocking_pids=LIST
#   bash scripts/db.sh mongo [-- <JavaScript to run>]
#                                      mongosh INSIDE the mongo container (UNVERIFIED, C-13/C-14), database pocketbank, authenticated as
#                                      pb_mongo_admin by a script that reads the password from the container's own environment (see
#                                      SECURITY). With a terminal and no JavaScript: an interactive shell. With JavaScript (one string, for
#                                      example -- 'printjson(db.accounts.find().toArray())'): that code is run and the shell exits. With
#                                      neither: prints the collection names. Start the container with db-up.sh --mongo.
# A leading '--schema NAME' (before the subcommand) is accepted for psql, invariants and plan.
#
# SECURITY: nothing here puts the database password on a host command line or in the host environment. The script runs 'sh -c' INSIDE
# the container through 'docker compose exec'; for psql the password comes from the container's own PB_DB_PASSWORD (set by compose.yaml)
# for that one process, and PGOPTIONS=-csearch_path=<validated schema>. psql connects over TCP to the compose service name (-h db inside
# the container, a non-loopback address that pg_hba does not trust) so the password is genuinely verified. mongosh is started WITHOUT
# credentials and authenticates from JavaScript, db.getSiblingDB("admin").auth("pb_mongo_admin", process.env.MONGO_INITDB_ROOT_PASSWORD),
# so the Mongo root password is on NO command line (host or container); UNVERIFIED that mongosh exposes process.env and honours auth() on a
# connection started this way (check C-13). The JavaScript text you pass is visible on the container command line, so never put a
# secret in it. Every docker command uses -p pocketbank-w03.
# Reading other sessions' SQL needs the pg_monitor role that db/init/10-roles-and-schemas.sh grants to pocketbank_app.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

usage() { awk 'NR > 1 && /^set -euo pipefail/ { exit } NR > 1 { print }' "$0"; }

SCHEMA_ARG=""
if [ "${1:-}" = "--schema" ]; then
  [ $# -ge 2 ] || die "--schema needs a value: pocketbank or pocketbank_test"
  SCHEMA_ARG="$2"
  shift 2
fi
SUB="${1:-}"
case "$SUB" in
  ''|-h|--help) usage; [ -n "$SUB" ] && exit 0; exit 1 ;;
  psql|activity|invariants|plan|locks|mongo) shift ;;
  *) usage >&2; die "unknown subcommand: $SUB" ;;
esac

# pick_schema [positional candidate]: sets SCHEMA from the candidate, else from a leading --schema, else pocketbank. The value is
# whitelisted because it is interpolated into SQL and into the search_path.
pick_schema() {
  SCHEMA="${1:-${SCHEMA_ARG:-pocketbank}}"
  case "$SCHEMA" in
    pocketbank|pocketbank_test) ;;
    *) die "schema must be one of: pocketbank, pocketbank_test" ;;
  esac
}

need_docker
if [ "$SUB" = "mongo" ]; then
  # compose interpolates the WHOLE compose.yaml, so even 'exec mongo' needs PB_DB_ADMIN_PASSWORD and PB_DB_PASSWORD to be set
  # (the real values when .run/ has them, else a non-secret parse-only marker); dc exports the two Mongo variables itself.
  load_db_passwords_for_teardown
  [ "$(mongo_container_running)" = "true" ] || die "the mongo container $MONGO_CONTAINER is not running: bash scripts/db-up.sh --mongo (UNVERIFIED path)"
else
  load_db_passwords
  [ "$(db_container_running)" = "true" ] || die "the database container $DB_CONTAINER is not running: bash scripts/db-up.sh"
fi

DB_SCHEMA="pocketbank"   # search_path of the psql session (the environment is ignored); changed only through --schema

case "$SUB" in
  psql)
    if [ "${1:-}" = "--schema" ]; then
      [ $# -ge 2 ] || die "--schema needs a value: pocketbank or pocketbank_test"
      SCHEMA_ARG="$2"
      shift 2
    fi
    pick_schema ""
    DB_SCHEMA="$SCHEMA"
    if [ "${1:-}" = "--" ]; then shift; fi
    if [ $# -eq 0 ] && [ -t 0 ] && [ -t 1 ]; then DB_INTERACTIVE=1; fi
    dc_exec_psql "$@"
    ;;

  activity)
    dc_exec_psql -q <<'EOSQL'
\pset footer off
SELECT pid, application_name AS app, state, wait_event_type, wait_event,
       now() - query_start AS running_for, left(query, 80) AS query
  FROM pg_stat_activity
 WHERE datname = 'pocketbank' AND pid <> pg_backend_pid() AND backend_type = 'client backend'
 ORDER BY query_start NULLS LAST;
\pset format unaligned
\pset tuples_only on
SELECT 'app_connections=' || count(*)
  FROM pg_stat_activity
 WHERE datname = 'pocketbank' AND usename = 'pocketbank_app' AND application_name <> 'psql'
   AND pid <> pg_backend_pid() AND backend_type = 'client backend';
SELECT 'active_sessions=' || count(*)
  FROM pg_stat_activity
 WHERE datname = 'pocketbank' AND usename = 'pocketbank_app' AND application_name <> 'psql'
   AND pid <> pg_backend_pid() AND backend_type = 'client backend' AND state = 'active';
SELECT 'waiting_sessions=' || count(*)
  FROM pg_stat_activity
 WHERE datname = 'pocketbank' AND usename = 'pocketbank_app' AND application_name <> 'psql'
   AND pid <> pg_backend_pid() AND backend_type = 'client backend' AND wait_event_type = 'Lock';
EOSQL
    ;;

  invariants)
    pick_schema "${1:-}"
    # The SQL goes into a variable first (read -d ''), because a here-document containing quotes and parentheses inside $( )
    # is parsed badly by macOS bash 3.2.
    IFS= read -r -d '' SQL <<EOSQL || true
SELECT
  (SELECT COALESCE(sum(balance_minor), 0) FROM $SCHEMA.accounts),
  (SELECT COALESCE(sum(opening_minor), 0) FROM $SCHEMA.accounts),
  (SELECT count(*) FROM $SCHEMA.accounts WHERE balance_minor < 0),
  (SELECT count(*) FROM $SCHEMA.accounts a
    WHERE a.opening_minor
          + COALESCE((SELECT sum(e.amount_minor) FROM $SCHEMA.ledger_entries e WHERE e.account_id = a.id AND e.direction = 'CREDIT'), 0)
          - COALESCE((SELECT sum(e.amount_minor) FROM $SCHEMA.ledger_entries e WHERE e.account_id = a.id AND e.direction = 'DEBIT'), 0)
          <> a.balance_minor),
  (SELECT count(*) FROM $SCHEMA.transfers t
    WHERE NOT (
      (SELECT count(*) FROM $SCHEMA.ledger_entries e
        WHERE e.transfer_id = t.id AND e.direction = 'DEBIT' AND e.account_id = t.from_account AND e.amount_minor = t.amount_minor) = 1
      AND (SELECT count(*) FROM $SCHEMA.ledger_entries e
        WHERE e.transfer_id = t.id AND e.direction = 'CREDIT' AND e.account_id = t.to_account AND e.amount_minor = t.amount_minor) = 1
      AND (SELECT count(*) FROM $SCHEMA.ledger_entries e WHERE e.transfer_id = t.id) = 2)),
  (SELECT count(*) FROM $SCHEMA.accounts),
  (SELECT count(*) FROM $SCHEMA.transfers);
EOSQL
    ROW="$(printf '%s\n' "$SQL" | dc_exec_psql -q -At -F '|')" || die "the invariant query failed (is the schema initialised? start the app once so schema.sql runs)"
    [ -n "$ROW" ] || die "the invariant query returned no row"
    IFS='|' read -r SUM_BAL SUM_OPEN NEG LEDGER_BAD UNPAIRED ACCTS TRANSFERS <<<"$ROW"
    is_uint "$SUM_BAL" && is_uint "$SUM_OPEN" && is_uint "$NEG" && is_uint "$LEDGER_BAD" && is_uint "$UNPAIRED" && is_uint "$ACCTS" && is_uint "$TRANSFERS" \
      || die "unexpected query result: $ROW"
    [ "$ACCTS" -gt 0 ] || die "no accounts in schema $SCHEMA: start the app once (it seeds the fixture) or run bash scripts/seed.sh"
    echo "schema=$SCHEMA"
    echo "accounts=$ACCTS"
    echo "transfers=$TRANSFERS"
    T_OK="false"; L_OK="false"; P_OK="false"; N_OK="false"
    if [ "$SUM_BAL" = "$SUM_OPEN" ]; then
      T_OK="true"; pass "INV-TOTAL sum of balances $SUM_BAL equals sum of opening balances $SUM_OPEN"
    else
      fail "INV-TOTAL sum of balances $SUM_BAL differs from sum of opening balances $SUM_OPEN"
    fi
    if [ "$LEDGER_BAD" = "0" ]; then
      L_OK="true"; pass "INV-LEDGER every account: opening + credits - debits = balance"
    else
      fail "INV-LEDGER $LEDGER_BAD account(s) where opening + credits - debits differs from the balance"
    fi
    if [ "$UNPAIRED" = "0" ]; then
      P_OK="true"; pass "INV-PAIRED every transfer has exactly one DEBIT and one CREDIT entry of its amount"
    else
      fail "INV-PAIRED $UNPAIRED transfer(s) without exactly one matching DEBIT and one matching CREDIT entry"
    fi
    if [ "$NEG" = "0" ]; then
      N_OK="true"; pass "INV-NONNEG no account balance below zero"
    else
      fail "INV-NONNEG $NEG account(s) with a negative balance"
    fi
    echo "inv_total_ok=$T_OK"
    echo "inv_ledger_ok=$L_OK"
    echo "inv_paired_ok=$P_OK"
    echo "inv_nonneg_ok=$N_OK"
    if [ "$FAIL_COUNT" -eq 0 ]; then exit 0; fi
    exit 1
    ;;

  plan)
    pick_schema "${1:-}"
    DB_SCHEMA="$SCHEMA"
    echo "== EXPLAIN (ANALYZE, BUFFERS) in schema $SCHEMA, statement: SELECT * FROM <table> WHERE account_id = 'PL-0007' ORDER BY id DESC LIMIT 20 =="
    echo "== SELECT statements only: nothing is changed. The planner's choice can vary with the data and the server (UNVERIFIED, C-10). =="
    IFS= read -r -d '' SQL <<'EOSQL' || true
\echo
\echo -- plan for plan_entries_noidx (table WITHOUT an index on account_id)
EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM plan_entries_noidx WHERE account_id = 'PL-0007' ORDER BY id DESC LIMIT 20;
\echo
\echo -- plan for plan_entries_idx (table WITH the index plan_entries_idx_account on (account_id, id desc))
EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM plan_entries_idx WHERE account_id = 'PL-0007' ORDER BY id DESC LIMIT 20;
EOSQL
    printf '%s\n' "$SQL" | dc_exec_psql -q || die "the plan query failed: are the plan lab tables there? run: bash scripts/seed-plan-lab.sh"
    ;;

  locks)
    dc_exec_psql -q <<'EOSQL'
\pset footer off
\echo -- sessions that wait for a lock, and the pids that block them
SELECT a.pid AS waiting_pid, pg_blocking_pids(a.pid) AS blocked_by, a.state, a.wait_event_type, a.wait_event,
       now() - a.query_start AS waiting_for, left(a.query, 60) AS query
  FROM pg_stat_activity a
 WHERE a.datname = 'pocketbank' AND a.pid <> pg_backend_pid() AND cardinality(pg_blocking_pids(a.pid)) > 0
 ORDER BY a.query_start;
\echo -- locks held or awaited (pg_locks joined with pg_stat_activity)
SELECT a.pid, l.locktype, l.mode, l.granted,
       COALESCE(l.relation::regclass::text, '-') AS relation,
       a.state, a.wait_event_type, a.wait_event, left(a.query, 60) AS query
  FROM pg_locks l
  JOIN pg_stat_activity a ON a.pid = l.pid
 WHERE a.datname = 'pocketbank' AND a.pid <> pg_backend_pid()
   AND l.locktype IN ('relation', 'transactionid', 'tuple', 'advisory')
 ORDER BY l.granted, a.pid;
\pset format unaligned
\pset tuples_only on
SELECT 'waiting_sessions=' || count(*)
  FROM pg_stat_activity a
 WHERE a.datname = 'pocketbank' AND a.pid <> pg_backend_pid() AND cardinality(pg_blocking_pids(a.pid)) > 0;
SELECT 'blocking_pids=' || COALESCE(string_agg(DISTINCT p::text, ','), '')
  FROM (SELECT unnest(pg_blocking_pids(a.pid)) AS p
          FROM pg_stat_activity a
         WHERE a.datname = 'pocketbank' AND a.pid <> pg_backend_pid()) x;
EOSQL
    ;;

  mongo)
    # UNVERIFIED (C-13, C-14). The wrapper runs INSIDE the container. mongosh is started without credentials and the JavaScript in
    # MONGO_AUTH_JS authenticates from that container's own environment variable, so no password is on any argv. The JavaScript is
    # handed to 'sh -c' as a positional parameter ($1), where the shell does not expand it again (process.env is JavaScript, not shell).
    # The database name is the last argument (mongosh treats a positional that is not a file as the database to use).
    if [ "${1:-}" = "--" ]; then shift; fi
    [ $# -le 1 ] || die "db.sh mongo takes at most one JavaScript string after '--' (quote it)"
    MONGO_AUTH_JS='db.getSiblingDB("admin").auth("pb_mongo_admin", process.env.MONGO_INITDB_ROOT_PASSWORD);'
    MONGO_WRAPPER='auth="$1"; js="${2:-}"; if [ -n "$js" ]; then exec mongosh --quiet --host 127.0.0.1 --port 27017 --eval "$auth $js" pocketbank; elif [ -t 0 ] && [ -t 1 ]; then exec mongosh --quiet --host 127.0.0.1 --port 27017 --eval "$auth" --shell pocketbank; else exec mongosh --quiet --host 127.0.0.1 --port 27017 --eval "$auth printjson(db.getCollectionNames());" pocketbank; fi'
    if [ $# -eq 0 ] && [ -t 0 ] && [ -t 1 ]; then
      dc --profile mongo exec mongo sh -c "$MONGO_WRAPPER" sh "$MONGO_AUTH_JS"
    else
      dc --profile mongo exec -T mongo sh -c "$MONGO_WRAPPER" sh "$MONGO_AUTH_JS" "$@"
    fi
    ;;
esac
`````

## `scripts/health.sh`

`````bash
#!/usr/bin/env bash
# health.sh - prints the health of a running PocketBank; exits non-zero when it is not healthy.
#
# Usage (from week-03):  bash scripts/health.sh
#   The port is read from .run/port (written by start.sh), else POCKETBANK_PORT, else 20301.
# Output keys: base_url=..., database_container=true|false|absent, health=UP|DOWN, then a few sample responses and HEALTHY.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
need_cmd curl

case "${1:-}" in
  '') ;;
  -h|--help) sed -n '2,6p' "$0"; exit 0 ;;
  *) sed -n '2,6p' "$0" >&2; die "unknown option: $1" ;;
esac

URL="$(url_of)"
echo "base_url=$URL"
if command -v docker >/dev/null 2>&1; then
  STATE="$(db_container_running)"
  echo "database_container=${STATE:-absent}"
fi
HEALTH="$(curl -sS --max-time 5 "$URL/actuator/health" 2>/dev/null || true)"
echo "GET /actuator/health -> ${HEALTH:-<no response>}"
case "$HEALTH" in
  *'"status":"UP"'*) echo "health=UP" ;;
  *) echo "health=DOWN"; echo "UNHEALTHY: PocketBank is not answering on $URL (start it with: bash scripts/start.sh)" >&2; exit 1 ;;
esac
ACCOUNTS="$(curl -sS --max-time 10 "$URL/accounts" 2>/dev/null || true)"
echo "GET /accounts -> ${ACCOUNTS:-<no response>}"
echo "GET /audit/reconciliation -> $(curl -sS --max-time 10 "$URL/audit/reconciliation" 2>/dev/null || echo '<no response>')"
if [ -s "$RUN_DIR/admin-token" ]; then
  echo "GET /admin/stats -> $(admin_get "$URL/admin/stats")"
fi
case "$ACCOUNTS" in
  *'"id"'*) echo "HEALTHY" ;;
  *) echo "UNHEALTHY: the account list did not return any account (seed the fixture: bash scripts/seed.sh)" >&2; exit 1 ;;
esac
`````

## `scripts/jfr.sh`

`````bash
#!/usr/bin/env bash
# jfr.sh - Java Flight Recorder helper for the running PocketBank and for recordings (JDK tools jcmd and jfr).
#
# Usage (from week-03):
#   bash scripts/jfr.sh start FILE.jfr     jcmd PID JFR.start name=pocketbank settings=profile jdk.InitialEnvironmentVariable#enabled=false filename=FILE
#   bash scripts/jfr.sh dump FILE.jfr      jcmd PID JFR.dump name=pocketbank filename=FILE   (recording keeps running)
#   bash scripts/jfr.sh summary FILE.jfr   'jfr summary' (event counts per type)
#   bash scripts/jfr.sh locks FILE.jfr     count jdk.JavaMonitorEnter events (monitor contention) and show the most common stacks
#   FILE must be a path under .run/ ending in .jfr (letters, digits, . _ / - only, no '..'). The recording name "pocketbank" is
#   also what 'start.sh --jfr FILE' uses, so 'dump' works for both ways of starting a recording.
# Output keys: jfr_file=PATH (start, dump), monitor_enter_events=N (locks).
#
# SECURITY: recordings can contain the process environment and therefore the admin token and the database passwords. Both
# start.sh --jfr and 'jfr.sh start' disable the environment event (jdk.InitialEnvironmentVariable#enabled=false; the option
# syntax is UNVERIFIED, check C-20: inspect a recording with 'jfr summary' and expect no jdk.InitialEnvironmentVariable events).
# Treat every .jfr as sensitive anyway, never share or commit one, and delete .run/ when finished (bash scripts/reset.sh --yes).
# The text layout of 'jfr print' (a line 'stackTrace = [' followed by one frame per line, closed by ']') is parsed with awk and is
# JDK-version dependent: UNVERIFIED on the Mac (check C-20); if it differs, run 'jfr print' by hand.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

SUB="${1:-}"
case "$SUB" in
  -h|--help|'') sed -n '2,17p' "$0"; [ -n "$SUB" ] && exit 0; exit 1 ;;
  start|dump|locks|summary) shift ;;
  *) sed -n '2,17p' "$0" >&2; die "unknown subcommand: $SUB" ;;
esac

FILE=""
while [ $# -gt 0 ]; do
  case "$1" in
    -*) die "unknown option: $1" ;;
    *)
      [ -z "$FILE" ] || die "only one FILE may be given"
      FILE="$1"
      shift
      ;;
  esac
done
[ -n "$FILE" ] || die "FILE.jfr is required"
printf '%s' "$FILE" | grep -Eq '^\.run/[A-Za-z0-9._/-]+\.jfr$' || die "FILE must be a path under .run/ ending in .jfr, using only letters, digits, . _ / -"
case "$FILE" in *..*) die "FILE must not contain '..'" ;; esac

cd "$PROJECT_DIR"
mkdir -p "$RUN_DIR"

case "$SUB" in
  start|dump)
    PID="$(app_pid || true)"
    [ -n "$PID" ] || die "PocketBank is not running"
    need_cmd jcmd
    if [ "$SUB" = "start" ]; then
      jcmd "$PID" JFR.start name=pocketbank settings=profile 'jdk.InitialEnvironmentVariable#enabled=false' "filename=$FILE"
    else
      jcmd "$PID" JFR.dump name=pocketbank "filename=$FILE"
    fi
    echo "jfr_file=$FILE"
    ;;
  summary)
    [ -f "$FILE" ] || die "no such recording: $FILE"
    need_cmd jfr
    jfr summary "$FILE"
    ;;
  locks)
    [ -f "$FILE" ] || die "no such recording: $FILE"
    need_cmd jfr
    TMP="$RUN_DIR/results/jfr-locks-$$.txt"
    mkdir -p "$RUN_DIR/results"
    trap 'rm -f "$TMP"' EXIT
    jfr print --stack-depth 64 --events jdk.JavaMonitorEnter "$FILE" > "$TMP"
    EVENTS="$(grep -c '^jdk.JavaMonitorEnter' "$TMP" || true)"
    echo "monitor_enter_events=$EVENTS"
    if [ "$EVENTS" = "0" ]; then
      echo "no jdk.JavaMonitorEnter events in $FILE (no monitor wait longer than the event threshold, or the event is disabled)"
      exit 0
    fi
    # Per event: the first three frames form a signature; count identical signatures.
    AWK_PROGRAM='
      /stackTrace = \[/ { inStack = 1; n = 0; sig = ""; next }
      inStack {
        line = $0
        gsub(/^[ \t]+/, "", line)
        if (line == "]") {
          if (sig != "") count[sig]++
          inStack = 0
          next
        }
        if (line == "") next
        sub(/ line:.*/, "", line)
        n++
        if (n <= 3) sig = (sig == "" ? line : sig " <- " line)
      }
      END { for (s in count) printf "%7d  %s\n", count[s], s }'
    echo
    echo "== most common monitor-enter stacks (top 3 frames), most events first =="
    ( set +o pipefail; awk "$AWK_PROGRAM" "$TMP" | sort -rn | head -n 10 )
    ;;
esac
`````

## `scripts/lib.sh`

`````bash
#!/usr/bin/env bash
# lib.sh - shared helpers for the Week 03 (PocketBank) scripts and scenarios. SOURCED, never executed directly:
#   . "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
#
# Written for macOS bash 3.2 (no associative arrays, no ${var,,}, no mapfile). GENERATED / NOT EXECUTED: verify on the Mac
# (docs/17-VERIFICATION.md). Nothing here needs sudo or touches anything outside the project folder, and no secret is ever
# stored in a script or placed on a command line (tokens and passwords travel through environment variables, files with
# mode 600 under .run/, and curl's stdin configuration only).
#
# There is exactly ONE application instance (the persistence adapter is chosen at start: start.sh --persistence jdbc|jpa|mongo):
#   port 20301 (or --port, recorded in .run/port), files .run/pocketbank.pid  .run/port  .run/mode, log .run/logs/pocketbank.log
# Functions that took an instance "kind" in Week 02 still accept (and ignore) an optional kind argument, so copied helper calls work.

if [ -n "${POCKETBANK_LIB_LOADED:-}" ]; then
  return 0
fi
POCKETBANK_LIB_LOADED=1

LIB_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "$LIB_DIR/.." && pwd)"
RUN_DIR="$PROJECT_DIR/.run"
# Files created from here on (.run/, passwords, tokens, logs, result files) are readable by this user only. This umask also
# applies to the sourcing script and to the programs it starts (Maven output, the JVM's logs).
umask 077
if [ -d "$RUN_DIR" ] && [ ! -L "$RUN_DIR" ]; then chmod 700 "$RUN_DIR" 2>/dev/null || true; fi
COMPOSE_PROJECT="pocketbank-w03"
DB_CONTAINER="pocketbank-w03-db"
MONGO_CONTAINER="pocketbank-w03-mongo"
DB_PORT="20302"
MONGO_PORT="20303"
APP_PORT_DEFAULT="20301"
JAR_NAME="pocketbank.jar"
LAB_PACKAGE="com.senior.pocketbank.lab"

PASS_COUNT=0
FAIL_COUNT=0
HTTP_CODE=""
HTTP_BODY=""
HTTP_TIME=""
# One id per sourcing shell (seconds since the epoch followed by the shell's pid), fixed at load time so that two calls of idem_key
# made through $(...) with the same arguments print the SAME key. Distinct scenario runs get distinct ids.
IDEM_RUN_ID="$(date +%s)$$"

# ------------------------------------------------------------------------------------------------ basics

log() { printf '[pocketbank] %s\n' "$*" >&2; }
die() { printf '[pocketbank] ERROR: %s\n' "$*" >&2; exit 1; }
note() { printf 'NOTE  %s\n' "$*"; }
need_cmd() { command -v "$1" >/dev/null 2>&1 || die "required command not found: $1"; }

# Strict signed integer: only -?[0-9]+ and at most 18 characters (so test(1) can never overflow).
is_int() {
  case "${1:-}" in
    ''|-|*[!0-9-]*|?*-*) return 1 ;;
  esac
  [ "${#1}" -le 18 ]
}

# Strict unsigned integer.
is_uint() {
  case "${1:-}" in
    ''|*[!0-9]*) return 1 ;;
  esac
  [ "${#1}" -le 18 ]
}

# TCP port 1024..65535.
is_port() {
  is_uint "${1:-}" || return 1
  [ "$1" -ge 1024 ] && [ "$1" -le 65535 ]
}

# Plain decimal number (optional sign and fraction).
is_num() {
  printf '%s' "${1:-}" | grep -Eq '^-?[0-9]+(\.[0-9]+)?$'
}

read_first_line() { if [ -f "$1" ]; then sed -n '1p' "$1"; fi; }

# ------------------------------------------------------------------------------------------------- .env

# Only these keys (the ones documented in env.example) are read from ".env". The file is parsed line by line and
# NEVER sourced, so it cannot execute code. A value must consist of letters, digits, dot, underscore or dash.
# A variable that is already exported in the environment always wins over the file. Secrets are never read from it.
ENV_KEYS="POCKETBANK_PORT POCKETBANK_HEAP POCKETBANK_POOL_SIZE"
# Keys whose value was taken from ".env" (not from the real environment); start.sh prints this so a leaking default is visible.
ENV_FROM_FILE=""
# KNOWN LIMITATION: values from ".env" (for example POCKETBANK_POOL_SIZE) also apply to scenarios that do not pass the flag
# themselves, which can change a scenario's result. start.sh prints the effective values and their source on every start.

# load_env_file: reads the three documented keys from .env into the environment (never overriding an exported variable).
# Sets ENV_FROM_FILE. Prints nothing except a log line for an ignored value.
load_env_file() {
  local file="$PROJECT_DIR/.env" line key value current
  [ -f "$file" ] || return 0
  while IFS= read -r line || [ -n "$line" ]; do
    case "$line" in
      ''|'#'*) continue ;;
    esac
    case "$line" in
      *=*) ;;
      *) continue ;;
    esac
    key="${line%%=*}"
    value="${line#*=}"
    key="$(printf '%s' "$key" | tr -d ' \t')"
    case " $ENV_KEYS " in
      *" $key "*) ;;
      *) continue ;;
    esac
    value="${value%\"}"
    value="${value#\"}"
    case "$value" in
      ''|*[!A-Za-z0-9._-]*)
        log "ignoring .env value for $key (empty or unsupported characters)"
        continue
        ;;
    esac
    current="${!key:-}"
    if [ -z "$current" ]; then
      export "$key=$value"
      ENV_FROM_FILE="$ENV_FROM_FILE $key"
    fi
  done < "$file"
}
load_env_file

# ----------------------------------------------------------------------------------------- instance and URLs

# pid_file, port_file, mode_file, log_file [ignored kind]: the paths of the single application instance.
pid_file() { printf '%s' "$RUN_DIR/pocketbank.pid"; }
port_file() { printf '%s' "$RUN_DIR/port"; }
mode_file() { printf '%s' "$RUN_DIR/mode"; }
log_file() { printf '%s' "$RUN_DIR/logs/pocketbank.log"; }

# app_port: the port start.sh persisted in .run/port (it exists only while the instance runs, so it always wins), else the
# exported POCKETBANK_PORT (also from .env), else 20301. This fixes the Week 01 problem where 'start.sh --port N' was forgotten by
# every other script, and the Week 02 problem that an exported variable beat the recorded port.
app_port() {
  local p=""
  p="$(read_first_line "$RUN_DIR/port")"
  if ! is_port "$p"; then p="${POCKETBANK_PORT:-}"; fi
  is_port "$p" || p="$APP_PORT_DEFAULT"
  printf '%s' "$p"
}

# url_of [ignored kind]: http://127.0.0.1:<port> of the application.
url_of() { printf 'http://127.0.0.1:%s' "$(app_port)"; }

# refresh_urls: sets the global BASE_URL (call it after start_app changed the port).
refresh_urls() {
  BASE_URL="$(url_of)"
}
refresh_urls

# ------------------------------------------------------------------------------------------------- Java

# Requires Java 21 on PATH. Never reads or changes JAVA_HOME (see docs/02-SETUP.md for the Mac commands).
require_java21() {
  need_cmd java
  local out first major
  out="$(java -version 2>&1 || true)"
  first="$(printf '%s\n' "$out" | sed -n '1p')"
  major="$(printf '%s\n' "$first" | sed -n 's/.*version "\([0-9][0-9]*\).*/\1/p')"
  if [ -z "$major" ]; then
    die "could not parse 'java -version' output: $first"
  fi
  if [ "$major" != "21" ]; then
    die "Java 21 is required but found major version $major ($first). Select a Java 21 JDK on PATH and retry."
  fi
}

# ------------------------------------------------------------------------------------------ app process

# app_pid [ignored kind]: prints the pid of the running instance and returns 0, or returns 1. The process command line must
# contain pocketbank.jar (the same check stop.sh makes), so a pid reused by an unrelated process after a reboot is not taken for the app.
app_pid() {
  local f pid cmd
  f="$(pid_file)"
  [ -f "$f" ] || return 1
  pid="$(sed -n '1p' "$f")"
  case "$pid" in
    ''|*[!0-9]*) return 1 ;;
  esac
  kill -0 "$pid" 2>/dev/null || return 1
  cmd="$(ps -p "$pid" -o command= 2>/dev/null || true)"
  case "$cmd" in
    *pocketbank.jar*) ;;
    *) return 1 ;;
  esac
  printf '%s' "$pid"
}

# port_in_use <port>: true when something accepts TCP connections on 127.0.0.1:<port> (bash /dev/tcp, no extra tools).
port_in_use() {
  ( exec 3<>"/dev/tcp/127.0.0.1/$1" ) 2>/dev/null
}

# admin_token: prints the admin token generated by start.sh (.run/admin-token). Dies when the file is missing.
admin_token() {
  local f="$RUN_DIR/admin-token"
  [ -f "$f" ] || die "no admin token file ($f): start the app with 'bash scripts/start.sh' first"
  cat "$f"
}

# curl_with_token <token> <curl args...>: the header goes to curl through a configuration read from standard
# input (-K -), so the token never appears in a process argument list (visible to 'ps').
curl_with_token() {
  local token="$1"
  shift
  printf 'header = "X-Admin-Token: %s"\n' "$token" | curl -K - "$@"
}

# http_status <url> [max seconds]: prints the HTTP status code, or 000 when the connection fails.
http_status() {
  curl -sS -o /dev/null -w '%{http_code}' --max-time "${2:-10}" "$1" 2>/dev/null || true
}

# wait_ready [seconds] [ignored kind]: bounded wait for /actuator/health UP. Returns 1 at once when the JVM died.
wait_ready() {
  local limit="${1:-60}" i=0 body url rec
  url="$(url_of)"
  while [ "$i" -lt "$limit" ]; do
    # the JVM died right after launch (bad option, port clash, database refused the login): stop waiting at once.
    # start.sh records the pid of a subshell that only BECOMES the java process a moment later (exec), and app_pid insists
    # on pocketbank.jar in the command line, so for the first 5 seconds a live recorded pid is accepted as it is.
    if ! app_pid >/dev/null 2>&1; then
      rec="$(read_first_line "$(pid_file)")"
      if [ "$i" -ge 5 ] || ! is_uint "$rec" || ! kill -0 "$rec" 2>/dev/null; then return 1; fi
    fi
    body="$(curl -sS --max-time 2 "$url/actuator/health" 2>/dev/null || true)"
    case "$body" in
      *'"status":"UP"'*) return 0 ;;
    esac
    i=$((i + 1))
    sleep 1
  done
  return 1
}

# api_get <url>: prints the body of a GET; fails (non-zero) on an HTTP error or a connection failure.
api_get() { curl -fsS --max-time 20 "$1"; }

# _http_parse <raw>: raw is "<body>\n<code> <time_total>" as produced by curl -w '\n%{http_code} %{time_total}'.
_http_parse() {
  local raw="$1" last
  if [ -z "$raw" ]; then
    HTTP_CODE="000"; HTTP_BODY=""; HTTP_TIME="0"
    return 0
  fi
  last="${raw##*$'\n'}"
  HTTP_CODE="${last%% *}"
  HTTP_TIME="${last#* }"
  if [ "$last" = "$raw" ]; then HTTP_BODY=""; else HTTP_BODY="${raw%$'\n'*}"; fi
  return 0
}

# http_call <curl args...>: sets HTTP_CODE (000 on connection failure), HTTP_BODY and HTTP_TIME (seconds). Always returns 0.
http_call() {
  local raw
  raw="$(curl -sS --max-time 30 -w '\n%{http_code} %{time_total}' "$@" 2>/dev/null || true)"
  _http_parse "$raw"
}

# http_call_token <token> <curl args...>: the same, with the admin header delivered through curl's stdin configuration.
http_call_token() {
  local token="$1" raw
  shift
  raw="$(curl_with_token "$token" -sS --max-time 30 -w '\n%{http_code} %{time_total}' "$@" 2>/dev/null || true)"
  _http_parse "$raw"
}

# admin_call <METHOD> <URL> [extra curl args]: http_call_token with the token read from .run/admin-token.
admin_call() {
  local method="$1" url="$2" token
  shift 2
  token="$(admin_token)"
  http_call_token "$token" -X "$method" "$url" "$@"
}

# admin_get <URL>: prints the body of an authenticated GET (empty when it fails).
admin_get() {
  local token
  token="$(admin_token)"
  curl_with_token "$token" -sS --max-time 20 "$1" 2>/dev/null || true
}

# ------------------------------------------------------------------------------------------ extraction

# json_num <json> <field>: the first integer value of "field":<number>, empty when absent.
json_num() {
  awk -v k="\"$2\":" '{
    i = index($0, k)
    if (i > 0) {
      s = substr($0, i + length(k))
      if (match(s, /^-?[0-9]+/)) { print substr(s, 1, RLENGTH); exit }
    }
  }' <<<"$1"
}

# json_val <json> <field>: the first value of "field": - a quoted string without its quotes, or a bare token such as
# true, false, null or a number. Empty when the field is absent. Does not understand escapes or nested objects.
json_val() {
  awk -v k="\"$2\":" '{
    i = index($0, k)
    if (i > 0) {
      s = substr($0, i + length(k))
      sub(/^[ \t]+/, "", s)
      if (substr(s, 1, 1) == "\"") {
        s = substr(s, 2)
        j = index(s, "\"")
        print substr(s, 1, j - 1)
        exit
      }
      j = match(s, /[,}\]]/)
      if (j > 0) s = substr(s, 1, j - 1)
      print s
      exit
    }
  }' <<<"$1"
}

# json_val_any <json> <field...>: the first non-empty json_val among the given field names.
json_val_any() {
  local json="$1" f v
  shift
  for f in "$@"; do
    v="$(json_val "$json" "$f")"
    if [ -n "$v" ]; then printf '%s' "$v"; return 0; fi
  done
  return 0
}

# kv <text> <key>: the value of the first "key=value" token (space or newline separated), empty when absent.
kv() {
  awk -v k="$2" '{
    n = length(k) + 1
    for (i = 1; i <= NF; i++) {
      if (substr($i, 1, n) == k "=") { print substr($i, n + 1); exit }
    }
  }' <<<"$1"
}

# kv_or_zero <text> <key>: like kv, but prints 0 when the key is absent (status_<code> keys are only printed when seen).
kv_or_zero() {
  local v
  v="$(kv "$1" "$2")"
  if [ -z "$v" ]; then v="0"; fi
  printf '%s' "$v"
}

# uuids <text>: every UUID found in the text, one per line.
uuids() {
  grep -Eo '[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}' <<<"$1" || true
}

# rate_of <count> <seconds>: count / seconds with one decimal; empty when the inputs are not numbers or seconds is 0.
rate_of() {
  if ! is_num "${1:-}" || ! is_num "${2:-}"; then return 0; fi
  awk -v a="$1" -v s="$2" 'BEGIN { if (s + 0 > 0) printf "%.1f", a / s }'
}

# load_unexpected_statuses <load output> <allowed codes separated by spaces>: prints the status_* keys that occurred
# but are NOT in the allowed list, or the word none.
load_unexpected_statuses() {
  local res
  res="$(awk -v allowed=" $2 " '
    /^status_/ {
      split($0, p, "=")
      cnt = p[2] + 0
      code = p[1]
      sub(/^status_/, "", code)
      if (cnt > 0 && index(allowed, " " code " ") == 0) printf "%s ", p[1]
    }' <<<"$1")"
  if [ -z "$res" ]; then printf 'none'; else printf '%s' "$res"; fi
}

# ------------------------------------------------------------------------------------------- assertions
# Every helper returns 0 so 'set -e' never aborts a scenario half way; failures are counted and reported at the end.
# An empty ACTUAL value is always a failure: it means the extraction (a key name, a JSON field) did not work, and an
# assertion must never pass just because both sides are empty.

pass() { PASS_COUNT=$((PASS_COUNT + 1)); printf 'PASS  %s\n' "$1"; }
fail() { FAIL_COUNT=$((FAIL_COUNT + 1)); printf 'FAIL  %s\n' "$1"; }

assert_eq() { # description expected actual
  if [ -z "$3" ]; then
    fail "$1 (no value extracted; expected '$2')"
  elif [ "$2" = "$3" ]; then
    pass "$1 (= $3)"
  else
    fail "$1 (expected '$2', got '$3')"
  fi
}

assert_ne() { # description unwanted actual
  if [ -z "$3" ]; then
    fail "$1 (no value extracted)"
  elif [ "$2" != "$3" ]; then
    pass "$1 ($3 != $2)"
  else
    fail "$1 (value must differ from '$2')"
  fi
}

assert_ge() { # description minimum actual (integers)
  if is_int "$3" && [ "$3" -ge "$2" ]; then pass "$1 ($3 >= $2)"; else fail "$1 (expected >= $2, got '$3')"; fi
}

assert_le() { # description maximum actual (integers)
  if is_int "$3" && [ "$3" -le "$2" ]; then pass "$1 ($3 <= $2)"; else fail "$1 (expected <= $2, got '$3')"; fi
}

assert_lt() { # description limit actual (integers): actual < limit
  if is_int "$3" && [ "$3" -lt "$2" ]; then pass "$1 ($3 < $2)"; else fail "$1 (expected < $2, got '$3')"; fi
}

assert_float_ge() { # description actual threshold (decimal numbers)
  if is_num "$2" && is_num "$3" && awk -v a="$2" -v b="$3" 'BEGIN { exit !(a + 0 >= b + 0) }'; then
    pass "$1 ($2 >= $3)"
  else
    fail "$1 (expected >= $3, got '$2')"
  fi
}

assert_float_le() { # description actual limit (decimal numbers)
  if is_num "$2" && is_num "$3" && awk -v a="$2" -v b="$3" 'BEGIN { exit !(a + 0 <= b + 0) }'; then
    pass "$1 ($2 <= $3)"
  else
    fail "$1 (expected <= $3, got '$2')"
  fi
}

assert_one_of() { # description "allowed values separated by spaces" actual
  if [ -n "$3" ] && case " $2 " in *" $3 "*) true ;; *) false ;; esac; then
    pass "$1 ($3 in: $2)"
  else
    fail "$1 (expected one of: $2; got '$3')"
  fi
}

assert_contains() { # description text extended-regex
  if [ -n "$2" ] && grep -Eq -- "$3" <<<"$2"; then pass "$1"; else fail "$1 (pattern not found: $3)"; fi
}

assert_not_contains() { # description text extended-regex (the text must be non-empty)
  if [ -n "$2" ] && ! grep -Eq -- "$3" <<<"$2"; then pass "$1"; else fail "$1 (pattern present or no text: $3)"; fi
}

assert_file_contains() { # description file extended-regex
  if [ -f "$2" ] && grep -Eq -- "$3" "$2"; then pass "$1"; else fail "$1 (pattern not found in $2: $3)"; fi
}

assert_status() { # description expected-status url (GET)
  local actual
  actual="$(http_status "$3" 15)"
  assert_eq "$1" "$2" "$actual"
}

# finish_assertions: prints  scenario_result=PASS|FAIL assertions=N failed=M  and returns 0 only for PASS.
finish_assertions() {
  local total=$((PASS_COUNT + FAIL_COUNT)) verdict="FAIL"
  if [ "$FAIL_COUNT" -eq 0 ] && [ "$total" -gt 0 ]; then verdict="PASS"; fi
  printf '\nscenario_result=%s assertions=%s failed=%s\n' "$verdict" "$total" "$FAIL_COUNT"
  [ "$verdict" = "PASS" ]
}

# --------------------------------------------------------------------------------------------- results

# result_file <name>: prints the path of a new timestamped result file under .run/results.
result_file() {
  case "$1" in
    ''|*[!A-Za-z0-9_-]*) die "invalid result name: $1" ;;
  esac
  mkdir -p "$RUN_DIR/results"
  chmod 700 "$RUN_DIR" "$RUN_DIR/results" 2>/dev/null || true
  printf '%s/results/%s-%s.txt' "$RUN_DIR" "$1" "$(date +%Y%m%d-%H%M%S)"
}

# ------------------------------------------------------------------------------------------- building

# is_stale <artefact> [pom]: true when a RUNTIME source file (src/main/java, src/main/resources) is newer than the artefact;
# with a second argument "pom" also when pom.xml is newer. Tests (src/test) are deliberately NOT compared: they do not end up
# in the jar or in the lab tools, and counting them made Maven run again on every call (delaying background load starts).
is_stale() {
  local newer="" d
  for d in "$PROJECT_DIR/src/main/java" "$PROJECT_DIR/src/main/resources"; do
    [ -d "$d" ] || continue
    newer="$(find "$d" -type f -newer "$1" 2>/dev/null | head -n 1 || true)"
    [ -z "$newer" ] || return 0
  done
  if [ "${2:-}" = "pom" ] && [ -f "$PROJECT_DIR/pom.xml" ]; then
    newer="$(find "$PROJECT_DIR/pom.xml" -type f -newer "$1" 2>/dev/null | head -n 1 || true)"
    [ -z "$newer" ] || return 0
  fi
  return 1
}

# warn_if_stale <artefact> [pom]: logs a warning when is_stale holds.
warn_if_stale() {
  if is_stale "$@"; then
    log "WARNING: a source file is newer than $1 - you may be measuring OLD code. Rebuild: bash scripts/_mvn.sh -q -Dmaven.test.skip=true package"
  fi
}

# ensure_jar: builds target/pocketbank.jar when it is missing or older than src/main or pom.xml, then touches it so an unchanged
# tree is not rebuilt on the next call. -Dmaven.test.skip=true skips test COMPILATION as well, so a broken test source cannot
# block start.sh or a scenario. Call it once BEFORE a timed window: Maven must never run inside a measurement.
ensure_jar() {
  local jar="$PROJECT_DIR/target/$JAR_NAME"
  if [ ! -f "$jar" ] || is_stale "$jar" pom; then
    log "target/$JAR_NAME is missing or stale: building it (needs Maven and, on the first run, internet access)"
    ( cd "$PROJECT_DIR" && bash scripts/_mvn.sh -q -Dmaven.test.skip=true package ) || die "build failed; see the Maven output above"
    [ -f "$jar" ] && touch "$jar"
  fi
  [ -f "$jar" ] || die "build did not produce $jar"
  warn_if_stale "$jar" pom
}

# ensure_classes: compiles target/classes when a lab tool (LoadGenerator, TransferClient) is missing or stale (the tools run from
# target/classes), then touches the marker classes. A scenario that starts a background load calls it once, quietly, before its
# timed window.
ensure_classes() {
  local base="$PROJECT_DIR/target/classes/com/senior/pocketbank/lab" m need="false"
  for m in LoadGenerator TransferClient; do
    if [ ! -f "$base/$m.class" ] || is_stale "$base/$m.class" pom; then need="true"; fi
  done
  if [ "$need" = "true" ]; then
    log "compiled classes are missing or stale: compiling (needs Maven and, on the first run, internet access)"
    ( cd "$PROJECT_DIR" && bash scripts/_mvn.sh -q -Dmaven.test.skip=true compile ) || die "compile failed; see the Maven output above"
    for m in LoadGenerator TransferClient; do
      [ -f "$base/$m.class" ] && touch "$base/$m.class"
    done
  fi
  for m in LoadGenerator TransferClient; do
    [ -f "$base/$m.class" ] || die "compile did not produce $base/$m.class"
  done
}

# run_tool <ClassName in com.senior.pocketbank.lab> <args...>: runs one of the command-line lab tools.
run_tool() {
  local cls="$1"
  shift
  ensure_classes
  ( cd "$PROJECT_DIR" && java -cp target/classes "$LAB_PACKAGE.$cls" "$@" )
}

# run_load <LoadGenerator args...> and run_client <TransferClient args...>
run_load() { run_tool LoadGenerator "$@"; }
run_client() { run_tool TransferClient "$@"; }

# --------------------------------------------------------------------------------------------- database

# _ensure_mongo_variables: compose interpolates the WHOLE compose.yaml (also services of an inactive profile), and the mongo
# service requires PB_MONGO_ROOT_PASSWORD and PB_MONGO_KEYFILE_CONTENT (the ':?' form). So every dc call needs both variables to
# be set: the real values from .run/ when db-up.sh --mongo generated them, else a non-secret marker that only satisfies the
# parsing (the mongo service is never started without the profile, and db-up.sh --mongo generates real values first).
# UNVERIFIED: Compose's interpolation of inactive-profile services (check C-13).
_ensure_mongo_variables() {
  # The generated file always wins (an inherited placeholder from an earlier call must never reach 'up'); without a file an
  # already exported value is kept, and only when nothing is set the placeholder is used.
  if [ -s "$RUN_DIR/mongo-root-password" ]; then
    PB_MONGO_ROOT_PASSWORD="$(cat "$RUN_DIR/mongo-root-password")"
  elif [ -z "${PB_MONGO_ROOT_PASSWORD:-}" ]; then
    PB_MONGO_ROOT_PASSWORD="placeholder-compose-parse-only"
  fi
  if [ -s "$RUN_DIR/mongo-keyfile-content" ]; then
    PB_MONGO_KEYFILE_CONTENT="$(cat "$RUN_DIR/mongo-keyfile-content")"
  elif [ -z "${PB_MONGO_KEYFILE_CONTENT:-}" ]; then
    PB_MONGO_KEYFILE_CONTENT="placeholder-compose-parse-only"
  fi
  export PB_MONGO_ROOT_PASSWORD PB_MONGO_KEYFILE_CONTENT
}

# dc <docker compose args...>: ALWAYS scoped to this project (-p pocketbank-w03) and this compose file. Exports the mongo variables
# (see above) in the calling shell. Put global options such as --profile mongo first: dc --profile mongo up -d
dc() {
  _ensure_mongo_variables
  docker compose -p "$COMPOSE_PROJECT" -f "$PROJECT_DIR/compose.yaml" "$@"
}

# need_docker: dies unless docker and the compose v2 plugin exist.
need_docker() {
  need_cmd docker
  docker compose version >/dev/null 2>&1 || die "'docker compose' (the Compose v2 plugin) is required but not available"
}

# load_db_passwords: exports the generated passwords from .run/ so compose can interpolate compose.yaml (it requires both
# variables, also for 'exec'). Nothing is printed. PGPASSWORD is deliberately NOT exported on the host: psql gets it only
# inside the container (see dc_exec_psql). Sets PB_DB_ADMIN_PASSWORD and PB_DB_PASSWORD.
load_db_passwords() {
  local a="$RUN_DIR/db-admin-password" p="$RUN_DIR/db-app-password"
  [ -f "$a" ] && [ -f "$p" ] || die "no database password files in .run/: start the database with 'bash scripts/db-up.sh'"
  PB_DB_ADMIN_PASSWORD="$(cat "$a")"
  PB_DB_PASSWORD="$(cat "$p")"
  [ -n "$PB_DB_ADMIN_PASSWORD" ] && [ -n "$PB_DB_PASSWORD" ] || die "empty database password file in .run/"
  export PB_DB_ADMIN_PASSWORD PB_DB_PASSWORD
}

# load_db_passwords_for_teardown: stop/down only need compose to be able to PARSE compose.yaml (it requires both variables).
# When the password files are gone, a non-secret marker string is exported purely to satisfy the interpolation.
load_db_passwords_for_teardown() {
  if [ -f "$RUN_DIR/db-admin-password" ] && [ -f "$RUN_DIR/db-app-password" ]; then
    load_db_passwords
  else
    PB_DB_ADMIN_PASSWORD="placeholder-compose-parse-only"
    PB_DB_PASSWORD="placeholder-compose-parse-only"
    export PB_DB_ADMIN_PASSWORD PB_DB_PASSWORD
  fi
}

# db_container_running: prints true or false (empty when the container does not exist).
db_container_running() {
  docker inspect --format '{{.State.Running}}' "$DB_CONTAINER" 2>/dev/null || true
}

# mongo_container_running: prints true or false (empty when the container does not exist).
mongo_container_running() {
  docker inspect --format '{{.State.Running}}' "$MONGO_CONTAINER" 2>/dev/null || true
}

# dc_exec_psql <psql args...>: runs psql inside the database container as the application role over TCP to the compose SERVICE NAME
# 'db' (-h db), so the password is really checked: inside the container 'db' resolves to the container's own address on the compose
# network, NOT to loopback, and the postgres image's default pg_hba.conf trusts only the unix socket and 127.0.0.1 / ::1 (a
# 'psql -h 127.0.0.1' login would succeed with ANY password and could not detect a stale volume initialised with older passwords).
# The server listens on all addresses after initialisation (the image's own default). The container health check keeps using
# 'pg_isready -h 127.0.0.1' because it needs no password. UNVERIFIED (check C-02): if the service name did not resolve on some Docker
# setup, the symptom is 'could not translate host name "db"', and the remedy is to replace 'db' by the container's hostname.
# It does NOT rely on how Compose resolves 'exec -e NAME' from the host environment: a small 'sh -c' wrapper
# runs INSIDE the container, where compose.yaml has already put PB_DB_PASSWORD, and sets PGPASSWORD from it just for the
# psql process. No password is on any host or container command line, and the host never exports PGPASSWORD.
# The search_path comes from DB_SCHEMA (default pocketbank; only pocketbank or pocketbank_test are accepted) and is handed to the
# wrapper as its first positional parameter, which becomes PGOPTIONS=-csearch_path=<schema>; it is never built from unvalidated
# input. Reads SQL from standard input when given. DB_INTERACTIVE=1 keeps a TTY (only db.sh psql sets it).
dc_exec_psql() {
  local schema="${DB_SCHEMA:-pocketbank}"
  case "$schema" in
    pocketbank|pocketbank_test) ;;
    *) die "DB_SCHEMA must be one of: pocketbank, pocketbank_test" ;;
  esac
  if [ "${DB_INTERACTIVE:-0}" = "1" ]; then
    dc exec db sh -c 'schema="$1"; shift; PGPASSWORD="$PB_DB_PASSWORD" PGOPTIONS="-csearch_path=$schema" exec psql -h db -U pocketbank_app -d pocketbank -X -v ON_ERROR_STOP=1 "$@"' sh "$schema" "$@"
  else
    dc exec -T db sh -c 'schema="$1"; shift; PGPASSWORD="$PB_DB_PASSWORD" PGOPTIONS="-csearch_path=$schema" exec psql -h db -U pocketbank_app -d pocketbank -X -v ON_ERROR_STOP=1 "$@"' sh "$schema" "$@"
  fi
}

# db_invariants [SCHEMA]: runs scripts/db.sh invariants (default schema pocketbank); prints PASS/FAIL lines for INV-TOTAL,
# INV-LEDGER, INV-PAIRED and INV-NONNEG and returns non-zero when one fails. Needs the database container.
db_invariants() { bash "$PROJECT_DIR/scripts/db.sh" invariants "${1:-pocketbank}"; }

# ------------------------------------------------------------------------------------ scenario conveniences

# prop_default <key>: the default of a key in src/main/resources/application.properties, or "unknown".
prop_default() {
  local v=""
  if [ -f "$PROJECT_DIR/src/main/resources/application.properties" ]; then
    v="$(grep -E "^$1=" "$PROJECT_DIR/src/main/resources/application.properties" 2>/dev/null | head -n 1 | cut -d= -f2- || true)"
  fi
  if [ -n "$v" ]; then printf '%s' "$v"; else printf 'unknown'; fi
}

# descendants_of <pid>: prints the pids of every descendant of <pid> (children, grandchildren, ...), one per line, found with
# 'ps -A -o pid= -o ppid=' only (no pkill, no killall). At most 8 generations.
descendants_of() {
  local table frontier next p kids depth=0
  table="$(ps -A -o pid= -o ppid= 2>/dev/null || true)"
  frontier="$1"
  while [ -n "$frontier" ] && [ "$depth" -lt 8 ]; do
    next=""
    for p in $frontier; do
      kids="$(awk -v p="$p" '$2 == p { print $1 }' <<<"$table")"
      if [ -n "$kids" ]; then
        printf '%s\n' "$kids"
        next="$next $(printf '%s' "$kids" | tr '\n' ' ')"
      fi
    done
    frontier="$next"
    depth=$((depth + 1))
  done
}

# kill_tree <pid>: SIGTERM to <pid> and to all of its descendants (a background 'bash scripts/load.sh' has java and tee below it).
kill_tree() {
  local root="${1:-}" p
  is_uint "$root" || return 0
  for p in $root $(descendants_of "$root"); do
    kill "$p" 2>/dev/null || true
  done
  return 0
}

# kill_background_jobs [extra pids...]: kill_tree for every background job of THIS shell ('kill $(jobs -p)' style) and for each
# extra pid given. Tolerates empty or already finished pids. Scenarios call it from the cleanup trap inside their { ... } group.
kill_background_jobs() {
  local p list
  list="$(jobs -p 2>/dev/null || true)"
  for p in $list "$@"; do
    case "$p" in
      ''|*[!0-9]*) continue ;;
    esac
    kill_tree "$p"
  done
  return 0
}

# wait_load_running [max seconds] [poll seconds]: polls GET /admin/stats (default once a second; a fractional second such as 0.1 is
# accepted) until the Hikari pool reports active >= 1, i.e. a background load really holds a connection (instead of trusting a fixed
# sleep). Returns 0 when seen, 1 after the bound.
wait_load_running() {
  local limit="${1:-10}" pause="${2:-1}" deadline stats act
  deadline=$(( $(date +%s) + limit ))   # an overall deadline: one slow answer cannot stretch the wait
  while [ "$(date +%s)" -lt "$deadline" ]; do
    stats="$(admin_get "$(url_of)/admin/stats")"
    act="$(json_num "$stats" active)"
    if is_uint "$act" && [ "$act" -ge 1 ]; then return 0; fi
    sleep "$pause"
  done
  return 1
}

# ------------------------------------------------------------------------------- PocketBank scenario helpers
# All of these talk to the application at url_of (the port recorded by start.sh). None prints a secret: the admin token is read
# from .run/admin-token and sent through curl's stdin configuration only.

# idem_key <prefix> <n>: prints a unique idempotency key '<prefix>-<run id>-<n>' of 8..64 characters from [A-Za-z0-9_-].
# The prefix is sanitised (other characters become '-') and cut to 24 characters; n must be an unsigned integer.
# The run id (IDEM_RUN_ID, seconds since the epoch followed by the shell pid) is fixed at load time, so the same arguments print the
# same key within one shell. No side effect.
idem_key() {
  local p="${1:-k}" n="${2:-0}"
  is_uint "$n" || die "idem_key: n must be an unsigned integer, got '$n'"
  p="$(printf '%s' "$p" | tr -c 'A-Za-z0-9_-' '-')"
  p="${p:0:24}"
  [ -n "$p" ] || p="k"
  printf '%s-%s-%s' "$p" "$IDEM_RUN_ID" "$n"
}

# fixture_reset [balanceMinor] [accounts]: POST /admin/fixture/reset?balanceMinor=..&accounts=..&confirm=RESET-POCKETBANK with the
# admin token (defaults 1000000 and 2). Truncates ledger and transfers and re-creates the accounts. Dies on any answer but 200.
# Sets HTTP_CODE, HTTP_BODY. Prints nothing.
fixture_reset() {
  local bal="${1:-1000000}" accts="${2:-2}"
  is_uint "$bal" || die "fixture_reset: balanceMinor must be an unsigned integer, got '$bal'"
  is_uint "$accts" || die "fixture_reset: accounts must be an unsigned integer, got '$accts'"
  admin_call POST "$(url_of)/admin/fixture/reset?balanceMinor=$bal&accounts=$accts&confirm=RESET-POCKETBANK"
  if [ "$HTTP_CODE" != "200" ]; then
    die "fixture reset failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>}"
  fi
}

# transfer_as <key> <from> <to> <amountMinor>: POST /transfers with header Idempotency-Key: <key> (header omitted when the key is
# empty, to test the missing-header case). The four values are put into the JSON body as given (an invalid amount such as 0 or
# -5 is deliberately NOT rejected here). Sets HTTP_CODE, HTTP_BODY, HTTP_TIME. Always returns 0.
transfer_as() {
  local key="$1" from="$2" to="$3" amount="$4"
  if [ -n "$key" ]; then
    http_call -X POST "$(url_of)/transfers" -H "Idempotency-Key: $key" -H 'Content-Type: application/json' \
      --data "{\"from\":\"$from\",\"to\":\"$to\",\"amountMinor\":$amount}"
  else
    http_call -X POST "$(url_of)/transfers" -H 'Content-Type: application/json' \
      --data "{\"from\":\"$from\",\"to\":\"$to\",\"amountMinor\":$amount}"
  fi
}

# lab_transfer <key> <from> <to> <amountMinor> <extra json fields>: POST /lab/transfers (needs start.sh --lab). The fifth argument is
# the INSIDE of a JSON object appended to the body, for example '"strategy":"OPTIMISTIC","gapMs":200' (may be empty).
# Sets HTTP_CODE, HTTP_BODY, HTTP_TIME. Always returns 0.
lab_transfer() {
  local key="$1" from="$2" to="$3" amount="$4" extra="${5:-}" body
  body="{\"from\":\"$from\",\"to\":\"$to\",\"amountMinor\":$amount"
  if [ -n "$extra" ]; then body="$body,$extra"; fi
  body="$body}"
  if [ -n "$key" ]; then
    http_call -X POST "$(url_of)/lab/transfers" -H "Idempotency-Key: $key" -H 'Content-Type: application/json' --data "$body"
  else
    http_call -X POST "$(url_of)/lab/transfers" -H 'Content-Type: application/json' --data "$body"
  fi
}

# acct_balance <account id>: prints balanceMinor of GET /accounts/<id> (empty when the request failed).
acct_balance() {
  local body
  case "${1:-}" in
    ''|*[!A-Za-z0-9-]*) die "acct_balance: invalid account id '${1:-}'" ;;
  esac
  body="$(api_get "$(url_of)/accounts/$1" 2>/dev/null || true)"
  json_num "$body" balanceMinor
}

# total_balance: prints the sum of balanceMinor over GET /accounts (empty when the request failed).
total_balance() {
  local body
  body="$(api_get "$(url_of)/accounts" 2>/dev/null || true)"
  [ -n "$body" ] || return 0
  # grep exits 1 when nothing matches; '|| true' keeps 'set -e' and 'pipefail' of the caller from aborting on that.
  { printf '%s\n' "$body" | grep -Eo '"balanceMinor":-?[0-9]+' | awk -F: 'BEGIN { s = 0 } { s += $2 } END { printf "%d", s }'; } || true
}

# reconcile_state: prints true, false or unavailable. true / false is the top-level "ok" of GET /audit/reconciliation; unavailable means
# the request failed (HTTP error, connection failure) or the body is not a reconciliation report (it must contain '"accounts":'),
# so a 500 or an empty answer can never be mistaken for "the books are broken". The per-account "ok" fields that follow "accounts" are
# cut off first. Scenarios that ASSERT a broken reconciliation (S03-03 part A, S03-12 non-transactional run) must use this function and
# require the state false.
reconcile_state() {
  local body head v
  body="$(api_get "$(url_of)/audit/reconciliation" 2>/dev/null || true)"
  case "$body" in
    *'"accounts":'*) ;;
    *) printf 'unavailable'; return 0 ;;
  esac
  head="${body%%\"accounts\":*}"
  v="$(json_val "$head" ok)"
  case "$v" in
    true) printf 'true' ;;
    false) printf 'false' ;;
    *) printf 'unavailable' ;;
  esac
}

# reconcile_ok: backward-compatible wrapper of reconcile_state: prints true only for state true, and false for BOTH false and
# unavailable. Fine for assertions that expect true (an unavailable answer then fails them, as it must); never use it to prove
# "the books are broken": use reconcile_state for that.
reconcile_ok() {
  if [ "$(reconcile_state)" = "true" ]; then printf 'true'; else printf 'false'; fi
}

# stat <name>: prints one counter of GET /admin/stats under "transfers" (deadlocks, retries, committed, ...) as an integer, 0 when
# absent. NOTE: this function shadows the stat(1) command inside scripts that source lib.sh; nothing here calls that command.
stat() {
  local name="${1:-}" body marker='"transfers":' tail v
  case "$name" in
    ''|*[!A-Za-z]*) die "stat: invalid counter name '$name'" ;;
  esac
  body="$(admin_get "$(url_of)/admin/stats")"
  tail="${body#*"$marker"}"
  if [ "$tail" = "$body" ]; then printf '0'; return 0; fi
  v="$(json_num "$tail" "$name")"
  if [ -z "$v" ]; then v="0"; fi
  printf '%s' "$v"
}

# stats_reset: POST /admin/stats/reset with the admin token (zeroes the transfer counters). Dies unless the answer is 200.
# Sets HTTP_CODE, HTTP_BODY.
stats_reset() {
  admin_call POST "$(url_of)/admin/stats/reset"
  if [ "$HTTP_CODE" != "200" ]; then
    die "stats reset failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>}"
  fi
}

# start_app [start.sh flags...]: bash scripts/start.sh <flags> (dies on failure), then wait_ready and refresh_urls. Sets BASE_URL.
# Side effects: builds the jar when stale, starts the database container, starts the JVM in the background, writes .run/.
start_app() {
  bash "$PROJECT_DIR/scripts/start.sh" "$@" || die "start.sh failed (flags: $*)"
  wait_ready 60 || die "the application did not answer /actuator/health after start (flags: $*)"
  refresh_urls
}

# restart_app [start.sh flags...]: stop.sh (ignored when nothing runs), then start_app with the flags.
# NOTE: start_app and restart_app call die, which EXITS the calling shell. To test the outcome ('did the restore work?') call them in a
# subshell:  if ( restart_app ); then ... else ... fi   (the scenarios do; a plain 'if restart_app' could never reach its else branch).
# A subshell cannot refresh BASE_URL: call refresh_urls afterwards when the port may have changed.
restart_app() {
  bash "$PROJECT_DIR/scripts/stop.sh" || true
  start_app "$@"
}
`````

## `scripts/load.sh`

`````bash
#!/usr/bin/env bash
# load.sh - thin wrapper over the bounded Java load generator (loopback targets only); saves the output under .run/results/.
#
# Usage (from week-03):
#   bash scripts/load.sh [--name NAME] -- <LoadGenerator arguments>
#   bash scripts/load.sh [--name NAME] <LoadGenerator arguments>      (the '--' is optional when the first argument is a tool option)
# Examples:
#   bash scripts/load.sh --name reads -- --base http://127.0.0.1:20301 --path /accounts --users 50 --duration 15 --warmup 2
#   bash scripts/load.sh --name open  -- --base http://127.0.0.1:20301 --path /accounts/ACC-A --rate 50 --duration 15
#   (Transfers need a distinct Idempotency-Key per request; load.sh drives read paths. Use TransferClient through run_client or
#   scripts/lib.sh for transfer workloads: it generates the keys itself.)
# NAME (letters, digits, _ and -; default "load") only names the result file .run/results/load-NAME-<timestamp>.txt.
# LoadGenerator options: --base URL --path /p [--method GET|POST|PUT] [--header Name=Value]... [--body T] [--content-type T]
#   [--token-env NAME] [--users 1..200 | --rate 1..2000 [--max-inflight 1..1024]] [--duration 1..120] [--warmup 0..60]
#   [--requests 1..1000000] [--timeout-ms 100..60000] [--label T] [--expect-statuses 200,503]
#   ({n} in the path and the body is replaced by a request counter). The authoritative option list is the Javadoc of
#   src/main/java/com/senior/pocketbank/lab/LoadGenerator.java.
# The output (key=value lines) is printed AND saved; the exit status is the tool's. Never run more than 200 users locally.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
require_java21

NAME="load"
if [ "${1:-}" = "--name" ]; then
  [ $# -ge 2 ] || die "--name needs a value"
  NAME="$2"
  shift 2
fi
case "$NAME" in
  ''|*[!A-Za-z0-9_-]*) die "--name may only contain letters, digits, _ and -" ;;
esac
if [ "${1:-}" = "--" ]; then shift; fi
if [ $# -eq 0 ]; then
  sed -n '2,18p' "$0" >&2
  die "no LoadGenerator arguments given"
fi

OUT="$(result_file "load-$NAME")"
status=0
run_load "$@" 2>&1 | tee "$OUT" || status=$?
echo "load_result_file=${OUT#"$PROJECT_DIR"/}"
exit "$status"
`````

## `scripts/reset.sh`

`````bash
#!/usr/bin/env bash
# reset.sh - DESTRUCTIVE: stops the application and the database containers, removes THIS project's Compose containers, network and
# data volumes pocketbank-w03-pgdata and pocketbank-w03-mongodata ('docker compose -p pocketbank-w03 --profile mongo down -v'), and deletes
# the .run folder (logs, pid files, admin token, generated database passwords, Mongo root password and keyfile content, JFR files,
# dumps, results). Opt-in only.
#
# Usage (from week-03):  bash scripts/reset.sh --yes
# Safety: without --yes nothing happens. Docker is only ever addressed with -p pocketbank-w03 and the two volume names above (never
# 'docker system prune', never another container, image, volume or network). The folder to delete is resolved with 'pwd -P' and must
# equal <project>/.run exactly; symbolic links and any other location are refused. target/ and the sources are kept. If 'down -v' or the
# removal of the Mongo volume FAILS, nothing is deleted (exit 1), because the volume would otherwise outlive the secrets stored in .run;
# without docker installed the .run folder is simply deleted.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

if [ "${1:-}" != "--yes" ]; then
  sed -n "2,12p" "$0" >&2
  echo "Refusing without --yes. This would remove the $COMPOSE_PROJECT containers and volumes and delete: $RUN_DIR" >&2
  exit 1
fi
if [ -L "$RUN_DIR" ]; then
  die "$RUN_DIR is a symbolic link; refusing to delete it"
fi

bash "$PROJECT_DIR/scripts/stop.sh" --with-db || true

if command -v docker >/dev/null 2>&1 && docker compose version >/dev/null 2>&1; then
  load_db_passwords_for_teardown
  log "removing the $COMPOSE_PROJECT containers, network and volumes (docker compose -p $COMPOSE_PROJECT --profile mongo down -v --remove-orphans)"
  if ! dc --profile mongo down -v --remove-orphans; then
    # Deleting .run now would destroy the database passwords while the data volume (initialised with them) survives: the next
    # db-up.sh would generate NEW passwords that the old volume does not accept. So stop here and leave .run untouched.
    log "ERROR: 'docker compose -p $COMPOSE_PROJECT --profile mongo down -v' failed (see above); .run/ was NOT deleted."
    log "Fix the cause (is Docker Desktop running?) and run 'bash scripts/reset.sh --yes' again, or remove the leftovers by hand"
    log "  docker compose -p $COMPOSE_PROJECT -f compose.yaml --profile mongo down -v   (and/or: docker volume rm $COMPOSE_PROJECT-pgdata $COMPOSE_PROJECT-mongodata)"
    log "and only then delete the .run folder."
    exit 1
  fi
  # 'down -v' may leave a named volume of a service whose profile was inactive when it was created; remove the two exact names.
  for _vol in "$COMPOSE_PROJECT-pgdata" "$COMPOSE_PROJECT-mongodata"; do
    if docker volume inspect "$_vol" >/dev/null 2>&1; then
      log "removing leftover volume $_vol"
      if ! docker volume rm "$_vol" >/dev/null; then
        log "ERROR: could not remove volume $_vol (is a container still using it?); .run/ was NOT deleted."
        exit 1
      fi
    fi
  done
else
  log "docker compose is not available: containers and volumes were not touched"
fi

if [ ! -e "$RUN_DIR" ]; then
  log "no .run folder to delete"
  exit 0
fi
REAL="$(cd "$RUN_DIR" && pwd -P)"
EXPECTED="$(cd "$PROJECT_DIR" && pwd -P)/.run"
if [ "$REAL" != "$EXPECTED" ]; then
  die "refusing to delete unexpected path: $REAL (expected $EXPECTED)"
fi
rm -rf -- "$REAL"
log "removed $REAL"
`````

## `scripts/run-scenario.sh`

`````bash
#!/usr/bin/env bash
# run-scenario.sh - runs one Week 03 scenario, lists them, or runs them all in sequence.
#
# Usage (from week-03):
#   bash scripts/run-scenario.sh              (no argument) one line per scenario: id and title
#   bash scripts/run-scenario.sh list         the same
#   bash scripts/run-scenario.sh S03-07       run a single scenario (ids S03-01 .. S03-12) against the application that is ALREADY running
#   bash scripts/run-scenario.sh all          run S03-01 .. S03-12 sequentially and print a PASS / FAIL / SKIPPED table
#
# Two kinds of scenario (this matters for a single run):
#   - DEPENDENT scenarios use the application that is already running and exit 2 ("precondition not met", nothing asserted) when it is
#     not reachable or is in the wrong mode: S03-01, S03-02, S03-04 need the default mode (lab mode is fine too); S03-05, S03-07,
#     S03-08 and S03-09 need lab mode (bash scripts/start.sh --lab). Start the right instance yourself before a single run.
#   - SELF-RESTARTING scenarios (S03-03, S03-06, S03-10, S03-11, S03-12) stop and start the application themselves from whatever state
#     it is in, and restore the default mode (jdbc, no lab) at the end. S03-12 additionally needs the UNVERIFIED MongoDB container
#     (bash scripts/db-up.sh --mongo); without it the scenario is SKIPPED (no assertion evaluated, exit 0).
# 'all' prepares each scenario itself: it stops any running instance, starts a fresh one for a dependent scenario (bash scripts/start.sh,
# with --lab for S03-05, S03-07, S03-08, S03-09), runs the scenario and stops the instance afterwards; for a self-restarting scenario
# it just runs it and stops whatever is left running afterwards. The database container is started by scripts/start.sh (db-up.sh) and
# left running.
# A scenario exits 0 for PASS (or SKIPPED) and non-zero for FAIL and prints a final line
#   scenario_result=PASS|FAIL assertions=N failed=M      (S03-12 without the mongo container: scenario_result=SKIPPED assertions=0 failed=0)
# A PASS here means the scripted assertions held on that run on that machine; it is not a performance claim. A SKIPPED scenario is
# listed as SKIPPED, never as PASS, and does not make 'all' fail. Output is saved under .run/results/.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

ARG="${1:-list}"

usage() { awk 'NR > 1 && /^set -euo pipefail/ { exit } NR > 1 { print }' "$0"; }

title_of() {
  awk '/^# Title/ { sub(/^# Title[ ]*:[ ]*/, ""); print; exit }' "$1"
}

list_scenarios() {
  local f id
  for f in "$PROJECT_DIR"/scenarios/S03-[0-9][0-9].sh; do
    [ -f "$f" ] || continue
    id="$(basename "$f" .sh)"
    printf '%s  %s\n' "$id" "$(title_of "$f")"
  done
}

# mode_of <id>: how 'all' prepares the application: default (start.sh), lab (start.sh --lab) or self (the scenario restarts it itself).
mode_of() {
  case "$1" in
    S03-01|S03-02|S03-04) printf 'default' ;;
    S03-05|S03-07|S03-08|S03-09) printf 'lab' ;;
    *) printf 'self' ;;
  esac
}

LAST_SKIPPED=0

# run_one <id>: runs the scenario script, tee-ing its output to .run/results/last-<id>.txt so that 'scenario_result=SKIPPED' can be
# recognised afterwards (sets LAST_SKIPPED). Returns the scenario's exit status. Exit 2 gets a hint.
run_one() {
  local id="$1" status=0 cap
  printf '%s' "$id" | grep -Eq '^S03-(0[1-9]|1[0-2])$' || die "invalid scenario id: $id (expected S03-01 .. S03-12)"
  [ -f "$PROJECT_DIR/scenarios/$id.sh" ] || die "no such scenario script: scenarios/$id.sh"
  mkdir -p "$RUN_DIR/results"
  cap="$RUN_DIR/results/last-$id.txt"
  LAST_SKIPPED=0
  echo "================ $id: $(title_of "$PROJECT_DIR/scenarios/$id.sh") ================"
  bash "$PROJECT_DIR/scenarios/$id.sh" 2>&1 | tee "$cap" || status=$?
  if grep -q '^scenario_result=SKIPPED' "$cap" 2>/dev/null; then LAST_SKIPPED=1; fi
  if [ "$status" -eq 2 ]; then
    {
      echo "HINT: $id exited with status 2: a precondition is not met (nothing was asserted, this is not a FAIL of the scenario itself)."
      echo "      Read the message above. Dependent scenarios need the application already running:"
      echo "        default mode:  bash scripts/start.sh            (S03-01, S03-02, S03-04)"
      echo "        lab mode:      bash scripts/start.sh --lab      (S03-05, S03-07, S03-08, S03-09)"
      echo "      or let 'bash scripts/run-scenario.sh all' start the right instance for every scenario."
    } >&2
  fi
  return "$status"
}

# prepare_app <id> [start.sh flags]: stops any running instance, starts a fresh one and waits until it is healthy. Returns 1 on failure.
prepare_app() {
  local id="$1"
  shift
  bash "$PROJECT_DIR/scripts/stop.sh" >/dev/null 2>&1 || true
  echo "---- $id: starting the application (bash scripts/start.sh $*) ----"
  if bash "$PROJECT_DIR/scripts/start.sh" "$@" && wait_ready 90; then
    refresh_urls
    return 0
  fi
  echo "---- $id: the application did not start or did not become healthy; the scenario is not run ----" >&2
  return 1
}

case "$ARG" in
  -h|--help) usage ;;
  list) list_scenarios ;;
  all)
    SUMMARY=""
    FAILED=0
    SKIPPED=0
    for f in "$PROJECT_DIR"/scenarios/S03-[0-9][0-9].sh; do
      [ -f "$f" ] || continue
      id="$(basename "$f" .sh)"
      rc=0
      prep="ok"
      case "$(mode_of "$id")" in
        default) prepare_app "$id" || prep="failed" ;;
        lab) prepare_app "$id" --lab || prep="failed" ;;
        *) ;;
      esac
      if [ "$prep" = "ok" ]; then
        run_one "$id" || rc=$?
      else
        rc=1
      fi
      bash "$PROJECT_DIR/scripts/stop.sh" >/dev/null 2>&1 || true
      if [ "$prep" != "ok" ]; then
        verdict="FAIL (application did not start)"
        FAILED=$((FAILED + 1))
      elif [ "$rc" -eq 0 ] && [ "$LAST_SKIPPED" -eq 1 ]; then
        verdict="SKIPPED"
        SKIPPED=$((SKIPPED + 1))
      elif [ "$rc" -eq 0 ]; then
        verdict="PASS"
      elif [ "$rc" -eq 2 ]; then
        verdict="FAIL (precondition not met)"
        FAILED=$((FAILED + 1))
      else
        verdict="FAIL"
        FAILED=$((FAILED + 1))
      fi
      SUMMARY="$SUMMARY$id  $verdict  $(title_of "$f")
"
    done
    echo
    echo "================ summary ================"
    printf '%s' "$SUMMARY"
    echo "failed=$FAILED skipped=$SKIPPED"
    [ "$FAILED" -eq 0 ]
    ;;
  *) run_one "$ARG" ;;
esac
`````

## `scripts/seed-plan-lab.sh`

`````bash
#!/usr/bin/env bash
# seed-plan-lab.sh - creates and fills the two query-plan lab tables plan_entries_noidx and plan_entries_idx in the application schema
# (pocketbank) by running src/main/resources/db/lab/plan-lab.sql through psql inside the database container as role pocketbank_app,
# then prints the row counts. The SQL file is idempotent (safe to run again). Used by scenario S03-09 before 'bash scripts/db.sh plan'.
#
# Usage (from week-03):  bash scripts/seed-plan-lab.sh
# Output keys: plan_entries_noidx_rows=N  plan_entries_idx_rows=N  (100000 each when the file did what the brief describes)
# Needs the database container (bash scripts/db-up.sh); the application does not have to run. Nothing is written outside the database.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  '') ;;
  -h|--help) sed -n '2,8p' "$0"; exit 0 ;;
  *) sed -n '2,8p' "$0" >&2; die "unknown option: $1" ;;
esac

SQL_FILE="$PROJECT_DIR/src/main/resources/db/lab/plan-lab.sql"
[ -f "$SQL_FILE" ] || die "missing $SQL_FILE"

need_docker
load_db_passwords
[ "$(db_container_running)" = "true" ] || die "the database container $DB_CONTAINER is not running: bash scripts/db-up.sh"

DB_SCHEMA="pocketbank"
log "running db/lab/plan-lab.sql in schema $DB_SCHEMA (this fills 100000 rows per table; it can take a few seconds)"
dc_exec_psql -q < "$SQL_FILE" || die "plan-lab.sql failed (see the psql message above)"

# The SQL goes into a variable first (read -d ''), because a here-document containing quotes and parentheses inside $( )
# is parsed badly by macOS bash 3.2.
IFS= read -r -d '' COUNT_SQL <<'EOSQL' || true
SELECT 'plan_entries_noidx_rows', count(*) FROM plan_entries_noidx;
SELECT 'plan_entries_idx_rows', count(*) FROM plan_entries_idx;
EOSQL
COUNTS="$(printf '%s\n' "$COUNT_SQL" | dc_exec_psql -q -At -F '=')" || die "could not count the plan lab rows"
printf '%s\n' "$COUNTS"
`````

## `scripts/seed.sh`

`````bash
#!/usr/bin/env bash
# seed.sh - resets the fixture of the RUNNING application: ledger and transfers of THIS schema (or Mongo database) deleted, accounts
# ACC-A, ACC-B, ACC-C, ... re-created with the given opening balance, extra accounts deleted
# (POST /admin/fixture/reset?balanceMinor=N&accounts=N&confirm=RESET-POCKETBANK).
#
# Usage (from week-03):
#   bash scripts/seed.sh [--accounts N] [--balance MINOR] [--port N]
#     --accounts N     number of accounts, 2..20 (default 2: ACC-A "Asha Rao" and ACC-B "Bala Iyer")
#     --balance MINOR  opening balance of every account in minor units (paise), 0..100000000 (default 1000000 = INR 10,000.00)
#     --port N         target an instance on another port (1024..65535); default is read from .run/ like every other script
# Output keys: seed_url=URL  seed_accounts=N  seed_balance_minor=N  seed_total_minor=N  then the server's JSON answer.
# The admin token is read from .run/admin-token and sent through curl's stdin configuration, never on a command line.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

ACCOUNTS="2"
BALANCE="1000000"
PORT=""
while [ $# -gt 0 ]; do
  case "$1" in
    --accounts) [ $# -ge 2 ] || die "--accounts needs a value"; ACCOUNTS="$2"; shift 2 ;;
    --balance) [ $# -ge 2 ] || die "--balance needs a value"; BALANCE="$2"; shift 2 ;;
    --port) [ $# -ge 2 ] || die "--port needs a value"; PORT="$2"; shift 2 ;;
    -h|--help) sed -n '2,12p' "$0"; exit 0 ;;
    *) sed -n '2,12p' "$0" >&2; die "unknown option: $1" ;;
  esac
done
is_uint "$ACCOUNTS" || die "--accounts must be an integer"
{ [ "$ACCOUNTS" -ge 2 ] && [ "$ACCOUNTS" -le 20 ]; } || die "--accounts must be between 2 and 20"
is_uint "$BALANCE" || die "--balance must be an integer number of minor units"
{ [ "$BALANCE" -ge 0 ] && [ "$BALANCE" -le 100000000 ]; } || die "--balance must be between 0 and 100000000"
if [ -n "$PORT" ]; then is_port "$PORT" || die "--port must be a number between 1024 and 65535"; fi
need_cmd curl

if [ -n "$PORT" ]; then URL="http://127.0.0.1:$PORT"; else URL="$(url_of)"; fi
[ "$(http_status "$URL/actuator/health" 5)" != "000" ] || die "no PocketBank answers on $URL: start it first (bash scripts/start.sh)"

admin_call POST "$URL/admin/fixture/reset?balanceMinor=$BALANCE&accounts=$ACCOUNTS&confirm=RESET-POCKETBANK"
if [ "$HTTP_CODE" != "200" ]; then
  die "fixture reset on $URL failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>}"
fi
GOT="$(json_num "$HTTP_BODY" accounts)"
[ "$GOT" = "$ACCOUNTS" ] || die "fixture reset answered without the expected account count ($ACCOUNTS): $HTTP_BODY"
echo "seed_url=$URL"
echo "seed_accounts=$GOT"
echo "seed_balance_minor=$(json_num "$HTTP_BODY" balanceMinor)"
echo "seed_total_minor=$(json_num "$HTTP_BODY" totalMinor)"
echo "$HTTP_BODY"
`````

## `scripts/start.sh`

`````bash
#!/usr/bin/env bash
# start.sh - starts PocketBank in the background (loopback only), after making sure the database container is up.
#
# Usage (from week-03):
#   bash scripts/start.sh [--persistence jdbc|jpa|mongo] [--lab] [--pool N] [--heap 512m] [--port N]
#                         [--strategy NAME] [--isolation NAME] [--lock-order ID|REQUEST] [--max-attempts N] [--jfr .run/FILE.jfr]
#
#   --persistence X    adapter of the TRANSFER write path (and of the reads for mongo): jdbc (default), jpa, or mongo. mongo starts the
#                      MongoDB replica-set container too (db-up.sh --mongo) and is UNVERIFIED (checks C-13, C-14).
#   --lab              enable the /lab/* endpoints and the lab-only options (POCKETBANK_LAB_ENABLED=true)
#   --pool N           HikariCP maximum-pool-size AND minimum-idle (1..50; the isolation probe needs 3 or more)
#   --heap 512m        -Xms and -Xmx (default POCKETBANK_HEAP or 512m)
#   --port N           port of the instance (1024..65535; default POCKETBANK_PORT or 20301)
#   --strategy NAME    DEFAULT strategy: CONDITIONAL_UPDATE | PESSIMISTIC | OPTIMISTIC | UNSAFE_READ_MODIFY_WRITE (the last needs --lab
#                      and --persistence jdbc; PESSIMISTIC is not supported by mongo)
#   --isolation NAME   DEFAULT isolation: READ_COMMITTED | REPEATABLE_READ | SERIALIZABLE (ignored by mongo)
#   --lock-order X     DEFAULT lock order: ID | REQUEST (REQUEST needs --lab: opposite-direction transfers can deadlock)
#   --max-attempts N   retry attempts of the transfer service (1..50)
#   --jfr FILE         record with Java Flight Recorder (recording named "pocketbank"); FILE must start with .run/ and end in .jfr
#
# ENVIRONMENT HYGIENE (Week 02 defect 51): the JVM must not inherit stray configuration. Right after the tunable defaults
# POCKETBANK_PORT, POCKETBANK_HEAP and POCKETBANK_POOL_SIZE (exported or from .env) have been read, this script UNSETS every exported
# POCKETBANK_*, SPRING_*, SERVER_*, MANAGEMENT_* and PB_* variable (the same scrub as test.sh), and only then applies the flags. Every
# start prints one line per flag-controlled setting with the effective value and its source (flag, environment, .env, script default
# or application default) and the NAMES (never the values) of the inherited variables that were ignored.
#
# The chosen port and mode are persisted to .run/port + .run/mode, and every other script reads them (they win over POCKETBANK_PORT),
# so a non-default --port is not forgotten (Week 01 defect).
#
# SECURITY: a random admin token is generated for every start into .run/admin-token (mode 600). The token goes to the JVM ONLY through
# the environment variable PB_ADMIN_TOKEN, the database password ONLY through PB_DB_PASSWORD (read from .run/db-app-password) and, for
# --persistence mongo, the Mongo root password ONLY through PB_MONGO_ROOT_PASSWORD; none is on a command line and none is printed. The
# flags travel as POCKETBANK_* / SPRING_* variables (non-secret). JFR event jdk.InitialEnvironmentVariable is switched off for --jfr
# recordings so the environment is not written to the file (UNVERIFIED option syntax, check C-17/C-20), but heap dumps and 'ps eww' can
# still show it: treat .run/ as sensitive and delete it with: bash scripts/reset.sh --yes
set -euo pipefail
umask 077
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

usage() { awk 'NR > 1 && /^set -euo pipefail/ { exit } NR > 1 { print }' "$0"; }
need_val() { # option, then the argument list from the caller: the value must exist and must not look like an option
  [ "$#" -ge 2 ] && [ "${2#--}" = "$2" ] || die "$1 needs a value"
}
env_src() { # ENV_VAR_NAME -> ".env (NAME)" or "environment (NAME)" (the variable is known to be set)
  case " $ENV_FROM_FILE " in
    *" $1 "*) printf '.env (%s)' "$1" ;;
    *) printf 'environment (%s)' "$1" ;;
  esac
}
range_check() { # name value min max
  is_int "$2" || die "$1 must be an integer"
  { [ "$2" -ge "$3" ] && [ "$2" -le "$4" ]; } || die "$1 must be between $3 and $4"
}

# ---- 1. tunable defaults from the environment or .env (read BEFORE the scrub), then the flags
HEAP="${POCKETBANK_HEAP:-}"
POOL="${POCKETBANK_POOL_SIZE:-}"
PORT="${POCKETBANK_PORT:-}"
HEAP_SRC="script default"; POOL_SRC=""; PORT_SRC="script default"
if [ -n "$HEAP" ]; then HEAP_SRC="$(env_src POCKETBANK_HEAP)"; else HEAP="512m"; fi
if [ -n "$POOL" ]; then POOL_SRC="$(env_src POCKETBANK_POOL_SIZE)"; fi
if [ -n "$PORT" ]; then PORT_SRC="$(env_src POCKETBANK_PORT)"; else PORT="$APP_PORT_DEFAULT"; fi
PERSISTENCE=""; LAB=""; STRATEGY=""; ISOLATION=""; LOCK_ORDER=""; MAX_ATTEMPTS=""; JFR=""

while [ $# -gt 0 ]; do
  case "$1" in
    --persistence) need_val "$@"; PERSISTENCE="$2"; shift 2 ;;
    --lab) LAB="true"; shift ;;
    --pool) need_val "$@"; POOL="$2"; POOL_SRC="flag --pool"; shift 2 ;;
    --heap) need_val "$@"; HEAP="$2"; HEAP_SRC="flag --heap"; shift 2 ;;
    --port) need_val "$@"; PORT="$2"; PORT_SRC="flag --port"; shift 2 ;;
    --strategy) need_val "$@"; STRATEGY="$2"; shift 2 ;;
    --isolation) need_val "$@"; ISOLATION="$2"; shift 2 ;;
    --lock-order) need_val "$@"; LOCK_ORDER="$2"; shift 2 ;;
    --max-attempts) need_val "$@"; MAX_ATTEMPTS="$2"; shift 2 ;;
    --jfr) need_val "$@"; JFR="$2"; shift 2 ;;
    -h|--help) usage; exit 0 ;;
    *) usage >&2; die "unknown option: $1" ;;
  esac
done

# ---- 2. scrub the ambient environment (exported variables only), keeping the names for the report
SCRUBBED=""
for _prefix in POCKETBANK_ SPRING_ SERVER_ MANAGEMENT_ PB_; do
  for _v in $(compgen -A export "$_prefix" || true); do
    case "$_v" in
      POCKETBANK_PORT|POCKETBANK_HEAP|POCKETBANK_POOL_SIZE) ;;   # consumed above as tunable defaults, not "ignored"
      *) SCRUBBED="$SCRUBBED $_v" ;;
    esac
    unset "$_v"
  done
done

# ---- 3. validation
printf '%s' "$HEAP" | grep -Eq '^[0-9]{1,5}[mMgG]$' || die "--heap must look like 512m or 2g"
is_port "$PORT" || die "--port must be a number between 1024 and 65535"
case "$PORT" in 20302|20303) die "port $PORT is a database port (PostgreSQL 20302, MongoDB 20303)" ;; esac
if [ -n "$POOL" ]; then
  # 50 and not 100: PostgreSQL max_connections=100 minus the reserved superuser slots, the tests and the psql helper sessions (Week 02 item 39)
  range_check "--pool" "$POOL" 1 50
fi
if [ -n "$MAX_ATTEMPTS" ]; then range_check "--max-attempts" "$MAX_ATTEMPTS" 1 50; fi
case "$PERSISTENCE" in ''|jdbc|jpa|mongo) ;; *) die "--persistence must be jdbc, jpa or mongo" ;; esac
case "$STRATEGY" in
  ''|CONDITIONAL_UPDATE|PESSIMISTIC|OPTIMISTIC|UNSAFE_READ_MODIFY_WRITE) ;;
  *) die "--strategy must be CONDITIONAL_UPDATE, PESSIMISTIC, OPTIMISTIC or UNSAFE_READ_MODIFY_WRITE" ;;
esac
case "$ISOLATION" in
  ''|READ_COMMITTED|REPEATABLE_READ|SERIALIZABLE) ;;
  *) die "--isolation must be READ_COMMITTED, REPEATABLE_READ or SERIALIZABLE" ;;
esac
case "$LOCK_ORDER" in ''|ID|REQUEST) ;; *) die "--lock-order must be ID or REQUEST" ;; esac
if [ "$STRATEGY" = "UNSAFE_READ_MODIFY_WRITE" ] && [ "$LAB" != "true" ]; then
  die "--strategy UNSAFE_READ_MODIFY_WRITE is the flawed lab baseline (it loses updates): it is refused without --lab"
fi
if [ "$LOCK_ORDER" = "REQUEST" ] && [ "$LAB" != "true" ]; then
  die "--lock-order REQUEST lets opposite-direction transfers deadlock: it is refused without --lab"
fi
EFF_PERSISTENCE="${PERSISTENCE:-$(prop_default pocketbank.persistence)}"
case "$EFF_PERSISTENCE" in jdbc|jpa|mongo) ;; *) EFF_PERSISTENCE="jdbc" ;; esac
if [ "$STRATEGY" = "UNSAFE_READ_MODIFY_WRITE" ] && [ "$EFF_PERSISTENCE" != "jdbc" ]; then
  die "UNSAFE_READ_MODIFY_WRITE is supported by --persistence jdbc only (jpa and mongo answer 400 unsupported_option)"
fi
if [ "$STRATEGY" = "PESSIMISTIC" ] && [ "$EFF_PERSISTENCE" = "mongo" ]; then
  die "PESSIMISTIC is not supported by --persistence mongo (400 unsupported_option)"
fi
if [ -n "$JFR" ]; then
  printf '%s' "$JFR" | grep -Eq '^\.run/[A-Za-z0-9._/-]+\.jfr$' || die "--jfr must be a path under .run/ ending in .jfr, using only letters, digits, . _ / -"
  case "$JFR" in *..*) die "--jfr must not contain '..'" ;; esac
fi

require_java21
need_cmd curl
mkdir -p "$RUN_DIR/logs"

if pid="$(app_pid)"; then
  die "the application is already running (pid $pid). Stop it first: bash scripts/stop.sh"
fi
rm -f "$(pid_file)" "$(port_file)" "$(mode_file)"
if port_in_use "$PORT"; then
  die "port $PORT on 127.0.0.1 is already in use by something else. Pick another with --port N"
fi

if [ "$EFF_PERSISTENCE" = "mongo" ]; then
  bash "$PROJECT_DIR/scripts/db-up.sh" --mongo || die "the databases could not be started (see above)"
else
  bash "$PROJECT_DIR/scripts/db-up.sh" || die "the database could not be started (see above)"
fi
ensure_jar

# ---- 4. secrets for this start: a NEW admin token every time, the generated passwords from .run/
new_token() {
  if command -v openssl >/dev/null 2>&1; then
    openssl rand -hex 24
  else
    od -An -N24 -tx1 /dev/urandom | tr -d ' \n'
  fi
}
TOKEN="$(new_token)"
[ -n "$TOKEN" ] || die "could not generate an admin token"
printf '%s' "$TOKEN" > "$RUN_DIR/admin-token"
chmod 600 "$RUN_DIR/admin-token"
DBPW="$(cat "$RUN_DIR/db-app-password")"
[ -n "$DBPW" ] || die "empty .run/db-app-password: run 'bash scripts/reset.sh --yes' and start again"
MONGOPW=""
if [ "$EFF_PERSISTENCE" = "mongo" ]; then
  MONGOPW="$(cat "$RUN_DIR/mongo-root-password")"
  [ -n "$MONGOPW" ] || die "empty .run/mongo-root-password: run 'bash scripts/reset.sh --yes' and start again"
fi

JVM_OPTS=("-Xms$HEAP" "-Xmx$HEAP" "-XX:+UseG1GC")
if [ -n "$JFR" ]; then
  JVM_OPTS+=("-XX:StartFlightRecording=name=pocketbank,filename=$JFR,settings=profile,dumponexit=true,jdk.InitialEnvironmentVariable#enabled=false")
fi
APP_ARGS=("--server.port=$PORT")

LOG="$(log_file)"
cd "$PROJECT_DIR"

# ---- 5. report: one line per flag-controlled setting, with its source
effective_line() { # label value source application-property-key
  if [ -n "$2" ]; then
    log "effective $1 = $2  (source: $3)"
  else
    log "effective $1 = $(prop_default "$4")  (source: application default, application.properties)"
  fi
}
effective_line "persistence      " "$PERSISTENCE" "flag --persistence" "pocketbank.persistence"
effective_line "lab endpoints    " "$LAB" "flag --lab" "pocketbank.lab.enabled"
effective_line "default strategy " "$STRATEGY" "flag --strategy" "pocketbank.transfer.strategy"
effective_line "default isolation" "$ISOLATION" "flag --isolation" "pocketbank.transfer.isolation"
effective_line "default lockorder" "$LOCK_ORDER" "flag --lock-order" "pocketbank.transfer.lock-order"
effective_line "retry attempts   " "$MAX_ATTEMPTS" "flag --max-attempts" "pocketbank.retry.max-attempts"
effective_line "hikari pool size " "$POOL" "$POOL_SRC" "spring.datasource.hikari.maximum-pool-size"
log "effective heap            = $HEAP  (source: $HEAP_SRC)"
log "effective port            = $PORT  (source: $PORT_SRC)"
if [ -n "$SCRUBBED" ]; then
  log "ignored inherited variables (names only, removed before the flags were applied):$SCRUBBED"
else
  log "ignored inherited variables: none"
fi
if [ -n "${JAVA_TOOL_OPTIONS:-}${JDK_JAVA_OPTIONS:-}${_JAVA_OPTIONS:-}" ]; then
  log "WARNING: JAVA_TOOL_OPTIONS / JDK_JAVA_OPTIONS / _JAVA_OPTIONS is set in your shell; the JVM applies it (not scrubbed: Maven and proxies may need it)"
fi
if [ "$EFF_PERSISTENCE" = "mongo" ]; then
  log "UNVERIFIED: persistence mongo uses the MongoDB 7 replica-set container (checks C-13, C-14)"
fi

# The environment is assembled inside a subshell that then exec's java, so values live only in that process's environment
# (never in the argument list of 'env' or of anything else). $! is the pid of the subshell, which becomes the JVM.
# Non-secret flags are exported ONLY when given; otherwise application.properties decides (the ambient environment was scrubbed).
# Relaxed binding (UNVERIFIED, C-19): pocketbank.transfer.lock-order <- POCKETBANK_TRANSFER_LOCKORDER, pocketbank.retry.max-attempts
# <- POCKETBANK_RETRY_MAXATTEMPTS (dashes are dropped in the environment form).
(
  export PB_ADMIN_TOKEN="$TOKEN"
  export PB_DB_PASSWORD="$DBPW"
  if [ -n "$MONGOPW" ]; then export PB_MONGO_ROOT_PASSWORD="$MONGOPW"; fi
  if [ -n "$PERSISTENCE" ]; then export POCKETBANK_PERSISTENCE="$PERSISTENCE"; fi
  if [ "$LAB" = "true" ]; then export POCKETBANK_LAB_ENABLED="true"; fi
  if [ -n "$STRATEGY" ]; then export POCKETBANK_TRANSFER_STRATEGY="$STRATEGY"; fi
  if [ -n "$ISOLATION" ]; then export POCKETBANK_TRANSFER_ISOLATION="$ISOLATION"; fi
  if [ -n "$LOCK_ORDER" ]; then export POCKETBANK_TRANSFER_LOCKORDER="$LOCK_ORDER"; fi
  if [ -n "$MAX_ATTEMPTS" ]; then export POCKETBANK_RETRY_MAXATTEMPTS="$MAX_ATTEMPTS"; fi
  if [ -n "$POOL" ]; then
    export SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE="$POOL"
    export SPRING_DATASOURCE_HIKARI_MINIMUM_IDLE="$POOL"
  fi
  unset PGPASSWORD
  exec nohup java "${JVM_OPTS[@]}" -jar "target/$JAR_NAME" "${APP_ARGS[@]}" >> "$LOG" 2>&1 < /dev/null
) &
echo "$!" > "$(pid_file)"
unset TOKEN DBPW MONGOPW

printf '%s\n' "$PORT" > "$(port_file)"
printf 'port=%s persistence=%s heap=%s lab=%s strategy=%s isolation=%s lock_order=%s max_attempts=%s pool=%s jfr=%s\n' \
  "$PORT" "$EFF_PERSISTENCE" "$HEAP" "${LAB:-false}" "${STRATEGY:-default}" "${ISOLATION:-default}" "${LOCK_ORDER:-default}" \
  "${MAX_ATTEMPTS:-default}" "${POOL:-default}" "${JFR:-none}" > "$(mode_file)"

if wait_ready 90; then
  log "ready: http://127.0.0.1:$PORT  (pid $(sed -n '1p' "$(pid_file)"), log ${LOG#"$PROJECT_DIR"/})"
  log "admin token file: .run/admin-token (mode 600; never printed; delete the .run folder when finished)"
  exit 0
fi
log "the application did not become ready within 90 seconds (or exited); last log lines:"
tail -n 25 "$LOG" >&2 || true
bash "$PROJECT_DIR/scripts/stop.sh" >/dev/null 2>&1 || true
exit 1
`````

## `scripts/stop.sh`

`````bash
#!/usr/bin/env bash
# stop.sh - stops the PocketBank application recorded in .run/. Idempotent. The database containers keep running.
#
# Usage (from week-03):
#   bash scripts/stop.sh                  stop the application, leave the database containers running
#   bash scripts/stop.sh --with-db        also stop the PostgreSQL and (when it exists) the MongoDB container
#                                         (docker compose -p pocketbank-w03 --profile mongo stop; the data volumes are kept)
#
# The application gets SIGTERM (graceful: lets a JFR recording finish dumping), a bounded wait of 25 seconds, then SIGKILL, and only
# for the pid in its pid file after checking that the process really is pocketbank.jar (guards against pid reuse). It never uses pkill
# or killall, and docker is only ever addressed with -p pocketbank-w03 (never prune, never another container).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

WITH_DB="false"
while [ $# -gt 0 ]; do
  case "$1" in
    --with-db) WITH_DB="true"; shift ;;
    -h|--help) sed -n '2,11p' "$0"; exit 0 ;;
    *) sed -n '2,11p' "$0" >&2; die "unknown option: $1" ;;
  esac
done

clear_files() { rm -f "$(pid_file)" "$(port_file)" "$(mode_file)"; }

pf="$(pid_file)"
if [ ! -f "$pf" ]; then
  log "application: not running (no pid file)"
  clear_files
else
  pid="$(sed -n '1p' "$pf")"
  case "$pid" in
    ''|*[!0-9]*) clear_files; log "application: removed an invalid pid file"; pid="" ;;
  esac
  if [ -n "$pid" ]; then
    if ! kill -0 "$pid" 2>/dev/null; then
      clear_files
      log "application: not running (stale pid file removed)"
    else
      cmd="$(ps -p "$pid" -o command= 2>/dev/null || true)"
      case "$cmd" in
        *pocketbank.jar*)
          log "application: stopping pid $pid (SIGTERM)"
          kill -TERM "$pid" 2>/dev/null || true
          i=0
          while [ "$i" -lt 25 ]; do
            kill -0 "$pid" 2>/dev/null || break
            i=$((i + 1))
            sleep 1
          done
          if kill -0 "$pid" 2>/dev/null; then
            log "application: still running after 25 s: SIGKILL"
            kill -KILL "$pid" 2>/dev/null || true
            j=0
            while [ "$j" -lt 5 ] && kill -0 "$pid" 2>/dev/null; do
              j=$((j + 1))
              sleep 1
            done
          fi
          clear_files
          log "application: stopped"
          ;;
        *)
          clear_files
          log "application: pid $pid is not a pocketbank.jar process; refusing to signal it, files removed"
          ;;
      esac
    fi
  fi
fi

if [ "$WITH_DB" = "true" ]; then
  if ! command -v docker >/dev/null 2>&1 || ! docker compose version >/dev/null 2>&1; then
    log "docker compose is not available: the database containers were not touched"
  elif [ -z "$(db_container_running)" ] && [ -z "$(mongo_container_running)" ]; then
    log "database containers $DB_CONTAINER and $MONGO_CONTAINER do not exist: nothing to stop"
  else
    load_db_passwords_for_teardown
    log "stopping the database containers (docker compose -p $COMPOSE_PROJECT --profile mongo stop; the volumes and their data are kept)"
    dc --profile mongo stop || log "docker compose stop failed (see above)"
  fi
fi
`````

## `scripts/test.sh`

`````bash
#!/usr/bin/env bash
# test.sh - starts the Compose database, runs the unit and integration tests with Maven and prints a short summary.
#
# Usage (from week-03):  bash scripts/test.sh [--mongo]
# The tests need a REAL PostgreSQL (never H2): this script runs 'bash scripts/db-up.sh' first, then exports
#   POCKETBANK_TEST_JDBC_URL = jdbc:postgresql://127.0.0.1:20302/pocketbank?currentSchema=pocketbank_test   (a fixed value)
#   PB_DB_PASSWORD           = the generated application password (environment only, never a command line)
# and nothing else: every other POCKETBANK_*, SPRING_*, SERVER_*, MANAGEMENT_* and PB_* variable is removed from the environment
# first, because Spring reads the process environment (relaxed binding) and a leftover value from .env, a start.sh experiment or
# your shell would silently change what the tests expect. An unreachable database makes the tests FAIL loudly (never skip).
#   --mongo  (UNVERIFIED, checks C-13 and C-14) also starts the MongoDB replica-set container (db-up.sh --mongo) and exports, for
#            the opt-in Mongo test class: POCKETBANK_TEST_MONGO_PASSWORD and PB_MONGO_ROOT_PASSWORD (the generated root password,
#            environment only), POCKETBANK_TEST_MONGO_URI (mongodb://pb_mongo_admin@127.0.0.1:20303/?authSource=admin&directConnection=true,
#            no password inside) and POCKETBANK_TEST_MONGO_DATABASE (pocketbank_test, so the tests never touch the application's
#            database). Without --mongo the Mongo test class is reported SKIPPED, never passed.
# The first run needs internet access so Maven can download the pinned dependencies. The exit status is Maven's. Output is also
# saved under .run/results/ (it contains no secret: passwords are only in the environment).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

WITH_MONGO="false"
case "${1:-}" in
  '') ;;
  --mongo) WITH_MONGO="true" ;;
  -h|--help) sed -n '2,17p' "$0"; exit 0 ;;
  *) sed -n '2,17p' "$0" >&2; die "unknown option: $1" ;;
esac
[ $# -le 1 ] || die "at most one option is accepted"
require_java21

if [ "$WITH_MONGO" = "true" ]; then
  bash "$PROJECT_DIR/scripts/db-up.sh" --mongo || die "the test databases could not be started (see above)"
else
  bash "$PROJECT_DIR/scripts/db-up.sh" || die "the test database could not be started (see above)"
fi
TEST_PASSWORD="$(cat "$RUN_DIR/db-app-password")"
[ -n "$TEST_PASSWORD" ] || die "empty .run/db-app-password"
MONGO_PASSWORD=""
if [ "$WITH_MONGO" = "true" ]; then
  MONGO_PASSWORD="$(cat "$RUN_DIR/mongo-root-password")"
  [ -n "$MONGO_PASSWORD" ] || die "empty .run/mongo-root-password"
fi

for _prefix in POCKETBANK_ SERVER_ SPRING_ MANAGEMENT_ PB_; do
  for _v in $(compgen -A export "$_prefix" || true); do unset "$_v"; done
done
export POCKETBANK_TEST_JDBC_URL="jdbc:postgresql://127.0.0.1:20302/pocketbank?currentSchema=pocketbank_test"
export PB_DB_PASSWORD="$TEST_PASSWORD"
unset TEST_PASSWORD
if [ "$WITH_MONGO" = "true" ]; then
  export POCKETBANK_TEST_MONGO_PASSWORD="$MONGO_PASSWORD"
  export PB_MONGO_ROOT_PASSWORD="$MONGO_PASSWORD"
  export POCKETBANK_TEST_MONGO_URI="mongodb://pb_mongo_admin@127.0.0.1:20303/?authSource=admin&directConnection=true"
  export POCKETBANK_TEST_MONGO_DATABASE="pocketbank_test"
fi
unset MONGO_PASSWORD

OUT="$(result_file test)"
status=0
bash "$PROJECT_DIR/scripts/_mvn.sh" test 2>&1 | tee "$OUT" || status=$?
echo
echo "== Surefire summary (from $OUT) =="
grep -E 'Tests run:|BUILD (SUCCESS|FAILURE)|ERROR\]' "$OUT" | tail -n 15 || true
echo "maven_exit_status=$status"
exit "$status"
`````

## `scripts/thread-dump.sh`

`````bash
#!/usr/bin/env bash
# thread-dump.sh - captures a thread dump of the running PocketBank with the JDK's jcmd.
#
# Usage (from week-03):  bash scripts/thread-dump.sh [PID] [--json] [--any-pid]
#   default    jcmd PID Thread.print            -> .run/dumps/threads-<timestamp>.txt (platform threads only)
#   PID        an explicit PID is accepted ONLY when it is the PocketBank pid recorded under .run/ (and still a pocketbank.jar
#              process); anything else is refused unless --any-pid is given
#   --any-pid  OPT-IN, off by default: allow ANY PID of this user. A warning is printed: this dumps the threads of a process that may
#              have nothing to do with PocketBank, and a thread dump can expose that process's class names, thread names and
#              sometimes data in stack frames. --json is never allowed together with --any-pid for an unrecorded PID.
#   --json     also jcmd PID Thread.dump_to_file -format=json .run/dumps/threads-<timestamp>.json
#              (the JSON dump also lists VIRTUAL threads, which Thread.print does not; the relative path is resolved by the
#              target JVM, which scripts/start.sh launches with week-03 as its working directory, so --json is allowed ONLY for
#              the PocketBank pid recorded in .run/)
# Output keys: thread_dump_file=PATH, thread_dump_json_file=PATH (with --json), blocked_threads=N, runnable_threads=N,
#              waiting_threads=N.
# All arguments are validated BEFORE jcmd is run. Thread dumps contain thread names and stack traces only (no heap contents),
# but still treat them as internal data.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

usage() { sed -n '2,18p' "$0"; }
PID=""
JSON="false"
ANY_PID="false"
while [ $# -gt 0 ]; do
  case "$1" in
    --json) JSON="true"; shift ;;
    --any-pid) ANY_PID="true"; shift ;;
    -h|--help) usage; exit 0 ;;
    -*) usage >&2; die "unknown option: $1" ;;
    *)
      [ -z "$PID" ] || die "only one PID may be given"
      PID="$1"
      shift
      ;;
  esac
done
if [ -z "$PID" ]; then
  PID="$(app_pid || true)"
  [ -n "$PID" ] || die "PocketBank is not running and no PID was given"
fi
printf '%s' "$PID" | grep -Eq '^[0-9]{1,9}$' || die "PID must be a number"
kill -0 "$PID" 2>/dev/null || die "no process with pid $PID"
RECORDED_APP="$(app_pid || true)"
RECORDED="false"
if [ -n "$RECORDED_APP" ] && [ "$PID" = "$RECORDED_APP" ]; then
  RECORDED="true"
fi
if [ "$RECORDED" != "true" ]; then
  if [ "$ANY_PID" != "true" ]; then
    die "pid $PID is not the PocketBank process recorded under .run/. Refusing. Use --any-pid to dump an unrelated process (not recommended)."
  fi
  log "WARNING: --any-pid: dumping the threads of pid $PID, which is NOT the recorded PocketBank process. The dump may expose that process's internals and data."
  [ "$JSON" != "true" ] || die "--json is allowed only for the PocketBank process started by scripts/start.sh (the JVM writes the file relative to its own working directory)"
fi
need_cmd jcmd

mkdir -p "$RUN_DIR/dumps"
STAMP="$(date +%Y%m%d-%H%M%S)"
OUT="$RUN_DIR/dumps/threads-$STAMP.txt"
jcmd "$PID" Thread.print > "$OUT"
JSON_FILE=""
if [ "$JSON" = "true" ]; then
  if jcmd "$PID" Thread.dump_to_file -format=json ".run/dumps/threads-$STAMP.json" >/dev/null; then
    JSON_FILE=".run/dumps/threads-$STAMP.json"
  else
    log "JSON dump failed (needs Java 21 jcmd and the same working directory)"
  fi
fi

count() { grep -c "$1" "$OUT" || true; }
echo "thread_dump_file=.run/dumps/threads-$STAMP.txt"
if [ -n "$JSON_FILE" ]; then echo "thread_dump_json_file=$JSON_FILE"; fi
echo "blocked_threads=$(count 'java.lang.Thread.State: BLOCKED')"
echo "runnable_threads=$(count 'java.lang.Thread.State: RUNNABLE')"
echo "waiting_threads=$(count 'java.lang.Thread.State: .*WAITING')"
`````

