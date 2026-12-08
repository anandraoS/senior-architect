#!/usr/bin/env bash
# courier.sh - standalone control of the courier simulator (the slow downstream, 127.0.0.1:20405). Uses the same pid file
# (.run/courier.pid), log (.run/logs/courier.log) and curl calls as start.sh and stop.sh.
#
# Usage (from week-04):
#   bash scripts/courier.sh start [--delay-ms N]   start the simulator (default delay 0..10000 ms); a healthy one that already runs is
#                                                  kept, its delay is set and its counters are reset
#   bash scripts/courier.sh stop                   stop it (SIGTERM, 10 s, then SIGKILL of that pid tree); idempotent
#   bash scripts/courier.sh delay N                set the default delay of the running simulator (POST /courier/config?delayMs=N)
#   bash scripts/courier.sh stats                  print GET /courier/stats (requests, completed, aborted, inFlight, maxInFlight, ...)
#   bash scripts/courier.sh reset                  zero the counters (POST /courier/stats/reset)
#   bash scripts/courier.sh status                 print courier=UP|DOWN (and the pid); exit 0 when UP, 1 when DOWN
# The simulator is a lab tool: loopback only, no token, it only records the X-Deadline-Ms header and never obeys it.
# Exit status: 0 done; 1 failure (not running, request failed, usage error).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
need_cmd curl

CMD="${1:-}"
if [ $# -gt 0 ]; then shift; fi

need_running() {
  if ! courier_healthy; then
    die "the courier simulator is not running (start it with: bash scripts/courier.sh start)"
  fi
}

case "$CMD" in
  start)
    DELAY="0"
    while [ $# -gt 0 ]; do
      case "$1" in
        --delay-ms) need_val "$@"; DELAY="$2"; shift 2 ;;
        *) die "unknown option for start: $1" ;;
      esac
    done
    range_check "--delay-ms" "$DELAY" 0 10000
    require_java21
    start_courier "$DELAY" || die "the courier simulator could not be started (see above)"
    echo "courier=http://127.0.0.1:$COURIER_PORT delay_ms=$DELAY"
    ;;
  stop)
    stop_courier
    ;;
  delay)
    [ $# -eq 1 ] || die "usage: bash scripts/courier.sh delay N   (N = 0..10000 milliseconds)"
    need_running
    courier_set_delay "$1"
    echo "$HTTP_BODY"
    ;;
  stats)
    need_running
    http_call GET "$COURIER_URL/courier/stats"
    [ "$HTTP_CODE" = "200" ] || die "stats failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>}"
    echo "$HTTP_BODY"
    ;;
  reset)
    need_running
    courier_stats_reset
    echo "$HTTP_BODY"
    ;;
  status)
    if courier_healthy; then
      echo "courier=UP pid=$(courier_pid || echo unknown) url=http://127.0.0.1:$COURIER_PORT"
    else
      echo "courier=DOWN"
      exit 1
    fi
    ;;
  -h|--help|'')
    usage_of "$0"
    if [ -z "$CMD" ]; then exit 1; fi
    ;;
  *)
    usage_of "$0" >&2
    die "unknown command: $CMD"
    ;;
esac
