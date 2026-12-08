#!/usr/bin/env bash
# stop.sh - stops the PocketBank variant(s) recorded in .run/<variant>.pid. Idempotent.
#
# Usage (from week-06):  bash scripts/stop.sh [layered|clean|hexagonal|onion|all]      (default: all)
#
# Each process gets SIGTERM (graceful), a bounded wait of 10 seconds, then SIGKILL of that pid tree only, and only for the pid in the
# pid file after checking that the process really is ours (pocketbank-<variant>.jar in the command line; guards against pid reuse).
# It never uses pkill or killall and never signals anything else. Removes .run/<variant>.pid, .persistence and .lab. The logs, the
# database password files (.run/db-password, .run/db-admin-password, mode 600) and the database container are left in place
# (stop the database with: bash scripts/db-down.sh).
# Exit status: 0 always (nothing running is not an error).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  -h|--help) usage_of "$0"; exit 0 ;;
esac
[ "$#" -le 1 ] || die "at most one argument is accepted (layered|clean|hexagonal|onion|all)"

# assigned first: a die inside $(...) in a 'for' list would be swallowed, an assignment stops the script (set -e)
SELECTED="$(variants_of "${1:-all}")"
for v in $SELECTED; do
  stop_process "$v" "$RUN_DIR/$v.pid" 10 "pocketbank-$v.jar"
  rm -f "$RUN_DIR/$v.persistence" "$RUN_DIR/$v.lab"
done
exit 0
