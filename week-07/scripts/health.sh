#!/usr/bin/env bash
# health.sh - prints the health of one or all OrderTown apps.
#
# Usage (from week-07):  bash scripts/health.sh [modular|baseline|fulfilment|all]      (default: all)
# Output, one line per app (the mode and lab values are the ones recorded at start in .run/):
#   app=<n> port=<p> status=UP|DOWN mode=<in-process|remote|service|none> lab=<true|false|none>
# Exit status: 0 every app that is started (pid file or live process) answers {"status":"UP"} and at least one is started;
#              1 a started app does not answer UP (log: .run/<app>.log);
#              2 nothing selected is running. An unknown app name exits 1.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
need_cmd curl

case "${1:-}" in
  -h|--help) usage_of "$0"; exit 0 ;;
esac
[ "$#" -le 1 ] || die "at most one argument is accepted (modular|baseline|fulfilment|all)"

STARTED=0
UNHEALTHY=0
SELECTED="$(apps_of "${1:-all}")"
for a in $SELECTED; do
  recorded="false"
  alive="false"
  [ -f "$RUN_DIR/$a.pid" ] && recorded="true"
  if app_pid "$a" >/dev/null 2>&1; then alive="true"; fi
  status="DOWN"
  if [ "$recorded" = "true" ] || [ "$alive" = "true" ]; then
    STARTED=$((STARTED + 1))
    if printf '%s' "$(curl -sS --max-time 3 "$(url_of "$a")/actuator/health" 2>/dev/null || true)" | grep -Eq '"status" *: *"UP"'; then
      status="UP"
    else
      UNHEALTHY=$((UNHEALTHY + 1))
    fi
  fi
  mode="$(read_first_line "$RUN_DIR/$a.mode")"
  lab="$(read_first_line "$RUN_DIR/$a.lab")"
  echo "app=$a port=$(port_of "$a") status=$status mode=${mode:-none} lab=${lab:-none}"
done

if [ "$STARTED" -eq 0 ]; then
  echo "not running (start one with: bash scripts/start.sh --app <name> --lab)" >&2
  exit 2
fi
if [ "$UNHEALTHY" -gt 0 ]; then
  echo "UNHEALTHY: $UNHEALTHY started app(s) do not answer UP (logs: .run/<app>.log)" >&2
  exit 1
fi
echo "HEALTHY"
exit 0
