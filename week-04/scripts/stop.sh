#!/usr/bin/env bash
# stop.sh - stops the ParcelPath tracking runtime and the courier simulator recorded in .run/. Idempotent.
#
# Usage (from week-04):
#   bash scripts/stop.sh                 stop the tracking runtime, then the courier simulator
#   bash scripts/stop.sh --keep-courier  stop only the tracking runtime (start.sh uses this when it restarts the runtime)
#
# Each process gets SIGTERM (graceful), a bounded wait of 10 seconds, then SIGKILL of that pid tree only, and only for the pid in its
# pid file after checking that the process really is one of ours (jar name or CourierSimMain in the command line; guards against pid
# reuse). It never uses pkill or killall and never signals anything else. Removes .run/tracking.pid, courier.pid (unless kept), mode,
# port, lab, tls-enabled and grpc (the .run/tls/ keystore folder is never touched). The courier token file is left in place (mode 600) until: bash scripts/reset.sh --yes
# Exit status: 0 always (nothing running is not an error).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

KEEP_COURIER="false"
while [ $# -gt 0 ]; do
  case "$1" in
    --keep-courier) KEEP_COURIER="true"; shift ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    *) usage_of "$0" >&2; die "unknown option: $1" ;;
  esac
done

stop_process "tracking runtime" "$TRACKING_PID_FILE" 10 "tracking-mvc-1.0.0.jar" "tracking-reactive-1.0.0.jar"
rm -f "$RUN_DIR/mode" "$RUN_DIR/port" "$RUN_DIR/lab" "$RUN_DIR/tls-enabled" "$RUN_DIR/grpc"

if [ "$KEEP_COURIER" = "true" ]; then
  log "courier simulator: left running (--keep-courier)"
else
  stop_courier
fi
exit 0
