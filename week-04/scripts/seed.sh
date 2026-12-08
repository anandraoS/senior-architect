#!/usr/bin/env bash
# seed.sh - re-creates the fixture (100 parcels PP-000001..PP-000100, 383 events) in the running runtime.
#
# Usage (from week-04):  bash scripts/seed.sh
# With the lab endpoints on (bash scripts/start.sh --lab) it calls POST /lab/reset on the running runtime, which forgets every courier
# event and rebuilds the fixture, and prints the JSON answer ({"status":"reset","parcels":100,"events":383}).
# Without lab mode the state is in memory only (ADR-002): the fixture is created at every start and a restart re-creates it; the script
# says so and exits 2.
# Exit status: 0 reset done (HTTP 200); 1 the reset call failed; 2 nothing to do (lab mode is off or nothing is running).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
need_cmd curl

case "${1:-}" in
  '') ;;
  -h|--help) usage_of "$0"; exit 0 ;;
  *) usage_of "$0" >&2; die "unknown option: $1" ;;
esac

refresh_urls
if ! tracking_pid >/dev/null 2>&1; then
  echo "nothing is running: start a runtime first (bash scripts/start.sh --lab); the fixture is created at every start" >&2
  exit 2
fi
if [ "$LAB_ENABLED" != "true" ]; then
  echo "lab mode is off: the fixture lives in memory and a restart re-creates it (bash scripts/stop.sh, then bash scripts/start.sh)."
  echo "For POST /lab/reset without a restart, start with: bash scripts/start.sh --lab"
  exit 2
fi

http_call POST "$BASE_URL/lab/reset"
if [ "$HTTP_CODE" != "200" ]; then
  echo "reset failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>}" >&2
  exit 1
fi
echo "$HTTP_BODY"
