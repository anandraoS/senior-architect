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
