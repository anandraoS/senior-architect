#!/usr/bin/env bash
# Scenario ID      : S04-07
# Title            : Connection reuse: new connection per request vs keep-alive vs HTTP/2
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : Every new TCP connection costs a handshake (and a TLS handshake on top when encrypted), a socket on the server and a slot in
#                    the accept queue. A partner integration that opens a fresh connection per call multiplies that cost by its call rate.
#                    Keep-alive (HTTP/1.1) and multiplexing (HTTP/2) reuse one connection for many requests. The number of distinct client
#                    ports the server saw is a cheap, deterministic proxy for "how many connections were opened".
# Prerequisites    : The application is running in its default mode with lab endpoints: bash scripts/start.sh --lab   (any runtime), Java 21
#                    (connbench lab tool), curl. Otherwise the scenario prints how to start it and exits with status 2.
# Working directory: week-04   (run: bash scripts/run-scenario.sh S04-07   or   bash scenarios/S04-07.sh)
# Commands         : for each mode h1-new, h1-keepalive, h2c: lab_stats_reset ;
#                    run_lab connbench --mode MODE --base $BASE_URL --requests 100 ; lab_stat connections.distinctRemotePorts
#                    (optional, only when the runtime was started with --tls: the three TLS modes; otherwise the note 'tls modes in S04-08')
# Configuration key to change : server.tomcat.keep-alive-timeout (5s), server.tomcat.max-keep-alive-requests (100), server.http2.enabled (true);
#                    the client side mode (--mode).
# Assertions       : 8 fixed assertions: per mode (h1-new, h1-keepalive, h2c) ok = 100 and errors = 0 (6); keepalive distinctRemotePorts >= 1 (1);
#                    h1-new distinctRemotePorts >= 10 x the keep-alive value (1). Timings are REPORT ONLY (no assertion on time).
# Predicted outcome (PREDICTED, not measured): all 300 requests answer 200. h1-new opens about one connection per request, so distinctRemotePorts is
#                    about 110 (100 measured requests plus the 10 warm-up requests the server also counts;the proxy can be lower when the operating system reuses a source port after the close, known defect 8);
#                    h1-keepalive uses one connection (or two when the server's 100-requests-per-connection limit is reached), h2c uses one
#                    connection: distinctRemotePorts 1 or 2. Timings: h1-new is expected to be the slowest per request, but the difference on
#                    loopback is small and noisy; no claim is made and nothing is asserted about it.
# Diagnostic hypotheses: errors in h1-new mean the accept queue or the ephemeral ports are exhausted (TIME_WAIT); a keep-alive port count near 100
#                    means the client did not really reuse the connection (the lab tool shares one HttpClient in this mode) or the server closes
#                    after every request; h2c ending with 100 ports means the upgrade failed and the client fell back to HTTP/1.1 per request
#                    (http_version_seen in the connbench output tells; check C-04).
# Fix              : keep one shared client (connection pool) per target, enable keep-alive and HTTP/2 end to end, and size the server's keep-alive
#                    timeout to the client's call pattern.
# Rollback         : n/a (read only; the lab stats counters are only reset); bash scripts/start.sh --lab restarts the default runtime.
# Cleanup          : no application restart, nothing left running by the scenario. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 15 to 40 seconds (three benchmarks of 100 requests, plus the lab tools build on the first call).
# Production adaptation: pool connections in every client library, set idle timeouts below the load balancer's idle timeout, prefer HTTP/2 between
#                    gateway and service, and watch connection churn (new connections per second) as a first-class metric.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd java
refresh_urls
if ! wait_ready 10; then
  echo "S04-07 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
require_lab
OUT="$(result_file S04-07)"
status=0
# bench_mode <mode>: resets the lab counters, runs connbench in that mode with 100 requests and prints the output. Sets B_OUT (the connbench
# output) and B_PORTS (connections.distinctRemotePorts seen by the server during the run).
bench_mode() {
  lab_stats_reset || { echo "lab stats reset failed"; exit 1; }
  B_OUT="$(run_lab connbench --mode "$1" --base "$BASE_URL" --requests 100)" || true
  echo "$B_OUT"
  B_PORTS="$(lab_stat connections.distinctRemotePorts || true)"
  echo "server side: connections.distinctRemotePorts=${B_PORTS:-?}"
}
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S04-07 connection reuse (runtime $RUNTIME_MODE, base $BASE_URL) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- mode h1-new: a new TCP connection for every request --"
  bench_mode h1-new
  NEW_OUT="$B_OUT"; NEW_PORTS="$B_PORTS"

  echo
  echo "-- mode h1-keepalive: one HTTP/1.1 connection reused --"
  bench_mode h1-keepalive
  KA_OUT="$B_OUT"; KA_PORTS="$B_PORTS"

  echo
  echo "-- mode h2c: HTTP/2 over cleartext, one multiplexed connection --"
  bench_mode h2c
  H2_OUT="$B_OUT"; H2_PORTS="$B_PORTS"

  echo
  echo "-- REPORT ONLY (no assertion on time; microbenchmark caveats: known defect 9) --"
  for pair in "h1-new:$NEW_OUT" "h1-keepalive:$KA_OUT" "h2c:$H2_OUT"; do
    m="${pair%%:*}"
    o="${pair#*:}"
    echo "REPORT mode=$m elapsed_ms=$(kv "$o" elapsed_ms) p50_ms=$(kv "$o" p50_ms) p95_ms=$(kv "$o" p95_ms) throughput_per_s=$(kv "$o" throughput_per_s) http_version_seen=$(kv "$o" http_version_seen)"
  done

  if [ "${TLS_ENABLED:-false}" = "true" ]; then
    echo
    echo "-- optional: TLS comparison (the runtime was started with --tls), REPORT ONLY --"
    PEM=".run/tls/parcelpath-localhost.pem"
    for m in tls-h1-new tls-h1 tls-h2; do
      T_OUT="$(run_lab connbench --mode "$m" --base "$TLS_URL" --cacert "$PEM" --requests 100)" || true
      echo "REPORT mode=$m ok=$(kv "$T_OUT" ok) errors=$(kv "$T_OUT" errors) elapsed_ms=$(kv "$T_OUT" elapsed_ms) p50_ms=$(kv "$T_OUT" p50_ms) p95_ms=$(kv "$T_OUT" p95_ms)"
    done
  else
    echo "note tls modes in S04-08"
  fi

  # threshold for the h1-new proxy: 10 x the keep-alive value (0 when the keep-alive value is missing, which fails its own assertion)
  if is_uint "$KA_PORTS"; then THRESHOLD=$((10 * KA_PORTS)); else THRESHOLD=0; fi

  echo
  echo "== Assertions =="
  assert_eq "h1-new: ok" "100" "$(kv "$NEW_OUT" ok)"
  assert_eq "h1-new: errors" "0" "$(kv "$NEW_OUT" errors)"
  assert_eq "h1-keepalive: ok" "100" "$(kv "$KA_OUT" ok)"
  assert_eq "h1-keepalive: errors" "0" "$(kv "$KA_OUT" errors)"
  assert_eq "h2c: ok" "100" "$(kv "$H2_OUT" ok)"
  assert_eq "h2c: errors" "0" "$(kv "$H2_OUT" errors)"
  assert_ge "h1-keepalive: the server saw at least one client port" "1" "$KA_PORTS"
  assert_ge "h1-new opened at least 10 times more connections than keep-alive (distinctRemotePorts proxy)" "$THRESHOLD" "$NEW_PORTS"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
