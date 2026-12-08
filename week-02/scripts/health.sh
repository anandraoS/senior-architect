#!/usr/bin/env bash
# health.sh - prints the health of a running PhoneRush; exits non-zero when it is not healthy.
#
# Usage (from week-02):  bash scripts/health.sh [--baseline]
#   default     the normal instance (port from PHONERUSH_PORT, else .run/port, else 20201)
#   --baseline  the flawed baseline instance (port from .run/baseline.port, else 20203)
# Output keys: health=UP|DOWN, base_url=..., database_container=true|false|absent, then a few sample responses.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
need_cmd curl

KIND="app"
case "${1:-}" in
  '') ;;
  --baseline) KIND="baseline" ;;
  -h|--help) sed -n '2,7p' "$0"; exit 0 ;;
  *) sed -n '2,7p' "$0" >&2; die "unknown option: $1" ;;
esac

URL="$(url_of "$KIND")"
echo "kind=$KIND"
echo "base_url=$URL"
if command -v docker >/dev/null 2>&1; then
  STATE="$(db_container_running)"
  echo "database_container=${STATE:-absent}"
fi
HEALTH="$(curl -sS --max-time 5 "$URL/actuator/health" 2>/dev/null || true)"
echo "GET /actuator/health -> ${HEALTH:-<no response>}"
case "$HEALTH" in
  *'"status":"UP"'*) echo "health=UP" ;;
  *) echo "health=DOWN"; echo "UNHEALTHY: PhoneRush ($KIND) is not answering on $URL (start it with: bash scripts/start.sh)" >&2; exit 1 ;;
esac
PRODUCT="$(curl -sS --max-time 10 "$URL/products/$SKU" 2>/dev/null || true)"
echo "GET /products/$SKU -> ${PRODUCT:-<no response>}"
echo "GET /inventory/$SKU -> $(curl -sS --max-time 10 "$URL/inventory/$SKU" 2>/dev/null || echo '<no response>')"
if [ -s "$RUN_DIR/admin-token" ]; then
  echo "GET /admin/stats -> $(admin_get "$URL/admin/stats")"
fi
case "$PRODUCT" in
  *'"sku"'*) echo "HEALTHY" ;;
  *) echo "UNHEALTHY: the sample product lookup did not return a product" >&2; exit 1 ;;
esac
