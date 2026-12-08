#!/usr/bin/env bash
# health.sh - prints the health of a running PocketBank; exits non-zero when it is not healthy.
#
# Usage (from week-03):  bash scripts/health.sh
#   The port is read from .run/port (written by start.sh), else POCKETBANK_PORT, else 20301.
# Output keys: base_url=..., database_container=true|false|absent, health=UP|DOWN, then a few sample responses and HEALTHY.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
need_cmd curl

case "${1:-}" in
  '') ;;
  -h|--help) sed -n '2,6p' "$0"; exit 0 ;;
  *) sed -n '2,6p' "$0" >&2; die "unknown option: $1" ;;
esac

URL="$(url_of)"
echo "base_url=$URL"
if command -v docker >/dev/null 2>&1; then
  STATE="$(db_container_running)"
  echo "database_container=${STATE:-absent}"
fi
HEALTH="$(curl -sS --max-time 5 "$URL/actuator/health" 2>/dev/null || true)"
echo "GET /actuator/health -> ${HEALTH:-<no response>}"
case "$HEALTH" in
  *'"status":"UP"'*) echo "health=UP" ;;
  *) echo "health=DOWN"; echo "UNHEALTHY: PocketBank is not answering on $URL (start it with: bash scripts/start.sh)" >&2; exit 1 ;;
esac
ACCOUNTS="$(curl -sS --max-time 10 "$URL/accounts" 2>/dev/null || true)"
echo "GET /accounts -> ${ACCOUNTS:-<no response>}"
echo "GET /audit/reconciliation -> $(curl -sS --max-time 10 "$URL/audit/reconciliation" 2>/dev/null || echo '<no response>')"
if [ -s "$RUN_DIR/admin-token" ]; then
  echo "GET /admin/stats -> $(admin_get "$URL/admin/stats")"
fi
case "$ACCOUNTS" in
  *'"id"'*) echo "HEALTHY" ;;
  *) echo "UNHEALTHY: the account list did not return any account (seed the fixture: bash scripts/seed.sh)" >&2; exit 1 ;;
esac
