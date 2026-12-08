#!/usr/bin/env bash
# Scenario ID      : S06-06
# Title            : Swapping memory for PostgreSQL changes nothing for the caller (and the layered variant honestly refuses memory)
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : A team wants to start on an in-memory store and move to a database later without rewriting business code. In clean,
#                    hexagonal and onion architectures the persistence adapter is a plug: the property pocketbank.persistence swaps it and
#                    the inner rings do not change, so the same sequence of requests must give the same answers on memory and on jdbc. The
#                    layered variant has no such seam (its @Transactional service is tied to the JDBC transaction manager and its repositories
#                    are concrete classes), so it must say so at startup instead of misbehaving: this is the documented finding of ADR-003.
# Prerequisites    : Java 21, curl, the four jars built (bash scripts/build.sh all) and PostgreSQL running (bash scripts/db-up.sh) for the jdbc half;
#                    the scenario checks the database first (the whole scenario exits with status 2 without it). Ports 20601..20604 free. The
#                    scenario starts one variant at a time and stops it again; the password reaches the JVM only through PB_DB_PASSWORD.
# Working directory: week-06   (run: bash scripts/run-scenario.sh S06-06   or   bash scenarios/S06-06.sh)
# Commands         : bash scripts/start.sh --variant layered --persistence memory --lab (must fail) ; for clean, hexagonal, onion: start_variant V
#                    memory ; mini flow ; GET /lab/info ; stop ; start_variant V jdbc ; mini flow ; GET /lab/info. The mini flow is: lab_reset ;
#                    transfer 10000 ; the same key again ; the same key with another amount ; transfer 100000 (above the balance) ; failure
#                    AFTER_DEBIT with a transfer ; failure NONE ; both balances ; audit ; ledger of ACC-A.
# Configuration key to change : pocketbank.persistence (memory|jdbc) per variant. The layered refusal is made by scripts/start.sh itself
#                    (it dies before any JVM starts, with a message that names memory); StartupChecks inside the layered jar is the second line
#                    of defence and is exercised directly with java -jar in S06-11 (unknown values) rather than here.
# Assertions       : 15 fixed assertions = layered refusal 3 + 3 variants x 4. Layered (3): start.sh exits non-zero (1), its output or the
#                    variant log mentions memory (1), nothing answers on the layered health endpoint afterwards (1). Per variant of clean,
#                    hexagonal and onion (4): /lab/info persistence is memory in the first run (1) and jdbc in the second (1); the memory
#                    signature equals the documented expected signature (1); the jdbc signature equals the memory signature (1). The signature
#                    is: 201:TRF-000001|200|422:idempotency_key_reused|422:insufficient_funds|500:transfer_failed|90000:110000|true:1:2|1
#                    (statuses and codes of the mini flow, both balances, audit balanced:transfers:ledgerEntries, ACC-A ledger entry count).
# Predicted outcome (PREDICTED, not measured): the layered start is refused with a message naming memory; the three other variants give the same
#                    signature on both adapters, without any change in their inner rings (C-15).
# Diagnostic hypotheses: a signature that differs only on the jdbc side usually names a rollback or ordering difference of the adapters (for
#                    example a ledger written in another order, or a sequence value consumed by a rolled-back transfer); a layered start that
#                    succeeds with memory means StartupChecks does not refuse it; a message that does not mention memory is not a clear message.
# Fix              : keep the persistence ports (gateway, repository, store) in the inner ring and the SQL and the maps in the outer ring; make
#                    the memory adapter snapshot and restore all state in its unit of work.
# Rollback         : n/a (the lab reset restores the fixture).
# Cleanup          : the trap stops every variant this scenario started. The database keeps running (bash scripts/db-down.sh to stop it).
# Expected runtime (ESTIMATE): 2 to 4 minutes (seven JVM starts).
# Production adaptation: run the same contract suite against every adapter an inner ring claims to support, in the pipeline.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

command -v curl >/dev/null 2>&1 || { echo "S06-06 precondition failed: curl was not found on PATH." >&2; exit 2; }
require_db
OUT="$(result_file S06-06)"
status=0
# count_of <text> <extended regex>: number of matches, 0 when none (grep exits 1 then; '|| true' keeps pipefail quiet).
count_of() { printf '%s' "$1" | grep -oE "$2" | wc -l | tr -d ' ' || true; }
EXPECTED_SIG='201:TRF-000001|200|422:idempotency_key_reused|422:insufficient_funds|500:transfer_failed|90000:110000|true:1:2|1'
{
  STARTED=""
  begin_variant() {
    stop_variant "$1" >/dev/null 2>&1 || true
    STARTED="$STARTED $1"
    start_variant "$@" || { echo "start of $1 failed (see .run/$1.log; jar missing? bash scripts/build.sh all)"; exit 1; }
  }
  scenario_cleanup() {
    kill_background_jobs
    local sv
    for sv in $STARTED; do ( stop_variant "$sv" ) >/dev/null 2>&1 || true; done
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP

  # mini_flow <V> <n>: runs the mini flow on a running variant and sets FLOW_SIG (see the header). Keys are s0606-<RUNTAG>-<n>..<n+2>.
  mini_flow() {
    local v="$1" n="$2" k1 s
    lab_reset "$v"
    k1="$(idem_key s0606 "$n")"
    transfer "$v" "$k1" ACC-A ACC-B 10000
    s="$HTTP_CODE:$(json_val "$HTTP_BODY" transferId)"
    transfer "$v" "$k1" ACC-A ACC-B 10000
    s="$s|$HTTP_CODE"
    transfer "$v" "$k1" ACC-A ACC-B 20000
    s="$s|$HTTP_CODE:$(json_val "$HTTP_BODY" error)"
    transfer "$v" "$(idem_key s0606 "$((n + 1))")" ACC-A ACC-B 100000
    s="$s|$HTTP_CODE:$(json_val "$HTTP_BODY" error)"
    lab_failure "$v" AFTER_DEBIT
    transfer "$v" "$(idem_key s0606 "$((n + 2))")" ACC-A ACC-B 10000
    s="$s|$HTTP_CODE:$(json_val "$HTTP_BODY" error)"
    lab_failure "$v" NONE
    s="$s|$(balance "$v" ACC-A || true):$(balance "$v" ACC-B || true)"
    api "$v" GET /api/v1/audit/summary
    s="$s|$(json_val "$HTTP_BODY" balanced):$(json_val "$HTTP_BODY" transfers):$(json_val "$HTTP_BODY" ledgerEntries)"
    api "$v" GET /api/v1/accounts/ACC-A/ledger
    s="$s|$(count_of "$HTTP_BODY" '"transferId"')"
    FLOW_SIG="$s"
  }

  echo "== S06-06 persistence swap and the layered refusal =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: layered with --persistence memory must refuse to start --"
  STARTED="$STARTED layered"
  stop_variant layered >/dev/null 2>&1 || true
  REFUSE_RC=0
  REFUSE_OUT="$(bash scripts/start.sh --variant layered --persistence memory --lab 2>&1)" || REFUSE_RC=$?
  REFUSE_LOG="$(tail -n 40 "${RUN_DIR:-.run}/layered.log" 2>/dev/null || true)"
  printf '%s\n' "$REFUSE_OUT" | tail -n 15
  if variant_up layered; then REFUSE_UP="up"; else REFUSE_UP="down"; fi
  echo "start.sh exit status $REFUSE_RC, layered health: $REFUSE_UP"
  assert_ge "layered: start.sh with --persistence memory exits non-zero" 1 "$REFUSE_RC"
  assert_contains "layered: the refusal message mentions memory" "$REFUSE_OUT
$REFUSE_LOG" 'memory'
  assert_eq "layered: nothing answers on the health endpoint afterwards" "down" "$REFUSE_UP"
  stop_variant layered >/dev/null 2>&1 || true

  N=0
  for V in clean hexagonal onion; do
    N=$((N + 1))
    echo
    echo "-- step 2.$N: $V on memory, then on jdbc --"
    begin_variant "$V" memory
    mini_flow "$V" "$((N * 10 + 1))"
    MEM_SIG="$FLOW_SIG"
    api "$V" GET /lab/info
    MEM_INFO="$(json_val "$HTTP_BODY" persistence)"
    echo "memory: $MEM_SIG   (persistence=${MEM_INFO:-?})"
    stop_variant "$V" >/dev/null 2>&1 || true
    begin_variant "$V" jdbc
    mini_flow "$V" "$((N * 10 + 4))"
    JDBC_SIG="$FLOW_SIG"
    api "$V" GET /lab/info
    JDBC_INFO="$(json_val "$HTTP_BODY" persistence)"
    echo "jdbc  : $JDBC_SIG   (persistence=${JDBC_INFO:-?})"
    stop_variant "$V" >/dev/null 2>&1 || true

    assert_eq "$V: /lab/info persistence in the first run" "memory" "$MEM_INFO"
    assert_eq "$V: /lab/info persistence in the second run" "jdbc" "$JDBC_INFO"
    assert_eq "$V: the memory signature equals the documented one" "$EXPECTED_SIG" "$MEM_SIG"
    assert_eq "$V: the jdbc signature equals the memory signature" "$MEM_SIG" "$JDBC_SIG"
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
