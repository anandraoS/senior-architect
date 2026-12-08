#!/usr/bin/env bash
# stop.sh - stops the PayPlay application recorded in .run/app.pid. Idempotent.
#
# Usage (from week-05):  bash scripts/stop.sh
#
# The process gets SIGTERM (graceful), a bounded wait of 10 seconds, then SIGKILL of that pid tree only, and only for the pid in the pid
# file after checking that the process really is ours (payplay.jar in the command line; guards against pid reuse). It never uses pkill
# or killall and never signals anything else. Removes .run/app.pid, port, lab, engine, routing and providers. The secret files
# (.run/webhook-secret, .run/admin-token, mode 600) and the logs are left in place until: bash scripts/reset.sh --yes
# Exit status: 0 always (nothing running is not an error).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

while [ $# -gt 0 ]; do
  case "$1" in
    -h|--help) usage_of "$0"; exit 0 ;;
    *) usage_of "$0" >&2; die "unknown option: $1" ;;
  esac
done

stop_process "payplay" "$APP_PID_FILE" 10 "payplay.jar"
rm -f "$RUN_DIR/port" "$RUN_DIR/lab" "$RUN_DIR/engine" "$RUN_DIR/routing" "$RUN_DIR/providers"
exit 0
