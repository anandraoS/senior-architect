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
