#!/usr/bin/env bash
# health.sh - prints the health of one or all PocketBank variants.
#
# Usage (from week-06):  bash scripts/health.sh [layered|clean|hexagonal|onion|all]      (default: all)
# Output, one line per variant (the persistence and lab values are the ones recorded at start in .run/):
#   variant=<v> port=<p> app=UP|DOWN persistence=<jdbc|memory|none> lab=<true|false|none>
# and, for 'all', a line  database=listening|closed port=20605  (a TCP check only: it does not log in).
# Exit status: 0 every variant that is started (pid file or live process) answers {"status":"UP"} and at least one is started;
#              1 a started variant does not answer UP (log: .run/<variant>.log);
#              2 nothing selected is running.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
need_cmd curl

case "${1:-}" in
  -h|--help) usage_of "$0"; exit 0 ;;
esac
[ "$#" -le 1 ] || die "at most one argument is accepted (layered|clean|hexagonal|onion|all)"

SEL="${1:-all}"
STARTED=0
UNHEALTHY=0
SELECTED="$(variants_of "$SEL")"
for v in $SELECTED; do
  recorded="false"
  alive="false"
  [ -f "$RUN_DIR/$v.pid" ] && recorded="true"
  if variant_pid "$v" >/dev/null 2>&1; then alive="true"; fi
  app="DOWN"
  if [ "$recorded" = "true" ] || [ "$alive" = "true" ]; then
    STARTED=$((STARTED + 1))
    if printf '%s' "$(curl -sS --max-time 3 "$(url_of "$v")/actuator/health" 2>/dev/null || true)" | grep -Eq '"status" *: *"UP"'; then
      app="UP"
    else
      UNHEALTHY=$((UNHEALTHY + 1))
    fi
  fi
  per="$(read_first_line "$RUN_DIR/$v.persistence")"
  lab="$(read_first_line "$RUN_DIR/$v.lab")"
  echo "variant=$v port=$(port_of "$v") app=$app persistence=${per:-none} lab=${lab:-none}"
done

if [ "$SEL" = "all" ]; then
  if port_in_use "$DB_PORT"; then
    echo "database=listening port=$DB_PORT"
  else
    echo "database=closed port=$DB_PORT"
  fi
fi

if [ "$STARTED" -eq 0 ]; then
  echo "not running (start one with: bash scripts/start.sh --variant <name> --lab)" >&2
  exit 2
fi
if [ "$UNHEALTHY" -gt 0 ]; then
  echo "UNHEALTHY: $UNHEALTHY started variant(s) do not answer UP (logs: .run/<variant>.log)" >&2
  exit 1
fi
echo "HEALTHY"
exit 0
