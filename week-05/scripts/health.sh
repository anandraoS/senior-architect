#!/usr/bin/env bash
# health.sh - prints the health of the PayPlay application.
#
# Usage (from week-05):  bash scripts/health.sh
# Output (one key=value per line):
#   engine=<refactored|legacy|none>   routing=<mode|none>   providers=<list|none>   lab=<true|false>   (from .run/, the values at start)
#   app=UP|DOWN    GET /actuator/health on 127.0.0.1:20501 answers {"status":"UP"}
# Exit status: 0 when the application is UP; 1 when it is recorded as started (pid file) or running but does not answer UP;
#              2 when it is not running at all (no pid file, no live process).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
need_cmd curl

case "${1:-}" in
  '') ;;
  -h|--help) usage_of "$0"; exit 0 ;;
  *) usage_of "$0" >&2; die "unknown option: $1" ;;
esac

refresh_urls
RECORDED="false"
ALIVE="false"
[ -f "$APP_PID_FILE" ] && RECORDED="true"
if app_pid >/dev/null 2>&1; then ALIVE="true"; fi

APP="DOWN"
if [ "$RECORDED" = "true" ] || [ "$ALIVE" = "true" ]; then
  if printf '%s' "$(curl -sS --max-time 3 "$BASE_URL/actuator/health" 2>/dev/null || true)" | grep -Eq '"status" *: *"UP"'; then
    APP="UP"
  fi
fi

echo "engine=$ENGINE"
echo "routing=$ROUTING"
echo "providers=$PROVIDERS"
echo "lab=$LAB_ENABLED"
echo "app=$APP"

if [ "$RECORDED" = "false" ] && [ "$ALIVE" = "false" ]; then
  echo "not running (start it with: bash scripts/start.sh --lab)" >&2
  exit 2
fi
if [ "$APP" != "UP" ]; then
  echo "UNHEALTHY: the application is started but does not answer UP (log: .run/logs/app.log)" >&2
  exit 1
fi
echo "HEALTHY"
exit 0
