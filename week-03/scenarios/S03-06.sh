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
