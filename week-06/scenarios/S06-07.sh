#!/usr/bin/env bash
# Scenario ID      : S06-07
# Title            : Twenty parallel transfers, in opposite directions, never lose money or deadlock (all four architectures, PostgreSQL)
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : Two customers pay each other at the same moment. A bank that locks the sender first deadlocks when the other request locks
#                    the receiver first; a bank without locks loses an update and the books stop balancing. Every adapter locks the two
#                    account rows in ASCENDING id order inside the transaction (SELECT ... WHERE id IN (?, ?) ORDER BY id FOR UPDATE), so
#                    opposite transfers queue instead of deadlocking. A second burst fires the SAME idempotency key ten times at once: exactly
#                    one request may create the transfer, the others must be answered as replays, never as a 500 from a unique-key violation.
# Prerequisites    : Java 21, curl, the four jars built (bash scripts/build.sh all) and PostgreSQL running (bash scripts/db-up.sh). Ports
#                    20601..20604 free. The scenario starts one variant at a time with --persistence jdbc --lab and stops it again. Without the
#                    database it exits with status 2. The bursts are released together through a barrier file (bounded wait), no sleeps decide the result.
# Working directory: week-06   (run: bash scripts/run-scenario.sh S06-07   or   bash scenarios/S06-07.sh)
# Commands         : per variant: start_variant V jdbc ; lab_reset ; 10 x POST A to B 1000 and 10 x POST B to A 1000 in parallel (distinct
#                    keys) ; GET /api/v1/accounts/{id} ; GET /api/v1/audit/summary ; lab_reset ; 10 x POST A to B 1000 with ONE key in parallel ;
#                    GET /api/v1/audit/summary ; GET /api/v1/accounts/{id}
# Configuration key to change : the lock order in each jdbc adapter (ADR-008), the idempotency re-read after a unique-key violation.
# Assertions       : 56 fixed assertions = 4 variants x 14. Burst 1 (8): exactly 20 answers were 201 (1), no 5xx answer (1), ACC-A 100000 (1),
#                    ACC-B 100000 (1), audit balanced true (1), transfers 20 (1), ledgerEntries 40 (1), totalMinor 200000 (1). Burst 2, same
#                    key x 10 (6): no 5xx answer (1), exactly one 201 (1), exactly nine 200 replays (1), audit transfers 1 (1), ACC-A 99000 (1),
#                    ACC-B 101000 (1).
# Predicted outcome (PREDICTED, not measured): burst 1 ends with 100000 on each account (ten transfers each way of equal amount) and 20 transfers;
#                    burst 2 creates one transfer and nine replays.
# Diagnostic hypotheses: a 5xx in burst 1 together with a deadlock message in .run/V.log means the lock order is not ascending or the rows are
#                    locked one at a time; balanced false means a lost update (no row lock, or the balance read before the lock); a 5xx in
#                    burst 2 means the unique-key violation of idempotency_key is mapped to transfer_failed instead of being re-read and
#                    answered as a replay; fewer than nine replays with no 5xx usually means the replays answered 201 (the check ran outside
#                    the transaction).
# Fix              : lock both rows in ascending id order in the same transaction as the idempotency check, and after a unique-key violation
#                    re-read the stored transfer in a new transaction.
# Rollback         : n/a (the lab reset restores the fixture).
# Cleanup          : the trap kills the background requests, stops the variant in flight and removes the temporary result files. The database
#                    keeps running (bash scripts/db-down.sh to stop it).
# Expected runtime (ESTIMATE): 2 to 4 minutes (four JVM starts, 2 x 4 bursts).
# Production adaptation: scale the burst with a load tool, add a connection-pool limit lower than the burst, and watch lock waits in pg_stat_activity.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

command -v curl >/dev/null 2>&1 || { echo "S06-07 precondition failed: curl was not found on PATH." >&2; exit 2; }
require_db
OUT="$(result_file S06-07)"
status=0
{
  STARTED=""
  TMPD=""
  begin_variant() {
    stop_variant "$1" >/dev/null 2>&1 || true
    STARTED="$STARTED $1"
    start_variant "$@" || { echo "start of $1 failed (see .run/$1.log; jar missing? bash scripts/build.sh all)"; exit 1; }
  }
  scenario_cleanup() {
    kill_background_jobs
    local sv
    for sv in $STARTED; do ( stop_variant "$sv" ) >/dev/null 2>&1 || true; done
    if [ -n "$TMPD" ] && [ -d "$TMPD" ]; then
      rm -f "$TMPD"/* 2>/dev/null || true
      rmdir "$TMPD" 2>/dev/null || true
    fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  TMPD="$(mktemp -d "${TMPDIR:-/tmp}/pocketbank-s0607.XXXXXX")" || { echo "could not create a temporary directory"; exit 1; }

  # fire <V> <KEY> <FROM> <TO> <AMOUNT> <OUTFILE>: waits (bounded: 20 s) for the barrier file, sends one transfer, writes the HTTP status.
  fire() {
    local w=0
    while [ ! -e "$TMPD/go" ] && [ "$w" -lt 400 ]; do
      sleep 0.05
      w=$((w + 1))
    done
    transfer "$1" "$2" "$3" "$4" "$5"
    printf '%s\n' "$HTTP_CODE" > "$6"
  }
  # count_codes <prefix> <regex>: how many result files of the burst contain a status that matches.
  count_codes() { cat "$TMPD/$1".*.code 2>/dev/null | grep -Ec "$2" || true; }

  echo "== S06-07 concurrency on PostgreSQL, all four variants =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  N=0
  for V in $VARIANTS; do
    N=$((N + 1))
    echo
    echo "-- step $N: $V with --persistence jdbc --"
    begin_variant "$V" jdbc

    echo "burst 1: 10 x ACC-A to ACC-B and 10 x ACC-B to ACC-A, amount 1000, distinct keys"
    lab_reset "$V"
    rm -f "$TMPD/go"
    i=1
    while [ "$i" -le 10 ]; do
      fire "$V" "$(idem_key s0607 "$((N * 100 + i))")" ACC-A ACC-B 1000 "$TMPD/$V-b1.a$i.code" &
      fire "$V" "$(idem_key s0607 "$((N * 100 + 10 + i))")" ACC-B ACC-A 1000 "$TMPD/$V-b1.b$i.code" &
      i=$((i + 1))
    done
    touch "$TMPD/go"
    wait
    B1_201="$(count_codes "$V-b1" '^201$')"
    B1_5XX="$(count_codes "$V-b1" '^5[0-9][0-9]$')"
    B1_A="$(balance "$V" ACC-A || true)"
    B1_B="$(balance "$V" ACC-B || true)"
    api "$V" GET /api/v1/audit/summary
    B1_AUD="$HTTP_BODY"
    echo "burst 1: created=$B1_201 server_errors=$B1_5XX ACC-A=${B1_A:-?} ACC-B=${B1_B:-?} audit=$B1_AUD"

    echo "burst 2: 10 x ACC-A to ACC-B, amount 1000, ONE idempotency key"
    lab_reset "$V"
    rm -f "$TMPD/go"
    SAME_KEY="$(idem_key s0607 "$((N * 100 + 50))")"
    i=1
    while [ "$i" -le 10 ]; do
      fire "$V" "$SAME_KEY" ACC-A ACC-B 1000 "$TMPD/$V-b2.a$i.code" &
      i=$((i + 1))
    done
    touch "$TMPD/go"
    wait
    B2_201="$(count_codes "$V-b2" '^201$')"
    B2_200="$(count_codes "$V-b2" '^200$')"
    B2_5XX="$(count_codes "$V-b2" '^5[0-9][0-9]$')"
    B2_A="$(balance "$V" ACC-A || true)"
    B2_B="$(balance "$V" ACC-B || true)"
    api "$V" GET /api/v1/audit/summary
    B2_AUD="$HTTP_BODY"
    echo "burst 2: created=$B2_201 replays=$B2_200 server_errors=$B2_5XX ACC-A=${B2_A:-?} ACC-B=${B2_B:-?} audit=$B2_AUD"

    assert_eq "$V: burst 1, all 20 transfers answered 201" "20" "$B1_201"
    assert_eq "$V: burst 1, no 5xx answer (no deadlock, no unexpected failure)" "0" "$B1_5XX"
    assert_eq "$V: burst 1, ACC-A is back at 100000" "100000" "$B1_A"
    assert_eq "$V: burst 1, ACC-B is back at 100000" "100000" "$B1_B"
    assert_eq "$V: burst 1, audit says balanced" "true" "$(json_val "$B1_AUD" balanced)"
    assert_eq "$V: burst 1, audit counts 20 transfers" "20" "$(json_val "$B1_AUD" transfers)"
    assert_eq "$V: burst 1, audit counts 40 ledger entries" "40" "$(json_val "$B1_AUD" ledgerEntries)"
    assert_eq "$V: burst 1, the total is still 200000" "200000" "$(json_val "$B1_AUD" totalMinor)"
    assert_eq "$V: burst 2, no 5xx answer for ten requests with one key" "0" "$B2_5XX"
    assert_eq "$V: burst 2, exactly one request created the transfer (201)" "1" "$B2_201"
    assert_eq "$V: burst 2, nine requests were answered as replays (200)" "9" "$B2_200"
    assert_eq "$V: burst 2, audit counts one transfer" "1" "$(json_val "$B2_AUD" transfers)"
    assert_eq "$V: burst 2, ACC-A moved once" "99000" "$B2_A"
    assert_eq "$V: burst 2, ACC-B moved once" "101000" "$B2_B"
    stop_variant "$V" >/dev/null 2>&1 || true
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
