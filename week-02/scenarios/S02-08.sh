#!/usr/bin/env bash
# Scenario ID      : S02-08
# Title            : Slow SQL and pool timeout - the pool saturates, db_busy, pg_stat_activity evidence, recovery
# Business impact  : One slow query pattern (a report, a missing index, a lock wait) holds database connections for seconds. With a
#                    small pool every connection ends up held, new requests wait for one, give up after the connection timeout and
#                    the user sees "service busy". The pool, not the CPU, is what runs out - and the evidence is in the database.
# Prerequisites    : Java 21 on PATH, Docker with the compose plugin, Maven (the first run builds), ports 20201 and 20202 free.
#                    Runtime about 1 minute.
# Working directory: week-02   (run: bash scripts/run-scenario.sh S02-08   or   bash scenarios/S02-08.sh)
# Commands         : bash scripts/start.sh --lab --pool 2               (pool 2, connection timeout 1000 ms, statement timeout 2 s)
#                    bash scripts/load.sh --name s0208 -- --base URL --path '/lab/hold?ms=1500' --users 8 --duration 12 --warmup 1
#                        --timeout-ms 10000 --expect-statuses 200,503 --label s0208
#                    GET /products/PHONE-001 six times and POST /checkout/S001/reserve DURING the load
#                    bash scripts/db.sh activity (sampled during the load: pg_sleep sessions, app connections) ; bash scripts/db.sh locks
#                    after the load: poll GET /products/PHONE-001, then a checkout
# Configuration key to change : spring.datasource.hikari.maximum-pool-size (start.sh --pool N), spring.datasource.hikari.connection-timeout
#                    (1000 ms), spring.jdbc.template.query-timeout (2 s), hold time via /lab/hold?ms= (0..5000).
# Predicted outcome (PREDICTED, not measured): 2 connections are held by /lab/hold (each 1.5 s); the rest of the callers wait up to 1 s
#                    for a connection and get 503 db_busy (or admission_rejected from the read lane); pg_stat_activity shows 1-2 active
#                    sessions running pg_sleep and never more than 2 application sessions; a checkout during the saturation either
#                    succeeds (201) or is refused cleanly with 503 db_busy, NEVER with admission_rejected (the checkout lane is separate
#                    from the read lane); after the load everything recovers (GET 200, checkout 201).
# Diagnostic hypotheses: (1) slow SQL holding connections, (2) pool too small, (3) connection leak. Evidence: pg_stat_activity (state active,
#                    wait_event PgSleep, query text), hikaricp pending/active, the db_busy 503 count, recovery once the holders finish
#                    (a leak would NOT recover).
# Fix              : find and fix the slow statement (index, query shape), shorten transactions, set statement timeouts, size the pool
#                    deliberately and keep a bounded wait.
# Rollback         : restart without --pool (default 10).
# Cleanup          : the scenario stops the app and the background load (trap); the database keeps running. Full cleanup: bash scripts/reset.sh --yes
# Production adaptation: alert on pool pending > 0 for more than a few seconds, log slow statements (log_min_duration_statement is 250 ms
#                    in compose.yaml), use pg_stat_statements to rank them, and set a statement timeout shorter than the request deadline.
#
# Assertions are correctness and safety properties; they are NOT performance claims. Counts of db_busy are printed and reported.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
need_cmd docker
OUT="$(result_file S02-08)"
trap 'bash scripts/stop.sh >/dev/null 2>&1 || true' EXIT   # safety net for the main shell; the real cleanup is inside the group below
status=0
POOL=2
{
  # The cleanup trap lives INSIDE this group (a pipeline runs it in a subshell, where LOAD_PID, SAMPLER_PID and the background
  # jobs are visible): it kills the background load and sampler (with their children) and then stops the app. Exit status unchanged.
  LOAD_PID=""
  SAMPLER_PID=""
  scenario_cleanup() { kill_background_jobs "$LOAD_PID" "$SAMPLER_PID"; bash scripts/stop.sh >/dev/null 2>&1 || true; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S02-08 slow SQL and pool timeout: pool $POOL, 8 virtual users holding a connection for 1500 ms each =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  bash scripts/start.sh --lab --pool "$POOL" || { echo "start.sh failed"; exit 1; }
  refresh_urls
  ensure_classes   # Maven must never run inside the timed window: the background load below starts java from target/classes
  # warm-up with a throwaway shopper (S900) so the checkout during the saturation is not the first request on a cold JVM, then reset
  warm_up "$BASE_URL" 3 || { echo "warm-up or fixture reset failed"; exit 1; }
  mkdir -p .run/results
  cart_put "$BASE_URL" S001
  LOADFILE=".run/results/s0208-load.txt"
  SAMPLEFILE=".run/results/s0208-sample.txt"
  rm -f "$LOADFILE" "$SAMPLEFILE"
  bash scripts/load.sh --name s0208 -- --base "$BASE_URL" --path '/lab/hold?ms=1500' --users 8 \
    --duration 12 --warmup 1 --timeout-ms 10000 --expect-statuses 200,503 --label s0208 > "$LOADFILE" 2>&1 &
  LOAD_PID=$!
  # wait until the load really holds a connection (bounded 10 s), then 1 s more so the sampling starts after the warm-up
  wait_load_running "$BASE_URL" 10 || echo "NOTE: /admin/stats never showed an active connection within 10 s; continuing"
  sleep 1
  sample_db_max 5 1 "$SAMPLEFILE" &
  SAMPLER_PID=$!

  echo
  echo "-- during saturation: six GET /products/$SKU (read lane, needs a connection) --"
  bad_reads=0; busy_seen=0; read_codes=""
  i=1
  while [ "$i" -le 6 ]; do
    http_call "$BASE_URL/products/$SKU"
    err="$(json_val "$HTTP_BODY" error)"
    echo "read $i: HTTP $HTTP_CODE ${err:+error=$err} in ${HTTP_TIME}s"
    read_codes="$read_codes$HTTP_CODE "
    case "$HTTP_CODE" in
      200) ;;
      503)
        case "$err" in
          db_busy) busy_seen=$((busy_seen + 1)) ;;
          admission_rejected) ;;
          *) bad_reads=$((bad_reads + 1)) ;;
        esac
        ;;
      *) bad_reads=$((bad_reads + 1)) ;;
    esac
    i=$((i + 1))
  done
  echo "-- during saturation: one checkout (own admission lane) --"
  reserve_as "$BASE_URL" S001 "s0208-co-$(date +%s)"
  CO_CODE="$HTTP_CODE"; CO_BODY="$HTTP_BODY"; CO_TIME="$HTTP_TIME"
  echo "checkout: HTTP $CO_CODE error=$(json_val "$CO_BODY" error) in ${CO_TIME}s $CO_BODY"
  echo "-- database evidence: db.sh locks --"
  bash scripts/db.sh locks || echo "(db.sh locks failed)"
  STATS="$(admin_get "$BASE_URL/admin/stats")"
  echo "/admin/stats during the load: $STATS"

  wait "$LOAD_PID" || true
  LOAD_PID=""
  wait "$SAMPLER_PID" || true
  SAMPLER_PID=""
  LOAD="$(cat "$LOADFILE")"
  SAMPLE="$(cat "$SAMPLEFILE" 2>/dev/null || true)"
  echo
  echo "-- load generator output --"
  echo "$LOAD"
  echo "-- DB sessions sampled during the load: $SAMPLE"
  S503="$(kv_or_zero "$LOAD" status_503)"
  echo "status_503_during_load=$S503 db_busy_seen_in_probe_reads=$busy_seen"
  # the headline claim of this scenario: the pool really saturated (a 503 during the load, or db_busy in a probe read)
  SATURATION_COUNT="$busy_seen"
  if is_uint "$S503"; then SATURATION_COUNT=$((S503 + busy_seen)); fi
  echo "saturation_signals=$SATURATION_COUNT max_pg_sleep_sessions=$(kv "$SAMPLE" max_pg_sleep_sessions)"
  if { is_uint "$S503" && [ "$S503" -gt 0 ]; } || [ "$busy_seen" -gt 0 ]; then
    echo "db_busy_or_rejection_observed=true"
  else
    echo "db_busy_or_rejection_observed=false"
    echo "NOTE: no 503 was seen on this run; the pool may not have saturated (check that the app really started with --pool $POOL and --lab)."
  fi

  echo
  echo "-- recovery: polling GET /products/$SKU for up to 20 s after the load --"
  k=0; REC_CODE=""
  deadline=$(( $(date +%s) + 30 ))   # overall bound: one slow GET (up to 30 s) cannot stretch the poll
  while [ "$k" -lt 20 ] && [ "$(date +%s)" -lt "$deadline" ]; do
    http_call "$BASE_URL/products/$SKU"
    REC_CODE="$HTTP_CODE"
    if [ "$REC_CODE" = "200" ]; then break; fi
    k=$((k + 1))
    sleep 1
  done
  echo "recovery: GET -> HTTP $REC_CODE after $k extra seconds"
  wait_no_pg_sleep 10 && POST_SLEEPERS="0" || POST_SLEEPERS="${SLEEPERS:-unknown}"
  echo "pg_sleep sessions after the load: $POST_SLEEPERS"
  # a second fixture reset gives the post-recovery checkout a clean slate (the checkout during saturation may have reserved S001)
  fixture_reset 3 || { echo "fixture reset failed"; exit 1; }
  cart_put "$BASE_URL" S002
  reserve_as "$BASE_URL" S002 "s0208-post-$(date +%s)"
  POST_CODE="$HTTP_CODE"
  echo "checkout after recovery: HTTP $POST_CODE"
  INV="$(db_invariants phonerush)" || INV=""
  echo "$INV"
  bash scripts/stop.sh

  echo
  echo "== Assertions =="
  assert_ge "the load generator completed requests" 1 "$(kv "$LOAD" measured_completed)"
  assert_eq "no response outside {200, 503} in the load" "none" "$(load_unexpected_statuses "$LOAD" "200 503")"
  assert_eq "generator reports no unexpected status" "0" "$(kv "$LOAD" unexpected)"
  assert_eq "no connection errors" "0" "$(kv "$LOAD" connection_errors)"
  assert_ge "DB sampling produced data" 1 "$(kv "$SAMPLE" ok_samples)"
  assert_ge "pool saturation was observed (503 during load or db_busy in probe reads)" 1 "$SATURATION_COUNT"
  assert_ge "pg_stat_activity showed at least one pg_sleep session during the load (the slow SQL is visible in the database)" 1 "$(kv "$SAMPLE" max_pg_sleep_sessions)"
  assert_le "DB sessions of the application never exceed the pool size ($POOL)" "$POOL" "$(kv "$SAMPLE" max_app_connections)"
  assert_eq "probe reads: only 200, db_busy 503 or admission_rejected 503" "0" "$bad_reads"
  assert_one_of "checkout during saturation is 201 or a clean 503/504" "201 503 504" "$CO_CODE"
  if [ "$CO_CODE" = "503" ]; then
    assert_ne "a refused checkout is never admission_rejected (the read overload cannot consume checkout permits)" "admission_rejected" "$(json_val "$CO_BODY" error)"
  fi
  assert_eq "recovery: GET /products answers 200 once the holders finish" "200" "$REC_CODE"
  assert_eq "recovery: no pg_sleep session remains (no connection leak)" "0" "$POST_SLEEPERS"
  assert_eq "recovery: a checkout succeeds after the saturation" "201" "$POST_CODE"
  assert_eq "SQL INV-STOCK holds" "true" "$(kv "$INV" inv_stock_ok)"
  assert_eq "SQL not oversold" "false" "$(kv "$INV" oversold)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
