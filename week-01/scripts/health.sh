#!/usr/bin/env bash
# health.sh - prints the health of a running BookNest; exits non-zero when it is not healthy.
#
# Usage (from week-01):  bash scripts/health.sh
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
need_cmd curl

echo "base url: $BASE_URL"
HEALTH="$(curl -sS --max-time 5 "$BASE_URL/actuator/health" 2>/dev/null || true)"
echo "GET /actuator/health -> ${HEALTH:-<no response>}"
case "$HEALTH" in
  *'"status":"UP"'*) ;;
  *) echo "UNHEALTHY: BookNest is not answering on $BASE_URL (start it with: bash scripts/start.sh)" >&2; exit 1 ;;
esac
echo "GET /cache/stats -> $(curl -sS --max-time 5 "$BASE_URL/cache/stats" 2>/dev/null || echo '<no response>')"
SAMPLE="$(curl -sS --max-time 10 "$BASE_URL/books?q=garden&limit=2" 2>/dev/null || true)"
echo "GET /books?q=garden&limit=2 -> ${SAMPLE:-<no response>}"
case "$SAMPLE" in
  *'"total":'*) echo "HEALTHY" ;;
  *) echo "UNHEALTHY: the sample search did not return a result" >&2; exit 1 ;;
esac
