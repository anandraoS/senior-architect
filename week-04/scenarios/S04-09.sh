#!/usr/bin/env bash
# Scenario ID      : S04-09
# Title            : REST vs gRPC overhead
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : "gRPC is faster than REST" is repeated everywhere and is only half true. What is robustly true is smaller payloads (binary
#                    protobuf instead of text JSON) and cheaper parsing; what depends on the setup is latency, because connection reuse, TLS
#                    and the work behind the endpoint usually dominate. Before a partner is asked to migrate, the team needs a measurement of its
#                    own payloads and its own call pattern, and the confirmation that both protocols answer the same thing.
# Prerequisites    : The application is running in its default mode: bash scripts/start.sh   (lab mode is fine too). Runtime mvc-platform or
#                    mvc-virtual (gRPC exists only in tracking-mvc), Java 21 (lab tools), curl. Otherwise the scenario prints how to start it
#                    and exits with status 2.
# Working directory: week-04   (run: bash scripts/run-scenario.sh S04-09   or   bash scenarios/S04-09.sh)
# Commands         : run_lab parity --rest $BASE_URL --grpc $GRPC_TARGET --parcels 100
#                    run_lab serbench --events 20                       (bytes of the same 20-event history as JSON and as protobuf, REPORT of ns/op)
#                    run_lab grpcbench --target $GRPC_TARGET --mode reuse --requests 200        (one channel for all calls)
#                    run_lab grpcbench --target $GRPC_TARGET --mode new-channel --requests 200  (a new channel, hence a new connection, per call)
#                    run_lab connbench --mode h1-keepalive --base $BASE_URL --requests 200      (the REST counterpart: one reused connection)
# Configuration key to change : parcelpath.grpc.enabled / port / max-inbound-message-bytes, server.tomcat.keep-alive-timeout; the client side
#                    mode (--mode) and request count.
# Assertions       : 9 fixed assertions: parity_ok (1); serbench protobuf_bytes strictly smaller than json_bytes (1); grpcbench reuse and new-channel
#                    each ok = 200 and errors = 0 (4); connbench h1-keepalive ok = 200 and errors = 0 (2); the same-result rule: tracking and history
#                    mismatches both 0 (1, from the parity run). Latencies, throughput and ns/op are REPORT ONLY (no assertion on time).
# Predicted outcome (PREDICTED, not measured): the parity run reports no mismatch; the protobuf encoding of 20 events is clearly smaller than the JSON
#                    encoding (field names are numbers on the wire, enums are varints); both protocols serve 200 calls without error. Latency: gRPC
#                    with a reused channel and REST with keep-alive are expected to be in the same range on loopback; a gRPC channel created per call
#                    is expected to be slower than both (connection and HTTP/2 setup per call). Gzip narrows the size gap (reported as json_gzip_bytes
#                    and protobuf_gzip_bytes). All timings are indicative only (microbenchmark caveats, known defect 9).
# Diagnostic hypotheses: protobuf_bytes >= json_bytes means the benchmark compares the wrong objects (for example an empty history) or the JSON was
#                    minified differently from production; errors in new-channel mean the process ran out of ephemeral ports or the server
#                    limits concurrent connections; a mismatch in parity means the adapters diverged (see S04-01).
# Fix              : n/a (a measurement scenario). The remedy for slow clients is connection reuse and deadlines, not a protocol switch.
# Rollback         : n/a (read only); the lab counters are not touched.
# Cleanup          : no application restart, nothing left running by the scenario. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 30 to 90 seconds (the serialization loop of 20000 iterations, 600 calls, the lab tools build on the first call).
# Production adaptation: benchmark with JMH or a load tool against production-shaped payloads and a realistic network, include TLS and the
#                    gateway, compare p99 not the average, and decide on the contract and tooling benefits (schema, codegen, streaming), not on
#                    a loopback microbenchmark.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd java
refresh_urls
if ! wait_ready 10; then
  echo "S04-09 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh      then run this scenario again" >&2
  exit 2
fi
require_runtime mvc-platform mvc-virtual
OUT="$(result_file S04-09)"
status=0
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S04-09 REST versus gRPC overhead (runtime $RUNTIME_MODE) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced. Timings are REPORT ONLY."

  echo
  echo "-- step 1: parity (both protocols return the same result) --"
  PARITY="$(run_lab parity --rest "$BASE_URL" --grpc "$GRPC_TARGET" --parcels 100)" || true
  echo "$PARITY"

  echo
  echo "-- step 2: serialization size of a 20-event history --"
  SER="$(run_lab serbench --events 20)" || true
  echo "$SER"
  JSON_BYTES="$(kv "$SER" json_bytes)"
  PROTO_BYTES="$(kv "$SER" protobuf_bytes)"
  if is_uint "$JSON_BYTES"; then JSON_LIMIT="$JSON_BYTES"; else JSON_LIMIT=0; fi

  echo
  echo "-- step 3: gRPC with one reused channel, gRPC with a new channel per call, REST with keep-alive (200 calls each) --"
  GR="$(run_lab grpcbench --target "$GRPC_TARGET" --mode reuse --requests 200)" || true
  echo "$GR"
  GN="$(run_lab grpcbench --target "$GRPC_TARGET" --mode new-channel --requests 200)" || true
  echo "$GN"
  RK="$(run_lab connbench --mode h1-keepalive --base "$BASE_URL" --requests 200)" || true
  echo "$RK"

  echo
  echo "-- REPORT ONLY (no assertion on time; known defect 9: not JMH, warm-up and GC apply) --"
  echo "REPORT serialization json_bytes=$JSON_BYTES protobuf_bytes=$PROTO_BYTES json_gzip_bytes=$(kv "$SER" json_gzip_bytes) protobuf_gzip_bytes=$(kv "$SER" protobuf_gzip_bytes) json_ns_per_op=$(kv "$SER" json_ns_per_op) protobuf_ns_per_op=$(kv "$SER" protobuf_ns_per_op)"
  echo "REPORT grpc-reuse       p50_ms=$(kv "$GR" p50_ms) p95_ms=$(kv "$GR" p95_ms) throughput_per_s=$(kv "$GR" throughput_per_s) elapsed_ms=$(kv "$GR" elapsed_ms)"
  echo "REPORT grpc-new-channel p50_ms=$(kv "$GN" p50_ms) p95_ms=$(kv "$GN" p95_ms) throughput_per_s=$(kv "$GN" throughput_per_s) elapsed_ms=$(kv "$GN" elapsed_ms)"
  echo "REPORT rest-keepalive   p50_ms=$(kv "$RK" p50_ms) p95_ms=$(kv "$RK" p95_ms) throughput_per_s=$(kv "$RK" throughput_per_s) elapsed_ms=$(kv "$RK" elapsed_ms)"

  echo
  echo "== Assertions =="
  assert_eq "parity: parity_ok" "true" "$(kv "$PARITY" parity_ok)"
  assert_lt "payload size: protobuf_bytes is strictly smaller than json_bytes" "$JSON_LIMIT" "$PROTO_BYTES"
  assert_eq "grpc reuse: ok" "200" "$(kv "$GR" ok)"
  assert_eq "grpc reuse: errors" "0" "$(kv "$GR" errors)"
  assert_eq "grpc new-channel: ok" "200" "$(kv "$GN" ok)"
  assert_eq "grpc new-channel: errors" "0" "$(kv "$GN" errors)"
  assert_eq "rest keep-alive: ok" "200" "$(kv "$RK" ok)"
  assert_eq "rest keep-alive: errors" "0" "$(kv "$RK" errors)"
  assert_eq "same result rule: tracking and history mismatches are both 0" "0:0" "$(kv "$PARITY" tracking_mismatches):$(kv "$PARITY" history_mismatches)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
