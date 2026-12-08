#!/usr/bin/env bash
# reset.sh - resets the lab state of running apps: POST /lab/reset with the header X-CoinLedger-Lab: 1. Needs the app started with --lab.
#
# Usage (from week-08):  bash scripts/reset.sh [eventsourced|crud|all]      (default: all)
# What a lab reset does inside the app (brief section 3.3): eventsourced clears the events (the global position restarts at 1), the
# snapshots, the read model, the checkpoint, the counters, the held events, the paused flag and the dedupe state (in jdbc mode it
# truncates the tables and restarts the sequence); crud clears every member and restarts its transaction counter. Nothing else is
# touched (no file, no other app, no other container).
# Output, one line per selected app:
#   app=<n> reset=ok | reset=skipped (not running) | reset=failed http=<code>
# Exit status: 0 every app that was reset answered 200 (for 'all', apps that are not running are skipped; at least one must have been
# reset); 1 a reset failed (for example 404: the app runs without --lab); 2 a NAMED app is not running, or for 'all' none is.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
need_cmd curl

case "${1:-}" in
  -h|--help) usage_of "$0"; exit 0 ;;
esac
[ "$#" -le 1 ] || die "at most one argument is accepted (eventsourced|crud|all)"

DONE=0
FAILED=0
SELECTED="$(apps_of "${1:-all}")"
for a in $SELECTED; do
  if ! app_up "$a"; then
    echo "app=$a reset=skipped (not running)"
    continue
  fi
  api "$a" POST /lab/reset
  if [ "$HTTP_CODE" = "200" ]; then
    echo "app=$a reset=ok"
    DONE=$((DONE + 1))
  else
    echo "app=$a reset=failed http=$HTTP_CODE"
    FAILED=$((FAILED + 1))
  fi
done

if [ "$FAILED" -gt 0 ]; then
  echo "a reset failed: the app must run with --lab (bash scripts/start.sh --app <name> --lab)" >&2
  exit 1
fi
if [ "$DONE" -eq 0 ]; then
  echo "nothing was reset: no selected app is running (bash scripts/start.sh --app <name> --lab)" >&2
  exit 2
fi
exit 0
