# Source listing C - scripts and scenarios

Status: GENERATED / NOT EXECUTED. Produced by `00-foundation/shared/tools/gen-source-listing.sh` from the files on disk; do not hand-edit.
Regenerate after any source change: `bash 00-foundation/shared/tools/gen-source-listing.sh week-01` (run from the repository root).

Every shell script, scenario script and scenario fixture.

Every file is shown completely. The sha256 lets you check that a copy of the file is identical to the one listed.

## Index

| # | File | Lines | sha256 |
|---|---|---|---|
| 1 | `scenarios/S01-01.sh` | 77 | `5a02f1d976a3d968f1e165d58a57b40759e0a6514f6a3de2870d09670a9f69fb` |
| 2 | `scenarios/S01-02.sh` | 66 | `abdd2db91684ce25de080636565d7c30c2f2b7462834f432979e26ec2da62108` |
| 3 | `scenarios/S01-03.sh` | 40 | `44d691fc2cac97d9df378502633ba12ab51b03454c2632afe73577464d92f48b` |
| 4 | `scenarios/S01-04.sh` | 66 | `c9d90ea543fd44d63dd18acbba1ef868a7b43962df16f2a019b64fe68c18b85d` |
| 5 | `scenarios/S01-05.sh` | 63 | `73fa9a1357f276ff345454028ac6f18845e55e5fc51ad9e984e1cadf15490de2` |
| 6 | `scenarios/S01-06.sh` | 56 | `012d416643c82fd0df6ea651e48241f85962783f6fd386ace813197bfba57b08` |
| 7 | `scenarios/S01-07.sh` | 69 | `8e8447a1117b0abac9bb0da2565e9ebd23396b9f142e864bcca16e01105d2beb` |
| 8 | `scenarios/S01-08.sh` | 51 | `4d674c3f0e550b1cb23b1d5ea50f956a29f2305ea68d454746fbaa2d516dbc27` |
| 9 | `scenarios/S01-09.sh` | 44 | `c854aeb43a09590267a8aa33ad4c55ff752576a801c9d48500c0412c41a2bbb1` |
| 10 | `scenarios/S01-10.sh` | 69 | `c928462ba6cbf13587b27579d5f1416603a3ae4d0ce13f7ccfd71996ab18a660` |
| 11 | `scenarios/fixtures/import-mixed.csv` | 12 | `f53d71a37358340c59113a20a97bd92059e9c3c45d1d709438bb342cc8bc7715` |
| 12 | `scripts/_mvn.sh` | 21 | `9bab55b54deb9dd16aed5c1b7e3e2eab26d8a6fd685e28103f3ff5aadb05a6dc` |
| 13 | `scripts/gc-compare.sh` | 84 | `b438ad79784908f7c18fda65b019e2ef5c9a2e4b9c5fdb5fdbd978b9c8fe0a94` |
| 14 | `scripts/health.sh` | 22 | `c0b93091ad6492d55cea4fd900d524f43ec69d59ca5dad3aaac850ca05f95d34` |
| 15 | `scripts/jfr-hotspots.sh` | 78 | `558d3bf73d5856c1361a995fbc0217e6e76043b0a446d1750b9b96a8323ad138` |
| 16 | `scripts/lib.sh` | 285 | `227cf83dc83a9fc49bd8cfa66c14d3e433f4e51ed5b938dd5f4f8b02082aaf40` |
| 17 | `scripts/load.sh` | 18 | `fa2b050306ea5503250976acab72846733ebb9a6e535e46898ff6e5fc0727dfd` |
| 18 | `scripts/lookup-bench.sh` | 12 | `cb7ccca82a3a8e2519e23af59fc70c0edfdc6af697861ba253faeda5dbf2e263` |
| 19 | `scripts/oom-drill.sh` | 64 | `df494c8aa6216faf6c0834b783274b362ab3729b39f734d43bb42f8388ef695c` |
| 20 | `scripts/reset.sh` | 30 | `3894df7de6f9d93c08a430682775edcb5e98ffae9cdf3cb88cedac9c3ef71dab` |
| 21 | `scripts/run-scenario.sh` | 61 | `b8a65bd4affafe5233dfd415ee42f5c16b9a2d40f44f465a3f605ba69c3fcef0` |
| 22 | `scripts/seed.sh` | 56 | `c4f7f27d6b594e90313664e20fb21770f3ff8f112bdc7b57fe7a28c9c665f6d3` |
| 23 | `scripts/start.sh` | 129 | `ee9d7382b2ed1570ac54806e49ba55d85de0ca3f14ac8687e0431f880dd9965d` |
| 24 | `scripts/stop.sh` | 49 | `821c75fed969ae7d05f190f654eabee6d69a9016f0ddb0e2ede9f585b49710b8` |
| 25 | `scripts/test.sh` | 23 | `54762f68652edb98bc161184bd474fe94fa014f25f7759ae97c79fb57ffed8db` |
| 26 | `scripts/thread-dump.sh` | 44 | `44f60eb419dc2d689f0ee8c80e2f98e17bbb58b4bd4cf23121a0bed059b28eb2` |

## `scenarios/S01-01.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S01-01
# Title            : Bounded memory leak - unbounded cache versus bounded LRU cache
# Business impact  : Recommendations are cached per customer AND per client "session" label. An unbounded cache keyed
#                    like that grows with every new session, the heap fills, GC gets slower and the service eventually
#                    dies with OutOfMemoryError: the classic "works for a week, then falls over" outage.
# Prerequisites    : Java 21 on PATH, built classes/jar (scripts build them once), nothing listening on port 20101.
# Working directory: week-01   (run: bash scripts/run-scenario.sh S01-01   or   bash scenarios/S01-01.sh)
# Configuration key to change : src/main/resources/application.properties key booknest.cache.mode (bounded|leaky);
#                    scripts/start.sh --leaky sets it (and needs --lab). Bound: booknest.cache.max-entries (default 500).
#                    Entry size: booknest.cache.padding-bytes (default 65536).
# Predicted symptoms (PREDICTED, not measured): leaky cache holds about one entry per distinct session (about 3000)
#                    and retains roughly 3000 x 64 KiB = about 190 MiB after a forced GC; the bounded cache holds at
#                    most 500 entries (about 32 MiB). Thresholds below are predictions, not measurements.
# Diagnostic hypotheses: (1) cache keys include a client-controlled value so cardinality is unbounded; (2) a real leak
#                    elsewhere. Evidence: /cache/stats size and evictions, heap after GC, and a class histogram
#                    (jcmd PID GC.class_histogram) showing byte[] and CachedRecommendation counts.
# Fix              : BoundedRecommendationCache (LRU, hard maximum). Also remove client-controlled values from keys.
# Rollback         : restart without --leaky (bounded is the default).
# Cleanup          : the scenario stops the app (trap); delete .run/ with: bash scripts/reset.sh --yes
# Production adaptation: bound every cache by count AND bytes, expose size/evictions as metrics, alert on heap-after-GC
#                    trend, never put unbounded client input into a key, add TTLs.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
OUT="$(result_file S01-01)"
cleanup() { bash scripts/stop.sh >/dev/null 2>&1 || true; }
trap cleanup EXIT
status=0
{
  echo "== S01-01 leaky vs bounded cache (3000 unique sessions, 4 users, heap 512m) =="
  echo "All thresholds are PREDICTIONS; the measured values below are what this run produced."

  run_phase() { # label, extra start flags
    local label="$1"
    shift
    echo
    echo "-- phase: $label --"
    bash scripts/start.sh --heap 512m "$@" || { echo "start.sh failed"; exit 1; }
    local load
    load="$(bash scripts/load.sh --url "$BASE_URL/recommendations?customerId={c}&session=${label}-{n}" \
      --users 4 --requests 3000 --duration 120 --timeout-ms 10000)"
    echo "$load"
    PHASE_ERRORS="$(kv "$load" errors)"
    local stats
    stats="$(api_get "$BASE_URL/cache/stats")"
    echo "cache stats: $stats"
    PHASE_SIZE="$(json_num "$stats" size)"
    PHASE_EVICTIONS="$(json_num "$stats" evictions)"
    PHASE_HEAP="$(heap_used_mib)"
    echo "$label: cache size=$PHASE_SIZE evictions=$PHASE_EVICTIONS heap_after_gc_mib=${PHASE_HEAP:-unknown}"
    bash scripts/stop.sh
  }

  run_phase leaky --lab --leaky
  LEAKY_SIZE="$PHASE_SIZE"; LEAKY_HEAP="$PHASE_HEAP"; LEAKY_ERRORS="$PHASE_ERRORS"
  run_phase bounded
  BOUNDED_SIZE="$PHASE_SIZE"; BOUNDED_HEAP="$PHASE_HEAP"; BOUNDED_ERRORS="$PHASE_ERRORS"; BOUNDED_EVICTIONS="$PHASE_EVICTIONS"

  echo
  echo "== Assertions =="
  assert_eq "leaky phase: no failed requests" "0" "$LEAKY_ERRORS"
  assert_eq "bounded phase: no failed requests" "0" "$BOUNDED_ERRORS"
  assert_ge "leaky cache keeps (almost) every session (PREDICTED >= 2900)" 2900 "$LEAKY_SIZE"
  assert_le "bounded cache never exceeds its maximum of 500" 500 "$BOUNDED_SIZE"
  assert_ge "bounded cache evicted entries (PREDICTED >= 2400)" 2400 "$BOUNDED_EVICTIONS"
  if is_int "${LEAKY_HEAP:-}" && is_int "${BOUNDED_HEAP:-}"; then
    assert_ge "leaky retains at least 50 MiB more heap than bounded (PREDICTED)" 50 "$((LEAKY_HEAP - BOUNDED_HEAP))"
  else
    fail "heap measurements were not available (is the actuator metrics endpoint reachable?)"
  fi
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S01-02.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S01-02
# Title            : Allocation pressure - garbage-collection activity under a light and a heavy allocation rate
# Business impact  : A hot path that allocates many large temporary objects (for example building big response
#                    buffers) makes the collector run constantly: CPU goes to GC instead of requests and latency
#                    gets spiky even though nothing is "wrong" in the business logic.
# Prerequisites    : Java 21, nothing on port 20101. Uses the lab-only endpoint /lab/allocate (lab mode, 127.0.0.1).
# Working directory: week-01   (run: bash scripts/run-scenario.sh S01-02   or   bash scenarios/S01-02.sh)
# Configuration key to change : scripts/start.sh --heap 256m --gc-log FILE; endpoint caps are in LabController
#                    (kb 1..1024, count 1..10000, kb x count <= 65536).
# Predicted symptoms (PREDICTED, not measured): the heavy phase (256 KiB x 200 blocks per request, 4 users) triggers
#                    many more young collections than the light phase (64 KiB x 10 blocks, 1 user). The two phases use
#                    DIFFERENT request rates and sizes on purpose; the comparison shows direction, not a ratio.
# Diagnostic hypotheses: (1) allocation rate is high; (2) live set is large (it is not: /lab/allocate keeps nothing).
#                    Evidence: GC log pause count, heap after GC stays low while pause count rises.
# Fix              : allocate less (reuse buffers, stream instead of materialising), size young generation, or accept.
# Rollback         : stop the app; nothing persistent changed.
# Cleanup          : the scenario stops the app (trap); delete .run/ with: bash scripts/reset.sh --yes
# Production adaptation: watch allocation rate (jdk.ObjectAllocationSample, jvm.gc.* metrics), GC pause p99 and
#                    CPU split between application and GC threads; fix the allocation site before tuning the collector.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
OUT="$(result_file S01-02)"
GCLOG=".run/logs/gc-s0102.log"
cleanup() { bash scripts/stop.sh >/dev/null 2>&1 || true; }
trap cleanup EXIT
status=0
{
  echo "== S01-02 allocation pressure (heap 256m, G1, GC log $GCLOG) =="
  mkdir -p .run/logs
  rm -f "$GCLOG"
  bash scripts/start.sh --heap 256m --lab --gc-log "$GCLOG" || { echo "start.sh failed"; exit 1; }

  count_pauses() {
    if [ -f "$GCLOG" ]; then grep -Ec 'Pause Young.*[0-9]ms *$' "$GCLOG" || true; else echo 0; fi
  }

  BEFORE_LIGHT="$(count_pauses)"
  LIGHT="$(bash scripts/load.sh --url "$BASE_URL/lab/allocate?kb=64&count=10" --users 1 --requests 200 --duration 120)"
  echo "-- light phase: 1 user, 200 requests, 640 KiB per request --"
  echo "$LIGHT"
  AFTER_LIGHT="$(count_pauses)"
  HEAVY="$(bash scripts/load.sh --url "$BASE_URL/lab/allocate?kb=256&count=200" --users 4 --requests 400 --duration 180 --timeout-ms 20000)"
  echo "-- heavy phase: 4 users, 400 requests, 50 MiB per request --"
  echo "$HEAVY"
  AFTER_HEAVY="$(count_pauses)"
  LIVE_MIB="$(heap_used_mib)"
  echo
  echo "completed young collections during the light phase : $((AFTER_LIGHT - BEFORE_LIGHT))"
  echo "completed young collections during the heavy phase : $((AFTER_HEAVY - AFTER_LIGHT))"
  echo "live heap after a forced GC                        : ${LIVE_MIB:-unknown} MiB (heap limit 256 MiB)"
  bash scripts/stop.sh

  echo
  echo "== Assertions =="
  assert_eq "light phase: no failed requests" "0" "$(kv "$LIGHT" errors)"
  assert_eq "heavy phase: no failed requests" "0" "$(kv "$HEAVY" errors)"
  assert_ge "heavy phase has at least as many young collections as the light phase (PREDICTED)" \
    "$((AFTER_LIGHT - BEFORE_LIGHT))" "$((AFTER_HEAVY - AFTER_LIGHT))"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S01-03.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S01-03
# Title            : GC comparison - G1 versus generational ZGC on the same bounded heap
# Business impact  : Collector choice trades throughput against pause time. Picking one from folklore instead of from a
#                    measurement on your workload risks either pause-sensitive latency spikes or wasted CPU/memory.
# Prerequisites    : Java 21 (the ZGC flags -XX:+UseZGC -XX:+ZGenerational are Java 21 flags), 512 MiB free heap.
# Working directory: week-01   (run: bash scripts/run-scenario.sh S01-03   or   bash scenarios/S01-03.sh)
# Configuration key to change : scripts/gc-compare.sh --seconds N --heap 512m --live-mb N --threads N; for the service
#                    itself scripts/start.sh --gc g1|zgc.
# Predicted symptoms (PREDICTED, not measured): ZGC shows very short stop-the-world pauses but concurrent GC work that
#                    can cost throughput on a small heap; G1 shows pauses of a few milliseconds that grow with live set.
#                    NO winner is asserted: the result depends on cores, heap, live set and JDK build.
# Diagnostic hypotheses: pause-bound versus throughput-bound workload. Evidence: GC logs (.run/logs/gc-compare-*.log),
#                    ops per second, op-latency histogram bounds, pause counts.
# Fix              : not a defect: choose with evidence; re-run on production-like hardware and data.
# Rollback         : n/a (experiment only).
# Cleanup          : delete .run/ with: bash scripts/reset.sh --yes
# Production adaptation: compare under production-like heap and traffic, track pause p99 and allocation stalls, keep the
#                    JVM flags in version control, retest after JDK upgrades.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
OUT="$(result_file S01-03)"
status=0
{
  echo "== S01-03 G1 vs generational ZGC (10 s each, heap 512m, live set 128 MiB, 2 threads) =="
  GC_OUT="$(bash scripts/gc-compare.sh --seconds 10 --heap 512m --live-mb 128 --threads 2)"
  echo "$GC_OUT"
  echo
  echo "== Assertions (no collector is asserted to be faster) =="
  assert_ge "G1 run completed operations" 1 "$(kv "$GC_OUT" g1_ops)"
  assert_ge "ZGC run completed operations" 1 "$(kv "$GC_OUT" zgc_ops)"
  assert_eq "G1 GC log shows the G1 collector was used" "true" "$(kv "$GC_OUT" g1_log_ok)"
  assert_eq "ZGC GC log shows the Z collector was used" "true" "$(kv "$GC_OUT" zgc_log_ok)"
  echo "pause lines in logs: G1=$(kv "$GC_OUT" g1_pause_log_lines) ZGC=$(kv "$GC_OUT" zgc_pause_log_lines) (collector-specific meaning)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S01-04.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S01-04
# Title            : CPU hotspot - linear search versus inverted-index search, found with JFR
# Business impact  : Search is the busiest endpoint. The linear engine re-tokenises every book on every query, burning CPU
#                    in string and list work; throughput collapses long before the network or database would matter.
# Prerequisites    : Java 21 with the jfr tool, nothing on port 20101. Needs lab mode for the ?engine= override.
# Working directory: week-01   (run: bash scripts/run-scenario.sh S01-04   or   bash scenarios/S01-04.sh)
# Configuration key to change : the engine is chosen per request with /books?engine=linear|indexed (lab mode only);
#                    production traffic always uses the indexed engine. JFR: scripts/start.sh --jfr .run/logs/FILE.jfr
# Predicted symptoms (PREDICTED, not measured): (1) both engines return identical totals and pages; (2) indexed
#                    throughput is greater than or equal to linear throughput; (3) the JFR CPU samples for the linear run
#                    contain LinearBookSearch.search frames (and Tokens.of below it).
# Diagnostic hypotheses: (1) CPU-bound in application code; (2) GC-bound; (3) lock contention. Evidence: ExecutionSample
#                    stacks (CPU), allocation samples and GC logs (GC), thread dump BLOCKED states (locks).
# Fix              : IndexedBookSearch (inverted index built once per snapshot, sorted posting lists intersected).
# Rollback         : n/a (the linear engine is a lab-only baseline and is not reachable without lab mode).
# Cleanup          : the scenario stops the app (trap); delete .run/ with: bash scripts/reset.sh --yes
# Production adaptation: profile in production-like conditions with low-overhead continuous profiling, fix the algorithm
#                    before scaling out, and keep a regression test proving old and new engines agree.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
OUT="$(result_file S01-04)"
JFR=".run/logs/s0104.jfr"
cleanup() { bash scripts/stop.sh >/dev/null 2>&1 || true; }
trap cleanup EXIT
status=0
{
  echo "== S01-04 linear vs indexed search under JFR (4 users, 10 s each after 2 s warm-up) =="
  mkdir -p .run/logs
  rm -f "$JFR"
  bash scripts/start.sh --heap 512m --lab --jfr "$JFR" || { echo "start.sh failed"; exit 1; }

  QUERY="q=garden+river&limit=20"
  LINEAR_LOAD="$(bash scripts/load.sh --url "$BASE_URL/books?$QUERY&engine=linear" --users 4 --duration 10 --warmup 2)"
  echo "-- linear engine --"
  echo "$LINEAR_LOAD"
  INDEXED_LOAD="$(bash scripts/load.sh --url "$BASE_URL/books?$QUERY&engine=indexed" --users 4 --duration 10 --warmup 2)"
  echo "-- indexed engine --"
  echo "$INDEXED_LOAD"
  LINEAR_BODY="$(api_get "$BASE_URL/books?$QUERY&engine=linear")"
  INDEXED_BODY="$(api_get "$BASE_URL/books?$QUERY&engine=indexed")"
  LINEAR_TOTAL="$(json_num "$LINEAR_BODY" total)"
  INDEXED_TOTAL="$(json_num "$INDEXED_BODY" total)"
  echo "totals: linear=$LINEAR_TOTAL indexed=$INDEXED_TOTAL"
  bash scripts/stop.sh

  echo
  echo "-- JFR CPU hotspots (recording covers both runs) --"
  HOT="$(bash scripts/jfr-hotspots.sh "$JFR" cpu)"
  echo "$HOT"

  echo
  echo "== Assertions =="
  assert_eq "both engines return identical total" "$LINEAR_TOTAL" "$INDEXED_TOTAL"
  assert_eq "linear run: no failed requests" "0" "$(kv "$LINEAR_LOAD" errors)"
  assert_eq "indexed run: no failed requests" "0" "$(kv "$INDEXED_LOAD" errors)"
  assert_float_ge "indexed throughput >= linear throughput (PREDICTED)" "$(kv "$INDEXED_LOAD" throughput_rps)" "$(kv "$LINEAR_LOAD" throughput_rps)"
  assert_ge "JFR recorded CPU samples" 1 "$(kv "$HOT" execution_samples)"
  assert_contains "JFR stacks contain LinearBookSearch.search (PREDICTED)" "$HOT" 'LinearBookSearch\.search'
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S01-05.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S01-05
# Title            : Thread dump - threads BLOCKED on one monitor
# Business impact  : One slow critical section guarded by synchronized turns a multi-threaded server into a single-lane
#                    road: latency rises while CPU stays low, which looks like "the server is idle but slow".
# Prerequisites    : Java 21 with jcmd, nothing on port 20101. Uses the lab-only endpoint /lab/contend (capped at 200 ms).
# Working directory: week-01   (run: bash scripts/run-scenario.sh S01-05   or   bash scenarios/S01-05.sh)
# Configuration key to change : scripts/start.sh --lab; hold time via /lab/contend?holdMs=150 (0..200).
# Predicted symptoms (PREDICTED, not measured): with 8 concurrent callers each holding the monitor 150 ms, one thread is
#                    RUNNABLE/TIMED_WAITING inside LabController.contend and most others are BLOCKED waiting for the
#                    same monitor; throughput is capped near 1 / 0.150 s = about 6-7 requests per second whatever the
#                    number of callers (Little's Law style bound, not a measurement).
# Diagnostic hypotheses: lock contention vs slow downstream vs CPU saturation. Evidence: thread dump (BLOCKED, "waiting to
#                    lock <0x...>" with the owner's stack), low CPU, flat throughput as concurrency grows.
# Fix              : shorten or remove the critical section, use finer-grained locks or lock-free structures.
# Rollback         : stop the app; nothing persistent changed.
# Cleanup          : the scenario stops the app and the background load (trap); delete .run/ with: bash scripts/reset.sh --yes
# Production adaptation: capture 3 dumps 5-10 s apart (jcmd PID Thread.print) and compare; use JFR jdk.JavaMonitorEnter
#                    for contention over time; virtual threads do not remove this contention (and can pin on monitors).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
need_cmd jcmd
OUT="$(result_file S01-05)"
LOAD_PID=""
cleanup() {
  if [ -n "$LOAD_PID" ]; then kill "$LOAD_PID" 2>/dev/null || true; fi
  bash scripts/stop.sh >/dev/null 2>&1 || true
}
trap cleanup EXIT
status=0
{
  echo "== S01-05 thread dump under monitor contention (8 callers, hold 150 ms) =="
  bash scripts/start.sh --heap 512m --lab || { echo "start.sh failed"; exit 1; }
  mkdir -p .run/results
  bash scripts/load.sh --url "$BASE_URL/lab/contend?holdMs=150" --users 8 --duration 8 --warmup 0 > .run/results/s0105-load.txt 2>&1 &
  LOAD_PID=$!
  sleep 3
  DUMP_OUT="$(bash scripts/thread-dump.sh)"
  echo "$DUMP_OUT"
  DUMP_FILE="$(kv "$DUMP_OUT" thread_dump_file)"
  wait "$LOAD_PID" || true
  LOAD_PID=""
  echo "-- load generator output --"
  cat .run/results/s0105-load.txt
  bash scripts/stop.sh

  echo
  echo "-- excerpt: first BLOCKED thread --"
  if [ -f "$DUMP_FILE" ]; then
    awk '/java.lang.Thread.State: BLOCKED/ { show = 8 } show > 0 { print; show-- }' "$DUMP_FILE" | sed -n '1,10p' || true
  fi

  echo
  echo "== Assertions =="
  assert_ge "at least one BLOCKED thread in the dump" 1 "$(kv "$DUMP_OUT" blocked_threads)"
  assert_file_contains "the dump shows LabController.contend frames" "$DUMP_FILE" 'LabController'
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S01-06.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S01-06
# Title            : JFR allocation analysis - who allocates the memory
# Business impact  : "The heap is churning" is not actionable. A Java Flight Recording names the allocation sites and
#                    classes, so the fix targets the real source instead of a guessed one.
# Prerequisites    : Java 21 with the jfr tool, nothing on port 20101. Uses the lab-only endpoint /lab/allocate.
# Working directory: week-01   (run: bash scripts/run-scenario.sh S01-06   or   bash scenarios/S01-06.sh)
# Configuration key to change : scripts/start.sh --jfr .run/logs/s0106.jfr (profile settings, dumped on exit).
# Predicted symptoms (PREDICTED, not measured): the recording contains jdk.ObjectAllocationSample events whose stacks
#                    contain LabController.allocate and whose allocated class is byte[].
# Diagnostic hypotheses: allocation in request handling vs in framework code vs in start-up work. Evidence: top frames and
#                    inclusive application frames of the allocation samples, GC activity over time.
# Fix              : remove or reduce the hot allocation site (reuse, stream, smaller objects), then re-record.
# Rollback         : stop the app; nothing persistent changed.
# Cleanup          : the scenario stops the app (trap). The .jfr file may contain the process environment (including the
#                    admin token): delete it with bash scripts/reset.sh --yes when finished.
# Production adaptation: continuous low-overhead JFR (default or profile settings), ship recordings to a secured store,
#                    review them for sensitive data before sharing, open them in JDK Mission Control.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
OUT="$(result_file S01-06)"
JFR=".run/logs/s0106.jfr"
cleanup() { bash scripts/stop.sh >/dev/null 2>&1 || true; }
trap cleanup EXIT
status=0
{
  echo "== S01-06 JFR allocation analysis =="
  mkdir -p .run/logs
  rm -f "$JFR"
  bash scripts/start.sh --heap 512m --lab --jfr "$JFR" || { echo "start.sh failed"; exit 1; }
  LOAD="$(bash scripts/load.sh --url "$BASE_URL/lab/allocate?kb=128&count=100" --users 4 --duration 8 --warmup 1)"
  echo "$LOAD"
  bash scripts/stop.sh

  echo
  echo "-- jfr summary (event counts) --"
  SUMMARY="$(bash scripts/jfr-hotspots.sh "$JFR" summary || true)"
  printf '%s\n' "$SUMMARY" | sed -n '1,25p' || true
  echo
  echo "-- allocation hotspots --"
  ALLOC="$(bash scripts/jfr-hotspots.sh "$JFR" alloc)"
  echo "$ALLOC"

  echo
  echo "== Assertions =="
  if [ -f "$JFR" ]; then pass "the recording exists ($JFR)"; else fail "the recording was not written ($JFR)"; fi
  assert_eq "load run: no failed requests" "0" "$(kv "$LOAD" errors)"
  assert_ge "recording has allocation samples" 1 "$(kv "$ALLOC" allocation_samples)"
  assert_contains "allocation stacks contain LabController.allocate (PREDICTED)" "$ALLOC" 'LabController\.allocate'
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S01-07.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S01-07
# Title            : Search equivalence over HTTP - linear scan and inverted index must return identical results
# Business impact  : An optimisation that changes results is a bug, not an optimisation. Customers must see the same books
#                    in the same order whichever engine answers; the acceptance criteria require identical results.
# Prerequisites    : Java 21, nothing on port 20101. Needs lab mode for the ?engine= override.
# Working directory: week-01   (run: bash scripts/run-scenario.sh S01-07   or   bash scenarios/S01-07.sh)
# Configuration key to change : the engine is selected per request (?engine=linear|indexed) and only in lab mode;
#                    scripts/start.sh --lab enables it (booknest.lab.enabled=true).
# Predicted symptoms (PREDICTED, not measured): for each of 14 queries (words, multi-word, case differences, no match,
#                    empty query, genre filter, paging) the total and the ordered list of ids are identical for both
#                    engines. Any difference is a defect in one engine or in the shared tokenizer/ordering.
# Diagnostic hypotheses: tokenizer divergence, ordering tie-break divergence, paging off-by-one. Evidence: the first
#                    differing query printed below; the unit test SearchEquivalenceTest covers the same rule offline.
# Fix              : keep one shared tokenizer (Tokens) and one ordering/paging rule (SearchOrdering).
# Rollback         : n/a.
# Cleanup          : the scenario stops the app (trap); delete .run/ with: bash scripts/reset.sh --yes
# Production adaptation: shadow-compare old and new implementations on sampled production queries (dark launch) before
#                    switching, and alert on any mismatch.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
OUT="$(result_file S01-07)"
cleanup() { bash scripts/stop.sh >/dev/null 2>&1 || true; }
trap cleanup EXIT
status=0
{
  echo "== S01-07 linear vs indexed: identical totals and ids for 14 queries =="
  bash scripts/start.sh --heap 512m --lab || { echo "start.sh failed"; exit 1; }

  ids_of() { { grep -o '"id":[0-9]*' <<<"$1" || true; } | tr '\n' ' '; }

  while IFS= read -r query; do
    LINEAR="$(api_get "$BASE_URL/books?$query&engine=linear")"
    INDEXED="$(api_get "$BASE_URL/books?$query&engine=indexed")"
    LT="$(json_num "$LINEAR" total)"
    IT="$(json_num "$INDEXED" total)"
    LI="$(ids_of "$LINEAR")"
    II="$(ids_of "$INDEXED")"
    echo "query [$query]: linear total=$LT indexed total=$IT first ids: ${LI:0:60}"
    assert_ge "linear total is numeric for [$query]" 0 "${LT:--1}"
    assert_ge "indexed total is numeric for [$query]" 0 "${IT:--1}"
    assert_eq "total equal for [$query]" "$LT" "$IT"
    assert_eq "ordered page ids equal for [$query]" "$LI" "$II"
  done <<'QUERIES'
q=garden
q=river
q=garden+river
q=of+the
q=silent+garden
q=ada+archer
q=the
q=BRIDGE
q=nonexistentword
q=
q=lantern&genre=FICTION
q=of+the+north&limit=5
q=garden&limit=5&offset=3
genre=cooking&limit=50
QUERIES

  bash scripts/stop.sh
  echo
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S01-08.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S01-08
# Title            : Controlled OutOfMemoryError in a disposable 64 MiB JVM, and the guard that prevents it
# Business impact  : An uncontrolled OutOfMemoryError kills a request path, can leave the process half-alive and, with
#                    heap dumps enabled, writes a large sensitive file. Knowing exactly what happens (and rehearsing it
#                    safely) shortens the real incident.
# Prerequisites    : Java 21, about 200 MiB free disk for the heap dump under .run/oom-drill, no other JVM needed.
# Working directory: week-01   (run: bash scripts/run-scenario.sh S01-08   or   bash scenarios/S01-08.sh)
# Configuration key to change : the drill JVM flags in scripts/oom-drill.sh (-Xmx64m, -XX:+HeapDumpOnOutOfMemoryError,
#                    -XX:HeapDumpPath=.run/oom-drill); the drill's own safety stop is --limit-mib (default 4096).
# Predicted symptoms (PREDICTED, not measured): the drill retains 256 KiB blocks (below half of the 1 MiB G1 region, so they
#                    are ordinary objects and not humongous allocations) until OutOfMemoryError (caught), reporting
#                    oom_caught=true, a retained figure below the 64 MiB heap limit, and a .hprof file. Young-generation
#                    sizing and region layout still move the exact figure, so the assertion band 10..63 MiB is
#                    deliberately wide. The --guard run stops at a quarter of the heap without ever throwing.
# Diagnostic hypotheses: leak (retained set grows without bound) vs spike (one large allocation). Evidence: the heap dump
#                    opened in a heap analyser, dominators, and GC logs showing back-to-back full collections before OOM.
# Fix              : budget memory before allocating (the --guard variant), bound caches and queues, cap request sizes.
# Rollback         : n/a (disposable JVM).
# Cleanup          : delete the heap dump: rm -f .run/oom-drill/*.hprof  (or bash scripts/reset.sh --yes). HEAP DUMPS ARE
#                    SENSITIVE; this one holds only empty byte arrays, but the habit matters.
# Production adaptation: -XX:+HeapDumpOnOutOfMemoryError to a protected volume, -XX:+ExitOnOutOfMemoryError so an
#                    orchestrator restarts a broken process, alerts on heap-after-GC trend, admission control by memory.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
OUT="$(result_file S01-08)"
status=0
{
  echo "== S01-08 controlled OutOfMemoryError (-Xmx64m) =="
  DRILL_RC=0
  DRILL="$(bash scripts/oom-drill.sh)" || DRILL_RC=$?
  echo "$DRILL"
  echo
  echo "== Assertions =="
  assert_eq "default drill: OutOfMemoryError was thrown and caught" "true" "$(kv "$DRILL" oom_caught)"
  RETAINED="$(kv "$DRILL" retained_mib)"
  assert_ge "retained at least 10 MiB before the OOM (PREDICTED)" 10 "$RETAINED"
  assert_le "retained less than the 64 MiB heap (PREDICTED band 10..63)" 63 "$RETAINED"
  assert_eq "drill JVM exited normally" "0" "$(kv "$DRILL" jvm_exit_status)"
  DUMP="$(sed -n 's/^heap_dump=\([^ ]*\).*/\1/p' <<<"$DRILL" | sed -n '1p')"
  if [ -n "$DUMP" ] && [ "$DUMP" != "none" ] && [ -f "$DUMP" ]; then pass "a heap dump was written ($DUMP)"; else fail "no heap dump was written"; fi
  assert_eq "guarded run: no OutOfMemoryError" "false" "$(kv "$DRILL" guard_oom_caught)"
  assert_eq "guarded run: stopped itself at its budget" "true" "$(kv "$DRILL" guard_stopped)"
  assert_eq "oom-drill.sh own checks" "PASS" "$(kv "$DRILL" drill_checks)"
  echo "reminder: delete the heap dump when finished: rm -f .run/oom-drill/*.hprof"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S01-09.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S01-09
# Title            : ArrayList scan versus HashMap lookup (and ArrayList by index) - choose by access pattern
# Business impact  : Looking up a book by SKU in a list is O(N); in a hash map it is expected O(1). At 10,000 books the
#                    difference is already large per lookup, and it multiplies with request rate.
# Prerequisites    : Java 21, nothing else (no server needed).
# Working directory: week-01   (run: bash scripts/run-scenario.sh S01-09   or   bash scenarios/S01-09.sh)
# Configuration key to change : scripts/lookup-bench.sh --size N --lookups N --rounds N (defaults 10000 / 2000 / 5).
# Predicted symptoms (PREDICTED, not measured): hashmap_get is far faster per lookup than arraylist_scan for key lookup;
#                    arraylist_index (access by position) is also fast, which is why an ArrayList is still the right
#                    structure for iteration and positional access. The printed ratio is an indicative figure only.
# Diagnostic hypotheses: JIT warm-up, cache effects, dead-code elimination could distort a hand-written timer. Mitigations:
#                    warm-up round discarded, checksum printed, multiple rounds. For rigorous numbers use JMH (ADR-009).
# Fix              : index by key (HashMap) when lookups are by key; keep a list only where order or position matter.
# Rollback         : n/a (experiment only).
# Cleanup          : nothing to clean up.
# Production adaptation: pick structures from access patterns and sizes, measure with JMH on production-like hardware,
#                    and remember memory cost: a map costs more heap per entry than a list.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
OUT="$(result_file S01-09)"
status=0
{
  echo "== S01-09 ArrayList scan vs HashMap get (10,000 books) =="
  BENCH="$(bash scripts/lookup-bench.sh)"
  echo "$BENCH"
  SCAN="$(kv "$BENCH" arraylist_scan_ns_per_lookup_mean)"
  HASH="$(kv "$BENCH" hashmap_get_ns_per_lookup_mean)"
  INDEX="$(kv "$BENCH" arraylist_index_ns_per_lookup_mean)"
  RATIO="$(awk -v a="${SCAN:-0}" -v b="${HASH:-0}" 'BEGIN { if (b + 0 <= 0) { print "n/a (hashmap mean rounds to 0 ns)" } else { printf "%.1f", a / b } }')"
  echo
  echo "mean ns per lookup: arraylist_scan=$SCAN hashmap_get=$HASH arraylist_index=$INDEX"
  echo "scan/hash ratio (INDICATIVE, hand-written harness): $RATIO"
  echo
  echo "== Assertions =="
  assert_lt "HashMap lookup is faster than an ArrayList scan (PREDICTED)" "${SCAN:-0}" "${HASH:-999999999}"
  assert_lt "indexed ArrayList access is faster than a scan (PREDICTED)" "${SCAN:-0}" "${INDEX:-999999999}"
  assert_contains "the harness printed a checksum (anti dead-code check)" "$BENCH" 'checksum=[0-9]+'
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S01-10.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S01-10
# Title            : Administrator CSV import - validation, idempotency and access control
# Business impact  : The catalogue is imported from spreadsheets by an administrator. Bad rows must be rejected with a
#                    reason without blocking good rows, a re-sent file must not create duplicates, and only the
#                    administrator may import.
# Prerequisites    : Java 21, nothing on port 20101. The app is started with a per-run random admin token (scripts/start.sh).
# Working directory: week-01   (run: bash scripts/run-scenario.sh S01-10   or   bash scenarios/S01-10.sh)
# Configuration key to change : booknest.admin.token (empty = admin disabled, 503); scripts/start.sh generates one per
#                    run into .run/admin-token. Row limit 50,000; body limit 5 MiB; catalogue ceiling 200,000 books.
# Predicted symptoms (PREDICTED, not measured): fixtures/import-mixed.csv has 4 valid rows and 6 invalid ones (duplicate in
#                    the file, duplicate of a seed SKU, unknown genre, rating 60, 6 fields instead of 7, year 1200);
#                    first import: accepted=4 rejected=6 totalBooks=10004; second import: accepted=0 rejected=10; wrong
#                    content type -> 415; no token or wrong token -> 401; imported books become searchable.
# Diagnostic hypotheses: validation too strict or too lax; auth bypass; non-idempotent import. Evidence: the report fields
#                    and the HTTP statuses asserted below, plus the unit tests CsvImporterTest and SecureDefaultsApiTest.
# Fix              : n/a (this scenario verifies the intended behaviour; defects would be fixed in CsvImporter/AdminAuth).
# Rollback         : restart the app: the catalogue lives in memory and returns to the seed fixture.
# Cleanup          : the scenario stops the app (trap); delete .run/ (it holds the token) with: bash scripts/reset.sh --yes
# Production adaptation: authenticate with a real identity provider, audit every import (who, when, counts), import into a
#                    staging table and swap atomically, enforce size/row limits at the gateway as well.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
OUT="$(result_file S01-10)"
FIXTURE="scenarios/fixtures/import-mixed.csv"
cleanup() { bash scripts/stop.sh >/dev/null 2>&1 || true; }
trap cleanup EXIT
status=0
{
  echo "== S01-10 CSV import: validation, idempotency, access control =="
  [ -f "$FIXTURE" ] || die "missing fixture $FIXTURE"
  bash scripts/start.sh --heap 512m || { echo "start.sh failed"; exit 1; }
  TOKEN="$(admin_token)"
  URL="$BASE_URL/admin/import"

  R1="$(curl_with_token "$TOKEN" -sS --max-time 30 -X POST "$URL" -H 'Content-Type: text/csv' --data-binary @"$FIXTURE")"
  echo "first import : $R1"
  R2="$(curl_with_token "$TOKEN" -sS --max-time 30 -X POST "$URL" -H 'Content-Type: text/csv' --data-binary @"$FIXTURE")"
  echo "second import: $R2"
  S_JSON="$(curl_with_token "$TOKEN" -sS --max-time 30 -o /dev/null -w '%{http_code}' -X POST "$URL" -H 'Content-Type: application/json' --data-binary 'x')"
  S_BADTOKEN="$(curl_with_token "not-the-real-token" -sS --max-time 30 -o /dev/null -w '%{http_code}' -X POST "$URL" -H 'Content-Type: text/csv' --data-binary @"$FIXTURE")"
  S_NOTOKEN="$(curl -sS --max-time 30 -o /dev/null -w '%{http_code}' -X POST "$URL" -H 'Content-Type: text/csv' --data-binary @"$FIXTURE")"
  S_HEADER="$(curl_with_token "$TOKEN" -sS --max-time 30 -o /dev/null -w '%{http_code}' -X POST "$URL" -H 'Content-Type: text/csv' --data-binary 'sku,title')"
  echo "statuses: json-content-type=$S_JSON wrong-token=$S_BADTOKEN no-token=$S_NOTOKEN bad-header=$S_HEADER"
  SEARCH="$(api_get "$BASE_URL/books?q=ash+glass")"
  echo "search ash+glass: $SEARCH"
  bash scripts/stop.sh

  echo
  echo "== Assertions (order of JSON fields is not relied upon) =="
  assert_eq "first import accepted the 4 valid rows" "4" "$(json_num "$R1" accepted)"
  assert_eq "first import rejected the 6 invalid rows" "6" "$(json_num "$R1" rejected)"
  assert_eq "first import: catalogue grew from 10000 to 10004" "10004" "$(json_num "$R1" totalBooks)"
  assert_eq "second import accepted nothing (idempotent)" "0" "$(json_num "$R2" accepted)"
  assert_eq "second import rejected all 10 rows" "10" "$(json_num "$R2" rejected)"
  assert_eq "second import: catalogue size unchanged" "10004" "$(json_num "$R2" totalBooks)"
  assert_eq "wrong content type is refused" "415" "$S_JSON"
  assert_eq "wrong token is refused" "401" "$S_BADTOKEN"
  assert_eq "missing token is refused" "401" "$S_NOTOKEN"
  assert_eq "a wrong header is refused as invalid CSV" "400" "$S_HEADER"
  assert_eq "the imported quoted-comma title is searchable (exactly one match)" "1" "$(json_num "$SEARCH" total)"
  assert_contains "the search response names the imported SKU" "$SEARCH" 'FX-003'
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/fixtures/import-mixed.csv`

`````csv
sku,title,author,genre,year,priceMinor,ratingTenths
FX-001,Lighthouse Almanac,Mara Quill,SCIENCE,2019,2499,44
FX-002,Paper Kingdoms,Tomas Reeve,fantasy,2021,1899,38
FX-003,"Atlas of Ash, Salt and Glass",Ines Moreau,HISTORY,2015,3299,47
FX-004,Night Trains to Nowhere,Lev Okafor,MYSTERY,2008,1599,41
FX-001,Duplicate Within File,Mara Quill,SCIENCE,2019,2499,44
BN-000001,Duplicate Of Seed Book,Ada Archer,FICTION,2000,1000,30
FX-005,Unknown Genre Book,Ravi Stone,POETRY,2012,1200,30
FX-006,Rating Too High,Ravi Stone,FICTION,2012,1200,60
FX-007,Only Six Fields,Ravi Stone,FICTION,2012,1200
FX-008,Year Out Of Range,Ravi Stone,FICTION,1200,1200,30

`````

## `scripts/_mvn.sh`

`````bash
#!/usr/bin/env bash
# _mvn.sh - runs Maven inside the project folder, preferring a Maven Wrapper when one has been generated.
#
# Usage (from week-01):  bash scripts/_mvn.sh <maven arguments>
#   bash scripts/_mvn.sh -q -DskipTests package
#
# No wrapper is committed (binary wrapper files are never fabricated). Generate it once on the Mac, after checking
# 'mvn -v' prints Maven 3.9.x on Java 21:  mvn -N wrapper:wrapper -Dmaven=3.9.9   (see docs/02-SETUP.md).
set -euo pipefail
PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$PROJECT_DIR"
if [ -f "./mvnw" ]; then
  echo "[booknest] using the Maven Wrapper ./mvnw" >&2
  exec bash ./mvnw "$@"
fi
if ! command -v mvn >/dev/null 2>&1; then
  echo "[booknest] ERROR: Maven (mvn) was not found on PATH and there is no ./mvnw" >&2
  exit 1
fi
echo "[booknest] using installed Maven: $(command -v mvn)" >&2
exec mvn "$@"
`````

## `scripts/gc-compare.sh`

`````bash
#!/usr/bin/env bash
# gc-compare.sh - runs the same allocation workload under G1 and under generational ZGC with an identical bounded heap.
#
# Usage (from week-01):
#   bash scripts/gc-compare.sh [--seconds 5..300] [--heap 512m] [--live-mb N] [--threads 1..8]
#
# Each run writes its own GC log (.run/logs/gc-compare-g1.log, .run/logs/gc-compare-zgc.log) and result file
# (.run/results/gc-compare-<collector>.out). The summary table and the key=value lines at the end are meant for
# scripts; nothing here claims one collector is better: results depend on heap, live set, cores and JDK build.
# ZGC flags used: -XX:+UseZGC -XX:+ZGenerational (valid on Java 21; the script requires Java 21).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

SECONDS_RUN=20
HEAP="512m"
LIVE_MB=128
THREADS=2
while [ $# -gt 0 ]; do
  case "$1" in
    --seconds) SECONDS_RUN="${2:?--seconds needs a value}"; shift 2 ;;
    --heap) HEAP="${2:?--heap needs a value}"; shift 2 ;;
    --live-mb) LIVE_MB="${2:?--live-mb needs a value}"; shift 2 ;;
    --threads) THREADS="${2:?--threads needs a value}"; shift 2 ;;
    -h|--help) sed -n '2,12p' "$0"; exit 0 ;;
    *) die "unknown option: $1" ;;
  esac
done
printf '%s' "$SECONDS_RUN" | grep -Eq '^[0-9]{1,3}$' || die "--seconds must be an integer from 5 to 300"
if [ "$SECONDS_RUN" -lt 5 ] || [ "$SECONDS_RUN" -gt 300 ]; then die "--seconds must be an integer from 5 to 300"; fi
printf '%s' "$HEAP" | grep -Eq '^[0-9]{1,4}[mMgG]$' || die "--heap must look like 512m or 1g"
printf '%s' "$LIVE_MB" | grep -Eq '^[0-9]{1,4}$' || die "--live-mb must be an integer from 0 to 2048"
if [ "$LIVE_MB" -gt 2048 ]; then die "--live-mb must be an integer from 0 to 2048"; fi
printf '%s' "$THREADS" | grep -Eq '^[1-8]$' || die "--threads must be 1..8"

require_java21
ensure_classes
cd "$PROJECT_DIR"
mkdir -p .run/logs .run/results

run_one() { # name, then JVM collector flags
  local name="$1"
  shift
  log "running the workload under $name for ${SECONDS_RUN}s (heap $HEAP, live set ${LIVE_MB} MiB, $THREADS threads)"
  java "-Xms$HEAP" "-Xmx$HEAP" "$@" "-Xlog:gc*:file=.run/logs/gc-compare-$name.log:time,uptime,level,tags" \
    -cp target/classes com.senior.booknest.lab.GcWorkload \
    --seconds "$SECONDS_RUN" --live-mb "$LIVE_MB" --threads "$THREADS" > ".run/results/gc-compare-$name.out"
}

run_one g1 -XX:+UseG1GC
run_one zgc -XX:+UseZGC -XX:+ZGenerational

G1_OUT="$(cat .run/results/gc-compare-g1.out)"
ZGC_OUT="$(cat .run/results/gc-compare-zgc.out)"
echo
echo "=== G1 result ==="
echo "$G1_OUT"
echo
echo "=== Generational ZGC result ==="
echo "$ZGC_OUT"

pause_lines() { # log file: completed pause lines (collector-specific meaning, compare with care)
  if [ -f "$1" ]; then grep -Ec 'Pause.*[0-9]ms *$' "$1" || true; else echo 0; fi
}
G1_PAUSES="$(pause_lines .run/logs/gc-compare-g1.log)"
ZGC_PAUSES="$(pause_lines .run/logs/gc-compare-zgc.log)"
G1_LOG_OK="false"
ZGC_LOG_OK="false"
if grep -Eq 'Using G1' .run/logs/gc-compare-g1.log 2>/dev/null; then G1_LOG_OK="true"; fi
if grep -Eq 'Using (The )?Z' .run/logs/gc-compare-zgc.log 2>/dev/null; then ZGC_LOG_OK="true"; fi

echo
printf '%-34s %-16s %-16s\n' "metric" "G1" "generational ZGC"
for key in ops ops_per_sec op_latency_p99_upper_bound_us op_latency_max_upper_bound_us gc_pause_count gc_pause_total_ms; do
  printf '%-34s %-16s %-16s\n' "$key" "$(kv "$G1_OUT" "$key")" "$(kv "$ZGC_OUT" "$key")"
done
printf '%-34s %-16s %-16s\n' "pause lines in the GC log" "$G1_PAUSES" "$ZGC_PAUSES"
echo
echo "note: bean-derived and log-derived pause counts are collector-specific; the GC logs are the authoritative record."
echo "g1_ops=$(kv "$G1_OUT" ops)"
echo "zgc_ops=$(kv "$ZGC_OUT" ops)"
echo "g1_pause_log_lines=$G1_PAUSES"
echo "zgc_pause_log_lines=$ZGC_PAUSES"
echo "g1_log_ok=$G1_LOG_OK"
echo "zgc_log_ok=$ZGC_LOG_OK"
`````

## `scripts/health.sh`

`````bash
#!/usr/bin/env bash
# health.sh - prints the health of a running BookNest; exits non-zero when it is not healthy.
#
# Usage (from week-01):  bash scripts/health.sh
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
need_cmd curl

echo "base url: $BASE_URL"
HEALTH="$(curl -sS --max-time 5 "$BASE_URL/actuator/health" 2>/dev/null || true)"
echo "GET /actuator/health -> ${HEALTH:-<no response>}"
case "$HEALTH" in
  *'"status":"UP"'*) ;;
  *) echo "UNHEALTHY: BookNest is not answering on $BASE_URL (start it with: bash scripts/start.sh)" >&2; exit 1 ;;
esac
echo "GET /cache/stats -> $(curl -sS --max-time 5 "$BASE_URL/cache/stats" 2>/dev/null || echo '<no response>')"
SAMPLE="$(curl -sS --max-time 10 "$BASE_URL/books?q=garden&limit=2" 2>/dev/null || true)"
echo "GET /books?q=garden&limit=2 -> ${SAMPLE:-<no response>}"
case "$SAMPLE" in
  *'"total":'*) echo "HEALTHY" ;;
  *) echo "UNHEALTHY: the sample search did not return a result" >&2; exit 1 ;;
esac
`````

## `scripts/jfr-hotspots.sh`

`````bash
#!/usr/bin/env bash
# jfr-hotspots.sh - summarises a Java Flight Recording with the JDK's own 'jfr' tool.
#
# Usage (from week-01):  bash scripts/jfr-hotspots.sh FILE.jfr [cpu|alloc|summary]
#   cpu      jdk.ExecutionSample: top frames (self) and application frames present anywhere in the sampled stacks
#   alloc    jdk.ObjectAllocationSample: the same two views for allocation samples
#   summary  'jfr summary' (event counts per type)
# Output keys for scripts: execution_samples=N (cpu) and allocation_samples=N (alloc).
#
# The text layout of 'jfr print' is parsed with awk (a line 'stackTrace = [' followed by one frame per line, closed by
# a line ']'). That layout is JDK-version dependent and UNVERIFIED on the Mac; if it differs, run 'jfr print' by hand
# or open the file in JDK Mission Control.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

FILE="${1:-}"
MODE="${2:-cpu}"
[ -n "$FILE" ] || { sed -n '2,11p' "$0" >&2; die "usage: jfr-hotspots.sh FILE.jfr [cpu|alloc|summary]"; }
case "$MODE" in cpu|alloc|summary) ;; *) die "mode must be cpu, alloc or summary" ;; esac
printf '%s' "$FILE" | grep -Eq '\.jfr$' || die "FILE must end in .jfr"
[ -f "$FILE" ] || die "no such recording: $FILE"
need_cmd jfr

if [ "$MODE" = "summary" ]; then
  jfr summary "$FILE"
  exit 0
fi

if [ "$MODE" = "cpu" ]; then
  EVENT="jdk.ExecutionSample"
  COUNT_KEY="execution_samples"
else
  EVENT="jdk.ObjectAllocationSample"
  COUNT_KEY="allocation_samples"
fi

mkdir -p "$RUN_DIR/results"
TMP="$RUN_DIR/results/jfr-print-$$.txt"
trap 'rm -f "$TMP"' EXIT
jfr print --stack-depth 64 --events "$EVENT" "$FILE" > "$TMP"

SAMPLES="$(grep -c "^$EVENT" "$TMP" || true)"
echo "$COUNT_KEY=$SAMPLES"
if [ "$SAMPLES" = "0" ]; then
  echo "no $EVENT samples in $FILE (recording too short, or the event is disabled in the chosen settings)"
  exit 0
fi

# One awk pass: per sample take the first frame (self) and every distinct com.senior.booknest frame (inclusive).
AWK_PROGRAM='
  /stackTrace = \[/ { inStack = 1; first = 1; n = 0; next }
  inStack {
    line = $0
    gsub(/^[ \t]+/, "", line)
    if (line == "]") {
      for (i = 1; i <= n; i++) { if (!(frames[i] in seen) && index(frames[i], "com.senior.booknest.") == 1) { seen[frames[i]] = 1; app[frames[i]]++ } }
      delete seen
      inStack = 0
      next
    }
    if (line == "") next
    sub(/ line:.*/, "", line)
    n++
    frames[n] = line
    if (first) { top[line]++; first = 0 }
  }
  END {
    for (f in top) printf "TOP %7d %s\n", top[f], f
    for (f in app) printf "APP %7d %s\n", app[f], f
  }'
RESULT="$(awk "$AWK_PROGRAM" "$TMP")"

echo
echo "== top frames (self), most samples first =="
( set +o pipefail; printf '%s\n' "$RESULT" | sed -n 's/^TOP //p' | sort -rn | head -n 15 )
echo
echo "== booknest frames present in the sampled stacks (inclusive), most samples first =="
( set +o pipefail; printf '%s\n' "$RESULT" | sed -n 's/^APP //p' | sort -rn | head -n 15 )
`````

## `scripts/lib.sh`

`````bash
#!/usr/bin/env bash
# lib.sh - shared helpers for the Week 01 scripts and scenarios. SOURCED, never executed directly:
#   . "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
#
# Written for macOS bash 3.2 (no associative arrays, no ${var,,}, no mapfile). NOT EXECUTED on the generation
# machine; verify on the Mac (docs/17-VERIFICATION.md). Nothing here needs sudo or touches anything outside the
# project folder, and no secret is ever stored in a script or placed on a command line.

if [ -n "${BOOKNEST_LIB_LOADED:-}" ]; then
  return 0
fi
BOOKNEST_LIB_LOADED=1

LIB_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "$LIB_DIR/.." && pwd)"
RUN_DIR="$PROJECT_DIR/.run"

PASS_COUNT=0
FAIL_COUNT=0

# ------------------------------------------------------------------------------------------------ basics

log() { printf '[booknest] %s\n' "$*" >&2; }
die() { printf '[booknest] ERROR: %s\n' "$*" >&2; exit 1; }
need_cmd() { command -v "$1" >/dev/null 2>&1 || die "required command not found: $1"; }

is_int() {
  case "${1:-}" in
    ''|-|*[!0-9-]*|?*-*) return 1 ;;
    *) return 0 ;;
  esac
}

# ------------------------------------------------------------------------------------------------- .env

# Only these keys (the ones documented in env.example) are read from ".env". The file is parsed line by line and
# NEVER sourced, so it cannot execute code. A value must consist of letters, digits, dot, underscore or dash.
# A variable that is already exported in the environment always wins over the file.
ENV_KEYS="BOOKNEST_PORT BOOKNEST_HEAP BOOKNEST_SEED_BOOKS BOOKNEST_SEED_CUSTOMERS BOOKNEST_CACHE_MAX_ENTRIES BOOKNEST_CACHE_PADDING_BYTES"

load_env_file() {
  local file="$PROJECT_DIR/.env" line key value current
  [ -f "$file" ] || return 0
  while IFS= read -r line || [ -n "$line" ]; do
    case "$line" in
      ''|'#'*) continue ;;
    esac
    case "$line" in
      *=*) ;;
      *) continue ;;
    esac
    key="${line%%=*}"
    value="${line#*=}"
    key="$(printf '%s' "$key" | tr -d ' \t')"
    case " $ENV_KEYS " in
      *" $key "*) ;;
      *) continue ;;
    esac
    value="${value%\"}"
    value="${value#\"}"
    case "$value" in
      ''|*[!A-Za-z0-9._-]*)
        log "ignoring .env value for $key (empty or unsupported characters)"
        continue
        ;;
    esac
    current="${!key:-}"
    if [ -z "$current" ]; then
      export "$key=$value"
    fi
  done < "$file"
}
load_env_file

BASE_URL="http://127.0.0.1:${BOOKNEST_PORT:-20101}"

# ------------------------------------------------------------------------------------------------- Java

# Requires Java 21 on PATH. Never reads or changes JAVA_HOME (see docs/02-SETUP.md for the Mac commands).
require_java21() {
  need_cmd java
  local out first major
  out="$(java -version 2>&1 || true)"
  first="$(printf '%s\n' "$out" | sed -n '1p')"
  major="$(printf '%s\n' "$first" | sed -n 's/.*version "\([0-9][0-9]*\).*/\1/p')"
  if [ -z "$major" ]; then
    die "could not parse 'java -version' output: $first"
  fi
  if [ "$major" != "21" ]; then
    die "Java 21 is required but found major version $major ($first). Select a Java 21 JDK on PATH and retry."
  fi
}

# ------------------------------------------------------------------------------------------ app process

# Prints the pid of the running app (from .run/booknest.pid) and returns 0, or returns 1.
app_pid() {
  local f="$RUN_DIR/booknest.pid" pid
  [ -f "$f" ] || return 1
  pid="$(sed -n '1p' "$f")"
  case "$pid" in
    ''|*[!0-9]*) return 1 ;;
  esac
  kill -0 "$pid" 2>/dev/null || return 1
  printf '%s' "$pid"
}

admin_token() {
  local f="$RUN_DIR/admin-token"
  [ -f "$f" ] || die "no admin token file ($f): start the app with 'bash scripts/start.sh' first"
  cat "$f"
}

# curl_with_token <token> <curl args...>: the header goes to curl through a configuration read from standard
# input (-K -), so the token never appears in a process argument list (visible to 'ps').
curl_with_token() {
  local token="$1"
  shift
  printf 'header = "X-Admin-Token: %s"\n' "$token" | curl -K - "$@"
}

# Prints the HTTP status code, or 000 when the connection fails.
http_status() {
  curl -sS -o /dev/null -w '%{http_code}' --max-time "${2:-10}" "$1" 2>/dev/null || true
}

wait_ready() {
  local limit="${1:-60}" i=0 body
  while [ "$i" -lt "$limit" ]; do
    # the JVM died right after launch (bad option, port clash): stop waiting at once
    app_pid >/dev/null 2>&1 || return 1
    body="$(curl -sS --max-time 2 "$BASE_URL/actuator/health" 2>/dev/null || true)"
    case "$body" in
      *'"status":"UP"'*) return 0 ;;
    esac
    i=$((i + 1))
    sleep 1
  done
  return 1
}

api_get() { curl -fsS --max-time 20 "$1"; }

# ------------------------------------------------------------------------------------------ extraction

# json_num <json> <field>: the first integer value of "field":<number>, empty when absent.
json_num() {
  awk -v k="\"$2\":" '{
    i = index($0, k)
    if (i > 0) {
      s = substr($0, i + length(k))
      if (match(s, /^-?[0-9]+/)) { print substr(s, 1, RLENGTH); exit }
    }
  }' <<<"$1"
}

# kv <text> <key>: the value of the first "key=value" token (space or newline separated), empty when absent.
kv() {
  awk -v k="$2" '{
    n = length(k) + 1
    for (i = 1; i <= NF; i++) {
      if (substr($i, 1, n) == k "=") { print substr($i, n + 1); exit }
    }
  }' <<<"$1"
}

# ------------------------------------------------------------------------------------------- assertions

pass() { PASS_COUNT=$((PASS_COUNT + 1)); printf 'PASS  %s\n' "$1"; }
fail() { FAIL_COUNT=$((FAIL_COUNT + 1)); printf 'FAIL  %s\n' "$1"; }

assert_eq() { # description expected actual
  if [ "$2" = "$3" ]; then pass "$1 (= $3)"; else fail "$1 (expected '$2', got '$3')"; fi
}

assert_ge() { # description minimum actual (integers)
  if is_int "$3" && [ "$3" -ge "$2" ]; then pass "$1 ($3 >= $2)"; else fail "$1 (expected >= $2, got '$3')"; fi
}

assert_le() { # description maximum actual (integers)
  if is_int "$3" && [ "$3" -le "$2" ]; then pass "$1 ($3 <= $2)"; else fail "$1 (expected <= $2, got '$3')"; fi
}

assert_lt() { # description limit actual (integers): actual < limit
  if is_int "$3" && [ "$3" -lt "$2" ]; then pass "$1 ($3 < $2)"; else fail "$1 (expected < $2, got '$3')"; fi
}

assert_float_ge() { # description actual threshold (decimal numbers)
  if awk -v a="$2" -v b="$3" 'BEGIN { exit !(a + 0 >= b + 0) }'; then
    pass "$1 ($2 >= $3)"
  else
    fail "$1 (expected >= $3, got '$2')"
  fi
}

assert_contains() { # description text extended-regex
  if grep -Eq -- "$3" <<<"$2"; then pass "$1"; else fail "$1 (pattern not found: $3)"; fi
}

assert_file_contains() { # description file extended-regex
  if [ -f "$2" ] && grep -Eq -- "$3" "$2"; then pass "$1"; else fail "$1 (pattern not found in $2: $3)"; fi
}

assert_status() { # description expected-status url (GET)
  local actual
  actual="$(http_status "$3" 15)"
  assert_eq "$1" "$2" "$actual"
}

finish_assertions() {
  printf '\nASSERTIONS: pass=%s fail=%s\n' "$PASS_COUNT" "$FAIL_COUNT"
  if [ "$FAIL_COUNT" -eq 0 ] && [ "$PASS_COUNT" -gt 0 ]; then
    echo "RESULT: PASS"
    return 0
  fi
  echo "RESULT: FAIL"
  return 1
}

# --------------------------------------------------------------------------------------------- results

# result_file <name>: prints the path of a new timestamped result file under .run/results.
result_file() {
  case "$1" in
    ''|*[!A-Za-z0-9_-]*) die "invalid result name: $1" ;;
  esac
  mkdir -p "$RUN_DIR/results"
  printf '%s/results/%s-%s.txt' "$RUN_DIR" "$1" "$(date +%Y%m%d-%H%M%S)"
}

# ---------------------------------------------------------------------------------------------- memory

# heap_used_mib: asks the JVM for a GC (jcmd GC.run, when jcmd exists), then prints used heap in whole MiB from the
# actuator metric jvm.memory.used?tag=area:heap. Prints nothing when the metric cannot be read.
heap_used_mib() {
  local pid json token
  pid="$(app_pid || true)"
  if [ -n "$pid" ] && command -v jcmd >/dev/null 2>&1; then
    jcmd "$pid" GC.run >/dev/null 2>&1 || true
    sleep 1
  fi
  json="$(curl -sS --max-time 5 "$BASE_URL/actuator/metrics/jvm.memory.used?tag=area:heap" 2>/dev/null || true)"
  token="$(sed -n 's/.*"statistic":"VALUE","value":\([0-9.eE+-]*\).*/\1/p' <<<"$json")"
  if [ -n "$token" ]; then
    awk -v v="$token" 'BEGIN { printf "%d", v / 1048576 }'
  fi
}

# ------------------------------------------------------------------------------------------- building

warn_if_stale() { # artefact
  local newer
  newer="$(find "$PROJECT_DIR/src" "$PROJECT_DIR/pom.xml" -type f -newer "$1" 2>/dev/null | head -n 1 || true)"
  if [ -n "$newer" ]; then
    log "WARNING: $newer is newer than $1 - you may be measuring OLD code. Rebuild: bash scripts/_mvn.sh -q -DskipTests package"
  fi
}

# ensure_jar: builds target/booknest.jar once if it is missing; always warns when sources are newer than the jar.
ensure_jar() {
  local jar="$PROJECT_DIR/target/booknest.jar"
  if [ ! -f "$jar" ]; then
    log "target/booknest.jar is missing: building it (needs Maven and, on the first run, internet access)"
    ( cd "$PROJECT_DIR" && bash scripts/_mvn.sh -q -DskipTests package ) || die "build failed; see the Maven output above"
  fi
  [ -f "$jar" ] || die "build did not produce $jar"
  warn_if_stale "$jar"
}

# ensure_classes: compiles target/classes once if the lab classes are missing; warns when sources are newer.
ensure_classes() {
  local marker="$PROJECT_DIR/target/classes/com/senior/booknest/lab/LoadGenerator.class"
  if [ ! -f "$marker" ]; then
    log "compiled classes are missing: compiling (needs Maven and, on the first run, internet access)"
    ( cd "$PROJECT_DIR" && bash scripts/_mvn.sh -q -DskipTests compile ) || die "compile failed; see the Maven output above"
  fi
  [ -f "$marker" ] || die "compile did not produce $marker"
  warn_if_stale "$marker"
}

# run_load <LoadGenerator args...>: runs the bounded, loopback-only load generator.
run_load() {
  ensure_classes
  ( cd "$PROJECT_DIR" && java -cp target/classes com.senior.booknest.lab.LoadGenerator "$@" )
}
`````

## `scripts/load.sh`

`````bash
#!/usr/bin/env bash
# Thin wrapper over the bounded Java load generator (loopback targets only).
#
# Usage (from week-01):
#   bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=the+garden' --users 4 --duration 15
#   bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden' --mode open --rate 50 --duration 15
#   bash scripts/load.sh --url 'http://127.0.0.1:20101/recommendations?customerId={c}&session=s{n}' --users 8 --requests 3000
# Placeholders: {n} = request sequence number, {c} = customer id 1..100. Run with --help for the full option list.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
require_java21
if [ $# -eq 0 ] || [ "${1:-}" = "-h" ] || [ "${1:-}" = "--help" ]; then
  sed -n '2,9p' "$0"
  echo "Options: --url URL [--mode closed|open] [--users 1..64] [--rate 1..2000] [--duration 1..300] [--warmup 0..60]"
  echo "         [--requests 1..1000000 (closed only)] [--timeout-ms 100..60000] [--max-inflight 1..1024]"
  exit 0
fi
run_load "$@"
`````

## `scripts/lookup-bench.sh`

`````bash
#!/usr/bin/env bash
# lookup-bench.sh - ArrayList scan vs HashMap get vs ArrayList index on the synthetic books.
#
# Usage (from week-01):  bash scripts/lookup-bench.sh [--size 10000] [--lookups 2000] [--rounds 5]
# Arguments are passed straight to com.senior.booknest.lab.LookupBenchmark. Results are INDICATIVE only (hand-written
# timing harness, not JMH; see docs/18 and ADR-009).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
require_java21
ensure_classes
cd "$PROJECT_DIR"
exec java -cp target/classes com.senior.booknest.lab.LookupBenchmark "$@"
`````

## `scripts/oom-drill.sh`

`````bash
#!/usr/bin/env bash
# oom-drill.sh - controlled OutOfMemoryError in a DISPOSABLE 64 MiB JVM, then the guarded variant that avoids it.
#
# Usage (from week-01):  bash scripts/oom-drill.sh [--no-guard-check]
#
# The drill JVM is started with -Xms64m -Xmx64m -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=.run/oom-drill.
# That directory is the only place a heap dump is written. HEAP DUMPS ARE SENSITIVE (they contain every object that
# was on the heap): the drill's heap holds only empty byte arrays, but delete the dump anyway when finished:
#   rm -f .run/oom-drill/*.hprof
# The drill itself stops at --limit-mib 4096 so a mistaken large -Xmx can never exhaust the host.
# Output keys: max_heap_mib, oom_caught, retained_mib, jvm_alive_after_oom, jvm_exit_status, heap_dump,
# guard_budget_mib, guard_oom_caught, guard_stopped, drill_checks.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

GUARD_CHECK="true"
while [ $# -gt 0 ]; do
  case "$1" in
    --no-guard-check) GUARD_CHECK="false"; shift ;;
    -h|--help) sed -n '2,12p' "$0"; exit 0 ;;
    *) die "unknown option: $1" ;;
  esac
done

require_java21
ensure_classes
cd "$PROJECT_DIR"
DIR=".run/oom-drill"
mkdir -p "$DIR"
rm -f "$DIR"/*.hprof

log "running the drill with -Xmx64m (heap dump on OOM into $DIR)"
DRILL_STATUS=0
OUTPUT="$(java -Xms64m -Xmx64m -XX:+UseG1GC -XX:+HeapDumpOnOutOfMemoryError "-XX:HeapDumpPath=$DIR" \
  -cp target/classes com.senior.booknest.lab.OomDrill 2>&1)" || DRILL_STATUS=$?
printf '%s\n' "$OUTPUT"
echo "jvm_exit_status=$DRILL_STATUS"

DUMP="$(ls "$DIR"/*.hprof 2>/dev/null | head -n 1 || true)"
if [ -n "$DUMP" ]; then
  echo "heap_dump=$DUMP size_bytes=$(wc -c < "$DUMP" | tr -d ' ')"
else
  echo "heap_dump=none"
fi

STATUS=0
case "$OUTPUT" in *oom_caught=true*) ;; *) STATUS=1 ;; esac
[ -n "$DUMP" ] || STATUS=1
[ "$DRILL_STATUS" -eq 0 ] || STATUS=1

if [ "$GUARD_CHECK" = "true" ]; then
  log "running the guarded variant (--guard)"
  GUARD_STATUS=0
  GUARD_OUT="$(java -Xms64m -Xmx64m -XX:+UseG1GC -cp target/classes com.senior.booknest.lab.OomDrill --guard 2>&1)" || GUARD_STATUS=$?
  printf '%s\n' "$GUARD_OUT" | sed -e '/^guard_/!s/^/guard_/'
  echo "guard_jvm_exit_status=$GUARD_STATUS"
  case "$GUARD_OUT" in *oom_caught=false*) ;; *) STATUS=1 ;; esac
  case "$GUARD_OUT" in *guard_stopped=true*) ;; *) STATUS=1 ;; esac
  [ "$GUARD_STATUS" -eq 0 ] || STATUS=1
fi

if [ "$STATUS" -eq 0 ]; then echo "drill_checks=PASS"; else echo "drill_checks=FAIL"; fi
echo "reminder: delete the heap dump when finished: rm -f .run/oom-drill/*.hprof"
exit "$STATUS"
`````

## `scripts/reset.sh`

`````bash
#!/usr/bin/env bash
# reset.sh - DESTRUCTIVE: stops the app and deletes the .run folder (logs, pid, admin token, JFR files, heap dumps,
# results) inside this project. Opt-in only.
#
# Usage (from week-01):  bash scripts/reset.sh --yes
# Safety: the path to delete is resolved with 'pwd -P' and must equal <project>/.run exactly; symbolic links and any
# other location are refused. Nothing outside .run is ever touched (target/ and the sources are kept).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

if [ "${1:-}" != "--yes" ]; then
  sed -n '2,8p' "$0" >&2
  echo "Refusing without --yes. This would delete: $RUN_DIR" >&2
  exit 1
fi
if [ ! -e "$RUN_DIR" ]; then
  log "nothing to reset (no .run folder)"
  exit 0
fi
if [ -L "$RUN_DIR" ]; then
  die "$RUN_DIR is a symbolic link; refusing to delete it"
fi
REAL="$(cd "$RUN_DIR" && pwd -P)"
EXPECTED="$(cd "$PROJECT_DIR" && pwd -P)/.run"
if [ "$REAL" != "$EXPECTED" ]; then
  die "refusing to delete unexpected path: $REAL (expected $EXPECTED)"
fi
bash "$PROJECT_DIR/scripts/stop.sh" || true
rm -rf -- "$REAL"
log "removed $REAL"
`````

## `scripts/run-scenario.sh`

`````bash
#!/usr/bin/env bash
# run-scenario.sh - runs one Week 01 scenario, lists them, or runs them all in sequence.
#
# Usage (from week-01):
#   bash scripts/run-scenario.sh list          one line per scenario (id and title)
#   bash scripts/run-scenario.sh S01-07        run a single scenario (ids S01-01 .. S01-10)
#   bash scripts/run-scenario.sh all           run S01-01 .. S01-10 sequentially and print a PASS/FAIL table
#
# Scenarios start and stop their own app instance and are bounded by their own durations. Only one runs at a time.
# A scenario exits 0 for PASS and non-zero for FAIL. A PASS here means the scripted assertions held on that run on
# that machine; it is not a performance claim. Output is saved under .run/results/.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

ARG="${1:-}"
[ -n "$ARG" ] || { sed -n '2,10p' "$0" >&2; die "missing argument: list, all or a scenario id like S01-01"; }

title_of() {
  awk '/^# Title/ { sub(/^# Title[ ]*:[ ]*/, ""); print; exit }' "$1"
}

list_scenarios() {
  local f id
  for f in "$PROJECT_DIR"/scenarios/S01-[0-9][0-9].sh; do
    [ -f "$f" ] || continue
    id="$(basename "$f" .sh)"
    printf '%s  %s\n' "$id" "$(title_of "$f")"
  done
}

run_one() { # id -> exit status of the scenario
  local id="$1" status=0
  printf '%s' "$id" | grep -Eq '^S01-(0[1-9]|10)$' || die "invalid scenario id: $id (expected S01-01 .. S01-10)"
  [ -f "$PROJECT_DIR/scenarios/$id.sh" ] || die "no such scenario script: scenarios/$id.sh"
  echo "================ $id: $(title_of "$PROJECT_DIR/scenarios/$id.sh") ================"
  bash "$PROJECT_DIR/scenarios/$id.sh" || status=$?
  return "$status"
}

case "$ARG" in
  list) list_scenarios ;;
  all)
    SUMMARY=""
    FAILED=0
    for f in "$PROJECT_DIR"/scenarios/S01-[0-9][0-9].sh; do
      id="$(basename "$f" .sh)"
      rc=0
      run_one "$id" || rc=$?
      bash "$PROJECT_DIR/scripts/stop.sh" >/dev/null 2>&1 || true
      if [ "$rc" -eq 0 ]; then verdict="PASS"; else verdict="FAIL"; FAILED=$((FAILED + 1)); fi
      SUMMARY="$SUMMARY$id  $verdict  $(title_of "$f")
"
    done
    echo
    echo "================ summary ================"
    printf '%s' "$SUMMARY"
    echo "failed=$FAILED"
    [ "$FAILED" -eq 0 ]
    ;;
  *) run_one "$ARG" ;;
esac
`````

## `scripts/seed.sh`

`````bash
#!/usr/bin/env bash
# seed.sh - exports the deterministic fixture as CSV and/or imports extra books into a running BookNest.
#
# Usage (from week-01):
#   bash scripts/seed.sh --export [DIR]     write books.csv, customers.csv and extra-books.csv (DIR default .run/seed)
#   bash scripts/seed.sh --import           import 100 NEW books (extra-books.csv) through /admin/import
#
# The 10,000-book / 100-customer fixture itself is generated in memory at application start-up (deterministic, no
# randomness); this script only makes it inspectable and exercises the admin import. Import needs the app running
# (bash scripts/start.sh); the admin token is read from .run/admin-token and sent through curl's stdin config, so it
# never appears in a process argument list. Re-running --import is harmless: duplicate SKUs are rejected.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

DO_EXPORT="false"
DO_IMPORT="false"
DIR=".run/seed"

while [ $# -gt 0 ]; do
  case "$1" in
    --export)
      DO_EXPORT="true"
      shift
      if [ $# -gt 0 ] && [ "${1#--}" = "$1" ]; then DIR="$1"; shift; fi
      ;;
    --import) DO_IMPORT="true"; shift ;;
    -h|--help) sed -n '2,12p' "$0"; exit 0 ;;
    *) sed -n '2,12p' "$0" >&2; die "unknown option: $1" ;;
  esac
done
if [ "$DO_EXPORT" != "true" ] && [ "$DO_IMPORT" != "true" ]; then
  sed -n '2,12p' "$0" >&2
  die "nothing to do: pass --export and/or --import"
fi
printf '%s' "$DIR" | grep -Eq '^[A-Za-z0-9._/-]+$' || die "the export directory may only contain letters, digits, . _ / -"
case "$DIR" in /*|*..*) die "the export directory must be relative to week-01 and must not contain '..'" ;; esac

require_java21
need_cmd curl
ensure_classes
cd "$PROJECT_DIR"
mkdir -p "$RUN_DIR"

if [ "$DO_EXPORT" = "true" ] || [ ! -f "$DIR/extra-books.csv" ]; then
  java -cp target/classes com.senior.booknest.lab.SeedCsv --out "$DIR" --extra 100
fi

if [ "$DO_IMPORT" = "true" ]; then
  [ -f "$DIR/extra-books.csv" ] || die "missing $DIR/extra-books.csv"
  log "importing $DIR/extra-books.csv into $BASE_URL"
  TOKEN="$(admin_token)"
  [ -n "$TOKEN" ] || die "no admin token: start the app with scripts/start.sh first"
  curl_with_token "$TOKEN" -sS --fail-with-body --max-time 30 -X POST "$BASE_URL/admin/import" \
    -H 'Content-Type: text/csv' --data-binary @"$DIR/extra-books.csv"
  echo
fi
`````

## `scripts/start.sh`

`````bash
#!/usr/bin/env bash
# start.sh - starts BookNest in the background (loopback only, port 20101 by default).
#
# Usage (from week-01):
#   bash scripts/start.sh [--heap 512m] [--gc g1|zgc] [--lab] [--leaky] [--vthreads]
#                         [--jfr .run/FILE.jfr] [--gc-log .run/FILE.log] [--port N] [--seed-books N]
#
#   --lab          enable the lab-only endpoints (/lab/*) and the ?engine= search override
#   --leaky        use the intentionally leaking cache (requires --lab)
#   --vthreads     serve requests on Java 21 virtual threads instead of platform threads
#   --gc zgc       generational ZGC (-XX:+UseZGC -XX:+ZGenerational, Java 21 flags); default is G1
#   --jfr FILE     record with Java Flight Recorder (dumped when the JVM exits); FILE must start with .run/
#   --gc-log FILE  write the unified GC log; FILE must start with .run/
#
# SECURITY: a random admin token is generated for every run into .run/admin-token (mode 600) and handed to the JVM
# ONLY through the environment variable BOOKNEST_ADMIN_TOKEN, never on a command line. The token is not printed.
# Be aware that JFR recordings and heap dumps can contain the process environment, and therefore the token: treat
# everything under .run/ as sensitive and delete it after use (bash scripts/reset.sh --yes).
set -euo pipefail
umask 077
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

HEAP="${BOOKNEST_HEAP:-512m}"
GC="g1"
LAB="false"
LEAKY="false"
VTHREADS="false"
JFR=""
GCLOG=""
PORT="${BOOKNEST_PORT:-20101}"
SEED_BOOKS=""

usage() { sed -n '2,16p' "$0"; }

while [ $# -gt 0 ]; do
  case "$1" in
    --heap) HEAP="${2:?--heap needs a value}"; shift 2 ;;
    --gc) GC="${2:?--gc needs a value}"; shift 2 ;;
    --lab) LAB="true"; shift ;;
    --leaky) LEAKY="true"; shift ;;
    --vthreads) VTHREADS="true"; shift ;;
    --jfr) JFR="${2:?--jfr needs a value}"; shift 2 ;;
    --gc-log) GCLOG="${2:?--gc-log needs a value}"; shift 2 ;;
    --port) PORT="${2:?--port needs a value}"; shift 2 ;;
    --seed-books) SEED_BOOKS="${2:?--seed-books needs a value}"; shift 2 ;;
    -h|--help) usage; exit 0 ;;
    *) usage >&2; die "unknown option: $1" ;;
  esac
done

printf '%s' "$HEAP" | grep -Eq '^[0-9]{1,5}[mMgG]$' || die "--heap must look like 512m or 2g"
case "$GC" in g1|zgc) ;; *) die "--gc must be g1 or zgc" ;; esac
printf '%s' "$PORT" | grep -Eq '^[0-9]{4,5}$' || die "--port must be a number between 1024 and 65535"
if [ "$PORT" -lt 1024 ] || [ "$PORT" -gt 65535 ]; then die "--port must be between 1024 and 65535"; fi
if [ -n "$SEED_BOOKS" ]; then
  printf '%s' "$SEED_BOOKS" | grep -Eq '^[0-9]{1,6}$' || die "--seed-books must be an integer"
  if [ "$SEED_BOOKS" -gt 200000 ]; then die "--seed-books must be at most 200000"; fi
fi
for pair in "jfr:$JFR" "gc-log:$GCLOG"; do
  name="${pair%%:*}"
  value="${pair#*:}"
  if [ -n "$value" ]; then
    printf '%s' "$value" | grep -Eq '^\.run/[A-Za-z0-9._/-]+$' || die "--$name must be a path under .run/ using only letters, digits, . _ / -"
    case "$value" in *..*) die "--$name must not contain '..'" ;; esac
  fi
done
if [ "$LEAKY" = "true" ] && [ "$LAB" != "true" ]; then die "--leaky is a lab-only flawed baseline: add --lab"; fi

require_java21
need_cmd curl
mkdir -p "$RUN_DIR/logs"

if pid="$(app_pid)"; then
  die "BookNest is already running (pid $pid). Stop it first: bash scripts/stop.sh"
fi
rm -f "$RUN_DIR/booknest.pid"
if [ "$(http_status "http://127.0.0.1:$PORT/actuator/health" 2)" != "000" ]; then
  die "port $PORT already answers HTTP: something else is using it. Pick another with --port N"
fi

ensure_jar

new_token() {
  if command -v openssl >/dev/null 2>&1; then
    openssl rand -hex 24
  else
    od -An -N24 -tx1 /dev/urandom | tr -d ' \n'
  fi
}
TOKEN="$(new_token)"
[ -n "$TOKEN" ] || die "could not generate an admin token"
printf '%s' "$TOKEN" > "$RUN_DIR/admin-token"
chmod 600 "$RUN_DIR/admin-token"

JVM_OPTS=("-Xms$HEAP" "-Xmx$HEAP")
if [ "$GC" = "zgc" ]; then
  JVM_OPTS+=("-XX:+UseZGC" "-XX:+ZGenerational")
else
  JVM_OPTS+=("-XX:+UseG1GC")
fi
if [ -n "$GCLOG" ]; then
  JVM_OPTS+=("-Xlog:gc*:file=$GCLOG:time,uptime,level,tags")
fi
if [ -n "$JFR" ]; then
  JVM_OPTS+=("-XX:StartFlightRecording=filename=$JFR,settings=profile,dumponexit=true")
fi
APP_ARGS=("--server.port=$PORT")
if [ "$LAB" = "true" ]; then APP_ARGS+=("--booknest.lab.enabled=true"); fi
if [ "$LEAKY" = "true" ]; then APP_ARGS+=("--booknest.cache.mode=leaky"); fi
if [ "$VTHREADS" = "true" ]; then APP_ARGS+=("--spring.threads.virtual.enabled=true"); fi
if [ -n "$SEED_BOOKS" ]; then APP_ARGS+=("--booknest.seed.books=$SEED_BOOKS"); fi

cd "$PROJECT_DIR"
log "starting: heap=$HEAP gc=$GC lab=$LAB leaky=$LEAKY virtual-threads=$VTHREADS port=$PORT"
BOOKNEST_ADMIN_TOKEN="$TOKEN" nohup java "${JVM_OPTS[@]}" -jar target/booknest.jar "${APP_ARGS[@]}" \
  >> "$RUN_DIR/logs/booknest.log" 2>&1 < /dev/null &
echo "$!" > "$RUN_DIR/booknest.pid"
unset TOKEN

BASE_URL="http://127.0.0.1:$PORT"
if wait_ready 90; then
  log "ready: $BASE_URL  (pid $(sed -n '1p' "$RUN_DIR/booknest.pid"), log .run/logs/booknest.log)"
  log "admin token file: .run/admin-token (mode 600; never printed; delete the .run folder when finished)"
  exit 0
fi
log "the application did not become ready within 90 seconds; last log lines:"
tail -n 20 "$RUN_DIR/logs/booknest.log" >&2 || true
bash "$PROJECT_DIR/scripts/stop.sh" >/dev/null 2>&1 || true
exit 1
`````

## `scripts/stop.sh`

`````bash
#!/usr/bin/env bash
# stop.sh - stops the BookNest process recorded in .run/booknest.pid. Idempotent.
#
# Usage (from week-01):  bash scripts/stop.sh
# Sends SIGTERM (graceful: lets a JFR recording finish dumping), waits up to 25 seconds, then SIGKILL, and only
# ever for the pid in the pid file after checking that the process really is booknest.jar (guards against pid reuse).
# It never uses pkill or killall.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

PIDFILE="$RUN_DIR/booknest.pid"
if [ ! -f "$PIDFILE" ]; then
  log "not running (no pid file)"
  exit 0
fi
PID="$(sed -n '1p' "$PIDFILE")"
case "$PID" in
  ''|*[!0-9]*) rm -f "$PIDFILE"; log "removed an invalid pid file"; exit 0 ;;
esac
if ! kill -0 "$PID" 2>/dev/null; then
  rm -f "$PIDFILE"
  log "not running (stale pid file removed)"
  exit 0
fi
COMMAND="$(ps -p "$PID" -o command= 2>/dev/null || true)"
case "$COMMAND" in
  *booknest.jar*) ;;
  *) rm -f "$PIDFILE"; log "pid $PID is not a booknest.jar process; refusing to signal it, pid file removed"; exit 0 ;;
esac

log "stopping pid $PID (SIGTERM)"
kill -TERM "$PID" 2>/dev/null || true
i=0
while [ "$i" -lt 25 ]; do
  kill -0 "$PID" 2>/dev/null || break
  i=$((i + 1))
  sleep 1
done
if kill -0 "$PID" 2>/dev/null; then
  log "still running after 25 s: SIGKILL"
  kill -KILL "$PID" 2>/dev/null || true
  j=0
  while [ "$j" -lt 5 ] && kill -0 "$PID" 2>/dev/null; do
    j=$((j + 1))
    sleep 1
  done
fi
rm -f "$PIDFILE"
log "stopped"
`````

## `scripts/test.sh`

`````bash
#!/usr/bin/env bash
# test.sh - runs the unit and integration tests with Maven and prints a short summary.
#
# Usage (from week-01):  bash scripts/test.sh
# The first run needs internet access so Maven can download the pinned dependencies (offline afterwards, see
# docs/02-SETUP.md). The tests start their own Spring contexts on random loopback ports; no running app is needed.
# The exit status is Maven's. Output is also saved under .run/results/.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
require_java21

# The tests assume the shipped defaults. Spring reads the process environment (relaxed binding), so any BOOKNEST_*
# value loaded from .env or exported by the caller would change expected outcomes (for example the 503 admin test).
for _v in $(compgen -v BOOKNEST_ || true); do unset "$_v"; done

OUT="$(result_file test)"
status=0
bash "$PROJECT_DIR/scripts/_mvn.sh" test 2>&1 | tee "$OUT" || status=$?
echo
echo "== Surefire summary (from $OUT) =="
grep -E 'Tests run:|BUILD (SUCCESS|FAILURE)|ERROR\]' "$OUT" | tail -n 15 || true
echo "maven_exit_status=$status"
exit "$status"
`````

## `scripts/thread-dump.sh`

`````bash
#!/usr/bin/env bash
# thread-dump.sh - captures a thread dump of the running BookNest (or of PID) with the JDK's jcmd.
#
# Usage (from week-01):  bash scripts/thread-dump.sh [PID] [--json]
#   default  jcmd PID Thread.print            -> .run/dumps/threads-<timestamp>.txt (platform threads)
#   --json   also jcmd PID Thread.dump_to_file -format=json .run/dumps/threads-<timestamp>.json
#            (the JSON dump also lists VIRTUAL threads, which Thread.print does not; the relative path is resolved by
#            the target JVM, which scripts/start.sh launches with week-01 as its working directory)
# Output keys: thread_dump_file=PATH, blocked_threads=N, runnable_threads=N, waiting_threads=N.
# Thread dumps contain thread names and stack traces only (no heap contents), but still treat them as internal data.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

PID=""
JSON="false"
while [ $# -gt 0 ]; do
  case "$1" in
    --json) JSON="true"; shift ;;
    -h|--help) sed -n '2,11p' "$0"; exit 0 ;;
    *) PID="$1"; shift ;;
  esac
done
if [ -z "$PID" ]; then
  PID="$(app_pid || true)"
  [ -n "$PID" ] || die "BookNest is not running and no PID was given"
fi
printf '%s' "$PID" | grep -Eq '^[0-9]{1,9}$' || die "PID must be a number"
need_cmd jcmd
kill -0 "$PID" 2>/dev/null || die "no process with pid $PID"

mkdir -p "$RUN_DIR/dumps"
STAMP="$(date +%Y%m%d-%H%M%S)"
OUT="$RUN_DIR/dumps/threads-$STAMP.txt"
jcmd "$PID" Thread.print > "$OUT"
if [ "$JSON" = "true" ]; then
  [ "$PID" = "$(app_pid || true)" ] || die "--json is allowed only for the BookNest process started by scripts/start.sh (the JVM writes the file relative to its own working directory)"
  jcmd "$PID" Thread.dump_to_file -format=json ".run/dumps/threads-$STAMP.json" || log "JSON dump failed (needs Java 21 jcmd and the same working directory)"
fi

count() { grep -c "$1" "$OUT" || true; }
echo "thread_dump_file=.run/dumps/threads-$STAMP.txt"
echo "blocked_threads=$(count 'java.lang.Thread.State: BLOCKED')"
echo "runnable_threads=$(count 'java.lang.Thread.State: RUNNABLE')"
echo "waiting_threads=$(count 'java.lang.Thread.State: .*WAITING')"
`````

