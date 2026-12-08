#!/usr/bin/env bash
# Scenario ID      : S02-06
# Title            : HikariCP pool size sweep (2, 5, 10) under the same hold time
# Business impact  : Pool size is the single knob that sets how many requests the database works on at once. Too small and the
#                    service queues and rejects while the database is idle; too big and the database drowns in concurrent sessions
#                    (and, across many replicas, in connections). The right number comes from measurement and arithmetic, not from habit.
# Prerequisites    : Java 21 on PATH, Docker with the compose plugin, Maven (the first run builds), ports 20201 and 20202 free.
#                    Runtime about 2 minutes (three phases of about 14 seconds plus start-up).
# Working directory: week-02   (run: bash scripts/run-scenario.sh S02-06   or   bash scenarios/S02-06.sh)
# Commands         : for N in 2 5 10:  bash scripts/start.sh --lab --unbounded --pool N
#                    bash scripts/load.sh --name s0206-poolN -- --base URL --path '/lab/hold?ms=200' --users 50 --duration 12 --warmup 2
#                        --timeout-ms 10000 --expect-statuses 200,503 --label s0206-poolN
#                    bash scripts/db.sh activity (sampled during the load)
#                    java -cp target/classes com.senior.phonerush.lab.LittleLaw --pool N --hold-ms 200
#                    --unbounded switches the admission lanes off so that ONLY the pool limits concurrency (with the default read lane
#                    of 4 permits, pools of 5 and 10 could never be used by /lab/hold, which is itself a lesson in layered limits).
# Configuration key to change : spring.datasource.hikari.maximum-pool-size (start.sh --pool N), connection-timeout (1000 ms),
#                    hold time via /lab/hold?ms=. Illustrative bound: successful holds per second <= pool / hold time.
# Predicted outcome (PREDICTED, ILLUSTRATIVE, not measured): ceilings 10, 25 and 50 successful holds per second for pools 2, 5 and 10;
#                    measured throughput rises with the pool and stays at or under each ceiling; the share of 503 db_busy answers falls as
#                    the pool grows; DB sessions of the application equal the pool size at most. Only the safety properties are asserted.
# Diagnostic hypotheses: pool too small (requests wait for a connection: hikaricp pending > 0, db_busy 503) versus database slow
#                    (statement time grows with the pool size, so the extra connections only add contention). Evidence: the sessions
#                    sampled from pg_stat_activity, the rate of successful holds, the 503 share.
# Fix              : size the pool to the database (rule of thumb: a small multiple of the core count, then measure), not to the thread count.
# Rollback         : restart without --pool (default 10).
# Cleanup          : the scenario stops the app and the background load (trap); the database keeps running. Full cleanup: bash scripts/reset.sh --yes
# Production adaptation: total connections = replicas x pool must stay under max_connections (here 100) with head-room for
#                    migrations and monitoring; put a pooler (PgBouncer) in front before adding replicas.
#
# Assertions are correctness and safety properties plus a mathematical ceiling; they are NOT performance claims. The measured numbers are printed
# for you to record; the predicted-direction check is reported, never failed.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
need_cmd docker
OUT="$(result_file S02-06)"
trap 'bash scripts/stop.sh >/dev/null 2>&1 || true' EXIT   # safety net for the main shell; the real cleanup is inside the group below
status=0
HOLD_MS=200
SWEEP=""
{
  # The cleanup trap lives INSIDE this group (a pipeline runs it in a subshell, where LOAD_PID, SAMPLER_PID and the background
  # jobs are visible): it kills the background load and sampler (with their children) and then stops the app. Exit status unchanged.
  LOAD_PID=""
  SAMPLER_PID=""
  scenario_cleanup() { kill_background_jobs "$LOAD_PID" "$SAMPLER_PID"; bash scripts/stop.sh >/dev/null 2>&1 || true; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S02-06 pool size sweep 2, 5, 10: 50 virtual users on /lab/hold?ms=$HOLD_MS, admission unbounded =="
  echo "Expectations are PREDICTIONS (ILLUSTRATIVE); the measured values below are what this run produced."

  run_pool() { # pool size
    local pool="$1" bound limit
    bound="$(awk -v p="$pool" -v h="$HOLD_MS" 'BEGIN { printf "%.1f", p * 1000 / h }')"
    limit="$(awk -v b="$bound" 'BEGIN { printf "%.1f", b * 1.5 }')"
    echo
    echo "-- phase: pool $pool (Little's Law ceiling $bound successful holds per second, ILLUSTRATIVE) --"
    run_tool LittleLaw --pool "$pool" --hold-ms "$HOLD_MS" || echo "(LittleLaw tool failed; the ceiling is $bound by arithmetic)"
    bash scripts/start.sh --lab --unbounded --pool "$pool" || { echo "start.sh failed"; exit 1; }
    refresh_urls
    ensure_classes   # Maven must never run inside the timed window: the background load below starts java from target/classes
    mkdir -p .run/results
    local loadfile=".run/results/s0206-pool$pool-load.txt" samplefile=".run/results/s0206-pool$pool-sample.txt"
    rm -f "$loadfile" "$samplefile"
    bash scripts/load.sh --name "s0206-pool$pool" -- --base "$BASE_URL" --path "/lab/hold?ms=$HOLD_MS" --users 50 \
      --duration 12 --warmup 2 --timeout-ms 10000 --expect-statuses 200,503 --label "s0206-pool$pool" > "$loadfile" 2>&1 &
    LOAD_PID=$!
    # wait until the load really holds a connection (bounded 10 s), then 2 s more so the sampling starts after the warm-up
    wait_load_running "$BASE_URL" 10 || echo "NOTE: /admin/stats never showed an active connection within 10 s; continuing"
    sleep 2
    sample_db_max 4 1 "$samplefile" &
    SAMPLER_PID=$!
    wait "$LOAD_PID" || true
    LOAD_PID=""
    wait "$SAMPLER_PID" || true
    SAMPLER_PID=""
    local load sample
    load="$(cat "$loadfile")"
    sample="$(cat "$samplefile" 2>/dev/null || true)"
    bash scripts/stop.sh
    echo "-- load generator output --"
    echo "$load"
    echo "-- DB sessions sampled during the load: $sample"

    local ok secs okrps total s503 share
    ok="$(load_ok "$load")"
    secs="$(kv "$load" measured_seconds)"
    okrps="$(rate_of "$ok" "$secs")"
    total="$(kv "$load" measured_completed)"
    s503="$(kv_or_zero "$load" status_503)"
    share=""
    if is_uint "$total" && [ "$total" -gt 0 ] && is_uint "$s503"; then
      share="$(awk -v a="$s503" -v t="$total" 'BEGIN { printf "%.2f", a / t }')"
    fi
    echo "pool=$pool successful_holds=$ok successful_holds_per_second=${okrps:-unknown} ceiling=$bound status_503=$s503 share_503=${share:-unknown} p95_ms=$(kv "$load" p95_ms) p99_ms=$(kv "$load" p99_ms)"
    SWEEP="$SWEEP$pool ${okrps:-nan}
"

    echo "-- assertions for pool $pool --"
    assert_ge "pool $pool: the load generator completed requests" 1 "$total"
    assert_ge "pool $pool: at least one hold succeeded (the service kept working)" 1 "$ok"
    assert_eq "pool $pool: no response outside {200, 503}" "none" "$(load_unexpected_statuses "$load" "200 503")"
    assert_eq "pool $pool: generator reports no unexpected status" "0" "$(kv "$load" unexpected)"
    assert_eq "pool $pool: no connection errors" "0" "$(kv "$load" connection_errors)"
    assert_float_le "pool $pool: successful holds per second stay under 1.5 x the Little's Law ceiling" "$okrps" "$limit"
    assert_ge "pool $pool: DB sampling produced data" 1 "$(kv "$sample" ok_samples)"
    assert_le "pool $pool: DB sessions of the application never exceed the pool size" "$pool" "$(kv "$sample" max_app_connections)"
  }

  run_pool 2
  run_pool 5
  run_pool 10

  echo
  echo "== Sweep summary (PREDICTED direction, reported only) =="
  printf '%s' "$SWEEP" | sed 's/^/pool_and_successful_holds_per_second: /'
  monotone="$(printf '%s' "$SWEEP" | awk 'NF == 2 && $2 != "nan" { v[++n] = $2 + 0 } END { if (n < 3) { print "unknown"; exit } ok = (v[1] <= v[2] * 1.1 && v[2] <= v[3] * 1.1) ? "true" : "false"; print ok }')"
  echo "predicted_throughput_rises_with_pool=${monotone:-unknown}"
  if [ "$monotone" != "true" ]; then
    echo "NOTE: throughput did not rise with the pool on this run (the database, the host or the generator may be the limit). Record it as measured."
  fi

  echo
  echo "== Assertions summary =="
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
