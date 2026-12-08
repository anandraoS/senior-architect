#!/usr/bin/env bash
# Scenario ID      : S02-05
# Title            : Platform threads versus virtual threads on a database-bound read workload (pool size 2)
# Business impact  : "Switch on virtual threads and the service scales" is a popular claim. When the bottleneck is a small database
#                    connection pool, more threads only mean more requests WAITING for a connection. The database capacity is still
#                    pool-size / hold-time (Little's Law), so the extra concurrency shows up as queueing, timeouts or rejections.
# Prerequisites    : Java 21 on PATH, Docker with the compose plugin, Maven (the first run builds), ports 20201 and 20202 free.
#                    Runtime about 1.5 minutes (two phases of about 17 seconds plus start-up).
# Working directory: week-02   (run: bash scripts/run-scenario.sh S02-05   or   bash scenarios/S02-05.sh)
# Commands         : bash scripts/start.sh --lab --pool 2                  (platform threads)   then   ... --lab --pool 2 --vthreads
#                    bash scripts/load.sh --name s0205-LABEL -- --base URL --path '/lab/hold?ms=200' --users 50 --duration 15 --warmup 2
#                        --timeout-ms 10000 --expect-statuses 200,503 --label s0205-LABEL
#                    bash scripts/db.sh activity (sampled during the load) ; GET /admin/stats ; POST /checkout/S001/reserve during the load
#                    java -cp target/classes com.senior.phonerush.lab.LittleLaw --pool 2 --hold-ms 200
# Configuration key to change : spring.threads.virtual.enabled (start.sh --vthreads), spring.datasource.hikari.maximum-pool-size
#                    (start.sh --pool N), hold time via /lab/hold?ms= (0..5000), the read admission lane (4 permits, queue 8, wait 500 ms).
# Predicted outcome (PREDICTED, ILLUSTRATIVE, not measured): /lab/hold keeps one connection for 200 ms, so with pool 2 at most
#                    2 / 0.2 s = 10 successful holds per second whichever thread model serves the requests. Most of the 50 virtual
#                    users get 503 (admission_rejected or db_busy), quickly. The virtual-thread phase does NOT beat the platform phase by
#                    a meaningful factor. The checkout (own lane) is attempted during the saturation.
# Diagnostic hypotheses: (1) database-bound (pool) versus (2) thread-bound (Tomcat) versus (3) CPU-bound. Evidence: DB sessions never
#                    exceed the pool size, successful holds per second stay at or below the bound, threads are not the limit.
# Fix              : none for the physics: size the pool from the database, shed load early (bounded admission), shorten the transaction.
# Rollback         : restart without --vthreads / --pool (defaults: platform threads, pool 10).
# Cleanup          : the scenario stops the app and the background load (trap); the database keeps running. Full cleanup: bash scripts/reset.sh --yes
# Production adaptation: size pools from the database's capacity, not from the thread count; keep timeouts and admission limits in
#                    front of the pool; measure queue wait (hikaricp.connections.pending / usage) rather than thread count.
#
# Assertions are correctness and safety properties plus a mathematical ceiling; they are NOT performance claims. The measured numbers are printed
# for you to record (docs/11-PERFORMANCE.md); the predicted-direction comparison is reported, never failed.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
need_cmd docker
OUT="$(result_file S02-05)"
trap 'bash scripts/stop.sh >/dev/null 2>&1 || true' EXIT   # safety net for the main shell; the real cleanup is inside the group below
status=0
POOL=2
HOLD_MS=200
PLAT_RPS=""
VT_RPS=""
{
  # The cleanup trap lives INSIDE this group (a pipeline runs it in a subshell, where LOAD_PID, SAMPLER_PID and the background
  # jobs are visible): it kills the background load and sampler (with their children) and then stops the app. Exit status unchanged.
  LOAD_PID=""
  SAMPLER_PID=""
  scenario_cleanup() { kill_background_jobs "$LOAD_PID" "$SAMPLER_PID"; bash scripts/stop.sh >/dev/null 2>&1 || true; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S02-05 platform versus virtual threads, pool $POOL, 50 virtual users on /lab/hold?ms=$HOLD_MS =="
  echo "Expectations are PREDICTIONS (ILLUSTRATIVE); the measured values below are what this run produced."
  BOUND="$(awk -v p="$POOL" -v h="$HOLD_MS" 'BEGIN { printf "%.1f", p * 1000 / h }')"
  LIMIT="$(awk -v b="$BOUND" 'BEGIN { printf "%.1f", b * 1.5 }')"
  echo "-- Little's Law ceiling (ILLUSTRATIVE) --"
  run_tool LittleLaw --pool "$POOL" --hold-ms "$HOLD_MS" || echo "(LittleLaw tool failed; the bound is $BOUND holds per second by arithmetic)"
  echo "ceiling_holds_per_second=$BOUND (assertion tolerance: 1.5 x = $LIMIT)"

  run_phase() { # label expected-virtualThreads extra start flags...
    local label="$1" vt="$2"
    shift 2
    echo
    echo "-- phase: $label (expect virtualThreads=$vt) --"
    bash scripts/start.sh --lab --pool "$POOL" "$@" || { echo "start.sh failed"; exit 1; }
    refresh_urls
    ensure_classes   # Maven must never run inside the timed window: the background load below starts java from target/classes
    # warm-up with a throwaway shopper (S900) so the checkout during the saturation is not the first request on a cold JVM, then reset
    warm_up "$BASE_URL" 3 || { echo "warm-up or fixture reset failed"; exit 1; }
    mkdir -p .run/results
    cart_put "$BASE_URL" S001
    local loadfile=".run/results/s0205-$label-load.txt" samplefile=".run/results/s0205-$label-sample.txt"
    rm -f "$loadfile" "$samplefile"
    bash scripts/load.sh --name "s0205-$label" -- --base "$BASE_URL" --path "/lab/hold?ms=$HOLD_MS" --users 50 \
      --duration 15 --warmup 2 --timeout-ms 10000 --expect-statuses 200,503 --label "s0205-$label" > "$loadfile" 2>&1 &
    LOAD_PID=$!
    # wait until the load really holds a connection (bounded 10 s), then 2 s more so the sampling starts after the warm-up
    wait_load_running "$BASE_URL" 10 || echo "NOTE: /admin/stats never showed an active connection within 10 s; continuing"
    sleep 2
    sample_db_max 5 1 "$samplefile" &
    SAMPLER_PID=$!
    sleep 1
    reserve_as "$BASE_URL" S001 "s0205-$label-$(date +%s)"
    local co_code="$HTTP_CODE" co_body="$HTTP_BODY" co_time="$HTTP_TIME"
    local stats
    stats="$(admin_get "$BASE_URL/admin/stats")"
    wait "$LOAD_PID" || true
    LOAD_PID=""
    wait "$SAMPLER_PID" || true
    SAMPLER_PID=""
    local load sample inv
    load="$(cat "$loadfile")"
    sample="$(cat "$samplefile" 2>/dev/null || true)"
    inv="$(db_invariants phonerush)" || inv=""
    bash scripts/stop.sh
    echo "-- load generator output --"
    echo "$load"
    echo "-- DB sessions sampled during the load: $sample"
    echo "-- checkout during saturation: HTTP $co_code in ${co_time}s $co_body"
    echo "-- /admin/stats during the load: $stats"
    echo "-- invariants after the load --"
    echo "$inv"

    local ok secs okrps
    ok="$(load_ok "$load")"
    secs="$(kv "$load" measured_seconds)"
    okrps="$(rate_of "$ok" "$secs")"
    echo "$label: successful_holds=$ok measured_seconds=${secs:-unknown} successful_holds_per_second=${okrps:-unknown} p95_ms=$(kv "$load" p95_ms) p99_ms=$(kv "$load" p99_ms) status_503=$(kv_or_zero "$load" status_503) ceiling=$BOUND"
    case "$label" in platform) PLAT_RPS="$okrps" ;; *) VT_RPS="$okrps" ;; esac

    echo "-- assertions for phase $label --"
    assert_ge "$label: the load generator completed requests" 1 "$(kv "$load" measured_completed)"
    assert_ge "$label: at least one hold succeeded (the service kept working)" 1 "$ok"
    assert_eq "$label: no response outside {200, 503}" "none" "$(load_unexpected_statuses "$load" "200 503")"
    assert_eq "$label: generator reports no unexpected status" "0" "$(kv "$load" unexpected)"
    assert_eq "$label: no connection errors" "0" "$(kv "$load" connection_errors)"
    assert_float_le "$label: successful holds per second stay under 1.5 x the Little's Law ceiling" "$okrps" "$LIMIT"
    assert_ge "$label: DB sampling produced data" 1 "$(kv "$sample" ok_samples)"
    assert_le "$label: DB sessions of the application never exceed the pool size ($POOL)" "$POOL" "$(kv "$sample" max_app_connections)"
    assert_eq "$label: /admin/stats reports virtualThreads=$vt" "$vt" "$(json_val "$stats" virtualThreads)"
    assert_one_of "$label: checkout during read saturation is 201 or a clean 503/504" "201 503 504" "$co_code"
    if [ "$co_code" = "503" ]; then
      assert_ne "$label: a refused checkout is never admission_rejected (reads cannot consume checkout permits)" "admission_rejected" "$(json_val "$co_body" error)"
    fi
    assert_eq "$label: SQL INV-STOCK holds" "true" "$(kv "$inv" inv_stock_ok)"
    assert_eq "$label: SQL not oversold" "false" "$(kv "$inv" oversold)"
  }

  run_phase platform false
  run_phase virtual true --vthreads

  echo
  echo "== Comparison (PREDICTED direction, reported only) =="
  echo "platform_successful_holds_per_second=${PLAT_RPS:-unknown} virtual_successful_holds_per_second=${VT_RPS:-unknown} ceiling=$BOUND"
  gain="unknown"
  if is_num "${PLAT_RPS:-}" && is_num "${VT_RPS:-}"; then
    gain="$(awk -v p="$PLAT_RPS" -v v="$VT_RPS" 'BEGIN { if (v + 0 <= (p + 0) * 1.5) print "true"; else print "false" }')"
  fi
  echo "predicted_vt_adds_no_database_capacity=$gain"
  if [ "$gain" = "false" ]; then echo "NOTE: virtual threads looked faster than predicted on this run; record it and re-check the pool size and hold time."; fi

  echo
  echo "== Assertions summary =="
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
