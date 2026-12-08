#!/usr/bin/env bash
# reset.sh - DESTRUCTIVE: stops the app and deletes the .run folder (logs, pid, admin token, JFR files, heap dumps,
# results) inside this project. Opt-in only.
#
# Usage (from week-01):  bash scripts/reset.sh --yes
# Safety: the path to delete is resolved with 'pwd -P' and must equal <project>/.run exactly; symbolic links and any
# other location are refused. Nothing outside .run is ever touched (target/ and the sources are kept).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

if [ "${1:-}" != "--yes" ]; then
  sed -n '2,8p' "$0" >&2
  echo "Refusing without --yes. This would delete: $RUN_DIR" >&2
  exit 1
fi
if [ ! -e "$RUN_DIR" ]; then
  log "nothing to reset (no .run folder)"
  exit 0
fi
if [ -L "$RUN_DIR" ]; then
  die "$RUN_DIR is a symbolic link; refusing to delete it"
fi
REAL="$(cd "$RUN_DIR" && pwd -P)"
EXPECTED="$(cd "$PROJECT_DIR" && pwd -P)/.run"
if [ "$REAL" != "$EXPECTED" ]; then
  die "refusing to delete unexpected path: $REAL (expected $EXPECTED)"
fi
bash "$PROJECT_DIR/scripts/stop.sh" || true
rm -rf -- "$REAL"
log "removed $REAL"
