#!/usr/bin/env bash
# stop.sh - stops the CoinLedger app(s) recorded in .run/<app>.pid. Idempotent.
#
# Usage (from week-08):  bash scripts/stop.sh [eventsourced|crud|all]      (default: all)
#
# Each process gets SIGTERM (graceful), a bounded wait of 10 seconds, then SIGKILL of that pid tree only, and only for the pid in the
# pid file after checking that the process really is ours (the jar name coinledger-eventsourced.jar or coinledger-crud.jar in the
# command line; guards against pid reuse). It never uses pkill or killall and never signals anything else. Removes .run/<app>.pid,
# .storage and .lab. The logs stay in place. The database container is NOT touched (bash scripts/db-down.sh).
# Exit status: 0 always (nothing running is not an error), except 1 for an unknown app name.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  -h|--help) usage_of "$0"; exit 0 ;;
esac
[ "$#" -le 1 ] || die "at most one argument is accepted (eventsourced|crud|all)"

# assigned first: a die inside $(...) in a 'for' list would be swallowed, an assignment stops the script (set -e)
SELECTED="$(apps_of "${1:-all}")"
for a in $SELECTED; do
  stop_process "$a" "$RUN_DIR/$a.pid" 10 "$(jar_name_of "$a")"
  rm -f "$RUN_DIR/$a.storage" "$RUN_DIR/$a.lab"
done
exit 0
