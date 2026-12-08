#!/usr/bin/env bash
# Scenario ID      : S04-10
# Title            : Thread models under a slow courier: platform vs virtual vs WebFlux
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac. Virtual-thread
#                    activation through the Boot property and the WebFlux thread names are UNVERIFIED (checks C-08, C-13, C-20).
# Business impact  : A service that waits on a slow dependency spends most of its time idle. With one platform thread per request the thread
#                    pool is the capacity limit (20 threads and a 500 ms dependency allow about 40 requests per second, however fast the CPU
#                    is); virtual threads and a non-blocking stack make waiting cheap, so the same 60 simultaneous callers are served in about
#                    one wait instead of three. None of them adds capacity to the slow dependency itself: the courier still sees every call.
#                    The scenario puts numbers next to that sentence (REPORT ONLY) and asserts only what is deterministic.
# Prerequisites    : Java 21, Maven (first build), curl, ports 20401, 20402, 20404, 20405 free. The scenario RESTARTS the application three times
#                    (mvc-platform with 20 Tomcat threads, mvc-virtual, reactive; courier delay 500 ms each time) and restores the default runtime
#                    (bash scripts/start.sh --lab) at the end, also on failure or Ctrl-C.
# Working directory: week-04   (run: bash scripts/run-scenario.sh S04-10   or   bash scenarios/S04-10.sh)
# Commands         : restart_runtime --lab --tomcat-threads 20 --courier-delay-ms 500                       (mvc-platform)
#                    restart_runtime --lab --runtime mvc-virtual --tomcat-threads 20 --courier-delay-ms 500 (mvc-virtual)
#                    restart_runtime --lab --runtime reactive --courier-delay-ms 500                         (WebFlux; no Tomcat flag)
#                    for each: lab_stats_reset ; run_lab slowload --base $BASE_URL --requests 60 --concurrency 60 --deadline-ms 2000 ;
#                    lab_stat requests.maxInFlight, threads.distinctHandlerThreads, threads.virtualHandlerThreads
# Configuration key to change : server.tomcat.threads.max (start.sh --tomcat-threads), spring.threads.virtual.enabled (start.sh --runtime mvc-virtual),
#                    the runtime itself (tracking-reactive), the courier delay (--courier-delay-ms), the request deadline (--deadline-ms).
# Assertions       : 9 fixed assertions: per runtime (mvc-platform, mvc-virtual, reactive) ok_200 = 60 and errors = 0 (6); reactive distinct handler
#                    threads <= max(4, CPU cores) (1); mvc-virtual virtual handler threads >= 1 (1); mvc-platform distinct handler threads <= 20 (1).
#                    Durations, percentiles and maxInFlight are REPORT ONLY.
# Predicted outcome (PREDICTED, not measured): every request answers 200 in every runtime (the 2000 ms budget starts when a handler starts, so
#                    requests waiting for a Tomcat thread do not consume it). mvc-platform: at most 20 requests are in the handler at once
#                    (maxInFlight about 20), the 60 requests need about three waves of 500 ms, elapsed about 1.5 to 2 s, distinct handler threads
#                    up to 20. mvc-virtual: maxInFlight about 60, elapsed about 0.6 to 1 s, handler threads are virtual (virtualHandlerThreads >= 1,
#                    one per request, so the distinct count can approach 60). reactive: maxInFlight about 60, elapsed about 0.6 to 1 s, a handful
#                    of reactor-http threads (about the number of CPU cores, at most max(4, cores) asserted). The courier receives 60 calls in each run.
# Diagnostic hypotheses: platform elapsed about 0.5 s means the Tomcat thread flag was not applied (check /lab/config tomcatMaxThreads); virtual
#                    elapsed about 1.5 s or virtualHandlerThreads 0 means the property did not switch the Tomcat executor (C-08); reactive
#                    distinct threads above the core count or an elapsed time of about 1.5 s means something blocks an event-loop thread (a Thread.sleep or a
#                    blocking client inside a handler); 503 busy answers mean the accept queue overflowed (not expected at concurrency 60).
# Fix              : size thread pools from the dependency's latency and capacity (Little's law: threads = rate x latency), prefer virtual threads
#                    or a non-blocking stack for waiting-heavy services, and bound concurrent calls to the slow dependency with a bulkhead.
# Rollback         : bash scripts/start.sh --lab (the default runtime); bash scripts/courier.sh delay 0 resets the simulator delay while running.
# Cleanup          : the trap kills background jobs and restores the default runtime (restore_default_runtime). Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): 2 to 5 minutes (three application starts of 20 to 60 seconds, three load runs of a few seconds each).
# Production adaptation: virtual threads remove the thread pool as the bottleneck but not the dependency, a connection pool, a database or memory;
#                    always add timeouts, per-dependency concurrency limits and load shedding, and load test with the real dependency latencies.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd java
OUT="$(result_file S04-10)"
status=0
# measure <tag>: restarts nothing; resets the lab counters, runs slowload against $BASE_URL, reads the thread and in-flight gauges and prints
# them. Sets M_OUT (slowload output), M_MAX_INFLIGHT, M_DISTINCT and M_VIRTUAL. The asserts of ok_200 and errors are made by the caller.
measure() {
  lab_stats_reset || { echo "lab stats reset failed"; exit 1; }
  M_OUT="$(run_lab slowload --base "$BASE_URL" --requests 60 --concurrency 60 --deadline-ms 2000)" || true
  echo "$M_OUT"
  M_MAX_INFLIGHT="$(lab_stat requests.maxInFlight || true)"
  M_DISTINCT="$(lab_stat threads.distinctHandlerThreads || true)"
  M_VIRTUAL="$(lab_stat threads.virtualHandlerThreads || true)"
  echo "REPORT $1 p50_ms=$(kv "$M_OUT" p50_ms) p95_ms=$(kv "$M_OUT" p95_ms) elapsed_ms=$(kv "$M_OUT" elapsed_ms) maxInFlight=${M_MAX_INFLIGHT:-?} distinctHandlerThreads=${M_DISTINCT:-?} virtualHandlerThreads=${M_VIRTUAL:-?}"
}
{
  BG_PIDS=""
  RESTARTED=0
  scenario_cleanup() {
    kill_background_jobs $BG_PIDS
    # subshell: restore_default_runtime may call die (exit), which must not end this trap early
    if [ "$RESTARTED" = "1" ]; then ( restore_default_runtime ) >/dev/null 2>&1 || true; fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S04-10 thread models under a slow courier (60 requests, concurrency 60, courier delay 500 ms) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced. Durations are REPORT ONLY."
  RESTARTED=1

  echo
  echo "-- runtime 1 of 3: mvc-platform with 20 Tomcat threads --"
  restart_runtime --lab --tomcat-threads 20 --courier-delay-ms 500 || { echo "restart of mvc-platform failed"; exit 1; }
  refresh_urls
  echo "mode: $RUNTIME_MODE   base: $BASE_URL"
  measure mvc-platform
  P_OUT="$M_OUT"; P_MAX="$M_MAX_INFLIGHT"; P_DISTINCT="$M_DISTINCT"

  echo
  echo "-- runtime 2 of 3: mvc-virtual (virtual threads) --"
  restart_runtime --lab --runtime mvc-virtual --tomcat-threads 20 --courier-delay-ms 500 || { echo "restart of mvc-virtual failed"; exit 1; }
  refresh_urls
  echo "mode: $RUNTIME_MODE   base: $BASE_URL"
  measure mvc-virtual
  V_OUT="$M_OUT"; V_MAX="$M_MAX_INFLIGHT"; V_VIRTUAL="$M_VIRTUAL"

  echo
  echo "-- runtime 3 of 3: reactive (WebFlux, non-blocking courier client) --"
  restart_runtime --lab --runtime reactive --courier-delay-ms 500 || { echo "restart of reactive failed"; exit 1; }
  refresh_urls
  echo "mode: $RUNTIME_MODE   base: $BASE_URL"
  measure reactive
  R_OUT="$M_OUT"; R_MAX="$M_MAX_INFLIGHT"; R_DISTINCT="$M_DISTINCT"

  echo
  echo "-- the courier saw every call in every runtime: no extra capacity was created behind the slow dependency --"
  echo "PREDICTED: platform, virtual and reactive all send 60 calls to the courier; they only differ in how long the callers waited."

  echo
  echo "== Assertions =="
  assert_eq "mvc-platform: ok_200" "60" "$(kv "$P_OUT" ok_200)"
  assert_eq "mvc-platform: errors" "0" "$(kv "$P_OUT" errors)"
  assert_eq "mvc-virtual: ok_200" "60" "$(kv "$V_OUT" ok_200)"
  assert_eq "mvc-virtual: errors" "0" "$(kv "$V_OUT" errors)"
  assert_eq "reactive: ok_200" "60" "$(kv "$R_OUT" ok_200)"
  assert_eq "reactive: errors" "0" "$(kv "$R_OUT" errors)"
  assert_le "mvc-platform: distinct handler threads do not exceed the 20 Tomcat threads" "20" "$P_DISTINCT"
  assert_ge "mvc-virtual: at least one handler ran on a virtual thread" "1" "$V_VIRTUAL"
  # The event-loop bound is the number of CPU cores (at least 4): a larger fixed number would fail on small machines, a smaller one on big ones.
  CORES="$( (getconf _NPROCESSORS_ONLN 2>/dev/null || nproc 2>/dev/null || echo 16) | head -n 1)"
  case "$CORES" in ''|*[!0-9]*) CORES=16 ;; esac
  [ "$CORES" -ge 4 ] || CORES=4
  assert_le "reactive: at most $CORES distinct handler threads (about one per CPU core: event loop, not thread per request)" "$CORES" "$R_DISTINCT"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
