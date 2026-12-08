#!/usr/bin/env bash
# Scenario ID      : S02-07
# Title            : Bounded versus unbounded admission under overload - rejection, tail latency, protected checkout
# Business impact  : During a flash sale the product page is hammered by browsers and bots. If every request is allowed to queue for
#                    the database, latency explodes for everybody INCLUDING the few people trying to pay. A bounded admission lane
#                    rejects the excess in milliseconds ("503, retry in 1 s") and keeps capacity for checkout.
# Prerequisites    : Java 21 on PATH, Docker with the compose plugin, Maven (the first run builds), ports 20201 and 20202 free.
#                    Runtime about 1.5 minutes (two phases of about 17 seconds plus start-up).
# Working directory: week-02   (run: bash scripts/run-scenario.sh S02-07   or   bash scenarios/S02-07.sh)
# Commands         : bash scripts/start.sh --lab --pool 10                (bounded lanes: 4 permits, queue 8, wait 500 ms)
#                    bash scripts/start.sh --lab --pool 10 --unbounded    (lanes off, only the pool limits)
#                    bash scripts/load.sh --name s0207-LABEL -- --base URL --path '/lab/hold?ms=200' --users 100 --duration 15 --warmup 2
#                        --timeout-ms 10000 --expect-statuses 200,503 --label s0207-LABEL
#                    POST /checkout/S001/reserve during the load ; GET /admin/stats twice during the load ; bash scripts/db.sh activity
# Configuration key to change : phonerush.admission.mode (bounded|unbounded; unbounded needs lab), phonerush.admission.read.max-concurrent /
#                    max-queue / max-wait-ms, spring.datasource.hikari.maximum-pool-size, connection-timeout.
# Predicted outcome (PREDICTED, ILLUSTRATIVE, not measured): bounded phase: most of the 100 users are rejected quickly with 503
#                    admission_rejected, the p95 latency stays low, and the checkout succeeds (201). Unbounded phase: the 100 users queue
#                    for the pool, many wait the full connection timeout (1 s) and fail with 503 db_busy, the tail latency is much higher,
#                    and the checkout competes for the same pool (slower or db_busy). Only safety properties are asserted.
# Diagnostic hypotheses: queueing in front of the pool (unbounded) versus a slow database. Evidence: the 503 mix, p95/p99, the pool and
#                    lane counters in /admin/stats, DB sessions never above the pool size, and how the checkout fared.
# Fix              : bounded admission lanes (bulkhead) with a short wait, Retry-After on rejection, separate lanes for checkout and reads.
# Rollback         : restart without --unbounded (bounded is the default).
# Cleanup          : the scenario stops the app and the background load (trap); the database keeps running. Full cleanup: bash scripts/reset.sh --yes
# Production adaptation: put the same limits at the gateway as well, export rejected/queued counters, alert on queue wait, and keep the
#                    reject path cheaper than the work it protects.
#
# Assertions are correctness and safety properties; they are NOT performance claims. The measured numbers are printed for you to record;
# the predicted-direction checks are reported, never failed.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
need_cmd docker
OUT="$(result_file S02-07)"
trap 'bash scripts/stop.sh >/dev/null 2>&1 || true' EXIT   # safety net for the main shell; the real cleanup is inside the group below
status=0
POOL=10
B_P95=""; U_P95=""; B_SHARE=""; U_SHARE=""; B_CO=""; U_CO=""
{
  # The cleanup trap lives INSIDE this group (a pipeline runs it in a subshell, where LOAD_PID, SAMPLER_PID and the background
  # jobs are visible): it kills the background load and sampler (with their children) and then stops the app. Exit status unchanged.
  LOAD_PID=""
  SAMPLER_PID=""
  scenario_cleanup() { kill_background_jobs "$LOAD_PID" "$SAMPLER_PID"; bash scripts/stop.sh >/dev/null 2>&1 || true; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S02-07 bounded versus unbounded admission: 100 virtual users on /lab/hold?ms=200, pool $POOL =="
  echo "Expectations are PREDICTIONS (ILLUSTRATIVE); the measured values below are what this run produced."

  run_phase() { # label bounded|unbounded extra start flags...
    local label="$1" mode="$2"
    shift 2
    echo
    echo "-- phase: $label ($mode admission) --"
    bash scripts/start.sh --lab --pool "$POOL" "$@" || { echo "start.sh failed"; exit 1; }
    refresh_urls
    ensure_classes   # Maven must never run inside the timed window: the background load below starts java from target/classes
    # warm-up with a throwaway shopper (S900) so the checkout during the overload is not the first request on a cold JVM, then reset
    warm_up "$BASE_URL" 3 || { echo "warm-up or fixture reset failed"; exit 1; }
    mkdir -p .run/results
    cart_put "$BASE_URL" S001
    local loadfile=".run/results/s0207-$label-load.txt" samplefile=".run/results/s0207-$label-sample.txt"
    rm -f "$loadfile" "$samplefile"
    bash scripts/load.sh --name "s0207-$label" -- --base "$BASE_URL" --path '/lab/hold?ms=200' --users 100 \
      --duration 15 --warmup 2 --timeout-ms 10000 --expect-statuses 200,503 --label "s0207-$label" > "$loadfile" 2>&1 &
    LOAD_PID=$!
    # wait until the load really holds a connection (bounded 10 s), then 2 s more so the sampling starts after the warm-up
    wait_load_running "$BASE_URL" 10 || echo "NOTE: /admin/stats never showed an active connection within 10 s; continuing"
    sleep 2
    sample_db_max 5 1 "$samplefile" &
    SAMPLER_PID=$!
    sleep 1
    reserve_as "$BASE_URL" S001 "s0207-$label-$(date +%s)"
    local co_code="$HTTP_CODE" co_body="$HTTP_BODY" co_time="$HTTP_TIME"
    local stats1 stats2
    stats1="$(admin_get "$BASE_URL/admin/stats")"
    sleep 2
    stats2="$(admin_get "$BASE_URL/admin/stats")"
    wait "$LOAD_PID" || true
    LOAD_PID=""
    wait "$SAMPLER_PID" || true
    SAMPLER_PID=""

    echo "-- recovery: polling GET /products/$SKU for up to 15 s after the load --"
    local k=0 rec_code="" deadline
    deadline=$(( $(date +%s) + 25 ))   # overall bound: one slow GET (up to 30 s) cannot stretch the poll
    while [ "$k" -lt 15 ] && [ "$(date +%s)" -lt "$deadline" ]; do
      http_call "$BASE_URL/products/$SKU"
      rec_code="$HTTP_CODE"
      if [ "$rec_code" = "200" ]; then break; fi
      k=$((k + 1))
      sleep 1
    done
    local load sample inv
    load="$(cat "$loadfile")"
    sample="$(cat "$samplefile" 2>/dev/null || true)"
    inv="$(db_invariants phonerush)" || inv=""
    bash scripts/stop.sh
    echo "-- load generator output --"
    echo "$load"
    echo "-- DB sessions sampled during the load: $sample"
    echo "-- checkout during overload: HTTP $co_code in ${co_time}s $co_body"
    echo "-- /admin/stats during the load (first): $stats1"
    echo "-- /admin/stats during the load (about 2 s later): $stats2"
    echo "-- recovery: GET /products/$SKU -> HTTP $rec_code after $k extra seconds"
    echo "-- invariants after the load --"
    echo "$inv"

    local ok total s503 share
    ok="$(load_ok "$load")"
    total="$(kv "$load" measured_completed)"
    s503="$(kv_or_zero "$load" status_503)"
    share=""
    if is_uint "$total" && [ "$total" -gt 0 ] && is_uint "$s503"; then
      share="$(awk -v a="$s503" -v t="$total" 'BEGIN { printf "%.2f", a / t }')"
    fi
    echo "$label: admission=$mode successful_holds=$ok status_503=$s503 rejection_rate=${share:-unknown} p50_ms=$(kv "$load" p50_ms) p95_ms=$(kv "$load" p95_ms) p99_ms=$(kv "$load" p99_ms) max_ms=$(kv "$load" max_ms) checkout_http=$co_code checkout_seconds=$co_time"
    case "$mode" in
      bounded) B_P95="$(kv "$load" p95_ms)"; B_SHARE="$share"; B_CO="$co_time" ;;
      *) U_P95="$(kv "$load" p95_ms)"; U_SHARE="$share"; U_CO="$co_time" ;;
    esac

    echo "-- assertions for phase $label --"
    assert_ge "$label: the load generator completed requests" 1 "$total"
    assert_ge "$label: at least one hold succeeded (the service kept working)" 1 "$ok"
    assert_eq "$label: no response outside {200, 503}" "none" "$(load_unexpected_statuses "$load" "200 503")"
    assert_eq "$label: generator reports no unexpected status" "0" "$(kv "$load" unexpected)"
    assert_eq "$label: no connection errors" "0" "$(kv "$load" connection_errors)"
    assert_ge "$label: DB sampling produced data" 1 "$(kv "$sample" ok_samples)"
    assert_le "$label: DB sessions of the application never exceed the pool size ($POOL)" "$POOL" "$(kv "$sample" max_app_connections)"
    assert_one_of "$label: checkout during overload is 201 or a clean 503/504" "201 503 504" "$co_code"
    if [ "$co_code" = "503" ]; then
      assert_ne "$label: a refused checkout is never admission_rejected (reads cannot consume checkout permits)" "admission_rejected" "$(json_val "$co_body" error)"
    fi
    if [ "$mode" = "bounded" ]; then
      assert_eq "$label: bounded lanes protect checkout capacity: the checkout succeeds during the read overload (PREDICTED design guarantee)" "201" "$co_code"
    fi
    assert_eq "$label: the service recovers after the load (GET /products answers 200)" "200" "$rec_code"
    assert_eq "$label: SQL INV-STOCK holds" "true" "$(kv "$inv" inv_stock_ok)"
    assert_eq "$label: SQL not oversold" "false" "$(kv "$inv" oversold)"
  }

  run_phase bounded bounded
  run_phase unbounded unbounded --unbounded

  echo
  echo "== Comparison (PREDICTED direction, reported only) =="
  echo "bounded:   rejection_rate=${B_SHARE:-unknown} p95_ms=${B_P95:-unknown} checkout_seconds=${B_CO:-unknown}"
  echo "unbounded: rejection_rate=${U_SHARE:-unknown} p95_ms=${U_P95:-unknown} checkout_seconds=${U_CO:-unknown}"
  lower="unknown"
  if is_num "${B_P95:-}" && is_num "${U_P95:-}"; then
    lower="$(awk -v b="$B_P95" -v u="$U_P95" 'BEGIN { if (b + 0 < u + 0) print "true"; else print "false" }')"
  fi
  echo "predicted_bounded_p95_lower_than_unbounded=$lower"
  slower="unknown"
  if is_num "${B_CO:-}" && is_num "${U_CO:-}"; then
    slower="$(awk -v b="$B_CO" -v u="$U_CO" 'BEGIN { if (u + 0 > b + 0) print "true"; else print "false" }')"
  fi
  echo "predicted_unbounded_checkout_slower_than_bounded=$slower"
  if [ "$lower" = "false" ] || [ "$slower" = "false" ]; then
    echo "NOTE: a predicted direction did not show on this run; record the numbers as measured and re-run before drawing conclusions."
  fi

  echo
  echo "== Assertions summary =="
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
